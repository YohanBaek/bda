package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;import java.nio.charset.StandardCharsets;import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.transaction.PlatformTransactionManager;import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Explicit test catalog and comment-evidence import. Never modifies study values or grants approval. */
public class AnalysisConditionBootstrap {
    private final JdbcTemplate db;private final TemplateCatalog templates;private final DocxCommentInventory comments;private final TransactionTemplate tx;private final AutomationAudit audit;
    private final JsonMapper json=JsonMapper.builder().build();
    public AnalysisConditionBootstrap(JdbcTemplate db,TemplateCatalog templates,DocxCommentInventory comments,PlatformTransactionManager manager){this.db=db;this.templates=templates;this.comments=comments;tx=new TransactionTemplate(manager);audit=new AutomationAudit(db);}
    @SuppressWarnings("unchecked") public Map<String,Object> run(String actor,String seedText,String classificationText,boolean apply){return tx.execute(status->{
        int allowed=db.queryForObject("SELECT COUNT(*) FROM users u WHERE u.user_id=? AND u.is_active=TRUE AND u.invitation_pending=FALSE AND u.must_change_password=FALSE AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN')",Integer.class,actor);if(allowed!=1)throw new IllegalArgumentException("운영 가능한 시스템 관리자가 필요합니다.");
        var seed=json.readValue(seedText,Map.class);var classification=json.readValue(classificationText,Map.class);String hash=seed.get("templateHash").toString();if(!hash.equals(classification.get("templateHash")))throw new IllegalArgumentException("시드·분류안 원본 해시 불일치");
        var rows=db.queryForList("SELECT * FROM bda_document_template WHERE document_type='METHOD_VALIDATION_PROTOCOL' AND sha256=?"+(apply?" FOR UPDATE":""),hash);if(rows.size()!=1)throw new IllegalArgumentException("해시가 일치하는 MVP 원본 버전이 필요합니다.");var template=rows.get(0);if(!"DRAFT".equals(template.get("status"))||!"CLEARED".equals(template.get("inspection_status")))throw new IllegalArgumentException("검사 통과한 초안 원본만 조사할 수 있습니다.");String tid=template.get("template_id").toString();
        var candidates=new LinkedHashMap<String,Map<String,Object>>();for(var c:(List<Map<String,Object>>)classification.get("classifications"))if(candidates.put(c.get("commentId").toString(),c)!=null)throw new IllegalArgumentException("분류안의 중복 주석 ID");
        var report=comments.inspect(templates.original(tid),candidates);if(((Number)report.summary().get("unclassified")).longValue()!=0||!((List<?>)report.summary().get("warnings")).isEmpty()||report.comments().size()!=candidates.size())throw new IllegalArgumentException("주석 전수 분류/범위 무결성 검증을 먼저 해결하세요.");
        var groups=(List<Map<String,Object>>)seed.get("groups");if(groups.size()!=4||!groups.stream().map(g->g.get("key")).collect(java.util.stream.Collectors.toSet()).equals(Set.of("SPECIES","MATRIX","ANTICOAGULANT","PREPARATION_METHOD")))throw new IllegalArgumentException("초기 시험 그룹 4개만 허용됩니다.");
        String manifestHash=DocxInspector.hash(seedText.getBytes(StandardCharsets.UTF_8)),classificationHash=DocxInspector.hash(classificationText.getBytes(StandardCharsets.UTF_8));
        var prior=db.queryForList("SELECT seed_id,manifest_sha256 FROM bda_analysis_seed_batch WHERE profile_code=?",seed.get("profile"));var oldComments=db.queryForList("SELECT batch_id,classification_sha256 FROM bda_template_comment_batch WHERE template_id=? AND source_hash=? AND extractor_version='COMMENTS_V02'",tid,hash);
        if(!prior.isEmpty()&&!prior.get(0).get("manifest_sha256").equals(manifestHash)||!oldComments.isEmpty()&&!oldComments.get(0).get("classification_sha256").equals(classificationHash))throw new IllegalArgumentException("기존 시드/분류 증적을 덮어쓸 수 없습니다. 새 버전과 명시적 이관이 필요합니다.");
        if(!apply)return Map.of("applied",false,"groups",groups.size(),"items",groups.stream().mapToInt(g->((List<?>)g.get("items")).size()).sum(),"comments",report.summary(),"templateId",tid);
        String seedId=prior.isEmpty()?FoundationService.id():prior.get(0).get("seed_id").toString();
        if(prior.isEmpty()){
            for(var g:groups){String field=g.get("fieldKey").toString();if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=?",Integer.class,field)==0)db.update("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,na_allowed,field_definition_id,immutable_allocation_key) VALUES(?,?,'TEXT','STUDY_FIELD','',TRUE,TRUE,?,?)",field,g.get("name"),StableFieldIdentity.id(field),StableFieldIdentity.allocation(field));
                String gid=FoundationService.id();db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,field_key,allow_not_applicable,source_hash,state) VALUES(?,?,?,?,?,?,'INACTIVE')",gid,g.get("key"),g.get("name"),field,g.get("allowNotApplicable"),hash);
                for(var item:(List<Map<String,Object>>)g.get("items")){String id=FoundationService.id(),revision=FoundationService.id();db.update("INSERT INTO bda_analysis_code_item(item_id,group_id,item_key) VALUES(?,?,?)",id,gid,item.get("key"));String content=json.writeValueAsString(new TreeMap<>(item));db.update("INSERT INTO bda_analysis_code_item_revision(item_revision_id,item_id,revision_no,label_ko,label_en,output_ko,output_en,content_hash,reason,created_by) VALUES(?,?,1,?,?,?,?,?,'신규저장',?)",revision,id,item.get("ko"),item.get("en"),item.get("ko"),item.get("en"),DocxInspector.hash(content.getBytes(StandardCharsets.UTF_8)),actor);db.update("UPDATE bda_analysis_code_item SET current_revision_id=? WHERE item_id=?",revision,id);}
            }
            db.update("INSERT INTO bda_analysis_seed_batch(seed_id,profile_code,manifest_sha256,template_id,source_hash,manifest_object_id,created_by) VALUES(?,?,?,?,?,?,?)",seedId,seed.get("profile"),manifestHash,tid,hash,object(seedText.getBytes(StandardCharsets.UTF_8)),actor);
            audit.record(actor,"ANALYSIS_CODE_TEST_SEED",tid,null,null,"","",Map.of(),Map.of("groups",4,"testOnly",true,"businessApproved",false,"seedId",seedId),"신규저장",List.of());
        }
        String batch=oldComments.isEmpty()?FoundationService.id():oldComments.get(0).get("batch_id").toString();
        if(oldComments.isEmpty()){
            byte[] evidence=json.writeValueAsString(Map.of("summary",report.summary(),"comments",report.comments(),"classificationHash",classificationHash)).getBytes(StandardCharsets.UTF_8);
            db.update("INSERT INTO bda_template_comment_batch(batch_id,template_id,source_hash,comment_xml_hash,comment_xml_object_id,evidence_object_id,classification_sha256,extractor_version,summary_json,created_by) VALUES(?,?,?,?,?,?,?,'COMMENTS_V02',?,?)",batch,tid,hash,DocxInspector.hash(report.commentXml()),object(report.commentXml()),object(evidence),classificationHash,json.writeValueAsString(report.summary()),actor);
            for(var c:report.comments())db.update("INSERT INTO bda_template_comment_candidate(candidate_id,batch_id,comment_id,category,comment_text,locations_json,basis) VALUES(?,?,?,?,?,?,?)",FoundationService.id(),batch,c.get("commentId"),c.get("category"),c.get("text"),json.writeValueAsString(Map.of("locations",c.get("locations"),"sourceText",c.get("sourceText"))),c.get("basis"));
            audit.record(actor,"COMMENT_CANDIDATES_IMPORT",tid,null,null,"","",Map.of("comments",0),Map.of("comments",report.summary(),"batchId",batch,"businessApproved",false),"신규저장",List.of());
        }
        new StableFieldCatalog(db,null,null).freeze();
        return Map.of("applied",prior.isEmpty()||oldComments.isEmpty(),"idempotent",!prior.isEmpty()&&!oldComments.isEmpty(),"seedId",seedId,"commentBatchId",batch,"comments",report.comments().size(),"groups",groups.size(),"templateId",tid);
    });}
    private String object(byte[] content){String hash=DocxInspector.hash(content);var existing=db.queryForList("SELECT object_id FROM bda_storage_object WHERE sha256=? AND byte_size=?",String.class,hash,content.length);if(!existing.isEmpty())return existing.get(0);String id=FoundationService.id();db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",id,content,hash,content.length);return id;}
}

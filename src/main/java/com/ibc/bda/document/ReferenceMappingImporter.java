package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.w3c.dom.*;
import tools.jackson.databind.json.JsonMapper;

/** Explicit, additive import of evidence-backed mapping candidates. Never imports study values or signatures. */
public class ReferenceMappingImporter {
    private final JdbcTemplate db;private final TransactionTemplate tx;private final AutomationAudit audit;
    private final JsonMapper json=JsonMapper.builder().build();private final DocxInspector inspector=new DocxInspector();
    public ReferenceMappingImporter(JdbcTemplate db,PlatformTransactionManager manager){this.db=db;tx=new TransactionTemplate(manager);audit=new AutomationAudit(db);}
    @SuppressWarnings("unchecked") private List<Map<String,Object>> list(Map<String,Object> m,String key){return (List<Map<String,Object>>)m.getOrDefault(key,List.of());}
    @SuppressWarnings("unchecked") private Map<String,Object> map(Object x){return (Map<String,Object>)x;}
    private String str(Object x){return Objects.toString(x,"");}
    private String encode(Object x){return json.writeValueAsString(x);}
    public Map<String,Object> run(String actor,String manifest,boolean apply){
        var plan=json.readValue(manifest,new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});
        String digest=DocxInspector.hash(manifest.getBytes(StandardCharsets.UTF_8));
        return tx.execute(status->execute(actor,plan,digest,apply));
    }
    private Map<String,Object> execute(String actor,Map<String,Object> plan,String digest,boolean apply){
        int allowed=db.queryForObject("SELECT COUNT(*) FROM users u WHERE u.user_id=? AND u.is_active=TRUE AND u.invitation_pending=FALSE AND u.must_change_password=FALSE AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN') AND EXISTS(SELECT 1 FROM system_menus m WHERE m.menu_id='document-mappings' AND m.is_active=TRUE)",Integer.class,actor);
        if(allowed!=1)throw new IllegalArgumentException("운영 시스템 관리자와 문서 매핑 쓰기 권한이 필요합니다.");
        var templates=db.queryForList("SELECT * FROM bda_document_template WHERE document_type='METHOD_VALIDATION_PROTOCOL' AND sha256=?"+(apply?" FOR UPDATE":""),plan.get("templateHash"));
        if(templates.size()!=1)throw new IllegalArgumentException("원본 해시가 일치하는 MVP 양식 버전 한 개가 필요합니다.");var template=templates.get(0);String tid=(String)template.get("template_id");
        if(!"DRAFT".equals(template.get("status"))||!"CLEARED".equals(template.get("inspection_status")))throw new IllegalArgumentException("검사 통과한 초안 양식만 매핑 후보를 추가할 수 있습니다.");
        var prior=db.queryForList("SELECT batch_id,manifest_sha256 FROM bda_mapping_batch WHERE template_id=? AND profile_code=?",tid,plan.get("profile"));
        if(!prior.isEmpty()){
            if(!digest.equals(prior.get(0).get("manifest_sha256")))throw new IllegalArgumentException("같은 프로파일의 근거가 달라졌습니다. 새 프로파일로 등록하세요.");
            return Map.of("applied",false,"idempotent",true,"batchId",prior.get(0).get("batch_id"));
        }
        var original=db.queryForMap("SELECT content FROM bda_storage_object WHERE object_id=?",template.get("storage_object_id"));byte[] bytes=(byte[])original.get("content");
        if(!DocxInspector.hash(bytes).equals(plan.get("templateHash")))throw new IllegalStateException("보존 원본 해시가 다릅니다.");inspector.inspect(bytes);
        var parts=parts(bytes);var targets=new ArrayList<Map<String,Object>>();
        for(var mapping:list(plan,"mappings"))targets.add(resolve(tid,map(mapping.get("target")),parts));
        var sourceBytes=new LinkedHashMap<String,byte[]>();
        for(var source:list(plan,"sources")){
            String hash=str(source.get("sha256"));if(sourceBytes.containsKey(hash))continue;
            var saved=db.queryForList("SELECT content FROM bda_storage_object WHERE sha256=? AND byte_size=?",hash,((Number)source.get("bytes")).longValue());
            byte[] content;try{content=saved.isEmpty()?Files.readAllBytes(Path.of(str(source.get("path")))):(byte[])saved.get(0).get("content");}catch(IOException e){throw new IllegalArgumentException("근거 파일을 읽을 수 없습니다: "+source.get("name"));}
            if(content.length>16*1024*1024||!DocxInspector.hash(content).equals(hash))throw new IllegalArgumentException("근거 파일 해시가 다릅니다: "+source.get("name"));sourceBytes.put(hash,content);
        }
        for(var field:list(plan,"fields")){
            var existing=db.queryForList("SELECT authority_type,authority_path,value_type FROM bda_field_definition WHERE field_key=?",field.get("key"));
            if(!existing.isEmpty()&&(!Objects.equals(existing.get(0).get("authority_type"),field.get("authority"))||!Objects.equals(existing.get(0).get("authority_path"),field.get("path"))||!Objects.equals(existing.get(0).get("value_type"),field.get("type"))))throw new IllegalArgumentException("기존 항목의 권위 원천·형식과 다릅니다: "+field.get("key"));
        }
        if(!apply)return Map.of("applied",false,"templateId",tid,"fields",list(plan,"fields").size(),"mappings",targets.size(),"uniqueSources",sourceBytes.size(),"issues",list(plan,"issues").size());
        String batch=FoundationService.id();var sourceIds=new HashMap<String,String>();var byHash=new HashMap<String,String>();
        for(var source:list(plan,"sources")){
            String hash=str(source.get("sha256")),sid=byHash.get(hash);
            if(sid==null){
                var objects=db.queryForList("SELECT object_id FROM bda_storage_object WHERE sha256=? AND byte_size=?",hash,sourceBytes.get(hash).length);String object;
                if(objects.isEmpty()){object=FoundationService.id();db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",object,sourceBytes.get(hash),hash,sourceBytes.get(hash).length);}else object=str(objects.get(0).get("object_id"));
                var sources=db.queryForList("SELECT source_id FROM bda_mapping_source WHERE template_id=? AND sha256=?",tid,hash);
                if(sources.isEmpty()){sid=FoundationService.id();var aliases=list(plan,"sources").stream().filter(s->hash.equals(s.get("sha256"))).map(s->Map.of("key",s.get("key"),"path",s.get("path"))).toList();db.update("INSERT INTO bda_mapping_source(source_id,template_id,source_key,source_role,file_name,sha256,storage_object_id,metadata_json,created_by) VALUES(?,?,?,?,?,?,?,?,?)",sid,tid,source.get("key"),source.get("role"),source.get("name"),hash,object,encode(Map.of("aliases",aliases,"bytes",sourceBytes.get(hash).length,"valuesApplied",false)),actor);}else sid=str(sources.get(0).get("source_id"));byHash.put(hash,sid);
            }sourceIds.put(str(source.get("key")),sid);
        }
        int newFields=0;for(var field:list(plan,"fields"))if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=?",Integer.class,field.get("key"))==0){db.update("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,na_allowed,field_definition_id,immutable_allocation_key) VALUES(?,?,?,?,?,?,TRUE,?,?)",field.get("key"),field.get("label"),field.get("type"),field.get("authority"),field.get("path"),"STUDY_FIELD".equals(field.get("authority")),StableFieldIdentity.id(field.get("key").toString()),StableFieldIdentity.allocation(field.get("key").toString()));newFields++;}
        new StableFieldCatalog(db,null,null).freeze();
        var coverage=new ArrayList<Map<String,Object>>();var sections=db.queryForList("SELECT section_id,section_key,scope,display_number,title FROM bda_template_section WHERE template_id=? ORDER BY sort_order",tid);
        for(var section:sections){String id=str(section.get("section_id"));long count=targets.stream().filter(t->id.equals(t.get("section_id"))).count();section.put("reference_mapping_count",count);section.put("classification",count>0?"PARAMETERIZED_REVIEW":"FIXED_TEMPLATE_OR_APPLICABILITY_REVIEW");coverage.add(section);}
        db.update("INSERT INTO bda_mapping_batch(batch_id,template_id,profile_code,manifest_sha256,issues_json,coverage_json,created_by) VALUES(?,?,?,?,?,?,?)",batch,tid,plan.get("profile"),digest,encode(plan.get("issues")),encode(coverage),actor);
        int newBindings=0,newLinks=0,evidence=0;var affected=new LinkedHashSet<String>();int index=0;
        for(var mapping:list(plan,"mappings")){
            var target=targets.get(index++);String section=str(target.get("section_id")),block=str(target.get("block_id"));affected.add(section);
            if(block.isBlank()){
                String key=target.get("section_key")+".BLK.REFERENCE_HEADING";var existing=db.queryForList("SELECT block_id FROM bda_template_block WHERE section_id=? AND block_key=?",section,key);
                if(existing.isEmpty()){block=FoundationService.id();db.update("INSERT INTO bda_template_block(block_id,section_id,block_key,block_type,sort_order,label,source_locator,source_hash,preview_json) VALUES(?,?,?,'SUBHEADING',-2,?,?,?,?)",block,section,key,"목차 제목 내 공통 항목",target.get("locator"),DocxInspector.hash(str(target.get("text")).getBytes(StandardCharsets.UTF_8)),encode(Map.of("text",target.get("text"),"candidateOnly",true)));}else block=str(existing.get(0).get("block_id"));
            }
            var physical=new TreeMap<>(map(mapping.get("target")));physical.remove("columns");String locator=encode(physical);if(locator.length()>500)throw new IllegalArgumentException("위치 명세 길이 초과");
            String key="REF_MVP_"+DocxInspector.hash((mapping.get("field")+locator).getBytes(StandardCharsets.UTF_8)).substring(0,28);var bindings=db.queryForList("SELECT binding_id FROM bda_template_binding WHERE template_id=? AND binding_key=?",tid,key);String binding;
            if(bindings.isEmpty()){binding=FoundationService.id();db.update("INSERT INTO bda_template_binding(binding_id,template_id,binding_key,target_scope,target_locator_type,target_locator,entity_path,binding_type,format_code,validation_rule,required_when,section_key,section_id,block_id,field_key) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",binding,tid,key,target.get("scope"),physical.containsKey("row")||"REPEAT_ROW".equals(mapping.get("kind"))?"TABLE_ANCHOR":"TEXT_ANCHOR",locator,mapping.get("field"),mapping.get("kind"),"SOURCE_REFERENCE_V1","원본 해시 고정 위치 후보; SDT/책갈피·반복 행·계산 규칙은 별도 검증",mapping.get("condition"),target.get("section_key"),section,block,mapping.get("field"));newBindings++;}else binding=str(bindings.get(0).get("binding_id"));
            if(db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=? AND field_key=?",Integer.class,block,mapping.get("field"))==0){db.update("INSERT INTO bda_template_section_field(link_id,section_id,block_id,field_key) VALUES(?,?,?,?)",FoundationService.id(),section,block,mapping.get("field"));newLinks++;}
            var observations=new ArrayList<>(list(mapping,"evidence"));observations.add(Map.of("source","template","locator",locator,"value",Map.of("templateText",target.get("text"),"target",mapping.get("target")),"state","TARGET_REFERENCE","note","해당 원본 버전의 물리 위치. 자동 출력·업무 승인을 의미하지 않음"));
            for(var observation:observations){String value=encode(observation.get("value"));if(value.getBytes(StandardCharsets.UTF_8).length>60000)throw new IllegalArgumentException("근거 값 길이 초과");db.update("INSERT INTO bda_mapping_evidence(evidence_id,batch_id,binding_id,source_id,source_locator,observed_json,review_state,note) VALUES(?,?,?,?,?,?,?,?)",FoundationService.id(),batch,binding,sourceIds.get(str(observation.get("source"))),observation.get("locator"),value,observation.get("state"),observation.get("note"));evidence++;}
        }
        db.update("UPDATE bda_document_template SET outline_revision=outline_revision+1,row_revision=row_revision+1 WHERE template_id=?",tid);
        for(String section:affected){db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_at=NULL,confirmed_by=NULL,row_revision=row_revision+1 WHERE section_id=? AND document_id IN (SELECT document_id FROM bda_study_document WHERE status='DRAFT')",section);var s=db.queryForMap("SELECT section_key FROM bda_template_section WHERE section_id=?",section);audit.record(actor,"REFERENCE_MAPPING_IMPORT",tid,null,null,str(s.get("section_key")),"",Map.of("batch",false),Map.of("batch",batch,"profile",plan.get("profile"),"status","PROPOSED","sourceValuesApplied",false),"신규저장",List.of());}
        db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE template_id=? AND status='DRAFT'",tid);
        return Map.of("applied",true,"batchId",batch,"templateId",tid,"newFields",newFields,"newBindings",newBindings,"newLinks",newLinks,"evidenceRows",evidence,"uniqueSources",sourceBytes.size(),"sections",coverage.size());
    }
    private Map<String,byte[]> parts(byte[] bytes){var result=new HashMap<String,byte[]>();try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){for(ZipEntry e;(e=zip.getNextEntry())!=null;)if(!e.isDirectory())result.put(e.getName(),zip.readAllBytes());}catch(IOException e){throw new IllegalArgumentException(e);}return result;}
    private List<Element> children(Element parent,String name){var result=new ArrayList<Element>();for(Node n=parent.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element e&&(name==null||e.getLocalName().equals(name)))result.add(e);return result;}
    private String text(Element e){var list=e.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","t");var s=new StringBuilder();for(int i=0;i<list.getLength();i++)s.append(list.item(i).getTextContent());return s.toString().trim();}
    private Map<String,Object> resolve(String template,Map<String,Object> target,Map<String,byte[]> parts){
        String part=str(target.get("part"));if(!part.matches("word/(document|header[0-9]+|footer[0-9]+)\\.xml")||!parts.containsKey(part))throw new IllegalArgumentException("허용되지 않은 Word 부품");
        Element root=inspector.parse(parts.get(part)).getDocumentElement(),parent=part.equals("word/document.xml")?(Element)root.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","body").item(0):root;
        int number=((Number)target.getOrDefault("body",target.get("node"))).intValue();var nodes=children(parent,null);if(number<0||number>=nodes.size())throw new IllegalArgumentException("Word 위치 범위 초과: "+target);
        Element element=nodes.get(number);String locator=part+"#body/"+number;
        if(!part.equals("word/document.xml")){int ordinal=0;for(int i=0;i<number;i++)if(!text(nodes.get(i)).isBlank()||nodes.get(i).getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","drawing").getLength()>0)ordinal++;locator=part+"#node/"+ordinal;}
        if(target.containsKey("row")){var rows=children(element,"tr");int r=((Number)target.get("row")).intValue()-1,c=((Number)target.get("cell")).intValue()-1;if(r<0||r>=rows.size())throw new IllegalArgumentException("표 행 범위 초과");var cells=children(rows.get(r),"tc");if(c<0||c>=cells.size())throw new IllegalArgumentException("표 셀 범위 초과");element=cells.get(c);}
        String text=text(element);if(target.containsKey("token")&&!text.toLowerCase(Locale.ROOT).contains(str(target.get("token")).toLowerCase(Locale.ROOT)))throw new IllegalArgumentException("원본 토큰 불일치: "+target);
        var found=db.queryForList("SELECT b.block_id,s.section_id,s.section_key,s.scope FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND b.source_locator=?",template,locator);
        var row=found.isEmpty()?db.queryForMap("SELECT '' block_id,section_id,section_key,scope FROM bda_template_section WHERE template_id=? AND source_locator=?",template,locator):found.get(0);row.put("locator",locator);row.put("text",text);return row;
    }
}

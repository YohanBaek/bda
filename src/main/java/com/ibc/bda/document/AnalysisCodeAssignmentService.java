package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** PROJECT/SINGLE official assignments; trials and manual document fields stay independent. */
@Service
public class AnalysisCodeAssignmentService {
    private final JdbcTemplate db;private final FoundationService foundation;private final DocumentService documents;
    private final AnalysisCodeReadModel read;private final AutomationAudit audit;private final FieldImpactService impact;
    private final JsonMapper json=JsonMapper.builder().build();
    public AnalysisCodeAssignmentService(JdbcTemplate db,FoundationService foundation,DocumentService documents,AnalysisCodeReadModel read,AutomationAudit audit,FieldImpactService impact){this.db=db;this.foundation=foundation;this.documents=documents;this.read=read;this.audit=audit;this.impact=impact;}
    /** Project registration/editing owns these selections; there is no separate apply step for the writer. */
    public Map<String,Object> projectEditor(String actor,String study) {
        foundation.require(actor,"studies","VIEW");if(!study.isBlank())documents.study(actor,study);
        var current=study.isBlank()?Map.<String,Object>of():latest(study);
        var saved=new HashMap<String,Map<String,Object>>();for(var s:read.selections(current))saved.put(str(s.get("groupId")),s);
        var groups=db.queryForList("SELECT * FROM bda_analysis_code_group WHERE state='ACTIVE' AND test_only=FALSE AND scope_policy='PROJECT' AND selection_mode='SINGLE' AND field_key IS NOT NULL AND field_key<>'method.validation_type' AND group_key NOT IN ('SPECIES','MATRIX') ORDER BY name_ko,group_key");
        for(var g:groups){
            var selected=saved.getOrDefault(str(g.get("group_id")),Map.of("state","UNSET","revisionId","","naReason",""));g.put("saved",selected);
            var choices=db.queryForList("SELECT r.item_revision_id,r.label_ko,r.output_en,r.revision_no FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id WHERE i.group_id=? AND i.state='ACTIVE' ORDER BY i.sort_order,i.item_key",g.get("group_id"));
            String old=str(selected.get("revisionId"));
            if(!old.isBlank()&&choices.stream().noneMatch(r->old.equals(r.get("item_revision_id"))))choices.addAll(db.queryForList("SELECT item_revision_id,label_ko,output_en,revision_no FROM bda_analysis_code_item_revision WHERE item_revision_id=?",old));
            g.put("choices",choices);
        }
        return Map.of("groups",groups,"revision",current.getOrDefault("revision",0));
    }
    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void saveFromProject(String actor,String study,Map<String,String> form,String reason) {
        if(!DocumentService.checked(form,"analysisConditionsSubmitted"))return;
        var input=new HashMap<>(form);input.put("revision",form.getOrDefault("analysisRevision","0"));input.put("reason",reason);
        save(actor,study,input);
        for(String document:db.queryForList("SELECT document_id FROM bda_study_document WHERE study_id=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT+" AND deleted_at IS NULL ORDER BY document_id",String.class,study))inheritLatest(actor,document,reason);
    }
    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void inheritLatest(String actor,String document,String reason) {
        var d=documents.document(actor,document);var set=latest(str(d.get("study_id")));if(set.isEmpty())return;
        apply(actor,document,Map.of("assignmentSetId",str(set.get("assignmentSetId")),"revision",str(d.get("draft_revision")),"reason",reason));
    }
    private static String str(Object value){return Objects.toString(value,"");}
    public Map<String,Object> model(String actor,String study){
        var result=new LinkedHashMap<String,Object>();result.put("study",documents.study(actor,study));var latest=latest(study);result.put("current",latest);var saved=new HashMap<String,Map<String,Object>>();for(var s:read.selections(latest))saved.put((String)s.get("groupId"),s);
        var groups=db.queryForList("SELECT * FROM bda_analysis_code_group WHERE state='ACTIVE' AND test_only=FALSE AND scope_policy='PROJECT' AND selection_mode='SINGLE' AND field_key IS NOT NULL ORDER BY group_key");
        for(var g:groups){g.put("choices",db.queryForList("SELECT r.*,i.item_key FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id WHERE i.group_id=? AND i.state='ACTIVE' ORDER BY i.sort_order,i.item_key",g.get("group_id")));g.put("saved",saved.getOrDefault(g.get("group_id"),Map.of("state","UNSET","revisionId","","naReason","")));}
        for(var g:groups){var current=saved.get(g.get("group_id"));g.put("code_changed",current!=null&&"VALUE".equals(current.get("state"))&&db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_item WHERE item_id=? AND current_revision_id<>?",Integer.class,current.get("itemId"),current.get("revisionId"))>0);}
        result.put("groups",groups);result.put("history",db.queryForList("SELECT assignment_set_id,assignment_revision,sha256,created_by,created_at,reason FROM bda_analysis_assignment_set WHERE study_id=? ORDER BY assignment_revision DESC LIMIT 30",study));var docs=db.queryForList("SELECT document_id,protocol_no,status,draft_revision,analysis_assignment_set_id FROM bda_study_document WHERE study_id=? ORDER BY created_at",study);for(var d:docs)d.put("first_analysis_apply",firstApply((String)d.get("document_id")));result.put("documents",docs);return result;
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public String save(String actor,String study,Map<String,String> form){
        foundation.require(actor,"studies","WRITE");documents.study(actor,study);lockStudy(study);var old=latest(study);long version=old.isEmpty()?0:((Number)old.get("revision")).longValue();if(version!=DocumentService.revision(form))AnalysisCodeIntegrity.conflict("다른 분석 조건이 저장되었습니다. 새로고침 후 다시 시도하세요.");
        var previous=new LinkedHashMap<String,Map<String,Object>>();for(var s:read.selections(old))previous.put((String)s.get("groupId"),s);
        // Group locks also serialize review/retirement against selection. Never trust submitted labels or output text.
        var groups=db.queryForList("SELECT * FROM bda_analysis_code_group WHERE scope_policy='PROJECT' AND selection_mode='SINGLE' AND field_key IS NOT NULL ORDER BY group_id FOR UPDATE");
        if(documents.study(actor,study).get("project17_id")!=null){for(var g:groups)if(Set.of("SPECIES","MATRIX").contains(g.get("group_key"))&&form.containsKey(g.get("group_id")+"Revision")&&!form.get(g.get("group_id")+"Revision").isBlank())bad("종과 매질은 최초 과제 등록에서 선택합니다.");groups=groups.stream().filter(g->!Set.of("SPECIES","MATRIX").contains(g.get("group_key"))).toList();}
        var selections=new ArrayList<Map<String,Object>>();for(var g:groups){String id=(String)g.get("group_id"),state=form.getOrDefault(id+"State",previous.containsKey(id)?(String)previous.get(id).get("state"):"UNSET"),revision=form.getOrDefault(id+"Revision",previous.containsKey(id)?(String)previous.get(id).get("revisionId"):"");var naForm=new HashMap<>(form);naForm.putIfAbsent(id+"NaReason",previous.containsKey(id)?(String)previous.get(id).get("naReason"):"");String na=DocumentService.optional(naForm,id+"NaReason",500);
            var prior=previous.get(id);if(prior!=null&&prior.get("state").equals(state)&&(!state.equals("VALUE")||prior.get("revisionId").equals(revision))&&(!state.equals("NOT_APPLICABLE")||prior.get("naReason").equals(na))){selections.add(prior);continue;}
            if(!"ACTIVE".equals(g.get("state"))||Boolean.TRUE.equals(g.get("test_only"))){if(prior!=null)bad("사용 종료된 그룹의 기존 선택은 유지하세요.");if(!state.equals("UNSET"))bad("활성 그룹만 선택할 수 있습니다.");continue;}

            var s=new TreeMap<String,Object>();s.put("groupId",id);s.put("groupKey",g.get("group_key"));s.put("groupName",g.get("name_ko"));s.put("fieldKey",g.get("field_key"));s.put("allowNa",g.get("allow_not_applicable"));s.put("groupDefinitionHash",AnalysisCodeIntegrity.group(g));s.put("codePolicy","IMMEDIATE_ACTIVE");s.put("state",state);s.put("revisionId","");s.put("itemId","");s.put("naReason","");s.put("output",Map.of());
            switch(state){
                case "UNSET"->{}
                case "NOT_APPLICABLE"->{if(!Boolean.TRUE.equals(g.get("allow_not_applicable"))||na.isBlank())bad("해당 없음 허용 여부와 사유를 확인하세요.");s.put("naReason",na);}
                case "VALUE"->{var rows=db.queryForList("SELECT r.*,i.item_key,i.current_content_hash FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id WHERE i.group_id=? AND i.state='ACTIVE' AND r.item_revision_id=?",id,revision);if(rows.isEmpty())bad("활성인 현재 코드 개정을 선택하세요.");var r=rows.get(0);if(!AnalysisCodeIntegrity.revision(r).equals(r.get("current_content_hash")))AnalysisCodeIntegrity.conflict("코드 내용 해시가 다릅니다.");LocalDate today=LocalDate.now(ZoneId.of("Asia/Seoul"));if(r.get("valid_from")!=null&&today.isBefore(LocalDate.parse(r.get("valid_from").toString()))||r.get("valid_to")!=null&&today.isAfter(LocalDate.parse(r.get("valid_to").toString())))bad("유효기간 내의 코드를 선택하세요.");
                    var output=new TreeMap<String,Object>();for(String key:List.of("label_ko","label_en","output_ko","output_en","revision_no","content_hash","current_content_hash","item_key","valid_from","valid_to"))output.put(key,Objects.toString(r.get(key),""));output.put("outputKo",r.get("output_ko"));output.put("outputEn",r.get("output_en"));s.put("output",output);s.put("revisionId",revision);s.put("itemId",r.get("item_id"));}
                default->bad("미입력·해당 없음·값 선택 중 하나를 지정하세요.");
            }selections.add(s);
        }
        if(selections.isEmpty())bad("활성 코드 그룹이 없습니다. 코드 관리에서 등록하거나 사용 중지 상태를 확인하세요.");
        selections.sort(Comparator.comparing(s->s.get("groupId").toString()));if(read.selections(old).equals(selections))return (String)old.get("assignmentSetId");
        String id=FoundationService.id(),reason=FoundationService.registrationReason(old.isEmpty(),form.get("reason"));var content=new TreeMap<String,Object>();content.put("schemaVersion",1);content.put("assignmentSetId",id);content.put("studyId",study);content.put("scopeKey","PROJECT:"+study);content.put("selections",selections);String bytes=json.writeValueAsString(content);if(bytes.getBytes(StandardCharsets.UTF_8).length>60000)bad("분석 조건 기록은 60,000바이트 이하로 저장하세요.");
        db.update("INSERT INTO bda_analysis_assignment_set(assignment_set_id,study_id,scope_ref_id,scope_key,assignment_revision,content_json,sha256,previous_set_id,created_by,reason) VALUES(?,?,?,?,?,?,?,?,?,?)",id,study,study,"PROJECT:"+study,version+1,bytes,AnalysisCodeIntegrity.hash(bytes),old.get("assignmentSetId"),actor,reason);
        for(var s:selections)db.update("INSERT INTO bda_analysis_code_assignment(assignment_set_id,group_id,field_key,selection_state,item_id,item_revision_id,na_reason,output_snapshot_json) VALUES(?,?,?,?,?,?,?,?)",id,s.get("groupId"),s.get("fieldKey"),s.get("state"),blank(s.get("itemId")),blank(s.get("revisionId")),s.get("naReason"),json.writeValueAsString(s.get("output")));
        audit.record(actor,"ANALYSIS_PROJECT_ASSIGN",null,null,study,null,"","",old,read.set(id,study),reason,List.of());return id;
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void apply(String actor,String document,Map<String,String> form){
        foundation.require(actor,"studies","WRITE");var d=documents.document(actor,document);String study=(String)d.get("study_id");lockStudy(study);d=documents.document(actor,document);
        if(!DocumentApprovalPolicy.editableDraft(d))bad("편집 가능한 작업본에서 분석 조건을 적용하세요.");if(((Number)d.get("draft_revision")).longValue()!=DocumentService.revision(form))AnalysisCodeIntegrity.conflict("문서 개정이 바뀌었습니다. 새로고침하세요.");
        boolean detach=DocumentService.checked(form,"detach");var latest=latest(study);String target=detach?null:DocumentService.required(form,"assignmentSetId",36);
        if(!detach&&(latest.isEmpty()||!target.equals(latest.get("assignmentSetId"))))AnalysisCodeIntegrity.conflict("과제의 최신 분석 조건을 확인한 후 다시 적용하세요.");
        if(Objects.equals(target,d.get("analysis_assignment_set_id")))return;String reason=FoundationService.registrationReason(firstApply(document)&&!detach,form.get("reason"));
        var before=read.document(document);var fields=new LinkedHashSet<String>();for(var s:read.selections(before))fields.add((String)s.get("fieldKey"));if(!detach)for(var s:read.selections(latest))fields.add((String)s.get("fieldKey"));
        String template=(String)d.get("template_id");db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);var reachable=new LinkedHashSet<String>();for(String field:fields)reachable.addAll(impact.reachable(template,field));
        db.update("UPDATE bda_study_document SET analysis_assignment_set_id=?,draft_revision=draft_revision+1 WHERE document_id=?",target,document);
        var impacts=impact.invalidate(document,template,reachable);audit.record(actor,detach?"ANALYSIS_DOCUMENT_DETACH":"ANALYSIS_DOCUMENT_APPLY",template,document,study,null,"","",before,detach?Map.of("source","EXISTING_MANUAL_VALUES"):read.document(document),reason,impacts);
    }
    public Map<String,Object> latest(String study){var rows=db.queryForList("SELECT assignment_set_id FROM bda_analysis_assignment_set WHERE study_id=? ORDER BY assignment_revision DESC LIMIT 1",study);return rows.isEmpty()?Map.of():read.set((String)rows.get(0).get("assignment_set_id"),study);}
    public String historyJson(String actor,String study,String set){documents.study(actor,study);read.set(set,study);return db.queryForObject("SELECT content_json FROM bda_analysis_assignment_set WHERE assignment_set_id=? AND study_id=?",String.class,set,study);}
    private boolean firstApply(String document){return db.queryForObject("SELECT COUNT(*) FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.document_id=? AND e.action IN ('ANALYSIS_DOCUMENT_APPLY','ANALYSIS_DOCUMENT_DETACH')",Integer.class,document)==0;}
    private void lockStudy(String study){db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);}
    private Object blank(Object value){return value==null||value.toString().isBlank()?null:value;}
    private static void bad(String message){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}

package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** v0.10 immediate-use master. Legacy approval records are retained as historical evidence. */
@Service
public class AnalysisCodeManagementService {
    private static final String CODE_FIELD="value_type='TEXT' AND COALESCE(read_adapter_id,'')<>'STUDY_FIELD_UNIT' AND (authority_type='STUDY_FIELD' OR (authority_type='ANALYSIS_ASSIGNMENT' AND read_adapter_id='ANALYSIS_CODE_OUTPUT' AND physical_source_path='bda_analysis_code_item_revision.output_en'))";
    private final JdbcTemplate db;private final FoundationService foundation;private final AutomationAudit audit;private final FieldImpactService impact;
    private final JsonMapper json=JsonMapper.builder().build();
    public AnalysisCodeManagementService(JdbcTemplate db,FoundationService foundation,AutomationAudit audit,FieldImpactService impact){this.db=db;this.foundation=foundation;this.audit=audit;this.impact=impact;}
    public List<Map<String,Object>> groups(String actor){
        foundation.require(actor,"analysis-codes","VIEW");var groups=db.queryForList("SELECT * FROM bda_analysis_code_group ORDER BY CASE WHEN group_key='UNIT' THEN 0 ELSE 1 END,group_key");
        var paths=new HashMap<String,String>();for(var f:fields(actor))paths.put((String)f.get("field_key"),(String)f.get("display_path"));
        for(var g:groups){g.put("field_display_path",paths.getOrDefault(g.get("field_key"),"단위 정의"));g.put("items",db.queryForList("SELECT i.item_key,i.state item_state,i.row_revision item_row_revision,i.updated_by,i.updated_at,i.status item_status,i.approved_revision_id,r.*,COALESCE(w.status,r.status) review_status,COALESCE(w.row_revision,0) review_revision,w.submitted_by,w.approved_by reviewer,w.approved_at reviewed_at FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id LEFT JOIN bda_analysis_revision_review w ON w.item_revision_id=r.item_revision_id WHERE i.group_id=? ORDER BY i.sort_order,i.item_key",g.get("group_id")));
            g.put("changes",db.queryForList("SELECT e.action,e.actor_id,e.recorded_at,e.reason,c.before_hash,c.after_hash FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.block_key=? ORDER BY e.recorded_at DESC LIMIT 50","CODE_GROUP:"+g.get("group_id")));
            g.put("history",db.queryForList("SELECT e.*,a.reason FROM bda_analysis_review_event e JOIN bda_audit_change c ON c.change_id=e.change_id JOIN ba_audit_events a ON a.event_id=c.event_id WHERE e.group_id=? ORDER BY e.recorded_at DESC,e.review_event_id DESC LIMIT 30",g.get("group_id")));
            g.put("revisions",db.queryForList("SELECT i.item_key,r.*,COALESCE(w.status,r.status) review_status FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_id=i.item_id LEFT JOIN bda_analysis_revision_review w ON w.item_revision_id=r.item_revision_id WHERE i.group_id=? ORDER BY i.item_key,r.revision_no DESC",g.get("group_id")));
            g.put("usage",db.queryForList("SELECT u.*,t.form_no,s.title,s.display_number FROM vw_bda_analysis_code_usage u JOIN bda_document_template t ON t.template_id=u.template_id LEFT JOIN bda_template_section s ON s.section_id=u.section_id WHERE u.group_id=? ORDER BY t.form_no,s.sort_order",g.get("group_id")));
            @SuppressWarnings("unchecked") var items=(List<Map<String,Object>>)g.get("items");for(var i:items){var uses=usage().item(i.get("item_id").toString());i.put("similar_names",db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_item x JOIN bda_analysis_code_item_revision r ON r.item_revision_id=x.current_revision_id WHERE x.group_id=? AND x.item_id<>? AND x.state<>'DELETED' AND (r.label_ko=? OR LOWER(r.label_en)=LOWER(?))",Integer.class,g.get("group_id"),i.get("item_id"),i.get("label_ko"),i.get("label_en")));i.put("uses",uses);i.put("usage_count",uses.size());i.put("affected_studies",usage().studies(i.get("item_id").toString()));}g.put("in_use","UNIT".equals(g.get("group_key"))||usage().groupUsed(g.get("group_id").toString()));
        }return groups;
    }
    public List<Map<String,Object>> fields(String actor){foundation.require(actor,"analysis-codes","VIEW");var rows=db.queryForList("SELECT * FROM bda_field_definition WHERE "+CODE_FIELD+" ORDER BY label,field_key");var ui=new DocumentUi();for(var row:rows)row.put("display_path",ui.fieldPath(row)+" · "+row.get("field_key"));return rows;}
    public boolean canApprove(String actor){return false;}
    public boolean systemAdministrator(String actor){return foundation.roles(actor).contains("SYSTEM_ADMIN");}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public String saveGroup(String actor,Map<String,String> form){
        foundation.require(actor,"analysis-codes","WRITE");String id=form.getOrDefault("groupId","");boolean creating=id.isBlank();Map<String,Object> before=creating?Map.of():lockGroup(id);
        if(!creating){expect(before,"row_revision",form);if("DELETED".equals(before.get("state"))||"UNIT".equals(before.get("group_key")))bad("삭제된 그룹 또는 전용 단위 그룹입니다.");}
        String key=DocumentService.required(form,"groupKey",40);if(creating&&!key.matches("[a-z][a-z0-9_]{1,39}")||key.equalsIgnoreCase("UNIT"))bad("새 그룹 코드는 영문 소문자·숫자·밑줄을 사용하세요. UNIT는 전용 화면에서 관리합니다.");
        String field=DocumentService.required(form,"fieldKey",100),name=DocumentService.required(form,"nameKo",100);boolean na=DocumentService.checked(form,"allowNa");
        if(!creating&&(!key.equals(before.get("group_key"))||!field.equals(before.get("field_key"))))bad("등록된 그룹 코드와 연결 원천은 변경할 수 없습니다. 별도 그룹으로 등록하세요.");
        if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=? AND "+CODE_FIELD,Integer.class,field)!=1)bad("문자 입력 항목 또는 검증된 분석 조건 출력 항목을 선택하세요.");
        if(db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_group WHERE (group_key=? OR field_key=?) AND group_id<>?",Integer.class,key,field,id)>0)AnalysisCodeIntegrity.conflict("그룹 코드 또는 연결 항목이 이미 사용 중입니다.");
        String reason=FoundationService.registrationReason(creating,form.get("reason"));
        if(creating){id=FoundationService.id();db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,field_key,allow_not_applicable,source_hash,created_by,last_edited_by,test_only,state) VALUES(?,?,?,?,?,?,?,?,FALSE,'ACTIVE')",id,key,name,field,na,AnalysisCodeIntegrity.hash(key+":"+field),actor,actor);}
        else db.update("UPDATE bda_analysis_code_group SET group_key=?,name_ko=?,field_key=?,allow_not_applicable=?,last_edited_by=?,row_revision=row_revision+1,review_hash=NULL WHERE group_id=?",key,name,field,na,actor,id);
        record(actor,"ANALYSIS_GROUP_SAVE",id,null,before,lockGroup(id),reason);return id;
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public String saveItem(String actor,Map<String,String> form){
        foundation.require(actor,"analysis-codes","WRITE");String group=DocumentService.required(form,"groupId",36);var g=lockGroup(group);
        if("UNIT".equals(g.get("group_key"))||"DELETED".equals(g.get("state")))bad("이 그룹의 내용은 여기서 등록할 수 없습니다.");
        String item=form.getOrDefault("itemId","");boolean creating=item.isBlank();Map<String,Object> before=Map.of();
        if(!creating){var i=item(item);if(!group.equals(i.get("group_id")))bad("다른 그룹의 코드입니다.");if(!Objects.equals(i.get("current_revision_id"),form.get("currentRevisionId")))AnalysisCodeIntegrity.conflict("다른 코드 개정이 저장되었습니다. 새로고침하세요.");before=revision((String)i.get("current_revision_id"));if("DELETED".equals(i.get("state")))bad("삭제된 코드는 수정할 수 없습니다.");long affected=usage().studies(item);if(!usage().item(item).isEmpty()&&(!DocumentService.checked(form,"impactConfirmed")||!Long.toString(affected).equals(form.get("expectedAffectedStudies"))))bad("사용처와 영향 과제 수를 확인한 뒤 변경 사유를 입력하세요.");}
        String key=DocumentService.required(form,"itemKey",50);if(creating&&!key.matches("[a-z0-9][a-z0-9_]{0,49}"))bad("새 코드는 영문 소문자·숫자·밑줄을 사용하세요.");
        if(!creating&&!key.equals(item(item).get("item_key")))bad("기존 코드는 변경할 수 없습니다.");
        if(creating&&db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_item WHERE group_id=? AND item_key=?",Integer.class,group,key)>0)AnalysisCodeIntegrity.conflict("이미 등록된 코드입니다.");
        String ko=DocumentService.required(form,"labelKo",150),en=DocumentService.required(form,"labelEn",150),outKo=DocumentService.required(form,"outputKo",300),outEn=DocumentService.required(form,"outputEn",300);
        LocalDate from=DocumentService.date(form,"validFrom"),to=DocumentService.date(form,"validTo");if(from!=null&&to!=null&&from.isAfter(to))bad("유효 종료일은 시작일 이후여야 합니다.");
        String reason=FoundationService.registrationReason(creating,form.get("reason"));int number=creating?1:db.queryForObject("SELECT MAX(revision_no)+1 FROM bda_analysis_code_item_revision WHERE item_id=?",Integer.class,item);
        if(creating){item=FoundationService.id();db.update("INSERT INTO bda_analysis_code_item(item_id,group_id,item_key) VALUES(?,?,?)",item,group,key);}
        String id=FoundationService.id(),hash=AnalysisCodeIntegrity.hash(json.writeValueAsString(new TreeMap<>(Map.of("ko",ko,"en",en,"outputKo",outKo,"outputEn",outEn,"from",Objects.toString(from,""),"to",Objects.toString(to,"")))));
        db.update("INSERT INTO bda_analysis_code_item_revision(item_revision_id,item_id,revision_no,label_ko,label_en,output_ko,output_en,valid_from,valid_to,content_hash,reason,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",id,item,number,ko,en,outKo,outEn,from,to,hash,reason,actor);
        db.update("UPDATE bda_analysis_code_item SET current_revision_id=?,current_content_hash=?,row_revision=row_revision+1,updated_by=?,updated_at=CURRENT_TIMESTAMP WHERE item_id=?",id,AnalysisCodeIntegrity.revision(revision(id)),actor,item);

        record(actor,"ANALYSIS_ITEM_REVISION",group,id,before,revision(id),reason);return id;
    }
    public static class CodeInUse extends ResponseStatusException {public CodeInUse(){super(HttpStatus.CONFLICT,"CODE_IN_USE: 사용 이력이 있는 코드는 삭제할 수 없습니다. 사용 중지를 이용하세요.");}}
    private AnalysisCodeUsage usage(){return new AnalysisCodeUsage(db);}
    @Transactional(noRollbackFor=CodeInUse.class,isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void itemState(String actor,String id,Map<String,String> form){
        foundation.require(actor,"analysis-codes","WRITE");var initial=item(id);String group=(String)initial.get("group_id");lockGroup(group);var before=item(id);expect(before,"row_revision",form);String action=DocumentService.required(form,"action",20),reason=FoundationService.text(form.get("reason"),300,"변경 사유");
        if("DELETED".equals(before.get("state")))bad("삭제된 코드는 복원하거나 수정할 수 없습니다.");String target=switch(action){case "activate"->"ACTIVE";case "deactivate"->"INACTIVE";case "delete"->"DELETED";default->throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"코드 동작을 확인하세요.");};
        if(action.equals("delete")){foundation.require(actor,"analysis-codes","DELETE");var uses=usage().item(id);if(!uses.isEmpty()){record(actor,"ANALYSIS_CODE_DELETE_REJECTED",group,null,Map.of("itemId",id),Map.of("useCount",uses.size(),"uses",uses.stream().limit(30).toList()),reason);throw new CodeInUse();}}
        if(Objects.equals(target,before.get("state")))return;
        if("DELETED".equals(lockGroup(group).get("state")))bad("삭제된 그룹입니다.");
        db.update("UPDATE bda_analysis_code_item SET state=?,row_revision=row_revision+1,updated_by=?,updated_at=CURRENT_TIMESTAMP,deleted_by=?,deleted_at=CASE WHEN ?='DELETED' THEN CURRENT_TIMESTAMP ELSE deleted_at END WHERE item_id=?",target,actor,action.equals("delete")?actor:null,target,id);
        var units=db.queryForList("SELECT * FROM bda_unit WHERE analysis_item_revision_id=?",before.get("current_revision_id"));var impacts=new ArrayList<Map<String,Object>>();if(!units.isEmpty()){db.update("UPDATE bda_unit SET is_active=? WHERE analysis_item_revision_id=?",target.equals("ACTIVE"),before.get("current_revision_id"));impacts.addAll(impact.invalidateUnit((String)units.get(0).get("unit_code")));}
        audit.record(actor,"ANALYSIS_CODE_"+action.toUpperCase(Locale.ROOT),null,null,null,"","CODE_GROUP:"+group,before,item(id),reason,impacts);
    }
    @Transactional(noRollbackFor=CodeInUse.class,isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void groupState(String actor,String id,Map<String,String> form){foundation.require(actor,"analysis-codes","WRITE");var before=lockGroup(id);expect(before,"row_revision",form);if("DELETED".equals(before.get("state")))bad("삭제된 그룹은 복원할 수 없습니다.");String action=DocumentService.required(form,"action",20),reason=FoundationService.text(form.get("reason"),300,"변경 사유"),target=switch(action){case "activate"->"ACTIVE";case "deactivate"->"INACTIVE";case "delete"->"DELETED";default->throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"그룹 동작을 확인하세요.");};
        if(action.equals("activate")&&Boolean.TRUE.equals(before.get("test_only"))&&!DocumentService.checked(form,"seedConfirmed"))bad("미확인 예시 후보임을 확인하고 활성화하세요.");if(action.equals("delete")){foundation.require(actor,"analysis-codes","DELETE");if("UNIT".equals(before.get("group_key"))||usage().groupUsed(id)){record(actor,"ANALYSIS_GROUP_DELETE_REJECTED",id,null,before,Map.of("inUse",true),reason);throw new CodeInUse();}db.update("UPDATE bda_analysis_code_item SET state='DELETED',deleted_by=?,deleted_at=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE group_id=? AND state<>'DELETED'",actor,id);}
        db.update("UPDATE bda_analysis_code_group SET state=?,test_only=FALSE,last_edited_by=?,row_revision=row_revision+1,deleted_by=?,deleted_at=CASE WHEN ?='DELETED' THEN CURRENT_TIMESTAMP ELSE deleted_at END WHERE group_id=?",target,actor,action.equals("delete")?actor:null,target,id);record(actor,"ANALYSIS_GROUP_"+action.toUpperCase(Locale.ROOT),id,null,before,lockGroup(id),reason);
    }
    public List<Map<String,Object>> uses(String actor,String item){foundation.require(actor,"analysis-codes","VIEW");item(item);return usage().item(item);}
    public void groupTransition(String actor,String id,Map<String,String> form){foundation.require(actor,"analysis-codes","WRITE");throw new ResponseStatusException(HttpStatus.GONE,"v0.10부터 코드 승인 절차가 제거되었습니다. 등록·변경 즉시 사용하며 사용 중지로 관리합니다.");}
    public void revisionTransition(String actor,String id,Map<String,String> form){groupTransition(actor,id,form);}
    private Map<String,Object> lockGroup(String id){return one("SELECT * FROM bda_analysis_code_group WHERE group_id=? FOR UPDATE",id);}
    private Map<String,Object> item(String id){return one("SELECT * FROM bda_analysis_code_item WHERE item_id=?",id);}
    private Map<String,Object> revision(String id){return one("SELECT * FROM bda_analysis_code_item_revision WHERE item_revision_id=?",id);}
    private Map<String,Object> one(String sql,String id){return db.queryForList(sql,id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"코드 또는 그룹을 찾을 수 없습니다."));}
    private void expect(Map<String,Object> row,String key,Map<String,String> form){if(((Number)row.get(key)).longValue()!=DocumentService.revision(form))AnalysisCodeIntegrity.conflict("다른 변경이 반영되었습니다. 새로고침 후 다시 시도하세요.");}
    private String record(String actor,String action,String group,String revision,Object before,Object after,String reason){return audit.record(actor,action,null,null,null,"","CODE_GROUP:"+group,before,Map.of("groupId",group,"revisionId",Objects.toString(revision,""),"data",after),reason,List.of());}
    private static void bad(String message){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}

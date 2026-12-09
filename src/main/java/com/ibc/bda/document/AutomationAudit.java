package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.ibc.bda.foundation.FoundationService;
import tools.jackson.databind.json.JsonMapper;

/** One actual change, many affected locations; all writes join the business transaction. */
@Component
public class AutomationAudit {
    private static final Object REQUEST_KEY=new Object();
    private final JdbcTemplate db;private final JsonMapper json=JsonMapper.builder().build();
    public AutomationAudit(JdbcTemplate db){this.db=db;}
    public record FieldChange(String fieldKey,String fieldId,String sectionKey,String blockKey,Object before,Object after,List<Map<String,Object>> impacts){}
    /** A user save is one header, with one immutable detail for each field that actually changed. */
    public String recordFields(String actor,String template,String document,String study,String reason,List<FieldChange> changes){return recordFields("RICH_TEXT_FIELD_SAVE","복합 문안 저장; 변경 항목="+changes.size(),actor,template,document,study,reason,changes);}
    public String recordFields(String action,String summary,String actor,String template,String document,String study,String reason,List<FieldChange> changes){
        if(!TransactionSynchronizationManager.isActualTransactionActive()||changes.isEmpty())throw new IllegalStateException("변경 항목과 업무 트랜잭션이 필요합니다.");
        String event=FoundationService.id(),request=requestId();String roles=String.join(",",db.queryForList("SELECT role_code FROM user_system_roles WHERE user_id=? ORDER BY role_code",String.class,actor));
        db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,'STUDY_DOCUMENT',?,?,?)",event,actor,action,document,summary,FoundationService.text(reason,300,"변경 사유"));
        for(var field:changes){
            String a=json.writeValueAsString(field.before()),b=json.writeValueAsString(field.after()),change=FoundationService.id();
            if(a.getBytes(StandardCharsets.UTF_8).length>2_000_000||b.getBytes(StandardCharsets.UTF_8).length>2_000_000)throw new IllegalArgumentException("문안 감사 기록 크기 한도를 초과했습니다.");
            db.update("INSERT INTO bda_audit_change(change_id,event_id,document_id,template_id,study_id,field_key,field_definition_id,section_key,block_key,before_json,after_json,before_hash,after_hash,actor_roles,request_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",change,event,document,template,study,field.fieldKey(),field.fieldId(),field.sectionKey(),field.blockKey(),a,b,hash(a),hash(b),roles,request);
            var seen=new HashSet<String>();for(var i:field.impacts()){String key=i.get("field_key")+":"+i.get("section_id")+":"+i.get("block_id");if(i.get("field_key")!=null&&i.get("block_id")!=null&&seen.add(key))db.update("INSERT INTO bda_audit_impact(change_id,field_key,section_id,block_id) VALUES(?,?,?,?)",change,i.get("field_key"),i.get("section_id"),i.get("block_id"));}
        }
        return event;
    }
    public String record(String actor,String action,String template,String document,String field,String section,String block,Object before,Object after,String reason,List<Map<String,Object>> impacts){
        return record(actor,action,template,document,null,field,section,block,before,after,reason,impacts);
    }
    public String record(String actor,String action,String template,String document,String study,String field,String section,String block,Object before,Object after,String reason,List<Map<String,Object>> impacts){
        return recordEntityInternal(actor,action,template,document,study,field,section,block,before,after,reason,impacts,null,null);
    }
    public String recordEntity(String actor,String action,String targetType,String targetId,String study,Object before,Object after,String reason){
        return recordEntityInternal(actor,action,null,null,study,null,null,null,before,after,reason,List.of(),targetType,targetId);
    }
    private String recordEntityInternal(String actor,String action,String template,String document,String study,String field,String section,String block,Object before,Object after,String reason,List<Map<String,Object>> impacts,String targetType,String targetId){
        if(!TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("감사와 업무 변경은 같은 트랜잭션이어야 합니다.");
        String event=FoundationService.id(),change=FoundationService.id();String a=json.writeValueAsString(before),b=json.writeValueAsString(after);
        if(a.getBytes(StandardCharsets.UTF_8).length>60000||b.getBytes(StandardCharsets.UTF_8).length>60000)throw new IllegalArgumentException("감사 변경 기록 크기 한도를 초과했습니다.");
        db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,?,?,?,?)",event,actor,action,targetType==null?"DOCUMENT_AUTOMATION":targetType,targetId!=null?targetId:document!=null?document:template!=null?template:study!=null?study:"COMMON_RULE","문서 자동화 변경; field="+(field==null?"":field)+"; 영향 위치="+impacts.size(),FoundationService.text(reason,300,"변경 사유"));
        String roles=String.join(",",db.queryForList("SELECT role_code FROM user_system_roles WHERE user_id=? ORDER BY role_code",String.class,actor));
        db.update("INSERT INTO bda_audit_change(change_id,event_id,document_id,template_id,study_id,field_key,section_key,block_key,before_json,after_json,before_hash,after_hash,actor_roles,request_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",change,event,document,template,study,field,section==null?"":section,block==null?"":block,a,b,hash(a),hash(b),roles,requestId());
        var seen=new HashSet<String>();var documents=new HashSet<String>();for(var i:impacts){String key=i.get("field_key")+":"+i.get("section_id")+":"+i.get("block_id");if(i.get("field_key")!=null&&i.get("block_id")!=null&&seen.add(key))db.update("INSERT INTO bda_audit_impact(change_id,field_key,section_id,block_id) VALUES(?,?,?,?)",change,i.get("field_key"),i.get("section_id"),i.get("block_id"));
            if(i.get("document_id")!=null&&documents.add(i.get("document_id")+":"+i.get("section_id")))db.update("INSERT INTO bda_audit_document_impact(change_id,document_id,section_id) VALUES(?,?,?)",change,i.get("document_id"),i.get("section_id"));
        }
        return change;
    }
    private String hash(String x){return DocxInspector.hash(x.getBytes(StandardCharsets.UTF_8));}
    private String requestId(){
        var attributes=org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if(attributes instanceof org.springframework.web.context.request.ServletRequestAttributes web){var request=web.getRequest();String key="bda.automation.requestId";Object id=request.getAttribute(key);if(id==null){id=FoundationService.id();request.setAttribute(key,id);}return id.toString();}
        Object current=TransactionSynchronizationManager.getResource(REQUEST_KEY);if(current!=null)return current.toString();String id=FoundationService.id();TransactionSynchronizationManager.bindResource(REQUEST_KEY,id);
        TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){@Override public void afterCompletion(int status){TransactionSynchronizationManager.unbindResourceIfPossible(REQUEST_KEY);}});return id;
    }
}

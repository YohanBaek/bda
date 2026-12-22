package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Pure dependency traversal and state invalidation; never evaluates formulas or duplicates source values. */
@Service
public class FieldImpactService {
    private final JdbcTemplate db;private final AutomationAudit audit;
    public FieldImpactService(JdbcTemplate db,AutomationAudit audit){this.db=db;this.audit=audit;}
    public Set<String> reachable(String template,String source){
        var edges=db.queryForList("SELECT source_field_key,derived_field_key FROM bda_field_dependency WHERE template_id=? AND activation_condition='ALWAYS'",template);
        var result=new LinkedHashSet<String>();var queue=new ArrayDeque<String>();queue.add(source);
        while(!queue.isEmpty()){String key=queue.remove();if(!result.add(key))continue;for(var edge:edges)if(key.equals(edge.get("source_field_key")))queue.add((String)edge.get("derived_field_key"));if(result.size()>1000)throw new IllegalStateException("필드 의존성 한도 초과");}return result;
    }
    public List<Map<String,Object>> locations(String template,Set<String> fields){
        if(fields.isEmpty())return List.of();var args=new ArrayList<Object>();args.add(template);args.addAll(fields);
        return db.queryForList("SELECT f.field_key,s.section_id,s.section_key,s.title,s.display_number,s.scope,b.block_id,b.block_key,b.label,b.source_locator FROM bda_template_section_field f JOIN bda_template_section s ON s.section_id=f.section_id JOIN bda_template_block b ON b.block_id=f.block_id WHERE s.template_id=? AND f.field_key IN ("+String.join(",",Collections.nCopies(fields.size(),"?"))+") ORDER BY s.sort_order,b.sort_order",args.toArray());
    }
    public List<Map<String,Object>> invalidate(String document,String template,Set<String> fields){
        var locations=locations(template,fields);var seen=new HashSet<String>();for(var location:locations){location.put("document_id",document);String section=(String)location.get("section_id");if(seen.add(section)){int count=db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_at=NULL,confirmed_by=NULL,row_revision=row_revision+1 WHERE document_id=? AND section_id=?",document,section);if(count==0)db.update("INSERT INTO bda_section_data_state(document_id,section_id,state) VALUES(?,?,'RECHECK_REQUIRED')",document,section);}}return locations;
    }
    public void studyChange(String actor,String study,String field,Object before,Object after,String reason){
        if(Objects.equals(normal(before),normal(after)))return;var impacts=new ArrayList<Map<String,Object>>();
        for(var doc:db.queryForList("SELECT document_id,template_id FROM bda_study_document WHERE study_id=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT+" ORDER BY template_id,document_id",study)){
            String template=(String)doc.get("template_id");db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
            var changed=invalidate((String)doc.get("document_id"),template,reachable(template,field));impacts.addAll(changed);
            if(!changed.isEmpty())db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT,doc.get("document_id"));
        }
        audit.record(actor,"SHARED_FIELD_CHANGE",null,null,study,field,"","",Map.of("value",normal(before)),Map.of("value",normal(after)),reason,impacts);
    }
    public void payloadChange(String actor,String document,String template,String field,Object before,Object after,String reason){
        if(Objects.equals(normal(before),normal(after)))return;db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
        var impacts=invalidate(document,template,reachable(template,field));audit.record(actor,"DOCUMENT_FIELD_CHANGE",template,document,field,"","",Map.of("value",normal(before)),Map.of("value",normal(after)),reason,impacts);
    }
    public void unitChange(String actor,String code,Map<String,Object> before,Map<String,Object> after,String reason){
        var a=new TreeMap<>(before);var b=new TreeMap<>(after);a.remove("row_revision");b.remove("row_revision");if(a.equals(b))return;var impacts=invalidateUnit(code);
        audit.record(actor,"UNIT_ANALYSIS_CODE_CHANGE",null,null,null,null,"","",before,after,reason,impacts);
    }
    public List<Map<String,Object>> invalidateUnit(String code){
        var impacts=new ArrayList<Map<String,Object>>();var changedDocuments=new HashSet<String>();
        for(var row:db.queryForList("SELECT f.document_id,d.study_id,d.template_id,f.field_key FROM bda_study_field f JOIN bda_study_document d ON d.document_id=f.document_id JOIN bda_unit u ON u.unit_code=f.unit_code WHERE u.unit_code=? AND "+DocumentApprovalPolicy.editableDraftCondition("d.")+" ORDER BY d.study_id,d.template_id,d.document_id",code)){
            db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",row.get("study_id"));db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",row.get("template_id"));
            var changed=invalidate((String)row.get("document_id"),(String)row.get("template_id"),reachable((String)row.get("template_id"),(String)row.get("field_key")));impacts.addAll(changed);if(!changed.isEmpty())changedDocuments.add((String)row.get("document_id"));
        }
        for(String document:changedDocuments)db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT,document);
        return impacts;
    }
    private Object normal(Object value){return value==null?"":value.toString();}
}

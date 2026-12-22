package com.ibc.bda.document;

import static com.ibc.bda.document.FrozenWordValues.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Explicit repair only. Never invoked on a page read or on application startup. */
@Service
public class DocumentCollectionRecovery {
    private final JdbcTemplate db;
    private final FoundationService permissions;
    private final DocumentService documents;
    private final AutomationAudit audit;
    public DocumentCollectionRecovery(JdbcTemplate db,FoundationService permissions,DocumentService documents,AutomationAudit audit){this.db=db;this.permissions=permissions;this.documents=documents;this.audit=audit;}
    private void require(String actor){permissions.require(actor,"studies","WRITE");if(!permissions.roles(actor).contains("SYSTEM_ADMIN"))throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
    public List<Map<String,Object>> preview(String actor){
        require(actor);
        return db.queryForList("SELECT d.document_id,d.study_id,COUNT(*) legacy_rows FROM bda_document_resource r JOIN bda_study_document d ON d.document_id=r.document_id JOIN bda_document_template t ON t.template_id=d.template_id JOIN bda_study s ON s.study_id=d.study_id JOIN bda_project p ON p.project_id=s.project_id WHERE d.status='DRAFT' AND d.deleted_at IS NULL AND s.deleted_at IS NULL AND p.deleted_at IS NULL AND p.project_type='MV' AND d.document_type='METHOD_VALIDATION_PROTOCOL' AND t.contract_version=? AND r.role_code IN ('REAGENT','EQUIPMENT') GROUP BY d.document_id,d.study_id ORDER BY d.document_id",TemplateV071Service.CONTRACT);
    }
    public static String recoveredId(String selection){return UUID.nameUUIDFromBytes(("DOC_RESOURCE_TO_COLLECTION_V1:"+selection).getBytes(StandardCharsets.UTF_8)).toString();}
    @Transactional
    public Map<String,Object> recover(String actor,String document,String reason){
        require(actor);reason=FoundationService.text(reason,300,"복구 사유");
        var d=documents.document(actor,document);String study=str(d.get("study_id"));
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);
        d=documents.document(actor,document);
        if(!"DRAFT".equals(d.get("status"))||!"METHOD_VALIDATION_PROTOCOL".equals(d.get("document_type"))||db.queryForObject("SELECT COUNT(*) FROM bda_document_template t JOIN bda_study s ON s.study_id=? JOIN bda_project p ON p.project_id=s.project_id WHERE t.template_id=? AND t.contract_version=? AND p.project_type='MV'",Integer.class,study,d.get("template_id"),TemplateV071Service.CONTRACT)!=1)throw conflict("DRAFT_V071_MVP_REQUIRED");
        var source=db.queryForList("SELECT r.*,m.resource_key FROM bda_document_resource r JOIN bda_resource m ON m.resource_id=r.resource_id WHERE r.document_id=? AND r.role_code IN ('REAGENT','EQUIPMENT') ORDER BY r.role_code,r.sort_order,r.selection_id FOR UPDATE",document);
        var pending=new ArrayList<Map<String,Object>>();int unchanged=0;
        for(var row:source){String id=recoveredId(str(row.get("selection_id")));var old=db.queryForList("SELECT study_id,role_code,usage_key FROM bda_study_resource_use WHERE use_id=?",id);
            if(!old.isEmpty()){if(!study.equals(old.get(0).get("study_id"))||!row.get("role_code").equals(old.get(0).get("role_code"))||!usageKey(row).equals(old.get(0).get("usage_key")))throw conflict("RECOVERY_ID_CONFLICT");unchanged++;}else pending.add(row);
        }
        var roles=new TreeSet<String>();for(var row:pending)roles.add(str(row.get("role_code")));
        for(String role:roles){
            if(db.queryForObject("SELECT COUNT(*) FROM bda_document_resource r JOIN bda_study_document d ON d.document_id=r.document_id WHERE d.study_id=? AND r.role_code=? AND r.document_id<>?",Integer.class,study,role,document)>0)throw conflict("MULTIPLE_DOCUMENT_SOURCES_REQUIRE_REVIEW");
            if(db.queryForObject("SELECT COUNT(*) FROM bda_study_resource_use WHERE study_id=? AND role_code=?",Integer.class,study,role)>0)throw conflict("EXISTING_STUDY_COLLECTION_REQUIRES_REVIEW");
            long count=pending.stream().filter(r->role.equals(r.get("role_code"))).count();if(count>100)throw conflict("COLLECTION_ROW_LIMIT");
            if(db.queryForObject("SELECT COUNT(*) FROM bda_study_resource_set WHERE study_id=? AND role_code=?",Integer.class,study,role)==0)db.update("INSERT INTO bda_study_resource_set(study_id,role_code) VALUES(?,?)",study,role);
        }
        var order=new HashMap<String,Integer>();
        for(var row:pending){String role=str(row.get("role_code")),id=recoveredId(str(row.get("selection_id")));var saved=ResourceData.verified(row.get("content_json"),row.get("content_hash"));var cells=new TreeMap<String,Object>();
            for(String key:CollectionTableSpec.keys(role)){String value=str(saved.get(key));if(key.equals("name"))value=role.equals("EQUIPMENT")&&!str(saved.get("equipment_type")).isBlank()?str(saved.get("equipment_type")):str(saved.get("name_en"));if(role.equals("EQUIPMENT")&&key.equals("model")&&!str(saved.get("model_display")).isBlank())value=str(saved.get("model_display"));cells.put(key,Map.of("text",value,"value_state",value.isBlank()?"UNSET":"VALUE","origin","DOCUMENT_SELECTION_RECOVERY","overridden",false));}
            String raw=ResourceData.json(Map.of("cells",cells,"resource_key",row.get("resource_key"),"master_revision",row.get("resource_revision_id"),"lot_revision",str(row.get("lot_revision_id")),"usage_label","기존 문서 선택 복구","recovered_selection_id",row.get("selection_id")));
            db.update("INSERT INTO bda_study_resource_use(use_id,study_id,role_code,usage_key,resource_id,resource_revision_id,lot_id,lot_revision_id,display_order,include_in_document,content_json,content_hash,source_document_id,created_by) VALUES(?,?,?,?,?,?,?,?,?,TRUE,?,?,?,?)",id,study,role,usageKey(row),row.get("resource_id"),row.get("resource_revision_id"),row.get("lot_id"),row.get("lot_revision_id"),order.merge(role,1,Integer::sum),raw,AnalysisCodeIntegrity.hash(raw),document,actor);
        }
        if(!pending.isEmpty()){
            for(String role:roles)db.update("UPDATE bda_study_resource_set SET row_revision=row_revision+1 WHERE study_id=? AND role_code=?",study,role);
            if(ResourceData.json(DocumentResources.freeze(db,document)).getBytes(StandardCharsets.UTF_8).length>30000)throw conflict("RESOURCE_SNAPSHOT_LIMIT");
            db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE study_id=? AND status='DRAFT' AND deleted_at IS NULL",study);
            db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1 WHERE document_id IN(SELECT document_id FROM bda_study_document WHERE study_id=? AND status='DRAFT')",study);
            audit.record(actor,"DOCUMENT_COLLECTION_RECOVERY",str(d.get("template_id")),document,study,null,"","",pending,Map.of("recoveredUseIds",pending.stream().map(r->recoveredId(str(r.get("selection_id")))).toList(),"preservedFrozenRevisions",true),reason,List.of());
        }
        return Map.of("documentId",document,"recovered",pending.size(),"unchanged",unchanged,"sourceRowsPreserved",true);
    }
    private static String usageKey(Map<String,Object> row){return row.get("resource_id")+":"+str(row.get("lot_id"))+":RECOVERY."+row.get("selection_id");}
    private static ResponseStatusException conflict(String code){return new ResponseStatusException(HttpStatus.CONFLICT,"COLLECTION_RECOVERY_"+code);}
}

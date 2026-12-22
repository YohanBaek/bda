package com.ibc.bda.document;

import java.util.*;
import com.ibc.bda.foundation.FoundationService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Stable study/type identity, version list and document-number correction history. */
@Service
public class PlanDocumentHistory {
    private final JdbcTemplate db;
    private final DocumentService documents;
    private final FoundationService foundation;
    private final AutomationAudit audit;
    public PlanDocumentHistory(JdbcTemplate db,DocumentService documents,FoundationService foundation,AutomationAudit audit){this.db=db;this.documents=documents;this.foundation=foundation;this.audit=audit;}

    public Map<String,Object> model(String actor,String study,String type){
        var versions=versions(actor,study,type);
        if("METHOD_VALIDATION_PROTOCOL".equals(type)){
            var archived=new HashSet<>(db.queryForList("""
                    SELECT a.document_id FROM bda_document_approval a
                    JOIN bda_study_document d ON d.document_id=a.document_id
                    WHERE d.study_id=? AND d.document_type=? AND a.output_storage_object_id IS NOT NULL
                    """,String.class,study,type));
            versions.forEach(version->version.put("has_approved_docx",archived.contains(version.get("document_id"))));
        }
        var identities=db.queryForList("SELECT * FROM bda_plan_identity WHERE study_id=? AND document_type=?",study,type);
        Map<String,Object> identity=identities.isEmpty()?Map.of("protocol_no",versions.isEmpty()?"":versions.get(0).get("protocol_no"),"row_revision",0):identities.get(0);
        int highest=versions.stream().mapToInt(d->((Number)d.get("version_no")).intValue()).max().orElse(0);
        int width=versions.stream().mapToInt(d->DocumentVersions.label(d).length()).max().orElse(2);
        String next=highest>=9999?"":String.format(Locale.ROOT,"%0"+Math.max(2,width)+"d",highest+1);
        var corrections=numberCorrections(study,type);
        var json=tools.jackson.databind.json.JsonMapper.builder().build();
        for(var change:corrections){for(String side:List.of("before","after")){var values=json.readValue(change.get(side+"_json").toString(),Map.class);change.put(side+"_number",Objects.toString(values.get("protocolNo"),""));}}
        return Map.of("identity",identity,"versions",versions,"nextVersion",next,"corrections",corrections);
    }

    List<Map<String,Object>> versions(String actor,String study,String type){
        var versions=documents.documents(actor,study).stream().filter(d->type.equals(d.get("document_type")))
            .sorted(Comparator.<Map<String,Object>>comparingInt(d->((Number)d.get("version_no")).intValue()).reversed()
                .thenComparing(d->d.get("created_at").toString(),Comparator.reverseOrder()).thenComparing(d->d.get("document_id").toString())).toList();
        versions.forEach(d->d.put("version_display",DocumentVersions.label(d)));
        return versions;
    }

    List<Map<String,Object>> numberCorrections(String study,String type){
        return PlanEvidenceTime.rows(db,"""
                SELECT e.actor_id,e.reason,e.recorded_at,c.before_json,c.after_json,c.before_hash,c.after_hash,
                       d.document_id,d.version_no,d.version_label
                FROM ba_audit_events e JOIN bda_audit_change c ON c.event_id=e.event_id
                JOIN bda_study_document d ON d.document_id=e.target_id
                WHERE e.action='PLAN_NUMBER_CORRECT' AND c.study_id=? AND d.study_id=? AND d.document_type=?
                ORDER BY e.recorded_at DESC,e.event_id DESC
                """,study,study,type);
    }

    @Transactional
    public void correct(String actor,String document,Map<String,String> form){
        foundation.require(actor,"studies","WRITE");
        var d=documents.document(actor,document);String study=d.get("study_id").toString(),type=d.get("document_type").toString();
        var s=documents.study(actor,study);
        if(s.get("project17_id")==null||!DocumentService.ORDER.contains(type))fail(422,"과제 문서의 번호만 정정할 수 있습니다.");
        if(!"DRAFT".equals(s.get("status")))fail(409,"진행 중인 과제에서 문서번호를 정정하세요.");
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);
        db.queryForList("SELECT code FROM bda_document_type WHERE code=? FOR UPDATE",type);
        d=documents.document(actor,document);
        if(((Number)d.get("draft_revision")).longValue()!=DocumentService.revision(form))fail(409,"문서가 변경되었습니다. 최신 버전을 확인하세요.");
        if("REVIEW".equals(d.get("status")))fail(409,"검토 요청을 회수한 후 문서번호를 정정하세요.");
        String number=DocumentService.required(form,"protocolNo",100),reason=FoundationService.registrationReason(false,form.get("reason"));
        var identities=db.queryForList("SELECT * FROM bda_plan_identity WHERE study_id=? AND document_type=?",study,type);
        var identity=identities.isEmpty()?Map.<String,Object>of("protocol_no",d.get("protocol_no"),"row_revision",0):identities.get(0);
        if(!Objects.toString(identity.get("row_revision")).equals(form.get("identityRevision")))fail(409,"문서번호가 변경되었습니다. 최신 이력을 확인하세요.");
        if(number.equals(identity.get("protocol_no")))return;
        if(db.queryForObject("SELECT COUNT(*) FROM bda_plan_identity i WHERE document_type=? AND protocol_no=? AND study_id<>? AND EXISTS(SELECT 1 FROM bda_study_document d WHERE d.study_id=i.study_id AND d.document_type=i.document_type AND d.deleted_at IS NULL)",Integer.class,type,number,study)>0
            ||db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE document_type=? AND active_protocol_no=? AND study_id<>?",Integer.class,type,number,study)>0)fail(409,"다른 과제에서 사용하는 문서번호입니다.");
        if("DRAFT".equals(d.get("status"))){
            if(db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE document_type=? AND active_protocol_no=? AND version_no=? AND document_id<>?",Integer.class,type,number,d.get("version_no"),document)>0)fail(409,"같은 문서번호와 버전이 이력에 있습니다. 기존 문서를 확인하세요.");
            db.update("UPDATE bda_study_document SET protocol_no=?,draft_revision=draft_revision+1 WHERE document_id=? AND status='DRAFT'",number,document);
            db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1 WHERE document_id=?",document);
        }
        if(identities.isEmpty())db.update("INSERT INTO bda_plan_identity(study_id,document_type,protocol_no,updated_by) VALUES(?,?,?,?)",study,type,number,actor);
        else db.update("UPDATE bda_plan_identity SET protocol_no=?,row_revision=row_revision+1,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP WHERE study_id=? AND document_type=?",number,actor,study,type);
        audit.recordEntity(actor,"PLAN_NUMBER_CORRECT","STUDY_DOCUMENT",document,study,
            Map.of("protocolNo",identity.get("protocol_no"),"versionProtocolNo",d.get("protocol_no"),"documentId",document),
            Map.of("protocolNo",number,"versionProtocolNo","DRAFT".equals(d.get("status"))?number:d.get("protocol_no"),"documentId",document),reason);
    }
    private static void fail(int status,String message){throw new ResponseStatusException(HttpStatus.valueOf(status),message);}
}

package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Report registration is distinct from the older test-only preparation workspace. */
public final class ReportDocumentPolicy {
    private ReportDocumentPolicy(){}
    public static boolean templateReady(Map<String,Object> template){
        var today=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));
        return "APPROVED".equals(template.get("status"))&&"APPROVED".equals(template.get("mapping_approval_state"))&&"ACTIVE".equals(template.get("lifecycle_state"))&&Boolean.TRUE.equals(template.get("official_release_allowed"))
            &&(template.get("valid_from")==null||!java.time.LocalDate.parse(template.get("valid_from").toString()).isAfter(today))&&(template.get("valid_to")==null||!java.time.LocalDate.parse(template.get("valid_to").toString()).isBefore(today));
    }
    public static List<Map<String,Object>> sources(JdbcTemplate db,String study,String planType){
        var rows=db.queryForList("SELECT a.*,d.protocol_no,d.version_no,d.version_label FROM bda_document_approval a JOIN bda_study_document d ON d.document_id=a.document_id WHERE d.study_id=? AND d.document_type=? AND d.status='APPROVED' AND d.deleted_at IS NULL ORDER BY d.version_no DESC,d.created_at DESC",study,planType);
        return rows.stream().filter(r->Objects.equals(r.get("approval_sha256"),DocumentApprovalService.storedHash(db,r))).map(r->{r.put("version_display",DocumentVersions.label(r));return r;}).toList();
    }
    public static String require(JdbcTemplate db,String study,String type,String document,Map<String,String> form){
        if(!document.isBlank()){
            var old=db.queryForList("SELECT plan_approval_id FROM bda_report_plan_reference WHERE document_id=?",String.class,document);
            if(old.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"승인 계획서 연결이 없는 이전 보고서는 읽기 전용입니다. 새 보고서 버전으로 등록하세요.");
            if(form.containsKey("planApprovalId")&&!old.get(0).equals(form.get("planApprovalId")))throw new ResponseStatusException(HttpStatus.CONFLICT,"등록된 보고서의 원천 계획서는 변경할 수 없습니다.");
            return old.get(0);
        }
        return sources(db,study,type.replace("REPORT","PROTOCOL")).stream().filter(r->Objects.equals(r.get("approval_id"),form.get("planApprovalId")))
            .map(r->r.get("approval_id").toString()).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"같은 과제의 승인된 계획서 버전을 선택하세요."));
    }
}

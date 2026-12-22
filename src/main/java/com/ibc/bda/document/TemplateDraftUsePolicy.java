package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Admin draft use never changes template approval or official-release eligibility. */
@Component
public class TemplateDraftUsePolicy {
    public static final String MODE="ADMIN_DRAFT_ONLY";
    private final JdbcTemplate db;private final FoundationService foundation;
    public TemplateDraftUsePolicy(JdbcTemplate db,FoundationService foundation){this.db=db;this.foundation=foundation;}
    public boolean administrator(String actor){return foundation.roles(actor).contains("SYSTEM_ADMIN");}
    public static boolean safe(Map<String,Object> t){
        var day=LocalDate.now(ZoneId.of("Asia/Seoul"));
        return "CLEARED".equals(t.get("inspection_status"))&&!"RETIRED".equals(t.get("status"))&&"ACTIVE".equals(t.get("lifecycle_state"))
                &&(t.get("valid_from")==null||!LocalDate.parse(t.get("valid_from").toString()).isAfter(day))
                &&(t.get("valid_to")==null||!LocalDate.parse(t.get("valid_to").toString()).isBefore(day));
    }
    public static String formalReason(Map<String,Object> t,int confirmed,int total,int compiled){
        if(!safe(t))return "파일 검사·사용 상태·유효기간 확인 필요";
        if(!"APPROVED".equals(t.get("status")))return "양식 승인 필요";
        if(!"APPROVED".equals(t.get("mapping_approval_state")))return "매핑 승인 필요";
        if(!Boolean.TRUE.equals(t.get("official_release_allowed")))return "공식 사용 확인 필요";
        if(TemplateV071Service.CONTRACT.equals(t.get("contract_version"))){
            if(total==0||confirmed!=total)return "매핑 확정 필요";
            if(compiled==0)return "작업본 생성 필요";
        }
        return "";
    }
    public boolean formal(Map<String,Object> t){
        String id=t.get("template_id").toString();
        int total=db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?",Integer.class,id,TemplateV071Inventory.VERSION);
        int confirmed=db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=? AND status='CONFIRMED'",Integer.class,id,TemplateV071Inventory.VERSION);
        int compiled=db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=? AND source_hash=?",Integer.class,id,t.get("sha256"));
        return formalReason(t,confirmed,total,compiled).isEmpty();
    }
    /** Called inside the document creation transaction, after the template is locked. */
    public boolean requireCreation(String actor,String template,String type){
        foundation.require(actor,"studies","WRITE");
        var rows=db.queryForList("SELECT * FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
        if(rows.size()!=1||!type.equals(rows.get(0).get("document_type")))throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"과제 유형에 맞는 양식을 선택하세요.");
        var t=rows.get(0);if(formal(t))return false;
        if(!administrator(actor)||!safe(t))throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"미승인 양식의 임시 사용은 시스템 관리자만 가능합니다. 파일 검사·사용 상태·유효기간도 확인하세요.");
        return true;
    }
    public void requireReview(String actor,String document,DocumentService documents){
        if(!MODE.equals(documents.payload(actor,document).get("templateUseMode")))return;
        var d=documents.document(actor,document);var t=db.queryForMap("SELECT * FROM bda_document_template WHERE template_id=?",d.get("template_id"));
        if(!formal(t))throw new ResponseStatusException(HttpStatus.CONFLICT,"TEMPLATE_DRAFT_ONLY: 관리자 임시 사용 양식입니다. 양식·매핑 승인 후 검토 요청할 수 있습니다.");
    }
}

package com.ibc.bda.document;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * Consultation item 4 (user decision 2026-12-11: an unset new-drug flag counts as a new drug).
 * A protected project's material, document and result data never leaves for an EXTERNAL AI service or an
 * external chemistry lookup; only LOCAL services may be used. Every feature that sends project data must call
 * this policy on the server before sending. A refusal is audited in its own transaction, so it survives the
 * rollback of the refused request.
 */
@Service
public class NewDrugTransferPolicy {

    public static final String BLOCKED = "NEW_DRUG_EXTERNAL_TRANSFER_BLOCKED";

    /** YES / NO / UNSET; YES and UNSET are protected. */
    public record Protection(String projectId, String newDrugState, boolean protectedProject) { }

    private final JdbcTemplate db;
    private final AutomationAudit audit;
    private final TransactionTemplate separate;

    public NewDrugTransferPolicy(JdbcTemplate db, AutomationAudit audit, PlatformTransactionManager manager) {
        this.db = db;
        this.audit = audit;
        this.separate = new TransactionTemplate(manager);
        this.separate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public Protection protection(String projectId) {
        if (db.queryForObject("SELECT COUNT(*) FROM bda_project WHERE project_id=?", Integer.class, projectId) != 1)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND");
        String state = newDrugState(projectId);
        return new Protection(projectId, state, !"NO".equals(state));
    }

    /** Before project data is sent to an AI service: EXTERNAL services are refused for protected projects. */
    public void requireAiTransferAllowed(String actor, String projectId, String serviceId, String purpose) {
        var rows = db.queryForList("SELECT service_code,service_kind,external_transfer_allowed FROM ba_ai_services WHERE service_id=?", serviceId);
        if (rows.size() != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "AI_SERVICE_NOT_FOUND");
        var service = rows.get(0);
        if (!"EXTERNAL".equals(service.get("service_kind"))) return;
        var protection = protection(projectId);
        if (protection.protectedProject()) refuse(actor, protection, "AI:" + service.get("service_code"), purpose);
        if (!Boolean.TRUE.equals(service.get("external_transfer_allowed")))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "AI_EXTERNAL_TRANSFER_NOT_ALLOWED: 외부 전송이 허용되지 않은 AI 서비스입니다.");
    }

    /** Before a project's material identity (name, CAS, formula, structure) is looked up outside the company. */
    public void requireExternalLookupAllowed(String actor, String projectId, String lookup, String purpose) {
        var protection = protection(projectId);
        if (protection.protectedProject()) refuse(actor, protection, "LOOKUP:" + lookup, purpose);
    }

    /** The project's new-drug flag (V49 bda_project.new_drug_state); NULL reads UNSET and is protected. */
    private String newDrugState(String projectId) {
        String state = db.queryForObject("SELECT new_drug_state FROM bda_project WHERE project_id=?", String.class, projectId);
        return state == null ? "UNSET" : state;
    }

    private void refuse(String actor, Protection protection, String destination, String purpose) {
        var after = new LinkedHashMap<String, Object>();
        after.put("projectId", protection.projectId());
        after.put("newDrugState", protection.newDrugState());
        after.put("destination", destination);
        after.put("purpose", purpose);
        separate.executeWithoutResult(status -> audit.recordEntity(actor, BLOCKED, "PROJECT", protection.projectId(), null, Map.of(), after,
                "신약(또는 신약 여부 미입력) 과제 데이터의 외부 전송 차단"));
        throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                BLOCKED + ": 신약이거나 신약 여부를 입력하지 않은 과제의 데이터는 외부 AI·외부 조회로 보낼 수 없습니다. 사내 AI만 사용할 수 있습니다.");
    }
}

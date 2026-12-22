package com.ibc.bda.document;

import java.util.*;

/**
 * G4-a approval rules confirmed by the user (2026-12-14), kept in one place so a later decision changes only this class.
 * The permission system is not extended: approvers need the existing studies WRITE action and an analysis-director
 * assignment on the document's project (existing project personnel records).
 */
public final class DocumentApprovalPolicy {
    /** Project personnel role whose active, in-date assignment qualifies an approver (option A). */
    public static final String APPROVER_ROLE = "ANALYSIS_DIRECTOR";
    public static final String ROLE_GROUP = "PROJECT_PERSONNEL_ROLE";
    /** One approval step: REVIEW -> APPROVED. */
    public static final int STEPS = 1;
    /** The author and the last person who saved the draft may not approve or reject it. */
    public static final boolean SELF_APPROVAL_ALLOWED = false;
    /** No password re-entry: the approval is a system record, not an electronic signature. */
    public static final boolean REAUTHENTICATION = false;
    /** Archive the rendered bytes at the time of internal approval. */
    public static final boolean STORE_APPROVED_DOCX = true;
    public static final String HASH_VERSION = "G4A-1";
    public static final int REASON_MAX = 1000;

    /** Audit actions that are not edits of the draft (for "last saver"). */
    static final Set<String> NON_EDIT_ACTIONS = Set.of("DOCUMENT_SNAPSHOT", "TEMPLATE_TEST_RENDER", "DOCUMENT_REVIEW_SUBMIT",
            "DOCUMENT_REVIEW_RESUBMIT", "DOCUMENT_REVIEW_REJECT", "DOCUMENT_REVIEW_WITHDRAW",
            "DOCUMENT_APPROVE", "DOCUMENT_SUPERSEDE", "APPROVED_DOCX_DOWNLOAD");
    static final String EDITABLE_DRAFT = editableDraftCondition("");

    static boolean supportsReview(Map<String, ?> document) {
        return "METHOD_VALIDATION_PROTOCOL".equals(document.get("document_type"));
    }

    static boolean editableDraft(Map<String, ?> document) {
        return "DRAFT".equals(document.get("status"))
                || "REVIEW".equals(document.get("status")) && supportsReview(document);
    }

    static String editableDraftCondition(String prefix) {
        return "(" + prefix + "status='DRAFT' OR (" + prefix
                + "status='REVIEW' AND " + prefix + "document_type='METHOD_VALIDATION_PROTOCOL'))";
    }

    static String draftSaveScope(String event, String document, String study) {
        return """
                (%1$s.target_id=%2$s OR EXISTS(
                    SELECT 1 FROM bda_audit_change c
                    WHERE c.event_id=%1$s.event_id AND c.study_id=%3$s AND (
                        %1$s.action IN ('PROJECT17_UPDATE','STUDY_COLLECTION_SAVE')
                        OR (%1$s.action='SHARED_FIELD_CHANGE' AND EXISTS(
                            SELECT 1 FROM bda_audit_document_impact i WHERE i.change_id=c.change_id AND i.document_id=%2$s)))))
                """.formatted(event, document, study);
    }

    private DocumentApprovalPolicy() { }

    /** Canonical text of the rules applied, stored with each approval and included in its hash. */
    public static String policyJson() {
        return "{\"approverRole\":\"" + APPROVER_ROLE + "\",\"steps\":" + STEPS + ",\"selfApprovalAllowed\":" + SELF_APPROVAL_ALLOWED
                + ",\"reauthentication\":" + REAUTHENTICATION + ",\"storeApprovedDocx\":" + STORE_APPROVED_DOCX + ",\"hashVersion\":\"" + HASH_VERSION + "\"}";
    }
}

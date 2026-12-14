package db.migration;

import java.sql.*;
import java.util.List;
import org.flywaydb.core.api.migration.*;

/**
 * G4-a (user decision 2026-12-14): review history and the official approval snapshot of a document version.
 * Reuses bda_study_document.status (DRAFT / REVIEW / APPROVED / SUPERSEDED); no new status code and no new permission.
 * Approval records, review history and approved documents cannot be changed or deleted (MariaDB triggers; H2 tests use
 * com.ibc.bda.document.DocumentApprovalSqlGuard, the same pattern as V32). Existing rows are not changed.
 */
public class V51__document_review_approval extends BaseJavaMigration {
    static void sql(Connection c, String q) throws SQLException { try (var s = c.createStatement()) { s.execute(q); } }

    @Override public void migrate(Context ctx) throws Exception {
        var c = ctx.getConnection();
        boolean h2 = c.getMetaData().getDatabaseProductName().equals("H2");
        sql(c, "CREATE TABLE bda_document_review_event("
                + "event_id VARCHAR(36) PRIMARY KEY,"
                + "document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),"
                + "action VARCHAR(12) NOT NULL,"
                + "from_status VARCHAR(16) NOT NULL REFERENCES bda_document_status(code),"
                + "to_status VARCHAR(16) NOT NULL REFERENCES bda_document_status(code),"
                + "draft_revision BIGINT NOT NULL,"
                + "snapshot_id VARCHAR(36) NULL REFERENCES bda_document_snapshot(snapshot_id),"
                + "compile_id VARCHAR(36) NULL REFERENCES bda_word_program_compile(compile_id),"
                + "actor VARCHAR(50) NOT NULL REFERENCES users(user_id),"
                + "reason VARCHAR(1000) NOT NULL DEFAULT '',"
                + "created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                // CASE form: an IN-list check is rejected by H2 in MariaDB mode (see V49).
                + "CONSTRAINT ck_review_event_action CHECK(CASE action WHEN 'SUBMIT' THEN 1 WHEN 'REJECT' THEN 1 WHEN 'APPROVE' THEN 1 WHEN 'SUPERSEDE' THEN 1 ELSE 0 END=1))");
        sql(c, "CREATE INDEX idx_review_event_document ON bda_document_review_event(document_id,created_at_utc)");
        sql(c, "CREATE TABLE bda_document_approval("
                + "approval_id VARCHAR(36) PRIMARY KEY,"
                + "document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),"
                + "review_event_id VARCHAR(36) NOT NULL REFERENCES bda_document_review_event(event_id),"
                + "snapshot_id VARCHAR(36) NOT NULL REFERENCES bda_document_snapshot(snapshot_id),"
                + "snapshot_sha256 VARCHAR(64) NOT NULL,"
                + "template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),"
                + "template_sha256 VARCHAR(64) NOT NULL,"
                + "compile_id VARCHAR(36) NOT NULL REFERENCES bda_word_program_compile(compile_id),"
                + "manifest_sha256 VARCHAR(64) NOT NULL,"
                + "field_catalog_revision_ids VARCHAR(1000) NOT NULL,"
                + "project_id VARCHAR(36) NOT NULL REFERENCES bda_project(project_id),"
                + "project_revision_no BIGINT NOT NULL,"
                + "project_snapshot_sha256 VARCHAR(64) NOT NULL,"
                + "output_docx_sha256 VARCHAR(64) NOT NULL,"
                + "policy_json TEXT NOT NULL,"
                + "approved_by VARCHAR(50) NOT NULL REFERENCES users(user_id),"
                + "approver_assignment_id VARCHAR(36) NOT NULL REFERENCES bda_project_user_assignment(assignment_id),"
                // The exact ISO-8601 UTC text that is hashed, so verification never depends on a session time zone.
                + "approved_at_utc VARCHAR(20) NOT NULL,"
                + "approval_sha256 VARCHAR(64) NOT NULL,"
                + "CONSTRAINT uq_document_approval UNIQUE(document_id))");
        if (h2) {
            for (String table : List.of("bda_document_review_event", "bda_document_approval", "bda_document_snapshot"))
                for (String a : List.of("UPDATE", "DELETE"))
                    sql(c, "CREATE TRIGGER g4a_" + table + "_" + a.toLowerCase() + " BEFORE " + a + " ON " + table + " FOR EACH ROW CALL 'com.ibc.bda.document.DocumentApprovalSqlGuard'");
            for (String a : List.of("INSERT", "UPDATE", "DELETE"))
                sql(c, "CREATE TRIGGER g4a_bda_study_document_" + a.toLowerCase() + " BEFORE " + a + " ON bda_study_document FOR EACH ROW CALL 'com.ibc.bda.document.DocumentApprovalSqlGuard'");
            return;
        }
        for (String[] t : new String[][]{{"bda_document_review_event", "DOCUMENT_REVIEW_IMMUTABLE"}, {"bda_document_approval", "DOCUMENT_APPROVAL_IMMUTABLE"}})
            for (String a : List.of("UPDATE", "DELETE"))
                sql(c, "CREATE TRIGGER g4a_" + t[0] + "_" + a.toLowerCase() + " BEFORE " + a + " ON " + t[0] + " FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='" + t[1] + "'");
        for (String a : List.of("UPDATE", "DELETE"))
            sql(c, "CREATE TRIGGER g4a_bda_document_snapshot_" + a.toLowerCase() + " BEFORE " + a + " ON bda_document_snapshot FOR EACH ROW BEGIN "
                    + "IF EXISTS(SELECT 1 FROM bda_document_approval WHERE snapshot_id=OLD.snapshot_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVED_SNAPSHOT_IMMUTABLE'; END IF; END");
        sql(c, "CREATE TRIGGER g4a_bda_study_document_insert BEFORE INSERT ON bda_study_document FOR EACH ROW BEGIN "
                + "IF NEW.status IN ('REVIEW','APPROVED','SUPERSEDED') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_STATUS_REQUIRES_REVIEW'; END IF; END");
        sql(c, "CREATE TRIGGER g4a_bda_study_document_update BEFORE UPDATE ON bda_study_document FOR EACH ROW BEGIN "
                + "IF OLD.status IN ('APPROVED','SUPERSEDED') AND NOT (OLD.status='APPROVED' AND NEW.status='SUPERSEDED'"
                + " AND NEW.study_id<=>OLD.study_id AND NEW.document_type<=>OLD.document_type AND NEW.template_id<=>OLD.template_id"
                + " AND NEW.template_sha256<=>OLD.template_sha256 AND NEW.protocol_no<=>OLD.protocol_no AND NEW.version_no<=>OLD.version_no"
                + " AND NEW.draft_revision<=>OLD.draft_revision AND NEW.payload_json<=>OLD.payload_json AND NEW.deleted_at<=>OLD.deleted_at)"
                + " THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVED_DOCUMENT_IMMUTABLE'; END IF; "
                + "IF NEW.status='APPROVED' AND OLD.status<>'APPROVED' AND NOT EXISTS(SELECT 1 FROM bda_document_approval WHERE document_id=NEW.document_id)"
                + " THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVAL_RECORD_REQUIRED'; END IF; END");
        sql(c, "CREATE TRIGGER g4a_bda_study_document_delete BEFORE DELETE ON bda_study_document FOR EACH ROW BEGIN "
                + "IF OLD.status IN ('APPROVED','SUPERSEDED') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVED_DOCUMENT_IMMUTABLE'; END IF; END");
    }
}

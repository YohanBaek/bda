package db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Additive inventory metadata. Neither approval nor deletion is performed by migration. */
public class V44__template_v071_inventory_contract extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws Exception {
        Connection c = context.getConnection();
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN contract_version VARCHAR(16) NOT NULL DEFAULT 'LEGACY'");
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN mapping_approval_state VARCHAR(24) NOT NULL DEFAULT 'DRAFT'");
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN mapping_scope VARCHAR(24) NOT NULL DEFAULT 'UNASSESSED'");
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN lifecycle_state VARCHAR(16) NOT NULL DEFAULT 'UNASSESSED'");
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN official_release_allowed BOOLEAN NOT NULL DEFAULT FALSE");
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN scan_revision BIGINT NOT NULL DEFAULT 0");
        sql(c, "ALTER TABLE bda_document_template ADD COLUMN scan_summary_json TEXT NULL");

        for (String column : new String[] {
                "detector_version VARCHAR(64) NULL", "source_hash VARCHAR(64) NULL",
                "occurrence_fingerprint VARCHAR(64) NULL", "syntax_kind VARCHAR(24) NULL",
                "grammar_valid BOOLEAN NOT NULL DEFAULT FALSE", "safety_code VARCHAR(48) NULL",
                "sdt_tag VARCHAR(200) NULL", "sdt_id VARCHAR(64) NULL",
                "existing_sdt BOOLEAN NOT NULL DEFAULT FALSE", "text_run_count INT NOT NULL DEFAULT 0",
                "position_json TEXT NULL" }) {
            sql(c, "ALTER TABLE bda_template_marker_occurrence ADD COLUMN " + column);
        }
        sql(c, "CREATE UNIQUE INDEX uq_v071_occurrence ON bda_template_marker_occurrence(template_id,detector_version,occurrence_fingerprint)");

        for (String column : new String[] {
                "fingerprint VARCHAR(64) NULL", "source_hash VARCHAR(64) NULL",
                "detector_version VARCHAR(64) NULL", "finding_classification VARCHAR(24) NOT NULL DEFAULT 'REVIEW_REQUIRED'",
                "reason_code VARCHAR(48) NULL", "owner_role VARCHAR(40) NULL",
                "story_part VARCHAR(150) NULL", "xml_anchor VARCHAR(1000) NULL",
                "context_hash VARCHAR(64) NULL", "scope VARCHAR(24) NULL",
                "masked_preview VARCHAR(500) NULL", "row_revision BIGINT NOT NULL DEFAULT 0",
                "reviewed_by VARCHAR(50) NULL REFERENCES users(user_id)", "reviewed_at TIMESTAMP NULL",
                "review_reason VARCHAR(300) NOT NULL DEFAULT ''" }) {
            sql(c, "ALTER TABLE bda_template_mapping_issue ADD COLUMN " + column);
        }
        sql(c, "CREATE UNIQUE INDEX uq_v071_finding ON bda_template_mapping_issue(template_id,detector_version,fingerprint,issue_type)");

        // An explicitly requested no-backup reset must not claim a fabricated backup hash.
        sql(c, "ALTER TABLE bda_reset_execution ADD COLUMN backup_mode VARCHAR(24) NOT NULL DEFAULT 'BACKUP_REFERENCE'");
        if (c.getMetaData().getDatabaseProductName().equals("H2")) {
            sql(c, "ALTER TABLE bda_reset_execution ALTER COLUMN backup_sha256 DROP NOT NULL");
        } else {
            sql(c, "ALTER TABLE bda_reset_execution MODIFY COLUMN backup_sha256 VARCHAR(64) NULL");
        }
        sql(c, "ALTER TABLE bda_reset_execution ADD CONSTRAINT ck_reset_backup_mode CHECK((backup_mode='NONE_USER_REQUEST' AND backup_sha256 IS NULL) OR (backup_mode='BACKUP_REFERENCE' AND backup_sha256 IS NOT NULL))");
    }

    private static void sql(Connection c, String text) throws SQLException {
        try (var statement = c.createStatement()) {
            statement.execute(text);
        }
    }
}

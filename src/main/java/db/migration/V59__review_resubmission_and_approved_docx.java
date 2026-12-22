package db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Extends review history and protects the exact bytes archived with a new approval. */
public class V59__review_resubmission_and_approved_docx extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws SQLException {
        var connection = context.getConnection();
        sql(connection, "ALTER TABLE bda_document_approval ADD COLUMN output_storage_object_id VARCHAR(36)");
        sql(connection, """
                ALTER TABLE bda_document_approval ADD CONSTRAINT fk_approved_docx_object
                FOREIGN KEY(output_storage_object_id) REFERENCES bda_storage_object(object_id)
                """);
        sql(connection, """
                ALTER TABLE bda_document_approval ADD CONSTRAINT uq_approved_docx_object UNIQUE(output_storage_object_id)
                """);
        sql(connection, "ALTER TABLE bda_document_review_event ADD COLUMN related_submit_event_id VARCHAR(36)");
        sql(connection, """
                ALTER TABLE bda_document_review_event ADD CONSTRAINT fk_review_related_submit
                FOREIGN KEY(related_submit_event_id) REFERENCES bda_document_review_event(event_id)
                """);
        sql(connection, "ALTER TABLE bda_document_review_event DROP CONSTRAINT ck_review_event_action");
        sql(connection, """
                ALTER TABLE bda_document_review_event ADD CONSTRAINT ck_review_event_action CHECK(
                    CASE action WHEN 'SUBMIT' THEN 1 WHEN 'REJECT' THEN 1 WHEN 'APPROVE' THEN 1
                                WHEN 'SUPERSEDE' THEN 1 WHEN 'WITHDRAW' THEN 1 ELSE 0 END=1)
                """);
        boolean h2 = "H2".equals(connection.getMetaData().getDatabaseProductName());
        protect(connection, h2, "bda_document_snapshot",
                "SELECT 1 FROM bda_document_review_event WHERE action='SUBMIT' AND snapshot_id=OLD.snapshot_id",
                "SUBMITTED_SNAPSHOT_IMMUTABLE");
        protect(connection, h2, "bda_storage_object",
                "SELECT 1 FROM bda_document_approval WHERE output_storage_object_id=OLD.object_id",
                "APPROVED_DOCX_IMMUTABLE");
    }

    private static void protect(Connection connection, boolean h2, String table, String use, String error)
            throws SQLException {
        for (String action : List.of("UPDATE", "DELETE")) {
            String trigger = "CREATE TRIGGER review_" + table + "_" + action.toLowerCase(java.util.Locale.ROOT)
                    + " BEFORE " + action + " ON " + table + " FOR EACH ROW ";
            sql(connection, trigger + (h2 ? "CALL 'com.ibc.bda.document.DocumentReviewArtifactGuard'"
                    : "BEGIN IF EXISTS(" + use + ") THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='" + error
                            + "'; END IF; END"));
        }
    }

    private static void sql(Connection connection, String statement) throws SQLException {
        try (var command = connection.createStatement()) {
            command.execute(statement);
        }
    }
}

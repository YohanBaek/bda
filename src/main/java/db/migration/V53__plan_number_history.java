package db.migration;

import java.sql.*;
import org.flywaydb.core.api.migration.*;

/** Additive plan identity and exact version labels. Existing versions and approval evidence are untouched. */
public class V53__plan_number_history extends BaseJavaMigration {
    @Override public void migrate(Context context) throws Exception {
        var c=context.getConnection();
        sql(c,"ALTER TABLE bda_study_document ADD COLUMN version_label VARCHAR(4) NULL");
        sql(c,"CREATE TABLE bda_plan_identity (study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),document_type VARCHAR(40) NOT NULL REFERENCES bda_document_type(code),protocol_no VARCHAR(100) NOT NULL,row_revision BIGINT NOT NULL DEFAULT 0,updated_by VARCHAR(50) NOT NULL,updated_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,PRIMARY KEY(study_id,document_type))");
        // The most recently registered number becomes the current identity. All original numbers/versions remain history.
        sql(c,"INSERT INTO bda_plan_identity(study_id,document_type,protocol_no,updated_by) SELECT d.study_id,d.document_type,d.protocol_no,'migration:V53' FROM bda_study_document d WHERE d.deleted_at IS NULL AND d.document_type IN ('METHOD_VALIDATION_PROTOCOL','SAMPLE_ANALYSIS_PROTOCOL') AND NOT EXISTS(SELECT 1 FROM bda_study_document n WHERE n.study_id=d.study_id AND n.document_type=d.document_type AND n.deleted_at IS NULL AND (n.created_at>d.created_at OR (n.created_at=d.created_at AND n.document_id>d.document_id)))");
        if(c.getMetaData().getDatabaseProductName().equals("H2")) {
            sql(c,"CREATE TRIGGER plan_version_label_guard BEFORE UPDATE ON bda_study_document FOR EACH ROW CALL 'com.ibc.bda.document.DocumentVersionSqlGuard'");
        } else {
            sql(c,"CREATE TRIGGER plan_version_label_guard BEFORE UPDATE ON bda_study_document FOR EACH ROW BEGIN IF NOT(NEW.version_label<=>OLD.version_label) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_VERSION_LABEL_IMMUTABLE'; END IF; END");
        }
    }
    private static void sql(Connection c,String query)throws SQLException {try(var s=c.createStatement()){s.execute(query);}}
}

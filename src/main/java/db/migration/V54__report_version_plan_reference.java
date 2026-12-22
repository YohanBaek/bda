package db.migration;

import java.sql.*;
import org.flywaydb.core.api.migration.*;

/** Report versions pin their exact approved plan. No legacy draft/approval is changed. */
public class V54__report_version_plan_reference extends BaseJavaMigration {
    @Override public void migrate(Context context)throws Exception {
        var c=context.getConnection();
        sql(c,"CREATE TABLE bda_report_plan_reference(document_id VARCHAR(36) PRIMARY KEY REFERENCES bda_study_document(document_id),plan_approval_id VARCHAR(36) NOT NULL REFERENCES bda_document_approval(approval_id),created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        sql(c,"INSERT INTO bda_plan_identity(study_id,document_type,protocol_no,updated_by) SELECT d.study_id,d.document_type,d.protocol_no,'migration:V54' FROM bda_study_document d WHERE d.deleted_at IS NULL AND d.document_type IN ('METHOD_VALIDATION_REPORT','SAMPLE_ANALYSIS_REPORT') AND NOT EXISTS(SELECT 1 FROM bda_plan_identity i WHERE i.study_id=d.study_id AND i.document_type=d.document_type) AND NOT EXISTS(SELECT 1 FROM bda_study_document n WHERE n.study_id=d.study_id AND n.document_type=d.document_type AND n.deleted_at IS NULL AND (n.created_at>d.created_at OR (n.created_at=d.created_at AND n.document_id>d.document_id)))");
        boolean h2=c.getMetaData().getDatabaseProductName().equals("H2");
        for(String action:new String[]{"UPDATE","DELETE"})sql(c,"CREATE TRIGGER report_plan_reference_"+action.toLowerCase()+" BEFORE "+action+" ON bda_report_plan_reference FOR EACH ROW "+(h2?"CALL 'com.ibc.bda.document.ReportPlanReferenceGuard'":"SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_PLAN_REFERENCE_IMMUTABLE'"));
    }
    private static void sql(Connection c,String query)throws SQLException{try(var s=c.createStatement()){s.execute(query);}}
}

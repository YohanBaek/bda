package db.migration;

import java.sql.*;
import org.flywaydb.core.api.migration.*;

/** Additive, nullable legacy-compatible review metadata. No data seed, approval or deletion. */
public class V47__template_mapping_review_metadata extends BaseJavaMigration {
    @Override public void migrate(Context context) throws Exception {
        var c=context.getConnection();
        // Stable Field ID/catalog FK already exist since V37. Preserve their nullable legacy contract.
        for(String column:new String[]{"catalog_entry_hash VARCHAR(64) NULL", "verification_json TEXT NULL", "verification_hash VARCHAR(64) NULL",
                "verified_by VARCHAR(50) NULL REFERENCES users(user_id)", "verified_at_utc TIMESTAMP NULL",
                "review_reason VARCHAR(300) NOT NULL DEFAULT ''"}) sql(c,"ALTER TABLE bda_template_binding_group ADD COLUMN "+column);
        sql(c,"ALTER TABLE bda_template_mapping_issue ADD COLUMN review_evidence VARCHAR(1000) NOT NULL DEFAULT ''");
    }
    private static void sql(Connection c,String statement)throws SQLException {try(var s=c.createStatement()){s.execute(statement);}}
}

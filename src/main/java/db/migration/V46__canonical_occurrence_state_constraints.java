package db.migration;

import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;

/** Extend the two legacy occurrence checks without relabeling any existing occurrence. */
public class V46__canonical_occurrence_state_constraints extends BaseJavaMigration {
    @Override public void migrate(Context context) throws Exception {
        Connection c = context.getConnection();
        boolean h2 = c.getMetaData().getDatabaseProductName().equals("H2");
        String schema = (h2 ? c.getSchema() : c.getCatalog()).toLowerCase(Locale.ROOT);
        var old = new ArrayList<String>();
        String query = "SELECT t.CONSTRAINT_NAME,c.CHECK_CLAUSE FROM information_schema.TABLE_CONSTRAINTS t JOIN information_schema.CHECK_CONSTRAINTS c ON c.CONSTRAINT_SCHEMA=t.CONSTRAINT_SCHEMA AND c.CONSTRAINT_NAME=t.CONSTRAINT_NAME"
                + (h2 ? "" : " AND c.TABLE_NAME=t.TABLE_NAME")
                + " WHERE LOWER(t.CONSTRAINT_SCHEMA)=? AND LOWER(t.TABLE_NAME)='bda_template_marker_occurrence' AND t.CONSTRAINT_TYPE='CHECK'";
        try (var p = c.prepareStatement(query)) {
            p.setString(1, schema);
            try (var r = p.executeQuery()) { while (r.next()) {
                String clause = r.getString(2).toUpperCase(Locale.ROOT);
                if (clause.contains("'PENDING_FIELD'") && clause.contains("'PENDING_REPEAT'") || clause.contains("'MAPPED'") && clause.contains("BINDING_GROUP_ID")) old.add(r.getString(1));
            }}
        }
        if (old.size() != 2) throw new SQLException("EXPECTED_TWO_LEGACY_OCCURRENCE_CHECKS");
        execute(c, "ALTER TABLE bda_template_marker_occurrence ADD CONSTRAINT ck_occurrence_states_v071 CHECK(CASE status WHEN 'PENDING_FIELD' THEN 1 WHEN 'PENDING_REPEAT' THEN 1 WHEN 'PENDING_CONDITION' THEN 1 WHEN 'TOC_ONLY' THEN 1 WHEN 'FIXED_TEXT' THEN 1 WHEN 'MAPPED' THEN 1 WHEN 'UNMAPPED' THEN 1 WHEN 'REVIEW_REQUIRED' THEN 1 WHEN 'AUTO_CONFIRMED' THEN 1 WHEN 'CONFIRMED' THEN 1 WHEN 'DEFERRED' THEN 1 ELSE 0 END=1)");
        execute(c, "ALTER TABLE bda_template_marker_occurrence ADD CONSTRAINT ck_occurrence_group_v071 CHECK(CASE status WHEN 'MAPPED' THEN CASE WHEN binding_group_id IS NOT NULL THEN 1 ELSE 0 END WHEN 'AUTO_CONFIRMED' THEN CASE WHEN binding_group_id IS NOT NULL THEN 1 ELSE 0 END WHEN 'CONFIRMED' THEN CASE WHEN binding_group_id IS NOT NULL THEN 1 ELSE 0 END WHEN 'UNMAPPED' THEN 1 WHEN 'REVIEW_REQUIRED' THEN 1 WHEN 'DEFERRED' THEN 1 ELSE CASE WHEN binding_group_id IS NULL THEN 1 ELSE 0 END END=1)");
        for (String name : old) {
            if (!name.matches("[A-Za-z0-9_]+")) throw new SQLException("UNSAFE_CONSTRAINT_NAME");
            execute(c, "ALTER TABLE bda_template_marker_occurrence DROP CONSTRAINT " + (h2 ? "\"" + name + "\"" : "`" + name + "`"));
        }
    }
    private void execute(Connection c, String sql) throws SQLException { try (var s = c.createStatement()) { s.execute(sql); } }
}

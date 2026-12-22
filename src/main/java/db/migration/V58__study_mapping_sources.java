package db.migration;

import com.ibc.bda.document.DocxInspector;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;
import tools.jackson.databind.json.JsonMapper;

/** Publishes direct study columns for the existing Study No. and study title identifiers. */
public class V58__study_mapping_sources extends BaseJavaMigration {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final List<String> ADAPTER_KEYS = List.of("authority_type", "authority_path", "physical_source_path",
            "read_adapter_id", "selector_json", "value_type", "dimension_code");

    @Override public void migrate(Context context) throws SQLException {
        var connection = context.getConnection();
        try (var update = connection.prepareStatement("""
                UPDATE bda_field_definition SET physical_source_path=?,read_adapter_id='STUDY_COLUMN',selector_json='{}',row_revision=row_revision+1
                WHERE field_key=? AND authority_type='STUDY' AND authority_path=? AND value_type='TEXT'
                """)) {
            for (String column : List.of("study_no", "title")) {
                update.setString(1, "bda_study." + column);
                update.setString(2, "study." + column);
                update.setString(3, column);
                if (update.executeUpdate() != 1) throw new SQLException("STUDY_MAPPING_FIELD_MISSING: " + column);
            }
        }

        var fields = rows(connection, "SELECT * FROM bda_field_definition ORDER BY field_key");
        for (var field : fields) {
            var adapter = new TreeMap<String,Object>();
            for (String key : ADAPTER_KEYS) adapter.put(key, field.get(key));
            field.put("read_adapter_revision", "META1:" + hash(JSON.writeValueAsString(adapter)));
        }
        var aliases = rows(connection, "SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String content = JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion", 1, "fields", fields, "aliases", aliases)));
        String catalog = UUID.randomUUID().toString();
        try (var insert = connection.prepareStatement("""
                INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason)
                SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V58 과제번호·과제명 물리 원천 공개' FROM bda_field_catalog_revision
                """)) {
            insert.setString(1, catalog);
            insert.setInt(2, fields.size());
            insert.setString(3, content);
            insert.setString(4, hash(content));
            insert.executeUpdate();
        }
        try (var insert = connection.prepareStatement("""
                INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256)
                VALUES(?,?,?,?,?)
                """)) {
            for (var field : fields) {
                String snapshot = JSON.writeValueAsString(field);
                insert.setString(1, catalog);
                insert.setObject(2, field.get("field_definition_id"));
                insert.setObject(3, field.get("field_key"));
                insert.setString(4, snapshot);
                insert.setString(5, hash(snapshot));
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private static String hash(String value) { return DocxInspector.hash(value.getBytes(StandardCharsets.UTF_8)); }

    private static List<Map<String,Object>> rows(Connection connection, String sql) throws SQLException {
        var rows = new ArrayList<Map<String,Object>>();
        try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
            var metadata = result.getMetaData();
            while (result.next()) {
                var row = new TreeMap<String,Object>();
                for (int column = 1; column <= metadata.getColumnCount(); column++) {
                    row.put(metadata.getColumnLabel(column).toLowerCase(Locale.ROOT), result.getObject(column));
                }
                rows.add(row);
            }
        }
        return rows;
    }
}

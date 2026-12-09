package db.migration;

import com.ibc.bda.document.DocxInspector;
import com.ibc.bda.document.StableFieldIdentity;
import com.ibc.bda.document.TemplateSourceRules;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes reviewed read-adapter metadata for the v0.7 template markers that had no source binding.
 * Only adapter metadata changes and up to five missing definitions are added. No business data is touched.
 */
public class V48__template_source_rules extends BaseJavaMigration {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private record NewField(String key, String label, String authorityType, String authorityPath, boolean editable, boolean naAllowed) { }

    @Override
    public void migrate(Context context) throws Exception {
        Connection c = context.getConnection();
        var missing = List.of(
                new NewField("facility.address", "시험기관 주소", "ORGANIZATION_SNAPSHOT", "TEST_FACILITY.address", false, false),
                new NewField("method.anticoagulant", "항응고제", "STUDY_FIELD", "", true, true),
                new NewField("method.preparation_method", "전처리법", "STUDY_FIELD", "", true, true),
                new NewField("document.status", "문서 상태", "DOCUMENT", "status", false, false),
                new NewField("phase1.assay_volume_unit", "검체 사용량 단위", "STUDY_FIELD", "phase1.assay_volume.unit_code", false, false));
        for (var field : missing) {
            insertIfMissing(c, field);
        }
        int updated = 0;
        for (var rule : TemplateSourceRules.all()) {
            updated += bind(c, rule);
        }
        if (updated != TemplateSourceRules.all().size()) {
            throw new IllegalStateException("V48 source rules expected " + TemplateSourceRules.all().size() + " field definitions but updated " + updated);
        }
        publish(c);
    }

    private static void insertIfMissing(Connection c, NewField field) throws SQLException {
        try (var p = c.prepareStatement("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=?")) {
            p.setString(1, field.key());
            try (var r = p.executeQuery()) {
                r.next();
                if (r.getInt(1) > 0) return;
            }
        }
        String sql = "INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,na_allowed,field_definition_id,immutable_allocation_key) VALUES(?,?,'TEXT',?,?,?,?,?,?)";
        try (var p = c.prepareStatement(sql)) {
            p.setString(1, field.key());
            p.setString(2, field.label());
            p.setString(3, field.authorityType());
            p.setString(4, field.authorityPath());
            p.setBoolean(5, field.editable());
            p.setBoolean(6, field.naAllowed());
            p.setString(7, StableFieldIdentity.id(field.key()));
            p.setString(8, StableFieldIdentity.allocation(field.key()));
            p.executeUpdate();
        }
        try (var p = c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")) {
            p.setString(1, field.key());
            p.setString(2, StableFieldIdentity.id(field.key()));
            p.executeUpdate();
        }
    }

    private static int bind(Connection c, TemplateSourceRules.Rule rule) throws Exception {
        String selector = JSON.writeValueAsString(new TreeMap<>(rule.selector()));
        try (var p = c.prepareStatement("UPDATE bda_field_definition SET physical_source_path=?,read_adapter_id=?,selector_json=? WHERE field_key=? AND value_type=?")) {
            p.setString(1, rule.physicalPath());
            p.setString(2, rule.adapter());
            p.setString(3, selector);
            p.setString(4, rule.fieldKey());
            p.setString(5, rule.valueType());
            return p.executeUpdate();
        }
    }

    private static void publish(Connection c) throws Exception {
        var fields = rows(c, "SELECT * FROM bda_field_definition ORDER BY field_key");
        for (var f : fields) {
            var adapter = new TreeMap<String, Object>();
            for (String k : List.of("authority_type", "authority_path", "physical_source_path", "read_adapter_id", "selector_json", "value_type", "dimension_code")) adapter.put(k, f.get(k));
            f.put("read_adapter_revision", "META1:" + hash(JSON.writeValueAsString(adapter)));
        }
        var aliases = rows(c, "SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String raw = JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion", 1, "fields", fields, "aliases", aliases)));
        String id = UUID.randomUUID().toString();
        String sql = "INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V48 템플릿 표식 원천 연결 규칙(종·매질·문서·기관·표준품·분석조건)' FROM bda_field_catalog_revision";
        try (var p = c.prepareStatement(sql)) {
            p.setString(1, id);
            p.setInt(2, fields.size());
            p.setString(3, raw);
            p.setString(4, hash(raw));
            p.executeUpdate();
        }
        for (var f : fields) {
            String value = JSON.writeValueAsString(f);
            try (var p = c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")) {
                p.setString(1, id);
                p.setObject(2, f.get("field_definition_id"));
                p.setObject(3, f.get("field_key"));
                p.setString(4, value);
                p.setString(5, hash(value));
                p.executeUpdate();
            }
        }
    }

    private static List<Map<String, Object>> rows(Connection c, String sql) throws SQLException {
        var out = new ArrayList<Map<String, Object>>();
        try (var s = c.createStatement(); var r = s.executeQuery(sql)) {
            var m = r.getMetaData();
            while (r.next()) {
                var row = new TreeMap<String, Object>();
                for (int n = 1; n <= m.getColumnCount(); n++) row.put(m.getColumnLabel(n).toLowerCase(Locale.ROOT), r.getObject(n));
                out.add(row);
            }
        }
        return out;
    }

    private static String hash(String s) {
        return DocxInspector.hash(s.getBytes(StandardCharsets.UTF_8));
    }
}

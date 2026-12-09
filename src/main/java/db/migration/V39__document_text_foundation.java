package db.migration;

import java.sql.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import com.ibc.bda.document.StableFieldIdentity;
import com.ibc.bda.document.DocxInspector;
import org.flywaydb.core.api.migration.*;
import tools.jackson.databind.json.JsonMapper;

/** Adds one canonical rich value to the existing field store. Does not reset any records. */
public class V39__document_text_foundation extends BaseJavaMigration {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    @Override public void migrate(Context context)throws Exception {
        Connection c=context.getConnection();boolean h2=c.getMetaData().getDatabaseProductName().equals("H2");
        for(String column:List.of("raw_ast_json LONGTEXT NULL","raw_display_text LONGTEXT NULL","resolved_ast_json LONGTEXT NULL",
            "resolved_text LONGTEXT NULL","dependency_snapshot_json LONGTEXT NULL","source_snapshot_hash VARCHAR(64) NULL",
            "parser_version VARCHAR(40) NULL","field_definition_id VARCHAR(36) NULL","catalog_revision_id VARCHAR(36) NULL",
            "template_binding_revision BIGINT NULL","updated_at_utc TIMESTAMP NULL"))sql(c,"ALTER TABLE bda_study_field ADD COLUMN "+column);
        sql(c,"ALTER TABLE bda_study_field ADD CONSTRAINT fk_text_catalog FOREIGN KEY(catalog_revision_id,field_definition_id,field_key) REFERENCES bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key)");
        sql(c,"ALTER TABLE bda_study_field ADD CONSTRAINT ck_text_canonical CHECK(CASE WHEN raw_ast_json IS NULL THEN CASE WHEN resolved_ast_json IS NULL AND parser_version IS NULL THEN 1 ELSE 0 END ELSE CASE WHEN resolved_ast_json IS NOT NULL AND resolved_text IS NOT NULL AND source_snapshot_hash IS NOT NULL AND parser_version IS NOT NULL AND field_definition_id IS NOT NULL AND catalog_revision_id IS NOT NULL AND template_binding_revision IS NOT NULL THEN 1 ELSE 0 END END=1)");
        for(String table:List.of("bda_audit_change","bda_document_snapshot"))for(String col:table.equals("bda_audit_change")?List.of("before_json","after_json"):List.of("content_json"))
            sql(c,"ALTER TABLE "+table+(h2?" ALTER COLUMN ":" MODIFY COLUMN ")+col+" LONGTEXT NOT NULL");
        sql(c,"ALTER TABLE bda_audit_change ADD COLUMN field_definition_id VARCHAR(36) NULL REFERENCES bda_field_definition(field_definition_id)");
        sql(c,"CREATE TABLE bda_document_text_request(document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),request_key VARCHAR(80) NOT NULL,actor_id VARCHAR(50) NOT NULL REFERENCES users(user_id),request_sha256 VARCHAR(64) NOT NULL,response_json TEXT NOT NULL,event_id VARCHAR(36) NULL REFERENCES ba_audit_events(event_id),created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,PRIMARY KEY(document_id,request_key))");
        for(String action:List.of("UPDATE","DELETE"))sql(c,h2?
            "CREATE TRIGGER text_request_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON bda_document_text_request FOR EACH ROW CALL 'db.migration.V37__stable_field_catalog$CatalogGuard'":
            "CREATE TRIGGER text_request_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON bda_document_text_request FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Document text request is immutable'");
        var labels=new LinkedHashMap<String,String>();labels.put("mvp.purpose.full","밸리데이션 목적 · 전체");labels.put("mvp.purpose.partial","밸리데이션 목적 · 부분");labels.put("mvp.method.description.full","분석방법 설명 · 전체");labels.put("mvp.method.description.partial","분석방법 설명 · 부분");
        for(var e:labels.entrySet())try(var p=c.prepareStatement("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,physical_source_path,read_adapter_id,selector_json,field_definition_id,immutable_allocation_key) VALUES(?,?,'RICH_TEXT_BLOCK','STUDY_FIELD','',TRUE,'bda_document_field_value.value_text','RICH_TEXT_SNAPSHOT',?,?,?)")) {
            p.setString(1,e.getKey());p.setString(2,e.getValue());p.setString(3,JSON.writeValueAsString(Map.of("field_key",e.getKey())));p.setString(4,StableFieldIdentity.id(e.getKey()));p.setString(5,StableFieldIdentity.allocation(e.getKey()));p.executeUpdate();
            try(var a=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){a.setString(1,e.getKey());a.setString(2,StableFieldIdentity.id(e.getKey()));a.executeUpdate();}
        }
        publish(c);
    }
    private static void publish(Connection c)throws SQLException {
        var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");
        for(var field:fields){var adapter=new TreeMap<String,Object>();for(String name:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(name,field.get(name));field.put("read_adapter_revision","META1:"+hash(JSON.writeValueAsString(adapter)));}
        var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String raw=JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),id=UUID.randomUUID().toString();long next;
        try(var s=c.createStatement();var r=s.executeQuery("SELECT COALESCE(MAX(revision_no),0)+1 FROM bda_field_catalog_revision")){r.next();next=r.getLong(1);}
        try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) VALUES(?,?,?,?,?,'V39 복합 문안 4개 입력 항목 추가')")){p.setString(1,id);p.setLong(2,next);p.setInt(3,fields.size());p.setString(4,raw);p.setString(5,hash(raw));p.executeUpdate();}
        for(var f:fields)try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){String value=JSON.writeValueAsString(f);p.setString(1,id);p.setObject(2,f.get("field_definition_id"));p.setObject(3,f.get("field_key"));p.setString(4,value);p.setString(5,hash(value));p.executeUpdate();}
    }
    private static List<Map<String,Object>> rows(Connection c,String query)throws SQLException {var result=new ArrayList<Map<String,Object>>();try(var s=c.createStatement();var r=s.executeQuery(query)){var m=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int i=1;i<=m.getColumnCount();i++)row.put(m.getColumnLabel(i).toLowerCase(Locale.ROOT),r.getObject(i));result.add(row);}}return result;}
    private static String hash(String value){return DocxInspector.hash(value.getBytes(StandardCharsets.UTF_8));}
    private static void sql(Connection c,String sql)throws SQLException{try(var s=c.createStatement()){s.execute(sql);}}
}

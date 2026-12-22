package db.migration;

import com.ibc.bda.document.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;
import tools.jackson.databind.json.JsonMapper;

/** Publishes four existing material label fields; never reclassifies masters or rewrites snapshots. */
public class V57__standard_material_label_sources extends BaseJavaMigration {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    @Override public void migrate(Context context)throws Exception {
        var c=context.getConnection();
        for(var rule:TemplateOperationalSourceRules.MATERIAL_LABELS){
            String id;
            try(var p=c.prepareStatement("SELECT field_definition_id FROM bda_field_definition WHERE field_key=? AND authority_type='RESOURCE_SNAPSHOT' AND value_type='TEXT'")){
                p.setString(1,rule.fieldKey());try(var r=p.executeQuery()){if(!r.next())throw new IllegalStateException("MATERIAL_LABEL_FIELD_MISSING");id=r.getString(1);}
            }
            try(var p=c.prepareStatement("UPDATE bda_field_definition SET physical_source_path=?,read_adapter_id=?,selector_json=? WHERE field_key=?")){
                p.setString(1,rule.physicalPath());p.setString(2,rule.adapter());p.setString(3,JSON.writeValueAsString(new TreeMap<>(rule.selector())));p.setString(4,rule.fieldKey());
                if(p.executeUpdate()!=1)throw new IllegalStateException("MATERIAL_LABEL_SOURCE_UPDATE_FAILED");
            }
            for(String alias:rule.markerAliases()){
                boolean exists;
                try(var p=c.prepareStatement("SELECT field_definition_id,state FROM bda_field_alias WHERE alias_path=?")){p.setString(1,alias);try(var r=p.executeQuery()){exists=r.next();if(exists&&(!id.equals(r.getString(1))||!"ACTIVE".equals(r.getString(2))))throw new IllegalStateException("MATERIAL_LABEL_ALIAS_CONFLICT");}}
                if(!exists)try(var p=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){p.setString(1,alias);p.setString(2,id);p.executeUpdate();}
            }
        }
        var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");
        for(var field:fields){var adapter=new TreeMap<String,Object>();for(String name:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(name,field.get(name));field.put("read_adapter_revision","META1:"+hash(JSON.writeValueAsString(adapter)));}
        var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String content=JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),catalog=UUID.randomUUID().toString();
        try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V57 표준물질 Lot/Batch 및 Purity/Assay 라벨 원천' FROM bda_field_catalog_revision")){p.setString(1,catalog);p.setInt(2,fields.size());p.setString(3,content);p.setString(4,hash(content));p.executeUpdate();}
        for(var field:fields){String raw=JSON.writeValueAsString(field);try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){p.setString(1,catalog);p.setObject(2,field.get("field_definition_id"));p.setObject(3,field.get("field_key"));p.setString(4,raw);p.setString(5,hash(raw));p.executeUpdate();}}
    }
    private static String hash(String value){return DocxInspector.hash(value.getBytes(StandardCharsets.UTF_8));}
    private static List<Map<String,Object>> rows(Connection c,String sql)throws SQLException {var list=new ArrayList<Map<String,Object>>();try(var p=c.createStatement();var r=p.executeQuery(sql)){var md=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int n=1;n<=md.getColumnCount();n++)row.put(md.getColumnLabel(n).toLowerCase(Locale.ROOT),r.getObject(n));list.add(row);}}return list;}
}

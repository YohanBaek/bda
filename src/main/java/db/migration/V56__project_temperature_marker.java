package db.migration;

import com.ibc.bda.document.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;
import tools.jackson.databind.json.JsonMapper;

/** Adds the user-confirmed temperature source; historical definitions and catalogs stay unchanged. */
public class V56__project_temperature_marker extends BaseJavaMigration {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    @Override public void migrate(Context context)throws Exception {
        var c=context.getConnection();String key="project.stability_temperature",id=StableFieldIdentity.id(key);
        try(var p=c.prepareStatement("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,required_value,na_allowed,field_definition_id,immutable_allocation_key,physical_source_path,read_adapter_id,selector_json) VALUES(?,'안정성 보관온도 (실온·냉장)','TEXT','PROJECT','stability_temperature',FALSE,FALSE,FALSE,?,?,'bda_project.stability_temperature','PROJECT_TEMPERATURE_LABEL',?)")){
            p.setString(1,key);p.setString(2,id);p.setString(3,StableFieldIdentity.allocation(key));p.setString(4,"{\"output\":\"ko_label\"}");p.executeUpdate();
        }
        for(String alias:List.of(key,"보관온도"))try(var p=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){p.setString(1,alias);p.setString(2,id);p.executeUpdate();}
        var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");
        for(var field:fields){var adapter=new TreeMap<String,Object>();for(String name:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(name,field.get(name));field.put("read_adapter_revision","META1:"+hash(JSON.writeValueAsString(adapter)));}
        var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String content=JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),catalog=UUID.randomUUID().toString();
        try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V56 사용자 확정: 보관온도는 과제 안정성 보관온도' FROM bda_field_catalog_revision")){p.setString(1,catalog);p.setInt(2,fields.size());p.setString(3,content);p.setString(4,hash(content));p.executeUpdate();}
        for(var field:fields){String raw=JSON.writeValueAsString(field);try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){p.setString(1,catalog);p.setObject(2,field.get("field_definition_id"));p.setObject(3,field.get("field_key"));p.setString(4,raw);p.setString(5,hash(raw));p.executeUpdate();}}
    }
    private static String hash(String value){return DocxInspector.hash(value.getBytes(StandardCharsets.UTF_8));}
    private static List<Map<String,Object>> rows(Connection c,String sql)throws SQLException {var list=new ArrayList<Map<String,Object>>();try(var p=c.createStatement();var r=p.executeQuery(sql)){var md=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int n=1;n<=md.getColumnCount();n++)row.put(md.getColumnLabel(n).toLowerCase(Locale.ROOT),r.getObject(n));list.add(row);}}return list;}
}

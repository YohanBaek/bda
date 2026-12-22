package db.migration;
import java.nio.charset.StandardCharsets;import java.sql.*;import java.util.*;
import org.flywaydb.core.api.migration.*;import tools.jackson.databind.json.JsonMapper;
import com.ibc.bda.document.*;
/** Stable field identity and all historical catalog/compile/snapshot rows are preserved. */
public class V55__template_alias_and_validation_source extends BaseJavaMigration {
 private static final JsonMapper JSON=JsonMapper.builder().build();
 @Override public void migrate(Context context)throws Exception {
  var c=context.getConnection();
  try(var s=c.prepareStatement("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,required_value,na_allowed,field_definition_id,immutable_allocation_key,physical_source_path,read_adapter_id,selector_json) VALUES('project.validation_type','분석 구분','TEXT','PROJECT','analysis_division_output',FALSE,FALSE,FALSE,?,?,'bda_study.validation_type_code_revision_id','PROJECT_CODE_REVISION_OUTPUT',?)")){s.setString(1,StableFieldIdentity.id("project.validation_type"));s.setString(2,StableFieldIdentity.allocation("project.validation_type"));s.setString(3,"{\"output\":\"output_en\"}");s.executeUpdate();}
  var names=new TreeMap<>(TemplateMarkerAliases.all());names.put("project.validation_type","project.validation_type");
  for(var alias:names.entrySet()){
   try(var q=c.prepareStatement("SELECT field_definition_id FROM bda_field_definition WHERE field_key=?")){q.setString(1,alias.getValue());try(var r=q.executeQuery()){if(!r.next())throw new IllegalStateException("ALIAS_FIELD_MISSING");String field=r.getString(1);
    try(var check=c.prepareStatement("SELECT field_definition_id FROM bda_field_alias WHERE alias_path=?")){check.setString(1,alias.getKey());try(var prior=check.executeQuery()){if(prior.next()){if(!field.equals(prior.getString(1)))throw new IllegalStateException("ALIAS_FIELD_CONFLICT");continue;}}}
    try(var s=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){s.setString(1,alias.getKey());s.setString(2,field);s.executeUpdate();}
   }}
  }
        var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");
        for(var f:fields){var adapter=new TreeMap<String,Object>();for(String k:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(k,f.get(k));f.put("read_adapter_revision","META1:"+hash(JSON.writeValueAsString(adapter)));}
        var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String content=JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),id=UUID.randomUUID().toString();
        try(var s=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V55 한글 표식 별칭 및 분석 구분 코드 원천' FROM bda_field_catalog_revision")){
            s.setString(1,id);s.setInt(2,fields.size());s.setString(3,content);s.setString(4,hash(content));s.executeUpdate();
        }
        for(var f:fields){String raw=JSON.writeValueAsString(f);try(var s=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){
            s.setString(1,id);s.setObject(2,f.get("field_definition_id"));s.setObject(3,f.get("field_key"));s.setString(4,raw);s.setString(5,hash(raw));s.executeUpdate();
        }}
 }
    private static String hash(String raw){return DocxInspector.hash(raw.getBytes(StandardCharsets.UTF_8));}
    private static List<Map<String,Object>> rows(Connection c,String sql)throws SQLException {
        var result=new ArrayList<Map<String,Object>>();try(var s=c.createStatement();var r=s.executeQuery(sql)){var md=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int i=1;i<=md.getColumnCount();i++)row.put(md.getColumnLabel(i).toLowerCase(Locale.ROOT),r.getObject(i));result.add(row);}}return result;
    }
}

package db.migration;
import java.sql.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.flywaydb.core.api.migration.*;import tools.jackson.databind.json.JsonMapper;import com.ibc.bda.document.*;

/** Adds read-only labels from existing project codes. No business code or template data is replaced. */
public class V42__project_code_label_fields extends BaseJavaMigration {
 public void migrate(Context context)throws Exception {
  Connection c=context.getConnection();var labels=new LinkedHashMap<String,String>();
  labels.put("role.analysis_director.label","분석책임자 역할명");labels.put("role.operation_director.label","운영책임자 역할명");labels.put("role.analyst.label","분석담당자 역할명");
  labels.put("schedule.ANALYSIS_START.label","분석 개시 일정명");labels.put("schedule.EXPERIMENT_START.label","실험 개시 일정명");labels.put("schedule.EXPERIMENT_END.label","실험 종료 일정명");labels.put("schedule.ANALYSIS_END.label","분석 종료 일정명");
  for(var e:labels.entrySet()){
   String key=e.getKey(),group=key.startsWith("role.")?"PROJECT_PERSONNEL_ROLE":"PROJECT_SCHEDULE_TYPE",code=key.startsWith("schedule.")?key.split("\\.")[1]:switch(key){case "role.analysis_director.label"->"ANALYSIS_DIRECTOR";case "role.operation_director.label"->"OPERATION_DIRECTOR";default->"ANALYST";};
   try(var p=c.prepareStatement("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,physical_source_path,read_adapter_id,selector_json,field_definition_id,immutable_allocation_key) VALUES(?,?,'TEXT','PROJECT',?,FALSE,'system_codes.code_name','PROJECT_CODE_LABEL',?,?,?)")){
    p.setString(1,key);p.setString(2,e.getValue());p.setString(3,"operations.codeLabels."+group+"."+code);p.setString(4,"{\"group_code\":\""+group+"\",\"code_value\":\""+code+"\"}");p.setString(5,StableFieldIdentity.id(key));p.setString(6,StableFieldIdentity.allocation(key));p.executeUpdate();
   }
   try(var p=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){p.setString(1,key);p.setString(2,StableFieldIdentity.id(key));p.executeUpdate();}
  }
  publish(c);
 }
 private static void publish(Connection c)throws SQLException{
  var json=JsonMapper.builder().build();var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");for(var f:fields){var a=new TreeMap<String,Object>();for(String k:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))a.put(k,f.get(k));f.put("read_adapter_revision","META1:"+hash(json.writeValueAsString(a)));}var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");String raw=json.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),id=UUID.randomUUID().toString();
  try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V42 과제 담당자 역할·분석 일정 코드명 출력 항목 추가' FROM bda_field_catalog_revision")){p.setString(1,id);p.setInt(2,fields.size());p.setString(3,raw);p.setString(4,hash(raw));p.executeUpdate();}
  for(var f:fields)try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){String value=json.writeValueAsString(f);p.setString(1,id);p.setObject(2,f.get("field_definition_id"));p.setObject(3,f.get("field_key"));p.setString(4,value);p.setString(5,hash(value));p.executeUpdate();}
 }
 private static List<Map<String,Object>> rows(Connection c,String sql)throws SQLException{var out=new ArrayList<Map<String,Object>>();try(var s=c.createStatement();var r=s.executeQuery(sql)){var m=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int n=1;n<=m.getColumnCount();n++)row.put(m.getColumnLabel(n).toLowerCase(Locale.ROOT),r.getObject(n));out.add(row);}}return out;}
 private static String hash(String s){return DocxInspector.hash(s.getBytes(StandardCharsets.UTF_8));}
 private static void sql(Connection c,String sql)throws SQLException{try(var s=c.createStatement()){s.execute(sql);}}
}

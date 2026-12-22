import java.sql.*;import java.nio.file.*;import java.util.*;import org.flywaydb.core.Flyway;import tools.jackson.databind.json.JsonMapper;
/** Documentation-only schema reconstruction; fixed isolated H2 URL, no Spring/environment/configuration. */
public class SchemaDoc {
 static final List<Map<String,Object>> delta=new ArrayList<>(); static Map<String,Map<String,Object>> prior=new TreeMap<>();
 static final Map<String,String> first=new TreeMap<>(),last=new TreeMap<>();
 static class Trace implements org.flywaydb.core.api.callback.Callback {
 public boolean supports(org.flywaydb.core.api.callback.Event e,org.flywaydb.core.api.callback.Context c){return e==org.flywaydb.core.api.callback.Event.AFTER_EACH_MIGRATE;}
 public boolean canHandleInTransaction(org.flywaydb.core.api.callback.Event e,org.flywaydb.core.api.callback.Context c){return true;}
 public String getCallbackName(){return "documentation-metadata-only";}
 public void handle(org.flywaydb.core.api.callback.Event e,org.flywaydb.core.api.callback.Context c){try{
 var rows=new ArrayList<Map<String,Object>>();try(var q=c.getConnection().getMetaData().getTables(null,"public","bda_field_definition",null)){if(q.next())rows.addAll(query(c.getConnection(),"SELECT * FROM bda_field_definition ORDER BY field_key"));}
 var now=new TreeMap<String,Map<String,Object>>();String v=c.getMigrationInfo().getVersion().toString();int added=0,changed=0;
 for(var f:rows){String k=f.get("field_key").toString();now.put(k,f);if(!prior.containsKey(k)){first.put(k,v);added++;}if(!f.equals(prior.get(k))){last.put(k,v);changed++;}}
 delta.add(Map.of("version",v,"field_count",rows.size(),"added",added,"changed",changed));prior=now;
 }catch(Exception ex){throw new IllegalStateException("DOCUMENT_METADATA_SNAPSHOT_FAILED",ex);}}
 }
 static List<Map<String,Object>> query(Connection c,String sql)throws Exception{var a=new ArrayList<Map<String,Object>>();try(var s=c.createStatement();var q=s.executeQuery(sql)){var m=q.getMetaData();while(q.next()){var row=new LinkedHashMap<String,Object>();for(int i=1;i<=m.getColumnCount();i++){Object v=q.getObject(i);row.put(m.getColumnLabel(i).toLowerCase(),v==null?null:v instanceof Number||v instanceof Boolean?v:v.toString());}a.add(row);}}return a;}
 public static void main(String[] args)throws Exception{
 String url="jdbc:h2:mem:bda_final_definition_20261214;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
 Flyway.configure().dataSource(url,"sa","").cleanDisabled(true).baselineOnMigrate(false).callbacks(new Trace()).load().migrate();
 try(var c=DriverManager.getConnection(url,"sa","")){
 if(!c.getMetaData().getURL().startsWith("jdbc:h2:mem:bda_final_definition_20261214"))throw new IllegalStateException();
 var d=new LinkedHashMap<String,Object>();d.put("environment","ISOLATED_H2_MIGRATION_RECONSTRUCTION_NOT_LOCAL_MARIADB");
 d.put("columns",query(c,"SELECT table_name,column_name,ordinal_position,data_type,character_maximum_length,numeric_precision,numeric_scale,is_nullable,column_default,is_identity,is_generated,generation_expression FROM information_schema.columns WHERE table_schema='public' ORDER BY table_name,ordinal_position"));
 d.put("tables",query(c,"SELECT table_name,table_type FROM information_schema.tables WHERE table_schema='public' ORDER BY table_name"));
 d.put("constraints",query(c,"SELECT constraint_name,constraint_type,table_name FROM information_schema.table_constraints WHERE constraint_schema='public' ORDER BY table_name,constraint_name"));
 d.put("key_columns",query(c,"SELECT constraint_name,table_name,column_name,ordinal_position,position_in_unique_constraint FROM information_schema.key_column_usage WHERE constraint_schema='public' ORDER BY table_name,constraint_name,ordinal_position"));
 d.put("fk_relations",query(c,"SELECT constraint_name,unique_constraint_name,match_option,update_rule,delete_rule FROM information_schema.referential_constraints WHERE constraint_schema='public' ORDER BY constraint_name"));
 d.put("checks",query(c,"SELECT constraint_name,check_clause FROM information_schema.check_constraints WHERE constraint_schema='public' ORDER BY constraint_name"));
 d.put("indexes",query(c,"SELECT table_name,index_name,index_type_name,is_generated FROM information_schema.indexes WHERE table_schema='public' ORDER BY table_name,index_name"));
 d.put("index_columns",query(c,"SELECT table_name,index_name,column_name,ordinal_position,ordering_specification,is_unique FROM information_schema.index_columns WHERE table_schema='public' ORDER BY table_name,index_name,ordinal_position"));
 d.put("triggers",query(c,"SELECT trigger_name,event_manipulation,event_object_table,action_timing,java_class FROM information_schema.triggers WHERE trigger_schema='public' ORDER BY event_object_table,trigger_name,event_manipulation"));
 d.put("views",query(c,"SELECT table_name,view_definition FROM information_schema.views WHERE table_schema='public' ORDER BY table_name"));
 d.put("fields",query(c,"SELECT * FROM bda_field_definition ORDER BY field_key"));
 d.put("code_groups",query(c,"SELECT group_code,code_value,code_name,is_active FROM system_codes ORDER BY group_code,code_value"));
 d.put("roles",query(c,"SELECT * FROM system_role_types"));d.put("actions",query(c,"SELECT * FROM system_action_types"));
 d.put("rules",com.ibc.bda.document.TemplateSourceRules.all());
 d.put("field_migration_counts",delta);d.put("field_first_migration",first);d.put("field_last_changed_migration",last);
 d.put("history",query(c,"SELECT version,description,type,success FROM flyway_schema_history ORDER BY installed_rank"));
 Files.writeString(Path.of(args[0]),JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(d));
 System.out.println("SCHEMA_DEFINITION_EXPORTED; real DB/config/application not accessed");}}
}

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import tools.jackson.databind.json.JsonMapper;

/** Documentation-only SELECT inspection. Does not start BDA or invoke any setup/migration service. */
public final class LiveSchemaRead {
 static int queryNo=0;
 static List<Map<String,Object>> rows(Connection c,String sql)throws Exception {
  if(!sql.stripLeading().toUpperCase(Locale.ROOT).startsWith("SELECT "))throw new IllegalArgumentException("SELECT_REQUIRED");
  System.out.println("SELECT_STAGE_"+(++queryNo)+"_START");
  var out=new ArrayList<Map<String,Object>>();
  try(var s=c.createStatement()){s.setQueryTimeout(40);try(var r=s.executeQuery(sql)){var md=r.getMetaData();while(r.next()){var m=new LinkedHashMap<String,Object>();for(int i=1;i<=md.getColumnCount();i++){Object v=r.getObject(i);m.put(md.getColumnLabel(i).toLowerCase(Locale.ROOT),v==null?null:v instanceof Number||v instanceof Boolean?v:v.toString());}out.add(m);}}}System.out.println("SELECT_STAGE_"+queryNo+"_ROWS="+out.size());return out;
 }
 public static void main(String[] args){try{inspect(Path.of(args[0]),Path.of(args[1]));}catch(Exception e){System.err.println("READ_ONLY_INSPECTION_FAILED: "+e.getClass().getSimpleName());if(e instanceof SQLException q)System.err.println("SQLSTATE="+q.getSQLState()+"; vendorCode="+q.getErrorCode());System.exit(1);}}
 static void inspect(Path root,Path output)throws Exception {
  var env=new StandardEnvironment();var loader=new YamlPropertySourceLoader();
  for(var p:List.of(root.resolve("src/main/resources/application.yaml"),root.resolve("application-local.yaml")))if(Files.exists(p))for(var s:loader.load(p.toString(),new FileSystemResource(p)))env.getPropertySources().addFirst(s);
  String url=env.getRequiredProperty("spring.datasource.url");
  if(!url.matches("^jdbc:mariadb://(?:localhost|127\\.0\\.0\\.1):3306/bda(?:\\?.*)?$"))throw new IllegalStateException("LOCAL_BDA_TARGET_REQUIRED");
  try(var c=DriverManager.getConnection(url,env.getRequiredProperty("spring.datasource.username"),env.getProperty("spring.datasource.password",""))){
   c.setReadOnly(true);try(var s=c.createStatement()){s.execute("START TRANSACTION READ ONLY");}
   var j=new LinkedHashMap<String,Object>();j.put("inspection_at_utc",java.time.Instant.now().toString());j.put("environment","LOCAL_MARIADB_BDA_SELECT_ONLY");
   j.put("server",rows(c,"SELECT VERSION() server_version,@@session.tx_read_only transaction_read_only"));
   j.put("tables",rows(c,"SELECT table_name,table_type,engine,table_collation,table_comment FROM information_schema.tables WHERE table_schema='bda' ORDER BY table_name"));
   j.put("columns",rows(c,"SELECT table_name,column_name,ordinal_position,data_type,column_type,is_nullable,column_default,extra,column_comment,character_set_name,collation_name,generation_expression FROM information_schema.columns WHERE table_schema='bda' ORDER BY table_name,ordinal_position"));
   j.put("constraints",rows(c,"SELECT table_name,constraint_name,constraint_type FROM information_schema.table_constraints WHERE constraint_schema='bda' ORDER BY table_name,constraint_name"));
   j.put("key_columns",rows(c,"SELECT table_name,constraint_name,column_name,ordinal_position,position_in_unique_constraint,referenced_table_name,referenced_column_name FROM information_schema.key_column_usage WHERE constraint_schema='bda' ORDER BY table_name,constraint_name,ordinal_position"));
   j.put("fk_relations",rows(c,"SELECT table_name,constraint_name,referenced_table_name,unique_constraint_name,update_rule,delete_rule,match_option FROM information_schema.referential_constraints WHERE constraint_schema='bda' ORDER BY table_name,constraint_name"));
   j.put("indexes",rows(c,"SELECT table_name,index_name,non_unique,seq_in_index,column_name,collation,index_type,sub_part FROM information_schema.statistics WHERE table_schema='bda' ORDER BY table_name,index_name,seq_in_index"));
   j.put("checks",rows(c,"SELECT table_name,constraint_name,check_clause FROM information_schema.check_constraints WHERE constraint_schema='bda' ORDER BY table_name,constraint_name"));
   j.put("triggers",rows(c,"SELECT trigger_name,event_manipulation,event_object_table,action_timing,action_statement FROM information_schema.triggers WHERE trigger_schema='bda' ORDER BY event_object_table,trigger_name"));
   j.put("views",rows(c,"SELECT table_name,view_definition,check_option,is_updatable,security_type FROM information_schema.views WHERE table_schema='bda' ORDER BY table_name"));
   j.put("history",rows(c,"SELECT installed_rank,version,description,type,script,checksum,success FROM flyway_schema_history ORDER BY installed_rank"));
   j.put("global_privileges",rows(c,"SELECT privilege_type,is_grantable FROM information_schema.user_privileges WHERE grantee=CONCAT(CHAR(39),REPLACE(CURRENT_USER(),'@',CONCAT(CHAR(39),'@',CHAR(39))),CHAR(39)) ORDER BY privilege_type"));
   j.put("schema_privileges",rows(c,"SELECT privilege_type,is_grantable FROM information_schema.schema_privileges WHERE table_schema='bda' AND grantee=CONCAT(CHAR(39),REPLACE(CURRENT_USER(),'@',CONCAT(CHAR(39),'@',CHAR(39))),CHAR(39)) ORDER BY privilege_type"));
   j.put("table_privileges",rows(c,"SELECT table_name,privilege_type,is_grantable FROM information_schema.table_privileges WHERE table_schema='bda' AND grantee=CONCAT(CHAR(39),REPLACE(CURRENT_USER(),'@',CONCAT(CHAR(39),'@',CHAR(39))),CHAR(39)) ORDER BY table_name,privilege_type"));
   j.put("fields",rows(c,"SELECT field_key,label,value_type,authority_type,authority_path,dimension_code,na_allowed,required_value,editable,row_revision,physical_source_path,read_adapter_id,selector_json,field_definition_id,immutable_allocation_key FROM bda_field_definition ORDER BY field_key"));
   j.put("field_catalog_history",rows(c,"SELECT revision_no,definition_count,sha256 FROM bda_field_catalog_revision ORDER BY revision_no"));
   j.put("field_first_catalog",rows(c,"SELECT e.field_key,MIN(c.revision_no) first_catalog_revision FROM bda_field_catalog_entry e JOIN bda_field_catalog_revision c ON c.catalog_revision_id=e.catalog_revision_id GROUP BY e.field_key ORDER BY e.field_key"));
   j.put("mapping_integrity",rows(c,"SELECT COUNT(*) total,SUM(CASE WHEN o.status='CONFIRMED' AND o.semantic_confirmed=TRUE AND g.binding_group_id IS NOT NULL AND g.verification_hash IS NOT NULL AND g.catalog_revision_id IS NOT NULL THEN 1 ELSE 0 END) technically_confirmed FROM bda_template_marker_occurrence o JOIN bda_document_template t ON t.template_id=o.template_id LEFT JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE t.sha256='a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473'"));
   j.put("menus",rows(c,"SELECT menu_id,menu_name,menu_url,menu_group,required_role,is_active FROM system_menus ORDER BY menu_id"));
   j.put("templates",rows(c,"SELECT template_id,document_type,form_no,template_revision,status,sha256,contract_version,mapping_approval_state FROM bda_document_template ORDER BY document_type,template_revision"));
   j.put("template_mapping_counts",rows(c,"SELECT template_id,status,COUNT(*) occurrence_count FROM bda_template_marker_occurrence GROUP BY template_id,status ORDER BY template_id,status"));
   j.put("compile_counts",rows(c,"SELECT template_id,COUNT(*) compile_count FROM bda_word_program_compile GROUP BY template_id"));
   j.put("document_status_counts",rows(c,"SELECT document_type,status,COUNT(*) document_count FROM bda_study_document GROUP BY document_type,status"));
   j.put("project_schedule_consistency",rows(c,"SELECT COUNT(*) total_rows,SUM(CASE WHEN s.analysis_start IS NULL THEN 1 ELSE 0 END) legacy_start_null FROM bda_study s"));
   j.put("template_storage_verification",rows(c,"SELECT t.template_revision,t.contract_version,t.sha256 declared_template_sha256,o.sha256 declared_object_sha256,SHA2(o.content,256) actual_content_sha256,o.byte_size declared_byte_size,OCTET_LENGTH(o.content) actual_byte_size FROM bda_document_template t JOIN bda_storage_object o ON o.object_id=t.storage_object_id ORDER BY t.template_revision"));
   j.put("analysis_start_consistency",rows(c,"SELECT COUNT(*) study_rows,SUM(CASE WHEN ps.schedule_id IS NOT NULL THEN 1 ELSE 0 END) planned_schedule_rows,SUM(CASE WHEN NOT (s.analysis_start <=> ps.planned_date) THEN 1 ELSE 0 END) legacy_vs_planned_mismatch FROM bda_study s LEFT JOIN bda_project_schedule ps ON ps.project_id=s.project17_id AND ps.schedule_code_id IN (SELECT code_id FROM system_codes WHERE group_code='PROJECT_SCHEDULE_TYPE' AND code_value='ANALYSIS_START')"));
   var lookups=new LinkedHashMap<String,Object>();
   for(String table:List.of("bda_analysis_kind","bda_analysis_revision_status","bda_binding_status","bda_block_content_policy","bda_comment_candidate_category","bda_document_status","bda_document_type","bda_field_value_state","bda_mvr_report_kind","bda_project_type","bda_report_result_qualifier","bda_report_source_mode","bda_report_validation_state","bda_report_value_type","bda_report_mapping_layer","bda_resolution_status","bda_resolution_type","bda_section_data_status","bda_study_status","bda_template_status","signature_state_types","system_action_types","system_role_types"))lookups.put(table,rows(c,"SELECT * FROM "+table));
   j.put("lookup_values",lookups);
   j.put("system_code_definitions",rows(c,"SELECT code_id,group_code,code_value,code_name,sort_order,is_active FROM system_codes ORDER BY group_code,sort_order,code_value"));
   c.rollback();Files.writeString(output,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(j));
   System.out.println("LOCAL_MARIADB_SELECT_ONLY_EXPORTED; credentials and business rows excluded");
  }
 }
}

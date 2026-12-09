package db.migration;

import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;
import com.ibc.bda.document.StableFieldIdentity;
import com.ibc.bda.document.DocxInspector;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;

/** Reuses the resource master and Word mapping tables. New usages belong to a Study. */
public class V41__limited_collection_tables extends BaseJavaMigration {
 @Override public void migrate(Context context)throws Exception {
  var c=context.getConnection();
  sql(c,"ALTER TABLE bda_word_program_config ADD COLUMN execution_policy VARCHAR(32) NOT NULL DEFAULT 'LEGACY_V021'");
  sql(c,"ALTER TABLE bda_word_program_map ADD COLUMN collection_json TEXT NULL");
  sql(c,"ALTER TABLE bda_document_template ADD COLUMN test_enabled BOOLEAN NOT NULL DEFAULT FALSE");
  sql(c,"CREATE TABLE bda_study_resource_set(study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),role_code VARCHAR(24) NOT NULL CHECK(CASE role_code WHEN 'REAGENT' THEN 1 WHEN 'EQUIPMENT' THEN 1 ELSE 0 END=1),row_revision BIGINT NOT NULL DEFAULT 0,PRIMARY KEY(study_id,role_code))");
  sql(c,"CREATE TABLE bda_study_resource_use(use_id VARCHAR(36) PRIMARY KEY,study_id VARCHAR(36) NOT NULL,role_code VARCHAR(24) NOT NULL,usage_key VARCHAR(180) NOT NULL,resource_id VARCHAR(36) NOT NULL,resource_revision_id VARCHAR(36) NOT NULL,lot_id VARCHAR(36) NULL,lot_revision_id VARCHAR(36) NULL,display_order INT NOT NULL CHECK(display_order>0),include_in_document BOOLEAN NOT NULL DEFAULT TRUE,usage_state VARCHAR(12) NOT NULL DEFAULT 'ACTIVE' CHECK(CASE usage_state WHEN 'ACTIVE' THEN 1 WHEN 'INACTIVE' THEN 1 ELSE 0 END=1),row_revision BIGINT NOT NULL DEFAULT 0,content_json TEXT NOT NULL,content_hash VARCHAR(64) NOT NULL,source_document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_by VARCHAR(50) NULL REFERENCES users(user_id),updated_at_utc TIMESTAMP NULL,FOREIGN KEY(study_id,role_code) REFERENCES bda_study_resource_set(study_id,role_code),FOREIGN KEY(resource_id,resource_revision_id) REFERENCES bda_resource_revision(resource_id,resource_revision_id),FOREIGN KEY(resource_id,lot_id) REFERENCES bda_resource_lot(resource_id,lot_id),FOREIGN KEY(lot_id,lot_revision_id) REFERENCES bda_resource_lot_revision(lot_id,lot_revision_id),UNIQUE(study_id,role_code,usage_key))");
  sql(c,"CREATE INDEX idx_study_resource_order ON bda_study_resource_use(study_id,role_code,display_order,use_id)");
  var fields=new LinkedHashMap<String,String>();
  fields.put("reagent.name","시약명");fields.put("reagent.cas_no","시약 CAS 번호");fields.put("reagent.specification","시약 규격");fields.put("reagent.manufacturer","시약 제조사");
  fields.put("equipment.name","기기명");fields.put("equipment.model","기기 모델");fields.put("equipment.manufacturer","기기 제조사");fields.put("equipment.country","기기 제조국");
  for(var e:fields.entrySet()){
   String key="collection."+e.getKey(),role=e.getKey().substring(0,e.getKey().indexOf('.')).toUpperCase(Locale.ROOT),cell=e.getKey().substring(e.getKey().indexOf('.')+1);
   try(var p=c.prepareStatement("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,physical_source_path,read_adapter_id,selector_json,field_definition_id,immutable_allocation_key) VALUES(?,?,'TEXT','RESOURCE_SNAPSHOT',?,FALSE,?,'COLLECTION_ITEM',?,?,?)")){
    p.setString(1,key);p.setString(2,e.getValue());p.setString(3,role+".item."+cell);p.setString(4,"bda_study_resource_use.content_json");p.setString(5,"{\"role\":\""+role+"\",\"output_key\":\""+cell+"\"}");p.setString(6,StableFieldIdentity.id(key));p.setString(7,StableFieldIdentity.allocation(key));p.executeUpdate();
   }
   try(var p=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){p.setString(1,key);p.setString(2,StableFieldIdentity.id(key));p.executeUpdate();}
  }
  publish(c);
 }
 private static void publish(Connection c)throws SQLException{
  var json=JsonMapper.builder().build();var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");for(var f:fields){var a=new TreeMap<String,Object>();for(String k:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))a.put(k,f.get(k));f.put("read_adapter_revision","META1:"+hash(json.writeValueAsString(a)));}var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");String raw=json.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),id=UUID.randomUUID().toString();
  try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V41 시약·기기 표 8개 출력 열 추가' FROM bda_field_catalog_revision")){p.setString(1,id);p.setInt(2,fields.size());p.setString(3,raw);p.setString(4,hash(raw));p.executeUpdate();}
  for(var f:fields)try(var p=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){String value=json.writeValueAsString(f);p.setString(1,id);p.setObject(2,f.get("field_definition_id"));p.setObject(3,f.get("field_key"));p.setString(4,value);p.setString(5,hash(value));p.executeUpdate();}
 }
 private static List<Map<String,Object>> rows(Connection c,String sql)throws SQLException{var out=new ArrayList<Map<String,Object>>();try(var s=c.createStatement();var r=s.executeQuery(sql)){var m=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int n=1;n<=m.getColumnCount();n++)row.put(m.getColumnLabel(n).toLowerCase(Locale.ROOT),r.getObject(n));out.add(row);}}return out;}
 private static String hash(String s){return DocxInspector.hash(s.getBytes(StandardCharsets.UTF_8));}
 private static void sql(Connection c,String sql)throws SQLException{try(var s=c.createStatement()){s.execute(sql);}}
}

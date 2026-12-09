package db.migration;

import com.ibc.bda.document.StableFieldIdentity;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.h2.api.Trigger;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;

/** Additive identity/catalog foundation. Does not rewrite any prior input/mapping snapshot. */
public class V37__stable_field_catalog extends BaseJavaMigration {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private static final UUID CATALOG_NAMESPACE=UUID.fromString("778b4b65-5eb6-5af4-bb6d-9f0c3cc619a4");
    private static void sql(Connection c,String query)throws SQLException{try(var s=c.createStatement()){s.execute(query);}}
    private static String hash(String data)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8)));}
    @SuppressWarnings("unchecked")
    private static Map<String,Map<String,Object>> reviewedIdentities()throws Exception{
        try(var input=V37__stable_field_catalog.class.getResourceAsStream("/db/catalog/v021-existing-field-identities.json")){
            if(input==null)throw new IllegalStateException("Reviewed field identity resource missing");
            var seed=JSON.readValue(input,Map.class);
            if(!StableFieldIdentity.namespaceId().equals(seed.get("namespace")))throw new IllegalStateException("Reviewed identity namespace mismatch");
            var result=new TreeMap<String,Map<String,Object>>();
            for(var row:(List<Map<String,Object>>)seed.get("fields")){
                String key=(String)row.get("field_key");
                if(!StableFieldIdentity.id(key).equals(row.get("field_definition_id"))||!StableFieldIdentity.allocation(key).equals(row.get("immutable_allocation_key"))||result.put(key,row)!=null)throw new IllegalStateException("Reviewed field identity mismatch");
            }
            if(result.size()!=54)throw new IllegalStateException("Expected 54 reviewed existing field identities");
            return result;
        }
    }
    @Override public void migrate(Context context)throws Exception{
        Connection c=context.getConnection();String product=c.getMetaData().getDatabaseProductName();boolean h2=product.equals("H2");
        if(!h2&&!product.contains("MariaDB")&&!product.contains("MySQL"))throw new SQLException("Unsupported field catalog database");
        var reviewed=reviewedIdentities();
        sql(c,"ALTER TABLE bda_field_definition ADD COLUMN field_definition_id VARCHAR(36) NULL");
        sql(c,"ALTER TABLE bda_field_definition ADD COLUMN immutable_allocation_key VARCHAR(200) NULL");
        var keys=new ArrayList<String>();
        try(var s=c.createStatement();var r=s.executeQuery("SELECT field_key FROM bda_field_definition ORDER BY field_key")){while(r.next())keys.add(r.getString(1));}
        // The seed verifies allocation provenance only. It never inserts the 17 proposed fields/adapters.
        for(String key:keys)try(var s=c.prepareStatement("UPDATE bda_field_definition SET field_definition_id=?,immutable_allocation_key=? WHERE field_key=?")){
            s.setString(1,StableFieldIdentity.id(key));s.setString(2,StableFieldIdentity.allocation(key));s.setString(3,key);s.executeUpdate();
        }
        // Clean installations may not yet contain fields supplied by later runtime/import setup.
        // Validate the reviewed identities without inventing any missing field definitions.
        sql(c,"ALTER TABLE bda_field_definition "+(h2?"ALTER COLUMN":"MODIFY COLUMN")+" field_definition_id VARCHAR(36) NOT NULL");
        sql(c,"ALTER TABLE bda_field_definition "+(h2?"ALTER COLUMN":"MODIFY COLUMN")+" immutable_allocation_key VARCHAR(200) NOT NULL");
        sql(c,"ALTER TABLE bda_field_definition ADD CONSTRAINT uq_field_stable_id UNIQUE(field_definition_id)");
        sql(c,"ALTER TABLE bda_field_definition ADD CONSTRAINT uq_field_allocation UNIQUE(immutable_allocation_key)");
        sql(c,"CREATE TABLE bda_field_catalog_revision(catalog_revision_id VARCHAR(36) PRIMARY KEY,revision_no BIGINT NOT NULL UNIQUE,definition_count INT NOT NULL,content_json LONGTEXT NOT NULL,sha256 VARCHAR(64) NOT NULL,publication_reason VARCHAR(300) NOT NULL,created_by VARCHAR(50) NULL,created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,CHECK(definition_count>=0))");
        sql(c,"CREATE TABLE bda_field_catalog_entry(catalog_revision_id VARCHAR(36) NOT NULL,field_definition_id VARCHAR(36) NOT NULL,field_key VARCHAR(100) NOT NULL,snapshot_json TEXT NOT NULL,sha256 VARCHAR(64) NOT NULL,PRIMARY KEY(catalog_revision_id,field_definition_id),UNIQUE(catalog_revision_id,field_definition_id,field_key),FOREIGN KEY(catalog_revision_id) REFERENCES bda_field_catalog_revision(catalog_revision_id),FOREIGN KEY(field_definition_id) REFERENCES bda_field_definition(field_definition_id))");
        sql(c,"CREATE INDEX idx_catalog_entry_key ON bda_field_catalog_entry(catalog_revision_id,field_key)");
        // CASE avoids H2 2.4 retaining a migration session in an optimized IN-set comparator.
        sql(c,"CREATE TABLE bda_field_alias(alias_path VARCHAR(150) PRIMARY KEY,field_definition_id VARCHAR(36) NOT NULL REFERENCES bda_field_definition(field_definition_id),state VARCHAR(12) NOT NULL,created_by VARCHAR(50) NULL,created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,retired_at_utc TIMESTAMP NULL,CONSTRAINT ck_field_alias_state CHECK(CASE state WHEN 'ACTIVE' THEN 1 WHEN 'RETIRED' THEN 1 ELSE 0 END=1))");
        sql(c,"CREATE INDEX idx_field_alias_owner ON bda_field_alias(field_definition_id,state)");
        var fields=new ArrayList<Map<String,Object>>();
        try(var s=c.createStatement();var r=s.executeQuery("SELECT * FROM bda_field_definition")){
            var metadata=r.getMetaData();
            while(r.next()){
                var row=new TreeMap<String,Object>();
                for(int i=1;i<=metadata.getColumnCount();i++)row.put(metadata.getColumnLabel(i).toLowerCase(Locale.ROOT),r.getObject(i));
                var adapter=new TreeMap<String,Object>();
                for(String name:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(name,row.get(name));
                row.put("read_adapter_revision","META1:"+hash(JSON.writeValueAsString(adapter)));fields.add(row);
            }
        }
        fields.sort(Comparator.comparing(f->f.get("field_key").toString()));
        var aliases=new TreeMap<String,String>();var physicalOwners=new TreeMap<String,Set<String>>();
        for(var field:fields){
            String key=field.get("field_key").toString(),id=field.get("field_definition_id").toString();aliases.put(key,id);
            Object physical=field.get("physical_source_path");if(physical!=null&&!physical.toString().isBlank())physicalOwners.computeIfAbsent(physical.toString(),ignored->new HashSet<>()).add(id);
        }
        // A shared physical path (person/organization role etc.) is display-only and requires context.
        for(var entry:physicalOwners.entrySet())if(entry.getValue().size()==1){String owner=entry.getValue().iterator().next();if(!aliases.containsKey(entry.getKey())||aliases.get(entry.getKey()).equals(owner))aliases.put(entry.getKey(),owner);}
        var aliasRows=new ArrayList<Map<String,Object>>();
        for(var entry:aliases.entrySet()){
            try(var s=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES(?,?,'ACTIVE')")){s.setString(1,entry.getKey());s.setString(2,entry.getValue());s.executeUpdate();}
            var row=new TreeMap<String,Object>();row.put("alias_path",entry.getKey());row.put("field_definition_id",entry.getValue());row.put("state","ACTIVE");aliasRows.add(row);
        }
        var content=new TreeMap<String,Object>();content.put("schemaVersion",1);content.put("fields",fields);content.put("aliases",aliasRows);
        String raw=JSON.writeValueAsString(content),sha=hash(raw),revision=StableFieldIdentity.uuid(CATALOG_NAMESPACE,"catalog:"+sha).toString();
        try(var s=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) VALUES(?,1,?,?,?,'V37 기존 필드 정체성 이관')")){
            s.setString(1,revision);s.setInt(2,fields.size());s.setString(3,raw);s.setString(4,sha);s.executeUpdate();
        }
        for(var field:fields)try(var s=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){
            String entryJson=JSON.writeValueAsString(field);s.setString(1,revision);s.setObject(2,field.get("field_definition_id"));s.setObject(3,field.get("field_key"));s.setString(4,entryJson);s.setString(5,hash(entryJson));s.executeUpdate();
        }
        sql(c,"ALTER TABLE bda_template_binding_group ADD COLUMN field_definition_id VARCHAR(36) NULL");
        sql(c,"ALTER TABLE bda_template_binding_group ADD COLUMN catalog_revision_id VARCHAR(36) NULL");
        try(var s=c.prepareStatement("UPDATE bda_template_binding_group SET field_definition_id=(SELECT f.field_definition_id FROM bda_field_definition f WHERE f.field_key=bda_template_binding_group.field_key),catalog_revision_id=?")){s.setString(1,revision);s.executeUpdate();}
        sql(c,"ALTER TABLE bda_template_binding_group ADD CONSTRAINT ck_binding_stable_pair CHECK((field_definition_id IS NULL AND catalog_revision_id IS NULL) OR (field_definition_id IS NOT NULL AND catalog_revision_id IS NOT NULL))");
        sql(c,"ALTER TABLE bda_template_binding_group ADD CONSTRAINT fk_binding_stable_catalog FOREIGN KEY(catalog_revision_id,field_definition_id,field_key) REFERENCES bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key)");
        if(h2){
            for(String action:List.of("UPDATE","DELETE")){
                sql(c,"CREATE TRIGGER stable_field_identity_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON bda_field_definition FOR EACH ROW CALL 'db.migration.V37__stable_field_catalog$IdentityGuard'");
                sql(c,"CREATE TRIGGER stable_field_alias_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON bda_field_alias FOR EACH ROW CALL 'db.migration.V37__stable_field_catalog$AliasGuard'");
                for(String table:List.of("bda_field_catalog_revision","bda_field_catalog_entry"))sql(c,"CREATE TRIGGER "+table+"_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON "+table+" FOR EACH ROW CALL 'db.migration.V37__stable_field_catalog$CatalogGuard'");
            }
        }else{
            sql(c,"CREATE TRIGGER stable_field_identity_update BEFORE UPDATE ON bda_field_definition FOR EACH ROW BEGIN IF NOT(BINARY NEW.field_definition_id <=> BINARY OLD.field_definition_id) OR NOT(BINARY NEW.immutable_allocation_key <=> BINARY OLD.immutable_allocation_key) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_IDENTITY_IMMUTABLE'; END IF; END");
            sql(c,"CREATE TRIGGER stable_field_identity_delete BEFORE DELETE ON bda_field_definition FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_IDENTITY_DELETE_FORBIDDEN'");
            sql(c,"CREATE TRIGGER stable_field_alias_update BEFORE UPDATE ON bda_field_alias FOR EACH ROW BEGIN IF NOT(BINARY NEW.alias_path <=> BINARY OLD.alias_path) OR NOT(BINARY NEW.field_definition_id <=> BINARY OLD.field_definition_id) OR NOT(NEW.created_at_utc <=> OLD.created_at_utc) OR NOT(BINARY NEW.created_by <=> BINARY OLD.created_by) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_ALIAS_OWNER_IMMUTABLE'; END IF; END");
            sql(c,"CREATE TRIGGER stable_field_alias_delete BEFORE DELETE ON bda_field_alias FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_ALIAS_DELETE_FORBIDDEN'");
            for(String table:List.of("bda_field_catalog_revision","bda_field_catalog_entry"))for(String action:List.of("UPDATE","DELETE"))sql(c,"CREATE TRIGGER "+table+"_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON "+table+" FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_CATALOG_IMMUTABLE'");
        }
    }
    private abstract static class Columns implements Trigger {
        private final Map<String,Integer> columns=new HashMap<>();
        @Override public void init(Connection c,String schema,String trigger,String table,boolean before,int type)throws SQLException{
            try(var s=c.createStatement();var r=s.executeQuery("SELECT * FROM "+table+" WHERE 1=0")){var meta=r.getMetaData();for(int i=1;i<=meta.getColumnCount();i++)columns.put(meta.getColumnName(i).toLowerCase(Locale.ROOT),i-1);}
        }
        protected Object at(Object[] row,String key){return row[columns.get(key)];}
        protected void reject(String message)throws SQLException{throw new SQLException(message,"45000");}
    }
    public static class IdentityGuard extends Columns {
        @Override public void fire(Connection c,Object[] old,Object[] row)throws SQLException{
            if(row==null)reject("FIELD_IDENTITY_DELETE_FORBIDDEN");
            if(!Objects.equals(at(old,"field_definition_id"),at(row,"field_definition_id"))||!Objects.equals(at(old,"immutable_allocation_key"),at(row,"immutable_allocation_key")))reject("FIELD_IDENTITY_IMMUTABLE");
        }
    }
    public static class AliasGuard extends Columns {
        @Override public void fire(Connection c,Object[] old,Object[] row)throws SQLException{
            if(row==null)reject("FIELD_ALIAS_DELETE_FORBIDDEN");
            for(String key:List.of("alias_path","field_definition_id","created_by","created_at_utc"))if(!Objects.equals(at(old,key),at(row,key)))reject("FIELD_ALIAS_OWNER_IMMUTABLE");
        }
    }
    public static class CatalogGuard implements Trigger {
        @Override public void fire(Connection c,Object[] old,Object[] row)throws SQLException{throw new SQLException("FIELD_CATALOG_IMMUTABLE","45000");}
    }
}

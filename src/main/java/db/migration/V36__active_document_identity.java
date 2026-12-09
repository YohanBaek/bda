package db.migration;
import java.sql.*;import java.util.*;import org.flywaydb.core.api.migration.*;

/** Deleted drafts retain their evidence but no longer reserve an active document number. */
public class V36__active_document_identity extends BaseJavaMigration {
 private void sql(Connection c,String q)throws SQLException{try(var s=c.createStatement()){s.execute(q);}}
 @Override public void migrate(Context context)throws Exception{var c=context.getConnection();boolean h2=c.getMetaData().getDatabaseProductName().equals("H2");
  sql(c,"ALTER TABLE bda_study_document ADD COLUMN deleted_at TIMESTAMP NULL");
  sql(c,"ALTER TABLE bda_study_document ADD COLUMN deleted_by VARCHAR(50) NULL REFERENCES users(user_id)");
  sql(c,"ALTER TABLE bda_study_document ADD COLUMN deletion_reason VARCHAR(300) NOT NULL DEFAULT ''");
  sql(c,"ALTER TABLE bda_study_document ADD COLUMN active_protocol_no VARCHAR(100) GENERATED ALWAYS AS(CASE WHEN deleted_at IS NULL THEN protocol_no ELSE NULL END)");
  // Install the replacement first: MariaDB may use the old prefix for the document_type FK.
  sql(c,"ALTER TABLE bda_study_document ADD CONSTRAINT uq_document_active_identity UNIQUE(document_type,active_protocol_no,version_no)");
  var oldKeys=new ArrayList<String>();String schema=h2?c.getSchema():c.getCatalog();
  try(var s=c.prepareStatement("SELECT k.CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE k JOIN information_schema.TABLE_CONSTRAINTS t ON t.CONSTRAINT_NAME=k.CONSTRAINT_NAME AND t.TABLE_NAME=k.TABLE_NAME AND t.CONSTRAINT_SCHEMA=k.CONSTRAINT_SCHEMA WHERE LOWER(k.CONSTRAINT_SCHEMA)=? AND LOWER(k.TABLE_NAME)='bda_study_document' AND t.CONSTRAINT_TYPE='UNIQUE' GROUP BY k.CONSTRAINT_NAME HAVING COUNT(*)=3 AND SUM(CASE WHEN LOWER(k.COLUMN_NAME) IN ('document_type','protocol_no','version_no') THEN 1 ELSE 0 END)=3")){s.setString(1,schema.toLowerCase(Locale.ROOT));try(var r=s.executeQuery()){while(r.next())oldKeys.add(r.getString(1));}}
  if(oldKeys.size()!=1)throw new SQLException("Expected one legacy document identity constraint");
  for(String key:oldKeys){if(!key.matches("[A-Za-z0-9_]+"))throw new SQLException("Unexpected constraint name");sql(c,"ALTER TABLE bda_study_document DROP "+(h2?"CONSTRAINT \""+key+"\"":"INDEX `"+key+"`"));}
  sql(c,"CREATE INDEX idx_document_deleted_at ON bda_study_document(deleted_at)");
 }
}

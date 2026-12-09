package db.migration;
import java.sql.*;
import org.flywaydb.core.api.migration.*;

/** User-requested contract cleanup: only empty tables without runtime use or inbound FKs. */
public class V35__remove_unwired_empty_legacy_tables extends BaseJavaMigration {
 @Override public void migrate(Context context)throws Exception{
  var c=context.getConnection();String[] tables={"bda_sample_collection_timepoint","bda_sample_logistics","bda_template_release_test"};
  // Preflight every target before the first DROP (MariaDB DDL commits implicitly).
  for(String table:tables){try(var st=c.createStatement();var r=st.executeQuery("SELECT COUNT(*) FROM "+table)){r.next();if(r.getLong(1)!=0)throw new SQLException("Cleanup stopped: target has data: "+table);}
   try(var all=c.getMetaData().getTables(c.getCatalog(),null,"%",new String[]{"TABLE","BASE TABLE"})){while(all.next())if(table.equalsIgnoreCase(all.getString("TABLE_NAME")))try(var refs=c.getMetaData().getExportedKeys(all.getString("TABLE_CAT"),all.getString("TABLE_SCHEM"),all.getString("TABLE_NAME"))){if(refs.next())throw new SQLException("Cleanup stopped: target has incoming references: "+table);}}}
  for(String table:tables)try(var st=c.createStatement()){st.execute("DROP TABLE "+table);}
 }
}

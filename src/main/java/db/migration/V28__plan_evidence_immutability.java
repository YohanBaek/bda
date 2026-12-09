package db.migration;

import java.sql.*;
import java.util.Locale;
import org.flywaydb.core.api.migration.*;

public class V28__plan_evidence_immutability extends BaseJavaMigration {
 public static final String[] TABLES={"bda_plan_source","bda_plan_source_event","bda_report_map_revision","bda_plan_import_preview","bda_plan_import_batch"};
 @Override public void migrate(Context context)throws SQLException {
  var c=context.getConnection();String product=c.getMetaData().getDatabaseProductName();
  for(int n=0;n<TABLES.length;n++)for(String event:new String[]{"UPDATE","DELETE"})try(var s=c.createStatement()){
   String prefix="CREATE TRIGGER plan_evidence_"+n+"_"+event.toLowerCase(Locale.ROOT)+" BEFORE "+event+" ON "+TABLES[n]+" FOR EACH ROW ";
   if(product.equals("H2"))s.execute(prefix+"CALL 'com.ibc.bda.document.PlanEvidenceSqlGuard'");
   else if(product.contains("MariaDB")||product.contains("MySQL"))s.execute(prefix+"SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE'");
   else throw new SQLException("Unsupported database");
  }
 }
}

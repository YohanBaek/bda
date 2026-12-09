package db.migration;
import java.sql.*;import java.util.Locale;import org.flywaydb.core.api.migration.*;
public class V30__report_result_immutability extends BaseJavaMigration {
 public static final String[] TABLES={"bda_report_result_source","bda_report_result_source_event","bda_report_result_dataset","bda_report_result_observation","bda_report_dataset_verification","bda_report_result_apply","bda_report_word_check","bda_report_word_output"};
 @Override public void migrate(Context context)throws SQLException{var c=context.getConnection();String product=c.getMetaData().getDatabaseProductName();for(int n=0;n<TABLES.length;n++)for(String action:new String[]{"UPDATE","DELETE"})try(var s=c.createStatement()){String sql="CREATE TRIGGER report_result_"+n+"_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON "+TABLES[n]+" FOR EACH ROW ";if(product.equals("H2"))s.execute(sql+"CALL 'com.ibc.bda.document.PlanEvidenceSqlGuard'");else if(product.contains("MariaDB")||product.contains("MySQL"))s.execute(sql+"SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'");else throw new SQLException("Unsupported database");}}
}

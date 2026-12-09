package db.migration;
import java.sql.*;import org.flywaydb.core.api.migration.*;
public class V24__mvr_checkpoint_immutability extends BaseJavaMigration {
 @Override public void migrate(Context context)throws SQLException{var c=context.getConnection();String product=c.getMetaData().getDatabaseProductName();for(String event:new String[]{"UPDATE","DELETE"})try(var s=c.createStatement()){
  String prefix="CREATE TRIGGER mvr_checkpoint_"+event.toLowerCase(java.util.Locale.ROOT)+"_guard BEFORE "+event+" ON bda_mvr_draft_checkpoint FOR EACH ROW ";
  if(product.equals("H2"))s.execute(prefix+"CALL 'com.ibc.bda.document.MvrCheckpointSqlGuard'");
  else if(product.contains("MariaDB")||product.contains("MySQL"))s.execute(prefix+"SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='MVR_CHECKPOINT_IMMUTABLE'");
  else throw new SQLException("Unsupported checkpoint guard database");
 }}
}

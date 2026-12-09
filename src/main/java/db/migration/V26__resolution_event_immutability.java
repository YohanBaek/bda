package db.migration;
import java.sql.*;import org.flywaydb.core.api.migration.*;
public class V26__resolution_event_immutability extends BaseJavaMigration {
 @Override public void migrate(Context context)throws SQLException{var c=context.getConnection();String product=c.getMetaData().getDatabaseProductName();for(String event:new String[]{"UPDATE","DELETE"})try(var s=c.createStatement()){String prefix="CREATE TRIGGER resolution_event_"+event.toLowerCase(java.util.Locale.ROOT)+"_guard BEFORE "+event+" ON bda_resolution_event FOR EACH ROW ";if(product.equals("H2"))s.execute(prefix+"CALL 'com.ibc.bda.document.ResolutionEventSqlGuard'");else if(product.contains("MariaDB")||product.contains("MySQL"))s.execute(prefix+"SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='RESOLUTION_EVENT_IMMUTABLE'");else throw new SQLException("Unsupported database");}}
}

package com.ibc.bda.document;
import java.sql.*;
/** H2 counterpart of the MariaDB immutable checkpoint triggers. */
public class MvrCheckpointSqlGuard implements org.h2.api.Trigger {
 @Override public void fire(Connection c,Object[] oldRow,Object[] newRow)throws SQLException {throw new SQLException("MVR_CHECKPOINT_IMMUTABLE","45000");}
}

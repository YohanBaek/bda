package com.ibc.bda.document;
import java.sql.*;
public class ResolutionEventSqlGuard implements org.h2.api.Trigger {
 @Override public void fire(Connection c,Object[] before,Object[] after)throws SQLException{throw new SQLException("RESOLUTION_EVENT_IMMUTABLE","45000");}
}

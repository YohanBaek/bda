package com.ibc.bda.document;
import java.sql.*;
public class PlanEvidenceSqlGuard implements org.h2.api.Trigger {
 @Override public void fire(Connection c,Object[] before,Object[] after)throws SQLException {throw new SQLException("PLAN_EVIDENCE_IMMUTABLE","45000");}
}

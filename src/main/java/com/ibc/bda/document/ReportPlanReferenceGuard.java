package com.ibc.bda.document;
import java.sql.*;
public class ReportPlanReferenceGuard implements org.h2.api.Trigger {
    @Override public void fire(Connection c,Object[] old,Object[] next)throws SQLException{throw new SQLException("REPORT_PLAN_REFERENCE_IMMUTABLE","45000");}
}

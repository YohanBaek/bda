package com.ibc.bda.document;

import java.sql.*;
import java.util.Objects;

/** H2 equivalent of V53: a version's exact display label is immutable after creation. */
public class DocumentVersionSqlGuard implements org.h2.api.Trigger {
    private int label;
    @Override public void init(Connection c,String schema,String trigger,String table,boolean before,int type)throws SQLException {
        try(var s=c.createStatement();var r=s.executeQuery("SELECT * FROM "+table+" WHERE 1=0")) {
            for(int i=1;i<=r.getMetaData().getColumnCount();i++)if("version_label".equalsIgnoreCase(r.getMetaData().getColumnLabel(i)))label=i-1;
        }
    }
    @Override public void fire(Connection c,Object[] old,Object[] next)throws SQLException {
        if(!Objects.equals(old[label],next[label]))throw new SQLException("DOCUMENT_VERSION_LABEL_IMMUTABLE","45000");
    }
}

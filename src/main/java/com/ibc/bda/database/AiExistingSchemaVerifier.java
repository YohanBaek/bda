package com.ibc.bda.database;

import java.sql.*;import java.util.*;
import org.flywaydb.core.Flyway;

/** Verify a manually provisioned V5 schema before an explicitly requested Flyway baseline. */
public final class AiExistingSchemaVerifier {
    private AiExistingSchemaVerifier(){}
    public static void verifyV5(Connection actual)throws Exception{
        String url="jdbc:h2:mem:schema_verify_"+UUID.randomUUID()+";MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url,"sa","schema-check-only").target("5").load().migrate();
        try(var expected=DriverManager.getConnection(url,"sa","schema-check-only")){
            var metadata=expected.getMetaData();int checked=0;
            try(var tables=metadata.getTables(expected.getCatalog(),expected.getSchema(),"%",new String[]{"TABLE","BASE TABLE"})){
                while(tables.next()){
                    String table=tables.getString("TABLE_NAME").toLowerCase(Locale.ROOT);if(table.equals("flyway_schema_history"))continue;
                    var want=columns(expected,table);var have=columns(actual,table);
                    if(have.isEmpty())throw new IllegalStateException("Missing table: "+table);
                    for(var entry:want.entrySet())if(!have.containsKey(entry.getKey())||!compatible(entry.getValue(),have.get(entry.getKey())))throw new IllegalStateException("Column mismatch: "+table+"."+entry.getKey());
                    if(!primary(expected,table).equals(primary(actual,table)))throw new IllegalStateException("Primary key mismatch: "+table);
                    if(!unique(actual,table).containsAll(unique(expected,table)))throw new IllegalStateException("Unique key mismatch: "+table);
                    if(!foreign(actual,table).containsAll(foreign(expected,table)))throw new IllegalStateException("Foreign key mismatch: "+table);
                    checked++;
                }
            }
            if(checked<15)throw new IllegalStateException("Incomplete reference schema");
            System.out.println("Existing BDA schema verified against V5: tables="+checked+" (columns, types, primary/unique/foreign keys)");
        }
    }
    private static boolean compatible(int expected,int actual){
        if(expected==actual)return true;
        if(Set.of(Types.BOOLEAN,Types.BIT,Types.TINYINT).contains(expected)&&Set.of(Types.BOOLEAN,Types.BIT,Types.TINYINT).contains(actual))return true;
        if(Set.of(Types.VARCHAR,Types.LONGVARCHAR,Types.CLOB).contains(expected)&&Set.of(Types.VARCHAR,Types.LONGVARCHAR,Types.CLOB).contains(actual))return true;
        return Set.of(Types.BINARY,Types.VARBINARY,Types.LONGVARBINARY,Types.BLOB).contains(expected)&&Set.of(Types.BINARY,Types.VARBINARY,Types.LONGVARBINARY,Types.BLOB).contains(actual);
    }
    private static Map<String,Integer> columns(Connection c,String table)throws SQLException{var result=new HashMap<String,Integer>();try(var rs=c.getMetaData().getColumns(c.getCatalog(),c.getSchema(),table,"%")){while(rs.next())result.put(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT),rs.getInt("DATA_TYPE"));}return result;}
    private static Set<String> primary(Connection c,String table)throws SQLException{var result=new TreeSet<String>();try(var rs=c.getMetaData().getPrimaryKeys(c.getCatalog(),c.getSchema(),table)){while(rs.next())result.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));}return result;}
    private static Set<Set<String>> unique(Connection c,String table)throws SQLException{var indexes=new HashMap<String,Set<String>>();try(var rs=c.getMetaData().getIndexInfo(c.getCatalog(),c.getSchema(),table,true,false)){while(rs.next()){String column=rs.getString("COLUMN_NAME"),name=rs.getString("INDEX_NAME");if(column!=null&&name!=null)indexes.computeIfAbsent(name,n->new TreeSet<>()).add(column.toLowerCase(Locale.ROOT));}}return new HashSet<>(indexes.values());}
    private static Set<String> foreign(Connection c,String table)throws SQLException{var result=new TreeSet<String>();try(var rs=c.getMetaData().getImportedKeys(c.getCatalog(),c.getSchema(),table)){while(rs.next())result.add((rs.getString("FKCOLUMN_NAME")+"->"+rs.getString("PKTABLE_NAME")+"."+rs.getString("PKCOLUMN_NAME")).toLowerCase(Locale.ROOT));}return result;}
}

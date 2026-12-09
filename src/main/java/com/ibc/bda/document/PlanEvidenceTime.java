package com.ibc.bda.document;

import java.sql.Timestamp;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.sql.Types;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ColumnMapRowMapper;

/** Evidence TIMESTAMP columns contain UTC wall time, independent of the JVM's default time zone. */
public final class PlanEvidenceTime {
 private PlanEvidenceTime(){}
 public static Instant instant(Object value){return (value instanceof LocalDateTime t?t:((Timestamp)value).toLocalDateTime()).toInstant(ZoneOffset.UTC);}
 public static LocalDateTime stamp(Instant value){return LocalDateTime.ofInstant(value,ZoneOffset.UTC);}
 public static String kst(Object value){return value==null?"":DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'KST'").withZone(ZoneId.of("Asia/Seoul")).format(instant(value));}
 public static List<Map<String,Object>> rows(JdbcTemplate db,String sql,Object... args){return db.query(sql,(rs,n)->{var row=new ColumnMapRowMapper().mapRow(rs,n);var meta=rs.getMetaData();for(int i=1;i<=meta.getColumnCount();i++)if(meta.getColumnType(i)==Types.TIMESTAMP)row.put(meta.getColumnLabel(i),rs.getObject(i,LocalDateTime.class));return row;},args);}
}

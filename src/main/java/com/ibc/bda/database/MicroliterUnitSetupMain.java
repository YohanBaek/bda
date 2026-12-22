package com.ibc.bda.database;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.file.*;import java.sql.*;import java.time.Instant;import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.jdbc.datasource.SingleConnectionDataSource;import org.springframework.jdbc.datasource.DataSourceTransactionManager;import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local catalog setup. Does not assign quantities, method codes or business document values. */
public final class MicroliterUnitSetupMain {
 public static void main(String[] args){try{
  LocalG1SetupMain.quietLogs();var options=List.of(args);if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
  int at=options.indexOf("--root");Path root=Path.of(at<0?".":options.get(at+1)).toAbsolutePath().normalize();var env=LocalG1SetupMain.environment(root);String url=env.getRequiredProperty("spring.datasource.url");LocalG1SetupMain.requireLocalTarget(url);var report=new LinkedHashMap<String,Object>();
  try(var c=DriverManager.getConnection(url,env.getRequiredProperty("spring.datasource.username"),env.getProperty("spring.datasource.password",""))){
   if(!"bda".equals(c.getCatalog()))throw new IllegalArgumentException("LOCAL_BDA_ONLY");LocalG1SetupMain.requireAdministrator(c,"admin");try(var s=c.createStatement()){s.execute("SET time_zone = '+00:00'");}
   var source=new SingleConnectionDataSource(c,true);var db=new JdbcTemplate(source);var audit=new AutomationAudit(db);var impact=new FieldImpactService(db,audit);var foundation=new FoundationService(db,new BCryptPasswordEncoder(),null,null,impact);var units=new AnalysisUnitService(db,foundation,impact);
   new TransactionTemplate(new DataSourceTransactionManager(source)).execute(status->{
    long before=db.queryForObject("SELECT COUNT(*) FROM bda_unit",Long.class);String code=units.ensureMicroliter("admin");var row=db.queryForMap("SELECT u.unit_code,u.symbol,u.dimension_code,u.base_factor,u.is_active,i.state item_state,g.state group_state FROM bda_unit u JOIN bda_analysis_code_item_revision r ON r.item_revision_id=u.analysis_item_revision_id JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE u.unit_code=?",code);
    if(!Boolean.TRUE.equals(row.get("is_active"))||!"ACTIVE".equals(row.get("item_state"))||!"ACTIVE".equals(row.get("group_state"))){System.err.println("UNIT_READINESS_METADATA; active="+row.get("is_active")+"; item="+row.get("item_state")+"; group="+row.get("group_state"));throw new IllegalStateException("VOLUME_UNIT_NOT_SELECTABLE");}
    report.put("recorded_at_utc",Instant.now().toString());report.put("catalog_unit",row);report.put("units_added",db.queryForObject("SELECT COUNT(*) FROM bda_unit",Long.class)-before);report.put("business_inputs_assigned",false);report.put("ddl_changed",false);report.put("application_started",false);return null;
   });
  }
  Files.writeString(root.resolve("docs/bda/v0.7.3/G1/microliter_unit_local_20261217.json"),JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));System.out.println("MICROLITER_LOCAL_SETUP_COMPLETE; activeVolumeUnit=true; businessInputsAssigned=false; ddlChanged=false");
 }catch(Exception e){var frame=Arrays.stream(e.getStackTrace()).filter(f->f.getClassName().startsWith("com.ibc.bda")).findFirst().map(f->f.getClassName()+"."+f.getMethodName()+":"+f.getLineNumber()).orElse("UNKNOWN");System.err.println("MICROLITER_LOCAL_SETUP_FAILED; type="+e.getClass().getSimpleName()+"; frame="+frame);System.exit(1);}}
}

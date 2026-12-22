package com.ibc.bda.database;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local schema update and normal audited code registration; no application startup or data reset. */
public final class ProjectRegistrationSetupMain {
    public static void main(String[] args){try{
        LocalG1SetupMain.quietLogs();var options=List.of(args);
        if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
        Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();var env=LocalG1SetupMain.environment(root);
        String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");LocalG1SetupMain.requireLocalTarget(url);String actor=value(options,"--actor","admin");
        Map<String,String> before;
        try(var c=DriverManager.getConnection(url,user,password)){LocalG1SetupMain.requireAdministrator(c,actor);before=PlanHistorySetupMain.fingerprints(c);}
        var flyway=Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").target("54").cleanDisabled(true).baselineOnMigrate(false).load();
        var current=flyway.info().current();if(current==null||!Set.of("53","54").contains(current.getVersion().toString()))throw new IllegalStateException("EXPECTED_V53_OR_V54");
        for(var pending:flyway.info().pending())if(!"54".equals(pending.getVersion().toString()))throw new IllegalStateException("UNEXPECTED_PENDING_MIGRATION");
        var migrated=flyway.migrate();
        try(var c=DriverManager.getConnection(url,user,password)){
            if(!before.equals(PlanHistorySetupMain.fingerprints(c)))throw new IllegalStateException("ORIGINAL_DATA_CHANGED_BY_MIGRATION");
            var db=new JdbcTemplate(new SingleConnectionDataSource(c,true));var manager=new DataSourceTransactionManager(db.getDataSource());var foundation=new FoundationService(db,new BCryptPasswordEncoder(),null,null,null);var audit=new AutomationAudit(db);var codes=new AnalysisCodeManagementService(db,foundation,audit,new FieldImpactService(db,audit));
            int created=new TransactionTemplate(manager).execute(status->{int count=0;var groups=db.queryForList("SELECT group_id FROM bda_analysis_code_group WHERE field_key='method.validation_type'",String.class);
                String group=groups.isEmpty()?codes.saveGroup(actor,Map.of("groupKey","validation_type","fieldKey","method.validation_type","nameKo","분석 구분")):groups.get(0);
                for(String code:List.of("full","partial"))if(db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_item WHERE group_id=? AND item_key=?",Integer.class,group,code)==0){String label=code.equals("full")?"Full":"Partial";codes.saveItem(actor,Map.of("groupId",group,"itemKey",code,"labelKo",label,"labelEn",label,"outputKo",label,"outputEn",label));count++;}return count;});
            var after=PlanHistorySetupMain.fingerprints(c);for(var item:before.entrySet())if(!Set.of("ba_audit_events","bda_audit_change").contains(item.getKey())&&!Objects.equals(item.getValue(),after.get(item.getKey())))throw new IllegalStateException("ORIGINAL_BUSINESS_DATA_CHANGED");
            var report=Map.of("version",54,"migrationsApplied",migrated.migrationsExecuted,"analysisDivisionCodesCreated",created,"originalBusinessValuesUnchanged",true,"existingAuditValuesChanged",false,"applicationStarted",false,"dataDeleted",false);
            Files.writeString(root.resolve("docs/bda/v0.7.3/G1/V54_local_registration_ui.json"),JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("V54_REGISTRATION_COMPLETE; codesCreated="+created+"; originalBusinessValuesUnchanged=true; applicationStarted=false");
        }
    }catch(Exception e){System.err.println("V54_REGISTRATION_FAILED; type="+e.getClass().getSimpleName());System.exit(1);}}
    private static String value(List<String> args,String key,String fallback){int i=args.indexOf(key);return i<0?fallback:args.get(i+1);}
}

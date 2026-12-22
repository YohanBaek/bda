package com.ibc.bda.database;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.Flyway;
import tools.jackson.databind.json.JsonMapper;

/** Narrow V52 metadata migration, explicitly authorised local use; no reset/seed/approval. */
public final class TemplateMappingRepairMain {
    public static void main(String[] args){
        try{
            LocalG1SetupMain.quietLogs();var options=Arrays.asList(args);
            if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
            Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();var env=LocalG1SetupMain.environment(root);
            String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");LocalG1SetupMain.requireLocalTarget(url);
            var report=new LinkedHashMap<String,Object>();Map<String,Long> before;
            try(var c=DriverManager.getConnection(url,user,password)){LocalG1SetupMain.requireAdministrator(c,value(options,"--actor","admin"));before=protectedChecksums(c);}
            var migration=Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").target("52").cleanDisabled(true).baselineOnMigrate(false).load();
            var current=migration.info().current();if(current==null||!Set.of("51","52").contains(current.getVersion().toString()))throw new IllegalStateException("EXPECTED_V51_OR_V52");
            for(var m:migration.info().pending())if(!"52".equals(m.getVersion().toString()))throw new IllegalStateException("UNAPPROVED_PENDING_VERSION");
            var result=migration.migrate();
            try(var c=DriverManager.getConnection(url,user,password)){if(!before.equals(protectedChecksums(c)))throw new IllegalStateException("PROTECTED_DATA_CHECKSUM_CHANGED");}
            report.put("version",52);report.put("migrationsApplied",result.migrationsExecuted);report.put("protectedDataUnchanged",true);report.put("businessApprovalPerformed",false);report.put("applicationStarted",false);
            Path output=root.resolve("docs/bda/v0.7.3/G1/V52_local_metadata_repair.json");Files.createDirectories(output.getParent());Files.writeString(output,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("V52_METADATA_REPAIR_COMPLETE; protectedDataUnchanged=true; applicationStarted=false");
        }catch(Exception e){System.err.println("V52_METADATA_REPAIR_FAILED; type="+e.getClass().getSimpleName());System.exit(1);}
    }
    private static Map<String,Long> protectedChecksums(Connection c)throws SQLException {
        var result=new TreeMap<String,Long>();
        for(String table:List.of("users","user_system_roles","user_menu_action_permissions","system_menus","bda_project","bda_study","bda_study_document","bda_document_template","bda_storage_object","bda_resource","bda_resource_lot","bda_document_approval","bda_document_review_event","bda_document_snapshot"))
            try(var s=c.createStatement();var r=s.executeQuery("CHECKSUM TABLE "+table)){if(!r.next()||r.getObject(2)==null)throw new IllegalStateException("CHECKSUM_UNAVAILABLE");result.put(table,r.getLong(2));}
        return result;
    }
    private static String value(List<String> args,String key,String fallback){int i=args.indexOf(key);return i<0?fallback:args.get(i+1);}
}

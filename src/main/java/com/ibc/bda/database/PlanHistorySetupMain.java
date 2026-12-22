package com.ibc.bda.database;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import com.ibc.bda.document.DocxInspector;
import org.flywaydb.core.Flyway;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local V53 setup; compares existing values in memory, never prints original records or credentials. */
public final class PlanHistorySetupMain {
    public static void main(String[] args){
        try{
            var options=List.of(args);
            if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
            Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();
            var env=LocalG1SetupMain.environment(root);String url=env.getRequiredProperty("spring.datasource.url");LocalG1SetupMain.requireLocalTarget(url);
            String user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");
            Map<String,String> before;
            try(var c=DriverManager.getConnection(url,user,password)){LocalG1SetupMain.requireAdministrator(c,value(options,"--actor","admin"));before=fingerprints(c);}
            var flyway=Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").target("53").cleanDisabled(true).baselineOnMigrate(false).load();
            var current=flyway.info().current();if(current==null||!Set.of("52","53").contains(current.getVersion().toString()))throw new IllegalStateException("EXPECTED_V52_OR_V53");
            for(var pending:flyway.info().pending())if(!"53".equals(pending.getVersion().toString()))throw new IllegalStateException("UNEXPECTED_PENDING_MIGRATION");
            var result=flyway.migrate();
            var report=new LinkedHashMap<String,Object>();
            try(var c=DriverManager.getConnection(url,user,password)){
                if(!before.equals(fingerprints(c)))throw new IllegalStateException("ORIGINAL_DATA_CHANGED");
                report.put("currentPlanIdentities",count(c,"SELECT COUNT(*) FROM bda_plan_identity"));
                report.put("preservedLegacyVersionLabels",count(c,"SELECT COUNT(*) FROM bda_study_document WHERE version_label IS NULL"));
                report.put("historicalNumberSets",count(c,"SELECT COUNT(*) FROM (SELECT study_id,document_type FROM bda_study_document WHERE deleted_at IS NULL GROUP BY study_id,document_type HAVING COUNT(DISTINCT protocol_no)>1) x"));
            }
            report.put("environment","LOCAL_BDA");report.put("version",53);report.put("migrationsApplied",result.migrationsExecuted);report.put("originalValuesUnchanged",true);report.put("protectedTables",before.keySet());report.put("applicationStarted",false);report.put("dataDeleted",false);
            Path output=root.resolve("docs/bda/v0.7.3/G1/V53_local_plan_history.json");Files.createDirectories(output.getParent());Files.writeString(output,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("V53_PLAN_HISTORY_COMPLETE; originalValuesUnchanged=true; applicationStarted=false");
        }catch(Exception e){System.err.println("V53_PLAN_HISTORY_FAILED; type="+e.getClass().getSimpleName());System.exit(1);}
    }
    static Map<String,String> fingerprints(Connection c)throws Exception {
        try(var s=c.createStatement()){s.execute("SET time_zone = '+00:00'");}
        var result=new TreeMap<String,String>();
        for(String table:List.of("users","user_system_roles","user_menu_action_permissions","system_menus","bda_project","bda_study","bda_study_document","bda_document_template","bda_storage_object","bda_resource","bda_resource_lot","bda_document_approval","bda_document_review_event","bda_document_snapshot","ba_audit_events","bda_audit_change")){
            var rows=new ArrayList<String>();
            try(var s=c.createStatement();var r=s.executeQuery("SELECT * FROM "+table)){
                while(r.next()){var row=new StringBuilder();for(int i=1;i<=r.getMetaData().getColumnCount();i++){
                    if("version_label".equalsIgnoreCase(r.getMetaData().getColumnLabel(i)))continue;
                    Object value=r.getObject(i);String text=value==null?"<null>":value instanceof byte[] bytes?Base64.getEncoder().encodeToString(bytes):value.toString();row.append(text.length()).append(':').append(text);
                }rows.add(row.toString());}
            }Collections.sort(rows);result.put(table,DocxInspector.hash(String.join("\n",rows).getBytes(StandardCharsets.UTF_8)));
        }return result;
    }
    private static long count(Connection c,String sql)throws SQLException{try(var s=c.createStatement();var r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static String value(List<String> args,String key,String fallback){int i=args.indexOf(key);return i<0?fallback:args.get(i+1);}
}

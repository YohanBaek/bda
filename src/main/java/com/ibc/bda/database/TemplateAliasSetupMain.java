package com.ibc.bda.database;

import com.ibc.bda.document.TemplateMarkerAliases;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local metadata migration. Does not register/replace templates or modify business records. */
public final class TemplateAliasSetupMain {
    public static void main(String[] args) {
        try {
            LocalG1SetupMain.quietLogs();
            var options=List.of(args);
            if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
            Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();
            var env=LocalG1SetupMain.environment(root);
            String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");
            LocalG1SetupMain.requireLocalTarget(url);
            Map<String,String> before;
            List<Map<String,Object>> catalogs;
            try(var c=DriverManager.getConnection(url,user,password)) {
                LocalG1SetupMain.requireAdministrator(c,value(options,"--actor","admin"));
                before=checksums(c);
                catalogs=db(c).queryForList("SELECT catalog_revision_id,sha256 FROM bda_field_catalog_revision ORDER BY revision_no");
            }
            var flyway=Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").target("55").cleanDisabled(true).baselineOnMigrate(false).load();
            var current=flyway.info().current();
            if(current==null||!Set.of("54","55").contains(current.getVersion().toString()))throw new IllegalStateException("EXPECTED_V54_OR_V55");
            for(var pending:flyway.info().pending())if(!"55".equals(pending.getVersion().toString()))throw new IllegalStateException("UNEXPECTED_PENDING_MIGRATION");
            var migration=flyway.migrate();
            var report=new LinkedHashMap<String,Object>();
            try(var c=DriverManager.getConnection(url,user,password)) {
                if(!before.equals(checksums(c)))throw new IllegalStateException("ORIGINAL_BUSINESS_DATA_CHANGED");
                var db=db(c);
                for(var catalog:catalogs)if(!catalog.get("sha256").equals(db.queryForObject("SELECT sha256 FROM bda_field_catalog_revision WHERE catalog_revision_id=?",String.class,catalog.get("catalog_revision_id"))))throw new IllegalStateException("HISTORICAL_CATALOG_CHANGED");
                for(var alias:TemplateMarkerAliases.all().entrySet())if(db.queryForObject("SELECT COUNT(*) FROM bda_field_alias a JOIN bda_field_definition f ON f.field_definition_id=a.field_definition_id WHERE a.alias_path=? AND f.field_key=? AND a.state='ACTIVE'",Integer.class,alias.getKey(),alias.getValue())!=1)throw new IllegalStateException("ALIAS_CONTRACT_MISSING");
                report.put("latestCatalog",db.queryForMap("SELECT revision_no,definition_count,sha256 FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1"));
                report.put("aliasContractCount",TemplateMarkerAliases.all().size());
                report.put("analysisDivisionField",db.queryForMap("SELECT field_key,field_definition_id,physical_source_path,read_adapter_id,selector_json FROM bda_field_definition WHERE field_key='project.validation_type'"));
                var foundation=new com.ibc.bda.foundation.FoundationService(db,new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(),null,null,null);
                var choices=new com.ibc.bda.document.ProjectStartService(db,null,null,foundation,new com.ibc.bda.document.TemplateDraftUsePolicy(db,foundation),new com.ibc.bda.document.TemplateDocumentInputs(db));
                report.put("systemAdminTemporaryChoices",choices.choices(value(options,"--actor","admin")).stream().filter(com.ibc.bda.document.ProjectStartService.TemplateChoice::temporary).count());
                report.put("ordinaryRoleApprovedChoices",choices.choices().stream().filter(com.ibc.bda.document.ProjectStartService.TemplateChoice::eligible).count());
            }
            report.put("version",55);report.put("recordedUtc",Instant.now().toString());report.put("migrationsApplied",migration.migrationsExecuted);
            report.put("originalBusinessValuesUnchanged",true);report.put("historicalCatalogsUnchanged",true);report.put("protectedTables",before.keySet());
            report.put("applicationStarted",false);report.put("dataDeleted",false);report.put("templatesRegisteredOrReplaced",false);
            Path output=root.resolve("docs/bda/v0.7.3/G1/V55_local_template_conditions.json");Files.createDirectories(output.getParent());
            Files.writeString(output,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("V55_TEMPLATE_CONDITIONS_COMPLETE; originalBusinessValuesUnchanged=true; templatesRegisteredOrReplaced=false; applicationStarted=false");
        } catch(Exception e) {
            System.err.println("V55_TEMPLATE_CONDITIONS_FAILED; type="+e.getClass().getSimpleName());System.exit(1);
        }
    }
    private static JdbcTemplate db(Connection c){return new JdbcTemplate(new SingleConnectionDataSource(c,true));}
    private static Map<String,String> checksums(Connection c)throws SQLException {
        var result=new TreeMap<String,String>();
        for(String table:List.of("users","user_system_roles","user_menu_action_permissions","system_menus","bda_project","bda_project_revision","bda_study","bda_study_document","bda_document_template","bda_template_marker_occurrence","bda_template_mapping_issue","bda_template_binding_group","bda_storage_object","bda_resource","bda_resource_lot","bda_document_approval","bda_document_review_event","bda_document_snapshot","bda_word_program_compile","ba_audit_events","bda_audit_change")){
            try(var s=c.createStatement();var r=s.executeQuery("CHECKSUM TABLE `"+table+"` EXTENDED")){if(!r.next()||r.getString(2)==null)throw new SQLException("SERVER_CHECKSUM_UNAVAILABLE");result.put(table,r.getString(2));}
        }
        return result;
    }
    private static String value(List<String> args,String key,String fallback){int at=args.indexOf(key);return at<0?fallback:args.get(at+1);}
}

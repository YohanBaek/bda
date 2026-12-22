package com.ibc.bda.database;

import com.ibc.bda.document.TemplateOperationalSourceRules;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local metadata-only migration. Existing material classifications and document values stay untouched. */
public final class StandardMaterialLabelSetupMain {
    public static void main(String[] args){try{
        LocalG1SetupMain.quietLogs();var options=List.of(args);
        if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
        int at=options.indexOf("--root");Path root=Path.of(at<0?".":options.get(at+1)).toAbsolutePath().normalize();var env=LocalG1SetupMain.environment(root);
        String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");LocalG1SetupMain.requireLocalTarget(url);
        Map<String,String> before;List<Map<String,Object>> catalogs;
        try(var c=DriverManager.getConnection(url,user,password)){LocalG1SetupMain.requireAdministrator(c,"admin");before=checksums(c);catalogs=db(c).queryForList("SELECT catalog_revision_id,sha256 FROM bda_field_catalog_revision ORDER BY revision_no");}
        var flyway=Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").target("57").cleanDisabled(true).baselineOnMigrate(false).load();
        var current=flyway.info().current();if(current==null||!Set.of("56","57").contains(current.getVersion().toString()))throw new IllegalStateException("EXPECTED_V56_OR_V57");
        for(var pending:flyway.info().pending())if(!"57".equals(pending.getVersion().toString()))throw new IllegalStateException("UNEXPECTED_PENDING_MIGRATION");
        var migration=flyway.migrate();var report=new LinkedHashMap<String,Object>();
        try(var c=DriverManager.getConnection(url,user,password)){
            if(!before.equals(checksums(c)))throw new IllegalStateException("ORIGINAL_BUSINESS_DATA_CHANGED");var db=db(c);
            for(var catalog:catalogs)if(!catalog.get("sha256").equals(db.queryForObject("SELECT sha256 FROM bda_field_catalog_revision WHERE catalog_revision_id=?",String.class,catalog.get("catalog_revision_id"))))throw new IllegalStateException("HISTORICAL_CATALOG_CHANGED");
            for(var rule:TemplateOperationalSourceRules.MATERIAL_LABELS){
                if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=? AND read_adapter_id='MATERIAL_ATTRIBUTE' AND physical_source_path='bda_document_resource.content_json'",Integer.class,rule.fieldKey())!=1)throw new IllegalStateException("MATERIAL_LABEL_SOURCE_MISSING");
                for(String alias:rule.markerAliases())if(db.queryForObject("SELECT COUNT(*) FROM bda_field_alias a JOIN bda_field_definition f ON f.field_definition_id=a.field_definition_id WHERE a.alias_path=? AND f.field_key=? AND a.state='ACTIVE'",Integer.class,alias,rule.fieldKey())!=1)throw new IllegalStateException("MATERIAL_LABEL_ALIAS_MISSING");
            }
            report.put("latestCatalog",db.queryForMap("SELECT revision_no,definition_count,sha256 FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1"));
            report.put("standardMasters",db.queryForObject("SELECT COUNT(*) FROM bda_resource WHERE resource_kind='STANDARD'",Integer.class));
        }
        report.put("version",57);report.put("recordedUtc",Instant.now().toString());report.put("migrationsApplied",migration.migrationsExecuted);report.put("labelSources",4);report.put("originalBusinessValuesUnchanged",true);report.put("historicalCatalogsUnchanged",true);report.put("protectedTables",before.keySet());report.put("existingStandardsReclassified",false);report.put("templatesRegisteredOrReplaced",false);report.put("applicationStarted",false);
        Path output=root.resolve("docs/bda/v0.7.3/G1/standard_material_labels_local_20261221.json");Files.createDirectories(output.getParent());Files.writeString(output,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
        System.out.println("STANDARD_LABEL_SETUP_COMPLETE; version=57; originalBusinessValuesUnchanged=true; existingStandardsReclassified=false; templatesRegisteredOrReplaced=false");
    }catch(Exception e){System.err.println("STANDARD_LABEL_SETUP_FAILED; type="+e.getClass().getSimpleName());System.exit(1);}}
    private static JdbcTemplate db(Connection c){return new JdbcTemplate(new SingleConnectionDataSource(c,true));}
    private static Map<String,String> checksums(Connection c)throws SQLException {
        var result=new TreeMap<String,String>();
        for(String table:List.of("users","user_system_roles","user_menu_action_permissions","bda_project","bda_project_revision","bda_study","bda_study_document","bda_document_template","bda_template_marker_occurrence","bda_template_binding_group","bda_resource","bda_resource_revision","bda_resource_lot","bda_resource_lot_revision","bda_document_resource","bda_document_resource_history","bda_document_approval","bda_document_snapshot","bda_word_program_compile","ba_audit_events"))
            try(var s=c.createStatement();var r=s.executeQuery("CHECKSUM TABLE `"+table+"` EXTENDED")){if(!r.next()||r.getString(2)==null)throw new SQLException("SERVER_CHECKSUM_UNAVAILABLE");result.put(table,r.getString(2));}
        return result;
    }
}

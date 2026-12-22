package com.ibc.bda.database;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local V56 metadata setup and the user-confirmed temperature mapping only. */
public final class TemplateMarkerGroupSetupMain {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    public static void main(String[] args){
        try{
            LocalG1SetupMain.quietLogs();var options=List.of(args);
            if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
            Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();String actor=value(options,"--actor","admin"),template=value(options,"--template-id","");
            if(!template.matches("[a-f0-9-]{36}"))throw new IllegalArgumentException("TEMPLATE_ID_REQUIRED");
            var env=LocalG1SetupMain.environment(root);String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");LocalG1SetupMain.requireLocalTarget(url);
            Map<String,String> protectedBefore;
            List<Map<String,Object>> catalogs;
            try(var c=DriverManager.getConnection(url,user,password)){LocalG1SetupMain.requireAdministrator(c,actor);protectedBefore=checksums(c);catalogs=db(c).queryForList("SELECT catalog_revision_id,sha256 FROM bda_field_catalog_revision ORDER BY revision_no");}
            var flyway=Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").target("56").cleanDisabled(true).baselineOnMigrate(false).load();
            var current=flyway.info().current();if(current==null||!Set.of("55","56").contains(current.getVersion().toString()))throw new IllegalStateException("EXPECTED_V55_OR_V56");
            for(var pending:flyway.info().pending())if(!"56".equals(pending.getVersion().toString()))throw new IllegalStateException("UNEXPECTED_PENDING_MIGRATION");
            var migration=flyway.migrate();var report=new LinkedHashMap<String,Object>();
            try(var c=DriverManager.getConnection(url,user,password)){
                if(!"bda".equals(c.getCatalog()))throw new IllegalArgumentException("LOCAL_BDA_REQUIRED");try(var s=c.createStatement()){s.execute("SET time_zone = '+00:00'");}
                var ds=new SingleConnectionDataSource(c,true);var db=new JdbcTemplate(ds);var manager=new DataSourceTransactionManager(ds);var tx=new TransactionTemplate(manager);
                var foundation=new FoundationService(db,new BCryptPasswordEncoder(),null,null,null);var inspector=new DocxInspector();var inventory=new TemplateV071Inventory(inspector,new DocxOutlineExtractor(inspector));
                var service=new TemplateMappingReviewService(db,foundation,new TemplateCatalog(db,inspector,manager),inventory,inspector,new AutomationAudit(db),new TemplateReviewAccess(foundation));
                tx.execute(status->{
                    db.queryForMap("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
                    String otherBefore=otherOccurrences(db,template),oldBindings=digest(db.queryForList("SELECT * FROM bda_template_binding_group WHERE template_id=? ORDER BY binding_group_id",template));
                    var bindingIds=db.queryForList("SELECT binding_group_id FROM bda_template_binding_group WHERE template_id=? ORDER BY binding_group_id",String.class,template);
                    var originalTemplate=templateMetadata(db,template);
                    for(var old:catalogs)if(!old.get("sha256").equals(db.queryForObject("SELECT sha256 FROM bda_field_catalog_revision WHERE catalog_revision_id=?",String.class,old.get("catalog_revision_id"))))throw new IllegalStateException("HISTORICAL_CATALOG_CHANGED");
                    var positions=db.queryForList("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=? AND raw_marker=? AND detector_version=? ORDER BY occurrence_id",String.class,template,"$$보관온도$$",TemplateV071Inventory.VERSION);
                    if(positions.isEmpty())throw new IllegalStateException("TEMPERATURE_MARKER_NOT_FOUND");
                    String id=positions.get(0),catalog=db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class),field=db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='project.stability_temperature'",String.class);
                    var model=service.model(actor,template,"mapping","","",0,id);var group=map(model.get("selectedGroup"));var selected=map(model.get("selectedOccurrence"));
                    if(((Number)group.get("location_count")).intValue()!=positions.size())throw new IllegalStateException("TEMPERATURE_GROUP_MISMATCH");
                    var form=Map.of("occurrenceId",id,"revision",selected.get("row_revision").toString(),"groupKey",group.get("group_key").toString(),"groupToken",group.get("group_token").toString(),"fieldId",field,"catalogRevisionId",catalog,"mode","CONFIRM");
                    report.put("before",summary(db,template));report.put("temperatureApplied",service.confirmGroup(actor,template,form));
                    long revision=revision(db,template);int audit=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);var retry=service.confirmGroup(actor,template,form);
                    if(!Boolean.FALSE.equals(retry.get("saved"))||revision!=revision(db,template)||audit!=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class))throw new IllegalStateException("DUPLICATE_SAVE_NOT_IDEMPOTENT");
                    var oldAfter=new ArrayList<Map<String,Object>>();for(String binding:bindingIds)oldAfter.add(db.queryForMap("SELECT * FROM bda_template_binding_group WHERE binding_group_id=? AND template_id=?",binding,template));
                    if(!otherBefore.equals(otherOccurrences(db,template))||!oldBindings.equals(digest(oldAfter))||!originalTemplate.equals(templateMetadata(db,template)))throw new IllegalStateException("EXISTING_MAPPING_OR_TEMPLATE_CHANGED");
                    report.put("after",summary(db,template));report.put("duplicateRetryChangedNothing",true);report.put("existingNonTemperatureMappingsUnchanged",true);report.put("oldBindingRecordsUnchanged",true);
                    var after=service.model(actor,template,"mapping","","",0,id);report.put("logicalMappingGroups",after.get("total"));
                    try{var plan=service.automaticPlan(actor,template);report.put("automaticPreview",Map.of("total",plan.get("total"),"ready",plan.get("ready"),"writesPerformed",false));}
                    catch(org.springframework.web.server.ResponseStatusException e){report.put("automaticPreview",Map.of("blocked",true,"code",Objects.toString(e.getReason(),"").split(":",2)[0],"writesPerformed",false));}
                    report.put("latestCatalog",db.queryForMap("SELECT revision_no,definition_count,sha256 FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1"));
                    report.put("temperatureField",db.queryForMap("SELECT field_key,field_definition_id,physical_source_path,read_adapter_id,selector_json FROM bda_field_definition WHERE field_key='project.stability_temperature'"));return null;
                });
                if(!protectedBefore.equals(checksums(c)))throw new IllegalStateException("PROTECTED_BUSINESS_DATA_CHANGED");
            }
            report.put("version",56);report.put("migrationsApplied",migration.migrationsExecuted);report.put("recordedUtc",Instant.now().toString());report.put("protectedTables",protectedBefore.keySet());report.put("originalBusinessValuesUnchanged",true);report.put("historicalCatalogsUnchanged",true);report.put("applicationStarted",false);report.put("dataDeleted",false);report.put("originalWordModified",false);report.put("businessApprovalPerformed",false);
            Path output=root.resolve("docs/bda/v0.7.3/G1/V56_local_marker_groups.json");Files.createDirectories(output.getParent());Files.writeString(output,JSON.writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("V56_MARKER_GROUPS_COMPLETE; temperatureMapped=true; duplicateRetryChangedNothing=true; originalBusinessValuesUnchanged=true; applicationStarted=false");
        }catch(Exception e){System.err.println("V56_MARKER_GROUPS_FAILED; type="+e.getClass().getSimpleName());if(e instanceof org.springframework.web.server.ResponseStatusException r)System.err.println(Objects.toString(r.getReason(),"REQUEST_REJECTED"));System.exit(1);}
    }
    private static Map<String,Object> summary(JdbcTemplate db,String template){return db.queryForMap("SELECT COUNT(*) positions,COUNT(DISTINCT BINARY raw_marker) distinct_markers,SUM(CASE WHEN status='CONFIRMED' THEN 1 ELSE 0 END) confirmed FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?",template,TemplateV071Inventory.VERSION);}
    private static long revision(JdbcTemplate db,String template){return db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template);}
    private static String otherOccurrences(JdbcTemplate db,String template){return digest(db.queryForList("SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND raw_marker<>? ORDER BY occurrence_id",template,"$$보관온도$$"));}
    private static String templateMetadata(JdbcTemplate db,String template){var row=db.queryForMap("SELECT * FROM bda_document_template WHERE template_id=?",template);row.remove("row_revision");return digest(row);}
    private static String digest(Object value){return DocxInspector.hash(JSON.writeValueAsString(value).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private static JdbcTemplate db(Connection c){return new JdbcTemplate(new SingleConnectionDataSource(c,true));}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value){return (Map<String,Object>)value;}
    private static String value(List<String> options,String key,String fallback){int at=options.indexOf(key);return at<0?fallback:options.get(at+1);}
    private static Map<String,String> checksums(Connection c)throws SQLException{
        var result=new TreeMap<String,String>();for(String table:List.of("users","user_system_roles","user_menu_action_permissions","system_menus","bda_project","bda_project_revision","bda_study","bda_study_document","bda_template_mapping_issue","bda_storage_object","bda_resource","bda_resource_lot","bda_document_approval","bda_document_review_event","bda_document_snapshot","bda_word_program_compile")){
            try(var s=c.createStatement();var r=s.executeQuery("CHECKSUM TABLE `"+table+"` EXTENDED")){if(!r.next()||r.getString(2)==null)throw new SQLException("SERVER_CHECKSUM_UNAVAILABLE");result.put(table,r.getString(2));}
        }return result;
    }
}

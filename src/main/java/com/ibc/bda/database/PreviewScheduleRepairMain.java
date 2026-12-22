package com.ibc.bda.database;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local repair of draft output baselines. Never rewrites schedule rows or immutable evidence. */
public final class PreviewScheduleRepairMain {
    private static final JsonMapper JSON=JsonMapper.builder().enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    public static void main(String[] args){
        try{
            LocalG1SetupMain.quietLogs();var options=List.of(args);
            if(!options.contains("--apply")||!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_APPLY_REQUIRED");
            Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();String actor=value(options,"--actor","admin");var env=LocalG1SetupMain.environment(root);String url=env.getRequiredProperty("spring.datasource.url");LocalG1SetupMain.requireLocalTarget(url);
            var report=new LinkedHashMap<String,Object>();
            try(var c=DriverManager.getConnection(url,env.getRequiredProperty("spring.datasource.username"),env.getProperty("spring.datasource.password",""))){
                LocalG1SetupMain.requireAdministrator(c,actor);if(!"bda".equals(c.getCatalog()))throw new IllegalArgumentException("LOCAL_BDA_REQUIRED");try(var s=c.createStatement()){s.execute("SET time_zone = '+00:00'");}
                var protectedBefore=checksums(c);var ds=new SingleConnectionDataSource(c,true);var db=new JdbcTemplate(ds);var manager=new DataSourceTransactionManager(ds);var tx=new TransactionTemplate(manager);tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);
                var foundation=new FoundationService(db,new BCryptPasswordEncoder(),null,null,null);var audit=new AutomationAudit(db);var inspector=new DocxInspector();var catalog=new TemplateCatalog(db,inspector,manager);
                var documents=new DocumentService(db,foundation,catalog,new FieldImpactService(db,audit),new MappingSnapshotCatalog(db));var inventory=new TemplateV071Inventory(inspector,new DocxOutlineExtractor(inspector));
                var reviews=new TemplateMappingReviewService(db,foundation,catalog,inventory,inspector,audit,new TemplateReviewAccess(foundation));var output=new TemplateV071OutputService(reviews,documents,inspector,audit,foundation);
                var oldSnapshots=db.queryForList("SELECT snapshot_id,sha256 FROM bda_document_snapshot ORDER BY snapshot_id");
                var rows=tx.execute(status->{
                    var result=new ArrayList<Map<String,Object>>();
                    for(var d:db.queryForList("SELECT d.document_id,d.template_id,s.study_id,s.project17_id FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id JOIN bda_document_template t ON t.template_id=d.template_id WHERE d.deleted_at IS NULL AND d.status='DRAFT' AND s.project17_id IS NOT NULL AND t.contract_version='V071' AND EXISTS(SELECT 1 FROM bda_word_program_compile p WHERE p.template_id=d.template_id) ORDER BY d.document_id")){
                        String id=d.get("document_id").toString(),template=d.get("template_id").toString();db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",d.get("study_id"));
                        var before=db.queryForMap("SELECT * FROM bda_study_document WHERE document_id=? FOR UPDATE",id);if(!"DRAFT".equals(before.get("status")))throw new IllegalStateException("DOCUMENT_STATUS_CHANGED");
                        var expected=canonicalDates(db,d.get("project17_id").toString());if(expected.isEmpty())continue;
                        long revision=((Number)before.get("draft_revision")).longValue();
                        var existing=db.queryForList("SELECT content_json FROM bda_document_snapshot WHERE document_id=? ORDER BY draft_revision DESC LIMIT 1",id);int mismatches=existing.isEmpty()?0:mismatches(parse(existing.get(0).get("content_json").toString()),expected);
                        String snapshot=documents.refreshPreviewBaseline(actor,id,revision,"SQL DATE의 UTC 전송 오류 보완: 저장 일자는 유지하고 현재 초안의 출력 입력 기준 재생성");
                        var input=parse(documents.snapshotJson(actor,id,snapshot));if(mismatches(input,expected)!=0)throw new IllegalStateException("FROZEN_SCHEDULE_STILL_DIFFERS");
                        var preview=output.previewCurrentDraft(actor,id);String compile=db.queryForObject("SELECT compile_id FROM bda_word_program_compile WHERE template_id=? ORDER BY compile_no DESC LIMIT 1",String.class,template);var compiled=reviews.compiled(actor,template,compile);
                        var rendered=new TemplateV071WordRenderer(inspector).render(compiled.content(),compiled.manifest(),input,parse(documents.mappingSnapshotJson(actor,id,snapshot)));
                        int checked=0;for(var cell:rendered.cells())if(expected.containsKey(cell.fieldKey())){if(!cell.state().equals("VALUE")||!expected.get(cell.fieldKey()).equals(cell.text()))throw new IllegalStateException("PREVIEW_SCHEDULE_STILL_DIFFERS");checked++;}
                        if(checked==0||!DocxInspector.hash(preview.content()).equals(DocxInspector.hash(rendered.content())))throw new IllegalStateException("PREVIEW_RENDER_NOT_REPRODUCIBLE");
                        var after=db.queryForMap("SELECT * FROM bda_study_document WHERE document_id=?",id);var beforeValues=new TreeMap<>(before);beforeValues.remove("draft_revision");var afterValues=new TreeMap<>(after);afterValues.remove("draft_revision");if(!JSON.writeValueAsString(beforeValues).equals(JSON.writeValueAsString(afterValues)))throw new IllegalStateException("DOCUMENT_BUSINESS_VALUES_CHANGED");
                        long finalRevision=((Number)after.get("draft_revision")).longValue();int audits=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
                        if(!snapshot.equals(documents.refreshPreviewBaseline(actor,id,finalRevision,"입력 기준 보완 재시도"))||audits!=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class))throw new IllegalStateException("REPAIR_NOT_IDEMPOTENT");
                        result.add(Map.of("documentId",id,"revisionBefore",revision,"revisionAfter",finalRevision,"priorSnapshotDateMismatches",mismatches,"currentSnapshotDateMismatches",0,"verifiedPreviewScheduleCells",checked,"previewSha256",DocxInspector.hash(preview.content()),"idempotent",true));
                    }
                    for(var snapshot:oldSnapshots){var old=db.queryForMap("SELECT content_json,sha256 FROM bda_document_snapshot WHERE snapshot_id=?",snapshot.get("snapshot_id"));if(!snapshot.get("sha256").equals(old.get("sha256"))||!snapshot.get("sha256").equals(DocxInspector.hash(old.get("content_json").toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))))throw new IllegalStateException("HISTORICAL_SNAPSHOT_CHANGED");}
                    return result;
                });
                if(!protectedBefore.equals(checksums(c)))throw new IllegalStateException("PROTECTED_BUSINESS_VALUES_CHANGED");report.put("documents",rows);report.put("protectedTables",protectedBefore.keySet());report.put("historicalSnapshotsPreserved",oldSnapshots.size());report.put("businessDatesChanged",false);report.put("originalTemplatesChanged",false);report.put("schemaChanged",false);report.put("applicationStarted",false);report.put("recordedUtc",Instant.now().toString());
            }
            Path target=root.resolve("docs/bda/v0.7.3/G1/preview_schedule_repair_20261215.json");Files.createDirectories(target.getParent());Files.writeString(target,JSON.writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("PREVIEW_SCHEDULE_REPAIR_COMPLETE; currentDateMismatches=0; businessDatesChanged=false; historicalSnapshotsPreserved=true; applicationStarted=false");
        }catch(Exception e){System.err.println("PREVIEW_SCHEDULE_REPAIR_FAILED; type="+e.getClass().getSimpleName());if(e instanceof org.springframework.web.server.ResponseStatusException r)System.err.println(Objects.toString(r.getReason(),"REQUEST_REJECTED"));System.exit(1);}
    }
    private static Map<String,String> canonicalDates(JdbcTemplate db,String project){var result=new TreeMap<String,String>();db.query("SELECT c.code_value,s.planned_date,s.actual_date FROM bda_project_schedule s JOIN system_codes c ON c.code_id=s.schedule_code_id WHERE s.project_id=?",(org.springframework.jdbc.core.RowCallbackHandler)r->{for(String side:List.of("planned","actual")){var day=r.getObject(side+"_date",LocalDate.class);if(day!=null)result.put("schedule."+r.getString("code_value")+"."+side,day.toString());}},project);return result;}
    private static int mismatches(Map<String,Object> input,Map<String,String> expected){int count=0;for(var row:rows(map(map(input.get("project")).get("operations")).get("schedule")))for(String side:List.of("planned","actual")){String key="schedule."+row.get("schedule_code")+"."+side;if(expected.containsKey(key)&&!expected.get(key).equals(Objects.toString(row.get(side+"_date"),"")))count++;}return count;}
    private static Map<String,Object> parse(String raw){return JSON.readValue(raw,Map.class);}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value){return value instanceof Map<?,?>?(Map<String,Object>)value:Map.of();}
    @SuppressWarnings("unchecked") private static List<Map<String,Object>> rows(Object value){return value instanceof List<?>?(List<Map<String,Object>>)value:List.of();}
    private static String value(List<String> options,String key,String fallback){int at=options.indexOf(key);return at<0?fallback:options.get(at+1);}
    private static Map<String,String> checksums(Connection c)throws SQLException{var values=new TreeMap<String,String>();for(String table:List.of("users","user_system_roles","user_menu_action_permissions","bda_project","bda_project_revision","bda_project_schedule","bda_project_user_assignment","bda_study","bda_document_template","bda_template_marker_occurrence","bda_template_binding_group","bda_resource","bda_resource_lot","bda_analysis_code_item_revision","bda_document_approval","bda_document_review_event","bda_word_program_compile")){try(var s=c.createStatement();var r=s.executeQuery("CHECKSUM TABLE `"+table+"` EXTENDED")){if(!r.next()||r.getString(2)==null)throw new SQLException("SERVER_CHECKSUM_UNAVAILABLE");values.put(table,r.getString(2));}}return values;}
}

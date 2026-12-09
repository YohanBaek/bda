package com.ibc.bda;

import com.ibc.bda.document.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:code_review_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=review-test-only","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc
class AnalysisCodeWorkflowTest {
    static final String URL="jdbc:h2:mem:code_review_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    @Autowired AnalysisCodeCatalog catalog;@Autowired JdbcTemplate db;@Autowired AnalysisCodeManagementService codes;@Autowired AnalysisCodeAssignmentService assignments;@Autowired AnalysisCodeReadModel read;
    @Autowired DocumentService documents;@Autowired DocumentAutomationService automation;@Autowired TemplateCatalog templates;@Autowired AnalysisUnitService units;@Autowired MockMvc mvc;
    String study,document,template,block,group,revision;
    @BeforeEach void setup(){
        // This fixed in-memory test database is never the configured local/production database.
        var flyway=Flyway.configure().dataSource(URL,"sa","review-test-only").cleanDisabled(false).load();flyway.clean();flyway.migrate();
        for(String id:List.of("writer","reviewer","operator","outsider","reader"))db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",id,id,id+"@example.test");
        for(String id:List.of("writer","reviewer"))db.update("INSERT INTO user_system_roles VALUES(?,'ADMIN')",id);for(String id:List.of("operator","outsider","reader"))db.update("INSERT INTO user_system_roles VALUES(?,'USER')",id);
        for(String id:List.of("writer","reviewer","operator","outsider"))for(String menu:List.of("studies","analysis-codes","document-templates","document-mappings"))for(String action:List.of("VIEW","WRITE"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,?,?)",id,menu,action);
        for(String id:List.of("writer","reviewer"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'analysis-codes','DELETE')",id);db.update("INSERT INTO user_menu_action_permissions VALUES('reader','analysis-codes','VIEW')");
        template=templates.register("writer","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"workflow-synthetic.docx",DocumentAutomationTest.docx("023_05",false,"_TocReview"));automation.extract("writer",template,"");
        study=documents.saveStudy("operator",Map.of("studyNo","REVIEW-001","title","코드 검토 시험"));document=documents.saveDocument("operator",study,Map.of("documentType","METHOD_VALIDATION_PROTOCOL","templateId",template,"protocolNo","CODE-001","versionNo","1"));
        block=db.queryForObject("SELECT block_id FROM bda_template_block WHERE section_id IN (SELECT section_id FROM bda_template_section WHERE template_id=?) ORDER BY sort_order LIMIT 1",String.class,template);
        for(String field:List.of("method.species","method.matrix","method.anticoagulant"))if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=?",Integer.class,field)==0)db.update("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,field_definition_id,immutable_allocation_key) VALUES(?,?,'TEXT','STUDY_FIELD','',TRUE,?,?)",field,field,StableFieldIdentity.id(field),StableFieldIdentity.allocation(field));
        db.update("INSERT INTO bda_template_section_field(link_id,section_id,block_id,field_key) SELECT 'review-field',section_id,block_id,'method.species' FROM bda_template_block WHERE block_id=?",block);
        group=codes.saveGroup("writer",new HashMap<>(Map.of("groupKey","species","nameKo","종","fieldKey","method.species")));
        revision=codes.saveItem("writer",itemForm(group,"human","사람","human"));
    }
    Map<String,String> itemForm(String g,String key,String ko,String en){return new HashMap<>(Map.of("groupId",g,"itemKey",key,"labelKo",ko,"labelEn",en,"outputKo",ko,"outputEn",en));}
    Map<String,String> transition(String action,long version){return new HashMap<>(Map.of("action",action,"revision",Long.toString(version),"reason","업무 확인","official","true"));}
    long groupVersion(String id){return db.queryForObject("SELECT row_revision FROM bda_analysis_code_group WHERE group_id=?",Long.class,id);}
    long reviewVersion(String id){var n=db.queryForList("SELECT row_revision FROM bda_analysis_revision_review WHERE item_revision_id=?",id);return n.isEmpty()?0:((Number)n.get(0).get("row_revision")).longValue();}
    Map<String,String> choose(long version,String g,String r){return new HashMap<>(Map.of("revision",Long.toString(version),g+"State","VALUE",g+"Revision",r,"reason","선택 변경"));}
    long draft(){return db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);}
    Map<String,String> apply(String set){return new HashMap<>(Map.of("assignmentSetId",set,"revision",Long.toString(draft()),"reason","연결 변경"));}
    void fails(int status,Runnable call){assertEquals(status,assertThrows(ResponseStatusException.class,call::run).getStatusCode().value());}

    String itemId(String r){return db.queryForObject("SELECT item_id FROM bda_analysis_code_item_revision WHERE item_revision_id=?",String.class,r);}
    long itemVersion(String i){return db.queryForObject("SELECT row_revision FROM bda_analysis_code_item WHERE item_id=?",Long.class,i);}
    void itemState(String i,String action){codes.itemState("writer",i,transition(action,itemVersion(i)));}
    @Test void registrationIsImmediatelySelectableAndLegacyReviewRoutesAreGone(){
        assertEquals("ACTIVE",db.queryForObject("SELECT state FROM bda_analysis_code_group WHERE group_id=?",String.class,group));assertFalse(db.queryForObject("SELECT test_only FROM bda_analysis_code_group WHERE group_id=?",Boolean.class,group));
        assertEquals("ACTIVE",db.queryForObject("SELECT state FROM bda_analysis_code_item WHERE item_id=?",String.class,itemId(revision)));String set=assignments.save("operator",study,choose(0,group,revision));assertFalse(read.set(set,study).isEmpty());
        fails(410,()->codes.groupTransition("writer",group,transition("approve",0)));fails(410,()->codes.revisionTransition("writer",revision,transition("approve",0)));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_analysis_review_event",Integer.class));
    }
    @Test void systemAdministratorUsesAllActionsWithoutMenuGrants()throws Exception{
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('sysadmin','unused','시스템 관리자','sys@example.test',FALSE)");db.update("INSERT INTO user_system_roles VALUES('sysadmin','SYSTEM_ADMIN')");
        String g=codes.saveGroup("sysadmin",Map.of("groupKey","matrix","nameKo","매질","fieldKey","method.matrix"));String r=codes.saveItem("sysadmin",itemForm(g,"plasma","혈장","plasma"));String set=assignments.save("sysadmin",study,choose(0,g,r));assignments.apply("sysadmin",document,apply(set));assertEquals("혈장",read.value(read.selections(read.document(document)).stream().filter(x->g.equals(x.get("groupId"))).findFirst().orElseThrow()).get("text"));
        mvc.perform(get("/admin/analysis-workbench/codes").with(user("sysadmin"))).andExpect(status().isOk()).andExpect(content().string(containsString("등록·수정 즉시 사용")));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM user_menu_action_permissions WHERE user_id='sysadmin'",Integer.class));
    }
    @Test void inactiveWrongGroupAndExpiredChoicesAreRejected(){
        String i=itemId(revision);itemState(i,"deactivate");fails(400,()->assignments.save("operator",study,choose(0,group,revision)));itemState(i,"activate");
        var expired=itemForm(group,"old","과거","past");expired.put("validTo","2000-01-01");String r=codes.saveItem("writer",expired);fails(400,()->assignments.save("operator",study,choose(0,group,r)));
        String g=codes.saveGroup("writer",Map.of("groupKey","matrix","nameKo","매질","fieldKey","method.matrix"));String wrong=codes.saveItem("writer",itemForm(g,"serum","혈청","serum"));fails(400,()->assignments.save("operator",study,choose(0,group,wrong)));
    }
    @Test void manualValuesAndFrozenBytesRemainUntilExplicitApplyAndDetach(){
        automation.saveValue("operator",document,block,Map.of("fieldKey","method.species","valueState","VALUE","value","수동 값","revision",Long.toString(draft())));long v=draft();String snap=documents.snapshot("operator",document,v,"");String old=documents.snapshotJson("operator",document,snap);
        String set=assignments.save("operator",study,choose(0,group,revision));assertTrue(read.document(document).isEmpty());assertEquals(v,draft());assignments.apply("operator",document,apply(set));fails(400,()->automation.saveValue("operator",document,block,Map.of("fieldKey","method.species","valueState","VALUE","value","위조","revision",Long.toString(draft()),"reason","위조")));
        var detach=apply(set);detach.put("detach","true");assignments.apply("operator",document,detach);assertTrue(read.document(document).isEmpty());assertEquals("수동 값",db.queryForObject("SELECT value_text FROM bda_study_field WHERE document_id=? AND field_key='method.species'",String.class,document));assertEquals(old,documents.snapshotJson("operator",document,snap));
    }
    @Test void usedEditRequiresImpactConfirmationAndPinsOldAssignments(){
        String set=assignments.save("operator",study,choose(0,group,revision));assignments.apply("operator",document,apply(set));var pinned=read.document(document);String snap=documents.snapshot("operator",document,draft(),"");String old=documents.snapshotJson("operator",document,snap);
        var edit=itemForm(group,"human","사람 개정","human revised");edit.put("itemId",itemId(revision));edit.put("currentRevisionId",revision);edit.put("reason","출력 문구 개정");fails(400,()->codes.saveItem("writer",edit));edit.put("impactConfirmed","true");edit.put("expectedAffectedStudies","1");String second=codes.saveItem("writer",edit);assertEquals(pinned,read.document(document));assertEquals(true,((List<Map<String,Object>>)assignments.model("operator",study).get("groups")).get(0).get("code_changed"));
        assertThrows(Exception.class,()->db.update("UPDATE bda_analysis_code_item_revision SET output_ko='변조' WHERE item_revision_id=?",revision));assertThrows(Exception.class,()->db.update("DELETE FROM bda_analysis_code_item_revision WHERE item_revision_id=?",revision));
        assertEquals("사람",db.queryForObject("SELECT output_ko FROM bda_analysis_code_item_revision WHERE item_revision_id=?",String.class,revision));String latest=assignments.save("operator",study,choose(1,group,second));assertEquals(pinned,read.document(document));assignments.apply("operator",document,apply(latest));assertEquals("사람 개정",read.value(read.selections(read.document(document)).get(0)).get("text"));assertEquals(old,documents.snapshotJson("operator",document,snap));
    }
    @Test void naUnsetAndValueRemainDifferent(){
        var f=new HashMap<>(Map.of("revision","0",group+"State","NOT_APPLICABLE",group+"NaReason","미적용"));fails(400,()->assignments.save("operator",study,f));String g=codes.saveGroup("writer",Map.of("groupKey","anticoagulant","nameKo","항응고제","fieldKey","method.anticoagulant","allowNa","true"));f.clear();f.put("revision","0");f.put(g+"State","NOT_APPLICABLE");fails(400,()->assignments.save("operator",study,f));f.put(g+"NaReason","혈청 사용");String set=assignments.save("operator",study,f);assertEquals(Set.of("UNSET","NOT_APPLICABLE"),new HashSet<>(read.selections(read.set(set,study)).stream().map(x->x.get("state")).toList()));
    }
    @Test void staleGroupItemAndProjectChangesFail(){
        var edit=Map.of("groupId",group,"groupKey","species","nameKo","종 수정","fieldKey","method.species","revision","0","reason","수정");codes.saveGroup("writer",edit);fails(409,()->codes.saveGroup("writer",edit));String i=itemId(revision);long v=itemVersion(i);itemState(i,"deactivate");fails(409,()->codes.itemState("writer",i,transition("activate",v)));itemState(i,"activate");assignments.save("operator",study,choose(0,group,revision));fails(409,()->assignments.save("operator",study,choose(0,group,revision)));
    }
    @Test void concurrentProjectSaveCreatesOneVersion()throws Exception{
        var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);try{Callable<Integer> call=()->{start.await();try{assignments.save("operator",study,choose(0,group,revision));return 200;}catch(ResponseStatusException e){return e.getStatusCode().value();}};var a=pool.submit(call);var b=pool.submit(call);start.countDown();assertEquals(Set.of(200,409),new HashSet<>(List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS))));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_analysis_assignment_set",Integer.class));}finally{pool.shutdownNow();}
    }
    @Test void usedDeleteFailsInServiceAndSqlAndRefusalIsAudited(){
        assignments.save("operator",study,choose(0,group,revision));String i=itemId(revision);fails(409,()->itemState(i,"delete"));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='ANALYSIS_CODE_DELETE_REJECTED'",Integer.class));assertThrows(Exception.class,()->db.update("UPDATE bda_analysis_code_item SET state='DELETED' WHERE item_id=?",i));assertThrows(Exception.class,()->db.update("DELETE FROM bda_analysis_code_item WHERE item_id=?",i));assertThrows(Exception.class,()->db.update("UPDATE bda_analysis_code_group SET state='DELETED' WHERE group_id=?",group));
    }
    @Test void unusedLogicalDeleteReservesKeyAndPreventsReuse(){
        String r=codes.saveItem("writer",itemForm(group,"unused","미사용","unused"));String i=itemId(r);itemState(i,"delete");assertEquals("DELETED",db.queryForObject("SELECT state FROM bda_analysis_code_item WHERE item_id=?",String.class,i));fails(409,()->codes.saveItem("writer",itemForm(group,"unused","재사용","reuse")));fails(400,()->itemState(i,"activate"));assertThrows(Exception.class,()->db.update("UPDATE bda_analysis_code_item SET item_key='changed' WHERE item_id=?",i));
        fails(400,()->assignments.save("operator",study,choose(0,group,r)));
    }
    @Test void assignmentAndDeleteRaceCannotLeaveDeletedReferences()throws Exception{
        var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);String i=itemId(revision);try{var a=pool.submit(()->{start.await();try{assignments.save("operator",study,choose(0,group,revision));return 200;}catch(ResponseStatusException e){return e.getStatusCode().value();}});var b=pool.submit(()->{start.await();try{itemState(i,"delete");return 200;}catch(ResponseStatusException e){return e.getStatusCode().value();}});start.countDown();var outcomes=List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));assertEquals(1,outcomes.stream().filter(x->x==200).count());assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_assignment a JOIN bda_analysis_code_item i ON i.item_id=a.item_id WHERE i.state='DELETED'",Integer.class));}finally{pool.shutdownNow();}
    }
    @Test void auditFailureRollsBackEditsAndSelections(){
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_code_audit CHECK(reason<>'reject-code')");try{var f=itemForm(group,"human","수정","changed");f.put("itemId",itemId(revision));f.put("currentRevisionId",revision);f.put("reason","reject-code");assertThrows(Exception.class,()->codes.saveItem("writer",f));assertEquals(revision,db.queryForObject("SELECT current_revision_id FROM bda_analysis_code_item WHERE item_id=?",String.class,itemId(revision)));var choose=choose(0,group,revision);choose.put("reason","reject-code");/* initial registration supplies its own fixed reason */String set=assignments.save("operator",study,choose);var changed=choose(1,group,revision);changed.put(group+"State","UNSET");changed.put("reason","reject-code");assertThrows(Exception.class,()->assignments.save("operator",study,changed));assertEquals(set,assignments.latest(study).get("assignmentSetId"));}finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_code_audit");}
    }
    @Test void inactivePreservesHistoricalSelectionsAndUnitNeedsNoApproval(){
        String set=assignments.save("operator",study,choose(0,group,revision));assignments.apply("operator",document,apply(set));var old=read.document(document);itemState(itemId(revision),"deactivate");assertEquals(old,read.document(document));assertEquals(set,assignments.save("operator",study,choose(1,group,revision)));String other=documents.saveStudy("operator",Map.of("studyNo","OTHER-002","title","새 과제"));fails(400,()->assignments.save("operator",other,choose(0,group,revision)));assertTrue(automation.units().stream().anyMatch(x->x.get("unit_code").equals("s")));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM system_codes WHERE group_code='UNIT'",Integer.class));
    }
    @Test void permissionsCsrfAndEscapingRemainEnforced()throws Exception{
        codes.saveItem("writer",itemForm(group,"escape","<script>alert(1)</script>","escape"));mvc.perform(get("/admin/analysis-workbench/codes").with(user("reader"))).andExpect(status().isOk()).andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")));mvc.perform(get("/analysis-workbench/studies/"+study+"/conditions").with(user("outsider"))).andExpect(status().isForbidden());mvc.perform(post("/analysis-workbench/studies/"+study+"/conditions").with(user("operator"))).andExpect(status().isForbidden());fails(403,()->codes.saveItem("reader",itemForm(group,"forbidden","금지","forbidden")));mvc.perform(post("/admin/analysis-workbench/items/"+itemId(revision)+"/state").with(user("reader")).with(csrf()).param("action","delete").param("revision","1").param("reason","위조")).andExpect(status().isForbidden());
    }

    @Test void listsAreBoundedSearchableAndNotInlineEditors()throws Exception{
        for(int n=0;n<56;n++)codes.saveItem("writer",itemForm(group,"bulk"+String.format("%02d",n),"목록 시험 "+n,"bulk "+n));
        var page=catalog.page("reader",AnalysisCodeCatalog.Filter.parse(Map.of("groupId",group,"q","bulk","page","2")));assertEquals(56L,page.get("total"));var rows=(List<Map<String,Object>>)page.get("rows");assertEquals(25,rows.size());assertEquals("bulk25",rows.get(0).get("item_key"));assertEquals("bulk49",rows.get(24).get("item_key"));
        mvc.perform(get("/admin/analysis-workbench/codes").with(user("reader")).param("groupId",group).param("q","bulk").param("page","2")).andExpect(status().isOk()).andExpect(r->{String body=r.getResponse().getContentAsString();String table=body.substring(body.indexOf("<tbody>"),body.indexOf("</tbody>"));assertEquals(25,java.util.regex.Pattern.compile("<tr(?:\\s|>)").matcher(table).results().count());}).andExpect(content().string(org.hamcrest.Matchers.not(containsString("name=\"labelKo\"")))).andExpect(content().string(containsString("bulk25")));
        assertEquals(0L,catalog.page("reader",AnalysisCodeCatalog.Filter.parse(Map.of("q","%"))).get("total"));assertEquals(0L,catalog.page("reader",AnalysisCodeCatalog.Filter.parse(Map.of("q","' OR 1=1 --"))).get("total"));
    }
    @Test void editorsHandleGroupsCodesAndUnitsAndRequireWritePermission()throws Exception{
        String unit=db.queryForObject("SELECT i.item_id FROM bda_analysis_code_item i JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE g.group_key='UNIT' AND i.item_key='h'",String.class);String ug=db.queryForObject("SELECT group_id FROM bda_analysis_code_item WHERE item_id=?",String.class,unit);
        mvc.perform(get("/admin/analysis-workbench/items/new").with(user("writer"))).andExpect(status().isOk()).andExpect(content().string(containsString("name=\"targetGroupId\"")));
        for(String g:List.of(group,ug))mvc.perform(get("/admin/analysis-workbench/items/new").with(user("writer")).param("targetGroupId",g)).andExpect(status().isOk()).andExpect(r->{assertTrue(input(r,"reason").contains("type=\"hidden\""));assertTrue(input(r,"reason").contains("신규저장"));});
        mvc.perform(get("/admin/analysis-workbench/items/"+unit+"/edit").with(user("writer"))).andExpect(status().isOk()).andExpect(r->assertTrue(input(r,"unitCode").contains("readonly"))).andExpect(r->assertTrue(input(r,"reason").contains("required")));
        mvc.perform(get("/admin/analysis-workbench/items/"+itemId(revision)+"/edit").with(user("writer"))).andExpect(status().isOk()).andExpect(r->assertFalse(input(r,"currentRevisionId").isEmpty()));
        mvc.perform(get("/admin/analysis-workbench/groups/new").with(user("writer"))).andExpect(status().isOk());mvc.perform(get("/admin/analysis-workbench/groups/"+group+"/edit").with(user("writer"))).andExpect(status().isOk());
        mvc.perform(get("/admin/analysis-workbench/items/"+itemId(revision)+"/edit").with(user("reader"))).andExpect(status().isForbidden());mvc.perform(get("/admin/analysis-workbench/items/new").with(user("reader"))).andExpect(status().isForbidden());
    }
    @Test void confirmationDoesNotMutateAndSaveReturnsToEncodedListContext()throws Exception{
        String item=itemId(revision);int audits=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);mvc.perform(get("/admin/analysis-workbench/items/"+item+"/action").with(user("writer")).param("action","delete")).andExpect(status().isOk()).andExpect(r->assertTrue(input(r,"reason").contains("required")));assertEquals(audits,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
        var response=mvc.perform(post("/admin/analysis-workbench/items/"+item+"/state").with(user("writer")).with(csrf()).param("action","delete").param("revision",Long.toString(itemVersion(item))).param("reason","미사용 정리").param("listGroupId",group).param("listQuery","Na+ %&").param("listPage","2")).andExpect(status().is3xxRedirection()).andReturn().getResponse();String location=response.getHeader("Location");assertTrue(location.startsWith("/admin/analysis-workbench/codes?"));String encoded=location.substring(location.indexOf("&q=")+3,location.indexOf("&state="));assertEquals("Na+ %&",java.net.URLDecoder.decode(encoded,java.nio.charset.StandardCharsets.UTF_8));assertTrue(location.contains("page=2"));assertEquals("DELETED",db.queryForObject("SELECT state FROM bda_analysis_code_item WHERE item_id=?",String.class,item));
        assertEquals(1L,catalog.page("reader",AnalysisCodeCatalog.Filter.parse(Map.of("state","DELETED"))).get("total"));mvc.perform(get("/admin/analysis-workbench/items/"+item).with(user("reader"))).andExpect(status().isOk()).andExpect(content().string(containsString("신규저장")));
    }
    @Test void usedItemsHaveImpactChecksAndDisabledDeleteInList()throws Exception{
        assignments.save("operator",study,choose(0,group,revision));String item=itemId(revision);mvc.perform(get("/admin/analysis-workbench/codes").with(user("writer")).param("groupId",group)).andExpect(status().isOk()).andExpect(r->assertTrue(r.getResponse().getContentAsString().matches("(?s).*<button[^>]*disabled[^>]*>삭제</button>.*")));
        mvc.perform(get("/admin/analysis-workbench/items/"+item+"/edit").with(user("writer"))).andExpect(status().isOk()).andExpect(r->assertTrue(input(r,"impactConfirmed").contains("required"))).andExpect(r->assertTrue(input(r,"expectedAffectedStudies").contains("value=\"1\"")));
        mvc.perform(get("/admin/analysis-workbench/items/"+item+"/action").with(user("writer")).param("action","delete")).andExpect(status().isOk()).andExpect(r->assertFalse(r.getResponse().getContentAsString().contains("/items/"+item+"/state")));
        mvc.perform(get("/admin/analysis-workbench/items/"+item).with(user("reader"))).andExpect(status().isOk()).andExpect(content().string(containsString("REVIEW-001")));
        mvc.perform(get("/admin/analysis-workbench/groups/"+group).with(user("reader"))).andExpect(status().isOk()).andExpect(content().string(containsString("문서 매핑 사용처 1건")));
        mvc.perform(get("/admin/analysis-workbench/codes").with(user("writer")).param("tab","groups")).andExpect(status().isOk()).andExpect(content().string(containsString("코드 조회")));
    }
    String input(org.springframework.test.web.servlet.MvcResult result,String name)throws Exception{var matcher=java.util.regex.Pattern.compile("<input\\b[^>]*\\bname=\""+java.util.regex.Pattern.quote(name)+"\"[^>]*>").matcher(result.getResponse().getContentAsString());assertTrue(matcher.find(),"Missing input: "+name);return matcher.group();}
}

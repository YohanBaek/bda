package com.ibc.bda;

import com.ibc.bda.document.*;
import java.time.*;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Only synthetic H2 fixtures. Dashboard GETs never seed or mutate business data. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:dashboard;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=dashboard-test","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test") @AutoConfigureMockMvc
class DashboardTest {
    @Autowired JdbcTemplate db; @Autowired DashboardService dashboard; @Autowired ProjectRegistry registry;
    @Autowired DocumentService docs; @Autowired TemplateCatalog templates; @Autowired AnalysisCodeManagementService codes;
    @Autowired DocumentApprovalService approvals; @Autowired MockMvc mvc; @Autowired TemplateV071Service inventory;
    String species,matrix,facility,template;
    final LocalDate today=LocalDate.now(ZoneId.of("Asia/Seoul"));

    @BeforeEach void fixtures(){
        var flyway=Flyway.configure().dataSource("jdbc:h2:mem:dashboard;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","dashboard-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();
        for(String u:List.of("admin","author","lead","ops","viewer","stranger","qa","blocked")){
            db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",u,u,u+"@example.test");
            db.update("INSERT INTO user_system_roles VALUES(?,?)",u,u.equals("admin")?"SYSTEM_ADMIN":"USER");
            if(!u.equals("admin")&&!u.equals("blocked")){db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies','VIEW')",u);if(!u.equals("viewer"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies','WRITE')",u);}
        }
        species=code("SPECIES");matrix=code("MATRIX");facility=docs.saveOrganization("admin",Map.of("organizationType","B","codeNumber","001","nameKo","합성 분석기관","nameEn","Synthetic Facility","active","true"));
        template=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"synthetic-dashboard.docx",DocumentAutomationTest.docx("023_05",false,"_TocDashboard"));
    }
    String code(String key){String group=UUID.randomUUID().toString();db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,source_hash,test_only) VALUES(?,?,?,'synthetic',FALSE)",group,key,key);return codes.saveItem("admin",Map.of("groupId",group,"itemKey",key.toLowerCase(),"labelKo","합성 "+key,"labelEn",key,"outputKo","합성 "+key,"outputEn",key));}
    String project(String no){return registry.save("author","",Map.of("projectType","MV","studyNo",no,"title","합성 과제 "+no,"speciesRevision",species,"matrixRevision",matrix,"analyteName","Synthetic analyte","facility",facility));}
    String study(String p){return db.queryForObject("SELECT study_id FROM bda_study WHERE project17_id=?",String.class,p);}
    String document(String p,String version){return docs.saveDocument("author",study(p),Map.of("templateId",template,"protocolNo","SYN-"+p.substring(0,8),"versionNo",version));}
    void member(String p,String actor){db.update("INSERT INTO bda_study_members VALUES(?,?,'VIEWER')",study(p),actor);}
    String assignment(String p,String actor,String role){String id=UUID.randomUUID().toString();db.update("INSERT INTO bda_project_user_assignment(assignment_id,project_id,user_id,role_code_id,change_reason,created_by,updated_by) VALUES(?,?,?,?,'synthetic','admin','admin')",id,p,actor,"v18-role-"+role);return id;}
    void event(String d,String action,long revision){db.update("INSERT INTO bda_document_review_event(event_id,document_id,action,from_status,to_status,draft_revision,actor,reason) VALUES(?,?,?,?,?,?,'author','synthetic')",UUID.randomUUID().toString(),d,action,action.equals("SUBMIT")?"DRAFT":"REVIEW",action.equals("SUBMIT")?"REVIEW":"DRAFT",revision);}
    void review(String d){event(d,"SUBMIT",0);db.update("UPDATE bda_study_document SET status='REVIEW' WHERE document_id=?",d);}
    DashboardFilter filter(String... values){var m=new HashMap<String,String>();for(int i=0;i<values.length;i+=2)m.put(values[i],values[i+1]);return DashboardFilter.from(m);}
    long kpi(DashboardService.Work work,String key){return work.kpis().stream().filter(k->k.key().equals(key)).findFirst().orElseThrow().count();}
    void schedule(String p,String code,LocalDate date,String actual){db.update("UPDATE bda_project_schedule SET planned_date=?,planned_status='VALUE',actual_date=?,actual_status=?,actual_reason=? WHERE project_id=? AND schedule_code_id=?",date,actual.equals("VALUE")?date:null,actual,actual.equals("NOT_APPLICABLE")?"합성 해당 없음":"",p,"v18-schedule-"+code);}

    @Test void scopeIsUnionWithoutAdministratorBypassOrAssignmentGrants()throws Exception{
        String p=project("SYN-PRIVATE"),d=document(p,"01");assignment(p,"stranger","director");
        assertEquals(1,dashboard.studies("author",filter()).total());assertEquals(0,dashboard.studies("stranger",filter()).total());assertEquals(0,dashboard.studies("admin",filter()).total());
        mvc.perform(get("/api/dashboard/my-studies").with(user("stranger")).param("userId","author").param("role","SYSTEM_ADMIN")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/studies/documents/"+d).with(user("stranger"))).andExpect(status().isForbidden());
        member(p,"lead");assignment(p,"lead","director");assignment(p,"lead","analyst");assignment(p,"lead","director");
        assertEquals(1,dashboard.studies("lead",filter()).total());assertEquals(1,kpi(dashboard.summary("lead",filter()),"projects"));assertEquals(2,dashboard.studies("lead",filter()).rows().get(0).roles().size());
    }
    @Test void currentApprovalStageAndSelfApprovalFollowExistingPolicy(){
        String p=project("SYN-REVIEW"),d=document(p,"01");member(p,"lead");assignment(p,"lead","director");review(d);
        assertTrue(approvals.status("lead",d).canDecide());assertEquals(1,kpi(dashboard.summary("lead",filter()),"plans"));assertEquals(d,dashboard.tasks("lead",filter("task","APPROVAL")).rows().get(0).id());
        db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason,recorded_at) VALUES(?,'lead','DOCUMENT_FIELD_UPDATE','DOCUMENT',?,'synthetic','synthetic',?)",UUID.randomUUID().toString(),d,LocalDateTime.now(ZoneOffset.UTC).plusMinutes(1));
        assertFalse(approvals.status("lead",d).canDecide());assertEquals(0,dashboard.tasks("lead",filter("task","APPROVAL")).total());
        // Even an active director who is the author cannot approve their own document.
        member(p,"author");assignment(p,"author","director");assertEquals(0,dashboard.tasks("author",filter("task","APPROVAL")).total());
    }
    @Test void expiredAssignmentStaleSubmissionAndOperationsRoleDoNotCreateApprovalTasks(){
        String p=project("SYN-STAGE"),d=document(p,"01");member(p,"lead");String a=assignment(p,"lead","director");review(d);
        db.update("UPDATE bda_study_document SET draft_revision=1 WHERE document_id=?",d);assertEquals(0,dashboard.tasks("lead",filter()).total());
        event(d,"SUBMIT",1);assertEquals(1,dashboard.tasks("lead",filter()).total());
        db.update("UPDATE bda_project_user_assignment SET effective_to=? WHERE assignment_id=?",today.minusDays(1),a);assertEquals(0,dashboard.tasks("lead",filter()).total());
        member(p,"ops");assignment(p,"ops","operation");var work=dashboard.summary("ops",filter());assertEquals(List.of("projects","plans","reports","overdue"),work.kpis().stream().map(DashboardService.Kpi::key).toList());assertEquals(0,work.kpis().get(1).count());assertEquals(0,dashboard.tasks("ops",filter()).total());
    }
    @Test void rejectResubmitAndWithdrawRefreshTheExistingRevision(){
        String p=project("SYN-CORRECTION"),d=document(p,"01");review(d);assertEquals(1,dashboard.tasks("author",filter("task","WAITING")).total());
        event(d,"REJECT",0);db.update("UPDATE bda_study_document SET status='DRAFT',draft_revision=1 WHERE document_id=?",d);
        assertEquals(1,dashboard.tasks("author",filter("task","CORRECTION")).total());assertEquals(0,dashboard.tasks("author",filter("task","DRAFT")).total());
        event(d,"SUBMIT",1);db.update("UPDATE bda_study_document SET status='REVIEW' WHERE document_id=?",d);assertEquals(0,dashboard.tasks("author",filter("task","CORRECTION")).total());assertEquals(1,dashboard.tasks("author",filter("task","WAITING")).total());
        db.update("UPDATE bda_study_document SET status='WITHDRAWN' WHERE document_id=?",d);assertEquals(0,dashboard.tasks("author",filter()).total());
    }
    @Test void taskKpiLinksKeepTheirUnitsAndFilters(){
        String p=project("SYN-LINK"),d=document(p,"01");member(p,"lead");assignment(p,"lead","director");review(d);var work=dashboard.summary("lead",filter("q","SYN-LINK","kind","REPORT"));
        assertEquals(1,kpi(work,"plans"));var link=work.kpis().stream().filter(k->k.key().equals("plans")).findFirst().orElseThrow().href();
        assertTrue(link.contains("q=SYN-LINK")&&link.contains("task=APPROVAL")&&link.contains("kind=PLAN")&&link.endsWith("#my-tasks"));
        var rows=dashboard.tasks("lead",filter("q","SYN-LINK","task","APPROVAL","kind","PLAN"));assertEquals(kpi(work,"plans"),rows.total());assertEquals("01",rows.rows().get(0).version());assertEquals("author",rows.rows().get(0).requestedBy());assertEquals(d,rows.rows().get(0).id());
    }
    @Test void scheduleDatesAreCalendarDatesAndOverdueExcludesDoneAndNotApplicable(){
        String p=project("SYN-DATES");schedule(p,"analysis-start",today.minusDays(2),"UNSET");schedule(p,"experiment-start",today,"UNSET");schedule(p,"experiment-end",today.minusDays(1),"VALUE");schedule(p,"analysis-end",today.minusDays(1),"NOT_APPLICABLE");
        var upcoming=dashboard.schedules("author",filter());assertEquals(1,upcoming.total());assertEquals(today.toString(),upcoming.rows().get(0).planned());assertFalse(upcoming.rows().get(0).overdue());
        var overdue=dashboard.schedules("author",filter("range","overdue"));assertEquals(1,overdue.total());assertEquals(today.minusDays(2).toString(),overdue.rows().get(0).planned());assertTrue(overdue.rows().get(0).overdue());
        member(p,"lead");assignment(p,"lead","director");assertEquals(overdue.total(),kpi(dashboard.summary("lead",filter()),"overdue"));
        schedule(p,"experiment-start",today.plusDays(8),"UNSET");assertEquals(0,dashboard.schedules("author",filter()).total());assertEquals(1,dashboard.schedules("author",filter("days","30")).total());
    }
    @Test void revocationIsImmediateAndReadOnlyUsersReceiveNoActionCounts()throws Exception{
        String p=project("SYN-REVOKE"),d=document(p,"01");member(p,"viewer");var work=dashboard.summary("viewer",filter());assertFalse(work.writable());assertNull(work.kpis().get(1).count());assertEquals(0,dashboard.tasks("viewer",filter()).total());
        db.update("DELETE FROM bda_study_members WHERE study_id=? AND user_id='viewer'",study(p));assertEquals(0,dashboard.studies("viewer",filter()).total());mvc.perform(get("/studies/documents/"+d).with(user("viewer"))).andExpect(status().isForbidden());
        member(p,"lead");assignment(p,"lead","director");review(d);db.update("DELETE FROM user_menu_action_permissions WHERE user_id='lead' AND action_code='VIEW'");
        assertEquals("DENIED",dashboard.summary("lead",filter()).state());mvc.perform(get("/api/dashboard/my-studies").with(user("lead"))).andExpect(status().isForbidden());
    }
    @Test void progressAndLayoutUseProjectAccessRatherThanADashboardRole(){
        String managed=project("SYN-MANAGED"),other=project("SYN-VIEWED");String d=document(managed,"01");document(other,"01");member(managed,"lead");member(other,"lead");assignment(managed,"lead","director");assignment(other,"lead","analyst");review(d);
        var progress=dashboard.progress("lead",filter());assertEquals(2,progress.rows().get(0).total());assertEquals(1,progress.rows().get(0).review());
        var work=dashboard.summary("lead",filter("q","no-match"));assertEquals("READY",work.state());assertEquals(0,kpi(work,"projects"));assertEquals(dashboard.summary("author",filter()).kpis().stream().map(DashboardService.Kpi::label).toList(),dashboard.summary("lead",filter()).kpis().stream().map(DashboardService.Kpi::label).toList());
    }
    @Test void pagingSearchAndClosedScopeNeverExpandAccess(){
        for(int i=0;i<12;i++)project("SYN-PAGE-"+String.format("%02d",i));var first=dashboard.studies("author",filter("size","5"));var second=dashboard.studies("author",filter("size","5","studyPage","2"));assertEquals(12,first.total());assertEquals(5,first.rows().size());assertEquals(3,first.pages());assertTrue(Collections.disjoint(first.rows().stream().map(DashboardService.Study::id).toList(),second.rows().stream().map(DashboardService.Study::id).toList()));assertEquals(first.rows(),dashboard.studies("author",filter("size","5")).rows());
        assertEquals(0,dashboard.studies("author",filter("q","%_")).total());assertEquals(0,dashboard.studies("stranger",filter("scope","all")).total());
        db.update("UPDATE bda_study SET status='CLOSED' WHERE study_no='SYN-PAGE-00'");assertEquals(11,dashboard.studies("author",filter()).total());assertEquals(1,dashboard.studies("author",filter("scope","closed")).total());assertEquals(12,dashboard.studies("author",filter("scope","all")).total());
    }
    @Test void administratorHasManagementMetadataButNoImplicitBusinessScope(){
        project("SYN-NOT-ADMIN");var admin=dashboard.administration("admin",filter());assertEquals("READY",admin.state());assertEquals(0,admin.kpis().get(0).count());assertNull(admin.kpis().get(2).count());assertNull(admin.kpis().get(3).count());assertTrue(admin.templates().rows().get(0).unscanned());
        assertTrue(admin.operations().stream().anyMatch(o->o.label().equals("백업")&&o.state().equals("미연계")&&o.checkedAt().isBlank()));assertTrue(admin.operations().stream().anyMatch(o->o.label().equals("DB")&&o.state().equals("조회 성공")&&!o.checkedAt().isBlank()));assertEquals(0,dashboard.studies("admin",filter()).total());
        db.update("UPDATE bda_document_template SET status='APPROVED',mapping_approval_state='APPROVED',lifecycle_state='ACTIVE',official_release_allowed=TRUE WHERE template_id=?",template);assertEquals(1,dashboard.administration("admin",filter()).kpis().get(0).count());
        db.update("UPDATE bda_document_template SET valid_to=? WHERE template_id=?",today.minusDays(1),template);assertEquals(0,dashboard.administration("admin",filter()).kpis().get(0).count());
    }
    @Test void unsupportedQaWorkflowAndInactiveReportsAreExplicit(){
        String p=project("SYN-QA");document(p,"01");member(p,"qa");assignment(p,"qa","qa");var work=dashboard.summary("qa",filter());assertEquals("",work.message());assertEquals(dashboard.summary("author",filter()).kpis().stream().map(DashboardService.Kpi::label).toList(),work.kpis().stream().map(DashboardService.Kpi::label).toList());assertEquals(0,dashboard.tasks("qa",filter()).total());assertEquals("보고서 양식 준비 중",dashboard.studies("qa",filter()).rows().get(0).reportMessage());assertNull(dashboard.studies("qa",filter()).rows().get(0).report());
    }
    @Test void integrityAndDatabaseFailuresAreErrorsNotEmptySuccess(){
        String p=project("SYN-INTEGRITY");db.update("UPDATE bda_project SET row_revision=77 WHERE project_id=?",p);
        // A missing pinned revision must not silently become an empty project with a successful state.
        var r=dashboard.studies("author",filter());assertEquals("ERROR",r.state());assertNull(r.total());
    }
    @Test void failedScheduleQueryReturns503WithoutSqlOrFalseZero()throws Exception{
        project("SYN-DB-FAULT");db.execute("ALTER TABLE bda_project_schedule RENAME TO dashboard_fault_schedule");
        try{assertEquals("ERROR",dashboard.summary("author",filter()).state());var data=dashboard.schedules("author",filter());assertEquals("ERROR",data.state());assertNull(data.total());assertEquals("READY",dashboard.studies("author",filter()).state());
            String body=mvc.perform(get("/api/dashboard/schedules").with(user("author"))).andExpect(status().isServiceUnavailable()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);assertFalse(body.contains("SELECT")||body.contains("dashboard_fault_schedule"));
        }finally{db.execute("ALTER TABLE dashboard_fault_schedule RENAME TO bda_project_schedule");}
    }
    @Test void administratorCountsPositionsAndUnscannedTemplatesRemainUnknown(){
        assertNull(dashboard.administration("admin",filter()).kpis().get(1).count());db.update("UPDATE bda_document_template SET contract_version='V071' WHERE template_id=?",template);inventory.scan("admin",template,null);
        String second=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),2,"synthetic-positions.docx",repeatedMarkers());db.update("UPDATE bda_document_template SET contract_version='V071' WHERE template_id=?",second);inventory.scan("admin",second,null);
        var data=dashboard.administration("admin",filter());assertEquals(2,data.kpis().get(1).count(),"two occurrences of the same token count as two positions");assertEquals(data.kpis().get(1).count(),data.templates().rows().stream().mapToLong(DashboardService.TemplateRow::pending).sum());assertFalse(data.templates().rows().get(0).unscanned());
        assertEquals(data.templates().rows().get(0).total(),data.templates().rows().get(0).confirmed()+data.templates().rows().get(0).pending());
    }
    private static byte[] repeatedMarkers(){
        try{var out=new java.io.ByteArrayOutputStream();try(var input=new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(DocumentAutomationTest.docx("023_05",false,"_TocDashboard")));var zip=new java.util.zip.ZipOutputStream(out)){java.util.zip.ZipEntry entry;while((entry=input.getNextEntry())!=null){byte[] bytes=input.readAllBytes();if(entry.getName().equals("word/document.xml"))bytes=new String(bytes,java.nio.charset.StandardCharsets.UTF_8).replace("Cover Study No. Protocol No. Analyte","$$과제번호$$ / $$과제번호$$").getBytes(java.nio.charset.StandardCharsets.UTF_8);zip.putNextEntry(new java.util.zip.ZipEntry(entry.getName()));zip.write(bytes);zip.closeEntry();}}return out.toByteArray();}catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
    @Test void homeRendersRoleWidgetsNoticeAndAccountWithoutDashboardMutations()throws Exception{
        String p=project("SYN-HOME");document(p,"01");long events=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Long.class),snapshots=db.queryForObject("SELECT COUNT(*) FROM bda_document_snapshot",Long.class);
        String home=mvc.perform(get("/").with(user("author"))).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(home.contains("나의 처리 대기 업무")&&home.contains("SYN-HOME")&&home.contains("계정 설정")&&home.contains("id=\"announcements\""));assertFalse(home.contains("target=\"_blank\"")||home.contains("action=\"/api/dashboard"));assertEquals(events,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Long.class));assertEquals(snapshots,db.queryForObject("SELECT COUNT(*) FROM bda_document_snapshot",Long.class));
        mvc.perform(get("/").with(user("admin"))).andExpect(status().isOk());mvc.perform(get("/").with(user("blocked"))).andExpect(status().isOk());
    }
    @Test void apiRejectsForgedFiltersAndNeverOffersApprovalWrites()throws Exception{
        mvc.perform(get("/api/dashboard/my-studies")).andExpect(status().is3xxRedirection());mvc.perform(get("/api/dashboard/admin/summary").with(user("author"))).andExpect(status().isForbidden());
        for(String bad:List.of("size","days","taskPage"))mvc.perform(get("/api/dashboard/my-studies").with(user("author")).param(bad,"1000000000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/dashboard/summary").with(user("author")).param("scope","SYSTEM_ADMIN")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/dashboard/summary").with(user("admin")).with(csrf())).andExpect(status().is4xxClientError());
        mvc.perform(get("/api/dashboard/summary").with(user("blocked"))).andExpect(status().isForbidden());
    }
}

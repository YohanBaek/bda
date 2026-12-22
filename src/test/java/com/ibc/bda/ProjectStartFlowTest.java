package com.ibc.bda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;

import com.ibc.bda.document.*;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** G2 UX-REG and UX-LIST: one registration creates Project, Study and the plan Draft, or nothing at all. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:g2_start;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=g2-start-test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ProjectStartFlowTest {

    static final String URL = "jdbc:h2:mem:g2_start;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    @Autowired DocumentService docs;
    @Autowired AnalysisCodeManagementService codes;
    @Autowired TemplateCatalog templates;
    @Autowired ProjectStartService starts;
    @Autowired ProjectRegistry registry;
    @Autowired ProjectDocumentService projectDocuments;
    @Autowired PlanDocumentHistory history;

    String template;
    String species;
    String matrix;
    String facility;
    @Autowired DocumentApprovalService approvals;

    @BeforeEach
    void fixture() throws Exception {
        var flyway = Flyway.configure().dataSource(URL, "sa", "g2-start-test").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        for (String id : List.of("admin", "author")) {
            db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)", id, id, id + "@example.test");
            db.update("INSERT INTO user_system_roles VALUES(?,?)", id, id.equals("admin") ? "SYSTEM_ADMIN" : "USER");
        }
        for (String action : List.of("VIEW", "WRITE")) db.update("INSERT INTO user_menu_action_permissions VALUES('author','studies',?)", action);
        species = code("SPECIES");
        matrix = code("MATRIX");
        facility = docs.saveOrganization("admin", Map.of("organizationType", "B", "codeNumber", "001", "nameKo", "합성기관", "nameEn", "Synthetic Facility", "active", "true"));
        template = templates.register("admin", "METHOD_VALIDATION_PROTOCOL", "BPF/ANA/D/023_05", LocalDate.of(2026, 4, 30), 1, "g2-start.docx", docx());
        db.update("UPDATE bda_document_template SET status='APPROVED',mapping_approval_state='APPROVED',lifecycle_state='ACTIVE',official_release_allowed=TRUE WHERE template_id=?",template);
    }

    @Test
    void registrationWithTemplateCreatesEverythingAndOpensTheDocument() throws Exception {
        var result = mvc.perform(registration("G2-START-001", "G2-START-001-P")).andExpect(status().is3xxRedirection()).andReturn();
        String location = result.getResponse().getRedirectedUrl();
        String document = db.queryForObject("SELECT document_id FROM bda_study_document WHERE protocol_no='G2-START-001-P'", String.class);
        assertEquals("/studies/documents/" + document + "?saved", location);
        String study = db.queryForObject("SELECT study_id FROM bda_study_document WHERE document_id=?", String.class, document);
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM bda_study WHERE study_id=? AND project17_id IS NOT NULL", Integer.class, study));
        assertEquals(template, db.queryForObject("SELECT template_id FROM bda_study_document WHERE document_id=?", String.class, document));
        String list = mvc.perform(get("/studies").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(list.contains("/studies/documents/" + document), "list row opens the plan directly");
        mvc.perform(get("/studies/documents/" + document).with(user("author"))).andExpect(status().isOk());
    }

    @Test
    void aRejectedDocumentRollsBackTheProjectToo() throws Exception {
        mvc.perform(registration("G2-START-002", "")).andExpect(status().isOk());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_project", Integer.class));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_study", Integer.class));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_study_document", Integer.class));
    }

    @Test
    void registrationPageOffersEligiblePlanTemplates() throws Exception {
        String page = mvc.perform(get("/studies").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(page.contains("문서 기본정보"));
        assertTrue(page.contains(template));
    }

    @Test void systemAdminCanUsePendingTemplateOnlyAsAnAuditedDraft() throws Exception {
        db.update("UPDATE bda_document_template SET status='DRAFT',mapping_approval_state='DRAFT',official_release_allowed=FALSE,lifecycle_state='ACTIVE' WHERE template_id=?",template);
        var option=starts.choices("admin").stream().filter(t->t.templateId().equals(template)).findFirst().orElseThrow();
        assertTrue(option.eligible()&&option.temporary());
        assertTrue(!starts.choices("author").stream().filter(t->t.templateId().equals(template)).findFirst().orElseThrow().eligible());
        String id=starts.start("admin",startForm("ADMIN-TEMP","ADMIN-TEMP-P","01"));
        assertEquals(TemplateDraftUsePolicy.MODE,docs.payload("admin",id).get("templateUseMode"));
        var state=db.queryForMap("SELECT status,mapping_approval_state,official_release_allowed FROM bda_document_template WHERE template_id=?",template);
        assertEquals("DRAFT",state.get("status"));assertEquals("DRAFT",state.get("mapping_approval_state"));assertEquals(false,state.get("official_release_allowed"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='TEMPLATE_ADMIN_DRAFT_USE'",Integer.class));
        var blocked=org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,()->approvals.submit("admin",id,0));
        assertTrue(blocked.getReason().contains("TEMPLATE_DRAFT_ONLY"));
        var forged=startForm("AUTHOR-TEMP","AUTHOR-TEMP-P","01");forged.put("templateUseMode",TemplateDraftUsePolicy.MODE);assertThrowsStatus(()->starts.start("author",forged));
        db.update("INSERT INTO user_system_roles VALUES('author','ADMIN')");assertThrowsStatus(()->starts.start("author",forged));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_project",Integer.class));
        String study=docs.document("admin",id).get("study_id").toString();
        assertThrowsStatus(()->projectDocuments.save("author",study,Map.of("templateId",template,"protocolNo","ADMIN-TEMP-P","versionNo","02","reason","forged temporary version")));
    }

    @Test void adminTemporaryUseStillRefusesQuarantinedInactiveAndExpiredFiles() {
        for(String update:List.of("inspection_status='QUARANTINED'","lifecycle_state='INACTIVE'","status='RETIRED'","valid_to=DATE '2020-01-01'")){
            db.update("UPDATE bda_document_template SET inspection_status='CLEARED',lifecycle_state='ACTIVE',status='DRAFT',valid_to=NULL WHERE template_id=?",template);
            db.update("UPDATE bda_document_template SET "+update+" WHERE template_id=?",template);
            assertThrowsStatus(()->starts.start("admin",startForm("UNSAFE-ADMIN","UNSAFE-ADMIN-P","01")));
        }
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_project",Integer.class));
    }

    @Test void registrationAndCommonInfoShowOneOrderedBasicsSection() throws Exception {
        String id=starts.start("author",startForm("ORDERED","ORDERED-P","01"));
        for(String path:List.of("/studies","/studies/documents/"+id)){
            String page=mvc.perform(get(path).with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            int from=page.indexOf("data-project-basics"),to=page.indexOf("</section>",from);assertTrue(from>=0&&to>from);String basics=page.substring(from,to);
            int previous=-1;for(String label:List.of("과제 유형","계획서 양식","data-study-no-label","과제명 (선택)","계획서 문서번호","문서 버전","분석 구분","신약 여부","단일제제 여부","병용약물 여부")){int at=basics.indexOf(label);assertTrue(at>previous,label+" order");previous=at;}
            assertTrue(!page.contains("<h2>과제 식별정보</h2>")&&!page.contains("<h2>문서 기본정보</h2>"));
        }
        var d=docs.document("author",id);docs.saveDocument("author",d.get("study_id").toString(),Map.of("documentId",id,"templateId",template,"protocolNo","ORDERED-P","versionNo","01","revision","0","purpose","보존할 과거 목적","validationScope","보존할 과거 범위","reason","기존 입력"));
        docs.saveDocument("author",d.get("study_id").toString(),Map.of("documentId",id,"templateId",template,"protocolNo","ORDERED-P","versionNo","01","revision","1","reason","다른 기본정보 저장"));
        assertEquals("보존할 과거 목적",docs.payload("author",id).get("purpose"));assertEquals("보존할 과거 범위",docs.payload("author",id).get("validationScope"));
    }

    @Test
    void missingOrUnapprovedTemplateCannotLeaveAnEmptyProject() throws Exception {
        mvc.perform(post("/api/bda/projects").with(user("author")).with(csrf()).accept("application/json")
                .param("projectType","MV")).andExpect(status().isUnprocessableEntity());
        db.update("UPDATE bda_document_template SET mapping_approval_state='DRAFT' WHERE template_id=?",template);
        mvc.perform(registration("G2-BLOCKED","G2-BLOCKED-P")).andExpect(status().isOk());
        db.update("UPDATE bda_document_template SET mapping_approval_state='APPROVED',valid_to='2000-01-01' WHERE template_id=?",template);
        mvc.perform(registration("G2-EXPIRED","G2-EXPIRED-P")).andExpect(status().isOk());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_project",Integer.class));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_document",Integer.class));
    }

    @Test
    void unifiedListFiltersScopeAndSeparatesLatestPlanFromReport() throws Exception {
        mvc.perform(registration("UX-VISIBLE","UX-VISIBLE-P")).andExpect(status().is3xxRedirection());
        String study=db.queryForObject("SELECT study_id FROM bda_study_document WHERE protocol_no='UX-VISIBLE-P'",String.class);
        String plan=db.queryForObject("SELECT document_id FROM bda_study_document WHERE study_id=?",String.class,study);
        String report=UUID.randomUUID().toString();
        db.update("INSERT INTO bda_study_document(document_id,study_id,document_type,template_id,template_sha256,protocol_no,version_no,payload_json,created_by) VALUES(?,?,'METHOD_VALIDATION_REPORT',?,'synthetic','UX-VISIBLE-R',9,'{}','author')",report,study,template);
        starts.start("admin",Map.of("projectType","MV","studyNo","UX-PRIVATE","title","private","speciesRevision",species,"matrixRevision",matrix,"analyteName","합성","facility",facility,"templateId",template,"protocolNo","UX-PRIVATE-P","versionNo","1"));
        String html=mvc.perform(get("/studies").param("q","UX-").param("type","MV").with(user("author")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("/studies/documents/"+plan));
        assertTrue(html.contains("/studies/documents/"+report));
        assertTrue(!html.contains("UX-PRIVATE"));
        assertTrue(!html.contains("workspace-resource-actions"));
        assertTrue(!html.contains("href=\"/studies/documents/"+plan+"/resources\""));
        String workspace=mvc.perform(get("/studies/documents/"+report).param("tab","resources").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(workspace.contains("data-resource-src=\"/studies/documents/"+plan+"/resources\""),"the resource tab retains the plan context even while a report is selected");
        assertTrue(!html.contains("href=\"/studies/documents/"+report+"/resources\""),"report data is not confused with plan inputs");
        mvc.perform(get("/studies/documents/"+plan+"/resources").with(user("author")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("분석재료·기기·농도 입력")))
            .andExpect(content().string(containsString("← 과제·문서 목록")));
        mvc.perform(get("/studies/workspaces").with(user("author"))).andExpect(status().is3xxRedirection());
        mvc.perform(get("/studies").param("q","%_").with(user("author"))).andExpect(status().isOk());
    }

    @Test void resourceShortcutRemainsAReadOnlyEntryWithoutWritePermission() throws Exception {
        mvc.perform(registration("UX-RESOURCE-VIEW","UX-RESOURCE-VIEW-P")).andExpect(status().is3xxRedirection());
        String document=db.queryForObject("SELECT document_id FROM bda_study_document WHERE protocol_no='UX-RESOURCE-VIEW-P'",String.class);
        db.update("DELETE FROM user_menu_action_permissions WHERE user_id='author' AND menu_id='studies' AND action_code='WRITE'");
        String html=mvc.perform(get("/studies").with(user("author"))).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(!html.contains("href=\"/studies/documents/"+document+"/resources\""));
        assertTrue(html.contains("공통정보"));assertTrue(!html.contains("입력 열기"));
        String inputs=mvc.perform(get("/studies/documents/"+document+"/resources").with(user("author")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(!inputs.contains("/resources/edit"));assertTrue(!inputs.contains("/resources/levels/edit"));
    }

    @Test
    void projectPanelReusesValidatedEditorAndPreservesScopeAndRevision() throws Exception {
        mvc.perform(registration("UX-PANEL","UX-PANEL-P")).andExpect(status().is3xxRedirection());
        String document=db.queryForObject("SELECT document_id FROM bda_study_document WHERE protocol_no='UX-PANEL-P'",String.class);
        String project=db.queryForObject("SELECT s.project17_id FROM bda_study s JOIN bda_study_document d ON d.study_id=s.study_id WHERE d.document_id=?",String.class,document);
        String html=mvc.perform(get("/studies/documents/"+document+"/project-panel").with(user("author")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("data-inline-form=\"true\""));
        @SuppressWarnings("unchecked") var values=(Map<String,String>)registry.editor("author",project,Map.of()).get("form");
        var request=post("/studies/documents/"+document+"/project-panel").with(user("author")).with(csrf()).accept("application/json");
        var changed=new java.util.HashMap<>(values);changed.put("title","UX 공통정보 수정");changed.put("reason","공통정보 패널 저장 검증");changed.forEach(request::param);
        mvc.perform(request).andExpect(status().isOk());
        assertEquals("UX 공통정보 수정",db.queryForObject("SELECT title FROM bda_project WHERE project_id=?",String.class,project));
        mvc.perform(request).andExpect(status().isConflict());
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('outsider','unused','outsider','outsider@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('outsider','USER')");
        for(String action:List.of("VIEW","WRITE"))db.update("INSERT INTO user_menu_action_permissions VALUES('outsider','studies',?)",action);
        mvc.perform(get("/studies/documents/"+document+"/project-panel").with(user("outsider"))).andExpect(status().is4xxClientError());
    }

    @Test void registrationPinsAnalysisConditionsWithoutASeparateApplyAction() throws Exception {
        String group=UUID.randomUUID().toString();
        db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,source_hash,test_only,field_key,scope_policy,selection_mode) VALUES(?,'DETECTION_METHOD','분석방법','synthetic',FALSE,'method.detection','PROJECT','SINGLE')",group);
        String selection=codes.saveItem("admin",Map.of("groupId",group,"itemKey","lcms","labelKo","합성 분석방법","labelEn","synthetic method","outputKo","합성 분석방법","outputEn","LC/MS/MS"));
        mvc.perform(get("/studies").with(user("author"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("name=\"analysisConditionsSubmitted\"")))
            .andExpect(content().string(containsString("합성 분석방법")));
        var request=registration("UX-CONDITION","UX-CONDITION-P").param("analysisConditionsSubmitted","true").param("analysisRevision","0").param(group+"State","VALUE").param(group+"Revision",selection);
        mvc.perform(request).andExpect(status().is3xxRedirection());
        String set=db.queryForObject("SELECT analysis_assignment_set_id FROM bda_study_document WHERE protocol_no='UX-CONDITION-P'",String.class);
        assertTrue(set!=null&&!set.isBlank());assertEquals(selection,db.queryForObject("SELECT item_revision_id FROM bda_analysis_code_assignment WHERE assignment_set_id=? AND field_key='method.detection'",String.class,set));
    }

    private Map<String,String> startForm(String no,String protocol,String version){return new HashMap<>(Map.of("projectType","MV","studyNo",no,"speciesRevision",species,"matrixRevision",matrix,"analyteName","합성물질","facility",facility,"templateId",template,"protocolNo",protocol,"versionNo",version));}

    @Test void numericVersionLabelsArePreservedInHistoryAndFrozenInputs() throws Exception {
        String first=starts.start("author",startForm("HISTORY","HISTORY-P","01"));
        var d=docs.document("author",first);String study=d.get("study_id").toString();
        assertEquals(1,((Number)d.get("version_no")).intValue());assertEquals("01",d.get("version_label"));
        String snapshot=docs.snapshot("author",first,0,"");String frozen=docs.snapshotJson("author",first,snapshot);
        assertTrue(frozen.contains("\"version_label\":\"01\""));
        var next=new HashMap<>(Map.of("templateId",template,"protocolNo","HISTORY-P","versionNo","02","reason","계획 변경"));
        String second=projectDocuments.save("author",study,next);
        assertEquals(first,docs.document("author",second).get("previous_document_id"));
        assertEquals("02",docs.document("author",second).get("version_label"));
        assertEquals(frozen,docs.snapshotJson("author",first,snapshot));
        var page=history.model("author",study,DocumentService.ORDER.get(0));assertEquals("03",page.get("nextVersion"));
        assertTrue(db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='DOCUMENT_DRAFT_SAVE' AND reason='계획 변경'",Integer.class)>0);
        String html=mvc.perform(get("/studies/documents/"+second).with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("data-project-tab=\"common\"")&&html.contains("data-project-tab=\"document\"")&&html.contains("data-project-tab=\"report\""));
        assertTrue(html.contains("버전 이력")&&html.contains("02"));assertTrue(!html.contains("문서번호와 별개의")&&!html.contains("Word 4.와"));
        for(String version:List.of("1","01","002","0","abc","1.1","10000")){next.put("versionNo",version);assertThrowsStatus(()->projectDocuments.save("author",study,next));}
        next.put("versionNo","03");next.put("protocolNo","ANOTHER-NUMBER");assertThrowsStatus(()->projectDocuments.save("author",study,next));
        assertThrowsStatus(()->starts.start("author",startForm("OTHER-PROJECT","HISTORY-P","99")));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_project",Integer.class),"a different version cannot claim another project's number");
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE study_id=?",Integer.class,study));
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE bda_study_document SET version_label='0001' WHERE document_id=?",first));
    }

    @Test void numberCorrectionIsAuditedAndDoesNotRewriteSnapshots() throws Exception {
        String first=starts.start("author",startForm("CORRECT","TYPO-P","01"));var d=docs.document("author",first);String study=d.get("study_id").toString();
        String snapshot=docs.snapshot("author",first,0,"");String frozen=docs.snapshotJson("author",first,snapshot);
        var correction=new HashMap<>(Map.of("revision","0","identityRevision","0","protocolNo","CORRECT-P","reason","문서번호 오타 정정"));
        history.correct("author",first,correction);
        assertEquals("CORRECT-P",docs.document("author",first).get("protocol_no"));assertEquals(frozen,docs.snapshotJson("author",first,snapshot));
        assertThrowsStatus(()->history.correct("author",first,correction));
        var changes=(List<?>)history.model("author",study,DocumentService.ORDER.get(0)).get("corrections");assertEquals(1,changes.size());
        String second=projectDocuments.save("author",study,new HashMap<>(Map.of("templateId",template,"protocolNo","CORRECT-P","versionNo","02","reason","내용 개정")));
        assertEquals(first,docs.document("author",second).get("previous_document_id"));
        db.update("UPDATE bda_study_document SET status='REVIEW' WHERE document_id=?",second);
        correction.put("revision","0");correction.put("identityRevision","1");correction.put("protocolNo","FORBIDDEN-P");assertThrowsStatus(()->history.correct("author",second,correction));
        String html=mvc.perform(get("/studies/documents/"+first).param("tab","history").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("문서번호 오타 정정")&&html.contains("TYPO-P")&&html.contains("CORRECT-P"));
    }

    @Test void versionComparisonUsesFrozenInputsAndStableDocumentIdsForReaders() throws Exception {
        String first = starts.start("author", startForm("COMPARE", "COMPARE-TYPO", "01"));
        String study = docs.document("author", first).get("study_id").toString();
        docs.saveDocument("author", study, Map.of("documentId", first, "templateId", template, "protocolNo", "COMPARE-TYPO",
                "versionNo", "01", "revision", "0", "purpose", "이전 분석 목적", "reason", "목적 등록"));
        long firstRevision = ((Number) docs.document("author", first).get("draft_revision")).longValue();
        docs.snapshot("author", first, firstRevision, "");
        history.correct("author", first, Map.of("revision", Long.toString(firstRevision), "identityRevision", "0",
                "protocolNo", "COMPARE-P", "reason", "비교 과제 문서번호 정정"));
        String project = docs.study("author", study).get("project17_id").toString();
        var projectUpdate = startForm("COMPARE", "COMPARE-P", "01");
        projectUpdate.put("revision", registry.project("author", project, false).get("row_revision").toString());
        projectUpdate.put("title", "비교용 과제명");
        projectUpdate.put("reason", "과제 공통정보 개정");
        registry.save("author", project, projectUpdate);
        String second = docs.saveDocument("author", study, Map.of("templateId", template, "protocolNo", "COMPARE-P",
                "versionNo", "02", "purpose", "<변경된 분석 목적>", "reason", "목적 항목 개정"));
        String type = DocumentService.ORDER.get(0);
        String route = "/studies/" + study + "/document-versions/compare";
        mvc.perform(get(route).param("type", type).with(user("author"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("입력 기준 기록이 없습니다.")));
        long secondRevision = ((Number) docs.document("author", second).get("draft_revision")).longValue();
        docs.snapshot("author", second, secondRevision, "");
        docs.saveDocument("author", study, Map.of("documentId", second, "templateId", template, "protocolNo", "COMPARE-P",
                "versionNo", "02", "revision", Long.toString(secondRevision), "purpose", "나중에 입력한 새 목적",
                "reason", "비교에 나오면 안 되는 사유"));
        String other = starts.start("author", startForm("OTHER-COMPARE", "OTHER-COMPARE-P", "01"));
        db.update("DELETE FROM user_menu_action_permissions WHERE user_id='author' AND menu_id='studies' AND action_code='WRITE'");
        int snapshots = db.queryForObject("SELECT COUNT(*) FROM bda_document_snapshot", Integer.class);
        String html = mvc.perform(get(route).param("type", type).param("before", first).param("after", second)
                        .with(user("author"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("이전 분석 목적") && html.contains("&lt;변경된 분석 목적&gt;") && html.contains("목적 항목 개정"));
        assertTrue(html.contains("COMPARE-TYPO") && html.contains("비교 과제 문서번호 정정")
                && html.contains("이 기록 이후 초안이 수정되었습니다.") && html.contains("KST")
                && html.contains("비교용 과제명") && html.contains("과제 공통정보 개정"));
        assertTrue(!html.contains("나중에 입력한 새 목적") && !html.contains("비교에 나오면 안 되는 사유"));
        assertEquals(snapshots, db.queryForObject("SELECT COUNT(*) FROM bda_document_snapshot", Integer.class));
        mvc.perform(get(route).param("type", type).param("before", first).param("after", other).with(user("author")))
                .andExpect(status().isNotFound());
        mvc.perform(get(route).param("type", DocumentService.ORDER.get(1)).param("before", first).param("after", second)
                        .with(user("author"))).andExpect(status().isNotFound());
        mvc.perform(get(route).param("type", type).param("before", second).param("after", second).with(user("author")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("서로 다른 두 버전을 선택하세요.")));
    }

    @Test void mvDisabledFieldsIgnoreForgedValuesAndSaStillRequiresThem() throws Exception {
        var form=startForm("MV-DISABLED","MV-DISABLED-P","01");form.put("sponsor",facility);form.put("manufacturer",facility);form.put("testProduct","forged");form.put("referenceProduct","forged");
        String id=starts.start("author",form);String project=db.queryForObject("SELECT s.project17_id FROM bda_study s JOIN bda_study_document d ON d.study_id=s.study_id WHERE d.document_id=?",String.class,id);
        var p=registry.project("author",project,false);assertEquals("",p.get("test_product_name"));assertEquals(null,p.get("sponsor_org_id"));assertEquals(null,p.get("reference_drug_manufacturer_org_id"));
        String html=mvc.perform(get("/studies/workspaces/"+project).with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("data-sa-only")&&html.contains("<legend>제품정보</legend>"));
        var values=new HashMap<>((Map<String,String>)registry.editor("author",project,Map.of()).get("form"));values.put("projectType","SA");values.put("studyNo","NEW-SA");values.put("reason","SA 필수 검증");assertThrowsStatus(()->registry.save("author","",values));
    }

    @Test void oldIntegerVersionsKeepTheSnapshotShapeAndCanBeReused(){
        String project=registry.save("author","",startForm("LEGACY-SNAPSHOT","OLD-P","1"));
        String study=db.queryForObject("SELECT study_id FROM bda_study WHERE project17_id=?",String.class,project),id=UUID.randomUUID().toString();
        String hash=db.queryForObject("SELECT sha256 FROM bda_document_template WHERE template_id=?",String.class,template);
        db.update("INSERT INTO bda_study_document(document_id,study_id,document_type,template_id,template_sha256,protocol_no,version_no,payload_json,created_by) VALUES(?,?,'METHOD_VALIDATION_PROTOCOL',?,?,'OLD-P',1,'{}','author')",id,study,template,hash);
        String snapshot=docs.snapshot("author",id,0,"");assertTrue(!docs.snapshotJson("author",id,snapshot).contains("version_label"));
        assertEquals(snapshot,docs.snapshot("author",id,0,""));assertEquals("1",DocumentVersions.label(docs.document("author",id)));
    }

    @Test void initialDocumentBasicsAndCodeBasedDivisionAreStoredTogether() throws Exception {
        String group=codes.saveGroup("admin",Map.of("groupKey","validation_type","fieldKey","method.validation_type","nameKo","분석 구분"));
        String full=codes.saveItem("admin",Map.of("groupId",group,"itemKey","full","labelKo","Full","labelEn","Full","outputKo","Full","outputEn","Full"));
        codes.saveItem("admin",Map.of("groupId",group,"itemKey","partial","labelKo","Partial","labelEn","Partial","outputKo","Partial","outputEn","Partial"));
        var form=startForm("BASIC-DIVISION","BASIC-DIVISION-P","01");form.put("purpose","등록 시 분석 목적");form.put("validationScope","등록 시 검증 범위");form.put("analysisDivisionRevision",full);
        String id=starts.start("author",form);var d=docs.document("author",id);String study=d.get("study_id").toString();
        assertEquals("등록 시 분석 목적",docs.payload("author",id).get("purpose"));assertEquals("등록 시 검증 범위",docs.payload("author",id).get("validationScope"));
        assertEquals(full,db.queryForObject("SELECT validation_type_code_revision_id FROM bda_study WHERE study_id=?",String.class,study));
        String html=mvc.perform(get("/studies").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("Full")&&html.contains("Partial")&&html.contains("과제 등록일"));assertTrue(!html.contains("작성 열기 →")&&!html.contains("workspace-resource-actions"));
        String page=mvc.perform(get("/studies/documents/"+id).param("tab","resources").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(page.contains("data-project-tab=\"resources\"")&&page.contains("data-project-resource-frame"));
        mvc.perform(get("/studies/documents/"+id+"/resources").header("Sec-Fetch-Dest","iframe").with(user("author"))).andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Frame-Options","SAMEORIGIN")).andExpect(content().string(containsString("data-embedded-document=\"true\"")));
        mvc.perform(get("/studies").with(user("author"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Frame-Options","DENY"));

        var bad=startForm("FORGED-DIVISION","FORGED-DIVISION-P","01");bad.put("analysisDivisionRevision",species);assertThrowsStatus(()->starts.start("author",bad));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_project",Integer.class));
    }

    private void assertThrowsStatus(Runnable action){org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,action::run);}

    private MockHttpServletRequestBuilder registration(String studyNo, String protocolNo) {
        return post("/studies/workspaces")
                .param("projectType", "MV")
                .param("studyNo", studyNo)
                .param("title", "G2 합성 과제")
                .param("speciesRevision", species)
                .param("matrixRevision", matrix)
                .param("analyteName", "합성 분석물질")
                .param("facility", facility)
                .param("templateId", template)
                .param("protocolNo", protocolNo)
                .param("versionNo", "1")
                .with(user("author"))
                .with(csrf());
    }

    private String code(String key) {
        String group = UUID.randomUUID().toString();
        db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,source_hash,test_only) VALUES(?,?,?,'synthetic',FALSE)", group, key, key);
        return codes.saveItem("admin", Map.of("groupId", group, "itemKey", "value", "labelKo", key, "labelEn", key, "outputKo", key, "outputEn", key));
    }

    private static byte[] docx() throws Exception {
        try (var doc = new XWPFDocument(); var out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText("BPF/ANA/D/023_05 Effective Date 2026/04/30 TEST_ONLY");
            doc.createParagraph().createRun().setText("과제번호 $$bda_project.study_no$$");
            doc.write(out);
            return out.toByteArray();
        }
    }
}

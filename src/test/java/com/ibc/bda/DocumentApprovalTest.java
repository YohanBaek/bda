package com.ibc.bda;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibc.bda.document.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

/**
 * G4-a on the real baseline Word with synthetic data: review request, rejection, approval, the frozen approval record
 * and the V51 guards. The synthetic document leaves some positions unfilled, so the completeness rule is checked once
 * with the production rule and then accepted by a switch in this test only (the production bean is always strict).
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:g4a_approval;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=g4a-approval-test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class DocumentApprovalTest {
    static final String URL = "jdbc:h2:mem:g4a_approval;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    static volatile boolean acceptIncomplete;
    static String template, study, otherStudy;

    @TestBean ApprovalReadiness readiness;
    static ApprovalReadiness readiness() { return rendered -> acceptIncomplete ? List.of() : ApprovalReadiness.strict(rendered); }

    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    @Autowired DocumentService docs;
    @Autowired ProjectRegistry projects;
    @Autowired AnalysisCodeManagementService codes;
    @Autowired TemplateMappingReviewService reviews;
    @Autowired TemplateV071Inventory inventory;
    @Autowired DocumentApprovalService approvals;

    @BeforeEach
    void fixture() throws Exception {
        String path = System.getenv("BDA_TEST_TEMPLATE");
        assumeTrue(path != null && !path.isBlank(), "BDA_TEST_TEMPLATE is not set");
        acceptIncomplete = false;
        if (template != null) return;
        byte[] original = Files.readAllBytes(Path.of(path));
        var flyway = Flyway.configure().dataSource(URL, "sa", "g4a-approval-test").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        users();
        String uploaded = upload(original);
        confirmAndCompile(uploaded, original);
        String species = code("SPECIES", "랫드", "rat"), matrix = code("MATRIX", "혈장", "plasma");
        study = project("G4A-SYN-001", "lead", species, matrix);
        otherStudy = project("G4A-SYN-002", null, species, matrix);
        template = uploaded;
    }

    @Test
    void reviewRejectApproveFreezesTheRecordAndGuardsIt() throws Exception {
        String document = document(study, "G4A-P001", "author");
        long revision = revision(document);
        assertEquals(403, code(() -> approvals.submit("viewer", document, revision)));
        var incomplete = assertThrows(ResponseStatusException.class, () -> approvals.submit("author", document, revision));
        assertEquals(422, incomplete.getStatusCode().value());
        assertTrue(incomplete.getReason().contains("DOCUMENT_INPUT_INCOMPLETE"), incomplete.getReason());
        assertEquals("DRAFT", state(document), "a refused request leaves the draft as it was");

        acceptIncomplete = true;
        approvals.submit("author", document, revision);
        assertEquals("REVIEW", state(document));
        assertEquals(409, code(() -> docs.snapshot("author", document, revision, "")), "a draft under review cannot change");
        assertTrue(reason(() -> approvals.approve("author", document)).contains("APPROVER_ROLE_REQUIRED"));
        assertTrue(reason(() -> approvals.approve("other", document)).contains("APPROVER_ROLE_REQUIRED"));
        assertEquals(400, code(() -> approvals.reject("lead", document, "  ")));

        approvals.reject("lead", document, "보완 필요");
        assertEquals("DRAFT", state(document));
        assertEquals(revision + 1, revision(document), "rejection starts a new draft revision");
        approvals.submit("author", document, revision + 1);
        String approval = approvals.approve("lead", document);
        assertEquals("APPROVED", state(document));

        var record = db.queryForMap("SELECT * FROM bda_document_approval WHERE approval_id=?", approval);
        String submitted = db.queryForObject("SELECT snapshot_id FROM bda_document_review_event WHERE document_id=? AND action='SUBMIT' AND draft_revision=?", String.class, document, revision + 1);
        assertEquals(submitted, record.get("snapshot_id"), "the snapshot taken at the review request is the approved one");
        assertEquals(template, record.get("template_id"));
        assertEquals(db.queryForObject("SELECT sha256 FROM bda_document_template WHERE template_id=?", String.class, template), record.get("template_sha256"));
        assertEquals(db.queryForObject("SELECT assignment_id FROM bda_project_user_assignment WHERE user_id='lead'", String.class), record.get("approver_assignment_id"));
        assertTrue(record.get("output_docx_sha256").toString().matches("[0-9a-f]{64}"));
        assertTrue(record.get("approved_at_utc").toString().matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z"));
        assertEquals(DocumentApprovalPolicy.policyJson(), record.get("policy_json"));
        assertEquals(Boolean.TRUE, approvals.status("lead", document).approval().get("hashVerified"));
        assertEquals(List.of("SUBMIT", "REJECT", "SUBMIT", "APPROVE"),
                db.queryForList("SELECT action FROM bda_document_review_event WHERE document_id=? ORDER BY created_at_utc,draft_revision,CASE action WHEN 'SUBMIT' THEN 0 WHEN 'REJECT' THEN 1 ELSE 2 END", String.class, document));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='DOCUMENT_APPROVE' AND target_id=?", Integer.class, document));

        db.update("UPDATE users SET user_name='바뀐 이름' WHERE user_id='lead'");
        db.update("UPDATE bda_project_user_assignment SET is_active=FALSE WHERE user_id='lead'");
        assertEquals(Boolean.TRUE, approvals.status("author", document).approval().get("hashVerified"), "name or assignment changes after approval do not touch the record");
        assertEquals(record, db.queryForMap("SELECT * FROM bda_document_approval WHERE approval_id=?", approval));
        db.update("UPDATE bda_project_user_assignment SET is_active=TRUE WHERE user_id='lead'");

        assertEquals(409, code(() -> approvals.approve("lead", document)));
        refused(() -> db.update("UPDATE bda_study_document SET payload_json='{}' WHERE document_id=?", document));
        refused(() -> db.update("UPDATE bda_study_document SET status='DRAFT' WHERE document_id=?", document));
        refused(() -> db.update("UPDATE bda_study_document SET deleted_at=CURRENT_TIMESTAMP WHERE document_id=?", document));
        refused(() -> db.update("DELETE FROM bda_study_document WHERE document_id=?", document));
        refused(() -> db.update("UPDATE bda_document_approval SET approved_by='author' WHERE approval_id=?", approval));
        refused(() -> db.update("DELETE FROM bda_document_approval WHERE approval_id=?", approval));
        refused(() -> db.update("UPDATE bda_document_review_event SET reason='x' WHERE document_id=?", document));
        refused(() -> db.update("DELETE FROM bda_document_review_event WHERE document_id=?", document));
        refused(() -> db.update("UPDATE bda_document_snapshot SET content_json='{}' WHERE snapshot_id=?", submitted));

        String html = mvc.perform(get("/studies/documents/" + document + "/write").with(user("lead"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("승인됨") && html.contains(record.get("approval_sha256").toString()) && html.contains("검증됨"));
    }

    @Test
    void selfApprovalLastSaverAndMissingDirectorAreRefused() throws Exception {
        acceptIncomplete = true;
        String own = document(study, "G4A-P002", "lead");
        approvals.submit("lead", own, revision(own));
        assertTrue(reason(() -> approvals.approve("lead", own)).contains("SELF_APPROVAL_FORBIDDEN"), "the director wrote it");

        String edited = document(study, "G4A-P003", "author");
        mvc.perform(post("/studies/documents/" + edited + "/write/fields").with(user("lead")).with(csrf())
                .param("fieldKey", "phase1.stabilizer").param("section", "").param("revision", String.valueOf(revision(edited)))
                .param("valueState", "VALUE").param("value", "합성 안정화제")).andExpect(status().isOk());
        approvals.submit("author", edited, revision(edited));
        assertTrue(reason(() -> approvals.approve("lead", edited)).contains("SELF_APPROVAL_FORBIDDEN"), "the director saved last");
        assertTrue(reason(() -> approvals.reject("lead", edited, "사유")).contains("SELF_APPROVAL_FORBIDDEN"));

        String orphan = document(otherStudy, "G4A-P004", "author");
        approvals.submit("author", orphan, revision(orphan));
        var missing = assertThrows(ResponseStatusException.class, () -> approvals.approve("lead", orphan));
        assertEquals(422, missing.getStatusCode().value());
        assertTrue(missing.getReason().contains("APPROVER_NOT_ASSIGNED") && missing.getReason().contains("먼저 지정"));

        String page = mvc.perform(get("/studies/documents/" + orphan + "/write").with(user("lead"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(page.contains("검토 중") && !page.contains(">승인</button>"), "no approve button without a director");
        mvc.perform(post("/studies/documents/" + orphan + "/review/approve").with(user("lead"))).andExpect(status().isForbidden());
    }

    @Test
    void statusCannotBeSetWithoutTheReviewFlow() {
        String document = document(study, "G4A-P005", "author");
        refused(() -> db.update("UPDATE bda_study_document SET status='APPROVED' WHERE document_id=?", document));
        String id = UUID.randomUUID().toString();
        refused(() -> db.update("INSERT INTO bda_study_document(document_id,study_id,document_type,template_id,template_sha256,protocol_no,version_no,status,payload_json,created_by)"
                + " SELECT ?,study_id,document_type,template_id,template_sha256,'G4A-P006',1,'APPROVED',payload_json,created_by FROM bda_study_document WHERE document_id=?", id, document));
    }

    private static void refused(Executable action) { assertThrows(DataAccessException.class, action); }

    private static int code(Executable action) { return assertThrows(ResponseStatusException.class, action).getStatusCode().value(); }

    private static String reason(Executable action) { return Objects.toString(assertThrows(ResponseStatusException.class, action).getReason(), ""); }

    private String state(String document) { return db.queryForObject("SELECT status FROM bda_study_document WHERE document_id=?", String.class, document); }

    private long revision(String document) { return db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document); }

    private String document(String studyId, String number, String author) {
        return docs.saveDocument(author, studyId, Map.of("templateId", template, "protocolNo", number, "versionNo", "1"));
    }

    private void users() {
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('admin','unused','합성관리자','admin@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");
        for (String id : List.of("author", "lead", "other", "viewer")) {
            db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)", id, "합성 " + id, id + "@example.test");
            db.update("INSERT INTO user_system_roles VALUES(?,'USER')", id);
            for (String action : id.equals("viewer") ? List.of("VIEW") : List.of("VIEW", "WRITE"))
                db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies',?)", id, action);
        }
    }

    private String upload(byte[] original) throws Exception {
        var file = new MockMultipartFile("file", "BDA_MVP_Template_v0.7.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", original);
        mvc.perform(multipart("/admin/document-templates/register").file(file).param("documentType", "METHOD_VALIDATION_PROTOCOL")
                .param("formNo", "BPF/ANA/D/023_05").param("effectiveDate", "2026-04-30").param("templateRevision", "1").with(user("admin")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        return db.queryForObject("SELECT template_id FROM bda_document_template", String.class);
    }

    private void confirmAndCompile(String id, byte[] original) {
        String catalog = db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1", String.class);
        var suggestions = reviews.suggestions("admin", id);
        int shared = 0;
        var sharedOrder = List.of("method.anticoagulant", "method.preparation_method");
        for (var source : inventory.inspect(original).occurrences()) {
            String occurrence = DocxInspector.hash((id + ":" + source.id()).getBytes(StandardCharsets.UTF_8));
            String field = suggestions.get(occurrence).get(0);
            if (source.raw().contains("output_en")) field = StableFieldIdentity.id(sharedOrder.get(shared++));
            reviews.confirm("admin", id, new HashMap<>(Map.of("occurrenceId", occurrence, "fieldId", field, "catalogRevisionId", catalog, "revision", "0", "reason", "G4-a 합성 확정")));
        }
        long revision = db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?", Long.class, id);
        reviews.compile("admin", id, revision, "G4-a 합성 작업본");
    }

    private String project(String number, String director, String species, String matrix) {
        var facility = new HashMap<String, String>(Map.of("organizationType", "B", "codeNumber", number.substring(number.length() - 3), "nameKo", "합성시험기관 " + number,
                "nameEn", "Synthetic Test Facility " + number, "address", "합성시 합성로 1", "addressEn", "1 Synthetic-ro", "phone", "000-0000-0000",
                "website", "https://www.example.test", "active", "true"));
        String facilityId = docs.saveOrganization("admin", facility);
        var form = new HashMap<String, String>(Map.of("projectType", "MV", "studyNo", number, "title", "G4-a 합성 과제", "speciesRevision", species,
                "matrixRevision", matrix, "analyteName", "합성 분석물질", "facility", facilityId, "ANALYST", "other"));
        if (director != null) form.put("ANALYSIS_DIRECTOR", director);
        String project = projects.save("author", "", form);
        String id = db.queryForObject("SELECT study_id FROM bda_study WHERE project17_id=?", String.class, project);
        // Project personnel do not get study access by themselves (existing access rule); the test grants it explicitly.
        for (String member : List.of("lead", "other")) db.update("INSERT INTO bda_study_members VALUES(?,?,'MEMBER')", id, member);
        return id;
    }

    private String code(String key, String ko, String en) {
        String group = UUID.randomUUID().toString();
        db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,source_hash,test_only) VALUES(?,?,?,'synthetic',FALSE)", group, key, key);
        return codes.saveItem("admin", Map.of("groupId", group, "itemKey", "value", "labelKo", ko, "labelEn", en, "outputKo", ko, "outputEn", en));
    }
}

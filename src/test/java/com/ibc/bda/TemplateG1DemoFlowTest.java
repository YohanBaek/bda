package com.ibc.bda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * G1 demo path with the real v0.7 baseline Word: web upload, automatic scan and the four admin tabs.
 * Runs only when BDA_TEST_TEMPLATE points at the baseline file; synthetic in-memory H2 only.
 */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:g1_demo_flow;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=fixture-only",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'",
        "spring.flyway.enabled=false"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class TemplateG1DemoFlowTest {
    private static final String URL = "jdbc:h2:mem:g1_demo_flow;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Autowired
    private JdbcTemplate db;

    @Autowired
    private MockMvc mvc;

    private byte[] original;

    @BeforeEach
    void fixture() throws Exception {
        String source = System.getenv("BDA_TEST_TEMPLATE");
        assumeTrue(source != null && !source.isBlank(), "Explicit source fixture path not provided");
        original = Files.readAllBytes(Path.of(source));
        var flyway = Flyway.configure().dataSource(URL, "sa", "fixture-only").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('admin','unused','Fixture','admin@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");
    }

    @Test
    void uploadedBaselineIsScannedAndAllFourTabsRender() throws Exception {
        String location = upload("BDA_MVP_Template_v0.7.docx");
        assertTrue(location.contains("tab=info"), location);
        String id = db.queryForObject("SELECT template_id FROM bda_document_template", String.class);
        Integer occurrences = db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?", Integer.class, id);
        assertEquals(95, occurrences);
        String info = page(id, "info");
        assertTrue(info.contains("표식 95위치 / 59종"), "info tab summary");
        for (String tab : List.of("mapping", "findings", "versions")) {
            page(id, tab);
        }
    }

    @Autowired
    private com.ibc.bda.document.TemplateMappingReviewService reviews;

    @Test
    void suggestionsAreVerifiedAndOneSuggestedLocationCanBeConfirmed() throws Exception {
        upload("BDA_MVP_Template_v0.7.docx");
        String id = db.queryForObject("SELECT template_id FROM bda_document_template", String.class);
        String catalog = db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1", String.class);
        var suggestions = reviews.suggestions("admin", id);
        assertEquals(95, suggestions.size());
        var report = new StringBuilder();
        int suggested = 0;
        String firstOccurrence = "";
        String firstField = "";
        for (var entry : suggestions.entrySet()) {
            String marker = db.queryForObject("SELECT raw_marker FROM bda_template_marker_occurrence WHERE occurrence_id=?", String.class, entry.getKey());
            if (!entry.getValue().isEmpty()) {
                suggested++;
                if (firstOccurrence.isEmpty()) {
                    firstOccurrence = entry.getKey();
                    firstField = entry.getValue().get(0);
                }
            }
            var keys = new java.util.ArrayList<String>();
            for (String field : entry.getValue()) {
                keys.add(db.queryForObject("SELECT field_key FROM bda_field_definition WHERE field_definition_id=?", String.class, field));
            }
            report.append(entry.getValue().isEmpty() ? "NO  " : "OK  ").append(marker).append(" -> ").append(keys).append('\n');
        }
        report.insert(0, "suggested=" + suggested + "/" + suggestions.size() + "\n");
        Files.writeString(Path.of("build", "g1-suggestions.txt"), report.toString());
        assertTrue(suggested > 0, "at least one verified suggestion");
        var form = new java.util.HashMap<String, String>();
        form.put("occurrenceId", firstOccurrence);
        form.put("fieldId", firstField);
        form.put("catalogRevisionId", catalog);
        form.put("revision", "0");
        form.put("reason", "합성 추천 확인");
        reviews.confirm("admin", id, form);
        String status = db.queryForObject("SELECT status FROM bda_template_marker_occurrence WHERE occurrence_id=?", String.class, firstOccurrence);
        assertEquals("CONFIRMED", status);
        var result = mvc.perform(get("/admin/document-templates")
                        .param("templateId", id)
                        .param("tab", "mapping")
                        .param("occurrenceId", firstOccurrence)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8).contains("★ 추천"), "mapping tab marks suggestions");
        String repeatCell = db.queryForObject("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=? AND syntax_kind='REPEAT_CELL' ORDER BY occurrence_id LIMIT 1", String.class, id);
        String scalar = db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='project.study_no'", String.class);
        var wrong = new java.util.HashMap<String, String>();
        wrong.put("occurrenceId", repeatCell);
        wrong.put("fieldId", scalar);
        wrong.put("catalogRevisionId", catalog);
        wrong.put("revision", "0");
        wrong.put("reason", "반복표 셀에 단일 값 연결 시도");
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> reviews.confirm("admin", id, wrong));
    }

    @Test
    void everyLocationConfirmsWithItsSuggestionAndTheSdtWorkingCopyCompiles() throws Exception {
        upload("BDA_MVP_Template_v0.7.docx");
        String id = db.queryForObject("SELECT template_id FROM bda_document_template", String.class);
        String catalog = db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1", String.class);
        var suggestions = reviews.suggestions("admin", id);
        for (var entry : suggestions.entrySet()) {
            assertFalse(entry.getValue().isEmpty(), "every location has a verified suggestion: " + entry.getKey());
            var form = new java.util.HashMap<String, String>();
            form.put("occurrenceId", entry.getKey());
            form.put("fieldId", entry.getValue().get(0));
            form.put("catalogRevisionId", catalog);
            form.put("revision", "0");
            form.put("reason", "합성 전체 확정");
            reviews.confirm("admin", id, form);
        }
        Integer open = db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status<>'CONFIRMED'", Integer.class, id);
        assertEquals(0, open);
        long revision = db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?", Long.class, id);
        var compiled = reviews.compile("admin", id, revision, "합성 SDT 작업본 확인");
        assertEquals("TEST_ONLY", compiled.get("outputMode"));
        Integer compiles = db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=?", Integer.class, id);
        assertEquals(1, compiles);
    }

    private String upload(String filename) throws Exception {
        var file = new MockMultipartFile("file", filename,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", original);
        var result = mvc.perform(multipart("/admin/document-templates/register")
                        .file(file)
                        .param("documentType", "METHOD_VALIDATION_PROTOCOL")
                        .param("formNo", "BPF/ANA/D/023_05")
                        .param("effectiveDate", "2026-04-30")
                        .param("templateRevision", "1")
                        .with(user("admin"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return result.getResponse().getRedirectedUrl();
    }

    private String page(String id, String tab) throws Exception {
        var result = mvc.perform(get("/admin/document-templates")
                        .param("templateId", id)
                        .param("tab", tab)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andReturn();
        return result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }
}

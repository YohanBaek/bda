package com.ibc.bda;

import com.ibc.bda.document.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@SpringBootTest(properties = {
    "spring.config.import=", "spring.datasource.url=jdbc:h2:mem:template_v071_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa", "spring.datasource.password=fixture-only", "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'", "spring.flyway.enabled=false"
})
@ActiveProfiles("test") @AutoConfigureMockMvc
class TemplateV071ServiceTest {
    static final String URL = "jdbc:h2:mem:template_v071_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    @Autowired JdbcTemplate db;
    @Autowired TemplateCatalog templates;
    @Autowired TemplateV071Service service;
    @Autowired WordPageMappingService legacyPages;
    @Autowired WordProgramService legacyProgram;
    @Autowired DocumentService documents;
    @Autowired MockMvc mvc;
    String id; byte[] original;

    @BeforeEach void fixture() throws Exception {
        try (var connection = db.getDataSource().getConnection()) { assertTrue(connection.getMetaData().getURL().startsWith("jdbc:h2:mem:template_v071_test")); }
        var flyway = Flyway.configure().dataSource(URL, "sa", "fixture-only").cleanDisabled(false).load(); flyway.clean(); flyway.migrate();
        for (String user : List.of("admin", "viewer", "other")) db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)", user, "Fixture", user + "@example.test");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN'),('viewer','ADMIN'),('other','USER')");
        db.update("INSERT INTO user_menu_action_permissions VALUES('viewer','document-templates','VIEW')");
        var parts = AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05", false, "_TocV071"));
        String body = DocumentAutomationTest.paragraph("BPF/ANA/D/023_05 2026/04/30") + DocumentAutomationTest.heading("개요", 0, 1)
                + DocumentAutomationTest.paragraph("$$분석책임자$$ [입력 필요]") + DocumentAutomationTest.heading("기기", 0, 1)
                + DocumentAutomationTest.paragraph("LC") + DocumentAutomationTest.heading("후속", 0, 1);
        parts.put("word/document.xml", ("<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body>" + body + "<w:sectPr/></w:body></w:document>").getBytes(StandardCharsets.UTF_8));
        for (String part : new ArrayList<>(parts.keySet())) if (part.matches("word/(header|footer)[0-9]+\\.xml")) {
            String tag = part.contains("header") ? "hdr" : "ftr";
            parts.put(part, ("<w:" + tag + " xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'>" + DocumentAutomationTest.paragraph("Fixture metadata") + "</w:" + tag + ">").getBytes(StandardCharsets.UTF_8));
        }
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) { for (var p : parts.entrySet()) { zip.putNextEntry(new ZipEntry(p.getKey())); zip.write(p.getValue()); zip.closeEntry(); } }
        original = out.toByteArray();
        id = templates.register("admin", "METHOD_VALIDATION_PROTOCOL", "BPF/ANA/D/023_05", LocalDate.of(2026, 4, 30), 1, "fixture.docx", original);
        db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE' WHERE template_id=?", id);
    }

    @Test void scanPersistsReviewQueueOnceAndKeepsOriginalAndApprovalUntouched() {
        var report = service.scan("admin", id, 0L);
        int count = db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?", Integer.class, id);
        assertEquals(1, count);
        assertEquals("REVIEW_REQUIRED", db.queryForObject("SELECT status FROM bda_template_marker_occurrence WHERE template_id=?", String.class, id));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE template_id=?", Integer.class, id),"ordinary bracket text does not create confirmation work");
        assertTrue(db.queryForObject("SELECT COUNT(*) FROM bda_template_section WHERE template_id=?", Integer.class, id) > 0);
        int events = db.queryForObject("SELECT COUNT(*) FROM ba_audit_events", Integer.class);
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        Map<String, Object> prior = mapper.readValue(db.queryForObject("SELECT scan_summary_json FROM bda_document_template WHERE template_id=?", String.class, id), Map.class);
        var entries = new ArrayList<>(prior.entrySet()); Collections.reverse(entries);
        var reordered = new LinkedHashMap<String, Object>(); entries.forEach(entry -> reordered.put(entry.getKey(), entry.getValue()));
        db.update("UPDATE bda_document_template SET scan_summary_json=? WHERE template_id=?", mapper.writeValueAsString(reordered), id);
        service.scan("admin", id, 1L);
        assertEquals(events, db.queryForObject("SELECT COUNT(*) FROM ba_audit_events", Integer.class));
        assertEquals(1L, db.queryForObject("SELECT scan_revision FROM bda_document_template WHERE template_id=?", Long.class, id));
        assertEquals("DRAFT", db.queryForObject("SELECT mapping_approval_state FROM bda_document_template WHERE template_id=?", String.class, id));
        assertFalse(db.queryForObject("SELECT official_release_allowed FROM bda_document_template WHERE template_id=?", Boolean.class, id));
        assertArrayEquals(original, templates.original(id));
        assertEquals(Boolean.FALSE, report.get("officialReleaseAllowed"));
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> service.scan("admin", id, 0L)).getStatusCode().value());
    }

    @Test void auditFailureRollsBackOccurrencesOutlineFindingsAndRevision() {
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_v071 CHECK(action<>'TEMPLATE_V071_SCAN')");
        try {
            Exception failure = assertThrows(Exception.class, () -> service.scan("admin", id, 0L));
            StringBuilder causes = new StringBuilder();
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) causes.append(cause.getMessage());
            assertTrue(causes.toString().toLowerCase(Locale.ROOT).contains("reject_v071"), "must reach the injected audit rejection");
            assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?", Integer.class, id));
            assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE template_id=?", Integer.class, id));
            assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_template_section WHERE template_id=?", Integer.class, id));
            assertEquals(0L, db.queryForObject("SELECT scan_revision FROM bda_document_template WHERE template_id=?", Long.class, id));
        } finally { db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_v071"); }
    }

    @Test void permissionsCsrfFilterAndLegacyMutationBarrierAreEnforced() throws Exception {
        service.scan("admin", id, 0L);
        mvc.perform(get("/admin/document-templates/" + id + "/structure").with(user("viewer"))).andExpect(status().is3xxRedirection()).andExpect(header().string("Location",containsString("tab=mapping")));
        mvc.perform(get("/admin/document-templates/" + id + "/structure").with(user("viewer")).param("tab", "findings")).andExpect(status().is3xxRedirection()).andExpect(header().string("Location",containsString("tab=findings")));
        mvc.perform(post("/admin/document-templates/" + id + "/structure/scan").with(user("admin")).param("revision", "1")).andExpect(status().isForbidden());
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> service.scan("viewer", id, 1L)).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> service.page("other", id, "", "", 0, "occurrences")).getStatusCode().value());
        assertEquals(0, service.page("viewer", id, "절대로없는항목", "", 0, "occurrences").get("total"));
        assertThrows(ResponseStatusException.class, () -> legacyPages.inventory("admin", id));
        assertThrows(ResponseStatusException.class, () -> legacyProgram.saveRule("admin", id, Map.of()));
        assertThrows(ResponseStatusException.class, () -> documents.saveBinding("admin", id, Map.of()));
    }
}

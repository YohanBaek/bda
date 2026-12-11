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

import com.ibc.bda.document.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Consultation item 3: a new template version reports markers that exist only in the document. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:template_version;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=template-version-test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class TemplateVersionCompareTest {

    static final String URL = "jdbc:h2:mem:template_version;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    /** The underlined run of the 운영책임자 marker; the plain signature label before it is not underlined. */
    static final String OPERATIONS_RUN = "<w:u w:val=\"single\"/></w:rPr><w:t>운영책임자</w:t>";

    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    @Autowired TemplateMappingReviewService reviews;
    @Autowired TemplateV071Inventory inventory;
    @Autowired TemplateVersionComparison comparisons;

    @Test
    void newVersionReportsDocumentOnlyAndDroppedMarkers() throws Exception {
        String path = System.getenv("BDA_TEST_TEMPLATE");
        assumeTrue(path != null && !path.isBlank(), "BDA_TEST_TEMPLATE is not set");
        byte[] original = Files.readAllBytes(Path.of(path));
        var flyway = Flyway.configure().dataSource(URL, "sa", "template-version-test").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('admin','unused','합성관리자','admin@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");

        String first = upload(original, 1);
        String operations = token(original, "운영책임자");
        String director = token(original, "분석책임자");
        confirm(first, original, Set.of(operations, director));

        byte[] next = renamed(original);
        String renamed = token(next, "운영책임자X");
        String second = upload(next, 2);
        assertFalse(first.equals(second));
        assertEquals("V071", db.queryForObject("SELECT contract_version FROM bda_document_template WHERE template_id=?", String.class, second));
        int scanned = db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?", Integer.class, second);
        assertEquals(inventory.inspect(next).occurrences().size(), scanned, "the new version is inventoried although it is not the baseline file");

        var result = comparisons.compare("admin", second);
        assertTrue(result.available());
        assertEquals(first, result.previousTemplateId());
        var documentOnly = result.documentOnly().stream().map(TemplateVersionComparison.Marker::token).toList();
        assertTrue(documentOnly.contains(renamed), "the renamed marker has no confirmed mapping");
        assertFalse(documentOnly.contains(director), "a marker confirmed in the previous version is not document-only");
        assertEquals(List.of(operations), result.mappingOnly().stream().map(TemplateVersionComparison.Marker::token).toList(), "the dropped marker is reported with its field");
        assertFalse(result.mappingOnly().get(0).fieldKey().isBlank());
        assertTrue(result.carried().stream().anyMatch(m -> m.token().equals(director) && !m.fieldKey().isBlank()));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'", Integer.class, second),
                "nothing is confirmed automatically in the new version");
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='TEMPLATE_VERSION_COMPARE'", Integer.class));
        assertFalse(comparisons.compare("admin", first).available(), "the first version has nothing to compare");

        String page = mvc.perform(get("/admin/document-templates").param("templateId", second).param("tab", "versions").with(user("admin")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(page.contains("문서에만 있는 매핑 항목"));
        assertTrue(page.contains(renamed));
        assertTrue(page.contains("이전 버전에만 있던 확정 매핑"));
        Files.createDirectories(Path.of("build/g1"));
        Files.writeString(Path.of("build/g1/version_compare_TEST_ONLY.html"), page);
    }

    private String upload(byte[] content, int revision) throws Exception {
        var file = new MockMultipartFile("file", "BDA_MVP_Template_v0.7.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", content);
        mvc.perform(multipart("/admin/document-templates/register")
                        .file(file)
                        .param("documentType", "METHOD_VALIDATION_PROTOCOL")
                        .param("formNo", "BPF/ANA/D/023_05")
                        .param("effectiveDate", "2026-04-30")
                        .param("templateRevision", Integer.toString(revision))
                        .with(user("admin"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        return db.queryForObject("SELECT template_id FROM bda_document_template WHERE template_revision=?", String.class, revision);
    }

    private void confirm(String template, byte[] original, Set<String> tokens) {
        String catalog = db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1", String.class);
        var suggestions = reviews.suggestions("admin", template);
        for (var source : inventory.inspect(original).occurrences()) {
            if (!tokens.contains(source.mapping())) continue;
            String occurrence = DocxInspector.hash((template + ":" + source.id()).getBytes(StandardCharsets.UTF_8));
            var form = new HashMap<String, String>();
            form.put("occurrenceId", occurrence);
            form.put("fieldId", suggestions.get(occurrence).get(0));
            form.put("catalogRevisionId", catalog);
            form.put("revision", "0");
            form.put("reason", "버전 비교 합성 확정");
            reviews.confirm("admin", template, form);
        }
    }

    private String token(byte[] docx, String name) {
        return inventory.inspect(docx).occurrences().stream()
                .filter(o -> o.raw().equals("$$" + name + "$$"))
                .map(TemplateV071Inventory.Occurrence::mapping)
                .findFirst()
                .orElseThrow();
    }

    /** Same Word with the 운영책임자 marker renamed: one dropped mapping, one marker that exists only in the document. */
    private static byte[] renamed(byte[] original) throws Exception {
        var out = new ByteArrayOutputStream();
        try (var in = new ZipInputStream(new ByteArrayInputStream(original)); var zip = new ZipOutputStream(out)) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                byte[] body = in.readAllBytes();
                if (entry.getName().equals("word/document.xml")) {
                    String xml = new String(body, StandardCharsets.UTF_8);
                    assertEquals(2, xml.split(java.util.regex.Pattern.quote(OPERATIONS_RUN), -1).length, "the marker run is unique");
                    body = xml.replace(OPERATIONS_RUN, "<w:u w:val=\"single\"/></w:rPr><w:t>운영책임자X</w:t>").getBytes(StandardCharsets.UTF_8);
                }
                zip.putNextEntry(new ZipEntry(entry.getName()));
                zip.write(body);
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
}

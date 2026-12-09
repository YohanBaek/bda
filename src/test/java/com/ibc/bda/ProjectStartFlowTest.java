package com.ibc.bda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

    String template;
    String species;
    String matrix;
    String facility;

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
        String list = mvc.perform(get("/studies/workspaces").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(list.contains("/studies/documents/" + document), "list row opens the plan directly");
        for (String page : List.of("/studies/documents/" + document, "/studies/documents/" + document + "/outline")) {
            var opened = mvc.perform(get(page).with(user("author"))).andReturn().getResponse();
            System.out.println("G2PAGE " + page.replace(document, "{doc}") + " -> " + opened.getStatus() + " " + opened.getRedirectedUrl());
        }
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
        String page = mvc.perform(get("/studies/workspaces/new").with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(page.contains("8. 계획서 양식·문서번호"));
        assertTrue(page.contains(template));
    }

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

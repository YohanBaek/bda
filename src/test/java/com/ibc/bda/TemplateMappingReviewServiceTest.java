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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.config.import=","spring.datasource.url=jdbc:h2:mem:mapping_review_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=fixture-only","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.flyway.enabled=false"})
@ActiveProfiles("test")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class TemplateMappingReviewServiceTest {
    static final String URL="jdbc:h2:mem:mapping_review_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    @Autowired JdbcTemplate db; @Autowired TemplateCatalog templates; @Autowired TemplateV071Service scanner;
    @Autowired TemplateMappingReviewService service;
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    String id,occurrence,catalog,field; byte[] original;
    @BeforeEach void fixture()throws Exception{
        try(var c=db.getDataSource().getConnection()){assertTrue(c.getMetaData().getURL().startsWith("jdbc:h2:mem:mapping_review_test"));}
        var flyway=Flyway.configure().dataSource(URL,"sa","fixture-only").cleanDisabled(false).load();flyway.clean();flyway.migrate();
        for(String user:List.of("admin","viewer","mappingreader","other"))db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",user,"Fixture",user+"@example.test");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN'),('viewer','ADMIN'),('mappingreader','ADMIN'),('other','USER')");
        db.update("INSERT INTO user_menu_action_permissions VALUES('viewer','document-templates','VIEW'),('mappingreader','document-mappings','VIEW')");
        var parts=AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05",false,"_TocG12"));
        String body=DocumentAutomationTest.paragraph("BPF/ANA/D/023_05 2026/04/30")+DocumentAutomationTest.heading("개요",0,1)+DocumentAutomationTest.paragraph("$$bda_project.study_no$$ [입력 필요]")+DocumentAutomationTest.heading("기기",0,1)+DocumentAutomationTest.paragraph("LC")+DocumentAutomationTest.heading("후속",0,1);
        parts.put("word/document.xml",("<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body>"+body+"<w:sectPr/></w:body></w:document>").getBytes(StandardCharsets.UTF_8));
        for(String part:new ArrayList<>(parts.keySet()))if(part.matches("word/(header|footer)[0-9]+\\.xml")){String tag=part.contains("header")?"hdr":"ftr";parts.put(part,("<w:"+tag+" xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'>"+DocumentAutomationTest.paragraph("Fixture")+"</w:"+tag+">").getBytes(StandardCharsets.UTF_8));}
        var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){for(var p:parts.entrySet()){zip.putNextEntry(new ZipEntry(p.getKey()));zip.write(p.getValue());zip.closeEntry();}}original=out.toByteArray();
        id=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"fixture.docx",original);
        db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE' WHERE template_id=?",id);scanner.scan("admin",id,0L);
        occurrence=db.queryForObject("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=?",String.class,id);
        catalog=db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class);
        field=db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='project.study_no'",String.class);
    }
    Map<String,String> form(){return new HashMap<>(Map.of("occurrenceId",occurrence,"fieldId",field,"catalogRevisionId",catalog,"revision","0","reason","원천과 업무 의미 수동 검토"));}
    long revision(){return db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,id);}

    @Test void canonicalTabsRenderAndMappingOnlyReadDoesNotGrantDownloadsOrWrites() throws Exception {
        var reader=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("mappingreader");
        for(String role:List.of("admin","viewer","mappingreader")) for(String tab:List.of("info","mapping","findings","versions"))
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-templates").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(role)).param("templateId",id).param("tab",tab).param("occurrenceId",occurrence))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("review-tabs")));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-templates/"+id+"/original").with(reader))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/document-templates/"+id+"/review/confirm")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin")))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
    }
    @Test void confirmedBindingCompilesImmutableSelfContainedManifestAndReusesSameDefinition(){
        service.confirm("admin",id,form());var compiled=service.compile("admin",id,revision(),"시험용 SDT 생성");
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=?",Integer.class,id));
        assertEquals(compiled.get("compile_id"),service.compile("admin",id,revision(),"중복 요청").get("compile_id"));
        var downloaded=service.download("viewer",id,compiled.get("compile_id").toString(),true);
        var manifest=JsonMapper.builder().build().readValue(new String((byte[])downloaded.get("content"),StandardCharsets.UTF_8),Map.class);
        assertEquals("TEST_ONLY",manifest.get("outputMode"));assertEquals(Boolean.FALSE,manifest.get("officialReleaseAllowed"));
        var row=(Map<?,?>)((List<?>)manifest.get("bindings")).get(0);assertEquals(occurrence,row.get("persistedOccurrenceId"));assertEquals(field,row.get("fieldId"));assertEquals("bda_project.study_no",row.get("physicalStorageColumn"));assertEquals("CONFIRMED",row.get("state"));assertNotNull(row.get("catalogEntryHash"));
        assertArrayEquals(original,templates.original(id));assertEquals("DRAFT",db.queryForObject("SELECT mapping_approval_state FROM bda_document_template WHERE template_id=?",String.class,id));assertFalse(db.queryForObject("SELECT official_release_allowed FROM bda_document_template WHERE template_id=?",Boolean.class,id));
        assertThrows(Exception.class,()->db.update("UPDATE bda_word_program_compile SET manifest_hash='tampered' WHERE template_id=?",id));
    }
    @Test void permissionsScopeRevisionAndMissingMappingsAreEnforced(){
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.confirm("viewer",id,form())).getStatusCode().value());
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.model("other",id,"info","","",0,"")).getStatusCode().value());
        assertEquals(Boolean.FALSE,service.model("mappingreader",id,"mapping","","",0,occurrence).get("canWrite"));
        assertEquals(Boolean.FALSE,service.model("mappingreader",id,"mapping","","",0,occurrence).get("canDownload"));
        assertEquals(422,assertThrows(ResponseStatusException.class,()->service.compile("admin",id,revision(),"아직 미확정")).getStatusCode().value());
        var wrong=form();wrong.put("occurrenceId","not-this-template");assertEquals(404,assertThrows(ResponseStatusException.class,()->service.confirm("admin",id,wrong)).getStatusCode().value());
        service.confirm("admin",id,form());assertEquals(409,assertThrows(ResponseStatusException.class,()->service.confirm("admin",id,form())).getStatusCode().value());
    }
    @Test void auditFailureRollsBackMappingAndCompileArtifacts(){
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_g12_confirm CHECK(action<>'TEMPLATE_MAPPING_CONFIRM')");
        try{assertThrows(Exception.class,()->service.confirm("admin",id,form()));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_binding_group WHERE template_id=?",Integer.class,id));assertEquals("REVIEW_REQUIRED",db.queryForObject("SELECT status FROM bda_template_marker_occurrence WHERE occurrence_id=?",String.class,occurrence));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_g12_confirm");}
        service.confirm("admin",id,form());int objects=db.queryForObject("SELECT COUNT(*) FROM bda_storage_object",Integer.class);
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_g12_compile CHECK(action<>'TEMPLATE_SDT_COMPILE')");
        try{assertThrows(Exception.class,()->service.compile("admin",id,revision(),"실패시 전체 rollback"));assertEquals(objects,db.queryForObject("SELECT COUNT(*) FROM bda_storage_object",Integer.class));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=?",Integer.class,id));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_g12_compile");}
    }
    @Test void findingsRequireEvidenceReasonRevisionAndNeverBusinessApprove(){
        String finding=db.queryForObject("SELECT issue_id FROM bda_template_mapping_issue WHERE template_id=? ORDER BY issue_id LIMIT 1",String.class,id);
        var f=new HashMap<>(Map.of("findingId",finding,"revision","0","classification","AUTHOR_NOTE","reason","문구 검토","evidence","원본 위치에서 작성 지시임을 확인"));
        var missing=new HashMap<>(f);missing.remove("evidence");assertThrows(ResponseStatusException.class,()->service.classify("admin",id,missing));
        var illegal=new HashMap<>(f);illegal.put("classification","STATIC_APPROVED");assertThrows(ResponseStatusException.class,()->service.classify("admin",id,illegal));
        service.classify("admin",id,f);assertEquals("REVIEW_REQUIRED",db.queryForObject("SELECT state FROM bda_template_mapping_issue WHERE issue_id=?",String.class,finding));assertEquals(409,assertThrows(ResponseStatusException.class,()->service.classify("admin",id,f)).getStatusCode().value());
    }
    @Test void wrongSourceAndStaleCatalogNeverConfirm(){
        var f=form();f.put("fieldId",db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='project.analyte_name'",String.class));
        assertTrue(assertThrows(ResponseStatusException.class,()->service.confirm("admin",id,f)).getReason().contains("SOURCE_COLUMN_MISMATCH"));
        db.update("UPDATE bda_field_definition SET read_adapter_id=NULL WHERE field_definition_id=?",field);
        assertTrue(assertThrows(ResponseStatusException.class,()->service.confirm("admin",id,form())).getReason().contains("FIELD_CATALOG_STALE"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_binding_group WHERE template_id=?",Integer.class,id));
    }
}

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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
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
        original = templateBytes("$$bda_project.study_no$$ [입력 필요]");
        id = scannedTemplate(1, original);
        occurrence=db.queryForObject("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=?",String.class,id);
        catalog=db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class);
        field=db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='project.study_no'",String.class);
    }

    private byte[] templateBytes(String... markers) throws IOException {
        var parts=AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05",false,"_TocG12"));
        String paragraphs = Arrays.stream(markers).map(DocumentAutomationTest::paragraph).collect(java.util.stream.Collectors.joining());
        String body=DocumentAutomationTest.paragraph("BPF/ANA/D/023_05 2026/04/30")+DocumentAutomationTest.heading("개요",0,1)+paragraphs+DocumentAutomationTest.heading("기기",0,1)+DocumentAutomationTest.paragraph("LC")+DocumentAutomationTest.heading("후속",0,1);
        parts.put("word/document.xml",("<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body>"+body+"<w:sectPr/></w:body></w:document>").getBytes(StandardCharsets.UTF_8));
        for(String part:new ArrayList<>(parts.keySet()))if(part.matches("word/(header|footer)[0-9]+\\.xml")){String tag=part.contains("header")?"hdr":"ftr";parts.put(part,("<w:"+tag+" xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'>"+DocumentAutomationTest.paragraph("Fixture")+"</w:"+tag+">").getBytes(StandardCharsets.UTF_8));}
        var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){for(var p:parts.entrySet()){zip.putNextEntry(new ZipEntry(p.getKey()));zip.write(p.getValue());zip.closeEntry();}}
        return out.toByteArray();
    }

    private String scannedTemplate(int version, byte[] source) {
        String template=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),version,"fixture.docx",source);
        db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE' WHERE template_id=?",template);
        scanner.scan("admin",template,0L);
        return template;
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
        service.confirm("admin",id,form());
        var stages = new ArrayList<TemplateMappingProgress.Tick>();
        var compiled = service.compile("admin", id, revision(), "시험용 SDT 생성", stages::add);
        assertEquals(List.of("CHECKING_MAPPINGS", "CHECKING_MAPPINGS", "COMPILING", "COMMITTING"),
                stages.stream().map(TemplateMappingProgress.Tick::phase).toList());
        assertEquals(List.of(0, 1, 1, 1), stages.stream().map(TemplateMappingProgress.Tick::processed).toList());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=?",Integer.class,id));
        stages.clear();
        assertEquals(compiled.get("compile_id"),service.compile("admin",id,revision(),"중복 요청",stages::add).get("compile_id"));
        assertEquals("REUSING_COPY", stages.get(stages.size()-1).phase());
        var downloaded=service.download("viewer",id,compiled.get("compile_id").toString(),true);
        var manifest=JsonMapper.builder().build().readValue(new String((byte[])downloaded.get("content"),StandardCharsets.UTF_8),Map.class);
        assertEquals("TEST_ONLY",manifest.get("outputMode"));assertEquals(Boolean.FALSE,manifest.get("officialReleaseAllowed"));
        var row=(Map<?,?>)((List<?>)manifest.get("bindings")).get(0);assertEquals(occurrence,row.get("persistedOccurrenceId"));assertEquals(field,row.get("fieldId"));assertEquals("bda_project.study_no",row.get("physicalStorageColumn"));assertEquals("CONFIRMED",row.get("state"));assertNotNull(row.get("catalogEntryHash"));
        assertArrayEquals(original,templates.original(id));assertEquals("DRAFT",db.queryForObject("SELECT mapping_approval_state FROM bda_document_template WHERE template_id=?",String.class,id));assertFalse(db.queryForObject("SELECT official_release_allowed FROM bda_document_template WHERE template_id=?",Boolean.class,id));
        assertThrows(Exception.class,()->db.update("UPDATE bda_word_program_compile SET manifest_hash='tampered' WHERE template_id=?",id));
    }
    @Test void versionManagementShowsProgressAndReportsTheCommittedCopy() throws Exception {
        String compile = "/admin/document-templates/" + id + "/review/compile";
        String token = UUID.randomUUID().toString();
        String progress = compile + "/progress/" + token;
        String hiddenPanel = "(?s).*<div id=\"review-compile-progress\"[^>]*\\shidden\\b[^>]*>.*";
        mvc.perform(get("/admin/document-templates").with(user("admin")).param("templateId",id).param("tab","versions"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("data-progress-url=\"" + compile + "/progress\"")))
                .andExpect(content().string(matchesPattern(hiddenPanel)));
        mvc.perform(get(progress).with(user("admin"))).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store")).andExpect(jsonPath("$.state").value("WAITING"));
        mvc.perform(get(progress).with(user("viewer"))).andExpect(status().isForbidden());

        service.confirm("admin",id,form());
        String returnTo = "/admin/document-templates?templateId=" + id + "&tab=versions&saved";
        mvc.perform(post(compile).with(user("admin")).with(csrf()).header("X-BDA-Native-Form", "1")
                .param("revision", Long.toString(revision())).param("reason", "작업본 진행 확인").param("progressToken", token))
                .andExpect(status().isNoContent()).andExpect(header().string("X-BDA-Redirect", returnTo));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=?",Integer.class,id));
        mvc.perform(get(progress).with(user("admin"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("COMPLETED")).andExpect(jsonPath("$.progress.processed").value(1));
        mvc.perform(get(returnTo).with(user("admin"))).andExpect(status().isOk())
                .andExpect(content().string(not(matchesPattern(hiddenPanel))))
                .andExpect(content().string(containsString("작업본이 준비됐습니다.")))
                .andExpect(content().string(containsString("Manifest 다운로드")));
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

    @Test void sourcePickerSavesJoinedCodeNamesAndRendersTheSelectedColumns() throws Exception {
        String studyMarker="$$bda_study.study_no$$", speciesMarker="$$종$$", methodMarker="$$분석방법$$";
        String divisionMarker="$$bda_study.validation_type_code_revision_id:bda_analysis_code_item_revision.label_ko$$";
        String template=scannedTemplate(2,templateBytes(studyMarker,speciesMarker,speciesMarker,methodMarker,divisionMarker));
        var species=groupForm(template,speciesMarker,"project.species","label_en");
        mvc.perform(get("/admin/document-templates").with(user("admin")).param("templateId",template).param("tab","mapping").param("occurrenceId",species.get("occurrenceId")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("분석물질 (Analyte) · bda_project.analyte_name")))
                .andExpect(content().string(containsString("과제번호 (Study No.) · bda_study.study_no")))
                .andExpect(content().string(containsString("bda_project.species_code_revision_id → bda_analysis_code_item_revision.item_revision_id")))
                .andExpect(content().string(containsString("코드명 (영문) · label_en")));
        var invalid=new HashMap<>(species);invalid.put("codeOutput","item_revision_id");
        assertEquals(422,assertThrows(ResponseStatusException.class,()->service.confirmGroup("admin",template,invalid)).getStatusCode().value());
        assertEquals(2,service.confirmGroup("admin",template,species).get("confirmed"));
        assertEquals(false,service.confirmGroup("admin",template,species).get("saved"));
        var changed=groupForm(template,speciesMarker,"project.species","label_ko");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->service.confirmGroup("admin",template,changed)).getStatusCode().value());
        changed.put("mode","UPDATE");changed.put("reason","표준 명칭 표기 언어 변경");
        assertEquals(2,service.confirmGroup("admin",template,changed).get("confirmed"));
        service.confirmGroup("admin",template,groupForm(template,studyMarker,"study.study_no",""));
        service.confirmGroup("admin",template,groupForm(template,methodMarker,"method.detection","label_en"));
        service.confirmGroup("admin",template,groupForm(template,divisionMarker,"project.validation_type",""));

        long templateRevision=db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template);
        var saved=service.compile("admin",template,templateRevision,"코드명 선택 검증");
        var compiled=service.compiled("admin",template,saved.get("compile_id").toString());
        var input=Map.<String,Object>of("study",Map.of("study_no","STUDY-42"),
                "project",Map.of("study_no","PROJECT-42","species",Map.of("label_ko","선택한 종 이름","output_ko","기본 출력"),
                        "analysis_division",Map.of("label_ko","부분 밸리데이션","output_en","Partial")),
                "analysisCodes",Map.of("content",Map.of("selections",List.of(Map.of("fieldKey","method.detection","state","VALUE",
                        "output",Map.of("label_en","Selected method name","outputEn","Default output"))))));
        var rendered=new TemplateV071WordRenderer(new DocxInspector()).render(compiled.content(),compiled.manifest(),input,Map.of());
        assertEquals(List.of("선택한 종 이름","선택한 종 이름"),rendered.cells().stream().filter(c->c.fieldKey().equals("project.species")).map(TemplateV071WordRenderer.Cell::text).toList());
        String word=new String(AnalysisConditionTest.unzip(rendered.content()).get("word/document.xml"),StandardCharsets.UTF_8);
        for (String value:List.of("STUDY-42","선택한 종 이름","부분 밸리데이션","Selected method name")) assertTrue(word.contains(value),value);
        assertFalse(word.contains("PROJECT-42"));
    }

    @Test void automaticConfirmationPreservesAManuallyChosenCodeName() throws Exception {
        String template=scannedTemplate(2,templateBytes("$$종$$"));
        var request=groupForm(template,"$$종$$","project.species","label_en");
        service.confirmGroup("admin",template,request);
        long templateRevision=db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template);
        var result=service.confirmAutomatic("admin",template,templateRevision,"기존 코드명 유지 확인");
        assertEquals(0,result.get("confirmed"));
        assertEquals(1,result.get("unchanged"));
        assertEquals("{\"output\":\"label_en\"}",db.queryForObject("SELECT selector_json FROM bda_template_binding_group WHERE template_id=?",String.class,template));
    }

    private Map<String,String> groupForm(String template,String marker,String key,String output) {
        String position=db.queryForList("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=? AND raw_marker=? ORDER BY occurrence_id",String.class,template,marker).get(0);
        var model=service.model("admin",template,"mapping","","",0,position);
        var group=(Map<?,?>)model.get("selectedGroup");
        var row=(Map<?,?>)model.get("selectedOccurrence");
        String fieldId=db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key=?",String.class,key);
        return new HashMap<>(Map.of("occurrenceId",position,"revision",row.get("row_revision").toString(),"fieldId",fieldId,
                "catalogRevisionId",catalog,"groupKey",group.get("group_key").toString(),"groupToken",group.get("group_token").toString(),"codeOutput",output));
    }
    @Test void auditFailureRollsBackMappingAndCompileArtifacts() throws Exception {
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_g12_confirm CHECK(action<>'TEMPLATE_MAPPING_CONFIRM')");
        try{assertThrows(Exception.class,()->service.confirm("admin",id,form()));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_binding_group WHERE template_id=?",Integer.class,id));assertEquals("REVIEW_REQUIRED",db.queryForObject("SELECT status FROM bda_template_marker_occurrence WHERE occurrence_id=?",String.class,occurrence));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_g12_confirm");}
        service.confirm("admin",id,form());int objects=db.queryForObject("SELECT COUNT(*) FROM bda_storage_object",Integer.class);
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_g12_compile CHECK(action<>'TEMPLATE_SDT_COMPILE')");
        try {
            String compile = "/admin/document-templates/" + id + "/review/compile";
            String token = UUID.randomUUID().toString();
            mvc.perform(post(compile).with(user("admin")).with(csrf()).header("Accept", "application/json")
                    .param("revision", Long.toString(revision())).param("reason", "저장 실패 검증").param("progressToken", token))
                    .andExpect(header().string("X-BDA-Error", "true"));
            mvc.perform(get(compile + "/progress/" + token).with(user("admin"))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.state").value("FAILED"));
            assertEquals(objects,db.queryForObject("SELECT COUNT(*) FROM bda_storage_object",Integer.class));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_word_program_compile WHERE template_id=?",Integer.class,id));
        }
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_g12_compile");}
    }
    @Test void findingsRequireEvidenceReasonRevisionAndNeverBusinessApprove(){
        String finding=UUID.randomUUID().toString();db.update("INSERT INTO bda_template_mapping_issue(issue_id,template_id,occurrence_id,issue_type,state,resolution,fingerprint,source_hash,detector_version,finding_classification,reason_code,owner_role,story_part,xml_anchor,context_hash,scope,masked_preview) SELECT ?,template_id,occurrence_id,'FORMAL_REVIEW','REVIEW_REQUIRED','',occurrence_fingerprint,source_hash,detector_version,'REVIEW_REQUIRED','SOURCE_ADAPTER_UNVERIFIED','SYSTEM_DEV_ADMIN',story_part,xml_anchor,source_hash,'P1','표식 원천 확인' FROM bda_template_marker_occurrence WHERE occurrence_id=?",finding,occurrence);
        var f=new HashMap<>(Map.of("findingId",finding,"revision","0","classification","AUTHOR_NOTE","reason","문구 검토","evidence","원본 위치에서 작성 지시임을 확인"));
        var missing=new HashMap<>(f);missing.remove("evidence");assertThrows(ResponseStatusException.class,()->service.classify("admin",id,missing));
        var illegal=new HashMap<>(f);illegal.put("classification","STATIC_APPROVED");assertThrows(ResponseStatusException.class,()->service.classify("admin",id,illegal));
        service.classify("admin",id,f);assertEquals("REVIEW_REQUIRED",db.queryForObject("SELECT state FROM bda_template_mapping_issue WHERE issue_id=?",String.class,finding));assertEquals(409,assertThrows(ResponseStatusException.class,()->service.classify("admin",id,f)).getStatusCode().value());
    }
    @Test void historicalPlainTextCandidatesAreHiddenWithoutDeletingTheirHistory(){
        String finding=UUID.randomUUID().toString();db.update("INSERT INTO bda_template_mapping_issue(issue_id,template_id,issue_type,state,resolution,fingerprint,source_hash,detector_version,finding_classification,reason_code,owner_role,story_part,xml_anchor,context_hash,scope,masked_preview) SELECT ?,template_id,'DATE_LITERAL','REVIEW_REQUIRED','','historical-ordinary-date',sha256,?,'REVIEW_REQUIRED','CONTEXT_CLASSIFICATION_REQUIRED','BUSINESS_REVIEWER','word/footer1.xml','0#text/0:10',sha256,'P1','이전 날짜 후보' FROM bda_document_template WHERE template_id=?",finding,TemplateV071Inventory.VERSION,id);
        var model=service.model("admin",id,"findings","","",0,"");assertEquals(0,model.get("total"));assertTrue(((List<?>)model.get("rows")).isEmpty());assertEquals(0,((Map<?,?>)model.get("summary")).get("formalReviewFindings"));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE issue_id=?",Integer.class,finding));assertEquals("REVIEW_REQUIRED",db.queryForObject("SELECT state FROM bda_template_mapping_issue WHERE issue_id=?",String.class,finding));
    }
    @Test void wrongSourceAndStaleCatalogNeverConfirm(){
        var f=form();f.put("fieldId",db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='project.analyte_name'",String.class));
        assertTrue(assertThrows(ResponseStatusException.class,()->service.confirm("admin",id,f)).getReason().contains("SOURCE_COLUMN_MISMATCH"));
        db.update("UPDATE bda_field_definition SET read_adapter_id=NULL WHERE field_definition_id=?",field);
        assertTrue(assertThrows(ResponseStatusException.class,()->service.confirm("admin",id,form())).getReason().contains("FIELD_CATALOG_STALE"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_binding_group WHERE template_id=?",Integer.class,id));
    }
    @Test void tabsLoadOnlyTheirDataAndCachedInspectionStillChecksOriginalHash(){
        var inspector=new DocxInspector();
        var observed=org.mockito.Mockito.spy(new TemplateV071Inventory(inspector,new DocxOutlineExtractor(inspector)));
        var foundation=new com.ibc.bda.foundation.FoundationService(db,new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(),null,null,null);
        var reader=new TemplateMappingReviewService(db,foundation,templates,observed,inspector,new AutomationAudit(db),new TemplateReviewAccess(foundation));
        for(String tab:List.of("info","findings","versions")){
            var model=reader.model("admin",id,tab,"","",0,occurrence);
            assertTrue(((List<?>)model.get("fields")).isEmpty());
            assertTrue(((Map<?,?>)model.get("selectedOccurrence")).isEmpty());
            if(!tab.equals("findings"))assertTrue(((List<?>)model.get("rows")).isEmpty());
        }
        reader.model("admin",id,"mapping","","",0,"");
        org.mockito.Mockito.verifyNoInteractions(observed);
        var selected=reader.model("admin",id,"mapping","","",0,occurrence);
        @SuppressWarnings("unchecked") var eligible=(List<Map<String,Object>>)selected.get("fields");
        assertFalse(eligible.isEmpty());
        assertTrue(eligible.stream().allMatch(f->f.get("physical_source_path")!=null&&!f.get("physical_source_path").toString().isBlank()&&f.get("read_adapter_id")!=null&&!f.get("read_adapter_id").toString().isBlank()));
        reader.model("admin",id,"mapping","","",0,occurrence);
        org.mockito.Mockito.verify(observed,org.mockito.Mockito.times(1)).inspect(org.mockito.ArgumentMatchers.any(byte[].class));
        db.update("UPDATE bda_document_template SET sha256=? WHERE template_id=?","0".repeat(64),id);
        assertTrue(assertThrows(IllegalStateException.class,()->reader.model("admin",id,"mapping","","",0,occurrence)).getMessage().contains("무결성"));
    }
}

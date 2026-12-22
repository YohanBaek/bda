package com.ibc.bda;

import com.ibc.bda.document.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.zip.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(properties={"spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.datasource.url=jdbc:h2:mem:document_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=doc-test-only"})
@org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DocumentFoundationTest {
    @Autowired DocumentService docs;@Autowired TemplateCatalog catalog;@Autowired DocxInspector inspector;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;
    @BeforeAll void schema(){Flyway.configure().dataSource("jdbc:h2:mem:document_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","doc-test-only").load().migrate();}
    @BeforeEach void fixture(){
        for(String t:List.of("bda_audit_document_impact","bda_audit_impact","bda_audit_change","bda_section_data_state","bda_study_field","bda_mapping_snapshot","bda_field_dependency","bda_template_section_field","bda_template_block","bda_document_snapshot","bda_study_document","bda_study_user","bda_study_organization","bda_study_members","bda_study_clinical","bda_study","bda_organization","bda_template_section","bda_template_binding","bda_template_asset","bda_document_template","bda_storage_object","user_menu_action_permissions","user_system_roles","users","ba_audit_events","system_access_logs"))db.update("DELETE FROM "+t);
        for(String id:List.of("admin","editor","reader","stranger","inactive"))db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password,is_active) VALUES(?,'unused',?,?,FALSE,?)",id,"합성 "+id,id+"@example.test",!id.equals("inactive"));
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");for(String id:List.of("editor","reader","stranger"))db.update("INSERT INTO user_system_roles VALUES(?,'USER')",id);
        for(String menu:List.of("studies","organizations","document-templates"))db.update("INSERT INTO user_menu_action_permissions VALUES('admin',?,'WRITE')",menu);
        for(String id:List.of("editor","reader","stranger")){db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies','VIEW')",id);if(!id.equals("reader"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies','WRITE')",id);}
    }
    private Map<String,String> org(){return new HashMap<>(Map.of("organizationType","S","codeNumber","001","nameKo","합성 의뢰기관","nameEn","Synthetic Sponsor","address","Synthetic address","active","on","reason","합성 기관 등록"));}
    private Map<String,String> study(){return new HashMap<>(Map.of("studyNo","SYNTHETIC26-001_TAM_FV","title","합성 검증 과제","specimenNo","SPECIMEN-002","serviceCode","SERVICE-003","clinicalNo","CLINICAL-004","clinicalTitle","별도 임상시험 제목","analysisStart","2026-11-24","experimentStart","2026-11-25","experimentEnd","2026-11-26","reason","합성 과제 등록"));}
    private String template(){return catalog.register("admin",DocumentService.ORDER.get(0),"BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"synthetic.docx",docx("BPF/ANA/D/023_05",""));}
    private Map<String,String> document(String template){return new HashMap<>(Map.of("documentType",DocumentService.ORDER.get(0),"protocolNo","PROTOCOL-005","versionNo","1","templateId",template,"analyte","Synthetic analyte","purpose","합성 분석 목적","validationScope","아직 승인되지 않은 검증 범위","reason","합성 문서 작성"));}
    @Test void legacyDocumentDetailRendersMissingAndPopulatedOptionalPayloadValues()throws Exception{
        String t=template(),s=docs.saveStudy("editor",study()),id=docs.saveDocument("editor",s,document(t));
        for(String payload:List.of("{}","{\"purpose\":\"<script>기존 목적</script>\"}","{\"analyteDisplayName\":\"Legacy analyte\",\"purpose\":\"기존 목적\",\"validationScope\":\"기존 범위\"}")){
            db.update("UPDATE bda_study_document SET payload_json=? WHERE document_id=?",payload,id);
            String html=mvc.perform(get("/studies/documents/"+id).with(user("editor"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            var input=java.util.regex.Pattern.compile("<input\\b[^>]*\\bname=\"analyte\"[^>]*>").matcher(html);assertTrue(input.find());assertFalse(input.group().contains("readonly"));
            if(payload.contains("Legacy analyte")){assertTrue(input.group().contains("value=\"Legacy analyte\""));assertTrue(html.contains("기존 범위"));}
            if(payload.contains("<script>")){assertTrue(html.contains("&lt;script&gt;기존 목적&lt;/script&gt;"));assertFalse(html.contains("<script>기존 목적</script>"));}
            assertEquals(payload,db.queryForObject("SELECT payload_json FROM bda_study_document WHERE document_id=?",String.class,id));
        }
    }

    @Test void legacyStudyOffersComparisonForItsSavedPlanVersions() throws Exception {
        String studyId = docs.saveStudy("editor", study());
        var form = document(template());
        String first = docs.saveDocument("editor", studyId, form);
        docs.snapshot("editor", first, 0, "");
        form.put("versionNo", "2");
        form.put("purpose", "수정된 옛 문서 분석 목적");
        String second = docs.saveDocument("editor", studyId, form);
        docs.snapshot("editor", second, 0, "");
        mvc.perform(get("/studies/" + studyId).with(user("editor"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("/document-versions/compare?type=METHOD_VALIDATION_PROTOCOL")));
        mvc.perform(get("/studies/" + studyId + "/document-versions/compare").param("type", DocumentService.ORDER.get(0))
                        .with(user("editor"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("수정된 옛 문서 분석 목적")))
                .andExpect(content().string(containsString("#legacy-version-history")));
    }
    @Test void fourTypesAndWorkflowAreExplicitWithoutBreakingLegacyCodes(){
        assertEquals(DocumentService.ORDER,docs.types().stream().map(x->x.get("code")).toList());assertEquals(List.of("MVP","MVR","BAP","BAR"),docs.types().stream().map(x->x.get("legacy_code")).toList());
        assertEquals(4,db.queryForObject("SELECT COUNT(*) FROM system_codes WHERE group_code='BA_DOCUMENT_TYPE'",Integer.class));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_document_type WHERE enabled=TRUE",Integer.class));
    }
    @Test void originalIsImmutableAndDownloadBytesMatch()throws Exception{
        String id=template();byte[] original=docx("BPF/ANA/D/023_05","");assertArrayEquals(original,catalog.original(id));
        assertEquals(id,catalog.register("admin",DocumentService.ORDER.get(0),"BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"synthetic.docx",original));
        assertThrows(IllegalArgumentException.class,()->catalog.register("admin",DocumentService.ORDER.get(0),"BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"changed.docx",docx("BPF/ANA/D/023_05","<w:p><w:r><w:t>changed</w:t></w:r></w:p>")));
        mvc.perform(get("/admin/document-templates/"+id+"/original").with(user("admin"))).andExpect(status().isOk()).andExpect(content().bytes(original));
        mvc.perform(get("/admin/document-templates/"+id+"/original").with(user("editor"))).andExpect(status().isForbidden());
        db.update("UPDATE bda_storage_object SET content=?",new byte[]{1,2,3});assertThrows(IllegalStateException.class,()->catalog.original(id));
    }
    @Test void ooxmlRejectsXxeTraversalExternalAndBombs(){
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(zip(Map.of("[Content_Types].xml","<!DOCTYPE a [<!ENTITY x SYSTEM 'file:///C:/never-read'>]><a>&x;</a>","_rels/.rels","<Relationships/>","word/document.xml","<a/>"))));
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(zip(Map.of("../outside.xml","<a/>"))));
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(zip(Map.of("[Content_Types].xml",types(),"_rels/.rels","<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Target='https://example.test' TargetMode='External'/></Relationships>","word/document.xml",body("BPF/ANA/D/023_05","")))));
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(new byte[DocxInspector.MAX_FILE+1]));
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(zip(Map.of("big.xml","x".repeat(5*1024*1024)))));
    }
    @Test void splitRunsAndNestedTablesAreInspectedWithoutChangingBytes(){
        byte[] bytes=docx("BPF/ANA/D/023_05","<w:p><w:r><w:t>Ana</w:t></w:r><w:r><w:t>lyte</w:t></w:r></w:p><w:tbl><w:tr><w:tc><w:tbl><w:tr><w:tc><w:p/></w:tc></w:tr></w:tbl></w:tc></w:tr></w:tbl>");String hash=DocxInspector.hash(bytes);var r=inspector.inspect(bytes);
        assertEquals(1,r.summary().get("bodyTables"));assertEquals(2,r.summary().get("allTables"));assertTrue(r.paragraphs().stream().anyMatch(p->p.get("text").equals("Analyte")));assertEquals(hash,DocxInspector.hash(bytes));
    }
    @Test void fileHyperlinksAreQuarantinedWithoutDereferencingAndWebLinksAreReported(){
        String type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink";
        String rel="<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Type='"+type+"' TargetMode='External' Target='file://example.invalid/private.docx'/></Relationships>";
        byte[] original=zip(Map.of("[Content_Types].xml",types(),"_rels/.rels",rel,"word/document.xml",body("BPF/ANA/D/023_05","")));
        var report=inspector.inspect(original);assertEquals(1,report.summary().get("unsafeHyperlinks"));
        String t=catalog.register("admin",DocumentService.ORDER.get(0),"BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"quarantine.docx",original);assertArrayEquals(original,catalog.original(t));assertEquals("QUARANTINED",docs.template("admin",t).get("inspection_status"));
        String study=docs.saveStudy("editor",study());assertThrows(ResponseStatusException.class,()->docs.saveDocument("editor",study,document(t)));
        var safe=inspector.inspect(zip(Map.of("[Content_Types].xml",types(),"_rels/.rels",rel.replace("file://example.invalid/private.docx","https://example.invalid/reference"),"word/document.xml",body("BPF/ANA/D/023_05",""))));assertEquals(1,safe.summary().get("externalHyperlinks"));assertEquals(0,safe.summary().get("unsafeHyperlinks"));
        var windows=inspector.inspect(zip(Map.of("[Content_Types].xml",types(),"_rels/.rels",rel.replace("file://example.invalid/private.docx","file://example.invalid\\private.docx"),"word/document.xml",body("BPF/ANA/D/023_05",""))));assertEquals(1,windows.summary().get("unsafeHyperlinks"));
    }
    @Test void executableWordFieldsAndInvalidXmlCharactersAreBlocked(){
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(docx("BPF/ANA/D/023_05","<w:p><w:r><w:fldChar w:fldCharType='begin'/><w:instrText>DD</w:instrText></w:r><w:r><w:instrText>EAUTO example</w:instrText><w:fldChar w:fldCharType='end'/></w:r></w:p>")));
        assertThrows(IllegalArgumentException.class,()->inspector.inspect(docx("BPF/ANA/D/023_05","<w:p><w:fldSimple w:instr='INCLUDETEXT example'/></w:p>")));
        var f=study();f.put("studyNo","bad\u0001identifier");assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",f));
    }
    @Test void studyIdentifiersPermissionsAndActiveSelections()throws Exception{
        String org=docs.saveOrganization("admin",org());var f=study();f.put("SPONSOR",org);f.put("ANALYSIS_DIRECTOR","editor");String id=docs.saveStudy("editor",f);var s=docs.study("editor",id);
        assertEquals("SPECIMEN-002",s.get("specimen_test_no"));assertEquals("CLINICAL-004",s.get("clinical_study_no"));assertEquals("SERVICE-003",s.get("service_code"));assertThrows(Exception.class,()->docs.saveStudy("editor",f));
        assertThrows(ResponseStatusException.class,()->docs.study("stranger",id));assertThrows(ResponseStatusException.class,()->docs.saveStudy("reader",study()));
        var inactive=study();inactive.put("studyNo","OTHER");inactive.put("ANALYST","inactive");assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",inactive));
        mvc.perform(get("/studies/"+id).with(user("stranger"))).andExpect(status().isForbidden());mvc.perform(post("/studies/save").with(user("editor"))).andExpect(status().isForbidden());
    }
    @Test void datesAndConcurrentRevisionsAreValidated(){
        var invalid=study();invalid.put("experimentEnd","2026-11-23");assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",invalid));
        var f=study();String id=docs.saveStudy("editor",f);f.put("studyId",id);f.put("revision","0");docs.saveStudy("editor",f);assertEquals(409,assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",f)).getStatusCode().value());
    }
    @Test void inactivePriorSelectionsStayVisibleAndRetainSnapshotsWithoutAllowingNewAssignments()throws Exception{
        String org=docs.saveOrganization("admin",org());var f=study();f.put("SPONSOR",org);f.put("ANALYST","stranger");String id=docs.saveStudy("editor",f);String frozen=(String)docs.studyOrganizations("editor",id).get(0).get("snapshot_json");
        db.update("UPDATE bda_organization SET is_active=FALSE,name_ko='수정된 기관명' WHERE organization_id=?",org);db.update("UPDATE users SET is_active=FALSE WHERE user_id='stranger'");
        assertTrue(docs.organizationOptions("editor",id).stream().anyMatch(o->org.equals(o.get("organization_id"))));assertTrue(docs.peopleOptions("editor",id).stream().anyMatch(p->"stranger".equals(p.get("user_id"))));
        f.put("studyId",id);f.put("revision","0");f.put("title","다른 정보만 수정");docs.saveStudy("editor",f);assertEquals(frozen,docs.studyOrganizations("editor",id).get(0).get("snapshot_json"));
        var other=study();other.put("studyNo","NEW-STUDY");other.put("SPONSOR",org);assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",other));
        other.remove("SPONSOR");other.put("ANALYST","stranger");assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",other));
        mvc.perform(get("/studies/"+id).with(user("editor"))).andExpect(status().isOk()).andExpect(content().string(containsString("기존 선택")));
    }
    @Test void draftPinsTemplateAndSnapshotSurvivesMasterAndInputChanges(){
        String org=docs.saveOrganization("admin",org());var sf=study();sf.put("SPONSOR",org);String study=docs.saveStudy("editor",sf);String template=template();var f=document(template);String id=docs.saveDocument("editor",study,f);String sid=docs.snapshot("editor",id,0,"최초 입력 기준");String frozen=docs.snapshotJson("editor",id,sid);
        db.update("UPDATE bda_organization SET name_ko='변경된 마스터' WHERE organization_id=?",org);assertEquals(frozen,docs.snapshotJson("editor",id,sid));assertEquals(sid,docs.snapshot("editor",id,0,"동일 기준"));
        sf.put("studyId",study);sf.put("revision","0");sf.put("title","수정된 과제 제목");docs.saveStudy("editor",sf);assertThrows(ResponseStatusException.class,()->docs.snapshot("editor",id,0,"같은 개정 다른 기준"));
        f.put("documentId",id);f.put("revision","0");f.put("purpose","수정 목적");docs.saveDocument("editor",study,f);String next=docs.snapshot("editor",id,1,"수정 입력 기준");assertNotEquals(sid,next);assertEquals(frozen,docs.snapshotJson("editor",id,sid));assertTrue(frozen.contains("releaseBlocks"));assertTrue(frozen.contains("PROTOCOL-005"));
        f.put("templateId",UUID.randomUUID().toString());assertThrows(ResponseStatusException.class,()->docs.saveDocument("editor",study,f));
    }
    @Test void skippedWorkflowStagesAndWrongTemplateAreRejected(){
        String study=docs.saveStudy("editor",study());var f=document(template());f.put("documentType","SAMPLE_ANALYSIS_PROTOCOL");assertThrows(ResponseStatusException.class,()->docs.saveDocument("editor",study,f));
        String sap=catalog.register("admin","SAMPLE_ANALYSIS_PROTOCOL","BPF/ANA/D/031_05",LocalDate.of(2026,4,30),1,"sap.docx",docx("BPF/ANA/D/031_05",""));f.put("documentType",DocumentService.ORDER.get(0));f.put("templateId",sap);assertThrows(ResponseStatusException.class,()->docs.saveDocument("editor",study,f));
    }
    @Test void crossStudyDocumentAndSnapshotAccessAreDenied(){
        String study=docs.saveStudy("editor",study()),id=docs.saveDocument("editor",study,document(template()));String sid=docs.snapshot("editor",id,0,"기준");assertThrows(ResponseStatusException.class,()->docs.document("stranger",id));assertThrows(ResponseStatusException.class,()->docs.snapshotJson("stranger",id,sid));
        var other=study();other.put("studyNo","OTHER");String otherId=docs.saveStudy("stranger",other);var f=document((String)docs.document("editor",id).get("template_id"));f.put("documentId",id);assertThrows(ResponseStatusException.class,()->docs.saveDocument("stranger",otherId,f));
    }
    @Test void bindingRegistryUsesAllowlistedPathsAndResetsProposed(){
        String t=template();var f=new HashMap<>(Map.of("bindingKey","study_no","entityPath","study.study_no","locator","Study No.","scope","COVER","locatorType","TEXT_ANCHOR","reason","매핑 후보"));docs.saveBinding("admin",t,f);assertEquals("PROPOSED",docs.bindings("admin",t).get(0).get("status"));f.put("entityPath","T(java.lang.Runtime).getRuntime()");assertThrows(ResponseStatusException.class,()->docs.saveBinding("admin",t,f));
        assertEquals("DRAFT",docs.template("admin",t).get("status"));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_document_template WHERE status='APPROVED'",Integer.class));
    }
    @Test void pagesRenderExistingLayoutAndEscapeInputs()throws Exception{
        String org=docs.saveOrganization("admin",org());var sf=study();sf.put("SPONSOR",org);sf.put("title","<script>invalid()</script>");String study=docs.saveStudy("editor",sf);String template=template(),doc=docs.saveDocument("editor",study,document(template));docs.snapshot("editor",doc,0,"기준");
        for(String route:List.of("/studies","/studies/workspaces/new","/studies/"+study,"/studies/documents/"+doc,"/admin/organizations","/admin/document-templates?templateId="+template))mvc.perform(get(route).with(user("admin"))).andExpect(status().isOk());
        mvc.perform(get("/studies").with(user("editor"))).andExpect(content().string(containsString("&lt;script&gt;invalid()&lt;/script&gt;")));
        mvc.perform(get("/admin/document-templates").with(user("editor"))).andExpect(status().isForbidden());
    }
    @Test void historicalSnapshotPreventsOrganizationDeletionAfterUnlinking(){
        db.update("INSERT INTO user_menu_action_permissions VALUES('admin','organizations','DELETE')");
        var of=org();of.remove("reason");String org=docs.saveOrganization("admin",of);var sf=study();sf.remove("reason");sf.put("SPONSOR",org);String study=docs.saveStudy("editor",sf);
        var df=document(template());df.remove("reason");String doc=docs.saveDocument("editor",study,df),snap=docs.snapshot("editor",doc,0,null);String frozen=docs.snapshotJson("editor",doc,snap);
        sf.put("studyId",study);sf.put("revision","0");sf.put("SPONSOR","");sf.put("reason","기관 선택 해제");docs.saveStudy("editor",sf);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->docs.deleteOrganization("admin",org,0,"과거 기관 정리")).getStatusCode().value());assertEquals(frozen,docs.snapshotJson("editor",doc,snap));
        sf.remove("reason");sf.put("revision","1");assertThrows(ResponseStatusException.class,()->docs.saveStudy("editor",sf));
    }
    private static String types(){return "<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Override PartName='/word/document.xml' ContentType='application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml'/></Types>";}
    private static String body(String form,String extra){return "<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body><w:p><w:r><w:t>"+form+" 2026/04/30</w:t></w:r></w:p>"+extra+"<w:sectPr/></w:body></w:document>";}
    private static byte[] docx(String form,String extra){return zip(Map.of("[Content_Types].xml",types(),"_rels/.rels","<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'/>","word/document.xml",body(form,extra)));}
    private static byte[] zip(Map<String,String> parts){try{var out=new ByteArrayOutputStream();try(var z=new ZipOutputStream(out)){for(var p:new TreeMap<>(parts).entrySet()){var e=new ZipEntry(p.getKey());e.setTime(0);z.putNextEntry(e);z.write(p.getValue().getBytes(StandardCharsets.UTF_8));z.closeEntry();}}return out.toByteArray();}catch(Exception e){throw new RuntimeException(e);}}
}


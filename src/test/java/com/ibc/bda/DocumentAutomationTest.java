package com.ibc.bda;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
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

@SpringBootTest(properties={"spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.datasource.url=jdbc:h2:mem:outline_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=outline-test-only"})
@org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DocumentAutomationTest {
    @Autowired DocumentAutomationService automation;@Autowired DocumentService documents;@Autowired TemplateCatalog templates;@Autowired DocxOutlineExtractor extractor;@Autowired FieldImpactService impact;@Autowired FoundationService foundation;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;@Autowired OutlineCatalog catalog;@Autowired AutomationAudit audit;@Autowired AnalysisUnitService analysisUnits;
    String template,study,document,organization;
    @BeforeAll void schema(){Flyway.configure().dataSource("jdbc:h2:mem:outline_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","outline-test-only").load().migrate();}
    @BeforeEach void fixture(){
        var clean=Flyway.configure().dataSource("jdbc:h2:mem:outline_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","outline-test-only").cleanDisabled(false).load();clean.clean();clean.migrate();
        db.update("UPDATE bda_analysis_code_item SET updated_by=NULL WHERE group_id=(SELECT group_id FROM bda_analysis_code_group WHERE group_key='UNIT')");
        for(String t:List.of("bda_mapping_evidence","bda_mapping_batch","bda_mapping_source","bda_audit_document_impact","bda_audit_impact","bda_audit_change","bda_section_data_state","bda_study_field","bda_mapping_snapshot","bda_field_dependency","bda_template_binding","bda_template_section_field","bda_template_block","bda_document_snapshot","bda_study_document","bda_study_user","bda_study_organization","bda_study_members","bda_study_clinical","bda_study","bda_organization","bda_template_section","bda_template_asset","bda_document_template","bda_storage_object","user_menu_action_permissions","user_system_roles","users","ba_audit_events","system_access_logs"))db.update("DELETE FROM "+t);
        db.update("UPDATE bda_unit SET approval_status='DRAFT',is_active=TRUE,revision=1,analysis_item_revision_id=(SELECT r.item_revision_id FROM bda_analysis_code_item_revision r JOIN bda_analysis_code_item i ON i.item_id=r.item_id WHERE i.item_key=bda_unit.unit_code AND r.revision_no=1)");
        db.update("UPDATE bda_analysis_code_item SET status='DRAFT',current_revision_id=(SELECT r.item_revision_id FROM bda_analysis_code_item_revision r WHERE r.item_id=bda_analysis_code_item.item_id AND r.revision_no=1) WHERE group_id=(SELECT group_id FROM bda_analysis_code_group WHERE group_key='UNIT')");
        db.execute("DROP TRIGGER code_revision_delete_guard");
        db.update("DELETE FROM bda_analysis_code_item_revision WHERE revision_no>1 AND item_id IN (SELECT item_id FROM bda_analysis_code_item WHERE group_id=(SELECT group_id FROM bda_analysis_code_group WHERE group_key='UNIT'))");
        db.execute("CREATE TRIGGER code_revision_delete_guard BEFORE DELETE ON bda_analysis_code_item_revision FOR EACH ROW CALL 'com.ibc.bda.document.AnalysisCodeSqlGuard'");
        for(String id:List.of("admin","editor","other","manager","readonly"))db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",id,id,id+"@example.test");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");db.update("INSERT INTO user_system_roles VALUES('editor','USER')");db.update("INSERT INTO user_system_roles VALUES('other','USER')");db.update("INSERT INTO user_system_roles VALUES('manager','ADMIN')");db.update("INSERT INTO user_system_roles VALUES('readonly','ADMIN')");
        for(String m:List.of("studies","document-templates","document-mappings","codes","organizations","analysis-codes"))db.update("INSERT INTO user_menu_action_permissions VALUES('admin',?,'WRITE')",m);db.update("INSERT INTO user_menu_action_permissions VALUES('admin','codes','DELETE')");db.update("INSERT INTO user_menu_action_permissions VALUES('admin','analysis-codes','DELETE')");
        for(String id:List.of("editor","other")){db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies','VIEW')",id);db.update("INSERT INTO user_menu_action_permissions VALUES(?,'studies','WRITE')",id);}
        for(String id:List.of("manager","readonly"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'document-mappings','VIEW')",id);db.update("INSERT INTO user_menu_action_permissions VALUES('manager','document-mappings','WRITE')");
        template=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"synthetic.docx",docx("023_05",false,"_TocA"));automation.extract("admin",template,"합성 실제 구조 조사");
        organization=documents.saveOrganization("admin",Map.of("organizationType","B","codeNumber","001","nameKo","합성 시험기관","nameEn","Synthetic facility","active","true","reason","합성 기관"));study=documents.saveStudy("editor",studyForm());document=documents.saveDocument("editor",study,documentForm(template,1));
    }
    Map<String,String> studyForm(){return new HashMap<>(Map.of("studyNo","OUTLINE-SYNTHETIC-001","title","합성 과제명","clinicalNo","CLINICAL-002","TEST_FACILITY",organization,"reason","합성 과제"));}
    Map<String,String> documentForm(String template,int version){return new HashMap<>(Map.of("documentType","METHOD_VALIDATION_PROTOCOL","templateId",template,"protocolNo","PROTOCOL-003","versionNo",String.valueOf(version),"analyte","Original analyte","purpose","Original purpose","reason","합성 문서"));}
    Map<String,Object> section(String suffix){return db.queryForMap("SELECT * FROM bda_template_section WHERE template_id=? AND section_key LIKE ?",template,"%"+suffix);}
    String blockFor(String field){return db.queryForObject("SELECT f.block_id FROM bda_template_section_field f JOIN bda_template_section s ON s.section_id=f.section_id WHERE s.template_id=? AND f.field_key=? ORDER BY s.sort_order LIMIT 1",String.class,template,field);}
    Map<String,String> value(String field,String state,String value){var f=new HashMap<String,String>();f.put("fieldKey",field);f.put("valueState",state);f.put("value",value);f.put("revision",db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document).toString());f.put("reason","합성 입력 변경");return f;}
    void confirmedStates(){for(var s:db.queryForList("SELECT section_id FROM bda_template_section WHERE template_id=?",template)){String id=(String)s.get("section_id");if(db.update("UPDATE bda_section_data_state SET state='CONFIRMED' WHERE document_id=? AND section_id=?",document,id)==0)db.update("INSERT INTO bda_section_data_state(document_id,section_id,state) VALUES(?,?,'CONFIRMED')",document,id);}}
    @Test void actualOutlinesAreIndependentAndCoverComesBeforeBody(){
        var rows=automation.sections("admin",template,"");assertEquals("COVER",rows.get(0).get("scope"));assertTrue(rows.stream().anyMatch(s->s.get("section_key").equals("MVP.SEC.PURPOSE")));assertFalse(rows.stream().anyMatch(s->s.get("section_key").toString().contains("_Toc")));
        var a=extractor.extract(docx("023_05",false,"_TocA"),"METHOD_VALIDATION_PROTOCOL");var b=extractor.extract(docx("023_05",false,"_TocChanged"),"METHOD_VALIDATION_PROTOCOL");assertEquals(a.stream().map(DocxOutlineExtractor.Section::key).toList(),b.stream().map(DocxOutlineExtractor.Section::key).toList());
        var sap=extractor.extract(docx("031_05",true,"_TocA"),"SAMPLE_ANALYSIS_PROTOCOL");assertTrue(sap.stream().anyMatch(s->s.key().equals("SAP.SEC.ATTACHMENTS")));assertFalse(a.stream().anyMatch(s->s.key().endsWith(".ATTACHMENTS")));
    }
    @Test void extractionIsIdempotentAndOriginalBytesStayIdentical(){
        int sections=db.queryForObject("SELECT COUNT(*) FROM bda_template_section WHERE template_id=?",Integer.class,template);int changes=db.queryForObject("SELECT COUNT(*) FROM bda_audit_change",Integer.class);
        assertEquals(sections,automation.extract("admin",template,"再調査"));assertEquals(changes,db.queryForObject("SELECT COUNT(*) FROM bda_audit_change",Integer.class));assertArrayEquals(docx("023_05",false,"_TocA"),templates.original(template));
    }
    @Test void childBeforeParentConsumesImplicitAncestorAndOnlyUntouchedCandidatesAreRefreshed()throws Exception{
        String w="http://schemas.openxmlformats.org/wordprocessingml/2006/main";var parts=new TreeMap<String,byte[]>();try(var in=new ZipInputStream(new ByteArrayInputStream(docx("031_05",false,"_TocA")))){for(ZipEntry e;(e=in.getNextEntry())!=null;)parts.put(e.getName(),in.readAllBytes());}
        String xml="<w:document xmlns:w='"+w+"'><w:body>"+heading("기관 정보",0,16)+heading("기관 추가 정보",0,16)+"<w:p><w:pPr><w:outlineLvl w:val='1'/><w:numPr><w:ilvl w:val='1'/><w:numId w:val='35'/></w:numPr></w:pPr><w:r><w:t>의뢰기관 상세</w:t></w:r></w:p>"+heading("서명",0,35)+heading("기록",0,35)+"<w:sectPr/></w:body></w:document>";
        String numbering="<w:numbering xmlns:w='"+w+"'><w:abstractNum w:abstractNumId='1'><w:lvl w:ilvl='0'><w:start w:val='1'/><w:numFmt w:val='decimal'/><w:lvlText w:val='%1.'/></w:lvl></w:abstractNum><w:abstractNum w:abstractNumId='0'><w:lvl w:ilvl='0'><w:start w:val='2'/><w:numFmt w:val='decimal'/><w:lvlText w:val='%1.'/></w:lvl><w:lvl w:ilvl='1'><w:start w:val='1'/><w:numFmt w:val='decimal'/><w:lvlText w:val='%1.%2.'/></w:lvl></w:abstractNum><w:num w:numId='16'><w:abstractNumId w:val='1'/></w:num><w:num w:numId='35'><w:abstractNumId w:val='0'/></w:num></w:numbering>";
        parts.put("word/document.xml",xml.getBytes(StandardCharsets.UTF_8));parts.put("word/numbering.xml",numbering.getBytes(StandardCharsets.UTF_8));var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){for(var p:parts.entrySet()){zip.putNextEntry(new ZipEntry(p.getKey()));zip.write(p.getValue());zip.closeEntry();}}
        byte[] source=out.toByteArray();var sections=extractor.extract(source,"SAMPLE_ANALYSIS_PROTOCOL");assertEquals("3",sections.stream().filter(s->s.key().equals("SAP.SEC.SIGNATURES")).findFirst().orElseThrow().number());assertEquals("2.1",sections.stream().filter(s->s.title().equals("의뢰기관 상세")).findFirst().orElseThrow().number());
        String sap=templates.register("admin","SAMPLE_ANALYSIS_PROTOCOL","BPF/ANA/D/031_05",LocalDate.of(2026,4,30),1,"sap-child-first.docx",source);automation.extract("admin",sap,"자식 선행 목록");var signature=db.queryForMap("SELECT * FROM bda_template_section WHERE template_id=? AND section_key='SAP.SEC.SIGNATURES'",sap);
        db.update("UPDATE bda_template_section SET display_number='2' WHERE section_id=?",signature.get("section_id"));assertEquals(1,catalog.refreshUntouchedNumbers("admin",sap,"자동 번호 후보 교정"));assertEquals("3",db.queryForObject("SELECT display_number FROM bda_template_section WHERE section_id=?",String.class,signature.get("section_id")));assertArrayEquals(source,templates.original(sap));
        db.update("UPDATE bda_template_section SET display_number='CUSTOM',row_revision=2 WHERE section_id=?",signature.get("section_id"));assertEquals(0,catalog.refreshUntouchedNumbers("admin",sap,"수정된 항목은 유지"));assertEquals("CUSTOM",db.queryForObject("SELECT display_number FROM bda_template_section WHERE section_id=?",String.class,signature.get("section_id")));
    }
    @Test void oneValueFeedsCoverBodyHeaderAndTransitiveLocations(){
        confirmedStates();String field="method.analyte_display_name";int before=db.queryForObject("SELECT COUNT(*) FROM bda_audit_change WHERE field_key=?",Integer.class,field);
        automation.saveValue("editor",document,blockFor(field),value(field,"VALUE","New analyte"));
        assertEquals("New analyte",documents.payload("editor",document).get("analyteDisplayName"));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE field_key=?",Integer.class,field));
        assertEquals(before+1,db.queryForObject("SELECT COUNT(*) FROM bda_audit_change WHERE field_key=?",Integer.class,field));
        for(String scope:List.of("COVER","HEADER"))assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_section_data_state d JOIN bda_template_section s ON s.section_id=d.section_id WHERE d.document_id=? AND s.scope=? AND d.state='RECHECK_REQUIRED'",Integer.class,document,scope));
        assertEquals("RECHECK_REQUIRED",db.queryForObject("SELECT state FROM bda_section_data_state WHERE document_id=? AND section_id=?",String.class,document,section(".METHOD_SUMMARY").get("section_id")));
        assertEquals("CONFIRMED",db.queryForObject("SELECT state FROM bda_section_data_state WHERE document_id=? AND section_id=?",String.class,document,section(".RECORDS").get("section_id")));
    }
    @Test void sameValueIsNoOpAndStaleRevisionIsRejected(){
        var f=value("document.purpose","VALUE","Original purpose");long rev=Long.parseLong(f.get("revision"));int count=db.queryForObject("SELECT COUNT(*) FROM bda_audit_change",Integer.class);automation.saveValue("editor",document,blockFor("document.purpose"),f);assertEquals(count,db.queryForObject("SELECT COUNT(*) FROM bda_audit_change",Integer.class));
        f.put("value","Changed purpose");automation.saveValue("editor",document,blockFor("document.purpose"),f);assertEquals(rev+1,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document));assertEquals(409,assertThrows(ResponseStatusException.class,()->automation.saveValue("editor",document,blockFor("document.purpose"),f)).getStatusCode().value());
    }
    @Test void unsetNaAndLiteralValueAreNotCollapsed(){
        String field="records.retention_note",block=blockFor(field);var f=value(field,"NOT_APPLICABLE","");assertThrows(ResponseStatusException.class,()->automation.saveValue("editor",document,block,f));f.put("naReason","합성 해당 없음 근거");automation.saveValue("editor",document,block,f);assertEquals("NOT_APPLICABLE",db.queryForObject("SELECT value_state FROM bda_study_field WHERE document_id=? AND field_key=?",String.class,document,field));
        automation.saveValue("editor",document,block,value(field,"VALUE","N/A"));assertEquals("VALUE",db.queryForObject("SELECT value_state FROM bda_study_field WHERE document_id=? AND field_key=?",String.class,document,field));
        automation.saveValue("editor",document,block,value(field,"UNSET",""));assertEquals("UNSET",db.queryForObject("SELECT value_state FROM bda_study_field WHERE document_id=? AND field_key=?",String.class,document,field));
        var forbidden=value("document.purpose","NOT_APPLICABLE","");forbidden.put("naReason","근거");assertThrows(ResponseStatusException.class,()->automation.saveValue("editor",document,blockFor("document.purpose"),forbidden));
    }
    @Test void decimalUnitGovernanceAndDataConfirmationAreIndependentOfApproval(){
        var f=value("records.retention_duration","VALUE","12.50");f.put("unitCode","h");automation.saveValue("editor",document,blockFor("records.retention_duration"),f);
        String section=(String)section(".RECORDS").get("section_id");var confirm=Map.of("revision",db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document).toString(),"reason","입력 검토");assertThrows(ResponseStatusException.class,()->automation.confirmSection("editor",document,section,confirm));
        f=value("records.retention_note","NOT_APPLICABLE","");f.put("naReason","합성 근거");automation.saveValue("editor",document,blockFor("records.retention_note"),f);db.update("UPDATE bda_unit SET approval_status='APPROVED' WHERE unit_code='h'");
        automation.confirmSection("editor",document,section,Map.of("revision",db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document).toString(),"reason","입력만 확인"));assertEquals("DRAFT",documents.document("editor",document).get("status"));
        var bad=value("records.retention_duration","VALUE","N/A");bad.put("unitCode","h");assertThrows(ResponseStatusException.class,()->automation.saveValue("editor",document,blockFor("records.retention_duration"),bad));
    }
    @Test void unitChangesInvalidateOnlyRelatedSectionsAndKeepSnapshots(){
        var f=value("records.retention_duration","VALUE","1");f.put("unitCode","h");automation.saveValue("editor",document,blockFor("records.retention_duration"),f);confirmedStates();long rev=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);String snap=documents.snapshot("editor",document,rev,"입력 기준"),frozen=documents.mappingSnapshotJson("editor",document,snap);
        String item=db.queryForObject("SELECT item_id FROM bda_analysis_code_item_revision WHERE item_revision_id=(SELECT analysis_item_revision_id FROM bda_unit WHERE unit_code='h')",String.class);var unitForm=new HashMap<>(Map.of("itemId",item,"unitCode","h","labelKo","시간 표시 변경","labelEn","hour","dimension","TIME","symbol","hr","baseFactor","3600","sortOrder","30","active","true","revision","1"));unitForm.put("reason","단위 표시 개정");unitForm.put("impactConfirmed","true");unitForm.put("expectedAffectedStudies","1");analysisUnits.save("admin",unitForm);
        assertEquals("RECHECK_REQUIRED",db.queryForObject("SELECT state FROM bda_section_data_state WHERE document_id=? AND section_id=?",String.class,document,section(".RECORDS").get("section_id")));assertEquals("CONFIRMED",db.queryForObject("SELECT state FROM bda_section_data_state WHERE document_id=? AND section_id=?",String.class,document,section(".SCOPE.COVER").get("section_id")));assertEquals(frozen,documents.mappingSnapshotJson("editor",document,snap));
    }
    @Test void displayNumberChangesDoNotRekeyOrReconnectData(){
        var s=section(".PURPOSE");String id=(String)s.get("section_id"),key=(String)s.get("section_key"),block=blockFor("document.purpose");automation.saveSection("manager",template,id,Map.of("displayNumber","7.4","title",(String)s.get("title"),"revision",s.get("row_revision").toString(),"reason","표시 번호 개정"));
        assertEquals(key,db.queryForObject("SELECT section_key FROM bda_template_section WHERE section_id=?",String.class,id));assertEquals(block,blockFor("document.purpose"));assertEquals("Original purpose",documents.payload("editor",document).get("purpose"));
        assertTrue(automation.changes("editor",document).stream().anyMatch(c->c.get("action").equals("SECTION_METADATA_CHANGE")));
    }
    @Test void duplicateNumberingIsReportedWithoutChangingStableKeys(){
        var summary=section(".METHOD_SUMMARY");String key=(String)summary.get("section_key");String number=(String)section(".OVERVIEW").get("display_number");db.update("UPDATE bda_template_section SET display_number=? WHERE section_id=?",number,summary.get("section_id"));
        var candidate=automation.sections("admin",template,"").stream().filter(s->s.get("section_id").equals(summary.get("section_id"))).findFirst().orElseThrow();assertEquals(1,candidate.get("error_count"));assertFalse(candidate.get("structure_issue").toString().isBlank());assertEquals(key,candidate.get("section_key"));
        assertThrows(ResponseStatusException.class,()->automation.confirmSection("editor",document,(String)summary.get("section_id"),Map.of("revision",db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document).toString(),"reason","번호 충돌 확인")));
    }
    @Test void dependencyCyclesAndDuplicateAnchorsAreRejected(){
        automation.dependency("manager",template,Map.of("source","method.summary","target","document.validation_scope","reason","추이 영향"));assertTrue(impact.reachable(template,"method.analyte_display_name").contains("document.validation_scope"));
        assertThrows(ResponseStatusException.class,()->automation.dependency("manager",template,Map.of("source","document.validation_scope","target","method.analyte_display_name","reason","순환 금지")));
        var f=Map.of("fieldKey","document.purpose","locatorType","SDT_TAG","locator","MVP_PURPOSE","reason","앵커 후보");automation.saveBinding("manager",template,blockFor("document.purpose"),f);assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,blockFor("document.purpose"),f));
        assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,blockFor("document.purpose"),Map.of("fieldKey","document.purpose","locatorType","BOOKMARK","locator","_Toc123","reason","자동 키 금지")));
    }
    @Test void sharedStudySourceChangeHasOneChangeAndMultipleDocumentImpacts(){
        String second=documents.saveDocument("editor",study,documentForm(template,2));int before=db.queryForObject("SELECT COUNT(*) FROM bda_audit_change WHERE field_key='study.title'",Integer.class);var f=studyForm();f.put("studyId",study);f.put("revision","0");f.put("title","새 공통 과제명");documents.saveStudy("editor",f);
        assertEquals(before+1,db.queryForObject("SELECT COUNT(*) FROM bda_audit_change WHERE field_key='study.title'",Integer.class));String change=db.queryForObject("SELECT c.change_id FROM bda_audit_change c WHERE c.field_key='study.title' AND c.study_id=? ORDER BY c.occurred_at DESC LIMIT 1",String.class,study);
        assertEquals(2,db.queryForObject("SELECT COUNT(DISTINCT document_id) FROM bda_audit_document_impact WHERE change_id=?",Integer.class,change));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE field_key='study.title'",Integer.class));
    }
    @Test void changedSharedContextRejectsConfirmationFromAnOldForm(){
        long oldRevision=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);var f=studyForm();f.put("studyId",study);f.put("revision","0");f.put("title","새 공통 정보");documents.saveStudy("editor",f);
        var oldForm=Map.of("revision",String.valueOf(oldRevision),"reason","이전 화면 확인");assertEquals(409,assertThrows(ResponseStatusException.class,()->automation.confirmSection("editor",document,(String)section(".PURPOSE").get("section_id"),oldForm)).getStatusCode().value());
        assertEquals(1,db.queryForObject("SELECT COUNT(DISTINCT request_id) FROM bda_audit_change WHERE study_id=? AND field_key='study.title' AND after_json LIKE '%새 공통 정보%'",Integer.class,study));
    }
    @Test void approvedVersionStateAndHistoricalSnapshotsAreNotMutated(){
        confirmedStates();long revision=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);String snapshot=documents.snapshot("editor",document,revision,"과거 기준");String frozen=documents.snapshotJson("editor",document,snapshot);// Since V51 APPROVED needs an approval record (DocumentApprovalTest covers that path); REVIEW is the same "past DRAFT" state for this check.
        db.update("UPDATE bda_study_document SET status='REVIEW' WHERE document_id=?",document);
        var f=studyForm();f.put("studyId",study);f.put("revision","0");f.put("title","후속 과제 정보");documents.saveStudy("editor",f);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_section_data_state WHERE document_id=? AND state<>'CONFIRMED'",Integer.class,document));assertEquals(revision,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document));assertEquals(frozen,documents.snapshotJson("editor",document,snapshot));
    }
    @Test void featureFlagBlocksNewWritesAndKeepsOriginals(){
        var disabled=new DocumentAutomationService(db,foundation,documents,catalog,impact,audit,null,false);assertEquals(404,assertThrows(ResponseStatusException.class,()->disabled.templates("admin")).getStatusCode().value());assertThrows(ResponseStatusException.class,()->disabled.saveValue("editor",document,blockFor("document.purpose"),value("document.purpose","VALUE","Blocked")));assertArrayEquals(docx("023_05",false,"_TocA"),templates.original(template));
    }
    @Test void auditFailureRollsBackValueRevisionAndImpact(){
        confirmedStates();int events=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);long rev=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);
        db.execute("ALTER TABLE bda_audit_change ADD CONSTRAINT reject_purpose_change CHECK(after_json NOT LIKE '%Must rollback%')");try{assertThrows(Exception.class,()->automation.saveValue("editor",document,blockFor("document.purpose"),value("document.purpose","VALUE","Must rollback")));}finally{db.execute("ALTER TABLE bda_audit_change DROP CONSTRAINT reject_purpose_change");}
        assertEquals("Original purpose",documents.payload("editor",document).get("purpose"));assertEquals(events,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));assertEquals(rev,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document));assertEquals("CONFIRMED",db.queryForObject("SELECT state FROM bda_section_data_state WHERE document_id=? AND section_id=?",String.class,document,section(".PURPOSE").get("section_id")));
    }
    @Test void permissionsCsrfAndSeparateNavigationArePreserved()throws Exception{
        mvc.perform(get("/admin/document-mappings").param("templateId",template).with(user("readonly"))).andExpect(status().isOk()).andExpect(content().string(containsString("표지 설정(매핑)")));
        mvc.perform(post("/admin/document-mappings/"+template+"/extract").with(user("manager"))).andExpect(status().isForbidden());assertThrows(ResponseStatusException.class,()->automation.linkField("readonly",template,blockFor("document.purpose"),Map.of("fieldKey","study.title","reason","불가")));
        mvc.perform(get("/studies/documents/"+document+"/outline").with(user("other"))).andExpect(status().isForbidden());mvc.perform(get("/admin/document-mappings").with(user("editor"))).andExpect(status().isForbidden());
        var result=mvc.perform(get("/admin/document-mappings").with(user("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(result.indexOf("문서 자동화 관리")<result.indexOf("시스템 관리"));assertTrue(result.contains("문서 매핑"));
        String report=templates.register("admin","METHOD_VALIDATION_REPORT","BPF/ANA/D/024_06",LocalDate.of(2026,4,30),1,"report.docx",docx("024_06",false,"_TocReport"));
        mvc.perform(get("/admin/document-mappings").param("templateId",report).with(user("admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("보고서별 검토"))).andExpect(content().string(not(containsString("action=\"/admin/document-mappings/"+report+"/extract\""))));
    }
    @Test void outlineEditorRendersCoverBlocksWhereUsedAndEscapesValues()throws Exception{
        automation.saveValue("editor",document,blockFor("method.analyte_display_name"),value("method.analyte_display_name","VALUE","<script>unsafe()</script>"));
        mvc.perform(get("/studies/documents/"+document+"/outline").with(user("editor"))).andExpect(status().isOk()).andExpect(content().string(containsString("표지 설정(매핑)"))).andExpect(content().string(containsString("공통 사용처"))).andExpect(content().string(containsString("&lt;script&gt;unsafe()&lt;/script&gt;")));
    }
    @Test void localizedEditorPreservesTechnicalCodesAndSelectedBlockAfterSaving()throws Exception{
        String block=blockFor("document.purpose");var s=section(".PURPOSE");
        String html=mvc.perform(get("/studies/documents/"+document+"/outline").param("sectionId",(String)s.get("section_id")).param("blockId",block).with(user("editor"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("이 문서의 입력값"));assertTrue(html.contains("value=\"UNSET\""));assertTrue(html.contains("value=\"VALUE\""));
        assertTrue(html.contains("data-outline-pane=\"tree\""));assertTrue(html.contains("data-outline-block-select"));
        mvc.perform(get("/studies/documents/"+document+"/outline").with(user("editor"))).andExpect(status().isOk()).andExpect(content().string(containsString("과제 기본정보에서 수정")));
        assertFalse(html.contains(">PARAGRAPH<"));assertFalse(html.contains(">PROPOSED<"));
        mvc.perform(post("/studies/documents/"+document+"/sections/"+s.get("section_id")+"/confirm").with(user("editor")).with(csrf()).param("revision",db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document).toString()).param("blockId",block).param("reason","입력 확인"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/studies/documents/"+document+"/outline?sectionId="+s.get("section_id")+"&blockId="+block+"&saved"));
        assertEquals("DOCUMENT_PAYLOAD",db.queryForObject("SELECT authority_type FROM bda_field_definition WHERE field_key='document.purpose'",String.class));
    }
    @Test void procedureManualAndAllDocumentScreensRenderWithCurrentPermissions()throws Exception{
        mvc.perform(get("/help/documents")).andExpect(status().is3xxRedirection());
        String guide=mvc.perform(get("/help/documents").with(user("editor"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for(String id:List.of("organizations","templates","mappings","word-program","studies","input","snapshot","terms","troubleshooting"))assertTrue(guide.contains("id=\""+id+"\""));
        assertFalse(guide.contains("href=\"/admin/organizations\""));
        for(String path:List.of("/admin/organizations","/admin/document-templates","/admin/document-mappings","/studies","/studies/workspaces/new","/studies/"+study,"/studies/documents/"+document))
            mvc.perform(get(path).with(user("admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("화면별 사용 매뉴얼")));
    }
    @Test void firstMappingSaveIsPerSectionAndModificationsRequireReason()throws Exception{
        var cover=section(".SCOPE.COVER");String coverId=(String)cover.get("section_id"),coverKey=(String)cover.get("section_key");
        String block=(String)automation.blocks("manager",template,coverId,"").get(0).get("block_id");
        assertEquals(true,automation.sections("manager",template,"").stream().filter(s->s.get("section_id").equals(coverId)).findFirst().orElseThrow().get("first_mapping_save"));
        String html=mvc.perform(get("/admin/document-mappings").param("templateId",template).param("sectionId",coverId).with(user("manager"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int start=html.indexOf("action=\"/admin/document-mappings/"+template+"/blocks/"+block+"/fields\"");String form=html.substring(start,html.indexOf("</form>",start));
        assertTrue(form.contains("type=\"hidden\" name=\"reason\" value=\"신규저장\""));assertFalse(form.contains("연결 변경 사유"));
        automation.linkField("manager",template,block,Map.of("fieldKey","records.retention_note","reason","client override ignored"));
        assertEquals("신규저장",db.queryForObject("SELECT e.reason FROM ba_audit_events e JOIN bda_audit_change c ON c.event_id=e.event_id WHERE c.template_id=? AND c.section_key=? AND e.action='SHARED_FIELD_LINK'",String.class,template,coverKey));
        int links=db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=?",Integer.class,block);
        assertThrows(ResponseStatusException.class,()->automation.linkField("manager",template,block,Map.of("fieldKey","records.retention_duration")));
        assertEquals(links,db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=?",Integer.class,block));
        automation.linkField("manager",template,block,Map.of("fieldKey","records.retention_duration","reason","보관기간 표시 추가"));
        assertEquals("신규저장",((Map<?,?>)automation.sectionAudit("readonly",template,coverId,1).get("registration")).get("reason"));
        var purpose=section(".PURPOSE");assertEquals(true,automation.sections("manager",template,"").stream().filter(s->s.get("section_id").equals(purpose.get("section_id"))).findFirst().orElseThrow().get("first_mapping_save"));
        automation.saveBinding("manager",template,blockFor("document.purpose"),Map.of("fieldKey","document.purpose","locatorType","SDT_TAG","locator","MVP_FIRST_PURPOSE"));
        assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,blockFor("document.purpose"),Map.of("fieldKey","document.purpose","locatorType","SDT_TAG","locator","MVP_SECOND_PURPOSE")));
        mvc.perform(get("/admin/document-mappings").param("templateId",template).param("sectionId",coverId).with(user("manager"))).andExpect(status().isOk()).andExpect(content().string(containsString("연결 변경 사유")));
    }
    @Test void sectionAuditIsReadOnlyScopedPaginatedAndEscaped()throws Exception{
        var s=section(".SCOPE.COVER");String id=(String)s.get("section_id");long revision=((Number)s.get("row_revision")).longValue();
        for(int i=0;i<23;i++)automation.saveSection("manager",template,id,Map.of("revision",String.valueOf(revision+i),"displayNumber","","title",(String)s.get("title"),"reason",i==22?"<script>auditUnsafe()</script>":"표지 변경 "+i));
        var found=automation.sectionAudit("readonly",template,id,1);assertEquals(24L,found.get("total"));assertEquals(20,((List<?>)found.get("rows")).size());assertEquals(2,automation.sectionAudit("readonly",template,id,999).get("page"));
        automation.saveValue("editor",document,blockFor("document.purpose"),value("document.purpose","VALUE","project-secret-not-for-mapping-audit"));
        String first=mvc.perform(get("/admin/document-mappings/"+template+"/sections/"+id+"/audit").with(user("readonly"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String second=mvc.perform(get("/admin/document-mappings/"+template+"/sections/"+id+"/audit").param("page","2").with(user("readonly"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue((first+second).contains("&lt;script&gt;auditUnsafe()&lt;/script&gt;"));assertFalse((first+second).contains("<script>auditUnsafe()"));assertFalse((first+second).contains("project-secret"));assertTrue(first.contains("신규저장"));assertTrue((first+second).contains("원본 목차 일괄 등록"));
        var registration=(Map<?,?>)found.get("registration");assertEquals("manager",registration.get("actor_id"));assertTrue(registration.get("display_time").toString().matches("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}"));
        mvc.perform(get("/admin/document-mappings/"+template+"/sections/"+id+"/audit").with(user("editor"))).andExpect(status().isForbidden());
        String otherTemplate=templates.register("admin","SAMPLE_ANALYSIS_PROTOCOL","BPF/ANA/D/031_05",LocalDate.of(2026,4,30),1,"sap.docx",docx("031_05",false,"_TocOther"));
        mvc.perform(get("/admin/document-mappings/"+otherTemplate+"/sections/"+id+"/audit").with(user("admin"))).andExpect(status().isNotFound());
    }
    @Test void referenceMappingImportIsAdditiveIdempotentAndAtomic(@org.junit.jupiter.api.io.TempDir java.nio.file.Path folder)throws Exception{
        var importer=new ReferenceMappingImporter(db,new org.springframework.jdbc.datasource.DataSourceTransactionManager(db.getDataSource()));
        byte[] original=templates.original(template),proof="synthetic reference only".getBytes(StandardCharsets.UTF_8);var file=folder.resolve("proof.txt");java.nio.file.Files.write(file,proof);
        String block=blockFor("document.purpose"),locator=db.queryForObject("SELECT source_locator FROM bda_template_block WHERE block_id=?",String.class,block);int body=Integer.parseInt(locator.substring(locator.lastIndexOf('/')+1));
        var plan=new LinkedHashMap<String,Object>();plan.put("schemaVersion",1);plan.put("profile","REFERENCE_FIXTURE");plan.put("templateHash",DocxInspector.hash(original));
        plan.put("sources",List.of(Map.of("key","template","sha256",DocxInspector.hash(original),"bytes",original.length,"name","template.docx","path",folder.resolve("already-stored.docx").toString(),"role","TEMPLATE"),Map.of("key","example","sha256",DocxInspector.hash(proof),"bytes",proof.length,"name","proof.txt","path",file.toString(),"role","COMPLETED_EXAMPLE")));
        plan.put("fields",List.of(Map.of("key","document.purpose","label","분석 목적","type","TEXT","authority","DOCUMENT_PAYLOAD","path","purpose")));
        plan.put("mappings",List.of(Map.of("field","document.purpose","kind","SCALAR","condition","ALWAYS","target",Map.of("part","word/document.xml","body",body),"evidence",List.of(Map.of("source","example","locator","page/1","value","reference value must not be imported","state","REFERENCE_ONLY","note","합성 근거")))));plan.put("issues",List.of(Map.of("code","CONFLICT_FIXTURE","status","OPEN")));
        var mapper=new tools.jackson.databind.json.JsonMapper();String manifest=mapper.writeValueAsString(plan);assertEquals(false,importer.run("admin",manifest,false).get("applied"));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_mapping_batch",Integer.class));
        confirmedStates();assertEquals(true,importer.run("admin",manifest,true).get("applied"));assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM bda_mapping_evidence",Integer.class));
        assertEquals("Original purpose",documents.payload("editor",document).get("purpose"));assertArrayEquals(original,templates.original(template));long rev=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);
        String snapshot=documents.snapshot("editor",document,rev,"입력 기준");assertTrue(documents.mappingSnapshotJson("editor",document,snapshot).contains("reference value must not be imported"));
        assertEquals(true,importer.run("admin",manifest,true).get("idempotent"));assertEquals(rev,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document));
        assertThrows(IllegalArgumentException.class,()->importer.run("readonly",manifest,true));
        plan.put("profile","ROLLBACK_REFERENCE");db.execute("ALTER TABLE bda_audit_change ADD CONSTRAINT reject_reference_import CHECK(after_json NOT LIKE '%ROLLBACK_REFERENCE%')");
        try{assertThrows(Exception.class,()->importer.run("admin",mapper.writeValueAsString(plan),true));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_mapping_batch",Integer.class));assertEquals(rev,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document));}
        finally{db.execute("ALTER TABLE bda_audit_change DROP CONSTRAINT reject_reference_import");}
    }
    @Test void fieldChoicesShowActualSourceScreensAndDisambiguateDuplicateNames()throws Exception{
        var fields=automation.definitions();var byKey=fields.stream().collect(java.util.stream.Collectors.toMap(f->f.get("field_key"),f->f));
        assertEquals("과제·계획서 > 과제 식별정보 > 과제번호 (Study No.)",byKey.get("study.study_no").get("display_path"));
        assertTrue(byKey.get("study.analysis_start").get("display_path").toString().contains("분석 일정"));assertTrue(byKey.get("person.analysis_lead").get("display_path").toString().contains("기관·과제 담당자"));assertTrue(byKey.get("facility.name_ko").get("source_help").toString().contains("선택한 시점"));
        for(String key:List.of("test.duplicate1","test.duplicate2"))db.update("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,field_definition_id,immutable_allocation_key) VALUES(?,'같은 이름','TEXT','STUDY_FIELD','',?,?)",key,StableFieldIdentity.id(key),StableFieldIdentity.allocation(key));
        var duplicate=automation.definitions().stream().filter(f->f.get("label").equals("같은 이름")).toList();assertEquals(2,duplicate.size());assertNotEquals(duplicate.get(0).get("display_path"),duplicate.get(1).get("display_path"));
        mvc.perform(get("/admin/document-mappings").param("templateId",template).param("sectionId",section(".PURPOSE").get("section_id").toString()).with(user("manager"))).andExpect(status().isOk()).andExpect(content().string(containsString("data-field-search"))).andExpect(content().string(containsString("과제 식별정보 &gt; 과제번호 (Study No.)")));
    }
    @Test void coverageCountsDistinctPhysicalBlocksAndIncludesChildrenUnderAnEmptyParent(){
        var overview=db.queryForMap("SELECT section_id FROM bda_template_section WHERE template_id=? AND title='개요'",template);var refs=db.queryForMap("SELECT section_id FROM bda_template_section WHERE template_id=? AND title='References'",template);
        db.update("UPDATE bda_template_section SET parent_id=? WHERE section_id=?",overview.get("section_id"),refs.get("section_id"));
        automation.linkField("manager",template,blockFor("document.purpose"),Map.of("fieldKey","study.title"));
        var rows=automation.sections("manager",template,"");var parent=rows.stream().filter(s->s.get("section_id").equals(overview.get("section_id"))).findFirst().orElseThrow();
        assertEquals(1L,((Number)parent.get("linked_blocks")).longValue());assertEquals(3,((Number)parent.get("total_blocks")).intValue());assertEquals(true,parent.get("includes_children"));
        var purpose=rows.stream().filter(s->s.get("section_key").toString().endsWith(".PURPOSE")).findFirst().orElseThrow();assertEquals(1L,((Number)purpose.get("linked_blocks")).longValue());assertEquals(1,((Number)purpose.get("total_blocks")).intValue());
        var all=automation.overview("manager",template,"");assertEquals(db.queryForObject("SELECT COUNT(*) FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND b.source_locator<>''",Integer.class,template),all.get("total_blocks"));
    }
    @Test void contentPolicyIsAuditedVersionedAndCannotHideLinkedData()throws Exception{
        String block=db.queryForObject("SELECT b.block_id FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND s.title='References' ORDER BY b.sort_order LIMIT 1",String.class,template);
        String snap=documents.snapshot("editor",document,((Number)documents.document("editor",document).get("draft_revision")).longValue(),""),frozen=documents.mappingSnapshotJson("editor",document,snap);
        automation.saveContentPolicy("manager",template,block,Map.of("contentPolicy","FIXED","revision","0"));
        assertEquals("신규저장",db.queryForObject("SELECT e.reason FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.block_key=(SELECT block_key FROM bda_template_block WHERE block_id=?) AND e.action='BLOCK_CONTENT_POLICY'",String.class,block));
        assertThrows(ResponseStatusException.class,()->automation.linkField("manager",template,block,Map.of("fieldKey","study.title","reason","고정 위장 금지")));
        assertThrows(ResponseStatusException.class,()->automation.saveContentPolicy("manager",template,block,Map.of("contentPolicy","INPUT","revision","1")));
        automation.saveContentPolicy("manager",template,block,Map.of("contentPolicy","INPUT","revision","1","reason","과제별 입력 필요"));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->automation.saveContentPolicy("manager",template,block,Map.of("contentPolicy","MIXED","revision","1","reason","오래된 화면"))).getStatusCode().value());
        assertThrows(ResponseStatusException.class,()->automation.saveContentPolicy("manager",template,blockFor("document.purpose"),Map.of("contentPolicy","FIXED","revision","0")));
        assertEquals(frozen,documents.mappingSnapshotJson("editor",document,snap));assertEquals("DRAFT",documents.document("editor",document).get("status"));
        String sectionId=db.queryForObject("SELECT section_id FROM bda_template_block WHERE block_id=?",String.class,block);
        mvc.perform(get("/admin/document-mappings").param("templateId",template).param("sectionId",sectionId).param("blockId",block).with(user("manager"))).andExpect(status().isOk()).andExpect(content().string(containsString("고정·선택·입력 여부 지정"))).andExpect(content().string(containsString("전체 문단·표 점검")));
        mvc.perform(post("/admin/document-mappings/"+template+"/blocks/"+block+"/content-policy").with(user("manager"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/document-mappings/"+template+"/blocks/"+block+"/content-policy").with(user("readonly")).with(csrf()).param("contentPolicy","INPUT").param("revision","2")).andExpect(status().isForbidden());
    }
    @Test void contentPolicyAuditFailureRollsBackPolicyAndRevisions(){
        String block=blockFor("document.purpose");automation.saveContentPolicy("manager",template,block,Map.of("contentPolicy","MIXED","revision","0"));long templateRevision=((Number)automation.template("manager",template).get("outline_revision")).longValue(),draft=((Number)documents.document("editor",document).get("draft_revision")).longValue();
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_policy_audit CHECK(reason <> 'reject content policy')");
        try{assertThrows(Exception.class,()->automation.saveContentPolicy("manager",template,block,Map.of("contentPolicy","INPUT","revision","1","reason","reject content policy")));assertEquals("MIXED",db.queryForObject("SELECT content_policy FROM bda_template_block WHERE block_id=?",String.class,block));assertEquals(templateRevision,((Number)automation.template("manager",template).get("outline_revision")).longValue());assertEquals(draft,((Number)documents.document("editor",document).get("draft_revision")).longValue());}finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_policy_audit");}
    }
    @Test void originalPositionPreviewValidatesParagraphAndTableAndKeepsTheOriginal()throws Exception{
        String block=blockFor("document.purpose");byte[] original=templates.original(template);var form=new HashMap<>(Map.of("fieldKey","document.purpose","locatorType","ORIGINAL_POSITION","targetText","목적"));
        automation.saveBinding("manager",template,block,form);var preview=automation.positionPreview("manager",template,block,"");assertEquals(true,preview.get("available"));
        @SuppressWarnings("unchecked") var bindings=(List<Map<String,Object>>)preview.get("bindings");assertEquals(true,bindings.get(0).get("preview_matched"));assertTrue(bindings.get(0).get("preview_message").toString().contains("목적"));
        assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,block,form));form.put("targetText","존재하지 않는 문구");assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,block,form));
        String table=db.queryForObject("SELECT b.block_id FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND b.block_type='TABLE' LIMIT 1",String.class,template);automation.linkField("manager",template,table,Map.of("fieldKey","study.study_no"));
        var tableForm=new HashMap<>(Map.of("fieldKey","study.study_no","locatorType","ORIGINAL_POSITION","targetRow","1","targetCell","1","targetText","nested cell","reason","중첩 표가 포함된 셀 위치"));automation.saveBinding("manager",template,table,tableForm);
        var tablePreview=automation.positionPreview("manager",template,table,"");assertEquals(true,tablePreview.get("table"));@SuppressWarnings("unchecked") var positions=(List<Map<String,Object>>)tablePreview.get("bindings");assertEquals(true,positions.get(0).get("preview_matched"));
        tableForm.put("targetRow","999");assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,table,tableForm));assertThrows(ResponseStatusException.class,()->automation.positionPreview("readonly",template,table,document));
        assertArrayEquals(original,templates.original(template));
        String sectionId=db.queryForObject("SELECT section_id FROM bda_template_block WHERE block_id=?",String.class,table);
        mvc.perform(get("/admin/document-mappings").param("templateId",template).param("sectionId",sectionId).param("blockId",table).with(user("manager"))).andExpect(status().isOk()).andExpect(content().string(containsString("data-select-cell"))).andExpect(content().string(containsString("[과제번호 (Study No.)]"))).andExpect(content().string(containsString("Word의 고유 이름은 무엇인가요?")));
    }
    @Test void repeatTablePreviewCoversTheDataRegionAndSupportsAnEmptyRecordArea(){
        String table=db.queryForObject("SELECT b.block_id FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND b.block_type='TABLE' LIMIT 1",String.class,template);var block=db.queryForMap("SELECT * FROM bda_template_block WHERE block_id=?",table);
        String id=UUID.randomUUID().toString();String target=new tools.jackson.databind.json.JsonMapper().writeValueAsString(Map.of("source",block.get("source_locator"),"headerRows",0));
        db.update("INSERT INTO bda_template_binding(binding_id,template_id,binding_key,target_scope,target_locator_type,target_locator,entity_path,binding_type,section_id,block_id,field_key) VALUES(?,?,'REF_TEST_WHOLE','BODY','TABLE_ANCHOR',?,'study.title','REPEAT_ROW',?,?,'study.title')",id,template,target,block.get("section_id"),table);
        var preview=automation.positionPreview("manager",template,table,"");@SuppressWarnings("unchecked") var bindings=(List<Map<String,Object>>)preview.get("bindings");assertEquals(true,bindings.get(0).get("preview_matched"));assertTrue(bindings.get(0).get("preview_message").toString().contains("반복 영역"));
        @SuppressWarnings("unchecked") var rows=(List<List<Map<String,Object>>>)preview.get("rows");@SuppressWarnings("unchecked") var markers=(List<Map<String,Object>>)rows.get(0).get(0).get("markers");assertEquals(id,markers.get(0).get("id"));assertEquals(true,markers.get(0).get("show_label"));
        db.update("UPDATE bda_template_binding SET target_locator=? WHERE binding_id=?",new tools.jackson.databind.json.JsonMapper().writeValueAsString(Map.of("source",block.get("source_locator"),"headerRows",1)),id);
        preview=automation.positionPreview("manager",template,table,"");@SuppressWarnings("unchecked") var empty=(List<Map<String,Object>>)preview.get("bindings");assertEquals(true,empty.get(0).get("preview_matched"));
    }
    @Test void referencePreviewKeepsImportCaseRulesWhileInteractiveTokensRequireAnExactMatch(){
        String block=db.queryForObject("SELECT b.block_id FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND s.section_key='MVP.SEC.METHOD_SUMMARY' AND b.block_type='PARAGRAPH' LIMIT 1",String.class,template);var row=db.queryForMap("SELECT * FROM bda_template_block WHERE block_id=?",block);
        String target=new tools.jackson.databind.json.JsonMapper().writeValueAsString(Map.of("source",row.get("source_locator"),"token","analyte"));
        db.update("INSERT INTO bda_template_binding(binding_id,template_id,binding_key,target_scope,target_locator_type,target_locator,entity_path,binding_type,format_code,section_id,block_id,field_key) VALUES(?,?,'REF_TEST_CASE','BODY','TEXT_ANCHOR',?,'method.analyte_display_name','SCALAR','SOURCE_REFERENCE_V1',?,?,'method.analyte_display_name')",UUID.randomUUID().toString(),template,target,row.get("section_id"),block);
        var preview=automation.positionPreview("manager",template,block,"");@SuppressWarnings("unchecked") var bindings=(List<Map<String,Object>>)preview.get("bindings");assertEquals(true,bindings.get(0).get("preview_matched"));
        @SuppressWarnings("unchecked") var paragraph=(Map<String,Object>)preview.get("paragraph");@SuppressWarnings("unchecked") var markers=(List<Map<String,Object>>)paragraph.get("markers");assertEquals("Analyte",markers.get(0).get("token"));
        assertThrows(ResponseStatusException.class,()->automation.saveBinding("manager",template,block,Map.of("fieldKey","method.analyte_display_name","locatorType","ORIGINAL_POSITION","targetText","analyte")));
    }
    static byte[] docx(String form,boolean attachments,String bookmark){
        String w="http://schemas.openxmlformats.org/wordprocessingml/2006/main";
        String body="<w:document xmlns:w='"+w+"'><w:body><w:p><w:r><w:t>Cover Study No. Protocol No. Analyte</w:t></w:r></w:p>"+heading("서명",0,1)+paragraph("서명 문단")+heading("개요",0,1)+heading("밸리데이션 목적",1,2)+paragraph("목적 문단")+heading("분석법밸리데이션 분석방법",0,1)+paragraph("Analyte method summary")+"<w:tbl><w:tr><w:tc>"+paragraph("merged header")+"<w:tbl><w:tr><w:tc>"+paragraph("nested cell")+"</w:tc></w:tr></w:tbl></w:tc></w:tr></w:tbl>"+heading("기록",0,1)+paragraph("Records")+heading("References",0,1)+paragraph("References")+(attachments?heading("첨부자료",0,1)+paragraph("Attachments"):"")+"<w:p><w:bookmarkStart w:id='1' w:name='"+bookmark+"'/><w:r><w:t>BPF/ANA/D/"+form+" 2026/04/30</w:t></w:r><w:bookmarkEnd w:id='1'/></w:p><w:sectPr/></w:body></w:document>";
        var parts=new TreeMap<String,String>();parts.put("[Content_Types].xml","<Types><Override ContentType='application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml'/></Types>");parts.put("_rels/.rels","<Relationships/>");parts.put("word/document.xml",body);parts.put("word/styles.xml","<w:styles xmlns:w='"+w+"'><w:style w:styleId='list'><w:name w:val='List Paragraph'/></w:style></w:styles>");parts.put("word/header1.xml","<w:hdr xmlns:w='"+w+"'>"+paragraph("Protocol No. Analyte")+"</w:hdr>");parts.put("word/footer1.xml","<w:ftr xmlns:w='"+w+"'>"+paragraph("BPF/ANA/D/"+form+" 2026/04/30")+"</w:ftr>");
        parts.put("word/numbering.xml","<w:numbering xmlns:w='"+w+"'><w:abstractNum w:abstractNumId='1'><w:lvl w:ilvl='0'><w:start w:val='1'/><w:numFmt w:val='decimal'/><w:lvlText w:val='%1.'/></w:lvl></w:abstractNum><w:num w:numId='1'><w:abstractNumId w:val='1'/></w:num><w:num w:numId='2'><w:abstractNumId w:val='1'/></w:num></w:numbering>");
        try{var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){for(var p:parts.entrySet()){var e=new ZipEntry(p.getKey());e.setTime(0);zip.putNextEntry(e);zip.write(p.getValue().getBytes(StandardCharsets.UTF_8));zip.closeEntry();}}return out.toByteArray();}catch(Exception e){throw new RuntimeException(e);}
    }
    static String heading(String text,int outline,int num){return "<w:p><w:pPr><w:pStyle w:val='list'/><w:outlineLvl w:val='"+outline+"'/><w:numPr><w:ilvl w:val='0'/><w:numId w:val='"+num+"'/></w:numPr></w:pPr><w:r><w:t>"+text+"</w:t></w:r></w:p>";}
    static String paragraph(String text){return "<w:p><w:r><w:t>"+text+"</w:t></w:r></w:p>";}
}

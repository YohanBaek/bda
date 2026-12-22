package com.ibc.bda;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.ibc.bda.document.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** G3: the real baseline Word, fully confirmed and compiled, filled from one synthetic study snapshot. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:g3_render;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=g3-render-test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class TemplateG3RenderTest {

    static final String URL = "jdbc:h2:mem:g3_render;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    @Autowired DocumentService docs;
    @Autowired ProjectRegistry projects;
    @Autowired AnalysisCodeManagementService codes;
    @Autowired StudyCollections collections;
    @Autowired ResourceCatalog masters;
    @Autowired DocumentResources resources;
    @Autowired DocumentCollectionRecovery recovery;
    @Autowired AnalysisUnitService units;
    @Autowired TemplateMappingReviewService reviews;
    @Autowired TemplateV071OutputService outputs;
    @Autowired TemplateV071Service templateContract;
    @Autowired TemplateV071Inventory inventory;
    @Autowired MappingSnapshotCatalog mappingSnapshots;
    @Autowired org.springframework.transaction.support.TransactionTemplate transaction;

    String document;

    private Map<String,String> scheduleFixture(String project){
        var form=new HashMap<>((Map<String,String>)projects.editor("author",project,Map.of()).get("form"));
        var dates=Map.of("ANALYSIS_START","2026-12-01","EXPERIMENT_START","2026-12-02","EXPERIMENT_END","2026-12-14","ANALYSIS_END","2026-12-15");
        dates.forEach((code,date)->{form.put("schedule_"+code+"_plannedDate",date);form.put("schedule_"+code+"_plannedStatus","VALUE");});
        form.putAll(Map.of("schedule_ANALYSIS_START_actualDate","2026-12-03","schedule_ANALYSIS_START_actualStatus","VALUE","schedule_ANALYSIS_START_actualReason","합성 실제일 차이","reason","일정 검증"));projects.save("author",project,form);return dates;
    }
    private void datesMatch(Map<String,Object> input,Map<String,String> expected){
        var project=(Map<?,?>)input.get("project");var operations=(Map<?,?>)project.get("operations");
        for(var raw:(List<?>)operations.get("schedule")){var row=(Map<?,?>)raw;assertEquals(expected.get(row.get("schedule_code")),row.get("planned_date"));}
    }
    @Test void koreaScheduleCalendarDatesMatchTheWritingScreenAndDownloadedDocxAcrossJson()throws Exception{
        String path=System.getenv("BDA_TEST_TEMPLATE");assumeTrue(path!=null&&!path.isBlank());var prior=TimeZone.getDefault();
        try{
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
            var flyway=Flyway.configure().dataSource(URL,"sa","g3-render-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();users();byte[] original=Files.readAllBytes(Path.of(path));
            String template=upload(original);confirmAndCompile(template,original);String study=project(),project=db.queryForObject("SELECT project17_id FROM bda_study WHERE study_id=?",String.class,study);var expected=scheduleFixture(project);
            document=docs.saveDocument("author",study,Map.of("templateId",template,"protocolNo","SYN-CALENDAR-P","versionNo","01"));
            datesMatch(docs.liveInput("author",document),expected);
            String section=db.queryForObject("SELECT MIN(o.section_key) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND g.field_key='schedule.ANALYSIS_START.planned'",String.class,template);
            String screen=mvc.perform(get("/studies/documents/"+document+"/write").param("section",section).with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            for(String date:expected.values())assertTrue(screen.contains(date),date);
            var downloaded=mvc.perform(post("/studies/documents/"+document+"/write/preview.docx").with(user("author")).with(csrf())).andExpect(status().isOk()).andReturn().getResponse();
            String body=text(downloaded.getContentAsByteArray());for(String date:expected.values())assertTrue(body.contains(date),date);assertFalse(body.contains("2026-11-30"));
            String snapshot=db.queryForObject("SELECT snapshot_id FROM bda_document_snapshot WHERE document_id=?",String.class,document);var json=tools.jackson.databind.json.JsonMapper.builder().build();datesMatch(json.readValue(docs.snapshotJson("author",document,snapshot),Map.class),expected);
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));var roundtrip=json.readValue(json.writeValueAsString(ProjectRegistry.current(db,project)),Map.class);datesMatch(Map.of("project",roundtrip),expected);
        }finally{TimeZone.setDefault(prior);}
    }
    @Test void oldIncorrectDateBaselineIsPreservedAndAdminRepairIsAtomicAndIdempotent()throws Exception{
        String path=System.getenv("BDA_TEST_TEMPLATE");assumeTrue(path!=null&&!path.isBlank());var prior=TimeZone.getDefault();
        try{
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));var flyway=Flyway.configure().dataSource(URL,"sa","g3-render-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();users();byte[] original=Files.readAllBytes(Path.of(path));String template=upload(original),compile=confirmAndCompile(template,original),study=project(),project=db.queryForObject("SELECT project17_id FROM bda_study WHERE study_id=?",String.class,study);var expected=scheduleFixture(project);
            document=docs.saveDocument("author",study,Map.of("templateId",template,"protocolNo","SYN-LEGACY-CALENDAR","versionNo","01"));var json=tools.jackson.databind.json.JsonMapper.builder().build();
            var old=new TreeMap<>(docs.liveInput("author",document));old.put("mappingModel",transaction.execute(s->mappingSnapshots.freeze("admin",template)));var operations=(Map<?,?>)((Map<?,?>)old.get("project")).get("operations");
            for(var raw:(List<?>)operations.get("schedule")){var row=(Map<String,Object>)raw;for(String key:List.of("planned_date","actual_date"))if(row.get(key)!=null)row.put(key,java.time.LocalDate.parse(row.get(key).toString()).minusDays(1).toString());}
            String oldBody=json.writeValueAsString(old),oldId=UUID.randomUUID().toString(),oldHash=DocxInspector.hash(oldBody.getBytes(StandardCharsets.UTF_8));db.update("INSERT INTO bda_document_snapshot(snapshot_id,document_id,draft_revision,payload_schema_version,content_json,sha256,created_by) VALUES(?,?,0,7,?,?,'admin')",oldId,document,oldBody,oldHash);
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->docs.snapshot("author",document,0,""));assertEquals(403,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->docs.refreshPreviewBaseline("author",document,0,"달력 날짜 보완")).getStatusCode().value());
            db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_calendar_refresh CHECK(action<>'DOCUMENT_PREVIEW_BASELINE_REFRESH')");
            try{assertThrows(Exception.class,()->docs.refreshPreviewBaseline("admin",document,0,"달력 날짜 보완"));assertEquals(0,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Integer.class,document));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_document_snapshot WHERE document_id=?",Integer.class,document));}
            finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_calendar_refresh");}
            String fixed=docs.refreshPreviewBaseline("admin",document,0,"날짜 시간대 전송 오류 보완");assertEquals(oldBody,docs.snapshotJson("author",document,oldId));assertEquals(1,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Integer.class,document));datesMatch(json.readValue(docs.snapshotJson("author",document,fixed),Map.class),expected);
            int audit=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);assertEquals(fixed,docs.refreshPreviewBaseline("admin",document,1,"중복 보완 요청"));assertEquals(audit,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
            String oldWord=text(outputs.renderTestOnly("admin",template,compile,document,oldId).content());assertTrue(oldWord.contains("2026-11-30"));String corrected=text(outputs.previewCurrentDraft("author",document).content());for(String date:expected.values())assertTrue(corrected.contains(date));assertFalse(corrected.contains("2026-11-30"));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='DOCUMENT_PREVIEW_BASELINE_REFRESH'",Integer.class));
        }finally{TimeZone.setDefault(prior);}
    }

    @Test void legacyEquipmentSelectionIsRecoveredIntoTheSameRowsUsedByWritingAndWord()throws Exception{
        String path=System.getenv("BDA_TEST_TEMPLATE");assumeTrue(path!=null&&!path.isBlank());byte[] original=Files.readAllBytes(Path.of(path));
        var flyway=Flyway.configure().dataSource(URL,"sa","g3-render-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();users();
        String template=upload(original),compile=confirmAndCompile(template,original),study=project();
        document=docs.saveDocument("author",study,Map.of("templateId",template,"protocolNo","RECOVER-EQUIPMENT-P","versionNo","1"));
        int order=1;for(String name:List.of("LC","MS/MS")){
            String resource=master("RECOVER-E"+order,"EQUIPMENT",name,"","Synthetic Maker",order==1?"LC-40":"TQ5500+(2)",order==1?"Japan":"USA");
            var row=db.queryForMap("SELECT m.current_revision_id,r.content_json,r.content_hash FROM bda_resource m JOIN bda_resource_revision r ON r.resource_revision_id=m.current_revision_id WHERE m.resource_id=?",resource);var data=ResourceData.verified(row.get("content_json"),row.get("content_hash"));String raw=ResourceData.json(ResourceData.project(data,Map.of()));String id=UUID.randomUUID().toString();
            db.update("INSERT INTO bda_document_resource(selection_id,document_id,role_code,slot_key,sort_order,resource_id,resource_revision_id,content_json,content_hash) VALUES(?,?,'EQUIPMENT',?,?,?,?,?,?)",id,document,"EQUIPMENT."+id,order++,resource,row.get("current_revision_id"),raw,DocxInspector.hash(raw.getBytes(StandardCharsets.UTF_8)));
        }
        long before=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);
        String oldSnapshot=docs.snapshot("author",document,before,"");String oldBody=docs.snapshotJson("author",document,oldSnapshot);
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_collection_recovery CHECK(action<>'DOCUMENT_COLLECTION_RECOVERY')");
        try{assertThrows(Exception.class,()->recovery.recover("admin",document,"복구 원자성 검증"));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_resource_use",Integer.class));assertEquals(before,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_collection_recovery");}
        assertEquals(2,recovery.recover("admin",document,"기존 선택 보존 복구").get("recovered"));
        int audits=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);assertEquals(2,recovery.recover("admin",document,"중복 복구 방지").get("unchanged"));assertEquals(audits,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM bda_document_resource WHERE document_id=?",Integer.class,document));assertEquals(oldBody,docs.snapshotJson("author",document,oldSnapshot));
        mvc.perform(get("/studies/documents/"+document+"/resources").param("role","EQUIPMENT").with(user("author")))
            .andExpect(status().is3xxRedirection()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/studies/documents/"+document+"/collections/EQUIPMENT"));
        mvc.perform(get("/studies/documents/"+document+"/collections/EQUIPMENT").with(user("author")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("분석재료·기기·농도 입력")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("문서 포함")));
        String section=db.queryForObject("SELECT MIN(o.section_key) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND g.field_key='collection.equipment.name'",String.class,template);
        String screen=mvc.perform(get("/studies/documents/"+document+"/write").param("section",section).with(user("author"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(screen.contains("1. LC")&&screen.contains("2. MS/MS"));assertTrue(screen.contains("resources?role=EQUIPMENT"));
        long revision=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);String snapshot=docs.snapshot("author",document,revision,"");
        var rendered=outputs.renderTestOnly("admin",template,compile,document,snapshot);String body=text(rendered.content());
        assertTrue(body.contains("LC-40")&&body.contains("TQ5500+(2)")&&body.contains("MS/MS"));assertEquals(2,rowsFor(rendered,"EQUIPMENT"));
    }

    @Test
    void confirmedBaselineIsFilledFromOneSyntheticSnapshot() throws Exception {
        String path = System.getenv("BDA_TEST_TEMPLATE");
        assumeTrue(path != null && !path.isBlank(), "BDA_TEST_TEMPLATE is not set");
        byte[] original = Files.readAllBytes(Path.of(path));
        var flyway = Flyway.configure().dataSource(URL, "sa", "g3-render-test").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        users();
        String template = upload(original);
        String compileId = confirmAndCompile(template, original);
        String study = project();
        document = docs.saveDocument("author", study, Map.of("templateId", template, "protocolNo", "G3-SYN-P001", "versionNo", "0012"));
        reagentsAndEquipment();
        standards();
        writeOnScreen("phase1.stabilizer", Map.of("value", "합성 안정화제 없음"));
        writeOnScreen("phase1.quantification", Map.of("value", "합성 정량 방식"));
        units.save("admin", Map.of("unitCode", "uL", "labelKo", "마이크로리터", "labelEn", "microliter", "dimension", "VOLUME", "symbol", "μL", "baseFactor", "0.000001", "sortOrder", "1", "active", "true"));
        writeOnScreen("phase1.assay_volume", Map.of("value", "50", "unitCode", "uL"));
        calibrationLevels();
        long revision = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
        String snapshot = docs.snapshot("author", document, revision, "");
        var rendered = outputs.renderTestOnly("admin", template, compileId, document, snapshot);
        Path out = Path.of("build", "g3");
        Files.createDirectories(out);
        Files.write(out.resolve("G3_render_TEST_ONLY.docx"), rendered.content());
        Files.writeString(out.resolve("g3-cells.txt"), report(rendered), StandardCharsets.UTF_8);
        String body = text(rendered.content());
        assertTrue(body.contains("0012"), "Word preserves the exact numeric version label");
        assertEquals(0, count(body, "$$"), "no scalar marker remains");
        assertEquals(0, count(body, "{%"), "no repeat marker remains");
        assertTrue(body.contains("G3-SYN-001"), "study number is filled");
        assertTrue(body.contains("합성 분석물질"), "analyte name is filled");
        assertTrue(body.contains("합성시험기관"), "facility name is filled");
        assertTrue(body.contains("Synthetic Test Facility"), "facility English name is filled");
        assertTrue(body.contains("G3-SYN-P001"), "protocol number is filled");
        assertTrue(body.contains("합성 안정화제 없음"), "value typed on the writing screen is filled");
        assertTrue(body.contains("합성 정량 방식"), "second typed value is filled");
        assertTrue(body.contains("SYN-STD-LOT"), "analyte standard lot is filled");
        assertStandardLabels(original,rendered);
        assertTrue(body.contains("합성 시약 A") && body.contains("합성 시약 B") && body.contains("합성 LC"), "reagent and equipment rows are filled");
        assertTrue(body.contains("1 ~ 1000 ng/mL"), "calibration range prints lowest ~ highest with the unit");
        assertTrue(body.contains("Method Validation Protocol DRAFT"), "cover status keeps the DRAFT code");
        assertFalse(body.contains("T00:00:00"), "schedule dates print as calendar dates");
        assertTrue(body.contains("2026-01-05"), "analysis start prints the planned date");
        assertTrue(body.contains("2026-02-20"), "analysis end prints the planned date");
        assertEquals(2, rowsFor(rendered, "REAGENT"));
        assertEquals(1, rowsFor(rendered, "EQUIPMENT"));
        for (var table : rendered.tables()) assertEquals(table.snapshotRows(), table.renderedRows(), table.role());
    }

    private void assertStandardLabels(byte[] original,TemplateV071WordRenderer.Rendered rendered)throws Exception {
        if(new String(AnalysisConditionTest.unzip(original).get("word/document.xml"),StandardCharsets.UTF_8).contains("표준품_Lot라벨")){
            var factory=javax.xml.parsers.DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD,"");factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
            var xml=factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(AnalysisConditionTest.unzip(rendered.content()).get("word/document.xml")));
            var tables=xml.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","tbl");int checked=0;
            for(int i=0;i<tables.getLength();i++){var table=(org.w3c.dom.Element)tables.item(i);String t=table.getTextContent();if(!t.contains("SYN-STD-LOT")&&!t.contains("SYN-ISTD-LOT"))continue;boolean internal=t.contains("SYN-ISTD-LOT");var rows=table.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","tr");
                assertEquals(internal?"Batch No.":"Lot No.",((org.w3c.dom.Element)rows.item(2)).getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","tc").item(0).getTextContent());
                assertEquals(internal?"Assay":"Purity",((org.w3c.dom.Element)rows.item(3)).getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","tc").item(0).getTextContent());checked++;
            }assertEquals(2,checked,"both standard tables print independently selected labels");
            assertTrue(xml.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","pageBreakBefore").getLength()>0,"signature page break retained");
        }
    }

    @Test void latestTemplatePrintsStandardMaterialLabelsAndFollowupTemperatureFromFrozenSelections()throws Exception {
        String path=System.getenv("BDA_TEST_STANDARD_TEMPLATE");assumeTrue(path!=null&&!path.isBlank(),"BDA_TEST_STANDARD_TEMPLATE is not set");
        var flyway=Flyway.configure().dataSource(URL,"sa","g3-render-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();users();
        byte[] baseline=Files.readAllBytes(Path.of(System.getenv("BDA_TEST_TEMPLATE"))),original=Files.readAllBytes(Path.of(path));upload(baseline);
        String template=templateContract.registerOriginal("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",java.time.LocalDate.of(2026,4,30),2,"standard-labels.docx",original);
        var plan=reviews.automaticPlan("admin",template);assertEquals(((Number)plan.get("total")).longValue(),plan.get("ready"),plan.toString());
        reviews.confirmAutomatic("admin",template,db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template),"합성 표준품 라벨 기술 검증");
        long templateRevision=db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template);
        String baselineCompile=reviews.compile("admin",template,templateRevision,"합성 표준품 라벨 작업본").get("compile_id").toString();
        mvc.perform(get("/admin/document-templates").with(user("admin")).param("templateId",template).param("tab","versions"))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("후속 목차 표식 3곳 중 3곳 확정")));
        mvc.perform(post("/admin/document-templates/"+template+"/review/compile").with(user("admin")).with(csrf())
                .param("revision",Long.toString(templateRevision)).param("reason","합성 후속 목차 출력 검증").param("includeFollowup","true"))
                .andExpect(status().is3xxRedirection());
        String compile=db.queryForObject("SELECT compile_id FROM bda_word_program_compile WHERE template_id=? ORDER BY compile_no DESC LIMIT 1",String.class,template);
        var manifest=reviews.compiled("admin",template,compile).manifest();
        assertEquals(TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION,manifest.get("compilerVersion"));
        assertEquals(3,manifest.get("followupPreviewBindingCount"));
        assertEquals(Boolean.FALSE,manifest.get("officialReleaseAllowed"));
        String study=project(),project=db.queryForObject("SELECT project17_id FROM bda_study WHERE study_id=?",String.class,study);
        String group=codes.saveGroup("admin",Map.of("groupKey","validation_type","nameKo","분석 구분","fieldKey","method.validation_type"));
        String full=codes.saveItem("admin",Map.of("groupId",group,"itemKey","full","labelKo","Full","labelEn","Full","outputKo","Full","outputEn","Full"));
        var form=new HashMap<>((Map<String,String>)projects.editor("author",project,Map.of()).get("form"));form.put("analysisDivisionRevision",full);form.put("stabilityTemperature","REFRIGERATED");form.put("reason","합성 Full 및 냉장 선택");projects.save("author",project,form);
        document=docs.saveDocument("author",study,Map.of("templateId",template,"protocolNo","SYN-STD-LABEL-P01","versionNo","01"));standards();
        long revision=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);String snapshot=docs.snapshot("author",document,revision,"");
        var rendered=outputs.renderTestOnly("admin",template,compile,document,snapshot);assertStandardLabels(original,rendered);
        assertFalse(text(rendered.content()).contains("$$표준품_Lot라벨$$"));
        for(String key:List.of("material.analyte.lot_label","material.analyte.quality_label","material.istd.lot_label","material.istd.quality_label"))assertTrue(rendered.cells().stream().anyMatch(c->c.fieldKey().equals(key)&&c.state().equals("VALUE")),key);
        var temperatures=rendered.cells().stream().filter(c->c.fieldKey().equals("project.stability_temperature")).toList();
        assertEquals(4,temperatures.size());
        assertTrue(temperatures.stream().allMatch(c->"VALUE".equals(c.state())&&"냉장".equals(c.text())));
        var baselineRendered=outputs.renderTestOnly("admin",template,baselineCompile,document,snapshot);
        assertEquals(3,count(text(baselineRendered.content()),"$$보관온도$$"));
        assertFalse(text(rendered.content()).contains("$$보관온도$$"));
        mvc.perform(get("/studies/documents/"+document+"/write").with(user("author")).param("section","MVP.SEC.STABILITY"))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("후속 표식을 포함한 시험 작업본")));
        var authorPreview=mvc.perform(post("/studies/documents/"+document+"/write/preview.docx").with(user("author")).with(csrf()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(rendered.content(),authorPreview);
        Path out=Path.of("build/standard-material");Files.createDirectories(out);Files.write(out.resolve("labels-filled-TEST_ONLY.docx"),authorPreview);Files.writeString(out.resolve("label-cells.txt"),report(rendered),StandardCharsets.UTF_8);
    }

    @Test void v08AliasesAndConditionalPurposeUseFrozenProjectCodeRevisions()throws Exception {
        String path=System.getenv("BDA_TEST_TEMPLATE_V08");assumeTrue(path!=null&&!path.isBlank(),"BDA_TEST_TEMPLATE_V08 is not set");
        var flyway=Flyway.configure().dataSource(URL,"sa","g3-render-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();users();
        byte[] baseline=Files.readAllBytes(Path.of(System.getenv("BDA_TEST_TEMPLATE"))),original=Files.readAllBytes(Path.of(path));String old=upload(baseline);String legacyCompile=confirmAndCompile(old,baseline);
        String template=templateContract.registerOriginal("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",java.time.LocalDate.of(2026,4,30),2,"BDA_MVP_Template_v0.8_한글별칭.docx",original);
        var plan=reviews.automaticPlan("admin",template);assertEquals(((Number)plan.get("total")).longValue(),plan.get("ready"),plan.toString());
        assertTrue(new TemplateDocumentInputs(db).fields(template).isEmpty(),"v08 purpose is a conditional template paragraph, not an extra free-text payload input");
        reviews.confirmAutomatic("admin",template,db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template),"합성 v08 별칭 기술 검증");
        String compile=reviews.compile("admin",template,db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template),"합성 조건부 작업본").get("compile_id").toString();
        String study=project(),project=db.queryForObject("SELECT project17_id FROM bda_study WHERE study_id=?",String.class,study);
        String group=codes.saveGroup("admin",Map.of("groupKey","validation_type","nameKo","분석 구분","fieldKey","method.validation_type"));
        String full=codes.saveItem("admin",Map.of("groupId",group,"itemKey","full","labelKo","Full","labelEn","Full","outputKo","Full","outputEn","Full"));
        String partial=codes.saveItem("admin",Map.of("groupId",group,"itemKey","partial","labelKo","Partial","labelEn","Partial","outputKo","Partial","outputEn","Partial"));
        var form=new HashMap<>((Map<String,String>)projects.editor("author",project,Map.of()).get("form"));form.put("analysisDivisionRevision",full);form.put("reason","합성 Full 선택");projects.save("author",project,form);
        document=docs.saveDocument("author",study,Map.of("templateId",template,"protocolNo","SYN-V08-P01","versionNo","01"));
        String fullSnapshot=docs.snapshot("author",document,0,"");var fullWord=outputs.renderTestOnly("admin",template,compile,document,fullSnapshot);String fullText=text(fullWord.content());
        Path out=Path.of("build/template-v08");Files.createDirectories(out);Files.write(out.resolve("FULL_TEST_ONLY.docx"),fullWord.content());Files.writeString(out.resolve("full-cells.txt"),report(fullWord),StandardCharsets.UTF_8);
        assertTrue(fullText.contains("개발한 분석법"),"Full purpose is selected");
        assertFalse(fullText.contains("부분 밸리데이션 하는데 있다"),"Partial purpose is removed");
        assertTrue(fullText.contains("랫드")&&fullText.contains("혈장")&&fullText.contains("합성 분석물질"),"frozen species, matrix and analyte are displayed");
        assertFalse(fullText.contains("{%if")||fullText.contains("{%elseif")||fullText.contains("{%endif"),"condition directives are removed");
        form=new HashMap<>((Map<String,String>)projects.editor("author",project,Map.of()).get("form"));form.put("analysisDivisionRevision",partial);form.put("reason","합성 Partial 선택");projects.save("author",project,form);
        long revision=db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);String partialSnapshot=docs.snapshot("author",document,revision,"");
        var partialWord=outputs.renderTestOnly("admin",template,compile,document,partialSnapshot);String partialText=text(partialWord.content());assertTrue(partialText.contains("부분 밸리데이션 하는데 있다"));assertFalse(partialText.contains("개발한 분석법"));
        org.junit.jupiter.api.Assertions.assertArrayEquals(fullWord.content(),outputs.renderTestOnly("admin",template,compile,document,fullSnapshot).content(),"reprinting an old Full snapshot ignores the later Partial choice");
        assertEquals(TemplateV071SdtCompiler.LEGACY_VERSION,reviews.compiled("admin",old,legacyCompile).manifest().get("compilerVersion"));
        assertEquals(1,((List<?>)reviews.model("admin",old,"versions","","",0,"").get("compiles")).size(),"the old working copy remains visible in version history");
        assertEquals(1,((Number)reviews.model("admin",template,"mapping","","CONDITION_IF",0,"").get("total")).intValue(),"the condition filter shows the opening directive");
        var summary=new LinkedHashMap<String,Object>();var inventory=new TemplateV071Inventory(new DocxInspector(),new DocxOutlineExtractor(new DocxInspector())).inspect(original);summary.put("sourceHash",inventory.sourceHash());summary.put("inventory",inventory.summary());summary.put("firstPhaseOccurrences",inventory.occurrences().stream().filter(o->o.scope().equals("P1")).count());summary.put("conditionDirectives",inventory.occurrences().stream().filter(o->TemplateConditionSyntax.kind(o.kind())).count());summary.put("compilerVersion",reviews.compiled("admin",template,compile).manifest().get("compilerVersion"));summary.put("fullAndPartialBranchesVerified",true);summary.put("previousFullSnapshotBytesUnchanged",true);summary.put("legacyCompilerStillAvailable",true);Files.writeString(out.resolve("condition_validation.json"),tools.jackson.databind.json.JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(summary));
        Files.write(out.resolve("PARTIAL_TEST_ONLY.docx"),partialWord.content());
    }

    private static int rowsFor(TemplateV071WordRenderer.Rendered rendered, String role) {
        return rendered.tables().stream().filter(t -> t.role().equals(role)).mapToInt(TemplateV071WordRenderer.Table::renderedRows).sum();
    }

    /** Types a study field through the G2 writing screen's autosave endpoint. */
    private void writeOnScreen(String key, Map<String, String> values) throws Exception {
        long revision = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
        var request = post("/studies/documents/" + document + "/write/fields").with(user("author")).with(csrf())
                .param("fieldKey", key).param("section", "").param("revision", String.valueOf(revision)).param("valueState", "VALUE");
        for (var entry : values.entrySet()) request = request.param(entry.getKey(), entry.getValue());
        mvc.perform(request).andExpect(status().isOk());
    }

    /** Four synthetic calibration levels entered out of order; the range uses the lowest and highest. */
    private void calibrationLevels() {
        units.save("admin", Map.of("unitCode", "ng_ml", "labelKo", "나노그램/밀리리터", "labelEn", "ng/mL", "dimension", "CONCENTRATION", "symbol", "ng/mL", "baseFactor", "1", "active", "true"));
        int order = 1;
        for (String concentration : List.of("10", "1", "1000", "100")) {
            long revision = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
            resources.saveLevel("author", document, Map.of("kind", "CALIBRATION", "levelKey", "S" + order, "sortOrder", Integer.toString(order), "concentration", concentration, "unitCode", "ng_ml", "revision", Long.toString(revision)));
            order++;
        }
    }

    private void standards() {
        for (String role : List.of("ANALYTE_STANDARD", "INTERNAL_STANDARD")) {
            String prefix = role.equals("ANALYTE_STANDARD") ? "STD" : "ISTD";
            var master = new HashMap<String, String>(Map.of("key", "SYN-" + prefix, "kind", "STANDARD", "name_ko", "합성 " + prefix, "name_en", "Synthetic " + prefix,
                    "display_name", "SYN-" + prefix, "cas_no", "000-00-1", "molecular_weight", "100.1", "manufacturer", "합성표준품사"));
            master.putAll(Map.of("standard_type",role,"lot_label",role.equals("ANALYTE_STANDARD")?"LOT":"BATCH","quality_label",role.equals("ANALYTE_STANDARD")?"PURITY":"ASSAY"));
            String id = masters.save("admin", master);
            String lot = masters.saveLot("admin", id, Map.ofEntries(Map.entry("key", "L001"), Map.entry("lot_label", role.equals("ANALYTE_STANDARD")?"LOT":"BATCH"), Map.entry("lot_number", "SYN-" + prefix + "-LOT"),
                    Map.entry("quality_label", role.equals("ANALYTE_STANDARD")?"PURITY":"ASSAY"), Map.entry("quality_percent", "99.9"), Map.entry("water_percent", "0.1"), Map.entry("specification", "99.9 %"),
                    Map.entry("manufacturer", "합성표준품사"), Map.entry("storage_temperature", "FREEZER"), Map.entry("protected_light", "YES"), Map.entry("desiccated", "NO"),
                    Map.entry("expiry_mode", "AT_USE"), Map.entry("expiry_text", "Check at use")));
            long revision = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
            resources.save("author", document, role, Map.of("choice", id + ":" + lot, "sortOrder", "1", "revision", Long.toString(revision)));
        }
    }

    /** G2 writing screen on the same confirmed baseline: TOC, current values, autosave with 409/422. */
    @Test
    void writingScreenShowsTheTocAndAutosavesStudyFields() throws Exception {
        String path = System.getenv("BDA_TEST_TEMPLATE");
        assumeTrue(path != null && !path.isBlank(), "BDA_TEST_TEMPLATE is not set");
        byte[] original = Files.readAllBytes(Path.of(path));
        var flyway = Flyway.configure().dataSource(URL, "sa", "g3-render-test").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        users();
        String template = upload(original);
        confirmAndCompile(template, original);
        String study = project();
        document = docs.saveDocument("author", study, Map.of("templateId", template, "protocolNo", "G2-SYN-P001", "versionNo", "1"));
        String page = mvc.perform(get("/studies/documents/" + document + "/write").with(user("author")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(page.contains("목차"), "table of contents is shown");
        assertTrue(page.contains("표지"), "cover is a TOC entry");
        assertTrue(page.contains("목차만"), "follow-up sections are marked TOC only");
        assertTrue(page.contains("G2-SYN-P001"), "document number is shown");
        String key = db.queryForObject("""
                SELECT MIN(g.field_key) FROM bda_template_marker_occurrence o
                JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id
                JOIN bda_field_definition f ON f.field_key=g.field_key
                WHERE o.template_id=? AND o.status='CONFIRMED' AND f.authority_type='STUDY_FIELD' AND f.editable=TRUE AND f.value_type='TEXT' AND g.read_adapter_id NOT IN ('ANALYSIS_CODE_OUTPUT','COLLECTION_ITEM')""", String.class, template);
        assertTrue(key != null, "at least one confirmed study field is typed on this screen");
        String section = db.queryForObject("SELECT MIN(o.section_key) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND g.field_key=?", String.class, template, key);
        String sectionPage = mvc.perform(get("/studies/documents/" + document + "/write").param("section", section).with(user("author")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(sectionPage.contains("value=\"" + key + "\""), "the field has an input form");
        long revision = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
        mvc.perform(post("/studies/documents/" + document + "/write/fields").with(user("author")).with(csrf())
                        .param("fieldKey", key).param("section", section).param("revision", String.valueOf(revision))
                        .param("valueState", "VALUE").param("value", "합성 입력값"))
                .andExpect(status().isOk());
        assertEquals(revision + 1, db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document));
        assertEquals("합성 입력값", db.queryForObject("SELECT value_text FROM bda_study_field WHERE document_id=? AND field_key=?", String.class, document, key));
        mvc.perform(post("/studies/documents/" + document + "/write/fields").with(user("author")).with(csrf())
                        .param("fieldKey", key).param("section", section).param("revision", String.valueOf(revision))
                        .param("valueState", "VALUE").param("value", "오래된 화면 값"))
                .andExpect(status().isConflict());
        mvc.perform(post("/studies/documents/" + document + "/write/fields").with(user("author")).with(csrf())
                        .param("fieldKey", key).param("section", section).param("revision", String.valueOf(revision + 1))
                        .param("valueState", "BROKEN"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/studies/documents/" + document + "/write/fields").with(user("author")).with(csrf())
                        .param("fieldKey", "study.study_no").param("section", section).param("revision", String.valueOf(revision + 1))
                        .param("valueState", "VALUE").param("value", "덮어쓰기"))
                .andExpect(status().isUnprocessableContent());
        String after = mvc.perform(get("/studies/documents/" + document + "/write").param("section", section).with(user("author")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(after.contains("합성 입력값"), "saved value is shown again");
        assertFalse(after.contains(">분석 조건 선택·적용</a>"), "there is no separate apply popup");
        assertTrue(after.contains("과제 공통정보·분석 조건·담당자·일정"), "project information opens inside the writing screen");
        assertTrue(after.contains("/studies/documents/"+document+"/project-panel"));
        assertFalse(after.contains("target=\"_blank\""), "writing does not open a new browser tab");
        assertTrue(after.contains("data-document-inline"), "inline dialog is on the page");
        String codeSection = db.queryForObject("SELECT MIN(o.section_key) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND g.field_key='method.anticoagulant'", String.class, template);
        String before = mvc.perform(get("/studies/documents/" + document + "/write").param("section", codeSection).with(user("author")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(before.contains("과제 공통정보·분석 조건·담당자·일정"), "conditions are managed with project registration");
        assertFalse(before.contains("Synthetic EDTA"), "no code output before applying");
        mvc.perform(get("/studies/documents/" + document + "/inline-panel").param("kind", "CODE").with(user("author"))).andExpect(status().isOk());
        String group = codes.saveGroup("admin", Map.of("groupKey", "g2_anticoagulant", "nameKo", "항응고제", "fieldKey", "method.anticoagulant"));
        String item = codes.saveItem("admin", Map.of("groupId", group, "itemKey", "edta", "labelKo", "합성 EDTA", "labelEn", "Synthetic EDTA", "outputKo", "합성 EDTA", "outputEn", "Synthetic EDTA"));
        long current = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
        mvc.perform(post("/studies/documents/" + document + "/inline-panel").with(user("author")).with(csrf())
                        .param("kind", "CODE").param("assignmentRevision", "0").param("documentRevision", String.valueOf(current))
                        .param(group + "State", "VALUE").param(group + "Revision", item).param("reason", "G2 합성 코드 적용"))
                .andExpect(status().isOk());
        String applied = mvc.perform(get("/studies/documents/" + document + "/write").param("section", codeSection).with(user("author")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(applied.contains("Synthetic EDTA"), "the applied code prints its English output on the writing screen");
        assertTrue(applied.contains("미리보기 DOCX 받기 (개발 검증용, 공식 아님)"), "the preview button says it is not official");
        var preview = mvc.perform(post("/studies/documents/" + document + "/write/preview.docx").with(user("author")).with(csrf()))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertTrue(preview.getHeader("Content-Disposition").contains("PREVIEW_TEST_ONLY.docx"), "the file name marks it as a test preview");
        byte[] word = preview.getContentAsByteArray();
        assertEquals('P', word[0]);
        assertEquals('K', word[1]);
        String previewBody = text(word);
        assertEquals(0, count(previewBody, "$$"), "no scalar marker remains in the preview");
        assertTrue(previewBody.contains("합성 입력값") && previewBody.contains("Synthetic EDTA"), "the preview carries the current draft");
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='TEMPLATE_TEST_RENDER'", Integer.class), "the preview is audited");
        mvc.perform(post("/studies/documents/" + document + "/write/preview.docx").with(user("viewer")).with(csrf()))
                .andExpect(status().isForbidden());
        Path out = Path.of("build", "g2");
        Files.createDirectories(out);
        Files.writeString(out.resolve("write_TEST_ONLY.html"), after, StandardCharsets.UTF_8);
    }

    private void users() {
        for (String id : List.of("admin", "author")) {
            db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)", id, id.equals("admin") ? "합성관리자" : "합성작성자", id + "@example.test");
            db.update("INSERT INTO user_system_roles VALUES(?,?)", id, id.equals("admin") ? "SYSTEM_ADMIN" : "USER");
        }
        for (String action : List.of("VIEW", "WRITE")) db.update("INSERT INTO user_menu_action_permissions VALUES('author','studies',?)", action);
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('viewer','unused','합성조회자','viewer@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('viewer','USER')");
        db.update("INSERT INTO user_menu_action_permissions VALUES('viewer','studies','VIEW')");
    }

    private String upload(byte[] original) throws Exception {
        var file = new MockMultipartFile("file", "BDA_MVP_Template_v0.7.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", original);
        mvc.perform(multipart("/admin/document-templates/register")
                        .file(file)
                        .param("documentType", "METHOD_VALIDATION_PROTOCOL")
                        .param("formNo", "BPF/ANA/D/023_05")
                        .param("effectiveDate", "2026-04-30")
                        .param("templateRevision", "1")
                        .with(user("admin"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        return db.queryForObject("SELECT template_id FROM bda_document_template", String.class);
    }

    /** Takes the first verified suggestion; the two shared output_en markers take their rows' own fields. */
    private String confirmAndCompile(String template, byte[] original) {
        String catalog = db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1", String.class);
        var suggestions = reviews.suggestions("admin", template);
        int sharedIndex = 0;
        var sharedOrder = List.of("method.anticoagulant", "method.preparation_method");
        for (var source : inventory.inspect(original).occurrences()) {
            String occurrence = DocxInspector.hash((template + ":" + source.id()).getBytes(StandardCharsets.UTF_8));
            String field = suggestions.get(occurrence).get(0);
            if (source.raw().contains("output_en")) field = StableFieldIdentity.id(sharedOrder.get(sharedIndex++));
            var form = new HashMap<String, String>();
            form.put("occurrenceId", occurrence);
            form.put("fieldId", field);
            form.put("catalogRevisionId", catalog);
            form.put("revision", "0");
            form.put("reason", "G3 합성 확정");
            reviews.confirm("admin", template, form);
        }
        long revision = db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?", Long.class, template);
        return reviews.compile("admin", template, revision, "G3 합성 작업본").get("compile_id").toString();
    }

    private String project() {
        String species = code("SPECIES", "랫드", "rat");
        String matrix = code("MATRIX", "혈장", "plasma");
        var facility = new HashMap<String, String>();
        facility.put("organizationType", "B");
        facility.put("codeNumber", "001");
        facility.put("nameKo", "합성시험기관");
        facility.put("nameEn", "Synthetic Test Facility");
        facility.put("address", "합성시 합성로 1");
        facility.put("addressEn", "1 Synthetic-ro, Synthetic City");
        facility.put("phone", "000-0000-0000");
        facility.put("website", "https://www.example.test");
        facility.put("active", "true");
        String facilityId = docs.saveOrganization("admin", facility);
        var form = new HashMap<String, String>();
        form.put("projectType", "MV");
        form.put("studyNo", "G3-SYN-001");
        form.put("title", "G3 합성 과제");
        form.put("speciesRevision", species);
        form.put("matrixRevision", matrix);
        form.put("analyteName", "합성 분석물질");
        form.put("facility", facilityId);
        form.put("ANALYSIS_DIRECTOR", "admin");
        form.put("ANALYST", "author");
        form.put("schedule_ANALYSIS_START_plannedDate", "2026-01-05");
        form.put("schedule_ANALYSIS_END_plannedDate", "2026-02-20");
        String project = projects.save("author", "", form);
        return db.queryForObject("SELECT study_id FROM bda_study WHERE project17_id=?", String.class, project);
    }

    private String code(String key, String ko, String en) {
        String group = UUID.randomUUID().toString();
        db.update("INSERT INTO bda_analysis_code_group(group_id,group_key,name_ko,source_hash,test_only) VALUES(?,?,?,'synthetic',FALSE)", group, key, key);
        return codes.saveItem("admin", Map.of("groupId", group, "itemKey", "value", "labelKo", ko, "labelEn", en, "outputKo", ko, "outputEn", en));
    }

    private void reagentsAndEquipment() {
        add("REAGENT", master("R1", "REAGENT", "합성 시약 A", "≥99.0%", "합성제조사", "", ""), 1);
        add("REAGENT", master("R2", "REAGENT", "합성 시약 B", "HPLC grade", "합성제조사", "", ""), 2);
        add("EQUIPMENT", master("E1", "EQUIPMENT", "합성 LC", "", "합성기기사", "SYN-LC-1", "Korea"), 1);
    }

    private String master(String key, String role, String name, String specification, String manufacturer, String model, String country) {
        var form = new HashMap<String, String>(Map.of("key", key, "kind", role, "name_ko", name, "name_en", name, "manufacturer", manufacturer));
        if (role.equals("REAGENT")) {
            form.put("cas_no", "000-00-0");
            form.put("specification", specification);
        } else {
            form.put("equipment_type", name);
            form.put("model", model);
            form.put("country", country);
        }
        return masters.save("admin", form);
    }

    private void add(String role, String master, int order) {
        long revision = db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?", Long.class, document);
        String set = collections.page("author", document, role, "", "").get("setRevision").toString();
        var form = new HashMap<String, String>(Map.of("choice", master + ":", "displayOrder", Integer.toString(order), "include", "true", "revision", Long.toString(revision), "setRevision", set));
        collections.save("author", document, role, form);
    }

    private static String report(TemplateV071WordRenderer.Rendered rendered) {
        var out = new StringBuilder();
        var counts = new TreeMap<String, Integer>();
        for (var cell : rendered.cells()) counts.merge(cell.state(), 1, Integer::sum);
        out.append("states=").append(counts).append('\n');
        for (var table : rendered.tables()) out.append("table ").append(table.role()).append(" snapshot=").append(table.snapshotRows()).append(" rendered=").append(table.renderedRows()).append('\n');
        for (var cell : rendered.cells()) out.append(cell.state()).append('\t').append(cell.fieldKey()).append('\t').append(cell.adapter()).append('\t').append(cell.text()).append('\t').append(cell.message()).append('\n');
        return out.toString();
    }

    private static String text(byte[] docx) throws Exception {
        var parts = AnalysisConditionTest.unzip(docx);
        var all = new StringBuilder();
        for (var part : parts.entrySet()) {
            if (part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml")) all.append(new String(part.getValue(), StandardCharsets.UTF_8).replaceAll("<[^>]+>", ""));
        }
        return all.toString();
    }

    private static int count(String text, String token) {
        int n = 0;
        for (int i = text.indexOf(token); i >= 0; i = text.indexOf(token, i + 1)) n++;
        return n;
    }
}

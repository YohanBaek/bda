package com.ibc.bda;

import com.ibc.bda.document.*;
import java.io.*;import java.nio.charset.StandardCharsets;import java.time.LocalDate;import java.util.*;import java.util.zip.*;
import org.flywaydb.core.Flyway;import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.test.context.ActiveProfiles;import org.springframework.test.web.servlet.MockMvc;import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@SpringBootTest(properties={"spring.config.import=","spring.datasource.url=jdbc:h2:mem:writing_input;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=fixture","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.flyway.enabled=false"})
@ActiveProfiles("test") @AutoConfigureMockMvc
class WritingInputTest {
 static final String URL="jdbc:h2:mem:writing_input;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
 @Autowired JdbcTemplate db;@Autowired TemplateCatalog templates;@Autowired TemplateV071Service scanner;@Autowired TemplateMappingReviewService review;@Autowired DocumentService docs;@Autowired DocumentWritingService writing;@Autowired AnalysisUnitService units;@Autowired DocumentAutomationService automation;@Autowired MockMvc mvc;
 @Autowired AnalysisCodeManagementService codes;@Autowired AnalysisCodeAssignmentService assignments;
 String template,document;
 @BeforeEach void fixture()throws Exception{
  var f=Flyway.configure().dataSource(URL,"sa","fixture").cleanDisabled(false).load();f.clean();f.migrate();
  for(String user:List.of("admin","author")){db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused','synthetic',?,FALSE)",user,user+"@example.test");db.update("INSERT INTO user_system_roles VALUES(?,?)",user,user.equals("admin")?"SYSTEM_ADMIN":"USER");}
  for(String action:List.of("VIEW","WRITE"))db.update("INSERT INTO user_menu_action_permissions VALUES('author','studies',?)",action);
  var parts=AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05",false,"_TocWriting"));String body=DocumentAutomationTest.paragraph("BPF/ANA/D/023_05 2026/04/30")+DocumentAutomationTest.heading("개요",0,1);
  for(String marker:List.of("$$회귀선및가중치$$","$$생체매질량$$","$$생체매질량_단위$$","$$분석방법$$","$$항응고제$$"))body+=DocumentAutomationTest.paragraph(marker);
  body+=DocumentAutomationTest.heading("기기",0,1);parts.put("word/document.xml",("<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body>"+body+"<w:sectPr/></w:body></w:document>").getBytes(StandardCharsets.UTF_8));
  var bytes=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(bytes)){for(var p:parts.entrySet()){zip.putNextEntry(new ZipEntry(p.getKey()));zip.write(p.getValue());zip.closeEntry();}}
  template=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"synthetic-writing.docx",bytes.toByteArray());
  String study=docs.saveStudy("author",Map.of("studyNo","WRITE-SYN","title","synthetic"));document=docs.saveDocument("author",study,Map.of("templateId",template,"protocolNo","WRITE-SYN-P","versionNo","1"));
  db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE' WHERE template_id=?",template);scanner.scan("admin",template,0L);
  review.confirmAutomatic("admin",template,db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template),"합성 입력 화면 매핑");
 }
 long revision(){return db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id=?",Long.class,document);}
 String section(String key){return db.queryForObject("SELECT MIN(o.section_key) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND g.field_key=? AND o.status='CONFIRMED'",String.class,template,key);}
 org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postField(String key,String value){return post("/studies/documents/"+document+"/write/fields").with(user("author")).with(csrf()).param("fieldKey",key).param("section",Objects.toString(section(key),"")).param("revision",Long.toString(revision())).param("valueState","VALUE").param("value",value);}
 DocumentWritingService.Location location(String marker){return writing.page("author",document,"").sections().stream().flatMap(s->s.locations().stream()).filter(l->l.marker().equals(marker)).findFirst().orElseThrow();}
 @Test void firstInputSavesWithoutReasonAndLaterEditsRequireItAndNoopsDoNotCreateAudit()throws Exception{
  mvc.perform(postField("phase1.regression","Linear")).andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(true)).andExpect(jsonPath("$.reasonRequired").value(true));assertTrue(location("$$회귀선및가중치$$").reasonRequired());
  long rev=revision();int audit=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
  mvc.perform(postField("phase1.regression","Linear")).andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(false));assertEquals(rev,revision());assertEquals(audit,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
  mvc.perform(postField("phase1.regression","Quadratic").param("firstSave","true")).andExpect(status().isUnprocessableContent());assertEquals(rev,revision());
  mvc.perform(postField("phase1.regression","Quadratic").param("reason","회귀 모형 변경")).andExpect(status().isOk());assertEquals(rev+1,revision());
 }
 @Test void microliterIsRegisteredOnceAndDefaultedWithoutSavingAnUntouchedQuantity(){
  String code=units.ensureMicroliter("admin");long count=db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_item_revision",Long.class),rev=revision();assertEquals(code,units.ensureMicroliter("admin"));assertEquals(count,db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_item_revision",Long.class));
  assertEquals("uL",code);assertEquals(code,location("$$생체매질량$$").unitCode());assertEquals("VOLUME",location("$$생체매질량$$").dimension());assertEquals(rev,revision());assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE document_id=?",Integer.class,document));
  assertEquals(403,assertThrows(ResponseStatusException.class,()->units.ensureMicroliter("author")).getStatusCode().value());
 }
 @Test void quantityAndUnitMarkersRenderFromTheSameStoredValue()throws Exception{
  units.ensureMicroliter("admin");mvc.perform(postField("phase1.assay_volume","100").param("unitCode","uL")).andExpect(status().isOk()).andExpect(jsonPath("$.value").value("100")).andExpect(jsonPath("$.unitSymbol").value("μL"));
  var number=location("$$생체매질량$$");var unit=location("$$생체매질량_단위$$");assertEquals("100",number.text());assertEquals("μL",unit.text());assertEquals("VALUE",number.state());assertEquals("VALUE",unit.state());assertEquals(number.sourceFieldKey(),unit.sourceFieldKey());assertTrue(number.editable());assertFalse(unit.editable());
  String html=mvc.perform(get("/studies/documents/"+document+"/write").with(user("author")).param("section",section("phase1.assay_volume"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(html.contains("변경 항목 저장"));assertTrue(html.contains("이 항목 저장"));assertTrue(html.contains("μL"));assertFalse(html.contains("스냅샷에 단위 정의가 없습니다."));
  mvc.perform(postField("phase1.assay_volume_unit","kg")).andExpect(status().isUnprocessableContent());assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE document_id=? AND field_key='phase1.assay_volume_unit'",Integer.class,document));
 }
 @Test void missingUnitHasHumanMessageAndDoesNotCreatePartialValue()throws Exception{
  mvc.perform(postField("phase1.assay_volume","100")).andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("단위를 선택하세요")));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE document_id=?",Integer.class,document));
 }
 @Test void missingEnglishCodeExplainsTheOwningScreenInsteadOfUsingAnUnverifiedFallback()throws Exception{
  var method=location("$$분석방법$$");assertEquals("BLOCKED",method.state());assertTrue(method.message().contains("과제 공통정보"));assertTrue(method.message().contains("분석 조건"));assertFalse(method.editable());assertEquals("ANALYSIS_CODE_OUTPUT",method.adapter());
  String page=mvc.perform(get("/studies/documents/"+document+"/write").with(user("admin")).param("section",section("method.detection"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(page.contains("운영용 그룹"));assertTrue(page.contains("href=\"/admin/analysis-workbench\""));
 }
 @Test void auditFailureRollsBackBothTheValueAndDraftRevision()throws Exception{
  long rev=revision();db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_write_input CHECK(action<>'LOCATION_FIELD_CHANGE')");
  try{mvc.perform(postField("phase1.regression","Linear")).andExpect(status().isConflict());assertEquals(rev,revision());assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE document_id=?",Integer.class,document));}finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_write_input");}
 }
 @Test void operationalDetectionCodeCanBeRegisteredSelectedAndRenderedInEnglish(){
  assertTrue(codes.fields("admin").stream().anyMatch(f->"method.detection".equals(f.get("field_key"))));
  String group=codes.saveGroup("admin",Map.of("groupKey","detection_live","nameKo","분석방법","fieldKey","method.detection"));
  String item=codes.saveItem("admin",Map.of("groupId",group,"itemKey","lc_ms_ms","labelKo","액체크로마토그래피 질량분석","labelEn","LC/MS/MS","outputKo","LC/MS/MS","outputEn","LC/MS/MS"));
  String study=db.queryForObject("SELECT study_id FROM bda_study_document WHERE document_id=?",String.class,document);
  String selected=assignments.save("author",study,Map.of("revision","0",group+"State","VALUE",group+"Revision",item));
  assignments.apply("author",document,Map.of("revision",Long.toString(revision()),"assignmentSetId",selected));
  var method=location("$$분석방법$$");assertEquals("VALUE",method.state());assertEquals("LC/MS/MS",method.text());assertFalse(method.editable());
  assertEquals("ANALYSIS_ASSIGNMENT",db.queryForObject("SELECT authority_type FROM bda_field_definition WHERE field_key='method.detection'",String.class));
  assertEquals(400,assertThrows(ResponseStatusException.class,()->codes.saveGroup("admin",Map.of("groupKey","wrong_unit_field","nameKo","단위 오연결","fieldKey","phase1.assay_volume_unit"))).getStatusCode().value());
 }
}

package com.ibc.bda;

import com.ibc.bda.document.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.function.UnaryOperator;
import java.util.zip.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Registration, metadata mismatch and popup contract; no connections to the user's database. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:template_registration;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=registration-test","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test") @AutoConfigureMockMvc
class TemplateRegistrationTest {
    @Autowired JdbcTemplate db; @Autowired TemplateCatalog catalog; @Autowired TemplateV071Inventory inventory; @Autowired MockMvc mvc;
    byte[] original;
    @BeforeEach void fixtures(){
        var flyway=Flyway.configure().dataSource("jdbc:h2:mem:template_registration;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","registration-test").cleanDisabled(false).load();flyway.clean();flyway.migrate();
        for(String actor:List.of("admin","viewer")){db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",actor,actor,actor+"@example.test");db.update("INSERT INTO user_system_roles VALUES(?,?)",actor,actor.equals("admin")?"SYSTEM_ADMIN":"ADMIN");}
        db.update("INSERT INTO user_menu_action_permissions VALUES('viewer','document-templates','VIEW')");original=DocumentAutomationTest.docx("023_05",false,"_TocRegistration");
    }
    org.springframework.test.web.servlet.ResultActions upload(String actor,String day,int version,String name,byte[] bytes)throws Exception{
        return mvc.perform(multipart("/admin/document-templates/register").file(new MockMultipartFile("file",name,"application/vnd.openxmlformats-officedocument.wordprocessingml.document",bytes)).param("documentType","METHOD_VALIDATION_PROTOCOL").param("formNo","BPF/ANA/D/023_05").param("effectiveDate",day).param("templateRevision",String.valueOf(version)).header("X-BDA-Error-Popup","1").header("Accept","application/json").with(user(actor)).with(csrf()));
    }
    Map<String,Integer> counts(){var out=new TreeMap<String,Integer>();for(String table:List.of("bda_document_template","bda_storage_object","bda_template_marker_occurrence","bda_template_section","ba_audit_events"))out.put(table,db.queryForObject("SELECT COUNT(*) FROM "+table,Integer.class));return out;}
    String seed(int version){String id=catalog.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),version,"synthetic-old.docx",original);db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE' WHERE template_id=?",id);return id;}

    @Test void dateMismatchIsActionable400PopupAndCreatesNoPartialUpload()throws Exception{
        var before=counts();upload("admin","2026-07-21",4,"synthetic-next.docx",original).andExpect(status().isBadRequest()).andExpect(header().string("X-BDA-Error","true")).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.code").value("TEMPLATE_EFFECTIVE_DATE_MISMATCH")).andExpect(jsonPath("$.message",allOf(containsString("2026-07-21"),containsString("2026-04-30"))));assertEquals(before,counts());
    }
    @Test void matchingNewEffectiveDateRegistersAndKeepsPreviousOriginal()throws Exception{
        String old=seed(1);byte[] next=transform(original,s->s.replace("2026/04/30","2026.07.21").replace("Cover Study No. Protocol No. Analyte","$$과제번호$$"));
        upload("admin","2026-07-21",2,"synthetic-next.docx",next).andExpect(status().is3xxRedirection());
        var row=db.queryForMap("SELECT * FROM bda_document_template WHERE template_revision=2");String id=row.get("template_id").toString();assertEquals("2026-07-21",row.get("effective_date").toString());assertEquals("DRAFT",row.get("status"));assertEquals("DRAFT",row.get("mapping_approval_state"));assertEquals(false,row.get("official_release_allowed"));assertEquals("V071",row.get("contract_version"));assertArrayEquals(original,catalog.original(old));assertArrayEquals(next,catalog.original(id));assertTrue(db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?",Integer.class,id)>0);
        upload("admin","2026-07-21",2,"synthetic-next.docx",next).andExpect(status().is3xxRedirection());assertEquals(2,counts().get("bda_document_template"));
    }
    @Test void existingVersionCannotBeOverwrittenAndReturns409Popup()throws Exception{
        String old=seed(1);var before=counts();upload("admin","2026-04-30",1,"different.docx",transform(original,s->s.replace("목적 문단","변경된 문단"))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TEMPLATE_VERSION_EXISTS")).andExpect(jsonPath("$.message",containsString("새 템플릿 버전")));assertEquals(before,counts());assertArrayEquals(original,catalog.original(old));
    }
    @Test void unsafeAndInvalidDocxUse400PopupAndPermissionChecksStay403()throws Exception{
        var before=counts();upload("admin","2026-04-30",1,"invalid.docx","not a zip".getBytes(StandardCharsets.UTF_8)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("TEMPLATE_DOCX_INVALID"));
        upload("viewer","2026-04-30",1,"valid.docx",original).andExpect(status().isForbidden());assertEquals(before,counts());
    }
    @Test void anAnalysisDateDoesNotStandInForTemplateEffectiveDate()throws Exception{
        byte[] next=transform(original,s->s.replace("2026/04/30","발효일 미기재").replace("Cover Study No. Protocol No. Analyte","분석개시일 2026/07/21"));upload("admin","2026-07-21",1,"missing-date.docx",next).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("TEMPLATE_METADATA_MISSING"));assertEquals(0,counts().get("bda_document_template"));
    }
    @Test void footerDateWinsOverBodyHistoryDate()throws Exception{
        byte[] next=transform(original,s->s.replace("Cover Study No. Protocol No. Analyte","과거 이력 시행일: 2026/07/21"));upload("admin","2026-07-21",1,"history.docx",next).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("TEMPLATE_EFFECTIVE_DATE_MISMATCH")).andExpect(jsonPath("$.message",containsString("원본 발효일(2026-04-30)")));
    }
    @Test void actualV09RegistersWithItsOriginalDateWithoutChangingTheFile()throws Exception{
        String file=System.getenv("BDA_TEST_UPLOAD_TEMPLATE");assumeTrue(file!=null&&!file.isBlank(),"BDA_TEST_UPLOAD_TEMPLATE is not set");byte[] next=Files.readAllBytes(Path.of(file));String sourceHash=DocxInspector.hash(next),old=seed(3);var before=counts();
        upload("admin","2026-07-21",4,"BDA_MVP_Template_v0.9_한글별칭.docx",next).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("TEMPLATE_EFFECTIVE_DATE_MISMATCH"));assertEquals(before,counts());
        upload("admin","2026-04-30",4,"BDA_MVP_Template_v0.9_한글별칭.docx",next).andExpect(status().is3xxRedirection());String id=db.queryForObject("SELECT template_id FROM bda_document_template WHERE template_revision=4",String.class);assertEquals(sourceHash,DocxInspector.hash(catalog.original(id)));assertArrayEquals(original,catalog.original(old));assertEquals(sourceHash,DocxInspector.hash(Files.readAllBytes(Path.of(file))));assertTrue(inventory.inspect(next).occurrences().size()>0);assertEquals(inventory.inspect(next).occurrences().size(),db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?",Integer.class,id));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'",Integer.class,id));
    }
    private static byte[] transform(byte[] content,UnaryOperator<String> edit){
        try{var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out);var input=new ZipInputStream(new ByteArrayInputStream(content))){ZipEntry e;while((e=input.getNextEntry())!=null){byte[] bytes=input.readAllBytes();if(e.getName().matches("word/(document|header[0-9]+|footer[0-9]+)\\.xml"))bytes=edit.apply(new String(bytes,StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);zip.putNextEntry(new ZipEntry(e.getName()));zip.write(bytes);zip.closeEntry();}}return out.toByteArray();}catch(IOException e){throw new UncheckedIOException(e);}
    }
}

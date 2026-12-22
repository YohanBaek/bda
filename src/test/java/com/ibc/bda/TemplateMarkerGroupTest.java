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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.config.import=","spring.datasource.url=jdbc:h2:mem:marker_groups;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=fixture","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.flyway.enabled=false"})
@ActiveProfiles("test")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class TemplateMarkerGroupTest {
    static final String URL="jdbc:h2:mem:marker_groups;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    @Autowired JdbcTemplate db;@Autowired TemplateCatalog templates;@Autowired TemplateV071Service scanner;
    @Autowired TemplateMappingReviewService review;@Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired StableFieldCatalog fields;@Autowired org.springframework.transaction.support.TransactionTemplate tx;
    String template,catalog;
    @BeforeEach void fixture(){
        var f=Flyway.configure().dataSource(URL,"sa","fixture").cleanDisabled(false).load();f.clean();f.migrate();
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('admin','unused','synthetic','admin@example.test',FALSE),('reader','unused','synthetic','reader@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN'),('reader','ADMIN')");
        db.update("INSERT INTO user_menu_action_permissions VALUES('reader','document-mappings','VIEW')");
        catalog=db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class);
    }
    void source(String marker,int bodyCount,int headerCount)throws Exception {
        source(marker,bodyCount,headerCount,0);
    }
    void source(String marker,int bodyCount,int headerCount,int followupCount)throws Exception {
        var parts=AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05",false,"_TocGroup"));
        String text=DocumentAutomationTest.paragraph("BPF/ANA/D/023_05 2026/04/30")+DocumentAutomationTest.heading("개요",0,1);
        for(int n=0;n<bodyCount;n++)text+=DocumentAutomationTest.paragraph(marker);
        text+=DocumentAutomationTest.heading("기기",0,1)+DocumentAutomationTest.heading("후속",0,1);
        for(int n=0;n<followupCount;n++)text+=DocumentAutomationTest.paragraph(marker);
        parts.put("word/document.xml",("<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body>"+text+"<w:sectPr/></w:body></w:document>").getBytes(StandardCharsets.UTF_8));
        boolean used=false;
        for(String part:new ArrayList<>(parts.keySet()))if(part.matches("word/(header|footer)[0-9]+\\.xml")){
            String tag=part.contains("header")?"hdr":"ftr",content="";
            if(!used&&part.contains("header")){for(int n=0;n<headerCount;n++)content+=DocumentAutomationTest.paragraph(marker);used=true;}
            parts.put(part,("<w:"+tag+" xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'>"+content+"</w:"+tag+">").getBytes(StandardCharsets.UTF_8));
        }
        assertTrue(headerCount==0||used);
        var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){for(var p:parts.entrySet()){zip.putNextEntry(new ZipEntry(p.getKey()));zip.write(p.getValue());zip.closeEntry();}}
        template=templates.register("admin","METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05",LocalDate.of(2026,4,30),1,"synthetic.docx",out.toByteArray());
        db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE' WHERE template_id=?",template);scanner.scan("admin",template,0L);
    }
    String field(String key){return db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key=?",String.class,key);}
    String first(){return db.queryForObject("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=? ORDER BY occurrence_id LIMIT 1",String.class,template);}
    @SuppressWarnings("unchecked") Map<String,String> form(String occurrence,String key){
        var model=review.model("admin",template,"mapping","","",0,occurrence);var group=(Map<String,Object>)model.get("selectedGroup");var selected=(Map<String,Object>)model.get("selectedOccurrence");
        return new HashMap<>(Map.of("occurrenceId",occurrence,"groupKey",group.get("group_key").toString(),"groupToken",group.get("group_token").toString(),"revision",selected.get("row_revision").toString(),"catalogRevisionId",catalog,"fieldId",field(key),"mode","CONFIRM"));
    }
    int audit(){return db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);}
    long revision(){return db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template);}

    @Test void temperatureLocationsShareOneDecisionAndDuplicatePostCreatesNoAuditOrRevision()throws Exception {
        source("$$보관온도$$",2,2);String occurrence=first();var request=form(occurrence,"project.stability_temperature");
        var model=review.model("admin",template,"mapping","보관온도","",0,occurrence);assertEquals(1,model.get("total"));assertEquals(4,model.get("positionTotal"));
        int before=audit();assertEquals(4,review.confirmGroup("admin",template,request).get("confirmed"));
        assertEquals(1,db.queryForObject("SELECT COUNT(DISTINCT binding_group_id) FROM bda_template_marker_occurrence WHERE template_id=?",Integer.class,template));
        assertEquals(4,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED' AND change_reason='신규저장'",Integer.class,template));
        long revision=revision();assertEquals(before+1,audit());assertEquals(4,review.confirmGroup("admin",template,request).get("unchanged"));assertEquals(revision,revision());assertEquals(before+1,audit());
        var compiled=review.compile("admin",template,revision(),"그룹 위치 보존 검증");var manifest=review.compiled("admin",template,compiled.get("compile_id").toString()).manifest();assertEquals(4,((List<?>)manifest.get("bindings")).size());
        var copy=review.compiled("admin",template,compiled.get("compile_id").toString());
        for(var value:Map.of("ROOM_TEMPERATURE","실온","REFRIGERATED","냉장").entrySet()){
            var output=new TemplateV071WordRenderer(new DocxInspector()).render(copy.content(),manifest,Map.of("project",Map.of("stability_temperature",value.getKey())),Map.of());
            assertEquals(4,output.cells().size());assertTrue(output.cells().stream().allMatch(c->c.state().equals("VALUE")&&c.text().equals(value.getValue())));
        }
        var response=mvc.perform(get("/admin/document-templates").with(user("admin")).param("templateId",template).param("tab","mapping").param("occurrenceId",occurrence)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(response.contains("발생 4곳 · 확정 4/4"));assertTrue(response.contains("매핑 수정"));assertTrue(response.contains("data-mapping-fields disabled=\"disabled\""));assertFalse(response.contains("입력 확인 완료"));
        for(var row:db.queryForList("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=?",template))assertTrue(response.contains("occurrenceId="+row.get("occurrence_id")));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->review.confirmGroup("reader",template,request)).getStatusCode().value());
    }
    @Test void partialMappingsMergeWithoutDeletingHistoricalBindingsAndOtherPositionChangesConflict()throws Exception {
        source("$$보관온도$$",3,0);String occurrence=first();
        review.confirm("admin",template,Map.of("occurrenceId",occurrence,"fieldId",field("project.stability_temperature"),"catalogRevisionId",catalog,"revision","0","reason","기존 위치 검토"));
        var stale=form(occurrence,"project.stability_temperature");String other=db.queryForObject("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=? AND occurrence_id<>? LIMIT 1",String.class,template,occurrence);
        db.update("UPDATE bda_template_marker_occurrence SET row_revision=row_revision+1 WHERE occurrence_id=?",other);
        int before=audit();assertEquals(409,assertThrows(ResponseStatusException.class,()->review.confirmGroup("admin",template,stale)).getStatusCode().value());assertEquals(before,audit());
        review.confirmGroup("admin",template,form(occurrence,"project.stability_temperature"));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM bda_template_binding_group WHERE template_id=?",Integer.class,template));
        assertEquals(1,db.queryForObject("SELECT COUNT(DISTINCT binding_group_id) FROM bda_template_marker_occurrence WHERE template_id=?",Integer.class,template));
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'",Integer.class,template));
    }
    @Test void automaticGroupDecisionCoversMatchingFollowupPositionsAndReportsAllTouchedLocations()throws Exception {
        source("$$보관온도$$",1,0,3);var plan=review.automaticPlan("admin",template);assertEquals(1,plan.get("total"));
        var ticks=new java.util.ArrayList<TemplateMappingProgress.Tick>();var result=review.confirmAutomatic("admin",template,revision(),"범위 밖의 동일 의미도 함께 검증",ticks::add);
        assertTrue(ticks.stream().allMatch(t->t.total()==4));assertEquals(4,ticks.get(ticks.size()-1).processed());
        assertEquals(4,result.get("confirmed"));assertEquals(4,result.get("total"));assertEquals(1,result.get("firstPhaseTargets"));
        assertEquals(1,db.queryForObject("SELECT COUNT(DISTINCT binding_group_id) FROM bda_template_marker_occurrence WHERE template_id=?",Integer.class,template));
        int audit=audit();var retry=review.confirmAutomatic("admin",template,revision(),"재전송");assertEquals(4,retry.get("unchanged"));assertEquals(audit,audit());
    }
    @Test void explicitRoleChangeRequiresReasonAndNeverChangesOldCompileOrSilentlyAutoOverwrites()throws Exception {
        source("$$bda_organization.name_ko$$",2,0);
        for(var row:db.queryForList("SELECT * FROM bda_template_marker_occurrence WHERE template_id=?",template))review.confirm("admin",template,Map.of("occurrenceId",row.get("occurrence_id").toString(),"fieldId",field("organization.test_facility.name_ko"),"catalogRevisionId",catalog,"revision","0","reason","기존 역할 확정"));
        assertEquals(1,review.model("admin",template,"mapping","","",0,first()).get("total"));
        var compile=review.compile("admin",template,revision(),"기존 원천 보존");String hash=db.queryForObject("SELECT manifest_hash FROM bda_word_program_compile WHERE compile_id=?",String.class,compile.get("compile_id"));
        var request=form(first(),"organization.sponsor.name_ko");assertEquals(409,assertThrows(ResponseStatusException.class,()->review.confirmGroup("admin",template,request)).getStatusCode().value());request.put("mode","UPDATE");assertEquals(422,assertThrows(ResponseStatusException.class,()->review.confirmGroup("admin",template,request)).getStatusCode().value());
        request.put("reason","기관 역할 정정");review.confirmGroup("admin",template,request);
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND g.field_key='organization.sponsor.name_ko'",Integer.class,template));
        assertEquals(hash,db.queryForObject("SELECT manifest_hash FROM bda_word_program_compile WHERE compile_id=?",String.class,compile.get("compile_id")));
        assertFalse(review.compiled("admin",template,compile.get("compile_id").toString()).manifest().isEmpty());
    }
    @Test void failedAuditRollsBackAllMembersAndCsrfIsRequired()throws Exception {
        source("$$보관온도$$",2,0);var request=form(first(),"project.stability_temperature");long revision=revision();
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_group CHECK(action<>'TEMPLATE_MAPPING_GROUP_CONFIRM')");
        try{assertThrows(Exception.class,()->review.confirmGroup("admin",template,request));assertEquals(revision,revision());assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_binding_group WHERE template_id=?",Integer.class,template));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'",Integer.class,template));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_group");}
        mvc.perform(post("/admin/document-templates/"+template+"/review/confirm").with(user("admin"))).andExpect(status().isForbidden());
        var post=post("/admin/document-templates/"+template+"/review/confirm").with(user("admin")).with(csrf());request.forEach(post::param);mvc.perform(post).andExpect(status().is3xxRedirection());
        db.update("UPDATE bda_document_template SET mapping_approval_state='MAPPED_APPROVED' WHERE template_id=?",template);
        assertEquals(422,assertThrows(ResponseStatusException.class,()->review.confirmGroup("admin",template,request)).getStatusCode().value());
    }
    @Test void migrationPublishesTheCompleteTemperatureContractWithoutRepublishingOnFreeze(){
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_field_alias WHERE alias_path='보관온도' AND field_definition_id=?",Integer.class,field("project.stability_temperature")));
        int before=db.queryForObject("SELECT COUNT(*) FROM bda_field_catalog_revision",Integer.class);tx.execute(s->fields.freeze());assertEquals(before,db.queryForObject("SELECT COUNT(*) FROM bda_field_catalog_revision",Integer.class));
        assertEquals(Set.of("project.stability_temperature"),TemplateOperationalSourceRules.fieldsForAlias("보관온도"));
        assertEquals("PROJECT_TEMPERATURE_LABEL",TemplateOperationalSourceRules.rule("project.stability_temperature").orElseThrow().adapter());
    }
}

package com.ibc.bda;

import com.ibc.bda.document.*;
import java.nio.file.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@SpringBootTest(properties={"spring.config.import=","spring.datasource.url=jdbc:h2:mem:auto_mapping;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=fixture","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.flyway.enabled=false"})
@ActiveProfiles("test")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class TemplateAutomaticMappingTest {
    static final String URL="jdbc:h2:mem:auto_mapping;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    @Autowired JdbcTemplate db;
    @Autowired TemplateV071Service inventory;
    @Autowired TemplateMappingReviewService review;
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    String template;
    @BeforeEach void fixture()throws Exception {
        String path=System.getenv("BDA_TEST_TEMPLATE");assumeTrue(path!=null&&!path.isBlank());
        var flyway=Flyway.configure().dataSource(URL,"sa","fixture").cleanDisabled(false).load();flyway.clean();flyway.migrate();
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('admin','unused','synthetic','admin@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");
        template=inventory.registerBaseline("admin",Files.readAllBytes(Path.of(path)));
    }
    long revision(){return db.queryForObject("SELECT row_revision FROM bda_document_template WHERE template_id=?",Long.class,template);}
    @Test void all95AreVerifiedAndConfirmedWithoutBusinessApprovalAndAreIdempotent()throws Exception{
        var plan=review.automaticPlan("admin",template);assertEquals(95,plan.get("total"));assertEquals(95L,plan.get("ready"));
        var ticks=new java.util.ArrayList<TemplateMappingProgress.Tick>();var saved=review.confirmAutomatic("admin",template,revision(),"합성 원천 검증 기술 확정",ticks::add);assertEquals(95,saved.get("confirmed"));
        assertEquals("CONNECTING",ticks.get(0).phase());assertEquals(0,ticks.get(0).processed());assertEquals("COMMITTING",ticks.get(ticks.size()-1).phase());assertEquals(95,ticks.get(ticks.size()-1).processed());int prior=0;for(var tick:ticks){assertEquals(95,tick.total());assertTrue(tick.processed()>=prior&&tick.processed()<=95);prior=tick.processed();assertNotEquals("COMPLETED",tick.phase(),"completion is published after the transaction commits");}
        assertEquals(95,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'",Integer.class,template));
        assertEquals("DRAFT",db.queryForObject("SELECT mapping_approval_state FROM bda_document_template WHERE template_id=?",String.class,template));
        assertFalse(db.queryForObject("SELECT official_release_allowed FROM bda_document_template WHERE template_id=?",Boolean.class,template));
        int audit=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
        var repeat=review.confirmAutomatic("admin",template,revision(),"중복 요청 검증");assertEquals(0,repeat.get("confirmed"));assertEquals(95,repeat.get("unchanged"));assertEquals(audit,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE physical_source_path='bda_document_field_value.value_text'",Integer.class));
        String token=java.util.UUID.randomUUID().toString();var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/document-templates/"+template+"/review/auto-confirm")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin"))
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .param("revision",String.valueOf(revision())).param("progressToken",token))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is3xxRedirection())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/admin/document-templates?templateId="+template+"&tab=mapping&saved")).andReturn();
        assertEquals(95,((java.util.Map<?,?>)response.getFlashMap().get("automaticMappingResult")).get("unchanged"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-templates/"+template+"/review/auto-confirm/progress/"+token).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin")))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control","no-store")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.state").value("COMPLETED")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.progress.unchanged").value(95));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-templates").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin")).param("templateId",template).param("tab","mapping").flashAttr("automaticMappingResult",response.getFlashMap().get("automaticMappingResult")))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("기존 확정 95곳"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("data-auto-progress")));
        assertEquals(audit,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
    }
    @Test void failedRevisionPublishesFailureWithoutConfirmedCounts()throws Exception{
        String token=java.util.UUID.randomUUID().toString();int before=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/document-templates/"+template+"/review/auto-confirm").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin")).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).header("X-BDA-Error-Popup","1").param("revision","-1").param("progressToken",token)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-templates/"+template+"/review/auto-confirm/progress/"+token).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.state").value("FAILED")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.progress.confirmed").value(0));assertEquals(before,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
    }
    @Test void staleMutableDefinitionRollsBackEveryMappingAndAudit(){
        db.update("UPDATE bda_field_definition SET physical_source_path=NULL WHERE field_key='method.detection'");
        int before=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
        assertThrows(ResponseStatusException.class,()->review.confirmAutomatic("admin",template,revision(),"원자성 검사"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'",Integer.class,template));
        assertEquals(before,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
    }
    @Test void automaticConfirmationDoesNotOverwriteADifferentManuallyConfirmedRole(){
        var row=db.queryForMap("SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND raw_marker='$$bda_organization.name_ko$$' ORDER BY occurrence_id LIMIT 1",template);
        String catalog=db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class);
        String sponsor=db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key='organization.sponsor.name_ko'",String.class);
        review.confirm("admin",template,java.util.Map.of("occurrenceId",row.get("occurrence_id").toString(),"revision","0","fieldId",sponsor,"catalogRevisionId",catalog,"reason","수동 기관 역할 검토"));
        var plan=review.automaticPlan("admin",template);assertEquals(94L,plan.get("ready"));int audit=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
        assertThrows(ResponseStatusException.class,()->review.confirmAutomatic("admin",template,revision(),"다른 수동 원천 보존"));
        assertEquals(audit,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class));
        assertEquals(sponsor,db.queryForObject("SELECT g.field_definition_id FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.occurrence_id=?",String.class,row.get("occurrence_id")));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND status='CONFIRMED'",Integer.class,template));
    }
    @Test void confirmedMappingsRestoreTheSavedFieldForAll95LocationsIncludingAmbiguousOrganizationNames()throws Exception{
        review.confirmAutomatic("admin",template,revision(),"표시 회귀 검증용 기술 확정");
        int audit=db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class);
        var saved=db.queryForList("SELECT o.occurrence_id,o.raw_marker,g.field_definition_id FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.template_id=o.template_id AND g.binding_group_id=o.binding_group_id WHERE o.template_id=? ORDER BY o.occurrence_id",template);
        assertEquals(95,saved.size());
        for(var binding:saved){
            var model=review.model("admin",template,"mapping","","",0,binding.get("occurrence_id").toString());
            var selected=(java.util.Map<?,?>)model.get("selectedOccurrence");
            assertEquals(binding.get("field_definition_id"),selected.get("field_definition_id"),binding.get("raw_marker").toString());
            @SuppressWarnings("unchecked") var choices=(java.util.List<java.util.Map<String,Object>>)model.get("fields");
            assertTrue(choices.stream().anyMatch(f->binding.get("field_definition_id").equals(f.get("field_definition_id"))),"the saved field is an available option");
        }
        var organization=saved.stream().filter(r->r.get("raw_marker").equals("$$bda_organization.name_ko$$")).findFirst().orElseThrow();
        var model=review.model("admin",template,"mapping","","",0,organization.get("occurrence_id").toString());
        assertTrue(((java.util.List<?>)model.get("suggestedFieldIds")).size()>1,"this case cannot infer the saved role from a single suggestion");
        var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-templates")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin"))
                .param("templateId",template).param("tab","mapping").param("occurrenceId",organization.get("occurrence_id").toString()))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andReturn().getResponse();
        var option=java.util.regex.Pattern.compile("<option\\b[^>]*value=\""+java.util.regex.Pattern.quote(organization.get("field_definition_id").toString())+"\"[^>]*>").matcher(response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(option.find());assertTrue(option.group().contains("selected=\"selected\""),"the saved role is rendered selected");
        assertTrue(option.group().contains("data-source=\"bda_organization.name_ko\""));
        assertTrue(option.group().contains("data-adapter=\"ORGANIZATION_NAME_KO\""));
        assertEquals(audit,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events",Integer.class),"opening mappings does not rewrite them");
    }
}

package com.ibc.bda;

import com.ibc.bda.document.DocumentService;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(properties={"spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.datasource.url=jdbc:h2:mem:organization_type_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=org-test-only"})
@org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrganizationTypeTest {
    @Autowired DocumentService documents;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;
    @BeforeAll void schema(){Flyway.configure().dataSource("jdbc:h2:mem:organization_type_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","org-test-only").load().migrate();
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('org-admin','unused','기관 관리자','org-admin@example.test',FALSE)");
        db.update("INSERT INTO user_system_roles VALUES('org-admin','SYSTEM_ADMIN')");db.update("INSERT INTO user_menu_action_permissions VALUES('org-admin','organizations','WRITE')");db.update("INSERT INTO user_menu_action_permissions VALUES('org-admin','organizations','DELETE')");db.update("INSERT INTO user_menu_action_permissions VALUES('org-admin','studies','WRITE')");
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('org-writer','unused','기관 작성자','writer@example.test',FALSE)");db.update("INSERT INTO user_system_roles VALUES('org-writer','ADMIN')");for(String action:List.of("VIEW","WRITE"))db.update("INSERT INTO user_menu_action_permissions VALUES('org-writer','organizations',?)",action);
    }
    @BeforeEach void clean(){for(String table:List.of("bda_audit_document_impact","bda_audit_impact","bda_audit_change","bda_study_organization","bda_study_user","bda_study_members","bda_study_clinical","bda_study","bda_organization"))db.update("DELETE FROM "+table);}
    Map<String,String> form(String type,String number){return new HashMap<>(Map.of("organizationType",type,"codeNumber",number,"nameKo","합성 기관","nameEn","Synthetic institution","active","true","reason","기관 등록 검증"));}
    @Test void prefixAndThreeDigitNumberAreStoredWithoutLosingZeroes(){
        String sponsor=documents.saveOrganization("org-admin",form("S","001")),facility=documents.saveOrganization("org-admin",form("B","001"));
        assertEquals("S001",db.queryForObject("SELECT organization_code FROM bda_organization WHERE organization_id=?",String.class,sponsor));
        assertEquals("B001",db.queryForObject("SELECT organization_code FROM bda_organization WHERE organization_id=?",String.class,facility));
        assertEquals("001",db.queryForObject("SELECT organization_number FROM bda_organization WHERE organization_id=?",String.class,sponsor));
        assertEquals("S",db.queryForObject("SELECT organization_type FROM bda_organization WHERE organization_id=?",String.class,sponsor));
    }
    @Test void directRequestsRequireKnownTypeAndExactlyThreeAsciiDigits(){
        for(String number:List.of("1","01","1234","-01","01A","１２３"))assertEquals(400,assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",form("S",number))).getStatusCode().value());
        assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",form("X","001")));
        var forged=form("S","001");forged.put("code","B001");assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",forged));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_organization",Integer.class));
    }
    @Test void duplicateCodeConflictsAndIdentityIsImmutable(){
        String id=documents.saveOrganization("org-admin",form("S","001"));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",form("S","001"))).getStatusCode().value());
        var update=form("S","001");update.put("organizationId",id);update.put("nameKo","수정 기관");update.put("revision","0");documents.saveOrganization("org-admin",update);
        update.put("organizationType","B");update.put("revision","1");assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",update));
        update.put("organizationType","S");update.put("codeNumber","002");assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",update));
        assertEquals("S001",db.queryForObject("SELECT organization_code FROM bda_organization WHERE organization_id=?",String.class,id));
    }
    @Test void migrationPreservesUnclassifiedLegacyCodesAndEditsRemainPossible(){
        String url="jdbc:h2:mem:organization_type_migration_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url,"sa","").target("8").load().migrate();var legacy=new JdbcTemplate(new DriverManagerDataSource(url,"sa",""));
        legacy.update("INSERT INTO bda_organization(organization_id,organization_code,name_ko,name_en) VALUES('legacy','S007','기존 기관','Legacy institution')");
        legacy.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('legacy-admin','unused','이전 관리자','legacy@example.test',FALSE)");legacy.update("INSERT INTO user_system_roles VALUES('legacy-admin','SYSTEM_ADMIN')");legacy.update("INSERT INTO user_menu_action_permissions VALUES('legacy-admin','organizations','WRITE')");
        Flyway.configure().dataSource(url,"sa","").load().migrate();assertNull(legacy.queryForObject("SELECT organization_type FROM bda_organization WHERE organization_id='legacy'",String.class));
        assertEquals(1,legacy.queryForObject("SELECT COUNT(*) FROM user_menu_action_permissions WHERE user_id='legacy-admin' AND menu_id='organizations' AND action_code='DELETE'",Integer.class));assertEquals(1L,legacy.queryForObject("SELECT row_revision FROM users WHERE user_id='legacy-admin'",Long.class));assertEquals(1,legacy.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE actor_id='SYSTEM_MIGRATION' AND target_id='legacy-admin'",Integer.class));
        assertEquals("S007",legacy.queryForObject("SELECT organization_code FROM bda_organization WHERE organization_id='legacy'",String.class));
        db.update("INSERT INTO bda_organization(organization_id,organization_code,name_ko,name_en) VALUES('legacy','OLD_FACILITY','기존 기관','Legacy institution')");
        var edit=form("","");edit.put("organizationId","legacy");edit.put("code","OLD_FACILITY");edit.put("revision","0");documents.saveOrganization("org-admin",edit);
        assertNull(db.queryForObject("SELECT organization_type FROM bda_organization WHERE organization_id='legacy'",String.class));
    }
    @Test void registrationScreenExposesTypeAndNumberWithDerivedPreview()throws Exception{
        mvc.perform(get("/admin/organizations").with(user("org-admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("name=\"organizationType\""))).andExpect(content().string(containsString("name=\"codeNumber\""))).andExpect(content().string(containsString("data-organization-code-preview")));
        mvc.perform(post("/admin/organizations/save").with(user("org-admin")).param("organizationType","S").param("codeNumber","001")).andExpect(status().isForbidden());
    }
    @Test void initialRegistrationHasDefaultAuditReasonAndOnlyEditsRequireInput()throws Exception{
        var f=form("S","001");f.remove("reason");String id=documents.saveOrganization("org-admin",f);
        assertEquals("신규저장",db.queryForObject("SELECT reason FROM ba_audit_events WHERE target_id=? AND action='ORGANIZATION_SAVE'",String.class,id));
        f.put("organizationId",id);f.put("revision","0");assertThrows(ResponseStatusException.class,()->documents.saveOrganization("org-admin",f));
        assertEquals(0L,db.queryForObject("SELECT row_revision FROM bda_organization WHERE organization_id=?",Long.class,id));
        String page=mvc.perform(get("/admin/organizations").with(user("org-admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String create=page.substring(page.indexOf("<h2>기관 등록</h2>"));assertTrue(create.contains("name=\"reason\" value=\"신규저장\""));assertFalse(create.contains("변경 사유"));assertTrue(page.contains("기관 삭제"));
    }
    @Test void unusedOrganizationDeletionRequiresPermissionCsrfAndLatestRevision()throws Exception{
        String id=documents.saveOrganization("org-admin",form("S","001"));
        mvc.perform(post("/admin/organizations/"+id+"/delete").with(user("org-admin")).param("revision","0").param("reason","미사용 기관 정리")).andExpect(status().isForbidden());
        assertThrows(ResponseStatusException.class,()->documents.deleteOrganization("org-writer",id,0,"권한 없음"));
        var edit=form("S","001");edit.put("organizationId",id);edit.put("revision","0");documents.saveOrganization("org-admin",edit);
        assertThrows(ResponseStatusException.class,()->documents.deleteOrganization("org-admin",id,0,"이전 화면"));assertThrows(ResponseStatusException.class,()->documents.deleteOrganization("org-admin",id,1,""));
        mvc.perform(post("/admin/organizations/"+id+"/delete").with(user("org-admin")).with(csrf()).param("revision","1").param("reason","미사용 기관 정리")).andExpect(status().is3xxRedirection());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_organization WHERE organization_id=?",Integer.class,id));assertEquals("미사용 기관 정리",db.queryForObject("SELECT reason FROM ba_audit_events WHERE target_id=? AND action='ORGANIZATION_DELETE'",String.class,id));
    }
    @Test void referencedOrganizationCannotBeDeleted(){
        String id=documents.saveOrganization("org-admin",form("B","001"));documents.saveStudy("org-admin",Map.of("studyNo","ORG-DELETE-REF","title","기관 참조 과제","TEST_FACILITY",id));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->documents.deleteOrganization("org-admin",id,0,"삭제 시도")).getStatusCode().value());assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_organization WHERE organization_id=?",Integer.class,id));
    }
    @Test void deletionAuditFailureRestoresOrganization(){
        String id=documents.saveOrganization("org-admin",form("B","001"));db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_org_delete CHECK(reason <> 'reject org deletion')");
        try{assertThrows(Exception.class,()->documents.deleteOrganization("org-admin",id,0,"reject org deletion"));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_organization WHERE organization_id=?",Integer.class,id));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_org_delete");}
    }
}

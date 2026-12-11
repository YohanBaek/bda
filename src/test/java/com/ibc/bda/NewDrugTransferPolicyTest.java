package com.ibc.bda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ibc.bda.document.NewDrugTransferPolicy;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Consultation item 4: an unset new-drug flag is protected; only LOCAL AI may receive its data. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:new_drug;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=new-drug-test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"})
@ActiveProfiles("test")
class NewDrugTransferPolicyTest {

    static final String URL = "jdbc:h2:mem:new_drug;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Autowired JdbcTemplate db;
    @Autowired NewDrugTransferPolicy policy;
    @Autowired PlatformTransactionManager manager;

    @BeforeEach
    void schema() {
        var flyway = Flyway.configure().dataSource(URL, "sa", "new-drug-test").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES('author','unused','합성작성자','author@example.test',FALSE)");
        db.update("INSERT INTO bda_project(project_id,project_no,title,created_by) VALUES('p1','P-SYN-1','합성 과제','author')");
        db.update("INSERT INTO ba_ai_services(service_id,service_code,service_name,provider_type,adapter_type,service_kind,base_url,auth_type,external_transfer_allowed) "
                + "VALUES('local','LOCAL_MOCK','사내 모의','MOCK','MOCK','LOCAL','mock://local','NONE',FALSE)");
        db.update("INSERT INTO ba_ai_services(service_id,service_code,service_name,provider_type,adapter_type,service_kind,base_url,auth_type,external_transfer_allowed) "
                + "VALUES('external','EXTERNAL_SYN','외부 합성','OPENAI','OPENAI','EXTERNAL','https://api.openai.com/v1','API_KEY',TRUE)");
    }

    @Test
    void unsetNewDrugFlagIsProtected() {
        var protection = policy.protection("p1");
        assertEquals("UNSET", protection.newDrugState());
        assertTrue(protection.protectedProject());
    }

    @Test
    void localAiIsAllowedAndExternalAiIsRefusedAndAudited() {
        policy.requireAiTransferAllowed("author", "p1", "local", "표준품 성적서 추출");
        var refused = assertThrows(ResponseStatusException.class, () -> inTransaction(() -> policy.requireAiTransferAllowed("author", "p1", "external", "표준품 성적서 추출")));
        assertEquals(422, refused.getStatusCode().value());
        assertTrue(refused.getReason().startsWith(NewDrugTransferPolicy.BLOCKED));
        assertEquals(1, blockedEvents(), "the refusal is audited although the request is rolled back");
    }

    @Test
    void externalChemistryLookupIsRefused() {
        var refused = assertThrows(ResponseStatusException.class, () -> policy.requireExternalLookupAllowed("author", "p1", "CAS_STRUCTURE", "CAS로 분자식 조회"));
        assertEquals(422, refused.getStatusCode().value());
        assertEquals(1, blockedEvents());
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action=? AND target_type='PROJECT' AND target_id='p1'", Integer.class, NewDrugTransferPolicy.BLOCKED));
    }

    @Test
    void newDrugYesIsProtectedAndNoUsesTheServiceRule() {
        db.update("UPDATE bda_project SET new_drug_state='YES' WHERE project_id='p1'");
        assertTrue(policy.protection("p1").protectedProject());
        assertThrows(ResponseStatusException.class, () -> inTransaction(() -> policy.requireAiTransferAllowed("author", "p1", "external", "결과 파일 추출")));
        db.update("UPDATE bda_project SET new_drug_state='NO' WHERE project_id='p1'");
        assertEquals("NO", policy.protection("p1").newDrugState());
        policy.requireAiTransferAllowed("author", "p1", "external", "결과 파일 추출");
        policy.requireExternalLookupAllowed("author", "p1", "CAS_STRUCTURE", "CAS로 분자식 조회");
        db.update("UPDATE ba_ai_services SET external_transfer_allowed=FALSE WHERE service_id='external'");
        var refused = assertThrows(ResponseStatusException.class, () -> policy.requireAiTransferAllowed("author", "p1", "external", "결과 파일 추출"));
        assertTrue(refused.getReason().startsWith("AI_EXTERNAL_TRANSFER_NOT_ALLOWED"), "a non-new-drug project still needs the service's external-transfer setting");
        assertEquals(1, blockedEvents(), "only the new-drug refusal is audited as a new-drug block");
    }

    @Test
    void v49AddsThreeUnsetFlagsAndRejectsOtherValues() {
        var row = db.queryForMap("SELECT new_drug_state,single_formulation_state,concomitant_drug_state FROM bda_project WHERE project_id='p1'");
        assertTrue(row.values().stream().allMatch(java.util.Objects::isNull), "existing projects stay not-entered");
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> db.update("UPDATE bda_project SET single_formulation_state='MAYBE' WHERE project_id='p1'"));
        db.update("UPDATE bda_project SET single_formulation_state='YES',concomitant_drug_state='NO' WHERE project_id='p1'");
        assertEquals(49, db.queryForObject("SELECT MAX(CAST(version AS INT)) FROM \"flyway_schema_history\" WHERE success=TRUE", Integer.class));
    }

    @Test
    void unknownProjectIsNotFound() {
        var missing = assertThrows(ResponseStatusException.class, () -> policy.protection("none"));
        assertEquals(404, missing.getStatusCode().value());
    }

    private int blockedEvents() {
        return db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action=?", Integer.class, NewDrugTransferPolicy.BLOCKED);
    }

    private void inTransaction(Runnable work) {
        new TransactionTemplate(manager).executeWithoutResult(status -> work.run());
    }
}

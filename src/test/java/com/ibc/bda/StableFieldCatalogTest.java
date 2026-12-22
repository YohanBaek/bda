package com.ibc.bda;

import com.ibc.bda.document.DocxInspector;
import com.ibc.bda.document.StableFieldCatalog;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

/** Existing V36 records are created before every V37 upgrade, never reconstructed after it. */
@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:stable_catalog;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa","spring.datasource.password=stable-catalog-test",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'"
})
@org.springframework.test.context.ActiveProfiles("test")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class StableFieldCatalogTest {
    private static final String URL="jdbc:h2:mem:stable_catalog;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    private static final JsonMapper JSON=JsonMapper.builder().build();
    @Autowired JdbcTemplate db;
    @Autowired StableFieldCatalog catalog;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired com.ibc.bda.document.MappingSnapshotCatalog mappingSnapshots;
    private List<Map<String,Object>> oldDocumentSnapshots,oldMappingSnapshots,oldFields,oldDefinitions;
    private final byte[] originalBytes="unchanged legacy template bytes".getBytes(StandardCharsets.UTF_8);
    private final String frozenInput="{\"schemaVersion\":7,\"legacy\":true,\"field_value\":\"previous value\"}";
    private final String frozenMapping="{\"outline_revision\":4,\"fields\":[{\"field_key\":\"records.retention_note\"}]}";

    Flyway flyway(String target) {
        var config=Flyway.configure().dataSource(URL,"sa","stable-catalog-test").cleanDisabled(false);
        if(target!=null)config.target(target);
        return config.load();
    }

    @BeforeEach void upgradeExistingRecords() {
        flyway(null).clean();flyway("36").migrate();
        // Simulate the reviewed pre-existing dictionary; runtime/import setup supplies some keys.
        try(InputStream input=getClass().getResourceAsStream("/db/catalog/v021-existing-field-identities.json")) {
            Map<?,?> seed=JSON.readValue(input,Map.class);
            for(Object value:(List<?>)seed.get("fields")) {
                String key=((Map<?,?>)value).get("field_key").toString();
                if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=?",Integer.class,key)==0)
                    db.update("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path) VALUES(?,?,'TEXT','STUDY_FIELD','')",key,key);
            }
        }catch(Exception e){throw new IllegalStateException("Reviewed legacy fixture unavailable",e);}
        for(String user:List.of("admin","reader","writer","outsider")) {
            db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",user,user,user+"@example.test");
            db.update("INSERT INTO user_system_roles VALUES(?,?)",user,user.equals("admin")?"SYSTEM_ADMIN":"USER");
        }
        for(String user:List.of("reader","writer"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'document-mappings','VIEW')",user);
        db.update("INSERT INTO user_menu_action_permissions VALUES('writer','document-mappings','WRITE')");
        db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES('legacy-source',?,?,?)",originalBytes,hash(originalBytes),originalBytes.length);
        byte[] mappingBytes=frozenMapping.getBytes(StandardCharsets.UTF_8);
        db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES('legacy-mapping',?,?,?)",mappingBytes,hash(mappingBytes),mappingBytes.length);
        db.update("INSERT INTO bda_document_template(template_id,document_type,form_no,effective_date,template_revision,status,storage_object_id,sha256,file_name,section_count,inspection_json,created_by) VALUES('legacy-template','METHOD_VALIDATION_PROTOCOL','FORM-LEGACY','2026-04-30',1,'APPROVED','legacy-source',?,'legacy.docx',0,'{}','admin')",hash(originalBytes));
        db.update("INSERT INTO bda_study(study_id,study_no,title,created_by) VALUES('legacy-study','LEGACY-ONLY','existing study','admin')");
        db.update("INSERT INTO bda_study_document(document_id,study_id,document_type,template_id,template_sha256,protocol_no,version_no,draft_revision,status,payload_json,created_by) VALUES('legacy-document','legacy-study','METHOD_VALIDATION_PROTOCOL','legacy-template',?,'LEGACY-P',1,4,'APPROVED','{\"purpose\":\"previous purpose\"}','admin')",hash(originalBytes));
        db.update("INSERT INTO bda_study_field(document_id,field_key,value_state,value_text,entered_by,row_revision) VALUES('legacy-document','records.retention_note','VALUE','previous value','admin',3)");
        db.update("INSERT INTO bda_document_snapshot(snapshot_id,document_id,draft_revision,payload_schema_version,content_json,sha256,created_by) VALUES('legacy-input','legacy-document',4,7,?,?,'admin')",frozenInput,hash(frozenInput));
        db.update("INSERT INTO bda_mapping_snapshot(mapping_snapshot_id,template_id,outline_revision,definition_hash,storage_object_id,created_by) VALUES('legacy-map','legacy-template',4,?,'legacy-mapping','admin')",hash(frozenMapping));
        db.update("INSERT INTO bda_template_binding_group(binding_group_id,template_id,binding_group_key,field_key,selector_json,read_adapter_id,scope_semantics,created_by,updated_by) VALUES('legacy-group','legacy-template','FIELD:project.analyte_name','project.analyte_name','{}','STRING','BODY','admin','admin')");
        oldDocumentSnapshots=db.queryForList("SELECT * FROM bda_document_snapshot ORDER BY snapshot_id");
        oldMappingSnapshots=db.queryForList("SELECT * FROM bda_mapping_snapshot ORDER BY mapping_snapshot_id");
        oldFields=db.queryForList("SELECT * FROM bda_study_field ORDER BY document_id,field_key");
        oldDefinitions=db.queryForList("SELECT field_key,label,value_type,authority_type,authority_path,dimension_code,na_allowed,required_value,editable,row_revision,physical_source_path,read_adapter_id,selector_json FROM bda_field_definition ORDER BY field_key");
        // This class tests V36 -> V37 allocation only; later phases may intentionally register new fields.
        flyway("37").migrate();
    }

    private String hash(String value){return hash(value.getBytes(StandardCharsets.UTF_8));}
    private String hash(byte[] value){return DocxInspector.hash(value);}
    private int count(String table){return db.queryForObject("SELECT COUNT(*) FROM "+table,Integer.class);}
    private String id(String key){return db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key=?",String.class,key);}
    private String currentRevision(){return db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class);}
    private ResponseStatusException status(int expected,Runnable action){var error=assertThrows(ResponseStatusException.class,action::run);assertEquals(expected,error.getStatusCode().value());return error;}

    @Test void candidateIdsAreAdoptedForExistingDefinitionsWithoutRegisteringProposedFields() throws Exception {
        Map<?,?> seed;
        try(InputStream input=getClass().getResourceAsStream("/db/catalog/v021-existing-field-identities.json")) {
            assertNotNull(input);seed=JSON.readValue(input,Map.class);
        }
        var fields=(List<?>)seed.get("fields");assertEquals(54,fields.size());
        for(Object value:fields){var field=(Map<?,?>)value;assertEquals(field.get("field_definition_id"),id(field.get("field_key").toString()));assertEquals(field.get("immutable_allocation_key"),db.queryForObject("SELECT immutable_allocation_key FROM bda_field_definition WHERE field_key=?",String.class,field.get("field_key")));}
        assertEquals(oldDefinitions.size(),count("bda_field_definition"));
        assertEquals(oldDefinitions.size(),db.queryForObject("SELECT COUNT(DISTINCT field_definition_id) FROM bda_field_definition",Integer.class));
        for(String value:db.queryForList("SELECT field_definition_id FROM bda_field_definition",String.class))assertDoesNotThrow(()->UUID.fromString(value));
        for(String key:List.of("mvp.draft_label","mvp.purpose.full","mvp.purpose.partial","mvp.method.description.full","mvp.method.description.partial","role.analysis_director.label","role.operation_director.label","phase1.assay_volume.unit_symbol","solutions.standard_stock_concentration","mvp.method.guidelines","mvp.method.benchtop_condition","mvp.biomatrix.plasma.description","mvp.biomatrix.plasma.pooled","mvp.biomatrix.plasma.individual","mvp.biomatrix.plasma.special","mvp.biomatrix.whole_blood.description","mvp.biomatrix.whole_blood.pooled"))assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE field_key=?",Integer.class,key),key);
    }

    @Test void upgradePreservesOriginalFilesValuesAndAllHistoricalSnapshotBytes() {
        assertEquals(oldDefinitions,db.queryForList("SELECT field_key,label,value_type,authority_type,authority_path,dimension_code,na_allowed,required_value,editable,row_revision,physical_source_path,read_adapter_id,selector_json FROM bda_field_definition ORDER BY field_key"));
        assertEquals(oldDocumentSnapshots,db.queryForList("SELECT * FROM bda_document_snapshot ORDER BY snapshot_id"));
        assertEquals(oldMappingSnapshots,db.queryForList("SELECT * FROM bda_mapping_snapshot ORDER BY mapping_snapshot_id"));
        assertEquals(oldFields,db.queryForList("SELECT * FROM bda_study_field ORDER BY document_id,field_key"));
        assertArrayEquals(originalBytes,db.queryForObject("SELECT content FROM bda_storage_object WHERE object_id='legacy-source'",byte[].class));
        assertArrayEquals(frozenMapping.getBytes(StandardCharsets.UTF_8),db.queryForObject("SELECT content FROM bda_storage_object WHERE object_id='legacy-mapping'",byte[].class));
        assertEquals("APPROVED",db.queryForObject("SELECT status FROM bda_study_document WHERE document_id='legacy-document'",String.class));
        assertEquals(4L,db.queryForObject("SELECT draft_revision FROM bda_study_document WHERE document_id='legacy-document'",Long.class));
        assertEquals(id("project.analyte_name"),db.queryForObject("SELECT field_definition_id FROM bda_template_binding_group WHERE binding_group_id='legacy-group'",String.class));
        assertEquals(currentRevision(),db.queryForObject("SELECT catalog_revision_id FROM bda_template_binding_group WHERE binding_group_id='legacy-group'",String.class));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM system_codes WHERE group_code='UNIT'",Integer.class));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_analysis_code_group WHERE group_key='UNIT'",Integer.class));
    }

    @Test void identityAndAllocationAreImmutableWhileDisplayAndSourceMetadataCanChange() {
        String key="project.analyte_name",identity=id(key);
        assertThrows(DataAccessException.class,()->db.update("UPDATE bda_field_definition SET field_definition_id=? WHERE field_key=?",UUID.randomUUID().toString(),key));
        assertThrows(DataAccessException.class,()->db.update("UPDATE bda_field_definition SET immutable_allocation_key='another-meaning' WHERE field_key=?",key));
        assertThrows(DataAccessException.class,()->db.update("DELETE FROM bda_field_definition WHERE field_key='phase1.weighting'"));
        db.update("UPDATE bda_field_definition SET label='renamed display',physical_source_path='renamed_table.renamed_column',row_revision=row_revision+1 WHERE field_key=?",key);
        assertEquals(identity,id(key));
        assertEquals("semantic:"+key,db.queryForObject("SELECT immutable_allocation_key FROM bda_field_definition WHERE field_key=?",String.class,key));
    }

    @Test void frozenCatalogAndEntriesAreAppendOnlyAndHistoricalResolutionUsesOldDefinition() {
        String previous=currentRevision();String raw=db.queryForObject("SELECT content_json FROM bda_field_catalog_revision WHERE catalog_revision_id=?",String.class,previous);
        String previousLabel=db.queryForObject("SELECT label FROM bda_field_definition WHERE field_key='project.analyte_name'",String.class);
        assertEquals(hash(raw),db.queryForObject("SELECT sha256 FROM bda_field_catalog_revision WHERE catalog_revision_id=?",String.class,previous));
        assertThrows(DataAccessException.class,()->db.update("UPDATE bda_field_catalog_revision SET publication_reason='rewritten' WHERE catalog_revision_id=?",previous));
        assertThrows(DataAccessException.class,()->db.update("DELETE FROM bda_field_catalog_entry WHERE catalog_revision_id=?",previous));
        db.update("UPDATE bda_field_definition SET label='new label',row_revision=row_revision+1 WHERE field_key='project.analyte_name'");
        catalog.publish("admin","출력 표시명 변경 반영");
        assertNotEquals(previous,currentRevision());assertEquals(2,count("bda_field_catalog_revision"));
        assertEquals(raw,db.queryForObject("SELECT content_json FROM bda_field_catalog_revision WHERE catalog_revision_id=?",String.class,previous));
        assertEquals(previousLabel,catalog.resolve("admin","project.analyte_name",previous).get("label"));
        assertEquals("new label",catalog.resolve("admin","project.analyte_name","").get("label"));
        assertEquals(id("project.analyte_name"),catalog.resolve("admin","project.analyte_name","").get("field_definition_id"));
    }

    @Test void sharedPhysicalAliasesAreRejectedWithoutCollapsingRoles() {
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_field_alias WHERE alias_path='users.user_name'",Integer.class));
        assertNotEquals(id("person.analysis_lead"),id("person.analyst"));
        assertTrue(status(422,()->catalog.resolve("admin","users.user_name","")).getReason().contains("AMBIGUOUS_FIELD_ALIAS"));
        assertTrue(status(422,()->catalog.resolve("admin","missing.unregistered","")).getReason().contains("FIELD_NOT_REGISTERED"));
        assertEquals(id("project.analyte_name"),catalog.resolve("admin","bda_project.analyte_name","").get("field_definition_id"));
    }

    @Test void retiredAliasKeepsPermanentOwnershipAndOldRevisionStillResolves() {
        String alias="project.original_analyte",owner=id("project.analyte_name");
        catalog.addAlias("admin",owner,alias,"기존 표시 경로 호환 등록");catalog.publish("admin","별칭 등록 반영");
        String registeredRevision=currentRevision();assertEquals(owner,catalog.resolve("admin",alias,"").get("field_definition_id"));
        catalog.retireAlias("admin",alias,"신규 입력에서 사용 중지");catalog.publish("admin","별칭 중지 반영");
        assertTrue(status(422,()->catalog.resolve("admin",alias,"")).getReason().contains("FIELD_ALIAS_RETIRED"));
        assertEquals(owner,catalog.resolve("admin",alias,registeredRevision).get("field_definition_id"));
        status(409,()->catalog.addAlias("admin",id("project.study_no"),alias,"다른 의미에 재할당 시도"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE bda_field_alias SET field_definition_id=? WHERE alias_path=?",id("project.study_no"),alias));
        assertThrows(DataAccessException.class,()->db.update("UPDATE bda_field_alias SET alias_path='renamed.alias' WHERE alias_path=?",alias));
        assertThrows(DataAccessException.class,()->db.update("DELETE FROM bda_field_alias WHERE alias_path=?",alias));
        catalog.addAlias("admin",owner,alias,"동일 의미로 재사용 허용");catalog.publish("admin","동일 소유자 재활성화 반영");
        assertEquals(owner,catalog.resolve("admin",alias,"").get("field_definition_id"));
    }

    @Test void writeAndReadPermissionsRemainSeparateForTheExistingMenu() {
        assertNotNull(catalog.browse("reader","분석"));
        assertNotNull(catalog.resolve("reader","project.analyte_name",""));
        status(403,()->catalog.browse("outsider",""));status(403,()->catalog.resolve("outsider","project.analyte_name",""));
        status(403,()->catalog.addAlias("reader",id("project.analyte_name"),"project.reader_forbidden","권한 확인"));
        status(403,()->catalog.retireAlias("reader","project.analyte_name","권한 확인"));
        status(403,()->catalog.publish("reader","권한 확인"));
        catalog.addAlias("writer",id("project.analyte_name"),"project.writer_allowed","명시적 수정 권한 확인");
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM bda_field_alias WHERE alias_path='project.writer_allowed'",Integer.class));
    }

    @Test void failedAuditRollsBackAliasAndAnyRevisionPublication() {
        int revisions=count("bda_field_catalog_revision");
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_catalog_actor CHECK(actor_id IS NULL OR actor_id<>'admin')");
        try {
            assertThrows(DataAccessException.class,()->catalog.addAlias("admin",id("project.analyte_name"),"project.rollback_alias","감사 장애 원자성 확인"));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM bda_field_alias WHERE alias_path='project.rollback_alias'",Integer.class));
            assertEquals(revisions,count("bda_field_catalog_revision"));
        }finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_catalog_actor");}
    }

    @Test void noChangeDoesNotCreateDuplicateCatalogAndFreezeRequiresTransaction() {
        String revision=currentRevision();int events=count("ba_audit_events");
        catalog.publish("admin","변경 없음 확인");assertEquals(revision,currentRevision());assertEquals(1,count("bda_field_catalog_revision"));
        assertEquals(events,count("ba_audit_events"));
        assertThrows(IllegalStateException.class,()->catalog.freeze());
        assertNotNull(new TransactionTemplate(transactionManager).execute(status->catalog.freeze()));
        assertEquals(revision,currentRevision());
    }

    @Test void aliasStateConstraintRejectsUnknownStateAcrossConnections() {
        assertThrows(DataAccessException.class,()->db.update("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) VALUES('project.bad_state',?,'UNKNOWN')",id("project.analyte_name")));
    }

    @Test void catalogRoutesKeepCsrfPermissionsAndPopupCodes()throws Exception {
        var reader=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("reader");
        var admin=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-mappings/field-catalog21").with(reader))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.state").value("REFERENCE_METADATA_ONLY"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/document-mappings/field-catalog21/aliases").with(admin).param("fieldId",id("project.analyte_name")).param("alias","project.csrf_protected"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/document-mappings/field-catalog21/resolve").with(reader).header("X-BDA-Error-Popup","1").param("alias","users.user_name"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnprocessableEntity())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value("AMBIGUOUS_FIELD_ALIAS"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-BDA-Error","true"));
    }

    @Test void newMappingSnapshotsPinCatalogAndOldMappingIsNeverRehydrated() {
        var tx=new TransactionTemplate(transactionManager);
        var first=tx.execute(status->mappingSnapshots.freeze("admin","legacy-template"));
        String id=first.get("mappingSnapshotId").toString(),frozen=mappingSnapshots.content(id);
        Map<?,?> body=JSON.readValue(frozen,Map.class);Map<?,?> catalogRef=(Map<?,?>)body.get("fieldCatalog");
        assertEquals(currentRevision(),catalogRef.get("catalogRevisionId"));
        for(Object value:(List<?>)body.get("fields")){
            Map<?,?> field=(Map<?,?>)value;assertNotNull(field.get("field_definition_id"));assertNotNull(field.get("catalog_entry_sha256"));assertEquals(currentRevision(),field.get("catalog_revision_id"));
        }
        db.update("UPDATE bda_field_definition SET label='later metadata' WHERE field_key='project.analyte_name'");
        var next=tx.execute(status->mappingSnapshots.freeze("admin","legacy-template"));
        assertNotEquals(id,next.get("mappingSnapshotId"));assertEquals(frozen,mappingSnapshots.content(id));
        assertEquals(frozenMapping,mappingSnapshots.content("legacy-map"));
    }

    @Test void logicalAndPhysicalRenameRetainAllocatedIdAndOldAliasOwnership() {
        String original=id("phase1.weighting");
        db.update("UPDATE bda_field_definition SET field_key='phase1.weighting_v2',physical_source_path='renamed_table.renamed_column' WHERE field_key='phase1.weighting'");
        catalog.publish("admin","명칭과 물리 원천 변경 시험");
        assertEquals(original,id("phase1.weighting_v2"));
        assertEquals(original,catalog.resolve("admin","phase1.weighting","").get("field_definition_id"));
        assertEquals(original,catalog.resolve("admin","phase1.weighting_v2","").get("field_definition_id"));
    }
    @Test void registeredKoreanAliasesResolveToStableFieldsAndCannotChangeOwners() {
        flyway(null).migrate();
        assertEquals(id("project.species"),catalog.resolve("admin","종","").get("field_definition_id"));
        assertEquals(id("project.validation_type"),catalog.resolve("admin","분석구분","").get("field_definition_id"));
        String revision=catalog.browse("admin","").get("catalogRevisionId").toString();
        assertThrows(ResponseStatusException.class,()->catalog.addAlias("admin",id("project.matrix"),"종","별칭 재사용 금지"));
        assertEquals(revision,catalog.browse("admin","").get("catalogRevisionId"));
        new TransactionTemplate(transactionManager).execute(status->{assertEquals(revision,catalog.freeze().get("catalogRevisionId"),"V55 publishes a complete catalog including the new semantic alias");return null;});
    }
}

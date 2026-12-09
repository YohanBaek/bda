package com.ibc.bda;

import com.ibc.bda.ai.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import java.nio.file.*;import java.sql.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AiCrmImportTest {
    @TempDir Path directory;
    private Connection source,target;private AiCredentials credentials;private AiCrmImporter importer;
    private final AiEndpointPolicy endpoints=new AiEndpointPolicy("http://192.168.2.121:11434","");
    @BeforeEach void setup()throws Exception{
        String url="jdbc:h2:mem:import_"+UUID.randomUUID()+";MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url,"sa","synthetic").load().migrate();target=DriverManager.getConnection(url,"sa","synthetic");
        source=DriverManager.getConnection("jdbc:h2:mem:source_"+UUID.randomUUID()+";MODE=MariaDB;DATABASE_TO_LOWER=TRUE","sa","synthetic");
        source.createStatement().execute("CREATE TABLE ai_service(service_id BIGINT PRIMARY KEY,service_code VARCHAR(40),service_name VARCHAR(100),provider_type VARCHAR(30),adapter_type VARCHAR(30),service_kind VARCHAR(12),base_url VARCHAR(300),auth_type VARCHAR(12),credential_ref TEXT,enabled BOOLEAN,external_transfer_allowed BOOLEAN,connection_status VARCHAR(30),auth_status VARCHAR(30))");
        source.createStatement().execute("CREATE TABLE ai_model(model_id BIGINT PRIMARY KEY,service_id BIGINT,model_code VARCHAR(200),display_name VARCHAR(200),provider_availability VARCHAR(20),enabled BOOLEAN,default_model BOOLEAN,generation_test_status VARCHAR(20),context_window_tokens INT,allowed_options_json TEXT)");
        source.createStatement().execute("CREATE TABLE ai_task_policy(task_code VARCHAR(30),default_service_id BIGINT)");
        source.createStatement().execute("INSERT INTO ai_service VALUES(1,'OLLAMA_INTERNAL','사내 AI','OLLAMA','OLLAMA','LOCAL','http://192.168.2.121:11434','NONE',NULL,TRUE,FALSE,'CONNECTED','NOT_REQUIRED'),(2,'GEMINI','Gemini','GEMINI','GEMINI','EXTERNAL','https://generativelanguage.googleapis.com/v1beta','API_KEY','synthetic-import-api-key',TRUE,TRUE,'CONNECTED','AUTHENTICATED')");
        source.createStatement().execute("INSERT INTO ai_model VALUES(10,1,'qwen-test','사내 기본 모델','AVAILABLE',TRUE,TRUE,'SUCCEEDED',8192,'{}'),(20,2,'gemini-test','Gemini 기본 모델','AVAILABLE',TRUE,TRUE,'SUCCEEDED',32768,'{}')");
        source.createStatement().execute("INSERT INTO ai_task_policy VALUES('NEWSLETTER_BRIEF',2)");
        target.createStatement().execute("INSERT INTO ba_ai_services(service_id,service_code,service_name,provider_type,adapter_type,service_kind,base_url,auth_type) VALUES('keep','LOCAL_KEEP','기존 BDA 유지','MOCK','MOCK','LOCAL','mock://local','NONE')");
        credentials=new AiCredentials("",directory.resolve("keys/ai-master.key").toString(),new MockEnvironment());importer=new AiCrmImporter(credentials,endpoints);
    }
    @AfterEach void close()throws Exception{source.close();target.close();}
    private int count(String table)throws Exception{try(var result=target.createStatement().executeQuery("SELECT COUNT(*) FROM "+table)){result.next();return result.getInt(1);}}
    @Test void importPreservesSourceFlagsDefaultsAndSecretsWithoutManualMasterKey()throws Exception{
        var preview=importer.transfer(source,target,"crm_fixture","TEST_IMPORT",false,key->null);assertEquals(2,preview.sourceServices());assertEquals(2,preview.sourceModels());assertFalse(Files.exists(directory.resolve("keys/ai-master.key")));assertEquals(1,count("ba_ai_services"));
        var report=importer.transfer(source,target,"crm_fixture","TEST_IMPORT",true,key->null);assertEquals(2,report.servicesAdded());assertEquals(2,report.modelsAdded());assertEquals(3,count("ba_ai_services"));assertEquals(2,count("ba_ai_models"));
        var verification=importer.verify(source,target,"crm_fixture",key->null);assertEquals(0,verification.serviceDifferences());assertEquals(0,verification.modelDifferences());assertEquals(0,verification.credentialDifferences());
        try(var result=target.createStatement().executeQuery("SELECT credential_ref,enabled,auth_status FROM ba_ai_services WHERE service_code='GEMINI'")){
            result.next();String encrypted=result.getString(1);assertTrue(encrypted.startsWith("enc:"));assertFalse(encrypted.contains("synthetic-import-api-key"));assertTrue(result.getBoolean(2));assertEquals("AUTHENTICATED",result.getString(3));
            assertEquals("synthetic-import-api-key",new AiCredentials("",directory.resolve("keys/ai-master.key").toString(),new MockEnvironment()).resolve(encrypted));
        }
        try(var result=target.createStatement().executeQuery("SELECT COUNT(*) FROM ba_ai_models WHERE default_model=TRUE AND enabled=TRUE AND provider_availability='LISTED'")){result.next();assertEquals(2,result.getInt(1));}
        try(var result=target.createStatement().executeQuery("SELECT context_window_tokens,allowed_options_json FROM ba_ai_models WHERE model_code='gemini-test'")){result.next();assertEquals(32768,result.getInt(1));assertEquals("{}",result.getString(2));}
        try(var result=source.createStatement().executeQuery("SELECT credential_ref,enabled FROM ai_service WHERE service_id=2")){result.next();assertEquals("synthetic-import-api-key",result.getString(1));assertTrue(result.getBoolean(2));}
    }
    @Test void repeatImportKeepsBdaEditsAndDoesNotDuplicateData()throws Exception{
        importer.transfer(source,target,"crm_fixture","TEST_IMPORT",true,key->null);
        target.createStatement().executeUpdate("UPDATE ba_ai_models SET display_name='BDA 수정 유지' WHERE model_code='gemini-test'");
        var again=importer.transfer(source,target,"crm_fixture","TEST_IMPORT",true,key->null);assertEquals(0,again.servicesAdded());assertEquals(0,again.modelsAdded());assertEquals(2,again.servicesKept());assertEquals(2,again.modelsKept());assertEquals(4,count("ba_ai_crm_mappings"));
        try(var result=target.createStatement().executeQuery("SELECT display_name FROM ba_ai_models WHERE model_code='gemini-test'")){result.next();assertEquals("BDA 수정 유지",result.getString(1));}
    }
    @Test void failedCredentialImportRollsBackAllTargetInserts()throws Exception{
        var failure=new AiCredentials("",new MockEnvironment()){@Override public String protect(String input){throw new IllegalStateException("synthetic failure");}};
        assertThrows(Exception.class,()->new AiCrmImporter(failure,endpoints).transfer(source,target,"crm_fixture","TEST_IMPORT",true,key->null));
        assertEquals(1,count("ba_ai_services"));assertEquals(0,count("ba_ai_models"));assertEquals(0,count("ba_ai_crm_mappings"));assertEquals(0,count("ba_ai_import_runs"));
    }
    @Test void automaticKeyIsPersistentAndMissingKeyCannotSilentlyDecrypt()throws Exception{
        String stored=credentials.protect("synthetic-direct-key");assertEquals("synthetic-direct-key",credentials.resolve(stored));
        var missing=new AiCredentials("",directory.resolve("missing/master.key").toString(),new MockEnvironment());assertThrows(Exception.class,()->missing.resolve(stored));assertFalse(Files.exists(directory.resolve("missing/master.key")));
    }
    @Test void existingSchemaVerificationAcceptsCurrentSchemaAndRejectsMissingColumns()throws Exception{
        com.ibc.bda.database.AiExistingSchemaVerifier.verifyV5(target);
        target.createStatement().execute("ALTER TABLE ba_ai_services DROP COLUMN service_name");
        assertThrows(Exception.class,()->com.ibc.bda.database.AiExistingSchemaVerifier.verifyV5(target));
    }
}

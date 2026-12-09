package com.ibc.bda;

import com.ibc.bda.ai.*;
import com.ibc.bda.foundation.FoundationService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.flywaydb.core.Flyway;
import java.util.*;
import java.util.concurrent.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest(properties={"spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","spring.datasource.url=jdbc:h2:mem:ai_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=ai-test-only"})
@org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AiManagementTest {
    @Autowired AiManagementService ai;@Autowired FoundationService foundation;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;
    @MockitoBean AiProviderClient provider;
    @BeforeAll void schema(){Flyway.configure().dataSource("jdbc:h2:mem:ai_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","ai-test-only").load().migrate();}
    @BeforeEach void fixture(){
        for(String table:List.of("bda_audit_document_impact","bda_audit_impact","bda_audit_change","ba_ai_model_policies","ba_ai_generation_tests","ba_ai_service_job_locks","ba_ai_sync_jobs","ba_ai_models","ba_ai_services","user_menu_action_permissions","user_system_roles","users","ba_audit_events","system_access_logs"))db.update("DELETE FROM "+table);
        db.update("INSERT INTO ba_ai_model_policies(task_code) VALUES('AI_TEST')");
        for(String id:List.of("admin","manager","reader","ordinary"))db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused-hash',?,?,FALSE)",id,id,id+"@example.test");
        db.update("INSERT INTO user_system_roles VALUES('admin','SYSTEM_ADMIN')");db.update("INSERT INTO user_system_roles VALUES('manager','ADMIN')");db.update("INSERT INTO user_system_roles VALUES('reader','ADMIN')");db.update("INSERT INTO user_system_roles VALUES('ordinary','USER')");
        for(String id:List.of("admin","manager","reader","ordinary"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'ai-services','VIEW')",id);
        for(String id:List.of("admin","manager"))db.update("INSERT INTO user_menu_action_permissions VALUES(?,'ai-services','WRITE')",id);
        when(provider.discover(any())).thenReturn(discovery("model-one","model-two"));when(provider.generate(any(),anyString(),anyInt())).thenReturn("OK");
    }
    private AiProviderClient.Discovery discovery(String... codes){return new AiProviderClient.Discovery(Arrays.stream(codes).map(c->new AiProviderClient.Model(c,c,4096,512,true)).toList(),1);}
    private Map<String,String> form(String code){var f=new HashMap<String,String>();f.put("serviceCode",code);f.put("serviceName","합성 AI 서비스");f.put("providerType","MOCK");f.put("adapterType","MOCK");f.put("serviceKind","LOCAL");f.put("baseUrl","mock://local");f.put("authType","NONE");f.put("reason","합성 설정");return f;}
    private Map<String,String> modelForm(Map<String,Object> m){var f=new HashMap<String,String>();f.put("modelId",(String)m.get("model_id"));f.put("modelCode",(String)m.get("model_code"));f.put("displayName","관리자 지정 표시명");f.put("enabled","true");f.put("billingType","SELF_HOSTED");f.put("revision",m.get("row_revision").toString());f.put("reason","모델 활성");return f;}
    private Map<String,Object> await(String service,String job)throws Exception {
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
        Map<String,Object> result;
        do{result=ai.job("manager",service,job);if(!Set.of("QUEUED","RUNNING").contains(result.get("state")))return result;Thread.sleep(20);}while(System.nanoTime()<deadline);
        fail("AI job timeout");return result;
    }
    @Test void newServiceAndModelDefaultReasonButExistingRecordsStillRequireIt(){
        var f=form("REASONLESS");f.remove("reason");String id=ai.saveService("manager",f);assertEquals("신규저장",db.queryForObject("SELECT reason FROM ba_audit_events WHERE target_id=? AND action='AI_SERVICE_SAVE'",String.class,id));
        f.put("serviceId",id);f.put("revision","0");assertThrows(Exception.class,()->ai.saveService("manager",f));
        var m=new HashMap<String,String>();m.put("modelCode","new-manual-model");m.put("displayName","신규 모델");ai.saveModel("manager",id,m);
        var row=ai.models("manager",id).stream().filter(model->model.get("model_code").equals("new-manual-model")).findFirst().orElseThrow();String model=(String)row.get("model_id");assertEquals("신규저장",db.queryForObject("SELECT reason FROM ba_audit_events WHERE target_id=? AND action='AI_MODEL_SAVE'",String.class,model));
        m.put("modelId",model);m.put("revision","0");assertThrows(Exception.class,()->ai.saveModel("manager",id,m));
    }
    @Test void servicePagePermissionsCsrfAndSecretRedaction()throws Exception{
        mvc.perform(get("/admin/ai-services").with(user("manager"))).andExpect(status().isOk()).andExpect(content().string(containsString("AI 서비스 관리")));
        mvc.perform(get("/admin/ai-services").with(user("ordinary"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/ai-services/save").with(user("manager"))).andExpect(status().isForbidden());
        assertThrows(Exception.class,()->ai.saveService("reader",form("DENIED")));
        var f=form("CONFIG");f.put("credential","env:BDA_AI_DUMMY_KEY");String id=ai.saveService("manager",f);
        assertFalse(ai.selected("manager",id).containsKey("credential_ref"));
        mvc.perform(get("/admin/ai-services").param("serviceId",id).with(user("manager"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("연결 확인 및 모델 동기화"))).andExpect(content().string(org.hamcrest.Matchers.not(containsString("env:BDA_AI_DUMMY_KEY"))));
        mvc.perform(get("/admin/ai-services").param("serviceId",id).with(user("reader"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("name=\"credential\""))));
        f.put("serviceId",id);f.put("revision","0");f.remove("credential");ai.saveService("manager",f);
        assertEquals("env:BDA_AI_DUMMY_KEY",db.queryForObject("SELECT credential_ref FROM ba_ai_services WHERE service_id=?",String.class,id));
        assertThrows(Exception.class,()->ai.saveService("manager",f));
    }
    @Test void syncPreservesAdminSettingsAndOnlyCompleteListsMarkMissing()throws Exception{
        String id=ai.saveService("manager",form("SYNC_TEST"));String job=ai.start("manager",id,"SYNC",null,false);assertEquals("SUCCEEDED",await(id,job).get("state"));
        var m=ai.models("manager",id).get(0);ai.saveModel("manager",id,modelForm(m));
        when(provider.discover(any())).thenReturn(discovery("model-one"));
        job=ai.start("manager",id,"SYNC",null,false);assertEquals("SUCCEEDED",await(id,job).get("state"));
        var kept=ai.models("manager",id).stream().filter(row->row.get("model_id").equals(m.get("model_id"))).findFirst().orElseThrow();
        assertEquals("관리자 지정 표시명",kept.get("display_name"));assertEquals(true,kept.get("enabled"));assertEquals("SELF_HOSTED",kept.get("billing_type"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM ba_ai_models WHERE service_id=? AND provider_availability='UNAVAILABLE'",Integer.class,id));
        when(provider.discover(any())).thenThrow(new AiProviderClient.Failure("PARTIAL","합성 부분 실패"));
        job=ai.start("manager",id,"SYNC",null,false);assertEquals("PARTIAL",await(id,job).get("state"));assertEquals(2,ai.models("manager",id).size());
        mvc.perform(get("/admin/ai-services/"+id+"/jobs/"+job).with(user("reader"))).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("PARTIAL"));
    }
    @Test void duplicateJobsAndChangedSettingsBecomeStaleWithoutApplying()throws Exception{
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        when(provider.discover(any())).thenAnswer(call->{entered.countDown();if(!release.await(5,TimeUnit.SECONDS))throw new RuntimeException();return discovery("late-model");});
        String id=ai.saveService("manager",form("STALE_TEST"));String job=ai.start("manager",id,"SYNC",null,false);
        try{assertTrue(entered.await(5,TimeUnit.SECONDS));assertEquals(job,ai.start("manager",id,"SYNC",null,false));
            var edit=form("STALE_TEST");edit.put("serviceId",id);edit.put("serviceName","변경된 서비스");edit.put("revision","0");ai.saveService("manager",edit);
        }finally{release.countDown();}
        assertEquals("STALE",await(id,job).get("state"));assertTrue(ai.models("manager",id).isEmpty());
        assertEquals("UNKNOWN",ai.selected("manager",id).get("connection_status"));
    }
    @Test void generationActivationPolicyAndDefaultModel()throws Exception{
        String id=ai.saveService("manager",form("GENERATE"));String sync=ai.start("manager",id,"SYNC",null,false);await(id,sync);
        var m=ai.models("manager",id).get(0);String mid=(String)m.get("model_id");
        assertEquals(false,m.get("enabled"));
        ai.saveModel("manager",id,modelForm(m));assertThrows(Exception.class,()->ai.start("manager",id,"GENERATION",mid,false));
        String job=ai.start("manager",id,"GENERATION",mid,true);assertEquals("SUCCEEDED",await(id,job).get("state"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM ba_ai_generation_tests WHERE state='SUCCEEDED'",Integer.class));
        var settings=form("GENERATE");settings.put("serviceId",id);settings.put("revision","0");settings.put("enabled","true");ai.saveService("manager",settings);assertEquals(true,ai.selected("manager",id).get("enabled"));
        var updated=ai.models("manager",id).stream().filter(row->row.get("model_id").equals(mid)).findFirst().orElseThrow();var edit=modelForm(updated);edit.put("defaultModel","true");ai.saveModel("manager",id,edit);
        assertEquals(mid,ai.policy("manager").get("model_id"));
        mvc.perform(get("/admin/ai-services").param("serviceId",id).with(user("manager"))).andExpect(status().isOk()).andExpect(content().string(containsString("서비스 기본")));
    }
    @Test void automaticSyncAndInterruptedRecovery()throws Exception{
        var f=form("AUTO_SYNC");f.put("syncAfterSave","true");String id=ai.saveService("manager",f);
        var job=ai.jobs("manager",id).get(0);assertEquals("SUCCEEDED",await(id,(String)job.get("job_id")).get("state"));
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        when(provider.discover(any())).thenAnswer(call->{entered.countDown();release.await(5,TimeUnit.SECONDS);return discovery("old-result");});
        String active=ai.start("manager",id,"SYNC",null,false);assertTrue(entered.await(5,TimeUnit.SECONDS));
        try{db.update("UPDATE ba_ai_service_job_locks SET lease_until=? WHERE service_id=?",LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1),id);ai.recover();assertEquals("INTERRUPTED",ai.job("manager",id,active).get("state"));}finally{release.countDown();}
        Thread.sleep(100);assertEquals("INTERRUPTED",ai.job("manager",id,active).get("state"));
    }
    @Test void credentialEncryptionAndEndpointAllowList(){
        var env=new org.springframework.mock.env.MockEnvironment().withProperty("BDA_AI_TEST_KEY","synthetic-secret-key");
        var crypt=new AiCredentials(Base64.getEncoder().encodeToString(new byte[32]),env);
        String encrypted=crypt.protect("synthetic-direct-key");assertFalse(encrypted.contains("synthetic-direct-key"));assertEquals("synthetic-direct-key",crypt.resolve(encrypted));
        assertEquals("synthetic-secret-key",crypt.resolve(crypt.protect("env:BDA_AI_TEST_KEY")));
        assertThrows(Exception.class,()->new AiCredentials("",env).protect("synthetic-direct-key"));
        var policy=new AiEndpointPolicy("http://127.0.0.1:11434","https://example.test/v1");
        assertEquals("https://api.openai.com/v1",policy.validate("OPENAI","EXTERNAL","https://api.openai.com/v1/"));
        for(String bad:List.of("http://169.254.169.254","https://api.openai.com.evil.test/v1","https://api.openai.com/v1?key=foo","https://name:pass@api.openai.com/v1"))assertThrows(Exception.class,()->policy.validate("OPENAI","EXTERNAL",bad));
    }
    @Test void crmLocalActivationAndPerServiceDefaultModelsNeedNoPreliminaryTests()throws Exception{
        var first=form("CRM_LOCAL_A");first.put("enabled","true");String a=ai.saveService("manager",first);
        assertEquals(true,ai.selected("manager",a).get("enabled"));assertEquals("UNKNOWN",ai.selected("manager",a).get("connection_status"));
        String b=ai.saveService("manager",form("CRM_LOCAL_B"));
        for(String id:List.of(a,b)){
            var m=new HashMap<String,String>();m.put("modelCode","manual-default");m.put("displayName","기본 모델");m.put("defaultModel","true");m.put("reason","CRM 방식 기본 모델");ai.saveModel("manager",id,m);
            String test=ai.start("manager",id,"GENERATION",(String)ai.models("manager",id).get(0).get("model_id"),true);assertEquals("SUCCEEDED",await(id,test).get("state"));
        }
        for(String id:List.of(a,b))assertEquals(true,ai.models("manager",id).get(0).get("default_model"));
    }
    @Test void prematureActivationSavesSettingsAndShowsNoticeInsteadOfRejecting()throws Exception{
        var f=form("DEFER_ACTIVE");f.put("providerType","OPENAI");f.put("adapterType","OPENAI");f.put("serviceKind","EXTERNAL");f.put("baseUrl","https://api.openai.com/v1");f.put("authType","API_KEY");f.put("externalTransferAllowed","true");f.put("enabled","true");f.put("credential","env:BDA_AI_TEST_KEY");
        var request=post("/admin/ai-services/save").with(user("manager")).with(csrf());f.forEach((key,value)->request.param(key,value));
        var saved=mvc.perform(request).andExpect(status().is3xxRedirection())
            .andExpect(flash().attribute("activationNotice",containsString("비활성 상태로 저장했습니다"))).andReturn();
        String redirect=saved.getResponse().getRedirectedUrl();assertNotNull(redirect);String id=redirect.substring(redirect.indexOf("serviceId=")+10);
        assertEquals(false,ai.selected("manager",id).get("enabled"));assertEquals("합성 AI 서비스",ai.selected("manager",id).get("service_name"));
        mvc.perform(get(redirect).with(user("manager")).flashAttrs(saved.getFlashMap())).andExpect(status().isOk()).andExpect(content().string(containsString("설정은 저장되었습니다.")));
        f.put("serviceId",id);f.put("revision","0");f.remove("credential");ai.saveService("manager",f);
        assertEquals(false,ai.selected("manager",id).get("enabled"));
        String sync=ai.start("manager",id,"SYNC",null,false);assertEquals("SUCCEEDED",await(id,sync).get("state"));
        var m=ai.models("manager",id).get(0);ai.saveModel("manager",id,modelForm(m));String test=ai.start("manager",id,"GENERATION",(String)m.get("model_id"),true);assertEquals("SUCCEEDED",await(id,test).get("state"));
        f.put("revision","1");ai.saveService("manager",f);assertEquals(true,ai.selected("manager",id).get("enabled"));
        f.put("revision","2");f.put("connectTimeoutMs","2000");ai.saveService("manager",f);
        assertEquals(false,ai.selected("manager",id).get("enabled"));assertEquals("UNKNOWN",ai.selected("manager",id).get("connection_status"));
        assertEquals(2000,((Number)ai.selected("manager",id).get("connect_timeout_ms")).intValue());
        assertEquals("env:BDA_AI_TEST_KEY",db.queryForObject("SELECT credential_ref FROM ba_ai_services WHERE service_id=?",String.class,id));
    }
    @Test void providerWithoutListingCanUseManualModelAfterGenerationTest()throws Exception{
        var f=form("MANUAL_EXTERNAL");f.put("providerType","OPENAI");f.put("adapterType","OPENAI");f.put("serviceKind","EXTERNAL");f.put("baseUrl","https://api.openai.com/v1");f.put("authType","API_KEY");f.put("externalTransferAllowed","true");f.put("credential","env:BDA_AI_TEST_KEY");
        String id=ai.saveService("manager",f);
        when(provider.discover(any())).thenThrow(new AiProviderClient.Failure("UNSUPPORTED","합성 목록 미지원"));
        String sync=ai.start("manager",id,"SYNC",null,false);assertEquals("UNSUPPORTED",await(id,sync).get("state"));
        var manual=new HashMap<String,String>();manual.put("modelCode","manual-text");manual.put("displayName","수동 등록 모델");manual.put("enabled","true");manual.put("billingType","UNKNOWN");manual.put("reason","수동 등록");
        ai.saveModel("manager",id,manual);String mid=(String)ai.models("manager",id).get(0).get("model_id");
        assertEquals("UNKNOWN",ai.models("manager",id).get(0).get("billing_type"));
        var edit=modelForm(ai.models("manager",id).get(0));edit.put("billingType","FREE_TIER");ai.saveModel("manager",id,edit);
        String generation=ai.start("manager",id,"GENERATION",mid,true);assertEquals("SUCCEEDED",await(id,generation).get("state"));
        assertEquals("AUTHENTICATED",ai.selected("manager",id).get("auth_status"));
        f.remove("credential");f.put("serviceId",id);f.put("revision","0");f.put("enabled","true");ai.saveService("manager",f);
        assertEquals(true,ai.selected("manager",id).get("enabled"));
    }
    @Test void saveDuringRunningSyncStartsNewSettingsWithoutOldResultOverwrite()throws Exception{
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var calls=new java.util.concurrent.atomic.AtomicInteger();
        when(provider.discover(any())).thenAnswer(call->{if(calls.incrementAndGet()==1){entered.countDown();release.await(5,TimeUnit.SECONDS);return discovery("obsolete-model");}return discovery("current-model");});
        String id=ai.saveService("manager",form("AUTO_REPLACE"));String old=ai.start("manager",id,"SYNC",null,false);assertTrue(entered.await(5,TimeUnit.SECONDS));
        try{
            var f=form("AUTO_REPLACE");f.put("serviceId",id);f.put("revision","0");f.put("readTimeoutMs","6000");f.put("syncAfterSave","true");ai.saveService("manager",f);
            assertEquals("STALE",ai.job("manager",id,old).get("state"));
            String next=ai.jobs("manager",id).stream().map(j->(String)j.get("job_id")).filter(j->!j.equals(old)).findFirst().orElseThrow();
            assertEquals("SUCCEEDED",await(id,next).get("state"));
        }finally{release.countDown();}
        Thread.sleep(100);assertEquals(List.of("current-model"),ai.models("manager",id).stream().map(m->m.get("model_code")).toList());
    }
}

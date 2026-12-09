package com.ibc.bda.ai;

import java.sql.Types;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import jakarta.annotation.PreDestroy;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;
import static com.ibc.bda.foundation.FoundationService.*;

@Service
public class AiManagementService {
    private final JdbcTemplate db;private final FoundationService foundation;private final AiCredentials credentials;
    private final AiEndpointPolicy endpoints;private final AiProviderClient providers;private final ApplicationEventPublisher events;
    private final TransactionTemplate tx;
    private final ThreadPoolExecutor executor=new ThreadPoolExecutor(2,2,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(20),r->{Thread t=new Thread(r,"bda-ai-worker");t.setDaemon(true);return t;});
    private record Start(String jobId){}
    public AiManagementService(JdbcTemplate db,FoundationService foundation,AiCredentials credentials,AiEndpointPolicy endpoints,
            AiProviderClient providers,ApplicationEventPublisher events,PlatformTransactionManager manager){
        this.db=db;this.foundation=foundation;this.credentials=credentials;this.endpoints=endpoints;this.providers=providers;this.events=events;
        tx=new TransactionTemplate(manager);tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }
    // Read SQL TIMESTAMP as wall-clock UTC, independent of JVM/JDBC session timezone conversions.
    private List<Map<String,Object>> rows(String sql,Object... args){
        return db.query(sql,(rs,index)->{
            Map<String,Object> result=new LinkedHashMap<>();var metadata=rs.getMetaData();
            for(int column=1;column<=metadata.getColumnCount();column++){
                Object value=metadata.getColumnType(column)==Types.TIMESTAMP?rs.getObject(column,LocalDateTime.class):rs.getObject(column);
                result.put(metadata.getColumnLabel(column).toLowerCase(Locale.ROOT),value);
            }
            return result;
        },args);
    }
    private Map<String,Object> row(String sql,Object... args){var result=rows(sql,args);if(result.size()!=1)throw new org.springframework.dao.IncorrectResultSizeDataAccessException(1,result.size());return result.get(0);}
    private static LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
    private void write(String actor){foundation.require(actor,"ai-services","WRITE");}
    private void lock(){rows("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");}
    private Map<String,Object> service(String id){var rows=rows("SELECT * FROM ba_ai_services WHERE service_id=?",id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"AI 서비스가 없습니다.");return rows.get(0);}
    private Map<String,Object> model(String service,String id){var rows=rows("SELECT * FROM ba_ai_models WHERE service_id=? AND model_id=?",service,id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"해당 서비스의 모델이 없습니다.");return rows.get(0);}
    private static long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
    private void revision(long expected,Map<String,Object> row){if(number(row,"row_revision")!=expected)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 변경이 반영되었습니다. 새로고침하세요.");}
    private Map<String,Object> safe(Map<String,Object> row){var result=new LinkedHashMap<>(row);Object secret=result.remove("credential_ref");result.put("credential_configured",secret!=null&&!secret.toString().isBlank());return result;}
    public List<Map<String,Object>> services(String actor){foundation.require(actor,"ai-services","VIEW");return rows("SELECT s.*,EXISTS(SELECT 1 FROM ba_ai_crm_mappings c WHERE c.source_type='SERVICE' AND c.target_id=s.service_id) AS crm_imported FROM ba_ai_services s ORDER BY s.enabled DESC,s.service_kind,s.service_name").stream().map(this::safe).toList();}
    public Map<String,Object> selected(String actor,String id){foundation.require(actor,"ai-services","VIEW");var result=safe(service(id));result.put("crm_imported",db.queryForObject("SELECT COUNT(*) FROM ba_ai_crm_mappings WHERE source_type='SERVICE' AND target_id=?",Integer.class,id)>0);return result;}
    public List<Map<String,Object>> models(String actor,String id){foundation.require(actor,"ai-services","VIEW");service(id);return rows("SELECT m.*,EXISTS(SELECT 1 FROM ba_ai_crm_mappings c WHERE c.source_type='MODEL' AND c.target_id=m.model_id) AS crm_imported FROM ba_ai_models m WHERE m.service_id=? ORDER BY m.default_model DESC,m.enabled DESC,m.display_name,m.model_id",id);}
    public Map<String,Object> policy(String actor){foundation.require(actor,"ai-services","VIEW");return row("SELECT * FROM ba_ai_model_policies WHERE task_code='AI_TEST'");}
    public List<Map<String,Object>> jobs(String actor,String id){foundation.require(actor,"ai-services","VIEW");return rows("SELECT * FROM ba_ai_sync_jobs WHERE service_id=? ORDER BY created_at DESC,job_id DESC LIMIT 20",id);}
    public Map<String,Object> job(String actor,String service,String job){foundation.require(actor,"ai-services","VIEW");var rows=rows("SELECT * FROM ba_ai_sync_jobs WHERE service_id=? AND job_id=?",service,job);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);return rows.get(0);}
    public static String value(Map<String,String> f,String key,String fallback){String s=f.get(key);return s==null?fallback:s.trim();}
    private static boolean checked(Map<String,String> f,String key){return Set.of("true","on").contains(value(f,key,"false"));}
    private static long integer(Map<String,String> f,String key,long fallback){try{return Long.parseLong(value(f,key,Long.toString(fallback)));}catch(Exception e){bad(key+" 숫자를 확인하세요.");return 0;}}
    private static String optional(Map<String,String> f,String key,int limit){String s=value(f,key,"");if(s.length()>limit||s.indexOf('\0')>=0)bad(key+" 길이를 확인하세요.");return s;}
    private static String url(String s){if(s.isBlank())return s;try{var uri=java.net.URI.create(s);if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null)throw new Exception();return s;}catch(Exception e){bad("문서/요금 주소는 올바른 HTTPS 주소를 입력하세요.");return "";}}
    @Transactional public String saveService(String actor,Map<String,String> f){
        write(actor);lock();String id=value(f,"serviceId","");boolean create=id.isBlank();String reason=FoundationService.registrationReason(create,f.get("reason"));
        Map<String,Object> old=create?null:service(id);if(old!=null)revision(integer(f,"revision",0),old);
        String code=text(f.get("serviceCode"),40,"서비스 코드");if(!code.matches("[A-Z][A-Z0-9_]{1,39}"))bad("서비스 코드는 영문 대문자·숫자·_ 2~40자로 입력하세요.");
        if(old!=null&&!old.get("service_code").equals(code))bad("등록한 서비스 코드는 변경할 수 없습니다.");
        String name=text(f.get("serviceName"),100,"서비스명"),adapter=value(f,"adapterType","OLLAMA"),provider=value(f,"providerType",adapter),kind=value(f,"serviceKind","LOCAL");
        if(!AiEndpointPolicy.ADAPTERS.contains(provider))bad("Provider를 확인하세요.");
        if(!provider.equals(adapter) && !adapter.equals("OPENAI_COMPATIBLE"))bad("Provider와 Adapter 조합을 확인하세요.");
        String base=endpoints.validate(adapter,kind,f.get("baseUrl"));String auth=value(f,"authType","NONE");
        if(!auth.equals(Set.of("MOCK","OLLAMA").contains(adapter)?"NONE":"API_KEY"))bad("외부 Provider는 API_KEY, 로컬 Provider는 NONE 인증을 사용하세요.");
        long connect=integer(f,"connectTimeoutMs",5000),read=integer(f,"readTimeoutMs",180000);
        if(connect<1000||connect>60000||read<5000||read>900000)bad("연결 timeout은 1~60초, 응답 timeout은 5~900초입니다.");
        String secret=old==null?null:(String)old.get("credential_ref");long credentialRevision=old==null?0:number(old,"credential_revision");
        String input=value(f,"credential","");if(checked(f,"clearCredential")&&!input.isBlank())bad("Credential 삭제와 교체를 동시에 선택할 수 없습니다.");
        if(checked(f,"clearCredential")){secret=null;credentialRevision++;}
        else if(!input.isBlank()){secret=credentials.protect(input);credentialRevision++;}
        boolean external=checked(f,"externalTransferAllowed"),requestedEnabled=checked(f,"enabled"),enabled=requestedEnabled;
        boolean changed=old==null || !Objects.equals(old.get("provider_type"),provider)||!Objects.equals(old.get("adapter_type"),adapter)||!Objects.equals(old.get("service_kind"),kind)||!Objects.equals(old.get("base_url"),base)||!Objects.equals(old.get("auth_type"),auth)||credentialRevision!=number(old,"credential_revision")||external!=Boolean.TRUE.equals(old.get("external_transfer_allowed"))||connect!=number(old,"connect_timeout_ms")||read!=number(old,"read_timeout_ms");
        if(enabled && kind.equals("EXTERNAL")){
            // Persist valid settings even when activation is requested before verification.
            boolean verified=!changed && "CONNECTED".equals(old.get("connection_status")) && (!kind.equals("EXTERNAL") || (external&&"AUTHENTICATED".equals(old.get("auth_status"))));
            int tested=verified?db.queryForObject("SELECT COUNT(*) FROM ba_ai_models WHERE service_id=? AND generation_test_status='SUCCEEDED' AND provider_availability<>'UNAVAILABLE'",Integer.class,id):0;
            enabled=verified&&tested>0;
        }
        String docs=url(optional(f,"docsUrl",300)),pricing=url(optional(f,"pricingUrl",300)),memo=optional(f,"memo",1000);
        java.time.LocalDate verified=null;try{if(!value(f,"policyVerifiedAt","").isBlank())verified=java.time.LocalDate.parse(f.get("policyVerifiedAt"));}catch(Exception e){bad("정책 확인일을 확인하세요.");}
        if(create){id=FoundationService.id();db.update("INSERT INTO ba_ai_services(service_id,service_code,service_name,provider_type,adapter_type,service_kind,base_url,docs_url,pricing_url,auth_type,credential_ref,credential_revision,connect_timeout_ms,read_timeout_ms,enabled,external_transfer_allowed,policy_verified_at,memo) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",id,code,name,provider,adapter,kind,base,docs,pricing,auth,secret,credentialRevision,connect,read,enabled,external,verified,memo);db.update("INSERT INTO ba_ai_service_job_locks(service_id) VALUES(?)",id);}
        else db.update("UPDATE ba_ai_services SET service_name=?,provider_type=?,adapter_type=?,service_kind=?,base_url=?,docs_url=?,pricing_url=?,auth_type=?,credential_ref=?,credential_revision=?,connect_timeout_ms=?,read_timeout_ms=?,enabled=?,external_transfer_allowed=?,policy_verified_at=?,memo=?,row_revision=row_revision+1,settings_revision=settings_revision+?,connection_status=?,auth_status=? WHERE service_id=?",name,provider,adapter,kind,base,docs,pricing,auth,secret,credentialRevision,connect,read,enabled,external,verified,memo,changed?1:0,changed?"UNKNOWN":old.get("connection_status"),changed?"UNKNOWN":old.get("auth_status"),id);
        if(!create&&changed)db.update("UPDATE ba_ai_models SET generation_test_status='NONE',generation_tested_at=NULL WHERE service_id=?",id);
        foundation.audit(actor,"AI_SERVICE_SAVE","AI_SERVICE",id,"AI 서비스 설정 저장; 활성 요청="+requestedEnabled+"; 실제 활성="+enabled+"; credential 교체="+(old==null?secret!=null:credentialRevision!=number(old,"credential_revision")),reason);
        if(checked(f,"syncAfterSave") && changed)startLocked(actor,id,"SYNC",null,"SAVE");return id;
    }
    @Transactional public void saveModel(String actor,String serviceId,Map<String,String> f){
        write(actor);lock();service(serviceId);String id=value(f,"modelId","");String reason=FoundationService.registrationReason(id.isBlank(),f.get("reason"));
        var old=id.isBlank()?null:model(serviceId,id);if(old!=null)revision(integer(f,"revision",0),old);
        String code=text(f.get("modelCode"),200,"model ID"),name=text(f.get("displayName"),200,"표시명");
        if(!code.matches("[A-Za-z0-9][A-Za-z0-9._:/@+\\-]{0,199}"))bad("model ID를 확인하세요.");if(old!=null&&!old.get("model_code").equals(code))bad("등록한 model ID는 변경할 수 없습니다.");
        String billing=value(f,"billingType","UNKNOWN"),json=value(f,"jsonMode","NONE"),thinking=value(f,"thinkingMode","UNSUPPORTED");
        if(!Set.of("UNKNOWN","SELF_HOSTED","FREE_TIER","PAID").contains(billing)||!Set.of("NONE","JSON_OBJECT","JSON_SCHEMA").contains(json)||!Set.of("UNSUPPORTED","PROMPT","API_OPTION").contains(thinking))bad("모델 설정 값을 확인하세요.");
        long requestedOutput=integer(f,"maxOutputTokens",512);if(requestedOutput<1||requestedOutput>1000000)bad("출력 토큰 범위를 확인하세요.");int output=(int)requestedOutput;double temperature;try{temperature=Double.parseDouble(value(f,"temperature","0.1"));}catch(Exception e){bad("temperature를 확인하세요.");return;}
        if(output<1||output>1000000||!Double.isFinite(temperature)||temperature<0||temperature>2)bad("출력 토큰/temperature 범위를 확인하세요.");
        boolean enabled=checked(f,"enabled"),defaultModel=checked(f,"defaultModel");
        if(defaultModel)db.update("UPDATE ba_ai_models SET default_model=FALSE WHERE service_id=?",serviceId);
        if(old==null){id=FoundationService.id();db.update("INSERT INTO ba_ai_models(model_id,service_id,model_code,display_name,registration_origin,billing_type,enabled,max_output_tokens,temperature,json_mode,thinking_mode,quota_description) VALUES(?,?,?,?,'MANUAL',?,?,?,?,?,?,?)",id,serviceId,code,name,billing,enabled,output,temperature,json,thinking,optional(f,"quotaDescription",1000));}
        else db.update("UPDATE ba_ai_models SET display_name=?,billing_type=?,enabled=?,max_output_tokens=?,temperature=?,json_mode=?,thinking_mode=?,quota_description=?,row_revision=row_revision+1 WHERE service_id=? AND model_id=?",name,billing,enabled,output,temperature,json,thinking,optional(f,"quotaDescription",1000),serviceId,id);
        db.update("UPDATE ba_ai_models SET default_model=? WHERE service_id=? AND model_id=?",defaultModel,serviceId,id);
        if(defaultModel)db.update("UPDATE ba_ai_model_policies SET service_id=?,model_id=?,row_revision=row_revision+1 WHERE task_code='AI_TEST'",serviceId,id);
        else db.update("UPDATE ba_ai_model_policies SET service_id=NULL,model_id=NULL,row_revision=row_revision+1 WHERE task_code='AI_TEST' AND model_id=?",id);
        foundation.audit(actor,"AI_MODEL_SAVE","AI_MODEL",id,"AI 모델 설정 저장; service="+serviceId,reason);
    }
    @Transactional public void savePolicy(String actor,Map<String,String> f){
        write(actor);lock();var old=row("SELECT * FROM ba_ai_model_policies WHERE task_code='AI_TEST'");revision(integer(f,"revision",0),old);
        long limit=integer(f,"maxOutputTokens",32);if(limit<8||limit>128)bad("테스트 출력 제한은 8~128 토큰입니다.");
        db.update("UPDATE ba_ai_model_policies SET max_output_tokens=?,row_revision=row_revision+1 WHERE task_code='AI_TEST'",limit);
        foundation.audit(actor,"AI_POLICY_SAVE","AI_POLICY","AI_TEST","AI 관리 테스트 출력 제한 수정",text(f.get("reason"),300,"변경 사유"));
    }
    @Transactional public String start(String actor,String service,String kind,String model,boolean consent){
        write(actor);if(kind.equals("GENERATION")&&!consent)bad("생성 테스트 호출과 비용 발생 가능성을 확인하세요.");lock();return startLocked(actor,service,kind,model,"MANUAL");
    }
    private String startLocked(String actor,String serviceId,String kind,String modelId,String trigger){
        if(!Set.of("SYNC","GENERATION").contains(kind))bad("작업 종류를 확인하세요.");var s=service(serviceId);
        endpoints.validate((String)s.get("adapter_type"),(String)s.get("service_kind"),(String)s.get("base_url"));
        var lease=row("SELECT * FROM ba_ai_service_job_locks WHERE service_id=? FOR UPDATE",serviceId);
        if(lease.get("active_job_id")!=null){
            var active=row("SELECT * FROM ba_ai_sync_jobs WHERE job_id=?",lease.get("active_job_id"));
            if(lease.get("lease_until") instanceof LocalDateTime until && until.isAfter(now())){
                if(number(active,"service_revision")==number(s,"row_revision") && kind.equals(active.get("job_kind"))&&Objects.equals(modelId,active.get("model_id")))return (String)active.get("job_id");
                if(trigger.equals("SAVE")&&kind.equals("SYNC"))finish(active,"STALE","서비스 설정 변경으로 새 동기화 작업을 시작했습니다.",0,0,0,0,0);
                else throw new ResponseStatusException(HttpStatus.CONFLICT,"이 서비스에서 다른 작업이 진행 중입니다.");
            }else{
                finish(active,"INTERRUPTED","작업 제한시간이 지나 회수했습니다.",0,0,0,0,0);
            }
        }
        Map<String,Object> m=null;if(kind.equals("GENERATION")){m=model(serviceId,modelId);validateGeneration(s,m);}
        String id=FoundationService.id();
        db.update("INSERT INTO ba_ai_sync_jobs(job_id,service_id,job_kind,model_id,settings_revision,service_revision,credential_revision,model_revision,trigger_type,state,requested_by,message) VALUES(?,?,?,?,?,?,?,?,?,'QUEUED',?,?)",id,serviceId,kind,modelId,s.get("settings_revision"),s.get("row_revision"),s.get("credential_revision"),m==null?null:m.get("row_revision"),trigger,actor,"작업 대기 중");
        db.update("UPDATE ba_ai_service_job_locks SET active_job_id=?,lease_until=? WHERE service_id=?",id,now().plusSeconds(kind.equals("SYNC")?300:1000),serviceId);
        if(kind.equals("SYNC"))db.update("UPDATE ba_ai_services SET last_sync_status='QUEUED',last_sync_summary='연결 확인 및 모델 동기화 대기 중' WHERE service_id=?",serviceId);
        else db.update("UPDATE ba_ai_models SET generation_test_status='QUEUED' WHERE model_id=?",modelId);
        foundation.audit(actor,"AI_JOB_START","AI_JOB",id,"service="+serviceId+"; kind="+kind,"관리자 AI 연결/테스트 요청");events.publishEvent(new Start(id));return id;
    }
    private void validateGeneration(Map<String,Object> s,Map<String,Object> m){
        // CRM management tests can verify inactive/new/price-unconfirmed models.
        // Administrator WRITE, CSRF, fixed output limits and explicit request consent still apply.
        if(s.get("service_kind").equals("EXTERNAL")&&!Boolean.TRUE.equals(s.get("external_transfer_allowed")))bad("외부 전송 허용 설정을 확인하세요.");
    }
    @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT) public void dispatch(Start event){
        try{executor.execute(()->execute(event.jobId()));}catch(RejectedExecutionException e){tx.executeWithoutResult(t->{lock();var job=row("SELECT * FROM ba_ai_sync_jobs WHERE job_id=?",event.jobId());finish(job,"FAILED","동시 작업 한도를 초과했습니다. 재시도하세요.",0,0,0,0,0);});}
    }
    private void execute(String jobId){
        try{
            var snapshot=tx.execute(t->{lock();var job=row("SELECT * FROM ba_ai_sync_jobs WHERE job_id=?",jobId);if(!current(job)){finish(job,"STALE","설정 변경으로 작업을 실행하지 않았습니다.",0,0,0,0,0);return null;}write((String)job.get("requested_by"));db.update("UPDATE ba_ai_sync_jobs SET state='RUNNING',started_at=?,message='Provider 연결 및 응답 확인 중' WHERE job_id=?",now(),jobId);return new Work(job,service((String)job.get("service_id")),job.get("model_id")==null?null:model((String)job.get("service_id"),(String)job.get("model_id")));});
            if(snapshot==null)return;
            if(snapshot.job.get("job_kind").equals("SYNC")){
                var discovered=providers.discover(snapshot.service);
                tx.executeWithoutResult(t->{lock();var job=reload(jobId);if(!current(job)){finish(job,"STALE","서비스 설정 또는 작업이 변경되어 결과를 반영하지 않았습니다.",0,0,0,0,0);return;}write((String)job.get("requested_by"));apply(job,discovered);});
            }else{
                int output=tx.execute(t->{var p=row("SELECT * FROM ba_ai_model_policies WHERE task_code='AI_TEST'");return ((Number)p.get("max_output_tokens")).intValue();});
                validateGeneration(snapshot.service,snapshot.model);
                String response=providers.generate(snapshot.service,(String)snapshot.model.get("model_code"),Math.min(output,((Number)snapshot.model.get("max_output_tokens")).intValue()));
                String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(response.getBytes(StandardCharsets.UTF_8)));
                tx.executeWithoutResult(t->{lock();var job=reload(jobId);if(!current(job)){finish(job,"STALE","서비스 또는 모델 설정 변경으로 테스트 결과를 반영하지 않았습니다.",0,0,0,0,0);return;}write((String)job.get("requested_by"));
                    db.update("INSERT INTO ba_ai_generation_tests(test_id,job_id,service_id,model_id,settings_revision,credential_revision,model_revision,state,response_hash) VALUES(?,?,?,?,?,?,?,'SUCCEEDED',?)",FoundationService.id(),jobId,job.get("service_id"),job.get("model_id"),job.get("settings_revision"),job.get("credential_revision"),job.get("model_revision"),hash);
                    db.update("UPDATE ba_ai_models SET generation_test_status='SUCCEEDED',generation_tested_at=?,text_generation_supported=TRUE,provider_availability='LISTED' WHERE model_id=?",now(),job.get("model_id"));finish(job,"SUCCEEDED","고정 테스트 문장에 대한 텍스트 응답을 확인했습니다.",0,0,0,0,0);
                    var checkedService=service((String)job.get("service_id"));
                    db.update("UPDATE ba_ai_services SET connection_status='CONNECTED',auth_status=?,last_checked_at=? WHERE service_id=?",checkedService.get("service_kind").equals("LOCAL")?"NOT_REQUIRED":"AUTHENTICATED",now(),job.get("service_id"));
                });
            }
        }catch(Exception e){
            try{tx.executeWithoutResult(t->{lock();var job=reload(jobId);if(!current(job)){finish(job,"STALE","설정이 변경되어 결과를 반영하지 않았습니다.",0,0,0,0,0);return;}
                String code=e instanceof AiProviderClient.Failure f?f.code:"FAILED",message=e instanceof AiProviderClient.Failure?e.getMessage():"작업 실행 중 오류가 발생했습니다. 설정 및 권한을 확인하세요.";
                if(job.get("job_kind").equals("SYNC")){
                    db.update("UPDATE ba_ai_services SET connection_status=?,auth_status=?,last_checked_at=?,last_sync_status=?,last_sync_summary=? WHERE service_id=?",code.equals("AUTH_FAILED")?"CONNECTED":"FAILED",code.equals("AUTH_FAILED")?"FAILED":"UNKNOWN",now(),code,message,job.get("service_id"));
                }else db.update("UPDATE ba_ai_models SET generation_test_status='FAILED',generation_tested_at=? WHERE model_id=?",now(),job.get("model_id"));
                finish(job,code,message,0,0,0,0,0);
            });}catch(Exception ignored){org.slf4j.LoggerFactory.getLogger(getClass()).error("AI 작업 상태 저장 실패. 만료 작업 복구가 필요합니다.");}
        }
    }
    private record Work(Map<String,Object> job,Map<String,Object> service,Map<String,Object> model){}
    private Map<String,Object> reload(String id){return row("SELECT * FROM ba_ai_sync_jobs WHERE job_id=?",id);}
    private boolean current(Map<String,Object> job){
        if(!Set.of("QUEUED","RUNNING").contains(job.get("state")))return false;
        var lease=row("SELECT * FROM ba_ai_service_job_locks WHERE service_id=?",job.get("service_id"));
        if(!Objects.equals(lease.get("active_job_id"),job.get("job_id")) || !(lease.get("lease_until") instanceof LocalDateTime time) || !time.isAfter(now()))return false;
        var s=service((String)job.get("service_id"));
        if(number(s,"row_revision")!=number(job,"service_revision")||number(s,"credential_revision")!=number(job,"credential_revision"))return false;
        return job.get("model_id")==null || number(model((String)job.get("service_id"),(String)job.get("model_id")),"row_revision")==number(job,"model_revision");
    }
    private void apply(Map<String,Object> job,AiProviderClient.Discovery discovery){
        String serviceId=(String)job.get("service_id");int inserted=0,updated=0;
        db.update("UPDATE ba_ai_models SET provider_availability='UNAVAILABLE' WHERE service_id=? AND last_discovered_at IS NOT NULL",serviceId);
        for(var m:discovery.models()){
            int count=db.update("UPDATE ba_ai_models SET provider_display_name=?,provider_availability='LISTED',provider_input_limit=?,provider_output_limit=?,text_generation_supported=?,last_discovered_at=?,last_sync_job_id=? WHERE service_id=? AND model_code=?",m.name(),m.inputLimit(),m.outputLimit(),m.textSupported(),now(),job.get("job_id"),serviceId,m.code());
            if(count==0){db.update("INSERT INTO ba_ai_models(model_id,service_id,model_code,display_name,registration_origin,provider_availability,provider_display_name,provider_input_limit,provider_output_limit,text_generation_supported,last_discovered_at,last_sync_job_id,billing_type) VALUES(?,?,?,?,'DISCOVERED','LISTED',?,?,?,?,?,?,?)",FoundationService.id(),serviceId,m.code(),m.name(),m.name(),m.inputLimit(),m.outputLimit(),m.textSupported(),now(),job.get("job_id"),service(serviceId).get("service_kind").equals("LOCAL")?"SELF_HOSTED":"UNKNOWN");inserted++;}else updated++;
        }
        int missing=db.queryForObject("SELECT COUNT(*) FROM ba_ai_models WHERE service_id=? AND provider_availability='UNAVAILABLE'",Integer.class,serviceId);
        String message="조회 "+discovery.models().size()+"개 · 신규 "+inserted+"개 · 갱신 "+updated+"개 · 미노출 "+missing+"개";
        db.update("UPDATE ba_ai_services SET connection_status='CONNECTED',auth_status=?,last_checked_at=?,last_sync_at=?,last_sync_status='SUCCEEDED',last_sync_summary=? WHERE service_id=?",Set.of("MOCK","OLLAMA").contains(service(serviceId).get("adapter_type"))?"NOT_REQUIRED":"AUTHENTICATED",now(),now(),message,serviceId);
        finish(job,"SUCCEEDED",message,discovery.models().size(),inserted,updated,missing,discovery.pages());
    }
    private void finish(Map<String,Object> job,String state,String message,int discovered,int inserted,int updated,int missing,int pages){
        // Terminal jobs and a newer service job must never be overwritten by an old worker.
        int changed=db.update("UPDATE ba_ai_sync_jobs SET state=?,message=?,discovered_count=?,inserted_count=?,updated_count=?,not_listed_count=?,page_count=?,finished_at=? WHERE job_id=? AND state IN ('QUEUED','RUNNING')",state,message,discovered,inserted,updated,missing,pages,now(),job.get("job_id"));
        if(changed==0)return;
        if(job.get("job_kind").equals("GENERATION")&&!state.equals("SUCCEEDED"))
            db.update("INSERT INTO ba_ai_generation_tests(test_id,job_id,service_id,model_id,settings_revision,credential_revision,model_revision,state) VALUES(?,?,?,?,?,?,?,?)",FoundationService.id(),job.get("job_id"),job.get("service_id"),job.get("model_id"),job.get("settings_revision"),job.get("credential_revision"),job.get("model_revision"),state);
        int released=db.update("UPDATE ba_ai_service_job_locks SET active_job_id=NULL,lease_until=NULL WHERE service_id=? AND active_job_id=?",job.get("service_id"),job.get("job_id"));
        if(released==1 && job.get("job_kind").equals("SYNC"))db.update("UPDATE ba_ai_services SET last_sync_status=?,last_sync_summary=? WHERE service_id=?",state,message,job.get("service_id"));
        if(released==1 && job.get("job_kind").equals("GENERATION")&&!state.equals("SUCCEEDED"))db.update("UPDATE ba_ai_models SET generation_test_status=? WHERE model_id=?",state,job.get("model_id"));
        foundation.audit((String)job.get("requested_by"),"AI_JOB_COMPLETE","AI_JOB",(String)job.get("job_id"),"kind="+job.get("job_kind")+"; state="+state,"AI 작업 결과 기록");
    }
    @Scheduled(fixedDelay=60000,initialDelay=10000) public void recover(){
        try{tx.executeWithoutResult(t->{lock();var expired=rows("SELECT j.* FROM ba_ai_sync_jobs j JOIN ba_ai_service_job_locks l ON l.active_job_id=j.job_id WHERE l.lease_until<?",now());for(var j:expired)finish(j,"INTERRUPTED","만료된 작업을 회수했습니다. 재시도하세요.",0,0,0,0,0);});}catch(org.springframework.dao.DataAccessException ignored){/* Migration is explicit; startup before schema setup must not expose DB details. */}
    }
    @PreDestroy public void shutdown(){executor.shutdownNow();}
}

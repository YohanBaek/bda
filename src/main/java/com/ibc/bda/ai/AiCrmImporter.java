package com.ibc.bda.ai;

import java.sql.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;

/** One-way, atomic, non-destructive import. Source connections are never written. */
public final class AiCrmImporter {
    public record Report(int sourceServices,int sourceModels,int servicesAdded,int modelsAdded,int servicesKept,int modelsKept,int unresolvedCredentials){}
    public record Verification(int servicesChecked,int modelsChecked,int serviceDifferences,int modelDifferences,int credentialDifferences){}
    private final AiCredentials credentials;private final AiEndpointPolicy endpoints;
    public AiCrmImporter(AiCredentials credentials,AiEndpointPolicy endpoints){this.credentials=credentials;this.endpoints=endpoints;}
    public Verification verify(Connection source,Connection target,String label,Function<String,String> lookup)throws Exception{
        int checkedServices=0,checkedModels=0,serviceDifferences=0,modelDifferences=0,credentialDifferences=0;
        for(var s:rows(source,"SELECT * FROM ai_service ORDER BY service_id")){
            String id=mapping(target,"SERVICE",label+":"+s.get("service_id"));if(id==null){serviceDifferences++;continue;}
            var t=rows(target,"SELECT * FROM ba_ai_services WHERE service_id=?",id).get(0);checkedServices++;
            boolean same=true;for(String field:List.of("service_code","service_name","provider_type","adapter_type","service_kind","base_url","auth_type"))same&=str(s,field,"").equals(str(t,field,""));
            same&=bool(s,"enabled")==bool(t,"enabled")&&bool(s,"external_transfer_allowed")==bool(t,"external_transfer_allowed");if(!same)serviceDifferences++;
            String original=str(s,"credential_ref","").trim(),stored=str(t,"credential_ref","");
            if(original.isBlank()){if(!stored.isBlank())credentialDifferences++;continue;}
            String variable=original.startsWith("env:")?original.substring(4).trim():original.matches("[A-Z][A-Z0-9_]{2,}")?original:null;
            if(variable!=null){String resolved=lookup.apply(variable);if(resolved==null||resolved.isBlank()){if(!stored.equals("env:"+variable))credentialDifferences++;continue;}original=resolved.trim();}
            if(!stored.startsWith("enc:")||!java.security.MessageDigest.isEqual(original.getBytes(java.nio.charset.StandardCharsets.UTF_8),credentials.resolve(stored).getBytes(java.nio.charset.StandardCharsets.UTF_8)))credentialDifferences++;
        }
        for(var m:rows(source,"SELECT * FROM ai_model ORDER BY model_id")){
            String id=mapping(target,"MODEL",label+":"+m.get("model_id"));if(id==null){modelDifferences++;continue;}
            var t=rows(target,"SELECT * FROM ba_ai_models WHERE model_id=?",id).get(0);checkedModels++;
            boolean same=true;for(String field:List.of("model_code","display_name","billing_type","json_mode","thinking_mode","quota_description"))same&=str(m,field,field.equals("billing_type")?"UNKNOWN":field.equals("json_mode")?"NONE":field.equals("thinking_mode")?"UNSUPPORTED":"").equals(str(t,field,""));
            same&=bool(m,"enabled")==bool(t,"enabled")&&bool(m,"default_model")==bool(t,"default_model");same&=number(m,"max_output_tokens",512)==number(t,"max_output_tokens",512);
            String available=str(m,"provider_availability","UNKNOWN");available=Set.of("AVAILABLE","LISTED").contains(available)?"LISTED":Set.of("NOT_LISTED","UNAVAILABLE").contains(available)?"UNAVAILABLE":"UNKNOWN";same&=available.equals(t.get("provider_availability"));if(!same)modelDifferences++;
        }
        return new Verification(checkedServices,checkedModels,serviceDifferences,modelDifferences,credentialDifferences);
    }
    public Report transfer(Connection source,Connection target,String label,String actor,boolean apply,Function<String,String> lookup)throws Exception{
        var services=rows(source,"SELECT * FROM ai_service ORDER BY service_id");var models=rows(source,"SELECT * FROM ai_model ORDER BY service_id,model_id");
        if(services.isEmpty())throw new IllegalStateException("Empty source");
        var parentIds=new HashSet<String>();
        for(var s:services){parentIds.add(s.get("service_id").toString());endpoints.validate(str(s,"adapter_type",""),str(s,"service_kind",""),str(s,"base_url",""));validateLength(s,"service_code",40);validateLength(s,"service_name",100);validateLength(s,"memo",1000);}
        for(var m:models){if(!parentIds.contains(m.get("service_id").toString()))throw new IllegalStateException("Orphan model");validateLength(m,"model_code",200);validateLength(m,"display_name",200);validateLength(m,"quota_description",1000);}
        if(!apply)return new Report(services.size(),models.size(),0,0,0,0,0);
        boolean autoCommit=target.getAutoCommit();target.setAutoCommit(false);
        try{
            rows(target,"SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");
            if(!rows(target,"SELECT active_job_id FROM ba_ai_service_job_locks WHERE active_job_id IS NOT NULL").isEmpty())throw new IllegalStateException("AI jobs active");
            int addedServices=0,addedModels=0,keptServices=0,keptModels=0,unresolved=0;var ids=new HashMap<String,String>();
            for(var s:services){
                String sourceKey=label+":"+s.get("service_id"),existing=mapping(target,"SERVICE",sourceKey),code=str(s,"service_code","");
                if(existing==null){var same=rows(target,"SELECT service_id,adapter_type,base_url FROM ba_ai_services WHERE service_code=?",code);
                    if(!same.isEmpty()){
                        if(!same.get(0).get("adapter_type").equals(s.get("adapter_type"))||!same.get(0).get("base_url").equals(s.get("base_url")))throw new IllegalStateException("Conflicting service code");
                        existing=(String)same.get(0).get("service_id");
                    }
                }
                String id=existing==null?UUID.randomUUID().toString():existing;ids.put(s.get("service_id").toString(),id);
                if(existing==null){
                    var values=new LinkedHashMap<String,Object>();values.put("service_id",id);
                    for(String field:List.of("service_code","service_name","provider_type","adapter_type","service_kind","base_url","auth_type"))values.put(field,str(s,field,""));
                    for(String field:List.of("docs_url","pricing_url","memo"))values.put(field,str(s,field,""));
                    values.put("connect_timeout_ms",number(s,"connect_timeout_ms",5000));values.put("read_timeout_ms",number(s,"read_timeout_ms",180000));
                    values.put("enabled",bool(s,"enabled"));values.put("external_transfer_allowed",bool(s,"external_transfer_allowed"));values.put("policy_verified_at",s.get("policy_verified_at"));
                    values.put("credential_revision",Math.max(0,number(s,"credential_revision",0)));values.put("settings_revision",0);values.put("row_revision",0);
                    String secret=str(s,"credential_ref","");String protectedSecret=null;
                    if(!secret.isBlank()){
                        String variable=secret.startsWith("env:")?secret.substring(4).trim():secret.matches("[A-Z][A-Z0-9_]{2,}")?secret:null;
                        if(variable!=null){String resolved=lookup.apply(variable);if(resolved==null||resolved.isBlank()){protectedSecret=credentials.protect("env:"+variable);unresolved++;}else protectedSecret=credentials.protect(resolved);}
                        else protectedSecret=credentials.protect(secret);
                    }
                    values.put("credential_ref",protectedSecret);
                    values.put("connection_status",str(s,"connection_status","UNKNOWN"));values.put("auth_status",str(s,"auth_status","UNKNOWN"));
                    values.put("last_checked_at",s.get("last_checked_at"));values.put("last_sync_at",s.get("last_model_sync_at"));values.put("last_sync_status",str(s,"last_model_sync_status","NONE"));
                    String summary=str(s,"last_model_sync_summary","");if(secret.length()>=8)summary=summary.replace(secret,"[REDACTED]");values.put("last_sync_summary",summary.length()>500?summary.substring(0,500):summary);
                    if(s.get("created_at")!=null)values.put("created_at",s.get("created_at"));
                    insert(target,"ba_ai_services",values);update(target,"INSERT INTO ba_ai_service_job_locks(service_id) VALUES(?)",id);addedServices++;
                }else keptServices++;
                map(target,"SERVICE",sourceKey,id);
            }
            for(var m:models){
                String parent=ids.get(m.get("service_id").toString()),sourceKey=label+":"+m.get("model_id"),existing=mapping(target,"MODEL",sourceKey);
                if(existing==null){var same=rows(target,"SELECT model_id FROM ba_ai_models WHERE service_id=? AND model_code=?",parent,m.get("model_code"));if(!same.isEmpty())existing=(String)same.get(0).get("model_id");}
                String id=existing==null?UUID.randomUUID().toString():existing;
                if(existing==null){
                    var values=new LinkedHashMap<String,Object>();values.put("model_id",id);values.put("service_id",parent);
                    for(String field:List.of("model_code","display_name"))values.put(field,str(m,field,""));
                    values.put("registration_origin",str(m,"registration_origin","MANUAL"));
                    String availability=str(m,"provider_availability","UNKNOWN");values.put("provider_availability",Set.of("AVAILABLE","LISTED").contains(availability)?"LISTED":Set.of("NOT_LISTED","UNAVAILABLE").contains(availability)?"UNAVAILABLE":"UNKNOWN");
                    values.put("provider_display_name",str(m,"provider_display_name",""));values.put("provider_input_limit",m.get("provider_input_token_limit"));values.put("provider_output_limit",m.get("provider_output_token_limit"));
                    values.put("text_generation_supported",m.get("text_generation_supported")==null?null:bool(m,"text_generation_supported"));values.put("last_discovered_at",m.get("last_discovered_at"));
                    values.put("generation_test_status",str(m,"generation_test_status","NONE"));values.put("generation_tested_at",m.get("generation_tested_at"));values.put("billing_type",str(m,"billing_type","UNKNOWN"));
                    values.put("enabled",bool(m,"enabled"));values.put("default_model",bool(m,"default_model"));values.put("newsletter_enabled",bool(m,"newsletter_enabled"));values.put("context_window_tokens",m.get("context_window_tokens"));
                    values.put("max_output_tokens",number(m,"max_output_tokens",512));values.put("temperature",m.get("temperature")==null?new BigDecimal("0.1"):m.get("temperature"));
                    values.put("json_mode",str(m,"json_mode","NONE"));values.put("thinking_mode",str(m,"thinking_mode","UNSUPPORTED"));values.put("quota_description",str(m,"quota_description",""));
                    values.put("provider_metadata_json",m.get("provider_metadata_json"));values.put("allowed_options_json",m.get("allowed_options_json"));values.put("price_verified_at",m.get("price_verified_at"));
                    if(bool(m,"default_model")){
                        if(!rows(target,"SELECT model_id FROM ba_ai_models WHERE service_id=? AND default_model=TRUE",parent).isEmpty())values.put("default_model",false);
                    }
                    insert(target,"ba_ai_models",values);addedModels++;
                }else keptModels++;
                map(target,"MODEL",sourceKey,id);
            }
            // Map the CRM default service/model to AI_TEST only when BDA has no selection yet.
            var policy=rows(target,"SELECT * FROM ba_ai_model_policies WHERE task_code='AI_TEST'").get(0);
            if(policy.get("model_id")==null){
                String preferred=null;
                try{var sourcePolicy=rows(source,"SELECT default_service_id FROM ai_task_policy WHERE task_code='NEWSLETTER_BRIEF'");if(!sourcePolicy.isEmpty()&&sourcePolicy.get(0).get("default_service_id")!=null)preferred=ids.get(sourcePolicy.get(0).get("default_service_id").toString());}catch(SQLException ignored){}
                var choices=preferred==null?List.<Map<String,Object>>of():rows(target,"SELECT service_id,model_id FROM ba_ai_models WHERE service_id=? AND default_model=TRUE AND enabled=TRUE",preferred);
                if(!choices.isEmpty())update(target,"UPDATE ba_ai_model_policies SET service_id=?,model_id=?,row_revision=row_revision+1 WHERE task_code='AI_TEST'",choices.get(0).get("service_id"),choices.get(0).get("model_id"));
            }
            String run=UUID.randomUUID().toString();update(target,"INSERT INTO ba_ai_import_runs(run_id,source_label,requested_by,services_added,models_added,services_skipped,models_skipped) VALUES(?,?,?,?,?,?,?)",run,label,actor,addedServices,addedModels,keptServices,keptModels);
            update(target,"INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,?,?,?,?)",UUID.randomUUID().toString(),actor,"AI_CRM_IMPORT","AI_IMPORT",run,"services="+addedServices+"; models="+addedModels+"; servicesKept="+keptServices+"; modelsKept="+keptModels,"사용자 요청에 따른 CRM AI 서비스/모델 이관");
            target.commit();return new Report(services.size(),models.size(),addedServices,addedModels,keptServices,keptModels,unresolved);
        }catch(Exception e){target.rollback();throw e;}finally{target.setAutoCommit(autoCommit);}
    }
    private static void validateLength(Map<String,Object> row,String key,int max){if(str(row,key,"").length()>max)throw new IllegalArgumentException("Source field exceeds target size: "+key);}
    private static String str(Map<String,Object> row,String key,String fallback){Object value=row.get(key);return value==null?fallback:value.toString();}
    private static int number(Map<String,Object> row,String key,int fallback){return row.get(key) instanceof Number value?value.intValue():fallback;}
    private static boolean bool(Map<String,Object> row,String key){Object value=row.get(key);return Boolean.TRUE.equals(value)||(value instanceof Number n&&n.intValue()!=0);}
    private static String mapping(Connection connection,String kind,String key)throws SQLException{var values=rows(connection,"SELECT target_id FROM ba_ai_crm_mappings WHERE source_type=? AND source_key=?",kind,key);return values.isEmpty()?null:(String)values.get(0).get("target_id");}
    private static void map(Connection connection,String kind,String key,String id)throws SQLException{if(mapping(connection,kind,key)==null)update(connection,"INSERT INTO ba_ai_crm_mappings(source_type,source_key,target_id) VALUES(?,?,?)",kind,key,id);}
    private static void insert(Connection connection,String table,Map<String,Object> values)throws SQLException{update(connection,"INSERT INTO "+table+"("+String.join(",",values.keySet())+") VALUES("+String.join(",",Collections.nCopies(values.size(),"?"))+")",values.values().toArray());}
    private static void update(Connection connection,String sql,Object... parameters)throws SQLException{try(var statement=connection.prepareStatement(sql)){for(int n=0;n<parameters.length;n++)statement.setObject(n+1,parameters[n]);statement.executeUpdate();}}
    private static List<Map<String,Object>> rows(Connection connection,String sql,Object... parameters)throws SQLException{
        try(var statement=connection.prepareStatement(sql)){for(int n=0;n<parameters.length;n++)statement.setObject(n+1,parameters[n]);try(var result=statement.executeQuery()){var rows=new ArrayList<Map<String,Object>>();var meta=result.getMetaData();while(result.next()){var row=new LinkedHashMap<String,Object>();for(int n=1;n<=meta.getColumnCount();n++)row.put(meta.getColumnLabel(n).toLowerCase(Locale.ROOT),meta.getColumnType(n)==Types.TIMESTAMP?result.getObject(n,LocalDateTime.class):meta.getColumnType(n)==Types.CLOB?result.getString(n):result.getObject(n));rows.add(row);}return rows;}}
    }
}

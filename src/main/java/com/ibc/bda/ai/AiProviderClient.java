package com.ibc.bda.ai;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Provider contracts referenced from CRM, with bounded bodies, no redirects and safe errors. */
@Component
public class AiProviderClient {
    public record Model(String code,String name,Integer inputLimit,Integer outputLimit,Boolean textSupported){}
    public record Discovery(List<Model> models,int pages){}
    public static class Failure extends RuntimeException {
        public final String code;
        public Failure(String code,String message){super(message);this.code=code;}
    }
    private final AiCredentials credentials;private final AiEndpointPolicy policy;
    private final JsonMapper json=JsonMapper.builder().build();
    public AiProviderClient(AiCredentials credentials,AiEndpointPolicy policy){this.credentials=credentials;this.policy=policy;}
    public Discovery discover(Map<String,Object> service){
        check(service);
        String adapter=(String)service.get("adapter_type");
        if(adapter.equals("MOCK"))return new Discovery(List.of(new Model("mock-text-v1","모의 텍스트 모델",4096,512,true)),1);
        String key=key(service);var result=new LinkedHashMap<String,Model>();String cursor="";var cursors=new HashSet<String>();
        long deadline=System.currentTimeMillis()+240000;
        for(int page=1;page<=20;page++){
            String path=adapter.equals("OLLAMA")?"/api/tags":"/models";
            if(adapter.equals("GEMINI"))path+="?pageSize=1000"+(cursor.isEmpty()?"":"&pageToken="+encode(cursor));
            if(adapter.equals("ANTHROPIC"))path+="?limit=1000"+(cursor.isEmpty()?"":"&after_id="+encode(cursor));
            if((adapter.equals("OPENAI") || adapter.equals("OPENAI_COMPATIBLE")) && !cursor.isEmpty())path+="?after="+encode(cursor);
            var body=request(service,path,null,key,deadline);
            var nodes=adapter.equals("OLLAMA") || adapter.equals("GEMINI")?body.path("models"):body.isArray()?body:body.path("data");
            if(!nodes.isArray())throw new Failure("FAILED","Provider 모델 목록의 응답 형식이 올바르지 않습니다.");
            for(var node:nodes){
                String code=text(node,adapter.equals("OLLAMA") || adapter.equals("GEMINI")?"name":"id");
                if(adapter.equals("GEMINI")){
                    if(!contains(node.path("supportedGenerationMethods"),"generateContent"))continue;
                    if(code.startsWith("models/"))code=code.substring(7);
                }
                if(code.isBlank())throw new Failure("FAILED","Provider 모델 ID가 누락되었습니다.");
                if(!code.matches("[A-Za-z0-9][A-Za-z0-9._:/@+\\-]{0,199}") || (!key.isBlank() && code.contains(key)))throw new Failure("FAILED","Provider 모델 ID 형식이 올바르지 않습니다.");
                String name=first(node,"displayName","display_name","name");if(name.isBlank())name=code;
                if(name.length()>200 || (!key.isBlank() && name.contains(key)))throw new Failure("FAILED","Provider 표시명 형식이 올바르지 않습니다.");
                Boolean textSupport=(adapter.equals("OLLAMA")||adapter.equals("GEMINI")||adapter.equals("ANTHROPIC"))?Boolean.TRUE:null;
                if(node.path("capabilities").has("completion_chat"))textSupport=node.path("capabilities").path("completion_chat").asBoolean();
                result.putIfAbsent(code,new Model(code,name,integer(node,"inputTokenLimit","max_input_tokens","context_window","max_context_length"),integer(node,"outputTokenLimit","max_tokens","max_output_tokens"),textSupport));
                if(result.size()>2000)throw new Failure("PARTIAL","모델 목록이 2,000개 제한을 초과하여 반영하지 않았습니다.");
            }
            String next=adapter.equals("GEMINI")?text(body,"nextPageToken"):body.path("has_more").asBoolean(false)?text(body,"last_id"):"";
            if(body.path("has_more").asBoolean(false) && next.isBlank())throw new Failure("PARTIAL","모델 목록의 다음 페이지가 누락되어 반영하지 않았습니다.");
            if(next.isBlank()){
                if(result.isEmpty())throw new Failure("EMPTY","사용 가능한 생성 모델이 없습니다. 기존 모델 설정은 유지됩니다.");
                return new Discovery(List.copyOf(result.values()),page);
            }
            if(!cursors.add(next))throw new Failure("PARTIAL","모델 목록 페이지가 반복되어 반영하지 않았습니다.");cursor=next;
        }
        throw new Failure("PARTIAL","모델 목록의 20페이지 제한을 초과하여 반영하지 않았습니다.");
    }
    public String generate(Map<String,Object> service,String model,int limit){
        check(service);String adapter=(String)service.get("adapter_type");if(adapter.equals("MOCK"))return "OK";
        String path;Map<String,Object> body;String prompt="Reply with OK only.";
        switch(adapter){
            case "OLLAMA" -> {path="/api/generate";body=Map.of("model",model,"prompt",prompt,"stream",false,"options",Map.of("num_predict",limit));}
            case "GEMINI" -> {path="/models/"+encode(model)+":generateContent";body=Map.of("contents",List.of(Map.of("parts",List.of(Map.of("text",prompt)))),"generationConfig",Map.of("maxOutputTokens",limit));}
            case "ANTHROPIC" -> {path="/messages";body=Map.of("model",model,"max_tokens",limit,"messages",List.of(Map.of("role","user","content",prompt)));}
            case "OPENAI" -> {path="/responses";body=Map.of("model",model,"input",prompt,"max_output_tokens",limit,"store",false);}
            default -> {path="/chat/completions";body=Map.of("model",model,"max_tokens",limit,"messages",List.of(Map.of("role","user","content",prompt)));}
        }
        String secret=key(service);var response=request(service,path,body,secret,System.currentTimeMillis()+((Number)service.get("read_timeout_ms")).intValue()+5000L);
        String output=switch(adapter){
            case "OLLAMA" -> text(response,"response");
            case "GEMINI" -> text(response.path("candidates").path(0).path("content").path("parts").path(0),"text");
            case "ANTHROPIC" -> text(response.path("content").path(0),"text");
            case "OPENAI" -> {String found="";for(var item:response.path("output"))for(var content:item.path("content"))if(text(content,"type").equals("output_text"))found+=text(content,"text");yield found;}
            default -> text(response.path("choices").path(0).path("message"),"content");
        };
        if(output.isBlank() || (!secret.isBlank() && output.contains(secret)))throw new Failure("FAILED","Provider가 유효한 텍스트 생성 결과를 반환하지 않았습니다.");return output;
    }
    private void check(Map<String,Object> service){
        policy.validate((String)service.get("adapter_type"),(String)service.get("service_kind"),(String)service.get("base_url"));
        if(service.get("service_kind").equals("EXTERNAL") && !Boolean.TRUE.equals(service.get("external_transfer_allowed")))throw new Failure("POLICY_BLOCKED","외부 전송 허용 설정이 필요합니다.");
    }
    private String key(Map<String,Object> service){return Set.of("MOCK","OLLAMA").contains(service.get("adapter_type"))?"":credentials.resolve((String)service.get("credential_ref"));}
    private JsonNode request(Map<String,Object> service,String path,Map<String,Object> body,String key,long deadline){
        HttpURLConnection connection=null;
        try{
            long remaining=deadline-System.currentTimeMillis();if(remaining<=0)throw new Failure("PARTIAL","Provider 조회 제한시간을 초과했습니다.");
            connection=(HttpURLConnection)URI.create(service.get("base_url")+path).toURL().openConnection();connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout((int)Math.min(((Number)service.get("connect_timeout_ms")).intValue(),remaining));
            connection.setReadTimeout((int)Math.min(((Number)service.get("read_timeout_ms")).intValue(),Math.min(remaining,body==null?60000:900000)));
            connection.setRequestProperty("Accept","application/json");
            switch((String)service.get("adapter_type")){
                case "GEMINI" -> connection.setRequestProperty("x-goog-api-key",key);
                case "ANTHROPIC" -> {connection.setRequestProperty("x-api-key",key);connection.setRequestProperty("anthropic-version","2023-06-01");}
                case "OPENAI","OPENAI_COMPATIBLE" -> connection.setRequestProperty("Authorization","Bearer "+key);
                default -> {}
            }
            if(body!=null){connection.setRequestMethod("POST");connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json");try(var output=connection.getOutputStream()){output.write(json.writeValueAsBytes(body));}}
            int status=connection.getResponseCode();
            if(status==401 || status==403)throw new Failure("AUTH_FAILED","Provider API Key 인증에 실패했습니다.");
            if(status==404 || status==405)throw new Failure("UNSUPPORTED","Provider가 이 API를 지원하지 않습니다. 수동 모델 등록 및 개별 테스트를 사용하세요.");
            if(status==429)throw new Failure("RATE_LIMITED","Provider 요청 한도에 도달했습니다. 잠시 후 재시도하세요.");
            if(status<200 || status>=300)throw new Failure("FAILED","Provider 연결에 실패했습니다. HTTP 상태: "+status);
            byte[] bytes;try(var input=connection.getInputStream();var output=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int count;
                while((count=input.read(buffer))!=-1){
                    if(System.currentTimeMillis()>deadline)throw new Failure("PARTIAL","Provider 응답 제한시간을 초과했습니다.");
                    if(output.size()+count>2*1024*1024)throw new Failure("PARTIAL","Provider 응답 크기 제한을 초과하여 반영하지 않았습니다.");output.write(buffer,0,count);
                }
                bytes=output.toByteArray();
            }
            return json.readTree(bytes);
        }catch(Failure e){throw e;}catch(Exception e){throw new Failure("FAILED","Provider 응답 또는 연결 제한시간을 확인하세요.");}
        finally{if(connection!=null)connection.disconnect();}
    }
    private static String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8).replace("+","%20");}
    private static String text(JsonNode node,String field){return node.path(field).asString("").trim();}
    private static String first(JsonNode node,String... fields){for(String f:fields){String s=text(node,f);if(!s.isBlank())return s;}return "";}
    private static Integer integer(JsonNode node,String... fields){for(String f:fields)if(node.path(f).isIntegralNumber()){int v=node.path(f).asInt();if(v>0)return v;}return null;}
    private static boolean contains(JsonNode node,String value){for(var item:node)if(item.asString("").equals(value))return true;return false;}
}

package com.ibc.bda.ai;

import java.net.URI;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import static com.ibc.bda.foundation.FoundationService.bad;

@Component
public class AiEndpointPolicy {
    public static final Set<String> ADAPTERS=Set.of("MOCK","OLLAMA","OPENAI","GEMINI","ANTHROPIC","OPENAI_COMPATIBLE");
    private final Set<String> ollama,compatible;
    public AiEndpointPolicy(@Value("${bda.ai.ollama-urls:http://192.168.2.121:11434,http://localhost:11434,http://127.0.0.1:11434}")String ollama,
            @Value("${bda.ai.compatible-urls:https://api.groq.com/openai/v1,https://openrouter.ai/api/v1,https://api.mistral.ai/v1,https://api.deepseek.com,https://api.deepseek.com/v1}")String compatible){
        this.ollama=urls(ollama);this.compatible=urls(compatible);
    }
    private Set<String> urls(String value){var result=new HashSet<String>();for(String item:value.split(","))if(!item.isBlank())result.add(item.trim().replaceAll("/+$",""));return Set.copyOf(result);}
    public String validate(String adapter,String kind,String base){
        if(!ADAPTERS.contains(adapter))bad("지원하지 않는 Adapter입니다.");
        String normalized=base==null?"":base.trim().replaceAll("/+$","");
        if(adapter.equals("MOCK")){if(!kind.equals("LOCAL") || !normalized.equals("mock://local"))bad("모의 Provider 주소는 mock://local입니다.");return normalized;}
        URI uri;
        try{uri=URI.create(normalized);}catch(Exception e){bad("API Base URL을 확인하세요.");return "";}
        if(uri.getUserInfo()!=null || uri.getQuery()!=null || uri.getFragment()!=null || uri.getHost()==null || normalized.length()>300)bad("API 주소에는 인증정보·query·fragment를 사용할 수 없습니다.");
        boolean allowed=switch(adapter){
            case "OLLAMA" -> kind.equals("LOCAL") && Set.of("http","https").contains(uri.getScheme()) && ollama.contains(normalized);
            case "OPENAI" -> kind.equals("EXTERNAL") && normalized.equals("https://api.openai.com/v1");
            case "GEMINI" -> kind.equals("EXTERNAL") && normalized.equals("https://generativelanguage.googleapis.com/v1beta");
            case "ANTHROPIC" -> kind.equals("EXTERNAL") && normalized.equals("https://api.anthropic.com/v1");
            default -> kind.equals("EXTERNAL") && uri.getScheme().equals("https") && compatible.contains(normalized);
        };
        if(!allowed)bad("허용 목록에 없는 API 주소 또는 서비스 구분입니다. 서버의 BDA_AI_OLLAMA_URLS/BDA_AI_COMPATIBLE_URLS 설정을 확인하세요.");return normalized;
    }
}

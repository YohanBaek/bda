package com.ibc.bda.ai;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import java.nio.file.Path;
import static com.ibc.bda.foundation.FoundationService.bad;

@Component
public class AiCredentials {
    private final String masterKey; private final Environment environment;private final Path keyFile;
    public AiCredentials(String masterKey,Environment environment){this(masterKey,"",environment);}
    @Autowired public AiCredentials(@Value("${bda.ai.master-key:}")String masterKey,
            @Value("${bda.ai.master-key-file:./data/secrets/ai-master.key}")String keyFile,Environment environment){
        this.masterKey=masterKey;this.environment=environment;this.keyFile=keyFile.isBlank()?null:Path.of(keyFile);
    }
    public String protect(String input){
        String value=input.trim();
        if(value.startsWith("env:")){
            if(!value.substring(4).matches("[A-Z][A-Z0-9_]{2,99}"))bad("Credential 환경변수명을 확인하세요.");return value;
        }
        if(value.length()<8 || value.length()>4096 || value.matches("(?s).*[\\r\\n].*"))bad("API Key 입력값을 확인하세요.");
        try{
            byte[] nonce=new byte[12];new SecureRandom().nextBytes(nonce);
            var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true),new GCMParameterSpec(128,nonce));
            return "enc:"+Base64.getEncoder().encodeToString(nonce)+":"+Base64.getEncoder().encodeToString(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        }catch(Exception e){bad("AI 키 저장 경로의 쓰기 권한 또는 암호화 키 설정을 확인하세요.");return "";}
    }
    public String resolve(String stored){
        try{
            if(stored==null || stored.isBlank())throw new Exception();
            String value;
            if(stored.startsWith("env:"))value=environment.getProperty(stored.substring(4));
            else {String[] parts=stored.split(":",3);var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.getDecoder().decode(parts[1])));value=new String(cipher.doFinal(Base64.getDecoder().decode(parts[2])),StandardCharsets.UTF_8);}
            if(value==null || value.isBlank() || value.matches("(?s).*[\\r\\n].*"))throw new Exception();return value;
        }catch(Exception e){throw new AiProviderClient.Failure("AUTH_FAILED","Credential 환경변수 또는 저장 키를 확인하세요.");}
    }
    private SecretKeySpec key(boolean create)throws Exception{
        byte[] decoded;
        if(!masterKey.isBlank())decoded=Base64.getDecoder().decode(masterKey);
        else {if(keyFile==null)throw new IllegalStateException();decoded=AiLocalKeyStore.load(keyFile,create);}
        if(decoded.length!=32)throw new IllegalArgumentException();return new SecretKeySpec(decoded,"AES");
    }
}

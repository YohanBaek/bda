package com.ibc.bda;

import com.ibc.bda.ai.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;

class AiProviderClientTest {
    private Map<String,Object> service(String adapter,String base){var m=new HashMap<String,Object>();m.put("adapter_type",adapter);m.put("service_kind",adapter.equals("OLLAMA")?"LOCAL":"EXTERNAL");m.put("base_url",base);m.put("credential_ref","env:BDA_AI_FIXTURE");m.put("external_transfer_allowed",true);m.put("connect_timeout_ms",1000);m.put("read_timeout_ms",5000);return m;}
    @Test void allAdaptersAuthenticateDiscoverAndGenerateWithLocalStub()throws Exception{
        for(String adapter:List.of("OLLAMA","OPENAI","OPENAI_COMPATIBLE","GEMINI","ANTHROPIC")){
            var calls=new AtomicInteger();var authorization=new AtomicReference<String>();var path=new AtomicReference<String>();var body=new AtomicReference<String>();
            var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            server.createContext("/",exchange->{try{calls.incrementAndGet();authorization.set(exchange.getRequestHeaders().getFirst(adapter.equals("GEMINI")?"x-goog-api-key":adapter.equals("ANTHROPIC")?"x-api-key":"Authorization"));path.set(exchange.getRequestURI().getPath());body.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
                String response;
                if(exchange.getRequestMethod().equals("GET"))response=switch(adapter){case "OLLAMA"->"{\"models\":[{\"name\":\"fixture-model\"}]}";case "GEMINI"->"{\"models\":[{\"name\":\"models/fixture-model\",\"supportedGenerationMethods\":[\"generateContent\"]}]}";default->"{\"data\":[{\"id\":\"fixture-model\"}],\"has_more\":false}";};
                else response=switch(adapter){case "OLLAMA"->"{\"response\":\"OK\"}";case "GEMINI"->"{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"OK\"}]}}]}";case "ANTHROPIC"->"{\"content\":[{\"type\":\"text\",\"text\":\"OK\"}]}";case "OPENAI"->"{\"output\":[{\"content\":[{\"type\":\"output_text\",\"text\":\"OK\"}]}]}";default->"{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}";};
                byte[] bytes=response.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().add("Content-Type","application/json");exchange.sendResponseHeaders(200,bytes.length);exchange.getResponseBody().write(bytes);
            }finally{exchange.close();}});server.start();
            try{
                String base="http://127.0.0.1:"+server.getAddress().getPort();
                // Only test fixtures override the production HTTPS allowlist, to reach this in-process server.
                var endpoints=new AiEndpointPolicy(base,""){@Override public String validate(String a,String k,String url){assertEquals(base,url);return url;}};
                var client=new AiProviderClient(new AiCredentials("",new MockEnvironment().withProperty("BDA_AI_FIXTURE","synthetic-provider-key")),endpoints);
                var service=service(adapter,base);assertEquals("fixture-model",client.discover(service).models().get(0).code());
                assertEquals("OK",client.generate(service,"fixture-model",32));assertEquals(2,calls.get());
                if(!adapter.equals("OLLAMA"))assertEquals(adapter.equals("GEMINI")||adapter.equals("ANTHROPIC")?"synthetic-provider-key":"Bearer synthetic-provider-key",authorization.get());
                assertFalse(body.get().contains("synthetic-provider-key"));assertTrue(body.get().contains("Reply with OK only."));
                assertTrue(path.get().contains(adapter.equals("OLLAMA")?"generate":adapter.equals("GEMINI")?"generateContent":adapter.equals("ANTHROPIC")?"messages":adapter.equals("OPENAI")?"responses":"completions"));
            }finally{server.stop(0);}
        }
    }
    @Test void emptyMalformedPartialAndRedirectResponsesDoNotReturnPartialModels()throws Exception{
        var response=new AtomicReference<>("{\"models\":[]}");var status=new AtomicInteger(200);var requests=new AtomicInteger();
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",exchange->{try{requests.incrementAndGet();byte[] bytes=response.get().getBytes(StandardCharsets.UTF_8);if(status.get()==302)exchange.getResponseHeaders().add("Location","http://127.0.0.1:1/private");exchange.sendResponseHeaders(status.get(),bytes.length);exchange.getResponseBody().write(bytes);}finally{exchange.close();}});server.start();
        try{
            String base="http://127.0.0.1:"+server.getAddress().getPort();var endpoints=new AiEndpointPolicy(base,""){@Override public String validate(String a,String k,String url){return url;}};
            var client=new AiProviderClient(new AiCredentials("",new MockEnvironment().withProperty("BDA_AI_FIXTURE","synthetic-provider-key")),endpoints);
            var s=service("OLLAMA",base);assertEquals("EMPTY",assertThrows(AiProviderClient.Failure.class,()->client.discover(s)).code);
            response.set("{\"wrong\":[]}");assertEquals("FAILED",assertThrows(AiProviderClient.Failure.class,()->client.discover(s)).code);
            status.set(401);assertEquals("AUTH_FAILED",assertThrows(AiProviderClient.Failure.class,()->client.discover(s)).code);
            status.set(302);int before=requests.get();assertEquals("FAILED",assertThrows(AiProviderClient.Failure.class,()->client.discover(s)).code);assertEquals(before+1,requests.get());
            status.set(200);response.set("{\"models\":[{\"name\":\"models/fixture\",\"supportedGenerationMethods\":[\"generateContent\"]}],\"nextPageToken\":\"repeat\"}");
            assertEquals("PARTIAL",assertThrows(AiProviderClient.Failure.class,()->client.discover(service("GEMINI",base))).code);
            s.put("service_kind","EXTERNAL");s.put("external_transfer_allowed",false);before=requests.get();assertEquals("POLICY_BLOCKED",assertThrows(AiProviderClient.Failure.class,()->client.discover(s)).code);assertEquals(before,requests.get());
        }finally{server.stop(0);}
    }
}

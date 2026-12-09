package com.ibc.bda.document;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import tools.jackson.databind.json.JsonMapper;

/** Content-addressed source evidence only. Never caches permissions, mutable mappings or field definitions. */
final class WordSourceCache {
 private final int entriesLimit,bytesLimit,entryLimit;
 private final LinkedHashMap<String,byte[]> entries=new LinkedHashMap<>(16,.75f,true);
 private final ConcurrentHashMap<String,CompletableFuture<byte[]>> loading=new ConcurrentHashMap<>();
 private final JsonMapper json=JsonMapper.builder().build();
 private int bytes;
 WordSourceCache(){this(8,16*1024*1024,4*1024*1024);}
 WordSourceCache(int entriesLimit,int bytesLimit,int entryLimit){this.entriesLimit=entriesLimit;this.bytesLimit=bytesLimit;this.entryLimit=entryLimit;}
 Map<String,Object> get(String key,Supplier<Map<String,Object>> loader){
  byte[] cached; synchronized(entries){cached=entries.get(key);}if(cached!=null)return copy(cached);
  var own=new CompletableFuture<byte[]>();var pending=loading.putIfAbsent(key,own);
  if(pending!=null)return copy(await(pending));
  try{
   // A prior loader can finish between the first cache lookup and acquiring this key.
   synchronized(entries){cached=entries.get(key);}if(cached!=null){own.complete(cached);return copy(cached);}
   byte[] encoded=json.writeValueAsBytes(loader.get());
   if(encoded.length<=entryLimit&&encoded.length<=bytesLimit)synchronized(entries){
    var prior=entries.put(key,encoded);bytes+=encoded.length-(prior==null?0:prior.length);
    while(entries.size()>entriesLimit||bytes>bytesLimit){var it=entries.entrySet().iterator();var first=it.next();bytes-=first.getValue().length;it.remove();}
   }
   own.complete(encoded);return copy(encoded);
  }catch(RuntimeException|Error failure){own.completeExceptionally(failure);throw failure;}
  finally{loading.remove(key,own);}
 }
 private byte[] await(CompletableFuture<byte[]> future){try{return future.join();}catch(CompletionException e){if(e.getCause() instanceof RuntimeException r)throw r;if(e.getCause() instanceof Error error)throw error;throw new IllegalStateException("원본 조사 결과를 읽을 수 없습니다.",e.getCause());}}
 private Map<String,Object> copy(byte[] encoded){return json.readValue(encoded,new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});}
}

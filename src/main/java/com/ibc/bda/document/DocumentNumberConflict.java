package com.ibc.bda.document;
import org.springframework.http.HttpStatus;import org.springframework.web.server.ResponseStatusException;
public final class DocumentNumberConflict extends ResponseStatusException {
 private final String existingUrl;
 public DocumentNumberConflict(String protocol,int version,String existingId){super(HttpStatus.CONFLICT,"문서번호 ‘"+protocol+"’의 버전 "+version+"이 이미 등록되어 있습니다. 기존 문서를 확인하거나 다른 문서번호·버전을 입력하세요.");existingUrl=existingId==null?"":"/studies/documents/"+existingId;}
 public String existingUrl(){return existingUrl;}
}

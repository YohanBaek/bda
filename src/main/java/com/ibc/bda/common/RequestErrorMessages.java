package com.ibc.bda.common;
import org.springframework.dao.*;
/** Human-readable messages only; database exceptions and SQL are never sent to the browser. */
public final class RequestErrorMessages {
 private RequestErrorMessages(){}
 public record Error(int status,String code,String message){}
 public static Error database(DataAccessException e){
  if(e instanceof DataAccessResourceFailureException||e instanceof TransientDataAccessResourceException)return new Error(503,"DATABASE_UNAVAILABLE","데이터베이스에 연결하지 못했습니다. 입력 내용은 유지됩니다. 잠시 후 처리 결과를 확인하고 다시 시도하세요.");
  if(e instanceof DuplicateKeyException)return new Error(409,"DUPLICATE_VALUE","이미 등록된 값입니다. 기존 목록이나 문서번호·버전을 확인하세요.");
  if(e instanceof DataIntegrityViolationException)return new Error(409,"DATA_CONFLICT","연결된 데이터 또는 필수 입력값을 확인하세요. 사용 중인 항목은 삭제할 수 없습니다.");
  if(e instanceof ConcurrencyFailureException)return new Error(409,"SAVE_CONFLICT","다른 변경과 저장이 겹쳤습니다. 입력 내용을 유지한 채 최신 상태를 확인하고 다시 시도하세요.");
  return new Error(500,"SAVE_FAILED","요청을 처리하지 못했습니다. 입력 내용은 유지됩니다. 처리 결과를 확인한 후 다시 시도하세요.");
 }
 public static String human(String s){return s==null||s.isBlank()?"요청을 처리할 수 없습니다.":s.replaceFirst("^[A-Z][A-Z0-9_]+:\\s*","");}
}

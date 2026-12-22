package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;
import tools.jackson.databind.json.JsonMapper;

/** Versioned metadata only. A display alias is never SQL or permission to read business data. */
@Service
public class StableFieldCatalog {
    private final JdbcTemplate db;
    private final FoundationService foundation;
    private final AutomationAudit audit;
    private static final JsonMapper JSON=JsonMapper.builder().build();
    public StableFieldCatalog(JdbcTemplate db,FoundationService foundation,AutomationAudit audit){this.db=db;this.foundation=foundation;this.audit=audit;}

    @Transactional(readOnly=true)
    public Map<String,Object> browse(String actor,String query){
        foundation.require(actor,"document-mappings","VIEW");
        String q=Objects.toString(query,"").trim().toLowerCase(Locale.ROOT);
        if(q.length()>100)bad("INVALID_INPUT","검색어는 100자 이하로 입력하세요.");
        var revision=revision("");var body=body(revision);
        var rows=rows(body,"fields").stream().filter(f->(f.get("field_key")+" "+f.get("label")+" "+f.get("field_definition_id")+" "+f.get("physical_source_path")).toLowerCase(Locale.ROOT).contains(q)).toList();
        return Map.of("catalogRevisionId",revision.get("catalog_revision_id"),"revisionNo",revision.get("revision_no"),"sha256",revision.get("sha256"),"fields",rows,"state","REFERENCE_METADATA_ONLY");
    }

    @Transactional(readOnly=true)
    public Map<String,Object> resolve(String actor,String alias,String revisionId){
        foundation.require(actor,"document-mappings","VIEW");validAlias(alias);
        var revision=revision(revisionId);var data=body(revision);var fields=rows(data,"fields");
        // Registered semantic keys are unique. A shared physical display needs an explicit binding selector.
        boolean semantic=fields.stream().anyMatch(f->alias.equals(f.get("field_key")));
        if(!semantic&&fields.stream().filter(f->alias.equals(f.get("physical_source_path"))).map(f->f.get("field_definition_id")).distinct().count()>1)
            bad("AMBIGUOUS_FIELD_ALIAS","같은 표시 경로를 여러 항목이 사용합니다. 역할과 입력 항목을 선택하세요.");
        var owned=rows(data,"aliases").stream().filter(a->alias.equals(a.get("alias_path"))).findFirst();
        if(owned.isEmpty())bad("FIELD_NOT_REGISTERED","등록되지 않은 항목입니다. 입력 항목 목록에서 선택하세요.");
        var a=owned.orElseThrow();if(!"ACTIVE".equals(a.get("state")))bad("FIELD_ALIAS_RETIRED","사용 중지된 별칭입니다. 현재 입력 항목을 선택하세요.");
        var field=fields.stream().filter(f->Objects.equals(a.get("field_definition_id"),f.get("field_definition_id"))).findFirst().orElseThrow(()->new IllegalStateException("카탈로그 별칭 참조 무결성 오류"));
        var result=new LinkedHashMap<String,Object>(field);result.put("catalog_revision_id",revision.get("catalog_revision_id"));return result;
    }

    @Transactional
    public Map<String,Object> publish(String actor,String reason){
        foundation.require(actor,"document-mappings","WRITE");String why=FoundationService.text(reason,300,"카탈로그 개정 사유");
        lock();var before=revision("");var after=capture(actor,why);
        if(!Objects.equals(before.get("catalog_revision_id"),after.get("catalogRevisionId")))
            audit.recordEntity(actor,"FIELD_CATALOG_PUBLISH","FIELD_CATALOG",after.get("catalogRevisionId").toString(),null,summary(before),after,why);
        return after;
    }

    @Transactional
    public Map<String,Object> addAlias(String actor,String fieldId,String alias,String reason){
        foundation.require(actor,"document-mappings","WRITE");validAlias(alias);lock();
        var target=db.queryForList("SELECT field_definition_id FROM bda_field_definition WHERE field_definition_id=?",fieldId);
        if(target.isEmpty())bad("FIELD_NOT_REGISTERED","등록된 Field ID를 선택하세요.");
        if(db.queryForObject("SELECT COUNT(*) FROM bda_field_definition WHERE physical_source_path=?",Integer.class,alias)>1)
            bad("AMBIGUOUS_FIELD_ALIAS","공유 물리 경로는 전역 별칭으로 등록할 수 없습니다.");
        var semantic=db.queryForList("SELECT field_definition_id FROM bda_field_definition WHERE field_key=?",alias);
        if(!semantic.isEmpty()&&!fieldId.equals(semantic.get(0).get("field_definition_id")))conflict();
        var old=db.queryForList("SELECT alias_path,field_definition_id,state FROM bda_field_alias WHERE alias_path=? FOR UPDATE",alias);
        if(!old.isEmpty()&&!fieldId.equals(old.get(0).get("field_definition_id")))conflict();
        String why=FoundationService.registrationReason(old.isEmpty(),reason);
        if(old.isEmpty())db.update("INSERT INTO bda_field_alias(alias_path,field_definition_id,state,created_by) VALUES(?,?,'ACTIVE',?)",alias,fieldId,actor);
        else if(!"ACTIVE".equals(old.get(0).get("state")))db.update("UPDATE bda_field_alias SET state='ACTIVE',retired_at_utc=NULL WHERE alias_path=?",alias);
        else return capture(actor,why);
        var result=capture(actor,why);
        audit.recordEntity(actor,"FIELD_ALIAS_REGISTER","FIELD_CATALOG",fieldId,null,old,Map.of("alias",alias,"fieldId",fieldId,"catalog",result),why);
        return result;
    }

    @Transactional
    public Map<String,Object> retireAlias(String actor,String alias,String reason){
        foundation.require(actor,"document-mappings","WRITE");validAlias(alias);String why=FoundationService.text(reason,300,"별칭 사용 중지 사유");lock();
        var old=db.queryForList("SELECT alias_path,field_definition_id,state FROM bda_field_alias WHERE alias_path=? FOR UPDATE",alias);
        if(old.isEmpty())bad("FIELD_NOT_REGISTERED","등록되지 않은 별칭입니다.");
        if("ACTIVE".equals(old.get(0).get("state"))){
            db.update("UPDATE bda_field_alias SET state='RETIRED',retired_at_utc=CURRENT_TIMESTAMP WHERE alias_path=?",alias);
            var result=capture(actor,why);audit.recordEntity(actor,"FIELD_ALIAS_RETIRE","FIELD_CATALOG",old.get(0).get("field_definition_id").toString(),null,old,Map.of("alias",alias,"state","RETIRED","catalog",result),why);return result;
        }
        return capture(actor,why);
    }

    /** Internal caller already authorizes and owns the business transaction. Never called from a GET. */
    public Map<String,Object> freeze(){requireTransaction();lock();return capture(null,"기존 업무 저장에 연결된 카탈로그 개정");}

    private Map<String,Object> capture(String actor,String reason){
        requireTransaction();
        var fields=db.queryForList("SELECT * FROM bda_field_definition ORDER BY field_key");
        var known=new HashMap<String,Object>();for(var alias:db.queryForList("SELECT alias_path,field_definition_id FROM bda_field_alias"))known.put(alias.get("alias_path").toString(),alias.get("field_definition_id"));
        for(var field:fields){
            String key=field.get("field_key").toString(),id=Objects.toString(field.get("field_definition_id"),"");
            if(id.isBlank())throw new IllegalStateException("안정 Field ID가 없는 정의는 동결할 수 없습니다.");
            // New definitions get a semantic alias once. Retired aliases are never silently revived.
            Object owner=known.get(key);
            if(owner==null)db.update("INSERT INTO bda_field_alias(alias_path,field_definition_id,state,created_by) VALUES(?,?,'ACTIVE',?)",key,id,actor);
            else if(!id.equals(owner))conflict();
            var adapter=new TreeMap<String,Object>();for(String name:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(name,field.get(name));
            field.put("read_adapter_revision","META1:"+hash(encode(adapter)));
        }
        var aliases=db.queryForList("SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        var data=new TreeMap<String,Object>();data.put("schemaVersion",1);data.put("fields",fields.stream().map(TreeMap::new).toList());data.put("aliases",aliases.stream().map(TreeMap::new).toList());
        String content=encode(data),hash=hash(content);
        if(content.getBytes(StandardCharsets.UTF_8).length>16*1024*1024)bad("CATALOG_TOO_LARGE","필드 사전 개정의 크기 한도를 초과했습니다.");
        var existing=db.queryForList("SELECT catalog_revision_id,revision_no,sha256 FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1");
        if(!existing.isEmpty()&&hash.equals(existing.get(0).get("sha256")))return ref(existing.get(0));
        String id=FoundationService.id();long number=db.queryForObject("SELECT COALESCE(MAX(revision_no),0)+1 FROM bda_field_catalog_revision",Long.class);
        db.update("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason,created_by) VALUES(?,?,?,?,?,?,?)",id,number,fields.size(),content,hash,reason,actor);
        for(var f:fields){String snapshot=encode(new TreeMap<>(f));db.update("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)",id,f.get("field_definition_id"),f.get("field_key"),snapshot,hash(snapshot));}
        return Map.of("catalogRevisionId",id,"revisionNo",number,"sha256",hash);
    }
    private Map<String,Object> revision(String id){
        var found=id==null||id.isBlank()?db.queryForList("SELECT * FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1"):db.queryForList("SELECT * FROM bda_field_catalog_revision WHERE catalog_revision_id=?",id);
        if(found.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"카탈로그 개정을 찾을 수 없습니다.");return found.get(0);
    }
    private Map<String,Object> body(Map<String,Object> revision){String content=revision.get("content_json").toString();if(!hash(content).equals(revision.get("sha256")))throw new IllegalStateException("필드 카탈로그 무결성 검증 실패");return JSON.readValue(content,Map.class);}
    private Map<String,Object> summary(Map<String,Object> r){return Map.of("catalogRevisionId",r.get("catalog_revision_id"),"sha256",r.get("sha256"));}
    private Map<String,Object> ref(Map<String,Object> r){return Map.of("catalogRevisionId",r.get("catalog_revision_id"),"revisionNo",r.get("revision_no"),"sha256",r.get("sha256"));}
    private static String encode(Object v){return JSON.writeValueAsString(v);}
    private static String hash(String s){return DocxInspector.hash(s.getBytes(StandardCharsets.UTF_8));}
    @SuppressWarnings("unchecked") private static List<Map<String,Object>> rows(Map<String,Object> m,String key){return m.get(key) instanceof List<?> list?(List<Map<String,Object>>)list:List.of();}
    private void lock(){requireTransaction();db.queryForObject("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE",Integer.class);}
    private static void requireTransaction(){if(!TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("카탈로그 변경은 업무 트랜잭션과 함께 저장해야 합니다.");}
    private static void validAlias(String alias){if(alias==null||alias.length()>150||!(alias.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")||alias.matches("[A-Za-z\\p{IsHangul}][A-Za-z0-9_\\p{IsHangul}]*")))bad("INVALID_FIELD_ALIAS","한글·영문·숫자·밑줄로 된 별칭 또는 등록된 항목 경로를 입력하세요.");}
    private static void conflict(){throw new FieldCatalogError(HttpStatus.CONFLICT,"FIELD_ALIAS_OWNERSHIP_CONFLICT","기존 별칭을 다른 항목에 재사용할 수 없습니다.");}
    private static void bad(String code,String message){throw new FieldCatalogError(HttpStatus.UNPROCESSABLE_ENTITY,code,message);}
}

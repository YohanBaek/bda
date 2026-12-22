package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import com.ibc.bda.foundation.FoundationService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** MVP purpose/method foundation: allowlisted project adapters, atomic raw/resolved/audit and retry safety. */
@Service
public class RichDocumentTextService {
    public static final Set<String> TARGETS=Set.of("mvp.purpose.full","mvp.purpose.partial","mvp.method.description.full","mvp.method.description.partial");
    private static final Set<String> SOURCES=Set.of("project.study_no","project.analyte_name","project.species","project.matrix","project.test_product_name","project.reference_product_name","organization.test_facility.name_ko","organization.test_facility.name_en","organization.sponsor.name_ko","organization.reference_drug_manufacturer.name_ko","facility.address");
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private final JdbcTemplate db;private final FoundationService foundation;private final DocumentService documents;private final AutomationAudit audit;private final FieldImpactService impacts;
    public RichDocumentTextService(JdbcTemplate db,FoundationService foundation,DocumentService documents,AutomationAudit audit,FieldImpactService impacts){this.db=db;this.foundation=foundation;this.documents=documents;this.audit=audit;this.impacts=impacts;}
    private record Context(Map<String,Object> document,Map<String,Object> project,Map<String,Object> template,String catalog,String catalogHash,Map<String,Map<String,Object>> fields,Map<String,Map<String,Object>> aliases,String sourceHash){}

    @Transactional(readOnly=true) public Map<String,Object> read(String actor,String document){
        var c=context(actor,document);var sourceRows=new ArrayList<Map<String,Object>>();
        for(var f:c.fields().values())if(SOURCES.contains(f.get("field_key"))&&!"RICH_TEXT_BLOCK".equals(f.get("value_type"))) {
            String key=f.get("field_key").toString();Object value=ProjectRegistry.resolve(c.project(),key);var row=new TreeMap<String,Object>();row.put("fieldKey",key);row.put("fieldDefinitionId",f.get("field_definition_id"));row.put("catalogRevisionId",c.catalog());row.put("label",f.get("label"));row.put("displayAlias",displayAlias(c,f));row.put("displayPath",(key.startsWith("organization.")||key.startsWith("facility.")?"기관·과제 담당자":"과제 식별정보")+" > "+f.get("label"));row.put("available",value!=null&&!value.toString().isBlank());row.put("value",Objects.toString(value,""));sourceRows.add(row);
        }
        sourceRows.sort(Comparator.comparing(f->f.get("fieldKey").toString()));
        var values=db.queryForList("SELECT field_key,raw_ast_json,raw_display_text,resolved_ast_json,resolved_text,dependency_snapshot_json,source_snapshot_hash,parser_version,row_revision,entered_by,updated_at_utc FROM bda_study_field WHERE document_id=? AND raw_ast_json IS NOT NULL ORDER BY field_key",document);
        var targets=db.queryForList("SELECT f.field_key,f.label,b.block_id,s.section_id,s.title section_title FROM bda_template_section_field l JOIN bda_field_definition f ON f.field_key=l.field_key JOIN bda_template_block b ON b.block_id=l.block_id JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND f.value_type='RICH_TEXT_BLOCK' ORDER BY s.sort_order,b.sort_order,f.field_key",c.template().get("template_id"));targets.removeIf(t->!TARGETS.contains(t.get("field_key")));
        return Map.of("documentId",document,"draftRevision",c.document().get("draft_revision"),"status",c.document().get("status"),"catalogRevisionId",c.catalog(),"sourceHash",c.sourceHash(),"sources",sourceRows,"targets",targets,"values",values,"parserVersion",RichTextProgram.VERSION,"editableDraft",DocumentApprovalPolicy.editableDraft(c.document()));
    }
    @Transactional(readOnly=true) public Map<String,Object> preview(String actor,String document,Map<String,Object> request){
        if(canonical(request).getBytes(StandardCharsets.UTF_8).length>1_000_000)bad("TEXT_LENGTH_EXCEEDED","미리보기 요청의 크기 한도를 초과했습니다.");
        var c=context(actor,document);requireSource(c,request);target(c,request);return output(evaluate(c,request));
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Map<String,Object> save(String actor,String document,Map<String,Object> request){
        foundation.require(actor,"studies","WRITE");var initial=documents.document(actor,document);var owner=documents.study(actor,text(initial,"study_id"));
        // Use the project -> study order of the project editor. Pin mutable organization rows as well.
        if(owner.get("project17_id")!=null){var project=db.queryForMap("SELECT * FROM bda_project WHERE project_id=? FOR UPDATE",owner.get("project17_id"));
            var organizations=new TreeSet<String>();for(String field:List.of("test_facility_org_id","sponsor_org_id","reference_drug_manufacturer_org_id"))if(project.get(field)!=null)organizations.add(project.get(field).toString());for(String id:organizations)db.queryForList("SELECT organization_id FROM bda_organization WHERE organization_id=? FOR UPDATE",id);}
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",initial.get("study_id"));
        db.queryForList("SELECT document_id FROM bda_study_document WHERE document_id=? FOR UPDATE",document);db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",initial.get("template_id"));
        // Serialize catalog publication before checking the metadata generation used by the editor.
        db.queryForObject("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE",Integer.class);
        String key=text(request,"requestKey");if(!key.matches("[a-zA-Z0-9_-]{16,80}"))bad("INVALID_REQUEST_KEY","저장 요청 식별자를 확인하세요.");String requestBody=canonical(request);if(requestBody.getBytes(StandardCharsets.UTF_8).length>1_000_000)bad("TEXT_LENGTH_EXCEEDED","저장 요청의 크기 한도를 초과했습니다.");String requestHash=hash(requestBody);
        var previous=db.queryForList("SELECT actor_id,request_sha256,response_json FROM bda_document_text_request WHERE document_id=? AND request_key=?",document,key);
        if(!previous.isEmpty()){var old=previous.get(0);if(!actor.equals(old.get("actor_id"))||!requestHash.equals(old.get("request_sha256")))conflict("IDEMPOTENCY_KEY_REUSED","같은 저장 요청 식별자로 다른 내용을 전송할 수 없습니다.");return JSON.readValue(old.get("response_json").toString(),Map.class);}
        var c=context(actor,document);if(!DocumentApprovalPolicy.editableDraft(c.document()))conflict("DOCUMENT_READ_ONLY","편집 가능한 작업본에서 문안을 저장하세요.");
        long revision=number(request,"draftRevision");if(revision!=((Number)c.document().get("draft_revision")).longValue())conflict("DRAFT_REVISION_CONFLICT","다른 저장으로 초안이 변경되었습니다. 입력을 보존한 후 최신 내용을 확인하세요.");requireSource(c,request);
        Object rawChanges=request.get("changes");if(!(rawChanges instanceof List<?> list)||list.isEmpty()||list.size()>4)bad("INVALID_TEXT_SAVE","저장할 문안은 1개에서 4개까지 선택하세요.");
        var changes=new ArrayList<AutomationAudit.FieldChange>();var seen=new HashSet<String>();var reasons=new LinkedHashSet<String>();var rows=new ArrayList<Map<String,Object>>();
        for(Object item:(List<?>)rawChanges){if(!(item instanceof Map<?,?>))bad("INVALID_TEXT_SAVE","저장 항목을 확인하세요.");@SuppressWarnings("unchecked") var change=(Map<String,Object>)item;
            var block=target(c,change);String fieldKey=text(change,"fieldKey");if(!seen.add(fieldKey))bad("DUPLICATE_TEXT_FIELD","같은 문안 항목은 한 번만 저장하세요.");
            var existing=db.queryForList("SELECT * FROM bda_study_field WHERE document_id=? AND field_key=?",document,fieldKey);Map<String,Object> before=existing.isEmpty()?Map.of():existing.get(0);long rowRevision=existing.isEmpty()?0:((Number)before.get("row_revision")).longValue();if(number(change,"rowRevision")!=rowRevision)conflict("FIELD_REVISION_CONFLICT","문안 항목이 변경되었습니다. 최신 내용을 확인하세요.");
            var result=evaluate(c,change);var after=output(result);String id=c.fields().get(fieldKey).get("field_definition_id").toString();after.put("field_definition_id",id);after.put("catalog_revision_id",c.catalog());after.put("template_binding_revision",c.template().get("outline_revision"));
            // Repeating an identical save with a new request key does not invent a field change.
            boolean same=!before.isEmpty()&&Objects.equals(before.get("raw_ast_json"),result.rawAst())&&Objects.equals(before.get("source_snapshot_hash"),result.sourceHash())&&Objects.equals(before.get("resolved_ast_json"),result.resolvedAst());
            if(!same){String why=FoundationService.registrationReason(before.isEmpty(),text(change,"reason"));reasons.add(why);
                if(existing.isEmpty())db.update("INSERT INTO bda_study_field(document_id,field_key,value_state,entered_by) VALUES(?,?,'VALUE',?)",document,fieldKey,actor);
                db.update("UPDATE bda_study_field SET value_state='VALUE',value_text=NULL,value_decimal=NULL,value_date=NULL,unit_code=NULL,na_reason='',source_type='MANUAL',raw_ast_json=?,raw_display_text=?,resolved_ast_json=?,resolved_text=?,dependency_snapshot_json=?,source_snapshot_hash=?,parser_version=?,field_definition_id=?,catalog_revision_id=?,template_binding_revision=?,entered_by=?,updated_at_utc=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE document_id=? AND field_key=?",result.rawAst(),result.rawDisplay(),result.resolvedAst(),result.resolvedText(),result.dependencies(),result.sourceHash(),RichTextProgram.VERSION,id,c.catalog(),c.template().get("outline_revision"),actor,document,fieldKey);
                after.put("reason",why);after.put("row_revision",rowRevision+1);var affected=impacts.invalidate(document,c.template().get("template_id").toString(),impacts.reachable(c.template().get("template_id").toString(),fieldKey));changes.add(new AutomationAudit.FieldChange(fieldKey,id,text(block,"section_key"),text(block,"block_key"),before,after,affected));rowRevision++;
            }
            rows.add(Map.of("fieldKey",fieldKey,"rowRevision",rowRevision,"resolvedText",result.resolvedText()));
        }
        String event=null;if(!changes.isEmpty()){db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=?",document);revision++;String why=reasons.size()==1?reasons.iterator().next():"복합 문안 일괄 저장 (항목별 사유는 상세 기록)";event=audit.recordFields(actor,c.template().get("template_id").toString(),document,c.document().get("study_id").toString(),why,changes);}
        var response=new LinkedHashMap<String,Object>();response.put("documentId",document);response.put("draftRevision",revision);response.put("changedFields",changes.size());response.put("values",rows);response.put("eventId",event);
        db.update("INSERT INTO bda_document_text_request(document_id,request_key,actor_id,request_sha256,response_json,event_id) VALUES(?,?,?,?,?,?)",document,key,actor,requestHash,JSON.writeValueAsString(response),event);return response;
    }
    private Context context(String actor,String document){
        var d=documents.document(actor,document);if(!"METHOD_VALIDATION_PROTOCOL".equals(d.get("document_type")))bad("TEXT_SCOPE_UNSUPPORTED","이번 단계의 복합 문안은 분석법밸리데이션 계획서에서 사용합니다.");var owner=documents.study(actor,text(d,"study_id"));if(owner.get("project17_id")==null)bad("PROJECT_REQUIRED","등록된 MV 과제의 문서에서 사용하세요.");
        var project=ProjectRegistry.view(db,owner.get("project17_id").toString());if(!"MV".equals(project.get("projectType")))bad("PROJECT_TYPE_MISMATCH","MV 과제의 문서에서 사용하세요.");
        var template=db.queryForMap("SELECT template_id,sha256,outline_revision FROM bda_document_template WHERE template_id=?",d.get("template_id"));if(!Objects.equals(d.get("template_sha256"),template.get("sha256")))conflict("TEMPLATE_HASH_CHANGED","문서에 고정된 양식의 해시를 확인하세요.");
        var catalog=db.queryForMap("SELECT catalog_revision_id,content_json,sha256 FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1");String body=text(catalog,"content_json");if(!hash(body).equals(catalog.get("sha256")))throw new IllegalStateException("필드 사전 무결성 검증 실패");Map<?,?> content=JSON.readValue(body,Map.class);
        var fields=new TreeMap<String,Map<String,Object>>();for(Object object:(List<?>)content.get("fields")){@SuppressWarnings("unchecked") var f=(Map<String,Object>)object;fields.put(text(f,"field_key"),f);}
        var aliases=new TreeMap<String,Map<String,Object>>();for(Object object:(List<?>)content.get("aliases")){@SuppressWarnings("unchecked") var a=(Map<String,Object>)object;aliases.put(text(a,"alias_path"),a);}
        String sourceHash=hash(canonical(Map.of("project",project,"template",template,"catalogHash",catalog.get("sha256"),"parserVersion",RichTextProgram.VERSION)));
        return new Context(d,project,template,text(catalog,"catalog_revision_id"),text(catalog,"sha256"),fields,aliases,sourceHash);
    }
    private Map<String,Object> target(Context c,Map<String,Object> change){
        String key=text(change,"fieldKey"),blockId=text(change,"blockId");if(!TARGETS.contains(key)||!c.fields().containsKey(key))bad("TEXT_TARGET_NOT_REGISTERED","목적 또는 분석방법의 등록된 문안 항목을 선택하세요.");
        var blocks=db.queryForList("SELECT b.*,s.section_key FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id JOIN bda_template_section_field l ON l.block_id=b.block_id WHERE s.template_id=? AND b.block_id=? AND l.field_key=?",c.template().get("template_id"),blockId,key);if(blocks.size()!=1)bad("TEXT_TARGET_NOT_MAPPED","선택한 문단·표에 문안 항목이 연결되어 있지 않습니다.");new MvpP1Scope(db).require(text(c.document(),"document_id"),text(blocks.get(0),"section_id"));return blocks.get(0);
    }
    private RichTextProgram.Result evaluate(Context c,Map<String,Object> change){
        Map<String,Object> ast;if(change.get("rawAst") instanceof Map<?,?> map){if(change.containsKey("rawText"))bad("DUPLICATE_TEXT_CANONICAL","문안 원문은 한 가지 형식으로 전송하세요.");@SuppressWarnings("unchecked") var supplied=(Map<String,Object>)map;ast=supplied;}else {if(!(change.get("rawText") instanceof String))bad("INVALID_TEXT_AST","문안 원문을 입력하세요.");ast=RichTextProgram.parseDisplay(text(change,"rawText"),alias->sourceAlias(c,alias));}
        ast=typedTokens(c,ast);
        return RichTextProgram.evaluate(ast,node->{if(!c.catalog().equals(text(node,"catalog_revision_id")))conflict("CATALOG_REVISION_CONFLICT","입력 항목 사전이 변경되었습니다. 최신 항목을 다시 확인하세요.");var f=c.fields().values().stream().filter(x->Objects.equals(x.get("field_definition_id"),node.get("field_definition_id"))).findFirst().orElseThrow(()->error("FIELD_NOT_REGISTERED","등록되지 않은 Field ID입니다."));if(node.containsKey("field_key")&&!Objects.equals(f.get("field_key"),node.get("field_key")))bad("FIELD_ID_MISMATCH","항목 코드와 Field ID가 일치하지 않습니다.");if(node.containsKey("display_alias")){String alias=text(node,"display_alias");var a=c.aliases().get(alias);boolean contextAlias=alias.equals(f.get("physical_source_path"))&&a==null;if(!contextAlias&&(a==null||!"ACTIVE".equals(a.get("state"))||!Objects.equals(a.get("field_definition_id"),f.get("field_definition_id"))))bad("FIELD_ALIAS_MISMATCH","표시 경로와 입력 항목을 확인하세요.");}return source(c,f);},c.sourceHash());
    }
    private Map<String,Object> typedTokens(Context c,Map<String,Object> input){
        if(!(input.get("nodes") instanceof List<?> list))return input;var nodes=new ArrayList<Object>();
        for(Object item:list){if(item instanceof Map<?,?> node&&"TEXT".equals(node.get("type"))&&node.get("text") instanceof String text&&text.contains("$$")){
            if(!Set.of("type","text","marks").containsAll(node.keySet()))bad("UNSUPPORTED_TEXT_ATTRIBUTE","허용되지 않은 문안 속성이 있습니다.");
            for(Object parsed:(List<?>)RichTextProgram.parseDisplay(text,alias->sourceAlias(c,alias)).get("nodes")){@SuppressWarnings("unchecked")var canonical=new LinkedHashMap<String,Object>((Map<String,Object>)parsed);if(node.containsKey("marks"))canonical.put("marks",node.get("marks"));nodes.add(canonical);}
        }else nodes.add(item);}var normalized=new LinkedHashMap<String,Object>(input);normalized.put("nodes",nodes);return normalized;
    }
    private RichTextProgram.Source sourceAlias(Context c,String alias){
        long matches=c.fields().values().stream().filter(f->alias.equals(f.get("physical_source_path"))).map(f->f.get("field_definition_id")).distinct().count();if(matches>1)bad("AMBIGUOUS_FIELD_ALIAS","같은 표시 경로를 여러 항목이 사용합니다. 역할이 표시된 항목을 선택하세요.");var a=c.aliases().get(alias);if(a==null)bad("FIELD_NOT_REGISTERED","등록되지 않은 항목입니다.");if(!"ACTIVE".equals(a.get("state")))bad("FIELD_ALIAS_RETIRED","사용 중지된 항목 경로입니다.");var f=c.fields().values().stream().filter(x->Objects.equals(x.get("field_definition_id"),a.get("field_definition_id"))).findFirst().orElseThrow(()->error("FIELD_NOT_REGISTERED","항목을 찾을 수 없습니다."));return source(c,f);
    }
    private RichTextProgram.Source source(Context c,Map<String,Object> field){
        String key=text(field,"field_key");if("RICH_TEXT_BLOCK".equals(field.get("value_type")))bad("TXT-005","복합 문안은 다른 문안의 변수로 사용할 수 없습니다.");if(!SOURCES.contains(key))bad("TEXT_SOURCE_NOT_ALLOWED","이번 단계에서 지원하는 과제·기관 항목을 선택하세요.");Object value=ProjectRegistry.resolve(c.project(),key);if(value==null||value.toString().isBlank())bad("TEXT_SOURCE_UNSET",field.get("label")+": 원래 입력 화면에서 값을 먼저 등록하세요.");
        var snapshot=new TreeMap<String,Object>();snapshot.put("project_id",c.project().get("projectId"));snapshot.put("project_row_revision",c.project().get("row_revision"));snapshot.put("project_snapshot_hash",hash(canonical(c.project())));snapshot.put("read_adapter_revision",field.get("read_adapter_revision"));snapshot.put("catalog_sha256",c.catalogHash());snapshot.put("value_state","VALUE");snapshot.put("value_sha256",hash(value.toString()));if(Set.of("project.species","project.matrix").contains(key))snapshot.put("code_revision",c.project().get(key.substring(8)));
        return new RichTextProgram.Source(text(field,"field_definition_id"),key,displayAlias(c,field),c.catalog(),value.toString(),snapshot);
    }
    private String displayAlias(Context c,Map<String,Object> field){String path=text(field,"physical_source_path"),id=text(field,"field_definition_id");var a=c.aliases().get(path);return a!=null&&"ACTIVE".equals(a.get("state"))&&id.equals(a.get("field_definition_id"))?path:text(field,"field_key");}
    private void requireSource(Context c,Map<String,Object> request){if(!c.sourceHash().equals(text(request,"expectedSourceHash")))conflict("SOURCE_REVISION_CONFLICT","참조하는 과제·코드·양식 정보가 변경되었습니다. 입력을 보존한 후 원천 값을 다시 확인하세요.");}
    private static LinkedHashMap<String,Object> output(RichTextProgram.Result result){var out=new LinkedHashMap<String,Object>();out.put("raw_ast_json",result.rawAst());out.put("raw_display_text",result.rawDisplay());out.put("resolved_ast_json",result.resolvedAst());out.put("resolved_text",result.resolvedText());out.put("dependency_snapshot_json",result.dependencies());out.put("source_snapshot_hash",result.sourceHash());out.put("parser_version",RichTextProgram.VERSION);return out;}
    private static String canonical(Object value){if(value instanceof Map<?,?> map){var sorted=new TreeMap<String,Object>();map.forEach((k,v)->sorted.put(k.toString(),JSON.readValue(canonical(v),Object.class)));return JSON.writeValueAsString(sorted);}if(value instanceof List<?> list)return JSON.writeValueAsString(list.stream().map(x->JSON.readValue(canonical(x),Object.class)).toList());return JSON.writeValueAsString(value);}
    private static String hash(String value){return DocxInspector.hash(value.getBytes(StandardCharsets.UTF_8));}
    private static String text(Map<String,Object> values,String key){return Objects.toString(values.get(key),"");}
    private static long number(Map<String,Object> values,String key){Object n=values.get(key);if(!(n instanceof Number)||((Number)n).longValue()<0||!n.toString().matches("[0-9]+"))bad("INVALID_REVISION","문서 및 항목의 개정 번호를 확인하세요.");return ((Number)n).longValue();}
    private static FieldCatalogError error(String code,String message){return new FieldCatalogError(HttpStatus.UNPROCESSABLE_ENTITY,code,message);}
    private static void bad(String code,String message){throw error(code,message);}
    private static void conflict(String code,String message){throw new FieldCatalogError(HttpStatus.CONFLICT,code,message);}
}

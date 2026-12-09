package com.ibc.bda.document;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;

/** Independent immutable candidate revisions for PLAN, FILE and WORD; no operational approval. */
@Service
public class ReportMappingService {
 public static final List<String> LAYERS=List.of("PLAN_TO_REPORT","SOURCE_FILE_TO_REPORT","REPORT_TO_WORD");
 private final JdbcTemplate db;private final FoundationService foundation;private final PlanSourceService codec;private final AutomationAudit audit;
 public ReportMappingService(JdbcTemplate db,FoundationService f,PlanSourceService c,AutomationAudit a){this.db=db;foundation=f;codec=c;audit=a;}
 public List<Map<String,Object>> dictionary(){return db.queryForList("SELECT * FROM bda_report_field ORDER BY sort_order,field_key");}
 public Map<String,Object> field(String key){return dictionary().stream().filter(f->key.equals(f.get("field_key"))).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"보고서 항목을 확인하세요."));}
 private Map<String,Object> template(String id,String type){var rows=db.queryForList("SELECT template_id,document_type,sha256,form_no,template_revision,inspection_status,status FROM bda_document_template WHERE template_id=? AND document_type=?",id,type);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"계획서·보고서 양식 유형을 확인하세요.");return rows.get(0);}
 private String scope(String layer,String source,String target){if(!LAYERS.contains(layer))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"매핑 단계를 확인하세요.");return layer.equals("PLAN_TO_REPORT")?source+":"+target:target;}
 public Map<String,Object> latest(String layer,String source,String target){var rows=db.queryForList("SELECT * FROM bda_report_map_revision WHERE layer=? AND scope_key=? ORDER BY revision_no DESC LIMIT 1",layer,scope(layer,source,target));return rows.isEmpty()?Map.of():verified(rows.get(0));}
 public Map<String,Object> revision(String id){return verified(db.queryForList("SELECT * FROM bda_report_map_revision WHERE mapping_id=?",id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"보고서 매핑 개정을 찾을 수 없습니다.")));}
 private Map<String,Object> verified(Map<String,Object> row){if(!PlanSourceService.hash(PlanSourceService.str(row.get("content_json"))).equals(row.get("sha256")))throw new IllegalStateException("보고서 매핑 해시 불일치");return row;}
 public List<Map<String,Object>> entries(Map<String,Object> mapping){return mapping.isEmpty()?List.of():PlanSourceService.rows(codec.parse(mapping.get("content_json").toString()),"entries");}
 public Map<String,Object> model(String actor,String source,String target){foundation.require(actor,"document-mappings","VIEW");var plans=db.queryForList("SELECT template_id,form_no,template_revision FROM bda_document_template WHERE document_type='METHOD_VALIDATION_PROTOCOL' ORDER BY created_at DESC");var reports=db.queryForList("SELECT template_id,form_no,template_revision,inspection_status FROM bda_document_template WHERE document_type='METHOD_VALIDATION_REPORT' ORDER BY created_at DESC");if(source.isBlank()&&!plans.isEmpty())source=plans.get(0).get("template_id").toString();if(target.isBlank()&&!reports.isEmpty())target=reports.get(0).get("template_id").toString();var layers=new ArrayList<Map<String,Object>>();if(!target.isBlank()){template(target,"METHOD_VALIDATION_REPORT");if(!source.isBlank())template(source,"METHOD_VALIDATION_PROTOCOL");for(String l:LAYERS){var row=l.equals("PLAN_TO_REPORT")&&source.isBlank()?Map.<String,Object>of():latest(l,source,target);layers.add(Map.of("layer",l,"revision",row.isEmpty()?0:row.get("revision_no"),"entries",entries(row),"history",PlanEvidenceTime.rows(db,"SELECT mapping_id,revision_no,sha256,created_by,created_at FROM bda_report_map_revision WHERE layer=? AND scope_key=? ORDER BY revision_no DESC LIMIT 20",l,scope(l,source,target))));}}
  return Map.of("plans",plans,"reports",reports,"source",source,"target",target,"dictionary",dictionary(),"sourceFields",source.isBlank()?List.of():db.queryForList("SELECT DISTINCT f.field_key,f.label,f.value_type FROM bda_field_definition f JOIN bda_template_section_field l ON l.field_key=f.field_key JOIN bda_template_section s ON s.section_id=l.section_id WHERE s.template_id=? AND f.value_type IN ('TEXT','DATE') ORDER BY f.label,f.field_key",source),"layers",layers);
 }
 public Map<String,String> reportLabels(){var result=new LinkedHashMap<String,String>();for(var row:dictionary())result.put(row.get("field_key").toString(),row.get("label").toString());return result;}
 public Map<String,String> sourceLabels(){var result=new LinkedHashMap<String,String>();for(var row:db.queryForList("SELECT field_key,label FROM bda_field_definition"))result.put(row.get("field_key").toString(),row.get("label").toString());return result;}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public String save(String actor,Map<String,String> form){foundation.require(actor,"document-mappings","WRITE");String layer=DocumentService.required(form,"layer",24),target=DocumentService.required(form,"targetTemplate",36),source=DocumentService.optional(form,"sourceTemplate",36);var t=template(target,"METHOD_VALIDATION_REPORT");if(layer.equals("PLAN_TO_REPORT"))template(source,"METHOD_VALIDATION_PROTOCOL");String key=scope(layer,source,target);
  db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",target);t=template(target,"METHOD_VALIDATION_REPORT");if(!"DRAFT".equals(t.get("status")))PlanSourceService.fail("초안 보고서 양식의 시험 매핑만 수정할 수 있습니다.");
  var before=latest(layer,source,target);long current=before.isEmpty()?0:((Number)before.get("revision_no")).longValue();if(DocumentService.revision(form)!=current)PlanSourceService.fail("매핑이 변경되었습니다. 최신 목록을 조회한 후 다시 저장하세요.");
  String reason=FoundationService.registrationReason(before.isEmpty(),form.get("reason")),fieldKey=DocumentService.required(form,"targetField",100);var definition=field(fieldKey);var entries=new ArrayList<>(entries(before));boolean remove=DocumentService.checked(form,"remove");
  if(remove&&entries.stream().noneMatch(e->fieldKey.equals(e.get("targetField"))))PlanSourceService.fail("삭제할 연결이 없습니다.");entries.removeIf(e->fieldKey.equals(e.get("targetField")));
  if(!remove){var entry=new TreeMap<String,Object>();entry.put("targetField",fieldKey);entry.put("type",definition.get("value_type"));
   if(layer.equals("PLAN_TO_REPORT")){
    if(!"IMPORT_PLAN".equals(definition.get("source_mode")))PlanSourceService.fail("실제 날짜·결론·결과 항목은 계획서 가져오기 대상이 아닙니다.");String from=DocumentService.required(form,"sourceField",100);
    var definitions=db.queryForList("SELECT DISTINCT f.field_key,f.value_type FROM bda_field_definition f JOIN bda_template_section_field l ON l.field_key=f.field_key JOIN bda_template_section s ON s.section_id=l.section_id WHERE f.field_key=? AND s.template_id=?",from,source);
    if(definitions.isEmpty()||!Objects.equals(definition.get("value_type"),definitions.get(0).get("value_type")))PlanSourceService.fail("원천과 대상의 형식이 일치하는 항목을 선택하세요.");
    entry.put("sourceField",from);entry.put("direction","COPY_AS_PLANNED");entry.put("transform","IDENTITY");
   }else if(layer.equals("SOURCE_FILE_TO_REPORT")){
    if(!"RESULT_FILE".equals(definition.get("source_mode")))PlanSourceService.fail("결과자료 전용 항목을 선택하세요.");String sheet=DocumentService.required(form,"sheet",80),range=DocumentService.required(form,"range",40);
    if(!range.matches("[A-Z]{1,3}[1-9][0-9]{0,6}(:[A-Z]{1,3}[1-9][0-9]{0,6})?"))PlanSourceService.fail("셀 범위는 A1 또는 A1:D20 형식으로 입력하세요.");entry.put("sheet",sheet);entry.put("range",range);entry.put("status","UNVERIFIED_CANDIDATE");
   }else{String tag=DocumentService.required(form,"tag",100);if(!tag.matches("[A-Za-z][A-Za-z0-9_.-]{0,99}"))PlanSourceService.fail("Word 고유 이름은 영문자로 시작하는 영문·숫자·점·밑줄·하이픈을 사용하세요.");if(entries.stream().anyMatch(e->tag.equals(e.get("tag"))))PlanSourceService.fail("다른 항목에 사용한 Word 고유 이름입니다.");entry.put("tag",tag);entry.put("status","UNVERIFIED_CANDIDATE");}
   entries.add(entry);
  }
  entries.sort(Comparator.comparing(e->e.get("targetField").toString()));var content=new TreeMap<String,Object>();content.put("schemaVersion",1);content.put("layer",layer);content.put("purpose","TEST_ONLY");content.put("state","DRAFT");content.put("targetTemplateHash",t.get("sha256"));if(layer.equals("PLAN_TO_REPORT"))content.put("sourceTemplateHash",template(source,"METHOD_VALIDATION_PROTOCOL").get("sha256"));content.put("entries",entries);String body=codec.encode(content),hash=PlanSourceService.hash(body),id=FoundationService.id();
  String change=audit.record(actor,"REPORT_MAPPING_REVISION",target,null,null,null,null,null,before.isEmpty()?Map.of():Map.of("mappingId",before.get("mapping_id"),"sha256",before.get("sha256")),Map.of("mappingId",id,"layer",layer,"revision",current+1,"sha256",hash,"entries",entries),reason,List.of());
  db.update("INSERT INTO bda_report_map_revision(mapping_id,layer,scope_key,source_template_id,target_template_id,revision_no,content_json,sha256,created_by,change_id) VALUES(?,?,?,?,?,?,?,?,?,?)",id,layer,key,layer.equals("PLAN_TO_REPORT")?source:null,target,current+1,body,hash,actor,change);return id;
 }
}

package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import com.ibc.bda.foundation.FoundationService;

/** P1 authoring preparation. No operational report, plan inheritance or release is created here. */
@Service
public class ReportPreparationService {
 public static final List<Map<String,String>> FIELDS=List.of(
  Map.of("key","analysis_start_actual","label","분석 개시일 (실제)","type","DATE","section","분석 일정"),
  Map.of("key","experiment_start_actual","label","실험 개시일 (실제)","type","DATE","section","분석 일정"),
  Map.of("key","experiment_end_actual","label","실험 종료일 (실제)","type","DATE","section","분석 일정"),
  Map.of("key","analysis_end_actual","label","분석 종료일 (실제)","type","DATE","section","분석 일정"),
  Map.of("key","conclusion","label","결론 초안","type","TEXT","section","결론"),
  Map.of("key","deviation","label","계획 대비 변경·일탈 설명","type","TEXT","section","분석보고서의 변경"),
  Map.of("key","notes","label","작성 비고","type","TEXT","section","개요")
 );
 private final JdbcTemplate db;private final FoundationService foundation;private final MvWorkspaceService workspaces;private final TemplateCatalog templates;private final DocxOutlineExtractor outlines;private final AutomationAudit audit;private final ApprovedPlanEligibility eligibility;
 private final JsonMapper json=JsonMapper.builder().build();private final WordSourceCache sourceCache=new WordSourceCache(4,8*1024*1024,2*1024*1024);
 public ReportPreparationService(JdbcTemplate db,FoundationService f,MvWorkspaceService w,TemplateCatalog t,DocxOutlineExtractor o,AutomationAudit a,ApprovedPlanEligibility e){this.db=db;foundation=f;workspaces=w;templates=t;outlines=o;audit=a;eligibility=e;}
 public static class Conflict extends RuntimeException {private final Map<String,Object> current;public Conflict(Map<String,Object> current){super("다른 사용자가 먼저 저장했습니다. 서버 값과 비교한 후 다시 저장하세요.");this.current=current;}public Map<String,Object> current(){return current;}}
 private Map<String,Object> stored(String study){return db.queryForList("SELECT * FROM bda_mvr_draft WHERE study_id=?",study).stream().findFirst().orElse(Map.of());}
 private Map<String,Object> fields(Map<String,Object> draft){return draft.isEmpty()?Map.of():json.readValue((String)draft.get("fields_json"),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});}
 private List<Map<String,Object>> templateOptions(){return db.queryForList("SELECT template_id,form_no,template_revision,status,inspection_status,sha256,file_name FROM bda_document_template WHERE document_type='METHOD_VALIDATION_REPORT' AND status<>'RETIRED' ORDER BY template_revision DESC,template_id");}
 public Map<String,Object> model(String actor,String study,String requestedTemplate){var s=workspaces.mv(actor,study);var draft=stored(study);var options=templateOptions();String selected=requestedTemplate.isBlank()?(draft.isEmpty()?(options.isEmpty()?"":options.get(0).get("template_id").toString()):Objects.toString(draft.get("template_id"),"")):requestedTemplate;
  var template=options.stream().filter(t->t.get("template_id").equals(selected)).findFirst().orElse(Map.of());if(!selected.isBlank()&&template.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"보고서 양식 버전을 확인하세요.");
  var result=new LinkedHashMap<String,Object>();result.put("study",s);result.put("project",workspaces.project(actor,s.get("project_id").toString()));result.put("draft",draft);result.put("values",fields(draft));result.put("definitions",FIELDS);result.put("templates",options);result.put("selectedTemplate",selected);result.put("template",template);
  var sections=List.<Map<String,Object>>of();String outlineError="";if(!selected.isBlank())try{byte[] original=templates.original(selected);String hash=DocxInspector.hash(original);var inventory=sourceCache.get(hash,()->{var rows=new ArrayList<Map<String,Object>>();for(var section:outlines.extract(original,"METHOD_VALIDATION_REPORT")){var row=new LinkedHashMap<String,Object>();row.put("key",section.key());row.put("title",section.title());row.put("number",section.number());row.put("scope",section.scope());row.put("depth",section.depth());row.put("blocks",section.blocks().stream().map(b->Map.of("key",b.key(),"type",b.type(),"label",b.label(),"locator",b.locator(),"text",Objects.toString(b.preview().get("text"),"").substring(0,Math.min(1600,Objects.toString(b.preview().get("text"),"").length())))).toList());rows.add(row);}return Map.of("sections",rows);});sections=FrozenWordValues.rows(inventory,"sections");}catch(IllegalArgumentException|IllegalStateException e){outlineError="원본 구조를 조사하지 못했습니다. 입력 준비 내용은 보존할 수 있으며 양식 점검이 필요합니다.";}
  result.put("sections",sections);result.put("outlineError",outlineError);result.put("planPolicy",planPolicy(actor,study));result.put("checkpoints",history(actor,study));result.put("canWrite",canWrite(actor));return result;
 }
 private boolean canWrite(String actor){try{foundation.require(actor,"studies","WRITE");return true;}catch(ResponseStatusException e){return false;}}
 /** Until full-plan approval evidence/QA policy is implemented, no legacy or status-only fallback is eligible. */
 public Map<String,Object> planPolicy(String actor,String study){return eligibility.evaluate(actor,"",study,"METHOD_VALIDATION_REPORT","OPERATIONAL",java.time.Instant.now()).model();}
 @Transactional public Map<String,Object> blockedImport(String actor,String study){foundation.require(actor,"studies","WRITE");var policy=planPolicy(actor,study);audit.record(actor,"MVR_PLAN_IMPORT_BLOCKED",null,null,study,null,null,null,Map.of(),policy,"전체 승인 계획서 원천 연결 미구현; 운영 승계 차단",List.of());return policy;}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Map<String,Object> checkpoint(String actor,String study,Map<String,String> f){foundation.require(actor,"studies","WRITE");var s=workspaces.mv(actor,study);db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);s=workspaces.mv(actor,study);if(!"DRAFT".equals(s.get("status")))throw new ResponseStatusException(HttpStatus.CONFLICT,"진행 중인 MV에서만 작성 준비를 저장할 수 있습니다.");var before=stored(study);long expected=DocumentService.revision(f),current=before.isEmpty()?0:((Number)before.get("row_revision")).longValue();if(expected!=current)throw new Conflict(comparison(before));
  String reason=FoundationService.registrationReason(before.isEmpty(),f.get("reason"));String no=DocumentService.required(f,"reportNo",100),version=DocumentService.required(f,"reportRevision",40),kind=f.getOrDefault("reportKind","UNSET");if(!Set.of("UNSET","INTERIM","FINAL").contains(kind))bad("보고서 구분을 확인하세요.");
  var data=new LinkedHashMap<String,Object>();LocalDate previous=null;for(var definition:FIELDS){String key=definition.get("key"),value=DocumentService.optional(f,key,4000);if(definition.get("type").equals("DATE")){LocalDate date=DocumentService.date(f,key);if(date!=null){if(previous!=null&&date.isBefore(previous))bad("실제 분석개시 → 실험개시 → 실험종료 → 분석종료 순서를 확인하세요.");previous=date;}}data.put(key,Map.of("state",value.isBlank()?"UNSET":"VALUE","value",value,"source","REPORT_INPUT"));}
  for(var old:fields(before).entrySet())if(old.getKey().startsWith("planned.")||old.getKey().startsWith("result."))data.put(old.getKey(),old.getValue());
  String template=DocumentService.optional(f,"templateId",36),hash=null;if(!template.isBlank()){var t=templateOptions().stream().filter(x->template.equals(x.get("template_id"))).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"MVR 양식 버전을 확인하세요."));templates.original(template);hash=t.get("sha256").toString();}
  if(!before.isEmpty()&&!Objects.equals(before.get("template_id"),template.isBlank()?null:template)&&data.keySet().stream().anyMatch(k->k.startsWith("planned.")||k.startsWith("result.")))bad("계획값·결과자료를 연결한 보고서는 고정된 보고서 양식을 유지하세요. 새 양식은 별도 보고서 개정 경로에서 연결해야 합니다.");
  String content=json.writeValueAsString(data);String id=before.isEmpty()?FoundationService.id():before.get("draft_id").toString();long revision=current+1,checkpoint=before.isEmpty()?1:((Number)before.get("checkpoint_revision")).longValue()+1;
  if(before.isEmpty())db.update("INSERT INTO bda_mvr_draft(draft_id,study_id,report_no,report_revision,report_kind,template_id,template_sha256,fields_json,row_revision,checkpoint_revision,created_by,edited_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",id,study,no,version,kind,template.isBlank()?null:template,hash,content,revision,checkpoint,actor,actor);
  else if(db.update("UPDATE bda_mvr_draft SET report_no=?,report_revision=?,report_kind=?,template_id=?,template_sha256=?,fields_json=?,row_revision=?,checkpoint_revision=?,edited_by=?,edited_at=CURRENT_TIMESTAMP WHERE draft_id=? AND row_revision=?",no,version,kind,template.isBlank()?null:template,hash,content,revision,checkpoint,actor,id,current)!=1)throw new Conflict(comparison(stored(study)));
  var after=new LinkedHashMap<String,Object>();after.put("draftId",id);after.put("projectId",s.get("project_id"));after.put("studyId",study);after.put("studyNo",s.get("study_no"));after.put("projectNo",workspaces.project(actor,s.get("project_id").toString()).get("project_no"));after.put("purpose","PREPARATION_ONLY");after.put("reportNo",no);after.put("reportRevision",version);after.put("reportKind",kind);after.put("templateId",template);after.put("templateHash",Objects.toString(hash,""));after.put("fields",data);after.put("draftRevision",revision);after.put("checkpointRevision",checkpoint);
  String body=json.writeValueAsString(after);if(body.getBytes(StandardCharsets.UTF_8).length>60000)bad("작성 준비 기록은 UTF-8 60,000바이트 이하로 입력하세요.");String change=audit.record(actor,"MVR_PREPARATION_CHECKPOINT",template.isBlank()?null:template,null,study,null,null,null,before.isEmpty()?Map.of():comparison(before),after,reason,List.of());
  db.update("INSERT INTO bda_mvr_draft_checkpoint(checkpoint_id,draft_id,checkpoint_revision,draft_revision,content_json,sha256,change_id,created_by) VALUES(?,?,?,?,?,?,?,?)",FoundationService.id(),id,checkpoint,revision,body,DocxInspector.hash(body.getBytes(StandardCharsets.UTF_8)),change,actor);
  return Map.of("revision",revision,"checkpointRevision",checkpoint,"purpose","PREPARATION_ONLY","message","보고서 작성 준비 내용을 임시저장했습니다. 공식 보고서 승인·발행은 별도입니다.");
 }
 private Map<String,Object> comparison(Map<String,Object> d){if(d.isEmpty())return Map.of("revision",0,"values",Map.of());return Map.of("revision",d.get("row_revision"),"reportNo",d.get("report_no"),"reportRevision",d.get("report_revision"),"reportKind",d.get("report_kind"),"templateId",Objects.toString(d.get("template_id"),""),"values",fields(d),"editedBy",d.get("edited_by"),"editedAt",d.get("edited_at").toString());}
 public List<Map<String,Object>> history(String actor,String study){workspaces.mv(actor,study);return db.queryForList("SELECT c.checkpoint_id,c.checkpoint_revision,c.draft_revision,c.sha256,c.created_by,c.created_at FROM bda_mvr_draft_checkpoint c JOIN bda_mvr_draft d ON d.draft_id=c.draft_id WHERE d.study_id=? ORDER BY c.checkpoint_revision DESC LIMIT 25",study);}
 public String checkpointJson(String actor,String study,String id){workspaces.mv(actor,study);var row=db.queryForList("SELECT c.content_json,c.sha256 FROM bda_mvr_draft_checkpoint c JOIN bda_mvr_draft d ON d.draft_id=c.draft_id WHERE d.study_id=? AND c.checkpoint_id=?",study,id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"작성 준비 기록을 찾을 수 없습니다."));String body=row.get("content_json").toString();if(!DocxInspector.hash(body.getBytes(StandardCharsets.UTF_8)).equals(row.get("sha256")))throw new IllegalStateException("작성 준비 기록 무결성 오류");return body;}
 private void bad(String message){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}

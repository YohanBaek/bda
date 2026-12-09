package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;
import tools.jackson.databind.json.JsonMapper;

/** Immutable P1 internal confirmation, explicitly separate from official approval and signatures. */
@Service
public class PlanSourceService {
 public static final String POLICY="P1_TEST_ONLY_v1";
 private final JdbcTemplate db;private final FoundationService foundation;private final DocumentService docs;
 private final TemplateCatalog templates;private final MappingSnapshotCatalog mappings;private final MvWorkspaceService workspaces;private final AutomationAudit audit;
 private final JsonMapper json=JsonMapper.builder().build();
 public PlanSourceService(JdbcTemplate db,FoundationService f,DocumentService d,TemplateCatalog t,MappingSnapshotCatalog m,MvWorkspaceService w,AutomationAudit a){this.db=db;foundation=f;docs=d;templates=t;mappings=m;workspaces=w;audit=a;}
 private Map<String,Object> document(String actor,String id){var d=docs.document(actor,id);workspaces.mv(actor,d.get("study_id").toString());if(!"METHOD_VALIDATION_PROTOCOL".equals(d.get("document_type")))fail("MVP 원천만 내부 확정할 수 있습니다.");return d;}
 public boolean canConfirm(String actor){foundation.require(actor,"studies","VIEW");return foundation.roles(actor).contains("SYSTEM_ADMIN");}
 private void requireConfirmer(String actor){foundation.require(actor,"studies","WRITE");if(!canConfirm(actor))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"시험용 내부 확정·무효화는 시스템 관리자만 수행할 수 있습니다. 정식 승인 권한과는 별개입니다.");}
 public Map<String,Object> model(String actor,String id,String snapshot){var d=document(actor,id);var snapshots=PlanEvidenceTime.rows(db,"SELECT snapshot_id,draft_revision,created_by,created_at FROM bda_document_snapshot WHERE document_id=? ORDER BY draft_revision DESC",id);if(snapshot.isBlank()&&!snapshots.isEmpty())snapshot=snapshots.get(0).get("snapshot_id").toString();return Map.of("document",d,"snapshots",snapshots,"snapshot",snapshot,"fields",snapshot.isBlank()?List.of():candidates(actor,id,snapshot),"sources",list(actor,d.get("study_id").toString()).stream().filter(s->id.equals(s.get("document_id"))).toList(),"canConfirm",canConfirm(actor));}
 private Map<String,Object> input(String actor,String document,String snapshot){return parse(docs.snapshotJson(actor,document,snapshot));}
 public List<Map<String,Object>> candidates(String actor,String id,String snapshot){
  var d=document(actor,id);var in=input(actor,id,snapshot);var frozenDoc=map(in.get("document"));var study=map(in.get("study"));
  if(!Boolean.TRUE.equals(db.queryForObject("SELECT inspection_status='CLEARED' FROM bda_document_template WHERE template_id=?",Boolean.class,d.get("template_id"))))fail("원본 검사를 통과한 계획서만 내부 확정할 수 있습니다.");
  if(!id.equals(frozenDoc.get("document_id"))||!d.get("study_id").equals(study.get("study_id"))||!"METHOD_VALIDATION".equals(study.get("analysis_kind"))||!in.containsKey("workspace"))fail("MV에 연결한 이후 생성한 입력 기준 기록을 선택하세요.");
  var mappingRef=map(in.get("mappingModel"));var model=parse(mappings.content(str(mappingRef.get("mappingSnapshotId"))));
  byte[] original=templates.original(str(d.get("template_id")));String hash=DocxInspector.hash(original);
  if(!hash.equals(frozenDoc.get("template_sha256"))||!hash.equals(map(model.get("template")).get("sha256")))throw new IllegalStateException("계획서 원본·입력 기준·매핑 해시 불일치");
  var allowed=MvpP1Scope.frozenAllowed(model,original);var confirmed=new HashSet<String>();
  for(var s:rows(in,"sectionStates"))if("CONFIRMED".equals(s.get("state")))confirmed.add(str(s.get("section_id")));
  var values=new FrozenWordValues(in,model);var result=new ArrayList<Map<String,Object>>();
  for(var f:rows(model,"fields")){
   String key=str(f.get("field_key")),type=str(f.get("value_type"));if(!Set.of("TEXT","DATE").contains(type))continue;
   var links=rows(model,"links").stream().filter(l->key.equals(l.get("field_key"))&&allowed.contains(str(l.get("section_id")))).toList();if(links.isEmpty())continue;
   var row=new LinkedHashMap<String,Object>();row.put("key",key);row.put("label",f.get("label"));row.put("type",type);row.put("authority",f.get("authority_type"));
   row.put("sections",links.stream().map(l->str(l.get("section_id"))).distinct().sorted().toList());
   boolean checked=links.stream().allMatch(l->confirmed.contains(str(l.get("section_id"))));String message=checked?"":"연결된 P1 목차의 입력 확인이 필요합니다.";
   String state="UNSET",value="",source="";
   try{var v=values.resolve(key);state=v.state();value=v.text();source=v.source();if(state.equals("UNSET"))message="입력된 값이 없습니다.";else if(type.equals("DATE")&&state.equals("VALUE"))LocalDate.parse(value);}
   catch(IllegalArgumentException|DateTimeException e){checked=false;message="원천 값의 형식·정책을 확인하세요.";}
   row.put("state",state);row.put("value",value);row.put("source",source);row.put("ready",checked&&!state.equals("UNSET"));row.put("message",message);
   Object valueRevision=Set.of("STUDY","CLINICAL").contains(str(f.get("authority_type")))?study.get("row_revision"):frozenDoc.get("draft_revision");
   if(ProjectRegistry.resolve(map(in.get("project")),key)!=null){valueRevision=map(in.get("project")).get("row_revision");row.put("projectId",map(in.get("project")).get("projectId"));}
   for(var field:rows(in,"structuredFields"))if(key.equals(field.get("field_key")))valueRevision=field.get("row_revision");
   String authority=str(f.get("authority_type"));if(Set.of("ORGANIZATION_SNAPSHOT","PERSON_SNAPSHOT").contains(authority)){
    String role=str(f.get("authority_path")).split("\\.",2)[0];for(var selection:rows(in,authority.equals("ORGANIZATION_SNAPSHOT")?"organizations":"people"))if(role.equals(selection.get("role_code"))){String stored=str(selection.get("snapshot_json"));var master=parse(stored);valueRevision=master.getOrDefault("row_revision",valueRevision);row.put("masterReference",str(selection.get(authority.equals("ORGANIZATION_SNAPSHOT")?"organization_id":"user_id")));row.put("masterSnapshotHash",hash(stored));}
   }
   if(source.equals("ANALYSIS_CODE")){var codeRef=map(in.get("analysisCodes"));row.put("codeSnapshotHash",str(codeRef.get("sha256")));}
   row.put("sourceValueRevision",Objects.toString(valueRevision,"0"));result.add(row);
  }
  result.sort(Comparator.comparing(r->str(r.get("label"))));return result;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public String confirm(String actor,String document,String snapshot,List<String> selected,String reason,boolean acknowledged){
  requireConfirmer(actor);var d=document(actor,document);lockStudy(str(d.get("study_id")));d=document(actor,document);
  if(!"DRAFT".equals(d.get("status"))||!"DRAFT".equals(docs.study(actor,str(d.get("study_id"))).get("status")))fail("진행 중인 MV의 초안만 시험용 내부 확정할 수 있습니다.");
  if(!acknowledged)fail("시험용 부분 내부 확정과 발행 금지를 확인하세요.");reason=FoundationService.text(reason,300,"내부 확정 사유");
  if(selected.isEmpty()||selected.size()>80||new HashSet<>(selected).size()!=selected.size())fail("확정할 항목을 1~80개 선택하세요.");
  var options=candidates(actor,document,snapshot);var frozen=input(actor,document,snapshot);var values=new TreeMap<String,Object>();
  for(String key:selected){var row=options.stream().filter(o->key.equals(o.get("key"))).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"P1 범위에 없는 원천 항목입니다."));if(!Boolean.TRUE.equals(row.get("ready")))fail("목차 입력 확인·값 검증을 완료한 항목만 확정할 수 있습니다.");values.put(key,row);}
  var ref=map(frozen.get("mappingModel"));var content=new TreeMap<String,Object>();content.put("policyRevision",POLICY);content.put("purpose","TEST_ONLY");content.put("scope","P1_SELECTED_FIELDS");content.put("document",map(frozen.get("document")));content.put("study",map(frozen.get("study")));content.put("mappingModel",ref);content.put("fields",values);
  String body=encode(content),hash=hash(body);var old=db.queryForList("SELECT source_id FROM bda_plan_source WHERE snapshot_id=? AND sha256=?",snapshot,hash);
  if(!old.isEmpty()){String id=str(old.get(0).get("source_id"));if(invalidated(id))fail("무효화된 내부 확정 기록은 다시 사용할 수 없습니다. 새 입력 기준 기록을 생성하세요.");return id;}
  String id=FoundationService.id();String change=audit.record(actor,"P1_DATA_CONFIRM",str(d.get("template_id")),document,str(d.get("study_id")),null,null,null,Map.of(),Map.of("sourceId",id,"snapshotId",snapshot,"valueHash",hash,"fieldKeys",selected,"purpose","TEST_ONLY","policyRevision",POLICY),reason,List.of());
  String snapshotHash=db.queryForObject("SELECT sha256 FROM bda_document_snapshot WHERE snapshot_id=?",String.class,snapshot);
  // MariaDB TIMESTAMP columns have second precision; use the same UTC precision in H2 and the eligibility clock.
  var confirmed=PlanEvidenceTime.stamp(Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
  db.update("INSERT INTO bda_plan_source(source_id,study_id,document_id,snapshot_id,policy_revision,snapshot_sha256,mapping_sha256,content_json,sha256,confirmed_by,confirmed_at,change_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",id,d.get("study_id"),document,snapshot,POLICY,snapshotHash,ref.get("sha256"),body,hash,actor,confirmed,change);return id;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void invalidate(String actor,String source,String reason){requireConfirmer(actor);var row=source(actor,source);lockStudy(str(row.get("study_id")));if(invalidated(source))return;reason=FoundationService.text(reason,300,"무효화 사유");String change=audit.record(actor,"P1_SOURCE_INVALIDATE",null,str(row.get("document_id")),str(row.get("study_id")),null,null,null,Map.of("sourceId",source,"sha256",row.get("sha256")),Map.of("invalidated",true),reason,List.of());db.update("INSERT INTO bda_plan_source_event(event_id,source_id,change_id,created_by) VALUES(?,?,?,?)",FoundationService.id(),source,change,actor);}
 public List<Map<String,Object>> list(String actor,String study){workspaces.mv(actor,study);return PlanEvidenceTime.rows(db,"SELECT s.source_id,s.document_id,s.snapshot_id,s.source_kind,s.purpose,s.confirmed_by,s.confirmed_at,s.sha256,d.protocol_no,d.version_no,CASE WHEN e.event_id IS NULL THEN FALSE ELSE TRUE END invalidated FROM bda_plan_source s JOIN bda_study_document d ON d.document_id=s.document_id LEFT JOIN bda_plan_source_event e ON e.source_id=s.source_id WHERE s.study_id=? ORDER BY s.confirmed_at DESC,s.source_id",study);}
 public Map<String,Object> source(String actor,String id){var row=PlanEvidenceTime.rows(db,"SELECT * FROM bda_plan_source WHERE source_id=?",id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"계획서 원천을 찾을 수 없습니다."));workspaces.mv(actor,str(row.get("study_id")));verify(row);return row;}
 private void verify(Map<String,Object> row){
  String body=str(row.get("content_json"));if(!hash(body).equals(row.get("sha256")))throw new IllegalStateException("내부 확정 값 해시 불일치");
  var content=parse(body);var snapshot=db.queryForMap("SELECT content_json,sha256,document_id FROM bda_document_snapshot WHERE snapshot_id=?",row.get("snapshot_id"));String raw=str(snapshot.get("content_json"));
  if(!hash(raw).equals(snapshot.get("sha256"))||!snapshot.get("sha256").equals(row.get("snapshot_sha256"))||!snapshot.get("document_id").equals(row.get("document_id")))throw new IllegalStateException("내부 확정 스냅샷 무결성 오류");
  var in=parse(raw);var doc=map(in.get("document"));var study=map(in.get("study"));
  if(!Objects.equals(row.get("study_id"),study.get("study_id"))||!Objects.equals(doc.get("study_id"),study.get("study_id"))||!Objects.equals(doc.get("document_id"),row.get("document_id"))||!"METHOD_VALIDATION_PROTOCOL".equals(doc.get("document_type"))||!"METHOD_VALIDATION".equals(study.get("analysis_kind"))||!Objects.equals(content.get("document"),doc)||!Objects.equals(content.get("study"),study))throw new IllegalStateException("내부 확정 과제·문서 범위 불일치");
  var ref=map(in.get("mappingModel"));String model=mappings.content(str(ref.get("mappingSnapshotId")));if(!hash(model).equals(row.get("mapping_sha256")))throw new IllegalStateException("내부 확정 매핑 해시 불일치");
  byte[] original=templates.original(str(doc.get("template_id")));if(!DocxInspector.hash(original).equals(doc.get("template_sha256")))throw new IllegalStateException("내부 확정 원본 해시 불일치");
  var event=db.queryForMap("SELECT c.after_json,c.after_hash,c.actor_roles,e.action,e.actor_id FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.change_id=?",row.get("change_id"));var after=parse(str(event.get("after_json")));
  if(!"P1_DATA_CONFIRM".equals(event.get("action"))||!Objects.equals(event.get("actor_id"),row.get("confirmed_by"))||!Arrays.asList(str(event.get("actor_roles")).split(",")).contains("SYSTEM_ADMIN")||!hash(str(event.get("after_json"))).equals(event.get("after_hash"))||!Objects.equals(after.get("sourceId"),row.get("source_id"))||!Objects.equals(after.get("snapshotId"),row.get("snapshot_id"))||!Objects.equals(after.get("valueHash"),row.get("sha256")))throw new IllegalStateException("내부 확정 감사 증적 불일치");
 }
 public boolean invalidated(String source){return db.queryForObject("SELECT COUNT(*) FROM bda_plan_source_event WHERE source_id=?",Integer.class,source)>0;}
 public boolean inspected(Map<String,Object> source){return Boolean.TRUE.equals(db.queryForObject("SELECT t.inspection_status='CLEARED' FROM bda_study_document d JOIN bda_document_template t ON t.template_id=d.template_id WHERE d.document_id=?",Boolean.class,source.get("document_id")));}
 public void lockStudy(String study){db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);}
 static void fail(String message){throw new ResponseStatusException(HttpStatus.CONFLICT,message);}
 static String str(Object o){return Objects.toString(o,"");}
 static Map<String,Object> map(Object o){return FrozenWordValues.map(o);}
 static List<Map<String,Object>> rows(Map<String,Object> o,String key){return FrozenWordValues.rows(o,key);}
 Map<String,Object> parse(String body){return json.readValue(body,new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});}
 String encode(Object o){String body=json.writeValueAsString(o);if(body.getBytes(StandardCharsets.UTF_8).length>60000)fail("기록은 UTF-8 60,000바이트 이하로 저장하세요.");return body;}
 static String hash(String body){return DocxInspector.hash(body.getBytes(StandardCharsets.UTF_8));}
}

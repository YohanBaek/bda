package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.ibc.bda.foundation.FoundationService;
import static com.ibc.bda.document.FrozenWordValues.*;

/** One MV Study use list, shared by its drafts; frozen document inputs never follow edits. */
@Service
public class StudyCollections {
 private final JdbcTemplate db;private final FoundationService f;private final DocumentService docs;private final ResourceCatalog catalog;private final AutomationAudit audit;
 public StudyCollections(JdbcTemplate db,FoundationService f,DocumentService docs,ResourceCatalog catalog,AutomationAudit audit){this.db=db;this.f=f;this.docs=docs;this.catalog=catalog;this.audit=audit;}
 private Map<String,Object> context(String actor,String document,String role,boolean write){
  CollectionTableSpec.keys(role);if(write)f.require(actor,"studies","WRITE");var d=docs.document(actor,document);
  var study=db.queryForMap("SELECT s.study_id,s.project_id,p.project_type FROM bda_study s JOIN bda_project p ON p.project_id=s.project_id WHERE s.study_id=?",d.get("study_id"));
  if(!"MV".equals(study.get("project_type"))||!"METHOD_VALIDATION_PROTOCOL".equals(d.get("document_type")))throw error("COLLECTION_BINDING_UNSUPPORTED","MV 과제의 분석법밸리데이션 계획서에서 사용합니다.");
  if(write){db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",d.get("study_id"));d=docs.document(actor,document);if(!DocumentApprovalPolicy.editableDraft(d))throw error("COLLECTION_BINDING_UNSUPPORTED","편집 가능한 작업본에서 과제 사용 목록을 변경하세요.");}
  d.put("project_id",study.get("project_id"));return d;
 }
 private static CollectionTableSpec.CollectionError error(String code,String text){return CollectionTableSpec.error(code,text);}
 private long revision(String study,String role){return db.queryForList("SELECT row_revision FROM bda_study_resource_set WHERE study_id=? AND role_code=?",study,role).stream().mapToLong(r->((Number)r.get("row_revision")).longValue()).findFirst().orElse(0);}
 private Map<String,Object> locked(String actor,String document,String role,Map<String,String> form){
  var d=context(actor,document,role,true);if(((Number)d.get("draft_revision")).longValue()!=DocumentService.revision(form))conflict();String study=str(d.get("study_id"));
  if(revision(study,role)!=number(form,"setRevision"))conflict();if(db.queryForObject("SELECT COUNT(*) FROM bda_study_resource_set WHERE study_id=? AND role_code=?",Integer.class,study,role)==0)db.update("INSERT INTO bda_study_resource_set(study_id,role_code) VALUES(?,?)",study,role);return d;
 }
 private static long number(Map<String,String> form,String key){try{return Long.parseLong(form.getOrDefault(key,"-1"));}catch(NumberFormatException e){throw error("COLLECTION_ROW_CONFLICT","최신 목록 개정을 확인하세요.");}}
 private static void conflict(){throw new ResponseStatusException(HttpStatus.CONFLICT,"COLLECTION_ROW_CONFLICT: 사용 목록이 변경되었습니다. 입력을 유지한 채 최신 목록과 비교해 주세요.");}
 private Map<String,Object> use(String study,String role,String id){
  var matches=db.queryForList("SELECT * FROM bda_study_resource_use WHERE use_id=? AND study_id=? AND role_code=?",id,study,role);
  if(matches.isEmpty())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"COLLECTION_CROSS_PROJECT: 다른 과제의 사용 항목은 조회·변경할 수 없습니다.");var r=matches.get(0);r.put("data",ResourceData.verified(r.get("content_json"),r.get("content_hash")));return r;
 }
 public Map<String,Object> page(String actor,String document,String role,String q,String selected){
  var d=context(actor,document,role,false);String study=str(d.get("study_id"));var all=uses(db,study,role,false);var edit=selected.isBlank()?Map.<String,Object>of():use(study,role,selected);
  var columns=new ArrayList<Map<String,Object>>();for(int i=0;i<4;i++)columns.add(Map.of("key",CollectionTableSpec.keys(role).get(i),"label",CollectionTableSpec.labels(role).get(i)));
  var out=new LinkedHashMap<String,Object>();out.put("document",d);out.put("role",role);out.put("rows",all);out.put("setRevision",revision(study,role));out.put("columns",columns);out.put("options",options(role,q));out.put("query",q);out.put("selection",edit);out.put("creating",edit.isEmpty());out.put("included",all.stream().filter(StudyCollections::included).count());out.put("nextOrder",all.stream().mapToInt(r->((Number)r.get("display_order")).intValue()).max().orElse(0)+1);return out;
 }
 public List<Map<String,Object>> options(String role,String query){
  CollectionTableSpec.keys(role);String q=query.length()>150?query.substring(0,150):query,p="%"+q.replace("!","!!").replace("%","!%").replace("_","!_")+"%";var out=new ArrayList<Map<String,Object>>();
  for(var r:db.queryForList("SELECT m.resource_id,m.resource_key,r.content_json,r.content_hash,r.revision_no FROM bda_resource m JOIN bda_resource_revision r ON r.resource_revision_id=m.current_revision_id WHERE m.resource_kind=? AND m.state='ACTIVE' AND (m.resource_key LIKE ? ESCAPE '!' OR r.content_json LIKE ? ESCAPE '!') ORDER BY m.resource_key LIMIT 100",role,p,p)){
   var data=ResourceData.verified(r.get("content_json"),r.get("content_hash"));out.add(option(r,data,Map.of()));
   if(role.equals("REAGENT"))for(var l:db.queryForList("SELECT l.lot_id,l.lot_key,r.content_json,r.content_hash FROM bda_resource_lot l JOIN bda_resource_lot_revision r ON r.lot_revision_id=l.current_revision_id WHERE l.resource_id=? AND l.state='ACTIVE' ORDER BY l.lot_key LIMIT 25",r.get("resource_id")))out.add(option(r,ResourceData.project(data,ResourceData.verified(l.get("content_json"),l.get("content_hash"))),l));
  }return out;
 }
 private Map<String,Object> option(Map<String,Object> master,Map<String,Object> data,Map<String,Object> lot){return Map.of("value",master.get("resource_id")+":"+str(lot.get("lot_id")),"label",master.get("resource_key")+" · "+str(data.get("name_en"))+(lot.isEmpty()?" · 마스터 사용 (Lot 선택 없음)":" · "+lot.get("lot_key")),"data",data);}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public String save(String actor,String document,String role,Map<String,String> form){
  var d=locked(actor,document,role,form);String study=str(d.get("study_id")),id=form.getOrDefault("useId","");boolean creating=id.isBlank();var before=creating?Map.<String,Object>of():use(study,role,id);if(!creating&&((Number)before.get("row_revision")).longValue()!=number(form,"rowRevision"))conflict();
  String[] choice=DocumentService.required(form,"choice",80).split(":",-1);if(choice.length!=2)throw error("COLLECTION_FIELD_UNSET","시약 또는 기기를 선택하세요.");var master=catalog.read(choice[0],true);if(!role.equals(master.get("resource_kind")))throw error("COLLECTION_BINDING_UNSUPPORTED","목록 종류에 맞는 마스터를 선택하세요.");
  var lot=choice[1].isBlank()?Map.<String,Object>of():catalog.lot(choice[0],choice[1],true);if(role.equals("EQUIPMENT")&&!lot.isEmpty())throw error("COLLECTION_BINDING_UNSUPPORTED","기기는 Lot 없이 선택하세요.");
  boolean retain=!creating&&choice[0].equals(before.get("resource_id"))&&choice[1].equals(str(before.get("lot_id")))&&!DocumentService.checked(form,"refresh");
  if(!retain&&(!"ACTIVE".equals(master.get("state"))||!lot.isEmpty()&&!"ACTIVE".equals(lot.get("state"))))throw error("COLLECTION_FIELD_UNSET","활성 마스터와 Lot만 새로 선택할 수 있습니다.");
  String masterRevision=retain?str(before.get("resource_revision_id")):str(master.get("current_revision_id")),lotRevision=retain?str(before.get("lot_revision_id")):str(lot.get("current_revision_id"));
  var base=ResourceData.project(map(master.get("data")),map(lot.get("data")));var cells=new TreeMap<String,Object>();
  for(String key:CollectionTableSpec.keys(role)){
   String value=key.equals("name")?str(base.get(role.equals("EQUIPMENT")&&!str(base.get("equipment_type")).isBlank()?"equipment_type":"name_en")):str(base.get(key));
   var cell=retain?new TreeMap<>(map(map(map(before.get("data")).get("cells")).get(key))):new TreeMap<String,Object>(Map.of("text",value,"value_state",value.isBlank()?"UNSET":"VALUE","origin",!lot.isEmpty()&&map(lot.get("data")).containsKey(key)?"LOT_REVISION":"MASTER_REVISION","overridden",false));
   if(DocumentService.checked(form,"override_"+key)){
    value=DocumentService.optional(form,"value_"+key,500);String state=form.getOrDefault("state_"+key,value.isBlank()?"UNSET":"VALUE");if(!Set.of("VALUE","UNSET").contains(state)||state.equals("VALUE")&&value.isBlank())throw error("COLLECTION_FIELD_UNSET","값/미입력 상태를 확인하세요. 해당 없음은 승인 정책 확정 전 사용할 수 없습니다.");cell.put("text",state.equals("UNSET")?"":value);cell.put("value_state",state);cell.put("origin","STUDY_OVERRIDE");cell.put("overridden",true);
   }cells.put(key,cell);
  }
  String purpose=DocumentService.optional(form,"usageLabel",80),usageKey=choice[0]+":"+choice[1]+":"+purpose;
  if(db.queryForObject("SELECT COUNT(*) FROM bda_study_resource_use WHERE study_id=? AND role_code=? AND usage_key=? AND use_id<>?",Integer.class,study,role,usageKey,id)>0)throw new ResponseStatusException(HttpStatus.CONFLICT,"같은 마스터·Lot·용도의 사용 기록이 있습니다. 기존 행을 수정·복원하세요.");
  if(creating&&db.queryForObject("SELECT COUNT(*) FROM bda_study_resource_use WHERE study_id=? AND role_code=?",Integer.class,study,role)>=100)throw error("COLLECTION_FIELD_UNSET","과제별 사용 목록은 종류별 100건 이하입니다.");
  var content=new TreeMap<String,Object>();content.put("cells",cells);content.put("usage_label",purpose);content.put("resource_key",master.get("resource_key"));content.put("master_revision",masterRevision);content.put("lot_revision",lotRevision);String json=ResourceData.json(content),hash=AnalysisCodeIntegrity.hash(json),reason=FoundationService.registrationReason(creating,form.get("reason"));int order=DocumentService.positive(form,"displayOrder");boolean include=DocumentService.checked(form,"include");
  if(creating){id=FoundationService.id();db.update("INSERT INTO bda_study_resource_use(use_id,study_id,role_code,usage_key,resource_id,resource_revision_id,lot_id,lot_revision_id,display_order,include_in_document,content_json,content_hash,source_document_id,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",id,study,role,usageKey,choice[0],masterRevision,choice[1].isBlank()?null:choice[1],lotRevision.isBlank()?null:lotRevision,order,include,json,hash,document,actor);}
  else db.update("UPDATE bda_study_resource_use SET usage_key=?,resource_id=?,resource_revision_id=?,lot_id=?,lot_revision_id=?,display_order=?,include_in_document=?,usage_state='ACTIVE',row_revision=row_revision+1,content_json=?,content_hash=?,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP WHERE use_id=?",usageKey,choice[0],masterRevision,choice[1].isBlank()?null:choice[1],lotRevision.isBlank()?null:lotRevision,order,include,json,hash,actor,id);
  position(study,role,id,order);var after=use(study,role,id);history(actor,document,after,creating?"ADD":"UPDATE");touch(actor,d,role,id,before,after,reason);return id;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void exclude(String actor,String document,String role,String id,Map<String,String> form){var d=locked(actor,document,role,form);String study=str(d.get("study_id"));var before=use(study,role,id);if(((Number)before.get("row_revision")).longValue()!=number(form,"rowRevision"))conflict();String reason=DocumentService.required(form,"reason",300);db.update("UPDATE bda_study_resource_use SET usage_state='INACTIVE',include_in_document=FALSE,row_revision=row_revision+1,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP WHERE use_id=?",actor,id);normalize(study,role);var after=use(study,role,id);history(actor,document,after,"REMOVE");touch(actor,d,role,id,before,after,reason);}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void reorder(String actor,String document,String role,List<String> ids,Map<String,String> form){var d=locked(actor,document,role,form);String study=str(d.get("study_id"));var current=uses(db,study,role,true);var old=current.stream().map(r->str(r.get("use_id"))).toList();if(ids.size()!=new HashSet<>(ids).size()||!new HashSet<>(old).equals(new HashSet<>(ids)))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"COLLECTION_CROSS_PROJECT: 이 과제의 포함된 행 전체를 순서대로 지정하세요.");int n=1;for(String id:ids)db.update("UPDATE bda_study_resource_use SET display_order=?,row_revision=row_revision+1,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP WHERE use_id=?",n++,actor,id);touch(actor,d,role,"ORDER",Map.of("order",old),Map.of("order",ids),DocumentService.required(form,"reason",300));}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void move(String actor,String document,String role,String id,Map<String,String> form){var d=locked(actor,document,role,form);var row=use(str(d.get("study_id")),role,id);if(((Number)row.get("row_revision")).longValue()!=number(form,"rowRevision"))conflict();var ids=new ArrayList<>(uses(db,str(d.get("study_id")),role,true).stream().map(r->str(r.get("use_id"))).toList());int index=ids.indexOf(id);String direction=form.getOrDefault("direction","");if(index<0||!Set.of("UP","DOWN").contains(direction))throw error("COLLECTION_ROW_CONFLICT","포함된 행과 이동 방향을 확인하세요.");int next=Math.max(0,Math.min(ids.size()-1,index+(direction.equals("UP")?-1:1)));Collections.swap(ids,index,next);reorder(actor,document,role,ids,form);}
 private void position(String study,String role,String id,int order){var rows=uses(db,study,role,true);var ids=new ArrayList<>(rows.stream().map(r->str(r.get("use_id"))).filter(value->!value.equals(id)).toList());if(rows.stream().anyMatch(r->id.equals(r.get("use_id"))))ids.add(Math.min(order-1,ids.size()),id);int n=1;for(String use:ids)db.update("UPDATE bda_study_resource_use SET display_order=?,row_revision=row_revision+1 WHERE use_id=? AND display_order<>?",n,use,n++);}
 private void normalize(String study,String role){int n=1;for(var row:uses(db,study,role,true)){int order=n++;db.update("UPDATE bda_study_resource_use SET display_order=?,row_revision=row_revision+1 WHERE use_id=? AND display_order<>?",order,row.get("use_id"),order);}}
 private void history(String actor,String document,Map<String,Object> row,String action){db.update("INSERT INTO bda_document_resource_history(history_id,document_id,selection_id,action,resource_id,resource_revision_id,lot_id,lot_revision_id,content_json,content_hash,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?)",FoundationService.id(),document,row.get("use_id"),action,row.get("resource_id"),row.get("resource_revision_id"),row.get("lot_id"),row.get("lot_revision_id"),row.get("content_json"),row.get("content_hash"),actor);}
 private void touch(String actor,Map<String,Object> d,String role,String id,Object before,Object after,String reason){
  String study=str(d.get("study_id"));
  db.update("UPDATE bda_study_resource_set SET row_revision=row_revision+1 WHERE study_id=? AND role_code=?",study,role);
  db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE study_id=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT,study);
  db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1 WHERE document_id IN(SELECT document_id FROM bda_study_document WHERE study_id=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT+")",study);
  var changes=new ArrayList<AutomationAudit.FieldChange>();var old=map(before);var now=map(after);for(String key:CollectionTableSpec.keys(role)){var a=map(map(old.get("data")).get("cells")).getOrDefault(key,Map.of());var b=map(map(now.get("data")).get("cells")).getOrDefault(key,Map.of());if(!Objects.equals(a,b)){String field=CollectionTableSpec.field(role,key);changes.add(new AutomationAudit.FieldChange(field,StableFieldIdentity.id(field),CollectionTableSpec.section(role),CollectionTableSpec.block(role),Map.of("use_id",id,"cell",a),Map.of("use_id",id,"cell",b),List.of()));}}
  String field=role.equals("REAGENT")?"phase1.reagents":"phase1.equipment";changes.add(new AutomationAudit.FieldChange(field,db.queryForObject("SELECT field_definition_id FROM bda_field_definition WHERE field_key=?",String.class,field),CollectionTableSpec.section(role),CollectionTableSpec.block(role),before,after,List.of()));audit.recordFields("STUDY_COLLECTION_SAVE","과제 시약·기기 사용 목록 변경",actor,str(d.get("template_id")),str(d.get("document_id")),study,reason,changes);}
 static boolean included(Map<String,Object> row){return "ACTIVE".equals(row.get("usage_state"))&&Boolean.TRUE.equals(row.get("include_in_document"));}
 static List<Map<String,Object>> uses(JdbcTemplate db,String study,String role,boolean included){var rows=db.queryForList("SELECT * FROM bda_study_resource_use WHERE study_id=? AND role_code=?"+(included?" AND usage_state='ACTIVE' AND include_in_document=TRUE":"")+" ORDER BY display_order,use_id",study,role);for(var r:rows)r.put("data",ResourceData.verified(r.get("content_json"),r.get("content_hash")));return rows;}
 public static Map<String,Object> freeze(JdbcTemplate db,String document){
  var scope=db.queryForMap("SELECT d.study_id,s.project_id FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id WHERE d.document_id=?",document);var roles=new TreeMap<String,Object>();
  for(String role:CollectionTableSpec.ROLES){var list=uses(db,str(scope.get("study_id")),role,true);var rows=new ArrayList<Map<String,Object>>();int order=1;for(var row:list){var x=new TreeMap<>(row);x.remove("content_json");x.remove("source_document_id");x.put("display_order",order++);rows.add(x);}long rev=db.queryForList("SELECT row_revision FROM bda_study_resource_set WHERE study_id=? AND role_code=?",scope.get("study_id"),role).stream().mapToLong(r->((Number)r.get("row_revision")).longValue()).findFirst().orElse(0);roles.put(role,Map.of("revision",rev,"rows",rows));}
  var out=new TreeMap<String,Object>();out.put("schemaVersion",1);out.put("studyId",scope.get("study_id"));out.put("projectId",scope.get("project_id"));out.put("documentId",document);out.put("roles",roles);return out;
 }
}

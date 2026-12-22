package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class DocumentAutomationService {
    private final MvpP1Scope p1;private final JdbcTemplate db;private final FoundationService foundation;private final DocumentService documents;
    private final OutlineCatalog outlines;private final FieldImpactService impact;private final AutomationAudit audit;private final MappingPositionPreview positions;
    private final DocumentUi ui=new DocumentUi();
    private final AnalysisCodeReadModel analysisCodes;
    private final boolean enabled;
    private final JsonMapper json=JsonMapper.builder().build();
    public DocumentAutomationService(JdbcTemplate db,FoundationService foundation,DocumentService documents,OutlineCatalog outlines,FieldImpactService impact,AutomationAudit audit,MappingPositionPreview positions,@org.springframework.beans.factory.annotation.Value("${bda.document-automation.enabled:true}") boolean enabled){this.db=db;this.p1=new MvpP1Scope(db);this.foundation=foundation;this.documents=documents;this.outlines=outlines;this.impact=impact;this.audit=audit;this.positions=positions;this.enabled=enabled;this.analysisCodes=new AnalysisCodeReadModel(db);}
    public List<Map<String,Object>> templates(String actor){active();foundation.require(actor,"document-mappings","VIEW");return db.queryForList("SELECT t.*,d.display_name_ko,d.legacy_code FROM bda_document_template t JOIN bda_document_type d ON d.code=t.document_type ORDER BY d.legacy_code,t.template_revision DESC");}
    public Map<String,Object> template(String actor,String id){active();foundation.require(actor,"document-mappings","VIEW");return templateRow(id);}
    public Map<String,Object> documentTemplate(String actor,String document){active();return templateRow((String)documents.document(actor,document).get("template_id"));}
    public int extract(String actor,String template,String reason){active();foundation.require(actor,"document-mappings","WRITE");TemplateV071Service.requireLegacyWrite(templateRow(template));try{return outlines.importCandidates(actor,template,reason);}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,e.getMessage());}}
    public List<Map<String,Object>> definitions(){var fields=db.queryForList("SELECT * FROM bda_field_definition ORDER BY label,field_key");var counts=new HashMap<String,Integer>();for(var f:fields){f.put("source_group",ui.fieldGroup(f));f.put("display_path",ui.fieldPath(f));f.put("source_help",ui.fieldHelp(f));counts.merge(f.get("display_path").toString(),1,Integer::sum);}for(var f:fields)if(counts.get(f.get("display_path"))>1)f.put("display_path",f.get("display_path")+" · 항목 코드 "+f.get("field_key"));return fields;}
    public List<Map<String,Object>> sections(String actor,String template,String document){
        if(document.isBlank())template(actor,template);else {var d=documents.document(actor,document);if(!template.equals(d.get("template_id")))bad("문서와 템플릿 버전이 일치하지 않습니다.");}
        var rows=db.queryForList("SELECT * FROM bda_template_section WHERE template_id=? ORDER BY sort_order,section_id",template);
        var savedSections=new HashSet<>(db.queryForList("SELECT DISTINCT c.section_key FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.template_id=? AND c.document_id IS NULL AND c.study_id IS NULL AND e.action IN ('SECTION_METADATA_CHANGE','SHARED_FIELD_LINK','BINDING_CANDIDATE_ADD','BLOCK_CONTENT_POLICY')",String.class,template));
        for(var row:rows){String id=(String)row.get("section_id");row.put("has_children",rows.stream().anyMatch(r->id.equals(r.get("parent_id"))));String state=(String)row.get("review_state");String structural=numberIssue(rows,row);row.put("structure_issue",structural);int errors=structural.isBlank()?0:1;
            if(!document.isBlank()){var states=db.queryForList("SELECT state FROM bda_section_data_state WHERE document_id=? AND section_id=?",document,id);state=states.isEmpty()?"IN_PROGRESS":(String)states.get(0).get("state");errors=sectionErrors(actor,document,id).size();}
            row.put("data_state",state);row.put("error_count",errors);row.put("first_mapping_save",!savedSections.contains(row.get("section_key")));
        }if(!document.isBlank()){var policy=p1;if(policy.active(document)){var allowed=policy.allowed(document);for(var r:rows){boolean editable=allowed.contains(r.get("section_id"));r.put("p1_editable",editable);if(!editable)r.put("data_state","TOC_ONLY");}}}coverage(template,rows);return rows;
    }
    public Map<String,Object> overview(String actor,String template,String document){authorize(actor,template,document);return coverage(template,db.queryForList("SELECT * FROM bda_template_section WHERE template_id=? ORDER BY sort_order,section_id",template));}
    private Map<String,Object> coverage(String template,List<Map<String,Object>> sections){return MappingCoverage.summarize(sections,
        db.queryForList("SELECT b.*,s.display_number,s.title,s.scope FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? ORDER BY s.sort_order,b.sort_order,b.block_id",template),
        db.queryForList("SELECT f.*,l.block_id FROM bda_template_section_field l JOIN bda_template_section s ON s.section_id=l.section_id JOIN bda_field_definition f ON f.field_key=l.field_key WHERE s.template_id=? ORDER BY f.label,f.field_key",template),
        db.queryForList("SELECT block_id,field_key FROM bda_template_binding WHERE template_id=?",template));}
    public List<Map<String,Object>> blocks(String actor,String template,String section,String document){authorize(actor,template,document);section(template,section);var rows=db.queryForList("SELECT b.*,(SELECT COUNT(*) FROM bda_template_section_field f WHERE f.block_id=b.block_id) linked_count FROM bda_template_block b WHERE b.section_id=? ORDER BY b.sort_order,b.block_id",section);var saved=new HashSet<>(db.queryForList("SELECT DISTINCT block_key FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.template_id=? AND c.document_id IS NULL AND e.action='BLOCK_CONTENT_POLICY'",String.class,template));for(var b:rows){b.put("preview",json.readValue((String)b.get("preview_json"),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){}));b.put("physical",MappingCoverage.physical(b));b.put("first_content_save",!saved.contains(b.get("block_key")));}return rows;}
    public List<Map<String,Object>> fields(String actor,String template,String block,String document){
        authorize(actor,template,document);block(template,block);
        var fields=db.queryForList("SELECT d.*,f.link_id,f.section_id,f.block_id FROM bda_template_section_field f JOIN bda_field_definition d ON d.field_key=f.field_key WHERE f.block_id=? ORDER BY f.sort_order,d.field_key",block);
        for(var field:fields){String key=(String)field.get("field_key");field.put("display_path",ui.fieldPath(field));field.put("source_help",ui.fieldHelp(field));field.put("locations",impact.locations(template,Set.of(key)));field.put("affected_locations",impact.locations(template,impact.reachable(template,key)));
            if(!document.isBlank()){analysisCodes.field(document,key).ifPresent(s->{field.put("authority_type","ANALYSIS_CODE");field.put("editable",false);field.put("na_allowed",s.get("allowNa"));field.put("display_path","과제·계획서 > 적용한 분석 조건 > "+s.get("groupName"));field.put("analysis_selection",s);});var value=value(actor,document,field);field.put("value",value);field.put("issues",validate(field,value));field.put("first_value_save",firstFieldSave(document,field,value));}
        }if(!document.isBlank()){var b=block(template,block);if(!p1.writable(document,b.get("section_id").toString()))for(var f:fields){f.put("editable",false);f.put("p1_toc_only",true);}}return fields;
    }
    public List<Map<String,Object>> bindings(String actor,String template,String block,String document){authorize(actor,template,document);block(template,block);return db.queryForList("SELECT b.*,f.label field_label FROM bda_template_binding b LEFT JOIN bda_field_definition f ON f.field_key=b.field_key WHERE b.template_id=? AND b.block_id=? ORDER BY b.binding_key",template,block);}
    public Map<String,Object> positionPreview(String actor,String template,String block,String document){authorize(actor,template,document);var b=block(template,block);try{return positions.preview(template,b,bindings(actor,template,block,document));}catch(IllegalArgumentException e){return Map.of("available",false,"message",e.getMessage());}}
    public List<Map<String,Object>> dependencies(String actor,String template){template(actor,template);return db.queryForList("SELECT * FROM bda_field_dependency WHERE template_id=? ORDER BY source_field_key,derived_field_key",template);}
    public List<Map<String,Object>> units(){return db.queryForList("SELECT u.*,r.label_ko code_name,TRUE code_active,i.state definition_state FROM bda_unit u JOIN bda_analysis_code_item_revision r ON r.item_revision_id=u.analysis_item_revision_id JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE g.group_key='UNIT' AND g.state='ACTIVE' AND u.is_active=TRUE AND i.state='ACTIVE' ORDER BY i.sort_order");}
    @Transactional public void saveSection(String actor,String template,String section,Map<String,String> form){
        mappingWrite(actor,template);var old=section(template,section);String number=DocumentService.optional(form,"displayNumber",40),title=DocumentService.required(form,"title",250);var save=mappingSave(template,(String)old.get("section_key"),form);
        changed(db.update("UPDATE bda_template_section SET display_number=?,title=?,review_state='PROPOSED',row_revision=row_revision+1 WHERE section_id=? AND row_revision=?",number,title,section,DocumentService.revision(form)));
        touch(template);var impacts=invalidateSection(template,section);
        audit.record(actor,"SECTION_METADATA_CHANGE",template,null,null,(String)old.get("section_key"),"",Map.of("number",old.get("display_number"),"title",old.get("title")),Map.of("number",number,"title",title,"stableKey",old.get("section_key"),"initialMappingSave",save.initial()),save.reason(),impacts);
    }
    @Transactional public void linkField(String actor,String template,String block,Map<String,String> form){
        mappingWrite(actor,template);var b=block(template,block);String field=DocumentService.required(form,"fieldKey",100);definition(field);
        if("FIXED".equals(b.get("content_policy")))bad("고정 내용으로 지정한 문단·표입니다. 내용 구분을 먼저 선택·입력 또는 혼합으로 변경하세요.");
        if(db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=? AND field_key=?",Integer.class,block,field)>0)return;
        var save=mappingSave(template,(String)b.get("section_key"),form);
        db.update("INSERT INTO bda_template_section_field(link_id,section_id,block_id,field_key) VALUES(?,?,?,?)",FoundationService.id(),b.get("section_id"),block,field);touch(template);
        var impacted=invalidateTemplates(template,impact.reachable(template,field));
        audit.record(actor,"SHARED_FIELD_LINK",template,null,field,(String)b.get("section_key"),(String)b.get("block_key"),Map.of("linked",false),Map.of("linked",true,"authority","bda_field_definition","initialMappingSave",save.initial()),save.reason(),impacted);
    }
    @Transactional public void saveBinding(String actor,String template,String block,Map<String,String> form){
        mappingWrite(actor,template);if(db.queryForObject("SELECT COUNT(*) FROM bda_word_program_config WHERE template_id=?",Integer.class,template)>0)bad("이 양식은 표식 연결·조건 설정에서 출력 위치를 관리합니다. 기존 방식은 별도 양식 버전에서 사용하세요.");var b=block(template,block);String field=DocumentService.required(form,"fieldKey",100);definition(field);
        if(db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=? AND field_key=?",Integer.class,block,field)!=1)bad("블록에 연결된 공통 필드를 선택하세요.");
        if("FIXED".equals(b.get("content_policy")))bad("고정 내용에는 출력 위치를 추가할 수 없습니다.");
        String kind=form.getOrDefault("locatorType","ORIGINAL_POSITION"),locator;
        if(kind.equals("ORIGINAL_POSITION")){try{locator=positions.position(template,b,form);}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,e.getMessage());}kind=locator.contains("\"row\"")?"TABLE_ANCHOR":"TEXT_ANCHOR";}
        else{locator=DocumentService.required(form,"locator",150);if(!Set.of("SDT_TAG","BOOKMARK").contains(kind)||!locator.matches(kind.equals("BOOKMARK")?"[A-Za-z][A-Za-z0-9_]{2,39}":"[A-Za-z][A-Za-z0-9_.-]{2,149}")||locator.startsWith("_Toc"))bad("Word 입력 영역 태그는 영문으로 시작하는 3~150자, 책갈피는 영문·숫자·밑줄 3~40자입니다. _Toc 자동 책갈피는 사용할 수 없습니다.");}
        if(db.queryForObject("SELECT COUNT(*) FROM bda_template_binding WHERE template_id=? AND target_locator_type=? AND target_locator=?",Integer.class,template,kind,locator)>0)bad("앵커가 중복되었습니다. 출력 위치마다 고유 앵커를 사용하세요.");
        var save=mappingSave(template,(String)b.get("section_key"),form);
        String bindingId=FoundationService.id();db.update("INSERT INTO bda_template_binding(binding_id,template_id,binding_key,target_scope,target_locator_type,target_locator,entity_path,binding_type,section_id,block_id,field_key) VALUES(?,?,?,?,?,?,?,'SCALAR',?,?,?)",bindingId,template,"MAP_"+bindingId,b.get("scope"),kind,locator,field,b.get("section_id"),block,field);
        touch(template);var impacted=invalidateTemplates(template,impact.reachable(template,field));
        audit.record(actor,"BINDING_CANDIDATE_ADD",template,null,field,(String)b.get("section_key"),(String)b.get("block_key"),Map.of(),Map.of("anchor",locator,"kind",kind,"status","PROPOSED","initialMappingSave",save.initial()),save.reason(),impacted);
    }
    @Transactional public void saveContentPolicy(String actor,String template,String block,Map<String,String> form){
        mappingWrite(actor,template);var b=block(template,block);if(!MappingCoverage.physical(b))bad("원문 문단·표를 선택하세요.");String policy=DocumentService.required(form,"contentPolicy",20);
        if(!Set.of("UNCLASSIFIED","FIXED","INPUT","SELECT","MIXED").contains(policy))bad("내용 구분을 선택하세요.");
        if(policy.equals("FIXED")&&(db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=?",Integer.class,block)>0||db.queryForObject("SELECT COUNT(*) FROM bda_template_binding WHERE block_id=?",Integer.class,block)>0))bad("연결된 항목·출력 위치가 있는 문단·표는 고정 내용으로 지정할 수 없습니다. 고정 문구와 데이터가 함께 있으면 ‘혼합’을 선택하세요.");
        boolean initial=db.queryForObject("SELECT COUNT(*) FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.template_id=? AND c.block_key=? AND c.document_id IS NULL AND e.action='BLOCK_CONTENT_POLICY'",Integer.class,template,b.get("block_key"))==0;
        String reason=FoundationService.registrationReason(initial,form.get("reason"));changed(db.update("UPDATE bda_template_block SET content_policy=?,row_revision=row_revision+1 WHERE block_id=? AND row_revision=?",policy,block,DocumentService.revision(form)));
        touch(template);var impacts=invalidateSection(template,(String)b.get("section_id"));audit.record(actor,"BLOCK_CONTENT_POLICY",template,null,null,(String)b.get("section_key"),(String)b.get("block_key"),Map.of("contentPolicy",b.get("content_policy")),Map.of("contentPolicy",policy,"initialContentSave",initial),reason,impacts);
    }
    @Transactional public void dependency(String actor,String template,Map<String,String> form){
        mappingWrite(actor,template);String source=DocumentService.required(form,"source",100),target=DocumentService.required(form,"target",100);definition(source);definition(target);
        if(source.equals(target)||impact.reachable(template,target).contains(source))bad("순환하는 필드 의존관계는 등록할 수 없습니다.");
        if(db.queryForObject("SELECT COUNT(*) FROM bda_field_dependency WHERE template_id=? AND source_field_key=? AND derived_field_key=?",Integer.class,template,source,target)>0)return;
        db.update("INSERT INTO bda_field_dependency(dependency_id,template_id,source_field_key,derived_field_key) VALUES(?,?,?,?)",FoundationService.id(),template,source,target);touch(template);
        var impacted=invalidateTemplates(template,impact.reachable(template,source));audit.record(actor,"FIELD_DEPENDENCY_ADD",template,null,source,"","",Map.of(),Map.of("source",source,"target",target,"type","DISPLAY","formulaExecution",false),FoundationService.registrationReason(true,form.get("reason")),impacted);
    }
    @Transactional public void saveValue(String actor,String document,String block,Map<String,String> form){
        active();
        foundation.require(actor,"studies","WRITE");var d=documents.document(actor,document);String template=(String)d.get("template_id");
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",d.get("study_id"));db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
        d=documents.document(actor,document);if(!DocumentApprovalPolicy.editableDraft(d))bad("편집 가능한 작업본에서 입력하세요.");if(((Number)d.get("draft_revision")).longValue()!=DocumentService.revision(form))conflict();
        var b=block(template,block);p1.require(document,b.get("section_id").toString());String key=DocumentService.required(form,"fieldKey",100);var def=definition(key);
        if(db.queryForObject("SELECT COUNT(*) FROM bda_template_section_field WHERE block_id=? AND field_key=?",Integer.class,block,key)!=1)bad("선택한 블록에 연결된 필드가 아닙니다.");
        if(analysisCodes.field(document,key).isPresent())bad("이 문서는 적용한 분석 조건을 사용합니다. 과제의 분석 조건에서 선택한 후 문서에 명시적으로 적용하세요.");
        var projectOwner=documents.study(actor,d.get("study_id").toString());if(projectOwner.get("project17_id")!=null&&ProjectRegistry.resolve(ProjectRegistry.current(db,projectOwner.get("project17_id").toString()),key)!=null)bad("최초 과제 등록에서 관리하는 공통 값은 문서에서 수정할 수 없습니다.");if(!Boolean.TRUE.equals(def.get("editable")))bad("원천 화면에서 관리하는 공통 값 또는 파생 필드는 여기서 수정할 수 없습니다.");
        if("RICH_TEXT_BLOCK".equals(def.get("value_type")))bad("목적·분석방법 문안 편집에서 변수와 출력 미리보기를 확인한 후 저장하세요.");
        var before=value(actor,document,def);var after=parseValue(def,form);if(key.equals("method.validation_type")&&after.get("state").equals("VALUE")&&!Set.of("FULL","PARTIAL").contains(after.get("text")))bad("밸리데이션 구분은 전체 또는 부분으로 선택하세요.");if(before.equals(after))return;String saveReason=FoundationService.registrationReason(firstFieldSave(document,def,before),form.get("reason"));String authority=(String)def.get("authority_type");
        if(authority.equals("DOCUMENT_PAYLOAD")){
            String path=(String)def.get("authority_path");if(!Set.of("analyteDisplayName","purpose","validationScope").contains(path))bad("이 항목의 정보 출처는 여기서 수정할 수 없습니다.");
            var payload=new TreeMap<>(documents.payload(actor,document));String text=after.get("state").equals("VALUE")?(String)after.get("text"):"";
            payload.put(path,text);db.update("UPDATE bda_study_document SET payload_json=? WHERE document_id=?",json.writeValueAsString(payload),document);
        }else if(authority.equals("STUDY_FIELD")){
            int count=db.update("UPDATE bda_study_field SET value_state=?,value_text=?,value_decimal=?,value_date=?,unit_code=?,na_reason=?,entered_by=?,row_revision=row_revision+1 WHERE document_id=? AND field_key=?",after.get("state"),blankNull(after.get("text")),blankNull(after.get("decimal")),blankNull(after.get("date")),blankNull(after.get("unitCode")),after.get("naReason"),actor,document,key);
            if(count==0)db.update("INSERT INTO bda_study_field(document_id,field_key,value_state,value_text,value_decimal,value_date,unit_code,na_reason,entered_by) VALUES(?,?,?,?,?,?,?,?,?)",document,key,after.get("state"),blankNull(after.get("text")),blankNull(after.get("decimal")),blankNull(after.get("date")),blankNull(after.get("unitCode")),after.get("naReason"),actor);
        }else bad("이 필드의 원천은 별도 화면에서 관리합니다.");
        if(!before.equals(after)){
            changed(db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND draft_revision=?",document,DocumentService.revision(form)));
            var impacted=impact.invalidate(document,template,impact.reachable(template,key));audit.record(actor,"BLOCK_FIELD_CHANGE",template,document,key,(String)b.get("section_key"),(String)b.get("block_key"),before,after,saveReason,impacted);
        }
    }
    /**
     * v0.7.1 templates have no legacy blocks: the caller scopes the write by a confirmed template location.
     * Same study-field storage, revision CAS and audit as saveValue; project-owned and derived values stay read-only.
     */
    @Transactional public Map<String,Object> saveLocationValue(String actor,String document,String key,String sectionKey,Map<String,String> form){
        active();
        foundation.require(actor,"studies","WRITE");
        var d=documents.document(actor,document);
        String template=(String)d.get("template_id");
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",d.get("study_id"));
        d=documents.document(actor,document);
        if(!DocumentApprovalPolicy.editableDraft(d))bad("편집 가능한 작업본에서 입력하세요.");
        long revision=DocumentService.revision(form);
        if(((Number)d.get("draft_revision")).longValue()!=revision)conflict();
        int bound=db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND o.status='CONFIRMED' AND g.field_key=? AND g.read_adapter_id NOT IN ('ANALYSIS_CODE_OUTPUT','COLLECTION_ITEM','STUDY_FIELD_UNIT')",Integer.class,template,key);
        if(bound==0)bad("이 양식에서 직접 입력하는 위치의 항목이 아닙니다. 분석 조건 또는 물질·시약·기기 화면에서 입력하세요.");
        var def=definition(key);
        if(!"STUDY_FIELD".equals(def.get("authority_type"))||!Boolean.TRUE.equals(def.get("editable")))bad("원천 화면에서 관리하는 공통 값 또는 파생 필드는 여기서 수정할 수 없습니다.");
        if("RICH_TEXT_BLOCK".equals(def.get("value_type")))bad("목적·분석방법 문안 편집에서 변수와 출력 미리보기를 확인한 후 저장하세요.");
        if(analysisCodes.field(document,key).isPresent())bad("이 문서는 적용한 분석 조건을 사용합니다. 과제의 분석 조건에서 선택한 후 문서에 명시적으로 적용하세요.");
        var before=value(actor,document,def);
        var after=parseValue(def,form);
        if(before.equals(after))return locationResult(key,revision,false,!firstFieldSave(document,def,before),after);
        String saveReason=FoundationService.registrationReason(firstFieldSave(document,def,before),form.get("reason"));
        int count=db.update("UPDATE bda_study_field SET value_state=?,value_text=?,value_decimal=?,value_date=?,unit_code=?,na_reason=?,entered_by=?,row_revision=row_revision+1 WHERE document_id=? AND field_key=?",after.get("state"),blankNull(after.get("text")),blankNull(after.get("decimal")),blankNull(after.get("date")),blankNull(after.get("unitCode")),after.get("naReason"),actor,document,key);
        if(count==0)db.update("INSERT INTO bda_study_field(document_id,field_key,value_state,value_text,value_decimal,value_date,unit_code,na_reason,entered_by) VALUES(?,?,?,?,?,?,?,?,?)",document,key,after.get("state"),blankNull(after.get("text")),blankNull(after.get("decimal")),blankNull(after.get("date")),blankNull(after.get("unitCode")),after.get("naReason"),actor);
        changed(db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND draft_revision=?",document,revision));
        audit.record(actor,"LOCATION_FIELD_CHANGE",template,document,key,sectionKey,"",before,after,saveReason,List.of());
        return locationResult(key,revision+1,true,true,after);
    }
    private Map<String,Object> locationResult(String key,long revision,boolean saved,boolean reasonRequired,Map<String,Object> value){
        var result=new LinkedHashMap<String,Object>();result.put("saved",saved);result.put("revision",revision);result.put("fieldKey",key);result.put("reasonRequired",reasonRequired);result.put("valueState",value.get("state"));
        result.put("value",!string(value.get("decimal")).isBlank()?value.get("decimal"):!string(value.get("date")).isBlank()?value.get("date"):value.get("text"));result.put("unitCode",value.get("unitCode"));result.put("naReason",value.get("naReason"));
        String symbol=string(value.get("unitCode")).isBlank()?"":units().stream().filter(u->u.get("unit_code").equals(value.get("unitCode"))).map(u->string(u.get("symbol"))).findFirst().orElse("");result.put("unitSymbol",symbol);return result;
    }
    @Transactional public void confirmSection(String actor,String document,String section,Map<String,String> form){
        active();
        foundation.require(actor,"studies","WRITE");var d=documents.document(actor,document);String template=(String)d.get("template_id");
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",d.get("study_id"));db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);d=documents.document(actor,document);
        if(!DocumentApprovalPolicy.editableDraft(d)||((Number)d.get("draft_revision")).longValue()!=DocumentService.revision(form))conflict();var s=section(template,section);p1.require(document,section);
        var errors=sectionErrors(actor,document,section);if(!errors.isEmpty())bad("입력 검증을 먼저 해결하세요: "+errors.get(0));
        var states=db.queryForList("SELECT * FROM bda_section_data_state WHERE document_id=? AND section_id=?",document,section);Object old=states.isEmpty()?Map.of("state","IN_PROGRESS"):Map.of("state",states.get(0).get("state"));
        if(states.isEmpty())db.update("INSERT INTO bda_section_data_state(document_id,section_id,state,confirmed_by,confirmed_at) VALUES(?,?,'CONFIRMED',?,CURRENT_TIMESTAMP)",document,section,actor);
        else db.update("UPDATE bda_section_data_state SET state='CONFIRMED',confirmed_by=?,confirmed_at=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE document_id=? AND section_id=?",actor,document,section);
        db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=?",document);
        audit.record(actor,"SECTION_DATA_CONFIRM",template,document,null,(String)s.get("section_key"),"",old,Map.of("state","CONFIRMED","meaning","DATA_REVIEW_ONLY"),reason(form),List.of());
    }
    public List<Map<String,Object>> changes(String actor,String document){documents.document(actor,document);return db.queryForList("SELECT c.*,e.actor_id,e.reason,e.action FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.document_id=? OR EXISTS(SELECT 1 FROM bda_audit_document_impact i WHERE i.change_id=c.change_id AND i.document_id=?) ORDER BY c.occurred_at DESC,c.change_id DESC LIMIT 50",document,document);}
    private boolean firstFieldSave(String document,Map<String,Object> definition,Map<String,Object> value){
        String authority=(String)definition.get("authority_type");Object key=definition.get("field_key");
        if(authority.equals("STUDY_FIELD"))return db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE document_id=? AND field_key=?",Integer.class,document,key)==0;
        return authority.equals("DOCUMENT_PAYLOAD")&&value.get("state").equals("UNSET")&&db.queryForObject("SELECT COUNT(*) FROM bda_audit_change WHERE document_id=? AND field_key=?",Integer.class,document,key)==0;
    }
    // Called only after mappingWrite has locked the template; the client cannot select first-save policy.
    private record MappingSave(boolean initial,String reason){}
    private MappingSave mappingSave(String template,String sectionKey,Map<String,String> form){
        int count=db.queryForObject("SELECT COUNT(*) FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE c.template_id=? AND c.section_key=? AND c.document_id IS NULL AND c.study_id IS NULL AND e.action IN ('SECTION_METADATA_CHANGE','SHARED_FIELD_LINK','BINDING_CANDIDATE_ADD','BLOCK_CONTENT_POLICY')",Integer.class,template,sectionKey);
        return new MappingSave(count==0,count==0?"신규저장":reason(form));
    }
    public Map<String,Object> sectionAudit(String actor,String template,String sectionId,int requestedPage){
        template(actor,template);var s=section(template,sectionId);String key=(String)s.get("section_key");
        String from=" FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id LEFT JOIN users u ON u.user_id=e.actor_id LEFT JOIN bda_field_definition f ON f.field_key=c.field_key WHERE c.template_id=? AND c.document_id IS NULL AND c.study_id IS NULL AND (c.section_key=? OR (c.section_key='' AND e.action='OUTLINE_CANDIDATES_IMPORT'))";
        long total=db.queryForObject("SELECT COUNT(*)"+from,Long.class,template,key);int pages=(int)Math.max(1,(total+19)/20),page=Math.max(1,Math.min(requestedPage,pages));
        var rows=db.query("SELECT c.change_id,c.field_key,c.block_key,e.actor_id,u.user_name,e.action,e.reason,f.label field_label,c.occurred_at"+from+" ORDER BY c.occurred_at DESC,c.change_id DESC LIMIT ? OFFSET ?",(rs,n)->{
            var row=new org.springframework.jdbc.core.ColumnMapRowMapper().mapRow(rs,n);var time=rs.getObject("occurred_at",java.time.LocalDateTime.class);
            row.put("display_time",time.atOffset(java.time.ZoneOffset.UTC).atZoneSameInstant(java.time.ZoneId.of("Asia/Seoul")).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));return row;
        },template,key,20,(page-1)*20);
        var registration=db.query("SELECT c.occurred_at,e.actor_id,u.user_name,e.reason FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id LEFT JOIN users u ON u.user_id=e.actor_id WHERE c.template_id=? AND c.section_key=? AND c.document_id IS NULL AND c.study_id IS NULL AND e.action IN ('SECTION_METADATA_CHANGE','SHARED_FIELD_LINK','BINDING_CANDIDATE_ADD','BLOCK_CONTENT_POLICY') ORDER BY CASE WHEN (c.after_json LIKE '%\"initialMappingSave\":true%' OR c.after_json LIKE '%\"initialContentSave\":true%') THEN 0 ELSE 1 END,c.occurred_at,c.change_id LIMIT 1",(rs,n)->{
            var row=new org.springframework.jdbc.core.ColumnMapRowMapper().mapRow(rs,n);row.put("display_time",rs.getObject("occurred_at",java.time.LocalDateTime.class).atOffset(java.time.ZoneOffset.UTC).atZoneSameInstant(java.time.ZoneId.of("Asia/Seoul")).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));return row;
        },template,key);
        return Map.of("section",s,"rows",rows,"registration",registration.isEmpty()?Map.of():registration.get(0),"total",total,"page",page,"pages",pages);
    }
    private Map<String,Object> parseValue(Map<String,Object> field,Map<String,String> form){
        String state=form.getOrDefault("valueState","UNSET");if(!Set.of("UNSET","NOT_APPLICABLE","VALUE").contains(state))bad("입력 상태를 확인하세요.");var result=emptyValue();result.put("state",state);
        if(state.equals("NOT_APPLICABLE")){if(!Boolean.TRUE.equals(field.get("na_allowed")))bad("이 항목은 해당 없음으로 지정할 수 없습니다.");result.put("naReason",DocumentService.required(form,"naReason",500));}
        else if(state.equals("VALUE")){String type=(String)field.get("value_type"),text=DocumentService.required(form,"value",4000);
            if(type.equals("DECIMAL")){
                BigDecimal decimal;try{decimal=new BigDecimal(text);if(decimal.signum()<0||decimal.precision()>24||decimal.precision()-decimal.scale()>16||Math.max(decimal.scale(),0)>8)throw new NumberFormatException();}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"숫자는 0 이상이며 정수부 16자리·소수부 8자리 이내로 입력하세요.");}
                String unit=DocumentService.optional(form,"unitCode",20);if(unit.isBlank())bad("단위를 선택하세요. 목록이 비어 있으면 분석 조건 코드 관리에서 해당 차원의 단위를 등록하세요.");var units=units().stream().filter(u->unit.equals(u.get("unit_code"))&&field.get("dimension_code").equals(u.get("dimension_code"))).toList();if(units.isEmpty())bad("이 항목에 사용할 수 있는 활성 단위를 선택하세요.");
                result.put("decimal",decimal.stripTrailingZeros().toPlainString());result.put("unitCode",unit);
            }else if(type.equals("DATE")){try{result.put("date",LocalDate.parse(text).toString());}catch(Exception e){bad("날짜 형식을 확인하세요.");}}
            else {int max=field.get("field_key").equals("method.analyte_display_name")?150:4000;if(text.length()>max)bad("필드의 최대 길이를 초과했습니다.");result.put("text",text);}
        }return result;
    }
    private Map<String,Object> value(String actor,String document,Map<String,Object> definition){
        var d=documents.document(actor,document);String authority=(String)definition.get("authority_type"),path=(String)definition.get("authority_path");var value=emptyValue();Object raw=null;
        var owner=documents.study(actor,d.get("study_id").toString());if(owner.get("project17_id")!=null){var current=ProjectRegistry.current(db,owner.get("project17_id").toString());var schedule=ProjectOperations.scheduleState(current,definition.get("field_key").toString());if(!schedule.isEmpty()){definition.put("editable",false);definition.put("authority_type","PROJECT");value.put("state",schedule.get("state"));value.put("text",schedule.get("date"));value.put("naReason",schedule.get("reason"));return value;}Object resolved=ProjectRegistry.resolve(current,definition.get("field_key").toString());if(resolved!=null){definition.put("editable",false);definition.put("authority_type","PROJECT");if(!resolved.toString().isBlank()){value.put("state","VALUE");value.put("text",resolved.toString());}return value;}}
        var code=analysisCodes.field(document,(String)definition.get("field_key"));if(code.isPresent()){definition.put("na_allowed",code.get().get("allowNa"));return analysisCodes.value(code.get());}
        switch(authority){
            case "STUDY","CLINICAL"->raw=documents.study(actor,(String)d.get("study_id")).get(path);
            case "PROJECT"->raw=ProjectRegistry.current(db,owner.get("project17_id").toString()).get(path);
            case "DOCUMENT"->raw=d.get(path);
            case "DOCUMENT_PAYLOAD"->raw=documents.payload(actor,document).get(path);
            case "TEMPLATE_META"->raw=templateRow((String)d.get("template_id")).get(path);
            case "ORGANIZATION_SNAPSHOT","PERSON_SNAPSHOT"->{String[] p=path.split("\\.",2);var rows=authority.equals("ORGANIZATION_SNAPSHOT")?documents.studyOrganizations(actor,(String)d.get("study_id")):documents.studyPeople(actor,(String)d.get("study_id"));for(var row:rows)if(row.get("role_code").equals(p[0]))raw=json.readValue((String)row.get("snapshot_json"),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){}).get(p[1]);}
            case "STUDY_FIELD"->{var rows=db.queryForList("SELECT * FROM bda_study_field WHERE document_id=? AND field_key=?",document,definition.get("field_key"));if(!rows.isEmpty()){var r=rows.get(0);value.put("state",r.get("value_state"));value.put("text",string("RICH_TEXT_BLOCK".equals(definition.get("value_type"))?r.get("resolved_text"):r.get("value_text")));value.put("decimal",r.get("value_decimal") instanceof BigDecimal n?n.stripTrailingZeros().toPlainString():"");value.put("date",string(r.get("value_date")));value.put("unitCode",string(r.get("unit_code")));value.put("naReason",r.get("na_reason"));}return value;}
            case "RESOURCE_SNAPSHOT"->raw=FrozenWordValues.resourceValue(DocumentResources.freeze(db,document),path);
            case "DERIVED"->{return value;}
            default->bad("지원하지 않는 필드 원천입니다.");
        }
        if(raw!=null&&!raw.toString().isBlank()){value.put("state","VALUE");value.put("text",raw.toString());}return value;
    }
    private List<String> validate(Map<String,Object> definition,Map<String,Object> value){var issues=new ArrayList<String>();String label=(String)definition.get("label");
        if(Boolean.TRUE.equals(definition.get("required_value"))&&value.get("state").equals("UNSET"))issues.add(label+": 미입력");
        if(value.get("state").equals("NOT_APPLICABLE")&&(!Boolean.TRUE.equals(definition.get("na_allowed"))||string(value.get("naReason")).isBlank()))issues.add(label+": 해당 없음 정책/사유 확인 필요");
        if(definition.get("value_type").equals("DECIMAL")&&value.get("state").equals("VALUE")){
            var found=units().stream().filter(u->u.get("unit_code").equals(value.get("unitCode"))&&u.get("dimension_code").equals(definition.get("dimension_code"))).toList();
            if(found.isEmpty())issues.add(label+": 활성 단위/차원 확인 필요");else if(!"ACTIVE".equals(found.get(0).get("definition_state")))issues.add(label+": 단위 정의 사용 중지");
        }return issues;
    }
    private List<String> sectionErrors(String actor,String document,String section){var result=new ArrayList<String>();String template=(String)documents.document(actor,document).get("template_id");var all=db.queryForList("SELECT * FROM bda_template_section WHERE template_id=?",template);var selected=all.stream().filter(s->s.get("section_id").equals(section)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));String issue=numberIssue(all,selected);if(!issue.isBlank())result.add(issue);for(var f:db.queryForList("SELECT DISTINCT d.* FROM bda_template_section_field f JOIN bda_field_definition d ON d.field_key=f.field_key WHERE f.section_id=?",section))result.addAll(validate(f,value(actor,document,f)));return result;}
    private String numberIssue(List<Map<String,Object>> rows,Map<String,Object> selected){String number=(String)selected.get("display_number");if(!"BODY".equals(selected.get("scope"))||number.isBlank())return "";long count=rows.stream().filter(r->"BODY".equals(r.get("scope"))&&Objects.equals(r.get("parent_id"),selected.get("parent_id"))&&number.equals(r.get("display_number"))).count();return count>1?"같은 계층의 표시 번호가 중복됩니다. 원본 번호 목록·목차 캐시와 검토한 표시 번호를 확인하세요.":"";}
    private void authorize(String actor,String template,String document){active();if(document.isBlank())template(actor,template);else if(!documents.document(actor,document).get("template_id").equals(template))bad("문서/템플릿 불일치");}
    private Map<String,Object> templateRow(String id){return row("SELECT * FROM bda_document_template WHERE template_id=?",id);}
    private Map<String,Object> section(String template,String id){return row("SELECT * FROM bda_template_section WHERE template_id=? AND section_id=?",template,id);}
    private Map<String,Object> block(String template,String id){return row("SELECT b.*,s.template_id,s.scope,s.section_key FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND b.block_id=?",template,id);}
    private Map<String,Object> definition(String key){return row("SELECT * FROM bda_field_definition WHERE field_key=?",key);}
    private Map<String,Object> row(String sql,Object... args){return db.queryForList(sql,args).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"대상을 찾을 수 없습니다."));}
    private void mappingWrite(String actor,String template){active();foundation.require(actor,"document-mappings","WRITE");var t=row("SELECT * FROM bda_document_template WHERE template_id=? FOR UPDATE",template);TemplateV071Service.requireLegacyWrite(t);if(!t.get("status").equals("DRAFT")||!t.get("inspection_status").equals("CLEARED"))bad("검사된 초안 템플릿만 수정할 수 있습니다.");}
    private void touch(String template){db.update("UPDATE bda_document_template SET outline_revision=outline_revision+1,row_revision=row_revision+1 WHERE template_id=?",template);}
    private List<Map<String,Object>> invalidateTemplates(String template,Set<String> fields){var all=new ArrayList<Map<String,Object>>();for(String id:db.queryForList("SELECT document_id FROM bda_study_document WHERE template_id=? AND status='DRAFT' ORDER BY document_id",String.class,template)){var changed=impact.invalidate(id,template,fields);all.addAll(changed);if(!changed.isEmpty())db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND status='DRAFT'",id);}return all;}
    private List<Map<String,Object>> invalidateSection(String template,String section){var impacts=new ArrayList<Map<String,Object>>();for(String id:db.queryForList("SELECT document_id FROM bda_study_document WHERE template_id=? AND status='DRAFT' ORDER BY document_id",String.class,template)){int count=db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1 WHERE document_id=? AND section_id=?",id,section);if(count==0)db.update("INSERT INTO bda_section_data_state(document_id,section_id,state) VALUES(?,?,'RECHECK_REQUIRED')",id,section);db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND status='DRAFT'",id);impacts.add(Map.of("document_id",id,"section_id",section));}return impacts;}
    private Map<String,Object> emptyValue(){var v=new LinkedHashMap<String,Object>();for(String key:List.of("text","decimal","date","unitCode","naReason"))v.put(key,"");v.put("state","UNSET");return v;}
    private Object blankNull(Object x){return x==null||x.toString().isBlank()?null:x;}
    private String string(Object x){return x==null?"":x.toString();}
    private String reason(Map<String,String> f){return DocumentService.required(f,"reason",300);}
    private void changed(int count){if(count!=1)conflict();}
    private void conflict(){throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 변경이 있습니다. 새로고침 후 다시 시도하세요.");}
    private void bad(String message){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
    private void active(){if(!enabled)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"목차·블록 기능이 비활성 상태입니다.");}
}


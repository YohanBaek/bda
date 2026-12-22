package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** Phase 1a: explicit inputs and immutable draft snapshots; no approval or regulatory calculations. */
@Service
public class DocumentService {
    private final JdbcTemplate db;private final FoundationService foundation;private final TemplateCatalog catalog;private final FieldImpactService impact;private final MappingSnapshotCatalog mappings;
    private final JsonMapper json=JsonMapper.builder().build();
    public static final List<String> ORDER=List.of("METHOD_VALIDATION_PROTOCOL","METHOD_VALIDATION_REPORT","SAMPLE_ANALYSIS_PROTOCOL","SAMPLE_ANALYSIS_REPORT");
    public static final Set<String> PATHS=Set.of("study.study_no","study.specimen_test_no","study.service_code","study.title","study.analysis_start","study.experiment_start","study.experiment_end","study.analysis_end","study_document.protocol_no","study_document.version_no","study.clinical_study_no","study.clinical_study_title","template.form_no","template.effective_date","facility.name_ko","facility.name_en","facility.address","facility.phone","sponsor.name_ko","sponsor.name_en","person.analysis_lead","person.operations_lead","person.analyst","method.analyte_display_name","document.purpose");
    public DocumentService(JdbcTemplate db,FoundationService foundation,TemplateCatalog catalog,FieldImpactService impact,MappingSnapshotCatalog mappings){this.db=db;this.foundation=foundation;this.catalog=catalog;this.impact=impact;this.mappings=mappings;}
    public List<Map<String,Object>> types(){return db.queryForList("SELECT * FROM bda_document_type ORDER BY CASE legacy_code WHEN 'MVP' THEN 1 WHEN 'MVR' THEN 2 WHEN 'BAP' THEN 3 ELSE 4 END");}
    public List<Map<String,Object>> templates(String actor){foundation.require(actor,"document-templates","VIEW");return templateRows();}
    public List<Map<String,Object>> templateRows(){return db.queryForList("SELECT t.*,d.display_name_ko,d.legacy_code FROM bda_document_template t JOIN bda_document_type d ON d.code=t.document_type ORDER BY t.created_at DESC,t.template_id");}
    public Map<String,Object> template(String actor,String id){foundation.require(actor,"document-templates","VIEW");return row("SELECT * FROM bda_document_template WHERE template_id=?",id);}
    public String register(String actor,String type,String form,LocalDate date,int revision,String filename,byte[] bytes){foundation.require(actor,"document-templates","WRITE");try{return catalog.register(actor,type,form,date,revision,filename,bytes);}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,e.getMessage());}}
    public List<Map<String,Object>> bindings(String actor,String template){template(actor,template);return db.queryForList("SELECT * FROM bda_template_binding WHERE template_id=? ORDER BY sort_order,binding_key",template);}
    @Transactional public void saveBinding(String actor,String template,Map<String,String> f){
        foundation.require(actor,"document-templates","WRITE");TemplateV071Service.requireLegacyWrite(template(actor,template));
        // Lock the template so a future approval action cannot race with a binding edit.
        db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
        if(!"DRAFT".equals(template(actor,template).get("status")))bad("초안 템플릿에서만 매핑 후보를 수정할 수 있습니다.");
        String key=required(f,"bindingKey",100),path=required(f,"entityPath",150),locator=required(f,"locator",500),scope=required(f,"scope",16),kind=required(f,"locatorType",20);
        if(!key.matches("[A-Za-z][A-Za-z0-9_.-]*")||!PATHS.contains(path)||!Set.of("COVER","BODY","HEADER","FOOTER","TABLE","CELL","ALT_TEXT").contains(scope)||!Set.of("SDT_TAG","BOOKMARK","TEXT_ANCHOR","TABLE_ANCHOR").contains(kind))bad("매핑 키·출처·위치 형식을 확인하세요.");
        String id=f.getOrDefault("bindingId","");String saveReason=FoundationService.registrationReason(id.isBlank(),f.get("reason"));
        if(id.isBlank()){id=FoundationService.id();db.update("INSERT INTO bda_template_binding(binding_id,template_id,binding_key,target_scope,target_locator_type,target_locator,entity_path,binding_type) VALUES(?,?,?,?,?,?,?,'SCALAR')",id,template,key,scope,kind,locator,path);}
        else changed(db.update("UPDATE bda_template_binding SET binding_key=?,target_scope=?,target_locator_type=?,target_locator=?,entity_path=?,status='PROPOSED',confirmed_by=NULL,row_revision=row_revision+1 WHERE binding_id=? AND template_id=? AND row_revision=?",key,scope,kind,locator,path,id,template,revision(f)));
        changed(db.update("UPDATE bda_document_template SET row_revision=row_revision+1 WHERE template_id=? AND status='DRAFT'",template));
        db.update("UPDATE bda_document_template SET outline_revision=outline_revision+1 WHERE template_id=?",template);
        db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_at=NULL,confirmed_by=NULL,row_revision=row_revision+1 WHERE section_id IN (SELECT section_id FROM bda_template_section WHERE template_id=?) AND document_id IN (SELECT document_id FROM bda_study_document WHERE status='DRAFT')",template);
        db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE template_id=? AND status='DRAFT'",template);
        foundation.audit(actor,"TEMPLATE_BINDING_SAVE","TEMPLATE_BINDING",id,"매핑 후보 저장; 업무 확인 전 PROPOSED",saveReason);
    }
    public List<Map<String,Object>> organizations(String actor){foundation.require(actor,"organizations","VIEW");return db.queryForList("SELECT * FROM bda_organization ORDER BY name_ko,organization_code");}
    @Transactional public String saveOrganization(String actor,Map<String,String> f){
        foundation.require(actor,"organizations","WRITE");String id=f.getOrDefault("organizationId",""),code;String saveReason=FoundationService.registrationReason(id.isBlank(),f.get("reason"));
        Map<String,Object> old=id.isBlank()?Map.of():row("SELECT * FROM bda_organization WHERE organization_id=?",id);
        String type=optional(f,"organizationType",1),number=optional(f,"codeNumber",3);
        if(id.isBlank()){
            if(!Set.of("S","B").contains(type))bad("기관 유형을 선택하세요: S 의뢰사 또는 B 분석기관.");
            if(!number.matches("[0-9]{3}"))bad("기관 번호는 001과 같이 3자리 숫자로 입력하세요.");
            code=type+number;
            if(f.containsKey("code")&&!optional(f,"code",40).equals(code))bad("기관 코드는 선택한 유형과 3자리 번호로 자동 구성됩니다.");
        }else{
            code=(String)old.get("organization_code");
            if((f.containsKey("code")&&!optional(f,"code",40).equals(code))
                ||(f.containsKey("organizationType")&&!Objects.equals(type,Objects.toString(old.get("organization_type"),"")))
                ||(f.containsKey("codeNumber")&&!Objects.equals(number,Objects.toString(old.get("organization_number"),""))))bad("등록된 기관 유형·번호·코드는 변경할 수 없습니다.");
        }
        String ko=required(f,"nameKo",150),en=required(f,"nameEn",200),address=optional(f,"address",500),addressEn=f.containsKey("addressEn")?optional(f,"addressEn",500):Objects.toString(old.get("address_en"),""),phone=optional(f,"phone",80),web=optional(f,"website",250);boolean active=checked(f,"active");
        if(!web.isBlank()&&!web.matches("https?://[^\\s]+"))bad("웹 주소는 http 또는 https 주소로 입력하세요.");
        if(id.isBlank()){
            id=FoundationService.id();
            try{db.update("INSERT INTO bda_organization(organization_id,organization_code,organization_type,organization_number,name_ko,name_en,address,address_en,phone,website,is_active) VALUES(?,?,?,?,?,?,?,?,?,?,?)",id,code,type,number,ko,en,address,addressEn,phone,web,active);}
            catch(org.springframework.dao.DuplicateKeyException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"이미 등록된 기관 코드입니다. 다른 3자리 번호를 입력하세요.");}
        }
        else {foundation.requireStatusPermission(actor,"organizations",active,old.get("is_active"));changed(db.update("UPDATE bda_organization SET name_ko=?,name_en=?,address=?,address_en=?,phone=?,website=?,is_active=?,row_revision=row_revision+1 WHERE organization_id=? AND row_revision=?",ko,en,address,addressEn,phone,web,active,id,revision(f)));}
        foundation.audit(actor,"ORGANIZATION_SAVE","ORGANIZATION",id,"기관 마스터 저장; 개정="+revision(f),saveReason);return id;
    }
    @Transactional public void deleteOrganization(String actor,String id,long revision,String reason){
        foundation.require(actor,"organizations","DELETE");reason=FoundationService.text(reason,300,"삭제 사유");
        var old=row("SELECT * FROM bda_organization WHERE organization_id=? FOR UPDATE",id);
        if(((Number)old.get("row_revision")).longValue()!=revision)throw new ResponseStatusException(HttpStatus.CONFLICT,"기관 정보가 변경되었습니다. 새로고침 후 다시 시도하세요.");
        int uses=db.queryForObject("SELECT COUNT(*) FROM bda_study_organization WHERE organization_id=?",Integer.class,id)+db.queryForObject("SELECT COUNT(*) FROM bda_project_organization_use WHERE organization_id=?",Integer.class,id);
        int snapshots=db.queryForObject("SELECT COUNT(*) FROM bda_document_snapshot WHERE content_json LIKE ?",Integer.class,"%"+id+"%");
        if(uses>0||snapshots>0)throw new ResponseStatusException(HttpStatus.CONFLICT,"과제 또는 보존된 입력 기준 기록에서 사용 중인 기관은 삭제할 수 없습니다. 기관 수정에서 비활성화해 주세요.");
        changed(db.update("DELETE FROM bda_organization WHERE organization_id=? AND row_revision=?",id,revision));
        foundation.audit(actor,"ORGANIZATION_DELETE","ORGANIZATION",id,"기관 삭제; 코드="+old.get("organization_code")+"; 국문명="+old.get("name_ko")+"; 영문명="+old.get("name_en"),reason);
    }
    public List<Map<String,Object>> selectableOrganizations(String actor){foundation.require(actor,"studies","VIEW");return db.queryForList("SELECT * FROM bda_organization WHERE is_active=TRUE ORDER BY name_ko");}
    public List<Map<String,Object>> selectableUsers(String actor){foundation.require(actor,"studies","VIEW");return db.queryForList("SELECT user_id,user_name,is_active,invitation_pending FROM users WHERE is_active=TRUE AND is_resigned=FALSE AND invitation_pending=FALSE ORDER BY user_name,user_id");}
    public List<Map<String,Object>> organizationOptions(String actor,String study){study(actor,study);return db.queryForList("SELECT o.* FROM bda_organization o WHERE o.is_active=TRUE OR EXISTS(SELECT 1 FROM bda_study_organization s WHERE s.study_id=? AND s.organization_id=o.organization_id) ORDER BY o.name_ko",study);}
    public List<Map<String,Object>> peopleOptions(String actor,String study){study(actor,study);return db.queryForList("SELECT u.user_id,u.user_name,u.is_active,u.invitation_pending FROM users u WHERE (u.is_active=TRUE AND u.is_resigned=FALSE AND u.invitation_pending=FALSE) OR EXISTS(SELECT 1 FROM bda_study_user s WHERE s.study_id=? AND s.user_id=u.user_id) ORDER BY u.user_name,u.user_id",study);}
    public List<Map<String,Object>> studies(String actor){foundation.require(actor,"studies","VIEW");return db.queryForList("SELECT s.* FROM bda_study s WHERE s.deleted_at IS NULL AND (s.created_by=? OR EXISTS(SELECT 1 FROM bda_study_members m WHERE m.study_id=s.study_id AND m.user_id=?) OR EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=? AND r.role_code='SYSTEM_ADMIN')  ) ORDER BY s.created_at DESC,s.study_id",actor,actor,actor);}
    public Map<String,Object> study(String actor,String id){foundation.require(actor,"studies","VIEW");var s=row("SELECT s.*,c.clinical_study_no,c.clinical_study_title,c.design_summary FROM bda_study s JOIN bda_study_clinical c ON c.study_id=s.study_id WHERE s.study_id=? AND s.deleted_at IS NULL",id);access(actor,id);if(s.get("project17_id")!=null){var p=ProjectRegistry.current(db,s.get("project17_id").toString());for(String code:ProjectOperations.LEGACY.keySet()){String key=code.toLowerCase(java.util.Locale.ROOT);s.put(key,ProjectOperations.resolve(p,"study."+key));}}return s;}
    private void access(String actor,String study){if(db.queryForObject("SELECT COUNT(*) FROM bda_study s WHERE s.deleted_at IS NULL AND s.study_id=? AND (s.created_by=? OR EXISTS(SELECT 1 FROM bda_study_members m WHERE m.study_id=s.study_id AND m.user_id=?) OR EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=? AND r.role_code='SYSTEM_ADMIN'))",Integer.class,study,actor,actor,actor)!=1)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"과제 담당자만 접근할 수 있습니다.");}
    public List<Map<String,Object>> studyOrganizations(String actor,String id){var s=study(actor,id);if(s.get("project17_id")!=null)return ProjectRegistry.organizationSnapshots(db,s.get("project17_id").toString());return db.queryForList("SELECT * FROM bda_study_organization WHERE study_id=? ORDER BY role_code",id);}
    public List<Map<String,Object>> studyPeople(String actor,String id){var s=study(actor,id);if(s.get("project17_id")!=null)return ProjectOperations.peopleSnapshots(db,s.get("project17_id").toString());return db.queryForList("SELECT * FROM bda_study_user WHERE study_id=? ORDER BY role_code",id);}
    @Transactional public String saveStudy(String actor,Map<String,String> f){
        foundation.require(actor,"studies","WRITE");String id=f.getOrDefault("studyId","");String saveReason=FoundationService.registrationReason(id.isBlank(),f.get("reason"));if(!id.isBlank()){var owner=study(actor,id);if(owner.get("project17_id")!=null)bad("과제 공통정보·담당자·일정은 과제 화면에서만 수정할 수 있습니다.");}var before=id.isBlank()?Map.<String,Object>of():canonicalValues(id);String no=required(f,"studyNo",80),title=required(f,"title",250);
        // No unapproved business numbering regexp: allow printed identifiers and enforce uniqueness in DB.
        String specimen=optional(f,"specimenNo",100),service=optional(f,"serviceCode",80),clinicalNo=optional(f,"clinicalNo",100),clinicalTitle=optional(f,"clinicalTitle",2000),design=optional(f,"design",2000);
        LocalDate a=date(f,"analysisStart"),b=date(f,"experimentStart"),c=date(f,"experimentEnd"),d=date(f,"analysisEnd");LocalDate previous=null;for(LocalDate x:new LocalDate[]{a,b,c,d})if(x!=null){if(previous!=null&&x.isBefore(previous))bad("분석개시 → 실험개시 → 실험종료 → 분석종료 날짜 순서를 확인하세요.");previous=x;}
        var orgs=new LinkedHashMap<String,Map<String,Object>>();for(String role:List.of("SPONSOR","TEST_FACILITY","CLINICAL_SITE")){String selected=f.getOrDefault(role,"");if(!selected.isBlank())orgs.put(role,activeOrganization(selected,retaining("bda_study_organization","organization_id",id,role,selected)));}
        var people=new LinkedHashMap<String,Map<String,Object>>();for(String role:List.of("ANALYSIS_DIRECTOR","OPERATIONS_DIRECTOR","ANALYST")){String selected=f.getOrDefault(role,"");if(!selected.isBlank())people.put(role,activePerson(selected,retaining("bda_study_user","user_id",id,role,selected)));}
        if(id.isBlank()){id=FoundationService.id();db.update("INSERT INTO bda_study(study_id,study_no,title,specimen_test_no,service_code,analysis_start,experiment_start,experiment_end,analysis_end,created_by) VALUES(?,?,?,?,?,?,?,?,?,?)",id,no,title,specimen,service,a,b,c,d,actor);db.update("INSERT INTO bda_study_clinical(study_id,clinical_study_no,clinical_study_title,design_summary) VALUES(?,?,?,?)",id,clinicalNo,clinicalTitle,design);}
        else {var old=study(actor,id);if(!"DRAFT".equals(old.get("status")))bad("진행 중인 과제만 수정할 수 있습니다.");changed(db.update("UPDATE bda_study SET study_no=?,title=?,specimen_test_no=?,service_code=?,analysis_start=?,experiment_start=?,experiment_end=?,analysis_end=?,row_revision=row_revision+1 WHERE study_id=? AND row_revision=? AND status='DRAFT'",no,title,specimen,service,a,b,c,d,id,revision(f)));db.update("UPDATE bda_study_clinical SET clinical_study_no=?,clinical_study_title=?,design_summary=? WHERE study_id=?",clinicalNo,clinicalTitle,design,id);}
        // Keep prior selection snapshots if the reference is unchanged; master edits never silently refresh them.
        if(checked(f,"refreshMasterSelections")&&(orgs.values().stream().anyMatch(o->!Boolean.TRUE.equals(o.get("is_active")))||people.values().stream().anyMatch(p->!Boolean.TRUE.equals(p.get("is_active"))||Boolean.TRUE.equals(p.get("invitation_pending")))))bad("선택 정보 갱신에는 활성 기관·등록 완료 사용자가 필요합니다.");
        replaceSelections(id,"bda_study_organization","organization_id",orgs,checked(f,"refreshMasterSelections"));replaceSelections(id,"bda_study_user","user_id",people,checked(f,"refreshMasterSelections"));
        db.update("DELETE FROM bda_study_members WHERE study_id=?",id);
        String owner=db.queryForObject("SELECT created_by FROM bda_study WHERE study_id=?",String.class,id);db.update("INSERT INTO bda_study_members VALUES(?,?,'AUTHOR')",id,owner);
        for(var entry:people.entrySet())db.update("INSERT INTO bda_study_members VALUES(?,?,?)",id,entry.getValue().get("user_id"),entry.getKey());
        var after=canonicalValues(id);for(String field:after.keySet())impact.studyChange(actor,id,field,before.get(field),after.get(field),saveReason);
        foundation.audit(actor,"STUDY_SAVE","STUDY",id,"과제 공통 입력 저장; 개정="+revision(f),saveReason);return id;
    }
    private boolean retaining(String table,String column,String study,String role,String selected){return !study.isBlank()&&db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE study_id=? AND role_code=? AND "+column+"=?",Integer.class,study,role,selected)==1;}
    private Map<String,Object> activeOrganization(String id,boolean retaining){var r=row("SELECT * FROM bda_organization WHERE organization_id=?",id);if(!retaining&&!Boolean.TRUE.equals(r.get("is_active")))bad("비활성 기관은 새로 선택할 수 없습니다.");return r;}
    private Map<String,Object> activePerson(String id,boolean retaining){var r=row("SELECT user_id,user_name,email,is_active,is_resigned,invitation_pending FROM users WHERE user_id=?",id);if(!retaining&&(Boolean.TRUE.equals(r.get("is_resigned"))||!Boolean.TRUE.equals(r.get("is_active"))||Boolean.TRUE.equals(r.get("invitation_pending"))))bad("비활성/초대 대기 사용자는 새로 선택할 수 없습니다.");return r;}
    private void replaceSelections(String study,String table,String key,Map<String,Map<String,Object>> selected,boolean refresh){
        var prior=db.queryForList("SELECT * FROM "+table+" WHERE study_id=?",study);db.update("DELETE FROM "+table+" WHERE study_id=?",study);
        selected.forEach((role,value)->{String snapshot=prior.stream().filter(r->!refresh&&r.get("role_code").equals(role)&&r.get(key).equals(value.get(key))).map(r->(String)r.get("snapshot_json")).findFirst().orElseGet(()->json.writeValueAsString(value));db.update("INSERT INTO "+table+"(study_id,role_code,"+key+",snapshot_json) VALUES(?,?,?,?)",study,role,value.get(key),snapshot);});
    }
    private Map<String,Object> canonicalValues(String study){
        var s=row("SELECT s.*,c.clinical_study_no,c.clinical_study_title FROM bda_study s JOIN bda_study_clinical c ON c.study_id=s.study_id WHERE s.study_id=?",study);var result=new TreeMap<String,Object>();
        for(var field:db.queryForList("SELECT field_key,authority_type,authority_path FROM bda_field_definition WHERE authority_type IN ('STUDY','CLINICAL','ORGANIZATION_SNAPSHOT','PERSON_SNAPSHOT')")){
            String type=(String)field.get("authority_type"),path=(String)field.get("authority_path");Object value="";
            if(type.equals("STUDY")||type.equals("CLINICAL"))value=s.get(path);
            else {String[] p=path.split("\\.",2);String table=type.equals("ORGANIZATION_SNAPSHOT")?"bda_study_organization":"bda_study_user";var rows=db.queryForList("SELECT snapshot_json FROM "+table+" WHERE study_id=? AND role_code=?",study,p[0]);if(!rows.isEmpty())value=json.readValue((String)rows.get(0).get("snapshot_json"),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){}).get(p[1]);}
            result.put((String)field.get("field_key"),value==null?"":value.toString());
        }return result;
    }
    public List<Map<String,Object>> documents(String actor,String study){study(actor,study);return db.queryForList("SELECT x.*,d.display_name_ko,d.legacy_code,t.form_no,t.effective_date FROM bda_study_document x JOIN bda_document_type d ON d.code=x.document_type JOIN bda_document_template t ON t.template_id=x.template_id WHERE x.study_id=? AND x.deleted_at IS NULL ORDER BY x.created_at,x.document_id",study);}
    public Map<String,Object> document(String actor,String id){foundation.require(actor,"studies","VIEW");var d=row("SELECT * FROM bda_study_document WHERE document_id=? AND deleted_at IS NULL",id);access(actor,(String)d.get("study_id"));return d;}
    public Map<String,Object> payload(String actor,String id){return json.readValue((String)document(actor,id).get("payload_json"),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});}
    @Transactional public String saveDocument(String actor,String study,Map<String,String> f){
        foundation.require(actor,"studies","WRITE");var s=study(actor,study);if(!"DRAFT".equals(s.get("status")))bad("과제 상태를 확인하세요.");
        // Serialize all document writes/snapshots in this study; revision CAS remains mandatory.
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);
        String id=f.getOrDefault("documentId",""),type=f.getOrDefault("documentType",ORDER.get(0));String saveReason=FoundationService.registrationReason(id.isBlank(),f.get("reason"));
        boolean report=type.endsWith("REPORT");String sourceApproval=null;
        if(s.get("project17_id")!=null){String expected="METHOD_VALIDATION".equals(s.get("analysis_kind"))?ORDER.get(0):ORDER.get(2);if(!Set.of(expected,expected.replace("PROTOCOL","REPORT")).contains(type))throw new ResponseStatusException(HttpStatus.CONFLICT,"PROJECT_DOCUMENT_TYPE_MISMATCH: 과제 유형의 계획서 또는 보고서를 선택하세요.");if(report)sourceApproval=ReportDocumentPolicy.require(db,study,type,id,f);}
        else if(!ORDER.get(0).equals(type))bad("현재 작성 단계는 MVP입니다. MVR → BAP → BAR는 선행 문서 승인 및 유형별 출력 개발 후 열립니다.");
        String protocol=required(f,"protocolNo",100);String versionLabel=DocumentVersions.validate(f.get("versionNo"));int version=Integer.parseInt(versionLabel);String templateId=required(f,"templateId",36);
        if(id.isBlank()){ensureDocumentNumberAvailable(study,type,protocol,version);if(s.get("project17_id")!=null){preparePlanVersion(actor,study,type,protocol,version,f);if(db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE study_id=? AND document_type=? AND deleted_at IS NULL",Integer.class,study,type)>0)saveReason=FoundationService.registrationReason(false,f.get("reason"));}}
        var template=row("SELECT * FROM bda_document_template WHERE template_id=?",templateId);
        if(!type.equals(template.get("document_type"))||"RETIRED".equals(template.get("status")))bad("문서 유형과 템플릿을 확인하세요.");
        if(!"CLEARED".equals(template.get("inspection_status")))bad("격리된 원본은 문서 작성에 사용할 수 없습니다. 검증된 새 작업 사본 버전을 등록하세요.");
        if(report&&id.isBlank()&&!ReportDocumentPolicy.templateReady(template))throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"사용 승인된 보고서 양식을 선택하세요.");
        catalog.original(templateId); // Corrupt storage cannot become a new draft reference.
        Map<String,Object> previousData=id.isBlank()?Map.of():payload(actor,id);
        var data=new TreeMap<String,Object>();if(s.get("project17_id")==null)data.put("analyteDisplayName",optional(f,"analyte",150));else if(!optional(f,"analyte",255).isBlank()&&!Objects.equals(optional(f,"analyte",255),ProjectRegistry.view(db,s.get("project17_id").toString()).get("analyte_name")))bad("분석물질은 최초 과제 등록 정보에서만 수정합니다.");data.put("purpose",f.containsKey("purpose")?optional(f,"purpose",4000):Objects.toString(previousData.get("purpose"),""));data.put("validationScope",f.containsKey("validationScope")?optional(f,"validationScope",4000):Objects.toString(previousData.get("validationScope"),""));
        if(previousData.containsKey("templateUseMode"))data.put("templateUseMode",previousData.get("templateUseMode"));
        else if(id.isBlank()&&TemplateDraftUsePolicy.MODE.equals(f.get("templateUseMode"))){if(!foundation.roles(actor).contains("SYSTEM_ADMIN"))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"관리자 임시 사용 권한이 없습니다.");data.put("templateUseMode",TemplateDraftUsePolicy.MODE);}
        String payload=json.writeValueAsString(data);bounded(payload);
        boolean newTemporary=id.isBlank()&&TemplateDraftUsePolicy.MODE.equals(data.get("templateUseMode"));
        if(id.isBlank()){id=FoundationService.id();try{db.update("INSERT INTO bda_study_document(document_id,study_id,document_type,template_id,template_sha256,protocol_no,version_no,version_label,previous_document_id,payload_json,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?)",id,study,type,templateId,template.get("sha256"),protocol,version,versionLabel,previousVersion(study,type,version),payload,actor);}catch(org.springframework.dao.DuplicateKeyException e){throw documentNumberConflict(study,type,protocol,version);}}
        else {var old=document(actor,id);if(!study.equals(old.get("study_id")))bad("문서의 과제가 일치하지 않습니다.");if(!old.get("template_id").equals(templateId)||!old.get("document_type").equals(type)||!old.get("protocol_no").equals(protocol)||((Number)old.get("version_no")).intValue()!=version||!DocumentVersions.label(old).equals(versionLabel))bad("기존 문서의 유형·템플릿·번호·버전은 고정됩니다. 새 버전으로 등록하세요.");changed(db.update("UPDATE bda_study_document SET payload_json=?,draft_revision=draft_revision+1 WHERE document_id=? AND draft_revision=? AND "+DocumentApprovalPolicy.EDITABLE_DRAFT,payload,id,revision(f)));}
        if(report&&f.getOrDefault("documentId","").isBlank())db.update("INSERT INTO bda_report_plan_reference(document_id,plan_approval_id,created_by) VALUES(?,?,?)",id,sourceApproval,actor);
        for(var field:Map.of("analyteDisplayName","method.analyte_display_name","purpose","document.purpose","validationScope","document.validation_scope").entrySet())impact.payloadChange(actor,id,templateId,field.getValue(),previousData.get(field.getKey()),data.get(field.getKey()),saveReason);
        foundation.audit(actor,"DOCUMENT_DRAFT_SAVE","STUDY_DOCUMENT",id,"MVP 초안 저장; 템플릿/업무 승인과 구별",saveReason);
        if(newTemporary)foundation.audit(actor,"TEMPLATE_ADMIN_DRAFT_USE","STUDY_DOCUMENT",id,"시스템 관리자 미승인 양식 임시 사용; template="+templateId+"; 승인 상태 변경 없음","사용자 선택: 초안 작성·시험 출력용 임시 사용");
        return id;
    }
    private Object previousVersion(String study,String type,int version){
        return db.queryForList("SELECT document_id FROM bda_study_document WHERE study_id=? AND document_type=? AND deleted_at IS NULL AND version_no<? ORDER BY version_no DESC,created_at DESC,document_id DESC LIMIT 1",String.class,study,type,version).stream().findFirst().orElse(null);
    }
    private void preparePlanVersion(String actor,String study,String type,String protocol,int version,Map<String,String> form){
        // Same lock order for registration and corrections, including different studies claiming a number.
        db.queryForList("SELECT code FROM bda_document_type WHERE code=? FOR UPDATE",type);
        var identities=db.queryForList("SELECT * FROM bda_plan_identity WHERE study_id=? AND document_type=?",study,type);
        if(!identities.isEmpty()&&!protocol.equals(identities.get(0).get("protocol_no")))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"같은 과제의 계획서는 기존 문서번호에 버전을 추가합니다. 번호 정정은 ‘문서번호 정정’에서 처리하세요.");
        if(db.queryForObject("SELECT COUNT(*) FROM bda_plan_identity i WHERE document_type=? AND protocol_no=? AND study_id<>? AND EXISTS(SELECT 1 FROM bda_study_document d WHERE d.study_id=i.study_id AND d.document_type=i.document_type AND d.deleted_at IS NULL)",Integer.class,type,protocol,study)>0||db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE document_type=? AND active_protocol_no=? AND study_id<>?",Integer.class,type,protocol,study)>0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 과제에서 사용하는 계획서 문서번호입니다.");
        int highest=db.queryForObject("SELECT COALESCE(MAX(version_no),0) FROM bda_study_document WHERE study_id=? AND document_type=? AND deleted_at IS NULL",Integer.class,study,type);
        if(highest>0){
            if(version<=highest)throw new ResponseStatusException(HttpStatus.CONFLICT,"이미 등록된 버전 이후의 번호를 입력하세요. 기존 버전은 이력에서 열 수 있습니다.");
            FoundationService.registrationReason(false,form.get("reason"));
        }
        if(identities.isEmpty())db.update("INSERT INTO bda_plan_identity(study_id,document_type,protocol_no,updated_by) VALUES(?,?,?,?)",study,type,protocol,actor);
    }
    private void ensureDocumentNumberAvailable(String study,String type,String protocol,int version){if(db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE document_type=? AND active_protocol_no=? AND version_no=?",Integer.class,type,protocol,version)>0)throw documentNumberConflict(study,type,protocol,version);}
    private DocumentNumberConflict documentNumberConflict(String study,String type,String protocol,int version){var rows=db.queryForList("SELECT document_id FROM bda_study_document WHERE study_id=? AND document_type=? AND active_protocol_no=? AND version_no=?",String.class,study,type,protocol,version);return new DocumentNumberConflict(protocol,version,rows.isEmpty()?null:rows.get(0));}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public String snapshot(String actor,String id,long revision,String reason){
        return captureSnapshot(actor,id,revision,reason,false);
    }
    /** Explicit administrator repair creates a new baseline; frozen input and business dates are never rewritten. */
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public String refreshPreviewBaseline(String actor,String id,long revision,String reason){
        if(!foundation.roles(actor).contains("SYSTEM_ADMIN"))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"미리보기 입력 기준 보완은 시스템 관리자만 수행할 수 있습니다.");
        return captureSnapshot(actor,id,revision,FoundationService.text(reason,300,"입력 기준 보완 사유"),true);
    }
    private String captureSnapshot(String actor,String id,long revision,String reason,boolean refresh){
        reason=refresh?FoundationService.text(reason,300,"입력 기준 보완 사유"):FoundationService.registrationReason(true,reason);
        foundation.require(actor,"studies","WRITE");var d=document(actor,id);db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",d.get("study_id"));
        d=document(actor,id);
        boolean editable=refresh?"DRAFT".equals(d.get("status")):DocumentApprovalPolicy.editableDraft(d);
        if(((Number)d.get("draft_revision")).longValue()!=revision||!editable)throw new ResponseStatusException(HttpStatus.CONFLICT,"최신 작업본에서 입력 기준 기록을 생성하세요.");
        String study=(String)d.get("study_id"),template=(String)d.get("template_id");db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",template);catalog.original(template);
        var content=input(actor,id,d,true);int schema=((Number)content.get("schemaVersion")).intValue();boolean rich=content.containsKey("richTextParserVersion");
        String body=json.writeValueAsString(content);if(rich){if(body.getBytes(StandardCharsets.UTF_8).length>4_000_000)bad("문안 포함 입력 기준은 UTF-8 4,000,000바이트 이하입니다.");}else bounded(body);String hash=DocxInspector.hash(body.getBytes(StandardCharsets.UTF_8));
        // Snapshots also include shared study/master/binding inputs: same draft number alone is not enough.
        var existing=db.queryForList("SELECT snapshot_id,content_json,sha256 FROM bda_document_snapshot WHERE document_id=? AND draft_revision=?",id,revision);
        if(!existing.isEmpty()){
            var old=existing.get(0);String oldBody=old.get("content_json").toString();
            if(!DocxInspector.hash(oldBody.getBytes(StandardCharsets.UTF_8)).equals(old.get("sha256")))throw new IllegalStateException("스냅샷 무결성 검증 실패");
            // Map iteration order can change after a JVM restart. Equal JSON input is still the same frozen baseline.
            if(hash.equals(old.get("sha256"))||sameDraftInputs(oldBody,body))return (String)old.get("snapshot_id");
            if(!refresh)bad("이 초안 번호의 입력 기준이 이미 고정되어 있습니다. 문서 초안을 저장해 개정을 올린 후 새 스냅샷을 만드세요.");
            changed(db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=? AND draft_revision=? AND status='DRAFT'",id,revision));
            foundation.audit(actor,"DOCUMENT_PREVIEW_BASELINE_REFRESH","STUDY_DOCUMENT",id,"날짜 전송 형식 보완; 이전 입력 기준="+old.get("snapshot_id")+"; 초안 개정="+revision+"→"+(revision+1),reason);
            revision++;d=document(actor,id);content=input(actor,id,d,true);body=json.writeValueAsString(content);
            if(rich){if(body.getBytes(StandardCharsets.UTF_8).length>4_000_000)bad("문안 포함 입력 기준은 UTF-8 4,000,000바이트 이하입니다.");}else bounded(body);
            hash=DocxInspector.hash(body.getBytes(StandardCharsets.UTF_8));
        }
        String sid=FoundationService.id();db.update("INSERT INTO bda_document_snapshot(snapshot_id,document_id,draft_revision,payload_schema_version,content_json,sha256,created_by) VALUES(?,?,?,?,?,?,?)",sid,id,revision,schema,body,hash,actor);
        foundation.audit(actor,"DOCUMENT_SNAPSHOT","STUDY_DOCUMENT",id,"초안 입력 스냅샷; sha256="+hash,reason);return sid;
    }

    private boolean sameDraftInputs(String oldBody,String newBody) {
        var before=json.readTree(oldBody);
        var after=json.readTree(newBody);
        if(before.equals(after))return true;
        // Submitting changes the lifecycle state without changing the working revision or its inputs.
        if(before.path("document") instanceof tools.jackson.databind.node.ObjectNode old
                && after.path("document") instanceof tools.jackson.databind.node.ObjectNode current
                && "DRAFT".equals(old.path("status").asString(""))
                && "REVIEW".equals(current.path("status").asString(""))) {
            current.put("status","DRAFT");
            return before.equals(after);
        }
        return false;
    }
    /** Draft input as the snapshot would freeze it. freeze=false reads it for display without persisting a mapping snapshot. */
    private TreeMap<String,Object> input(String actor,String id,Map<String,Object> d,boolean freeze){
        String study=(String)d.get("study_id"),template=(String)d.get("template_id");
        var content=new TreeMap<String,Object>();var documentRecord=snapshotRow(d);if(d.get("version_label")==null)documentRecord.remove("version_label");if(d.get("analysis_assignment_set_id")==null)documentRecord.remove("analysis_assignment_set_id");
        var analysisCodes=new AnalysisCodeReadModel(db).document(id);int schema=analysisCodes.isEmpty()?2:3;
        content.put("schemaVersion",schema);content.put("purpose","DRAFT_INPUT_BASELINE");content.put("study",snapshotRow(study(actor,study)));content.put("document",documentRecord);
        if(!analysisCodes.isEmpty())content.put("analysisCodes",analysisCodes);
        content.put("organizations",studyOrganizations(actor,study));content.put("people",studyPeople(actor,study));content.put("template",snapshotRow(row("SELECT template_id,document_type,form_no,effective_date,template_revision,status,sha256,row_revision FROM bda_document_template WHERE template_id=?",template)));
        if(freeze)content.put("mappingModel",mappings.freeze(actor,template));
        var resources=DocumentResources.freeze(db,id);if(!resources.isEmpty()){content.put("phase1Resources",resources);schema=4;content.put("schemaVersion",schema);}
        Object projectId=study(actor,study).get("project_id");if(projectId!=null){schema=5;content.put("schemaVersion",schema);content.put("workspace",snapshotRow(row("SELECT project_id,project_no,title,status,row_revision FROM bda_project WHERE project_id=?",projectId)));}
        if(study(actor,study).get("project17_id")!=null){content.put("project",ProjectRegistry.current(db,study(actor,study).get("project17_id").toString()));schema=7;content.put("schemaVersion",schema);}
        content.put("structuredFields",db.queryForList("SELECT * FROM bda_study_field WHERE document_id=? ORDER BY field_key",id).stream().map(this::snapshotRow).toList());
        boolean rich=db.queryForObject("SELECT COUNT(*) FROM bda_study_field WHERE document_id=? AND raw_ast_json IS NOT NULL",Integer.class,id)>0;
        if(rich){schema=8;content.put("schemaVersion",schema);content.put("richTextParserVersion",RichTextProgram.VERSION);}
        content.put("sectionStates",db.queryForList("SELECT section_id,state,row_revision FROM bda_section_data_state WHERE document_id=? ORDER BY section_id",id));
        content.put("releaseBlocks",List.of("템플릿 및 매핑 업무 승인 미완료","계산/단위/전처리 규칙 승인 및 검증 미완료","Word 생성·목차 갱신·페이지 비교 미완료"));
        return content;
    }
    /** Current draft values for the writing screen; nothing is stored. */
    public Map<String,Object> liveInput(String actor,String id){return input(actor,id,document(actor,id),false);}
    public List<Map<String,Object>> snapshots(String actor,String id){document(actor,id);return db.queryForList("SELECT snapshot_id,draft_revision,payload_schema_version,sha256,created_by,created_at FROM bda_document_snapshot WHERE document_id=? ORDER BY draft_revision DESC",id);}
    public String snapshotJson(String actor,String id,String sid){document(actor,id);var s=row("SELECT content_json,sha256 FROM bda_document_snapshot WHERE document_id=? AND snapshot_id=?",id,sid);String body=(String)s.get("content_json");if(!DocxInspector.hash(body.getBytes(StandardCharsets.UTF_8)).equals(s.get("sha256")))throw new IllegalStateException("스냅샷 무결성 검증 실패");return body;}
    public String mappingSnapshotJson(String actor,String id,String snapshot){var node=json.readTree(snapshotJson(actor,id,snapshot));if(!node.has("mappingModel"))bad("이전 입력 스냅샷에는 매핑 정의 스냅샷이 없습니다.");return mappings.content(node.path("mappingModel").path("mappingSnapshotId").asString());}
    private Map<String,Object> snapshotRow(Map<String,Object> row){var result=new TreeMap<String,Object>();row.forEach((k,v)->result.put(k,v instanceof java.sql.Date||v instanceof java.sql.Timestamp?v.toString():v));if(result.get("project_id")==null&&"UNCLASSIFIED".equals(result.get("analysis_kind"))){result.remove("project_id");result.remove("analysis_kind");}return result;}
    private Map<String,Object> row(String sql,Object... args){return db.queryForList(sql,args).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"대상을 찾을 수 없습니다."));}
    public static String required(Map<String,String> f,String key,int max){String value=FoundationService.text(f.get(key),max,key);xmlText(value,key);return value;}
    public static String optional(Map<String,String> f,String key,int max){String x=f.getOrDefault(key,"").trim();if(x.length()>max)bad(key+" 입력값을 확인하세요.");xmlText(x,key);return x;}
    private static void xmlText(String value,String key){if(value.codePoints().anyMatch(c->!(c==9||c==10||c==13||(c>=32&&c<=0xd7ff)||(c>=0xe000&&c<=0xfffd)||(c>=0x10000&&c<=0x10ffff))))bad(key+"에 사용할 수 없는 XML 제어문자가 있습니다.");}
    public static long revision(Map<String,String> f){try {long n=Long.parseLong(f.getOrDefault("revision","0"));if(n<0)throw new NumberFormatException();return n;}catch(NumberFormatException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"개정 번호를 확인하세요.");}}
    public static int positive(Map<String,String> f,String key){try{int n=Integer.parseInt(f.getOrDefault(key,"1"));if(n<1||n>9999)throw new NumberFormatException();return n;}catch(NumberFormatException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"버전은 1~9999입니다.");}}
    public static boolean checked(Map<String,String> f,String key){return Set.of("on","true").contains(f.getOrDefault(key,"false"));}
    public static LocalDate date(Map<String,String> f,String key){try{String x=f.getOrDefault(key,"");return x.isBlank()?null:LocalDate.parse(x);}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"날짜 형식을 확인하세요.");}}
    private static void bounded(String value){if(value.getBytes(StandardCharsets.UTF_8).length>60000)bad("입력 스냅샷은 UTF-8 60,000바이트 이하입니다.");}
    private static void changed(int count){if(count!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 변경이 있습니다. 새로고침 후 다시 시도하세요.");}
    private static void bad(String message){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}

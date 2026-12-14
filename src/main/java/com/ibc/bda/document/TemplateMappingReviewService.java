package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;
import tools.jackson.databind.json.JsonMapper;

/** Explicit technical review only; never grants business approval or official release eligibility. */
@Service
public class TemplateMappingReviewService {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private static final List<String> FIELD_KEYS=List.of("field_definition_id","field_key","label","physical_source_path","read_adapter_id","selector_json","value_type","authority_type","authority_path","dimension_code");
    private final JdbcTemplate db; private final FoundationService permissions; private final TemplateCatalog templates;
    private final TemplateV071Inventory inventory; private final DocxInspector inspector; private final AutomationAudit audit; private final TemplateReviewAccess access;
    public TemplateMappingReviewService(JdbcTemplate db,FoundationService permissions,TemplateCatalog templates,TemplateV071Inventory inventory,DocxInspector inspector,AutomationAudit audit,TemplateReviewAccess access){this.db=db;this.permissions=permissions;this.templates=templates;this.inventory=inventory;this.inspector=inspector;this.audit=audit;this.access=access;}

    public Map<String,Object> model(String actor,String template,String tab,String q,String kind,int page,String occurrenceId){
        var t=template(actor,template,false,false); if(!Set.of("info","mapping","findings","versions").contains(tab))bad("TEMPLATE_TAB_INVALID");
        q=Objects.toString(q,"").strip();kind=Objects.toString(kind,"");if(q.length()>200||kind.length()>40)bad("TEMPLATE_FILTER_INVALID");
        var all=db.queryForList(tab.equals("findings")?"SELECT * FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=? ORDER BY story_part,xml_anchor,issue_id":"SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=? ORDER BY story_part,xml_anchor,occurrence_id",template,TemplateV071Inventory.VERSION);
        String query=q.toLowerCase(Locale.ROOT),filter=kind;
        var rows=all.stream().filter(r->filter.isEmpty()||filter.equals(r.get(tab.equals("findings")?"finding_classification":"syntax_kind"))).filter(r->query.isEmpty()||r.values().stream().anyMatch(v->str(v).toLowerCase(Locale.ROOT).contains(query))).toList();
        int pages=Math.max(1,(rows.size()+49)/50);page=Math.max(0,Math.min(page,pages-1));
        var catalogs=db.queryForList("SELECT catalog_revision_id,revision_no FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1");
        String catalog=catalogs.isEmpty()?"":str(catalogs.get(0).get("catalog_revision_id"));
        var fields=new ArrayList<Map<String,Object>>();
        if(!catalog.isEmpty())for(var entry:db.queryForList("SELECT snapshot_json,sha256 FROM bda_field_catalog_entry WHERE catalog_revision_id=? ORDER BY field_key",catalog)){
            String raw=str(entry.get("snapshot_json")); if(!hash(raw).equals(entry.get("sha256")))bad("FIELD_CATALOG_HASH_MISMATCH");fields.add(map(raw));
        }
        var selected=occurrenceId==null||occurrenceId.isBlank()?Map.<String,Object>of():occurrence(template,occurrenceId,false);
        var result=new LinkedHashMap<String,Object>();result.put("template",t);result.put("summary",t.get("scan_summary_json")==null?Map.of():map(str(t.get("scan_summary_json"))));
        result.put("tab",tab);result.put("q",q);result.put("kind",kind);result.put("page",page);result.put("pages",pages);result.put("total",rows.size());result.put("rows",rows.subList(page*50,Math.min(rows.size(),page*50+50)));
        result.put("selectedOccurrence",selected);result.put("fields",fields);result.put("catalogRevisionId",catalog);
        result.put("suggestedFieldIds",selectedSuggestions(t,template,selected,fields));
        result.put("compiles",db.queryForList("SELECT compile_id,compile_no,program_revision,compiler_version,source_hash,manifest_hash,word_hash,created_by,created_at FROM bda_word_program_compile WHERE template_id=? AND compiler_version=? ORDER BY compile_no DESC",template,TemplateV071SdtCompiler.VERSION));
        result.put("canWrite",canWrite(actor));result.put("canDownload",canDownload(actor));return result;
    }

    /**
     * Catalog fields that pass the same server verification as {@link #confirm} for each location.
     * This is a suggestion for the reviewer only; nothing is confirmed or stored.
     */
    public Map<String, List<String>> suggestions(String actor, String template) {
        var t = template(actor, template, false, false);
        var report = source(t);
        var fields = catalogFields();
        var result = new LinkedHashMap<String, List<String>>();
        for (var occurrence : report.occurrences()) {
            String occurrenceId = TemplateV071Inventory.digest(template + ":" + occurrence.id());
            result.put(occurrenceId, matchingFields(fields, occurrence));
        }
        return result;
    }

    private List<String> selectedSuggestions(Map<String, Object> t, String template, Map<String, Object> selected,
            List<Map<String, Object>> fields) {
        if (selected.isEmpty() || fields.isEmpty()) {
            return List.of();
        }
        try {
            var occurrence = sourceOccurrence(source(t), template, selected);
            return matchingFields(fields, occurrence);
        } catch (ResponseStatusException e) {
            return List.of();
        }
    }

    private List<Map<String, Object>> catalogFields() {
        var catalogs = db.queryForList("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1", String.class);
        if (catalogs.isEmpty()) {
            return List.of();
        }
        var fields = new ArrayList<Map<String, Object>>();
        for (String raw : db.queryForList("SELECT snapshot_json FROM bda_field_catalog_entry WHERE catalog_revision_id=? ORDER BY field_key", String.class, catalogs.get(0))) {
            fields.add(map(raw));
        }
        return fields;
    }

    private List<String> matchingFields(List<Map<String, Object>> fields, TemplateV071Inventory.Occurrence occurrence) {
        var marker = TemplateMarkerSyntax.parse(occurrence.raw());
        // A Korean alias marker carries no column, so only fields whose label names the same thing are suggested.
        // Repeat cells are already pinned to one column by the collection selector check in verify().
        boolean narrow = "ALIAS".equals(marker.mappingType()) && !"REPEAT_CELL".equals(occurrence.kind()) && TemplateSourceRules.fieldsForAlias(marker.mapping()).isEmpty();
        String alias = narrow ? labelKey(marker.mapping()) : "";
        var matches = new ArrayList<String>();
        var preferred = new ArrayList<String>();
        // Business default (2026-12-11): a date alias such as 분석개시일 prints the planned schedule date first.
        boolean dateAlias = alias.endsWith("일");
        for (var field : fields) {
            String label = labelKey(str(field.get("label")));
            String plannedLabel = dateAlias ? label.replace("예정", "") : label;
            boolean named = label.contains(alias) || alias.contains(label) || plannedLabel.contains(alias);
            if (!alias.isEmpty() && (label.isEmpty() || !named)) {
                continue;
            }
            try {
                verify(field, occurrence);
                String key = str(field.get("field_key"));
                boolean plannedDate = dateAlias && key.startsWith("schedule.") && key.endsWith(".planned");
                if (key.startsWith(PLAN_ORGANIZATION) || plannedDate) preferred.add(str(field.get("field_definition_id")));
                else matches.add(str(field.get("field_definition_id")));
            } catch (ResponseStatusException e) {
                // Not a verified source for this location; the reviewer can still search all fields.
            }
        }
        preferred.addAll(matches);
        return preferred;
    }

    /** A bare bda_organization column in a plan means the test facility first; other roles stay selectable. */
    private static final String PLAN_ORGANIZATION = "organization.test_facility.";

    private static String labelKey(String text) {
        String normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC);
        return normalized.replaceAll("[\\s_·()\\[\\]/.-]", "").toLowerCase(Locale.ROOT);
    }

    @Transactional public Map<String,Object> confirm(String actor,String template,Map<String,String> form){
        var t=template(actor,template,true,true);var o=occurrence(template,required(form,"occurrenceId",64),true);expect(o,revision(form));
        var report=source(t);var source=sourceOccurrence(report,template,o);String reason=required(form,"reason",300);
        var f=field(required(form,"catalogRevisionId",36),required(form,"fieldId",36));var verification=verify(f,source);
        String group=UUID.nameUUIDFromBytes(("G12:"+template+":"+o.get("occurrence_id")).getBytes(StandardCharsets.UTF_8)).toString();
        var before=new LinkedHashMap<String,Object>(o);var old=db.queryForList("SELECT * FROM bda_template_binding_group WHERE template_id=? AND binding_group_id=?",template,group);before.put("binding",old);
        String selector=str(f.get("selector_json")); if(selector.isBlank())selector="{}";
        String encoded=json(verification),entryHash=str(f.remove("_entry_hash")),catalog=required(form,"catalogRevisionId",36);
        if(old.isEmpty())db.update("INSERT INTO bda_template_binding_group(binding_group_id,template_id,binding_group_key,field_key,selector_json,read_adapter_id,format_id,scope_semantics,created_by,updated_by,field_definition_id,catalog_revision_id,catalog_entry_hash,verification_json,verification_hash,verified_by,verified_at_utc,review_reason) VALUES(?,?,?,?,?,?,'DEFAULT',?,?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP,?)",group,template,"G12."+o.get("occurrence_id"),f.get("field_key"),selector,f.get("read_adapter_id"),source.scope(),actor,actor,f.get("field_definition_id"),catalog,entryHash,encoded,hash(encoded),actor,reason);
        else db.update("UPDATE bda_template_binding_group SET field_key=?,selector_json=?,read_adapter_id=?,scope_semantics=?,field_definition_id=?,catalog_revision_id=?,catalog_entry_hash=?,verification_json=?,verification_hash=?,verified_by=?,verified_at_utc=CURRENT_TIMESTAMP,review_reason=?,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE template_id=? AND binding_group_id=?",f.get("field_key"),selector,f.get("read_adapter_id"),source.scope(),f.get("field_definition_id"),catalog,entryHash,encoded,hash(encoded),actor,reason,actor,template,group);
        db.update("UPDATE bda_template_marker_occurrence SET binding_group_id=?,status='CONFIRMED',semantic_confirmed=TRUE,safety_code='',change_reason=?,row_revision=row_revision+1 WHERE template_id=? AND occurrence_id=? AND row_revision=?",group,reason,template,o.get("occurrence_id"),revision(form));
        touch(template);audit.record(actor,"TEMPLATE_MAPPING_CONFIRM",template,null,null,null,null,before,Map.of("occurrenceId",o.get("occurrence_id"),"bindingGroupId",group,"fieldId",f.get("field_definition_id"),"catalogRevisionId",catalog,"verification",verification,"technicalOnly",true),reason,List.of());
        return Map.of("saved",true,"revision",revision(form)+1,"technicalOnly",true);
    }

    @Transactional public Map<String,Object> classify(String actor,String template,Map<String,String> form){
        var t=template(actor,template,true,true);String id=required(form,"findingId",36),classification=required(form,"classification",24);
        if(!Set.of("REVIEW_REQUIRED","MAPPING_REQUIRED","INPUT_REQUIRED","AUTHOR_NOTE").contains(classification))bad("BUSINESS_APPROVAL_REQUIRED: 고정 문구 승인·해결은 업무 검토 절차가 필요합니다.");
        var rows=db.queryForList("SELECT * FROM bda_template_mapping_issue WHERE template_id=? AND issue_id=? AND detector_version=? FOR UPDATE",template,id,TemplateV071Inventory.VERSION);if(rows.size()!=1)notFound();var before=rows.get(0);expect(before,revision(form));
        if(!Objects.equals(before.get("source_hash"),t.get("sha256")))bad("TEMPLATE_SOURCE_HASH_MISMATCH");
        var report=source(t);if(report.findings().stream().noneMatch(f->Objects.equals(f.fingerprint(),before.get("fingerprint"))))bad("TEMPLATE_FINDING_CHANGED");
        String reason=required(form,"reason",300),evidence=required(form,"evidence",1000);
        db.update("UPDATE bda_template_mapping_issue SET finding_classification=?,state='REVIEW_REQUIRED',resolution=?,review_reason=?,review_evidence=?,reviewed_by=?,reviewed_at=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE template_id=? AND issue_id=? AND row_revision=?",classification,evidence,reason,evidence,actor,template,id,revision(form));
        touch(template);audit.record(actor,"TEMPLATE_FINDING_CLASSIFY",template,null,null,null,null,before,Map.of("findingId",id,"classification",classification,"evidence",evidence,"technicalOnly",true),reason,List.of());return Map.of("saved",true,"revision",revision(form)+1);
    }

    @Transactional public Map<String,Object> compile(String actor,String template,long revision,String reason){
        var t=template(actor,template,true,true);expect(t,revision);reason=text(reason,300,"reason");var report=source(t);
        var bindings=new LinkedHashMap<String,TemplateV071SdtCompiler.Binding>();var definition=new ArrayList<Map<String,Object>>();var identities=new HashMap<String,String>();var pinnedBindings=new HashMap<String,Map<String,Object>>();
        for(var o:report.occurrences())if("P1".equals(o.scope())){
            String id=TemplateV071Inventory.digest(template+":"+o.id());var row=occurrence(template,id,false);
            if(!"CONFIRMED".equals(row.get("status"))||!Boolean.TRUE.equals(row.get("semantic_confirmed"))||row.get("binding_group_id")==null)bad("TEMPLATE_MAPPING_REVIEW_REQUIRED");
            sourceOccurrence(report,template,row);var g=db.queryForMap("SELECT * FROM bda_template_binding_group WHERE template_id=? AND binding_group_id=?",template,row.get("binding_group_id"));
            String raw=str(g.get("verification_json"));if(raw.isEmpty()||!hash(raw).equals(g.get("verification_hash")))bad("TEMPLATE_BINDING_HASH_MISMATCH");
            var f=field(str(g.get("catalog_revision_id")),str(g.get("field_definition_id")));if(!Objects.equals(g.get("catalog_entry_hash"),f.get("_entry_hash")))bad("FIELD_CATALOG_HASH_MISMATCH");
            var verified=verify(f,o);if(!json(verified).equals(raw))bad("TEMPLATE_SOURCE_ADAPTER_CHANGED");
            if(!Objects.equals(g.get("field_key"),f.get("field_key"))||!Objects.equals(g.get("selector_json"),f.get("selector_json"))||!Objects.equals(g.get("read_adapter_id"),f.get("read_adapter_id")))bad("TEMPLATE_BINDING_CHANGED");
            bindings.put(o.id(),new TemplateV071SdtCompiler.Binding(str(f.get("field_definition_id")),str(g.get("catalog_revision_id")),str(f.get("label")),str(g.get("selector_json")),str(f.get("read_adapter_id")),true));
            identities.put(o.id(),id);definition.add(new TreeMap<>(Map.of("occurrenceId",id,"revision",row.get("row_revision"),"fingerprint",o.fingerprint(),"binding",new TreeMap<>(g))));
            var pin=new TreeMap<String,Object>(verified);pin.put("bindingGroupId",g.get("binding_group_id"));pin.put("catalogEntryHash",g.get("catalog_entry_hash"));pin.put("formatId",g.get("format_id"));pin.put("state","CONFIRMED");pin.put("scope",o.scope());pin.put("mappingRevision",row.get("row_revision"));pin.put("bindingRevision",g.get("row_revision"));pinnedBindings.put(o.id(),pin);
        }
        var findingStates=db.queryForList("SELECT issue_id,row_revision,finding_classification,state,source_hash,review_reason,review_evidence FROM bda_template_mapping_issue WHERE template_id=? ORDER BY issue_id",template);
        String definitionHash=hash(json(new TreeMap<>(Map.of("sourceHash",report.sourceHash(),"templateRevision",revision,"bindings",definition,"findings",findingStates))));
        var existing=db.queryForList("SELECT compile_id,compile_no,manifest_hash,word_hash FROM bda_word_program_compile WHERE template_id=? AND definition_hash=? AND compiler_version=?",template,definitionHash,TemplateV071SdtCompiler.VERSION);if(!existing.isEmpty()){verifiedCompile(template,str(existing.get(0).get("compile_id")));return existing.get(0);}
        var compiled=new TemplateV071SdtCompiler(inspector,inventory).compile(templates.original(template),bindings);
        var manifest=new TreeMap<String,Object>(compiled.manifest());manifest.put("templateId",template);manifest.put("templateRowRevision",revision);manifest.put("definitionHash",definitionHash);manifest.put("mappingScope","P1");manifest.put("businessApproved",false);
        @SuppressWarnings("unchecked")var originalRows=(List<Map<String,Object>>)manifest.get("bindings");var manifestRows=new ArrayList<Map<String,Object>>();
        for(var row:originalRows){var copy=new TreeMap<String,Object>(row);String sourceId=str(row.get("occurrenceId"));copy.putAll(pinnedBindings.get(sourceId));copy.put("persistedOccurrenceId",identities.get(sourceId));manifestRows.add(copy);}manifest.put("bindings",manifestRows);
        String content=json(manifest),manifestHash=hash(content),wordHash=DocxInspector.hash(compiled.content()),id=FoundationService.id(),object=FoundationService.id();
        int number=db.queryForObject("SELECT COALESCE(MAX(compile_no),0)+1 FROM bda_word_program_compile WHERE template_id=?",Integer.class,template);
        String change=audit.record(actor,"TEMPLATE_SDT_COMPILE",template,null,null,null,null,Map.of("revision",revision),Map.of("compileId",id,"definitionHash",definitionHash,"manifestHash",manifestHash,"wordHash",wordHash,"bindingCount",bindings.size(),"outputMode","TEST_ONLY"),reason,List.of());
        db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",object,compiled.content(),wordHash,compiled.content().length);
        db.update("INSERT INTO bda_word_program_compile(compile_id,template_id,compile_no,program_revision,compiler_version,definition_hash,source_hash,manifest_json,manifest_hash,word_object_id,word_hash,change_id,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",id,template,number,revision,TemplateV071SdtCompiler.VERSION,definitionHash,report.sourceHash(),content,manifestHash,object,wordHash,change,actor);
        return Map.of("compile_id",id,"compile_no",number,"manifest_hash",manifestHash,"word_hash",wordHash,"outputMode","TEST_ONLY");
    }

    @Transactional public Map<String,Object> download(String actor,String template,String compileId,boolean manifest){
        access.requireOriginalDownload(actor);template(actor,template,false,false);var row=verifiedCompile(template,compileId);var data=map(str(row.get("manifest_json")));
        audit.record(actor,"TEMPLATE_COMPILE_DOWNLOAD",template,null,null,null,null,Map.of(),Map.of("compileId",compileId,"manifest",manifest,"sha256",manifest?row.get("manifest_hash"):row.get("word_hash")),"시험용 작업본 다운로드",List.of());
        return Map.of("content",manifest?str(row.get("manifest_json")).getBytes(StandardCharsets.UTF_8):(byte[])row.get("content"),"filename",manifest?"sdt-manifest.json":"template-compiled-TEST_ONLY.docx","mime",manifest?"application/json":"application/vnd.openxmlformats-officedocument.wordprocessingml.document","state",data.get("outputMode"));
    }
    /** A verified TEST_ONLY working copy and its manifest, for the test render only. */
    public record CompiledCopy(byte[] content,Map<String,Object> manifest){}
    public CompiledCopy compiled(String actor,String template,String compileId){
        template(actor,template,false,false);
        var row=verifiedCompile(template,compileId);
        return new CompiledCopy((byte[])row.get("content"),map(str(row.get("manifest_json"))));
    }
    /**
     * The newest verified working copy of a document's template, for the author's preview.
     * The caller has already checked the author's document permission; template-admin rights are not required here.
     */
    CompiledCopy latestForDocument(String template){
        var ids=db.queryForList("SELECT compile_id FROM bda_word_program_compile WHERE template_id=? AND compiler_version=? ORDER BY compile_no DESC LIMIT 1",String.class,template,TemplateV071SdtCompiler.VERSION);
        if(ids.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"TEMPLATE_NOT_COMPILED: 양식 매핑 확정 후 작업본을 컴파일해야 미리보기를 만들 수 있습니다.");
        var row=verifiedCompile(template,ids.get(0));
        var manifest=new LinkedHashMap<String,Object>(map(str(row.get("manifest_json"))));
        manifest.put("compileId",ids.get(0));
        return new CompiledCopy((byte[])row.get("content"),manifest);
    }
    /** A verified working copy pinned by its id (G4-a approval uses the compile recorded when review was requested). */
    CompiledCopy compiledForDocument(String template,String compileId){
        var row=verifiedCompile(template,compileId);
        var manifest=new LinkedHashMap<String,Object>(map(str(row.get("manifest_json"))));
        manifest.put("compileId",compileId);
        return new CompiledCopy((byte[])row.get("content"),manifest);
    }
    private Map<String,Object> verifiedCompile(String template,String id){
        var rows=db.queryForList("SELECT c.*,s.content,s.sha256 storage_hash FROM bda_word_program_compile c JOIN bda_storage_object s ON s.object_id=c.word_object_id WHERE c.template_id=? AND c.compile_id=? AND c.compiler_version=?",template,id,TemplateV071SdtCompiler.VERSION);if(rows.size()!=1)notFound();var r=rows.get(0);
        if(!hash(str(r.get("manifest_json"))).equals(r.get("manifest_hash"))||!DocxInspector.hash((byte[])r.get("content")).equals(r.get("word_hash"))||!Objects.equals(r.get("word_hash"),r.get("storage_hash")))bad("TEMPLATE_COMPILE_HASH_MISMATCH");
        var m=map(str(r.get("manifest_json")));if(!Objects.equals(m.get("sourceHash"),r.get("source_hash"))||!Objects.equals(m.get("compiledHash"),r.get("word_hash"))||!Objects.equals(m.get("templateId"),template)||!Boolean.FALSE.equals(m.get("officialReleaseAllowed")))bad("TEMPLATE_MANIFEST_INVALID");return r;
    }
    private Map<String,Object> field(String catalog,String field){
        var revisions=db.queryForList("SELECT content_json,sha256 FROM bda_field_catalog_revision WHERE catalog_revision_id=?",catalog);if(revisions.size()!=1)bad("FIELD_CATALOG_NOT_FOUND");var c=revisions.get(0);if(!hash(str(c.get("content_json"))).equals(c.get("sha256")))bad("FIELD_CATALOG_HASH_MISMATCH");
        var entries=db.queryForList("SELECT snapshot_json,sha256 FROM bda_field_catalog_entry WHERE catalog_revision_id=? AND field_definition_id=?",catalog,field);if(entries.size()!=1)bad("FIELD_NOT_REGISTERED");var e=entries.get(0);String raw=str(e.get("snapshot_json"));if(!hash(raw).equals(e.get("sha256")))bad("FIELD_CATALOG_HASH_MISMATCH");var f=map(raw);
        var current=db.queryForList("SELECT * FROM bda_field_definition WHERE field_definition_id=?",field);if(current.size()!=1)bad("FIELD_NOT_REGISTERED");for(String k:FIELD_KEYS)if(!Objects.equals(f.get(k),current.get(0).get(k)))bad("FIELD_CATALOG_STALE");
        if(!field.equals(f.get("field_definition_id")))bad("FIELD_CATALOG_HASH_MISMATCH");f.put("_entry_hash",e.get("sha256"));return f;
    }

    private Map<String,Object> verify(Map<String,Object> f,TemplateV071Inventory.Occurrence occurrence){
        String path=str(f.get("physical_source_path")),adapter=str(f.get("read_adapter_id")),key=str(f.get("field_key"));if(path.isBlank()||adapter.isBlank())bad("FEATURE_MISSING: 검증된 원천 어댑터가 없습니다.");
        var selector=map(str(f.get("selector_json")).isBlank()?"{}":str(f.get("selector_json")));String actualPath=path;
        switch(adapter){
            case "STRING" -> {if(!Set.of("bda_project.study_no","bda_project.analyte_name","bda_project.test_product_name","bda_project.reference_product_name").contains(path)||!key.equals(path.substring(4))||!selector.isEmpty())bad("SOURCE_ADAPTER_UNVERIFIED");}
            case "PERSON_NAME" -> {String role=str(selector.get("role_code"));if(!path.equals("users.user_name")||!Set.of("ANALYSIS_DIRECTOR","OPERATION_DIRECTOR","ANALYST","QC_OFFICER","QA_OFFICER").contains(role)||selector.size()!=1)bad("PERSON_SELECTOR_INVALID");
                Map<String,String> expected=Map.of("person.analysis_lead","ANALYSIS_DIRECTOR","person.operations_lead","OPERATION_DIRECTOR","person.analyst","ANALYST","person.qc_officer","QC_OFFICER","person.qa_officer","QA_OFFICER");if(!role.equals(expected.get(key)))bad("PERSON_SELECTOR_INVALID");fk("bda_project_user_assignment","user_id","users","user_id");fk("bda_project_user_assignment","project_id","bda_project","project_id");}
            case "ORGANIZATION_NAME_KO","ORGANIZATION_NAME_EN" -> {String role=str(selector.get("role"));String suffix=adapter.endsWith("_EN")?"name_en":"name_ko";if(!Set.of("TEST_FACILITY","SPONSOR","REFERENCE_MANUFACTURER").contains(role)||selector.size()!=1||!path.equals("bda_organization."+suffix))bad("ORGANIZATION_SELECTOR_INVALID");String prefix=role.equals("TEST_FACILITY")?"organization.test_facility.":role.equals("SPONSOR")?"organization.sponsor.":"organization.reference_drug_manufacturer.";if(!key.equals(prefix+suffix))bad("ORGANIZATION_SELECTOR_INVALID");fk("bda_project_organization_use","organization_id","bda_organization","organization_id");}
            case "DATE_YYYY_MM_DD" -> {String event=str(selector.get("schedule_code"));if(!Set.of("ANALYSIS_START","ANALYSIS_END","EXPERIMENT_START","EXPERIMENT_END").contains(event)||selector.size()!=1||!Set.of("bda_project_schedule.planned_date","bda_project_schedule.actual_date").contains(path)||!key.equals("schedule."+event+"."+(path.endsWith("planned_date")?"planned":"actual")))bad("SCHEDULE_SELECTOR_INVALID");fk("bda_project_schedule","project_id","bda_project","project_id");}
            case "RICH_TEXT_SNAPSHOT" -> {if(!path.equals("bda_document_field_value.value_text")||!key.equals(selector.get("field_key"))||selector.size()!=1||!"RICH_TEXT_BLOCK".equals(f.get("value_type")))bad("RICH_TEXT_SELECTOR_INVALID");actualPath="bda_study_field.resolved_text";fk("bda_study_field","document_id","bda_study_document","document_id");}
            case "COLLECTION_ITEM" -> {String role=str(selector.get("role")),output=str(selector.get("output_key"));if(!CollectionTableSpec.ROLES.contains(role)||!CollectionTableSpec.keys(role).contains(output)||selector.size()!=2||!key.equals(CollectionTableSpec.field(role,output))||!path.equals("bda_study_resource_use.content_json")||!"REPEAT_CELL".equals(occurrence.kind())||!CollectionTableSpec.collection(role).equals(occurrence.collectionKey())||occurrence.cellIndex()!=CollectionTableSpec.keys(role).indexOf(output))bad("COLLECTION_SELECTOR_INVALID");fk("bda_study_resource_use","study_id","bda_study_resource_set","study_id");}
            case "PROJECT_CODE_LABEL" -> {String group=str(selector.get("group_code")),code=str(selector.get("code_value"));var roleKeys=Map.of("role.analysis_director.label","ANALYSIS_DIRECTOR","role.operation_director.label","OPERATION_DIRECTOR","role.analyst.label","ANALYST");boolean valid=group.equals("PROJECT_PERSONNEL_ROLE")?code.equals(roleKeys.get(key)):group.equals("PROJECT_SCHEDULE_TYPE")&&Set.of("ANALYSIS_START","EXPERIMENT_START","EXPERIMENT_END","ANALYSIS_END").contains(code)&&key.equals("schedule."+code+".label");if(!path.equals("system_codes.code_name")||selector.size()!=2||!valid)bad("CODE_SELECTOR_INVALID");}
            default -> {
                var reviewed=sourceRule(key,adapter,path,selector);
                actualPath=reviewed.storagePath();
            }
        }
        var rule=TemplateSourceRules.rule(key).filter(r->r.adapter().equals(adapter));
        String requiredType=rule.map(TemplateSourceRules.Rule::valueType).orElse(adapter.equals("DATE_YYYY_MM_DD")?"DATE":adapter.equals("RICH_TEXT_SNAPSHOT")?"RICH_TEXT_BLOCK":"TEXT");
        if(!requiredType.equals(f.get("value_type")))bad("SOURCE_VALUE_TYPE_MISMATCH");
        column(actualPath,rule.map(TemplateSourceRules.Rule::storageKind).orElse(adapter.equals("DATE_YYYY_MM_DD")?"DATE":"TEXT"));
        var marker=TemplateMarkerSyntax.parse(occurrence.raw());if(!marker.valid()||!occurrence.safetyCode().isBlank())bad("TEMPLATE_MARKER_UNSAFE");
        aliasAllowed(key,rule,marker);
        if("COLUMN".equals(marker.mappingType())&&!marker.sourceColumn().equals(path))bad("SOURCE_COLUMN_MISMATCH");
        if("REFERENCE".equals(marker.mappingType())){if(!marker.displayColumn().equals(path))bad("DISPLAY_COLUMN_MISMATCH");column(marker.sourceColumn(),"TEXT");String[] from=marker.sourceColumn().split("\\."),to=path.split("\\.");fk(from[0],from[1],to[0],to[1]);}
        if(!"REPEAT_CELL".equals(occurrence.kind())&&"COLLECTION_ITEM".equals(adapter))bad("COLLECTION_SELECTOR_INVALID");
        // A repeat table cell takes one value per collection row, so a single scalar field can never fill it.
        if("REPEAT_CELL".equals(occurrence.kind())&&!"COLLECTION_ITEM".equals(adapter))bad("COLLECTION_SELECTOR_INVALID");
        return new TreeMap<>(Map.of("verificationVersion","G12_SCHEMA_ADAPTER_1","sourceColumn",marker.sourceColumn(),"displayColumn",path,"physicalStorageColumn",actualPath,"fieldId",f.get("field_definition_id"),"fieldKey",key,"readAdapterId",adapter,"selector",new TreeMap<>(selector),"cardinalityPolicy",adapter.equals("COLLECTION_ITEM")?"ORDERED_COLLECTION":"SINGLE_REQUIRED_AT_RESOLVE","technicalOnly",true));
    }
    /** Reviewed bindings for adapters beyond the generic set: metadata must equal the rule exactly. */
    private TemplateSourceRules.Rule sourceRule(String key,String adapter,String path,Map<String,Object> selector){
        var rule=TemplateSourceRules.rule(key).filter(r->r.adapter().equals(adapter)).orElse(null);
        if(rule==null)bad("FEATURE_MISSING: 원천 어댑터 검증 기능이 필요합니다.");
        if(!rule.physicalPath().equals(path)||!rule.selector().equals(selector))bad("SOURCE_RULE_MISMATCH");
        var link=rule.link();
        if(link!=null)fk(link.fromTable(),link.fromColumn(),link.toTable(),link.toColumn());
        return rule;
    }
    /** A Korean alias marker claimed by a reviewed rule may only be bound to that rule's field. */
    private static void aliasAllowed(String key,Optional<TemplateSourceRules.Rule> rule,TemplateMarkerSyntax.Marker marker){
        boolean alias="ALIAS".equals(marker.mappingType());
        if(rule.isPresent()&&rule.get().markerAliases().isEmpty()!=!alias)bad("TEMPLATE_ALIAS_MISMATCH");
        if(rule.isPresent()&&alias&&!rule.get().markerAliases().contains(marker.mapping()))bad("TEMPLATE_ALIAS_MISMATCH");
        var claimed=alias?TemplateSourceRules.fieldsForAlias(marker.mapping()):Set.<String>of();
        if(!claimed.isEmpty()&&!claimed.contains(key))bad("TEMPLATE_ALIAS_MISMATCH");
    }
    private void column(String path,String kind){String[] bits=path.split("\\.",-1);if(bits.length!=2||!bits[0].matches("[a-z][a-z0-9_]*")||!bits[1].matches("[a-z][a-z0-9_]*"))bad("SOURCE_COLUMN_INVALID");Integer type=db.execute((ConnectionCallback<Integer>)c->{try(var r=c.getMetaData().getColumns(c.getCatalog(),c.getSchema(),bits[0],bits[1])){while(r.next())if(bits[0].equalsIgnoreCase(r.getString("TABLE_NAME"))&&bits[1].equalsIgnoreCase(r.getString("COLUMN_NAME"))&&sameNamespace(c.getSchema(),r.getString("TABLE_SCHEM"))&&sameNamespace(c.getCatalog(),r.getString("TABLE_CAT")))return r.getInt("DATA_TYPE");}return null;});if(type==null)bad("SOURCE_COLUMN_NOT_FOUND");var numbers=Set.of(Types.INTEGER,Types.BIGINT,Types.SMALLINT,Types.TINYINT,Types.DECIMAL,Types.NUMERIC);if(kind.equals("DATE")?type!=Types.DATE:kind.equals("NUMBER")?!numbers.contains(type):!Set.of(Types.CHAR,Types.VARCHAR,Types.LONGVARCHAR,Types.NCHAR,Types.NVARCHAR,Types.LONGNVARCHAR,Types.CLOB,Types.NCLOB).contains(type))bad("SOURCE_JDBC_TYPE_MISMATCH");}
    private void fk(String table,String column,String target,String targetColumn){Boolean ok=db.execute((ConnectionCallback<Boolean>)c->{try(var r=c.getMetaData().getImportedKeys(c.getCatalog(),c.getSchema(),table)){while(r.next())if(column.equalsIgnoreCase(r.getString("FKCOLUMN_NAME"))&&table.equalsIgnoreCase(r.getString("FKTABLE_NAME"))&&target.equalsIgnoreCase(r.getString("PKTABLE_NAME"))&&targetColumn.equalsIgnoreCase(r.getString("PKCOLUMN_NAME"))&&sameNamespace(c.getCatalog(),r.getString("PKTABLE_CAT"))&&sameNamespace(c.getSchema(),r.getString("PKTABLE_SCHEM")))return true;}return false;});if(!Boolean.TRUE.equals(ok))bad("SOURCE_RELATION_NOT_FOUND");}
    private static boolean sameNamespace(String expected,String actual){return expected==null||expected.equalsIgnoreCase(actual);}
    private TemplateV071Inventory.Report source(Map<String,Object> t){byte[] bytes=templates.original(str(t.get("template_id")));if(!DocxInspector.hash(bytes).equals(t.get("sha256")))bad("TEMPLATE_SOURCE_HASH_MISMATCH");return inventory.inspect(bytes);}
    private TemplateV071Inventory.Occurrence sourceOccurrence(TemplateV071Inventory.Report report,String template,Map<String,Object> row){var found=report.occurrences().stream().filter(o->TemplateV071Inventory.digest(template+":"+o.id()).equals(row.get("occurrence_id"))).findFirst();if(found.isEmpty())bad("TEMPLATE_SOURCE_OCCURRENCE_CHANGED");var o=found.orElseThrow();if(!Objects.equals(row.get("source_hash"),report.sourceHash())||!Objects.equals(row.get("detector_version"),report.detectorVersion())||!Objects.equals(row.get("occurrence_fingerprint"),o.fingerprint())||!Objects.equals(row.get("raw_marker"),o.raw()))bad("TEMPLATE_SOURCE_OCCURRENCE_CHANGED");return o;}
    private Map<String,Object> template(String actor,String id,boolean write,boolean lock){if(write)access.requireWrite(actor);else access.requireRead(actor);var rows=db.queryForList("SELECT * FROM bda_document_template WHERE template_id=? AND contract_version=?"+(lock?" FOR UPDATE":""),id,TemplateV071Service.CONTRACT);if(rows.size()!=1)notFound();var t=rows.get(0);if(write&&(!"DRAFT".equals(t.get("status"))||!"DRAFT".equals(t.get("mapping_approval_state"))||!"CLEARED".equals(t.get("inspection_status"))||"RETIRED".equals(t.get("lifecycle_state"))))bad("TEMPLATE_APPROVAL_READ_ONLY");return t;}
    private Map<String,Object> occurrence(String template,String id,boolean lock){var rows=db.queryForList("SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND occurrence_id=? AND detector_version=?"+(lock?" FOR UPDATE":""),template,id,TemplateV071Inventory.VERSION);if(rows.size()!=1)notFound();return rows.get(0);}
    private void touch(String template){db.update("UPDATE bda_document_template SET row_revision=row_revision+1,official_release_allowed=FALSE WHERE template_id=?",template);}
    private boolean canWrite(String actor){try{permissions.require(actor,"document-templates","WRITE");return true;}catch(ResponseStatusException e){if(e.getStatusCode().value()==403)return false;throw e;}}
    private boolean canDownload(String actor){try{access.requireOriginalDownload(actor);return true;}catch(ResponseStatusException e){if(e.getStatusCode().value()==403)return false;throw e;}}
    private static void expect(Map<String,Object> row,long revision){if(((Number)row.get("row_revision")).longValue()!=revision)throw new ResponseStatusException(HttpStatus.CONFLICT,"TEMPLATE_MAPPING_VERSION_CONFLICT: 다른 사용자가 수정했습니다. 입력을 유지한 채 최신 상태를 확인하세요.");}
    private static long revision(Map<String,String> f){try{long n=Long.parseLong(f.getOrDefault("revision",""));if(n<0)throw new NumberFormatException();return n;}catch(NumberFormatException e){bad("REVISION_REQUIRED");return -1;}}
    private static String required(Map<String,String> f,String name,int max){return text(f.get(name),max,name);}
    private static String text(String s,int max,String name){s=Objects.toString(s,"").strip();if(s.isBlank()||s.length()>max)bad("INVALID_INPUT: "+name+" 값을 확인하세요.");return s;}
    private static String str(Object v){return Objects.toString(v,"");}
    private static String json(Object v){return JSON.writeValueAsString(v);}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(String text){try{return new LinkedHashMap<>(JSON.readValue(text,Map.class));}catch(RuntimeException e){bad("METADATA_JSON_INVALID");return Map.of();}}
    private static String hash(String raw){return DocxInspector.hash(raw.getBytes(StandardCharsets.UTF_8));}
    private static void notFound(){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"TEMPLATE_REVIEW_TARGET_NOT_FOUND");}
    private static void bad(String code){throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,TemplateReviewMessages.reason(code));}
}

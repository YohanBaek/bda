package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;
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
        final String query=q,filter=kind;final int requestedPage=page;
        return schemaScope(()->modelWithin(actor,template,tab,query,filter,requestedPage,occurrenceId));
    }
    private Map<String,Object> modelWithin(String actor,String template,String tab,String q,String kind,int page,String occurrenceId){
        var t=template(actor,template,false,false); if(!Set.of("info","mapping","findings","versions").contains(tab))bad("TEMPLATE_TAB_INVALID");
        q=Objects.toString(q,"").strip();kind=Objects.toString(kind,"");if(q.length()>200||kind.length()>40)bad("TEMPLATE_FILTER_INVALID");
        boolean mapping=tab.equals("mapping"),findings=tab.equals("findings");
        String table=findings?"bda_template_mapping_issue":"bda_template_marker_occurrence";
        String where=" WHERE template_id=? AND detector_version=?";
        var params=new ArrayList<Object>(List.of(template,TemplateV071Inventory.VERSION));
        if(findings)where+=TemplateV071Inventory.FINDING_FILTER;
        if(!kind.isEmpty()){where+=" AND "+(findings?"finding_classification":"syntax_kind")+"=?";params.add(kind);}
        if(!q.isEmpty()){
            String term="%"+q.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            where+=" AND (LOWER(story_part) LIKE LOWER(?) ESCAPE '!' OR LOWER(xml_anchor) LIKE LOWER(?) ESCAPE '!' OR LOWER("+(findings?"masked_preview":"raw_marker")+") LIKE LOWER(?) ESCAPE '!')";
            params.addAll(List.of(term,term,term));
        }
        final String query=q.toLowerCase(Locale.ROOT),filter=kind;
        var allGroups=mapping?TemplateMarkerGroups.groups(template,mappingRows(template,false)):List.<TemplateMarkerGroups.Group>of();
        var groups=allGroups.stream()
            .filter(g->filter.isEmpty()||filter.equals(g.members().get(0).get("syntax_kind")))
            .filter(g->query.isEmpty()||g.members().stream().anyMatch(r->List.of("story_part","xml_anchor","raw_marker","section_key").stream().anyMatch(k->str(r.get(k)).toLowerCase(Locale.ROOT).contains(query)))).toList();
        int total=mapping?groups.size():findings?db.queryForObject("SELECT COUNT(*) FROM "+table+where,Integer.class,params.toArray()):0;
        int pages=Math.max(1,(total+49)/50);page=Math.max(0,Math.min(page,pages-1));
        params.add(page*50);
        var rows=mapping?groups.stream().skip(page*50L).limit(50).map(TemplateMarkerGroups.Group::view).toList():findings?db.queryForList("SELECT * FROM "+table+where+" ORDER BY story_part,xml_anchor,issue_id LIMIT 50 OFFSET ?",params.toArray()):List.<Map<String,Object>>of();
        var catalogs=db.queryForList("SELECT catalog_revision_id,revision_no FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1");
        String catalog=catalogs.isEmpty()?"":str(catalogs.get(0).get("catalog_revision_id"));
        var fields=new ArrayList<Map<String,Object>>();
        if(mapping&&!catalog.isEmpty()&&occurrenceId!=null&&!occurrenceId.isBlank())for(var entry:db.queryForList("SELECT snapshot_json,sha256 FROM bda_field_catalog_entry WHERE catalog_revision_id=? ORDER BY field_key",catalog)){
            String raw=str(entry.get("snapshot_json")); if(!hash(raw).equals(entry.get("sha256")))bad("FIELD_CATALOG_HASH_MISMATCH");var field=map(raw);
            if(!str(field.get("physical_source_path")).isBlank()&&!str(field.get("read_adapter_id")).isBlank())fields.add(field);
        }
        var selected=!mapping||occurrenceId==null||occurrenceId.isBlank()?Map.<String,Object>of():mappingOccurrence(template,occurrenceId);
        var selectedGroup=selected.isEmpty()?null:allGroups.stream().filter(g->g.members().stream().anyMatch(r->occurrenceId.equals(r.get("occurrence_id")))).findFirst().orElseThrow();
        if(selectedGroup!=null&&!selectedGroup.conflict()&&!selectedGroup.savedBinding().isEmpty())selected.put("field_definition_id",selectedGroup.savedBinding().get("field_definition_id"));
        var suggestions = selectedSuggestions(t, template, selected, fields);
        var groupView=selectedGroup==null?Map.<String,Object>of():selectedGroup.view();
        if(selectedGroup!=null)groupView.put("members",selectedGroup.members().stream().map(r->{var copy=new LinkedHashMap<String,Object>(r);copy.remove("_binding");copy.put("mapping_confirmed",TemplateMarkerGroups.confirmed(r));return copy;}).toList());
        var summary=new LinkedHashMap<String,Object>(t.get("scan_summary_json")==null?Map.of():map(str(t.get("scan_summary_json"))));summary.put("nonmarkerCandidates",0);summary.put("findingPolicy",TemplateV071Inventory.FINDING_POLICY);summary.put("formalReviewFindings",db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.FINDING_FILTER,Integer.class,template,TemplateV071Inventory.VERSION));
        var counts=db.queryForMap("SELECT COUNT(*) total,COUNT(DISTINCT raw_marker) tokens FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.OCCURRENCE_FILTER,template,TemplateV071Inventory.VERSION);summary.put("formalOccurrences",counts.get("total"));summary.put("uniqueTokens",counts.get("tokens"));
        var result=new LinkedHashMap<String,Object>();result.put("template",t);result.put("summary",summary);
        result.put("tab",tab);result.put("q",q);result.put("kind",kind);result.put("page",page);result.put("pages",pages);result.put("total",total);result.put("rows",rows);
        result.put("selectedOccurrence",selected);result.put("fields",fields);result.put("catalogRevisionId",catalog);
        result.put("selectedGroup",groupView);result.put("positionTotal",groups.stream().mapToInt(g->g.members().size()).sum());
        result.put("suggestedFieldIds",suggestions);
        if (!fields.isEmpty()) addSourceChoices(result, selected, selectedGroup, fields, suggestions);
        var compiles = tab.equals("versions") ? db.queryForList("""
                SELECT compile_id,compile_no,program_revision,compiler_version,source_hash,manifest_hash,word_hash,created_by,created_at
                FROM bda_word_program_compile WHERE template_id=? AND compiler_version IN (?,?,?) ORDER BY compile_no DESC LIMIT 20
                """, template, TemplateV071SdtCompiler.VERSION, TemplateV071SdtCompiler.LEGACY_VERSION, TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION) : List.<Map<String,Object>>of();
        compiles.forEach(copy -> copy.put("followup_preview", TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION.equals(copy.get("compiler_version"))));
        result.put("compiles", compiles);
        if (tab.equals("versions")) {
            var candidates = Boolean.TRUE.equals(summary.get("phaseScopeLocated")) ? followupPreviewCandidates(template) : List.<Map<String,Object>>of();
            result.put("followupPreviewTotal", candidates.size());
            result.put("followupPreviewConfirmed", candidates.stream().filter(TemplateMappingReviewService::hasConfirmedBinding).count());
        }
        result.put("canWrite",canWrite(actor));result.put("canDownload",canDownload(actor));return result;
    }

    private void addSourceChoices(Map<String,Object> model, Map<String,Object> selected, TemplateMarkerGroups.Group group,
            List<Map<String,Object>> fields, List<String> suggestions) {
        var names = new HashMap<String,StringJoiner>();
        for (var row : db.queryForList("SELECT alias_path,field_definition_id FROM bda_field_alias WHERE state='ACTIVE' ORDER BY alias_path")) {
            names.computeIfAbsent(str(row.get("field_definition_id")), key -> new StringJoiner(" ")).add(str(row.get("alias_path")));
        }
        var marker = TemplateMarkerSyntax.parse(str(selected.get("raw_marker")));
        var choices = fields.stream().map(f -> TemplateSourcePicker.field(f, selector(f), marker, str(names.get(str(f.get("field_definition_id"))))))
                .sorted(Comparator.comparing((TemplateSourcePicker.Field f) -> !suggestions.contains(f.id()))
                        .thenComparing(TemplateSourcePicker.Field::label).thenComparing(TemplateSourcePicker.Field::key)).toList();
        var tables = new TreeMap<String,String>();
        for (var field : choices) {
            String table = TemplateSourcePicker.table(field.path());
            tables.put(table, TemplateSourcePicker.tableLabel(table));
        }
        model.put("sourceChoices", choices);
        model.put("sourceTables", tables);
        model.put("codeOutputColumns", TemplateSourcePicker.CODE_OUTPUTS);
        model.put("savedCodeOutput", bindingCodeOutput(group != null && !group.conflict() ? group.savedBinding() : selected));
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

    /** Baseline-specific, reviewable decisions. A different Word version is never guessed by position. */
    public Map<String,Object> automaticPlan(String actor,String template) {
        return schemaScope(()->automaticPlanWithin(actor,template));
    }
    private Map<String,Object> automaticPlanWithin(String actor,String template) {
        var t=template(actor,template,false,false);var report=source(t);
        boolean baseline=TemplateV071Service.BASELINE_HASH.equals(report.sourceHash());
        if(!baseline&&report.occurrences().stream().filter(o->"P1".equals(o.scope())).anyMatch(o->!o.grammarValid()||!o.safetyCode().isBlank()||(!o.kind().equals("REPEAT_CELL")&&TemplateOperationalSourceRules.fieldsForAlias(o.mapping()).size()!=1)))bad("AUTOMATIC_MAPPING_REVIEW_REQUIRED: 등록된 한글 별칭과 검증된 반복표 위치만 자동 연결할 수 있습니다.");
        var fields=catalogFields();var result=new ArrayList<Map<String,Object>>();
        var stored=new HashMap<String,Map<String,Object>>();for(var row:mappingRows(template,false))stored.put(str(row.get("occurrence_id")),row);
        String catalog=db.queryForObject("SELECT catalog_revision_id FROM bda_field_catalog_revision ORDER BY revision_no DESC LIMIT 1",String.class);
        var shared=report.occurrences().stream().filter(o->o.raw().equals("$$bda_analysis_code_item_revision.output_en$$")).sorted(Comparator.comparingInt(TemplateV071Inventory.Occurrence::paragraphIndex)).toList();
        if(baseline&&shared.size()!=2)bad("SHARED_CODE_LOCATION_CHANGED");
        for(var o:report.occurrences()){
            if(!"P1".equals(o.scope()))continue;
            String id=TemplateV071Inventory.digest(template+":"+o.id());
            var candidates=matchingFields(fields,o);
            String key=switch(o.raw()){
                case "$$분석책임자$$"->"person.analysis_lead";
                case "$$운영책임자$$"->"person.operations_lead";
                case "$$분석담당자$$"->"person.analyst";
                case "$$분석개시일$$"->"schedule.ANALYSIS_START.planned";
                case "$$분석종료_예정일$$"->"schedule.ANALYSIS_END.planned";
                case "$$실험개시_예정일$$"->"schedule.EXPERIMENT_START.planned";
                case "$$실험종료_예정일$$"->"schedule.EXPERIMENT_END.planned";
                case "$$분석방법$$"->"method.detection";
                case "$$bda_organization.name_ko$$"->"organization.test_facility.name_ko";
                case "$$bda_organization.name_en$$"->"organization.test_facility.name_en";
                case "$$bda_analysis_code_item_revision.output_en$$"->o.id().equals(shared.get(0).id())?"method.anticoagulant":"method.preparation_method";
                default->"";
            };
            String selected=key.isEmpty()?(candidates.size()==1?candidates.get(0):""):fields.stream().filter(f->key.equals(f.get("field_key"))&&candidates.contains(str(f.get("field_definition_id")))).map(f->str(f.get("field_definition_id"))).findFirst().orElse("");
            boolean ready=!selected.isEmpty();String conflict="";var prior=stored.get(id);
            if(prior!=null&&TemplateMarkerGroups.confirmed(prior)){
                try{
                    var saved=TemplateMarkerGroups.binding(prior);var existing=field(str(saved.get("catalog_revision_id")),str(saved.get("field_definition_id")));
                    var verification=verify(existing,o,bindingCodeOutput(saved));
                    if(!sameBinding(saved,existing,json(verification),bindingSelector(existing,verification))||!selected.equals(saved.get("field_definition_id"))){ready=false;conflict="TEMPLATE_GROUP_MAPPING_CONFLICT";}
                }catch(ResponseStatusException e){ready=false;conflict="TEMPLATE_GROUP_MAPPING_CONFLICT";}
            }
            var row=new LinkedHashMap<String,Object>();row.put("occurrenceId",id);row.put("marker",o.raw());row.put("fieldId",selected);row.put("fieldKey",key.isEmpty()?fields.stream().filter(f->selected.equals(f.get("field_definition_id"))).map(f->str(f.get("field_key"))).findFirst().orElse(""):key);row.put("ready",ready);row.put("conflict",conflict);row.put("candidateCount",candidates.size());result.add(row);
        }
        return Map.of("templateId",template,"sourceHash",report.sourceHash(),"catalogRevisionId",catalog,"revision",t.get("row_revision"),"total",result.size(),"ready",result.stream().filter(r->Boolean.TRUE.equals(r.get("ready"))).count(),"rows",result,"technicalOnly",true);
    }

    @Transactional
    public Map<String,Object> confirmAutomatic(String actor,String template,long revision,String reason) {
        return confirmAutomatic(actor,template,revision,reason,tick->{});
    }
    @Transactional
    public Map<String,Object> confirmAutomatic(String actor,String template,long revision,String reason,java.util.function.Consumer<TemplateMappingProgress.Tick> progress) {
        return schemaScope(()->confirmAutomaticWithin(actor,template,revision,reason,progress));
    }
    private Map<String,Object> confirmAutomaticWithin(String actor,String template,long revision,String reason,java.util.function.Consumer<TemplateMappingProgress.Tick> progress) {
        var t=template(actor,template,true,true);expect(t,revision);reason=text(reason,300,"reason");
        var plan=automaticPlan(actor,template);
        @SuppressWarnings("unchecked") var rows=(List<Map<String,Object>>)plan.get("rows");
        if(rows.stream().anyMatch(r->!str(r.get("conflict")).isEmpty()))groupConflict("TEMPLATE_GROUP_MAPPING_CONFLICT");
        if(rows.isEmpty()||rows.stream().anyMatch(r->!Boolean.TRUE.equals(r.get("ready"))))bad("AUTOMATIC_MAPPING_REVIEW_REQUIRED: 검증하지 못한 위치가 있어 저장하지 않았습니다.");
        var plannedRows=mappingRows(template,true);var plannedSource=source(t);for(var r:plannedRows)r.put("_position",map(json(sourceOccurrence(plannedSource,template,r))));
        var targetIds=rows.stream().map(r->str(r.get("occurrenceId"))).collect(java.util.stream.Collectors.toSet());
        int affectedTotal=TemplateMarkerGroups.groups(template,plannedRows).stream().filter(g->g.members().stream().anyMatch(r->targetIds.contains(str(r.get("occurrence_id"))))).mapToInt(g->g.members().size()).sum();
        progress.accept(new TemplateMappingProgress.Tick("CONNECTING",0,affectedTotal,0,0));
        int saved=0,unchanged=0;var handled=new HashSet<String>();
        for(var row:rows){
            String id=str(row.get("occurrenceId")),fieldId=str(row.get("fieldId")),catalog=str(plan.get("catalogRevisionId"));
            if(handled.contains(id))continue;
            var current=mappingRows(template,true);var report=source(t);for(var r:current)r.put("_position",map(json(sourceOccurrence(report,template,r))));
            var group=TemplateMarkerGroups.groups(template,current).stream().filter(g->g.members().stream().anyMatch(r->id.equals(r.get("occurrence_id")))).findFirst().orElseThrow();
            var occurrence=group.members().stream().filter(r->id.equals(r.get("occurrence_id"))).findFirst().orElseThrow();
            var result=confirmGroupWithin(actor,template,Map.of("occurrenceId",id,"revision",str(occurrence.get("row_revision")),"groupKey",group.key(),"groupToken",group.token(),"fieldId",fieldId,"catalogRevisionId",catalog,"mode","CONFIRM","codeOutput",bindingCodeOutput(group.savedBinding())));
            saved+=((Number)result.get("confirmed")).intValue();unchanged+=((Number)result.get("unchanged")).intValue();for(var r:group.members())handled.add(str(r.get("occurrence_id")));
            progress.accept(new TemplateMappingProgress.Tick("CONNECTING",handled.size(),affectedTotal,saved,unchanged));
        }
        progress.accept(new TemplateMappingProgress.Tick("COMMITTING",handled.size(),affectedTotal,saved,unchanged));
        return Map.of("saved",true,"confirmed",saved,"unchanged",unchanged,"total",handled.size(),"firstPhaseTargets",rows.size(),"technicalOnly",true);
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
        boolean narrow = "ALIAS".equals(marker.mappingType()) && !"REPEAT_CELL".equals(occurrence.kind()) && TemplateOperationalSourceRules.fieldsForAlias(marker.mapping()).isEmpty();
        String alias = narrow ? labelKey(marker.mapping()) : "";
        var matches = new ArrayList<String>();
        var preferred = new ArrayList<String>();
        // Business default (2026-12-11): a date alias such as 분석개시일 prints the planned schedule date first.
        boolean dateAlias = alias.endsWith("일");
        for (var field : fields) {
            String physical=str(field.get("physical_source_path"));
            if(physical.isBlank()||str(field.get("read_adapter_id")).isBlank())continue;
            if(!"ALIAS".equals(marker.mappingType())&&!TemplateSourcePicker.matchesSource(marker,physical,TemplateSourcePicker.codeReference(field,selector(field))))continue;
            var claimed=TemplateOperationalSourceRules.fieldsForAlias(marker.mapping());
            if(!claimed.isEmpty()&&!claimed.contains(str(field.get("field_key"))))continue;
            if("REPEAT_CELL".equals(occurrence.kind())&&!"COLLECTION_ITEM".equals(field.get("read_adapter_id")))continue;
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
        var f=field(required(form,"catalogRevisionId",36),required(form,"fieldId",36));var verification=verify(f,source,form.getOrDefault("codeOutput",""));
        String group=UUID.nameUUIDFromBytes(("G12:"+template+":"+o.get("occurrence_id")).getBytes(StandardCharsets.UTF_8)).toString();
        var before=new LinkedHashMap<String,Object>(o);var old=db.queryForList("SELECT * FROM bda_template_binding_group WHERE template_id=? AND binding_group_id=?",template,group);before.put("binding",old);
        String selector=bindingSelector(f,verification);
        String encoded=json(verification),entryHash=str(f.remove("_entry_hash")),catalog=required(form,"catalogRevisionId",36);
        if(old.isEmpty())db.update("INSERT INTO bda_template_binding_group(binding_group_id,template_id,binding_group_key,field_key,selector_json,read_adapter_id,format_id,scope_semantics,created_by,updated_by,field_definition_id,catalog_revision_id,catalog_entry_hash,verification_json,verification_hash,verified_by,verified_at_utc,review_reason) VALUES(?,?,?,?,?,?,'DEFAULT',?,?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP,?)",group,template,"G12."+o.get("occurrence_id"),f.get("field_key"),selector,f.get("read_adapter_id"),source.scope(),actor,actor,f.get("field_definition_id"),catalog,entryHash,encoded,hash(encoded),actor,reason);
        else db.update("UPDATE bda_template_binding_group SET field_key=?,selector_json=?,read_adapter_id=?,scope_semantics=?,field_definition_id=?,catalog_revision_id=?,catalog_entry_hash=?,verification_json=?,verification_hash=?,verified_by=?,verified_at_utc=CURRENT_TIMESTAMP,review_reason=?,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE template_id=? AND binding_group_id=?",f.get("field_key"),selector,f.get("read_adapter_id"),source.scope(),f.get("field_definition_id"),catalog,entryHash,encoded,hash(encoded),actor,reason,actor,template,group);
        db.update("UPDATE bda_template_marker_occurrence SET binding_group_id=?,status='CONFIRMED',semantic_confirmed=TRUE,safety_code='',change_reason=?,row_revision=row_revision+1 WHERE template_id=? AND occurrence_id=? AND row_revision=?",group,reason,template,o.get("occurrence_id"),revision(form));
        touch(template);audit.record(actor,"TEMPLATE_MAPPING_CONFIRM",template,null,null,null,null,before,Map.of("occurrenceId",o.get("occurrence_id"),"bindingGroupId",group,"fieldId",f.get("field_definition_id"),"catalogRevisionId",catalog,"verification",verification,"technicalOnly",true),reason,List.of());
        return Map.of("saved",true,"revision",revision(form)+1,"technicalOnly",true);
    }

    /** One decision, verified against every source position. Old bindings and immutable compiles are retained. */
    @Transactional public Map<String,Object> confirmGroup(String actor,String template,Map<String,String> form){
        return schemaScope(()->confirmGroupWithin(actor,template,form));
    }
    private Map<String,Object> confirmGroupWithin(String actor,String template,Map<String,String> form){
        var t=template(actor,template,true,true);var report=source(t);
        var all=mappingRows(template,true);
        for(var row:all)row.put("_position",map(json(sourceOccurrence(report,template,row))));
        String selected=required(form,"occurrenceId",64);
        var group=TemplateMarkerGroups.groups(template,all).stream().filter(g->g.members().stream().anyMatch(r->selected.equals(r.get("occurrence_id")))).findFirst().orElse(null);
        if(group==null)notFound();
        String catalog=required(form,"catalogRevisionId",36);var f=field(catalog,required(form,"fieldId",36));
        String encoded="", savedSelector="";
        for(var row:group.members()){
            var verification=verify(f,sourceOccurrence(report,template,row),form.getOrDefault("codeOutput",""));
            String proof=json(verification);
            if(!encoded.isEmpty()&&!encoded.equals(proof))bad("TEMPLATE_GROUP_SOURCE_MISMATCH");encoded=proof;
            savedSelector=bindingSelector(f,verification);
        }
        final String proof=encoded, selector=savedSelector;
        // An identical retry is a no-op even if its original version token predates the first successful save.
        if(group.members().stream().allMatch(r->TemplateMarkerGroups.confirmed(r)&&sameBinding(TemplateMarkerGroups.binding(r),f,proof,selector)))
            return Map.of("saved",false,"confirmed",0,"unchanged",group.members().size(),"total",group.members().size(),"technicalOnly",true);
        if(!group.key().equals(required(form,"groupKey",64))||!group.token().equals(required(form,"groupToken",64)))groupConflict("TEMPLATE_MAPPING_VERSION_CONFLICT");
        expect(group.members().stream().filter(r->selected.equals(r.get("occurrence_id"))).findFirst().orElseThrow(),revision(form));
        String mode=form.getOrDefault("mode","CONFIRM");if(!Set.of("CONFIRM","UPDATE").contains(mode))bad("INVALID_INPUT");
        boolean replacing=group.members().stream().anyMatch(r->TemplateMarkerGroups.confirmed(r)&&!sameBinding(TemplateMarkerGroups.binding(r),f,proof,selector));
        if(replacing&&!mode.equals("UPDATE"))groupConflict("TEMPLATE_GROUP_MAPPING_CONFLICT");
        String reason=mode.equals("UPDATE")?required(form,"reason",300):"신규저장";
        String shared=UUID.nameUUIDFromBytes(("SHARED_MARKER_1:"+template+":"+group.key()).getBytes(StandardCharsets.UTF_8)).toString();
        var existing=db.queryForList("SELECT * FROM bda_template_binding_group WHERE template_id=? AND binding_group_id=? FOR UPDATE",template,shared);
        var scopes=new TreeSet<String>();for(var row:group.members())scopes.add(sourceOccurrence(report,template,row).scope());String scope=String.join(",",scopes);
        boolean bindingChanged=existing.isEmpty()||!sameBinding(existing.get(0),f,proof,selector);
        if(existing.isEmpty())db.update("INSERT INTO bda_template_binding_group(binding_group_id,template_id,binding_group_key,field_key,selector_json,read_adapter_id,format_id,scope_semantics,created_by,updated_by,field_definition_id,catalog_revision_id,catalog_entry_hash,verification_json,verification_hash,verified_by,verified_at_utc,review_reason) VALUES(?,?,?,?,?,?,'DEFAULT',?,?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP,?)",shared,template,"SHARED_MARKER."+group.key(),f.get("field_key"),selector,f.get("read_adapter_id"),scope,actor,actor,f.get("field_definition_id"),catalog,f.get("_entry_hash"),proof,hash(proof),actor,reason);
        else if(bindingChanged)db.update("UPDATE bda_template_binding_group SET field_key=?,selector_json=?,read_adapter_id=?,format_id='DEFAULT',scope_semantics=?,field_definition_id=?,catalog_revision_id=?,catalog_entry_hash=?,verification_json=?,verification_hash=?,verified_by=?,verified_at_utc=CURRENT_TIMESTAMP,review_reason=?,updated_by=?,updated_at_utc=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE template_id=? AND binding_group_id=?",f.get("field_key"),selector,f.get("read_adapter_id"),scope,f.get("field_definition_id"),catalog,f.get("_entry_hash"),proof,hash(proof),actor,reason,actor,template,shared);
        var before=new ArrayList<Map<String,Object>>();int changed=0;
        for(var row:group.members()){
            if(!bindingChanged&&shared.equals(row.get("binding_group_id"))&&TemplateMarkerGroups.confirmed(row))continue;
            var state=new LinkedHashMap<String,Object>();for(String key:List.of("occurrence_id","row_revision","status","binding_group_id"))state.put(key,row.get(key));state.put("binding",TemplateMarkerGroups.binding(row));before.add(state);
            int count=db.update("UPDATE bda_template_marker_occurrence SET binding_group_id=?,status='CONFIRMED',semantic_confirmed=TRUE,safety_code='',change_reason=?,row_revision=row_revision+1 WHERE template_id=? AND occurrence_id=? AND row_revision=?",shared,reason,template,row.get("occurrence_id"),row.get("row_revision"));
            if(count!=1)groupConflict("TEMPLATE_MAPPING_VERSION_CONFLICT");changed++;
        }
        touch(template);
        audit.record(actor,"TEMPLATE_MAPPING_GROUP_CONFIRM",template,null,null,null,null,Map.of("members",before),Map.of("markerGroup",group.key(),"bindingGroupId",shared,"fieldId",f.get("field_definition_id"),"catalogRevisionId",catalog,"locationCount",group.members().size(),"changed",changed,"mode",mode,"verification",map(proof),"technicalOnly",true),reason,List.of());
        return Map.of("saved",true,"confirmed",changed,"unchanged",group.members().size()-changed,"total",group.members().size(),"technicalOnly",true);
    }
    private static boolean sameBinding(Map<String,Object> binding,Map<String,Object> field,String proof,String selector){
        return Objects.equals(field.get("field_definition_id"),binding.get("field_definition_id"))
            &&Objects.equals(field.get("_entry_hash"),binding.get("catalog_entry_hash"))
            &&Objects.equals(field.get("read_adapter_id"),binding.get("read_adapter_id"))
            &&Objects.equals(selector,binding.get("selector_json"))&&"DEFAULT".equals(binding.get("format_id"))
            &&proof.equals(binding.get("verification_json"))&&hash(proof).equals(binding.get("verification_hash"));
    }
    private static void groupConflict(String code){throw new ResponseStatusException(HttpStatus.CONFLICT,TemplateReviewMessages.reason(code));}
    /** Metadata-only listing. Source bytes are checked when a location is opened or saved. */
    private List<Map<String,Object>> mappingRows(String template,boolean lock){
        var rows=db.queryForList("SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.OCCURRENCE_FILTER+" ORDER BY occurrence_id LIMIT 5001"+(lock?" FOR UPDATE":""),template,TemplateV071Inventory.VERSION);
        if(rows.size()>5000)bad("TEMPLATE_MARKER_LIMIT_EXCEEDED");
        var bindings=new HashMap<String,Map<String,Object>>();for(var b:db.queryForList("SELECT * FROM bda_template_binding_group WHERE template_id=? ORDER BY binding_group_id"+(lock?" FOR UPDATE":""),template))bindings.put(str(b.get("binding_group_id")),b);
        for(var row:rows)row.put("_binding",bindings.getOrDefault(str(row.get("binding_group_id")),Map.of()));return rows;
    }

    @Transactional public Map<String,Object> classify(String actor,String template,Map<String,String> form){
        var t=template(actor,template,true,true);String id=required(form,"findingId",36),classification=required(form,"classification",24);
        if(!Set.of("REVIEW_REQUIRED","MAPPING_REQUIRED","INPUT_REQUIRED","AUTHOR_NOTE").contains(classification))bad("BUSINESS_APPROVAL_REQUIRED: 고정 문구 승인·해결은 업무 검토 절차가 필요합니다.");
        var rows=db.queryForList("SELECT * FROM bda_template_mapping_issue WHERE template_id=? AND issue_id=? AND detector_version=? FOR UPDATE",template,id,TemplateV071Inventory.VERSION);if(rows.size()!=1)notFound();var before=rows.get(0);expect(before,revision(form));
        if(!Objects.equals(before.get("source_hash"),t.get("sha256")))bad("TEMPLATE_SOURCE_HASH_MISMATCH");
        var report=source(t);if(report.findings().stream().noneMatch(f->Objects.equals(f.fingerprint(),before.get("fingerprint")))&&report.occurrences().stream().noneMatch(o->Objects.equals(o.fingerprint(),before.get("fingerprint"))))bad("TEMPLATE_FINDING_CHANGED");
        String reason=required(form,"reason",300),evidence=required(form,"evidence",1000);
        db.update("UPDATE bda_template_mapping_issue SET finding_classification=?,state='REVIEW_REQUIRED',resolution=?,review_reason=?,review_evidence=?,reviewed_by=?,reviewed_at=CURRENT_TIMESTAMP,row_revision=row_revision+1 WHERE template_id=? AND issue_id=? AND row_revision=?",classification,evidence,reason,evidence,actor,template,id,revision(form));
        touch(template);audit.record(actor,"TEMPLATE_FINDING_CLASSIFY",template,null,null,null,null,before,Map.of("findingId",id,"classification",classification,"evidence",evidence,"technicalOnly",true),reason,List.of());return Map.of("saved",true,"revision",revision(form)+1);
    }

    @Transactional public Map<String,Object> compile(String actor,String template,long revision,String reason){
        return compile(actor, template, revision, reason, tick -> {});
    }

    @Transactional
    public Map<String,Object> compile(String actor, String template, long revision, String reason,
            Consumer<TemplateMappingProgress.Tick> progress) {
        return compile(actor, template, revision, reason, false, progress);
    }

    @Transactional
    public Map<String,Object> compile(String actor, String template, long revision, String reason,
            boolean includeFollowup, Consumer<TemplateMappingProgress.Tick> progress) {
        var t=template(actor,template,true,true);expect(t,revision);reason=text(reason,300,"reason");var report=source(t);
        var confirmedFollowup = new HashSet<String>();
        if (includeFollowup && Boolean.TRUE.equals(report.summary().get("phaseScopeLocated"))) {
            for (var row : followupPreviewCandidates(template)) {
                if (hasConfirmedBinding(row)) confirmedFollowup.add(str(row.get("occurrence_id")));
            }
        }
        var inputs = report.occurrences().stream().filter(o -> "P1".equals(o.scope())
                || TemplateV071Inventory.followupPreview(o) && confirmedFollowup.contains(TemplateV071Inventory.digest(template+":"+o.id()))).toList();
        boolean expanded = inputs.stream().anyMatch(TemplateV071Inventory::followupPreview);
        String compiler = TemplateV071SdtCompiler.version(report, expanded);
        int total = inputs.size();
        progress.accept(new TemplateMappingProgress.Tick("CHECKING_MAPPINGS", 0, total, 0, 0));
        var bindings=new LinkedHashMap<String,TemplateV071SdtCompiler.Binding>();var definition=new ArrayList<Map<String,Object>>();var identities=new HashMap<String,String>();var pinnedBindings=new HashMap<String,Map<String,Object>>();
        for(var o:inputs){
            String id=TemplateV071Inventory.digest(template+":"+o.id());var row=occurrence(template,id,false);
            if(!hasConfirmedBinding(row))bad("TEMPLATE_MAPPING_REVIEW_REQUIRED");
            sourceOccurrence(report,template,row);var g=db.queryForMap("SELECT * FROM bda_template_binding_group WHERE template_id=? AND binding_group_id=?",template,row.get("binding_group_id"));
            String raw=str(g.get("verification_json"));if(raw.isEmpty()||!hash(raw).equals(g.get("verification_hash")))bad("TEMPLATE_BINDING_HASH_MISMATCH");
            var f=field(str(g.get("catalog_revision_id")),str(g.get("field_definition_id")));if(!Objects.equals(g.get("catalog_entry_hash"),f.get("_entry_hash")))bad("FIELD_CATALOG_HASH_MISMATCH");
            var verified=verify(f,o,bindingCodeOutput(g));if(!json(verified).equals(raw))bad("TEMPLATE_SOURCE_ADAPTER_CHANGED");
            if(!Objects.equals(g.get("field_key"),f.get("field_key"))||!Objects.equals(g.get("selector_json"),bindingSelector(f,verified))||!Objects.equals(g.get("read_adapter_id"),f.get("read_adapter_id")))bad("TEMPLATE_BINDING_CHANGED");
            bindings.put(o.id(),new TemplateV071SdtCompiler.Binding(str(f.get("field_definition_id")),str(g.get("catalog_revision_id")),str(f.get("label")),str(g.get("selector_json")),str(f.get("read_adapter_id")),true));
            identities.put(o.id(),id);definition.add(new TreeMap<>(Map.of("occurrenceId",id,"revision",row.get("row_revision"),"fingerprint",o.fingerprint(),"binding",new TreeMap<>(g))));
            var pin=new TreeMap<String,Object>(verified);pin.put("bindingGroupId",g.get("binding_group_id"));pin.put("catalogEntryHash",g.get("catalog_entry_hash"));pin.put("formatId",g.get("format_id"));pin.put("state","CONFIRMED");pin.put("scope",TemplateV071Inventory.followupPreview(o)?"FOLLOWUP_PREVIEW":o.scope());pin.put("mappingRevision",row.get("row_revision"));pin.put("bindingRevision",g.get("row_revision"));pinnedBindings.put(o.id(),pin);
            progress.accept(new TemplateMappingProgress.Tick("CHECKING_MAPPINGS", bindings.size(), total, 0, 0));
        }
        var findingStates=db.queryForList("SELECT issue_id,row_revision,finding_classification,state,source_hash,review_reason,review_evidence FROM bda_template_mapping_issue WHERE template_id=?"+TemplateV071Inventory.FINDING_FILTER+" ORDER BY issue_id",template);
        String definitionHash=hash(json(new TreeMap<>(Map.of("sourceHash",report.sourceHash(),"templateRevision",revision,"bindings",definition,"findings",findingStates))));
        var existing=db.queryForList("SELECT compile_id,compile_no,manifest_hash,word_hash FROM bda_word_program_compile WHERE template_id=? AND definition_hash=? AND compiler_version=?",template,definitionHash,compiler);
        if (!existing.isEmpty()) {
            progress.accept(new TemplateMappingProgress.Tick("REUSING_COPY", total, total, 0, 0));
            verifiedCompile(template, str(existing.get(0).get("compile_id")));
            return existing.get(0);
        }
        progress.accept(new TemplateMappingProgress.Tick("COMPILING", total, total, 0, 0));
        var compiled=new TemplateV071SdtCompiler(inspector,inventory).compile(templates.original(template),bindings,expanded);
        var manifest=new TreeMap<String,Object>(compiled.manifest());manifest.put("templateId",template);manifest.put("templateRowRevision",revision);manifest.put("definitionHash",definitionHash);manifest.put("mappingScope",expanded?"P1_PLUS_FOLLOWUP":"P1");manifest.put("businessApproved",false);
        @SuppressWarnings("unchecked")var originalRows=(List<Map<String,Object>>)manifest.get("bindings");var manifestRows=new ArrayList<Map<String,Object>>();
        for(var row:originalRows){var copy=new TreeMap<String,Object>(row);String sourceId=str(row.get("occurrenceId"));copy.putAll(pinnedBindings.get(sourceId));copy.put("persistedOccurrenceId",identities.get(sourceId));manifestRows.add(copy);}manifest.put("bindings",manifestRows);
        String content=json(manifest),manifestHash=hash(content),wordHash=DocxInspector.hash(compiled.content()),id=FoundationService.id(),object=FoundationService.id();
        progress.accept(new TemplateMappingProgress.Tick("COMMITTING", total, total, 0, 0));
        int number=db.queryForObject("SELECT COALESCE(MAX(compile_no),0)+1 FROM bda_word_program_compile WHERE template_id=?",Integer.class,template);
        String change=audit.record(actor,"TEMPLATE_SDT_COMPILE",template,null,null,null,null,Map.of("revision",revision),Map.of("compileId",id,"definitionHash",definitionHash,"manifestHash",manifestHash,"wordHash",wordHash,"bindingCount",bindings.size(),"outputMode","TEST_ONLY"),reason,List.of());
        db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",object,compiled.content(),wordHash,compiled.content().length);
        db.update("INSERT INTO bda_word_program_compile(compile_id,template_id,compile_no,program_revision,compiler_version,definition_hash,source_hash,manifest_json,manifest_hash,word_object_id,word_hash,change_id,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",id,template,number,revision,compiled.manifest().get("compilerVersion"),definitionHash,report.sourceHash(),content,manifestHash,object,wordHash,change,actor);
        return Map.of("compile_id",id,"compile_no",number,"manifest_hash",manifestHash,"word_hash",wordHash,"outputMode","TEST_ONLY");
    }

    private List<Map<String,Object>> followupPreviewCandidates(String template) {
        return db.queryForList("""
                SELECT occurrence_id,status,semantic_confirmed,binding_group_id,position_json FROM bda_template_marker_occurrence
                WHERE template_id=? AND detector_version=? AND syntax_kind='SCALAR' AND grammar_valid=TRUE AND story_part='word/document.xml'
                """, template, TemplateV071Inventory.VERSION).stream()
                .filter(row -> TemplateV071Inventory.followupPreview(TemplateMarkerGroups.position(row))).toList();
    }

    private static boolean hasConfirmedBinding(Map<String,Object> row) {
        return "CONFIRMED".equals(row.get("status")) && Boolean.TRUE.equals(row.get("semantic_confirmed")) && row.get("binding_group_id") != null;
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
        var ids=db.queryForList("SELECT compile_id FROM bda_word_program_compile WHERE template_id=? AND compiler_version IN (?,?,?) ORDER BY compile_no DESC LIMIT 1",String.class,template,TemplateV071SdtCompiler.VERSION,TemplateV071SdtCompiler.LEGACY_VERSION,TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION);
        if(ids.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"TEMPLATE_NOT_COMPILED: 양식 매핑 확정 후 작업본을 컴파일해야 미리보기를 만들 수 있습니다.");
        return identifiedCompile(template, ids.get(0));
    }

    CompiledCopy latestForReview(String template) {
        var latest = latestForDocument(template);
        if (!TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION.equals(latest.manifest().get("compilerVersion"))) return latest;
        var baseline = db.queryForList("""
                SELECT compile_id FROM bda_word_program_compile WHERE template_id=? AND program_revision=?
                AND compiler_version IN (?,?) ORDER BY compile_no DESC LIMIT 1
                """, String.class, template, latest.manifest().get("templateRowRevision"), TemplateV071SdtCompiler.VERSION, TemplateV071SdtCompiler.LEGACY_VERSION);
        if (baseline.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "검토 요청에 사용할 기본 작업본이 필요합니다. 양식 버전 관리에서 후속 표식 선택을 해제하고 저장하세요.");
        return compiledForReview(template, baseline.get(0));
    }

    /** A review must retain its original working copy even when a new preview is compiled. */
    CompiledCopy compiledForReview(String template, String compileId) {
        var copy = identifiedCompile(template, compileId);
        if (TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION.equals(copy.manifest().get("compilerVersion")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "검토 요청의 기본 작업본을 확인해 주세요.");
        return copy;
    }

    private CompiledCopy identifiedCompile(String template, String compileId) {
        var row=verifiedCompile(template,compileId);
        var manifest=new LinkedHashMap<String,Object>(map(str(row.get("manifest_json"))));
        manifest.put("compileId",compileId);
        return new CompiledCopy((byte[])row.get("content"),manifest);
    }
    private Map<String,Object> verifiedCompile(String template,String id){
        var rows=db.queryForList("SELECT c.*,s.content,s.sha256 storage_hash FROM bda_word_program_compile c JOIN bda_storage_object s ON s.object_id=c.word_object_id WHERE c.template_id=? AND c.compile_id=? AND c.compiler_version IN (?,?,?)",template,id,TemplateV071SdtCompiler.VERSION,TemplateV071SdtCompiler.LEGACY_VERSION,TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION);if(rows.size()!=1)notFound();var r=rows.get(0);
        if(!hash(str(r.get("manifest_json"))).equals(r.get("manifest_hash"))||!DocxInspector.hash((byte[])r.get("content")).equals(r.get("word_hash"))||!Objects.equals(r.get("word_hash"),r.get("storage_hash")))bad("TEMPLATE_COMPILE_HASH_MISMATCH");
        var m=map(str(r.get("manifest_json")));if(!Objects.equals(m.get("sourceHash"),r.get("source_hash"))||!Objects.equals(m.get("compiledHash"),r.get("word_hash"))||!Objects.equals(m.get("templateId"),template)||!Objects.equals(m.get("compilerVersion"),r.get("compiler_version"))||!Boolean.FALSE.equals(m.get("officialReleaseAllowed")))bad("TEMPLATE_MANIFEST_INVALID");return r;
    }
    private Map<String,Object> field(String catalog,String field){
        var revisions=db.queryForList("SELECT content_json,sha256 FROM bda_field_catalog_revision WHERE catalog_revision_id=?",catalog);if(revisions.size()!=1)bad("FIELD_CATALOG_NOT_FOUND");var c=revisions.get(0);if(!hash(str(c.get("content_json"))).equals(c.get("sha256")))bad("FIELD_CATALOG_HASH_MISMATCH");
        var entries=db.queryForList("SELECT snapshot_json,sha256 FROM bda_field_catalog_entry WHERE catalog_revision_id=? AND field_definition_id=?",catalog,field);if(entries.size()!=1)bad("FIELD_NOT_REGISTERED");var e=entries.get(0);String raw=str(e.get("snapshot_json"));if(!hash(raw).equals(e.get("sha256")))bad("FIELD_CATALOG_HASH_MISMATCH");var f=map(raw);
        var current=db.queryForList("SELECT * FROM bda_field_definition WHERE field_definition_id=?",field);if(current.size()!=1)bad("FIELD_NOT_REGISTERED");for(String k:FIELD_KEYS)if(!Objects.equals(f.get(k),current.get(0).get(k)))bad("FIELD_CATALOG_STALE");
        if(!field.equals(f.get("field_definition_id")))bad("FIELD_CATALOG_HASH_MISMATCH");f.put("_entry_hash",e.get("sha256"));return f;
    }

    private static Map<String,Object> selector(Map<String,Object> binding) {
        String raw = str(binding.get("selector_json"));
        return raw.isBlank() ? Map.of() : map(raw);
    }

    private static String bindingCodeOutput(Map<String,Object> binding) {
        String adapter = str(binding.get("read_adapter_id"));
        return Set.of(TemplateSourcePicker.REVISION_OUTPUT, TemplateSourcePicker.ASSIGNED_OUTPUT, TemplateConditionSyntax.ADAPTER).contains(adapter)
                ? str(selector(binding).get("output")) : "";
    }

    private static String bindingSelector(Map<String,Object> field, Map<String,Object> verification) {
        Object verified = verification.get("selector");
        String raw = str(field.get("selector_json"));
        return raw.isBlank() || !selector(field).equals(verified) ? json(verified) : raw;
    }

    private Map<String,Object> verify(Map<String,Object> field, TemplateV071Inventory.Occurrence occurrence) {
        return verify(field, occurrence, "");
    }

    private Map<String,Object> verify(Map<String,Object> f,TemplateV071Inventory.Occurrence occurrence,String codeOutput){
        String path=str(f.get("physical_source_path")),adapter=str(f.get("read_adapter_id")),key=str(f.get("field_key"));if(path.isBlank()||adapter.isBlank())bad("FEATURE_MISSING: 검증된 원천 어댑터가 없습니다.");
        var selector=new TreeMap<>(selector(f));String actualPath=path;
        var marker=TemplateMarkerSyntax.parse(occurrence.raw());if(!marker.valid()||!occurrence.safetyCode().isBlank())bad("TEMPLATE_MARKER_UNSAFE");
        var reference = TemplateSourcePicker.codeReference(f,selector);
        switch(adapter){
            case "STRING" -> {if(!Set.of("bda_project.study_no","bda_project.analyte_name","bda_project.test_product_name","bda_project.reference_product_name").contains(path)||!key.equals(path.substring(4))||!selector.isEmpty())bad("SOURCE_ADAPTER_UNVERIFIED");}
            case "PERSON_NAME" -> {String role=str(selector.get("role_code"));if(!path.equals("users.user_name")||!Set.of("ANALYSIS_DIRECTOR","OPERATION_DIRECTOR","ANALYST","QC_OFFICER","QA_OFFICER").contains(role)||selector.size()!=1)bad("PERSON_SELECTOR_INVALID");
                Map<String,String> expected=Map.of("person.analysis_lead","ANALYSIS_DIRECTOR","person.operations_lead","OPERATION_DIRECTOR","person.analyst","ANALYST","person.qc_officer","QC_OFFICER","person.qa_officer","QA_OFFICER");if(!role.equals(expected.get(key)))bad("PERSON_SELECTOR_INVALID");fk("bda_project_user_assignment","user_id","users","user_id");fk("bda_project_user_assignment","project_id","bda_project","project_id");}
            case "ORGANIZATION_NAME_KO","ORGANIZATION_NAME_EN" -> {String role=str(selector.get("role"));String suffix=adapter.endsWith("_EN")?"name_en":"name_ko";if(!Set.of("TEST_FACILITY","SPONSOR","REFERENCE_MANUFACTURER").contains(role)||selector.size()!=1||!path.equals("bda_organization."+suffix))bad("ORGANIZATION_SELECTOR_INVALID");String prefix=role.equals("TEST_FACILITY")?"organization.test_facility.":role.equals("SPONSOR")?"organization.sponsor.":"organization.reference_drug_manufacturer.";if(!key.equals(prefix+suffix))bad("ORGANIZATION_SELECTOR_INVALID");fk("bda_project_organization_use","organization_id","bda_organization","organization_id");}
            case "DATE_YYYY_MM_DD" -> {String event=str(selector.get("schedule_code"));if(!Set.of("ANALYSIS_START","ANALYSIS_END","EXPERIMENT_START","EXPERIMENT_END").contains(event)||selector.size()!=1||!Set.of("bda_project_schedule.planned_date","bda_project_schedule.actual_date").contains(path)||!key.equals("schedule."+event+"."+(path.endsWith("planned_date")?"planned":"actual")))bad("SCHEDULE_SELECTOR_INVALID");fk("bda_project_schedule","project_id","bda_project","project_id");}
            case "RICH_TEXT_SNAPSHOT" -> {if(!Set.of("bda_document_field_value.value_text","bda_study_field.resolved_text").contains(path)||!key.equals(selector.get("field_key"))||selector.size()!=1||!"RICH_TEXT_BLOCK".equals(f.get("value_type")))bad("RICH_TEXT_SELECTOR_INVALID");actualPath="bda_study_field.resolved_text";fk("bda_study_field","document_id","bda_study_document","document_id");}
            case "COLLECTION_ITEM" -> {String role=str(selector.get("role")),output=str(selector.get("output_key"));if(!CollectionTableSpec.ROLES.contains(role)||!CollectionTableSpec.keys(role).contains(output)||selector.size()!=2||!key.equals(CollectionTableSpec.field(role,output))||!path.equals("bda_study_resource_use.content_json")||!"REPEAT_CELL".equals(occurrence.kind())||!CollectionTableSpec.collection(role).equals(occurrence.collectionKey())||occurrence.cellIndex()!=CollectionTableSpec.keys(role).indexOf(output))bad("COLLECTION_SELECTOR_INVALID");fk("bda_study_resource_use","study_id","bda_study_resource_set","study_id");}
            case "PROJECT_CODE_LABEL" -> {String group=str(selector.get("group_code")),code=str(selector.get("code_value"));var roleKeys=Map.of("role.analysis_director.label","ANALYSIS_DIRECTOR","role.operation_director.label","OPERATION_DIRECTOR","role.analyst.label","ANALYST");boolean valid=group.equals("PROJECT_PERSONNEL_ROLE")?code.equals(roleKeys.get(key)):group.equals("PROJECT_SCHEDULE_TYPE")&&Set.of("ANALYSIS_START","EXPERIMENT_START","EXPERIMENT_END","ANALYSIS_END").contains(code)&&key.equals("schedule."+code+".label");if(!path.equals("system_codes.code_name")||selector.size()!=2||!valid)bad("CODE_SELECTOR_INVALID");}
            default -> {
                var reviewed=sourceRule(key,adapter,path,selector);
                actualPath=reviewed.storagePath();
            }
        }
        var rule=TemplateOperationalSourceRules.rule(key).filter(r->r.adapter().equals(adapter));
        aliasAllowed(key,rule,marker);
        if(!TemplateSourcePicker.matchesSource(marker,path,reference))bad("REFERENCE".equals(marker.mappingType())?"DISPLAY_COLUMN_MISMATCH":"SOURCE_COLUMN_MISMATCH");
        String output = reference == null ? "" : reference.outputFor(marker);
        if (!codeOutput.isBlank() && !codeOutput.equals(output)) {
            if (reference == null || !reference.canChoose(marker) || !TemplateSourcePicker.CODE_OUTPUTS.containsKey(codeOutput)) bad("CODE_OUTPUT_COLUMN_INVALID");
            output = codeOutput;
        }
        if (reference != null) {
            actualPath = reference.outputPath(output);
            if (reference.revision()) selector.put("output",output);
            else {
                var link=reference.link();
                fk(link.fromTable(),link.fromColumn(),link.toTable(),link.toColumn());
            }
        }
        String requiredType=rule.map(TemplateSourceRules.Rule::valueType).orElse(adapter.equals("DATE_YYYY_MM_DD")?"DATE":adapter.equals("RICH_TEXT_SNAPSHOT")?"RICH_TEXT_BLOCK":"TEXT");
        if(!requiredType.equals(f.get("value_type")))bad("SOURCE_VALUE_TYPE_MISMATCH");
        column(actualPath,rule.map(TemplateSourceRules.Rule::storageKind).orElse(adapter.equals("DATE_YYYY_MM_DD")?"DATE":"TEXT"));
        if("REFERENCE".equals(marker.mappingType())&&(reference==null||!reference.matches(marker))){column(marker.sourceColumn(),"TEXT");String[] from=marker.sourceColumn().split("\\."),to=path.split("\\.");fk(from[0],from[1],to[0],to[1]);}
        if(!"REPEAT_CELL".equals(occurrence.kind())&&"COLLECTION_ITEM".equals(adapter))bad("COLLECTION_SELECTOR_INVALID");
        // A repeat table cell takes one value per collection row, so a single scalar field can never fill it.
        if("REPEAT_CELL".equals(occurrence.kind())&&!"COLLECTION_ITEM".equals(adapter))bad("COLLECTION_SELECTOR_INVALID");
        return new TreeMap<>(Map.of("verificationVersion","G12_SCHEMA_ADAPTER_1","sourceColumn",marker.sourceColumn(),"displayColumn",path,"physicalStorageColumn",actualPath,"fieldId",f.get("field_definition_id"),"fieldKey",key,"readAdapterId",adapter,"selector",new TreeMap<>(selector),"cardinalityPolicy",adapter.equals("COLLECTION_ITEM")?"ORDERED_COLLECTION":"SINGLE_REQUIRED_AT_RESOLVE","technicalOnly",true));
    }
    /** Reviewed bindings for adapters beyond the generic set: metadata must equal the rule exactly. */
    private TemplateSourceRules.Rule sourceRule(String key,String adapter,String path,Map<String,Object> selector){
        var rule=TemplateOperationalSourceRules.rule(key).filter(r->r.adapter().equals(adapter)).orElse(null);
        if(rule==null)bad("FEATURE_MISSING: 원천 어댑터 검증 기능이 필요합니다.");
        if(!rule.physicalPath().equals(path)||!rule.selector().equals(selector))bad("SOURCE_RULE_MISMATCH");
        var link=rule.link();
        if(link!=null)fk(link.fromTable(),link.fromColumn(),link.toTable(),link.toColumn());
        return rule;
    }
    /** A Korean alias marker claimed by a reviewed rule may only be bound to that rule's field. */
    private static void aliasAllowed(String key,Optional<TemplateSourceRules.Rule> rule,TemplateMarkerSyntax.Marker marker){
        boolean alias="ALIAS".equals(marker.mappingType());

        if(rule.isPresent()&&alias&&!rule.get().markerAliases().contains(marker.mapping()))bad("TEMPLATE_ALIAS_MISMATCH");
        var claimed=alias?TemplateOperationalSourceRules.fieldsForAlias(marker.mapping()):Set.<String>of();
        if(!claimed.isEmpty()&&!claimed.contains(key))bad("TEMPLATE_ALIAS_MISMATCH");
    }
    // Schema facts live for one bulk operation only. Permissions, field revisions, catalog hashes,
    // values and original bytes are never cached here. Subsequent requests re-read DB metadata.
    private final ThreadLocal<Map<String,Object>> schemaFacts=new ThreadLocal<>();
    private <T>T schemaScope(java.util.function.Supplier<T> work){
        if(schemaFacts.get()!=null)return work.get();
        schemaFacts.set(new HashMap<>());try{return work.get();}finally{schemaFacts.remove();}
    }
    private <T>T schemaFact(String key,java.util.function.Supplier<T> read){
        var facts=schemaFacts.get();if(facts==null)return read.get();
        @SuppressWarnings("unchecked") T cached=(T)facts.get(key);
        if(facts.containsKey(key))return cached;T value=read.get();facts.put(key,value);return value;
    }
    private void column(String path,String kind){String[] bits=path.split("\\.",-1);if(bits.length!=2||!bits[0].matches("[a-z][a-z0-9_]*")||!bits[1].matches("[a-z][a-z0-9_]*"))bad("SOURCE_COLUMN_INVALID");Integer type=schemaFact("column:"+path,()->db.execute((ConnectionCallback<Integer>)c->{try(var r=c.getMetaData().getColumns(c.getCatalog(),c.getSchema(),bits[0],bits[1])){while(r.next())if(bits[0].equalsIgnoreCase(r.getString("TABLE_NAME"))&&bits[1].equalsIgnoreCase(r.getString("COLUMN_NAME"))&&sameNamespace(c.getSchema(),r.getString("TABLE_SCHEM"))&&sameNamespace(c.getCatalog(),r.getString("TABLE_CAT")))return r.getInt("DATA_TYPE");}return null;}));if(type==null)bad("SOURCE_COLUMN_NOT_FOUND");var numbers=Set.of(Types.INTEGER,Types.BIGINT,Types.SMALLINT,Types.TINYINT,Types.DECIMAL,Types.NUMERIC);if(kind.equals("DATE")?type!=Types.DATE:kind.equals("NUMBER")?!numbers.contains(type):!Set.of(Types.CHAR,Types.VARCHAR,Types.LONGVARCHAR,Types.NCHAR,Types.NVARCHAR,Types.LONGNVARCHAR,Types.CLOB,Types.NCLOB).contains(type))bad("SOURCE_JDBC_TYPE_MISMATCH");}
    private void fk(String table,String column,String target,String targetColumn){Boolean ok=schemaFact("fk:"+table+":"+column+":"+target+":"+targetColumn,()->db.execute((ConnectionCallback<Boolean>)c->{try(var r=c.getMetaData().getImportedKeys(c.getCatalog(),c.getSchema(),table)){while(r.next())if(column.equalsIgnoreCase(r.getString("FKCOLUMN_NAME"))&&table.equalsIgnoreCase(r.getString("FKTABLE_NAME"))&&target.equalsIgnoreCase(r.getString("PKTABLE_NAME"))&&targetColumn.equalsIgnoreCase(r.getString("PKCOLUMN_NAME"))&&sameNamespace(c.getCatalog(),r.getString("PKTABLE_CAT"))&&sameNamespace(c.getSchema(),r.getString("PKTABLE_SCHEM")))return true;}return false;}));if(!Boolean.TRUE.equals(ok))bad("SOURCE_RELATION_NOT_FOUND");}
    private static boolean sameNamespace(String expected,String actual){return expected==null||expected.equalsIgnoreCase(actual);}
    private final Map<String,TemplateV071Inventory.Report> reports=Collections.synchronizedMap(new LinkedHashMap<>(8,.75f,true));
    private TemplateV071Inventory.Report source(Map<String,Object> t){
        byte[] bytes=templates.original(str(t.get("template_id")));
        String hash=DocxInspector.hash(bytes);if(!hash.equals(t.get("sha256")))bad("TEMPLATE_SOURCE_HASH_MISMATCH");
        String key=TemplateV071Inventory.VERSION+":"+TemplateV071Inventory.FINDING_POLICY+":"+hash;
        synchronized(reports){var cached=reports.get(key);if(cached!=null)return cached;}
        var report=inventory.inspect(bytes);
        synchronized(reports){reports.put(key,report);while(reports.size()>8)reports.remove(reports.keySet().iterator().next());}
        return report;
    }
    private TemplateV071Inventory.Occurrence sourceOccurrence(TemplateV071Inventory.Report report,String template,Map<String,Object> row){var found=report.occurrences().stream().filter(o->TemplateV071Inventory.digest(template+":"+o.id()).equals(row.get("occurrence_id"))).findFirst();if(found.isEmpty())bad("TEMPLATE_SOURCE_OCCURRENCE_CHANGED");var o=found.orElseThrow();if(!Objects.equals(row.get("source_hash"),report.sourceHash())||!Objects.equals(row.get("detector_version"),report.detectorVersion())||!Objects.equals(row.get("occurrence_fingerprint"),o.fingerprint())||!Objects.equals(row.get("raw_marker"),o.raw()))bad("TEMPLATE_SOURCE_OCCURRENCE_CHANGED");return o;}
    private Map<String,Object> template(String actor,String id,boolean write,boolean lock){if(write)access.requireWrite(actor);else access.requireRead(actor);var rows=db.queryForList("SELECT * FROM bda_document_template WHERE template_id=? AND contract_version=?"+(lock?" FOR UPDATE":""),id,TemplateV071Service.CONTRACT);if(rows.size()!=1)notFound();var t=rows.get(0);if(write&&(!"DRAFT".equals(t.get("status"))||!"DRAFT".equals(t.get("mapping_approval_state"))||!"CLEARED".equals(t.get("inspection_status"))||"RETIRED".equals(t.get("lifecycle_state"))))bad("TEMPLATE_APPROVAL_READ_ONLY");return t;}
    /** The saved field belongs to the binding group, not to the occurrence itself. */
    private Map<String,Object> mappingOccurrence(String template,String id){
        var rows=db.queryForList("SELECT o.*,g.field_definition_id,g.read_adapter_id,g.selector_json FROM bda_template_marker_occurrence o LEFT JOIN bda_template_binding_group g ON g.template_id=o.template_id AND g.binding_group_id=o.binding_group_id WHERE o.template_id=? AND o.occurrence_id=? AND o.detector_version=?",template,id,TemplateV071Inventory.VERSION);
        if(rows.size()!=1)notFound();return rows.get(0);
    }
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

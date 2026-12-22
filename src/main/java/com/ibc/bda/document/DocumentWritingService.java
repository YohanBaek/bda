package com.ibc.bda.document;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * G2 writing screen for v0.7.1 templates: the table of contents comes from the registered Word,
 * each confirmed template location shows its current draft value, and only study-field values are typed here.
 * Everything else links to the screen that owns the value (project registration, analysis codes, materials).
 */
@Service
public class DocumentWritingService {
    public record Location(String occurrenceId, String marker, String fieldKey, String label, String adapter,
            String state, String text, String message, String owner, String ownerLink, boolean ownerInline, boolean editable,
            String valueType, String dimension, boolean naAllowed, String unitCode, String naReason,
            boolean reasonRequired, String sourceFieldKey, String outputPart) { }

    public record Section(String key, String number, String title, int depth, boolean tocOnly, boolean followupPreview,
            int confirmed, int total, List<Location> locations) { }

    public record Page(Map<String, Object> document, List<Section> sections, Section selected, long revision,
            int confirmed, int total, int filled, List<Map<String, Object>> units, String codePanel, String projectLink) { }

    private final JdbcTemplate db;
    private final DocumentService documents;
    private final TemplateCatalog catalog;
    private final DocxOutlineExtractor outlines;
    private final DocumentAutomationService automation;

    public DocumentWritingService(JdbcTemplate db, DocumentService documents, TemplateCatalog catalog, DocxOutlineExtractor outlines, DocumentAutomationService automation) {
        this.db = db;
        this.documents = documents;
        this.catalog = catalog;
        this.outlines = outlines;
        this.automation = automation;
    }

    public boolean supports(String actor, String document) {
        var d = documents.document(actor, document);
        String contract = db.queryForObject("SELECT contract_version FROM bda_document_template WHERE template_id=?", String.class, d.get("template_id"));
        return TemplateV071Service.CONTRACT.equals(contract);
    }

    public Page page(String actor, String document, String sectionKey) {
        var d = documents.document(actor, document);
        String template = (String) d.get("template_id");
        if (!supports(actor, document)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "v0.7.1 양식 문서만 이 작성 화면을 사용합니다.");
        var input = documents.liveInput(actor, document);
        var definitions = db.queryForList("SELECT * FROM bda_field_definition");
        var units = automation.units();
        var readyEnglishCodes=new HashSet<>(db.queryForList("SELECT DISTINCT g.field_key FROM bda_analysis_code_group g JOIN bda_analysis_code_item i ON i.group_id=g.group_id JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id WHERE g.state='ACTIVE' AND g.test_only=FALSE AND g.scope_policy='PROJECT' AND g.selection_mode='SINGLE' AND g.field_key IS NOT NULL AND i.state='ACTIVE' AND r.output_en<>''",String.class));
        var values = new FrozenWordValues(input, Map.of("fields", definitions, "units", units));
        var byKey = new HashMap<String, Map<String, Object>>();
        for (var definition : definitions) byKey.put((String) definition.get("field_key"), definition);
        var structured = new HashMap<String, Map<String, Object>>();
        for (var row : db.queryForList("SELECT * FROM bda_study_field WHERE document_id=?", document)) structured.put((String) row.get("field_key"), row);
        var study = documents.study(actor, (String) d.get("study_id"));
        Object project = study.get("project17_id");
        var rows = db.queryForList("""
                SELECT o.occurrence_id,o.raw_marker,o.section_key,o.status,o.position_json,g.field_key,g.read_adapter_id,g.selector_json
                FROM bda_template_marker_occurrence o
                LEFT JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id
                WHERE o.template_id=? AND o.detector_version=(SELECT MAX(detector_version) FROM bda_template_marker_occurrence WHERE template_id=?)
                ORDER BY o.section_key,o.occurrence_id""", template, template);
        var bySection = new LinkedHashMap<String, List<Map<String, Object>>>();
        for (var row : rows) bySection.computeIfAbsent((String) row.get("section_key"), ignored -> new ArrayList<>()).add(row);
        var extracted = outlines.extract(catalog.original(template), "METHOD_VALIDATION_PROTOCOL");
        int primaryEnd = DocxMarkerInventory.phaseEnd(extracted);
        var permitted = TemplateV071Inventory.permittedSections(extracted, primaryEnd);
        var sections = new ArrayList<Section>();
        int confirmed = 0;
        int total = 0;
        int filled = 0;
        var keys = new LinkedHashSet<String>();
        keys.add("MVP.SCOPE.COVER");
        for (var s : extracted) keys.add(s.key());
        keys.addAll(bySection.keySet());
        var titles = new HashMap<String, DocxOutlineExtractor.Section>();
        for (var s : extracted) titles.put(s.key(), s);
        for (String key : keys) {
            var occurrences = bySection.getOrDefault(key, List.of());
            var locations = new ArrayList<Location>();
            int sectionConfirmed = 0;
            for (var o : occurrences) {
                boolean done = "CONFIRMED".equals(o.get("status")) && o.get("field_key") != null;
                if (done) sectionConfirmed++;
                var location = location(o, done, values, byKey, structured, units, readyEnglishCodes, document, project);
                if ("VALUE".equals(location.state()) || "NOT_APPLICABLE".equals(location.state())) filled++;
                locations.add(location);
            }
            confirmed += sectionConfirmed;
            total += occurrences.size();
            var outline = titles.get(key);
            boolean outsidePrimary = !key.startsWith("MVP.SCOPE.") && !permitted.contains(key);
            boolean followupPreview = outsidePrimary && primaryEnd < Integer.MAX_VALUE && occurrences.stream()
                    .anyMatch(o -> TemplateV071Inventory.followupPreview(TemplateMarkerGroups.position(o)));
            String number = outline == null ? "" : Objects.toString(outline.number(), "");
            String title = outline == null ? scopeTitle(key) : outline.title();
            int depth = outline == null ? 1 : outline.depth();
            sections.add(new Section(key, number, title, depth, outsidePrimary && !followupPreview, followupPreview,
                    sectionConfirmed, occurrences.size(), List.copyOf(locations)));
        }
        String wanted = sectionKey.isBlank() ? sections.stream().filter(s -> s.total() > 0).map(Section::key).findFirst().orElse("") : sectionKey;
        var selected = sections.stream().filter(s -> s.key().equals(wanted)).findFirst().orElse(null);
        if (!sectionKey.isBlank() && selected == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "이 문서의 목차가 아닙니다.");
        long revision = ((Number) d.get("draft_revision")).longValue();
        String codePanel = codePanel(document);
        String projectLink = project == null ? "" : "/studies/workspaces/" + project;
        return new Page(d, List.copyOf(sections), selected, revision, confirmed, total, filled, units, codePanel, projectLink);
    }

    private Location location(Map<String, Object> o, boolean done, FrozenWordValues values, Map<String, Map<String, Object>> definitions,
            Map<String, Map<String, Object>> structured, List<Map<String,Object>> units, Set<String> readyEnglishCodes, String document, Object project) {
        String id = (String) o.get("occurrence_id");
        String marker = (String) o.get("raw_marker");
        if (!done) return new Location(id, marker, "", "", "", "UNMAPPED", "", "양식 매핑에서 아직 확정되지 않은 위치입니다.", "문서 매핑", "", false, false, "", "", false, "", "", false, "", "");
        String key = (String) o.get("field_key");
        String adapter = Objects.toString(o.get("read_adapter_id"), "");
        var definition = definitions.getOrDefault(key, Map.of());
        String label = Objects.toString(definition.get("label"), key);
        String authority = Objects.toString(definition.get("authority_type"), "");
        boolean editable = !Set.of("ANALYSIS_CODE_OUTPUT","COLLECTION_ITEM","STUDY_FIELD_UNIT").contains(adapter) && authority.equals("STUDY_FIELD") && Boolean.TRUE.equals(definition.get("editable")) && !"RICH_TEXT_BLOCK".equals(definition.get("value_type"));
        var cell = TemplateV071WordRenderer.resolve(values, Map.of("occurrenceId", id, "fieldKey", key, "readAdapterId", adapter, "selector", selector(o)));
        var current = structured.getOrDefault(key, Map.of());
        String owner = owner(authority, adapter, key);
        String link = ownerLink(owner, document, project);
        if(adapter.equals("COLLECTION_ITEM"))link="/studies/documents/"+document+"/resources?role="+selector(o).get("role");
        String source=Objects.toString(selector(o).get("field_key"),key),part=adapter.equals("STUDY_FIELD_UNIT")?"UNIT":adapter.equals("STUDY_FIELD_DECIMAL")?"NUMBER":"TEXT";
        String message=cell.message();
        if(adapter.equals("ANALYSIS_CODE_OUTPUT")&&message.contains("선택되지 않았")&&!readyEnglishCodes.contains(key))message="사용 가능한 운영 분석 조건이 없습니다. 분석 조건 코드 관리에서 운영용 그룹·영문 출력 코드를 준비한 뒤 과제 공통정보의 ‘분석 조건’에서 선택하고 저장하세요.";
        if(adapter.equals("STUDY_FIELD_UNIT")&&cell.state().equals("BLOCKED"))message="‘검체 사용량 표시’에서 수치와 단위를 저장하면 같은 단위를 표시합니다.";
        String unitCode=Objects.toString(current.get("unit_code"),"");
        if(key.equals("phase1.assay_volume")&&unitCode.isBlank())unitCode=units.stream().filter(u->"VOLUME".equals(u.get("dimension_code"))&&"μL".equals(u.get("symbol"))).map(u->Objects.toString(u.get("unit_code"),"")).findFirst().orElse("");
        return new Location(id, marker, key, label, adapter, cell.state(), cell.text(), message, owner, link, owner.equals("분석 조건") || (!link.isBlank() && link.endsWith("/project-panel")), editable,
                Objects.toString(definition.get("value_type"), ""), Objects.toString(definition.get("dimension_code"), ""),
                Boolean.TRUE.equals(definition.get("na_allowed")), unitCode, Objects.toString(current.get("na_reason"), ""), editable&&!current.isEmpty(), source, part);
    }

    private static Map<String, Object> selector(Map<String, Object> o) {
        Object raw = o.get("selector_json");
        if (raw == null || raw.toString().isBlank()) return Map.of();
        return tools.jackson.databind.json.JsonMapper.builder().build().readValue(raw.toString(), Map.class);
    }

    static String owner(String authority, String adapter, String key) {
        if (adapter.equals("COLLECTION_ITEM") || adapter.equals("MATERIAL_ATTRIBUTE") || authority.equals("RESOURCE_SNAPSHOT")) return "물질·시약·기기";
        if (adapter.equals("ANALYSIS_CODE_OUTPUT") || key.startsWith("method.")) return "분석 조건";
        if (key.startsWith("person.")) return "담당자(과제)";
        if (key.startsWith("schedule.")) return "일정(과제)";
        if (authority.equals("STUDY_FIELD")) return "이 화면";
        if (authority.equals("DOCUMENT") || authority.equals("DOCUMENT_PAYLOAD") || authority.equals("TEMPLATE_META")) return "문서 정보";
        return "과제 등록";
    }

    static String ownerLink(String owner, String document, Object project) {
        return switch (owner) {
            case "물질·시약·기기" -> "/studies/documents/" + document + "/resources";
            case "분석 조건" -> project == null ? codePanel(document) : "/studies/documents/" + document + "/project-panel";
            case "문서 정보" -> "/studies/documents/" + document;
            case "과제 등록", "담당자(과제)", "일정(과제)" -> project == null ? "/studies/documents/" + document : "/studies/documents/" + document + "/project-panel";
            default -> "";
        };
    }

    /** The existing inline panel that selects project analysis codes and applies them to this document in one transaction. */
    static String codePanel(String document) {
        return "/studies/documents/" + document + "/inline-panel?kind=CODE";
    }

    private static String scopeTitle(String key) {
        return switch (key) {
            case "MVP.SCOPE.COVER" -> "표지";
            case "MVP.SCOPE.HEADER" -> "머리글";
            case "MVP.SCOPE.FOOTER" -> "바닥글";
            default -> "기타 영역";
        };
    }
}

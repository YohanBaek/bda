package com.ibc.bda.document;

import static com.ibc.bda.document.FrozenWordValues.*;

import java.util.*;
import org.w3c.dom.*;

/**
 * Fills a TEST_ONLY v0.7.1 SDT working copy from one frozen document snapshot.
 * Values come only from the snapshot and its mapping model, never from live tables.
 * Bound content controls are unwrapped so the result reads as a plain document.
 */
public final class TemplateV071WordRenderer {

    public static final String VERSION = "BDA_V071_FILL_1";
    private static final String BINDING_TAG = "bda.binding.";

    /** One bound location. state is VALUE, NOT_APPLICABLE, UNSET or BLOCKED. */
    public record Cell(String occurrenceId, String fieldKey, String adapter, String state, String text, String message) { }

    /** One repeat table: how many rows the snapshot holds and how many were written. */
    public record Table(String role, int snapshotRows, int renderedRows) { }

    public record Rendered(byte[] content, List<Cell> cells, List<Table> tables) { }

    private final DocxInspector inspector;

    public TemplateV071WordRenderer(DocxInspector inspector) {
        this.inspector = inspector;
    }

    public Rendered render(byte[] compiled, Map<String, Object> manifest, Map<String, Object> input, Map<String, Object> model) {
        String version = str(manifest.get("compilerVersion"));
        if (!Set.of(TemplateV071SdtCompiler.VERSION, TemplateV071SdtCompiler.LEGACY_VERSION,
                TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION).contains(version)) throw new IllegalArgumentException("TEMPLATE_COMPILE_VERSION_MISMATCH");
        var parts = WordProgramXml.parts(compiled);
        var doms = new TreeMap<String, Document>();
        var controls = new HashMap<String, Element>();
        for (var part : parts.entrySet()) {
            if (!part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml")) continue;
            var dom = inspector.parse(part.getValue());
            doms.put(part.getKey(), dom);
            for (var sdt : WordProgramXml.all(dom, "sdt")) controls.put(WordProgramXml.tag(sdt), sdt);
        }
        var values = new FrozenWordValues(input, model);
        var cells = new ArrayList<Cell>();
        if(!TemplateV071SdtCompiler.LEGACY_VERSION.equals(version)&&!TemplateConditionSyntax.VERSION.equals(manifest.get("conditionGrammarVersion")))throw new IllegalArgumentException("TEMPLATE_CONDITION_VERSION_MISMATCH");
        var conditions=TemplateConditionalProgram.apply(doms.values(),rows(manifest,"bindings"),values);cells.addAll(conditions.cells());
        var repeats = new LinkedHashMap<String, List<Map<String, Object>>>();
        for (var binding : rows(manifest, "bindings")) {
            if(TemplateConditionSyntax.kind(str(binding.get("directiveKind"))))continue;
            if(conditions.skippedTags().contains(str(binding.get("sdtTag")))){cells.add(new Cell(str(binding.get("occurrenceId")),str(binding.get("fieldKey")),str(binding.get("readAdapterId")),"SKIPPED","","선택하지 않은 조건 분기"));continue;}
            String collection = str(binding.get("collectionKey"));
            if (!collection.isBlank()) {
                repeats.computeIfAbsent(collection, ignored -> new ArrayList<>()).add(binding);
                continue;
            }
            var control = controls.get(str(binding.get("sdtTag")));
            if (control == null) throw new IllegalArgumentException("TEMPLATE_COMPILED_SDT_MISSING");
            var cell = resolve(values, binding);
            cells.add(cell);
            if (cell.state().equals("VALUE") || cell.state().equals("NOT_APPLICABLE")) fill(control, cell.text());
        }
        var tables = new ArrayList<Table>();
        for (var repeat : repeats.entrySet()) tables.add(repeat(repeat.getKey(), repeat.getValue(), controls, input, cells));
        for (var dom : doms.values()) unwrap(dom);
        for (var dom : doms.entrySet()) parts.put(dom.getKey(), WordProgramXml.xml(dom.getValue()));
        byte[] result = WordProgramXml.zip(parts);
        inspector.inspect(result);
        return new Rendered(result, List.copyOf(cells), List.copyOf(tables));
    }

    static Cell resolve(FrozenWordValues values, Map<String, Object> binding) {
        String id = str(binding.get("occurrenceId"));
        String key = str(binding.get("fieldKey"));
        String adapter = str(binding.get("readAdapterId"));
        try {
            if(adapter.equals("PROJECT_TEMPERATURE_LABEL")){
                var value=values.stabilityTemperature();
                return checked(new Cell(id,key,adapter,value.state(),value.text(),value.state().equals("VALUE")?"":"과제 공통정보에서 안정성 보관온도를 선택하고 새 입력 기준을 생성하세요."));
            }
            if(adapter.equals("COLLECTION_ITEM")){
                var value=values.collectionColumn(key,map(binding.get("selector")));
                return checked(new Cell(id,key,adapter,value.state(),value.text(),value.state().equals("UNSET")?"출력할 행이 없거나 이 열에 미입력 값이 있습니다.":"문서에 포함한 행의 현재 출력값입니다."));
            }
            String text = switch (adapter) {
                case "STUDY_FIELD_DECIMAL" -> values.decimalPart(key, "DECIMAL_NUMBER");
                case "STUDY_FIELD_UNIT" -> values.decimalPart(str(map(binding.get("selector")).get("field_key")), "UNIT_SYMBOL");
                default -> key.equals("phase1.calibration_display") ? values.calibrationRange() : null;
            };
            if (text != null && text.isBlank()) return new Cell(id, key, adapter, "UNSET", "", "입력값 없음");
            if (text != null) return checked(new Cell(id, key, adapter, "VALUE", text, ""));
            var value = switch (adapter) {
                case TemplateSourcePicker.ASSIGNED_OUTPUT, TemplateSourcePicker.REVISION_OUTPUT, TemplateConditionSyntax.ADAPTER ->
                        values.codeOutput(key, adapter, str(map(binding.get("selector")).get("output")));
                case "STUDY_COLUMN" -> values.studyColumn(key);
                default -> values.resolve(key);
            };
            if (value.state().equals("UNSET")) return new Cell(id, key, adapter, "UNSET", "", "입력값 없음");
            String printed = value.text();
            if (value.state().equals("VALUE") && adapter.equals("DATE_YYYY_MM_DD")) printed = dateOnly(printed);
            return checked(new Cell(id, key, adapter, value.state(), printed, ""));
        } catch (IllegalArgumentException e) {
            return new Cell(id, key, adapter, "BLOCKED", "", e.getMessage());
        }
    }

    /** New DATE inputs are ISO calendar text; retain prefix handling for historical timestamp-shaped snapshots. */
    static String dateOnly(String text) {
        if (text.matches("\\d{4}-\\d{2}-\\d{2}.*")) return text.substring(0, 10);
        return text;
    }

    /** A value that still looks like a template marker would leave the document unresolved. */
    private static Cell checked(Cell cell) {
        WordProgramXml.safeChars(cell.text());
        if (cell.text().matches("(?s).*(\\{%|%}|\\$\\$|\\{\\$).*")) return new Cell(cell.occurrenceId(), cell.fieldKey(), cell.adapter(), "BLOCKED", "", "값에 표식 문자가 있습니다.");
        return cell;
    }

    private Table repeat(String collection, List<Map<String, Object>> bindings, Map<String, Element> controls, Map<String, Object> input, List<Cell> cells) {
        String role = CollectionTableSpec.ROLES.stream().filter(r -> CollectionTableSpec.collection(r).equals(collection)).findFirst().orElseThrow(() -> new IllegalArgumentException("COLLECTION_BINDING_UNSUPPORTED"));
        var keys = CollectionTableSpec.keys(role);
        Element prototype = null;
        for (var binding : bindings) {
            var control = controls.get(str(binding.get("sdtTag")));
            if (control == null) throw new IllegalArgumentException("TEMPLATE_COMPILED_SDT_MISSING");
            Element row = ancestor(control, "tr");
            if (row == null || (prototype != null && prototype != row)) throw new IllegalArgumentException("COLLECTION_ROW_PROTOTYPE_INVALID");
            prototype = row;
        }
        var scope = map(map(input.get("phase1Resources")).get("studyCollections"));
        var data = rows(map(map(scope.get("roles")).get(role)), "rows").stream().filter(StudyCollections::included).toList();
        int rendered = 0;
        for (var row : data) {
            var copy = (Element) prototype.cloneNode(true);
            var copies = new HashMap<String, Element>();
            var found = copy.getElementsByTagNameNS(WordProgramXml.W, "sdt");
            for (int n = 0; n < found.getLength(); n++) copies.put(WordProgramXml.tag((Element) found.item(n)), (Element) found.item(n));
            var values = map(map(row.get("data")).get("cells"));
            for (var binding : bindings) {
                int index = ((Number) binding.get("cellIndex")).intValue();
                var value = map(values.get(keys.get(index)));
                String text = str(value.get("text"));
                String state = "VALUE".equals(value.get("value_state")) && !text.isBlank() ? "VALUE" : "UNSET";
                var cell = checked(new Cell(str(binding.get("occurrenceId")) + "#" + (rendered + 1), str(binding.get("fieldKey")), "COLLECTION_ITEM", state, state.equals("VALUE") ? text : "", state.equals("VALUE") ? "" : "입력값 없음"));
                cells.add(cell);
                if (cell.state().equals("VALUE")) fill(copies.get(str(binding.get("sdtTag"))), cell.text());
            }
            prototype.getParentNode().insertBefore(copy, prototype);
            rendered++;
        }
        prototype.getParentNode().removeChild(prototype);
        return new Table(role, data.size(), rendered);
    }

    private static void fill(Element control, String text) {
        WordProgramXml.plain(WordProgramXml.content(control), text);
    }

    private static Element ancestor(Element element, String name) {
        Node node = element.getParentNode();
        while (node instanceof Element e && !(name.equals(e.getLocalName()) && WordProgramXml.W.equals(e.getNamespaceURI()))) node = node.getParentNode();
        return node instanceof Element e ? e : null;
    }

    /** Replaces each bound content control by its content, innermost first. */
    private static void unwrap(Document dom) {
        var bound = WordProgramXml.all(dom, "sdt").stream().filter(s -> WordProgramXml.tag(s).startsWith(BINDING_TAG)).toList();
        for (int i = bound.size() - 1; i >= 0; i--) {
            Element sdt = bound.get(i);
            Element content = WordProgramXml.content(sdt);
            Node parent = sdt.getParentNode();
            if (content != null) {
                while (content.getFirstChild() != null) parent.insertBefore(content.getFirstChild(), sdt);
            }
            parent.removeChild(sdt);
        }
    }
}

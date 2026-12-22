package com.ibc.bda.document;

import java.util.*;

/** Source choices backed by registered fields and their reviewed lookup rules. */
final class TemplateSourcePicker {
    static final String REVISION_TABLE = "bda_analysis_code_item_revision";
    static final String REVISION_OUTPUT = "CODE_REVISION_OUTPUT";
    static final String ASSIGNED_OUTPUT = "ANALYSIS_CODE_OUTPUT";
    static final Map<String,String> CODE_OUTPUTS = outputs();

    private TemplateSourcePicker() { }

    private static Map<String,String> outputs() {
        var options = new LinkedHashMap<String,String>();
        options.put("label_ko", "코드명 (한글)");
        options.put("label_en", "코드명 (영문)");
        options.put("output_ko", "출력 문구 (한글)");
        options.put("output_en", "출력 문구 (영문)");
        return Collections.unmodifiableMap(options);
    }

    record CodeReference(TemplateSourceRules.Link link, String defaultOutput) {
        String source() { return link.fromTable() + "." + link.fromColumn(); }
        String target() { return link.toTable() + "." + link.toColumn(); }
        String outputPath(String output) { return link.toTable() + "." + output; }
        boolean revision() { return REVISION_TABLE.equals(link.toTable()); }

        boolean matches(TemplateMarkerSyntax.Marker marker) {
            if (!"REFERENCE".equals(marker.mappingType()) || !source().equals(marker.sourceColumn())) return false;
            return choices().stream().anyMatch(output -> outputPath(output).equals(marker.displayColumn()));
        }

        String outputFor(TemplateMarkerSyntax.Marker marker) {
            return matches(marker) ? marker.displayColumn().substring(link.toTable().length() + 1) : defaultOutput;
        }

        boolean canChoose(TemplateMarkerSyntax.Marker marker) {
            return revision() && !TemplateConditionSyntax.kind(marker.kind())
                    && ("ALIAS".equals(marker.mappingType()) || "COLUMN".equals(marker.mappingType()) && source().equals(marker.sourceColumn()));
        }

        private Set<String> choices() { return revision() ? CODE_OUTPUTS.keySet() : Set.of(defaultOutput); }
    }

    static CodeReference codeReference(Map<String,Object> field, Map<String,Object> selector) {
        String key = str(field.get("field_key"));
        String adapter = str(field.get("read_adapter_id"));
        var rule = TemplateOperationalSourceRules.rule(key)
                .filter(r -> r.adapter().equals(adapter) && r.physicalPath().equals(field.get("physical_source_path")))
                .filter(r -> r.link() != null && REVISION_TABLE.equals(r.link().toTable()));
        if (rule.isPresent()) return new CodeReference(rule.get().link(), rule.get().selector().get("output"));
        if (!"PROJECT_CODE_LABEL".equals(adapter)) return null;
        String group = str(selector.get("group_code"));
        var link = switch (group) {
            case "PROJECT_PERSONNEL_ROLE" -> new TemplateSourceRules.Link("bda_project_user_assignment", "role_code_id", "system_codes", "code_id");
            case "PROJECT_SCHEDULE_TYPE" -> new TemplateSourceRules.Link("bda_project_schedule", "schedule_code_id", "system_codes", "code_id");
            default -> null;
        };
        return link == null ? null : new CodeReference(link, "code_name");
    }

    static boolean matchesSource(TemplateMarkerSyntax.Marker marker, String fieldPath, CodeReference code) {
        return switch (marker.mappingType()) {
            case "COLUMN" -> fieldPath.equals(marker.sourceColumn()) || code != null && code.source().equals(marker.sourceColumn());
            case "REFERENCE" -> fieldPath.equals(marker.displayColumn()) || code != null && code.matches(marker);
            default -> true;
        };
    }

    private static final Map<String,String> TABLE_LABELS = Map.ofEntries(
            Map.entry("bda_project", "과제"), Map.entry("bda_study", "시험"),
            Map.entry("bda_study_document", "과제 문서"), Map.entry("bda_project_schedule", "과제 일정"),
            Map.entry("bda_project_user_assignment", "과제 담당자"), Map.entry("bda_analysis_code_assignment", "과제 분석 조건"),
            Map.entry("bda_study_field", "문서 입력값"), Map.entry("bda_document_resource", "문서 자재"),
            Map.entry("bda_study_resource_use", "과제 자재 사용"), Map.entry("bda_document_concentration", "검량·QC 농도"),
            Map.entry("bda_organization", "기관"), Map.entry("users", "사용자"), Map.entry("bda_unit", "단위"));

    record Field(String id, String key, String label, String path, String adapter, String selector,
                 String searchTerms, String join, String outputTable, String defaultOutput, String outputOptions) {
        public String table() { return TemplateSourcePicker.table(path); }
    }

    static Field field(Map<String,Object> entry, Map<String,Object> selector, TemplateMarkerSyntax.Marker marker, String aliases) {
        String physical = str(entry.get("physical_source_path"));
        String key = str(entry.get("field_key"));
        String label = switch (key) {
            case "study.study_no" -> "과제번호 (Study No.)";
            default -> str(entry.get("label"));
        };
        var code = codeReference(entry, selector);
        String source = code == null ? physical : code.source();
        String join = code == null ? "" : code.source() + " → " + code.target();
        String defaultOutput = code == null ? "" : code.outputFor(marker);
        String outputOptions = code != null && code.canChoose(marker) ? String.join(" ", CODE_OUTPUTS.keySet()) : "";
        String outputTable = code == null ? "" : code.link().toTable();
        String searchTerms = String.join(" ", label, key, source, physical, aliases, tableLabel(table(source)), join,
                outputOptions, outputOptions.isEmpty() ? "" : String.join(" ", CODE_OUTPUTS.values()));
        return new Field(str(entry.get("field_definition_id")), key, label, source, str(entry.get("read_adapter_id")),
                str(entry.get("selector_json")), searchTerms, join, outputTable, defaultOutput, outputOptions);
    }

    static String table(String column) {
        int separator = column.indexOf('.');
        return separator < 0 ? column : column.substring(0, separator);
    }
    static String tableLabel(String table) { return TABLE_LABELS.getOrDefault(table, table); }
    private static String str(Object value) { return Objects.toString(value, ""); }
}

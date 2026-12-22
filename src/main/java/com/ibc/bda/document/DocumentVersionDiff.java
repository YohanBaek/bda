package com.ibc.bda.document;

import java.math.BigDecimal;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Projects only saved document inputs. IDs used for alignment are independent of display labels. */
final class DocumentVersionDiff {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final DocumentUi LABELS = new DocumentUi();

    enum Source { PROJECT, PAYLOAD, CONDITION, FIELD, RICH_TEXT, COLLECTION, RESOURCE, RESOURCE_STATE, LEVEL, OTHER }

    record Item(String group, String label, String display, Object value, Source source, String key, JsonNode row) {}

    static Map<String, Item> input(JsonNode input, JsonNode mapping) {
        var items = new LinkedHashMap<String, Item>();
        var project = input.path("project");
        var study = input.path("study");
        for (String key : List.of("study_no", "title", "analyte_name", "test_product_name", "reference_product_name",
                "new_drug_state", "single_formulation_state", "concomitant_drug_state", "stability_temperature",
                "species", "matrix", "analysis_division")) {
            projectItem(items, project, study, key);
        }
        scalars(items, "과제 공통정보", study,
                "clinical_study_no", "임상시험번호", "clinical_study_title", "임상시험 제목",
                "specimen_test_no", "검체 시험번호", "service_code", "용역코드");
        var operations = project.path("operations");
        if (operations.path("schedule").isArray()) {
            for (var row : operations.path("schedule")) {
                String key = string(row, "schedule_code");
                projectEntry(items, project, "schedule:" + key, "일정", first(string(row, "code_name"), key),
                        scheduleValue(row));
            }
        } else {
            scalars(items, "일정", study, "analysis_start", "분석개시일", "experiment_start", "실험개시 예정일",
                    "experiment_end", "실험종료 예정일", "analysis_end", "분석종료 예정일");
        }
        parties(items, input, project);
        payload(items, parse(input.path("document").path("payload_json")));
        conditions(items, input.path("analysisCodes"), mapping);
        fields(items, input.path("structuredFields"), mapping);
        resources(items, input.path("phase1Resources"));
        return items;
    }

    private static void projectItem(Map<String, Item> items, JsonNode project, JsonNode study, String key) {
        String display = projectValue(project, key);
        if (display.isEmpty() && List.of("study_no", "title").contains(key) && !project.isObject()) {
            display = string(study, key);
        }
        if (display.isEmpty()) return;
        String label = switch (key) {
            case "study_no" -> "과제번호 (Study No.)";
            case "title" -> "과제명";
            case "analyte_name" -> "분석물질명";
            case "test_product_name" -> "시험약";
            case "reference_product_name" -> "대조약";
            case "new_drug_state" -> "신약 여부";
            case "single_formulation_state" -> "단일제제 여부";
            case "concomitant_drug_state" -> "병용약물 여부";
            case "stability_temperature" -> "안정성 보관온도 (실온·냉장)";
            case "species" -> "종";
            case "matrix" -> "생체매질";
            default -> "분석 구분";
        };
        put(items, "project:" + key, "과제 공통정보", label, display, projectProof(project, key, display),
                project.isObject() ? Source.PROJECT : Source.OTHER, key, project);
    }

    static Object projectProof(JsonNode project, String key, String display) {
        String organization = key.startsWith("organization:") ? key.substring("organization:".length()) : "";
        return List.of(display, string(project.path(key), "item_revision_id"),
                string(project.path(organization), "organization_id"));
    }

    static String projectValue(JsonNode project, String key) {
        if (key.startsWith("organization:")) return organizationValue(project.path(key.substring("organization:".length())));
        var operations = project.path("operations");
        if (key.startsWith("schedule:")) {
            return scheduleValue(record(operations.path("schedule"), "schedule_code", key.substring("schedule:".length())));
        }
        if (key.startsWith("personnel:")) {
            return personValue(record(operations.path("personnel"), "assignment_id", key.substring("personnel:".length())), operations);
        }
        if (List.of("species", "matrix", "analysis_division").contains(key)) {
            var code = project.path(key);
            return bilingual(first(string(code, "output_ko"), string(project, key + "_output")), string(code, "output_en"));
        }
        String value = string(project, key);
        if ("stability_temperature".equals(key)) {
            return ProjectConditions.TEMPERATURES.getOrDefault(value, state(value));
        }
        if (List.of("test_product_name", "reference_product_name").contains(key)) {
            var saved = project.path("states").path(key.equals("test_product_name") ? "testProduct" : "referenceProduct");
            if (saved.isObject()) return withState(string(saved, "state"), value, string(saved, "reason"));
        }
        return key.endsWith("_state") ? state(value) : value;
    }

    private static void parties(Map<String, Item> items, JsonNode input, JsonNode project) {
        for (var row : input.path("organizations")) {
            var data = parse(row.path("snapshot_json"));
            String role = string(row, "role_code");
            String label = switch (role) {
                case "TEST_FACILITY" -> "검체분석기관";
                case "SPONSOR" -> "의뢰기관";
                case "REFERENCE_MANUFACTURER" -> "대조약 제조원";
                default -> LABELS.label(role);
            };
            String key = "organization:" + role;
            if (project.path(role).isObject()) projectEntry(items, project, key, "기관·담당자", label, organizationValue(data));
            else show(items, key, "기관·담당자", label, organizationValue(data));
        }
        var operations = project.path("operations");
        if (operations.path("personnel").isArray()) {
            for (var row : operations.path("personnel")) {
                if (!row.path("is_active").asBoolean(false)) continue;
                String role = string(row, "role_code");
                projectEntry(items, project, "personnel:" + string(row, "assignment_id"), "기관·담당자",
                        personRole(operations, role), personValue(row, operations));
            }
        } else {
            for (var row : input.path("people")) {
                var data = parse(row.path("snapshot_json"));
                String role = string(row, "role_code");
                String label = switch (role) {
                    case "ANALYSIS_LEAD" -> "분석책임자";
                    case "OPERATIONS_LEAD" -> "운영책임자";
                    default -> LABELS.label(role);
                };
                show(items, "person:" + role, "기관·담당자", label,
                        lines("담당자", string(data, "user_name"), "계정", string(row, "user_id"),
                                "소속", string(data, "department_name"), "연락처", string(data, "email")));
            }
        }
    }

    private static void projectEntry(Map<String, Item> items, JsonNode project, String key, String group, String label,
            String display) {
        if (!display.isEmpty()) {
            put(items, key, group, label, display, projectProof(project, key, display), Source.PROJECT, key, project);
        }
    }

    private static String organizationValue(JsonNode row) {
        return lines("기관명", bilingual(string(row, "name_ko"), string(row, "name_en")),
                "주소", bilingual(string(row, "address"), string(row, "address_en")),
                "전화", string(row, "phone"), "웹 주소", string(row, "website"));
    }

    private static String scheduleValue(JsonNode row) {
        return lines("예정일", string(row, "planned_date"), "예정 상태", state(string(row, "planned_status")),
                "예정일 사유", string(row, "planned_reason"), "실제일", string(row, "actual_date"),
                "실제 상태", state(string(row, "actual_status")), "실제일 사유", string(row, "actual_reason"));
    }

    private static String personValue(JsonNode row, JsonNode operations) {
        if (row == null || !row.path("is_active").asBoolean(false)) return "";
        return lines("역할", personRole(operations, string(row, "role_code")), "담당자", string(row, "user_name"),
                "계정", string(row, "user_id"), "소속", string(row, "department_name"), "연락처", string(row, "email"),
                "시작일", string(row, "effective_from"), "종료일", string(row, "effective_to"),
                "순서", string(row, "display_order"));
    }

    private static String personRole(JsonNode operations, String role) {
        return first(string(operations.path("codeLabels"), "PROJECT_PERSONNEL_ROLE." + role), role);
    }

    private static JsonNode record(JsonNode rows, String key, String identity) {
        for (var row : rows) if (identity.equals(string(row, key))) return row;
        return null;
    }

    private static void payload(Map<String, Item> items, JsonNode payload) {
        for (String path : List.of("analyteDisplayName", "purpose", "validationScope")) {
            String key = switch (path) {
                case "analyteDisplayName" -> "method.analyte_display_name";
                case "purpose" -> "document.purpose";
                default -> "document.validation_scope";
            };
            String value = string(payload, path);
            if (!value.isEmpty()) {
                put(items, "payload:" + key, "문서 입력", LABELS.field(key, key), value, value, Source.PAYLOAD, key, payload);
            }
        }
    }

    private static void conditions(Map<String, Item> items, JsonNode assignment, JsonNode mapping) {
        var catalog = catalog(mapping, "field_key");
        for (var row : assignment.path("content").path("selections")) {
            String key = string(row, "fieldKey");
            if (key.isEmpty()) continue;
            var field = catalog.get(key);
            String id = fieldId(key, field, "");
            String label = first(string(row, "groupName"), LABELS.field(key, key));
            put(items, "condition:" + id, "분석 조건", label, conditionDisplay(row),
                    conditionValue(row), Source.CONDITION, key, assignment);
        }
    }

    static List<String> conditionValue(JsonNode row) {
        return List.of(string(row, "state"), conditionDisplay(row), string(row, "revisionId"));
    }

    private static String conditionDisplay(JsonNode row) {
        var output = row.path("output");
        return withState(string(row, "state"), bilingual(string(output, "outputKo"), string(output, "outputEn")),
                string(row, "naReason"));
    }

    private static void fields(Map<String, Item> items, JsonNode rows, JsonNode mapping) {
        var byKey = catalog(mapping, "field_key");
        var byId = catalog(mapping, "field_definition_id");
        var unitSymbols = new HashMap<String, String>();
        for (var unit : mapping.path("units")) unitSymbols.put(string(unit, "unit_code"), string(unit, "symbol"));
        for (var row : rows) {
            String key = string(row, "field_key");
            String storedId = string(row, "field_definition_id");
            var field = storedId.isEmpty() ? byKey.get(key) : byId.get(storedId);
            if (key.isEmpty()) continue;
            String id = fieldId(key, field, storedId);
            String label = first(string(field, "label"), LABELS.field(key, key));
            if (row.path("raw_ast_json").isString()) {
                String raw = string(row, "raw_display_text"), resolved = string(row, "resolved_text");
                String display = raw.equals(resolved) || resolved.isEmpty() ? raw : lines("입력 문안", raw, "출력 문안", resolved);
                put(items, "field:" + id, "문안", label, display, richValue(row), Source.RICH_TEXT, key, row);
            } else {
                var value = fieldValue(row);
                String unit = value.get(4);
                String number = value.get(2);
                String symbol = first(unitSymbols.get(unit), unit);
                String display = withState(value.get(0), first(value.get(1), value.get(3),
                        number.isEmpty() ? "" : (number + " " + symbol).stripTrailing()), value.get(5));
                put(items, "field:" + id, "문서 입력", label, display, List.of(value, display), Source.FIELD, key, row);
            }
        }
    }

    static List<String> fieldValue(JsonNode row) {
        if (row.has("value_state")) {
            return List.of(string(row, "value_state"), string(row, "value_text"), decimal(string(row, "value_decimal")),
                    string(row, "value_date"), string(row, "unit_code"), string(row, "na_reason"));
        }
        return List.of(string(row, "state"), string(row, "text"), decimal(string(row, "decimal")),
                string(row, "date"), string(row, "unitCode"), string(row, "naReason"));
    }

    static List<?> richValue(JsonNode row) {
        return List.of(string(row, "raw_display_text"), string(row, "resolved_text"),
                parse(row.path("raw_ast_json")), parse(row.path("resolved_ast_json")));
    }

    private static String fieldId(String key, JsonNode field, String storedId) {
        String recorded = first(storedId, string(field, "field_definition_id"));
        // Catalog migration assigned this identity to existing field keys.
        return recorded.isEmpty() ? StableFieldIdentity.id(key) : recorded;
    }

    private static void resources(Map<String, Item> items, JsonNode resources) {
        var roles = resources.path("studyCollections").path("roles");
        for (String role : CollectionTableSpec.ROLES) {
            for (var row : roles.path(role).path("rows")) {
                String id = string(row, "use_id"), name = collectionName(row);
                if (id.isEmpty()) continue;
                String display = collectionValue(role, row);
                put(items, "collection:" + role + ":" + id, "반복표", LABELS.resourceRole(role) + " · " + name,
                        display, collectionProof(role, row), Source.COLLECTION, role, row);
            }
        }
        var duplicates = new HashMap<String, Integer>();
        for (var row : resources.path("selections")) {
            String role = string(row, "role_code");
            if (roles.has(role)) continue; // Shared study rows are the output source for this role.
            String key = "resource:" + role + ":" + string(row, "resource_id") + ":" + string(row, "lot_id");
            var data = row.path("data");
            String display = resourceValue(row);
            put(items, key + ":" + duplicates.merge(key, 1, Integer::sum), "자재·기기",
                    LABELS.resourceRole(role) + " · " + first(string(data, "name_en"), string(data, "display_name")),
                    display, display, Source.RESOURCE, role, row);
        }
        for (var row : resources.path("states")) {
            String role = string(row, "role_code");
            if (roles.has(role) || "VALUE".equals(string(row, "value_state"))) continue;
            String display = withState(string(row, "value_state"), "", string(row, "na_reason"));
            put(items, "resource-state:" + role, "자재·기기", LABELS.resourceRole(role) + " 입력 상태",
                    display, display, Source.RESOURCE_STATE, role, row);
        }
        for (var row : resources.path("levels")) {
            String kind = string(row, "level_kind"), key = string(row, "level_key");
            String unit = first(string(row.path("unit"), "symbol"), string(row, "unit_code"));
            String display = lines("농도", (decimal(string(row, "concentration")) + " " + unit).stripTrailing(),
                    "순서", string(row, "sort_order"));
            put(items, "level:" + kind + ":" + key, "검량·QC 농도", ("QC".equals(kind) ? "QC" : "검량") + " · " + key,
                    display, List.of(display, string(row, "unit_code"), string(row, "unit_hash")), Source.LEVEL, key, row);
        }
    }

    static String collectionName(JsonNode row) {
        return first(string(row.path("data").path("cells").path("name"), "text"), string(row, "usage_key"), "행");
    }

    static String collectionValue(String role, JsonNode row) {
        var cells = row.path("data").path("cells");
        var keys = CollectionTableSpec.keys(role);
        var labels = CollectionTableSpec.labels(role);
        var result = new StringJoiner("\n");
        for (int i = 0; i < keys.size(); i++) {
            var cell = cells.path(keys.get(i));
            String value = withState(string(cell, "value_state"), string(cell, "text"), string(cell, "na_reason"));
            if (!value.isEmpty()) result.add(labels.get(i) + " · " + value);
        }
        return lines("", result.toString(), "순서", string(row, "display_order"));
    }

    static List<String> collectionProof(String role, JsonNode row) {
        var cells = row.path("data").path("cells");
        var values = new ArrayList<String>();
        for (String key : CollectionTableSpec.keys(role)) {
            var cell = cells.path(key);
            values.add(string(cell, "value_state"));
            values.add(string(cell, "text"));
            values.add(string(cell, "na_reason"));
        }
        values.add(string(row, "display_order"));
        return values;
    }

    static String resourceValue(JsonNode row) {
        var data = row.path("data");
        return lines("명칭", bilingual(string(data, "name_ko"), string(data, "name_en")),
                "분석 표시명", string(data, "display_name"), "CAS 번호", string(data, "cas_no"),
                first(string(data, "lot_label"), "Lot/Batch 번호"), string(data, "lot_number"),
                first(string(data, "quality_label"), "순도·함량"), string(data, "quality_display"),
                "모델·호기", first(string(data, "model_display"), string(data, "model")),
                "분자식", string(data, "formula"), "분자량", string(data, "molecular_weight_display"),
                "보관 조건", string(data, "storage_display"), "유효기간", string(data, "expiry_display"),
                "성적서 발급처", string(data, "coa_issuer"), "제조사", string(data, "manufacturer"),
                "제조국", string(data, "country"), "규격", string(data, "specification"),
                "순서", string(row, "sort_order"));
    }

    private static Map<String, JsonNode> catalog(JsonNode mapping, String key) {
        var result = new HashMap<String, JsonNode>();
        for (var row : mapping.path("fields")) {
            String identity = string(row, key);
            if (!identity.isEmpty()) result.put(identity, row);
        }
        return result;
    }

    private static void scalars(Map<String, Item> items, String group, JsonNode row, String... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            show(items, group + ":" + pairs[i], group, pairs[i + 1], string(row, pairs[i]));
        }
    }

    private static void show(Map<String, Item> items, String id, String group, String label, String value) {
        if (!value.isEmpty()) put(items, id, group, label, value, value, Source.OTHER, "", null);
    }

    private static void put(Map<String, Item> items, String id, String group, String label, String display, Object value,
            Source source, String key, JsonNode row) {
        items.put(id, new Item(group, label, first(display, "미입력"), value, source, key, row));
    }

    static JsonNode parse(JsonNode node) {
        if (!node.isString()) return node;
        String value = node.asString();
        return value.isBlank() ? JSON.createObjectNode() : JSON.readTree(value);
    }

    static String string(JsonNode node, String key) {
        return node == null ? "" : node.path(key).asString("");
    }

    static String first(String... values) {
        for (String value : values) if (value != null && !value.isBlank()) return value;
        return "";
    }

    static String decimal(String value) {
        return value.isEmpty() ? "" : new BigDecimal(value).stripTrailingZeros().toPlainString();
    }

    static String withState(String code, String value, String reason) {
        if (code.isEmpty() || "VALUE".equals(code)) return value;
        return lines("", state(code), "사유", reason);
    }

    private static String state(String code) {
        return switch (code) {
            case "YES" -> "예";
            case "NO" -> "아니요";
            default -> LABELS.label(code);
        };
    }

    private static String lines(String... pairs) {
        var result = new StringJoiner("\n");
        for (int i = 0; i < pairs.length; i += 2) {
            if (!pairs[i + 1].isEmpty()) result.add(pairs[i].isEmpty() ? pairs[i + 1] : pairs[i] + " · " + pairs[i + 1]);
        }
        return result.toString();
    }

    private static String bilingual(String ko, String en) {
        return ko.equals(en) || en.isEmpty() ? ko : ko.isEmpty() ? en : ko + " / " + en;
    }

    private DocumentVersionDiff() {}
}

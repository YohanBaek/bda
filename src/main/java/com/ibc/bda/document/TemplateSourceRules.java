package com.ibc.bda.document;

import java.text.Normalizer;
import java.util.*;

/**
 * Reviewed source bindings for v0.7 template markers that the generic adapters cannot read.
 * Each rule pins one field to one physical path, selector and storage column.
 * The V48 migration writes the same metadata into the field catalog; this class only verifies it.
 */
public final class TemplateSourceRules {

    /** The foreign key that proves the storage column belongs to the selected project or document. */
    public record Link(String fromTable, String fromColumn, String toTable, String toColumn) { }

    /** storageKind is TEXT or NUMBER: the JDBC type family the storage column must have. */
    public record Rule(String fieldKey, String adapter, String physicalPath, Map<String, String> selector,
                       String storagePath, String valueType, String storageKind, Link link, Set<String> markerAliases) { }

    /** Korean marker suffix to the material output key written by V22. */
    public static final Map<String, String> MATERIAL_ALIASES = materialAliases();

    private static final Map<String, Rule> RULES = rules();

    private TemplateSourceRules() { }

    public static Optional<Rule> rule(String fieldKey) {
        return Optional.ofNullable(RULES.get(fieldKey));
    }

    public static Collection<Rule> all() {
        return RULES.values();
    }

    /** Field keys a Korean alias marker may be bound to. Empty when no rule claims the alias. */
    public static Set<String> fieldsForAlias(String alias) {
        String normalized = Normalizer.normalize(Objects.toString(alias, ""), Normalizer.Form.NFC);
        var keys = new TreeSet<String>();
        for (var rule : RULES.values()) {
            if (rule.markerAliases().contains(normalized)) keys.add(rule.fieldKey());
        }
        return keys;
    }

    private static Map<String, String> materialAliases() {
        var aliases = new LinkedHashMap<String, String>();
        aliases.put("물질명", "name_en");
        aliases.put("CASNO", "cas_no");
        aliases.put("Lot번호", "lot_number");
        aliases.put("순도및수분", "quality_display");
        aliases.put("구조및분자식", "formula");
        aliases.put("분자량", "molecular_weight_display");
        aliases.put("보관조건", "storage_display");
        aliases.put("제조사", "manufacturer");
        aliases.put("CoA발급처", "coa_issuer");
        aliases.put("유효기간", "expiry_display");
        return Collections.unmodifiableMap(aliases);
    }

    private static Map<String, Rule> rules() {
        var rules = new LinkedHashMap<String, Rule>();
        var codeRevision = "bda_analysis_code_item_revision";
        add(rules, new Rule("project.species", "CODE_REVISION_OUTPUT", "bda_project.species_code_revision_id", Map.of("output", "output_ko"),
                codeRevision + ".output_ko", "TEXT", "TEXT", new Link("bda_project", "species_code_revision_id", codeRevision, "item_revision_id"), Set.of()));
        add(rules, new Rule("project.matrix", "CODE_REVISION_OUTPUT", "bda_project.matrix_code_revision_id", Map.of("output", "output_ko"),
                codeRevision + ".output_ko", "TEXT", "TEXT", new Link("bda_project", "matrix_code_revision_id", codeRevision, "item_revision_id"), Set.of()));
        for (String key : List.of("method.anticoagulant", "method.preparation_method")) {
            add(rules, new Rule(key, "ANALYSIS_CODE_OUTPUT", codeRevision + ".output_en", Map.of("field_key", key, "output", "output_en"),
                    codeRevision + ".output_en", "TEXT", "TEXT", new Link("bda_analysis_code_assignment", "item_revision_id", codeRevision, "item_revision_id"), Set.of()));
        }
        add(rules, document("protocol_no", "TEXT", null));
        add(rules, document("version_no", "NUMBER", null));
        add(rules, document("status", "TEXT", new Link("bda_study_document", "status", "bda_document_status", "code")));
        for (String column : List.of("address", "address_en", "phone", "website")) {
            add(rules, new Rule("facility." + column, "ORGANIZATION_ATTRIBUTE", "bda_organization." + column, Map.of("role", "TEST_FACILITY"),
                    "bda_organization." + column, "TEXT", "TEXT", new Link("bda_project_organization_use", "organization_id", "bda_organization", "organization_id"), Set.of()));
        }
        for (var alias : MATERIAL_ALIASES.entrySet()) {
            add(rules, material("analyte", "ANALYTE_STANDARD", alias.getValue(), "표준품_" + alias.getKey()));
            add(rules, material("istd", "INTERNAL_STANDARD", alias.getValue(), "내부표준품_" + alias.getKey()));
        }
        add(rules, material("istd", "INTERNAL_STANDARD", "display_name", "내부표준물질"));
        add(rules, studyText("phase1.stabilizer", "안정화제"));
        add(rules, studyText("phase1.quantification", "정량"));
        add(rules, studyText("phase1.regression", "회귀선및가중치"));
        var studyLink = new Link("bda_study_field", "document_id", "bda_study_document", "document_id");
        add(rules, new Rule("phase1.assay_volume", "STUDY_FIELD_DECIMAL", "bda_study_field.value_decimal", Map.of("field_key", "phase1.assay_volume"),
                "bda_study_field.value_decimal", "DECIMAL", "NUMBER", studyLink, Set.of("생체매질량")));
        add(rules, new Rule("phase1.assay_volume_unit", "STUDY_FIELD_UNIT", "bda_study_field.unit_code", Map.of("field_key", "phase1.assay_volume"),
                "bda_unit.symbol", "TEXT", "TEXT", new Link("bda_study_field", "unit_code", "bda_unit", "unit_code"), Set.of("생체매질량_단위")));
        var levelLink = new Link("bda_document_concentration", "document_id", "bda_study_document", "document_id");
        add(rules, new Rule("phase1.concentration_unit", "CONCENTRATION_UNIT", "bda_unit.symbol", Map.of(),
                "bda_unit.symbol", "TEXT", "TEXT", new Link("bda_document_concentration", "unit_code", "bda_unit", "unit_code"), Set.of()));
        add(rules, new Rule("phase1.calibration_display", "CONCENTRATION_LEVELS", "bda_document_concentration.concentration", Map.of("level_kind", "CALIBRATION"),
                "bda_document_concentration.concentration", "TEXT", "NUMBER", levelLink, Set.of("검량범위")));
        add(rules, new Rule("phase1.qc_display", "CONCENTRATION_LEVELS", "bda_document_concentration.concentration", Map.of("level_kind", "QC"),
                "bda_document_concentration.concentration", "TEXT", "NUMBER", levelLink, Set.of("품질관리시료")));
        return Collections.unmodifiableMap(rules);
    }

    private static Rule document(String column, String storageKind, Link link) {
        String path = "bda_study_document." + column;
        return new Rule("document." + column, "DOCUMENT_COLUMN", path, Map.of(), path, "TEXT", storageKind, link, Set.of());
    }

    private static Rule material(String prefix, String role, String output, String alias) {
        var link = new Link("bda_document_resource", "document_id", "bda_study_document", "document_id");
        return new Rule("material." + prefix + "." + output, "MATERIAL_ATTRIBUTE", "bda_document_resource.content_json", Map.of("role", role, "output_key", output),
                "bda_document_resource.content_json", "TEXT", "TEXT", link, Set.of(alias));
    }

    private static Rule studyText(String key, String alias) {
        var link = new Link("bda_study_field", "document_id", "bda_study_document", "document_id");
        return new Rule(key, "STUDY_FIELD_TEXT", "bda_study_field.value_text", Map.of("field_key", key), "bda_study_field.value_text", "TEXT", "TEXT", link, Set.of(alias));
    }

    private static void add(Map<String, Rule> rules, Rule rule) {
        if (rules.put(rule.fieldKey(), rule) != null) throw new IllegalStateException("Duplicate source rule: " + rule.fieldKey());
    }
}

package com.ibc.bda.document;

import java.util.*;

/** V48's historical 40 rules stay frozen; later runtime rules are versioned separately. */
public final class TemplateOperationalSourceRules {
    private TemplateOperationalSourceRules() { }
    public static final TemplateSourceRules.Rule DETECTION=new TemplateSourceRules.Rule(
            "method.detection","ANALYSIS_CODE_OUTPUT","bda_analysis_code_item_revision.output_en",
            Map.of("field_key","method.detection","output","output_en"),"bda_analysis_code_item_revision.output_en","TEXT","TEXT",
            new TemplateSourceRules.Link("bda_analysis_code_assignment","item_revision_id","bda_analysis_code_item_revision","item_revision_id"),Set.of("분석방법"));
    public static final TemplateSourceRules.Rule VALIDATION_TYPE=new TemplateSourceRules.Rule(
            "project.validation_type",TemplateConditionSyntax.ADAPTER,"bda_study.validation_type_code_revision_id",Map.of("output","output_en"),
            "bda_analysis_code_item_revision.output_en","TEXT","TEXT",new TemplateSourceRules.Link("bda_study","validation_type_code_revision_id","bda_analysis_code_item_revision","item_revision_id"),Set.of("분석구분"));
    public static final TemplateSourceRules.Rule STABILITY_TEMPERATURE=new TemplateSourceRules.Rule(
            "project.stability_temperature","PROJECT_TEMPERATURE_LABEL","bda_project.stability_temperature",Map.of("output","ko_label"),
            "bda_project.stability_temperature","TEXT","TEXT",null,Set.of("보관온도"));
    public static final List<TemplateSourceRules.Rule> MATERIAL_LABELS=List.of(
            materialLabel("analyte","ANALYTE_STANDARD","lot_label","표준품_Lot라벨"),
            materialLabel("analyte","ANALYTE_STANDARD","quality_label","표준품_순도함량라벨"),
            materialLabel("istd","INTERNAL_STANDARD","lot_label","내부표준품_Lot라벨"),
            materialLabel("istd","INTERNAL_STANDARD","quality_label","내부표준품_순도함량라벨"));
    public static final List<TemplateSourceRules.Rule> STUDY_COLUMNS=List.of(studyColumn("study_no"),studyColumn("title"));
    private static final List<TemplateSourceRules.Rule> RULES=rules();
    private static final Map<String,Set<String>> ALIASES=aliasIndex();
    private static List<TemplateSourceRules.Rule> rules(){var list=new ArrayList<>(TemplateSourceRules.all());list.add(DETECTION);list.add(VALIDATION_TYPE);list.add(STABILITY_TEMPERATURE);list.addAll(MATERIAL_LABELS);list.addAll(STUDY_COLUMNS);return list.stream().map(TemplateOperationalSourceRules::aliases).toList();}
    private static TemplateSourceRules.Rule studyColumn(String column){
        String path="bda_study."+column;
        return new TemplateSourceRules.Rule("study."+column,"STUDY_COLUMN",path,Map.of(),path,"TEXT","TEXT",null,Set.of());
    }
    private static TemplateSourceRules.Rule materialLabel(String prefix,String role,String output,String alias){
        return new TemplateSourceRules.Rule("material."+prefix+"."+output,"MATERIAL_ATTRIBUTE","bda_document_resource.content_json",
                Map.of("role",role,"output_key",output),"bda_document_resource.content_json","TEXT","TEXT",
                new TemplateSourceRules.Link("bda_document_resource","document_id","bda_study_document","document_id"),Set.of(alias));
    }
    private static Map<String,Set<String>> aliasIndex(){var index=new HashMap<String,Set<String>>();TemplateMarkerAliases.all().forEach((alias,key)->index.computeIfAbsent(alias,k->new TreeSet<>()).add(key));for(var rule:RULES)for(String alias:rule.markerAliases())index.computeIfAbsent(alias,k->new TreeSet<>()).add(rule.fieldKey());index.replaceAll((k,v)->Set.copyOf(v));return Map.copyOf(index);}
    public static Collection<TemplateSourceRules.Rule> all(){return RULES;}
    public static Optional<TemplateSourceRules.Rule> rule(String key){return RULES.stream().filter(r->r.fieldKey().equals(key)).findFirst();}
    public static Set<String> fieldsForAlias(String alias){return ALIASES.getOrDefault(java.text.Normalizer.normalize(Objects.toString(alias,""),java.text.Normalizer.Form.NFC),Set.of());}
    private static TemplateSourceRules.Rule aliases(TemplateSourceRules.Rule r){var names=new TreeSet<>(r.markerAliases());TemplateMarkerAliases.all().forEach((alias,key)->{if(key.equals(r.fieldKey()))names.add(alias);});return new TemplateSourceRules.Rule(r.fieldKey(),r.adapter(),r.physicalPath(),r.selector(),r.storagePath(),r.valueType(),r.storageKind(),r.link(),Set.copyOf(names));}
}

package com.ibc.bda.document;

import java.text.Normalizer;
import java.util.*;
import tools.jackson.databind.json.JsonMapper;

/** A shared connection retains every occurrence. Ambiguous roles and repeat prototypes stay separate. */
public final class TemplateMarkerGroups {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private TemplateMarkerGroups(){}
    public record Group(String key,List<Map<String,Object>> members) {
        public String representative(){return str(members.get(0).get("occurrence_id"));}
        public int confirmed(){return (int)members.stream().filter(TemplateMarkerGroups::confirmed).count();}
        public boolean conflict(){return members.stream().filter(TemplateMarkerGroups::confirmed).map(r->signature(binding(r))).distinct().count()>1;}
        public Map<String,Object> savedBinding(){return members.stream().filter(TemplateMarkerGroups::confirmed).map(TemplateMarkerGroups::binding).findFirst().orElse(Map.of());}
        public String token(){
            var states=new ArrayList<Map<String,Object>>();
            for(var row:members){var b=binding(row);var state=new TreeMap<String,Object>();for(String k:List.of("occurrence_id","row_revision","status","semantic_confirmed","binding_group_id","source_hash","occurrence_fingerprint","position_json"))state.put(k,row.get(k));for(String k:List.of("row_revision","field_definition_id","field_key","read_adapter_id","selector_json","catalog_revision_id","catalog_entry_hash","verification_hash","verification_json","format_id","scope_semantics"))state.put("binding_"+k,b.get(k));states.add(state);}
            return hash(JSON.writeValueAsString(Map.of("key",key,"members",states)));
        }
        public Map<String,Object> view(){
            var row=new LinkedHashMap<String,Object>(members.get(0));row.remove("_binding");row.remove("_position");
            row.put("group_key",key);row.put("occurrence_id",representative());row.put("location_count",members.size());row.put("confirmed_count",confirmed());row.put("group_conflict",conflict());
            row.put("group_status",conflict()?"연결 충돌":confirmed()==members.size()?"기술 매핑 확정":"매핑 확인 필요");row.put("group_token",token());
            row.put("field_definition_id",savedBinding().get("field_definition_id"));row.put("bound_field_key",savedBinding().get("field_key"));return row;
        }
    }
    public static List<Group> groups(String template,List<Map<String,Object>> rows){
        var grouped=new LinkedHashMap<String,List<Map<String,Object>>>();
        var ordered=new ArrayList<>(rows);ordered.sort(Comparator.comparing((Map<String,Object> r)->str(r.get("story_part"))).thenComparingInt(r->integer(position(r).get("paragraphIndex"))).thenComparing(r->str(r.get("xml_anchor"))).thenComparing(r->str(r.get("occurrence_id"))));
        for(var row:ordered)grouped.computeIfAbsent(key(template,row),ignored->new ArrayList<>()).add(row);
        return grouped.entrySet().stream().map(e->new Group(e.getKey(),List.copyOf(e.getValue()))).toList();
    }
    private static String key(String template,Map<String,Object> row){
        String raw=Normalizer.normalize(str(row.get("raw_marker")),Normalizer.Form.NFC);var marker=TemplateMarkerSyntax.parse(raw);var position=position(row);
        String context="LOCATION:"+row.get("occurrence_id"),canonical=raw;
        if(marker.valid()){
            var directive=TemplateConditionSyntax.parse(raw);if(directive.isPresent())canonical=directive.get().kind()+":"+directive.get().expected();
            if(marker.kind().equals("REPEAT_CELL"))context="REPEAT:"+str(position.get("collectionKey"))+":"+str(position.get("rowIdentity"))+":"+position.get("cellIndex");
            else {
                Set<String> keys=marker.mappingType().equals("ALIAS")?TemplateOperationalSourceRules.fieldsForAlias(marker.mapping()):physicalKeys(marker);
                if(keys.size()==1)context="FIELD:"+keys.iterator().next();
                else if(confirmed(row))context="REVIEWED_ROLE:"+signature(binding(row));
            }
        }
        return hash(JSON.writeValueAsString(List.of("SHARED_MARKER_1",template,marker.kind(),canonical,context)));
    }
    private static Set<String> physicalKeys(TemplateMarkerSyntax.Marker marker){
        String path=marker.mappingType().equals("REFERENCE")?marker.displayColumn():marker.sourceColumn();var keys=new TreeSet<String>();
        for(var rule:TemplateOperationalSourceRules.all()){
            if(path.equals(rule.physicalPath())) keys.add(rule.fieldKey());
            else if (rule.link()!=null && TemplateSourcePicker.REVISION_TABLE.equals(rule.link().toTable())
                    && new TemplateSourcePicker.CodeReference(rule.link(),rule.selector().get("output")).matches(marker)) keys.add(rule.fieldKey());
        }
        if(Set.of("bda_project.study_no","bda_project.analyte_name","bda_project.test_product_name","bda_project.reference_product_name").contains(path))keys.add(path.substring(4));return keys;
    }
    public static boolean confirmed(Map<String,Object> row){return "CONFIRMED".equals(row.get("status"))&&Boolean.TRUE.equals(row.get("semantic_confirmed"))&&!str(binding(row).get("field_definition_id")).isBlank();}
    public static Map<String,Object> binding(Map<String,Object> row){return map(row.get("_binding"));}
    public static Map<String,Object> position(Map<String,Object> row){if(row.get("_position") instanceof Map<?,?>)return map(row.get("_position"));String raw=str(row.get("position_json"));return raw.isBlank()?Map.of():JSON.readValue(raw,Map.class);}
    private static String signature(Map<String,Object> binding){var values=new TreeMap<String,Object>();for(String name:List.of("field_definition_id","read_adapter_id","selector_json","format_id"))values.put(name,binding.get(name));return JSON.writeValueAsString(values);}
    private static String str(Object value){return Objects.toString(value,"");}
    private static int integer(Object value){return value instanceof Number n?n.intValue():Integer.MAX_VALUE;}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value){return value instanceof Map<?,?>?(Map<String,Object>)value:Map.of();}
    private static String hash(String value){return TemplateV071Inventory.digest(value);}
}

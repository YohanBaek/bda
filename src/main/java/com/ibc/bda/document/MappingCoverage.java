package com.ibc.bda.document;

import java.util.*;

/** Counts distinct original blocks, including descendants. Logical common-field groups are excluded. */
final class MappingCoverage {
    private MappingCoverage(){}
    static boolean physical(Map<String,Object> block){return !"LOGICAL_GROUP".equals(block.get("anchor_kind"))&&!Objects.toString(block.get("source_locator"),"").isBlank();}
    static Map<String,Object> summarize(List<Map<String,Object>> sections,List<Map<String,Object>> blocks,List<Map<String,Object>> links,List<Map<String,Object>> bindings){
        var bySection=new HashMap<String,List<Map<String,Object>>>();var children=new HashMap<String,List<String>>();
        for(var s:sections)children.computeIfAbsent(Objects.toString(s.get("parent_id"),""),k->new ArrayList<>()).add(s.get("section_id").toString());
        for(var b:blocks){
            String id=b.get("block_id").toString();var fields=links.stream().filter(f->id.equals(f.get("block_id"))).toList();
            b.put("linked_fields",fields);b.put("linked_count",fields.size());b.put("position_count",bindings.stream().filter(p->id.equals(p.get("block_id"))).count());
            b.put("missing_position_count",fields.stream().filter(f->bindings.stream().noneMatch(p->id.equals(p.get("block_id"))&&f.get("field_key").equals(p.get("field_key")))).count());
            b.put("physical",physical(b));
            if(physical(b))bySection.computeIfAbsent(b.get("section_id").toString(),k->new ArrayList<>()).add(b);
        }
        for(var s:sections){var ids=new LinkedHashSet<String>();descendants(s.get("section_id").toString(),children,ids);var nested=new ArrayList<Map<String,Object>>();for(String id:ids)nested.addAll(bySection.getOrDefault(id,List.of()));s.putAll(count(nested));s.put("includes_children",ids.size()>1);}
        var counted=blocks.stream().filter(MappingCoverage::physical).toList();var result=new LinkedHashMap<String,Object>(count(counted));result.put("blocks",counted);return result;
    }
    private static void descendants(String id,Map<String,List<String>> children,Set<String> ids){if(!ids.add(id))return;for(String child:children.getOrDefault(id,List.of()))descendants(child,children,ids);}
    private static Map<String,Object> count(List<Map<String,Object>> blocks){
        return Map.of("total_blocks",blocks.size(),"linked_blocks",blocks.stream().filter(b->((Number)b.get("linked_count")).intValue()>0).count(),
            "fixed_blocks",blocks.stream().filter(b->"FIXED".equals(b.get("content_policy"))).count(),
            "unclassified_blocks",blocks.stream().filter(b->"UNCLASSIFIED".equals(b.get("content_policy"))).count(),
            "missing_position_blocks",blocks.stream().filter(b->((Number)b.get("missing_position_count")).longValue()>0).count());
    }
}

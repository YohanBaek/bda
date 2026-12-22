package com.ibc.bda.document;

import java.util.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class TemplateMarkerGroupsTest {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private Map<String,Object> row(String id,String raw,Map<String,Object> position){var row=new HashMap<String,Object>();row.put("occurrence_id",id);row.put("raw_marker",raw);row.put("position_json",JSON.writeValueAsString(position));row.put("row_revision",0);return row;}
    @Test void originalAliasesWithoutSpecializedRulesKeepTheirStableFieldOwnership(){
        TemplateMarkerAliases.all().forEach((alias,key)->assertTrue(TemplateOperationalSourceRules.fieldsForAlias(alias).contains(key),alias));
        assertEquals(Set.of("project.analyte_name"),TemplateOperationalSourceRules.fieldsForAlias("분석물질"));
        assertEquals(1,TemplateMarkerGroups.groups("template",List.of(row("1","$$분석물질$$",Map.of()),row("2","$$분석물질$$",Map.of()))).size());
    }
    @Test void roleAmbiguityAndRepeatPrototypesNeverMergeByTextAlone(){
        var rows=List.of(row("1","$$bda_organization.name_ko$$",Map.of()),row("2","$$bda_organization.name_ko$$",Map.of()),row("3","{%repeat=기기명%}",Map.of("collectionKey","EQUIPMENT","rowIdentity","A","cellIndex",0)),row("4","{%repeat=기기명%}",Map.of("collectionKey","EQUIPMENT","rowIdentity","B","cellIndex",0)));
        assertEquals(4,TemplateMarkerGroups.groups("template",rows).size());
    }
    @Test void conditionBranchesRemainSeparateButEquivalentQuotesAndCaseShareOneDecision(){
        var rows=List.of(row("1","{%if $$분석구분$$ == 'FULL'%}",Map.of()),row("2","{%if $$분석구분$$ == “full”%}",Map.of()),row("3","{%elseif $$분석구분$$ == 'PARTIAL'%}",Map.of()),row("4","{%endif %}",Map.of()));
        var groups=TemplateMarkerGroups.groups("template",rows);assertEquals(3,groups.size());assertEquals(2,groups.get(0).members().size());
    }
    @Test void frozenTemperatureCodesPrintKoreanLabelsAndMissingOrInvalidValuesCannotBecomeDefaults(){
        var frozen=Map.<String,Object>of("project",Map.of("stability_temperature","ROOM_TEMPERATURE"));
        assertEquals("실온",new FrozenWordValues(frozen,Map.of()).stabilityTemperature().text());
        assertEquals("냉장",new FrozenWordValues(Map.of("project",Map.of("stability_temperature","REFRIGERATED")),Map.of()).stabilityTemperature().text());
        for(String code:List.of("","UNSET","wrong")){var value=new FrozenWordValues(Map.of("project",Map.of("stability_temperature",code)),Map.of()).stabilityTemperature();assertEquals(code.equals("wrong")?"BLOCKED":"UNSET",value.state());assertEquals("",value.text());}
        assertEquals("실온",new FrozenWordValues(frozen,Map.of()).stabilityTemperature().text());
    }
}

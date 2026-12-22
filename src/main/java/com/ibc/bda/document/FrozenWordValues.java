package com.ibc.bda.document;

import java.math.BigDecimal;
import java.util.*;
import tools.jackson.databind.json.JsonMapper;

/** Resolves only the immutable input and definition snapshots, never live master tables. */
final class FrozenWordValues {
    private final Map<String,Object> input,model;
    private final JsonMapper json=JsonMapper.builder().enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    FrozenWordValues(Map<String,Object> input,Map<String,Object> model){this.input=input;this.model=model;}
    record Value(String state,String text,String source){}
    Value stabilityTemperature(){
        String code=str(map(input.get("project")).get("stability_temperature"));
        if(code.isBlank()||code.equals("UNSET"))return new Value("UNSET","","PROJECT_SNAPSHOT");
        String label=ProjectConditions.TEMPERATURES.get(code);
        return label==null?new Value("BLOCKED","","PROJECT_SNAPSHOT"):new Value("VALUE",label,"PROJECT_SNAPSHOT");
    }
    Value analysisDivision(){
        var division=map(map(input.get("project")).get("analysis_division"));
        if(division.isEmpty()||str(division.get("item_revision_id")).isBlank())return new Value("UNSET","","PROJECT_CODE_REVISION");
        String key=str(division.get("item_key")).trim().toUpperCase(Locale.ROOT);
        if(key.isBlank())return new Value("BLOCKED","","PROJECT_CODE_REVISION");
        return new Value("VALUE",key,"PROJECT_CODE_REVISION");
    }

    Value studyColumn(String key) {
        var rule = TemplateOperationalSourceRules.rule(key).filter(r -> r.adapter().equals("STUDY_COLUMN"))
                .orElseThrow(() -> new IllegalArgumentException("시험 원천 컬럼을 확인하세요."));
        return textValue(map(input.get("study")).get(rule.physicalPath().substring("bda_study.".length())), "STUDY");
    }

    Value codeOutput(String key, String adapter, String column) {
        boolean assigned = TemplateSourcePicker.ASSIGNED_OUTPUT.equals(adapter);
        String defaultColumn = assigned || TemplateConditionSyntax.ADAPTER.equals(adapter) ? "output_en" : "output_ko";
        if (column.isBlank() || column.equals(defaultColumn)) return assigned ? textValue(englishCode(key), "ANALYSIS_CODE") : resolve(key);
        if (!TemplateSourcePicker.CODE_OUTPUTS.containsKey(column)) throw new IllegalArgumentException("코드 출력 컬럼을 확인하세요.");
        if (assigned) {
            var selections = rows(map(map(input.get("analysisCodes")).get("content")), "selections");
            var selected = selections.stream().filter(s -> key.equals(s.get("fieldKey"))).findFirst().orElse(Map.of());
            String state = str(selected.get("state"));
            if (state.equals("NOT_APPLICABLE")) return na(selected.get("naReason"), Boolean.TRUE.equals(selected.get("allowNa")), "ANALYSIS_CODE");
            return textValue(state.equals("VALUE") ? map(selected.get("output")).get(column) : null, "ANALYSIS_CODE");
        }
        String code = switch (key) {
            case "project.species" -> "species";
            case "project.matrix" -> "matrix";
            case "project.validation_type" -> "analysis_division";
            default -> throw new IllegalArgumentException("과제 코드 원천을 확인하세요.");
        };
        return textValue(map(map(input.get("project")).get(code)).get(column), "PROJECT_CODE_REVISION");
    }

    private static Value textValue(Object raw, String source) {
        String text = str(raw);
        return new Value(text.isBlank() ? "UNSET" : "VALUE", text, source);
    }
    Value collectionColumn(String key,Map<String,Object> selector){
        String role=str(selector.get("role")),column=str(selector.get("output_key"));
        if(!CollectionTableSpec.field(role,column).equals(key))throw new IllegalArgumentException("반복표의 역할과 출력 열을 확인하세요.");
        var scope=map(map(input.get("phase1Resources")).get("studyCollections"));
        var selected=rows(map(map(scope.get("roles")).get(role)),"rows").stream().filter(StudyCollections::included).toList();
        if(selected.isEmpty())return new Value("UNSET","","COLLECTION_ITEM");
        var lines=new ArrayList<String>();boolean complete=true;int order=1;
        for(var row:selected){var cell=map(map(map(row.get("data")).get("cells")).get(column));String text=str(cell.get("text"));boolean filled="VALUE".equals(cell.get("value_state"))&&!text.isBlank();complete&=filled;lines.add((order++)+". "+(filled?text:"미입력"));}
        return new Value(complete?"VALUE":"UNSET",String.join("\n",lines),"COLLECTION_ITEM");
    }
    Value resolve(String key){
        var schedule=ProjectOperations.scheduleState(map(input.get("project")),key);if(!schedule.isEmpty()){String state=str(schedule.get("state"));if(state.equals("NOT_APPLICABLE"))return na(schedule.get("reason"),true,"PROJECT_SCHEDULE");return new Value(state,str(schedule.get("date")),"PROJECT_SCHEDULE");}Object owned=ProjectRegistry.resolve(map(input.get("project")),key);if(owned!=null)return owned.toString().isBlank()?new Value("UNSET","","PROJECT"):new Value("VALUE",owned.toString(),"PROJECT");
        var definition=rows(model,"fields").stream().filter(f->key.equals(f.get("field_key"))).findFirst().orElseThrow(()->new IllegalArgumentException("입력 항목 정의가 없습니다."));
        var codes=map(input.get("analysisCodes"));var content=map(codes.get("content"));
        for(var s:rows(content,"selections"))if(key.equals(s.get("fieldKey"))){String state=str(s.get("state"));if(state.equals("NOT_APPLICABLE"))return na(s.get("naReason"),Boolean.TRUE.equals(s.get("allowNa")),"ANALYSIS_CODE");if(state.equals("VALUE"))return new Value(state,str(map(s.get("output")).get("outputKo")),"ANALYSIS_CODE");if(!state.equals("UNSET"))throw new IllegalArgumentException("분석 조건 값 상태를 확인하세요.");return new Value("UNSET","","ANALYSIS_CODE");}
        String authority=str(definition.get("authority_type")),path=str(definition.get("authority_path"));Object raw=null;
        switch(authority){
            case "STUDY","CLINICAL"->raw=map(input.get("study")).get(path);
            case "PROJECT"->raw=map(input.get("project")).get(path);
            case "DOCUMENT"->raw=path.equals("version_no")?DocumentVersions.label(map(input.get("document"))):map(input.get("document")).get(path);
            case "DOCUMENT_PAYLOAD"->{var payload=map(input.get("document")).get("payload_json");raw=payload==null?null:json.readValue(payload.toString(),Map.class).get(path);}
            case "TEMPLATE_META"->raw=map(input.get("template")).get(path);
            case "ORGANIZATION_SNAPSHOT","PERSON_SNAPSHOT"->{String[] parts=path.split("\\.",2);if(parts.length!=2)throw new IllegalArgumentException("원천 경로를 확인하세요.");for(var row:rows(input,authority.equals("ORGANIZATION_SNAPSHOT")?"organizations":"people"))if(parts[0].equals(row.get("role_code")))raw=json.readValue(str(row.get("snapshot_json")),Map.class).get(parts[1]);}
            case "STUDY_FIELD"->{var found=rows(input,"structuredFields").stream().filter(f->key.equals(f.get("field_key"))).findFirst();if(found.isEmpty())return new Value("UNSET","",authority);var v=found.get();String state=str(v.get("value_state"));if(state.equals("UNSET"))return new Value(state,"",authority);if(state.equals("NOT_APPLICABLE"))return na(v.get("na_reason"),Boolean.TRUE.equals(definition.get("na_allowed")),authority);if(!state.equals("VALUE"))throw new IllegalArgumentException("값 상태를 확인하세요.");
                if("RICH_TEXT_BLOCK".equals(definition.get("value_type"))){if(!RichTextProgram.VERSION.equals(v.get("parser_version"))||v.get("raw_ast_json")==null||v.get("resolved_ast_json")==null||v.get("resolved_text")==null||v.get("source_snapshot_hash")==null)throw new IllegalArgumentException("고정된 문안과 원천 기록을 확인하세요.");return new Value("VALUE",str(v.get("resolved_text")),"RICH_TEXT_SNAPSHOT");}String type=str(definition.get("value_type"));raw=v.get(type.equals("DECIMAL")?"value_decimal":type.equals("DATE")?"value_date":"value_text");if(type.equals("DECIMAL")){String unit=str(v.get("unit_code"));var u=rows(model,"units").stream().filter(x->unit.equals(x.get("unit_code"))).findFirst().orElseThrow(()->new IllegalArgumentException("스냅샷에 단위 정의가 없습니다."));if(!Boolean.TRUE.equals(u.get("is_active"))||!(u.containsKey("definition_state")?"ACTIVE".equals(u.get("definition_state")):"APPROVED".equals(u.get("approval_status")))||!Objects.equals(u.get("dimension_code"),definition.get("dimension_code")))throw new IllegalArgumentException("스냅샷 단위의 정의 상태·차원을 확인하세요.");raw=new BigDecimal(str(raw)).stripTrailingZeros().toPlainString()+" "+str(u.get("symbol"));}}
            case "RESOURCE_SNAPSHOT"->raw=resourceValue(map(input.get("phase1Resources")),path);
            case "DERIVED"->throw new IllegalArgumentException("계산·파생 항목의 출력 규칙은 후속 검증 대상입니다.");
            default->throw new IllegalArgumentException("지원하지 않는 원천입니다.");
        }
        return raw==null||raw.toString().isBlank()?new Value("UNSET","",authority):new Value("VALUE",raw.toString(),authority);
    }
    /**
     * Business default (2026-12-11): the calibration range prints "lowest ~ highest unit" from the frozen calibration levels.
     * Returns "" when no calibration level was entered.
     */
    String calibrationRange(){
        var levels=rows(map(input.get("phase1Resources")),"levels").stream().filter(l->"CALIBRATION".equals(l.get("level_kind"))).toList();
        if(levels.isEmpty())return "";
        var lowest=levels.stream().min(Comparator.comparing((Map<String,Object> l)->new BigDecimal(str(l.get("concentration"))))).orElseThrow();
        var highest=levels.stream().max(Comparator.comparing((Map<String,Object> l)->new BigDecimal(str(l.get("concentration"))))).orElseThrow();
        String symbol=str(map(lowest.get("unit")).get("symbol"));
        String range=str(lowest.get("concentration"))+" ~ "+str(highest.get("concentration"));
        return symbol.isBlank()?range:range+" "+symbol;
    }
    String decimalPart(String key,String format){
        var value=resolve(key);if(!"VALUE".equals(value.state()))throw new IllegalArgumentException("숫자·단위 분리 출력은 입력된 수치가 필요합니다.");
        var definition=rows(model,"fields").stream().filter(f->key.equals(f.get("field_key"))).findFirst().orElseThrow();
        if(!"STUDY_FIELD".equals(definition.get("authority_type"))||!"DECIMAL".equals(definition.get("value_type")))throw new IllegalArgumentException("숫자·단위 분리는 수치 입력 항목에만 적용하세요.");
        var row=rows(input,"structuredFields").stream().filter(f->key.equals(f.get("field_key"))).findFirst().orElseThrow();
        if("DECIMAL_NUMBER".equals(format))return new BigDecimal(str(row.get("value_decimal"))).stripTrailingZeros().toPlainString();
        if(!"UNIT_SYMBOL".equals(format))throw new IllegalArgumentException("숫자·단위 출력 형식을 확인하세요.");
        return rows(model,"units").stream().filter(u->Objects.equals(u.get("unit_code"),row.get("unit_code"))).map(u->str(u.get("symbol"))).findFirst().orElseThrow();
    }
    String englishCode(String key){
        if(Set.of("project.species","project.matrix").contains(key)){
            String name=key.substring("project.".length());var project=map(input.get("project"));
            String output=str(map(project.get(name)).get("output_en"));
            if(!output.isBlank())return output;
        }
        var selected=rows(map(map(input.get("analysisCodes")).get("content")),"selections").stream().filter(s->Objects.equals(s.get("fieldKey"),key)&&"VALUE".equals(s.get("state"))).findFirst().orElseThrow(()->new IllegalArgumentException("영문 출력에 사용할 분석 조건이 선택되지 않았습니다. 과제 공통정보의 ‘분석 조건’에서 코드를 선택하고 저장하세요."));
        String output=str(map(selected.get("output")).get("outputEn"));if(output.isBlank())throw new IllegalArgumentException("고정 코드의 영문 출력이 없습니다.");return output;
    }
    private Value na(Object reason,boolean allowed,String source){if(!allowed||str(reason).isBlank())throw new IllegalArgumentException("해당 없음 정책·사유를 확인하세요.");return new Value("NOT_APPLICABLE","해당 없음 ("+reason+")",source);}
    static Object resourceValue(Map<String,Object> source,String path){if(!path.contains("."))return source.get(path);String[] p=path.split("\\.",2);var rows=rows(source,"selections").stream().filter(r->p[0].equals(r.get("role_code"))).toList();if(p[1].equals("__count"))return rows.isEmpty()?null:rows.size()+"행";return rows.isEmpty()?null:map(rows.get(0).get("data")).get(p[1]);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object o){return o instanceof Map<?,?>?(Map<String,Object>)o:Map.of();}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Map<String,Object> o,String key){return o.get(key) instanceof List<?>?(List<Map<String,Object>>)o.get(key):List.of();}
    static String str(Object o){return Objects.toString(o,"");}
}

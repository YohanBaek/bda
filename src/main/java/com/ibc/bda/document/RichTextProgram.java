package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

/** A bounded, flat program. Values supplied by adapters are emitted once and never parsed. */
public final class RichTextProgram {
    public static final String FORMAT="BDA_RICH_TEXT_V2",VERSION="BDA_RICH_TEXT_V2.1";
    public static final int MAX_CHARACTERS=20_000,MAX_TOKENS=100;
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private static final Set<String> MARKS=Set.of("BOLD","ITALIC","UNDERLINE","SUPERSCRIPT","SUBSCRIPT");
    private RichTextProgram(){}
    public record Source(String fieldId,String fieldKey,String alias,String catalogId,String value,Map<String,Object> snapshot){}
    public record Result(String rawAst,String rawDisplay,String resolvedAst,String resolvedText,String dependencies,String sourceHash){}

    /** Converts only a newly supplied display string. Historical saved values never pass through here. */
    public static Map<String,Object> parseDisplay(String input,Function<String,Source> aliases) {
        xmlText(input);limit(input);var nodes=new ArrayList<Map<String,Object>>();int position=0;
        while(position<input.length()) {
            int start=input.indexOf("$$",position);
            if(start<0){text(nodes,input.substring(position));break;}
            text(nodes,input.substring(position,start));int end=input.indexOf("$$",start+2);
            if(end<0)fail("INVALID_TEXT_TOKEN","닫히지 않은 $$ 표식이 있습니다. 항목 삽입 기능으로 다시 선택하세요.");
            String alias=input.substring(start+2,end);if(!alias.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+"))fail("INVALID_TEXT_TOKEN","등록된 항목 경로만 사용할 수 있습니다.");
            Source s=aliases.apply(alias);nodes.add(ref(s));position=end+2;
        }
        return Map.of("format",FORMAT,"nodes",nodes);
    }
    public static Result evaluate(Map<String,Object> input,Function<Map<String,Object>,Source> references,String sourceHash) {
        exact(input,Set.of("format","nodes"));if(!FORMAT.equals(input.get("format"))||!(input.get("nodes") instanceof List<?>))fail("INVALID_TEXT_AST","지원하는 문안 형식을 확인하세요.");
        var original=(List<?>)input.get("nodes");if(original.size()>1500)fail("TEXT_LENGTH_EXCEEDED","문안 구성 요소가 너무 많습니다.");
        var raw=new ArrayList<Map<String,Object>>();var resolved=new ArrayList<Map<String,Object>>();var dependencies=new LinkedHashMap<String,Map<String,Object>>();var display=new StringBuilder();var output=new StringBuilder();int tokens=0;
        for(Object object:original) {
            if(!(object instanceof Map<?,?>))fail("INVALID_TEXT_AST","문안 구성 요소를 확인하세요.");
            @SuppressWarnings("unchecked") var node=(Map<String,Object>)object;
            String type=Objects.toString(node.get("type"),"");var marks=marks(node.get("marks"));
            switch(type) {
                case "TEXT","LITERAL_MARKER" -> {
                    exact(node,Set.of("type","text","marks"));if(!(node.get("text") instanceof String))fail("INVALID_TEXT_AST","문안 문자열을 확인하세요.");String value=(String)node.get("text");xmlText(value);
                    if(type.equals("TEXT")&&(value.contains("$$")||value.contains("{{")||value.contains("{$")))fail("UNSUPPORTED_TEXT_SYNTAX","변수는 항목 삽입 기능을 사용하세요. 표식 자체는 문자 표식으로 입력하세요.");
                    if(type.equals("LITERAL_MARKER")&&(value.length()>200||!value.startsWith("$$")||!value.endsWith("$$")))fail("INVALID_LITERAL_MARKER","문자 표식은 $$로 시작하고 끝나야 합니다.");
                    raw.add(span(type,value,marks));resolved.add(span("TEXT",value,marks));display.append(value);output.append(value);
                }
                case "LINE_BREAK" -> {exact(node,Set.of("type"));raw.add(Map.of("type",type));resolved.add(Map.of("type",type));display.append('\n');output.append('\n');}
                case "FIELD_REF" -> {
                    exact(node,Set.of("type","field_definition_id","field_key","display_alias","catalog_revision_id","marks"));if(++tokens>MAX_TOKENS)fail("TOKEN_LIMIT_EXCEEDED","문안 한 개에는 변수 100개까지 사용할 수 있습니다.");
                    Source source=references.apply(node);xmlText(source.value());var canonical=ref(source);if(!marks.isEmpty())canonical.put("marks",marks);raw.add(canonical);resolved.add(span("TEXT",source.value(),marks));
                    display.append("$$").append(source.alias()).append("$$");output.append(source.value());
                    String key=source.fieldId();var dependency=dependencies.computeIfAbsent(key,ignored->{var d=new TreeMap<String,Object>(source.snapshot());d.put("field_definition_id",source.fieldId());d.put("field_key",source.fieldKey());d.put("catalog_revision_id",source.catalogId());d.put("resolved_fragment",source.value());d.put("occurrences",0);return d;});dependency.put("occurrences",((Number)dependency.get("occurrences")).intValue()+1);
                }
                default -> fail("UNSUPPORTED_TEXT_NODE","허용되지 않은 문안 구성 요소입니다.");
            }
            limit(display.toString());limit(output.toString());
        }
        String a=JSON.writeValueAsString(new TreeMap<>(Map.of("format",FORMAT,"nodes",raw))),b=JSON.writeValueAsString(new TreeMap<>(Map.of("format",FORMAT,"nodes",resolved))),d=JSON.writeValueAsString(dependencies.values());
        if(a.getBytes(StandardCharsets.UTF_8).length>256_000||d.getBytes(StandardCharsets.UTF_8).length>512_000)fail("TEXT_LENGTH_EXCEEDED","문안 또는 원천 기록의 저장 한도를 초과했습니다.");
        return new Result(a,display.toString(),b,output.toString(),d,sourceHash);
    }
    private static Map<String,Object> ref(Source source){var node=new TreeMap<String,Object>();node.put("type","FIELD_REF");node.put("field_definition_id",source.fieldId());node.put("field_key",source.fieldKey());node.put("display_alias",source.alias());node.put("catalog_revision_id",source.catalogId());return node;}
    private static Map<String,Object> span(String type,String text,List<String> marks){var node=new TreeMap<String,Object>();node.put("type",type);node.put("text",text);if(!marks.isEmpty())node.put("marks",marks);return node;}
    private static List<String> marks(Object value){if(value==null)return List.of();if(!(value instanceof List<?>))fail("UNSUPPORTED_TEXT_FORMAT","문안 서식을 확인하세요.");var result=new TreeSet<String>();for(Object mark:(List<?>)value){if(!(mark instanceof String)||!MARKS.contains(mark))fail("UNSUPPORTED_TEXT_FORMAT","굵게·기울임·밑줄·위/아래 첨자만 사용할 수 있습니다.");result.add(mark.toString());}if(result.contains("SUPERSCRIPT")&&result.contains("SUBSCRIPT"))fail("UNSUPPORTED_TEXT_FORMAT","위 첨자와 아래 첨자를 동시에 지정할 수 없습니다.");return List.copyOf(result);}
    private static void text(List<Map<String,Object>> nodes,String value){if(!value.isEmpty())nodes.add(Map.of("type","TEXT","text",value));}
    private static void exact(Map<String,Object> value,Set<String> allowed){if(!allowed.containsAll(value.keySet()))fail("UNSUPPORTED_TEXT_ATTRIBUTE","허용되지 않은 문안 속성이 있습니다.");}
    private static void limit(String value){if(value.codePointCount(0,value.length())>MAX_CHARACTERS)fail("TEXT_LENGTH_EXCEEDED","문안 한 개는 공백과 변수를 포함하여 20,000자까지 입력할 수 있습니다.");}
    public static void xmlText(String value){if(value==null)fail("INVALID_TEXT_AST","문안 문자열이 필요합니다.");for(int i=0;i<value.length();){int cp=value.codePointAt(i);if(!(cp==9||cp==10||cp==13||cp>=32&&cp<=0xD7FF||cp>=0xE000&&cp<=0xFFFD||cp>=0x10000&&cp<=0x10FFFF))fail("INVALID_XML_CHARACTER","Word에서 사용할 수 없는 제어 문자가 포함되어 있습니다.");i+=Character.charCount(cp);}}
    public static void fail(String code,String message){throw new FieldCatalogError(HttpStatus.UNPROCESSABLE_ENTITY,code,message);}
}

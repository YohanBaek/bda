package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** A sealed review covers content, never mutable workflow state or JDBC timestamp formatting. */
public final class AnalysisCodeIntegrity {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private AnalysisCodeIntegrity(){}
    public static String group(Map<String,Object> row){return selected(row,"group_id","group_key","name_ko","field_key","selection_mode","scope_policy","allow_not_applicable","source_hash");}
    public static String revision(Map<String,Object> row){return selected(row,"item_revision_id","item_id","revision_no","label_ko","label_en","output_ko","output_en","valid_from","valid_to","attributes_json","content_hash","reason","created_by");}
    private static String selected(Map<String,Object> row,String... keys){var values=new TreeMap<String,String>();for(String key:keys)values.put(key,Objects.toString(row.get(key),""));return hash(JSON.writeValueAsString(values));}
    public static String hash(String text){return DocxInspector.hash(text.getBytes(StandardCharsets.UTF_8));}
    public static void conflict(String message){throw new ResponseStatusException(HttpStatus.CONFLICT,message);}
}

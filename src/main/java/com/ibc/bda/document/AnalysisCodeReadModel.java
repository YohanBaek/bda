package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Reads only pinned assignment bytes. A new master revision never changes an old document. */
@Component
public class AnalysisCodeReadModel {
    private final JdbcTemplate db;private final JsonMapper json=JsonMapper.builder().build();
    public AnalysisCodeReadModel(JdbcTemplate db){this.db=db;}
    public Map<String,Object> set(String id,String study){
        var rows=db.queryForList("SELECT * FROM bda_analysis_assignment_set WHERE assignment_set_id=? AND study_id=?",id,study);
        if(rows.isEmpty())AnalysisCodeIntegrity.conflict("과제의 분석 조건 기록을 찾을 수 없습니다.");var row=rows.get(0);String content=(String)row.get("content_json");
        if(!AnalysisCodeIntegrity.hash(content).equals(row.get("sha256")))AnalysisCodeIntegrity.conflict("분석 조건 기록의 무결성을 확인하세요.");
        var parsed=json.readValue(content,new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});
        if(!study.equals(parsed.get("studyId"))||!id.equals(parsed.get("assignmentSetId")))AnalysisCodeIntegrity.conflict("분석 조건 기록의 소속이 일치하지 않습니다.");
        var result=new LinkedHashMap<String,Object>();result.put("assignmentSetId",id);result.put("revision",row.get("assignment_revision"));result.put("sha256",row.get("sha256"));result.put("content",parsed);return result;
    }
    @SuppressWarnings("unchecked") public List<Map<String,Object>> selections(Map<String,Object> set){if(set.isEmpty())return List.of();return (List<Map<String,Object>>)((Map<String,Object>)set.get("content")).get("selections");}
    public Map<String,Object> document(String id){var rows=db.queryForList("SELECT study_id,analysis_assignment_set_id FROM bda_study_document WHERE document_id=?",id);if(rows.isEmpty()||rows.get(0).get("analysis_assignment_set_id")==null)return Map.of();return set((String)rows.get(0).get("analysis_assignment_set_id"),(String)rows.get(0).get("study_id"));}
    public Optional<Map<String,Object>> field(String document,String field){return selections(document(document)).stream().filter(s->field.equals(s.get("fieldKey"))).findFirst();}
    @SuppressWarnings("unchecked") public Map<String,Object> value(Map<String,Object> selection){var result=new LinkedHashMap<String,Object>();result.put("state",selection.get("state"));result.put("text",selection.get("state").equals("VALUE")?((Map<String,Object>)selection.get("output")).get("outputKo"):"");result.put("decimal","");result.put("date","");result.put("unitCode","");result.put("naReason",selection.get("naReason"));return result;}
}

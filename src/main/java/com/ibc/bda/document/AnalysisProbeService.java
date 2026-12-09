package com.ibc.bda.document;

import java.util.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** Four G2a-1 representative locations and explicit mock values; not a condition-rule evaluator. */
@Service
public class AnalysisProbeService {
    private final JdbcTemplate db;private final DocumentService documents;private final AnalysisConditionService conditions;private final JsonMapper json=JsonMapper.builder().build();
    public AnalysisProbeService(JdbcTemplate db,DocumentService documents,AnalysisConditionService conditions){this.db=db;this.documents=documents;this.conditions=conditions;}
    public Map<String,Object> report(String actor,String study,String template,String trial){
        documents.study(actor,study);var linked=db.queryForList("SELECT d.document_id,t.* FROM bda_study_document d JOIN bda_document_template t ON t.template_id=d.template_id WHERE d.study_id=? AND d.template_id=? AND d.document_type='METHOD_VALIDATION_PROTOCOL'",study,template);if(linked.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"이 과제의 MVP 양식을 선택하세요.");var t=linked.get(0);
        Map<String,Object> values=trial.isBlank()?Map.of():json.readValue(conditions.trialJson(actor,study,trial),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){});
        var sections=db.queryForList("SELECT * FROM bda_template_section WHERE template_id=? ORDER BY sort_order,section_id",template);var blocks=db.queryForList("SELECT b.*,s.section_key,s.scope,s.title,s.display_number,s.outline_level,s.sort_order section_order FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? AND b.source_locator<>'' ORDER BY s.sort_order,b.sort_order",template);var probes=new ArrayList<Map<String,Object>>();
        var cover=blocks.stream().filter(b->b.get("scope").equals("COVER")&&b.get("preview_json").toString().contains("[종]")&&b.get("preview_json").toString().contains("[생체 매질]")).findFirst();
        probes.add(probe("COVER_CODES","표지 · 종과 생체 매질","BDA_MVP_COVER_CODES",cover.orElse(Map.of()),Map.of("SPECIES",selection(values,"SPECIES"),"MATRIX",selection(values,"MATRIX"))));
        var summary=blocks.stream().filter(b->b.get("section_key").toString().endsWith(".METHOD_SUMMARY")&&b.get("block_type").equals("TABLE")).findFirst();
        probes.add(probe("SUMMARY_ANTICOAGULANT","4장 · 항응고제","BDA_MVP_SUMMARY_ANTICOAG",summary.orElse(Map.of()),selection(values,"ANTICOAGULANT")));
        var calibration=blocks.stream().filter(b->b.get("section_key").toString().endsWith(".CALIB_QC_PREP")&&b.get("block_type").equals("TABLE")).findFirst();
        probes.add(probe("CALIBRATION_ROWS","7.3 · 검량 농도 반복표","BDA_MVP_CALIBRATION_ROWS",calibration.orElse(Map.of()),Map.of("rows",values.getOrDefault("calibrationRows",List.of()),"calculationExecuted",false)));
        var concomitant=sections.stream().filter(s->s.get("scope").equals("BODY")&&s.get("title").toString().replace(" ","").contains("병용약물효과")).findFirst();
        var source=new LinkedHashMap<String,Object>();if(concomitant.isPresent()){source.putAll(concomitant.get());source.put("section_order",source.get("sort_order"));source.put("block_id","");int level=((Number)source.get("outline_level")).intValue(),order=((Number)source.get("sort_order")).intValue();var next=sections.stream().filter(s->s.get("scope").equals("BODY")&&((Number)s.get("sort_order")).intValue()>order&&((Number)s.get("outline_level")).intValue()<=level).findFirst();source.put("end_before_source",next.map(s->s.get("source_locator")).orElse("END_OF_BODY"));}
        probes.add(probe("CONCOMITANT_SECTION","9.12 · 병용약물효과 절 모의 표시","BDA_MVP_CONCOMITANT_SECTION",source,Map.of("scenario",values.getOrDefault("sectionScenario","UNSET"),"ruleExecuted",false)));
        return Map.of("purpose","G2A1_MAPPING_PROBE_ONLY","businessApproved",false,"templateId",template,"templateHash",t.get("sha256"),"outlineRevision",t.get("outline_revision"),"trialId",trial,"probes",probes,"located",probes.stream().filter(p->Boolean.TRUE.equals(p.get("located"))).count(),"required",4);
    }
    private Map<String,Object> probe(String key,String title,String anchor,Map<String,Object> source,Object value){var p=new LinkedHashMap<String,Object>();p.put("key",key);p.put("title",title);p.put("anchorName",anchor);p.put("located",!source.isEmpty());p.put("source",source.getOrDefault("source_locator",""));p.put("sectionId",source.getOrDefault("section_id",""));p.put("blockId",source.getOrDefault("block_id",""));p.put("sectionKey",source.getOrDefault("section_key",""));p.put("endBeforeSource",source.getOrDefault("end_before_source",""));p.put("value",value);p.put("valueJson",json.writeValueAsString(value));return p;}
    @SuppressWarnings("unchecked") private Object selection(Map<String,Object> trial,String group){return ((Map<String,Object>)trial.getOrDefault("selections",Map.of())).getOrDefault(group,Map.of("state","UNSET"));}
}

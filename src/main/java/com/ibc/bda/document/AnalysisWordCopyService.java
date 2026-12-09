package com.ibc.bda.document;

import java.util.*;import com.ibc.bda.foundation.FoundationService;
import org.springframework.http.HttpStatus;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AnalysisWordCopyService {
    private final JdbcTemplate db;private final FoundationService foundation;private final DocumentService documents;private final TemplateCatalog templates;private final AnalysisProbeService probes;private final AnalysisConditionService conditions;private final AnalysisWordCopyEngine engine;private final AutomationAudit audit;
    private final JsonMapper json=JsonMapper.builder().build();
    public AnalysisWordCopyService(JdbcTemplate db,FoundationService foundation,DocumentService documents,TemplateCatalog templates,AnalysisProbeService probes,AnalysisConditionService conditions,AnalysisWordCopyEngine engine,AutomationAudit audit){this.db=db;this.foundation=foundation;this.documents=documents;this.templates=templates;this.probes=probes;this.conditions=conditions;this.engine=engine;this.audit=audit;}
    public List<Map<String,Object>> history(String actor,String study){documents.study(actor,study);return db.queryForList("SELECT c.copy_id,c.engine_version,c.trial_id,c.template_hash,c.trial_hash,c.created_by,c.created_at,o.sha256 FROM bda_analysis_word_copy c JOIN bda_storage_object o ON o.object_id=c.object_id WHERE c.study_id=? ORDER BY c.created_at DESC,c.copy_id DESC LIMIT 30",study);}
    @Transactional public String generate(String actor,String study,Map<String,String> form){
        foundation.require(actor,"studies","WRITE");documents.study(actor,study);db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);
        String template=DocumentService.required(form,"templateId",36),trial=DocumentService.required(form,"trialId",36);var rows=db.queryForList("SELECT * FROM bda_document_template WHERE template_id=? FOR UPDATE",template);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var t=rows.get(0);if(!"CLEARED".equals(t.get("inspection_status")))bad("파일 검사를 통과한 MVP 양식만 사용할 수 있습니다.");
        if(!Objects.equals(form.get("templateHash"),t.get("sha256"))||DocumentService.revision(form)!=((Number)t.get("outline_revision")).longValue())throw new ResponseStatusException(HttpStatus.CONFLICT,"양식 또는 매핑 구조가 바뀌었습니다. 새로고침 후 생성하세요.");
        String trialJson=conditions.trialJson(actor,study,trial),trialHash=AnalysisCodeIntegrity.hash(trialJson);
        var prior=db.queryForList("SELECT copy_id FROM bda_analysis_word_copy WHERE study_id=? AND template_id=? AND trial_id=? AND outline_revision=? AND engine_version=?",study,template,trial,t.get("outline_revision"),AnalysisWordCopyEngine.VERSION);if(!prior.isEmpty())return (String)prior.get(0).get("copy_id");
        AnalysisWordCopyEngine.Result result;try{result=engine.generate(templates.original(template),probes.report(actor,study,template,trial));}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,e.getMessage());}
        String id=FoundationService.id(),object=FoundationService.id();var manifest=new TreeMap<>(result.manifest());manifest.put("trialHash",trialHash);manifest.put("templateId",template);String content=json.writeValueAsString(manifest);
        db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",object,result.bytes(),DocxInspector.hash(result.bytes()),result.bytes().length);
        String change=audit.record(actor,"ANALYSIS_WORD_TEST_COPY",template,null,study,null,"","",Map.of(),Map.of("copyId",id,"manifest",manifest),FoundationService.registrationReason(true,form.get("reason")),List.of());
        db.update("INSERT INTO bda_analysis_word_copy(copy_id,study_id,template_id,trial_id,engine_version,template_hash,trial_hash,outline_revision,object_id,manifest_json,manifest_sha256,change_id,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",id,study,template,trial,AnalysisWordCopyEngine.VERSION,t.get("sha256"),trialHash,t.get("outline_revision"),object,content,AnalysisCodeIntegrity.hash(content),change,actor);return id;
    }
    public Map<String,Object> record(String actor,String study,String copy){documents.study(actor,study);var rows=db.queryForList("SELECT c.*,o.content,o.sha256 FROM bda_analysis_word_copy c JOIN bda_storage_object o ON o.object_id=c.object_id WHERE c.study_id=? AND c.copy_id=?",study,copy);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);var row=rows.get(0);if(!DocxInspector.hash((byte[])row.get("content")).equals(row.get("sha256"))||!AnalysisCodeIntegrity.hash(row.get("manifest_json").toString()).equals(row.get("manifest_sha256")))throw new ResponseStatusException(HttpStatus.CONFLICT,"검증 사본의 무결성을 확인하세요.");var m=json.readTree(row.get("manifest_json").toString());if(!row.get("sha256").equals(m.path("outputHash").asString()))throw new ResponseStatusException(HttpStatus.CONFLICT,"검증 증적과 출력 해시가 다릅니다.");return row;}
    private void bad(String message){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}

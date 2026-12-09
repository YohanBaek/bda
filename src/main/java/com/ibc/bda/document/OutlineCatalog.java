package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;
import com.ibc.bda.foundation.FoundationService;

/** Draft structure expansion on existing versioned originals. Never deletes/replaces a previous outline. */
@Service
public class OutlineCatalog {
    private final JdbcTemplate db;private final TemplateCatalog templates;private final DocxOutlineExtractor extractor;private final AutomationAudit audit;private final TransactionTemplate tx;
    private final JsonMapper json=JsonMapper.builder().build();
    public OutlineCatalog(JdbcTemplate db,TemplateCatalog templates,DocxOutlineExtractor extractor,AutomationAudit audit,PlatformTransactionManager tm){this.db=db;this.templates=templates;this.extractor=extractor;this.audit=audit;tx=new TransactionTemplate(tm);}
    public int importCandidates(String actor,String template,String reason){return tx.execute(status->{
        var t=db.queryForMap("SELECT * FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
        if(!Set.of("METHOD_VALIDATION_PROTOCOL","SAMPLE_ANALYSIS_PROTOCOL").contains(t.get("document_type")))throw new IllegalArgumentException("보고서 목차·매핑은 독립 검토 전 보류 상태입니다.");
        if(!"DRAFT".equals(t.get("status"))||!"CLEARED".equals(t.get("inspection_status")))throw new IllegalArgumentException("검사된 초안 템플릿에서만 목차 후보를 추출할 수 있습니다.");
        int existing=db.queryForObject("SELECT COUNT(*) FROM bda_template_section WHERE template_id=?",Integer.class,template);if(existing>0)return existing;
        var sections=extractor.extract(templates.original(template),(String)t.get("document_type"));var ids=new HashMap<String,String>();int blockCount=0;
        for(var s:sections){String id=FoundationService.id();ids.put(s.key(),id);db.update("INSERT INTO bda_template_section(section_id,template_id,section_key,anchor_start,anchor_end,parent_id,scope,display_number,title,outline_level,sort_order,source_locator,source_hash) VALUES(?,?,?,'','',?,?,?,?,?,?,?,?)",id,template,s.key(),s.parentKey().isBlank()?null:ids.get(s.parentKey()),s.scope(),s.number(),s.title(),s.depth(),s.order(),s.locator(),s.hash());
            String firstBlock="";for(var b:s.blocks()){String bid=FoundationService.id();if(firstBlock.isBlank())firstBlock=bid;db.update("INSERT INTO bda_template_block(block_id,section_id,block_key,block_type,sort_order,label,source_locator,source_hash,preview_json) VALUES(?,?,?,?,?,?,?,?,?)",bid,id,b.key(),b.type(),blockCount++,b.label(),b.locator(),b.hash(),json.writeValueAsString(b.preview()));}
            if(s.scope().equals("BODY")&&!firstBlock.isBlank()){
                List<String> fields=s.key().endsWith(".PURPOSE")?List.of("document.purpose"):s.key().endsWith(".METHOD_SUMMARY")?List.of("method.analyte_display_name","method.summary"):s.key().endsWith(".RECORDS")?List.of("facility.name_ko","records.retention_duration","records.retention_note"):s.key().endsWith(".SIGNATURES")?List.of("person.analysis_lead","person.operations_lead"):s.key().endsWith(".SCHEDULE")?List.of("study.analysis_start","study.experiment_start","study.experiment_end","study.analysis_end"):List.of();
                for(String field:fields)db.update("INSERT INTO bda_template_section_field(link_id,section_id,block_id,field_key,sort_order) VALUES(?,?,?,?,?)",FoundationService.id(),id,firstBlock,field,fields.indexOf(field));
            }
            if(!s.scope().equals("BODY")){
                String bid=FoundationService.id();db.update("INSERT INTO bda_template_block(block_id,section_id,block_key,block_type,sort_order,label,source_locator,source_hash,preview_json,anchor_kind) VALUES(?,?,?,'PARAGRAPH',?,?,?,?,?,'LOGICAL_GROUP')",bid,id,s.key()+".BLK.COMMON_FIELDS",-1,"공통 항목 연결 (Word 위치는 별도 검토)","","",json.writeValueAsString(Map.of("text","공통 필드는 한 원천 값에 연결됩니다. 이 그룹은 실제 Word 앵커가 아닙니다.","candidateOnly",true)));
                List<String> fields=s.scope().equals("COVER")?List.of("study.title","study.study_no","study.clinical_study_no","study.clinical_study_title","document.protocol_no","document.version_no","method.analyte_display_name","facility.name_ko","sponsor.name_ko"):s.scope().equals("HEADER")?List.of("document.protocol_no","method.analyte_display_name"):List.of("template.form_no","template.effective_date","facility.name_en");
                for(String field:fields)db.update("INSERT INTO bda_template_section_field(link_id,section_id,block_id,field_key,sort_order) VALUES(?,?,?,?,?)",FoundationService.id(),id,bid,field,fields.indexOf(field));
            }
        }
        db.update("INSERT INTO bda_field_dependency(dependency_id,template_id,source_field_key,derived_field_key,dependency_type) VALUES(?,?,'method.analyte_display_name','method.summary','DISPLAY')",FoundationService.id(),template);
        db.update("UPDATE bda_document_template SET outline_revision=outline_revision+1,row_revision=row_revision+1 WHERE template_id=?",template);
        audit.record(actor,"OUTLINE_CANDIDATES_IMPORT",template,null,null,"","",Map.of("sections",0),Map.of("sections",sections.size(),"blocks",blockCount,"sourceHash",t.get("sha256"),"state","PROPOSED"),FoundationService.registrationReason(true,reason),List.of());return sections.size();
    });}
    public int refreshUntouchedNumbers(String actor,String template,String reason){return tx.execute(status->{
        var t=db.queryForMap("SELECT * FROM bda_document_template WHERE template_id=? FOR UPDATE",template);if(!t.get("status").equals("DRAFT")||!t.get("inspection_status").equals("CLEARED"))throw new IllegalArgumentException("검사된 초안 후보만 교정할 수 있습니다.");
        var extracted=extractor.extract(templates.original(template),(String)t.get("document_type"));int count=0;
        for(var candidate:extracted){if(!candidate.scope().equals("BODY"))continue;var rows=db.queryForList("SELECT * FROM bda_template_section WHERE template_id=? AND source_locator=? AND source_hash=? AND review_state='PROPOSED' AND row_revision=0",template,candidate.locator(),candidate.hash());
            if(rows.size()!=1)continue;var old=rows.get(0);if(old.get("display_number").equals(candidate.number()))continue;
            db.update("UPDATE bda_template_section SET display_number=?,row_revision=row_revision+1 WHERE section_id=? AND row_revision=0",candidate.number(),old.get("section_id"));
            var impacts=new ArrayList<Map<String,Object>>();for(String document:db.queryForList("SELECT document_id FROM bda_study_document WHERE template_id=? AND status='DRAFT'",String.class,template)){int changed=db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1 WHERE document_id=? AND section_id=?",document,old.get("section_id"));if(changed==0)db.update("INSERT INTO bda_section_data_state(document_id,section_id,state) VALUES(?,?,'RECHECK_REQUIRED')",document,old.get("section_id"));db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE document_id=?",document);impacts.add(Map.of("document_id",document,"section_id",old.get("section_id")));}
            audit.record(actor,"OUTLINE_NUMBER_EXTRACTION_FIX",template,null,null,(String)old.get("section_key"),"",Map.of("displayNumber",old.get("display_number")),Map.of("displayNumber",candidate.number(),"stableKey",old.get("section_key")),reason,impacts);count++;
        }
        if(count>0)db.update("UPDATE bda_document_template SET outline_revision=outline_revision+1,row_revision=row_revision+1 WHERE template_id=?",template);return count;
    });}
}

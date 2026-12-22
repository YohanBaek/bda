package com.ibc.bda.document;

import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Immutable originals. Registration never implies template or business approval. */
@Service
public class TemplateCatalog {
    public static final Map<String,String> FORMS=Map.of("METHOD_VALIDATION_PROTOCOL","BPF/ANA/D/023_05","METHOD_VALIDATION_REPORT","BPF/ANA/D/024_06","SAMPLE_ANALYSIS_PROTOCOL","BPF/ANA/D/031_05","SAMPLE_ANALYSIS_REPORT","BPF/ANA/D/032_06");
    private final JdbcTemplate db;private final DocxInspector inspector;private final TransactionTemplate tx;
    private final JsonMapper json=JsonMapper.builder().build();
    public TemplateCatalog(JdbcTemplate db,DocxInspector inspector,PlatformTransactionManager tm){this.db=db;this.inspector=inspector;tx=new TransactionTemplate(tm);}
    public String register(String actor,String type,String formNo,LocalDate effective,int revision,String filename,byte[] content) {
        if(type==null||!FORMS.containsKey(type)||!FORMS.get(type).equals(formNo))throw TemplateRegistrationError.invalid("TEMPLATE_FORM_INVALID","문서 유형에 맞는 양식번호를 확인하세요.");
        if(effective==null||effective.getYear()<1||effective.getYear()>9999)throw TemplateRegistrationError.invalid("TEMPLATE_EFFECTIVE_DATE_REQUIRED","발효일을 입력하세요.");
        if(revision<1||revision>9999)throw TemplateRegistrationError.invalid("TEMPLATE_REVISION_INVALID","새 버전 번호는 1~9999로 입력하세요.");
        if(filename==null||filename.length()>200||filename.contains("/")||filename.contains("\\")||!filename.toLowerCase(Locale.ROOT).endsWith(".docx"))throw TemplateRegistrationError.invalid("TEMPLATE_FILENAME_INVALID","DOCX 파일명을 확인하세요.");
        if(content==null)throw TemplateRegistrationError.invalid("TEMPLATE_DOCX_INVALID","등록할 DOCX 파일을 선택하세요.");
        DocxInspector.Inspection report;
        try{report=inspector.inspect(content);}catch(IllegalArgumentException e){throw TemplateRegistrationError.invalid("TEMPLATE_DOCX_INVALID",e.getMessage());}
        var observedDates=(Collection<?>)report.summary().get("effectiveDates");
        if(!observedDates.isEmpty()&&!observedDates.contains(effective.toString()))throw TemplateRegistrationError.invalid("TEMPLATE_EFFECTIVE_DATE_MISMATCH","입력한 발효일("+effective+")이 원본 발효일("+String.join(", ",observedDates.stream().map(Object::toString).toList())+")과 다릅니다. 원본의 발효일과 일치하도록 입력하세요.");
        boolean literalMetadata=((Collection<?>)report.summary().get("formNumbers")).contains(formNo)&&observedDates.contains(effective.toString());
        boolean mappedMetadata=metadataPlaceholders(content,filename,formNo);
        if(!literalMetadata&&!mappedMetadata)throw TemplateRegistrationError.invalid("TEMPLATE_METADATA_MISSING","원본에서 양식번호·발효일 또는 해당 메타데이터 출력 표식을 확인하지 못했습니다. 원본의 꼬리말을 확인하세요.");
        String hash=DocxInspector.hash(content);
        // Persist only the bounded inspection summary; detailed paragraphs can be re-inspected on demand.
        var evidence=new TreeMap<String,Object>(report.summary());
        evidence.put("registrationMetadataSource",literalMetadata?"ORIGINAL_LITERAL":"EXPLICIT_METADATA_WITH_FOOTER_MARKERS");
        evidence.put("registeredFormNo",formNo);evidence.put("registeredEffectiveDate",effective.toString());
        String inspection=json.writeValueAsString(evidence);
        return tx.execute(status->{
            var existing=db.queryForList("SELECT template_id,sha256 FROM bda_document_template WHERE document_type=? AND form_no=? AND effective_date=? AND template_revision=?",type,formNo,effective,revision);
            if(!existing.isEmpty()){if(hash.equals(existing.get(0).get("sha256")))return (String)existing.get(0).get("template_id");throw new TemplateRegistrationError(org.springframework.http.HttpStatus.CONFLICT,"TEMPLATE_VERSION_EXISTS","같은 버전의 원본을 교체할 수 없습니다. 새 템플릿 버전을 등록하세요.");}
            String id=UUID.randomUUID().toString(),object=UUID.randomUUID().toString();
            db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",object,content,hash,content.length);
            String inspectionStatus=((Number)report.summary().get("unsafeHyperlinks")).intValue()>0?"QUARANTINED":"CLEARED";
            db.update("INSERT INTO bda_document_template(template_id,document_type,form_no,effective_date,template_revision,storage_object_id,sha256,file_name,section_count,inspection_json,inspection_status,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",id,type,formNo,effective,revision,object,hash,filename,report.summary().get("sections"),inspection,inspectionStatus,actor);
            for(var asset:report.assets())db.update("INSERT INTO bda_template_asset(asset_id,template_id,asset_role,part_name,sha256) VALUES(?,?,'ORIGINAL_IMAGE',?,?)",UUID.randomUUID().toString(),id,asset.get("part"),asset.get("sha256"));
            db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,'TEMPLATE_REGISTER','DOCUMENT_TEMPLATE',?,?,?)",UUID.randomUUID().toString(),actor,id,"원본 불변 등록; 검사="+inspectionStatus+"; sha256="+hash,"신규저장");
            if (hash.equals(TemplateV071Service.BASELINE_HASH))
                db.update("UPDATE bda_document_template SET contract_version='V071',mapping_scope='P1',lifecycle_state='ACTIVE',mapping_approval_state='DRAFT',official_release_allowed=FALSE,test_enabled=FALSE WHERE template_id=?", id);
            return id;
        });
    }
    public byte[] original(String id) {
        var row=db.queryForMap("SELECT s.content,s.sha256,t.sha256 template_hash FROM bda_storage_object s JOIN bda_document_template t ON t.storage_object_id=s.object_id WHERE t.template_id=?",id);
        byte[] content=(byte[])row.get("content");String hash=DocxInspector.hash(content);
        if(!hash.equals(row.get("sha256"))||!hash.equals(row.get("template_hash")))throw new IllegalStateException("원본 무결성 검증에 실패했습니다.");return content;
    }
    public DocxInspector.Inspection inspect(String id){return inspector.inspect(original(id));}
    private boolean metadataPlaceholders(byte[] content,String filename,String formNo){
        if(!filename.equals(formNo.replace('/','-')+"_Template.docx"))return false;
        for(var part:WordProgramXml.parts(content).entrySet())if(part.getKey().matches("word/footer[0-9]+\\.xml")){
            String text=WordProgramXml.text(inspector.parse(part.getValue()).getDocumentElement());
            if(text.contains("$$bda_document_template.form_no$$")&&text.contains("$$bda_document_template.effective_date$$"))return true;
        }
        return false;
    }
}

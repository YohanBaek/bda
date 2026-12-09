package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static com.ibc.bda.document.FrozenWordValues.*;

/** Immutable native page caches. Page/field coordinates supplement, never replace, XML mappings. */
@Service
public class WordPreviewService {
    private final JdbcTemplate db;private final FoundationService foundation;private final TemplateCatalog templates;private final DocumentService documents;
    private final WordProgramSource programSource;private final WordProgramStore programs;private final MappingSnapshotCatalog snapshots;
    private final WordPreviewRenderer renderer;private final AutomationAudit audit;private final TransactionTemplate tx;
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private record Source(String template,String mode,String document,String output,String compile,String object,String hash,byte[] bytes,Map<String,Object> manifest){
        String key(){return AnalysisCodeIntegrity.hash(template+":"+mode+":"+Objects.toString(document,"")+":"+Objects.toString(output,"")+":"+object+":"+hash+":"+WordPreviewRenderer.PROFILE);}
    }
    public WordPreviewService(JdbcTemplate db,FoundationService foundation,TemplateCatalog templates,DocumentService documents,WordProgramSource programSource,WordProgramStore programs,MappingSnapshotCatalog snapshots,WordPreviewRenderer renderer,AutomationAudit audit,PlatformTransactionManager tm){
        this.db=db;this.foundation=foundation;this.templates=templates;this.documents=documents;this.programSource=programSource;this.programs=programs;this.snapshots=snapshots;this.renderer=renderer;this.audit=audit;this.tx=new TransactionTemplate(tm);
    }
    private boolean can(String actor,String menu,String action){try{foundation.require(actor,menu,action);return true;}catch(ResponseStatusException ex){if(ex.getStatusCode().value()==403)return false;throw ex;}}
    private Map<String,Object> template(String actor,String id,String document,boolean write){
        if(document==null||document.isBlank())foundation.require(actor,"document-mappings",write?"WRITE":"VIEW");else{foundation.require(actor,"studies",write?"WRITE":"VIEW");documents.document(actor,document);}
        return db.queryForList("SELECT * FROM bda_document_template WHERE template_id=?",id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private Source resolve(String actor,String id,String mode,String document,String output,boolean write){
        if(!Set.of("SOURCE","WORKING","OUTPUT").contains(mode))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"미리보기 종류를 확인하세요.");
        if(!mode.equals("OUTPUT")&&(document!=null&&!document.isBlank()||output!=null&&!output.isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if(mode.equals("OUTPUT")&&(document==null||document.isBlank()||output==null||output.isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var t=template(actor,id,document,write);
        if(mode.equals("SOURCE")){
            if(!"CLEARED".equals(t.get("inspection_status")))throw new ResponseStatusException(HttpStatus.CONFLICT,"검사에 통과한 양식에서 미리보기를 생성하세요.");
            byte[] bytes=templates.original(id);return new Source(id,mode,null,null,null,str(t.get("storage_object_id")),DocxInspector.hash(bytes),bytes,Map.of());
        }
        if(mode.equals("WORKING")){
            var state=programs.frozen(id);if(!"COMPILED_TEST_ONLY".equals(state.get("state")))throw new ResponseStatusException(HttpStatus.CONFLICT,"매핑을 저장한 뒤 시험용 작업본을 먼저 생성하세요.");
            var c=programs.compile(id,str(state.get("compileId")));return new Source(id,mode,null,null,str(c.get("compile_id")),str(c.get("word_object_id")),str(c.get("word_hash")),(byte[])c.get("content"),map(state.get("manifest")));
        }
        var rows=db.queryForList("SELECT o.*,s.content,s.sha256 storage_hash FROM bda_snapshot_word_output o JOIN bda_storage_object s ON s.object_id=o.word_object_id WHERE o.output_id=? AND o.document_id=? AND o.template_id=?",output,document,id);
        if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);var row=rows.get(0);byte[] bytes=(byte[])row.get("content");if(!DocxInspector.hash(bytes).equals(row.get("storage_hash")))throw new IllegalStateException("출력 파일 무결성 오류");
        String raw=snapshots.content(str(row.get("mapping_snapshot_id")));if(!AnalysisCodeIntegrity.hash(raw).equals(row.get("mapping_hash")))throw new IllegalStateException("출력 매핑 무결성 오류");
        return new Source(id,mode,document,output,null,str(row.get("word_object_id")),str(row.get("storage_hash")),bytes,map(map(JSON.readValue(raw,Map.class).get("wordProgram")).get("manifest")));
    }
    public Map<String,Object> outputScope(String actor,String document,String output){
        documents.document(actor,document);return db.queryForList("SELECT template_id FROM bda_snapshot_word_output WHERE document_id=? AND output_id=?",document,output).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    public Map<String,Object> model(String actor,String id,String mode,String document,String output){
        var t=template(actor,id,document,false);var result=new LinkedHashMap<String,Object>();result.put("template",t);result.put("mode",mode);result.put("documentId",Objects.toString(document,""));result.put("outputId",Objects.toString(output,""));result.put("available",renderer.available());
        result.put("canGenerate",can(actor,mode.equals("OUTPUT")?"studies":"document-mappings","WRITE"));result.put("canEdit",mode.equals("SOURCE")&&"METHOD_VALIDATION_PROTOCOL".equals(t.get("document_type"))&&"DRAFT".equals(t.get("status"))&&can(actor,"document-mappings","WRITE"));
        Source source=null;String notice="";try{source=resolve(actor,id,mode,document,output,false);}catch(ResponseStatusException ex){if(ex.getStatusCode().value()!=409)throw ex;notice=ex.getReason();}
        result.put("notice",notice);result.put("sourceHash",source==null?"":source.hash());result.put("sourceReference",source==null?"":source.object());
        var targets=new ArrayList<Map<String,Object>>();var fields=new HashMap<String,Map<String,Object>>();List<Map<String,Object>> maps=List.of();
        if(source!=null){
            if(mode.equals("SOURCE")){
                for(var target:rows(programSource.inspect(source.bytes()),"targets"))if(!"TABLE_CELL".equals(target.get("kind")))targets.add(new TreeMap<>(target));
                maps=db.queryForList("SELECT * FROM bda_word_program_map WHERE template_id=? AND is_active=TRUE",id);
                for(var field:db.queryForList("SELECT field_key,label,field_definition_id FROM bda_field_definition"))fields.put(str(field.get("field_key")),field);
            }else{
                maps=rows(source.manifest(),"maps");for(var mapping:maps)targets.add(new TreeMap<>(JSON.readValue(str(mapping.get("locator_json")),Map.class)));
                for(var field:rows(source.manifest(),"fields"))fields.put(str(field.get("field_key")),field);
            }
        }
        var saved=new HashMap<String,Map<String,Object>>();for(var mapping:maps)saved.put(str(mapping.get("target_key")),mapping);
        boolean configured=db.queryForObject("SELECT COUNT(*) FROM bda_word_program_config WHERE template_id=?",Integer.class,id)>0;
        long revision=mode.equals("SOURCE")?((Number)programs.config(id).get("row_revision")).longValue():source==null?0:((Number)source.manifest().getOrDefault("programRevision",0)).longValue();result.put("programRevision",revision);
        for(var target:targets){
            var mapping=saved.getOrDefault(str(target.get("targetKey")),Map.of());String key=str(mapping.get("field_key"));var field=fields.getOrDefault(key,Map.of());target.put("mapped",!mapping.isEmpty());target.put("fieldKey",key);target.put("fieldLabel",field.getOrDefault("label",mapping.get("repeat_source")==null?"":mapping.get("repeat_source").equals("REAGENT")?"과제 시약 사용 목록":"과제 기기 사용 목록"));
            target.put("fieldId",str(mapping.get("field_definition_id")));target.put("catalogId",str(mapping.get("catalog_revision_id")));target.put("format",str(mapping.get("format_code")));target.put("mapId",str(mapping.get("map_id")));
            target.put("editable",Boolean.TRUE.equals(result.get("canEdit"))&&configured&&Boolean.TRUE.equals(target.get("inPhase"))&&CollectionWordProgram.eligible(target));
        }
        result.put("configured",configured);result.put("targets",targets);var empty=Map.<String,Object>of("state","NONE","job_state","NONE");Map<String,Object> job=empty,ready=empty;
        if(source!=null){
            job=db.queryForList("SELECT render_snapshot_id,state,job_state,progress_pages,page_count,error_code,error_message,created_at_utc,completed_at_utc FROM bda_template_render_snapshot WHERE request_key=? ORDER BY created_at_utc DESC,render_snapshot_id DESC LIMIT 1",source.key()).stream().findFirst().orElse(empty);
            ready=db.queryForList("SELECT render_snapshot_id,state,job_state,page_count,render_engine_version,source_sha256,created_at_utc FROM bda_template_render_snapshot WHERE request_key=? AND job_state='READY' AND state='READY' ORDER BY created_at_utc DESC,render_snapshot_id DESC LIMIT 1",source.key()).stream().findFirst().orElse(empty);
        }
        result.put("job",job);result.put("render",ready);result.put("pages",ready==empty?List.of():db.queryForList("SELECT page_index,page_label,image_width,image_height FROM bda_template_render_page WHERE render_snapshot_id=? ORDER BY page_index",ready.get("render_snapshot_id")));
        result.put("locations",ready==empty?List.of():db.queryForList("SELECT DISTINCT target_key,page_index FROM bda_word_preview_box WHERE render_snapshot_id=? ORDER BY target_key,page_index",ready.get("render_snapshot_id")));
        return result;
    }
    public Map<String,Object> request(String actor,String id,String mode,String document,String output,boolean force){
        if(!renderer.available())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"현재 환경에 Word 미리보기 엔진이 연결되지 않았습니다.");
        return tx.execute(status->{
            db.queryForList("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",id);var source=resolve(actor,id,mode,document,output,true);
            var existing=db.queryForList("SELECT render_snapshot_id,state,job_state FROM bda_template_render_snapshot WHERE request_key=? AND (job_state IN ('QUEUED','RUNNING') OR (?=FALSE AND job_state='READY')) ORDER BY created_at_utc DESC,render_snapshot_id DESC LIMIT 1",source.key(),force);
            if(!existing.isEmpty())return existing.get(0);if(db.queryForObject("SELECT COUNT(*) FROM bda_template_render_snapshot WHERE job_state IN ('QUEUED','RUNNING')",Integer.class)>=4)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"미리보기 작업이 진행 중입니다. 잠시 후 다시 시도하세요.");
            String render=FoundationService.id();db.update("INSERT INTO bda_template_render_snapshot(render_snapshot_id,template_id,source_sha256,render_engine_version,state,source_mode,source_object_id,source_compile_id,source_output_id,source_document_id,request_key,requested_by,job_state) VALUES(?,?,?,?,'PENDING_ENGINE',?,?,?,?,?,?,?,'QUEUED')",render,id,source.hash(),WordPreviewRenderer.PROFILE,mode,source.object(),source.compile(),source.output(),source.document(),source.key(),actor);
            audit.record(actor,"WORD_PREVIEW_REQUEST",id,document,null,null,null,Map.of(),Map.of("renderId",render,"sourceMode",mode,"sourceHash",source.hash()),"신규저장",List.of());return Map.of("render_snapshot_id",render,"state","PENDING_ENGINE","job_state","QUEUED");
        });
    }
    public boolean runPending(){
        if(!renderer.available())return false;
        db.update("UPDATE bda_template_render_snapshot SET state='FAILED',job_state='FAILED',error_code='WORD_PREVIEW_INTERRUPTED',error_message='이전 미리보기 작업이 중단되었습니다. 다시 생성하세요.',completed_at_utc=CURRENT_TIMESTAMP WHERE job_state='RUNNING' AND heartbeat_at_utc<?",Timestamp.from(Instant.now().minusSeconds(900)));
        var job=tx.execute(status->{var rows=db.queryForList("SELECT * FROM bda_template_render_snapshot WHERE job_state='QUEUED' ORDER BY created_at_utc,render_snapshot_id LIMIT 1 FOR UPDATE");if(rows.isEmpty())return Map.<String,Object>of();var row=rows.get(0);String token=FoundationService.id();db.update("UPDATE bda_template_render_snapshot SET job_state='RUNNING',worker_token=?,heartbeat_at_utc=CURRENT_TIMESTAMP WHERE render_snapshot_id=? AND job_state='QUEUED'",token,row.get("render_snapshot_id"));row.put("worker_token",token);return row;});
        if(job.isEmpty())return false;String render=str(job.get("render_snapshot_id")),actor=str(job.get("requested_by"));
        try{
            var source=resolve(actor,str(job.get("template_id")),str(job.get("source_mode")),nullable(job.get("source_document_id")),nullable(job.get("source_output_id")),true);if(!source.key().equals(job.get("request_key")))throw new IllegalStateException("WORD_PREVIEW_SOURCE_CHANGED");
            var rendered=renderer.render(new WordPreviewRenderer.Input(source.bytes(),source.mode(),source.manifest()),(done,total)->{
                if(db.update("UPDATE bda_template_render_snapshot SET progress_pages=?,page_count=?,heartbeat_at_utc=CURRENT_TIMESTAMP WHERE render_snapshot_id=? AND worker_token=? AND job_state='RUNNING'",done,total,render,job.get("worker_token"))!=1)throw new IllegalStateException("WORD_PREVIEW_INTERRUPTED");
            });
            tx.execute(status->{var locked=db.queryForMap("SELECT * FROM bda_template_render_snapshot WHERE render_snapshot_id=? FOR UPDATE",render);if(!"RUNNING".equals(locked.get("job_state"))||!Objects.equals(job.get("worker_token"),locked.get("worker_token")))throw new IllegalStateException("WORD_PREVIEW_INTERRUPTED");
                var current=resolve(actor,source.template(),source.mode(),source.document(),source.output(),true);if(!source.key().equals(current.key()))throw new IllegalStateException("WORD_PREVIEW_SOURCE_CHANGED");publish(actor,render,source,rendered);return null;
            });
        }catch(Exception error){
            String code=Objects.toString(error.getMessage(),"");if(!code.matches("WORD_PREVIEW_[A-Z_]+"))code="WORD_PREVIEW_RENDER_FAILED";
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Word preview failed: render={}, code={}, cause={}",render,code,error.getClass().getSimpleName());
            String detail=code.equals("WORD_PREVIEW_SOURCE_CHANGED")?"원본 또는 작업본이 변경되었습니다. 최신 기준으로 다시 생성하세요.":code.equals("WORD_PREVIEW_TIMEOUT")?"Word 미리보기 제한 시간을 초과했습니다. 파일을 확인한 후 다시 시도하세요.":"Word 미리보기를 생성하지 못했습니다. Word 설치·파일 상태를 확인한 후 다시 시도하세요.";
            db.update("UPDATE bda_template_render_snapshot SET state='FAILED',job_state='FAILED',error_code=?,error_message=?,completed_at_utc=CURRENT_TIMESTAMP WHERE render_snapshot_id=? AND worker_token=? AND job_state='RUNNING'",code,detail,render,job.get("worker_token"));
        }
        return true;
    }
    private void publish(String actor,String render,Source source,WordPreviewRenderer.Rendered rendered){
        var result=rendered.result();if(result.pages().isEmpty()||result.pages().size()>200||rendered.targets().size()>2000)throw new IllegalArgumentException("WORD_PREVIEW_OUTPUT_LIMIT");
        var allowed=new HashSet<String>();for(var target:rendered.targets())if(!allowed.add(str(target.get("targetKey"))))throw new IllegalArgumentException("WORD_PREVIEW_UNKNOWN_TARGET");
        var normalized=new TreeMap<Integer,List<Map<String,Object>>>();var counters=new HashMap<String,Integer>();
        for(var box:result.boxes()){
            if(!allowed.contains(box.targetKey())||box.page()<0||box.page()>=result.pages().size())throw new IllegalArgumentException("WORD_PREVIEW_UNKNOWN_TARGET");
            BigDecimal x=decimal(box.x()),y=decimal(box.y()),width=decimal(Math.min(box.width(),1-box.x())),height=decimal(Math.min(box.height(),1-box.y()));if(width.signum()<=0||height.signum()<=0)continue;
            int ordinal=counters.merge(box.targetKey()+":"+box.page(),1,Integer::sum);var row=new TreeMap<String,Object>();row.put("target_key",box.targetKey());row.put("ordinal",ordinal);row.put("box_x",x);row.put("box_y",y);row.put("box_width",width);row.put("box_height",height);normalized.computeIfAbsent(box.page(),k->new ArrayList<>()).add(row);
        }
        var located=new HashSet<String>();for(var list:normalized.values())for(var box:list)located.add(str(box.get("target_key")));
        for(var target:rendered.targets())db.update("INSERT INTO bda_word_preview_target(render_snapshot_id,target_key,story_part,target_kind,source_path,location_state,location_message) VALUES(?,?,?,?,?,?,?)",render,target.get("targetKey"),str(target.get("part")),str(target.get("kind")),str(target.get("startPath")),located.contains(target.get("targetKey"))?"LOCATED":"UNLOCATED",located.contains(target.get("targetKey"))?"":str(target.getOrDefault("locationMessage","실제 표시 위치 확인 필요")));
        var pageProofs=new ArrayList<Map<String,Object>>();int index=0;
        for(var page:result.pages()){
            if(page.index()!=index++||page.width()<1||page.height()<1||page.png().length>8*1024*1024)throw new IllegalArgumentException("WORD_PREVIEW_OUTPUT_LIMIT");String object=store(page.png());
            db.update("INSERT INTO bda_template_render_page(render_snapshot_id,page_index,image_object_id,page_label,image_width,image_height) VALUES(?,?,?,?,?,?)",render,page.index(),object,page.label(),page.width(),page.height());
            var list=normalized.getOrDefault(page.index(),List.of());for(var box:list)db.update("INSERT INTO bda_word_preview_box(render_snapshot_id,target_key,page_index,ordinal,box_x,box_y,box_width,box_height) VALUES(?,?,?,?,?,?,?,?)",render,box.get("target_key"),page.index(),box.get("ordinal"),box.get("box_x"),box.get("box_y"),box.get("box_width"),box.get("box_height"));
            pageProofs.add(Map.of("page_index",page.index(),"sha256",DocxInspector.hash(page.png()),"width",page.width(),"height",page.height(),"boxes_hash",boxHash(list)));
        }
        String pdf=store(result.pdf());var manifest=new TreeMap<String,Object>();manifest.put("sourceHash",source.hash());manifest.put("sourceMode",source.mode());manifest.put("sourceReference",source.object());manifest.put("pages",pageProofs);manifest.put("pdfHash",DocxInspector.hash(result.pdf()));manifest.put("evidence",rendered.evidence());manifest.put("locatedTargets",located.size());manifest.put("targetCount",allowed.size());String raw=JSON.writeValueAsString(manifest);if(raw.length()>8*1024*1024)throw new IllegalArgumentException("WORD_PREVIEW_OUTPUT_LIMIT");
        db.update("UPDATE bda_template_render_snapshot SET state='READY',job_state='READY',render_engine_version=?,progress_pages=?,page_count=?,pdf_object_id=?,manifest_json=?,manifest_hash=?,heartbeat_at_utc=CURRENT_TIMESTAMP,completed_at_utc=CURRENT_TIMESTAMP WHERE render_snapshot_id=?",rendered.engineVersion(),result.pages().size(),result.pages().size(),pdf,raw,AnalysisCodeIntegrity.hash(raw),render);
        audit.record(actor,"WORD_PREVIEW_READY",source.template(),source.document(),null,null,null,Map.of(),Map.of("renderId",render,"sourceHash",source.hash(),"pageCount",result.pages().size(),"locatedTargets",located.size(),"pdfHash",DocxInspector.hash(result.pdf())),"신규저장",List.of());
    }
    private String store(byte[] data){String id=FoundationService.id();db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",id,data,DocxInspector.hash(data),data.length);return id;}
    private Map<String,Object> ready(String actor,String id,String render,String document,String output){
        template(actor,id,document,false);var rows=db.queryForList("SELECT * FROM bda_template_render_snapshot WHERE render_snapshot_id=? AND template_id=? AND state='READY' AND job_state='READY'",render,id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);var r=rows.get(0);
        if(!Objects.equals(nullable(r.get("source_document_id")),nullable(document))||!Objects.equals(nullable(r.get("source_output_id")),nullable(output)))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(!AnalysisCodeIntegrity.hash(str(r.get("manifest_json"))).equals(r.get("manifest_hash")))throw new IllegalStateException("미리보기 명세 무결성 오류");return r;
    }
    public byte[] image(String actor,String id,String render,int page,String document,String output){
        var r=ready(actor,id,render,document,output);var rows=db.queryForList("SELECT p.*,s.content,s.sha256 FROM bda_template_render_page p JOIN bda_storage_object s ON s.object_id=p.image_object_id WHERE p.render_snapshot_id=? AND p.page_index=?",render,page);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);var p=rows.get(0);var proof=rows(map(JSON.readValue(str(r.get("manifest_json")),Map.class)),"pages").stream().filter(x->((Number)x.get("page_index")).intValue()==page).findFirst().orElseThrow();byte[] data=(byte[])p.get("content");
        if(!DocxInspector.hash(data).equals(p.get("sha256"))||!p.get("sha256").equals(proof.get("sha256")))throw new IllegalStateException("페이지 그림 무결성 오류");return data;
    }
    public List<Map<String,Object>> boxes(String actor,String id,String render,int page,String document,String output){
        var r=ready(actor,id,render,document,output);var boxes=db.queryForList("SELECT target_key,ordinal,box_x,box_y,box_width,box_height FROM bda_word_preview_box WHERE render_snapshot_id=? AND page_index=? ORDER BY target_key,ordinal",render,page);var proof=rows(map(JSON.readValue(str(r.get("manifest_json")),Map.class)),"pages").stream().filter(x->((Number)x.get("page_index")).intValue()==page).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(!boxHash(boxes).equals(proof.get("boxes_hash")))throw new IllegalStateException("표식 위치 무결성 오류");return boxes;
    }
    public byte[] pdf(String actor,String id,String render,String document,String output){var r=ready(actor,id,render,document,output);var file=db.queryForMap("SELECT content,sha256 FROM bda_storage_object WHERE object_id=?",r.get("pdf_object_id"));byte[] bytes=(byte[])file.get("content");var manifest=JSON.readValue(str(r.get("manifest_json")),Map.class);if(!DocxInspector.hash(bytes).equals(file.get("sha256"))||!file.get("sha256").equals(manifest.get("pdfHash")))throw new IllegalStateException("PDF 무결성 오류");return bytes;}
    private static BigDecimal decimal(double n){if(!Double.isFinite(n)||n<0||n>1)throw new IllegalArgumentException("WORD_PREVIEW_COORDINATES");return BigDecimal.valueOf(n).setScale(6,RoundingMode.DOWN);}
    private static String nullable(Object v){String text=str(v);return text.isBlank()?null:text;}
    private static String boxHash(List<Map<String,Object>> boxes){var canonical=new ArrayList<Map<String,Object>>();for(var row:boxes){var c=new TreeMap<String,Object>();for(String k:List.of("target_key","ordinal"))c.put(k,row.get(k));for(String k:List.of("box_x","box_y","box_width","box_height"))c.put(k,new BigDecimal(row.get(k).toString()).setScale(6,RoundingMode.UNNECESSARY).toPlainString());canonical.add(c);}canonical.sort(Comparator.comparing((Map<String,Object> x)->str(x.get("target_key"))).thenComparingInt(x->((Number)x.get("ordinal")).intValue()));return AnalysisCodeIntegrity.hash(JSON.writeValueAsString(canonical));}
}

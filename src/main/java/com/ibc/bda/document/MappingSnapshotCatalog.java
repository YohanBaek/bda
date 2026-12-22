package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.ibc.bda.foundation.FoundationService;
import tools.jackson.databind.json.JsonMapper;

/** Immutable mapping/field/unit definition, separate from a document's single authoritative input values. */
@Service
public class MappingSnapshotCatalog {
    private final JdbcTemplate db;private final JsonMapper json=JsonMapper.builder().build();
    public MappingSnapshotCatalog(JdbcTemplate db){this.db=db;}
    public Map<String,Object> freeze(String actor,String template){
        if(!TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("입력 스냅샷과 함께 고정해야 합니다.");
        var metadata=db.queryForMap("SELECT template_id,document_type,sha256,template_revision,form_no,effective_date,outline_revision FROM bda_document_template WHERE template_id=? FOR UPDATE",template);
        metadata.replaceAll((k,v)->v instanceof java.sql.Date?v.toString():v);
        var model=new TreeMap<String,Object>();model.put("schemaVersion",2);model.put("status","DRAFT_MODEL");model.put("template",metadata);
        var catalog=new StableFieldCatalog(db,null,null).freeze();model.put("fieldCatalog",new TreeMap<>(catalog));
        model.put("sections",db.queryForList("SELECT * FROM bda_template_section WHERE template_id=? ORDER BY sort_order,section_id",template));
        model.put("blocks",db.queryForList("SELECT b.block_id,b.section_id,b.block_key,b.block_type,b.parent_block_id,b.sort_order,b.label,b.source_locator,b.source_hash,b.anchor_kind,b.anchor_id,b.repeat_source,b.row_revision,b.content_policy FROM bda_template_block b JOIN bda_template_section s ON s.section_id=b.section_id WHERE s.template_id=? ORDER BY b.sort_order,b.block_id",template));
        var fields=new ArrayList<Map<String,Object>>();
        for(var entry:db.queryForList("SELECT snapshot_json,sha256 FROM bda_field_catalog_entry WHERE catalog_revision_id=? ORDER BY field_key",catalog.get("catalogRevisionId"))){
            String frozen=entry.get("snapshot_json").toString();if(!DocxInspector.hash(frozen.getBytes(StandardCharsets.UTF_8)).equals(entry.get("sha256")))throw new IllegalStateException("필드 카탈로그 항목 무결성 검증 실패");
            var field=new TreeMap<String,Object>(json.readValue(frozen,Map.class));field.put("catalog_entry_sha256",entry.get("sha256"));field.put("catalog_revision_id",catalog.get("catalogRevisionId"));fields.add(field);
        }
        model.put("fields",fields);
        model.put("links",db.queryForList("SELECT f.* FROM bda_template_section_field f JOIN bda_template_section s ON s.section_id=f.section_id WHERE s.template_id=? ORDER BY f.link_id",template));
        model.put("bindings",db.queryForList("SELECT * FROM bda_template_binding WHERE template_id=? ORDER BY binding_key",template));
        model.put("dependencies",db.queryForList("SELECT * FROM bda_field_dependency WHERE template_id=? ORDER BY source_field_key,derived_field_key",template));
        model.put("evidenceSources",db.queryForList("SELECT source_id,source_key,source_role,file_name,sha256,storage_object_id,metadata_json FROM bda_mapping_source WHERE template_id=? ORDER BY source_id",template));
        model.put("evidenceBatches",db.queryForList("SELECT batch_id,profile_code,manifest_sha256,status,issues_json,coverage_json FROM bda_mapping_batch WHERE template_id=? ORDER BY batch_id",template));
        model.put("mappingEvidence",db.queryForList("SELECT e.* FROM bda_mapping_evidence e JOIN bda_mapping_batch b ON b.batch_id=e.batch_id WHERE b.template_id=? ORDER BY e.evidence_id",template));
        model.put("units",db.queryForList("SELECT u.*,r.label_ko code_name,r.label_en,r.revision_no definition_revision,r.content_hash,r.attributes_json,i.status code_status,CASE WHEN g.state='ACTIVE' THEN i.state ELSE g.state END definition_state FROM bda_unit u JOIN bda_analysis_code_item_revision r ON r.item_revision_id=u.analysis_item_revision_id JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id ORDER BY u.unit_code"));
        var program=new WordProgramStore(db).frozen(template);if(!program.isEmpty())model.put("wordProgram",program);
        if(db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=?",Integer.class,template)>0){model.put("word18Groups",db.queryForList("SELECT * FROM bda_template_binding_group WHERE template_id=? ORDER BY binding_group_key",template));model.put("word18Occurrences",db.queryForList("SELECT * FROM bda_template_marker_occurrence WHERE template_id=? ORDER BY occurrence_id",template));model.put("word18State","PREPARATION_NOT_COMPILED");}
        byte[] bytes=json.writeValueAsString(model).getBytes(StandardCharsets.UTF_8);if(bytes.length>16*1024*1024)throw new IllegalArgumentException("매핑 정의 스냅샷 한도를 초과했습니다.");String hash=DocxInspector.hash(bytes);
        var existing=db.queryForList("SELECT mapping_snapshot_id FROM bda_mapping_snapshot WHERE template_id=? AND outline_revision=? AND definition_hash=?",template,metadata.get("outline_revision"),hash);String id;
        // Historical maps used Map.of() for the catalog reference. Its key order differs between JVMs.
        // Reuse verified, semantically identical bytes; never rewrite a historical mapping definition.
        if(existing.isEmpty()){
            var current=json.readTree(new String(bytes,StandardCharsets.UTF_8));
            for(var candidate:db.queryForList("SELECT mapping_snapshot_id,definition_hash FROM bda_mapping_snapshot WHERE template_id=? AND outline_revision=? ORDER BY created_at DESC,mapping_snapshot_id DESC LIMIT 20",template,metadata.get("outline_revision"))){
                String previous=candidate.get("mapping_snapshot_id").toString();
                if(current.equals(json.readTree(content(previous))))return Map.of("mappingSnapshotId",previous,"sha256",candidate.get("definition_hash"),"outlineRevision",metadata.get("outline_revision"));
            }
        }
        if(existing.isEmpty()){id=FoundationService.id();String object=FoundationService.id();db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",object,bytes,hash,bytes.length);db.update("INSERT INTO bda_mapping_snapshot(mapping_snapshot_id,template_id,outline_revision,definition_hash,storage_object_id,created_by) VALUES(?,?,?,?,?,?)",id,template,metadata.get("outline_revision"),hash,object,actor);}
        else id=(String)existing.get(0).get("mapping_snapshot_id");
        return Map.of("mappingSnapshotId",id,"sha256",hash,"outlineRevision",metadata.get("outline_revision"));
    }
    public String content(String id){var row=db.queryForMap("SELECT s.content,s.sha256,m.definition_hash FROM bda_mapping_snapshot m JOIN bda_storage_object s ON s.object_id=m.storage_object_id WHERE m.mapping_snapshot_id=?",id);byte[] data=(byte[])row.get("content");String hash=DocxInspector.hash(data);if(!hash.equals(row.get("sha256"))||!hash.equals(row.get("definition_hash")))throw new IllegalStateException("매핑 스냅샷 무결성 검증 실패");return new String(data,StandardCharsets.UTF_8);}
}

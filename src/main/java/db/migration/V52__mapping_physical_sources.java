package db.migration;

import com.ibc.bda.document.DocxInspector;
import com.ibc.bda.document.StableFieldIdentity;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.api.migration.*;
import tools.jackson.databind.json.JsonMapper;

/** Additive metadata repair; identities, old catalogs, business rows and approvals are preserved. */
public class V52__mapping_physical_sources extends BaseJavaMigration {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    @Override public void migrate(Context context)throws Exception {
        var c=context.getConnection();
        try(var p=c.prepareStatement("SELECT COUNT(*) FROM bda_field_definition WHERE field_key='method.detection'");var r=p.executeQuery()){
            r.next();if(r.getInt(1)==0)try(var s=c.prepareStatement("INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,required_value,na_allowed,field_definition_id,immutable_allocation_key) VALUES('method.detection','분석방법','TEXT','ANALYSIS_ASSIGNMENT','method.detection',FALSE,TRUE,FALSE,?,?)")){
                s.setString(1,StableFieldIdentity.id("method.detection"));s.setString(2,StableFieldIdentity.allocation("method.detection"));s.executeUpdate();
            }
        }
        try(var s=c.prepareStatement("UPDATE bda_field_definition SET physical_source_path='bda_analysis_code_item_revision.output_en',read_adapter_id='ANALYSIS_CODE_OUTPUT',selector_json=?,authority_type='ANALYSIS_ASSIGNMENT',editable=FALSE,row_revision=row_revision+1 WHERE field_key='method.detection'")){
            s.setString(1,"{\"field_key\":\"method.detection\",\"output\":\"output_en\"}");s.executeUpdate();
        }
        try(var s=c.prepareStatement("UPDATE bda_field_definition SET physical_source_path='bda_study_field.resolved_text',row_revision=row_revision+1 WHERE read_adapter_id='RICH_TEXT_SNAPSHOT' AND physical_source_path='bda_document_field_value.value_text'")){s.executeUpdate();}
        try(var s=c.prepareStatement("INSERT INTO bda_field_alias(alias_path,field_definition_id,state) SELECT 'method.detection',field_definition_id,'ACTIVE' FROM bda_field_definition WHERE field_key='method.detection' AND NOT EXISTS(SELECT 1 FROM bda_field_alias WHERE alias_path='method.detection')")){s.executeUpdate();}
        for(var pair:Map.of("METHOD_VALIDATION_PROTOCOL","MV 과제의 분석법밸리데이션 계획서. SA 과제와 독립적으로 관리.","METHOD_VALIDATION_REPORT","동일 MV 과제의 승인된 MVP 버전을 원천으로 작성.","SAMPLE_ANALYSIS_PROTOCOL","SA 과제의 분석계획서(SAP, 기존 BAP). MV/MVR 참조 없이 독립적으로 관리.","SAMPLE_ANALYSIS_REPORT","동일 SA 과제의 승인된 SAP(기존 BAP) 버전을 원천으로 작성.").entrySet())try(var s=c.prepareStatement("UPDATE bda_document_type SET description=? WHERE code=?")){s.setString(1,pair.getValue());s.setString(2,pair.getKey());s.executeUpdate();}
        var fields=rows(c,"SELECT * FROM bda_field_definition ORDER BY field_key");
        for(var f:fields){var adapter=new TreeMap<String,Object>();for(String k:List.of("authority_type","authority_path","physical_source_path","read_adapter_id","selector_json","value_type","dimension_code"))adapter.put(k,f.get(k));f.put("read_adapter_revision","META1:"+hash(JSON.writeValueAsString(adapter)));}
        var aliases=rows(c,"SELECT alias_path,field_definition_id,state FROM bda_field_alias ORDER BY alias_path");
        String content=JSON.writeValueAsString(new TreeMap<>(Map.of("schemaVersion",1,"fields",fields,"aliases",aliases))),id=UUID.randomUUID().toString();
        try(var s=c.prepareStatement("INSERT INTO bda_field_catalog_revision(catalog_revision_id,revision_no,definition_count,content_json,sha256,publication_reason) SELECT ?,COALESCE(MAX(revision_no),0)+1,?,?,?,'V52 분석방법 코드 원천 및 문안 물리 경로 정정' FROM bda_field_catalog_revision")){
            s.setString(1,id);s.setInt(2,fields.size());s.setString(3,content);s.setString(4,hash(content));s.executeUpdate();
        }
        for(var f:fields){String raw=JSON.writeValueAsString(f);try(var s=c.prepareStatement("INSERT INTO bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key,snapshot_json,sha256) VALUES(?,?,?,?,?)")){
            s.setString(1,id);s.setObject(2,f.get("field_definition_id"));s.setObject(3,f.get("field_key"));s.setString(4,raw);s.setString(5,hash(raw));s.executeUpdate();
        }}
        try(var s=c.prepareStatement("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,'migration:V52','FIELD_SOURCE_REPAIR','FIELD_CATALOG',?,'분석방법 코드 원천·문안 물리 경로·독립 문서 유형 설명 정정','사용자 요청 및 v0.7.3 검토 반영; 안정 ID·과거 카탈로그·업무 데이터 보존')")){s.setString(1,UUID.randomUUID().toString());s.setString(2,id);s.executeUpdate();}
    }
    private static String hash(String raw){return DocxInspector.hash(raw.getBytes(StandardCharsets.UTF_8));}
    private static List<Map<String,Object>> rows(Connection c,String sql)throws SQLException {
        var result=new ArrayList<Map<String,Object>>();try(var s=c.createStatement();var r=s.executeQuery(sql)){var md=r.getMetaData();while(r.next()){var row=new TreeMap<String,Object>();for(int i=1;i<=md.getColumnCount();i++)row.put(md.getColumnLabel(i).toLowerCase(Locale.ROOT),r.getObject(i));result.add(row);}}return result;
    }
}

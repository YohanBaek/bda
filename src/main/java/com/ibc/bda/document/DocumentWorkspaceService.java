package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** One author-facing catalogue; every row and document is constrained by Study access. */
@Service
public class DocumentWorkspaceService {
    private final JdbcTemplate db;
    private final FoundationService foundation;
    private final DocumentService documents;
    private final ProjectRegistry registry;

    public DocumentWorkspaceService(JdbcTemplate db, FoundationService foundation, DocumentService documents, ProjectRegistry registry) {
        this.db=db; this.foundation=foundation; this.documents=documents; this.registry=registry;
    }

    private static String latest(String column, String types) {
        return "(SELECT " + column + " FROM bda_study_document d JOIN bda_document_template t ON t.template_id=d.template_id "
                + "WHERE d.study_id=s.study_id AND d.deleted_at IS NULL AND d.document_type IN ("+types+") "
                + "ORDER BY d.version_no DESC,d.created_at DESC,d.document_id DESC LIMIT 1)";
    }

    public Map<String,Object> list(String actor, String query, String type, int page) {
        foundation.require(actor,"studies","VIEW");
        if(query.length()>100 || !Set.of("","MV","SA").contains(type))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"검색어와 과제 유형을 확인하세요.");
        String pattern="%"+query.strip().replace("!","!!").replace("%","!%").replace("_","!_")+"%";
        String where=" FROM bda_study s LEFT JOIN bda_project p ON p.project_id=s.project17_id LEFT JOIN users creator ON creator.user_id=COALESCE(p.created_by,s.created_by) LEFT JOIN bda_analysis_code_item_revision division ON division.item_revision_id=s.validation_type_code_revision_id "
                + "WHERE s.deleted_at IS NULL AND (p.project_id IS NULL OR p.deleted_at IS NULL) "
                + "AND (s.created_by=? OR EXISTS(SELECT 1 FROM bda_study_members m WHERE m.study_id=s.study_id AND m.user_id=?) "
                + "OR EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=? AND r.role_code='SYSTEM_ADMIN')) "
                + "AND (?='' OR s.analysis_kind=?) AND (s.study_no LIKE ? ESCAPE '!' OR s.title LIKE ? ESCAPE '!' OR p.study_no LIKE ? ESCAPE '!')";
        String kind=type.equals("MV")?"METHOD_VALIDATION":type.equals("SA")?"SAMPLE_ANALYSIS":"";
        var args=new ArrayList<Object>(List.of(actor,actor,actor,type,kind,pattern,pattern,pattern));
        int total=db.queryForObject("SELECT COUNT(*)"+where,Integer.class,args.toArray());
        int pages=Math.max(1,(total+24)/25), current=Math.max(1,Math.min(page,pages));
        String plan="'METHOD_VALIDATION_PROTOCOL','SAMPLE_ANALYSIS_PROTOCOL'", report="'METHOD_VALIDATION_REPORT','SAMPLE_ANALYSIS_REPORT'";
        String select="SELECT s.study_id,s.study_no,s.title,s.analysis_kind,s.project17_id,COALESCE(p.created_by,s.created_by) project_created_by,creator.user_name project_creator_name,COALESCE(p.created_at,s.created_at) project_created_at,division.output_en analysis_division,"+
                latest("d.document_id",plan)+" plan_id,"+latest("d.status",plan)+" plan_status,"+latest("t.contract_version",plan)+" plan_contract,"+
                latest("d.document_id",report)+" report_id,"+latest("d.status",report)+" report_status";
        args.add((current-1)*25);
        var rows=db.queryForList(select+where+" ORDER BY s.created_at DESC,s.study_id LIMIT 25 OFFSET ?",args.toArray());
        for(var row:rows) {
            row.put("plan_url",row.get("plan_id")==null?"":"/studies/documents/"+row.get("plan_id")+("V071".equals(row.get("plan_contract"))?"/write":""));
            row.put("report_url",row.get("report_id")==null?"":"/studies/documents/"+row.get("report_id"));
        }
        return Map.of("rows",rows,"total",total,"pages",pages,"page",current,"q",query,"type",type);
    }

    public Map<String,Object> navigation(String actor,String document) {
        var d=documents.document(actor,document);
        var s=documents.study(actor,d.get("study_id").toString());
        var versions=new LinkedHashMap<String,Map<String,Object>>();
        for(var row:documents.documents(actor,s.get("study_id").toString())) {
            String key=row.get("document_type").toString();
            var previous=versions.get(key);
            if(previous==null||((Number)row.get("version_no")).intValue()>((Number)previous.get("version_no")).intValue())versions.put(key,new HashMap<>(row));
        }
        // Keep the version the user is viewing selected; switching a tab must never silently replace it.
        versions.put(d.get("document_type").toString(),new HashMap<>(d));
        for(var row:versions.values()) {
            String contract=db.queryForObject("SELECT contract_version FROM bda_document_template WHERE template_id=?",String.class,row.get("template_id"));
            row.put("url","/studies/documents/"+row.get("document_id")+("V071".equals(contract)&&row.get("document_type").toString().endsWith("PROTOCOL")?"/write":""));
        }
        String plan="SAMPLE_ANALYSIS".equals(s.get("analysis_kind"))?"SAMPLE_ANALYSIS_PROTOCOL":"METHOD_VALIDATION_PROTOCOL";
        return Map.of("plan",versions.getOrDefault(plan,Map.of()),"report",versions.getOrDefault(plan.replace("PROTOCOL","REPORT"),Map.of()),"study",s);
    }

    public Map<String,Object> projectEditor(String actor,String document) {
        var d=documents.document(actor,document);
        if(!DocumentApprovalPolicy.editableDraft(d))throw new ResponseStatusException(HttpStatus.CONFLICT,"편집 가능한 작업본에서 과제 공통정보를 수정하세요.");
        var s=documents.study(actor,d.get("study_id").toString());
        if(s.get("project17_id")==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"이 문서는 기존 과제 화면에서 공통정보를 관리합니다.");
        foundation.require(actor,"studies","WRITE");
        return registry.editor(actor,s.get("project17_id").toString(),Map.of());
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Map<String,Object> saveProject(String actor,String document,Map<String,String> form) {
        var editor=projectEditor(actor,document);
        @SuppressWarnings("unchecked") var project=(Map<String,Object>)editor.get("project");
        registry.save(actor,project.get("project_id").toString(),form);
        var current=documents.document(actor,document);
        if(!DocumentApprovalPolicy.editableDraft(current))throw new ResponseStatusException(HttpStatus.CONFLICT,"문서 상태가 변경되었습니다. 다시 확인하세요.");
        return Map.of("saved",true,"revision",current.get("draft_revision"),"message","과제 공통정보를 저장했습니다. 문서에 반영합니다.");
    }
}

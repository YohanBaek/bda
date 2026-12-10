package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.ibc.bda.foundation.FoundationService;

/** Explicit Project -> MV ownership, reusing the existing study IDs and access model. */
@Service
public class MvWorkspaceService {
 private final JdbcTemplate db;private final FoundationService foundation;private final DocumentService docs;private final AutomationAudit audit;
 public MvWorkspaceService(JdbcTemplate db,FoundationService f,DocumentService d,AutomationAudit a){this.db=db;foundation=f;docs=d;audit=a;}
 private static final String ACCESS="(p.created_by=? OR EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=? AND r.role_code='SYSTEM_ADMIN') OR EXISTS(SELECT 1 FROM bda_study s WHERE s.project_id=p.project_id AND (s.created_by=? OR EXISTS(SELECT 1 FROM bda_study_members m WHERE m.study_id=s.study_id AND m.user_id=?))))";
 /** Latest plan draft of the project, so a list row can open the document directly (G2 UX-LIST). */
 private static final String PLAN_CONTRACT="(SELECT t.contract_version FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id JOIN bda_document_template t ON t.template_id=d.template_id WHERE s.project17_id=p.project_id AND d.deleted_at IS NULL ORDER BY d.created_at DESC,d.document_id LIMIT 1)";
 private static final String PLAN_DOCUMENT="(SELECT d.document_id FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id WHERE s.project17_id=p.project_id AND d.deleted_at IS NULL ORDER BY d.created_at DESC,d.document_id LIMIT 1)";
 private static final String PLAN_STATUS="(SELECT d.status FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id WHERE s.project17_id=p.project_id AND d.deleted_at IS NULL ORDER BY d.created_at DESC,d.document_id LIMIT 1)";
 public Map<String,Object> list(String actor,int page){foundation.require(actor,"studies","VIEW");int total=db.queryForObject("SELECT COUNT(*) FROM bda_project p WHERE p.deleted_at IS NULL AND "+ACCESS,Integer.class,actor,actor,actor,actor);int pages=Math.max(1,(total+24)/25),n=Math.max(1,Math.min(page,pages));return Map.of("rows",db.queryForList("SELECT p.*,"+PLAN_DOCUMENT+" plan_document_id,"+PLAN_CONTRACT+" plan_contract,"+PLAN_STATUS+" plan_status FROM bda_project p WHERE p.deleted_at IS NULL AND "+ACCESS+" ORDER BY p.created_at DESC,p.project_id LIMIT 25 OFFSET ?",actor,actor,actor,actor,(n-1)*25),"total",total,"pages",pages,"page",n);}
 public Map<String,Object> project(String actor,String id){foundation.require(actor,"studies","VIEW");return db.queryForList("SELECT p.* FROM bda_project p WHERE p.deleted_at IS NULL AND p.project_id=? AND "+ACCESS,id,actor,actor,actor,actor).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"접근 가능한 과제 작업공간을 찾을 수 없습니다."));}
 public boolean canManage(String actor,Map<String,Object> p){try{foundation.require(actor,"studies","WRITE");return actor.equals(p.get("created_by"))||db.queryForObject("SELECT COUNT(*) FROM user_system_roles WHERE user_id=? AND role_code='SYSTEM_ADMIN'",Integer.class,actor)>0;}catch(ResponseStatusException e){return false;}}
 private Map<String,Object> writable(String actor,String id){var p=project(actor,id);if(!canManage(actor,p))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"작업공간 등록자 또는 시스템 관리자만 수행단위를 등록할 수 있습니다.");db.queryForList("SELECT project_id FROM bda_project WHERE project_id=? FOR UPDATE",id);p=project(actor,id);if(!p.get("status").equals("DRAFT"))throw new ResponseStatusException(HttpStatus.CONFLICT,"종료된 작업공간입니다.");return p;}
 @Transactional public String createProject(String actor,Map<String,String> f){foundation.require(actor,"studies","WRITE");String id=FoundationService.id(),no=DocumentService.required(f,"projectNo",80),title=DocumentService.required(f,"title",250);db.update("INSERT INTO bda_project(project_id,project_no,title,created_by) VALUES(?,?,?,?)",id,no,title,actor);audit.record(actor,"MV_PROJECT_REGISTER",null,null,null,null,null,Map.of(),Map.of("projectId",id,"projectNo",no,"title",title),"신규저장",List.of());return id;}
 public List<Map<String,Object>> studies(String actor,String project){project(actor,project);return docs.studies(actor).stream().filter(s->project.equals(s.get("project_id"))).toList();}
 public List<Map<String,Object>> unlinked(String actor){return docs.studies(actor).stream().filter(s->s.get("project_id")==null&&"UNCLASSIFIED".equals(s.get("analysis_kind"))&&"DRAFT".equals(s.get("status"))).filter(s->db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE study_id=? AND document_type NOT IN ('METHOD_VALIDATION_PROTOCOL','METHOD_VALIDATION_REPORT')",Integer.class,s.get("study_id"))==0).toList();}
 public Map<String,Object> forStudy(String actor,String id){var s=docs.study(actor,id);return s.get("project_id")==null?null:project(actor,s.get("project_id").toString());}
 public Map<String,Object> mv(String actor,String id){var s=docs.study(actor,id);if(!"METHOD_VALIDATION".equals(s.get("analysis_kind"))||s.get("project_id")==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"먼저 과제 작업공간에서 MV 수행단위를 등록하거나 기존 과제를 연결하세요.");project(actor,s.get("project_id").toString());return s;}
 @Transactional public String createMv(String actor,String project,Map<String,String> f){writable(actor,project);if(!f.getOrDefault("studyId","").isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"기존 과제는 별도 연결 기능을 사용하세요.");String id=docs.saveStudy(actor,f);link(actor,project,id,0);return id;}
 @Transactional public void link(String actor,String project,String study,long revision){writable(actor,project);docs.study(actor,study);db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE",study);var before=docs.study(actor,study);if(db.queryForObject("SELECT COUNT(*) FROM bda_study_document WHERE study_id=? AND document_type NOT IN ('METHOD_VALIDATION_PROTOCOL','METHOD_VALIDATION_REPORT')",Integer.class,study)>0)throw new ResponseStatusException(HttpStatus.CONFLICT,"SAP/SAR가 포함된 기존 과제의 작업공간 소속은 후속 결정 단계에서 다룹니다.");
  if(db.update("UPDATE bda_study SET project_id=?,analysis_kind='METHOD_VALIDATION',row_revision=row_revision+1 WHERE study_id=? AND project_id IS NULL AND analysis_kind='UNCLASSIFIED' AND status='DRAFT' AND row_revision=?",project,study,revision)!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"이미 연결되었거나 과제 개정이 변경되었습니다. 최신 목록을 확인하세요.");
  var affected=db.queryForList("SELECT document_id FROM bda_study_document WHERE study_id=? AND status='DRAFT'",String.class,study);
  db.update("UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE study_id=? AND status='DRAFT'",study);
  db.update("UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1 WHERE document_id IN(SELECT document_id FROM bda_study_document WHERE study_id=? AND status='DRAFT')",study);
  audit.record(actor,"MV_WORKSPACE_LINK",null,null,study,null,null,null,Map.of("studyId",study,"kind",before.get("analysis_kind"),"revision",revision),Map.of("projectId",project,"studyId",study,"kind","METHOD_VALIDATION","revision",revision+1,"affectedDrafts",affected),"신규저장",List.of());
 }
}

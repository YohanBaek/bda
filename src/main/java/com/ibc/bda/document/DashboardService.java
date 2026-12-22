package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** Read-only, assignment-aware dashboard. System administration never widens this dashboard's Study scope. */
@Service
@Transactional(readOnly=true)
public class DashboardService {
    private static final ZoneId ZONE=ZoneId.of("Asia/Seoul");
    private static final JsonMapper JSON=JsonMapper.builder().build();
    public record Kpi(String key,String label,Long count,String unit,String detail,String href){}
    public record Task(String id,String studyNo,String studyType,String type,String version,long draftRevision,String action,String label,String status,String requestedBy,String requestedAt,long waitingDays,String dueDate,String href){}
    public record Doc(String id,String label,String version,String status,String href){}
    public record Study(String id,String number,String title,String type,String analyte,String species,String matrix,String facility,List<String> roles,Doc plan,Doc report,Doc approvedPlan,String reportMessage,String href,String updatedAt){}
    public record Schedule(String id,String studyNo,String label,String planned,String actual,boolean overdue,String href){}
    public record Progress(String type,String label,long draft,long review,long approved,long other,long total){}
    public record TemplateRow(String id,String type,String form,String version,String status,long confirmed,long total,long pending,boolean unscanned,String href){}
    public record Operation(String label,String state,String source,String checkedAt){}
    public record Rows<T>(String state,String message,Long total,int page,int pages,List<T> rows,String previous,String next){}
    public record Work(String state,String message,boolean writable,List<Kpi> kpis){}
    public record Admin(String state,String message,List<Kpi> kpis,Rows<TemplateRow> templates,List<Operation> operations){}
    public record Page(String asOf,String today,DashboardFilter filters,Work work,Rows<Task> tasks,Rows<Study> studies,Rows<Schedule> schedules,Rows<Progress> progress,Admin admin){}
    private final JdbcTemplate db;private final NamedParameterJdbcTemplate sql;private final FoundationService foundation;
    public DashboardService(JdbcTemplate db,FoundationService foundation){this.db=db;this.sql=new NamedParameterJdbcTemplate(db);this.foundation=foundation;}

    private static final String CTE="""
        WITH dash_visible_studies AS (
          SELECT s.study_id,s.project17_id,s.study_no,s.title,s.analysis_kind,s.status,s.created_at,
                 p.updated_at,p.analyte_name
          FROM bda_study s LEFT JOIN bda_project p ON p.project_id=s.project17_id
          WHERE s.deleted_at IS NULL AND (p.project_id IS NULL OR p.deleted_at IS NULL)
            AND (s.created_by=:actor OR EXISTS(SELECT 1 FROM bda_study_members m WHERE m.study_id=s.study_id AND m.user_id=:actor))
            AND ((:scope='active' AND s.status='DRAFT') OR (:scope='closed' AND s.status='CLOSED') OR (:scope='all' AND s.status IN ('DRAFT','CLOSED')))
            AND (:type='' OR s.analysis_kind=:analysisKind)
            AND (LOWER(s.study_no) LIKE :pattern ESCAPE '!' OR LOWER(s.title) LIKE :pattern ESCAPE '!' OR LOWER(COALESCE(p.analyte_name,'')) LIKE :pattern ESCAPE '!')
        ), current_docs AS (
          SELECT d.*,t.contract_version,
                 ROW_NUMBER() OVER(PARTITION BY d.study_id,d.document_type ORDER BY d.version_no DESC,d.created_at DESC,d.document_id DESC) version_rank
          FROM bda_study_document d JOIN dash_visible_studies s ON s.study_id=d.study_id JOIN bda_document_template t ON t.template_id=d.template_id
          WHERE d.deleted_at IS NULL AND d.status NOT IN ('WITHDRAWN','SUPERSEDED')
        ), scoped AS (
          SELECT s.* FROM dash_visible_studies s WHERE :state='' OR EXISTS(SELECT 1 FROM current_docs d WHERE d.study_id=s.study_id AND d.version_rank=1 AND d.status=:state)
        )
        """;
    private static final String ANALYST="""
        (d.created_by=:actor OR EXISTS(SELECT 1 FROM bda_project_user_assignment a JOIN system_codes c ON c.code_id=a.role_code_id
          WHERE a.project_id=s.project17_id AND a.user_id=:actor AND a.is_active=TRUE AND c.group_code='PROJECT_PERSONNEL_ROLE' AND c.code_value='ANALYST'
          AND (a.effective_from IS NULL OR a.effective_from<=:today) AND (a.effective_to IS NULL OR a.effective_to>=:today))
         OR EXISTS(SELECT 1 FROM bda_study_user u WHERE s.project17_id IS NULL AND u.study_id=s.study_id AND u.user_id=:actor AND u.role_code='ANALYST'))
        """;
    private static final String CURRENT_SUBMISSION="""
        EXISTS(SELECT 1 FROM bda_document_review_event e
          WHERE e.document_id=d.document_id AND e.action='SUBMIT' AND e.draft_revision=d.draft_revision)
        """;
    private static final String APPROVER="""
        EXISTS(SELECT 1 FROM bda_project_user_assignment a JOIN system_codes c ON c.code_id=a.role_code_id JOIN users u ON u.user_id=a.user_id
          WHERE a.project_id=s.project17_id AND a.user_id=:actor AND a.is_active=TRUE AND c.group_code=:roleGroup AND c.code_value=:approverRole
          AND (a.effective_from IS NULL OR a.effective_from<=:today) AND (a.effective_to IS NULL OR a.effective_to>=:today)
          AND u.is_active=TRUE AND u.is_resigned=FALSE)
        AND (:selfApproval=TRUE OR (d.created_by<>:actor AND NOT EXISTS(
          SELECT 1 FROM ba_audit_events e WHERE e.actor_id=:actor AND e.action NOT IN (:nonEdits)
          AND %s
          AND e.recorded_at=(SELECT MAX(e2.recorded_at) FROM ba_audit_events e2 WHERE e2.action NOT IN (:nonEdits)
          AND %s)))) AND
        """.formatted(DocumentApprovalPolicy.draftSaveScope("e","d.document_id","d.study_id"),
                DocumentApprovalPolicy.draftSaveScope("e2","d.document_id","d.study_id"))+CURRENT_SUBMISSION;
    private static final String REJECTED="""
        EXISTS(SELECT 1 FROM bda_document_review_event r WHERE r.document_id=d.document_id AND r.action='REJECT'
          AND NOT EXISTS(SELECT 1 FROM bda_document_review_event n WHERE n.document_id=d.document_id AND n.action='SUBMIT' AND n.draft_revision>r.draft_revision))
        """;
    private static final String TASKS=", task_source AS (SELECT d.*,s.study_no,s.analysis_kind project_kind,CASE WHEN d.status='REVIEW' AND :write=TRUE AND "+APPROVER+" THEN 'APPROVAL' "
        +"WHEN d.status='DRAFT' AND :write=TRUE AND "+ANALYST+" THEN CASE WHEN "+REJECTED+" THEN 'CORRECTION' ELSE 'DRAFT' END "
        +"WHEN d.status='REVIEW' AND :write=TRUE AND "+ANALYST+" THEN CASE WHEN "+CURRENT_SUBMISSION+" THEN 'WAITING' ELSE 'CORRECTION' END ELSE '' END task_kind "
        +"FROM current_docs d JOIN scoped s ON s.study_id=d.study_id WHERE d.version_rank=1 AND s.status='DRAFT' "
        +"AND (:kind='' OR (:kind='PLAN' AND d.document_type LIKE '%PROTOCOL') OR (:kind='REPORT' AND d.document_type LIKE '%REPORT')) ) ";
    private static final String OPEN_SCHEDULE="s.status='DRAFT' AND x.planned_status='VALUE' AND x.planned_date IS NOT NULL AND x.actual_date IS NULL AND x.actual_status='UNSET'";
    private static final String TEMPLATE_READY="t.status='APPROVED' AND t.mapping_approval_state='APPROVED' AND t.lifecycle_state='ACTIVE' AND t.official_release_allowed=TRUE AND (t.valid_from IS NULL OR t.valid_from<=:today) AND (t.valid_to IS NULL OR t.valid_to>=:today)";

    private record Context(String actor,DashboardFilter f,LocalDate today,boolean view,boolean write,MapSqlParameterSource p,Map<String,Boolean> permissions){}
    private Context context(String actor,DashboardFilter f){
        foundation.account(actor);var permissions=new HashMap<String,Boolean>();boolean view=allowed(actor,"studies","VIEW",permissions),write=view&&allowed(actor,"studies","WRITE",permissions);var today=LocalDate.now(ZONE);
        String pattern="%"+f.q().toLowerCase(Locale.ROOT).replace("!","!!").replace("%","!%").replace("_","!_")+"%";
        var p=new MapSqlParameterSource().addValue("actor",actor).addValue("today",today).addValue("until",today.plusDays(f.days())).addValue("pattern",pattern).addValue("scope",f.scope()).addValue("type",f.type()).addValue("analysisKind",f.type().equals("MV")?"METHOD_VALIDATION":"SAMPLE_ANALYSIS").addValue("state",f.state()).addValue("task",f.task()).addValue("kind",f.kind()).addValue("write",write).addValue("roleGroup",DocumentApprovalPolicy.ROLE_GROUP).addValue("approverRole",DocumentApprovalPolicy.APPROVER_ROLE).addValue("selfApproval",DocumentApprovalPolicy.SELF_APPROVAL_ALLOWED).addValue("nonEdits",DocumentApprovalPolicy.NON_EDIT_ACTIONS).addValue("limit",f.size());
        return new Context(actor,f,today,view,write,p,permissions);
    }
    private boolean allowed(String actor,String menu,String action,Map<String,Boolean> cache){return cache.computeIfAbsent(menu+":"+action,k->{try{foundation.require(actor,menu,action);return true;}catch(ResponseStatusException e){if(e.getStatusCode().value()==403)return false;throw e;}});}
    public Page page(String actor,DashboardFilter f){
        var c=context(actor,f);var work=work(c);boolean available=work.state().equals("READY");
        return new Page(now(),c.today.toString(),f,work,available?safeRows(()->tasks(c)):unavailable(work),available?safeRows(()->studies(c)):unavailable(work),available?safeRows(()->schedules(c)):unavailable(work),available?safeRows(()->progress(c)):unavailable(work),admin(c));
    }
    public Work summary(String actor,DashboardFilter f){return work(context(actor,f));}
    public Rows<Task> tasks(String actor,DashboardFilter f){var c=business(actor,f);return safeRows(()->tasks(c));}
    public Rows<Study> studies(String actor,DashboardFilter f){var c=business(actor,f);return safeRows(()->studies(c));}
    public Rows<Schedule> schedules(String actor,DashboardFilter f){var c=business(actor,f);return safeRows(()->schedules(c));}
    public Rows<Progress> progress(String actor,DashboardFilter f){var c=business(actor,f);return safeRows(()->progress(c));}
    public Admin administration(String actor,DashboardFilter f){var c=context(actor,f);var result=admin(c);if(result.state().equals("DENIED"))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"관리 현황 조회 권한이 없습니다.");return result;}
    private Context business(String actor,DashboardFilter f){var c=context(actor,f);if(!c.view)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"과제 조회 권한이 없습니다.");return c;}

    private Work work(Context c){
        if(!c.view)return new Work("DENIED","과제 조회 권한이 없습니다.",false,List.of());
        try{
            var kpiParams=new MapSqlParameterSource(c.p.getValues()).addValue("kind","");
            var count=sql.queryForMap(CTE+TASKS+" SELECT (SELECT COUNT(*) FROM scoped) projects,"
                +"(SELECT COUNT(*) FROM task_source WHERE task_kind='APPROVAL' AND document_type LIKE '%PROTOCOL') plans,"
                +"(SELECT COUNT(*) FROM task_source WHERE task_kind='APPROVAL' AND document_type LIKE '%REPORT') reports,"
                +"(SELECT COUNT(*) FROM bda_project_schedule x JOIN scoped s ON s.project17_id=x.project_id WHERE "+OPEN_SCHEDULE+" AND x.planned_date<:today) overdue",kpiParams);
            var kpis=List.of(
                kpi("projects","권한 과제",num(count,"projects"),"개","현재 검색·권한 범위",c.f.link("studyPage","1","my-studies")),
                kpi("plans","계획서 승인 대기",c.write?num(count,"plans"):null,"건",c.write?"현재 내가 처리할 승인 업무":"조회 전용 · 처리 권한 없음",c.f.link(Map.of("task","APPROVAL","kind","PLAN"),"my-tasks")),
                kpi("reports","보고서 승인 대기",c.write?num(count,"reports"):null,"건",c.write?"현재 내가 처리할 승인 업무":"조회 전용 · 처리 권한 없음",c.f.link(Map.of("task","APPROVAL","kind","REPORT"),"my-tasks")),
                kpi("overdue","일정 초과",num(count,"overdue"),"건","예정일 경과 · 실제일 미입력",c.f.link("range","overdue","my-schedules")));
            return new Work("READY","",c.write,kpis);
        }catch(DataAccessException e){return new Work("ERROR","업무 현황을 조회하지 못했습니다. 잠시 후 다시 조회하세요.",c.write,List.of());}
    }
    private Rows<Task> tasks(Context c){
        String where=" FROM task_source d WHERE d.task_kind<>'' AND (:task='' OR d.task_kind=:task)";long total=count(CTE+TASKS+" SELECT COUNT(*)"+where,c.p);int page=page(c.f.taskPage(),total,c.f.size());c.p.addValue("offset",(page-1)*c.f.size());
        String requested="COALESCE((SELECT MAX(e.created_at_utc) FROM bda_document_review_event e WHERE e.document_id=d.document_id AND ((d.task_kind='CORRECTION' AND e.action='REJECT') OR (d.task_kind IN ('APPROVAL','WAITING') AND e.action='SUBMIT' AND e.draft_revision=d.draft_revision))),d.created_at)";
        String requester="COALESCE((SELECT e.actor FROM bda_document_review_event e WHERE e.document_id=d.document_id AND ((d.task_kind='CORRECTION' AND e.action='REJECT') OR (d.task_kind IN ('APPROVAL','WAITING') AND e.action='SUBMIT' AND e.draft_revision=d.draft_revision)) ORDER BY e.created_at_utc DESC,e.event_id LIMIT 1),d.created_by)";
        var rows=sql.query(CTE+TASKS+" SELECT d.*,"+requested+" requested_at,"+requester+" requested_by"+where+" ORDER BY requested_at,d.document_id LIMIT :limit OFFSET :offset",c.p,(r,n)->{
            String task=r.getString("task_kind"),id=r.getString("document_id"),type=r.getString("document_type");var at=r.getObject("requested_at",LocalDateTime.class);return new Task(id,r.getString("study_no"),"SAMPLE_ANALYSIS".equals(r.getString("project_kind"))?"SA":"MV",code(type),version(r),r.getLong("draft_revision"),task,taskLabel(task),r.getString("status"),r.getString("requested_by"),utc(at),at==null?0:Math.max(0,ChronoUnit.DAYS.between(at.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZONE).toLocalDate(),c.today)),"",documentUrl(id,type,r.getString("contract_version"))+(task.equals("APPROVAL")?"#review-actions":""));});
        return rows(c.f,"taskPage","my-tasks",page,total,rows);
    }
    private Rows<Study> studies(Context c){
        long total=count(CTE+" SELECT COUNT(*) FROM scoped",c.p);int page=page(c.f.studyPage(),total,c.f.size());c.p.addValue("offset",(page-1)*c.f.size());
        String query=CTE+"""
            SELECT s.*,p.content_json,p.sha256,
              dp.document_id plan_id,dp.version_no plan_number,dp.version_label plan_version,dp.status plan_status,dp.contract_version plan_contract,
              dr.document_id report_id,dr.version_no report_number,dr.version_label report_version,dr.status report_status,dr.contract_version report_contract
            FROM scoped s LEFT JOIN bda_project p0 ON p0.project_id=s.project17_id LEFT JOIN bda_project_revision p ON p.project_id=p0.project_id AND p.revision_no=p0.row_revision
            LEFT JOIN current_docs dp ON dp.study_id=s.study_id AND dp.version_rank=1 AND dp.document_type=CASE WHEN s.analysis_kind='SAMPLE_ANALYSIS' THEN 'SAMPLE_ANALYSIS_PROTOCOL' ELSE 'METHOD_VALIDATION_PROTOCOL' END
            LEFT JOIN current_docs dr ON dr.study_id=s.study_id AND dr.version_rank=1 AND dr.document_type=CASE WHEN s.analysis_kind='SAMPLE_ANALYSIS' THEN 'SAMPLE_ANALYSIS_REPORT' ELSE 'METHOD_VALIDATION_REPORT' END
            ORDER BY COALESCE(s.updated_at,s.created_at) DESC,s.study_id LIMIT :limit OFFSET :offset
            """;
        var raw=sql.queryForList(query,c.p);var roles=studyRoles(c,raw);var approvedPlans=approvedPlans(c,raw);var readyReportTypes=readyReports();var out=new ArrayList<Study>();
        for(var r:raw){String id=str(r,"study_id"),type="SAMPLE_ANALYSIS".equals(r.get("analysis_kind"))?"SA":"MV",planType=type.equals("MV")?"METHOD_VALIDATION_PROTOCOL":"SAMPLE_ANALYSIS_PROTOCOL",reportType=planType.replace("PROTOCOL","REPORT");var pinned=project(r);
            Doc plan=doc(r,"plan",planType),report=doc(r,"report",reportType),approved=approvedPlans.get(id);String message=report!=null?"":!readyReportTypes.contains(reportType)?"보고서 양식 준비 중":approved==null?"승인 계획서 필요":c.write?"보고서 등록 가능":"보고서 작성 권한 필요";
            String href=str(r,"project17_id").isEmpty()?"/studies/"+id:"/studies/workspaces/"+r.get("project17_id")+"?tab=common";
            out.add(new Study(id,str(r,"study_no"),str(r,"title"),type,str(pinned,"analyte_name"),str(pinned,"species_output"),str(pinned,"matrix_output"),str(pinned,"facility_name_ko"),roles.getOrDefault(id,List.of("과제 참여자")),plan,report,approved,message,href,utc(local(r.get("updated_at")!=null?r.get("updated_at"):r.get("created_at")))));
        }
        return rows(c.f,"studyPage","my-studies",page,total,out);
    }
    private Map<String,Doc> approvedPlans(Context c,List<Map<String,Object>> page){
        if(page.isEmpty())return Map.of();var params=new MapSqlParameterSource(c.p.getValues()).addValue("studyIds",page.stream().map(r->r.get("study_id")).toList());var result=new HashMap<String,Doc>();
        var approvals=sql.queryForList("SELECT a.*,e.draft_revision,d.study_id,d.document_type,d.protocol_no,d.version_no,d.version_label,t.contract_version FROM bda_document_approval a JOIN bda_study_document d ON d.document_id=a.document_id JOIN bda_document_review_event e ON e.event_id=a.review_event_id JOIN bda_document_template t ON t.template_id=d.template_id JOIN bda_study s ON s.study_id=d.study_id WHERE d.study_id IN (:studyIds) AND d.status='APPROVED' AND d.deleted_at IS NULL AND d.document_type=CASE WHEN s.analysis_kind='SAMPLE_ANALYSIS' THEN 'SAMPLE_ANALYSIS_PROTOCOL' ELSE 'METHOD_VALIDATION_PROTOCOL' END ORDER BY d.version_no DESC,d.created_at DESC,d.document_id",params);
        for(var a:approvals){String study=str(a,"study_id");if(!result.containsKey(study)&&Objects.equals(a.get("approval_sha256"),DocumentApprovalService.storedHash(a,a,a.get("draft_revision"))))result.put(study,new Doc(str(a,"document_id"),code(str(a,"document_type")),str(a,"version_label").isEmpty()?str(a,"version_no"):str(a,"version_label"),"APPROVED",documentUrl(str(a,"document_id"),str(a,"document_type"),str(a,"contract_version"))));}return result;
    }
    private Map<String,List<String>> studyRoles(Context c,List<Map<String,Object>> rows){
        if(rows.isEmpty())return Map.of();c.p.addValue("studyIds",rows.stream().map(r->r.get("study_id")).toList());var out=new HashMap<String,List<String>>();
        for(var row:sql.queryForList("SELECT s.study_id,r.code_name FROM bda_study s JOIN bda_project_user_assignment a ON a.project_id=s.project17_id JOIN system_codes r ON r.code_id=a.role_code_id WHERE s.study_id IN (:studyIds) AND a.user_id=:actor AND a.is_active=TRUE AND r.group_code=:roleGroup AND (a.effective_from IS NULL OR a.effective_from<=:today) AND (a.effective_to IS NULL OR a.effective_to>=:today) ORDER BY s.study_id,r.sort_order,a.assignment_id",c.p))out.computeIfAbsent(str(row,"study_id"),k->new ArrayList<>()).add(str(row,"code_name"));out.replaceAll((k,v)->v.stream().distinct().toList());return out;
    }
    private Set<String> readyReports(){return new HashSet<>(sql.queryForList("SELECT DISTINCT t.document_type FROM bda_document_template t WHERE "+TEMPLATE_READY+" AND t.document_type LIKE '%REPORT'",new MapSqlParameterSource("today",LocalDate.now(ZONE)),String.class));}
    private Rows<Schedule> schedules(Context c){
        String dates=c.f.range().equals("overdue")?"x.planned_date<:today":c.f.range().equals("upcoming")?"x.planned_date>=:today AND x.planned_date<=:until":"x.planned_date<=:until";
        String where=" FROM bda_project_schedule x JOIN scoped s ON s.project17_id=x.project_id JOIN system_codes r ON r.code_id=x.schedule_code_id WHERE "+OPEN_SCHEDULE+" AND "+dates;
        long total=count(CTE+" SELECT COUNT(*)"+where,c.p);int page=page(c.f.schedulePage(),total,c.f.size());c.p.addValue("offset",(page-1)*c.f.size());
        var out=sql.query(CTE+" SELECT x.schedule_id,s.study_no,s.project17_id,r.code_name,x.planned_date,x.actual_date"+where+" ORDER BY CASE WHEN x.planned_date<:today THEN 0 ELSE 1 END,x.planned_date,x.schedule_id LIMIT :limit OFFSET :offset",c.p,(r,n)->{LocalDate planned=r.getObject("planned_date",LocalDate.class),actual=r.getObject("actual_date",LocalDate.class);return new Schedule(r.getString("schedule_id"),r.getString("study_no"),r.getString("code_name"),planned.toString(),actual==null?"":actual.toString(),planned.isBefore(c.today),"/studies/workspaces/"+r.getString("project17_id")+"?tab=common");});return rows(c.f,"schedulePage","my-schedules",page,total,out);
    }
    private Rows<Progress> progress(Context c){
        var data=sql.queryForList(CTE+" SELECT d.document_type,d.status,COUNT(*) amount FROM current_docs d JOIN scoped s ON s.study_id=d.study_id WHERE d.version_rank=1 GROUP BY d.document_type,d.status ORDER BY d.document_type,d.status",c.p);var grouped=new TreeMap<String,Map<String,Long>>();
        for(var r:data)grouped.computeIfAbsent(str(r,"document_type"),k->new HashMap<>()).put(str(r,"status"),num(r,"amount"));var out=new ArrayList<Progress>();grouped.forEach((type,states)->{long total=states.values().stream().mapToLong(Long::longValue).sum(),draft=states.getOrDefault("DRAFT",0L),review=states.getOrDefault("REVIEW",0L),approved=states.getOrDefault("APPROVED",0L);out.add(new Progress(code(type),type.endsWith("PROTOCOL")?"계획서":"보고서",draft,review,approved,total-draft-review-approved,total));});return rows(c.f,"studyPage","my-progress",1,out.size(),out);
    }

    private Admin admin(Context c){
        if(!allowed(c.actor,"document-templates","VIEW",c.permissions))return new Admin("DENIED","",List.of(),empty("DENIED","관리 현황 조회 권한이 없습니다."),List.of());
        try{
            var p=new MapSqlParameterSource("today",c.today).addValue("detector",TemplateV071Inventory.VERSION);String totals="(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id AND o.detector_version=:detector)",pending="(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id AND o.detector_version=:detector AND (o.status<>'CONFIRMED' OR o.semantic_confirmed=FALSE OR o.binding_group_id IS NULL))";
            long active=count("SELECT COUNT(*) FROM bda_document_template t WHERE "+TEMPLATE_READY,p),need=count("SELECT COUNT(*) FROM bda_template_marker_occurrence o JOIN bda_document_template t ON t.template_id=o.template_id WHERE t.lifecycle_state<>'RETIRED' AND o.detector_version=:detector AND (o.status<>'CONFIRMED' OR o.semantic_confirmed=FALSE OR o.binding_group_id IS NULL)",p),unscanned=count("SELECT COUNT(*) FROM bda_document_template t WHERE t.lifecycle_state<>'RETIRED' AND t.scan_summary_json IS NULL",p);
            String where=" FROM bda_document_template t WHERE t.lifecycle_state<>'RETIRED'"+(c.f.templates().equals("active")?" AND "+TEMPLATE_READY:c.f.templates().equals("mapping")?" AND ("+pending+">0 OR t.scan_summary_json IS NULL)":"");long total=count("SELECT COUNT(*)"+where,p);int page=page(c.f.templatePage(),total,c.f.size());p.addValue("limit",c.f.size()).addValue("offset",(page-1)*c.f.size());
            var templateRows=sql.query("SELECT t.template_id,t.document_type,t.form_no,t.template_revision,t.status,t.scan_summary_json,"+totals+" total,"+pending+" pending"+where+" ORDER BY t.created_at DESC,t.template_id LIMIT :limit OFFSET :offset",p,(r,n)->new TemplateRow(r.getString("template_id"),code(r.getString("document_type")),r.getString("form_no"),String.valueOf(r.getInt("template_revision")),r.getString("status"),r.getLong("total")-r.getLong("pending"),r.getLong("total"),r.getLong("pending"),r.getString("scan_summary_json")==null,"/admin/document-templates?templateId="+r.getString("template_id")+"&tab=mapping"));
            var kpis=List.of(kpi("activeTemplates","사용 중 양식",active,"개정","승인·활성·유효한 양식",c.f.link("templates","active","admin-templates")),kpi("mapping","매핑 확인 필요",unscanned==0?need:null,"곳",unscanned==0?"관리 양식의 미확정 발생 위치":"확인된 미확정 "+need+"곳 · 미조사 "+unscanned+"개정",c.f.link("templates","mapping","admin-templates")),kpi("masters","마스터 승인",null,"","등록 즉시 사용 정책",""),kpi("generation","문서 생성 오류",null,"","실패 작업 모니터링 미연계",""));
            List<Operation> operations=List.of();if(foundation.roles(c.actor).contains("SYSTEM_ADMIN")){db.queryForObject("SELECT 1",Integer.class);String at=now();operations=List.of(new Operation("Application","요청 응답 확인","현재 대시보드 요청",at),new Operation("DB","조회 성공","현재 연결 SELECT 1",at),new Operation("백업","미연계","백업 모니터링 연결 필요",""),new Operation("저장공간","미연계","저장공간 모니터링 연결 필요",""),new Operation("생성 작업","미연계","실패·재시도 작업 기록 연결 필요",""));}
            return new Admin("READY","",kpis,rows(c.f,"templatePage","admin-templates",page,total,templateRows),operations);
        }catch(DataAccessException e){return new Admin("ERROR","관리 현황을 조회하지 못했습니다. 잠시 후 다시 조회하세요.",List.of(),empty("ERROR","관리 현황 조회 실패"),List.of());}
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> project(Map<String,Object> row){String raw=str(row,"content_json");if(raw.isEmpty()){if(!str(row,"project17_id").isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"과제 개정 원천이 없습니다.");return Map.of();}if(!DocxInspector.hash(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)).equals(row.get("sha256")))throw new ResponseStatusException(HttpStatus.CONFLICT,"과제 공통정보의 무결성 확인이 필요합니다.");return JSON.readValue(raw,Map.class);}
    private static Doc doc(Map<String,Object> row,String prefix,String type){String id=str(row,prefix+"_id");return id.isEmpty()?null:new Doc(id,code(type),str(row,prefix+"_version").isEmpty()?str(row,prefix+"_number"):str(row,prefix+"_version"),prefix.equals("approved")?"APPROVED":str(row,prefix+"_status"),documentUrl(id,type,str(row,prefix+"_contract")));}
    private static String documentUrl(String id,String type,String contract){return "/studies/documents/"+id+("V071".equals(contract)?"/write":"");}
    private static String code(String type){return switch(type){case "METHOD_VALIDATION_PROTOCOL"->"MVP";case "METHOD_VALIDATION_REPORT"->"MVR";case "SAMPLE_ANALYSIS_PROTOCOL"->"SAP";case "SAMPLE_ANALYSIS_REPORT"->"SAR";default->type;};}
    private static String taskLabel(String kind){return switch(kind){case "APPROVAL"->"검토·승인";case "CORRECTION"->"보완 작성";case "WAITING"->"승인 요청 중";default->"문서 작성";};}
    private static String version(ResultSet r)throws SQLException{String value=r.getString("version_label");return value==null?r.getString("version_no"):value;}
    private static Kpi kpi(String key,String label,Long count,String unit,String detail,String href){return new Kpi(key,label,count,unit,detail,href);}
    private long count(String query,MapSqlParameterSource p){return sql.queryForObject(query,p,Long.class);}
    private static long num(Map<String,Object> m,String key){return ((Number)m.get(key)).longValue();}
    private static String str(Map<String,Object> m,String key){return Objects.toString(m.get(key),"");}
    private static String now(){return ZonedDateTime.now(ZONE).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));}
    private static LocalDateTime local(Object value){if(value instanceof Timestamp t)return t.toLocalDateTime();if(value instanceof LocalDateTime t)return t;return null;}
    private static String utc(LocalDateTime value){return value==null?"":value.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZONE).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));}
    private static int page(int requested,long total,int size){return Math.min(requested,Math.max(1,(int)((total+size-1)/size)));}
    private static <T> Rows<T> rows(DashboardFilter f,String key,String anchor,int page,long total,List<T> rows){int pages=Math.max(1,(int)((total+f.size()-1)/f.size()));return new Rows<>(rows.isEmpty()?"EMPTY":"READY","",total,page,pages,List.copyOf(rows),page>1?f.link(key,String.valueOf(page-1),anchor):"",page<pages?f.link(key,String.valueOf(page+1),anchor):"");}
    private static <T> Rows<T> empty(String state,String message){return new Rows<>(state,message,null,1,1,List.of(),"","");}
    private static <T> Rows<T> unavailable(Work work){return empty(work.state(),work.message());}
    private static <T> Rows<T> safeRows(Supplier<Rows<T>> source){try{return source.get();}catch(DataAccessException e){return empty("ERROR","목록을 조회하지 못했습니다. 잠시 후 다시 조회하세요.");}catch(ResponseStatusException e){if(e.getStatusCode().value()!=409)throw e;return empty("ERROR","조회 자료의 무결성 확인이 필요합니다. 담당자에게 확인을 요청하세요.");}}
}

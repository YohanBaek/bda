package com.ibc.bda.foundation;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.document.AutomationAudit;

/** Personnel information belongs to the existing authentication account, never a duplicate user master. */
@Service
public class UserEmploymentService {
 public static final String FIELDS="department_name,department_code_id,team_name,position_code_id,grade_code_id,job_duty,hire_date,is_resigned,resignation_date,updated_by,updated_at_utc";
 public static final String KEEP_LEGACY_DEPARTMENT="__KEEP_LEGACY__";
 private final JdbcTemplate db;private final FoundationService foundation;private final AutomationAudit audit;
 public UserEmploymentService(JdbcTemplate d,FoundationService f,AutomationAudit a){db=d;foundation=f;audit=a;}
 public List<Map<String,Object>> codes(String actor,String group){
  foundation.require(actor,"users","VIEW");if(!Set.of("USER_DEPARTMENT","USER_POSITION","USER_GRADE").contains(group))FoundationService.bad("부서·직책·직급을 선택하세요.");
  var rows=db.queryForList("SELECT code_id,code_value,code_name,is_active FROM system_codes WHERE group_code=? ORDER BY sort_order,code_value",group);var counts=new HashMap<Object,Integer>();for(var row:rows)counts.merge(row.get("code_name"),1,Integer::sum);
  for(var row:rows)row.put("display_name",row.get("code_name")+(counts.get(row.get("code_name"))>1?" ("+row.get("code_value")+")":""));return rows;
 }
 public List<Map<String,Object>> impacts(String actor,String user){foundation.require(actor,"users","VIEW");return db.queryForList("SELECT a.assignment_id,p.study_no,p.project_type,c.code_name,a.effective_from,a.effective_to FROM bda_project_user_assignment a JOIN bda_project p ON p.project_id=a.project_id JOIN system_codes c ON c.code_id=a.role_code_id WHERE a.user_id=? AND a.is_active=TRUE ORDER BY p.study_no,c.sort_order",user);}
 public List<Map<String,Object>> history(String actor,String user){foundation.require(actor,"users","VIEW");return db.queryForList("SELECT e.recorded_at,e.actor_id,e.reason,c.before_json,c.after_json FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id WHERE e.target_type='USER' AND e.action='USER_EMPLOYMENT_SAVE' AND e.target_id=? ORDER BY e.recorded_at DESC,c.change_id DESC LIMIT 100",user);}
 @Transactional public void save(String actor,Map<String,String> f,Set<String> roles){
  foundation.require(actor,"users","WRITE");db.queryForList("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");
  String user=f.getOrDefault("userId","");boolean fresh=flag(f,"create"),resigned=flag(f,"isResigned"),active=flag(f,"active");
  var before=fresh?Map.<String,Object>of():db.queryForMap("SELECT user_id,user_name,email,is_active,row_revision,"+FIELDS+" FROM users WHERE user_id=? FOR UPDATE",user);
  LocalDate hire=date(f,"hireDate"),end=date(f,"resignationDate");
  if(resigned&&end==null||hire!=null&&end!=null&&end.isBefore(hire))FoundationService.bad("퇴사 여부와 입사일·퇴사일을 확인하세요. 퇴사 시 퇴사일은 필수입니다.");
  if(!fresh&&Boolean.TRUE.equals(before.get("is_resigned"))&&!resigned&&active)FoundationService.bad("복직 시 먼저 비활성 상태로 저장한 후 별도로 계정을 활성화하세요.");
  var department=department(f,before,fresh);
  String position=code(f,"positionCodeId","USER_POSITION",before.get("position_code_id")),grade=code(f,"gradeCodeId","USER_GRADE",before.get("grade_code_id"));
  String reason=FoundationService.registrationReason(fresh,f.get("reason"));
  foundation.saveUser(actor,user,f.get("userName"),f.get("email"),fresh&&resigned?false:active,roles,f.getOrDefault("password",""),fresh,Long.parseLong(f.getOrDefault("revision","0")),reason);
  db.update("UPDATE users SET is_active=?,department_name=?,department_code_id=?,team_name=?,position_code_id=?,grade_code_id=?,job_duty=?,hire_date=?,is_resigned=?,resignation_date=?,updated_by=?,updated_at_utc=? WHERE user_id=?",active,department.name(),department.id(),optional(f,"teamName",100),position,grade,optional(f,"jobDuty",500),hire,resigned,end,actor,LocalDateTime.now(ZoneOffset.UTC),user);
  if(resigned)db.update("UPDATE user_invitations SET consumed_at=? WHERE user_id=? AND consumed_at IS NULL",LocalDateTime.now(ZoneOffset.UTC),user);
  long admins=db.queryForObject("SELECT COUNT(*) FROM users u JOIN user_system_roles r ON r.user_id=u.user_id WHERE r.role_code='SYSTEM_ADMIN' AND u.is_active=TRUE AND u.is_resigned=FALSE AND u.invitation_pending=FALSE",Long.class);
  if(admins==0)FoundationService.bad("최종 운영 시스템 관리자는 퇴사 처리할 수 없습니다.");
  var after=db.queryForMap("SELECT user_id,user_name,email,is_active,row_revision,"+FIELDS+" FROM users WHERE user_id=?",user);
  audit.recordEntity(actor,"USER_EMPLOYMENT_SAVE","USER",user,null,before,after,reason);
 }
 private String code(Map<String,String> f,String key,String group,Object old){String id=f.containsKey(key)?optional(f,key,36):Objects.toString(old,"");if(id.isBlank())return null;var rows=db.queryForList("SELECT group_code,is_active FROM system_codes WHERE code_id=? FOR UPDATE",id);if(rows.isEmpty()||!group.equals(rows.get(0).get("group_code"))||!id.equals(old)&&!Boolean.TRUE.equals(rows.get(0).get("is_active")))FoundationService.bad("부서·직책·직급의 코드 그룹과 사용 상태를 확인하세요.");return id;}
 private record Department(String id,String name){}
 private Department department(Map<String,String> form,Map<String,Object> before,boolean fresh){
  String legacy=Objects.toString(before.get("department_name"),"");var input=new HashMap<>(form);
  if(!form.containsKey("departmentCodeId")&&form.containsKey("departmentName")){
   String text=optional(form,"departmentName",100);
   if(!text.equals(legacy)){
    if(text.isEmpty())input.put("departmentCodeId","");
    else{var matches=db.queryForList("SELECT code_id FROM system_codes WHERE group_code='USER_DEPARTMENT' AND code_name=? AND is_active=TRUE",text);if(matches.size()!=1)FoundationService.bad("등록된 부서를 선택하세요. 기존 부서는 그대로 유지할 수 있습니다.");input.put("departmentCodeId",matches.get(0).get("code_id").toString());}
   }
  }
  if(KEEP_LEGACY_DEPARTMENT.equals(input.get("departmentCodeId"))){
   if(fresh||before.get("department_code_id")!=null||legacy.isBlank())FoundationService.bad("유지할 기존 부서가 없습니다. 등록된 부서를 선택하세요.");
   return new Department(null,legacy);
  }
  String id=code(input,"departmentCodeId","USER_DEPARTMENT",before.get("department_code_id"));
  if(id!=null)return new Department(id,db.queryForObject("SELECT code_name FROM system_codes WHERE code_id=?",String.class,id));
  return new Department(null,input.containsKey("departmentCodeId")?"":legacy);
 }
 public static String optional(Map<String,String> f,String key,int max){String v=f.getOrDefault(key,"").trim();if(v.length()>max||v.indexOf('\0')>=0)FoundationService.bad("입력 길이를 확인하세요: "+key);return v;}
 public static boolean flag(Map<String,String> f,String key){return Set.of("true","on").contains(f.getOrDefault(key,"false"));}
 private static LocalDate date(Map<String,String> f,String k){String s=optional(f,k,10);try{return s.isBlank()?null:LocalDate.parse(s);}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"올바른 날짜를 입력하세요.");}}
}

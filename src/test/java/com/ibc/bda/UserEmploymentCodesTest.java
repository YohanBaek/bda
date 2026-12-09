package com.ibc.bda;

import com.ibc.bda.foundation.*;
import com.ibc.bda.document.ProjectOperations;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:hr_codes;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=hr-test-only","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'","bda.mail.enabled=false"})
@org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc
class UserEmploymentCodesTest {
 static final String URL="jdbc:h2:mem:hr_codes;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
 @Autowired JdbcTemplate db;@Autowired UserEmploymentService employment;@Autowired ManagementService management;@Autowired FoundationService foundation;@Autowired ProjectOperations operations;@Autowired MockMvc mvc;
 @org.springframework.test.context.bean.override.mockito.MockitoBean org.springframework.mail.javamail.JavaMailSender mail;
 Flyway flyway(String target){var config=Flyway.configure().dataSource(URL,"sa","hr-test-only").cleanDisabled(false);if(target!=null)config.target(target);return config.load();}
 @BeforeEach void setup(){flyway(null).clean();flyway(null).migrate();users();}
 void users(){for(String u:List.of("admin","employee","outsider")){db.update("INSERT INTO users(user_id,password,user_name,email,must_change_password) VALUES(?,'unused',?,?,FALSE)",u,u,u+"@example.test");db.update("INSERT INTO user_system_roles VALUES(?,?)",u,u.equals("admin")?"SYSTEM_ADMIN":"USER");}db.update("INSERT INTO user_menu_action_permissions VALUES('admin','studies','VIEW')");}
 String id(String group,String name){return db.queryForObject("SELECT code_id FROM system_codes WHERE group_code=? AND code_name=?",String.class,group,name);}
 String department(){return id("USER_DEPARTMENT","분석사업실");}
 Map<String,String> form(String user){return new HashMap<>(Map.of("userId",user,"userName",user,"email",user+"@example.test","active","true","revision",db.queryForObject("SELECT row_revision FROM users WHERE user_id=?",Long.class,user).toString(),"reason","인사 정보 변경"));}
 Map<String,String> selected(){var f=form("employee");f.put("departmentCodeId",department());f.put("positionCodeId",id("USER_POSITION","팀장"));f.put("gradeCodeId",id("USER_GRADE","대리"));return f;}
 void reject(Runnable action){assertEquals(400,assertThrows(ResponseStatusException.class,action::run).getStatusCode().value());}

 @Test void requestedLabelsAreSeededInOrderAndGroupsRemainDistinct(){
  assertEquals(List.of("분석사업실"),employment.codes("admin","USER_DEPARTMENT").stream().map(r->r.get("code_name")).toList());
  assertEquals(List.of("팀원","팀장","본부장","대표이사"),employment.codes("admin","USER_POSITION").stream().map(r->r.get("code_name")).toList());
  assertEquals(List.of("사원","주임","대리","과장","차장","부장","이사","상무","전무","부사장","사장"),employment.codes("admin","USER_GRADE").stream().map(r->r.get("code_name")).toList());
  assertEquals(16,db.queryForObject("SELECT COUNT(*) FROM system_codes WHERE group_code IN ('USER_DEPARTMENT','USER_POSITION','USER_GRADE') AND is_active=TRUE",Integer.class));
 }
 @Test void userFormsUseCodeSelectsWithAllRequestedLabels()throws Exception{
  for(String path:List.of("/admin/users/new","/admin/users/employee/edit")){
   String html=mvc.perform(get(path).with(user("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
   for(String name:List.of("departmentCodeId","positionCodeId","gradeCodeId"))assertTrue(html.contains("<select name=\""+name+"\""));
   for(String label:List.of("분석사업실","팀원","팀장","본부장","대표이사","사원","주임","대리","과장","차장","부장","이사","상무","전무","부사장","사장"))assertTrue(html.contains(label),label);
   assertFalse(html.contains("name=\"departmentName\""));assertFalse(html.contains("USER_POSITION"));
  }
 }
 @Test void saveUsesSelectedDepartmentLabelAndKeepsRolesSeparate(){
  var f=selected();f.put("departmentName","조작한 직접 입력");employment.save("admin",f,Set.of("USER"));
  var row=db.queryForMap("SELECT department_code_id,department_name,position_code_id,grade_code_id FROM users WHERE user_id='employee'");
  assertEquals(department(),row.get("department_code_id"));assertEquals("분석사업실",row.get("department_name"));assertEquals(id("USER_POSITION","팀장"),row.get("position_code_id"));assertEquals(id("USER_GRADE","대리"),row.get("grade_code_id"));assertEquals(Set.of("USER"),new HashSet<>(foundation.roles("employee")));
  assertTrue(employment.history("admin","employee").get(0).get("after_json").toString().contains("department_code_id"));
 }
 @Test void mismatchedGroupsAndUnknownDepartmentsAreRejectedBeforeAccountChanges(){
  var before=db.queryForMap("SELECT row_revision,auth_epoch,department_code_id FROM users WHERE user_id='employee'");
  var f=selected();f.put("departmentCodeId",id("USER_GRADE","사원"));reject(()->employment.save("admin",f,Set.of("USER")));
  f.put("departmentCodeId","unknown-code");reject(()->employment.save("admin",f,Set.of("USER")));
  f.remove("departmentCodeId");f.put("departmentName","등록되지 않은 새 부서");reject(()->employment.save("admin",f,Set.of("USER")));
  assertEquals(before,db.queryForMap("SELECT row_revision,auth_epoch,department_code_id FROM users WHERE user_id='employee'"));
 }
 @Test void inactiveCodesMayBeKeptButCannotBeAssignedToAnotherUser(){
  employment.save("admin",selected(),Set.of("USER"));
  for(String code:List.of(department(),id("USER_POSITION","팀장"),id("USER_GRADE","대리")))db.update("UPDATE system_codes SET is_active=FALSE WHERE code_id=?",code);
  employment.save("admin",selected(),Set.of("USER"));
  var f=form("outsider");f.put("departmentCodeId",department());reject(()->employment.save("admin",f,Set.of("USER")));
  f.remove("departmentCodeId");f.put("positionCodeId",id("USER_POSITION","팀장"));reject(()->employment.save("admin",f,Set.of("USER")));
  f.remove("positionCodeId");f.put("gradeCodeId",id("USER_GRADE","대리"));reject(()->employment.save("admin",f,Set.of("USER")));
 }
 @Test void unlinkedLegacyDepartmentCanBeKeptOrExplicitlyReplaced()throws Exception{
  db.update("UPDATE users SET department_name='기존 외부 부서' WHERE user_id='employee'");
  mvc.perform(get("/admin/users/employee/edit").with(user("admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("기존 부서 유지: 기존 외부 부서")));
  var f=form("employee");f.put("departmentCodeId",UserEmploymentService.KEEP_LEGACY_DEPARTMENT);employment.save("admin",f,Set.of("USER"));
  assertEquals("기존 외부 부서",db.queryForObject("SELECT department_name FROM users WHERE user_id='employee'",String.class));assertNull(db.queryForObject("SELECT department_code_id FROM users WHERE user_id='employee'",String.class));
  employment.save("admin",selected(),Set.of("USER"));assertEquals(department(),db.queryForObject("SELECT department_code_id FROM users WHERE user_id='employee'",String.class));
 }
 @Test void omittedHrSelectionsPreserveExistingBindingsAndBlankSelectionClears(){
  employment.save("admin",selected(),Set.of("USER"));var stored=db.queryForMap("SELECT department_code_id,position_code_id,grade_code_id FROM users WHERE user_id='employee'");
  employment.save("admin",form("employee"),Set.of("USER"));assertEquals(stored,db.queryForMap("SELECT department_code_id,position_code_id,grade_code_id FROM users WHERE user_id='employee'"));
  var f=form("employee");f.put("departmentCodeId","");employment.save("admin",f,Set.of("USER"));assertEquals("",db.queryForObject("SELECT department_name FROM users WHERE user_id='employee'",String.class));assertNull(db.queryForObject("SELECT department_code_id FROM users WHERE user_id='employee'",String.class));
 }
 @Test void renamedCodeAppearsInUserListsAndProjectLookupWithoutRewritingStoredHistory(){
  employment.save("admin",selected(),Set.of("USER"));String old=employment.history("admin","employee").get(0).get("after_json").toString();
  db.update("UPDATE system_codes SET code_name='분석사업실 새 명칭',row_revision=row_revision+1 WHERE code_id=?",department());
  assertEquals("분석사업실 새 명칭",management.list("admin","users","새 명칭","",0).rows().get(0).get("department_name"));
  assertEquals("분석사업실 새 명칭",operations.users("admin","새 명칭",foundation).get(0).get("department_name"));
  assertEquals(old,employment.history("admin","employee").get(0).get("after_json"));
 }
 @Test void auditFailureRollsBackAllHrAndAccountChanges(){
  var before=db.queryForMap("SELECT row_revision,auth_epoch,department_name,department_code_id FROM users WHERE user_id='employee'");
  db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_hr_audit CHECK(action<>'USER_EMPLOYMENT_SAVE')");
  try{assertThrows(DataAccessException.class,()->employment.save("admin",selected(),Set.of("USER")));assertEquals(before,db.queryForMap("SELECT row_revision,auth_epoch,department_name,department_code_id FROM users WHERE user_id='employee'"));}finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_hr_audit");}
 }
 @Test void permissionCsrfAndInvalidSelectionUseTheSharedPopup()throws Exception{
  mvc.perform(get("/admin/users/new").with(user("outsider"))).andExpect(status().isForbidden());
  mvc.perform(post("/admin/users/save").with(user("admin"))).andExpect(status().isForbidden());
  mvc.perform(post("/admin/users/save").with(user("admin")).with(csrf()).header("X-BDA-Error-Popup","1").param("userId","employee").param("userName","employee").param("email","employee@example.test").param("active","true").param("roles","USER").param("reason","변경").param("departmentCodeId",id("USER_GRADE","사원")))
   .andExpect(status().isBadRequest()).andExpect(header().string("X-BDA-Error","true")).andExpect(jsonPath("$.message").value(containsString("코드 그룹")));
 }
 @Test void migrationPreservesLocalCodesAndBackfillsOnlyKnownDepartmentLabels(){
  flyway(null).clean();flyway("37").migrate();users();
  db.update("INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,is_active) VALUES('old-dept','USER_DEPARTMENT','기존 부서','LOCAL','분석사업실',FALSE),('old-grade','USER_GRADE','기존 직급','STAFF','기존 등급',TRUE),('old-position','USER_POSITION','기존 직책','LOCAL_LEAD','팀장',FALSE)");
  db.update("UPDATE users SET department_name='분석사업실',position_code_id='old-position',grade_code_id='old-grade' WHERE user_id='employee'");db.update("UPDATE users SET department_name='코드 없는 부서' WHERE user_id='outsider'");
  var old=db.queryForList("SELECT * FROM system_codes ORDER BY code_id");var profile=db.queryForMap("SELECT department_name,position_code_id,grade_code_id,row_revision,auth_epoch FROM users WHERE user_id='employee'");
  flyway(null).migrate();
  var now=db.queryForList("SELECT * FROM system_codes ORDER BY code_id");assertTrue(now.containsAll(old));assertEquals(profile,db.queryForMap("SELECT department_name,position_code_id,grade_code_id,row_revision,auth_epoch FROM users WHERE user_id='employee'"));
  assertEquals("old-dept",db.queryForObject("SELECT department_code_id FROM users WHERE user_id='employee'",String.class));assertNull(db.queryForObject("SELECT department_code_id FROM users WHERE user_id='outsider'",String.class));
  assertEquals("기존 등급",db.queryForObject("SELECT code_name FROM system_codes WHERE code_id='old-grade'",String.class));assertEquals("BDA_STAFF",db.queryForObject("SELECT code_value FROM system_codes WHERE group_code='USER_GRADE' AND code_name='사원'",String.class));
  assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM system_codes WHERE group_code='USER_POSITION' AND code_name='팀장'",Integer.class));
 }
 @Test void duplicateLegacyDepartmentNamesRemainUnlinkedAndChoicesAreDisambiguated(){
  flyway(null).clean();flyway("37").migrate();users();
  db.update("INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name) VALUES('dept-first','USER_DEPARTMENT','부서','FIRST','분석사업실'),('dept-second','USER_DEPARTMENT','부서','SECOND','분석사업실')");
  db.update("UPDATE users SET department_name='분석사업실' WHERE user_id='employee'");flyway(null).migrate();
  assertNull(db.queryForObject("SELECT department_code_id FROM users WHERE user_id='employee'",String.class));
  var options=employment.codes("admin","USER_DEPARTMENT");assertEquals(2,options.size());assertNotEquals(options.get(0).get("display_name"),options.get(1).get("display_name"));
 }
}

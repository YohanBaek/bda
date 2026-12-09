package com.ibc.bda;
import java.util.*;
import java.io.*;
import java.awt.image.BufferedImage;
import java.awt.Color;
import javax.imageio.ImageIO;
import java.sql.*;
import java.time.LocalDate;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.flywaydb.core.Flyway;
import com.ibc.bda.config.AccountSecurity;
import com.ibc.bda.foundation.FoundationService;
import com.ibc.bda.signature.SignatureService;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
@SpringBootTest(properties= {
    "bda.mail.enabled=true","bda.mail.from=noreply@example.test",
    "spring.datasource.url=jdbc:h2:mem:bda_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=test-only"
}
) @org.springframework.test.context.ActiveProfiles("test") @AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS) class ScaffoldApplicationTest {
    private static final String URL="jdbc:h2:mem:bda_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    private static final String PASSWORD="FixtureOnly!12345";
    private String invitationToken() throws Exception {
        var capture=org.mockito.ArgumentCaptor.forClass(jakarta.mail.internet.MimeMessage.class);
        org.mockito.Mockito.verify(mail,org.mockito.Mockito.atLeastOnce()).send(capture.capture());
        Object content=capture.getValue().getContent();
        while(content instanceof jakarta.mail.Multipart multipart)content=multipart.getBodyPart(0).getContent();
        var match=java.util.regex.Pattern.compile("token=([A-Za-z0-9_-]{43})").matcher((String)content);
        assertTrue(match.find());return match.group(1);
    }
    private List<jakarta.mail.Part> mailParts(jakarta.mail.Part part)throws Exception {
        var result=new ArrayList<jakarta.mail.Part>();
        if(part.getContent() instanceof jakarta.mail.Multipart multipart){for(int n=0;n<multipart.getCount();n++)result.addAll(mailParts(multipart.getBodyPart(n)));}
        else result.add(part);
        return result;
    }
    @Autowired com.ibc.bda.foundation.AccountEmail emailContent;
    @Test void brandedEmailsEmbedOriginalLogosEscapeNamesAndKeepCorrectLinks()throws Exception {
        foundation.saveUser("admin","mailuser","<홍길동 & Co>","mailuser@example.test",true,Set.of("USER"),"",true,0,"모의 이메일 디자인 검증");
        var captured=org.mockito.ArgumentCaptor.forClass(jakarta.mail.internet.MimeMessage.class);
        org.mockito.Mockito.verify(mail).send(captured.capture());var message=captured.getValue();message.saveChanges();
        String token=invitationToken();var parts=mailParts(message);
        var html=parts.stream().filter(p->{try{return p.isMimeType("text/html");}catch(Exception e){throw new RuntimeException(e);}}).findFirst().orElseThrow();
        String markup=(String)html.getContent();
        assertTrue(markup.contains("&lt;홍길동 &amp; Co&gt;"));assertFalse(markup.contains("<홍길동"));
        assertTrue(markup.contains("/activate?token="+token));assertTrue(markup.contains("비밀번호 설정하기"));assertTrue(markup.contains("24시간"));
        for(var entry:Map.of("bda-system-logo","bda-reference.png","invites-company-logo","invites-biocore.png").entrySet()){
            var image=parts.stream().filter(p->{try{return Arrays.asList(Optional.ofNullable(p.getHeader("Content-ID")).orElse(new String[0])).contains("<"+entry.getKey()+">");}catch(Exception e){throw new RuntimeException(e);}}).findFirst().orElseThrow();
            assertEquals(jakarta.mail.Part.INLINE,image.getDisposition());assertTrue(image.isMimeType("image/png"));
            try(var actual=image.getInputStream();var original=new org.springframework.core.io.ClassPathResource("static/branding/"+entry.getValue()).getInputStream()){
                assertArrayEquals(original.readAllBytes(),actual.readAllBytes());
            }
            assertTrue(markup.contains("cid:"+entry.getKey()));
        }
        invitations.requestReset("reader","192.0.2.90");
        org.mockito.Mockito.verify(mail,org.mockito.Mockito.times(2)).send(captured.capture());var reset=captured.getValue();reset.saveChanges();
        var resetHtml=mailParts(reset).stream().filter(p->{try{return p.isMimeType("text/html");}catch(Exception e){throw new RuntimeException(e);}}).findFirst().orElseThrow();
        assertTrue(((String)resetHtml.getContent()).contains("/reset-password?token="));assertTrue(((String)resetHtml.getContent()).contains("30분"));
        assertTrue(((String)resetHtml.getContent()).contains("비밀번호 변경하기"));
        var directory=java.nio.file.Path.of("build/qa/email-design");java.nio.file.Files.createDirectories(directory);
        for(boolean resetting:List.of(false,true)){
            var body=emailContent.render("홍길동","hong.gildong","https://bda.example.test/"+(resetting?"reset-password":"activate")+"?token=preview-only",resetting,java.time.LocalDateTime.of(2026,11,19,3,0));
            String preview=body.html();
            for(var entry:Map.of("bda-system-logo","bda-reference.png","invites-company-logo","invites-biocore.png").entrySet())try(var asset=new org.springframework.core.io.ClassPathResource("static/branding/"+entry.getValue()).getInputStream()){
                preview=preview.replace("cid:"+entry.getKey(),"data:image/png;base64,"+Base64.getEncoder().encodeToString(asset.readAllBytes()));
            }
            java.nio.file.Files.writeString(directory.resolve(resetting?"password-reset.html":"registration.html"),preview);
        }
    }
    @Test void loginPasswordResetEmailChangesPasswordAndInvalidatesSessions()throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("href=\"/password-reset\""))).andExpect(content().string(containsString("/branding/invites-biocore.png")));
        mvc.perform(get("/branding/invites-biocore.png")).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("image/png"));
        mvc.perform(get("/password-reset")).andExpect(status().isOk());
        mvc.perform(post("/password-reset").param("username","other")).andExpect(status().isForbidden());
        var stale=as("other");String oldHash=accounts.loadUserByUsername("other").getPassword();
        mvc.perform(post("/password-reset").with(csrf()).with(r->{r.setRemoteAddr("192.0.2.10");return r;}).param("username","other"))
            .andExpect(redirectedUrl("/password-reset?requested"));
        assertEquals(oldHash,accounts.loadUserByUsername("other").getPassword());assertEquals("SENT",invitations.status("other"));
        assertEquals("RESET",db.queryForObject("SELECT purpose FROM user_invitations WHERE user_id='other'",String.class));
        String token=invitationToken(),next="ChangedByReset!12345";
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.activate(token,next,next));
        mvc.perform(get("/reset-password").param("token",token)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(content().string(containsString("action=\"/reset-password\"")));
        mvc.perform(post("/reset-password").param("token",token).param("password",next).param("confirmation",next)).andExpect(status().isForbidden());
        mvc.perform(post("/reset-password").with(csrf()).param("token",token).param("password",next).param("confirmation","mismatch")).andExpect(status().isBadRequest());
        mvc.perform(post("/reset-password").with(csrf()).param("token",token).param("password",next).param("confirmation",next)).andExpect(redirectedUrl("/login?changed"));
        assertTrue(encoder.matches(next,accounts.loadUserByUsername("other").getPassword()));
        mvc.perform(get("/").with(stale)).andExpect(redirectedUrl("/login?expired"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.resetPassword(token,next,next));
        mvc.perform(post("/login").with(csrf()).param("username","other").param("password",next)).andExpect(redirectedUrl("/"));
    }
    @Test void resetRequestsShowUnknownIdErrorAndEnforceRateLimits()throws Exception {
        for(String id:List.of("missing-user","invalid id"))mvc.perform(post("/password-reset").with(csrf()).with(r->{r.setRemoteAddr("192.0.2.20");return r;}).param("username",id))
            .andExpect(status().isBadRequest()).andExpect(view().name("password-reset"))
            .andExpect(content().string(containsString("등록되지 않은 아이디입니다. 아이디를 확인해 주세요.")))
            .andExpect(content().string(containsString("value=\""+id+"\"")));
        mvc.perform(post("/password-reset").with(csrf()).with(r->{r.setRemoteAddr("192.0.2.20");return r;}).param("username","inactive"))
            .andExpect(redirectedUrl("/password-reset?requested"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM user_invitations",Integer.class));
        org.mockito.Mockito.verify(mail,org.mockito.Mockito.never()).send(org.mockito.ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
        invitations.requestReset("other","192.0.2.21");String first=invitationToken();
        invitations.requestReset("other","192.0.2.21");assertEquals(first,invitationToken());
        org.mockito.Mockito.verify(mail,org.mockito.Mockito.times(1)).send(org.mockito.ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
        for(int n=0;n<5;n++)invitations.requestReset("missing-user","192.0.2.22");
        invitations.requestReset("reader","192.0.2.22");assertEquals("NONE",invitations.status("reader"));
        db.update("UPDATE user_invitations SET issued_at=? WHERE user_id='other'",java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).minusMinutes(2));
        invitations.requestReset("other","192.0.2.21");String second=invitationToken();assertNotEquals(first,second);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.resetPassword(first,"NewReset!123456","NewReset!123456"));
        db.update("UPDATE user_invitations SET expires_at=? WHERE user_id='other'",java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).minusSeconds(1));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.resetPassword(second,"NewReset!123456","NewReset!123456"));
    }
    @Test void resetMailFailureDoesNotChangeAccountAndEditedEmailInvalidatesToken()throws Exception {
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("synthetic SMTP failure")).when(mail).send(org.mockito.ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
        invitations.requestReset("reader","192.0.2.30");String token=invitationToken();
        assertEquals("FAILED",invitations.status("reader"));
        assertTrue(encoder.matches(PASSWORD,accounts.loadUserByUsername("reader").getPassword()));
        assertEquals(false,foundation.account("reader").get("invitation_pending"));
        db.update("UPDATE users SET email='changed@example.test' WHERE user_id='reader'");
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.resetPassword(token,"NewReset!123456","NewReset!123456"));
    }
    @Test void invitationEmailActivatesAccountOnlyOnce() throws Exception {
        mvc.perform(post("/admin/users/save").with(as("admin")).with(csrf()).param("userId","invitee").param("userName","초대 사용자").param("email","invitee@example.test").param("roles","USER").param("active","true").param("create","true").param("reason","초대 등록"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/users/invitee/edit?registered"));
        assertFalse(accounts.loadUserByUsername("invitee").isEnabled());
        assertEquals("SENT",invitations.status("invitee"));
        String token=invitationToken();
        assertNotEquals(token,db.queryForObject("SELECT token_hash FROM user_invitations WHERE user_id='invitee'",String.class));
        mvc.perform(get("/admin/users/invitee/edit").with(as("admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("SMTP 서버 접수 완료")));
        mvc.perform(get("/activate").param("token",token)).andExpect(status().isOk()).andExpect(header().string("Referrer-Policy","no-referrer"));
        mvc.perform(post("/activate").param("token",token).param("password",PASSWORD).param("confirmation",PASSWORD)).andExpect(status().isForbidden());
        mvc.perform(post("/activate").with(csrf()).param("token",token).param("password",PASSWORD).param("confirmation",PASSWORD)).andExpect(redirectedUrl("/login?changed"));
        assertTrue(accounts.loadUserByUsername("invitee").isEnabled());
        assertTrue(encoder.matches(PASSWORD,accounts.loadUserByUsername("invitee").getPassword()));
        assertEquals(false,foundation.account("invitee").get("must_change_password"));
        mvc.perform(post("/activate").with(csrf()).param("token",token).param("password",PASSWORD).param("confirmation",PASSWORD)).andExpect(status().isBadRequest());
    }
    @Test void invitationFailureKeepsAccountPendingAndResendInvalidatesOldLink() throws Exception {
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("synthetic failure")).when(mail).send(org.mockito.ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
        foundation.saveUser("admin","invitee","초대","invitee@example.test",true,java.util.Set.of("USER"),"",true,0,"등록");
        String old=invitationToken();
        assertEquals("FAILED",invitations.status("invitee"));assertFalse(accounts.loadUserByUsername("invitee").isEnabled());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->foundation.resendInvitation("other","invitee","권한 없음"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->foundation.resendInvitation("admin","invitee","대기 제한"));
        db.update("UPDATE user_invitations SET issued_at=?",java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).minusMinutes(2));
        org.mockito.Mockito.doNothing().when(mail).send(org.mockito.ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
        foundation.resendInvitation("admin","invitee","재발송");String next=invitationToken();assertNotEquals(old,next);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.activate(old,PASSWORD,PASSWORD));
        db.update("UPDATE user_invitations SET expires_at=?",java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).minusSeconds(1));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.activate(next,PASSWORD,PASSWORD));
    }
    @Test void invitationRollsBackWithoutSendingAndAccountEditsInvalidateLink() throws Exception {
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_invitation_registration CHECK(target_id <> 'rollback')");
        try{assertThrows(Exception.class,()->foundation.saveUser("admin","rollback","초대","bad@example.test",true,java.util.Set.of("USER"),"",true,0,""));}
        finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_invitation_registration");}
        org.mockito.Mockito.verify(mail,org.mockito.Mockito.never()).send(org.mockito.ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM users WHERE user_id='rollback'",Integer.class));
        foundation.saveUser("admin","invitee","초대","invitee@example.test",true,java.util.Set.of("USER"),"",true,0,"등록");String token=invitationToken();
        foundation.saveUser("admin","invitee","초대","changed@example.test",true,java.util.Set.of("USER"),"",false,0,"이메일 수정");
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->invitations.activate(token,PASSWORD,PASSWORD));
        mvc.perform(get("/admin/users/new").with(as("admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("USER (일반 사용자)"))).andExpect(content().string(containsString("ADMIN (관리자)")));
    }
    @Test void requestBindingsDoNotDependOnCompilerParameterNames() {
        for(Class<?> controller:List.of(com.ibc.bda.common.controller.AccountController.class,com.ibc.bda.common.controller.AdminController.class)) {
            for(var method:controller.getDeclaredMethods())for(var parameter:method.getParameters()) {
                var request=parameter.getAnnotation(org.springframework.web.bind.annotation.RequestParam.class);
                if(request!=null)assertFalse(request.name().isBlank() && request.value().isBlank(),method.getName());
                var path=parameter.getAnnotation(org.springframework.web.bind.annotation.PathVariable.class);
                if(path!=null)assertFalse(path.name().isBlank() && path.value().isBlank(),method.getName());
            }
        }
    }
    @org.springframework.test.context.bean.override.mockito.MockitoBean org.springframework.mail.javamail.JavaMailSender mail;
    @Autowired com.ibc.bda.foundation.InvitationService invitations;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired FoundationService foundation;
    @Autowired com.ibc.bda.foundation.ManagementService management;
    @Autowired SignatureService signatures;
    @Autowired AccountSecurity accounts;
    @Autowired PasswordEncoder encoder;
    @BeforeAll void schema() {
        Flyway.configure().dataSource(URL,"sa","test-only").load().migrate();
    }
    @BeforeEach void fixtures() {
        org.mockito.Mockito.when(mail.createMimeMessage()).thenAnswer(call -> new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new java.util.Properties())));
        for(String table:List.of("bda_audit_document_impact","bda_audit_impact","bda_audit_change","ba_ai_model_policies","ba_ai_generation_tests","ba_ai_service_job_locks","ba_ai_sync_jobs","ba_ai_models","ba_ai_services","user_invitations","user_signature_versions","user_menu_action_permissions","user_system_roles","system_notices","users","ba_audit_events","system_access_logs"))db.update("DELETE FROM "+table);
        db.update("INSERT INTO ba_ai_model_policies(task_code) VALUES('AI_TEST')");
        db.update("DELETE FROM system_menus WHERE menu_id NOT IN ('users','menus','permissions','codes','notices','audit-events','access-logs','ai-services','studies','organizations','document-templates','document-mappings','analysis-codes','document-resources')");
        db.update("DELETE FROM system_codes WHERE group_code NOT IN ('BA_DOCUMENT_TYPE','UNIT','PROJECT_PERSONNEL_ROLE','PROJECT_SCHEDULE_TYPE')");
        db.update("UPDATE system_menus SET is_active=TRUE,row_revision=0");
        for(String id:List.of("admin","reader","other","forced","inactive")) {
            db.update("INSERT INTO users(user_id,password,user_name,email,is_active,must_change_password) VALUES(?,?,?,?,?,?)",id,encoder.encode(PASSWORD),id,id+"@example.test",!id.equals("inactive"),id.equals("forced"));
        }
        for(String role:List.of("SYSTEM_ADMIN","AUDITOR","ADMIN"))db.update("INSERT INTO user_system_roles VALUES('admin',?)",role);
        db.update("INSERT INTO user_system_roles VALUES('reader','ADMIN')");
        db.update("INSERT INTO user_menu_action_permissions SELECT 'admin',menu_id,'VIEW' FROM system_menus");
        db.update("INSERT INTO user_menu_action_permissions SELECT 'admin',menu_id,'WRITE' FROM system_menus");
        db.update("INSERT INTO user_menu_action_permissions VALUES('reader','codes','VIEW')");
        db.update("INSERT INTO user_menu_action_permissions SELECT 'admin',menu_id,'DELETE' FROM system_menus WHERE menu_id IN ('users','menus','codes','notices')");
    }
    private org.springframework.test.web.servlet.request.RequestPostProcessor as(String id) {
        return user(accounts.loadUserByUsername(id));
    }
    private static byte[] png()throws Exception {
        var img=new BufferedImage(400,160,BufferedImage.TYPE_INT_ARGB);
        var g=img.createGraphics();
        g.setColor(Color.BLACK);
        g.drawLine(20,20,200,100);
        g.dispose();
        var out=new ByteArrayOutputStream();
        ImageIO.write(img,"png",out);
        return out.toByteArray();
    }
    @Test void loginAndEveryScreenRender()throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk());
        for(String path:List.of("/","/notices","/account/password","/account/signature","/admin/users","/admin/codes","/admin/menus","/admin/permissions","/admin/notices","/admin/audit-events","/admin/access-logs"))mvc.perform(get(path).with(as("admin"))).andExpect(status().isOk());
        mvc.perform(post("/login").with(csrf()).param("username","admin").param("password",PASSWORD)).andExpect(redirectedUrl("/"));
    }
    @Test void forcedInactiveAndRevokedSessions()throws Exception {
        mvc.perform(get("/").with(as("forced"))).andExpect(redirectedUrl("/account/password?required"));
        mvc.perform(get("/account/password").with(as("forced"))).andExpect(status().isOk());
        mvc.perform(post("/login").with(csrf()).param("username","inactive").param("password",PASSWORD)).andExpect(redirectedUrl("/login?error"));
        var stale=as("admin");
        db.update("UPDATE users SET auth_epoch=auth_epoch+1 WHERE user_id='admin'");
        mvc.perform(get("/").with(stale)).andExpect(redirectedUrl("/login?expired"));
    }
    @Test void passwordChangeAndLockout()throws Exception {
        foundation.changePassword("forced",PASSWORD,"DifferentSecret!123");
        assertEquals(false,foundation.account("forced").get("must_change_password"));
        for(int i=0;i<5;i++)mvc.perform(post("/login").with(csrf()).param("username","reader").param("password","wrong"));
        assertFalse(accounts.loadUserByUsername("reader").isAccountNonLocked());
        foundation.unlock("admin","reader",0,"test unlock");
        assertTrue(accounts.loadUserByUsername("reader").isAccountNonLocked());
    }
    @Test void directRequestsAndCsrfAreDenied()throws Exception {
        mvc.perform(get("/admin/codes").with(as("reader"))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(containsString("코드 등록"))));
        mvc.perform(get("/admin/users").with(as("reader"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/codes/save").with(as("admin"))).andExpect(status().isForbidden());
        assertThrows(Exception.class,()->foundation.saveCode("reader","","TEST","test","A","a",0,true,0,"test"));
        mvc.perform(get("/system/ai-services").with(as("admin"))).andExpect(status().isForbidden());
        mvc.perform(get("/bioanalysis/reports").with(as("admin"))).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(as("reader")).with(csrf())).andExpect(redirectedUrl("/login?logout"));
    }
    @Test void systemAdministratorHasAutomaticActionsButInactiveMenusAndAccountsStayBlocked()throws Exception {
        db.update("INSERT INTO user_system_roles VALUES('other','SYSTEM_ADMIN')");
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM user_menu_action_permissions WHERE user_id='other'",Integer.class));
        assertEquals(FoundationService.SYSTEM_MENUS.size(),foundation.menus("other").size());
        for(String menu:FoundationService.SYSTEM_MENUS)foundation.require("other",menu,"VIEW");
        for(String url:List.of("/admin/users","/admin/menus","/admin/permissions","/admin/codes","/admin/audit-events","/admin/access-logs"))
            mvc.perform(get(url).with(as("other"))).andExpect(status().isOk());
        mvc.perform(get("/admin/users/new").with(as("other"))).andExpect(status().isOk());
        foundation.require("other","codes","WRITE");foundation.require("other","codes","DELETE");
        db.update("UPDATE system_menus SET is_active=FALSE WHERE menu_id='codes'");
        assertEquals(FoundationService.SYSTEM_MENUS.size()-1,foundation.menus("other").size());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->foundation.require("other","codes","VIEW"));
        db.update("UPDATE users SET invitation_pending=TRUE WHERE user_id='other'");
        assertTrue(foundation.menus("other").isEmpty());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->foundation.require("other","users","VIEW"));
    }
    @Test void administratorHistoryGrantsControlNavigationAndEndpoints()throws Exception {
        assertTrue(foundation.menus("reader").stream().noneMatch(m->m.get("menu_id").equals("audit-events")));
        mvc.perform(get("/admin/audit-events").with(as("reader"))).andExpect(status().isForbidden());
        db.update("INSERT INTO user_menu_action_permissions VALUES('reader','audit-events','VIEW')");
        db.update("INSERT INTO user_menu_action_permissions VALUES('reader','access-logs','VIEW')");
        var ids=foundation.menus("reader").stream().map(m->m.get("menu_id")).toList();
        assertTrue(ids.containsAll(List.of("audit-events","access-logs")));assertEquals(ids.size(),new java.util.HashSet<>(ids).size());
        mvc.perform(get("/").with(as("reader"))).andExpect(content().string(containsString("href=\"/admin/audit-events\""))).andExpect(content().string(containsString("href=\"/admin/access-logs\"")));
        mvc.perform(get("/admin/audit-events").with(as("reader"))).andExpect(status().isOk());
        mvc.perform(get("/admin/access-logs").with(as("reader"))).andExpect(status().isOk());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->foundation.require("reader","users","VIEW"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->foundation.require("reader","audit-events","WRITE"));
        db.update("DELETE FROM user_system_roles WHERE user_id='reader'");db.update("INSERT INTO user_system_roles VALUES('reader','USER')");
        mvc.perform(get("/admin/audit-events").with(as("reader"))).andExpect(status().isForbidden());
        assertTrue(foundation.menus("reader").stream().noneMatch(m->m.get("menu_id").equals("access-logs")));
        db.update("DELETE FROM user_system_roles WHERE user_id='reader'");db.update("INSERT INTO user_system_roles VALUES('reader','AUDITOR')");
        mvc.perform(get("/admin/audit-events").with(as("reader"))).andExpect(status().isOk());
        db.update("DELETE FROM user_menu_action_permissions WHERE user_id='reader' AND menu_id='audit-events'");
        mvc.perform(get("/admin/audit-events").with(as("reader"))).andExpect(status().isForbidden());
    }
    @Test void systemAdministratorHasAllImplementedActionsWithoutExplicitGrants()throws Exception {
        foundation.savePermissions("admin","admin",0,Set.of("users:WRITE","permissions:WRITE"),"자동 조회와 별도 쓰기 권한");
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM user_menu_action_permissions WHERE user_id='admin'",Integer.class));
        foundation.require("admin","users","WRITE");foundation.require("admin","permissions","WRITE");
        assertEquals(FoundationService.SYSTEM_MENUS.size(),foundation.menus("admin").size());
        mvc.perform(get("/admin/permissions").param("userId","admin").with(as("admin"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.matchesPattern("(?s).*<input(?=[^>]*value=\"users:VIEW\")(?=[^>]*checked)(?=[^>]*disabled)[^>]*>.*")));
        foundation.savePermissions("admin","admin",1,Set.of(),"시스템 관리자 자동 작업 권한");
        for(String menu:FoundationService.SYSTEM_MENUS)for(String action:FoundationService.capabilities(menu))foundation.require("admin",menu,action);
        mvc.perform(get("/admin/permissions").param("userId","admin").with(as("admin"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.matchesPattern("(?s).*<input(?=[^>]*value=\"users:WRITE\")(?=[^>]*checked)(?=[^>]*disabled)[^>]*>.*")));
    }
    @Test void finalAdministratorAndPermissionsAreProtected() {
        assertThrows(Exception.class,()->foundation.saveUser("admin","admin","admin","admin@example.test",false,Set.of("SYSTEM_ADMIN","AUDITOR"),"",false,0,"disable"));
        assertEquals(true,foundation.account("admin").get("is_active"));
        assertThrows(Exception.class,()->foundation.saveUser("admin","admin","admin","admin@example.test",true,Set.of("USER"),"",false,0,"최종 시스템 관리자 역할 제거"));
        assertEquals(0L,((Number)foundation.account("admin").get("row_revision")).longValue());
    }
    @Test void createUserAndSeparateMenuRoleChecks() {
        foundation.saveUser("admin","newuser","New User","new@example.test",true,Set.of("AUDITOR"),PASSWORD,true,0,"new account");
        assertTrue(encoder.matches(PASSWORD,db.queryForObject("SELECT password FROM users WHERE user_id='newuser'",String.class)));
        assertEquals(true,foundation.account("newuser").get("must_change_password"));
        assertThrows(Exception.class,()->foundation.require("newuser","audit-events","VIEW"));
    }
    @Test void delegatedDocumentMenusHonorUserGrantsWithoutAnAdminRole()throws Exception{
        db.update("DELETE FROM user_system_roles WHERE user_id='reader'");db.update("INSERT INTO user_system_roles VALUES('reader','USER')");db.update("DELETE FROM user_menu_action_permissions WHERE user_id='reader'");
        for(String menu:List.of("organizations","document-templates","document-mappings"))db.update("INSERT INTO user_menu_action_permissions VALUES('reader',?,'VIEW')",menu);
        for(String action:List.of("WRITE","DELETE"))db.update("INSERT INTO user_menu_action_permissions VALUES('reader','organizations',?)",action);
        var ids=foundation.menus("reader").stream().map(m->m.get("menu_id")).toList();assertTrue(ids.containsAll(List.of("organizations","document-templates","document-mappings")));assertFalse(ids.contains("studies"));
        for(String menu:List.of("organizations","document-templates","document-mappings"))foundation.require("reader",menu,"VIEW");foundation.require("reader","organizations","WRITE");foundation.require("reader","organizations","DELETE");
        assertThrows(Exception.class,()->foundation.require("reader","document-templates","WRITE"));assertThrows(Exception.class,()->foundation.require("reader","permissions","VIEW"));
        for(String url:List.of("/admin/organizations","/admin/document-templates","/admin/document-mappings"))mvc.perform(get(url).with(as("reader"))).andExpect(status().isOk()).andExpect(content().string(containsString("문서 자동화 관리")));
        mvc.perform(multipart("/admin/document-templates/register").file(new org.springframework.mock.web.MockMultipartFile("file","denied.docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document",new byte[]{1})).with(as("reader")).with(csrf())).andExpect(status().isForbidden());
        db.update("DELETE FROM user_menu_action_permissions WHERE user_id='reader' AND menu_id='organizations' AND action_code='VIEW'");assertThrows(Exception.class,()->foundation.require("reader","organizations","WRITE"));assertFalse(foundation.menus("reader").stream().anyMatch(m->m.get("menu_id").equals("organizations")));
    }
    @Test void codeConflictsAndAuditRollback() {
        foundation.saveCode("admin","","TEST","Test","ONE","One",0,true,0,"create");
        String id=db.queryForObject("SELECT code_id FROM system_codes WHERE group_code='TEST'",String.class);
        foundation.saveCode("admin",id,"TEST","Test","ONE","Updated",0,true,0,"update");
        assertThrows(Exception.class,()->foundation.saveCode("admin",id,"TEST","Test","ONE","Stale",0,true,0,"stale"));
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_test_audit CHECK(reason <> 'test rollback')");
        try {
            assertThrows(Exception.class,()->foundation.saveCode("admin",id,"TEST","Test","ONE","Must rollback",0,true,1,"test rollback"));
            assertEquals("Updated",db.queryForObject("SELECT code_name FROM system_codes WHERE code_id=?",String.class,id));
            assertEquals(1L,db.queryForObject("SELECT row_revision FROM system_codes WHERE code_id=?",Long.class,id));
        }
        finally {
            db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_test_audit");
        }
    }
    @Test void createFormsHideReasonAndServerDefaultsOnlyForNewRecords()throws Exception{
        for(String kind:List.of("users","menus","codes","notices")){
            String page=mvc.perform(get("/admin/"+kind+"/new").with(as("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertTrue(page.contains("name=\"reason\" value=\"신규저장\""));assertFalse(page.contains("<label>변경 사유"));
        }
        mvc.perform(post("/admin/codes/save").with(as("admin")).with(csrf()).param("groupCode","NO_REASON").param("groupName","신규 등록").param("codeValue","ONE").param("codeName","신규 코드").param("active","true")).andExpect(status().is3xxRedirection());
        String code=db.queryForObject("SELECT code_id FROM system_codes WHERE group_code='NO_REASON'",String.class);
        assertEquals("신규저장",db.queryForObject("SELECT reason FROM ba_audit_events WHERE target_id=?",String.class,code));
        assertThrows(Exception.class,()->foundation.saveCode("admin",code,"NO_REASON","신규 등록","ONE","수정 코드",0,true,0,null));
        mvc.perform(post("/admin/users/save").with(as("admin")).with(csrf()).param("userId","reasonless").param("userName","신규 사용자").param("email","reasonless@example.test").param("active","true").param("create","true").param("roles","USER").param("password",PASSWORD)).andExpect(status().is3xxRedirection());
        assertEquals("신규저장",db.queryForObject("SELECT reason FROM ba_audit_events WHERE target_id='reasonless' AND action='USER_CREATE'",String.class));
        mvc.perform(post("/admin/notices/save").with(as("admin")).with(csrf()).param("title","신규 사유 자동").param("content","공지 내용")).andExpect(status().is3xxRedirection());
        assertEquals("신규저장",db.queryForObject("SELECT e.reason FROM ba_audit_events e JOIN system_notices n ON n.notice_id=e.target_id WHERE n.title='신규 사유 자동'",String.class));
        String edit=mvc.perform(get("/admin/codes/"+code+"/edit").with(as("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(edit.contains("<label>변경 사유"));
    }
    @Test void noticePublicationAndCoreMenuProtection() {
        foundation.saveNotice("admin","","Published","Safe <script> text",LocalDate.now(),null,true,0,"publish");
        foundation.saveNotice("admin","","Future","Future",LocalDate.now().plusDays(2),null,true,0,"schedule");
        assertEquals(1,foundation.notices().size());
        assertThrows(Exception.class,()->foundation.saveMenu("admin","users","users",10,false,0,"hide"));
    }
    @Test void signatureVersionsIsolationRevokeAndConflict()throws Exception {
        signatures.save("admin",PASSWORD,0,png(),"first");
        var first=signatures.history("admin").get(0);
        String firstId=(String)first.get("signature_id");
        byte[] original=signatures.image("admin",firstId);
        assertThrows(Exception.class,()->signatures.image("other",firstId));
        assertThrows(Exception.class,()->signatures.save("admin",PASSWORD,0,png(),"stale"));
        signatures.save("admin",PASSWORD,1,png(),"replace");
        assertArrayEquals(original,signatures.image("admin",firstId));
        assertEquals("REPLACED",signatures.history("admin").get(1).get("state"));
        signatures.revoke("admin",PASSWORD,2,"revoke");
        assertEquals("REVOKED",signatures.history("admin").get(0).get("state"));
        mvc.perform(get("/account/signature/image/"+firstId).with(as("admin"))).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"));
    }
    @Test void signatureValidationAndReauthentication()throws Exception {
        assertThrows(Exception.class,()->signatures.save("admin","wrong",0,png(),"wrong password"));
        assertThrows(Exception.class,()->SignatureService.normalize("<svg/>".getBytes()));
        var out=new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(400,160,BufferedImage.TYPE_INT_ARGB),"png",out);
        assertThrows(Exception.class,()->SignatureService.normalize(out.toByteArray()));
        assertThrows(Exception.class,()->signatures.save("forced",PASSWORD,0,png(),"forced"));
        assertTrue(signatures.history("admin").isEmpty());
    }
    @Test void signatureFormPostIgnoresClaimedOwner()throws Exception {
        mvc.perform(post("/account/signature/save").with(as("admin")).with(csrf()).param("userId","other").param("expectedRevision","0").param("currentPassword",PASSWORD).param("reason","form test").param("signatureData","data:image/png;base64,"+Base64.getEncoder().encodeToString(png()))).andExpect(redirectedUrl("/account/signature?saved"));
        assertEquals(1,signatures.history("admin").size());
        assertTrue(signatures.history("other").isEmpty());
    }
    @Test void runtimeAuditPrivilegesAreAppendOnly()throws Exception {
        db.execute("CREATE USER IF NOT EXISTS audit_runtime PASSWORD 'fixture'");
        db.execute("GRANT SELECT, INSERT ON ba_audit_events TO audit_runtime");
        try(Connection c=DriverManager.getConnection(URL.replace(";DB_CLOSE_DELAY=-1",""),"audit_runtime","fixture");Statement s=c.createStatement()) {
            assertThrows(SQLException.class,()->s.executeUpdate("DELETE FROM ba_audit_events"));
            assertThrows(SQLException.class,()->s.executeUpdate("UPDATE ba_audit_events SET reason='tampered'"));
            assertThrows(SQLException.class,()->s.execute("TRUNCATE TABLE ba_audit_events"));
        }
    }
    @Test void reauthenticationFailuresSurviveRejectedSignatureTransaction()throws Exception {
        for(int i=0;i<5;i++)assertThrows(Exception.class,()->signatures.save("admin","wrong",0,png(),"rejected"));
        assertFalse(accounts.loadUserByUsername("admin").isAccountNonLocked());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM user_signature_versions",Integer.class));
        assertEquals(5,db.queryForObject("SELECT failed_count FROM users WHERE user_id='admin'",Integer.class));
    }
    @Test void signatureAuditFailureRollsBackVersionAndHead()throws Exception {
        signatures.save("admin",PASSWORD,0,png(),null);
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_signature_audit CHECK(reason <> 'reject signature fixture')");
        try {
            assertThrows(Exception.class,()->signatures.save("admin",PASSWORD,1,png(),"reject signature fixture"));
            assertEquals(1L,((Number)foundation.account("admin").get("signature_revision")).longValue());
            assertEquals(1,signatures.history("admin").size());assertEquals("ACTIVE",signatures.history("admin").get(0).get("state"));
        }
        finally {
            db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_signature_audit");
        }
    }
    @Test void concurrentSignatureRegistrationHasOneWinner()throws Exception {
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        byte[] bytes=png();
        try {
            var start=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> task=()-> {
                start.await();
                try {
                    signatures.save("admin",PASSWORD,0,bytes,"concurrent fixture");
                    return true;
                }
                catch(org.springframework.web.server.ResponseStatusException e) {
                    return false;
                }
            }
            ;
            var a=pool.submit(task);
            var b=pool.submit(task);
            start.countDown();
            assertNotEquals(a.get(15,java.util.concurrent.TimeUnit.SECONDS),b.get(15,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(1,signatures.history("admin").size());
        }
        finally {
            pool.shutdownNow();
        }
    }

    @Test void managementFormsAndSearchRender()throws Exception{
        for(String kind:List.of("users","menus","codes","notices"))mvc.perform(get("/admin/"+kind+"/new").with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/admin/users/admin/edit").with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/admin/codes").param("q","BAP").with(as("admin"))).andExpect(status().isOk()).andExpect(content().string(containsString("검체분석 계획서")));
        assertEquals(1,management.list("admin","codes","BAP","",0).total());
        assertEquals(0,management.list("admin","codes","%","",0).total());
    }
    @Test void softDeleteRequiresDeletePermissionAndPreservesHistory(){
        foundation.saveCode("admin","","DELETE_TEST","삭제 시험","ONE","원본",0,true,0,"create");
        String id=db.queryForObject("SELECT code_id FROM system_codes WHERE group_code='DELETE_TEST'",String.class);
        db.update("INSERT INTO user_menu_action_permissions VALUES('reader','codes','WRITE')");
        assertThrows(Exception.class,()->foundation.deactivate("reader","codes",id,0,"denied"));
        assertThrows(Exception.class,()->foundation.saveCode("reader",id,"DELETE_TEST","삭제 시험","ONE","원본",0,false,0,"bypass"));
        foundation.deactivate("admin","codes",id,0,"delete");
        assertEquals(false,db.queryForObject("SELECT is_active FROM system_codes WHERE code_id=?",Boolean.class,id));
        foundation.saveCode("admin",id,"DELETE_TEST","삭제 시험","ONE","원본",0,true,1,"restore");
        assertEquals(true,db.queryForObject("SELECT is_active FROM system_codes WHERE code_id=?",Boolean.class,id));
        assertThrows(Exception.class,()->foundation.deactivate("admin","codes","doc-bap",0,"protected"));
        assertThrows(Exception.class,()->foundation.deactivate("admin","users","admin",0,"last admin"));
        assertEquals(true,foundation.account("admin").get("is_active"));
    }
    @Test void menuRegistrationEditingDeleteAndUrlValidation()throws Exception{
        management.saveMenu("admin","","바로가기","시험 그룹","◫","/#account",20,true,true,0,"create");
        String id=db.queryForObject("SELECT menu_id FROM system_menus WHERE menu_url='/#account'",String.class);
        mvc.perform(get("/admin/menus/"+id+"/edit").with(as("admin"))).andExpect(status().isOk());
        management.saveMenu("admin",id,"수정 메뉴","새 그룹","★","/#announcements",21,true,false,0,"edit");
        assertThrows(Exception.class,()->management.saveMenu("admin",id,"bad","group","x","https://example.com",0,true,false,1,"bad"));
        foundation.deactivate("admin","menus",id,1,"delete");
        assertEquals(false,db.queryForObject("SELECT is_active FROM system_menus WHERE menu_id=?",Boolean.class,id));
        assertThrows(Exception.class,()->foundation.deactivate("admin","menus","menus",0,"protected"));
    }
    @Test void publishedNoticesPinPopupViewsAndDeletion()throws Exception{
        var today=LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));
        String id=foundation.savePublishedNotice("admin","","중요 팝업","<script>alert(1)</script>",today,today.plusDays(2),true,true,true,0,"create");
        foundation.savePublishedNotice("admin","","일반 공지","내용",today,null,true,false,false,0,"normal");
        assertEquals(id,foundation.notices().get(0).get("notice_id"));
        mvc.perform(get("/notices/"+id).with(as("other"))).andExpect(status().isOk()).andExpect(content().string(containsString("&lt;script&gt;")));
        assertEquals(1L,db.queryForObject("SELECT view_count FROM system_notices WHERE notice_id=?",Long.class,id));
        assertEquals(0L,db.queryForObject("SELECT row_revision FROM system_notices WHERE notice_id=?",Long.class,id));
        mvc.perform(get("/").with(as("admin"))).andExpect(content().string(containsString("notice-popup")));
        assertThrows(Exception.class,()->foundation.savePublishedNotice("admin","","bad","bad",today,null,true,false,true,0,"bad popup"));
        foundation.deactivate("admin","notices",id,0,"delete");
        mvc.perform(get("/notices/"+id).with(as("other"))).andExpect(status().isNotFound());
    }
    @Test void filteredAccessHistoryCapturesDeniedRequestsAndNoSecrets()throws Exception{
        mvc.perform(get("/admin/users").param("password","never-store-query").header("User-Agent","FixtureBrowser").with(as("reader"))).andExpect(status().isForbidden());
        var row=db.queryForMap("SELECT * FROM system_access_logs WHERE user_id='reader' AND path='/admin/users'");
        assertEquals("DENIED",row.get("result"));assertEquals("GET",row.get("request_method"));assertEquals("FixtureBrowser",row.get("user_agent"));
        var today=LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));
        assertEquals(1,management.access("admin",today,today,"reader","MENU_ACCESS","DENIED",0).total());
        assertThrows(Exception.class,()->management.access("reader",today,today,"","","",0));
        assertThrows(Exception.class,()->management.access("admin",today.plusDays(1),today,"","","",0));
    }
    @Test void versionTwoMigrationPreservesExistingRecords(){
        String url="jdbc:h2:mem:bda_upgrade;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url,"sa","upgrade-fixture").target("1").load().migrate();
        var old=new JdbcTemplate(new org.springframework.jdbc.datasource.DriverManagerDataSource(url,"sa","upgrade-fixture"));
        old.update("INSERT INTO users(user_id,password,user_name,email) VALUES('legacy','preserved-hash','Existing','existing@example.test')");
        old.update("INSERT INTO user_system_roles VALUES('legacy','SYSTEM_ADMIN')");
        old.update("INSERT INTO user_system_roles VALUES('legacy','AI_ADMIN')");
        old.update("INSERT INTO user_menu_action_permissions VALUES('legacy','users','VIEW')");
        old.update("INSERT INTO user_menu_action_permissions VALUES('legacy','users','WRITE')");
        old.update("INSERT INTO system_notices(notice_id,title,content,author_id,start_date) VALUES('existing-notice','기존 공지','기존 내용','legacy',CURRENT_DATE)");
        old.update("INSERT INTO system_access_logs(log_id,user_id,event_type,path,http_status) VALUES('existing-log','legacy','GET','/admin/users',200)");
        Flyway.configure().dataSource(url,"sa","upgrade-fixture").load().migrate();
        assertEquals(1,old.queryForObject("SELECT COUNT(*) FROM user_system_roles WHERE user_id='legacy' AND role_code='ADMIN'",Integer.class));
        assertEquals(0,old.queryForObject("SELECT COUNT(*) FROM system_role_types WHERE role_code='AI_ADMIN'",Integer.class));
        assertEquals("preserved-hash",old.queryForObject("SELECT password FROM users WHERE user_id='legacy'",String.class));
        assertEquals("기존 내용",old.queryForObject("SELECT content FROM system_notices WHERE notice_id='existing-notice'",String.class));
        assertEquals(false,old.queryForObject("SELECT is_popup FROM system_notices WHERE notice_id='existing-notice'",Boolean.class));
        assertEquals("MENU_ACCESS",old.queryForObject("SELECT event_type FROM system_access_logs WHERE log_id='existing-log'",String.class));
        assertEquals(1,old.queryForObject("SELECT COUNT(*) FROM user_menu_action_permissions WHERE user_id='legacy' AND action_code='DELETE'",Integer.class));
    }

    @Test void commonCodeRightsCanBeDelegatedWithoutSystemAdministratorRole(){
        db.update("INSERT INTO user_menu_action_permissions VALUES('other','codes','VIEW')");
        db.update("INSERT INTO user_menu_action_permissions VALUES('other','codes','WRITE')");
        foundation.saveCode("other","","DELEGATED","위임 시험","ONE","위임 코드",0,true,0,"delegated creation");
        assertEquals(1,management.list("other","codes","DELEGATED","",0).total());
        assertThrows(Exception.class,()->foundation.users("other"));
        assertThrows(Exception.class,()->foundation.deactivate("other","codes","doc-bap",0,"missing delete"));
    }

    @Test void selfProfileUpdatesOnlyOwnNameAndEmail()throws Exception{
        String hash=db.queryForObject("SELECT password FROM users WHERE user_id='other'",String.class);
        mvc.perform(get("/account/profile").with(as("other"))).andExpect(status().isOk());
        mvc.perform(post("/account/profile").with(as("other")).with(csrf()).param("userName","수정한 성명").param("email","changed@example.test").param("expectedRevision","0").param("userId","admin").param("roles","SYSTEM_ADMIN").param("active","false"))
            .andExpect(redirectedUrl("/account/profile?saved"));
        var current=foundation.account("other");assertEquals("수정한 성명",current.get("user_name"));assertEquals("changed@example.test",current.get("email"));
        assertEquals("admin",foundation.account("admin").get("user_name"));assertTrue(foundation.roles("other").isEmpty());assertEquals(true,current.get("is_active"));
        assertEquals(0L,((Number)current.get("auth_epoch")).longValue());assertEquals(hash,db.queryForObject("SELECT password FROM users WHERE user_id='other'",String.class));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM ba_audit_events WHERE action='PROFILE_UPDATE' AND actor_id='other' AND target_id='other'",Integer.class));
        mvc.perform(get("/").with(as("other"))).andExpect(content().string(containsString("수정한 성명")));
    }
    @Test void profileValidationConflictAndAccessControl()throws Exception{
        mvc.perform(get("/account/profile")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/account/profile").with(as("forced"))).andExpect(redirectedUrl("/account/password?required"));
        mvc.perform(post("/account/profile").with(as("other")).param("userName","Test").param("email","valid@example.test").param("expectedRevision","0")).andExpect(status().isForbidden());
        mvc.perform(post("/account/profile").with(as("other")).with(csrf()).param("userName","Test").param("email","invalid-email").param("expectedRevision","0")).andExpect(status().isBadRequest()).andExpect(view().name("profile"));
        assertEquals("other@example.test",foundation.account("other").get("email"));
        foundation.saveProfile("other","최신 성명","latest@example.test",0);
        mvc.perform(post("/account/profile").with(as("other")).with(csrf()).param("userName","오래된 편집").param("email","old@example.test").param("expectedRevision","0")).andExpect(status().isConflict()).andExpect(view().name("profile"));
        assertEquals("최신 성명",foundation.account("other").get("user_name"));
        assertThrows(Exception.class,()->foundation.saveProfile("other"," ","valid@example.test",1));
        assertThrows(Exception.class,()->foundation.saveProfile("inactive","Test","valid@example.test",0));
    }
    @Test void profileAuditFailureRollsBackPersonalInfo(){
        db.execute("ALTER TABLE ba_audit_events ADD CONSTRAINT reject_profile_audit CHECK(action <> 'PROFILE_UPDATE')");
        try{assertThrows(Exception.class,()->foundation.saveProfile("other","Rollback","rollback@example.test",0));
            assertEquals("other",foundation.account("other").get("user_name"));assertEquals(0L,((Number)foundation.account("other").get("row_revision")).longValue());
        }finally{db.execute("ALTER TABLE ba_audit_events DROP CONSTRAINT reject_profile_audit");}
    }

    @Test void sidebarHasOneNoticeEntryAndAccountActionsAreGrouped()throws Exception{
        String html=mvc.perform(get("/").with(as("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        int start=html.indexOf("class=\"workspace-nav\"");String nav=html.substring(start,html.indexOf("</nav>",start));
        assertEquals(1,nav.split("href=\"/notices\"",-1).length-1);
        assertFalse(nav.contains("/admin/notices"));assertFalse(nav.contains("/account/profile"));assertFalse(nav.contains("/account/signature"));assertFalse(nav.contains("/account/password"));
        assertTrue(html.contains("id=\"account-menu\""));assertTrue(html.contains("id=\"sidebar-toggle\""));
        assertTrue(html.contains("brand-art"));assertTrue(html.contains("bda-reference.png"));
    }
    @Test void unifiedNoticePageKeepsManagementAndPublicScopesSeparate()throws Exception{
        var today=LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));
        foundation.savePublishedNotice("admin","","비공개 예정 공지","향후 안내",today.plusDays(2),null,true,false,false,0,"schedule");
        mvc.perform(get("/notices").with(as("admin"))).andExpect(status().isOk()).andExpect(view().name("admin/resource-list")).andExpect(content().string(containsString("비공개 예정 공지")));
        mvc.perform(get("/notices").with(as("other"))).andExpect(status().isOk()).andExpect(view().name("notices")).andExpect(content().string(org.hamcrest.Matchers.not(containsString("비공개 예정 공지"))));
    }

    @Test void pinnedCheckboxControlsOrderNotDashboardVisibility()throws Exception{
        var today=LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));
        String pinned=foundation.savePublishedNotice("admin","","오래된 고정 공지","내용",today,null,true,true,false,0,"create");
        String recent=foundation.savePublishedNotice("admin","","최근 일반 공지","내용",today,null,true,false,false,0,"create");
        db.update("UPDATE system_notices SET created_at=? WHERE notice_id=?",today.minusDays(2).atTime(12,0),pinned);
        db.update("UPDATE system_notices SET created_at=? WHERE notice_id=?",today.minusDays(1).atTime(12,0),recent);
        assertEquals(pinned,foundation.notices().get(0).get("notice_id"));assertEquals(pinned,management.list("admin","notices","","",0).rows().get(0).get("notice_id"));
        mvc.perform(post("/admin/notices/save").with(as("admin")).with(csrf()).param("id",pinned).param("title","오래된 고정 공지").param("content","내용").param("startDate",today.toString()).param("active","true").param("revision","0").param("reason","uncheck pinned"))
            .andExpect(redirectedUrl("/admin/notices?saved"));
        assertEquals(false,db.queryForObject("SELECT is_pinned FROM system_notices WHERE notice_id=?",Boolean.class,pinned));
        assertEquals(recent,foundation.notices().get(0).get("notice_id"));assertEquals(recent,management.list("admin","notices","","",0).rows().get(0).get("notice_id"));
        mvc.perform(get("/").with(as("other"))).andExpect(content().string(containsString("오래된 고정 공지"))).andExpect(content().string(containsString("최근 일반 공지")));
        mvc.perform(post("/admin/notices/save").with(as("admin")).with(csrf()).param("id",pinned).param("title","오래된 고정 공지").param("content","내용").param("startDate",today.toString()).param("active","true").param("pinned","true").param("revision","1").param("reason","check pinned"))
            .andExpect(redirectedUrl("/admin/notices?saved"));
        assertEquals(true,db.queryForObject("SELECT is_pinned FROM system_notices WHERE notice_id=?",Boolean.class,pinned));
        assertEquals(pinned,foundation.notices().get(0).get("notice_id"));
        mvc.perform(get("/").with(as("other"))).andExpect(content().string(containsString("상단 고정</span>")));
    }
}



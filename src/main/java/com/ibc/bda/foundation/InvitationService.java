package com.ibc.bda.foundation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.core.io.ClassPathResource;

@Service
public class InvitationService {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher events;
    private final ObjectProvider<JavaMailSender> mail;
    private final TransactionTemplate independent;
    private final String baseUrl, from;
    private final boolean enabled;
    private final AccountEmail emailContent;
    private record Delivery(String user, String email, String name, String token, String hash, String purpose, LocalDateTime date) {}
    private record ResetWindow(long started, int attempts) {}
    private final Map<String,ResetWindow> resetWindows=new LinkedHashMap<>();
    private synchronized boolean allowReset(String address) {
        long time=System.currentTimeMillis(), interval=15*60*1000L;
        resetWindows.entrySet().removeIf(entry->time-entry.getValue().started()>=interval);
        if(resetWindows.size()>=4096 && !resetWindows.containsKey(address))return false;
        var window=resetWindows.getOrDefault(address,new ResetWindow(time,0));
        if(window.attempts()>=5)return false;
        resetWindows.put(address,new ResetWindow(window.started(),window.attempts()+1));return true;
    }

    public InvitationService(JdbcTemplate db, PasswordEncoder encoder, ApplicationEventPublisher events,
            ObjectProvider<JavaMailSender> mail, PlatformTransactionManager transactions,
            @Value("${bda.invitation.base-url:http://localhost:8180}") String baseUrl,
            @Value("${bda.mail.from:}") String from, @Value("${bda.mail.enabled:false}") boolean enabled, AccountEmail emailContent) {
        this.db=db;this.encoder=encoder;this.events=events;this.mail=mail;this.from=from;
        this.enabled=enabled;
        this.emailContent=emailContent;
        var uri=java.net.URI.create(baseUrl);
        if(!Set.of("http","https").contains(uri.getScheme()) || uri.getHost()==null || uri.getUserInfo()!=null || uri.getQuery()!=null || uri.getFragment()!=null)
            throw new IllegalArgumentException("bda.invitation.base-url must be an absolute HTTP(S) URL");
        this.baseUrl=baseUrl.replaceAll("/+$", "");
        independent=new TransactionTemplate(transactions);
        independent.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }
    private static LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
    private static String hash(String token) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    // Caller holds management_lock and commits account + invitation together. Raw token lives only in this event.
    public void issue(String user) {
        var u=db.queryForMap("SELECT user_name,email,created_at,auth_epoch,is_resigned,is_active,invitation_pending FROM users WHERE user_id=?",user);
        if(Boolean.TRUE.equals(u.get("is_resigned")) || !Boolean.TRUE.equals(u.get("is_active")) || !Boolean.TRUE.equals(u.get("invitation_pending")))FoundationService.bad("활성 상태인 비밀번호 설정 대기 계정만 초대할 수 있습니다.");
        store(user,u,"INVITATION");
    }
    private void store(String user,Map<String,Object> u,String purpose) {
        byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes), digest=hash(token);
        db.update("DELETE FROM user_invitations WHERE user_id=?",user);
        db.update("INSERT INTO user_invitations(user_id,token_hash,email,auth_epoch,expires_at,issued_at,delivery_status,purpose) VALUES(?,?,?,?,?,?,?,?)",user,digest,u.get("email"),u.get("auth_epoch"),purpose.equals("RESET")?now().plusMinutes(30):now().plusHours(24),now(),"PENDING",purpose);
        LocalDateTime date=purpose.equals("RESET")?now():((Timestamp)u.get("created_at")).toLocalDateTime();
        events.publishEvent(new Delivery(user,(String)u.get("email"),(String)u.get("user_name"),token,digest,purpose,date));
    }
    public enum ResetRequest { REQUESTED, NOT_FOUND }
    @Transactional public ResetRequest requestReset(String user,String remoteAddress) {
        if(!allowReset(remoteAddress==null?"unknown":remoteAddress))return ResetRequest.REQUESTED;
        if(user==null)return ResetRequest.NOT_FOUND;
        user=user.trim();if(!user.matches("[A-Za-z0-9_.-]{3,50}"))return ResetRequest.NOT_FOUND;
        db.queryForList("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");
        var rows=db.queryForList("SELECT user_name,email,created_at,auth_epoch,is_resigned,is_active FROM users WHERE user_id=?",user);
        if(rows.isEmpty())return ResetRequest.NOT_FOUND;
        if(Boolean.TRUE.equals(rows.get(0).get("is_resigned")) || !Boolean.TRUE.equals(rows.get(0).get("is_active")))return ResetRequest.REQUESTED;
        var recent=db.queryForList("SELECT issued_at FROM user_invitations WHERE user_id=?",user);
        if(!recent.isEmpty() && ((Timestamp)recent.get(0).get("issued_at")).toLocalDateTime().isAfter(now().minusMinutes(1)))return ResetRequest.REQUESTED;
        store(user,rows.get(0),"RESET");
        db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,?,?,?,?)",FoundationService.id(),"ANONYMOUS","PASSWORD_RESET_REQUEST","USER",user,"등록 이메일로 비밀번호 변경 링크 요청","로그인 화면 비밀번호 초기화");
        return ResetRequest.REQUESTED;
    }
    @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
    public void deliver(Delivery event) {
        String status="NOT_CONFIGURED";
        var sender=mail.getIfAvailable();
        if(enabled && sender!=null && !from.isBlank()) {
            try {
                var message=sender.createMimeMessage();var helper=new MimeMessageHelper(message,true,"UTF-8");
                boolean reset=event.purpose().equals("RESET");
                helper.setFrom(from);helper.setTo(event.email());helper.setSubject(reset?"[bda.] 비밀번호 초기화 안내":"[bda.] 사용자 등록 및 비밀번호 설정 안내");
                String link=baseUrl+(reset?"/reset-password?token=":"/activate?token=")+event.token();
                var body=emailContent.render(event.name(),event.user(),link,reset,event.date());
                helper.setText(body.plain(),body.html());
                helper.addInline("bda-system-logo",new ClassPathResource("static/branding/bda-reference.png"),"image/png");
                helper.addInline("invites-company-logo",new ClassPathResource("static/branding/invites-biocore.png"),"image/png");
                sender.send(message);status="SENT";
            }catch(Exception e){
                status="FAILED";
                // Exception messages can contain credentials/addresses. Record only the exception type.
                org.slf4j.LoggerFactory.getLogger(InvitationService.class).warn("초대 이메일 발송 실패: {}",e.getClass().getSimpleName());
            }
        }
        String outcome=status;
        try { independent.executeWithoutResult(tx->{
            int count=db.update("UPDATE user_invitations SET delivery_status=? WHERE user_id=? AND token_hash=? AND consumed_at IS NULL",outcome,event.user(),event.hash());
            if(count==1)db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,?,?,?,?)",FoundationService.id(),"SYSTEM",event.purpose().equals("RESET")?"PASSWORD_RESET_EMAIL":"INVITATION_EMAIL","USER",event.user(),outcome,"계정 비밀번호 설정 이메일 발송");
        }); } catch(org.springframework.dao.DataAccessException e) {
            org.slf4j.LoggerFactory.getLogger(InvitationService.class).error("초대 이메일 발송 결과 기록 실패. 관리자 화면에서 상태 확인 및 재발송이 필요합니다.");
        }
    }
    public String status(String user) {
        return db.queryForList("SELECT delivery_status FROM user_invitations WHERE user_id=?",String.class,user).stream().findFirst().orElse("NONE");
    }
    @Transactional public void activate(String token,String password,String confirmation) {
        complete(token,password,confirmation,"INVITATION");
    }
    @Transactional public void resetPassword(String token,String password,String confirmation) {
        complete(token,password,confirmation,"RESET");
    }
    private void complete(String token,String password,String confirmation,String purpose) {
        FoundationService.validatePassword(password);
        if(!password.equals(confirmation))FoundationService.bad("비밀번호 확인이 일치하지 않습니다.");
        if(token==null || !token.matches("[A-Za-z0-9_-]{43}"))FoundationService.bad("유효하지 않거나 만료된 링크입니다. 관리자에게 재발송을 요청하세요.");
        db.queryForList("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");
        var rows=db.queryForList("SELECT i.*,u.is_resigned,u.is_active,u.invitation_pending,u.password AS current_password,u.auth_epoch AS current_epoch,u.email AS current_email FROM user_invitations i JOIN users u ON u.user_id=i.user_id WHERE i.token_hash=?",hash(token));
        if(rows.isEmpty())FoundationService.bad("유효하지 않거나 만료된 링크입니다. 관리자에게 재발송을 요청하세요.");
        var r=rows.get(0);
        if(!purpose.equals(r.get("purpose")) || r.get("consumed_at")!=null || !((Timestamp)r.get("expires_at")).toLocalDateTime().isAfter(now()) || Boolean.TRUE.equals(r.get("is_resigned")) || !Boolean.TRUE.equals(r.get("is_active")) || (purpose.equals("INVITATION") && !Boolean.TRUE.equals(r.get("invitation_pending"))) || !r.get("email").equals(r.get("current_email")) || ((Number)r.get("auth_epoch")).longValue()!=((Number)r.get("current_epoch")).longValue())
            FoundationService.bad("유효하지 않거나 만료된 링크입니다. 관리자에게 재발송을 요청하세요.");
        if(purpose.equals("RESET") && encoder.matches(password,(String)r.get("current_password")))FoundationService.bad("현재와 다른 비밀번호를 입력하세요.");
        String user=(String)r.get("user_id");
        db.update("UPDATE users SET password=?,invitation_pending=FALSE,must_change_password=FALSE,failed_count=0,locked_until=NULL,auth_epoch=auth_epoch+1,row_revision=row_revision+1 WHERE user_id=?",encoder.encode(password),user);
        db.update("UPDATE user_invitations SET consumed_at=? WHERE user_id=?",now(),user);
        db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,?,?,?,?)",FoundationService.id(),user,purpose.equals("RESET")?"PASSWORD_RESET_COMPLETE":"INVITATION_ACCEPT","USER",user,"이메일 일회용 링크를 통한 비밀번호 설정","본인 비밀번호 설정");
    }
}

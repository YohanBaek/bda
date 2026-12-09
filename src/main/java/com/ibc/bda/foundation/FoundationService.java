package com.ibc.bda.foundation;
import java.time.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service
public class FoundationService {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final com.ibc.bda.config.AccountSecurity accounts;
    public static final Set<String> ROLES=Set.of("SYSTEM_ADMIN","ADMIN","AUDITOR","USER");
    private final InvitationService invitations;
    private final com.ibc.bda.document.FieldImpactService fieldImpact;
    public static final Set<String> SYSTEM_MENUS=Set.of("users","menus","permissions","codes","notices","audit-events","access-logs","ai-services","organizations","document-templates","document-mappings","studies","analysis-codes","document-resources");
    public static final Set<String> DOCUMENT_AUTOMATION_MENUS=Set.of("organizations","document-templates","document-mappings","analysis-codes","document-resources");
    public static final Set<String> ACTIONS=Set.of("VIEW","WRITE","DELETE","UPLOAD","DOWNLOAD");
    // SYSTEM_ADMIN has every implemented menu action; active account/menu checks still apply.
    private static final String SYSTEM_ROLE="EXISTS(SELECT 1 FROM user_system_roles sr WHERE sr.user_id=u.user_id AND sr.role_code='SYSTEM_ADMIN')";
    private static final String ROLE_ACCESS="("+SYSTEM_ROLE+" OR m.required_role='AUTHENTICATED' OR EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code=m.required_role) OR (m.menu_id IN ('audit-events','access-logs') AND m.required_role='AUDITOR' AND EXISTS(SELECT 1 FROM user_system_roles ar WHERE ar.user_id=u.user_id AND ar.role_code='ADMIN')))";
    private static final String READY_ACCOUNT="u.is_active=TRUE AND u.is_resigned=FALSE AND u.invitation_pending=FALSE AND u.must_change_password=FALSE";
    private static final String EXPLICIT_VIEW="EXISTS(SELECT 1 FROM user_menu_action_permissions pv WHERE pv.user_id=u.user_id AND pv.menu_id=m.menu_id AND pv.action_code='VIEW')";
    public FoundationService(JdbcTemplate db, PasswordEncoder encoder, com.ibc.bda.config.AccountSecurity accounts, InvitationService invitations,com.ibc.bda.document.FieldImpactService fieldImpact) {
        this.db=db;
        this.encoder=encoder;
        this.accounts=accounts;
        this.invitations=invitations;
        this.fieldImpact=fieldImpact;
    }
    public static void bad(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);
    }
    public static void validId(String value) {
        if(value==null || !value.matches("[A-Za-z0-9_.-]{3,50}"))bad("아이디는 영문·숫자·_.- 3~50자로 입력하세요.");
    }
    public static void validatePassword(String value) {
        if(value==null || value.length()<12 || value.getBytes(StandardCharsets.UTF_8).length>72 || !value.matches("(?s).*[A-Za-z].*") || !value.matches("(?s).*[0-9].*") || !value.matches("(?s).*[^A-Za-z0-9\\s].*"))bad("비밀번호는 영문·숫자·특수문자 포함 12자 이상, UTF-8 72바이트 이하입니다.");
    }
    public static String text(String value,int max,String label) {
        if(value==null || value.isBlank() || value.length()>max || value.indexOf('\0')>=0)bad(label+" 입력값을 확인하세요.");
        return value.trim();
    }
    public static String id() {
        return UUID.randomUUID().toString();
    }
    public static String registrationReason(boolean creating,String reason) {
        return creating?"신규저장":text(reason,300,"변경 사유");
    }
    public Map<String,Object> account(String user) {
        return db.queryForList("SELECT user_id,user_name,email,is_active,is_resigned,invitation_pending,must_change_password,row_revision,auth_epoch,signature_revision,locked_until FROM users WHERE user_id=?",user).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
    public List<String> roles(String user) {
        return db.queryForList("SELECT role_code FROM user_system_roles WHERE user_id=? ORDER BY role_code",String.class,user);
    }
    public List<Map<String,Object>> menus(String user) {
        return db.queryForList("SELECT m.* FROM system_menus m CROSS JOIN users u WHERE u.user_id=? AND "+READY_ACCOUNT+" AND m.is_active=TRUE AND "+ROLE_ACCESS+" AND ("+SYSTEM_ROLE+" OR "+EXPLICIT_VIEW+") ORDER BY m.sort_order,m.menu_id",user);
    }
    public void require(String actor,String menu,String action) {
        if(!capabilities(menu).contains(action))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"이 작업의 권한이 없습니다.");
        Integer count=db.queryForObject("SELECT COUNT(*) FROM users u CROSS JOIN system_menus m WHERE u.user_id=? AND "+READY_ACCOUNT+" AND m.is_active=TRUE AND m.menu_id=? AND "+ROLE_ACCESS+" AND ("+SYSTEM_ROLE+" OR (EXISTS(SELECT 1 FROM user_menu_action_permissions p WHERE p.user_id=u.user_id AND p.menu_id=m.menu_id AND p.action_code=?) AND "+EXPLICIT_VIEW+"))",Integer.class,actor,menu,action);
        if(count==null || count!=1)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"이 작업의 권한이 없습니다.");
    }
    public void audit(String actor,String action,String type,String target,String summary,String reason) {
        db.update("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,?,?,?,?,?)",id(),actor,action,type,target,summary,text(reason,300,"변경 사유"));
    }
    private void lock() {
        db.queryForList("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");
    }
    private void revision(int count) {
        if(count!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 변경이 반영되었습니다. 새로고침 후 다시 시도하세요.");
    }
    private void ensureOperatingAdmin() {
        Integer count=db.queryForObject("SELECT COUNT(*) FROM users u JOIN user_system_roles r ON r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN' WHERE u.is_active=TRUE AND u.is_resigned=FALSE AND u.invitation_pending=FALSE",Integer.class);
        if(count==null || count==0)bad("운영 가능한 최종 시스템 관리자의 비활성화·역할 제거는 불가합니다.");
    }
    public List<Map<String,Object>> users(String actor) {
        require(actor,"users","VIEW");
        var rows=db.queryForList("SELECT user_id,user_name,email,is_active,must_change_password,row_revision,locked_until FROM users ORDER BY user_id");
        rows.forEach(row->row.put("roles",roles((String)row.get("user_id"))));
        return rows;
    }
    @Transactional public void saveUser(String actor,String user,String name,String email,boolean active,Set<String> roles,String password,boolean create,long rev,String reason) {
        require(actor,"users","WRITE");
        lock();
        validId(user);
        reason=registrationReason(create,reason);
        name=text(name,80,"이름");
        email=text(email,150,"이메일");
        if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))bad("이메일 형식을 확인하세요.");
        if(!ROLES.containsAll(roles))bad("허용되지 않은 역할입니다.");
        if(create) {
            boolean invite=password==null || password.isBlank();
            if(!invite)validatePassword(password);
            db.update("INSERT INTO users(user_id,password,user_name,email,is_active,invitation_pending) VALUES(?,?,?,?,?,?)",user,encoder.encode(invite?UUID.randomUUID().toString():password),name,email,active,invite);
            if(invite && active)invitations.issue(user);
        }
        else {
            requireStatusPermission(actor,"users",active,account(user).get("is_active"));
            revision(db.update("UPDATE users SET user_name=?,email=?,is_active=?,row_revision=row_revision+1,auth_epoch=auth_epoch+1 WHERE user_id=? AND row_revision=?",name,email,active,user,rev));
            if(password!=null&&!password.isBlank()) {
                validatePassword(password);
                db.update("UPDATE users SET password=?,must_change_password=TRUE,invitation_pending=FALSE,failed_count=0,locked_until=NULL WHERE user_id=?",encoder.encode(password),user);
            }
            db.update("DELETE FROM user_system_roles WHERE user_id=?",user);
        }
        for(String role:roles)db.update("INSERT INTO user_system_roles(user_id,role_code) VALUES(?,?)",user,role);
        ensureOperatingAdmin();
        audit(actor,create?"USER_CREATE":"USER_UPDATE","USER",user,"계정/역할 수정; revision="+rev,reason);
    }
    @Transactional public void resendInvitation(String actor,String user,String reason) {
        require(actor,"users","WRITE");lock();
        var recent=db.queryForList("SELECT issued_at FROM user_invitations WHERE user_id=?",user);
        if(!recent.isEmpty() && ((java.sql.Timestamp)recent.get(0).get("issued_at")).toLocalDateTime().isAfter(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1)))bad("재발송은 1분 후 가능합니다.");
        invitations.issue(user);
        audit(actor,"INVITATION_REISSUE","USER",user,"기존 링크 폐기 및 초대 재발송",reason);
    }
    @Transactional public void unlock(String actor,String user,long rev,String reason) {
        require(actor,"users","WRITE");
        revision(db.update("UPDATE users SET failed_count=0,locked_until=NULL,row_revision=row_revision+1 WHERE user_id=? AND row_revision=?",user,rev));
        audit(actor,"USER_UNLOCK","USER",user,"로그인 잠금 해제",reason);
    }
    @Transactional public void changePassword(String actor,String current,String next) {
        long epoch=((Number)account(actor).get("auth_epoch")).longValue();
        checkPassword(actor,current);
        validatePassword(next);
        if(encoder.matches(next,db.queryForObject("SELECT password FROM users WHERE user_id=?",String.class,actor)))bad("현재와 다른 비밀번호를 입력하세요.");
        revision(db.update("UPDATE users SET password=?,must_change_password=FALSE,auth_epoch=auth_epoch+1,row_revision=row_revision+1 WHERE user_id=? AND auth_epoch=? AND is_active=TRUE",encoder.encode(next),actor,epoch));
        audit(actor,"PASSWORD_CHANGE","USER",actor,"비밀번호 변경","본인 변경");
    }
    public void checkPassword(String actor,String password) {
        if(!accounts.reauthenticate(actor,password))bad("현재 비밀번호 또는 계정 잠금 상태를 확인하세요.");
    }
    @Transactional
    public void saveProfile(String actor,String name,String email,long expectedRevision) {
        var current=account(actor);
        if(Boolean.TRUE.equals(current.get("is_resigned")) || !Boolean.TRUE.equals(current.get("is_active")) || Boolean.TRUE.equals(current.get("must_change_password")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"계정 상태를 확인하고 비밀번호 변경을 완료하세요.");
        name=text(name,80,"성명");
        email=text(email,150,"이메일");
        if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))bad("이메일 형식을 확인하세요.");
        revision(db.update("UPDATE users SET user_name=?,email=?,row_revision=row_revision+1 WHERE user_id=? AND row_revision=? AND is_active=TRUE AND is_resigned=FALSE AND must_change_password=FALSE",name,email,actor,expectedRevision));
        audit(actor,"PROFILE_UPDATE","USER",actor,"본인 성명/이메일 수정; revision="+expectedRevision+"->"+(expectedRevision+1),"본인 정보 수정");
    }
    public List<Map<String,Object>> codes(String actor) {
        require(actor,"codes","VIEW");
        return db.queryForList("SELECT * FROM system_codes ORDER BY group_code,sort_order,code_value");
    }
    @Transactional public void saveCode(String actor,String codeId,String group,String groupName,String value,String name,int order,boolean active,long rev,String reason) {
        require(actor,"codes","WRITE");
        if("UNIT".equals(group))bad("UNIT는 과제 코드로 이전되었습니다. 문서 자동화 관리 → 분석 조건 코드 관리에서 단위를 등록·수정하세요.");
        reason=registrationReason(codeId.isBlank(),reason);
        var before=codeId.isBlank()?Map.<String,Object>of():db.queryForMap("SELECT * FROM system_codes WHERE code_id=?",codeId);
        group=text(group,40,"그룹 코드");
        value=text(value,40,"코드");
        groupName=text(groupName,80,"그룹명");
        name=text(name,100,"코드명");
        checkOrder(order);
        if(!group.matches("[A-Z0-9_]+") || !value.matches("[A-Za-z0-9_.-]+"))bad("코드 형식을 확인하세요.");
        if(codeId.isBlank()) {
            codeId=id();
            db.update("INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order,is_active) VALUES(?,?,?,?,?,?,?)",codeId,group,groupName,value,name,order,active);
            if(group.equals("PROJECT_PERSONNEL_ROLE"))db.update("INSERT INTO bda_project_role_policy(role_code_id,max_active_assignees) VALUES(?,NULL)",codeId);
        }
        else {
            var old=db.queryForMap("SELECT * FROM system_codes WHERE code_id=?",codeId);
            requireStatusPermission(actor,"codes",active,old.get("is_active"));
            if(!old.get("group_code").equals(group) || !old.get("code_value").equals(value))bad("등록된 코드의 그룹/값은 변경할 수 없습니다. 비활성화 후 새 코드를 등록하세요.");
            if(group.equals("BA_DOCUMENT_TYPE") && (!old.get("code_name").equals(name)||!active))bad("기본 문서 유형의 명칭/활성 상태는 유지해야 합니다.");
            revision(db.update("UPDATE system_codes SET group_name=?,code_name=?,sort_order=?,is_active=?,row_revision=row_revision+1 WHERE code_id=? AND row_revision=?",groupName,name,order,active,codeId,rev));
        }
        audit(actor,"CODE_SAVE","CODE",codeId,"코드 저장; revision="+rev,reason);
    }
    public List<Map<String,Object>> allMenus(String actor) {
        require(actor,"menus","VIEW");
        return db.queryForList("SELECT * FROM system_menus ORDER BY sort_order");
    }
    @Transactional public void saveMenu(String actor,String menu,String name,int order,boolean active,long rev,String reason) {
        require(actor,"menus","WRITE");
        lock();
        if(Set.of("users","permissions","menus").contains(menu)&&!active)bad("핵심 운영 메뉴는 비활성화할 수 없습니다.");
        revision(db.update("UPDATE system_menus SET menu_name=?,sort_order=?,is_active=?,row_revision=row_revision+1 WHERE menu_id=? AND row_revision=?",text(name,80,"메뉴명"),order,active,menu,rev));
        audit(actor,"MENU_UPDATE","MENU",menu,"표시 설정 변경",reason);
    }
    public List<Map<String,Object>> permissionUsers(String actor) {
        require(actor,"permissions","VIEW");
        return db.queryForList("SELECT user_id,user_name,row_revision FROM users ORDER BY user_id");
    }
    public List<Map<String,Object>> permissionMenus(String actor) {
        require(actor,"permissions","VIEW");
        return db.queryForList("SELECT * FROM system_menus ORDER BY sort_order");
    }
    public Set<String> permissions(String actor,String target) {
        require(actor,"permissions","VIEW");
        var result=new HashSet<String>();
        db.queryForList("SELECT menu_id,action_code FROM user_menu_action_permissions WHERE user_id=?",target).forEach(r->result.add(r.get("menu_id")+":"+r.get("action_code")));
        return result;
    }
    @Transactional public void savePermissions(String actor,String target,long rev,Set<String> grants,String reason) {
        require(actor,"permissions","WRITE");
        lock();
        var allowed=new HashSet<String>();
        db.queryForList("SELECT menu_id FROM system_menus",String.class).forEach(m->capabilities(m).forEach(a->allowed.add(m+":"+a)));
        boolean automaticView=roles(target).contains("SYSTEM_ADMIN");
        for(String grant:grants)if(!automaticView&&!grant.endsWith(":VIEW")&&!grants.contains(grant.split(":")[0]+":VIEW"))bad("작업 권한에는 조회 권한이 함께 필요합니다.");
        if(!allowed.containsAll(grants))bad("허용되지 않은 권한입니다.");
        revision(db.update("UPDATE users SET row_revision=row_revision+1,auth_epoch=auth_epoch+1 WHERE user_id=? AND row_revision=?",target,rev));
        db.update("DELETE FROM user_menu_action_permissions WHERE user_id=?",target);
        for(String grant:grants) {
            var parts=grant.split(":");
            db.update("INSERT INTO user_menu_action_permissions VALUES(?,?,?)",target,parts[0],parts[1]);
        }
        ensureOperatingAdmin();
        audit(actor,"PERMISSIONS_SAVE","USER",target,"메뉴 작업 권한 변경",reason);
    }
    public List<Map<String,Object>> notices() {
        return db.queryForList("SELECT n.*,u.user_name author_name FROM system_notices n JOIN users u ON u.user_id=n.author_id WHERE n.is_active=TRUE AND n.start_date<=? AND (n.end_date IS NULL OR n.end_date>=?) ORDER BY n.is_pinned DESC,n.created_at DESC",LocalDate.now(ZoneId.of("Asia/Seoul")),LocalDate.now(ZoneId.of("Asia/Seoul")));
    }
    public List<Map<String,Object>> adminNotices(String actor) {
        require(actor,"notices","VIEW");
        return db.queryForList("SELECT * FROM system_notices ORDER BY created_at DESC");
    }
    @Transactional public void saveNotice(String actor,String notice,String title,String content,LocalDate start,LocalDate end,boolean active,long rev,String reason) {
        require(actor,"notices","WRITE");
        reason=registrationReason(notice.isBlank(),reason);
        if(!notice.isBlank())requireStatusPermission(actor,"notices",active,db.queryForObject("SELECT is_active FROM system_notices WHERE notice_id=?",Boolean.class,notice));
        title=text(title,200,"제목");
        content=text(content,20000,"내용");
        if(start==null || end!=null && end.isBefore(start))bad("게시 기간을 확인하세요.");
        if(notice.isBlank()) {
            notice=id();
            db.update("INSERT INTO system_notices(notice_id,title,content,author_id,is_active,start_date,end_date) VALUES(?,?,?,?,?,?,?)",notice,title,content,actor,active,start,end);
        }
        else revision(db.update("UPDATE system_notices SET title=?,content=?,is_active=?,start_date=?,end_date=?,row_revision=row_revision+1 WHERE notice_id=? AND row_revision=?",title,content,active,start,end,notice,rev));
        audit(actor,"NOTICE_SAVE","NOTICE",notice,"공지 저장",reason);
    }
    public List<Map<String,Object>> logs(String actor,boolean audit) {
        require(actor,audit?"audit-events":"access-logs","VIEW");
        return db.queryForList(audit?"SELECT * FROM ba_audit_events ORDER BY recorded_at DESC,event_id DESC LIMIT 200":"SELECT * FROM system_access_logs ORDER BY created_at DESC,log_id DESC LIMIT 200");
    }

    public static Set<String> capabilities(String menu) {
        return switch(menu) {
            case "users","menus","codes","notices","organizations","analysis-codes","document-resources" -> Set.of("VIEW","WRITE","DELETE");
            case "permissions","ai-services","document-templates","document-mappings","studies" -> Set.of("VIEW","WRITE");
            default -> Set.of("VIEW");
        };
    }
    public static void checkOrder(int order) { if(order<0 || order>9999)bad("정렬 순서는 0~9999입니다."); }
    public void requireStatusPermission(String actor,String menu,boolean next,Object previous) {
        if(next!=Boolean.TRUE.equals(previous))require(actor,menu,"DELETE");
    }
    @Transactional public void deactivate(String actor,String kind,String target,long rev,String reason) {
        if(!Set.of("users","menus","codes","notices").contains(kind))bad("허용되지 않은 관리 대상입니다.");
        lock();require(actor,kind,"DELETE");
        String table=switch(kind){case "users"->"users";case "menus"->"system_menus";case "codes"->"system_codes";default->"system_notices";};
        String key=switch(kind){case "users"->"user_id";case "menus"->"menu_id";case "codes"->"code_id";default->"notice_id";};
        if(kind.equals("menus")&&Set.of("users","menus","permissions").contains(target))bad("핵심 운영 메뉴는 삭제할 수 없습니다.");
        if(kind.equals("codes")&&db.queryForObject("SELECT group_code FROM system_codes WHERE code_id=?",String.class,target).equals("BA_DOCUMENT_TYPE"))bad("기본 문서 유형은 삭제할 수 없습니다.");
        revision(db.update("UPDATE "+table+" SET is_active=FALSE,row_revision=row_revision+1"+(kind.equals("users")?",auth_epoch=auth_epoch+1":"")+" WHERE "+key+"=? AND row_revision=? AND is_active=TRUE",target,rev));
        if(kind.equals("users"))ensureOperatingAdmin();
        audit(actor,"DEACTIVATE",kind.toUpperCase(Locale.ROOT),target,"삭제(비활성화); revision="+rev,reason);
    }
    @Transactional public String savePublishedNotice(String actor,String notice,String title,String content,LocalDate start,LocalDate end,boolean active,boolean pinned,boolean popup,long rev,String reason) {
        reason=registrationReason(notice.isBlank(),reason);
        if(popup&&(start==null||end==null))bad("팝업은 시작일과 종료일이 모두 필요합니다.");
        String target=notice.isBlank()?id():notice;
        if(notice.isBlank()) {
            require(actor,"notices","WRITE");title=text(title,200,"제목");content=text(content,20000,"내용");
            if(start==null)start=LocalDate.now(ZoneId.of("Asia/Seoul"));
            if(end!=null&&end.isBefore(start))bad("게시 기간을 확인하세요.");
            db.update("INSERT INTO system_notices(notice_id,title,content,author_id,is_active,start_date,end_date,is_pinned,is_popup) VALUES(?,?,?,?,?,?,?,?,?)",target,title,content,actor,active,start,end,pinned,popup);
            audit(actor,"NOTICE_SAVE","NOTICE",target,"공지 등록",reason);
        } else {
            saveNotice(actor,notice,title,content,start==null?LocalDate.now(ZoneId.of("Asia/Seoul")):start,end,active,rev,reason);
            db.update("UPDATE system_notices SET is_pinned=?,is_popup=? WHERE notice_id=?",pinned,popup,target);
        }
        return target;
    }
    @Transactional public Map<String,Object> publishedNotice(String notice) {
        var day=LocalDate.now(ZoneId.of("Asia/Seoul"));
        var rows=db.queryForList("SELECT n.*,u.user_name author_name FROM system_notices n JOIN users u ON u.user_id=n.author_id WHERE notice_id=? AND n.is_active=TRUE AND n.start_date<=? AND (n.end_date IS NULL OR n.end_date>=?)",notice,day,day);
        if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"게시 중인 공지가 아닙니다.");
        db.update("UPDATE system_notices SET view_count=view_count+1 WHERE notice_id=?",notice);
        var row=rows.get(0);row.put("view_count",((Number)row.get("view_count")).longValue()+1);return row;
    }
}

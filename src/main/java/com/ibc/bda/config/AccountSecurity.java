package com.ibc.bda.config;
import java.time.LocalDateTime;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ibc.bda.foundation.FoundationService;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
@Service
public class AccountSecurity implements UserDetailsService {
    private final JdbcTemplate db;
    public AccountSecurity(JdbcTemplate db) {
        this.db=db;
    }
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public boolean reauthenticate(String user,String password) {
        var rows=db.queryForList("SELECT password,is_active,is_resigned,invitation_pending,locked_until FROM users WHERE user_id=? FOR UPDATE",user);
        if(rows.isEmpty())return false;
        var r=rows.get(0);
        Timestamp until=(Timestamp)r.get("locked_until");
        if(Boolean.TRUE.equals(r.get("is_resigned")) || Boolean.TRUE.equals(r.get("invitation_pending")) || !(Boolean)r.get("is_active") || until!=null && until.toLocalDateTime().isAfter(LocalDateTime.now()))return false;
        boolean valid=password!=null && new BCryptPasswordEncoder().matches(password,(String)r.get("password"));
        updateAttempts(user,valid);
        db.update("INSERT INTO system_access_logs(log_id,user_id,event_type,path,http_status,result,created_at) VALUES(?,?,?,?,?,?,?)",FoundationService.id(),user,valid?"REAUTH_SUCCESS":"REAUTH_FAILURE","/account",valid?200:401,valid?"SUCCESS":"FAILURE",LocalDateTime.now(java.time.ZoneOffset.UTC));
        return valid;
    }
    public static final class Principal extends User {
        private final long epoch;
        public Principal(String id,String hash,boolean active,boolean unlocked,long epoch,List<String> roles) {
            super(id,hash,active,true,true,unlocked,roles.stream().map(r->new SimpleGrantedAuthority("ROLE_"+r)).toList());
            this.epoch=epoch;
        }
        public long epoch() {
            return epoch;
        }
    }
    @Override public UserDetails loadUserByUsername(String user) {
        var rows=db.queryForList("SELECT user_id,password,is_active,is_resigned,invitation_pending,locked_until,auth_epoch FROM users WHERE user_id=?",user);
        if(rows.isEmpty())throw new UsernameNotFoundException("Invalid credentials");
        var r=rows.get(0);
        Timestamp until=(Timestamp)r.get("locked_until");
        return new Principal(user,(String)r.get("password"),(Boolean)r.get("is_active")&&!Boolean.TRUE.equals(r.get("is_resigned"))&&!Boolean.TRUE.equals(r.get("invitation_pending")),until==null||until.toLocalDateTime().isBefore(LocalDateTime.now()),((Number)r.get("auth_epoch")).longValue(),db.queryForList("SELECT role_code FROM user_system_roles WHERE user_id=?",String.class,user));
    }
    @Transactional public void loginResult(String user,boolean success) {
        if(user==null||user.length()>50)user="(unknown)";
        updateAttempts(user,success);
    }
    private void updateAttempts(String user,boolean success) {
        if(success)db.update("UPDATE users SET failed_count=0,locked_until=NULL WHERE user_id=?",user);
        else {
            var rows=db.queryForList("SELECT failed_count,locked_until FROM users WHERE user_id=? FOR UPDATE",user);
            if(!rows.isEmpty()) {
                Timestamp locked=(Timestamp)rows.get(0).get("locked_until");
                if(locked==null || locked.toLocalDateTime().isBefore(LocalDateTime.now())) {
                    int n=locked!=null?1:((Number)rows.get(0).get("failed_count")).intValue()+1;
                    db.update("UPDATE users SET failed_count=?,locked_until=? WHERE user_id=?",n,n>=5?Timestamp.valueOf(LocalDateTime.now().plusMinutes(15)):null,user);
                }
            }
        }
    }
}

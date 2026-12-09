package com.ibc.bda.config;
import java.time.*;
import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.ibc.bda.foundation.FoundationService;

@Service
public class AccessRecording {
    private final JdbcTemplate db;
    public AccessRecording(JdbcTemplate db){this.db=db;}
    public static String result(int status){return status>=500?"ERROR":status==401||status==403?"DENIED":status>=400?"FAILURE":status>=300?"REDIRECT":"SUCCESS";}
    private static String limit(String value,int max){if(value==null)return "";return value.substring(0,Math.min(value.length(),max));}
    public void record(String user,String event,HttpServletRequest request,int status){
        String path=request.getRequestURI().substring(request.getContextPath().length());
        String menu=db.queryForList("SELECT menu_name,menu_url FROM system_menus").stream().filter(r->{String url=((String)r.get("menu_url")).split("#")[0];return path.equals(url)||!url.equals("/")&&path.startsWith(url+"/");}).max(Comparator.comparingInt(r->((String)r.get("menu_url")).length())).map(r->(String)r.get("menu_name")).orElse(path.startsWith("/account/")?"내 계정":path.equals("/")?"대시보드":"");
        String result=event.equals("LOGIN_FAILURE")?"FAILURE":event.equals("LOGIN_SUCCESS")||event.equals("LOGOUT")?"SUCCESS":result(status);
        db.update("INSERT INTO system_access_logs(log_id,user_id,event_type,path,http_status,menu_name,request_method,result,client_ip,user_agent,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)",FoundationService.id(),limit(user,50),event,limit(path,180),status,limit(menu,80),limit(request.getMethod(),10),result,limit(request.getRemoteAddr(),64),limit(request.getHeader("User-Agent"),500),LocalDateTime.now(ZoneOffset.UTC));
    }
}

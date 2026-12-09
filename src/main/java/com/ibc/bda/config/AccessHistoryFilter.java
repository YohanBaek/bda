package com.ibc.bda.config;
import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class AccessHistoryFilter extends OncePerRequestFilter {
    private final AccessRecording recorder;
    public AccessHistoryFilter(AccessRecording recorder){this.recorder=recorder;}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        String path=request.getRequestURI().substring(request.getContextPath().length());
        Authentication before=SecurityContextHolder.getContext().getAuthentication();
        try{chain.doFilter(request,response);}finally{
            if(!path.equals("/favicon.svg")&&!path.equals("/favicon.ico")&&!path.equals("/login")&&!path.equals("/logout")&&!path.equals("/error")&&!path.startsWith("/branding/")&&!path.startsWith("/css/")&&!path.startsWith("/js/")&&before!=null&&before.isAuthenticated()&&!(before instanceof AnonymousAuthenticationToken)){
                try{recorder.record(before.getName(),"MENU_ACCESS",request,response.getStatus());}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(AccessHistoryFilter.class).error("접속 이력 저장에 실패했습니다.");}
            }
        }
    }
}

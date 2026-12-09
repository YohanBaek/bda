package com.ibc.bda.config;
import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import com.ibc.bda.foundation.FoundationService;
public class AccountGate extends OncePerRequestFilter {
    private final FoundationService service;
    public AccountGate(FoundationService service) {
        this.service=service;
    }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth!=null && auth.getPrincipal() instanceof AccountSecurity.Principal principal) {
            var current=service.account(auth.getName());
            if((current.get("locked_until") instanceof java.sql.Timestamp until && until.toLocalDateTime().isAfter(java.time.LocalDateTime.now())) || Boolean.TRUE.equals(current.get("is_resigned")) || Boolean.TRUE.equals(current.get("invitation_pending")) || !(Boolean)current.get("is_active") || ((Number)current.get("auth_epoch")).longValue()!=principal.epoch()) {
                SecurityContextHolder.clearContext();
                if(req.getSession(false)!=null)req.getSession(false).invalidate();
                res.sendRedirect(req.getContextPath()+"/login?expired");
                return;
            }
            String path=req.getRequestURI().substring(req.getContextPath().length());
            if((Boolean)current.get("must_change_password") && !path.equals("/account/password")&&!path.equals("/activate")&&!path.equals("/password-reset")&&!path.equals("/reset-password")&&!path.equals("/logout")&&!path.equals("/favicon.svg")&&!path.startsWith("/branding/")&&!path.startsWith("/css/")&&!path.startsWith("/js/")) {
                res.sendRedirect(req.getContextPath()+"/account/password?required");
                return;
            }
        }
        chain.doFilter(req,res);
    }
}

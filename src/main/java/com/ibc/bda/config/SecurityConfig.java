package com.ibc.bda.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import com.ibc.bda.foundation.FoundationService;
@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AccountSecurity accounts, FoundationService service, AccessRecording recorder) throws Exception {
        // Only mapping dialogs and document resource forms may be embedded by this application's own origin.
        http.headers(headers -> headers.frameOptions(frame -> frame.disable()).addHeaderWriter((request,response) -> {
            String path=request.getRequestURI().substring(request.getContextPath().length());
            boolean editor=path.matches("/admin/document-templates/[0-9a-fA-F-]{36}/word-program/(map|map-saved)")
                && (path.endsWith("/map-saved") || "true".equals(request.getParameter("preview")));
            boolean resources="GET".equals(request.getMethod())&&path.matches("/studies/documents/[0-9a-fA-F-]{36}/(?:resources(?:/(?:edit|levels/edit|lots/edit))?|collections/(?:REAGENT|EQUIPMENT))");
            response.setHeader("X-Frame-Options",editor||resources?"SAMEORIGIN":"DENY");
        }));
        return http.authorizeHttpRequests(requests -> requests                 .requestMatchers("/login", "/activate", "/password-reset", "/reset-password", "/favicon.svg", "/branding/**", "/css/**", "/js/**", "/error").permitAll()                 .requestMatchers("/help/documents", "/", "/notices", "/notices/**", "/account/**", "/admin/**", "/studies", "/studies/**", "/analysis-workbench/**", "/api/bda/projects", "/api/bda/projects/**", "/api/dashboard/**").authenticated()                 .anyRequest().denyAll())                 .formLogin(f -> f.loginPage("/login")                     .successHandler((req,res,auth) -> {
            accounts.loginResult(auth.getName(),true); recorder.record(auth.getName(),"LOGIN_SUCCESS",req,302); res.sendRedirect(req.getContextPath()+"/");
        }
        )                     .failureHandler((req,res,ex) -> {
            accounts.loginResult(req.getParameter("username"),false); recorder.record(req.getParameter("username"),"LOGIN_FAILURE",req,302); res.sendRedirect(req.getContextPath()+"/login?error");
        }
        ).permitAll())                 .logout(l -> l.addLogoutHandler((req,res,auth) -> {
            if(auth!=null)recorder.record(auth.getName(),"LOGOUT",req,302);
        }
        ).logoutSuccessUrl("/login?logout"))                 .addFilterBefore(new AccountGate(service), AuthorizationFilter.class).addFilterAfter(new AccessHistoryFilter(recorder), org.springframework.security.web.context.SecurityContextHolderFilter.class).build();
    }
}

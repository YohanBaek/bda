package com.ibc.bda.config;
import jakarta.servlet.http.*;import org.springframework.web.servlet.*;import org.springframework.context.annotation.Configuration;import org.springframework.web.servlet.config.annotation.*;
/** Existing form controllers may render validation errors rather than throw them. */
@Configuration
public class FormErrorResponseInterceptor implements WebMvcConfigurer {
 @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(new HandlerInterceptor(){
  @Override public void postHandle(HttpServletRequest request,HttpServletResponse response,Object handler,ModelAndView view){
   if(!"POST".equals(request.getMethod())||view==null)return;
   if(view.getViewName()!=null&&view.getViewName().startsWith("redirect:")){
    // Hand the redirect to the native-form enhancer so the destination GET runs only once.
    if("1".equals(request.getHeader("X-BDA-Native-Form"))&&response.getStatus()<400){String url=view.getViewName().substring(9);if(url.startsWith("/")&&!url.startsWith("//")){response.setStatus(204);response.setHeader("Cache-Control","no-store");response.setHeader("X-BDA-Redirect",request.getContextPath()+url);view.clear();}}
    return;
   }
   for(String key:new String[]{"saveError","profileError","validationError","error"})if(view.getModel().get(key) instanceof String message&&!message.isBlank()){
    response.setHeader("X-BDA-Error","true");response.setHeader("Cache-Control","no-store");
    if("1".equals(request.getHeader("X-BDA-Error-Popup"))&&response.getStatus()<400)response.setStatus(422);break;
   }
  }
 });}
}

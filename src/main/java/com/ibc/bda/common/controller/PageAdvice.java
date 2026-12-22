package com.ibc.bda.common.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.dao.DataAccessException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.*;
import com.ibc.bda.foundation.FoundationService;
@ControllerAdvice
public class PageAdvice {
    private final FoundationService service;private final org.springframework.jdbc.core.JdbcTemplate db;
    private final com.ibc.bda.common.UiIcons icons;
    @org.springframework.beans.factory.annotation.Value("${bda.document-automation.enabled:true}") private boolean automationEnabled;
    public PageAdvice(FoundationService service,com.ibc.bda.common.UiIcons icons,org.springframework.jdbc.core.JdbcTemplate db) {
        this.service=service;this.icons=icons;this.db=db;
    }
    @ModelAttribute public void context(Authentication auth,Model model) {
        if(auth!=null && auth.isAuthenticated()&&!auth.getName().equals("anonymousUser")) {
            model.addAttribute("currentUser",service.account(auth.getName()));
            var menus=service.menus(auth.getName()).stream().filter(m->automationEnabled||!"document-mappings".equals(m.get("menu_id"))).toList();
            model.addAttribute("automationEnabled",automationEnabled);
            menus.forEach(menu->menu.put("icon_name",icons.name((String)menu.get("menu_id"),(String)menu.get("icon"))));
            model.addAttribute("iconOptions",icons.getOptions());
            model.addAttribute("navMenus",menus);
            var unified=java.util.Set.of("/","/notices","/admin/notices","/account/profile","/account/signature","/account/password","/#account");
            model.addAttribute("workMenus",menus.stream().filter(menu->"studies".equals(menu.get("menu_id"))).toList());
            boolean templateEntry=menus.stream().anyMatch(menu->"document-templates".equals(menu.get("menu_id")));
            var automation=menus.stream().filter(menu->!unified.contains(menu.get("menu_url"))&&!"studies".equals(menu.get("menu_id"))).filter(menu->!templateEntry||!"document-mappings".equals(menu.get("menu_id"))).filter(menu->FoundationService.DOCUMENT_AUTOMATION_MENUS.contains(menu.get("menu_id"))||"문서 자동화 관리".equals(menu.get("menu_group"))).toList();
            model.addAttribute("automationMenus",automation);
            model.addAttribute("primaryMenus",menus.stream().filter(menu->!unified.contains((String)menu.get("menu_url"))&&!"studies".equals(menu.get("menu_id"))&&!automation.contains(menu)&&(!templateEntry||!"document-mappings".equals(menu.get("menu_id")))).toList());
            model.addAttribute("navUrls",menus.stream().map(r->(String)r.get("menu_url")).collect(java.util.stream.Collectors.toSet()));
            var writable=new java.util.HashSet<String>();
            var deletable=new java.util.HashSet<String>();
            for(var menu:menus) {
                String id=(String)menu.get("menu_id");
                try{service.require(auth.getName(),id,"DELETE");deletable.add(id);}catch(ResponseStatusException ignored){}
                try {
                    service.require(auth.getName(),id,"WRITE");
                    writable.add(id);
                }
                catch(ResponseStatusException ignored) {
                }
            }
            model.addAttribute("writeMenus",writable);model.addAttribute("deleteMenus",deletable);model.addAttribute("resolutionUnread",db.queryForObject("SELECT COUNT(*) FROM bda_resolution_notification WHERE recipient_id=? AND seen_at IS NULL",Integer.class,auth.getName()));
        }
    }

    private String failure(HttpServletRequest request,HttpServletResponse response,Model model,int status,String code,String message,String action)throws java.io.IOException {
        response.setStatus(status);response.setHeader("Cache-Control","no-store");response.setHeader("X-BDA-Error","true");
        message=com.ibc.bda.common.RequestErrorMessages.human(message);String url=action==null||action.isBlank()?"":request.getContextPath()+action;
        if("1".equals(request.getHeader("X-BDA-Error-Popup"))||java.util.Objects.toString(request.getHeader("Accept"),"").contains("application/json")){
            response.setContentType("application/json");response.setCharacterEncoding("UTF-8");
            response.getOutputStream().write(tools.jackson.databind.json.JsonMapper.builder().build().writeValueAsBytes(java.util.Map.of("code",code,"message",message,"detail",message,"actionUrl",url)));
            response.flushBuffer();return null;
        }
        model.addAttribute("message",message);model.addAttribute("errorCode",code);model.addAttribute("errorAction",url);return "failure";
    }
    @ExceptionHandler(ResponseStatusException.class) public String inputError(ResponseStatusException e,Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {
        boolean duplicate=e instanceof com.ibc.bda.document.DocumentNumberConflict;
        String code=duplicate?"DOCUMENT_NUMBER_DUPLICATE":e instanceof com.ibc.bda.document.FieldCatalogError catalog?catalog.code():"REQUEST_REJECTED";
        return failure(request,response,model,e.getStatusCode().value(),code,e.getReason(),duplicate?((com.ibc.bda.document.DocumentNumberConflict)e).existingUrl():"");
    }
    @ExceptionHandler(com.ibc.bda.document.TemplateRegistrationError.class)
    public String templateRegistrationError(com.ibc.bda.document.TemplateRegistrationError e,Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {
        return failure(request,response,model,e.status().value(),e.code(),e.getMessage(),"");
    }
    @ExceptionHandler(DataAccessException.class) public String databaseError(DataAccessException e,Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {
        var error=com.ibc.bda.common.RequestErrorMessages.database(e);return failure(request,response,model,error.status(),error.code(),error.message(),"");
    }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public String uploadTooLarge(Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {
        return failure(request,response,model,413,"UPLOAD_TOO_LARGE","업로드 크기 한도를 초과했습니다. DOCX 원본은 2MB, 서명 PNG는 300KB 이하로 선택하세요. 로컬 설정의 더 작은 제한도 확인하세요.","");
    }
    @ExceptionHandler({org.springframework.web.bind.MissingServletRequestParameterException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,org.springframework.validation.BindException.class,org.springframework.http.converter.HttpMessageNotReadableException.class})
    public String invalidRequest(Exception e,Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {return failure(request,response,model,400,"INVALID_INPUT","필수 입력값과 날짜·숫자·이메일 등의 입력 형식을 확인하세요.","");}
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public String denied(Exception e,Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {return failure(request,response,model,403,"ACCESS_DENIED","이 작업의 권한이 없습니다. 관리자에게 권한을 확인하세요.","");}
    @ExceptionHandler(Exception.class)
    public String unexpected(Exception e,Model model,HttpServletResponse response,HttpServletRequest request)throws java.io.IOException {
        if(e instanceof org.springframework.web.ErrorResponse error){int status=error.getStatusCode().value();String message=status==404?"요청한 항목이나 화면을 찾을 수 없습니다.":status==405?"허용되지 않은 요청입니다. 원래 화면에서 다시 시도하세요.":status==415?"입력 파일 또는 요청 형식을 확인하세요.":"입력값과 요청 상태를 확인하세요.";return failure(request,response,model,status,"REQUEST_REJECTED",message,"");}
        org.slf4j.LoggerFactory.getLogger(PageAdvice.class).error("BDA request failed: {}",e.getClass().getSimpleName());
        return failure(request,response,model,500,"REQUEST_FAILED","요청을 처리하지 못했습니다. 입력 내용은 유지됩니다. 처리 결과를 확인한 후 다시 시도하세요.","");
    }
}

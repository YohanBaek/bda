package com.ibc.bda.common.controller;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.ibc.bda.foundation.FoundationService;
@Controller
@RequestMapping("/admin")
public class AdminController {
    private final FoundationService s;
    private final com.ibc.bda.foundation.UserEmploymentService employment;
    private final com.ibc.bda.foundation.InvitationService invitations;
    private final com.ibc.bda.common.UiIcons icons;
    private final com.ibc.bda.foundation.ManagementService management;
    public AdminController(com.ibc.bda.foundation.UserEmploymentService employment,FoundationService s, com.ibc.bda.foundation.ManagementService management,com.ibc.bda.common.UiIcons icons, com.ibc.bda.foundation.InvitationService invitations) {
        this.employment=employment;this.invitations=invitations;this.s=s;this.management=management;this.icons=icons;
    }
    @PostMapping("/users/save") public String user(Authentication a,@RequestParam(name="userId") String userId,@RequestParam(name="userName") String userName,@RequestParam(name="email") String email,@RequestParam(name="active", defaultValue="false") boolean active,@RequestParam(name="roles", defaultValue="") Set<String> roles,@RequestParam(name="password", defaultValue="") String password,@RequestParam(name="create", defaultValue="false") boolean create,@RequestParam(name="revision", defaultValue="0") long revision,@RequestParam(name="reason",defaultValue="") String reason,jakarta.servlet.http.HttpServletRequest request) {
        var form=new HashMap<String,String>();request.getParameterMap().forEach((key,values)->{if(values.length>0)form.put(key,values[0]);});
        employment.save(a.getName(),form,roles);
        if(create && password.isBlank())return "redirect:/admin/users/"+userId+"/edit?registered";
        return "redirect:/admin/users?saved";
    }
    @PostMapping("/users/invitation") public String invite(Authentication a,@RequestParam(name="userId")String user,@RequestParam(name="reason")String reason){s.resendInvitation(a.getName(),user,reason);return "redirect:/admin/users/"+user+"/edit?resent";}
    @PostMapping("/users/unlock") public String unlock(Authentication a,@RequestParam(name="userId") String userId,@RequestParam(name="revision") long revision,@RequestParam(name="reason") String reason) {
        s.unlock(a.getName(),userId,revision,reason);
        return "redirect:/admin/users?saved";
    }
    @PostMapping("/codes/save") public String code(Authentication a,@RequestParam(name="id", defaultValue="") String id,@RequestParam(name="groupCode") String groupCode,@RequestParam(name="groupName") String groupName,@RequestParam(name="codeValue") String codeValue,@RequestParam(name="codeName") String codeName,@RequestParam(name="sortOrder", defaultValue="0") int sortOrder,@RequestParam(name="active", defaultValue="false") boolean active,@RequestParam(name="revision", defaultValue="0") long revision,@RequestParam(name="reason",defaultValue="") String reason) {
        s.saveCode(a.getName(),id,groupCode,groupName,codeValue,codeName,sortOrder,active,revision,reason);
        return "redirect:/admin/codes?saved";
    }
    @PostMapping("/menus/save") public String menu(Authentication a,@RequestParam(name="id",defaultValue="")String id,@RequestParam(name="name")String name,@RequestParam(name="menuGroup",defaultValue="시스템 관리")String group,@RequestParam(name="icon",defaultValue="◫")String icon,@RequestParam(name="menuUrl")String url,@RequestParam(name="sortOrder")int order,@RequestParam(name="active",defaultValue="false")boolean active,@RequestParam(name="create",defaultValue="false")boolean create,@RequestParam(name="revision",defaultValue="0")long revision,@RequestParam(name="reason",defaultValue="")String reason){management.saveMenu(a.getName(),id,name,group,icon,url,order,active,create,revision,reason);return "redirect:/admin/menus?saved";}
    @GetMapping("/permissions") public String permissions(Authentication a,Model m,@RequestParam(name="userId", defaultValue="") String userId) {
        var users=s.permissionUsers(a.getName());
        if(userId.isBlank()&&!users.isEmpty())userId=(String)users.get(0).get("user_id");
        String target=userId;
        var selected=users.stream().filter(u->u.get("user_id").equals(target)).findFirst().orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        m.addAttribute("users",users);
        m.addAttribute("selected",selected);
        m.addAttribute("automaticAccess",s.roles(userId).contains("SYSTEM_ADMIN"));
        m.addAttribute("menus",s.permissionMenus(a.getName()));
        m.addAttribute("grants",s.permissions(a.getName(),userId));
        m.addAttribute("actions",List.of("VIEW","WRITE","DELETE","UPLOAD","DOWNLOAD"));
        var capabilities=new HashMap<String,Set<String>>();for(var menu:s.permissionMenus(a.getName())){String key=(String)menu.get("menu_id");capabilities.put(key,FoundationService.capabilities(key));}m.addAttribute("capabilities",capabilities);
        return "admin/permissions";
    }
    @PostMapping("/permissions/save") public String permissions(Authentication a,@RequestParam(name="userId") String userId,@RequestParam(name="revision") long revision,@RequestParam(name="grants", defaultValue="") Set<String> grants,@RequestParam(name="reason") String reason) {
        s.savePermissions(a.getName(),userId,revision,grants,reason);
        return "redirect:/admin/permissions?saved";
    }
    @PostMapping("/notices/save") public String notice(Authentication a,@RequestParam(name="id", defaultValue="") String id,@RequestParam(name="title") String title,@RequestParam(name="content") String content,@RequestParam(name="startDate",required=false) LocalDate startDate,@RequestParam(name="endDate", required=false) LocalDate endDate,@RequestParam(name="active", defaultValue="false") boolean active,@RequestParam(name="revision", defaultValue="0") long revision,@RequestParam(name="pinned",defaultValue="false")boolean pinned,@RequestParam(name="popup",defaultValue="false")boolean popup,@RequestParam(name="reason",defaultValue="") String reason) {
        s.savePublishedNotice(a.getName(),id,title,content,startDate,endDate,active,pinned,popup,revision,reason);
        return "redirect:/admin/notices?saved";
    }
    @GetMapping( {
        "/audit-events"
    }
    ) public String logs(Authentication a,Model m,jakarta.servlet.http.HttpServletRequest req) {
        boolean audit=req.getRequestURI().substring(req.getContextPath().length()).endsWith("audit-events");
        m.addAttribute("rows",s.logs(a.getName(),audit));
        m.addAttribute("audit",audit);
        return "admin/logs";
    }

    @GetMapping("/{kind:users|menus|codes|notices}") public String list(Authentication a,Model m,@PathVariable(name="kind")String kind,@RequestParam(name="q",defaultValue="")String q,@RequestParam(name="status",defaultValue="")String status,@RequestParam(name="page",defaultValue="0")int page){
        var result=management.list(a.getName(),kind,q,status,page);if(kind.equals("menus"))result.rows().forEach(row->row.put("icon_name",icons.name((String)row.get("menu_id"),(String)row.get("icon"))));m.addAttribute("rows",result.rows());m.addAttribute("total",result.total());m.addAttribute("page",result.page());m.addAttribute("pages",result.pages());m.addAttribute("kind",kind);m.addAttribute("title",com.ibc.bda.foundation.ManagementService.TITLES.get(kind));m.addAttribute("q",q);m.addAttribute("status",status);return "admin/resource-list";
    }
    @GetMapping("/{kind:users|menus|codes|notices}/new") public String create(Authentication a,Model m,@PathVariable(name="kind")String kind){return editForm(a,m,kind,null);}
    @GetMapping("/{kind:users|menus|codes|notices}/{id}/edit") public String edit(Authentication a,Model m,@PathVariable(name="kind")String kind,@PathVariable(name="id")String id){return editForm(a,m,kind,id);}
    private String editForm(Authentication a,Model m,String kind,String id){var form=management.form(a.getName(),kind,id);if(kind.equals("users")){m.addAttribute("departmentCodes",employment.codes(a.getName(),"USER_DEPARTMENT"));m.addAttribute("positionCodes",employment.codes(a.getName(),"USER_POSITION"));m.addAttribute("gradeCodes",employment.codes(a.getName(),"USER_GRADE"));m.addAttribute("employmentImpacts",id==null?List.of():employment.impacts(a.getName(),id));m.addAttribute("employmentHistory",id==null?List.of():employment.history(a.getName(),id));}form.put("icon_name",icons.name((String)form.get("menu_id"),(String)form.get("icon")));m.addAttribute("row",form);if(kind.equals("users") && id!=null){m.addAttribute("invitationPending",s.account(id).get("invitation_pending"));m.addAttribute("invitationStatus",invitations.status(id));}m.addAttribute("editing",id!=null);m.addAttribute("kind",kind);m.addAttribute("title",com.ibc.bda.foundation.ManagementService.TITLES.get(kind));m.addAttribute("roles",new TreeSet<>(FoundationService.ROLES));m.addAttribute("menuRoutes",com.ibc.bda.foundation.ManagementService.EXTRA_ROUTES);m.addAttribute("menuFixed",id!=null&&FoundationService.SYSTEM_MENUS.contains(id));return "admin/resource-form";}
    @PostMapping("/{kind:users|menus|codes|notices}/{id}/deactivate") public String deactivate(Authentication a,@PathVariable(name="kind")String kind,@PathVariable(name="id")String id,@RequestParam(name="revision")long revision,@RequestParam(name="reason")String reason){s.deactivate(a.getName(),kind,id,revision,reason);return "redirect:/admin/"+kind+"?deactivated";}
    @GetMapping("/access-logs") public String access(Authentication a,Model m,@RequestParam(name="from",required=false)LocalDate from,@RequestParam(name="to",required=false)LocalDate to,@RequestParam(name="user",defaultValue="")String user,@RequestParam(name="event",defaultValue="")String event,@RequestParam(name="result",defaultValue="")String result,@RequestParam(name="page",defaultValue="0")int page){
        if(to==null)to=LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));if(from==null)from=to.minusDays(6);var found=management.access(a.getName(),from,to,user,event,result,page);m.addAttribute("eventLabels",Map.of("LOGIN_SUCCESS","로그인 성공","LOGIN_FAILURE","로그인 실패","LOGOUT","로그아웃","MENU_ACCESS","메뉴 접속","REAUTH_SUCCESS","재인증 성공","REAUTH_FAILURE","재인증 실패"));m.addAttribute("resultLabels",Map.of("SUCCESS","성공","FAILURE","실패","DENIED","접근 거부","REDIRECT","이동","ERROR","오류"));m.addAttribute("rows",found.rows());m.addAttribute("total",found.total());m.addAttribute("pages",found.pages());m.addAttribute("page",found.page());m.addAttribute("from",from);m.addAttribute("to",to);m.addAttribute("user",user);m.addAttribute("event",event);m.addAttribute("result",result);return "admin/access-logs";
    }
}

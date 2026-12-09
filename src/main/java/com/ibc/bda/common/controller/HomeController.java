package com.ibc.bda.common.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import com.ibc.bda.foundation.FoundationService;
@Controller
public class HomeController {
    private final FoundationService service;
    private final com.ibc.bda.foundation.ManagementService management;
    public HomeController(FoundationService service,com.ibc.bda.foundation.ManagementService management) {
        this.service=service;this.management=management;
    }
    @GetMapping("/")
    public String home(Model model, Authentication auth) {
        model.addAttribute("notices",service.notices());
        return "home";
    }
    @GetMapping("/notices/{id}") public String notice(Model model,@org.springframework.web.bind.annotation.PathVariable(name="id")String id){model.addAttribute("notice",service.publishedNotice(id));return "notice-detail";}
    @GetMapping("/login") public String login() {
        return "login";
    }
    @GetMapping("/notices") public String notices(Model model,Authentication auth,
        @org.springframework.web.bind.annotation.RequestParam(name="q",defaultValue="")String q,
        @org.springframework.web.bind.annotation.RequestParam(name="status",defaultValue="")String status,
        @org.springframework.web.bind.annotation.RequestParam(name="page",defaultValue="0")int page) {
        boolean manage=false;
        try{service.require(auth.getName(),"notices","VIEW");manage=true;}catch(org.springframework.web.server.ResponseStatusException ex){if(ex.getStatusCode().value()!=403)throw ex;}
        if(manage){
            var result=management.list(auth.getName(),"notices",q,status,page);
            model.addAttribute("rows",result.rows());model.addAttribute("total",result.total());model.addAttribute("page",result.page());model.addAttribute("pages",result.pages());
            model.addAttribute("kind","notices");model.addAttribute("title","공지사항");model.addAttribute("q",q);model.addAttribute("status",status);
            return "admin/resource-list";
        }
        model.addAttribute("notices",service.notices());return "notices";
    }
}

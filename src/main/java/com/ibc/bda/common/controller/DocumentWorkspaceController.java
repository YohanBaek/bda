package com.ibc.bda.common.controller;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class DocumentWorkspaceController {
    @org.springframework.beans.factory.annotation.Autowired private TemplateDocumentInputs templateInputs;
    @org.springframework.beans.factory.annotation.Autowired private DocumentService documents;
    private final DocumentWorkspaceService workspace;
    private final ProjectRegistry projects;
    private final ProjectStartService starts;
    private final FoundationService foundation;

    public DocumentWorkspaceController(DocumentWorkspaceService workspace,ProjectRegistry projects,ProjectStartService starts,FoundationService foundation) {
        this.workspace=workspace;this.projects=projects;this.starts=starts;this.foundation=foundation;
    }

    @GetMapping("/studies")
    public String list(Authentication a,Model model,@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="")String type,@RequestParam(defaultValue="1")int page,HttpServletResponse response) {
        response.setHeader("Cache-Control","no-store");
        model.addAttribute("catalog",workspace.list(a.getName(),q,type,page));
        boolean write=true;
        try {foundation.require(a.getName(),"studies","WRITE");} catch(org.springframework.web.server.ResponseStatusException e) {if(e.getStatusCode().value()!=403)throw e;write=false;}
        if(write) {model.addAttribute("editor",projects.editor(a.getName(),"",Map.of()));model.addAttribute("startTemplates",starts.choices(a.getName()));}
        model.addAttribute("canRegister",write);
        model.addAttribute("projectFormAction","/api/bda/projects");
        model.addAttribute("registrationModal",true);
        return "documents/studies";
    }

    @GetMapping("/studies/documents/{id}/project-panel")
    public String project(Authentication a,@PathVariable String id,Model model,HttpServletResponse response) {
        response.setHeader("Cache-Control","no-store");
        model.addAttribute("editor",workspace.projectEditor(a.getName(),id));
        model.addAttribute("projectDocumentInfo",templateInputs.summary(documents.document(a.getName(),id)));
        model.addAttribute("projectFormAction","/studies/documents/"+id+"/project-panel");
        model.addAttribute("projectPanel",true);
        return "documents/project-editor :: body";
    }

    @PostMapping("/studies/documents/{id}/project-panel") @ResponseBody
    public ResponseEntity<Map<String,Object>> saveProject(Authentication a,@PathVariable String id,@RequestParam Map<String,String> form) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(workspace.saveProject(a.getName(),id,form));
    }
}

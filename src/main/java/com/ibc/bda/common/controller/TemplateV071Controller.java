package com.ibc.bda.common.controller;

import com.ibc.bda.document.TemplateV071Service;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class TemplateV071Controller {
    private final TemplateV071Service service;
    public TemplateV071Controller(TemplateV071Service service) { this.service = service; }

    @GetMapping("/admin/document-templates/{id}/structure")
    public String page(Authentication actor, @PathVariable String id, Model model,
            @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String kind,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "occurrences") String tab) {
        service.page(actor.getName(), id, q, kind, page, tab); // validate ownership and existing bookmark filters
        return TemplateMappingReviewController.location(id,tab.equals("findings")?"findings":"mapping",
                Map.of("q",q,"kind",kind,"page",Integer.toString(page)));
    }

    @PostMapping("/admin/document-templates/{id}/structure/scan")
    public String scan(Authentication actor, @PathVariable String id, @RequestParam long revision,@RequestParam Map<String,String> form) {
        service.scan(actor.getName(), id, revision);
        return TemplateMappingReviewController.redirect(id,"info",form);
    }
}

package com.ibc.bda.common.controller;
import java.util.*;import com.ibc.bda.document.*;import org.springframework.security.core.Authentication;import org.springframework.stereotype.Controller;import org.springframework.ui.Model;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;
@Controller
public class TemplateMarkerController {
 private final DocumentService documents;private final TemplateCatalog templates;private final DocxMarkerInventory markers;
 public TemplateMarkerController(DocumentService documents,TemplateCatalog templates,DocxMarkerInventory markers){this.documents=documents;this.templates=templates;this.markers=markers;}
 @GetMapping("/admin/document-templates/{id}/markers") public String page(Authentication a,@PathVariable String id,Model m){m.addAttribute("template",documents.template(a.getName(),id));m.addAttribute("report",markers.inspect(templates.original(id)));return "documents/template-markers";}
 @GetMapping("/admin/document-templates/{id}/markers.json") public ResponseEntity<byte[]> json(Authentication a,@PathVariable String id){documents.template(a.getName(),id);return ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Disposition","attachment; filename=template-marker-inventory.json").contentType(MediaType.APPLICATION_JSON).body(new tools.jackson.databind.json.JsonMapper().writeValueAsBytes(markers.inspect(templates.original(id))));}
}

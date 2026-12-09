package com.ibc.bda.common.controller;

import com.ibc.bda.document.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class DocumentAutomationController {
    private final DocumentAutomationService automation;private final DocumentService documents;private final ResolutionRequests requests;
    public DocumentAutomationController(DocumentAutomationService automation,DocumentService documents,ResolutionRequests requests){this.automation=automation;this.documents=documents;this.requests=requests;}
    @GetMapping("/admin/document-mappings") public String mapping(Authentication auth,Model model,@RequestParam(name="templateId",defaultValue="")String template,@RequestParam(name="sectionId",defaultValue="")String section,@RequestParam(name="blockId",defaultValue="")String block){
        var templates=automation.templates(auth.getName());if(template.isBlank()&&!templates.isEmpty())template=(String)templates.stream().filter(t->t.get("document_type").equals("METHOD_VALIDATION_PROTOCOL")).findFirst().orElse(templates.get(0)).get("template_id");
        if(!template.isBlank()&&TemplateV071Service.CONTRACT.equals(automation.template(auth.getName(),template).get("contract_version")))
            return TemplateMappingReviewController.location(template,"mapping",Map.of());
        model.addAttribute("templates",templates);model.addAttribute("documentMode",false);model.addAttribute("editorDocument",null);model.addAttribute("basePath","/admin/document-mappings");
        populate(auth.getName(),model,template,section,block,"");return "documents/outline";
    }
    @GetMapping("/studies/documents/{id}/outline") public String editor(Authentication auth,@PathVariable String id,Model model,@RequestParam(name="sectionId",defaultValue="")String section,@RequestParam(name="blockId",defaultValue="")String block){
        var d=documents.document(auth.getName(),id);model.addAttribute("templates",List.of());model.addAttribute("documentMode",true);model.addAttribute("editorDocument",d);model.addAttribute("basePath","/studies/documents/"+id+"/outline");
        populate(auth.getName(),model,(String)d.get("template_id"),section,block,id);model.addAttribute("changes",automation.changes(auth.getName(),id));model.addAttribute("openRequestCount",requests.openCount(id));return "documents/outline";
    }
    @GetMapping("/admin/document-mappings/{template}/sections/{section}/audit") public String audit(Authentication auth,@PathVariable String template,@PathVariable String section,@RequestParam(defaultValue="1")int page,Model model){
        model.addAttribute("audit",automation.sectionAudit(auth.getName(),template,section,page));model.addAttribute("templateId",template);model.addAttribute("sectionId",section);return "documents/section-audit";
    }
    private void populate(String actor,Model model,String template,String section,String block,String document){
        model.addAttribute("selectedTemplate",template.isBlank()?null:document.isBlank()?automation.template(actor,template):automation.documentTemplate(actor,document));
        var sections=template.isBlank()?List.<Map<String,Object>>of():automation.sections(actor,template,document);model.addAttribute("sections",sections);
        if(section.isBlank()&&!sections.isEmpty())section=(String)sections.get(0).get("section_id");String sid=section;
        var selected=sections.stream().filter(s->s.get("section_id").equals(sid)).findFirst().orElse(null);if(!section.isBlank()&&selected==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"이 템플릿의 목차가 아닙니다.");
        model.addAttribute("selectedSection",selected);var blocks=selected==null?List.<Map<String,Object>>of():automation.blocks(actor,template,section,document);model.addAttribute("blocks",blocks);
        if(block.isBlank()&&!blocks.isEmpty())block=(String)blocks.stream().filter(b->Boolean.TRUE.equals(b.get("physical"))&&((Number)b.get("linked_count")).intValue()>0).findFirst().orElse(blocks.get(0)).get("block_id");String bid=block;var selectedBlock=blocks.stream().filter(b->b.get("block_id").equals(bid)).findFirst().orElse(null);if(!block.isBlank()&&selectedBlock==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"선택한 절의 블록이 아닙니다.");
        var fields=selectedBlock==null?List.<Map<String,Object>>of():automation.fields(actor,template,block,document);
        model.addAttribute("selectedBlock",selectedBlock);model.addAttribute("fields",fields);model.addAttribute("linkedFieldKeys",fields.stream().map(f->f.get("field_key")).toList());model.addAttribute("bindings",selectedBlock==null?List.of():automation.bindings(actor,template,block,document));
        var definitions=document.isBlank()?automation.definitions():List.<Map<String,Object>>of();var groups=new TreeMap<String,List<Map<String,Object>>>();for(var f:definitions)groups.computeIfAbsent(f.get("source_group").toString(),k->new ArrayList<>()).add(f);
        model.addAttribute("definitions",definitions);model.addAttribute("definitionGroups",groups);model.addAttribute("overview",selected==null?Map.of():automation.overview(actor,template,document));model.addAttribute("positionPreview",selectedBlock==null?Map.of("available",false,"message","문단·표를 선택하세요."):automation.positionPreview(actor,template,block,document));
        model.addAttribute("dependencies",template.isBlank()||!document.isBlank()?List.of():automation.dependencies(actor,template));model.addAttribute("units",automation.units());
    }
    @PostMapping("/admin/document-mappings/{template}/extract") public String extract(Authentication auth,@PathVariable String template,@RequestParam Map<String,String> f){automation.extract(auth.getName(),template,f.get("reason"));return redirect(template,"","");}
    @PostMapping("/admin/document-mappings/{template}/sections/{section}") public String section(Authentication auth,@PathVariable String template,@PathVariable String section,@RequestParam Map<String,String> f){automation.saveSection(auth.getName(),template,section,f);return redirect(template,section,f.getOrDefault("blockId",""));}
    @PostMapping("/admin/document-mappings/{template}/blocks/{block}/fields") public String link(Authentication auth,@PathVariable String template,@PathVariable String block,@RequestParam Map<String,String> f){automation.linkField(auth.getName(),template,block,f);return redirect(template,f.getOrDefault("sectionId",""),block);}
    @PostMapping("/admin/document-mappings/{template}/blocks/{block}/bindings") public String binding(Authentication auth,@PathVariable String template,@PathVariable String block,@RequestParam Map<String,String> f){automation.saveBinding(auth.getName(),template,block,f);return redirect(template,f.getOrDefault("sectionId",""),block);}
    @PostMapping("/admin/document-mappings/{template}/blocks/{block}/content-policy") public String contentPolicy(Authentication auth,@PathVariable String template,@PathVariable String block,@RequestParam Map<String,String> f){automation.saveContentPolicy(auth.getName(),template,block,f);return redirect(template,f.getOrDefault("sectionId",""),block);}
    @PostMapping("/admin/document-mappings/{template}/dependencies") public String dependency(Authentication auth,@PathVariable String template,@RequestParam Map<String,String> f){automation.dependency(auth.getName(),template,f);return redirect(template,f.getOrDefault("sectionId",""),f.getOrDefault("blockId",""));}
    @PostMapping("/studies/documents/{id}/blocks/{block}/value") public String value(Authentication auth,@PathVariable String id,@PathVariable String block,@RequestParam Map<String,String> f){automation.saveValue(auth.getName(),id,block,f);return "redirect:/studies/documents/"+id+"/outline?sectionId="+f.getOrDefault("sectionId","")+"&blockId="+block+"&saved";}
    @PostMapping("/studies/documents/{id}/sections/{section}/confirm") public String confirm(Authentication auth,@PathVariable String id,@PathVariable String section,@RequestParam Map<String,String> f){automation.confirmSection(auth.getName(),id,section,f);return "redirect:/studies/documents/"+id+"/outline?sectionId="+section+"&blockId="+f.getOrDefault("blockId","")+"&saved";}
    private String redirect(String template,String section,String block){return "redirect:/admin/document-mappings?templateId="+template+"&sectionId="+section+"&blockId="+block+"&saved";}
}

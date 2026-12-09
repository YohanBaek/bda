package com.ibc.bda.common.controller;

import com.ibc.bda.document.*;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AnalysisCodeController {
    private final AnalysisCodeCatalog catalog;private final AnalysisCodeManagementService codes;private final AnalysisCodeAssignmentService assignments;
    public AnalysisCodeController(AnalysisCodeManagementService codes,AnalysisCodeAssignmentService assignments,AnalysisCodeCatalog catalog){this.catalog=catalog;this.codes=codes;this.assignments=assignments;}
    @PostMapping("/admin/analysis-workbench/groups/save") public String group(Authentication a,@RequestParam Map<String,String> f){String id=codes.saveGroup(a.getName(),f);return "redirect:"+AnalysisCodeCatalog.Filter.posted(f).saved();}
    @PostMapping("/admin/analysis-workbench/items/save") public String item(Authentication a,@RequestParam Map<String,String> f){codes.saveItem(a.getName(),f);return "redirect:"+AnalysisCodeCatalog.Filter.posted(f).saved();}
    @PostMapping("/admin/analysis-workbench/groups/{id}/review") public String groupReview(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){codes.groupTransition(a.getName(),id,f);return "redirect:"+AnalysisCodeCatalog.Filter.posted(f).saved();}
    @PostMapping("/admin/analysis-workbench/revisions/{id}/review") public String revisionReview(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){codes.revisionTransition(a.getName(),id,f);return "redirect:"+AnalysisCodeCatalog.Filter.posted(f).saved();}
    @GetMapping("/analysis-workbench/studies/{id}/conditions") public String conditions(Authentication a,@PathVariable String id,Model m){m.addAttribute("conditions",assignments.model(a.getName(),id));return "analysis/conditions";}
    @PostMapping("/analysis-workbench/studies/{id}/conditions") public String save(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){assignments.save(a.getName(),id,f);return "redirect:/analysis-workbench/studies/"+id+"/conditions?saved";}
    @GetMapping("/analysis-workbench/studies/{id}/conditions/{set}.json") public org.springframework.http.ResponseEntity<byte[]> history(Authentication a,@PathVariable String id,@PathVariable String set){return org.springframework.http.ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Disposition","attachment; filename=analysis-conditions.json").contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(assignments.historyJson(a.getName(),id,set).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    @PostMapping("/analysis-workbench/documents/{id}/conditions") public String apply(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){assignments.apply(a.getName(),id,f);return "redirect:/studies/documents/"+id+"?saved";}
    @PostMapping("/admin/analysis-workbench/items/{id}/state") public String itemState(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){codes.itemState(a.getName(),id,f);return "redirect:"+AnalysisCodeCatalog.Filter.posted(f).saved();}
    @PostMapping("/admin/analysis-workbench/groups/{id}/state") public String groupState(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){codes.groupState(a.getName(),id,f);return "redirect:"+AnalysisCodeCatalog.Filter.posted(f).saved();}
    @GetMapping("/admin/analysis-workbench/items/{id}/usage") @ResponseBody public List<Map<String,Object>> usage(Authentication a,@PathVariable String id){return codes.uses(a.getName(),id);}
    @GetMapping("/admin/analysis-workbench/{kind:items|groups}/new") public String create(Authentication a,@PathVariable String kind,@RequestParam Map<String,String> params,Model m){m.addAttribute("editor",catalog.editor(a.getName(),kind,"",AnalysisCodeCatalog.Filter.parse(params),params.getOrDefault("targetGroupId","")));return "analysis/code-editor";}
    @GetMapping("/admin/analysis-workbench/{kind:items|groups}/{id}/edit") public String edit(Authentication a,@PathVariable String kind,@PathVariable String id,@RequestParam Map<String,String> params,Model m){m.addAttribute("editor",catalog.editor(a.getName(),kind,id,AnalysisCodeCatalog.Filter.parse(params),""));return "analysis/code-editor";}
    @GetMapping("/admin/analysis-workbench/{kind:items|groups}/{id}/action") public String action(Authentication a,@PathVariable String kind,@PathVariable String id,@RequestParam String action,@RequestParam Map<String,String> params,Model m){m.addAttribute("operation",catalog.action(a.getName(),kind,id,action,AnalysisCodeCatalog.Filter.parse(params)));return "analysis/code-action";}
    @GetMapping("/admin/analysis-workbench/{kind:items|groups}/{id}") public String detail(Authentication a,@PathVariable String kind,@PathVariable String id,@RequestParam Map<String,String> params,@RequestParam(defaultValue="1") int historyPage,@RequestParam(defaultValue="1") int usagePage,Model m){m.addAttribute("detail",catalog.detail(a.getName(),kind,id,AnalysisCodeCatalog.Filter.parse(params),historyPage,usagePage));return "analysis/code-detail";}
}

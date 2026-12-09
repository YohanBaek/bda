package com.ibc.bda.common.controller;
import com.ibc.bda.document.*;import java.util.*;import org.springframework.stereotype.Controller;import org.springframework.ui.Model;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/studies/documents/{id}/resources")
public class DocumentResourceController {
 private final DocumentResources service;public DocumentResourceController(DocumentResources s){service=s;}
 @GetMapping public String page(Authentication a,@PathVariable String id,@RequestParam(defaultValue="ANALYTE_STANDARD")String role,@RequestParam(defaultValue="1")int page,Model m){if(service.usesStudyCollections(a.getName(),id,role))return "redirect:/studies/documents/"+id+"/collections/"+role;m.addAttribute("inputs",service.page(a.getName(),id,role,page));return "documents/document-resources";}
 @GetMapping("/edit") public String edit(Authentication a,@PathVariable String id,@RequestParam String role,@RequestParam(defaultValue="")String selectionId,@RequestParam(defaultValue="")String q,Model m){if(service.usesStudyCollections(a.getName(),id,role))return "redirect:/studies/documents/"+id+"/collections/"+role;m.addAttribute("editor",service.editor(a.getName(),id,role,selectionId,q.length()>150?q.substring(0,150):q));return "documents/document-resource-edit";}
 @PostMapping("/save") public String save(Authentication a,@PathVariable String id,@RequestParam String role,@RequestParam Map<String,String> f){service.save(a.getName(),id,role,f);return back(id,role);}
 @PostMapping("/{selection}/remove") public String remove(Authentication a,@PathVariable String id,@PathVariable String selection,@RequestParam Map<String,String> f){service.remove(a.getName(),id,selection,f);return back(id,f.getOrDefault("role","ANALYTE_STANDARD"));}
 @PostMapping("/state") public String state(Authentication a,@PathVariable String id,@RequestParam String role,@RequestParam Map<String,String> f){service.datasetState(a.getName(),id,role,f);return back(id,role);}
 @GetMapping("/levels/edit") public String level(Authentication a,@PathVariable String id,@RequestParam(defaultValue="")String levelId,Model m){m.addAttribute("editor",service.levelEditor(a.getName(),id,levelId));return "documents/document-level-edit";}
 @PostMapping("/levels/save") public String saveLevel(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){service.saveLevel(a.getName(),id,f);return back(id,"ANALYTE_STANDARD")+"#levels";}
 @PostMapping("/levels/{level}/remove") public String removeLevel(Authentication a,@PathVariable String id,@PathVariable String level,@RequestParam Map<String,String> f){service.removeLevel(a.getName(),id,level,f);return back(id,"ANALYTE_STANDARD")+"#levels";}
 private String back(String id,String role){return "redirect:/studies/documents/"+id+"/resources?role="+(DocumentResources.ROLES.contains(role)?role:"ANALYTE_STANDARD")+"&saved";}
}

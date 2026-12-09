package com.ibc.bda.common.controller;
import com.ibc.bda.document.*;import java.util.*;import java.nio.charset.StandardCharsets;import org.springframework.http.*;import org.springframework.security.core.Authentication;import org.springframework.stereotype.Controller;import org.springframework.ui.Model;import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/document-templates/{id}/word-program")
public class WordProgramController {
 private final WordProgramService service;public WordProgramController(WordProgramService s){service=s;}
 @GetMapping public String page(Authentication a,@PathVariable String id,@RequestParam(defaultValue="targets")String tab,@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="1")int page,Model m){m.addAttribute("program",service.model(a.getName(),id,tab,q.length()>150?q.substring(0,150):q,page));return "documents/word-program";}
 @GetMapping("/map") public String map(Authentication a,@PathVariable String id,@RequestParam String targetKey,@RequestParam(defaultValue="false")boolean preview,Model m){m.addAttribute("editor",service.mapEditor(a.getName(),id,targetKey));m.addAttribute("embeddedPreview",preview);return "documents/word-program-map";}
 @PostMapping("/map") public String mapSave(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){service.saveMap(a.getName(),id,f);return saved(id,f);}
 @PostMapping("/maps/{map}/remove") public String remove(Authentication a,@PathVariable String id,@PathVariable String map,@RequestParam Map<String,String> f){service.removeMap(a.getName(),id,map,f);return saved(id,f);}
 @GetMapping("/map-saved") public String mapSaved(Authentication a,@PathVariable String id,@RequestParam String targetKey,Model m){service.mapEditor(a.getName(),id,targetKey);m.addAttribute("templateId",id);m.addAttribute("targetKey",targetKey);return "documents/word-preview-saved";}
 @GetMapping("/rule") public String rule(Authentication a,@PathVariable String id,@RequestParam(defaultValue="")String ruleId,Model m){m.addAttribute("editor",service.ruleEditor(a.getName(),id,ruleId));return "documents/word-program-rule";}
 @PostMapping("/rule") public String ruleSave(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){service.saveRule(a.getName(),id,f);return back(id,"rules");}
 @PostMapping("/comments") public String classify(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){service.classify(a.getName(),id,f);return back(id,"comments");}
 @PostMapping("/comments/proposals") public String proposals(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){service.classifyProposals(a.getName(),id,f);return back(id,"comments");}
 @PostMapping("/compile") public String compile(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){service.compile(a.getName(),id,f);return back(id,"history");}
 @GetMapping("/compiled/{compile}.docx") public ResponseEntity<byte[]> word(Authentication a,@PathVariable String id,@PathVariable String compile){var r=service.download(a.getName(),id,compile);return ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Disposition","attachment; filename=mvp-working-template.docx").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")).body((byte[])r.get("content"));}
 @GetMapping("/compiled/{compile}.json") public ResponseEntity<byte[]> manifest(Authentication a,@PathVariable String id,@PathVariable String compile){var r=service.download(a.getName(),id,compile);return ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Disposition","attachment; filename=mvp-working-manifest.json").contentType(MediaType.APPLICATION_JSON).body(r.get("manifest_json").toString().getBytes(StandardCharsets.UTF_8));}
 private String back(String id,String tab){return "redirect:/admin/document-templates/"+id+"/word-program?tab="+tab+"&saved";}
 private String saved(String id,Map<String,String> f){return "true".equals(f.get("preview"))?"redirect:/admin/document-templates/"+id+"/word-program/map-saved?targetKey="+java.net.URLEncoder.encode(f.getOrDefault("targetKey",""),StandardCharsets.UTF_8):back(id,"targets");}
}

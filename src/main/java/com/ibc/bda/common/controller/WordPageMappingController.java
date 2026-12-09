package com.ibc.bda.common.controller;
import java.util.*;import com.ibc.bda.document.WordPageMappingService;import com.ibc.bda.document.WordPreviewService;import org.springframework.stereotype.Controller;import org.springframework.ui.Model;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;
@Controller
@RequestMapping("/admin/document-mappings")
public class WordPageMappingController {
 private final WordPageMappingService service;private final WordPreviewService previews;public WordPageMappingController(WordPageMappingService s,WordPreviewService p){service=s;previews=p;}
 @GetMapping("/{id}/word-pages") public String workspace(Authentication a,@PathVariable String id,@RequestParam(defaultValue="SOURCE")String mode,Model m){m.addAttribute("preview",previews.model(a.getName(),id,mode,null,null));return "documents/word-preview";}
 @GetMapping("/{id}/word-pages/legacy") public String legacy(Authentication a,@PathVariable String id,Model m){m.addAttribute("workspace",service.model(a.getName(),id));return "documents/word-pages";}
 @GetMapping("/{id}/word-pages/model") @ResponseBody public Map<String,Object> model(Authentication a,@PathVariable String id){return service.model(a.getName(),id);}
 @GetMapping("/field-catalog18") @ResponseBody public List<Map<String,Object>> fields(Authentication a,@RequestParam(defaultValue="")String q){return service.fields(a.getName(),q);}
 @PostMapping("/{id}/word-pages/inventory") @ResponseBody public Map<String,Object> inventory(Authentication a,@PathVariable String id){return Map.of("registered",service.inventory(a.getName(),id));}
 @PostMapping("/{id}/word-pages/bind") @ResponseBody public Map<String,Object> bind(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){return service.bind(a.getName(),id,f);}
 @PostMapping("/{id}/word-pages/{occurrence}/defer") @ResponseBody public Map<String,Object> defer(Authentication a,@PathVariable String id,@PathVariable String occurrence,@RequestParam Map<String,String> f){service.defer(a.getName(),id,occurrence,f);return Map.of("saved",true);}
 @GetMapping("/{id}/word-pages/{render}/{page}.png") public ResponseEntity<byte[]> image(Authentication a,@PathVariable String id,@PathVariable String render,@PathVariable int page){return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).header("Cache-Control","private, no-store").body(service.pageImage(a.getName(),id,render,page));}
 @GetMapping("/{id}/word-pages/{render}/{page}/overlays") @ResponseBody public List<Map<String,Object>> overlays(Authentication a,@PathVariable String id,@PathVariable String render,@PathVariable int page){return service.overlays(a.getName(),id,render,page);}
}

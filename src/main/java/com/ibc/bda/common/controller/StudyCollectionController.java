package com.ibc.bda.common.controller;
import com.ibc.bda.document.*;import java.util.*;import org.springframework.stereotype.Controller;import org.springframework.ui.Model;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/studies/documents/{document}/collections/{role}")
public class StudyCollectionController {
 private final StudyCollections service;public StudyCollectionController(StudyCollections service){this.service=service;}
 @GetMapping public String page(Authentication a,@PathVariable String document,@PathVariable String role,@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="")String selected,@RequestParam(defaultValue="")String view,@RequestHeader(name="Sec-Fetch-Dest",defaultValue="")String destination,Model m){
  m.addAttribute("collection",service.page(a.getName(),document,role,q,selected));
  boolean embedded="iframe".equals(destination),dialog=embedded&&"dialog".equals(view);
  m.addAttribute("embedded",embedded);m.addAttribute("collectionDialog",dialog);
  // A project's embedded workspace needs the same tabs as the standalone page.
  // Only an explicitly opened outline dialog uses the compact editor and close button.
  return dialog?"documents/study-collections":"documents/study-collections-page";
 }
 @PostMapping("/save") public String save(Authentication a,@PathVariable String document,@PathVariable String role,@RequestParam Map<String,String> form){String id=service.save(a.getName(),document,role,form);return back(document,role,form,"selected="+id+"&saved");}
 @PostMapping("/{use}/exclude") public String exclude(Authentication a,@PathVariable String document,@PathVariable String role,@PathVariable String use,@RequestParam Map<String,String> form){service.exclude(a.getName(),document,role,use,form);return back(document,role,form,"saved");}
 @PostMapping("/order") public String reorder(Authentication a,@PathVariable String document,@PathVariable String role,@RequestParam String order,@RequestParam Map<String,String> form){service.reorder(a.getName(),document,role,Arrays.asList(order.split(",",-1)),form);return back(document,role,form,"saved");}
 @PostMapping("/{use}/move") public String move(Authentication a,@PathVariable String document,@PathVariable String role,@PathVariable String use,@RequestParam Map<String,String> form){service.move(a.getName(),document,role,use,form);return back(document,role,form,"saved");}
 private String back(String document,String role,Map<String,String> form,String query){return "redirect:/studies/documents/"+document+"/collections/"+role+"?"+query+("dialog".equals(form.get("view"))?"&view=dialog":"");}
}

package com.ibc.bda.common.controller;
import com.ibc.bda.document.*;import java.util.*;import org.springframework.stereotype.Controller;import org.springframework.ui.Model;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/document-resources")
public class ResourceController {
 private final ResourceCatalog catalog;private final DocumentService documents;public ResourceController(ResourceCatalog c,DocumentService documents){catalog=c;this.documents=documents;}
 @GetMapping public String list(Authentication a,@RequestParam(defaultValue="STANDARD")String kind,@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="1")int page,Model m){m.addAttribute("catalog",catalog.list(a.getName(),kind,q,page));return "documents/resource-list";}
 @GetMapping("/{id}/usage") public String usage(Authentication a,@PathVariable String id,Model m){m.addAttribute("resource",catalog.resource(a.getName(),id));m.addAttribute("uses",catalog.usage(a.getName(),id,study->{try{documents.study(a.getName(),study);return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}}));return "documents/resource-usage";}
 @GetMapping("/edit") public String edit(Authentication a,@RequestParam(defaultValue="")String id,@RequestParam(defaultValue="STANDARD")String kind,Model m){m.addAttribute("editor",catalog.editor(a.getName(),id,kind));return "documents/resource-edit";}
 @PostMapping("/save") public String save(Authentication a,@RequestParam Map<String,String> f){String id=catalog.save(a.getName(),f);return "redirect:/admin/document-resources/"+id+"/lots?saved";}
 @GetMapping("/{id}/lots") public String lots(Authentication a,@PathVariable String id,@RequestParam(defaultValue="1")int page,Model m){m.addAttribute("catalog",catalog.lots(a.getName(),id,page));return "documents/resource-lots";}
 @GetMapping("/{id}/lots/edit") public String lot(Authentication a,@PathVariable String id,@RequestParam(defaultValue="")String lotId,Model m){m.addAttribute("editor",catalog.lotEditor(a.getName(),id,lotId));return "documents/resource-lot-edit";}
 @PostMapping("/{id}/lots/save") public String saveLot(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){catalog.saveLot(a.getName(),id,f);return "redirect:/admin/document-resources/"+id+"/lots?saved";}
 @GetMapping("/{id}/state") public String state(Authentication a,@PathVariable String id,@RequestParam(defaultValue="")String lotId,@RequestParam String state,Model m){m.addAttribute("catalog",catalog.lots(a.getName(),id,1));m.addAttribute("lotId",lotId);m.addAttribute("selectedRevision",catalog.stateRevision(a.getName(),id,lotId));m.addAttribute("targetState",Set.of("ACTIVE","INACTIVE","DELETED").contains(state)?state:"INACTIVE");return "documents/resource-state";}
 @PostMapping("/{id}/state") public String stateSave(Authentication a,@PathVariable String id,@RequestParam(defaultValue="")String lotId,@RequestParam Map<String,String> f){catalog.state(a.getName(),id,lotId,f);return "redirect:/admin/document-resources/"+id+"/lots?saved";}
}

package com.ibc.bda.common.controller;

import java.util.Map;
import com.ibc.bda.document.StableFieldCatalog;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/admin/document-mappings/field-catalog21")
public class StableFieldCatalogController {
 private final StableFieldCatalog catalog;
 public StableFieldCatalogController(StableFieldCatalog catalog){this.catalog=catalog;}
 @GetMapping public Map<String,Object> browse(Authentication a,@RequestParam(defaultValue="")String q){return catalog.browse(a.getName(),q);}
 @GetMapping("/resolve") public Map<String,Object> resolve(Authentication a,@RequestParam String alias,@RequestParam(defaultValue="")String revision){return catalog.resolve(a.getName(),alias,revision);}
 @PostMapping("/publish") public Map<String,Object> publish(Authentication a,@RequestParam String reason){return catalog.publish(a.getName(),reason);}
 @PostMapping("/aliases") public Map<String,Object> alias(Authentication a,@RequestParam String fieldId,@RequestParam String alias,@RequestParam(defaultValue="")String reason){return catalog.addAlias(a.getName(),fieldId,alias,reason);}
 @PostMapping("/aliases/retire") public Map<String,Object> retire(Authentication a,@RequestParam String alias,@RequestParam String reason){return catalog.retireAlias(a.getName(),alias,reason);}
}

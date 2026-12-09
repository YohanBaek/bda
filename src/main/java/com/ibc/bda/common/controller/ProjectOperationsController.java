package com.ibc.bda.common.controller;
import java.util.*;
import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
@RestController
@RequestMapping("/api/bda/projects")
public class ProjectOperationsController {
 private final ProjectOperations operations;private final ProjectRegistry projects;private final FoundationService foundation;
 public ProjectOperationsController(ProjectOperations o,ProjectRegistry p,FoundationService f){operations=o;projects=p;foundation=f;}
 @GetMapping("/users") public List<Map<String,Object>> users(Authentication a,@RequestParam(defaultValue="")String q){return operations.users(a.getName(),q,foundation);}
 @GetMapping("/{id}/personnel") public Map<String,Object> people(Authentication a,@PathVariable String id){var p=projects.project(a.getName(),id,false);return Map.of("revision",p.get("row_revision"),"roles",operations.roles(),"rows",operations.assignments(id));}
 @GetMapping("/{id}/schedule") public Map<String,Object> schedule(Authentication a,@PathVariable String id){var p=projects.project(a.getName(),id,false);return Map.of("revision",p.get("row_revision"),"rows",operations.schedules(id));}
}

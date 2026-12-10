package com.ibc.bda.common.controller;

import java.util.*;
import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class MvWorkspaceController {
 private final ProjectRegistry registry;private final MvWorkspaceService workspaces;private final ReportPreparationService reports;private final DocumentService docs;private final FoundationService foundation;private final PlanReportImportService imports;private final ProjectStartService starts;
 public MvWorkspaceController(MvWorkspaceService w,ReportPreparationService r,DocumentService d,FoundationService f,PlanReportImportService i,ProjectRegistry registry,ProjectStartService starts){this.registry=registry;this.starts=starts;workspaces=w;reports=r;docs=d;foundation=f;imports=i;}
 @GetMapping("/studies/workspaces") public String list(Authentication a,Model m,@RequestParam(defaultValue="1")int page){m.addAttribute("catalog",workspaces.list(a.getName(),page));return "documents/workspaces";}
 @GetMapping("/studies/workspaces/new") public String create(Authentication a,Model m){m.addAttribute("editor",registry.editor(a.getName(),"",Map.of()));m.addAttribute("startTemplates",starts.choices());return "documents/project17";}
 /** G2: with a template the Project, Study and first Draft are created together and the author lands in the document. */
 @PostMapping("/studies/workspaces") public String save(Authentication a,@RequestParam Map<String,String> f,Model m){
  try{
   if(!f.getOrDefault("templateId","").isBlank()){
    String document=starts.start(a.getName(),f);
    return "redirect:"+starts.landing(document);
   }
   return "redirect:/studies/workspaces/"+registry.save(a.getName(),"",f)+"?saved";
  }catch(ResponseStatusException e){
   if(e.getStatusCode().value()==403)throw e;
   m.addAttribute("editor",registry.editor(a.getName(),"",f));m.addAttribute("startTemplates",starts.choices());m.addAttribute("startForm",f);m.addAttribute("saveError",e.getReason());return "documents/project17";
  }
 }
 @GetMapping("/studies/workspaces/{project}") public String detail(Authentication a,Model m,@PathVariable String project){var p=workspaces.project(a.getName(),project);if(((Number)p.get("model_version")).intValue()==17){m.addAttribute("editor",registry.editor(a.getName(),project,Map.of()));m.addAttribute("projectDocuments",docs.documents(a.getName(),workspaces.studies(a.getName(),project).get(0).get("study_id").toString()));m.addAttribute("planTemplates",docs.templateRows().stream().filter(t->t.get("document_type").equals("MV".equals(p.get("project_type"))?DocumentService.ORDER.get(0):DocumentService.ORDER.get(2))&&"CLEARED".equals(t.get("inspection_status"))&&!"RETIRED".equals(t.get("status"))).toList());return "documents/project17";}boolean manage=workspaces.canManage(a.getName(),p);m.addAttribute("project",p);m.addAttribute("mvStudies",workspaces.studies(a.getName(),project));m.addAttribute("canManage",manage);m.addAttribute("unlinked",manage?workspaces.unlinked(a.getName()):List.of());return "documents/workspace";}
 @GetMapping("/studies/workspaces/{project}/mv/new") public String newMv(Authentication a,Model m,@PathVariable String project){var p=workspaces.project(a.getName(),project);if(!workspaces.canManage(a.getName(),p))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"MV 등록 권한이 없습니다.");var s=new HashMap<String,Object>();for(String k:List.of("study_id","study_no","title","specimen_test_no","service_code","clinical_study_no","clinical_study_title","design_summary","analysis_start","experiment_start","experiment_end","analysis_end"))s.put(k,"");s.put("row_revision",0);m.addAttribute("study",s);m.addAttribute("workspace",p);m.addAttribute("studySaveUrl","/studies/workspaces/"+project+"/mv");m.addAttribute("organizations",docs.selectableOrganizations(a.getName()));m.addAttribute("people",docs.selectableUsers(a.getName()));m.addAttribute("templates",List.of());m.addAttribute("documents",List.of());m.addAttribute("selectedOrgs",Map.of());m.addAttribute("selectedPeople",Map.of());return "documents/study";}
 @PostMapping("/studies/workspaces/{project}/mv") public String mv(Authentication a,@PathVariable String project,@RequestParam Map<String,String> f){return "redirect:/studies/"+workspaces.createMv(a.getName(),project,f)+"?saved";}
 @PostMapping("/studies/workspaces/{project}/link") public String link(Authentication a,@PathVariable String project,@RequestParam Map<String,String> f){workspaces.link(a.getName(),project,DocumentService.required(f,"studyId",36),DocumentService.revision(f));return "redirect:/studies/workspaces/"+project+"?saved";}
 @GetMapping("/studies/{study}/mvr") public String report(Authentication a,@PathVariable String study,@RequestParam(defaultValue="")String templateId,Model m,HttpServletResponse response){response.setHeader("Cache-Control","no-store");m.addAttribute("editor",reports.model(a.getName(),study,templateId));m.addAttribute("transfer",imports.model(a.getName(),study));return "documents/mvr-preparation";}
 @PostMapping("/studies/{study}/mvr/checkpoints") @ResponseBody public ResponseEntity<Map<String,Object>> checkpoint(Authentication a,@PathVariable String study,@RequestParam Map<String,String> f){try{return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(reports.checkpoint(a.getName(),study,f));}catch(ReportPreparationService.Conflict e){return ResponseEntity.status(409).cacheControl(CacheControl.noStore()).body(Map.of("code","DOCUMENT_REVISION_CONFLICT","message",e.getMessage(),"current",e.current()));}catch(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).cacheControl(CacheControl.noStore()).body(Map.of("code","DRAFT_SAVE_REJECTED","message",Objects.toString(e.getReason(),"임시저장하지 못했습니다.")));}catch(org.springframework.dao.DataAccessException e){return ResponseEntity.status(409).cacheControl(CacheControl.noStore()).body(Map.of("code","DRAFT_SAVE_CONFLICT","message","저장하지 못했습니다. 문서번호 중복 또는 저장 충돌을 확인하세요."));}}
 @PostMapping("/studies/{study}/mvr/plan-import") @ResponseBody public ResponseEntity<Map<String,Object>> blockedImport(Authentication a,@PathVariable String study){return ResponseEntity.status(409).cacheControl(CacheControl.noStore()).body(reports.blockedImport(a.getName(),study));}
 @GetMapping("/studies/{study}/mvr/checkpoints/{id}") public ResponseEntity<String> checkpoint(Authentication a,@PathVariable String study,@PathVariable String id){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_JSON).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"mvr-preparation-checkpoint.json\"").body(reports.checkpointJson(a.getName(),study,id));}
}

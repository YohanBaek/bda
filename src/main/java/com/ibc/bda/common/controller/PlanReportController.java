package com.ibc.bda.common.controller;

import java.util.*;
import com.ibc.bda.document.*;
import org.springframework.stereotype.Controller;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class PlanReportController {
 private final PlanSourceService sources;private final ReportMappingService mappings;private final PlanReportImportService imports;
 public PlanReportController(PlanSourceService s,ReportMappingService m,PlanReportImportService i){sources=s;mappings=m;imports=i;}
 @GetMapping("/studies/documents/{id}/plan-sources") public String sources(Authentication a,@PathVariable String id,@RequestParam(defaultValue="")String snapshot,Model m,HttpServletResponse r){r.setHeader("Cache-Control","no-store");m.addAttribute("sourceModel",sources.model(a.getName(),id,snapshot));return "documents/plan-sources";}
 @PostMapping("/studies/documents/{id}/plan-sources") public String confirm(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f,@RequestParam(defaultValue="")List<String> selected){sources.confirm(a.getName(),id,DocumentService.required(f,"snapshot",36),selected,f.get("reason"),DocumentService.checked(f,"acknowledged"));return "redirect:/studies/documents/"+id+"/plan-sources?saved";}
 @PostMapping("/studies/plan-sources/{id}/invalidate") public String invalidate(Authentication a,@PathVariable String id,@RequestParam Map<String,String> f){var row=sources.source(a.getName(),id);sources.invalidate(a.getName(),id,f.get("reason"));return "redirect:/studies/documents/"+row.get("document_id")+"/plan-sources?saved";}
 @GetMapping("/admin/document-mappings/report-fields") public String mappings(Authentication a,@RequestParam(defaultValue="")String sourceTemplate,@RequestParam(defaultValue="")String targetTemplate,Model m){m.addAttribute("mappingModel",mappings.model(a.getName(),sourceTemplate,targetTemplate));m.addAttribute("reportLabels",mappings.reportLabels());m.addAttribute("sourceLabels",mappings.sourceLabels());return "documents/report-mappings";}
 @PostMapping("/admin/document-mappings/report-fields") public String mapping(Authentication a,@RequestParam Map<String,String> f){mappings.save(a.getName(),f);return "redirect:/admin/document-mappings/report-fields?sourceTemplate="+f.getOrDefault("sourceTemplate","")+"&targetTemplate="+f.get("targetTemplate")+"&saved";}
 @GetMapping("/studies/{study}/mvr/plan-data") public String panel(Authentication a,@PathVariable String study,Model m,HttpServletResponse r){r.setHeader("Cache-Control","no-store");m.addAttribute("transfer",imports.model(a.getName(),study));m.addAttribute("studyId",study);return "documents/plan-import-panel";}
 @PostMapping("/studies/{study}/mvr/plan-data") @ResponseBody public ResponseEntity<?> preview(Authentication a,@PathVariable String study,@RequestParam Map<String,String> f){return response(()->{String id=imports.preview(a.getName(),study,DocumentService.required(f,"sourceId",36),DocumentService.revision(f));return Map.of("nextUrl","/studies/"+study+"/mvr/plan-data/"+id,"message","가져올 항목과 변경 내용을 비교한 뒤 적용하세요.");});}
 @GetMapping("/studies/{study}/mvr/plan-data/{id}") public String preview(Authentication a,@PathVariable String study,@PathVariable String id,Model m,HttpServletResponse r){r.setHeader("Cache-Control","no-store");m.addAttribute("preview",imports.previewModel(a.getName(),study,id));m.addAttribute("studyId",study);return "documents/plan-import-preview";}
 @PostMapping("/studies/{study}/mvr/plan-data/{id}") @ResponseBody public ResponseEntity<?> commit(Authentication a,@PathVariable String study,@PathVariable String id,@RequestParam(defaultValue="")List<String> selected,@RequestParam(defaultValue="")List<String> replaced,@RequestParam Map<String,String> f){return response(()->{var result=new LinkedHashMap<>(imports.commit(a.getName(),study,id,selected,replaced,f.get("reason"),DocumentService.checked(f,"acknowledged")));result.put("saved",true);result.put("nextUrl","/studies/"+study+"/mvr/plan-data");result.put("message","시험용 계획값을 반영했습니다. 보고서 실제값·결론은 유지했습니다.");return result;});}
 @GetMapping("/studies/{study}/mvr/plan-data-history/{id}") public ResponseEntity<String> history(Authentication a,@PathVariable String study,@PathVariable String id){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_JSON).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"test-plan-import.json\"").body(imports.batchJson(a.getName(),study,id));}
 private ResponseEntity<?> response(java.util.function.Supplier<Map<String,Object>> work){try{return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(work.get());}catch(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).cacheControl(CacheControl.noStore()).body(Map.of("message",Objects.toString(e.getReason(),"처리하지 못했습니다.")));}catch(org.springframework.dao.DataAccessException e){return ResponseEntity.status(409).cacheControl(CacheControl.noStore()).body(Map.of("message","저장 상태가 변경되었습니다. 최신 기록을 확인하고 새 미리보기로 비교하세요."));}}
}

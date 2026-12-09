package com.ibc.bda.common.controller;
import com.ibc.bda.document.AnalysisWordCopyService;import java.util.*;import java.nio.charset.StandardCharsets;
import org.springframework.security.core.Authentication;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;
@Controller
public class AnalysisWordCopyController {
    private final AnalysisWordCopyService service;
    public AnalysisWordCopyController(AnalysisWordCopyService service){this.service=service;}
    @PostMapping("/analysis-workbench/studies/{id}/word-copies") public String generate(Authentication a,@PathVariable String id,@RequestParam Map<String,String> form){service.generate(a.getName(),id,form);return "redirect:/analysis-workbench/studies/"+id+"?templateId="+form.get("templateId")+"&trialId="+form.get("trialId")+"&saved";}
    @GetMapping("/analysis-workbench/studies/{id}/word-copies/{copy}.docx") public ResponseEntity<byte[]> download(Authentication a,@PathVariable String id,@PathVariable String copy){var r=service.record(a.getName(),id,copy);return file((byte[])r.get("content"),"BDA_TEST_"+copy+".docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document");}
    @GetMapping("/analysis-workbench/studies/{id}/word-copies/{copy}.json") public ResponseEntity<byte[]> evidence(Authentication a,@PathVariable String id,@PathVariable String copy){var r=service.record(a.getName(),id,copy);return file(r.get("manifest_json").toString().getBytes(StandardCharsets.UTF_8),"BDA_TEST_"+copy+".json","application/json");}
    private ResponseEntity<byte[]> file(byte[] bytes,String name,String type){return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL,"no-store").header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+name).contentType(MediaType.parseMediaType(type)).body(bytes);}
}

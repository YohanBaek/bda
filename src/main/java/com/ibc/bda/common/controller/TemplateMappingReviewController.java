package com.ibc.bda.common.controller;

import java.nio.charset.StandardCharsets;
import java.util.*;
import com.ibc.bda.document.TemplateMappingReviewService;
import com.ibc.bda.document.TemplateV071Service;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

/** Canonical technical mapping actions. Confirmation does not grant business/QA approval. */
@Controller
@RequestMapping("/admin/document-templates/{id}/review")
public class TemplateMappingReviewController {
    private final TemplateMappingReviewService service;
    private final TemplateV071Service inventory;
    public TemplateMappingReviewController(TemplateMappingReviewService service,TemplateV071Service inventory) { this.service=service; this.inventory=inventory; }

    @GetMapping("/findings/{findingId}/location") @ResponseBody
    public ResponseEntity<Map<String,Object>> location(Authentication actor,@PathVariable String id,@PathVariable String findingId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(inventory.findingLocation(actor.getName(),id,findingId));
    }

    @PostMapping("/confirm")
    public String confirm(Authentication actor,@PathVariable String id,@RequestParam Map<String,String> form) {
        service.confirm(actor.getName(),id,form);
        return redirect(id,"mapping",form);
    }
    @PostMapping("/findings")
    public String finding(Authentication actor,@PathVariable String id,@RequestParam Map<String,String> form) {
        service.classify(actor.getName(),id,form);
        return redirect(id,"findings",form);
    }
    @PostMapping("/compile")
    public String compile(Authentication actor,@PathVariable String id,@RequestParam long revision,@RequestParam Map<String,String> form) {
        service.compile(actor.getName(),id,revision,form.get("reason"));
        return redirect(id,"versions",form);
    }
    @GetMapping("/compiles/{compileId}/{kind}")
    public ResponseEntity<byte[]> download(Authentication actor,@PathVariable String id,@PathVariable String compileId,@PathVariable String kind) {
        if(!Set.of("manifest","word").contains(kind))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND);
        var download=service.download(actor.getName(),id,compileId,kind.equals("manifest"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(download.get("filename").toString(),StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(download.get("mime").toString())).body((byte[])download.get("content"));
    }
    public static String redirect(String id,String tab,Map<String,String> form) {
        return location(id,tab,form)+"&saved";
    }
    public static String location(String id,String tab,Map<String,String> form) {
        // Only known internal context keys are carried; request-supplied return URLs are never accepted.
        var uri=UriComponentsBuilder.fromPath("/admin/document-templates").queryParam("templateId",id).queryParam("tab",tab);
        for(String key:List.of("q","kind","page","occurrenceId")) {
            String value=form.getOrDefault(key,"");
            if(!value.isBlank())uri.queryParam(key,value);
        }
        return "redirect:"+uri.build().encode().toUriString();
    }
}

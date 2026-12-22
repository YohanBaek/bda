package com.ibc.bda.common.controller;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import com.ibc.bda.document.TemplateMappingProgress;
import com.ibc.bda.document.TemplateMappingProgress.Action;
import com.ibc.bda.document.TemplateMappingReviewService;
import com.ibc.bda.document.TemplateReviewAccess;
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
    private final TemplateMappingProgress progress;
    private final TemplateReviewAccess access;
    public TemplateMappingReviewController(TemplateMappingReviewService service,TemplateV071Service inventory,TemplateMappingProgress progress,TemplateReviewAccess access) { this.service=service; this.inventory=inventory;this.progress=progress;this.access=access; }

    @GetMapping("/findings/{findingId}/location") @ResponseBody
    public ResponseEntity<Map<String,Object>> location(Authentication actor,@PathVariable String id,@PathVariable String findingId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(inventory.findingLocation(actor.getName(),id,findingId));
    }

    @PostMapping("/confirm")
    public String confirm(Authentication actor,@PathVariable String id,@RequestParam Map<String,String> form) {
        service.confirmGroup(actor.getName(),id,form);
        return redirect(id,"mapping",form);
    }
    @PostMapping("/auto-confirm")
    public String automatic(Authentication actor,@PathVariable String id,@RequestParam long revision,@RequestParam Map<String,String> form,org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        String reason = form.getOrDefault("reason", "사용자 요청 자동 기술 매핑 확정");
        var result = track(actor.getName(), id, Action.AUTO_CONFIRM, form.get("progressToken"),
                changes -> service.confirmAutomatic(actor.getName(), id, revision, reason, changes));
        flash.addFlashAttribute("automaticMappingResult", result);
        return redirect(id, "mapping", form);
    }
    @GetMapping("/auto-confirm/progress/{token}") @ResponseBody
    public ResponseEntity<TemplateMappingProgress.View> automaticProgress(Authentication actor,@PathVariable String id,@PathVariable String token){
        access.requireRead(actor.getName());
        return progressResponse(actor.getName(), id, Action.AUTO_CONFIRM, token);
    }
    @PostMapping("/findings")
    public String finding(Authentication actor,@PathVariable String id,@RequestParam Map<String,String> form) {
        service.classify(actor.getName(),id,form);
        return redirect(id,"findings",form);
    }
    @PostMapping("/compile")
    public String compile(Authentication actor,@PathVariable String id,@RequestParam long revision,@RequestParam Map<String,String> form) {
        boolean includeFollowup = "true".equals(form.get("includeFollowup"));
        track(actor.getName(), id, Action.COMPILE, form.get("progressToken"),
                changes -> service.compile(actor.getName(), id, revision, form.get("reason"), includeFollowup, changes));
        return redirect(id, "versions", form);
    }

    @GetMapping("/compile/progress/{token}") @ResponseBody
    public ResponseEntity<TemplateMappingProgress.View> compileProgress(Authentication actor,@PathVariable String id,@PathVariable String token) {
        access.requireWrite(actor.getName());
        return progressResponse(actor.getName(), id, Action.COMPILE, token);
    }

    private ResponseEntity<TemplateMappingProgress.View> progressResponse(String actor, String template, Action action, String token) {
        var request = new TemplateMappingProgress.Request(actor, template, action, token);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(progress.read(request));
    }

    private Map<String,Object> track(String actor, String template, Action action, String token,
            Function<Consumer<TemplateMappingProgress.Tick>, Map<String,Object>> work) {
        access.requireWrite(actor);
        if (token == null || token.isBlank()) return work.apply(tick -> {});

        var request = new TemplateMappingProgress.Request(actor, template, action, token);
        progress.start(request);
        try {
            var result = work.apply(tick -> progress.update(request, tick));
            // A return from the proxied service means its transaction has committed.
            progress.complete(request);
            return result;
        } catch (RuntimeException e) {
            progress.fail(request);
            throw e;
        }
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

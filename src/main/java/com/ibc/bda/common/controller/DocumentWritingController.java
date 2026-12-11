package com.ibc.bda.common.controller;

import com.ibc.bda.document.DocumentAutomationService;
import com.ibc.bda.document.DocumentWritingService;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** G2 writing screen: table of contents on the left, the selected section's template locations on the right. */
@Controller
public class DocumentWritingController {
    private final DocumentWritingService writing;
    private final DocumentAutomationService automation;
    private final com.ibc.bda.document.TemplateV071OutputService outputs;

    public DocumentWritingController(DocumentWritingService writing, DocumentAutomationService automation, com.ibc.bda.document.TemplateV071OutputService outputs) {
        this.outputs = outputs;
        this.writing = writing;
        this.automation = automation;
    }

    @GetMapping("/studies/documents/{id}/write")
    public String page(Authentication auth, @PathVariable String id, @RequestParam(defaultValue = "") String section, Model model) {
        model.addAttribute("writing", writing.page(auth.getName(), id, section));
        return "documents/write";
    }

    /** Development preview of the filled Word. There is no official download before approval; this one is always TEST_ONLY. */
    @PostMapping("/studies/documents/{id}/write/preview.docx")
    public ResponseEntity<byte[]> preview(Authentication auth, @PathVariable String id) {
        var preview = outputs.previewCurrentDraft(auth.getName(), id);
        var disposition = org.springframework.http.ContentDisposition.attachment().filename(preview.filename(), java.nio.charset.StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(org.springframework.http.MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(preview.content());
    }

    /** Autosave: 409 when the draft moved on (stale revision), 422 when the value itself is refused. */
    @PostMapping("/studies/documents/{id}/write/fields")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(Authentication auth, @PathVariable String id, @RequestParam Map<String, String> form) {
        try {
            String key = Objects.toString(form.get("fieldKey"), "");
            String section = Objects.toString(form.get("section"), "");
            var result = automation.saveLocationValue(auth.getName(), id, key, section, form);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
        } catch (ResponseStatusException e) {
            String message = Objects.toString(e.getReason(), "저장하지 못했습니다.");
            HttpStatus status = e.getStatusCode().value() == 400 ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.valueOf(e.getStatusCode().value());
            return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(Map.of("message", message));
        } catch (org.springframework.dao.DataAccessException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).cacheControl(CacheControl.noStore()).body(Map.of("message", "다른 변경이 있습니다. 입력은 유지했습니다. 새로고침 후 다시 저장하세요."));
        }
    }
}

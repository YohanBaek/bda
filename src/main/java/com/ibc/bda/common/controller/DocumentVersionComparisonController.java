package com.ibc.bda.common.controller;

import com.ibc.bda.document.DocumentVersionComparison;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DocumentVersionComparisonController {
    private final DocumentVersionComparison comparisons;

    public DocumentVersionComparisonController(DocumentVersionComparison comparisons) {
        this.comparisons = comparisons;
    }

    @GetMapping("/studies/{study}/document-versions/compare")
    public String compare(Authentication auth, @PathVariable String study, @RequestParam String type,
            @RequestParam(defaultValue = "") String before, @RequestParam(defaultValue = "") String after,
            HttpServletResponse response, Model model) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        model.addAttribute("comparison", comparisons.compare(auth.getName(), study, type, before, after));
        return "documents/document-version-comparison";
    }

    @GetMapping("/studies/documents/{document}/review/submissions/{submission}/compare")
    public String compareSubmissions(Authentication auth, @PathVariable String document, @PathVariable String submission,
            HttpServletResponse response, Model model) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        model.addAttribute("comparison", comparisons.compareSubmissions(auth.getName(), document, submission));
        return "documents/document-version-comparison";
    }
}

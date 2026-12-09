package com.ibc.bda.document;

import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;

/** Narrow compatibility for existing mapping readers. Upload/download/write permissions are not expanded. */
@Component
public class TemplateReviewAccess {
    private final FoundationService foundation;
    public TemplateReviewAccess(FoundationService foundation) { this.foundation = foundation; }
    public void requireRead(String actor) {
        try { foundation.require(actor, "document-templates", "VIEW"); }
        catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value() != HttpStatus.FORBIDDEN.value()) throw ex;
            foundation.require(actor, "document-mappings", "VIEW");
        }
    }
    public void requireWrite(String actor) { foundation.require(actor, "document-templates", "WRITE"); }
    public void requireOriginalDownload(String actor) { foundation.require(actor, "document-templates", "VIEW"); }
}

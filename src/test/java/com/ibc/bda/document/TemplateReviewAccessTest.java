package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TemplateReviewAccessTest {
    @Test void legacyMappingReadDoesNotGrantWritesOrOriginalDownloads() {
        var foundation = mock(FoundationService.class);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(foundation).require("reader", "document-templates", "VIEW");
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(foundation).require("reader", "document-templates", "WRITE");
        var access = new TemplateReviewAccess(foundation);
        assertDoesNotThrow(() -> access.requireRead("reader"));
        assertThrows(ResponseStatusException.class, () -> access.requireWrite("reader"));
        assertThrows(ResponseStatusException.class, () -> access.requireOriginalDownload("reader"));
        verify(foundation).require("reader", "document-mappings", "VIEW");
        verify(foundation, never()).require("reader", "document-mappings", "WRITE");
    }
    @Test void unrelatedReaderAndBackendFailureDoNotBecomeAuthorized() {
        var foundation = mock(FoundationService.class);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(foundation).require(eq("outsider"), anyString(), anyString());
        var access = new TemplateReviewAccess(foundation);
        assertThrows(ResponseStatusException.class, () -> access.requireRead("outsider"));
        var unavailable = new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        doThrow(unavailable).when(foundation).require("failed", "document-templates", "VIEW");
        assertSame(unavailable, assertThrows(ResponseStatusException.class, () -> access.requireRead("failed")));
        verify(foundation, never()).require("failed", "document-mappings", "VIEW");
    }
}

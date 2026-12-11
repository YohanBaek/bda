package com.ibc.bda.document;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Renders a filled TEST_ONLY Word from a verified v0.7.1 compile and one frozen document snapshot.
 * The result is returned, not stored: it is a development verification output, not an official document.
 */
@Service
public class TemplateV071OutputService {

    private static final JsonMapper JSON = JsonMapper.builder().enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    private final TemplateMappingReviewService reviews;
    private final DocumentService documents;
    private final DocxInspector inspector;
    private final AutomationAudit audit;
    private final com.ibc.bda.foundation.FoundationService foundation;

    public TemplateV071OutputService(TemplateMappingReviewService reviews, DocumentService documents, DocxInspector inspector, AutomationAudit audit,
            com.ibc.bda.foundation.FoundationService foundation) {
        this.foundation = foundation;
        this.reviews = reviews;
        this.documents = documents;
        this.inspector = inspector;
        this.audit = audit;
    }

    @Transactional
    public TemplateV071WordRenderer.Rendered renderTestOnly(String actor, String template, String compileId, String document, String snapshot) {
        var compiled = reviews.compiled(actor, template, compileId);
        var row = documents.document(actor, document);
        if (!template.equals(row.get("template_id"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "TEMPLATE_DOCUMENT_MISMATCH: 이 양식으로 만든 문서만 출력할 수 있습니다.");
        return render(actor, template, compiled, compileId, document, snapshot, "시험용 값 채움 출력(TEST_ONLY)");
    }

    /** What the author downloads from the writing screen. Never an official document. */
    public record Preview(String filename, byte[] content) { }

    /**
     * Author preview: freezes the current draft (reusing an identical snapshot), fills the newest verified working copy
     * and returns it without storing it. The working copy's manifest forbids official release, so this cannot become one.
     */
    @Transactional
    public Preview previewCurrentDraft(String actor, String document) {
        foundation.require(actor, "studies", "WRITE");
        var row = documents.document(actor, document);
        String template = (String) row.get("template_id");
        long revision = ((Number) row.get("draft_revision")).longValue();
        String snapshot = documents.snapshot(actor, document, revision, "작성 화면 미리보기 DOCX(개발 검증용)");
        var compiled = reviews.latestForDocument(template);
        String compileId = (String) compiled.manifest().get("compileId");
        var rendered = render(actor, template, compiled, compileId, document, snapshot, "작성 화면 미리보기 DOCX(개발 검증용, 공식 아님)");
        String number = String.valueOf(row.get("protocol_no")).replaceAll("[^A-Za-z0-9._-]", "_");
        return new Preview(number + "_r" + revision + "_PREVIEW_TEST_ONLY.docx", rendered.content());
    }

    private TemplateV071WordRenderer.Rendered render(String actor, String template, TemplateMappingReviewService.CompiledCopy compiled, String compileId,
            String document, String snapshot, String reason) {
        var input = parse(documents.snapshotJson(actor, document, snapshot));
        var model = parse(documents.mappingSnapshotJson(actor, document, snapshot));
        TemplateV071WordRenderer.Rendered rendered;
        try {
            rendered = new TemplateV071WordRenderer(inspector).render(compiled.content(), compiled.manifest(), input, model);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        var counts = new TreeMap<String, Long>();
        for (var cell : rendered.cells()) counts.merge(cell.state(), 1L, Long::sum);
        var after = Map.of("compileId", compileId, "snapshotId", snapshot, "sha256", DocxInspector.hash(rendered.content()), "states", counts, "outputMode", "TEST_ONLY", "renderer", TemplateV071WordRenderer.VERSION);
        audit.record(actor, "TEMPLATE_TEST_RENDER", template, document, null, null, null, Map.of(), after, reason, List.of());
        return rendered;
    }

    private static Map<String, Object> parse(String body) {
        return JSON.readValue(body, new tools.jackson.core.type.TypeReference<Map<String, Object>>() { });
    }
}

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

    public TemplateV071OutputService(TemplateMappingReviewService reviews, DocumentService documents, DocxInspector inspector, AutomationAudit audit) {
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
        audit.record(actor, "TEMPLATE_TEST_RENDER", template, document, null, null, null, Map.of(), after, "시험용 값 채움 출력(TEST_ONLY)", List.of());
        return rendered;
    }

    private static Map<String, Object> parse(String body) {
        return JSON.readValue(body, new tools.jackson.core.type.TypeReference<Map<String, Object>>() { });
    }
}

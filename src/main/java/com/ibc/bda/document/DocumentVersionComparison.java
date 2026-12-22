package com.ibc.bda.document;

import static com.ibc.bda.document.DocumentVersionAudit.value;

import java.time.LocalDateTime;
import java.util.*;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Read-only comparison of the recorded inputs of two versions in the same study and document type. */
@Service
public class DocumentVersionComparison {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final DocumentService documents;
    private final PlanDocumentHistory history;
    private final MappingSnapshotCatalog mappings;
    private final JdbcTemplate db;

    public DocumentVersionComparison(DocumentService documents, PlanDocumentHistory history,
            MappingSnapshotCatalog mappings, JdbcTemplate db) {
        this.documents = documents;
        this.history = history;
        this.mappings = mappings;
        this.db = db;
    }

    public record Evidence(String actor, String at, String reason) {}
    public record Change(String group, String label, String kind, String before, String after, Evidence evidence) {}
    public record Correction(String version, String before, String after, Evidence evidence) {}
    public record Snapshot(String kind, String protocolNo, String template, long revision, String capturedAt,
            boolean newerDraft, boolean hasMapping, String unavailable) {}
    public record Page(String studyId, String studyNo, String documentType, String title, String tab, boolean projectWorkspace,
            List<Map<String, Object>> versions, String beforeId, String afterId, String backDocument,
            Snapshot beforeSnapshot, Snapshot afterSnapshot, List<Change> changes, List<Correction> corrections,
            String message, boolean submissions) {
        public boolean comparable() {
            return beforeSnapshot != null && beforeSnapshot.unavailable().isEmpty()
                    && afterSnapshot != null && afterSnapshot.unavailable().isEmpty();
        }
    }

    private record Baseline(Snapshot view, Map<String, DocumentVersionDiff.Item> values, JsonNode project,
            LocalDateTime capturedAt) {}
    private record Pin(String kind, String snapshot, Long revision, String sha256) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page compare(String actor, String studyId, String type, String beforeId, String afterId) {
        var study = documents.study(actor, studyId);
        if (!DocumentService.ORDER.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비교할 문서 유형을 확인하세요.");
        }
        var versions = history.versions(actor, studyId, type);
        var choices = new LinkedHashMap<String, Map<String, Object>>();
        for (var version : versions) choices.put(value(version, "document_id"), version);
        if (beforeId.isEmpty() && afterId.isEmpty() && versions.size() >= 2) {
            beforeId = value(versions.get(1), "document_id");
            afterId = value(versions.get(0), "document_id");
        }
        var before = choice(choices, beforeId);
        var after = choice(choices, afterId);
        String title = versions.isEmpty() ? "문서" : value(versions.get(0), "display_name_ko");
        String tab = type.endsWith("_REPORT") ? "report" : "document";
        String back = after == null ? choices.keySet().stream().findFirst().orElse("") : afterId;
        String studyNo = value(study, "study_no");
        boolean projectWorkspace = study.get("project17_id") != null;
        if (before == null || after == null || beforeId.equals(afterId)) {
            return new Page(studyId, studyNo, type, title, tab, projectWorkspace, versions, beforeId, afterId, back, null, null, List.of(),
                    List.of(), versions.size() < 2 ? "비교하려면 이 유형의 문서가 두 버전 이상 필요합니다."
                            : "서로 다른 두 버전을 선택하세요.", false);
        }

        var left = baseline(actor, before);
        var right = baseline(actor, after);
        var changes = left.values() == null || right.values() == null ? List.<Change>of()
                : changes(studyId, afterId, left, right);
        var corrections = corrections(studyId, type, beforeId, afterId, left.capturedAt(), right.capturedAt());
        return new Page(studyId, studyNo, type, title, tab, projectWorkspace, versions, beforeId, afterId, back, left.view(), right.view(),
                changes, corrections, "", false);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page compareSubmissions(String actor, String document, String submissionId) {
        var d = documents.document(actor, document);
        String studyId = value(d, "study_id");
        var study = documents.study(actor, studyId);
        var pair = db.queryForList("""
                SELECT a.snapshot_id current_snapshot,a.draft_revision current_revision,
                       b.snapshot_id previous_snapshot,b.draft_revision previous_revision
                FROM bda_document_review_event a
                JOIN bda_document_review_event b ON b.event_id=a.related_submit_event_id AND b.document_id=a.document_id
                WHERE a.document_id=? AND a.event_id=? AND a.action='SUBMIT' AND b.action='SUBMIT'
                  AND a.snapshot_id IS NOT NULL AND b.snapshot_id IS NOT NULL
                """, document, submissionId);
        if (!DocumentApprovalPolicy.supportsReview(d) || pair.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "비교할 검토 제출 기록이 없습니다.");
        }
        var row = pair.get(0);
        var left = baseline(actor, d, new Pin("이전 검토 제출 입력 기준", value(row, "previous_snapshot"),
                ((Number) row.get("previous_revision")).longValue(), ""));
        var right = baseline(actor, d, new Pin("선택한 검토 제출 입력 기준", value(row, "current_snapshot"),
                ((Number) row.get("current_revision")).longValue(), ""));
        var changes = left.values() == null || right.values() == null ? List.<Change>of()
                : changes(studyId, document, left, right);
        return new Page(studyId, value(study, "study_no"), value(d, "document_type"), value(d, "protocol_no"),
                "document", true, List.of(), document, document, document, left.view(), right.view(),
                changes, List.of(), "", true);
    }

    private static Map<String, Object> choice(Map<String, Map<String, Object>> choices, String id) {
        if (id.isEmpty()) return null;
        var row = choices.get(id);
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "이 과제와 문서 유형의 버전을 선택하세요.");
        return row;
    }

    private Baseline baseline(String actor, Map<String, Object> version) {
        return baseline(actor, version, null);
    }

    private Baseline baseline(String actor, Map<String, Object> version, Pin submitted) {
        String document = value(version, "document_id");
        try {
            Pin pin = submitted == null ? pin(version) : submitted;
            if (pin == null) return unavailable("현재 상태에 연결된 입력 기준 기록이 없습니다.");
            var rows = pin.snapshot().isEmpty() ? PlanEvidenceTime.rows(db, """
                    SELECT snapshot_id,draft_revision,sha256,created_at FROM bda_document_snapshot
                    WHERE document_id=? ORDER BY draft_revision DESC LIMIT 1
                    """, document) : PlanEvidenceTime.rows(db, """
                    SELECT snapshot_id,draft_revision,sha256,created_at FROM bda_document_snapshot
                    WHERE document_id=? AND snapshot_id=?
                    """, document, pin.snapshot());
            if (rows.isEmpty()) return unavailable("입력 기준 기록이 없습니다.");
            var snapshot = rows.get(0);
            long revision = ((Number) snapshot.get("draft_revision")).longValue();
            if ((pin.revision() != null && pin.revision() != revision)
                    || (!pin.sha256().isEmpty() && !pin.sha256().equals(snapshot.get("sha256")))) {
                return unavailable("연결된 입력 기준 기록을 검증할 수 없습니다.");
            }
            var input = JSON.readTree(documents.snapshotJson(actor, document, value(snapshot, "snapshot_id")));
            var saved = input.path("document");
            var template = input.path("template");
            String templateId = saved.path("template_id").asString("");
            if (!document.equals(saved.path("document_id").asString(""))
                    || !value(version, "study_id").equals(saved.path("study_id").asString(""))
                    || !value(version, "document_type").equals(saved.path("document_type").asString(""))
                    || revision != saved.path("draft_revision").asLong(-1)
                    || !templateId.equals(template.path("template_id").asString(""))) {
                return unavailable("입력 기준 기록의 문서 정보를 검증할 수 없습니다.");
            }
            var reference = input.path("mappingModel");
            JsonNode mapping = JSON.createObjectNode();
            if (reference.isObject()) {
                String body = mappings.content(reference.path("mappingSnapshotId").asString(""));
                if (!PlanSourceService.hash(body).equals(reference.path("sha256").asString(""))) {
                    return unavailable("연결된 매핑 정의 기록을 검증할 수 없습니다.");
                }
                mapping = JSON.readTree(body);
                if (!templateId.equals(mapping.path("template").path("template_id").asString(""))) {
                    return unavailable("매핑 정의 기록의 양식 정보를 검증할 수 없습니다.");
                }
            }
            var definition = new Snapshot(pin.kind(), saved.path("protocol_no").asString(""), templateLabel(template),
                    revision, PlanEvidenceTime.kst(snapshot.get("created_at")), submitted == null && newerDraft(version, revision),
                    reference.isObject(), "");
            return new Baseline(definition, DocumentVersionDiff.input(input, mapping), input.path("project"),
                    (LocalDateTime) snapshot.get("created_at"));
        } catch (EmptyResultDataAccessException | IllegalStateException | IllegalArgumentException | JacksonException invalidRecord) {
            return unavailable("저장된 비교 기준을 검증할 수 없습니다.");
        }
    }

    private Pin pin(Map<String, Object> version) {
        String document = value(version, "document_id");
        return switch (value(version, "status")) {
            case "APPROVED", "SUPERSEDED" -> {
                var rows = db.queryForList("""
                        SELECT a.*,r.draft_revision FROM bda_document_approval a
                        JOIN bda_document_review_event r ON r.event_id=a.review_event_id
                        WHERE a.document_id=? AND r.document_id=a.document_id AND r.action='SUBMIT'
                          AND r.snapshot_id=a.snapshot_id
                        """, document);
                if (rows.isEmpty()) yield null;
                var approval = rows.get(0);
                if (!Objects.equals(version.get("template_id"), approval.get("template_id"))
                        || !Objects.equals(version.get("template_sha256"), approval.get("template_sha256"))
                        || !DocumentApprovalService.storedHash(approval, version, approval.get("draft_revision"))
                                .equals(approval.get("approval_sha256"))) {
                    throw new IllegalStateException("승인 기록 무결성 검증 실패");
                }
                yield new Pin("승인 시 고정한 입력 기준", value(approval, "snapshot_id"),
                        ((Number) approval.get("draft_revision")).longValue(), value(approval, "snapshot_sha256"));
            }
            case "REVIEW" -> {
                var rows = db.queryForList("""
                        SELECT snapshot_id,draft_revision FROM bda_document_review_event
                        WHERE document_id=? AND action='SUBMIT' AND snapshot_id IS NOT NULL
                        ORDER BY draft_revision DESC,created_at_utc DESC,event_id DESC LIMIT 1
                        """, document);
                yield rows.isEmpty() ? null : new Pin("검토 요청 시 고정한 입력 기준", value(rows.get(0), "snapshot_id"),
                        ((Number) rows.get(0).get("draft_revision")).longValue(), "");
            }
            default -> new Pin("마지막 입력 기준 기록", "", null, "");
        };
    }

    private static boolean newerDraft(Map<String, Object> version, long revision) {
        return DocumentApprovalPolicy.editableDraft(version) && ((Number) version.get("draft_revision")).longValue() > revision;
    }

    private static String templateLabel(JsonNode row) {
        return row.path("form_no").asString("") + " · 양식 버전 " + row.path("template_revision").asString("");
    }

    private static Baseline unavailable(String reason) {
        return new Baseline(new Snapshot("", "", "", 0, "", false, false, reason), null, null, null);
    }

    private List<Change> changes(String study, String document, Baseline left, Baseline right) {
        var before = left.values();
        var after = right.values();
        var keys = new LinkedHashSet<>(before.keySet());
        keys.addAll(after.keySet());
        var changed = keys.stream().filter(key -> {
            var a = before.get(key);
            var b = after.get(key);
            return a == null || b == null || !a.value().equals(b.value());
        }).toList();
        if (changed.isEmpty()) return List.of();
        var events = DocumentVersionAudit.events(db, study, document, right.capturedAt());
        return changed.stream().map(key -> {
            var a = before.get(key);
            var b = after.get(key);
            var item = b == null ? a : b;
            String kind = a == null ? "추가" : b == null ? "삭제" : "변경";
            if (a != null && b != null && a.display().equals(b.display())) {
                kind = item.source() == DocumentVersionDiff.Source.RICH_TEXT ? "문안 서식 변경" : "저장 기준 변경";
            }
            return new Change(item.group(), item.label(), kind, a == null ? "" : a.display(), b == null ? "" : b.display(),
                    DocumentVersionAudit.evidence(events, a, b, right.project()));
        }).toList();
    }

    private List<Correction> corrections(String study, String type, String before, String after,
            LocalDateTime left, LocalDateTime right) {
        var result = new ArrayList<Correction>();
        LocalDateTime earliest = left == null || right == null ? null : left.isBefore(right) ? left : right;
        LocalDateTime latest = earliest == null ? null : earliest.equals(left) ? right : left;
        for (var row : history.numberCorrections(study, type)) {
            String document = value(row, "document_id");
            var at = (LocalDateTime) row.get("recorded_at");
            boolean between = earliest != null && !at.isBefore(earliest) && !at.isAfter(latest);
            if (!before.equals(document) && !after.equals(document) && !between) continue;
            var event = DocumentVersionAudit.verified(row);
            if (event != null && document.equals(event.before().path("documentId").asString(""))
                    && document.equals(event.after().path("documentId").asString(""))) {
                result.add(new Correction(DocumentVersions.label(row), event.before().path("protocolNo").asString(""),
                        event.after().path("protocolNo").asString(""), event.evidence()));
            }
        }
        return result;
    }
}

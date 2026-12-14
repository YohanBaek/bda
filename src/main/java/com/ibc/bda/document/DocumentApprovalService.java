package com.ibc.bda.document;

import com.ibc.bda.foundation.FoundationService;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * G4-a: review request, rejection and approval of one document version, using the existing status column
 * (DRAFT -> REVIEW -> APPROVED, rejection REVIEW -> DRAFT). Approval freezes the snapshot taken at review request with
 * the template, compiled mapping, field catalog revisions, project revision and the rendered DOCX hash (V51). The
 * approved DOCX itself is not stored (storage location undecided). Official carry-over to reports is not part of G4-a.
 */
@Service
public class DocumentApprovalService {
    private static final JsonMapper JSON = JsonMapper.builder().enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    private final JdbcTemplate db;
    private final DocumentService documents;
    private final TemplateMappingReviewService reviews;
    private final DocxInspector inspector;
    private final AutomationAudit audit;
    private final FoundationService foundation;
    private final ApprovalReadiness readiness;

    public DocumentApprovalService(JdbcTemplate db, DocumentService documents, TemplateMappingReviewService reviews, DocxInspector inspector,
            FoundationService foundation, ApprovalReadiness readiness) {
        this.db = db;
        this.documents = documents;
        this.reviews = reviews;
        this.inspector = inspector;
        this.audit = new AutomationAudit(db);
        this.foundation = foundation;
        this.readiness = readiness;
    }

    /** What the writing screen shows: state, who may act, the approval record and the review history. */
    public record Status(String status, boolean canSubmit, boolean canDecide, String decideMessage, Map<String, Object> approval,
            List<Map<String, Object>> events) { }

    public Status status(String actor, String document) {
        var d = documents.document(actor, document);
        String status = str(d.get("status"));
        boolean writer = allowed(actor, "WRITE");
        String message = "";
        boolean decide = false;
        if (status.equals("REVIEW")) {
            try { approver(actor, d); decide = true; } catch (ResponseStatusException e) { message = e.getReason(); }
        }
        var approvals = db.queryForList("SELECT * FROM bda_document_approval WHERE document_id=?", document);
        var events = db.queryForList("SELECT action,from_status,to_status,draft_revision,actor,reason,created_at_utc FROM bda_document_review_event WHERE document_id=? ORDER BY created_at_utc,event_id", document);
        Map<String, Object> approval = approvals.isEmpty() ? Map.of() : new TreeMap<>(approvals.get(0));
        if (!approval.isEmpty()) approval.put("hashVerified", hash(approvals.get(0)).equals(approvals.get(0).get("approval_sha256")));
        return new Status(status, writer && status.equals("DRAFT"), decide, message, approval, events);
    }

    /** DRAFT -> REVIEW. Freezes the draft as it is reviewed; refuses while any value is unresolved. */
    @Transactional
    public String submit(String actor, String document, long revision) {
        foundation.require(actor, "studies", "WRITE");
        var d = lock(actor, document);
        if (!"DRAFT".equals(d.get("status"))) fail(HttpStatus.CONFLICT, "DOCUMENT_NOT_DRAFT", "초안 상태의 문서만 검토 요청할 수 있습니다.");
        if (((Number) d.get("draft_revision")).longValue() != revision) fail(HttpStatus.CONFLICT, "DOCUMENT_REVISION_CONFLICT", "다른 변경이 반영되었습니다. 새로고침 후 다시 시도하세요.");
        project(d);
        String template = str(d.get("template_id"));
        var compiled = reviews.latestForDocument(template);
        String compileId = str(compiled.manifest().get("compileId"));
        String snapshot = documents.snapshot(actor, document, revision, "검토 요청 시점 입력 스냅샷");
        requireComplete(render(actor, document, compiled, snapshot), "검토 요청");
        changed(db.update("UPDATE bda_study_document SET status='REVIEW' WHERE document_id=? AND status='DRAFT' AND draft_revision=?", document, revision));
        String event = event(document, "SUBMIT", "DRAFT", "REVIEW", revision, snapshot, compileId, actor, "");
        audit.recordEntity(actor, "DOCUMENT_REVIEW_SUBMIT", "STUDY_DOCUMENT", document, str(d.get("study_id")), Map.of("status", "DRAFT"),
                Map.of("status", "REVIEW", "draftRevision", revision, "snapshotId", snapshot, "compileId", compileId, "reviewEventId", event), "검토 요청");
        return event;
    }

    /** REVIEW -> DRAFT with a reason; the draft revision advances so the next review is a new revision. */
    @Transactional
    public String reject(String actor, String document, String reason) {
        foundation.require(actor, "studies", "WRITE");
        var d = lock(actor, document);
        if (!"REVIEW".equals(d.get("status"))) fail(HttpStatus.CONFLICT, "DOCUMENT_NOT_IN_REVIEW", "검토 중인 문서만 반려할 수 있습니다.");
        String text = reason == null ? "" : reason.strip();
        if (text.isEmpty()) fail(HttpStatus.BAD_REQUEST, "REJECT_REASON_REQUIRED", "반려 사유를 입력하세요.");
        if (text.length() > DocumentApprovalPolicy.REASON_MAX) fail(HttpStatus.BAD_REQUEST, "REJECT_REASON_TOO_LONG", "반려 사유는 " + DocumentApprovalPolicy.REASON_MAX + "자 이내로 입력하세요.");
        String assignment = approver(actor, d);
        long revision = ((Number) d.get("draft_revision")).longValue();
        changed(db.update("UPDATE bda_study_document SET status='DRAFT',draft_revision=draft_revision+1 WHERE document_id=? AND status='REVIEW'", document));
        String event = event(document, "REJECT", "REVIEW", "DRAFT", revision, null, null, actor, text);
        audit.recordEntity(actor, "DOCUMENT_REVIEW_REJECT", "STUDY_DOCUMENT", document, str(d.get("study_id")), Map.of("status", "REVIEW", "draftRevision", revision),
                Map.of("status", "DRAFT", "draftRevision", revision + 1, "reviewEventId", event, "approverAssignmentId", assignment), text);
        return event;
    }

    /** REVIEW -> APPROVED. Record, history, audit and status change commit together or not at all. */
    @Transactional
    public String approve(String actor, String document) {
        foundation.require(actor, "studies", "WRITE");
        var d = lock(actor, document);
        if (!"REVIEW".equals(d.get("status"))) fail(HttpStatus.CONFLICT, "DOCUMENT_NOT_IN_REVIEW", "검토 중인 문서만 승인할 수 있습니다.");
        String assignment = approver(actor, d);
        var submits = db.queryForList("SELECT * FROM bda_document_review_event WHERE document_id=? AND action='SUBMIT' AND draft_revision=? ORDER BY created_at_utc DESC,event_id DESC",
                document, d.get("draft_revision"));
        if (submits.isEmpty()) fail(HttpStatus.CONFLICT, "REVIEW_REQUEST_MISSING", "검토 요청 기록이 없습니다.");
        var submit = submits.get(0);
        String template = str(d.get("template_id")), snapshot = str(submit.get("snapshot_id")), compileId = str(submit.get("compile_id"));
        var compiled = reviews.compiledForDocument(template, compileId);
        var rendered = render(actor, document, compiled, snapshot);
        requireComplete(rendered, "승인");
        String projectId = project(d);
        var project = db.queryForMap("SELECT p.row_revision,r.sha256 FROM bda_project p JOIN bda_project_revision r ON r.project_id=p.project_id AND r.revision_no=p.row_revision WHERE p.project_id=?", projectId);
        var row = new LinkedHashMap<String, Object>();
        row.put("approval_id", UUID.randomUUID().toString());
        row.put("document_id", document);
        row.put("document_type", d.get("document_type"));
        row.put("protocol_no", d.get("protocol_no"));
        row.put("version_no", d.get("version_no"));
        row.put("draft_revision", d.get("draft_revision"));
        row.put("review_event_id", submit.get("event_id"));
        row.put("snapshot_id", snapshot);
        row.put("snapshot_sha256", db.queryForObject("SELECT sha256 FROM bda_document_snapshot WHERE snapshot_id=?", String.class, snapshot));
        row.put("template_id", template);
        row.put("template_sha256", db.queryForObject("SELECT sha256 FROM bda_document_template WHERE template_id=?", String.class, template));
        row.put("compile_id", compileId);
        row.put("manifest_sha256", db.queryForObject("SELECT manifest_hash FROM bda_word_program_compile WHERE compile_id=?", String.class, compileId));
        row.put("field_catalog_revision_ids", String.join(",", new TreeSet<>(db.queryForList(
                "SELECT DISTINCT catalog_revision_id FROM bda_template_binding_group WHERE template_id=? AND catalog_revision_id IS NOT NULL", String.class, template))));
        row.put("project_id", projectId);
        row.put("project_revision_no", project.get("row_revision"));
        row.put("project_snapshot_sha256", project.get("sha256"));
        row.put("output_docx_sha256", DocxInspector.hash(rendered.content()));
        row.put("policy_json", DocumentApprovalPolicy.policyJson());
        row.put("approved_by", actor);
        row.put("approver_assignment_id", assignment);
        row.put("approved_at_utc", DateTimeFormatter.ISO_INSTANT.format(Instant.now().truncatedTo(ChronoUnit.SECONDS)));
        for (var e : row.entrySet()) if (e.getValue() == null || e.getValue().toString().isBlank()) fail(HttpStatus.CONFLICT, "APPROVAL_SOURCE_MISSING", "승인 기록 항목이 비어 있습니다: " + e.getKey());
        String approvalHash = hash(row);
        db.update("INSERT INTO bda_document_approval(approval_id,document_id,review_event_id,snapshot_id,snapshot_sha256,template_id,template_sha256,compile_id,manifest_sha256,"
                        + "field_catalog_revision_ids,project_id,project_revision_no,project_snapshot_sha256,output_docx_sha256,policy_json,approved_by,approver_assignment_id,approved_at_utc,approval_sha256)"
                        + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                row.get("approval_id"), document, row.get("review_event_id"), snapshot, row.get("snapshot_sha256"), template, row.get("template_sha256"), compileId,
                row.get("manifest_sha256"), row.get("field_catalog_revision_ids"), projectId, row.get("project_revision_no"), row.get("project_snapshot_sha256"),
                row.get("output_docx_sha256"), row.get("policy_json"), actor, assignment, row.get("approved_at_utc"), approvalHash);
        changed(db.update("UPDATE bda_study_document SET status='APPROVED' WHERE document_id=? AND status='REVIEW'", document));
        long revision = ((Number) d.get("draft_revision")).longValue();
        event(document, "APPROVE", "REVIEW", "APPROVED", revision, snapshot, compileId, actor, "");
        audit.recordEntity(actor, "DOCUMENT_APPROVE", "STUDY_DOCUMENT", document, str(d.get("study_id")), Map.of("status", "REVIEW"),
                Map.of("status", "APPROVED", "approvalId", row.get("approval_id"), "approvalSha256", approvalHash, "outputDocxSha256", row.get("output_docx_sha256"),
                        "approverAssignmentId", assignment), "문서 승인");
        supersedePrevious(actor, d, revision);
        return str(row.get("approval_id"));
    }

    /** The newly approved version replaces an earlier approved version of the same document. */
    private void supersedePrevious(String actor, Map<String, Object> d, long revision) {
        Object previous = d.get("previous_document_id");
        if (previous == null) return;
        if (db.update("UPDATE bda_study_document SET status='SUPERSEDED' WHERE document_id=? AND status='APPROVED'", previous) == 1) {
            var old = db.queryForMap("SELECT draft_revision FROM bda_study_document WHERE document_id=?", previous);
            event(str(previous), "SUPERSEDE", "APPROVED", "SUPERSEDED", ((Number) old.get("draft_revision")).longValue(), null, null, actor, "새 버전 승인: " + d.get("document_id"));
            audit.recordEntity(actor, "DOCUMENT_SUPERSEDE", "STUDY_DOCUMENT", str(previous), str(d.get("study_id")), Map.of("status", "APPROVED"),
                    Map.of("status", "SUPERSEDED", "replacedBy", d.get("document_id")), "새 버전 승인");
        }
    }

    /**
     * The approval hash: fixed keys in a fixed order, one "key=value" line each (design §8). Works on the stored
     * approval row too, so the record can be re-verified.
     */
    String hash(Map<String, Object> row) {
        var doc = db.queryForMap("SELECT document_type,protocol_no,version_no FROM bda_study_document WHERE document_id=?", row.get("document_id"));
        var draft = row.containsKey("draft_revision") ? row.get("draft_revision")
                : db.queryForObject("SELECT draft_revision FROM bda_document_review_event WHERE event_id=?", Long.class, row.get("review_event_id"));
        var lines = new ArrayList<String>();
        lines.add("hash_version=" + DocumentApprovalPolicy.HASH_VERSION);
        lines.add("approval_id=" + row.get("approval_id"));
        lines.add("document_id=" + row.get("document_id"));
        lines.add("document_type=" + doc.get("document_type"));
        lines.add("protocol_no=" + doc.get("protocol_no"));
        lines.add("version_no=" + doc.get("version_no"));
        lines.add("draft_revision=" + draft);
        for (String key : List.of("snapshot_id", "snapshot_sha256", "template_id", "template_sha256", "compile_id", "manifest_sha256", "field_catalog_revision_ids",
                "project_id", "project_revision_no", "project_snapshot_sha256", "output_docx_sha256")) lines.add(key + "=" + row.get(key));
        lines.add("policy_json_sha256=" + DocxInspector.hash(str(row.get("policy_json")).getBytes(StandardCharsets.UTF_8)));
        for (String key : List.of("approved_by", "approver_assignment_id", "approved_at_utc")) lines.add(key + "=" + row.get(key));
        return DocxInspector.hash(String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Approver rule (design §5.3): an active, in-date ANALYSIS_DIRECTOR assignment on the document's project, an active
     * account, and not the author or the last saver. Returns the qualifying assignment id.
     */
    String approver(String actor, Map<String, Object> d) {
        String project = project(d);
        LocalDate today = LocalDate.now();
        String eligible = "FROM bda_project_user_assignment a JOIN system_codes c ON c.code_id=a.role_code_id JOIN users u ON u.user_id=a.user_id"
                + " WHERE a.project_id=? AND c.group_code=? AND c.code_value=? AND a.is_active=TRUE"
                + " AND (a.effective_from IS NULL OR a.effective_from<=?) AND (a.effective_to IS NULL OR a.effective_to>=?) AND u.is_active=TRUE AND u.is_resigned=FALSE";
        var all = db.queryForList("SELECT a.user_id,a.assignment_id " + eligible + " ORDER BY a.assignment_id", project, DocumentApprovalPolicy.ROLE_GROUP,
                DocumentApprovalPolicy.APPROVER_ROLE, today, today);
        if (all.isEmpty()) fail(HttpStatus.UNPROCESSABLE_ENTITY, "APPROVER_NOT_ASSIGNED", "이 과제에 분석책임자가 지정되어 있지 않습니다. 과제 담당자에서 분석책임자를 먼저 지정하세요.");
        var mine = all.stream().filter(r -> actor.equals(r.get("user_id"))).toList();
        if (mine.isEmpty()) fail(HttpStatus.FORBIDDEN, "APPROVER_ROLE_REQUIRED", "이 과제의 분석책임자만 승인·반려할 수 있습니다.");
        if (!DocumentApprovalPolicy.SELF_APPROVAL_ALLOWED && authors(d).contains(actor))
            fail(HttpStatus.FORBIDDEN, "SELF_APPROVAL_FORBIDDEN", "문서 작성자나 마지막 저장자는 승인·반려할 수 없습니다. 다른 분석책임자가 처리해야 합니다.");
        return str(mine.get(0).get("assignment_id"));
    }

    /** The author and every actor of the latest draft edit (ties at the same timestamp all count). */
    Set<String> authors(Map<String, Object> d) {
        var result = new TreeSet<String>();
        result.add(str(d.get("created_by")));
        Object latest = null;
        for (var e : db.queryForList("SELECT actor_id,action,recorded_at FROM ba_audit_events WHERE target_id=? ORDER BY recorded_at DESC", d.get("document_id"))) {
            if (DocumentApprovalPolicy.NON_EDIT_ACTIONS.contains(str(e.get("action")))) continue;
            if (latest == null) latest = e.get("recorded_at");
            if (!Objects.equals(latest, e.get("recorded_at"))) break;
            result.add(str(e.get("actor_id")));
        }
        return result;
    }

    private TemplateV071WordRenderer.Rendered render(String actor, String document, TemplateMappingReviewService.CompiledCopy compiled, String snapshot) {
        var input = parse(documents.snapshotJson(actor, document, snapshot));
        var model = parse(documents.mappingSnapshotJson(actor, document, snapshot));
        try {
            return new TemplateV071WordRenderer(inspector).render(compiled.content(), compiled.manifest(), input, model);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private void requireComplete(TemplateV071WordRenderer.Rendered rendered, String step) {
        var open = readiness.unresolved(rendered);
        if (!open.isEmpty()) fail(HttpStatus.UNPROCESSABLE_ENTITY, "DOCUMENT_INPUT_INCOMPLETE",
                step + " 전에 입력이 끝나지 않은 항목 " + open.size() + "개를 채우세요: " + String.join(", ", open.subList(0, Math.min(10, open.size()))) + (open.size() > 10 ? " …" : ""));
    }

    private Map<String, Object> lock(String actor, String document) {
        var d = documents.document(actor, document);
        db.queryForList("SELECT document_id FROM bda_study_document WHERE document_id=? FOR UPDATE", document);
        return documents.document(actor, document);
    }

    private String project(Map<String, Object> d) {
        var ids = db.queryForList("SELECT project17_id FROM bda_study WHERE study_id=? AND project17_id IS NOT NULL", String.class, d.get("study_id"));
        if (ids.isEmpty()) fail(HttpStatus.UNPROCESSABLE_ENTITY, "APPROVAL_PROJECT_REQUIRED", "과제(Project)에 연결된 문서만 승인할 수 있습니다.");
        return ids.get(0);
    }

    private String event(String document, String action, String from, String to, long revision, String snapshot, String compile, String actor, String reason) {
        String id = UUID.randomUUID().toString();
        db.update("INSERT INTO bda_document_review_event(event_id,document_id,action,from_status,to_status,draft_revision,snapshot_id,compile_id,actor,reason) VALUES(?,?,?,?,?,?,?,?,?,?)",
                id, document, action, from, to, revision, snapshot, compile, actor, reason);
        return id;
    }

    private boolean allowed(String actor, String action) {
        try { foundation.require(actor, "studies", action); return true; } catch (ResponseStatusException e) { return false; }
    }

    private static void changed(int count) { if (count != 1) fail(HttpStatus.CONFLICT, "DOCUMENT_REVISION_CONFLICT", "다른 변경이 반영되었습니다. 새로고침 후 다시 시도하세요."); }

    private static void fail(HttpStatus status, String code, String message) { throw new ResponseStatusException(status, code + ": " + message); }

    private static String str(Object value) { return value == null ? "" : value.toString(); }

    private static Map<String, Object> parse(String body) {
        return JSON.readValue(body, new tools.jackson.core.type.TypeReference<Map<String, Object>>() { });
    }
}

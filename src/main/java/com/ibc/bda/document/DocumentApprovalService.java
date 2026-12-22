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
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Internal MVP review with separately captured submissions and an immutable approval artifact.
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
    private final TemplateDraftUsePolicy templateUse;

    public DocumentApprovalService(JdbcTemplate db, DocumentService documents, TemplateMappingReviewService reviews, DocxInspector inspector,
            FoundationService foundation, ApprovalReadiness readiness,TemplateDraftUsePolicy templateUse) {
        this.templateUse=templateUse;
        this.db = db;
        this.documents = documents;
        this.reviews = reviews;
        this.inspector = inspector;
        this.audit = new AutomationAudit(db);
        this.foundation = foundation;
        this.readiness = readiness;
    }

    /** What the writing screen shows: state, who may act, the approval record and the review history. */
    public record Status(String status, boolean canSubmit, boolean canResubmit, boolean canDecide,
            boolean canWithdraw, boolean stale, String submissionId, Long submittedRevision,
            String decideMessage, Map<String, Object> approval, List<Map<String, Object>> events) { }

    private record Submission(String id, long revision, String snapshot, String compile, String actor) {}

    public record ArchivedDocx(String filename, byte[] content) {}

    public Status status(String actor, String document) {
        var d = documents.document(actor, document);
        String status = str(d.get("status"));
        boolean writer = allowed(actor, "WRITE");
        String message = "";
        boolean decide = false;
        boolean draft = "DRAFT".equals(status);
        boolean reviewing = "REVIEW".equals(status) && DocumentApprovalPolicy.supportsReview(d);
        Submission submit = reviewing ? latestSubmission(document) : null;
        boolean eligible = writer && DocumentApprovalPolicy.supportsReview(d);
        if (eligible && (draft || reviewing)) {
            try { templateUse.requireReview(actor, document, documents); }
            catch (ResponseStatusException e) { message = e.getReason(); eligible = false; }
        }
        if (reviewing && writer) {
            try { approver(actor, d); decide = true; } catch (ResponseStatusException e) { message = e.getReason(); }
        }
        if (reviewing && submit == null) message = "검토 요청 기록을 확인할 수 없습니다.";
        var approvals = db.queryForList("SELECT * FROM bda_document_approval WHERE document_id=?", document);
        var events = db.queryForList("""
                SELECT event_id,action,from_status,to_status,draft_revision,snapshot_id,actor,reason,created_at_utc,related_submit_event_id
                FROM bda_document_review_event WHERE document_id=? ORDER BY created_at_utc,draft_revision,event_id
                """, document);
        Map<String, Object> approval = approvals.isEmpty() ? Map.of() : new TreeMap<>(approvals.get(0));
        if (!approval.isEmpty()) approval.put("hashVerified", hash(approvals.get(0)).equals(approvals.get(0).get("approval_sha256")));
        return new Status(status, eligible && draft, eligible && submit != null, decide,
                writer && submit != null && mayWithdraw(actor, d, submit),
                submit != null && submit.revision() != revision(d), submit == null ? "" : submit.id(),
                submit == null ? null : submit.revision(), message, approval, events);
    }

    /** DRAFT -> REVIEW. Freezes the draft as it is reviewed; refuses while any value is unresolved. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String submit(String actor, String document, long revision) {
        return submit(actor, document, revision, null, "");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String resubmit(String actor, String document, long revision, String submissionId, String reason) {
        return submit(actor, document, revision, submissionId, reviewReason(reason, "재제출"));
    }

    private String submit(String actor, String document, long revision, String expected, String reason) {
        boolean resubmitting = expected != null;
        String from = resubmitting ? "REVIEW" : "DRAFT";
        var d = reviewWrite(actor, document, from);
        if (revision(d) != revision) conflict();
        Submission previous = resubmitting ? submission(document, expected) : latestSubmission(document);
        if (resubmitting && previous.revision() >= revision) {
            fail(HttpStatus.CONFLICT, "REVIEW_REVISION_UNCHANGED", "변경된 작업본을 저장한 후 재제출하세요.");
        }
        templateUse.requireReview(actor,document,documents);
        project(d);
        String template = str(d.get("template_id"));
        String label = resubmitting ? "재제출" : "검토 요청";
        String snapshot = documents.snapshot(actor, document, revision, label + " 시점 입력 기준");
        var compiled = reviews.latestForReview(template);
        String compileId = str(compiled.manifest().get("compileId"));
        requireComplete(render(actor, document, compiled, snapshot,
                parse(documents.snapshotJson(actor, document, snapshot))), label);
        if (!resubmitting) {
            changed(db.update("UPDATE bda_study_document SET status='REVIEW' WHERE document_id=? AND status='DRAFT' AND draft_revision=?", document, revision));
        }
        String previousId = previous == null ? null : previous.id();
        String event = event(document, "SUBMIT", from, "REVIEW", revision, snapshot, compileId, actor, reason, previousId);
        audit.recordEntity(actor, resubmitting ? "DOCUMENT_REVIEW_RESUBMIT" : "DOCUMENT_REVIEW_SUBMIT",
                "STUDY_DOCUMENT", document, str(d.get("study_id")),
                Map.of("status", from, "previousSubmitEventId", str(previousId)),
                Map.of("status", "REVIEW", "draftRevision", revision, "snapshotId", snapshot,
                        "compileId", compileId, "reviewEventId", event, "reviewReason", reason),
                resubmitting ? auditReason(reason) : label);
        return event;
    }

    /** REVIEW -> DRAFT with a reason; the draft revision advances so the next review is a new revision. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String reject(String actor, String document, String reason) {
        return reject(actor, document, null, reason);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String reject(String actor, String document, String expected, String reason) {
        var d = reviewWrite(actor, document, "REVIEW");
        String text = reason == null ? "" : reason.strip();
        if (text.isEmpty()) fail(HttpStatus.BAD_REQUEST, "REJECT_REASON_REQUIRED", "반려 사유를 입력하세요.");
        if (text.length() > DocumentApprovalPolicy.REASON_MAX) fail(HttpStatus.BAD_REQUEST, "REJECT_REASON_TOO_LONG", "반려 사유는 " + DocumentApprovalPolicy.REASON_MAX + "자 이내로 입력하세요.");
        String assignment = approver(actor, d);
        return returnToDraft(actor, document, d, submission(document, expected), "REJECT", text, assignment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String withdraw(String actor, String document, String expected, String reason) {
        var d = reviewWrite(actor, document, "REVIEW");
        var submit = submission(document, expected);
        if (!mayWithdraw(actor, d, submit)) {
            fail(HttpStatus.FORBIDDEN, "REVIEW_WITHDRAW_FORBIDDEN", "문서 등록자 또는 검토 요청자만 회수할 수 있습니다.");
        }
        return returnToDraft(actor, document, d, submit, "WITHDRAW", reviewReason(reason, "회수"), "");
    }

    private String returnToDraft(String actor, String document, Map<String, Object> d, Submission submit,
            String action, String reason, String assignment) {
        long revision = revision(d);
        changed(db.update("""
                UPDATE bda_study_document SET status='DRAFT',draft_revision=draft_revision+1
                WHERE document_id=? AND status='REVIEW' AND draft_revision=?
                """, document, revision));
        String event = event(document, action, "REVIEW", "DRAFT", revision, null, null, actor, reason, submit.id());
        audit.recordEntity(actor, "DOCUMENT_REVIEW_" + action, "STUDY_DOCUMENT", document, str(d.get("study_id")),
                Map.of("status", "REVIEW", "draftRevision", revision, "submitEventId", submit.id()),
                Map.of("status", "DRAFT", "draftRevision", revision + 1, "reviewEventId", event,
                        "approverAssignmentId", assignment, "reviewReason", reason), auditReason(reason));
        return event;
    }

    /** REVIEW -> APPROVED. Record, history, audit and status change commit together or not at all. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String approve(String actor, String document) {
        return approve(actor, document, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String approve(String actor, String document, String expected) {
        var d = reviewWrite(actor, document, "REVIEW");
        templateUse.requireReview(actor,document,documents);
        String assignment = approver(actor, d);
        var submit = submission(document, expected);
        long revision = revision(d);
        if (submit.revision() != revision) staleReview();
        String template = str(d.get("template_id")), snapshot = submit.snapshot(), compileId = submit.compile();
        var compiled = reviews.compiledForReview(template, compileId);
        var input = parse(documents.snapshotJson(actor, document, snapshot));
        // Render the approval state without rewriting the submitted document metadata.
        var outputMetadata = new LinkedHashMap<>(FrozenWordValues.map(input.get("document")));
        outputMetadata.put("status", "APPROVED");
        var outputInput = new LinkedHashMap<>(input);
        outputInput.put("document", outputMetadata);
        var rendered = render(actor, document, compiled, snapshot, outputInput);
        requireComplete(rendered, "승인");
        String projectId = project(d);
        var project = FrozenWordValues.map(input.get("project"));
        if (!projectId.equals(project.get("projectId")) || !(project.get("row_revision") instanceof Number)) {
            fail(HttpStatus.CONFLICT, "APPROVAL_SOURCE_MISSING", "제출본의 과제 개정을 확인하세요.");
        }
        String projectHash = db.queryForObject("SELECT sha256 FROM bda_project_revision WHERE project_id=? AND revision_no=?",
                String.class, projectId, project.get("row_revision"));
        var row = new LinkedHashMap<String, Object>();
        row.put("approval_id", UUID.randomUUID().toString());
        row.put("document_id", document);
        row.put("document_type", d.get("document_type"));
        row.put("protocol_no", d.get("protocol_no"));
        row.put("version_no", d.get("version_no"));
        row.put("draft_revision", d.get("draft_revision"));
        row.put("review_event_id", submit.id());
        row.put("snapshot_id", snapshot);
        row.put("snapshot_sha256", db.queryForObject("SELECT sha256 FROM bda_document_snapshot WHERE snapshot_id=?", String.class, snapshot));
        row.put("template_id", template);
        row.put("template_sha256", db.queryForObject("SELECT sha256 FROM bda_document_template WHERE template_id=?", String.class, template));
        row.put("compile_id", compileId);
        row.put("manifest_sha256", db.queryForObject("SELECT manifest_hash FROM bda_word_program_compile WHERE compile_id=?", String.class, compileId));
        row.put("field_catalog_revision_ids", String.join(",", new TreeSet<>(FrozenWordValues.rows(compiled.manifest(), "bindings")
                .stream().map(binding -> str(binding.get("catalogRevisionId"))).filter(id -> !id.isBlank()).toList())));
        row.put("project_id", projectId);
        row.put("project_revision_no", project.get("row_revision"));
        row.put("project_snapshot_sha256", projectHash);
        byte[] bytes = rendered.content();
        String docxHash = DocxInspector.hash(bytes);
        row.put("output_docx_sha256", docxHash);
        row.put("policy_json", DocumentApprovalPolicy.policyJson());
        row.put("approved_by", actor);
        row.put("approver_assignment_id", assignment);
        row.put("approved_at_utc", DateTimeFormatter.ISO_INSTANT.format(Instant.now().truncatedTo(ChronoUnit.SECONDS)));
        for (var e : row.entrySet()) if (e.getValue() == null || e.getValue().toString().isBlank()) fail(HttpStatus.CONFLICT, "APPROVAL_SOURCE_MISSING", "승인 기록 항목이 비어 있습니다: " + e.getKey());
        String approvalHash = hash(row);
        String object = FoundationService.id();
        db.update("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES(?,?,?,?)",
                object, bytes, docxHash, bytes.length);
        db.update("INSERT INTO bda_document_approval(approval_id,document_id,review_event_id,snapshot_id,snapshot_sha256,template_id,template_sha256,compile_id,manifest_sha256,"
                        + "field_catalog_revision_ids,project_id,project_revision_no,project_snapshot_sha256,output_docx_sha256,policy_json,approved_by,approver_assignment_id,approved_at_utc,approval_sha256,output_storage_object_id)"
                        + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                row.get("approval_id"), document, row.get("review_event_id"), snapshot, row.get("snapshot_sha256"), template, row.get("template_sha256"), compileId,
                row.get("manifest_sha256"), row.get("field_catalog_revision_ids"), projectId, row.get("project_revision_no"), row.get("project_snapshot_sha256"),
                docxHash, row.get("policy_json"), actor, assignment, row.get("approved_at_utc"), approvalHash, object);
        changed(db.update("UPDATE bda_study_document SET status='APPROVED' WHERE document_id=? AND status='REVIEW' AND draft_revision=?", document, revision));
        event(document, "APPROVE", "REVIEW", "APPROVED", revision, snapshot, compileId, actor, "", submit.id());
        audit.recordEntity(actor, "DOCUMENT_APPROVE", "STUDY_DOCUMENT", document, str(d.get("study_id")), Map.of("status", "REVIEW"),
                Map.of("status", "APPROVED", "approvalId", row.get("approval_id"), "approvalSha256", approvalHash, "outputDocxSha256", row.get("output_docx_sha256"),
                        "approverAssignmentId", assignment, "outputStorageObjectId", object), "문서 승인");
        supersedePrevious(actor, d);
        return str(row.get("approval_id"));
    }

    /** The newly approved version replaces an earlier approved version of the same document. */
    private void supersedePrevious(String actor, Map<String, Object> d) {
        Object previous = d.get("previous_document_id");
        if (previous == null) return;
        if (db.update("UPDATE bda_study_document SET status='SUPERSEDED' WHERE document_id=? AND status='APPROVED'", previous) == 1) {
            var old = db.queryForMap("SELECT draft_revision FROM bda_study_document WHERE document_id=?", previous);
            event(str(previous), "SUPERSEDE", "APPROVED", "SUPERSEDED", revision(old),
                    null, null, actor, "새 버전 승인 " + d.get("document_id"), null);
            audit.recordEntity(actor, "DOCUMENT_SUPERSEDE", "STUDY_DOCUMENT", str(previous), str(d.get("study_id")), Map.of("status", "APPROVED"),
                    Map.of("status", "SUPERSEDED", "replacedBy", d.get("document_id")), "새 버전 승인");
        }
    }

    @Transactional
    public ArchivedDocx download(String actor, String document) {
        var d = documents.document(actor, document);
        if (!Set.of("APPROVED", "SUPERSEDED").contains(str(d.get("status")))) {
            fail(HttpStatus.NOT_FOUND, "APPROVED_DOCX_MISSING", "보관된 승인 DOCX가 없습니다.");
        }
        var files = db.queryForList("""
                SELECT a.*,s.content,s.sha256 storage_sha256,s.byte_size
                FROM bda_document_approval a JOIN bda_storage_object s ON s.object_id=a.output_storage_object_id
                WHERE a.document_id=?
                """, document);
        if (files.isEmpty()) fail(HttpStatus.NOT_FOUND, "APPROVED_DOCX_MISSING", "보관된 승인 DOCX가 없습니다.");
        var file = files.get(0);
        byte[] content = (byte[]) file.get("content");
        String sha256 = str(file.get("output_docx_sha256"));
        if (!hash(file).equals(file.get("approval_sha256")) || !sha256.equals(file.get("storage_sha256"))
                || content.length != ((Number) file.get("byte_size")).longValue() || !sha256.equals(DocxInspector.hash(content))) {
            fail(HttpStatus.CONFLICT, "APPROVED_DOCX_INTEGRITY", "보관된 승인 DOCX의 무결성을 확인할 수 없습니다.");
        }
        foundation.audit(actor, "APPROVED_DOCX_DOWNLOAD", "STUDY_DOCUMENT", document,
                "승인 ID " + file.get("approval_id") + " · SHA-256 " + sha256, "승인 DOCX 다운로드");
        String number = str(d.get("protocol_no")).replaceAll("[^\\p{L}\\p{N}._-]", "_");
        return new ArchivedDocx(number + "_v" + DocumentVersions.label(d) + "_APPROVED.docx", content);
    }

    /**
     * The approval hash: fixed keys in a fixed order, one "key=value" line each (design §8). Works on the stored
     * approval row too, so the record can be re-verified.
     */
    String hash(Map<String, Object> row) {return storedHash(db,row);}

    public static String storedHash(org.springframework.jdbc.core.JdbcTemplate db,Map<String,Object> row) {
        var doc = db.queryForMap("SELECT document_type,protocol_no,version_no FROM bda_study_document WHERE document_id=?", row.get("document_id"));
        var draft = row.containsKey("draft_revision") ? row.get("draft_revision")
                : db.queryForObject("SELECT draft_revision FROM bda_document_review_event WHERE event_id=?", Long.class, row.get("review_event_id"));
        return storedHash(row,doc,draft);
    }

    /** Same canonical hash for batch readers which already fetched the immutable approval and review revision. */
    static String storedHash(Map<String,Object> row,Map<String,Object> doc,Object draft) {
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
        for (var e : db.queryForList("SELECT e.actor_id,e.action,e.recorded_at FROM ba_audit_events e WHERE "
                + DocumentApprovalPolicy.draftSaveScope("e", "?", "?") + " ORDER BY e.recorded_at DESC",
                d.get("document_id"), d.get("study_id"), d.get("document_id"))) {
            if (DocumentApprovalPolicy.NON_EDIT_ACTIONS.contains(str(e.get("action")))) continue;
            if (latest == null) latest = e.get("recorded_at");
            if (!Objects.equals(latest, e.get("recorded_at"))) break;
            result.add(str(e.get("actor_id")));
        }
        return result;
    }

    private TemplateV071WordRenderer.Rendered render(String actor, String document, TemplateMappingReviewService.CompiledCopy compiled,
            String snapshot, Map<String, Object> input) {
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

    private Map<String, Object> reviewWrite(String actor, String document, String status) {
        foundation.require(actor, "studies", "WRITE");
        var d = documents.document(actor, document);
        db.queryForList("SELECT study_id FROM bda_study WHERE study_id=? FOR UPDATE", d.get("study_id"));
        db.queryForList("SELECT document_id FROM bda_study_document WHERE document_id=? FOR UPDATE", document);
        d = documents.document(actor, document);
        if (!DocumentApprovalPolicy.supportsReview(d)) {
            fail(HttpStatus.UNPROCESSABLE_ENTITY, "REVIEW_DOCUMENT_TYPE", "분석법밸리데이션 계획서에서 검토·승인을 처리하세요.");
        }
        if (!status.equals(d.get("status"))) {
            if ("DRAFT".equals(status)) fail(HttpStatus.CONFLICT, "DOCUMENT_NOT_DRAFT", "초안 상태에서 검토를 요청하세요.");
            fail(HttpStatus.CONFLICT, "DOCUMENT_NOT_IN_REVIEW", "현재 검토 중인 계획서를 선택하세요.");
        }
        return d;
    }

    private Submission latestSubmission(String document) {
        var rows = db.queryForList("""
                SELECT event_id,draft_revision,snapshot_id,compile_id,actor
                FROM bda_document_review_event WHERE document_id=? AND action='SUBMIT'
                ORDER BY draft_revision DESC,created_at_utc DESC,event_id DESC LIMIT 1
                """, document);
        if (rows.isEmpty()) return null;
        var row = rows.get(0);
        if (row.get("snapshot_id") == null || row.get("compile_id") == null) return null;
        return new Submission(str(row.get("event_id")), revision(row), str(row.get("snapshot_id")),
                str(row.get("compile_id")), str(row.get("actor")));
    }

    private Submission submission(String document, String expected) {
        var current = latestSubmission(document);
        if (current == null) fail(HttpStatus.CONFLICT, "REVIEW_REQUEST_MISSING", "검토 요청 기록이 없습니다.");
        if (expected != null && !current.id().equals(expected)) staleReview();
        return current;
    }

    private static boolean mayWithdraw(String actor, Map<String, Object> document, Submission submit) {
        return actor.equals(document.get("created_by")) || actor.equals(submit.actor());
    }

    private static long revision(Map<String, Object> row) {
        return ((Number) row.get("draft_revision")).longValue();
    }

    private static String reviewReason(String reason, String label) {
        String value = str(reason).strip();
        if (value.isEmpty() || value.length() > DocumentApprovalPolicy.REASON_MAX) {
            fail(HttpStatus.UNPROCESSABLE_ENTITY, "REVIEW_REASON_REQUIRED",
                    label + " 사유를 " + DocumentApprovalPolicy.REASON_MAX + "자 이내로 입력하세요.");
        }
        return value;
    }

    private static String auditReason(String reason) {
        if (reason.length() <= 300) return reason;
        int end = Character.isHighSurrogate(reason.charAt(298)) ? 298 : 299;
        return reason.substring(0, end) + "…";
    }

    private static void staleReview() {
        fail(HttpStatus.CONFLICT, "REVIEW_BASELINE_STALE", "검토 요청 이후 작업본 또는 제출본이 바뀌었습니다. 최신 제출본을 확인하세요.");
    }

    private String project(Map<String, Object> d) {
        var ids = db.queryForList("SELECT project17_id FROM bda_study WHERE study_id=? AND project17_id IS NOT NULL", String.class, d.get("study_id"));
        if (ids.isEmpty()) fail(HttpStatus.UNPROCESSABLE_ENTITY, "APPROVAL_PROJECT_REQUIRED", "과제(Project)에 연결된 문서만 승인할 수 있습니다.");
        return ids.get(0);
    }

    private String event(String document, String action, String from, String to, long revision, String snapshot,
            String compile, String actor, String reason, String relatedSubmit) {
        String id = UUID.randomUUID().toString();
        db.update("""
                INSERT INTO bda_document_review_event(event_id,document_id,action,from_status,to_status,draft_revision,
                    snapshot_id,compile_id,actor,reason,related_submit_event_id) VALUES(?,?,?,?,?,?,?,?,?,?,?)
                """, id, document, action, from, to, revision, snapshot, compile, actor, reason, relatedSubmit);
        return id;
    }

    private boolean allowed(String actor, String action) {
        try { foundation.require(actor, "studies", action); return true; } catch (ResponseStatusException e) { return false; }
    }

    private static void changed(int count) {
        if (count != 1) conflict();
    }

    private static void conflict() {
        fail(HttpStatus.CONFLICT, "DOCUMENT_REVISION_CONFLICT", "다른 변경이 반영되었습니다. 새로고침 후 다시 시도하세요.");
    }

    private static void fail(HttpStatus status, String code, String message) { throw new ResponseStatusException(status, code + ": " + message); }

    private static String str(Object value) { return value == null ? "" : value.toString(); }

    private static Map<String, Object> parse(String body) {
        return JSON.readValue(body, new tools.jackson.core.type.TypeReference<Map<String, Object>>() { });
    }
}

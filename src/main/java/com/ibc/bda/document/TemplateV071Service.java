package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;
import tools.jackson.databind.json.JsonMapper;

/** Source inventory and review queue only. No automatic mapping/business approval or operational release. */
@Service
public class TemplateV071Service {
    public static final String CONTRACT = "V071";
    public static final String BASELINE_HASH = "a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473";
    private final JdbcTemplate db;
    private final FoundationService foundation;
    private final TemplateCatalog templates;
    private final TemplateV071Inventory inventory;
    private final DocxOutlineExtractor outlines;
    private final AutomationAudit audit;
    private final TemplateReviewAccess access;
    private final TemplateVersionComparison comparisons;
    private final TransactionTemplate transaction;
    private final JsonMapper json = JsonMapper.builder().build();

    public TemplateV071Service(JdbcTemplate db, FoundationService foundation, TemplateCatalog templates,
            TemplateV071Inventory inventory, DocxOutlineExtractor outlines, AutomationAudit audit, PlatformTransactionManager manager, TemplateReviewAccess access,
            TemplateVersionComparison comparisons) {
        this.comparisons = comparisons;
        this.db = db; this.foundation = foundation; this.templates = templates; this.inventory = inventory;
        this.outlines = outlines; this.audit = audit; this.transaction = new TransactionTemplate(manager); this.access=access;
    }

    public String registerBaseline(String actor, byte[] original) {
        foundation.require(actor, "document-templates", "WRITE");
        if (!DocxInspector.hash(original).equals(BASELINE_HASH)) fail("TEMPLATE_BASELINE_HASH_MISMATCH");
        return transaction.execute(status -> {
            var found = db.queryForList("SELECT template_id FROM bda_document_template WHERE sha256=? AND contract_version=? ORDER BY template_revision DESC", BASELINE_HASH, CONTRACT);
            if (!found.isEmpty()) {
                String id = found.get(0).get("template_id").toString(); scan(actor, id, null); return id;
            }
            db.queryForList("SELECT code FROM bda_document_type WHERE code='METHOD_VALIDATION_PROTOCOL' FOR UPDATE");
            int revision = db.queryForObject("SELECT COALESCE(MAX(template_revision),0)+1 FROM bda_document_template WHERE document_type='METHOD_VALIDATION_PROTOCOL' AND form_no='BPF/ANA/D/023_05'", Integer.class);
            String id = templates.register(actor, "METHOD_VALIDATION_PROTOCOL", "BPF/ANA/D/023_05", LocalDate.of(2026, 4, 30), revision, "BDA_MVP_Template_v0.7.docx", original);
            db.update("UPDATE bda_document_template SET contract_version=?,mapping_scope='P1',lifecycle_state='ACTIVE',mapping_approval_state='DRAFT',official_release_allowed=FALSE,test_enabled=FALSE WHERE template_id=?", CONTRACT, id);
            registerOutline(id, original);
            scan(actor, id, 0L);
            return id;
        });
    }

    /** Web registration and first inventory are one transaction; a scan failure leaves no partial upload. */
    public String registerOriginal(String actor, String type, String form, LocalDate effectiveDate,
            int revision, String filename, byte[] original) {
        foundation.require(actor, "document-templates", "WRITE");
        return transaction.execute(status -> {
            String id = templates.register(actor, type, form, effectiveDate, revision, filename, original);
            adoptSuccessor(id, type, form);
            if (CONTRACT.equals(db.queryForObject("SELECT contract_version FROM bda_document_template WHERE template_id=?", String.class, id))) {
                scan(actor, id, null);
                recordComparison(actor, id);
            }
            return id;
        });
    }

    /**
     * A new version of a form already managed under the v0.7.1 contract stays under it, so its markers are inventoried
     * and compared with the previous version's confirmed mapping (consultation item 3, 2026-12-11).
     */
    private void adoptSuccessor(String id, String type, String form) {
        if (CONTRACT.equals(db.queryForObject("SELECT contract_version FROM bda_document_template WHERE template_id=?", String.class, id))) return;
        int managed = db.queryForObject("SELECT COUNT(*) FROM bda_document_template WHERE document_type=? AND form_no=? AND contract_version=? AND template_id<>?",
                Integer.class, type, form, CONTRACT, id);
        if (managed == 0) return;
        db.update("UPDATE bda_document_template SET contract_version=?,mapping_scope='P1',lifecycle_state='ACTIVE',mapping_approval_state='DRAFT',official_release_allowed=FALSE,test_enabled=FALSE WHERE template_id=?", CONTRACT, id);
    }

    /** Audits what a new version adds or drops against the previous confirmed mapping; the first version has nothing to compare. */
    private void recordComparison(String actor, String id) {
        var result = comparisons.compare(actor, id);
        if (!result.available()) return;
        var after = new LinkedHashMap<String, Object>();
        after.put("previousTemplateId", result.previousTemplateId());
        after.put("previousRevision", result.previousRevision());
        after.put("documentOnly", result.documentOnly().stream().map(TemplateVersionComparison.Marker::token).toList());
        after.put("mappingOnly", result.mappingOnly().stream().map(TemplateVersionComparison.Marker::token).toList());
        after.put("carried", result.carried().size());
        audit.record(actor, "TEMPLATE_VERSION_COMPARE", id, null, null, null, null, Map.of(), after, "새 버전 표식과 이전 확정 매핑 비교", List.of());
    }

    public byte[] originalDownload(String actor, String id) {
        access.requireOriginalDownload(actor);
        return transaction.execute(status -> {
            var source = template(actor, id);
            byte[] original = templates.original(id);
            audit.record(actor, "TEMPLATE_SOURCE_DOWNLOAD", id, null, null, null, null,
                    Map.of(), Map.of("sourceHash", source.get("sha256"), "templateRevision", source.get("template_revision")),
                    "원본 다운로드", List.of());
            return original;
        });
    }

    public boolean manages(String actor,String id) {
        access.requireRead(actor);
        return db.queryForObject("SELECT COUNT(*) FROM bda_document_template WHERE template_id=? AND contract_version=?",Integer.class,id,CONTRACT)>0;
    }

    /** Bounded source fragment from a stored finding, never arbitrary request XML paths. */
    public Map<String,Object> findingLocation(String actor,String id,String findingId) {
        var source=template(actor,id);
        var found=db.queryForList("SELECT story_part,xml_anchor,source_hash FROM bda_template_mapping_issue WHERE template_id=? AND issue_id=? AND detector_version=?",id,findingId,TemplateV071Inventory.VERSION);
        if(found.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"TEMPLATE_FINDING_NOT_FOUND");
        var row=found.get(0);
        if(!Objects.equals(source.get("sha256"),row.get("source_hash")))fail("TEMPLATE_SOURCE_HASH_MISMATCH");
        String part=row.get("story_part").toString(),anchor=row.get("xml_anchor").toString();
        if(!anchor.matches("[0-9/]+#text/[0-9]+:[0-9]+"))fail("TEMPLATE_SOURCE_LOCATION_REVIEW_REQUIRED");
        var pieces=anchor.split("#text/",2);var offsets=pieces[1].split(":",2);
        var bytes=WordProgramXml.parts(templates.original(id)).get(part);
        if(bytes==null)fail("TEMPLATE_SOURCE_LOCATION_REVIEW_REQUIRED");
        String text=WordProgramXml.text(WordProgramXml.at(new DocxInspector().parse(bytes),pieces[0]));
        int start=Integer.parseInt(offsets[0]),end=Integer.parseInt(offsets[1]);
        if(start<0||end<start||end>text.length())fail("TEMPLATE_SOURCE_LOCATION_REVIEW_REQUIRED");
        return Map.of("part",part,"anchor",anchor,"before",text.substring(Math.max(0,start-160),start),
                "token",text.substring(start,Math.min(end,start+1000)),"after",text.substring(end,Math.min(text.length(),end+160)),"kind","SOURCE_FRAGMENT_NOT_WORD_PAGE");
    }

    /** Web registration and the initial inventory share one transaction; GET never starts a scan. */
    public String registerUploaded(String actor, String type, String form, LocalDate effective, int revision,
            String filename, byte[] original) {
        foundation.require(actor, "document-templates", "WRITE");
        return transaction.execute(status -> {
            String id = templates.register(actor, type, form, effective, revision, filename, original);
            adoptSuccessor(id, type, form);
            if (CONTRACT.equals(db.queryForObject("SELECT contract_version FROM bda_document_template WHERE template_id=?", String.class, id))) {
                scan(actor, id, null);
                recordComparison(actor, id);
            }
            return id;
        });
    }

    public Map<String, Object> adminPage(String actor, String id, String query, String kind, int page,
            String tab, String occurrenceId, String issueId) {
        if (!Set.of("info", "mapping", "findings", "versions").contains(tab)) fail("TEMPLATE_TAB_INVALID");
        var result = new LinkedHashMap<>(page(actor, id, query, tab.equals("mapping") ? kind : "", page,
                tab.equals("findings") ? "findings" : "occurrences"));
        result.put("adminTab", tab);
        var occurrences = db.queryForList("SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.OCCURRENCE_FILTER+" ORDER BY story_part,xml_anchor,occurrence_id", id, TemplateV071Inventory.VERSION);
        var issues = db.queryForList("SELECT * FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.FINDING_FILTER+" ORDER BY story_part,xml_anchor,issue_id", id, TemplateV071Inventory.VERSION);
        Map<String, Object> occurrence = select(occurrences, "occurrence_id", occurrenceId);
        Map<String, Object> issue = select(issues, "issue_id", issueId);
        if (occurrence.isEmpty() && tab.equals("mapping")) occurrence = first((List<Map<String, Object>>) result.get("rows"));
        if (issue.isEmpty() && tab.equals("findings")) issue = first((List<Map<String, Object>>) result.get("rows"));
        result.put("selectedOccurrence", occurrence); result.put("selectedFinding", issue);
        result.put("occurrenceId", Objects.toString(occurrence.get("occurrence_id"), ""));
        result.put("issueId", Objects.toString(issue.get("issue_id"), ""));
        result.put("originalExcerpt", excerpt(id, tab.equals("findings") ? issue : occurrence));
        return result;
    }

    private static Map<String, Object> first(List<Map<String, Object>> rows) { return rows.isEmpty() ? Map.of() : rows.get(0); }
    private static Map<String, Object> select(List<Map<String, Object>> rows, String key, String id) {
        if (id == null || id.isBlank()) return Map.of();
        return rows.stream().filter(row -> id.equals(row.get(key))).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "이 템플릿의 검토 항목이 아닙니다."));
    }

    private Map<String, Object> excerpt(String id, Map<String, Object> row) {
        if (row.isEmpty()) return Map.of("available", false, "message", "목록에서 검토할 위치를 선택하세요.");
        String part = Objects.toString(row.get("story_part"), ""), anchor = Objects.toString(row.get("xml_anchor"), "");
        try {
            byte[] source = templates.original(id); var parser = new DocxInspector(); parser.inspect(source);
            byte[] bytes = WordProgramXml.parts(source).get(part);
            if (bytes == null) throw new IllegalArgumentException("지원하지 않는 원문 영역");
            String[] position = anchor.split("#text/", 2);
            String text = WordProgramXml.text(WordProgramXml.at(parser.parse(bytes), position[0]));
            String[] offsets = position.length == 2 ? position[1].split(":", 2) : new String[] { "0", "0" };
            int start = Integer.parseInt(offsets[0]), end = Integer.parseInt(offsets[1]);
            if (start < 0 || end < start || end > text.length()) throw new IllegalArgumentException("원문 위치 불일치");
            return Map.of("available", true, "before", text.substring(Math.max(0, start - 500), start),
                    "highlight", text.substring(start, end), "after", text.substring(end, Math.min(text.length(), end + 500)),
                    "part", part, "anchor", anchor);
        } catch (IllegalArgumentException ex) {
            return Map.of("available", false, "message", "원문 위치를 발췌하지 못했습니다. 저장된 위치 식별정보와 원본을 확인하세요.");
        }
    }

    public Map<String, Object> scan(String actor, String templateId, Long expectedRevision) {
        foundation.require(actor, "document-templates", "WRITE");
        return transaction.execute(status -> {
            Map<String, Object> t = template(actor, templateId);
            db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE", templateId);
            t = template(actor, templateId);
            if (!"DRAFT".equals(t.get("status")) || !"DRAFT".equals(t.get("mapping_approval_state"))) fail("TEMPLATE_APPROVAL_READ_ONLY");
            long revision = ((Number) t.get("scan_revision")).longValue();
            if (expectedRevision != null && revision != expectedRevision) throw new ResponseStatusException(HttpStatus.CONFLICT, "TEMPLATE_MAPPING_VERSION_CONFLICT: 다른 사용자가 조사 상태를 변경했습니다. 새로 조회하세요.");
            byte[] original = templates.original(templateId);
            if (!DocxInspector.hash(original).equals(t.get("sha256"))) fail("TEMPLATE_SOURCE_HASH_MISMATCH");
            if (db.queryForObject("SELECT COUNT(*) FROM bda_template_section WHERE template_id=?", Integer.class, templateId) == 0)
                registerOutline(templateId, original);
            var report = inventory.inspect(original);
            var summary = new LinkedHashMap<String, Object>(report.summary());
            summary.put("sourceHash", report.sourceHash()); summary.put("detectorVersion", report.detectorVersion());
            String encoded = json.writeValueAsString(summary);
            int actual = db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.OCCURRENCE_FILTER, Integer.class, templateId, report.detectorVersion());
            int storedFindings = db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=? AND occurrence_id IS NULL"+TemplateV071Inventory.FINDING_FILTER, Integer.class, templateId, report.detectorVersion());
            String previousSummary = Objects.toString(t.get("scan_summary_json"), "");
            boolean sameSummary = !previousSummary.isBlank() && json.readTree(encoded).equals(json.readTree(previousSummary));
            if (sameSummary && actual == report.occurrences().size() && storedFindings == report.findings().size()) return summary;

            for (var o : report.occurrences()) {
                if (o.raw().length() > 2000) fail("TEMPLATE_MARKER_TOO_LONG");
                String occurrenceId = TemplateV071Inventory.digest(templateId + ":" + o.id());
                if (db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE occurrence_id=?", Integer.class, occurrenceId) == 0)
                    db.update("INSERT INTO bda_template_marker_occurrence(occurrence_id,template_id,story_part,xml_anchor,raw_marker,normalized_token,section_key,block_key,semantic_cohort,semantic_confirmed,status,change_reason,detector_version,source_hash,occurrence_fingerprint,syntax_kind,grammar_valid,safety_code,sdt_tag,sdt_id,existing_sdt,text_run_count,position_json) VALUES(?,?,?,?,?,?,?,?,?,FALSE,'REVIEW_REQUIRED','신규저장',?,?,?,?,?,?,?,?,?,?,?)",
                            occurrenceId, templateId, o.part(), o.paragraphPath() + "#text/" + o.start() + ":" + o.end(), o.raw(), o.mapping(), o.sectionKey(), o.blockKey(), "LOCATION:" + occurrenceId,
                            report.detectorVersion(), report.sourceHash(), o.fingerprint(), o.kind(), o.grammarValid(), o.safetyCode().isEmpty() ? "SOURCE_ADAPTER_UNVERIFIED" : o.safetyCode(), o.sdtTag(), o.sdtId(), o.existingSdt(), o.textRunCount(), json.writeValueAsString(o));
                if (!o.safetyCode().isEmpty()) addIssue(templateId, occurrenceId, report, o.fingerprint(), o.contextHash(), "FORMAL_REVIEW", o.safetyCode(), o.part(), o.paragraphPath(), o.scope(), "SYSTEM_DEV_ADMIN");
            }
            for (var f : report.findings()) addIssue(templateId, null, report, f.fingerprint(), f.contextHash(), f.type(), f.reasonCode(), f.part(), f.anchor(), f.scope(), f.ownerRole());
            int changed = db.update("UPDATE bda_document_template SET scan_summary_json=?,scan_revision=scan_revision+1,row_revision=row_revision+1,official_release_allowed=FALSE WHERE template_id=? AND scan_revision=?", encoded, templateId, revision);
            if (changed != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "TEMPLATE_MAPPING_VERSION_CONFLICT");
            audit.record(actor, "TEMPLATE_V071_SCAN", templateId, null, null, null, null,
                    Map.of("scanRevision", revision), summary, "신규저장", List.of());
            return summary;
        });
    }

    private void addIssue(String template, String occurrenceId, TemplateV071Inventory.Report report, String fingerprint, String contextHash,
            String type, String reason, String part, String anchor, String scope, String owner) {
        String normalizedType = type.length() <= 40 ? type : "MULTIPLE_CANDIDATES";
        String issueId = UUID.nameUUIDFromBytes((template + ":" + report.detectorVersion() + ":" + fingerprint + ":" + normalizedType).getBytes(StandardCharsets.UTF_8)).toString();
        if (db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE issue_id=?", Integer.class, issueId) != 0) return;
        db.update("INSERT INTO bda_template_mapping_issue(issue_id,template_id,occurrence_id,issue_type,state,resolution,fingerprint,source_hash,detector_version,finding_classification,reason_code,owner_role,story_part,xml_anchor,context_hash,scope,masked_preview) VALUES(?,?,?,?,'REVIEW_REQUIRED','',?,?,?,'REVIEW_REQUIRED',?,?,?,?,?,?,?)",
                issueId, template, occurrenceId, normalizedType, fingerprint, report.sourceHash(), report.detectorVersion(), reason, owner, part, anchor, contextHash, scope, "지정한 표식의 문법·원천·출력 위치를 확인하세요. 자동 승인되지 않았습니다.");
    }

    private void registerOutline(String templateId, byte[] original) {
        var sections = outlines.extract(original, "METHOD_VALIDATION_PROTOCOL");
        Map<String, String> ids = new LinkedHashMap<>();
        for (var section : sections) ids.put(section.key(), UUID.nameUUIDFromBytes((templateId + ":" + section.key()).getBytes(StandardCharsets.UTF_8)).toString());
        for (var s : sections) {
            db.update("INSERT INTO bda_template_section(section_id,template_id,section_key,anchor_start,anchor_end,parent_id,scope,display_number,title,outline_level,sort_order,source_locator,source_hash,review_state) VALUES(?,?,?,'','',?,?,?,?,?,?,?,?,'REVIEW_REQUIRED')",
                    ids.get(s.key()), templateId, s.key(), s.parentKey().isEmpty() ? null : ids.get(s.parentKey()), s.scope(), s.number(), s.title(), s.depth(), s.order(), s.locator(), s.hash());
            int order = 0;
            for (var b : s.blocks()) db.update("INSERT INTO bda_template_block(block_id,section_id,block_key,block_type,sort_order,label,source_locator,source_hash,preview_json) VALUES(?,?,?,?,?,?,?,?,?)",
                    UUID.nameUUIDFromBytes((templateId + ":" + s.key() + ":" + b.key()).getBytes(StandardCharsets.UTF_8)).toString(), ids.get(s.key()), b.key(), b.type(), order++, b.label(), b.locator(), b.hash(), json.writeValueAsString(b.preview()));
        }
        db.update("UPDATE bda_document_template SET outline_revision=outline_revision+1 WHERE template_id=?", templateId);
    }

    public Map<String, Object> page(String actor, String id, String query, String kind, int page, String tab) {
        var template = template(actor, id);
        String q = Normalizer.normalize(Objects.toString(query, "").strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        if (q.length() > 200) fail("TEMPLATE_SEARCH_TOO_LONG");
        if (!Set.of("", "SCALAR", "REPEAT_CELL", "COMPOUND", "INVALID", "CONDITION_IF", "CONDITION_ELSEIF", "CONDITION_END").contains(kind)) fail("TEMPLATE_FILTER_INVALID");
        if (!Set.of("occurrences", "findings").contains(tab)) fail("TEMPLATE_TAB_INVALID");
        Map<String, Object> summary = new LinkedHashMap<>(template.get("scan_summary_json") == null ? Map.of() : json.readValue(template.get("scan_summary_json").toString(), Map.class)); summary.put("nonmarkerCandidates",0); summary.put("findingPolicy",TemplateV071Inventory.FINDING_POLICY); summary.put("formalReviewFindings",db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.FINDING_FILTER,Integer.class,id,TemplateV071Inventory.VERSION));
        var result = new LinkedHashMap<String, Object>();
        result.put("template", template); result.put("summary", summary); result.put("tab", tab);
        result.put("q", query); result.put("kind", kind);
        result.put("outline", db.queryForList("SELECT s.section_key,s.title,s.display_number,s.outline_level,s.scope,(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=s.template_id AND o.section_key=s.section_key AND o.detector_version=?) marker_count FROM bda_template_section s WHERE s.template_id=? ORDER BY s.sort_order", TemplateV071Inventory.VERSION, id));
        var rows = db.queryForList(tab.equals("findings")
                ? "SELECT * FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.FINDING_FILTER+" ORDER BY story_part,xml_anchor,issue_id"
                : "SELECT * FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?"+TemplateV071Inventory.OCCURRENCE_FILTER+" ORDER BY story_part,xml_anchor,occurrence_id", id, TemplateV071Inventory.VERSION);
        var filtered = rows.stream().filter(row -> (kind.isEmpty() || kind.equals(row.get("syntax_kind"))))
                .filter(row -> q.isEmpty() || String.join(" ", row.values().stream().map(v -> Objects.toString(v, "")).toList()).toLowerCase(Locale.ROOT).contains(q)).toList();
        int pages = Math.max(1, (filtered.size() + 49) / 50), selected = Math.max(0, Math.min(page, pages - 1));
        result.put("rows", filtered.subList(selected * 50, Math.min(filtered.size(), selected * 50 + 50)));
        result.put("total", filtered.size()); result.put("page", selected); result.put("pages", pages);
        return result;
    }

    private Map<String, Object> template(String actor, String id) {
        access.requireRead(actor);
        var rows = db.queryForList("SELECT * FROM bda_document_template WHERE template_id=? AND contract_version=?", id, CONTRACT);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEMPLATE_V071_NOT_FOUND");
        return rows.get(0);
    }
    private static void fail(String code) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, code); }

    public static void requireLegacyWrite(Map<String, Object> template) {
        if (CONTRACT.equals(template.get("contract_version")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "TEMPLATE_V071_REVIEW_REQUIRED: 새 양식은 템플릿 구조 확인 화면에서 원천·역할 검토 후 연결합니다. 이전 매핑·조건 컴파일 방식은 사용할 수 없습니다.");
    }
}

package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * G2 registration: Project, Study and the first plan Draft with its template version are created in one transaction.
 * Any failure (validation, duplicate number, audit) rolls back all of them.
 */
@Service
public class ProjectStartService {

    /** One eligible plan template with its mapping progress, for the registration form. */
    public record TemplateChoice(String templateId, String documentType, String projectType, String label, int confirmed, int total, boolean eligible, String message, boolean temporary,boolean purposeInput,boolean scopeInput) {
        public boolean mappingComplete() {
            return total > 0 && confirmed == total;
        }
    }

    private final com.ibc.bda.foundation.FoundationService foundation;
    private final JdbcTemplate db;
    private final ProjectRegistry registry;
    private final ProjectDocumentService documents;
    private final TemplateDraftUsePolicy templateUse;
    private final TemplateDocumentInputs templateInputs;

    public ProjectStartService(JdbcTemplate db, ProjectRegistry registry, ProjectDocumentService documents, com.ibc.bda.foundation.FoundationService foundation,TemplateDraftUsePolicy templateUse,TemplateDocumentInputs templateInputs) {
        this.templateInputs=templateInputs;
        this.templateUse=templateUse;
        this.foundation=foundation;
        this.db = db;
        this.registry = registry;
        this.documents = documents;
    }

    /** Returns the new plan document id. */
    @Transactional
    public String start(String actor, Map<String, String> form) {
        foundation.require(actor,"studies","WRITE");
        String selected=form.getOrDefault("templateId", "");
        String expected="SA".equals(form.get("projectType"))?DocumentService.ORDER.get(2):DocumentService.ORDER.get(0);
        // Lock and recheck inside the creation transaction: a forged or stale UI choice cannot create a partial Project.
        var locked=db.queryForList("SELECT template_id FROM bda_document_template WHERE template_id=? FOR UPDATE",selected);
        var choice=choices(actor).stream().filter(t->t.templateId().equals(selected)&&t.documentType().equals(expected)).findFirst();
        if(locked.isEmpty()||choice.isEmpty()||!choice.get().eligible())
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY,
                    "사용 가능한 승인·매핑 양식을 먼저 선택하세요. 검토 중인 양식은 새 과제에 사용할 수 없습니다.");
        String project = registry.save(actor, "", form);
        String study = db.queryForObject("SELECT study_id FROM bda_study WHERE project17_id=?", String.class, project);
        String type = "SA".equals(form.get("projectType")) ? DocumentService.ORDER.get(2) : DocumentService.ORDER.get(0);
        var document = new HashMap<String, String>();
        document.put("documentType", type);
        document.put("templateId", form.getOrDefault("templateId", ""));
        document.put("protocolNo", form.getOrDefault("protocolNo", ""));
        document.put("versionNo", form.getOrDefault("versionNo", "01"));
        document.put("reason", form.getOrDefault("reason", ""));
        document.put("purpose",form.getOrDefault("purpose",""));
        document.put("validationScope",form.getOrDefault("validationScope",""));
        return documents.save(actor, study, document);
    }

    /** Where the author lands after registration: the writing screen for v0.7.1 templates, else the document page. */
    public String landing(String document) {
        return "/studies/documents/" + document + "?saved";
    }

    /** Plan templates that passed inspection and are not retired, newest first. */
    public List<TemplateChoice> choices() {
        return choices("");
    }
    public List<TemplateChoice> choices(String actor) {
        boolean admin=!actor.isBlank()&&templateUse.administrator(actor);
        var choices = new ArrayList<TemplateChoice>();
        String sql = "SELECT t.*,"
                + "(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id AND o.detector_version='BDA_V071_INVENTORY_1' AND o.status='CONFIRMED') confirmed,"
                + "(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id AND o.detector_version='BDA_V071_INVENTORY_1') total,"
                + "(SELECT COUNT(*) FROM bda_word_program_compile c WHERE c.template_id=t.template_id AND c.source_hash=t.sha256) compiled "
                + "FROM bda_document_template t WHERE t.inspection_status='CLEARED' AND t.status<>'RETIRED' AND t.document_type IN (?,?) ORDER BY t.created_at DESC,t.template_id";
        for (var row : db.queryForList(sql, DocumentService.ORDER.get(0), DocumentService.ORDER.get(2))) {
            String type = row.get("document_type").toString();
            String project = type.equals(DocumentService.ORDER.get(0)) ? "MV" : "SA";
            String label = row.get("form_no") + " · 버전 " + row.get("template_revision") + " · " + row.get("file_name");
            int confirmed=((Number)row.get("confirmed")).intValue(),total=((Number)row.get("total")).intValue();
            String message=TemplateDraftUsePolicy.formalReason(row,confirmed,total,((Number)row.get("compiled")).intValue());
            boolean temporary=!message.isEmpty()&&admin&&TemplateDraftUsePolicy.safe(row);
            var inputs=templateInputs.fields(row.get("template_id").toString());
            choices.add(new TemplateChoice(row.get("template_id").toString(), type, project, label, confirmed, total, message.isEmpty()||temporary, temporary?"관리자 임시 사용 · 초안 전용":message,temporary,inputs.contains("purpose"),inputs.contains("validationScope")));
        }
        return choices;
    }
}

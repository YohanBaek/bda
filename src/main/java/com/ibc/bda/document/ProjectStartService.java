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
    public record TemplateChoice(String templateId, String documentType, String projectType, String label, int confirmed, int total) {
        public boolean mappingComplete() {
            return total > 0 && confirmed == total;
        }
    }

    private final JdbcTemplate db;
    private final ProjectRegistry registry;
    private final DocumentService documents;

    public ProjectStartService(JdbcTemplate db, ProjectRegistry registry, DocumentService documents) {
        this.db = db;
        this.registry = registry;
        this.documents = documents;
    }

    /** Returns the new plan document id. */
    @Transactional
    public String start(String actor, Map<String, String> form) {
        String project = registry.save(actor, "", form);
        String study = db.queryForObject("SELECT study_id FROM bda_study WHERE project17_id=?", String.class, project);
        String type = "SA".equals(form.get("projectType")) ? DocumentService.ORDER.get(2) : DocumentService.ORDER.get(0);
        var document = new HashMap<String, String>();
        document.put("documentType", type);
        document.put("templateId", form.getOrDefault("templateId", ""));
        document.put("protocolNo", form.getOrDefault("protocolNo", ""));
        document.put("versionNo", form.getOrDefault("versionNo", "1"));
        document.put("reason", form.getOrDefault("reason", ""));
        return documents.saveDocument(actor, study, document);
    }

    /** Where the author lands after registration: the writing screen for v0.7.1 templates, else the document page. */
    public String landing(String document) {
        String contract = db.queryForObject("SELECT t.contract_version FROM bda_study_document d JOIN bda_document_template t ON t.template_id=d.template_id WHERE d.document_id=?", String.class, document);
        if (TemplateV071Service.CONTRACT.equals(contract)) return "/studies/documents/" + document + "/write?saved";
        return "/studies/documents/" + document + "?saved";
    }

    /** Plan templates that passed inspection and are not retired, newest first. */
    public List<TemplateChoice> choices() {
        var choices = new ArrayList<TemplateChoice>();
        String sql = "SELECT t.template_id,t.document_type,t.form_no,t.file_name,t.template_revision,"
                + "(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id AND o.status='CONFIRMED') confirmed,"
                + "(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id) total "
                + "FROM bda_document_template t WHERE t.inspection_status='CLEARED' AND t.status<>'RETIRED' AND t.document_type IN (?,?) ORDER BY t.created_at DESC,t.template_id";
        for (var row : db.queryForList(sql, DocumentService.ORDER.get(0), DocumentService.ORDER.get(2))) {
            String type = row.get("document_type").toString();
            String project = type.equals(DocumentService.ORDER.get(0)) ? "MV" : "SA";
            String label = row.get("form_no") + " · 버전 " + row.get("template_revision") + " · " + row.get("file_name");
            choices.add(new TemplateChoice(row.get("template_id").toString(), type, project, label, ((Number) row.get("confirmed")).intValue(), ((Number) row.get("total")).intValue()));
        }
        return choices;
    }
}

package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Consultation item 3 (2026-12-11): when a developer uploads a new version of a v0.7.1 template,
 * compare its markers with the previous version's confirmed mapping.
 * "Document only" markers have no confirmed mapping yet; they cannot be compiled until a reviewer maps them,
 * because compile already requires every location to be confirmed. Nothing is carried over automatically.
 */
@Service
public class TemplateVersionComparison {

    /** One marker token, how many locations it has, and the field it was (or is) confirmed to. */
    public record Marker(String token, int locations, String fieldKey) { }

    public record Comparison(boolean available, String previousTemplateId, int previousRevision, String previousFileName,
            List<Marker> documentOnly, List<Marker> mappingOnly, List<Marker> carried) {
        public int documentOnlyCount() {
            return documentOnly.size();
        }
        public int mappingOnlyCount() {
            return mappingOnly.size();
        }
    }

    private final JdbcTemplate db;
    private final TemplateReviewAccess access;

    public TemplateVersionComparison(JdbcTemplate db, TemplateReviewAccess access) {
        this.db = db;
        this.access = access;
    }

    public Comparison compare(String actor, String templateId) {
        access.requireRead(actor);
        var current = db.queryForList("SELECT document_type,form_no,template_revision FROM bda_document_template WHERE template_id=? AND contract_version=?",
                templateId, TemplateV071Service.CONTRACT);
        if (current.size() != 1) return none();
        var row = current.get(0);
        var previous = previousVersion(row.get("document_type").toString(), row.get("form_no").toString(), ((Number) row.get("template_revision")).intValue());
        if (previous.isEmpty()) return none();
        String previousId = previous.get("template_id").toString();

        var confirmed = new TreeMap<String, Marker>();
        for (var r : db.queryForList("SELECT o.normalized_token token,g.field_key field_key FROM bda_template_marker_occurrence o JOIN bda_template_binding_group g ON g.binding_group_id=o.binding_group_id "
                + "WHERE o.template_id=? AND o.detector_version=? AND o.status='CONFIRMED'", previousId, TemplateV071Inventory.VERSION)) {
            String token = r.get("token").toString();
            var before = confirmed.get(token);
            confirmed.put(token, new Marker(token, before == null ? 1 : before.locations() + 1, Objects.toString(r.get("field_key"), "")));
        }
        var present = new TreeMap<String, Integer>();
        for (String token : db.queryForList("SELECT normalized_token FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?",
                String.class, templateId, TemplateV071Inventory.VERSION)) {
            present.merge(token, 1, Integer::sum);
        }

        var documentOnly = new ArrayList<Marker>();
        var carried = new ArrayList<Marker>();
        for (var entry : present.entrySet()) {
            var before = confirmed.get(entry.getKey());
            if (before == null) documentOnly.add(new Marker(entry.getKey(), entry.getValue(), ""));
            else carried.add(new Marker(entry.getKey(), entry.getValue(), before.fieldKey()));
        }
        var mappingOnly = new ArrayList<Marker>();
        for (var marker : confirmed.values()) {
            if (!present.containsKey(marker.token())) mappingOnly.add(marker);
        }
        return new Comparison(true, previousId, ((Number) previous.get("template_revision")).intValue(), Objects.toString(previous.get("file_name"), ""),
                List.copyOf(documentOnly), List.copyOf(mappingOnly), List.copyOf(carried));
    }

    /** The newest earlier v0.7.1 version of the same form that has confirmed mappings, else the newest earlier one. */
    private Map<String, Object> previousVersion(String type, String form, int revision) {
        var rows = db.queryForList("SELECT t.template_id,t.template_revision,t.file_name,"
                + "(SELECT COUNT(*) FROM bda_template_marker_occurrence o WHERE o.template_id=t.template_id AND o.status='CONFIRMED') confirmed "
                + "FROM bda_document_template t WHERE t.document_type=? AND t.form_no=? AND t.contract_version=? AND t.template_revision<? ORDER BY t.template_revision DESC",
                type, form, TemplateV071Service.CONTRACT, revision);
        for (var r : rows) {
            if (((Number) r.get("confirmed")).intValue() > 0) return r;
        }
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }

    private static Comparison none() {
        return new Comparison(false, "", 0, "", List.of(), List.of(), List.of());
    }
}

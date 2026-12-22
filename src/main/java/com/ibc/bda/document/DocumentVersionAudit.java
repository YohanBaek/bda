package com.ibc.bda.document;

import static com.ibc.bda.document.DocumentVersionDiff.*;

import java.time.LocalDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Associates saved values with verified audit images when a specific change can be identified. */
final class DocumentVersionAudit {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    record Event(String action, String field, String fieldId, String recordId, JsonNode before, JsonNode after,
            DocumentVersionComparison.Evidence evidence) {}

    static List<Event> events(JdbcTemplate db, String study, String document, LocalDateTime capturedAt) {
        var result = new ArrayList<Event>();
        for (var row : PlanEvidenceTime.rows(db, """
                SELECT e.action,e.actor_id,e.reason,e.recorded_at,c.field_key,c.field_definition_id,c.block_key,
                       c.before_json,c.after_json,c.before_hash,c.after_hash
                FROM bda_audit_change c JOIN ba_audit_events e ON e.event_id=c.event_id
                WHERE c.occurred_at<=? AND (
                    (c.document_id=? AND e.action IN ('DOCUMENT_FIELD_CHANGE','BLOCK_FIELD_CHANGE','LOCATION_FIELD_CHANGE',
                        'RICH_TEXT_FIELD_SAVE','ANALYSIS_DOCUMENT_APPLY','ANALYSIS_DOCUMENT_DETACH',
                        'DOCUMENT_RESOURCE_SAVE','DOCUMENT_RESOURCE_REMOVE','DOCUMENT_RESOURCE_STATE',
                        'DOCUMENT_LEVEL_SAVE','DOCUMENT_LEVEL_REMOVE'))
                    OR (c.study_id=? AND e.action IN ('PROJECT17_REGISTER','PROJECT17_UPDATE','ANALYSIS_PROJECT_ASSIGN','STUDY_COLLECTION_SAVE')))
                ORDER BY c.occurred_at DESC,e.recorded_at DESC,e.event_id DESC,c.change_id DESC
                """, capturedAt, document, study)) {
            var event = verified(row);
            if (event != null) result.add(event);
        }
        return result;
    }

    static Event verified(Map<String, Object> row) {
        String before = value(row, "before_json"), after = value(row, "after_json");
        if (!PlanSourceService.hash(before).equals(row.get("before_hash"))
                || !PlanSourceService.hash(after).equals(row.get("after_hash"))) return null;
        try {
            return new Event(value(row, "action"), value(row, "field_key"), value(row, "field_definition_id"),
                    value(row, "block_key"), JSON.readTree(before), JSON.readTree(after),
                    new DocumentVersionComparison.Evidence(value(row, "actor_id"),
                            PlanEvidenceTime.kst(row.get("recorded_at")), value(row, "reason")));
        } catch (JacksonException unreadableAudit) {
            return null;
        }
    }

    static DocumentVersionComparison.Evidence evidence(List<Event> events, Item old, Item current, JsonNode project) {
        var item = current == null ? old : current;
        for (var event : events) {
            if (matches(event, old, current, item, project)) {
                var evidence = event.evidence();
                String reason = item.source() == Source.RICH_TEXT
                        ? first(string(event.after(), "reason"), evidence.reason()) : evidence.reason();
                return new DocumentVersionComparison.Evidence(evidence.actor(), evidence.at(), reason);
            }
        }
        return null;
    }

    private static boolean matches(Event event, Item old, Item current, Item item, JsonNode project) {
        String key = item.key();
        var actual = event.after();
        var prior = event.before();
        return switch (item.source()) {
            case PAYLOAD -> "DOCUMENT_FIELD_CHANGE".equals(event.action()) && key.equals(event.field())
                    && string(actual, "value").equals(current == null ? "" : current.value())
                    && !string(actual, "value").equals(string(prior, "value"));
            case FIELD -> current != null && Set.of("BLOCK_FIELD_CHANGE", "LOCATION_FIELD_CHANGE").contains(event.action())
                    && sameField(event, item) && sameActor(event, item) && fieldValue(actual).equals(fieldValue(item.row()))
                    && !fieldValue(prior).equals(fieldValue(actual));
            case RICH_TEXT -> current != null && "RICH_TEXT_FIELD_SAVE".equals(event.action())
                    && sameField(event, item) && sameActor(event, item) && sameRevision(actual, item.row())
                    && richValue(actual).equals(richValue(item.row()));
            case PROJECT -> project(event, old, current, item.key(), project);
            case CONDITION -> condition(event, current, item);
            case COLLECTION -> collection(event, current, item);
            case RESOURCE -> resource(event, old, current, item);
            case RESOURCE_STATE -> current != null && "DOCUMENT_RESOURCE_STATE".equals(event.action())
                    && key.equals(event.recordId()) && string(actual, "state").equals(string(item.row(), "value_state"))
                    && string(actual, "naReason").equals(string(item.row(), "na_reason"));
            case LEVEL -> level(event, old, current, item);
            case OTHER -> false;
        };
    }

    private static boolean project(Event event, Item old, Item current, String key, JsonNode project) {
        if (!Set.of("PROJECT17_REGISTER", "PROJECT17_UPDATE").contains(event.action())
                || !string(event.after(), "projectId").equals(string(project, "projectId"))
                || event.after().path("row_revision").asLong(-1) > project.path("row_revision").asLong(-1)) return false;
        String before = projectValue(event.before(), key), after = projectValue(event.after(), key);
        var oldProof = projectProof(event.before(), key, before);
        var proof = projectProof(event.after(), key, after);
        return !proof.equals(oldProof) && (current == null ? (after.isEmpty() && old.value().equals(oldProof))
                : current.value().equals(proof));
    }

    private static boolean condition(Event event, Item current, Item item) {
        if (current == null) {
            return "ANALYSIS_DOCUMENT_DETACH".equals(event.action()) && item.value().equals(selected(event.before(), item.key()));
        }
        if (!Set.of("ANALYSIS_PROJECT_ASSIGN", "ANALYSIS_DOCUMENT_APPLY").contains(event.action())
                || !string(item.row(), "assignmentSetId").equals(string(event.after(), "assignmentSetId"))) return false;
        return item.value().equals(selected(event.after(), item.key()))
                && !item.value().equals(selected(event.before(), item.key()));
    }

    private static List<String> selected(JsonNode assignment, String key) {
        for (var row : assignment.path("content").path("selections")) {
            if (key.equals(string(row, "fieldKey"))) return conditionValue(row);
        }
        return List.of();
    }

    private static boolean collection(Event event, Item current, Item item) {
        if (!"STUDY_COLLECTION_SAVE".equals(event.action())) return false;
        String role = item.key(), id = string(item.row(), "use_id");
        if (!(role.equals("REAGENT") ? "phase1.reagents" : "phase1.equipment").equals(event.field())) return false;
        if (current == null) {
            return id.equals(string(event.before(), "use_id")) && !included(event.after())
                    && item.value().equals(collectionProof(role, event.before()));
        }
        return id.equals(string(event.after(), "use_id")) && included(event.after())
                && sameRevision(event.after(), item.row()) && item.value().equals(collectionProof(role, event.after()));
    }

    private static boolean included(JsonNode row) {
        return "ACTIVE".equals(string(row, "usage_state")) && row.path("include_in_document").asBoolean(false);
    }

    private static boolean resource(Event event, Item old, Item current, Item item) {
        if (!string(item.row(), "selection_id").equals(event.recordId())) return false;
        if (current == null) {
            return "DOCUMENT_RESOURCE_REMOVE".equals(event.action()) && item.value().equals(resourceValue(event.before()));
        }
        if (!"DOCUMENT_RESOURCE_SAVE".equals(event.action()) || !item.key().equals(string(event.after(), "role"))
                || !event.after().path("data").equals(item.row().path("data"))) return false;
        return old == null || !old.row().path("data").equals(item.row().path("data"))
                || !string(event.before(), "sort_order").equals(string(item.row(), "sort_order"));
    }

    private static boolean level(Event event, Item old, Item current, Item item) {
        var row = item.row();
        if (!string(row, "level_id").equals(event.recordId())) return false;
        if (current == null) {
            return "DOCUMENT_LEVEL_REMOVE".equals(event.action())
                    && levelValue(row).equals(levelValue(event.before()));
        }
        var actual = event.after();
        return "DOCUMENT_LEVEL_SAVE".equals(event.action())
                && string(row, "level_kind").equals(string(actual, "kind"))
                && string(row, "level_key").equals(string(actual, "level"))
                && decimal(string(row, "concentration")).equals(decimal(string(actual, "concentration")))
                && string(row, "unit_code").equals(string(actual, "unit"))
                && string(row, "unit_hash").equals(string(actual, "unitHash"))
                && (old == null || !levelValue(old.row()).equals(levelValue(row))
                        || !string(event.before(), "sort_order").equals(string(row, "sort_order")));
    }

    private static List<String> levelValue(JsonNode level) {
        return List.of(string(level, "level_kind"), string(level, "level_key"), decimal(string(level, "concentration")),
                string(level, "unit_code"), string(level, "unit_hash"));
    }

    private static boolean sameField(Event event, Item item) {
        String id = string(item.row(), "field_definition_id");
        return id.isEmpty() || event.fieldId().isEmpty() ? item.key().equals(event.field()) : id.equals(event.fieldId());
    }

    private static boolean sameActor(Event event, Item item) {
        return event.evidence().actor().equals(string(item.row(), "entered_by"));
    }

    private static boolean sameRevision(JsonNode audit, JsonNode snapshot) {
        return audit.has("row_revision") && string(audit, "row_revision").equals(string(snapshot, "row_revision"));
    }

    static String value(Map<String, Object> row, String key) {
        return Objects.toString(row.get(key), "");
    }

    private DocumentVersionAudit() {}
}

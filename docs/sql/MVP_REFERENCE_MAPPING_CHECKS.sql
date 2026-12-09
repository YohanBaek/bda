-- MariaDB bda: read-only checks for the applied MVP reference mapping batch.
START TRANSACTION READ ONLY;

SELECT batch_id, template_id, profile_code, status, manifest_sha256,
       created_by, created_at,
       JSON_LENGTH(issues_json) AS review_issues,
       JSON_LENGTH(coverage_json) AS surveyed_sections
FROM bda_mapping_batch
WHERE batch_id = '924a100e-50d5-4499-9f24-a362e5baff48';

SELECT COUNT(DISTINCT e.binding_id) AS bindings,
       COUNT(DISTINCT b.field_key) AS fields,
       COUNT(*) AS evidence_rows
FROM bda_mapping_evidence e
JOIN bda_template_binding b ON b.binding_id = e.binding_id
WHERE e.batch_id = '924a100e-50d5-4499-9f24-a362e5baff48';

SELECT s.section_key, s.display_number, s.title,
       b.binding_key, f.label AS field_label, b.field_key,
       b.target_scope, b.binding_type, b.target_locator, b.required_when,
       b.status
FROM bda_template_binding b
JOIN bda_field_definition f ON f.field_key = b.field_key
JOIN bda_template_section s ON s.section_id = b.section_id
WHERE EXISTS (SELECT 1 FROM bda_mapping_evidence e
              WHERE e.binding_id = b.binding_id
                AND e.batch_id = '924a100e-50d5-4499-9f24-a362e5baff48')
ORDER BY s.sort_order, b.field_key, b.binding_key;

SELECT source_key, source_role, file_name, sha256, storage_object_id,
       metadata_json, created_by, created_at
FROM bda_mapping_source
WHERE template_id = '45f3441e-c206-4f4d-9cd5-74eb78b67758'
ORDER BY source_key;

SELECT f.label AS field_label, b.field_key, s.file_name,
       e.source_locator, e.observed_json, e.review_state, e.note
FROM bda_mapping_evidence e
JOIN bda_mapping_source s ON s.source_id = e.source_id
JOIN bda_template_binding b ON b.binding_id = e.binding_id
JOIN bda_field_definition f ON f.field_key = b.field_key
WHERE e.batch_id = '924a100e-50d5-4499-9f24-a362e5baff48'
ORDER BY b.field_key, s.source_key, e.source_locator;

SELECT issues_json, coverage_json
FROM bda_mapping_batch
WHERE batch_id = '924a100e-50d5-4499-9f24-a362e5baff48';

ROLLBACK;

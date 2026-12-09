-- MariaDB bda: read-only checks after V14/V15/V16 and source-backed setup.
START TRANSACTION READ ONLY;
SELECT COUNT(*) AS remaining_generic_unit FROM system_codes WHERE group_code='UNIT';
SELECT g.group_key,i.item_key,r.revision_no,r.label_ko,r.label_en,r.status,g.test_only
FROM bda_analysis_code_group g JOIN bda_analysis_code_item i ON i.group_id=g.group_id
JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id
ORDER BY g.group_key,i.sort_order,i.item_key;
SELECT u.unit_code,u.dimension_code,u.symbol,u.base_factor,u.is_active,u.approval_status,
       u.common_code_id,u.analysis_item_revision_id,r.revision_no
FROM bda_unit u JOIN bda_analysis_code_item_revision r ON r.item_revision_id=u.analysis_item_revision_id
ORDER BY u.unit_code;
SELECT old_code_id,unit_code,item_id,item_revision_id,legacy_sha256,event_id
FROM bda_analysis_unit_migration ORDER BY unit_code;
SELECT b.template_id,b.source_hash,b.comment_xml_hash,b.summary_json,b.created_by,b.created_at
FROM bda_template_comment_batch b ORDER BY b.created_at;
SELECT category,approval_status,COUNT(*) AS candidates
FROM bda_template_comment_candidate GROUP BY category,approval_status ORDER BY category;
SELECT group_key,usage_kind,COUNT(*) AS locations
FROM vw_bda_analysis_code_usage GROUP BY group_key,usage_kind ORDER BY group_key,usage_kind;
SELECT COUNT(*) AS setup_trial_records FROM bda_analysis_code_trial;
SELECT g.group_key,g.status,g.test_only,g.created_by,g.submitted_by,g.approved_by,g.row_revision
FROM bda_analysis_code_group g ORDER BY g.group_key;
SELECT g.group_key,i.item_key,r.revision_no,COALESCE(w.status,r.status) AS review_status,
       w.submitted_by,w.approved_by,w.approved_at,i.approved_revision_id
FROM bda_analysis_code_item i JOIN bda_analysis_code_group g ON g.group_id=i.group_id
JOIN bda_analysis_code_item_revision r ON r.item_revision_id=i.current_revision_id
LEFT JOIN bda_analysis_revision_review w ON w.item_revision_id=r.item_revision_id
ORDER BY g.group_key,i.item_key;
SELECT e.actor_id,e.from_status,e.to_status,e.approval_policy,e.content_hash,e.recorded_at,a.reason
FROM bda_analysis_review_event e JOIN bda_audit_change c ON c.change_id=e.change_id
JOIN ba_audit_events a ON a.event_id=c.event_id ORDER BY e.recorded_at DESC;
SELECT study_id,scope_key,assignment_revision,sha256,created_by,created_at,reason
FROM bda_analysis_assignment_set ORDER BY study_id,assignment_revision;
SELECT document_id,status,draft_revision,analysis_assignment_set_id FROM bda_study_document ORDER BY document_id;
SELECT copy_id,study_id,template_id,trial_id,engine_version,template_hash,trial_hash,outline_revision,
       object_id,manifest_sha256,created_by,created_at
FROM bda_analysis_word_copy ORDER BY created_at DESC;
ROLLBACK;

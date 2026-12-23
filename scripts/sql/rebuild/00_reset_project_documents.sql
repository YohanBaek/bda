-- MariaDB. Explicitly select the database and set @bda_target_schema before using this file.
-- SQL DDL commits independently. The data deletes are one InnoDB transaction.
-- SQL 편집기에서는 아래 두 줄의 주석을 풀고 두 곳에 초기화 대상 스키마 이름을 입력한다.
-- USE bda_rebuild;
-- SET @bda_target_schema = 'bda_rebuild';
SET NAMES utf8mb4;
DELIMITER //
BEGIN NOT ATOMIC
  DECLARE removed_blobs BIGINT DEFAULT 0;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    DROP TEMPORARY TABLE IF EXISTS bda_reset_change_ids;
    DROP TEMPORARY TABLE IF EXISTS bda_reset_blob_ids;
    RESIGNAL;
  END;

  IF @bda_target_schema IS NULL OR DATABASE() IS NULL
     OR BINARY DATABASE() <> BINARY @bda_target_schema THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Set @bda_target_schema to the selected database name';
  END IF;
  IF @@session.foreign_key_checks <> 1 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Enable foreign_key_checks before workspace reset';
  END IF;
  IF (SELECT COUNT(*) FROM information_schema.TABLES
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE' AND ENGINE = 'InnoDB'
        AND TABLE_NAME IN (
    'bda_analysis_assignment_set', 'bda_analysis_code_assignment', 'bda_analysis_code_rule_ref',
    'bda_analysis_code_trial', 'bda_analysis_code_trial_selection', 'bda_analysis_review_event',
    'bda_analysis_seed_batch', 'bda_analysis_word_copy', 'bda_audit_change',
    'bda_audit_document_impact', 'bda_audit_impact', 'bda_document_approval',
    'bda_document_concentration', 'bda_document_resource', 'bda_document_resource_history',
    'bda_document_resource_state', 'bda_document_review_event', 'bda_document_snapshot',
    'bda_document_template', 'bda_document_text_request', 'bda_field_dependency',
    'bda_mapping_batch', 'bda_mapping_evidence', 'bda_mapping_snapshot',
    'bda_mapping_source', 'bda_mvr_draft', 'bda_mvr_draft_checkpoint',
    'bda_plan_identity', 'bda_plan_import_batch', 'bda_plan_import_preview',
    'bda_plan_source', 'bda_plan_source_event', 'bda_project',
    'bda_project_code_use', 'bda_project_organization_use', 'bda_project_revision',
    'bda_project_schedule', 'bda_project_user_assignment', 'bda_report_dataset_verification',
    'bda_report_map_revision', 'bda_report_plan_reference', 'bda_report_result_apply',
    'bda_report_result_dataset', 'bda_report_result_observation', 'bda_report_result_source',
    'bda_report_result_source_event', 'bda_report_word_check', 'bda_report_word_output',
    'bda_resolution_event', 'bda_resolution_notification', 'bda_resolution_request',
    'bda_section_data_state', 'bda_snapshot_word_output', 'bda_storage_object',
    'bda_study', 'bda_study_clinical', 'bda_study_document',
    'bda_study_field', 'bda_study_members', 'bda_study_organization',
    'bda_study_resource_set', 'bda_study_resource_use', 'bda_study_user',
    'bda_template_asset', 'bda_template_binding', 'bda_template_binding_group',
    'bda_template_block', 'bda_template_comment_batch', 'bda_template_comment_candidate',
    'bda_template_mapping_issue', 'bda_template_marker_occurrence', 'bda_template_render_occurrence',
    'bda_template_render_page', 'bda_template_render_snapshot', 'bda_template_section',
    'bda_template_section_field', 'bda_word_preview_box', 'bda_word_preview_target',
    'bda_word_program_comment', 'bda_word_program_compile', 'bda_word_program_config',
    'bda_word_program_map', 'bda_word_program_rule'
        )) <> 83 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Workspace reset requires the current BDA tables';
  END IF;
  IF (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
      AND ((TABLE_NAME = 'bda_document_approval' AND COLUMN_NAME = 'output_storage_object_id')
        OR (TABLE_NAME = 'bda_document_review_event' AND COLUMN_NAME = 'related_submit_event_id'))) <> 2 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Workspace reset requires the V59 document history columns';
  END IF;
  IF EXISTS (SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
             WHERE REFERENCED_TABLE_SCHEMA = DATABASE()
               AND REFERENCED_TABLE_NAME IN (
    'bda_analysis_assignment_set', 'bda_analysis_code_assignment', 'bda_analysis_code_rule_ref',
    'bda_analysis_code_trial', 'bda_analysis_code_trial_selection', 'bda_analysis_review_event',
    'bda_analysis_seed_batch', 'bda_analysis_word_copy', 'bda_audit_change',
    'bda_audit_document_impact', 'bda_audit_impact', 'bda_document_approval',
    'bda_document_concentration', 'bda_document_resource', 'bda_document_resource_history',
    'bda_document_resource_state', 'bda_document_review_event', 'bda_document_snapshot',
    'bda_document_template', 'bda_document_text_request', 'bda_field_dependency',
    'bda_mapping_batch', 'bda_mapping_evidence', 'bda_mapping_snapshot',
    'bda_mapping_source', 'bda_mvr_draft', 'bda_mvr_draft_checkpoint',
    'bda_plan_identity', 'bda_plan_import_batch', 'bda_plan_import_preview',
    'bda_plan_source', 'bda_plan_source_event', 'bda_project',
    'bda_project_code_use', 'bda_project_organization_use', 'bda_project_revision',
    'bda_project_schedule', 'bda_project_user_assignment', 'bda_report_dataset_verification',
    'bda_report_map_revision', 'bda_report_plan_reference', 'bda_report_result_apply',
    'bda_report_result_dataset', 'bda_report_result_observation', 'bda_report_result_source',
    'bda_report_result_source_event', 'bda_report_word_check', 'bda_report_word_output',
    'bda_resolution_event', 'bda_resolution_notification', 'bda_resolution_request',
    'bda_sample_collection_timepoint', 'bda_sample_logistics', 'bda_section_data_state',
    'bda_snapshot_word_output', 'bda_storage_object', 'bda_study',
    'bda_study_clinical', 'bda_study_document', 'bda_study_field',
    'bda_study_members', 'bda_study_organization', 'bda_study_resource_set',
    'bda_study_resource_use', 'bda_study_user', 'bda_template_asset',
    'bda_template_binding', 'bda_template_binding_group', 'bda_template_block',
    'bda_template_comment_batch', 'bda_template_comment_candidate', 'bda_template_mapping_issue',
    'bda_template_marker_occurrence', 'bda_template_release_test', 'bda_template_render_occurrence',
    'bda_template_render_page', 'bda_template_render_snapshot', 'bda_template_section',
    'bda_template_section_field', 'bda_word_preview_box', 'bda_word_preview_target',
    'bda_word_program_comment', 'bda_word_program_compile', 'bda_word_program_config',
    'bda_word_program_map', 'bda_word_program_rule'
               )
               AND (TABLE_SCHEMA <> DATABASE() OR TABLE_NAME NOT IN (
    'bda_analysis_assignment_set', 'bda_analysis_code_assignment', 'bda_analysis_code_rule_ref',
    'bda_analysis_code_trial', 'bda_analysis_code_trial_selection', 'bda_analysis_review_event',
    'bda_analysis_seed_batch', 'bda_analysis_word_copy', 'bda_audit_change',
    'bda_audit_document_impact', 'bda_audit_impact', 'bda_document_approval',
    'bda_document_concentration', 'bda_document_resource', 'bda_document_resource_history',
    'bda_document_resource_state', 'bda_document_review_event', 'bda_document_snapshot',
    'bda_document_template', 'bda_document_text_request', 'bda_field_dependency',
    'bda_mapping_batch', 'bda_mapping_evidence', 'bda_mapping_snapshot',
    'bda_mapping_source', 'bda_mvr_draft', 'bda_mvr_draft_checkpoint',
    'bda_plan_identity', 'bda_plan_import_batch', 'bda_plan_import_preview',
    'bda_plan_source', 'bda_plan_source_event', 'bda_project',
    'bda_project_code_use', 'bda_project_organization_use', 'bda_project_revision',
    'bda_project_schedule', 'bda_project_user_assignment', 'bda_report_dataset_verification',
    'bda_report_map_revision', 'bda_report_plan_reference', 'bda_report_result_apply',
    'bda_report_result_dataset', 'bda_report_result_observation', 'bda_report_result_source',
    'bda_report_result_source_event', 'bda_report_word_check', 'bda_report_word_output',
    'bda_resolution_event', 'bda_resolution_notification', 'bda_resolution_request',
    'bda_sample_collection_timepoint', 'bda_sample_logistics', 'bda_section_data_state',
    'bda_snapshot_word_output', 'bda_storage_object', 'bda_study',
    'bda_study_clinical', 'bda_study_document', 'bda_study_field',
    'bda_study_members', 'bda_study_organization', 'bda_study_resource_set',
    'bda_study_resource_use', 'bda_study_user', 'bda_template_asset',
    'bda_template_binding', 'bda_template_binding_group', 'bda_template_block',
    'bda_template_comment_batch', 'bda_template_comment_candidate', 'bda_template_mapping_issue',
    'bda_template_marker_occurrence', 'bda_template_release_test', 'bda_template_render_occurrence',
    'bda_template_render_page', 'bda_template_render_snapshot', 'bda_template_section',
    'bda_template_section_field', 'bda_word_preview_box', 'bda_word_preview_target',
    'bda_word_program_comment', 'bda_word_program_compile', 'bda_word_program_config',
    'bda_word_program_map', 'bda_word_program_rule'
               ))) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Foreign key outside the reviewed workspace scope';
  END IF;
  IF EXISTS (SELECT 1 FROM information_schema.VIEWS WHERE TABLE_SCHEMA = DATABASE()
             AND (INSTR(LOWER(VIEW_DEFINITION), 'bda_template_release_test') > 0
               OR INSTR(LOWER(VIEW_DEFINITION), 'bda_sample_collection_timepoint') > 0
               OR INSTR(LOWER(VIEW_DEFINITION), 'bda_sample_logistics') > 0)) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'A view refers to a legacy table scheduled for DROP';
  END IF;

  CREATE TEMPORARY TABLE bda_reset_blob_ids ENGINE=InnoDB
  AS SELECT object_id FROM bda_storage_object WHERE 1 = 0;
  ALTER TABLE bda_reset_blob_ids ADD PRIMARY KEY (object_id);
  CREATE TEMPORARY TABLE bda_reset_change_ids ENGINE=InnoDB
  AS SELECT change_id FROM bda_audit_change WHERE 1 = 0;
  ALTER TABLE bda_reset_change_ids ADD PRIMARY KEY (change_id);

  -- Superseded legacy objects. The code-usage view stays available.
  IF EXISTS (SELECT 1 FROM information_schema.TABLES
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bda_template_release_test'
               AND TABLE_TYPE = 'BASE TABLE') THEN
    INSERT IGNORE INTO bda_reset_blob_ids
    SELECT evidence_object_id FROM bda_template_release_test WHERE evidence_object_id IS NOT NULL;
  END IF;
  DROP TABLE IF EXISTS `bda_template_release_test`;
  DROP TABLE IF EXISTS `bda_sample_collection_timepoint`;
  DROP TABLE IF EXISTS `bda_sample_logistics`;

  -- Remove the delete-only guards for the workspace histories and stored outputs.
  DROP TRIGGER IF EXISTS `g4a_bda_document_approval_delete`;
  DROP TRIGGER IF EXISTS `g4a_bda_document_review_event_delete`;
  DROP TRIGGER IF EXISTS `g4a_bda_document_snapshot_delete`;
  DROP TRIGGER IF EXISTS `review_bda_document_snapshot_delete`;
  DROP TRIGGER IF EXISTS `text_request_delete`;
  DROP TRIGGER IF EXISTS `mvr_checkpoint_delete_guard`;
  DROP TRIGGER IF EXISTS `plan_evidence_4_delete`;
  DROP TRIGGER IF EXISTS `plan_evidence_3_delete`;
  DROP TRIGGER IF EXISTS `plan_evidence_0_delete`;
  DROP TRIGGER IF EXISTS `plan_evidence_1_delete`;
  DROP TRIGGER IF EXISTS `bda_project_code_use_delete`;
  DROP TRIGGER IF EXISTS `bda_project_organization_use_delete`;
  DROP TRIGGER IF EXISTS `bda_project_revision_delete`;
  DROP TRIGGER IF EXISTS `report_result_4_delete`;
  DROP TRIGGER IF EXISTS `plan_evidence_2_delete`;
  DROP TRIGGER IF EXISTS `report_plan_reference_delete`;
  DROP TRIGGER IF EXISTS `report_result_5_delete`;
  DROP TRIGGER IF EXISTS `report_result_2_delete`;
  DROP TRIGGER IF EXISTS `report_result_3_delete`;
  DROP TRIGGER IF EXISTS `report_result_0_delete`;
  DROP TRIGGER IF EXISTS `report_result_1_delete`;
  DROP TRIGGER IF EXISTS `report_result_6_delete`;
  DROP TRIGGER IF EXISTS `report_result_7_delete`;
  DROP TRIGGER IF EXISTS `resolution_event_delete_guard`;
  DROP TRIGGER IF EXISTS `review_bda_storage_object_delete`;
  DROP TRIGGER IF EXISTS `g4a_bda_study_document_delete`;
  DROP TRIGGER IF EXISTS `word_compile_delete`;

  START TRANSACTION;
  INSERT INTO bda_reset_change_ids
  SELECT change_id FROM bda_audit_change
  WHERE document_id IS NOT NULL OR template_id IS NOT NULL OR study_id IS NOT NULL;

  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `manifest_object_id` FROM `bda_analysis_seed_batch` WHERE `manifest_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `object_id` FROM `bda_analysis_word_copy` WHERE `object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `output_storage_object_id` FROM `bda_document_approval` WHERE `output_storage_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `storage_object_id` FROM `bda_document_template` WHERE `storage_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `storage_object_id` FROM `bda_mapping_snapshot` WHERE `storage_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `storage_object_id` FROM `bda_mapping_source` WHERE `storage_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `content_object_id` FROM `bda_report_result_dataset` WHERE `content_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `storage_object_id` FROM `bda_report_result_source` WHERE `storage_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `inventory_object_id` FROM `bda_report_result_source` WHERE `inventory_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `storage_object_id` FROM `bda_report_word_output` WHERE `storage_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `word_object_id` FROM `bda_snapshot_word_output` WHERE `word_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `report_object_id` FROM `bda_snapshot_word_output` WHERE `report_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `comment_xml_object_id` FROM `bda_template_comment_batch` WHERE `comment_xml_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `evidence_object_id` FROM `bda_template_comment_batch` WHERE `evidence_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `image_object_id` FROM `bda_template_render_page` WHERE `image_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `source_object_id` FROM `bda_template_render_snapshot` WHERE `source_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `pdf_object_id` FROM `bda_template_render_snapshot` WHERE `pdf_object_id` IS NOT NULL;
  INSERT IGNORE INTO bda_reset_blob_ids
  SELECT `word_object_id` FROM `bda_word_program_compile` WHERE `word_object_id` IS NOT NULL;

  DELETE FROM `bda_word_preview_box`;
  DELETE FROM `bda_template_render_occurrence`;
  DELETE FROM `bda_report_plan_reference`;
  DELETE FROM `bda_word_preview_target`;
  DELETE FROM `bda_template_render_page`;
  DELETE FROM `bda_resolution_notification`;
  DELETE FROM `bda_report_word_output`;
  DELETE FROM `bda_report_result_observation`;
  DELETE FROM `bda_report_result_apply`;
  DELETE FROM `bda_report_dataset_verification`;
  DELETE FROM `bda_plan_import_batch`;
  DELETE FROM `bda_document_approval`;
  DELETE FROM `bda_word_program_config`;
  DELETE FROM `bda_template_render_snapshot`;
  DELETE FROM `bda_resolution_event`;
  DELETE FROM `bda_report_word_check`;
  DELETE FROM `bda_report_result_source_event`;
  DELETE FROM `bda_report_result_dataset`;
  DELETE FROM `bda_plan_source_event`;
  DELETE FROM `bda_plan_import_preview`;
  WHILE EXISTS (SELECT 1 FROM `bda_document_review_event`) DO
    DELETE FROM `bda_document_review_event`
    WHERE NOT EXISTS (SELECT 1 FROM `bda_document_review_event` child
                      WHERE child.`related_submit_event_id` = `bda_document_review_event`.`event_id`);
    IF ROW_COUNT() = 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unresolved self-reference in bda_document_review_event';
    END IF;
  END WHILE;
  DELETE FROM `bda_word_program_compile`;
  DELETE FROM `bda_snapshot_word_output`;
  DELETE FROM `bda_resolution_request`;
  DELETE FROM `bda_report_result_source`;
  DELETE FROM `bda_report_map_revision`;
  DELETE FROM `bda_project_schedule`;
  DELETE FROM `bda_project_revision`;
  DELETE FROM `bda_plan_source`;
  DELETE FROM `bda_mvr_draft_checkpoint`;
  DELETE FROM `bda_audit_impact`;
  DELETE FROM `bda_audit_document_impact`;
  DELETE FROM `bda_analysis_word_copy`;
  DELETE e FROM bda_analysis_review_event e JOIN bda_reset_change_ids t ON t.change_id = e.change_id;
  DELETE FROM `bda_study_resource_use`;
  DELETE FROM `bda_study_field`;
  DELETE FROM `bda_section_data_state`;
  DELETE FROM `bda_mapping_evidence`;
  DELETE FROM `bda_document_text_request`;
  DELETE FROM `bda_document_snapshot`;
  DELETE FROM `bda_document_resource_state`;
  DELETE FROM `bda_document_resource_history`;
  DELETE FROM `bda_document_resource`;
  DELETE FROM `bda_document_concentration`;
  DELETE a FROM bda_audit_change a JOIN bda_reset_change_ids t ON t.change_id = a.change_id;
  DELETE FROM `bda_template_section_field`;
  DELETE FROM `bda_template_mapping_issue`;
  DELETE FROM `bda_template_binding`;
  WHILE EXISTS (SELECT 1 FROM `bda_study_document`) DO
    DELETE FROM `bda_study_document`
    WHERE NOT EXISTS (SELECT 1 FROM `bda_study_document` child
                      WHERE child.`previous_document_id` = `bda_study_document`.`document_id`);
    IF ROW_COUNT() = 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unresolved self-reference in bda_study_document';
    END IF;
  END WHILE;
  DELETE FROM `bda_analysis_code_trial_selection`;
  DELETE FROM `bda_analysis_code_assignment`;
  DELETE FROM `bda_word_program_map`;
  DELETE FROM `bda_template_marker_occurrence`;
  DELETE FROM `bda_template_comment_candidate`;
  WHILE EXISTS (SELECT 1 FROM `bda_template_block`) DO
    DELETE FROM `bda_template_block`
    WHERE NOT EXISTS (SELECT 1 FROM `bda_template_block` child
                      WHERE child.`parent_block_id` = `bda_template_block`.`block_id`);
    IF ROW_COUNT() = 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unresolved self-reference in bda_template_block';
    END IF;
  END WHILE;
  DELETE FROM `bda_study_user`;
  DELETE FROM `bda_study_resource_set`;
  DELETE FROM `bda_study_organization`;
  DELETE FROM `bda_study_members`;
  DELETE FROM `bda_study_clinical`;
  DELETE FROM `bda_plan_identity`;
  DELETE FROM `bda_mvr_draft`;
  WHILE EXISTS (SELECT 1 FROM `bda_analysis_code_trial`) DO
    DELETE FROM `bda_analysis_code_trial`
    WHERE NOT EXISTS (SELECT 1 FROM `bda_analysis_code_trial` child
                      WHERE child.`previous_trial_id` = `bda_analysis_code_trial`.`trial_id`);
    IF ROW_COUNT() = 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unresolved self-reference in bda_analysis_code_trial';
    END IF;
  END WHILE;
  WHILE EXISTS (SELECT 1 FROM `bda_analysis_assignment_set`) DO
    DELETE FROM `bda_analysis_assignment_set`
    WHERE NOT EXISTS (SELECT 1 FROM `bda_analysis_assignment_set` child
                      WHERE child.`previous_set_id` = `bda_analysis_assignment_set`.`assignment_set_id`);
    IF ROW_COUNT() = 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unresolved self-reference in bda_analysis_assignment_set';
    END IF;
  END WHILE;
  DELETE FROM `bda_word_program_rule`;
  DELETE FROM `bda_word_program_comment`;
  WHILE EXISTS (SELECT 1 FROM `bda_template_section`) DO
    DELETE FROM `bda_template_section`
    WHERE NOT EXISTS (SELECT 1 FROM `bda_template_section` child
                      WHERE child.`parent_id` = `bda_template_section`.`section_id`);
    IF ROW_COUNT() = 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unresolved self-reference in bda_template_section';
    END IF;
  END WHILE;
  DELETE FROM `bda_template_comment_batch`;
  DELETE FROM `bda_template_binding_group`;
  DELETE FROM `bda_template_asset`;
  DELETE FROM `bda_study`;
  DELETE FROM `bda_project_user_assignment`;
  DELETE FROM `bda_project_organization_use`;
  DELETE FROM `bda_project_code_use`;
  DELETE FROM `bda_mapping_source`;
  DELETE FROM `bda_mapping_snapshot`;
  DELETE FROM `bda_mapping_batch`;
  DELETE FROM `bda_field_dependency`;
  DELETE FROM `bda_analysis_seed_batch`;
  DELETE FROM `bda_analysis_code_rule_ref`;
  DELETE FROM `bda_project`;
  DELETE FROM `bda_document_template`;

  DELETE s FROM bda_storage_object s JOIN bda_reset_blob_ids t ON t.object_id = s.object_id;
  SET removed_blobs = ROW_COUNT();
  COMMIT;

  DROP TEMPORARY TABLE bda_reset_change_ids;
  DROP TEMPORARY TABLE bda_reset_blob_ids;
  SELECT (SELECT COUNT(*) FROM bda_project) AS projects_remaining,
         (SELECT COUNT(*) FROM bda_study) AS studies_remaining,
         (SELECT COUNT(*) FROM bda_document_template) AS templates_remaining,
         removed_blobs AS document_blobs_removed;
END//
DELIMITER ;

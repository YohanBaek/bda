-- MariaDB. Create the current BDA schema in an empty database (reference: 15f2865, V59).
-- Database accounts and privileges are provisioned separately.
SET NAMES utf8mb4;
SET SESSION time_zone = '+00:00';
DELIMITER //
BEGIN NOT ATOMIC
  IF @bda_target_schema IS NULL OR DATABASE() IS NULL
     OR BINARY DATABASE() <> BINARY @bda_target_schema THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Set @bda_target_schema to the selected database name';
  END IF;
  IF EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Select an empty database for schema creation';
  END IF;
END//
DELIMITER ;

CREATE TABLE `ba_ai_crm_mappings` (
  `source_type` varchar(12) NOT NULL,
  `source_key` varchar(100) NOT NULL,
  `target_id` varchar(36) NOT NULL,
  `imported_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`source_type`,`source_key`),
  UNIQUE KEY `source_type` (`source_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_import_runs` (
  `run_id` varchar(36) NOT NULL,
  `source_label` varchar(100) NOT NULL,
  `requested_by` varchar(50) NOT NULL,
  `services_added` int(11) NOT NULL,
  `models_added` int(11) NOT NULL,
  `services_skipped` int(11) NOT NULL,
  `models_skipped` int(11) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`run_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_services` (
  `service_id` varchar(36) NOT NULL,
  `service_code` varchar(40) NOT NULL,
  `service_name` varchar(100) NOT NULL,
  `provider_type` varchar(30) NOT NULL,
  `adapter_type` varchar(30) NOT NULL,
  `service_kind` varchar(12) NOT NULL,
  `base_url` varchar(300) NOT NULL,
  `docs_url` varchar(300) NOT NULL DEFAULT '',
  `pricing_url` varchar(300) NOT NULL DEFAULT '',
  `auth_type` varchar(12) NOT NULL,
  `credential_ref` text DEFAULT NULL,
  `credential_revision` bigint(20) NOT NULL DEFAULT 0,
  `connect_timeout_ms` int(11) NOT NULL DEFAULT 5000,
  `read_timeout_ms` int(11) NOT NULL DEFAULT 180000,
  `enabled` tinyint(1) NOT NULL DEFAULT 0,
  `external_transfer_allowed` tinyint(1) NOT NULL DEFAULT 0,
  `policy_verified_at` date DEFAULT NULL,
  `memo` varchar(1000) NOT NULL DEFAULT '',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `settings_revision` bigint(20) NOT NULL DEFAULT 0,
  `connection_status` varchar(30) NOT NULL DEFAULT 'UNKNOWN',
  `auth_status` varchar(30) NOT NULL DEFAULT 'UNKNOWN',
  `last_checked_at` timestamp NULL DEFAULT NULL,
  `last_sync_at` timestamp NULL DEFAULT NULL,
  `last_sync_status` varchar(30) NOT NULL DEFAULT 'NONE',
  `last_sync_summary` varchar(500) NOT NULL DEFAULT '',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`service_id`),
  UNIQUE KEY `service_code` (`service_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_audit_events` (
  `event_id` varchar(36) NOT NULL,
  `actor_id` varchar(50) NOT NULL,
  `action` varchar(60) NOT NULL,
  `target_type` varchar(30) NOT NULL,
  `target_id` varchar(80) NOT NULL,
  `summary` varchar(500) NOT NULL,
  `reason` varchar(300) NOT NULL,
  `recorded_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_kind` (
  `code` varchar(24) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_revision_status` (
  `code` varchar(20) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_binding_status` (
  `code` varchar(16) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_block_content_policy` (
  `code` varchar(20) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_comment_candidate_category` (
  `code` varchar(30) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_status` (
  `code` varchar(16) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_type` (
  `code` varchar(40) NOT NULL,
  `legacy_code` varchar(8) NOT NULL,
  `display_name_ko` varchar(100) NOT NULL,
  `display_name_en` varchar(150) NOT NULL,
  `enabled` tinyint(1) NOT NULL,
  `description` varchar(500) NOT NULL,
  PRIMARY KEY (`code`),
  UNIQUE KEY `legacy_code` (`legacy_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_field_catalog_revision` (
  `catalog_revision_id` varchar(36) NOT NULL,
  `revision_no` bigint(20) NOT NULL,
  `definition_count` int(11) NOT NULL,
  `content_json` longtext NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `publication_reason` varchar(300) NOT NULL,
  `created_by` varchar(50) DEFAULT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`catalog_revision_id`),
  UNIQUE KEY `revision_no` (`revision_no`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`definition_count` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_field_definition` (
  `field_key` varchar(100) NOT NULL,
  `label` varchar(150) NOT NULL,
  `value_type` varchar(16) NOT NULL,
  `authority_type` varchar(24) NOT NULL,
  `authority_path` varchar(100) NOT NULL,
  `dimension_code` varchar(20) NOT NULL DEFAULT '',
  `na_allowed` tinyint(1) NOT NULL DEFAULT 0,
  `required_value` tinyint(1) NOT NULL DEFAULT 0,
  `editable` tinyint(1) NOT NULL DEFAULT 0,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `physical_source_path` varchar(150) DEFAULT NULL,
  `read_adapter_id` varchar(40) DEFAULT NULL,
  `selector_json` text DEFAULT NULL,
  `field_definition_id` varchar(36) NOT NULL,
  `immutable_allocation_key` varchar(200) NOT NULL,
  PRIMARY KEY (`field_key`),
  UNIQUE KEY `uq_field_stable_id` (`field_definition_id`),
  UNIQUE KEY `uq_field_allocation` (`immutable_allocation_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_field_value_state` (
  `code` varchar(20) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mvr_report_kind` (
  `code` varchar(12) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_organization` (
  `organization_id` varchar(36) NOT NULL,
  `organization_code` varchar(40) NOT NULL,
  `name_ko` varchar(150) NOT NULL,
  `name_en` varchar(200) NOT NULL,
  `address` varchar(500) NOT NULL DEFAULT '',
  `phone` varchar(80) NOT NULL DEFAULT '',
  `website` varchar(250) NOT NULL DEFAULT '',
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `organization_type` varchar(1) DEFAULT NULL,
  `organization_number` varchar(3) DEFAULT NULL,
  `address_en` varchar(500) NOT NULL DEFAULT '',
  PRIMARY KEY (`organization_id`),
  UNIQUE KEY `organization_code` (`organization_code`),
  UNIQUE KEY `uq_bda_organization_type_number` (`organization_type`,`organization_number`),
  CONSTRAINT `ck_bda_organization_typed_code` CHECK (`organization_type` is null and `organization_number` is null or `organization_type` is not null and `organization_number` is not null and case `organization_type` when 'S' then 1 when 'B' then 1 else 0 end = 1 and char_length(`organization_number`) = 3 and substr(`organization_number`,1,1) between '0' and '9' and substr(`organization_number`,2,1) between '0' and '9' and substr(`organization_number`,3,1) between '0' and '9' and `organization_code` = concat(`organization_type`,`organization_number`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_type` (
  `code` varchar(2) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_mapping_layer` (
  `code` varchar(24) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_result_qualifier` (
  `code` varchar(12) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_source_mode` (
  `code` varchar(16) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_validation_state` (
  `code` varchar(24) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_value_type` (
  `code` varchar(16) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resolution_status` (
  `code` varchar(16) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resource` (
  `resource_id` varchar(36) NOT NULL,
  `resource_key` varchar(50) NOT NULL,
  `resource_kind` varchar(20) NOT NULL,
  `state` varchar(12) NOT NULL DEFAULT 'ACTIVE',
  `current_revision_id` varchar(36) DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`resource_id`),
  UNIQUE KEY `resource_key` (`resource_key`),
  KEY `resource_id` (`resource_id`,`current_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_section_data_status` (
  `code` varchar(24) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_storage_object` (
  `object_id` varchar(36) NOT NULL,
  `content` longblob NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `byte_size` bigint(20) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`object_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_status` (
  `code` varchar(16) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_status` (
  `code` varchar(12) NOT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `management_lock` (
  `lock_id` int(11) NOT NULL,
  PRIMARY KEY (`lock_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `signature_state_types` (
  `state` varchar(12) NOT NULL,
  PRIMARY KEY (`state`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `system_access_logs` (
  `log_id` varchar(36) NOT NULL,
  `user_id` varchar(50) NOT NULL,
  `event_type` varchar(30) NOT NULL,
  `path` varchar(180) NOT NULL,
  `http_status` int(11) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `menu_name` varchar(80) NOT NULL DEFAULT '',
  `request_method` varchar(10) NOT NULL DEFAULT '',
  `result` varchar(12) NOT NULL DEFAULT '',
  `client_ip` varchar(64) NOT NULL DEFAULT '',
  `user_agent` varchar(500) NOT NULL DEFAULT '',
  PRIMARY KEY (`log_id`),
  KEY `ix_access_created_id` (`created_at`,`log_id`),
  KEY `ix_access_user_created` (`user_id`,`created_at`),
  KEY `ix_access_event_result` (`event_type`,`result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `system_action_types` (
  `action_code` varchar(12) NOT NULL,
  PRIMARY KEY (`action_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `system_codes` (
  `code_id` varchar(36) NOT NULL,
  `group_code` varchar(40) NOT NULL,
  `group_name` varchar(80) NOT NULL,
  `code_value` varchar(40) NOT NULL,
  `code_name` varchar(100) NOT NULL,
  `sort_order` int(11) NOT NULL DEFAULT 0,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`code_id`),
  UNIQUE KEY `group_code` (`group_code`,`code_value`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `system_menus` (
  `menu_id` varchar(30) NOT NULL,
  `menu_name` varchar(80) NOT NULL,
  `menu_url` varchar(150) NOT NULL,
  `required_role` varchar(30) NOT NULL,
  `sort_order` int(11) NOT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `menu_group` varchar(40) NOT NULL DEFAULT '시스템 관리',
  `icon` varchar(20) NOT NULL DEFAULT '◫',
  PRIMARY KEY (`menu_id`),
  UNIQUE KEY `menu_url` (`menu_url`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `system_role_types` (
  `role_code` varchar(30) NOT NULL,
  PRIMARY KEY (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_models` (
  `model_id` varchar(36) NOT NULL,
  `service_id` varchar(36) NOT NULL,
  `model_code` varchar(200) NOT NULL,
  `display_name` varchar(200) NOT NULL,
  `registration_origin` varchar(12) NOT NULL,
  `provider_availability` varchar(20) NOT NULL DEFAULT 'UNKNOWN',
  `provider_display_name` varchar(200) NOT NULL DEFAULT '',
  `provider_input_limit` int(11) DEFAULT NULL,
  `provider_output_limit` int(11) DEFAULT NULL,
  `text_generation_supported` tinyint(1) DEFAULT NULL,
  `last_discovered_at` timestamp NULL DEFAULT NULL,
  `last_sync_job_id` varchar(36) DEFAULT NULL,
  `billing_type` varchar(20) NOT NULL DEFAULT 'UNKNOWN',
  `enabled` tinyint(1) NOT NULL DEFAULT 0,
  `max_output_tokens` int(11) NOT NULL DEFAULT 512,
  `temperature` decimal(4,2) NOT NULL DEFAULT 0.10,
  `json_mode` varchar(20) NOT NULL DEFAULT 'NONE',
  `thinking_mode` varchar(20) NOT NULL DEFAULT 'UNSUPPORTED',
  `quota_description` varchar(1000) NOT NULL DEFAULT '',
  `generation_test_status` varchar(20) NOT NULL DEFAULT 'NONE',
  `generation_tested_at` timestamp NULL DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `default_model` tinyint(1) NOT NULL DEFAULT 0,
  `context_window_tokens` int(11) DEFAULT NULL,
  `provider_metadata_json` text DEFAULT NULL,
  `allowed_options_json` text DEFAULT NULL,
  `price_verified_at` date DEFAULT NULL,
  `newsletter_enabled` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`model_id`),
  UNIQUE KEY `service_id` (`service_id`,`model_code`),
  UNIQUE KEY `service_id_2` (`service_id`,`model_id`),
  CONSTRAINT `ba_ai_models_ibfk_1` FOREIGN KEY (`service_id`) REFERENCES `ba_ai_services` (`service_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_service_job_locks` (
  `service_id` varchar(36) NOT NULL,
  `active_job_id` varchar(36) DEFAULT NULL,
  `lease_until` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`service_id`),
  CONSTRAINT `ba_ai_service_job_locks_ibfk_1` FOREIGN KEY (`service_id`) REFERENCES `ba_ai_services` (`service_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_field_alias` (
  `alias_path` varchar(150) NOT NULL,
  `field_definition_id` varchar(36) NOT NULL,
  `state` varchar(12) NOT NULL,
  `created_by` varchar(50) DEFAULT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `retired_at_utc` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`alias_path`),
  KEY `idx_field_alias_owner` (`field_definition_id`,`state`),
  CONSTRAINT `bda_field_alias_ibfk_1` FOREIGN KEY (`field_definition_id`) REFERENCES `bda_field_definition` (`field_definition_id`),
  CONSTRAINT `ck_field_alias_state` CHECK (case `state` when 'ACTIVE' then 1 when 'RETIRED' then 1 else 0 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_field_catalog_entry` (
  `catalog_revision_id` varchar(36) NOT NULL,
  `field_definition_id` varchar(36) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `snapshot_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  PRIMARY KEY (`catalog_revision_id`,`field_definition_id`),
  UNIQUE KEY `catalog_revision_id` (`catalog_revision_id`,`field_definition_id`,`field_key`),
  KEY `field_definition_id` (`field_definition_id`),
  KEY `idx_catalog_entry_key` (`catalog_revision_id`,`field_key`),
  CONSTRAINT `bda_field_catalog_entry_ibfk_1` FOREIGN KEY (`catalog_revision_id`) REFERENCES `bda_field_catalog_revision` (`catalog_revision_id`),
  CONSTRAINT `bda_field_catalog_entry_ibfk_2` FOREIGN KEY (`field_definition_id`) REFERENCES `bda_field_definition` (`field_definition_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_role_policy` (
  `role_code_id` varchar(36) NOT NULL,
  `max_active_assignees` int(11) DEFAULT NULL,
  PRIMARY KEY (`role_code_id`),
  CONSTRAINT `bda_project_role_policy_ibfk_1` FOREIGN KEY (`role_code_id`) REFERENCES `system_codes` (`code_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`max_active_assignees` is null or `max_active_assignees` >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_field` (
  `field_key` varchar(100) NOT NULL,
  `label` varchar(150) NOT NULL,
  `value_type` varchar(16) NOT NULL,
  `source_mode` varchar(16) NOT NULL,
  `actual_field_key` varchar(100) DEFAULT NULL,
  `sort_order` int(11) NOT NULL,
  PRIMARY KEY (`field_key`),
  KEY `value_type` (`value_type`),
  KEY `source_mode` (`source_mode`),
  CONSTRAINT `bda_report_field_ibfk_1` FOREIGN KEY (`value_type`) REFERENCES `bda_report_value_type` (`code`),
  CONSTRAINT `bda_report_field_ibfk_2` FOREIGN KEY (`source_mode`) REFERENCES `bda_report_source_mode` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resolution_type` (
  `code` varchar(12) NOT NULL,
  `menu_id` varchar(40) NOT NULL,
  PRIMARY KEY (`code`),
  KEY `menu_id` (`menu_id`),
  CONSTRAINT `bda_resolution_type_ibfk_1` FOREIGN KEY (`menu_id`) REFERENCES `system_menus` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resource_lot` (
  `lot_id` varchar(36) NOT NULL,
  `resource_id` varchar(36) NOT NULL,
  `lot_key` varchar(80) NOT NULL,
  `state` varchar(12) NOT NULL DEFAULT 'ACTIVE',
  `current_revision_id` varchar(36) DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`lot_id`),
  UNIQUE KEY `resource_id` (`resource_id`,`lot_key`),
  UNIQUE KEY `resource_id_2` (`resource_id`,`lot_id`),
  KEY `lot_id` (`lot_id`,`current_revision_id`),
  CONSTRAINT `bda_resource_lot_ibfk_1` FOREIGN KEY (`resource_id`) REFERENCES `bda_resource` (`resource_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `users` (
  `user_id` varchar(50) NOT NULL,
  `password` varchar(100) NOT NULL,
  `user_name` varchar(80) NOT NULL,
  `email` varchar(150) NOT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `must_change_password` tinyint(1) NOT NULL DEFAULT 1,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `auth_epoch` bigint(20) NOT NULL DEFAULT 0,
  `signature_revision` bigint(20) NOT NULL DEFAULT 0,
  `failed_count` int(11) NOT NULL DEFAULT 0,
  `locked_until` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `invitation_pending` tinyint(1) NOT NULL DEFAULT 0,
  `department_name` varchar(100) NOT NULL DEFAULT '',
  `team_name` varchar(100) NOT NULL DEFAULT '',
  `position_code_id` varchar(36) DEFAULT NULL,
  `grade_code_id` varchar(36) DEFAULT NULL,
  `job_duty` varchar(500) NOT NULL DEFAULT '',
  `hire_date` date DEFAULT NULL,
  `is_resigned` tinyint(1) NOT NULL DEFAULT 0,
  `resignation_date` date DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  `updated_at_utc` timestamp NULL DEFAULT NULL,
  `department_code_id` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  KEY `position_code_id` (`position_code_id`),
  KEY `grade_code_id` (`grade_code_id`),
  KEY `updated_by` (`updated_by`),
  KEY `fk_user_department_code` (`department_code_id`),
  CONSTRAINT `fk_user_department_code` FOREIGN KEY (`department_code_id`) REFERENCES `system_codes` (`code_id`),
  CONSTRAINT `users_ibfk_1` FOREIGN KEY (`position_code_id`) REFERENCES `system_codes` (`code_id`),
  CONSTRAINT `users_ibfk_2` FOREIGN KEY (`grade_code_id`) REFERENCES `system_codes` (`code_id`),
  CONSTRAINT `users_ibfk_3` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `ck_user_employment` CHECK ((`is_resigned` = 0 or `resignation_date` is not null) and (`hire_date` is null or `resignation_date` is null or `hire_date` <= `resignation_date`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_model_policies` (
  `task_code` varchar(30) NOT NULL,
  `service_id` varchar(36) DEFAULT NULL,
  `model_id` varchar(36) DEFAULT NULL,
  `allow_paid` tinyint(1) NOT NULL DEFAULT 0,
  `max_output_tokens` int(11) NOT NULL DEFAULT 32,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`task_code`),
  KEY `service_id` (`service_id`,`model_id`),
  CONSTRAINT `ba_ai_model_policies_ibfk_1` FOREIGN KEY (`service_id`, `model_id`) REFERENCES `ba_ai_models` (`service_id`, `model_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_sync_jobs` (
  `job_id` varchar(36) NOT NULL,
  `service_id` varchar(36) NOT NULL,
  `job_kind` varchar(12) NOT NULL,
  `model_id` varchar(36) DEFAULT NULL,
  `settings_revision` bigint(20) NOT NULL,
  `service_revision` bigint(20) NOT NULL,
  `credential_revision` bigint(20) NOT NULL,
  `model_revision` bigint(20) DEFAULT NULL,
  `trigger_type` varchar(12) NOT NULL,
  `state` varchar(20) NOT NULL,
  `requested_by` varchar(50) NOT NULL,
  `discovered_count` int(11) NOT NULL DEFAULT 0,
  `inserted_count` int(11) NOT NULL DEFAULT 0,
  `updated_count` int(11) NOT NULL DEFAULT 0,
  `not_listed_count` int(11) NOT NULL DEFAULT 0,
  `page_count` int(11) NOT NULL DEFAULT 0,
  `message` varchar(500) NOT NULL DEFAULT '',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `started_at` timestamp NULL DEFAULT NULL,
  `finished_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`job_id`),
  KEY `service_id` (`service_id`,`model_id`),
  KEY `ix_ai_jobs_service_created` (`service_id`,`created_at`),
  CONSTRAINT `ba_ai_sync_jobs_ibfk_1` FOREIGN KEY (`service_id`) REFERENCES `ba_ai_services` (`service_id`),
  CONSTRAINT `ba_ai_sync_jobs_ibfk_2` FOREIGN KEY (`service_id`, `model_id`) REFERENCES `ba_ai_models` (`service_id`, `model_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_group` (
  `group_id` varchar(36) NOT NULL,
  `group_key` varchar(40) NOT NULL,
  `name_ko` varchar(100) NOT NULL,
  `field_key` varchar(100) DEFAULT NULL,
  `selection_mode` varchar(12) NOT NULL DEFAULT 'SINGLE',
  `scope_policy` varchar(12) NOT NULL DEFAULT 'PROJECT',
  `allow_not_applicable` tinyint(1) NOT NULL DEFAULT 0,
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `test_only` tinyint(1) NOT NULL DEFAULT 1,
  `approved_by` varchar(50) DEFAULT NULL,
  `approved_at` timestamp NULL DEFAULT NULL,
  `source_hash` varchar(64) NOT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `created_by` varchar(50) NOT NULL DEFAULT 'SYSTEM_MIGRATION',
  `last_edited_by` varchar(50) NOT NULL DEFAULT 'SYSTEM_MIGRATION',
  `submitted_by` varchar(50) DEFAULT NULL,
  `submitted_at` timestamp NULL DEFAULT NULL,
  `review_hash` varchar(64) DEFAULT NULL,
  `state` varchar(12) NOT NULL DEFAULT 'ACTIVE',
  `deleted_by` varchar(50) DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`group_id`),
  UNIQUE KEY `group_key` (`group_key`),
  UNIQUE KEY `uq_analysis_group_field` (`field_key`),
  KEY `status` (`status`),
  KEY `approved_by` (`approved_by`),
  KEY `submitted_by` (`submitted_by`),
  KEY `deleted_by` (`deleted_by`),
  CONSTRAINT `bda_analysis_code_group_ibfk_1` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_analysis_code_group_ibfk_2` FOREIGN KEY (`status`) REFERENCES `bda_analysis_revision_status` (`code`),
  CONSTRAINT `bda_analysis_code_group_ibfk_3` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_analysis_code_group_ibfk_4` FOREIGN KEY (`submitted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_analysis_code_group_ibfk_5` FOREIGN KEY (`deleted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `ck_code_group_state` CHECK (case `state` when 'ACTIVE' then 1 when 'INACTIVE' then 1 when 'DELETED' then 1 else 0 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_template` (
  `template_id` varchar(36) NOT NULL,
  `document_type` varchar(40) NOT NULL,
  `form_no` varchar(80) NOT NULL,
  `effective_date` date NOT NULL,
  `template_revision` int(11) NOT NULL,
  `status` varchar(12) NOT NULL DEFAULT 'DRAFT',
  `storage_object_id` varchar(36) NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `file_name` varchar(200) NOT NULL,
  `section_count` int(11) NOT NULL,
  `inspection_json` text NOT NULL,
  `inspection_status` varchar(16) NOT NULL DEFAULT 'CLEARED',
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `approved_by` varchar(50) DEFAULT NULL,
  `approved_at` timestamp NULL DEFAULT NULL,
  `valid_from` date DEFAULT NULL,
  `valid_to` date DEFAULT NULL,
  `outline_revision` bigint(20) NOT NULL DEFAULT 0,
  `test_enabled` tinyint(1) NOT NULL DEFAULT 0,
  `contract_version` varchar(16) NOT NULL DEFAULT 'LEGACY',
  `mapping_approval_state` varchar(24) NOT NULL DEFAULT 'DRAFT',
  `mapping_scope` varchar(24) NOT NULL DEFAULT 'UNASSESSED',
  `lifecycle_state` varchar(16) NOT NULL DEFAULT 'UNASSESSED',
  `official_release_allowed` tinyint(1) NOT NULL DEFAULT 0,
  `scan_revision` bigint(20) NOT NULL DEFAULT 0,
  `scan_summary_json` text DEFAULT NULL,
  PRIMARY KEY (`template_id`),
  UNIQUE KEY `document_type` (`document_type`,`form_no`,`effective_date`,`template_revision`),
  KEY `status` (`status`),
  KEY `storage_object_id` (`storage_object_id`),
  KEY `created_by` (`created_by`),
  KEY `approved_by` (`approved_by`),
  CONSTRAINT `bda_document_template_ibfk_1` FOREIGN KEY (`document_type`) REFERENCES `bda_document_type` (`code`),
  CONSTRAINT `bda_document_template_ibfk_2` FOREIGN KEY (`status`) REFERENCES `bda_template_status` (`code`),
  CONSTRAINT `bda_document_template_ibfk_3` FOREIGN KEY (`storage_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_document_template_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_document_template_ibfk_5` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`template_revision` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_role_separation` (
  `first_role_id` varchar(36) NOT NULL,
  `second_role_id` varchar(36) NOT NULL,
  PRIMARY KEY (`first_role_id`,`second_role_id`),
  KEY `second_role_id` (`second_role_id`),
  CONSTRAINT `bda_project_role_separation_ibfk_1` FOREIGN KEY (`first_role_id`) REFERENCES `bda_project_role_policy` (`role_code_id`),
  CONSTRAINT `bda_project_role_separation_ibfk_2` FOREIGN KEY (`second_role_id`) REFERENCES `bda_project_role_policy` (`role_code_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`first_role_id` <> `second_role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_reset_execution` (
  `reset_id` varchar(36) NOT NULL,
  `scope` varchar(80) NOT NULL,
  `backup_sha256` varchar(64) DEFAULT NULL,
  `counts_json` text NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `reason` varchar(300) NOT NULL,
  `backup_mode` varchar(24) NOT NULL DEFAULT 'BACKUP_REFERENCE',
  PRIMARY KEY (`reset_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_reset_execution_ibfk_1` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `ck_reset_backup_mode` CHECK (`backup_mode` = 'NONE_USER_REQUEST' and `backup_sha256` is null or `backup_mode` = 'BACKUP_REFERENCE' and `backup_sha256` is not null)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resource_lot_revision` (
  `lot_revision_id` varchar(36) NOT NULL,
  `lot_id` varchar(36) NOT NULL,
  `revision_no` int(11) NOT NULL,
  `content_json` text NOT NULL,
  `content_hash` varchar(64) NOT NULL,
  `change_reason` varchar(300) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`lot_revision_id`),
  UNIQUE KEY `lot_id` (`lot_id`,`revision_no`),
  UNIQUE KEY `lot_id_2` (`lot_id`,`lot_revision_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_resource_lot_revision_ibfk_1` FOREIGN KEY (`lot_id`) REFERENCES `bda_resource_lot` (`lot_id`),
  CONSTRAINT `bda_resource_lot_revision_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resource_revision` (
  `resource_revision_id` varchar(36) NOT NULL,
  `resource_id` varchar(36) NOT NULL,
  `revision_no` int(11) NOT NULL,
  `content_json` text NOT NULL,
  `content_hash` varchar(64) NOT NULL,
  `change_reason` varchar(300) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`resource_revision_id`),
  UNIQUE KEY `resource_id` (`resource_id`,`revision_no`),
  UNIQUE KEY `resource_id_2` (`resource_id`,`resource_revision_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_resource_revision_ibfk_1` FOREIGN KEY (`resource_id`) REFERENCES `bda_resource` (`resource_id`),
  CONSTRAINT `bda_resource_revision_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `system_notices` (
  `notice_id` varchar(36) NOT NULL,
  `title` varchar(200) NOT NULL,
  `content` text NOT NULL,
  `author_id` varchar(50) NOT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `start_date` date NOT NULL,
  `end_date` date DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `is_pinned` tinyint(1) NOT NULL DEFAULT 0,
  `is_popup` tinyint(1) NOT NULL DEFAULT 0,
  `view_count` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`notice_id`),
  KEY `author_id` (`author_id`),
  KEY `ix_notice_publication` (`is_active`,`start_date`,`end_date`),
  CONSTRAINT `system_notices_ibfk_1` FOREIGN KEY (`author_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `user_invitations` (
  `user_id` varchar(50) NOT NULL,
  `token_hash` varchar(64) NOT NULL,
  `email` varchar(150) NOT NULL,
  `auth_epoch` bigint(20) NOT NULL,
  `expires_at` timestamp NOT NULL,
  `issued_at` timestamp NOT NULL,
  `consumed_at` timestamp NULL DEFAULT NULL,
  `delivery_status` varchar(30) NOT NULL,
  `purpose` varchar(20) NOT NULL DEFAULT 'INVITATION',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `token_hash` (`token_hash`),
  CONSTRAINT `user_invitations_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `user_menu_action_permissions` (
  `user_id` varchar(50) NOT NULL,
  `menu_id` varchar(30) NOT NULL,
  `action_code` varchar(12) NOT NULL,
  PRIMARY KEY (`user_id`,`menu_id`,`action_code`),
  KEY `menu_id` (`menu_id`),
  KEY `action_code` (`action_code`),
  CONSTRAINT `user_menu_action_permissions_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `user_menu_action_permissions_ibfk_2` FOREIGN KEY (`menu_id`) REFERENCES `system_menus` (`menu_id`),
  CONSTRAINT `user_menu_action_permissions_ibfk_3` FOREIGN KEY (`action_code`) REFERENCES `system_action_types` (`action_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `user_signature_versions` (
  `signature_id` varchar(36) NOT NULL,
  `user_id` varchar(50) NOT NULL,
  `signature_version` bigint(20) NOT NULL,
  `image_data` blob NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `width_px` int(11) NOT NULL,
  `height_px` int(11) NOT NULL,
  `state` varchar(12) NOT NULL,
  `reason` varchar(300) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`signature_id`),
  UNIQUE KEY `user_id` (`user_id`,`signature_version`),
  KEY `state` (`state`),
  CONSTRAINT `user_signature_versions_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `user_signature_versions_ibfk_2` FOREIGN KEY (`state`) REFERENCES `signature_state_types` (`state`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `user_system_roles` (
  `user_id` varchar(50) NOT NULL,
  `role_code` varchar(30) NOT NULL,
  PRIMARY KEY (`user_id`,`role_code`),
  KEY `role_code` (`role_code`),
  CONSTRAINT `user_system_roles_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `user_system_roles_ibfk_2` FOREIGN KEY (`role_code`) REFERENCES `system_role_types` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ba_ai_generation_tests` (
  `test_id` varchar(36) NOT NULL,
  `job_id` varchar(36) NOT NULL,
  `service_id` varchar(36) NOT NULL,
  `model_id` varchar(36) NOT NULL,
  `settings_revision` bigint(20) NOT NULL,
  `credential_revision` bigint(20) NOT NULL,
  `model_revision` bigint(20) NOT NULL,
  `state` varchar(20) NOT NULL,
  `response_hash` varchar(64) DEFAULT NULL,
  `tested_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`test_id`),
  UNIQUE KEY `job_id` (`job_id`),
  KEY `service_id` (`service_id`,`model_id`),
  CONSTRAINT `ba_ai_generation_tests_ibfk_1` FOREIGN KEY (`job_id`) REFERENCES `ba_ai_sync_jobs` (`job_id`),
  CONSTRAINT `ba_ai_generation_tests_ibfk_2` FOREIGN KEY (`service_id`, `model_id`) REFERENCES `ba_ai_models` (`service_id`, `model_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_item` (
  `item_id` varchar(36) NOT NULL,
  `group_id` varchar(36) NOT NULL,
  `item_key` varchar(50) NOT NULL,
  `current_revision_id` varchar(36) DEFAULT NULL,
  `sort_order` int(11) NOT NULL DEFAULT 0,
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `approved_revision_id` varchar(36) DEFAULT NULL,
  `state` varchar(12) NOT NULL DEFAULT 'ACTIVE',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `current_content_hash` varchar(64) DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `deleted_by` varchar(50) DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`item_id`),
  UNIQUE KEY `group_id` (`group_id`,`item_key`),
  UNIQUE KEY `uq_analysis_item_group_owner` (`group_id`,`item_id`),
  KEY `status` (`status`),
  KEY `fk_bda_analysis_current_revision` (`item_id`,`current_revision_id`),
  KEY `fk_analysis_approved_owner` (`item_id`,`approved_revision_id`),
  KEY `updated_by` (`updated_by`),
  KEY `deleted_by` (`deleted_by`),
  CONSTRAINT `bda_analysis_code_item_ibfk_1` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`),
  CONSTRAINT `bda_analysis_code_item_ibfk_2` FOREIGN KEY (`status`) REFERENCES `bda_analysis_revision_status` (`code`),
  CONSTRAINT `bda_analysis_code_item_ibfk_3` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_analysis_code_item_ibfk_4` FOREIGN KEY (`deleted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `ck_code_item_state` CHECK (case `state` when 'ACTIVE' then 1 when 'INACTIVE' then 1 when 'DELETED' then 1 else 0 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_seed_batch` (
  `seed_id` varchar(36) NOT NULL,
  `profile_code` varchar(80) NOT NULL,
  `manifest_sha256` varchar(64) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `source_hash` varchar(64) NOT NULL,
  `manifest_object_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`seed_id`),
  UNIQUE KEY `profile_code` (`profile_code`),
  KEY `template_id` (`template_id`),
  KEY `manifest_object_id` (`manifest_object_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_analysis_seed_batch_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_analysis_seed_batch_ibfk_2` FOREIGN KEY (`manifest_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_analysis_seed_batch_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_field_dependency` (
  `dependency_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `source_field_key` varchar(100) NOT NULL,
  `derived_field_key` varchar(100) NOT NULL,
  `dependency_type` varchar(20) NOT NULL DEFAULT 'DISPLAY',
  `formula_version` varchar(80) NOT NULL DEFAULT '',
  `activation_condition` varchar(40) NOT NULL DEFAULT 'ALWAYS',
  PRIMARY KEY (`dependency_id`),
  UNIQUE KEY `template_id` (`template_id`,`source_field_key`,`derived_field_key`),
  KEY `source_field_key` (`source_field_key`),
  KEY `derived_field_key` (`derived_field_key`),
  CONSTRAINT `bda_field_dependency_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_field_dependency_ibfk_2` FOREIGN KEY (`source_field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_field_dependency_ibfk_3` FOREIGN KEY (`derived_field_key`) REFERENCES `bda_field_definition` (`field_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mapping_batch` (
  `batch_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `profile_code` varchar(80) NOT NULL,
  `manifest_sha256` varchar(64) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PROPOSED',
  `issues_json` text NOT NULL,
  `coverage_json` text NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`batch_id`),
  UNIQUE KEY `template_id` (`template_id`,`profile_code`),
  KEY `created_by` (`created_by`),
  KEY `ix_bda_mapping_batch_template` (`template_id`),
  CONSTRAINT `bda_mapping_batch_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_mapping_batch_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mapping_snapshot` (
  `mapping_snapshot_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `outline_revision` bigint(20) NOT NULL,
  `definition_hash` varchar(64) NOT NULL,
  `storage_object_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`mapping_snapshot_id`),
  UNIQUE KEY `template_id` (`template_id`,`outline_revision`,`definition_hash`),
  KEY `storage_object_id` (`storage_object_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_mapping_snapshot_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_mapping_snapshot_ibfk_2` FOREIGN KEY (`storage_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_mapping_snapshot_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mapping_source` (
  `source_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `source_key` varchar(80) NOT NULL,
  `source_role` varchar(40) NOT NULL,
  `file_name` varchar(250) NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `storage_object_id` varchar(36) NOT NULL,
  `metadata_json` text NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`source_id`),
  UNIQUE KEY `template_id` (`template_id`,`sha256`),
  KEY `storage_object_id` (`storage_object_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_mapping_source_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_mapping_source_ibfk_2` FOREIGN KEY (`storage_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_mapping_source_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_asset` (
  `asset_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `asset_role` varchar(40) NOT NULL,
  `part_name` varchar(250) NOT NULL,
  `sha256` varchar(64) NOT NULL,
  PRIMARY KEY (`asset_id`),
  UNIQUE KEY `template_id` (`template_id`,`part_name`),
  CONSTRAINT `bda_template_asset_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_binding_group` (
  `binding_group_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `binding_group_key` varchar(100) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `selector_json` text NOT NULL,
  `read_adapter_id` varchar(40) NOT NULL,
  `format_id` varchar(40) NOT NULL DEFAULT 'DEFAULT',
  `scope_semantics` varchar(200) NOT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `created_by` varchar(50) NOT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_by` varchar(50) NOT NULL,
  `updated_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `field_definition_id` varchar(36) DEFAULT NULL,
  `catalog_revision_id` varchar(36) DEFAULT NULL,
  `catalog_entry_hash` varchar(64) DEFAULT NULL,
  `verification_json` text DEFAULT NULL,
  `verification_hash` varchar(64) DEFAULT NULL,
  `verified_by` varchar(50) DEFAULT NULL,
  `verified_at_utc` timestamp NULL DEFAULT NULL,
  `review_reason` varchar(300) NOT NULL DEFAULT '',
  PRIMARY KEY (`binding_group_id`),
  UNIQUE KEY `template_id` (`template_id`,`binding_group_key`),
  UNIQUE KEY `template_id_2` (`template_id`,`binding_group_id`),
  KEY `field_key` (`field_key`),
  KEY `created_by` (`created_by`),
  KEY `updated_by` (`updated_by`),
  KEY `fk_binding_stable_catalog` (`catalog_revision_id`,`field_definition_id`,`field_key`),
  KEY `verified_by` (`verified_by`),
  CONSTRAINT `bda_template_binding_group_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_binding_group_ibfk_2` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_template_binding_group_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_template_binding_group_ibfk_4` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_template_binding_group_ibfk_5` FOREIGN KEY (`verified_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_binding_stable_catalog` FOREIGN KEY (`catalog_revision_id`, `field_definition_id`, `field_key`) REFERENCES `bda_field_catalog_entry` (`catalog_revision_id`, `field_definition_id`, `field_key`),
  CONSTRAINT `ck_binding_stable_pair` CHECK (`field_definition_id` is null and `catalog_revision_id` is null or `field_definition_id` is not null and `catalog_revision_id` is not null)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_comment_batch` (
  `batch_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `source_hash` varchar(64) NOT NULL,
  `comment_xml_hash` varchar(64) NOT NULL,
  `comment_xml_object_id` varchar(36) NOT NULL,
  `evidence_object_id` varchar(36) NOT NULL,
  `classification_sha256` varchar(64) NOT NULL,
  `extractor_version` varchar(40) NOT NULL,
  `summary_json` text NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`batch_id`),
  UNIQUE KEY `template_id` (`template_id`,`source_hash`,`extractor_version`),
  KEY `comment_xml_object_id` (`comment_xml_object_id`),
  KEY `evidence_object_id` (`evidence_object_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_template_comment_batch_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_comment_batch_ibfk_2` FOREIGN KEY (`comment_xml_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_template_comment_batch_ibfk_3` FOREIGN KEY (`evidence_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_template_comment_batch_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_section` (
  `section_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `section_key` varchar(80) NOT NULL,
  `anchor_start` varchar(500) NOT NULL,
  `anchor_end` varchar(500) NOT NULL,
  `condition_expression_id` varchar(80) DEFAULT NULL,
  `approved_content_profile` text DEFAULT NULL,
  `parent_id` varchar(36) DEFAULT NULL,
  `scope` varchar(16) NOT NULL DEFAULT 'BODY',
  `display_number` varchar(40) NOT NULL DEFAULT '',
  `title` varchar(250) NOT NULL DEFAULT '',
  `outline_level` int(11) NOT NULL DEFAULT 0,
  `sort_order` int(11) NOT NULL DEFAULT 0,
  `source_locator` varchar(200) NOT NULL DEFAULT '',
  `source_hash` varchar(64) NOT NULL DEFAULT '',
  `review_state` varchar(16) NOT NULL DEFAULT 'PROPOSED',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`section_id`),
  UNIQUE KEY `template_id` (`template_id`,`section_key`),
  KEY `parent_id` (`parent_id`),
  KEY `review_state` (`review_state`),
  CONSTRAINT `bda_template_section_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_section_ibfk_2` FOREIGN KEY (`parent_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_template_section_ibfk_3` FOREIGN KEY (`review_state`) REFERENCES `bda_binding_status` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_program_comment` (
  `template_id` varchar(36) NOT NULL,
  `comment_id` varchar(30) NOT NULL,
  `category` varchar(20) NOT NULL,
  `text_hash` varchar(64) NOT NULL,
  `remove_from_working` tinyint(1) NOT NULL DEFAULT 0,
  `classified_by` varchar(50) NOT NULL,
  `classified_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`template_id`,`comment_id`),
  KEY `classified_by` (`classified_by`),
  CONSTRAINT `bda_word_program_comment_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_word_program_comment_ibfk_2` FOREIGN KEY (`classified_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_item_revision` (
  `item_revision_id` varchar(36) NOT NULL,
  `item_id` varchar(36) NOT NULL,
  `revision_no` int(11) NOT NULL,
  `label_ko` varchar(150) NOT NULL,
  `label_en` varchar(150) NOT NULL,
  `output_ko` varchar(300) NOT NULL,
  `output_en` varchar(300) NOT NULL,
  `valid_from` date DEFAULT NULL,
  `valid_to` date DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `approved_by` varchar(50) DEFAULT NULL,
  `approved_at` timestamp NULL DEFAULT NULL,
  `attributes_json` text NOT NULL DEFAULT '{}',
  `content_hash` varchar(64) NOT NULL,
  `reason` varchar(300) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`item_revision_id`),
  UNIQUE KEY `item_id` (`item_id`,`revision_no`),
  UNIQUE KEY `item_id_2` (`item_id`,`item_revision_id`),
  KEY `status` (`status`),
  KEY `approved_by` (`approved_by`),
  CONSTRAINT `bda_analysis_code_item_revision_ibfk_1` FOREIGN KEY (`item_id`) REFERENCES `bda_analysis_code_item` (`item_id`),
  CONSTRAINT `bda_analysis_code_item_revision_ibfk_2` FOREIGN KEY (`status`) REFERENCES `bda_analysis_revision_status` (`code`),
  CONSTRAINT `bda_analysis_code_item_revision_ibfk_3` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`revision_no` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_rule_ref` (
  `reference_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `rule_key` varchar(150) NOT NULL,
  `group_id` varchar(36) NOT NULL,
  `item_id` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`reference_id`),
  UNIQUE KEY `template_id` (`template_id`,`rule_key`,`group_id`,`item_id`),
  KEY `group_id` (`group_id`,`item_id`),
  CONSTRAINT `bda_analysis_code_rule_ref_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_analysis_code_rule_ref_ibfk_2` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`),
  CONSTRAINT `bda_analysis_code_rule_ref_ibfk_3` FOREIGN KEY (`group_id`, `item_id`) REFERENCES `bda_analysis_code_item` (`group_id`, `item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_block` (
  `block_id` varchar(36) NOT NULL,
  `section_id` varchar(36) NOT NULL,
  `block_key` varchar(180) NOT NULL,
  `block_type` varchar(20) NOT NULL,
  `parent_block_id` varchar(36) DEFAULT NULL,
  `sort_order` int(11) NOT NULL,
  `label` varchar(250) NOT NULL,
  `source_locator` varchar(200) NOT NULL,
  `source_hash` varchar(64) NOT NULL,
  `preview_json` text NOT NULL,
  `anchor_kind` varchar(20) NOT NULL DEFAULT 'SOURCE_CANDIDATE',
  `anchor_id` varchar(150) NOT NULL DEFAULT '',
  `repeat_source` varchar(150) NOT NULL DEFAULT '',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `content_policy` varchar(20) NOT NULL DEFAULT 'UNCLASSIFIED',
  PRIMARY KEY (`block_id`),
  UNIQUE KEY `section_id` (`section_id`,`block_key`),
  KEY `parent_block_id` (`parent_block_id`),
  KEY `content_policy` (`content_policy`),
  CONSTRAINT `bda_template_block_ibfk_1` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_template_block_ibfk_2` FOREIGN KEY (`parent_block_id`) REFERENCES `bda_template_block` (`block_id`),
  CONSTRAINT `bda_template_block_ibfk_3` FOREIGN KEY (`content_policy`) REFERENCES `bda_block_content_policy` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_comment_candidate` (
  `candidate_id` varchar(36) NOT NULL,
  `batch_id` varchar(36) NOT NULL,
  `comment_id` varchar(30) NOT NULL,
  `category` varchar(30) NOT NULL,
  `comment_text` text NOT NULL,
  `locations_json` text NOT NULL,
  `basis` varchar(1000) NOT NULL,
  `approval_status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `assigned_to` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`candidate_id`),
  UNIQUE KEY `batch_id` (`batch_id`,`comment_id`),
  KEY `category` (`category`),
  KEY `approval_status` (`approval_status`),
  KEY `assigned_to` (`assigned_to`),
  CONSTRAINT `bda_template_comment_candidate_ibfk_1` FOREIGN KEY (`batch_id`) REFERENCES `bda_template_comment_batch` (`batch_id`),
  CONSTRAINT `bda_template_comment_candidate_ibfk_2` FOREIGN KEY (`category`) REFERENCES `bda_comment_candidate_category` (`code`),
  CONSTRAINT `bda_template_comment_candidate_ibfk_3` FOREIGN KEY (`approval_status`) REFERENCES `bda_analysis_revision_status` (`code`),
  CONSTRAINT `bda_template_comment_candidate_ibfk_4` FOREIGN KEY (`assigned_to`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_marker_occurrence` (
  `occurrence_id` varchar(64) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `story_part` varchar(150) NOT NULL,
  `xml_anchor` varchar(1000) NOT NULL,
  `raw_marker` varchar(2000) NOT NULL,
  `normalized_token` varchar(500) NOT NULL,
  `section_key` varchar(200) NOT NULL,
  `block_key` varchar(200) NOT NULL,
  `semantic_cohort` varchar(200) NOT NULL,
  `semantic_confirmed` tinyint(1) NOT NULL DEFAULT 0,
  `binding_group_id` varchar(36) DEFAULT NULL,
  `status` varchar(24) NOT NULL DEFAULT 'PENDING_FIELD',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `change_reason` varchar(300) NOT NULL DEFAULT '신규저장',
  `detector_version` varchar(64) DEFAULT NULL,
  `source_hash` varchar(64) DEFAULT NULL,
  `occurrence_fingerprint` varchar(64) DEFAULT NULL,
  `syntax_kind` varchar(24) DEFAULT NULL,
  `grammar_valid` tinyint(1) NOT NULL DEFAULT 0,
  `safety_code` varchar(48) DEFAULT NULL,
  `sdt_tag` varchar(200) DEFAULT NULL,
  `sdt_id` varchar(64) DEFAULT NULL,
  `existing_sdt` tinyint(1) NOT NULL DEFAULT 0,
  `text_run_count` int(11) NOT NULL DEFAULT 0,
  `position_json` text DEFAULT NULL,
  PRIMARY KEY (`occurrence_id`),
  UNIQUE KEY `uq_v071_occurrence` (`template_id`,`detector_version`,`occurrence_fingerprint`),
  KEY `template_id` (`template_id`,`binding_group_id`),
  KEY `idx_occurrence_template` (`template_id`,`status`),
  CONSTRAINT `bda_template_marker_occurrence_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_marker_occurrence_ibfk_2` FOREIGN KEY (`template_id`, `binding_group_id`) REFERENCES `bda_template_binding_group` (`template_id`, `binding_group_id`),
  CONSTRAINT `ck_occurrence_states_v071` CHECK (case `status` when 'PENDING_FIELD' then 1 when 'PENDING_REPEAT' then 1 when 'PENDING_CONDITION' then 1 when 'TOC_ONLY' then 1 when 'FIXED_TEXT' then 1 when 'MAPPED' then 1 when 'UNMAPPED' then 1 when 'REVIEW_REQUIRED' then 1 when 'AUTO_CONFIRMED' then 1 when 'CONFIRMED' then 1 when 'DEFERRED' then 1 else 0 end = 1),
  CONSTRAINT `ck_occurrence_group_v071` CHECK (case `status` when 'MAPPED' then case when `binding_group_id` is not null then 1 else 0 end when 'AUTO_CONFIRMED' then case when `binding_group_id` is not null then 1 else 0 end when 'CONFIRMED' then case when `binding_group_id` is not null then 1 else 0 end when 'UNMAPPED' then 1 when 'REVIEW_REQUIRED' then 1 when 'DEFERRED' then 1 else case when `binding_group_id` is null then 1 else 0 end end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_program_rule` (
  `rule_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `rule_key` varchar(50) NOT NULL,
  `label` varchar(150) NOT NULL,
  `rule_kind` varchar(30) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `expected_value` varchar(100) NOT NULL,
  `group_id` varchar(36) DEFAULT NULL,
  `item_id` varchar(36) DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_by` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`rule_id`),
  UNIQUE KEY `template_id` (`template_id`,`rule_key`),
  KEY `field_key` (`field_key`),
  KEY `created_by` (`created_by`),
  KEY `updated_by` (`updated_by`),
  KEY `group_id` (`group_id`,`item_id`),
  CONSTRAINT `bda_word_program_rule_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_word_program_rule_ibfk_2` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_word_program_rule_ibfk_3` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`),
  CONSTRAINT `bda_word_program_rule_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_word_program_rule_ibfk_5` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_word_program_rule_ibfk_6` FOREIGN KEY (`group_id`, `item_id`) REFERENCES `bda_analysis_code_item` (`group_id`, `item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_revision_review` (
  `item_revision_id` varchar(36) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `submitted_by` varchar(50) DEFAULT NULL,
  `submitted_at` timestamp NULL DEFAULT NULL,
  `approved_by` varchar(50) DEFAULT NULL,
  `approved_at` timestamp NULL DEFAULT NULL,
  `review_hash` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`item_revision_id`),
  KEY `status` (`status`),
  KEY `submitted_by` (`submitted_by`),
  KEY `approved_by` (`approved_by`),
  CONSTRAINT `bda_analysis_revision_review_ibfk_1` FOREIGN KEY (`item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `bda_analysis_revision_review_ibfk_2` FOREIGN KEY (`status`) REFERENCES `bda_analysis_revision_status` (`code`),
  CONSTRAINT `bda_analysis_revision_review_ibfk_3` FOREIGN KEY (`submitted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_analysis_revision_review_ibfk_4` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_unit_migration` (
  `old_code_id` varchar(36) NOT NULL,
  `unit_code` varchar(40) NOT NULL,
  `item_id` varchar(36) NOT NULL,
  `item_revision_id` varchar(36) NOT NULL,
  `legacy_json` text NOT NULL,
  `legacy_sha256` varchar(64) NOT NULL,
  `event_id` varchar(36) NOT NULL,
  `recorded_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`old_code_id`),
  KEY `item_id` (`item_id`),
  KEY `item_revision_id` (`item_revision_id`),
  CONSTRAINT `bda_analysis_unit_migration_ibfk_1` FOREIGN KEY (`item_id`) REFERENCES `bda_analysis_code_item` (`item_id`),
  CONSTRAINT `bda_analysis_unit_migration_ibfk_2` FOREIGN KEY (`item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project` (
  `project_id` varchar(36) NOT NULL,
  `project_no` varchar(80) NOT NULL,
  `title` varchar(250) NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'DRAFT',
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `model_version` int(11) NOT NULL DEFAULT 16,
  `project_type` varchar(2) DEFAULT NULL,
  `study_no` varchar(120) DEFAULT NULL,
  `species_code_revision_id` varchar(36) DEFAULT NULL,
  `matrix_code_revision_id` varchar(36) DEFAULT NULL,
  `analyte_name` varchar(255) DEFAULT NULL,
  `test_product_name` varchar(500) DEFAULT NULL,
  `reference_product_name` varchar(500) DEFAULT NULL,
  `test_facility_org_id` varchar(36) DEFAULT NULL,
  `sponsor_org_id` varchar(36) DEFAULT NULL,
  `reference_drug_manufacturer_org_id` varchar(36) DEFAULT NULL,
  `value_states_json` text DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `deleted_by` varchar(50) DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `new_drug_state` varchar(3) DEFAULT NULL,
  `single_formulation_state` varchar(3) DEFAULT NULL,
  `concomitant_drug_state` varchar(3) DEFAULT NULL,
  `stability_temperature` varchar(20) DEFAULT NULL,
  PRIMARY KEY (`project_id`),
  UNIQUE KEY `project_no` (`project_no`),
  UNIQUE KEY `uq_project17_type_no` (`project_type`,`study_no`),
  KEY `status` (`status`),
  KEY `created_by` (`created_by`),
  KEY `species_code_revision_id` (`species_code_revision_id`),
  KEY `matrix_code_revision_id` (`matrix_code_revision_id`),
  KEY `test_facility_org_id` (`test_facility_org_id`),
  KEY `sponsor_org_id` (`sponsor_org_id`),
  KEY `reference_drug_manufacturer_org_id` (`reference_drug_manufacturer_org_id`),
  KEY `updated_by` (`updated_by`),
  KEY `deleted_by` (`deleted_by`),
  CONSTRAINT `bda_project_ibfk_1` FOREIGN KEY (`status`) REFERENCES `bda_study_status` (`code`),
  CONSTRAINT `bda_project_ibfk_10` FOREIGN KEY (`deleted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_project_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_project_ibfk_3` FOREIGN KEY (`project_type`) REFERENCES `bda_project_type` (`code`),
  CONSTRAINT `bda_project_ibfk_4` FOREIGN KEY (`species_code_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `bda_project_ibfk_5` FOREIGN KEY (`matrix_code_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `bda_project_ibfk_6` FOREIGN KEY (`test_facility_org_id`) REFERENCES `bda_organization` (`organization_id`),
  CONSTRAINT `bda_project_ibfk_7` FOREIGN KEY (`sponsor_org_id`) REFERENCES `bda_organization` (`organization_id`),
  CONSTRAINT `bda_project_ibfk_8` FOREIGN KEY (`reference_drug_manufacturer_org_id`) REFERENCES `bda_organization` (`organization_id`),
  CONSTRAINT `bda_project_ibfk_9` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`row_revision` >= 0),
  CONSTRAINT `ck_project17_required` CHECK (`model_version` = 16 or `model_version` = 17 and `project_type` is not null and `study_no` is not null and `species_code_revision_id` is not null and `matrix_code_revision_id` is not null and `analyte_name` is not null and `test_facility_org_id` is not null and `value_states_json` is not null and `updated_by` is not null and `updated_at` is not null),
  CONSTRAINT `ck_project_new_drug_state` CHECK (`new_drug_state` is null or case `new_drug_state` when 'YES' then 1 when 'NO' then 1 else 0 end = 1),
  CONSTRAINT `ck_project_single_formulation_state` CHECK (`single_formulation_state` is null or case `single_formulation_state` when 'YES' then 1 when 'NO' then 1 else 0 end = 1),
  CONSTRAINT `ck_project_concomitant_drug_state` CHECK (`concomitant_drug_state` is null or case `concomitant_drug_state` when 'YES' then 1 when 'NO' then 1 else 0 end = 1),
  CONSTRAINT `ck_project_stability_temperature` CHECK (`stability_temperature` is null or case `stability_temperature` when 'ROOM_TEMPERATURE' then 1 when 'REFRIGERATED' then 1 else 0 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_binding` (
  `binding_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `binding_key` varchar(100) NOT NULL,
  `target_scope` varchar(16) NOT NULL,
  `target_locator_type` varchar(20) NOT NULL,
  `target_locator` varchar(500) NOT NULL,
  `entity_path` varchar(150) NOT NULL,
  `binding_type` varchar(20) NOT NULL,
  `format_code` varchar(40) NOT NULL DEFAULT '',
  `validation_rule` varchar(300) NOT NULL DEFAULT '',
  `required_when` varchar(300) NOT NULL DEFAULT '',
  `section_key` varchar(80) NOT NULL DEFAULT '',
  `sort_order` int(11) NOT NULL DEFAULT 0,
  `status` varchar(16) NOT NULL DEFAULT 'PROPOSED',
  `confirmed_by` varchar(50) DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `section_id` varchar(36) DEFAULT NULL,
  `block_id` varchar(36) DEFAULT NULL,
  `field_key` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`binding_id`),
  UNIQUE KEY `template_id` (`template_id`,`binding_key`),
  KEY `status` (`status`),
  KEY `confirmed_by` (`confirmed_by`),
  KEY `section_id` (`section_id`),
  KEY `block_id` (`block_id`),
  KEY `field_key` (`field_key`),
  CONSTRAINT `bda_template_binding_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_binding_ibfk_2` FOREIGN KEY (`status`) REFERENCES `bda_binding_status` (`code`),
  CONSTRAINT `bda_template_binding_ibfk_3` FOREIGN KEY (`confirmed_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_template_binding_ibfk_4` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_template_binding_ibfk_5` FOREIGN KEY (`block_id`) REFERENCES `bda_template_block` (`block_id`),
  CONSTRAINT `bda_template_binding_ibfk_6` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_mapping_issue` (
  `issue_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `occurrence_id` varchar(64) DEFAULT NULL,
  `issue_type` varchar(40) NOT NULL,
  `state` varchar(24) NOT NULL DEFAULT 'OPEN',
  `resolution` varchar(1000) NOT NULL DEFAULT '',
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `fingerprint` varchar(64) DEFAULT NULL,
  `source_hash` varchar(64) DEFAULT NULL,
  `detector_version` varchar(64) DEFAULT NULL,
  `finding_classification` varchar(24) NOT NULL DEFAULT 'REVIEW_REQUIRED',
  `reason_code` varchar(48) DEFAULT NULL,
  `owner_role` varchar(40) DEFAULT NULL,
  `story_part` varchar(150) DEFAULT NULL,
  `xml_anchor` varchar(1000) DEFAULT NULL,
  `context_hash` varchar(64) DEFAULT NULL,
  `scope` varchar(24) DEFAULT NULL,
  `masked_preview` varchar(500) DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `reviewed_by` varchar(50) DEFAULT NULL,
  `reviewed_at` timestamp NULL DEFAULT NULL,
  `review_reason` varchar(300) NOT NULL DEFAULT '',
  `review_evidence` varchar(1000) NOT NULL DEFAULT '',
  PRIMARY KEY (`issue_id`),
  UNIQUE KEY `uq_v071_finding` (`template_id`,`detector_version`,`fingerprint`,`issue_type`),
  KEY `occurrence_id` (`occurrence_id`),
  KEY `reviewed_by` (`reviewed_by`),
  CONSTRAINT `bda_template_mapping_issue_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_mapping_issue_ibfk_2` FOREIGN KEY (`occurrence_id`) REFERENCES `bda_template_marker_occurrence` (`occurrence_id`),
  CONSTRAINT `bda_template_mapping_issue_ibfk_3` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_section_field` (
  `link_id` varchar(36) NOT NULL,
  `section_id` varchar(36) NOT NULL,
  `block_id` varchar(36) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `ui_type` varchar(20) NOT NULL DEFAULT 'TEXT',
  `required_when` varchar(40) NOT NULL DEFAULT 'FIELD_POLICY',
  `sort_order` int(11) NOT NULL DEFAULT 0,
  PRIMARY KEY (`link_id`),
  UNIQUE KEY `block_id` (`block_id`,`field_key`),
  KEY `section_id` (`section_id`),
  KEY `field_key` (`field_key`),
  CONSTRAINT `bda_template_section_field_ibfk_1` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_template_section_field_ibfk_2` FOREIGN KEY (`block_id`) REFERENCES `bda_template_block` (`block_id`),
  CONSTRAINT `bda_template_section_field_ibfk_3` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_unit` (
  `unit_code` varchar(20) NOT NULL,
  `dimension_code` varchar(20) NOT NULL,
  `symbol` varchar(40) NOT NULL,
  `base_factor` decimal(24,12) NOT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `approval_status` varchar(12) NOT NULL DEFAULT 'DRAFT',
  `revision` int(11) NOT NULL DEFAULT 1,
  `common_code_id` varchar(36) DEFAULT NULL,
  `analysis_item_revision_id` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`unit_code`),
  UNIQUE KEY `uq_bda_unit_common_code` (`common_code_id`),
  KEY `analysis_item_revision_id` (`analysis_item_revision_id`),
  CONSTRAINT `bda_unit_ibfk_1` FOREIGN KEY (`common_code_id`) REFERENCES `system_codes` (`code_id`),
  CONSTRAINT `bda_unit_ibfk_2` FOREIGN KEY (`analysis_item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_program_map` (
  `map_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `target_key` varchar(64) NOT NULL,
  `locator_json` text NOT NULL,
  `field_key` varchar(100) DEFAULT NULL,
  `rule_id` varchar(36) DEFAULT NULL,
  `format_code` varchar(30) NOT NULL DEFAULT 'TEXT',
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_by` varchar(50) DEFAULT NULL,
  `repeat_source` varchar(24) DEFAULT NULL,
  `fixed_text` varchar(500) DEFAULT NULL,
  `field_definition_id` varchar(36) DEFAULT NULL,
  `catalog_revision_id` varchar(36) DEFAULT NULL,
  `collection_json` text DEFAULT NULL,
  PRIMARY KEY (`map_id`),
  UNIQUE KEY `template_id` (`template_id`,`target_key`),
  KEY `field_key` (`field_key`),
  KEY `rule_id` (`rule_id`),
  KEY `created_by` (`created_by`),
  KEY `updated_by` (`updated_by`),
  KEY `fk_word_field_catalog` (`catalog_revision_id`,`field_definition_id`,`field_key`),
  CONSTRAINT `bda_word_program_map_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_word_program_map_ibfk_2` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_word_program_map_ibfk_3` FOREIGN KEY (`rule_id`) REFERENCES `bda_word_program_rule` (`rule_id`),
  CONSTRAINT `bda_word_program_map_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_word_program_map_ibfk_5` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_word_field_catalog` FOREIGN KEY (`catalog_revision_id`, `field_definition_id`, `field_key`) REFERENCES `bda_field_catalog_entry` (`catalog_revision_id`, `field_definition_id`, `field_key`),
  CONSTRAINT `ck_word_field_identity` CHECK (`field_definition_id` is null and `catalog_revision_id` is null or `field_definition_id` is not null and `catalog_revision_id` is not null),
  CONSTRAINT `ck_word_rich_identity` CHECK (case when `format_code` = 'RICH_TEXT_BLOCK' then case when `field_definition_id` is not null and `catalog_revision_id` is not null and `field_key` is not null and `rule_id` is null then 1 else 0 end else 1 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mapping_evidence` (
  `evidence_id` varchar(36) NOT NULL,
  `batch_id` varchar(36) NOT NULL,
  `binding_id` varchar(36) NOT NULL,
  `source_id` varchar(36) NOT NULL,
  `source_locator` varchar(500) NOT NULL,
  `observed_json` text NOT NULL,
  `review_state` varchar(24) NOT NULL DEFAULT 'REVIEW_REQUIRED',
  `note` varchar(1000) NOT NULL DEFAULT '',
  PRIMARY KEY (`evidence_id`),
  UNIQUE KEY `batch_id` (`batch_id`,`binding_id`,`source_id`,`source_locator`),
  KEY `source_id` (`source_id`),
  KEY `ix_bda_mapping_evidence_binding` (`binding_id`),
  CONSTRAINT `bda_mapping_evidence_ibfk_1` FOREIGN KEY (`batch_id`) REFERENCES `bda_mapping_batch` (`batch_id`),
  CONSTRAINT `bda_mapping_evidence_ibfk_2` FOREIGN KEY (`binding_id`) REFERENCES `bda_template_binding` (`binding_id`),
  CONSTRAINT `bda_mapping_evidence_ibfk_3` FOREIGN KEY (`source_id`) REFERENCES `bda_mapping_source` (`source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_code_use` (
  `project_id` varchar(36) NOT NULL,
  `item_revision_id` varchar(36) NOT NULL,
  `item_id` varchar(36) NOT NULL,
  `group_id` varchar(36) NOT NULL,
  PRIMARY KEY (`project_id`,`item_revision_id`),
  KEY `item_revision_id` (`item_revision_id`),
  KEY `item_id` (`item_id`),
  KEY `group_id` (`group_id`),
  CONSTRAINT `bda_project_code_use_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_project_code_use_ibfk_2` FOREIGN KEY (`item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `bda_project_code_use_ibfk_3` FOREIGN KEY (`item_id`) REFERENCES `bda_analysis_code_item` (`item_id`),
  CONSTRAINT `bda_project_code_use_ibfk_4` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_organization_use` (
  `project_id` varchar(36) NOT NULL,
  `role_code` varchar(40) NOT NULL,
  `organization_id` varchar(36) NOT NULL,
  PRIMARY KEY (`project_id`,`role_code`,`organization_id`),
  KEY `organization_id` (`organization_id`),
  CONSTRAINT `bda_project_organization_use_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_project_organization_use_ibfk_2` FOREIGN KEY (`organization_id`) REFERENCES `bda_organization` (`organization_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_user_assignment` (
  `assignment_id` varchar(36) NOT NULL,
  `project_id` varchar(36) NOT NULL,
  `user_id` varchar(50) NOT NULL,
  `role_code_id` varchar(36) NOT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `effective_from` date DEFAULT NULL,
  `effective_to` date DEFAULT NULL,
  `display_order` int(11) NOT NULL DEFAULT 0,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `change_reason` varchar(300) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_by` varchar(50) NOT NULL,
  `updated_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`assignment_id`),
  KEY `role_code_id` (`role_code_id`),
  KEY `created_by` (`created_by`),
  KEY `updated_by` (`updated_by`),
  KEY `idx_pua_project` (`project_id`,`role_code_id`,`is_active`),
  KEY `idx_pua_user` (`user_id`,`is_active`),
  CONSTRAINT `bda_project_user_assignment_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_project_user_assignment_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_project_user_assignment_ibfk_3` FOREIGN KEY (`role_code_id`) REFERENCES `bda_project_role_policy` (`role_code_id`),
  CONSTRAINT `bda_project_user_assignment_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_project_user_assignment_ibfk_5` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`effective_from` is null or `effective_to` is null or `effective_from` <= `effective_to`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study` (
  `study_id` varchar(36) NOT NULL,
  `study_no` varchar(120) NOT NULL,
  `title` varchar(250) NOT NULL,
  `specimen_test_no` varchar(100) NOT NULL DEFAULT '',
  `service_code` varchar(80) NOT NULL DEFAULT '',
  `analysis_start` date DEFAULT NULL,
  `experiment_start` date DEFAULT NULL,
  `experiment_end` date DEFAULT NULL,
  `analysis_end` date DEFAULT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'DRAFT',
  `created_by` varchar(50) NOT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `project_id` varchar(36) DEFAULT NULL,
  `analysis_kind` varchar(24) NOT NULL DEFAULT 'UNCLASSIFIED',
  `deleted_at` timestamp NULL DEFAULT NULL,
  `deleted_by` varchar(50) DEFAULT NULL,
  `project17_id` varchar(36) DEFAULT NULL,
  `validation_type_code_revision_id` varchar(36) DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`study_id`),
  UNIQUE KEY `uq_study_kind` (`study_id`,`analysis_kind`),
  UNIQUE KEY `uq_study17_kind_no` (`analysis_kind`,`study_no`),
  UNIQUE KEY `project17_id` (`project17_id`),
  KEY `status` (`status`),
  KEY `created_by` (`created_by`),
  KEY `ix_study_project` (`project_id`,`analysis_kind`),
  KEY `deleted_by` (`deleted_by`),
  KEY `validation_type_code_revision_id` (`validation_type_code_revision_id`),
  KEY `updated_by` (`updated_by`),
  CONSTRAINT `bda_study_ibfk_1` FOREIGN KEY (`status`) REFERENCES `bda_study_status` (`code`),
  CONSTRAINT `bda_study_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_study_ibfk_3` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_study_ibfk_4` FOREIGN KEY (`analysis_kind`) REFERENCES `bda_analysis_kind` (`code`),
  CONSTRAINT `bda_study_ibfk_5` FOREIGN KEY (`deleted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_study_ibfk_6` FOREIGN KEY (`project17_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_study_ibfk_7` FOREIGN KEY (`validation_type_code_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `bda_study_ibfk_8` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `ck_mv_workspace_required` CHECK (`analysis_kind` <> 'METHOD_VALIDATION' or `project_id` is not null),
  CONSTRAINT `ck_project17_same_owner` CHECK (`project17_id` is null or `project_id` is not null and `project17_id` = `project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_assignment_set` (
  `assignment_set_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `scope_type` varchar(12) NOT NULL DEFAULT 'PROJECT',
  `scope_ref_id` varchar(36) NOT NULL,
  `scope_key` varchar(100) NOT NULL,
  `assignment_revision` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `previous_set_id` varchar(36) DEFAULT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `reason` varchar(300) NOT NULL,
  PRIMARY KEY (`assignment_set_id`),
  UNIQUE KEY `scope_key` (`scope_key`,`assignment_revision`),
  UNIQUE KEY `study_id` (`study_id`,`assignment_revision`),
  UNIQUE KEY `study_id_2` (`study_id`,`assignment_set_id`),
  KEY `previous_set_id` (`previous_set_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_analysis_assignment_set_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_analysis_assignment_set_ibfk_2` FOREIGN KEY (`previous_set_id`) REFERENCES `bda_analysis_assignment_set` (`assignment_set_id`),
  CONSTRAINT `bda_analysis_assignment_set_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`scope_type` = 'PROJECT'),
  CONSTRAINT `CONSTRAINT_2` CHECK (`scope_ref_id` = `study_id`),
  CONSTRAINT `CONSTRAINT_3` CHECK (`assignment_revision` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_trial` (
  `trial_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `scope_key` varchar(100) NOT NULL,
  `trial_revision` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `previous_trial_id` varchar(36) DEFAULT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`trial_id`),
  UNIQUE KEY `scope_key` (`scope_key`,`trial_revision`),
  UNIQUE KEY `study_id` (`study_id`,`trial_revision`),
  KEY `previous_trial_id` (`previous_trial_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_analysis_code_trial_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_analysis_code_trial_ibfk_2` FOREIGN KEY (`previous_trial_id`) REFERENCES `bda_analysis_code_trial` (`trial_id`),
  CONSTRAINT `bda_analysis_code_trial_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`trial_revision` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mvr_draft` (
  `draft_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `analysis_kind` varchar(24) NOT NULL DEFAULT 'METHOD_VALIDATION',
  `purpose` varchar(24) NOT NULL DEFAULT 'PREPARATION_ONLY',
  `report_no` varchar(100) NOT NULL,
  `report_revision` varchar(40) NOT NULL,
  `report_kind` varchar(12) NOT NULL DEFAULT 'UNSET',
  `template_id` varchar(36) DEFAULT NULL,
  `template_sha256` varchar(64) DEFAULT NULL,
  `fields_json` text NOT NULL,
  `row_revision` bigint(20) NOT NULL,
  `checkpoint_revision` bigint(20) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `edited_by` varchar(50) NOT NULL,
  `edited_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`draft_id`),
  UNIQUE KEY `study_id` (`study_id`),
  UNIQUE KEY `report_no` (`report_no`,`report_revision`),
  KEY `report_kind` (`report_kind`),
  KEY `template_id` (`template_id`),
  KEY `created_by` (`created_by`),
  KEY `edited_by` (`edited_by`),
  KEY `study_id_2` (`study_id`,`analysis_kind`),
  CONSTRAINT `bda_mvr_draft_ibfk_1` FOREIGN KEY (`report_kind`) REFERENCES `bda_mvr_report_kind` (`code`),
  CONSTRAINT `bda_mvr_draft_ibfk_2` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_mvr_draft_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_mvr_draft_ibfk_4` FOREIGN KEY (`edited_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_mvr_draft_ibfk_5` FOREIGN KEY (`study_id`, `analysis_kind`) REFERENCES `bda_study` (`study_id`, `analysis_kind`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`analysis_kind` = 'METHOD_VALIDATION'),
  CONSTRAINT `CONSTRAINT_2` CHECK (`purpose` = 'PREPARATION_ONLY'),
  CONSTRAINT `CONSTRAINT_3` CHECK (`row_revision` > 0),
  CONSTRAINT `CONSTRAINT_4` CHECK (`checkpoint_revision` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_plan_identity` (
  `study_id` varchar(36) NOT NULL,
  `document_type` varchar(40) NOT NULL,
  `protocol_no` varchar(100) NOT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `updated_by` varchar(50) NOT NULL,
  `updated_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`study_id`,`document_type`),
  KEY `document_type` (`document_type`),
  CONSTRAINT `bda_plan_identity_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_plan_identity_ibfk_2` FOREIGN KEY (`document_type`) REFERENCES `bda_document_type` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_clinical` (
  `study_id` varchar(36) NOT NULL,
  `clinical_study_no` varchar(100) NOT NULL DEFAULT '',
  `clinical_study_title` varchar(2000) NOT NULL DEFAULT '',
  `design_summary` varchar(2000) NOT NULL DEFAULT '',
  PRIMARY KEY (`study_id`),
  CONSTRAINT `bda_study_clinical_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_members` (
  `study_id` varchar(36) NOT NULL,
  `user_id` varchar(50) NOT NULL,
  `role_code` varchar(30) NOT NULL,
  PRIMARY KEY (`study_id`,`user_id`,`role_code`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `bda_study_members_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_study_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_organization` (
  `study_id` varchar(36) NOT NULL,
  `role_code` varchar(30) NOT NULL,
  `organization_id` varchar(36) NOT NULL,
  `snapshot_json` text NOT NULL,
  PRIMARY KEY (`study_id`,`role_code`),
  KEY `organization_id` (`organization_id`),
  CONSTRAINT `bda_study_organization_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_study_organization_ibfk_2` FOREIGN KEY (`organization_id`) REFERENCES `bda_organization` (`organization_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_resource_set` (
  `study_id` varchar(36) NOT NULL,
  `role_code` varchar(24) NOT NULL CHECK (case `role_code` when 'REAGENT' then 1 when 'EQUIPMENT' then 1 else 0 end = 1),
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`study_id`,`role_code`),
  CONSTRAINT `bda_study_resource_set_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_user` (
  `study_id` varchar(36) NOT NULL,
  `role_code` varchar(30) NOT NULL,
  `user_id` varchar(50) NOT NULL,
  `snapshot_json` text NOT NULL,
  PRIMARY KEY (`study_id`,`role_code`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `bda_study_user_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_study_user_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_assignment` (
  `assignment_set_id` varchar(36) NOT NULL,
  `group_id` varchar(36) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `selection_state` varchar(20) NOT NULL,
  `item_id` varchar(36) DEFAULT NULL,
  `item_revision_id` varchar(36) DEFAULT NULL,
  `na_reason` varchar(500) NOT NULL DEFAULT '',
  `output_snapshot_json` text NOT NULL,
  PRIMARY KEY (`assignment_set_id`,`group_id`),
  UNIQUE KEY `assignment_set_id` (`assignment_set_id`,`field_key`),
  KEY `field_key` (`field_key`),
  KEY `selection_state` (`selection_state`),
  KEY `item_id` (`item_id`,`item_revision_id`),
  KEY `group_id` (`group_id`,`item_id`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_1` FOREIGN KEY (`assignment_set_id`) REFERENCES `bda_analysis_assignment_set` (`assignment_set_id`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_2` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_3` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_4` FOREIGN KEY (`selection_state`) REFERENCES `bda_field_value_state` (`code`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_5` FOREIGN KEY (`item_id`) REFERENCES `bda_analysis_code_item` (`item_id`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_6` FOREIGN KEY (`item_id`, `item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_id`, `item_revision_id`),
  CONSTRAINT `bda_analysis_code_assignment_ibfk_7` FOREIGN KEY (`group_id`, `item_id`) REFERENCES `bda_analysis_code_item` (`group_id`, `item_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`selection_state` = 'VALUE' and `item_id` is not null and `item_revision_id` is not null and `na_reason` = '' or `selection_state` = 'UNSET' and `item_id` is null and `item_revision_id` is null and `na_reason` = '' or `selection_state` = 'NOT_APPLICABLE' and `item_id` is null and `item_revision_id` is null and `na_reason` <> '')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_code_trial_selection` (
  `trial_id` varchar(36) NOT NULL,
  `group_id` varchar(36) NOT NULL,
  `selection_state` varchar(20) NOT NULL,
  `item_revision_id` varchar(36) DEFAULT NULL,
  `na_reason` varchar(500) NOT NULL DEFAULT '',
  `output_snapshot_json` text NOT NULL,
  PRIMARY KEY (`trial_id`,`group_id`),
  KEY `group_id` (`group_id`),
  KEY `selection_state` (`selection_state`),
  KEY `item_revision_id` (`item_revision_id`),
  CONSTRAINT `bda_analysis_code_trial_selection_ibfk_1` FOREIGN KEY (`trial_id`) REFERENCES `bda_analysis_code_trial` (`trial_id`),
  CONSTRAINT `bda_analysis_code_trial_selection_ibfk_2` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`),
  CONSTRAINT `bda_analysis_code_trial_selection_ibfk_3` FOREIGN KEY (`selection_state`) REFERENCES `bda_field_value_state` (`code`),
  CONSTRAINT `bda_analysis_code_trial_selection_ibfk_4` FOREIGN KEY (`item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_document` (
  `document_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `document_type` varchar(40) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `template_sha256` varchar(64) NOT NULL,
  `protocol_no` varchar(100) NOT NULL,
  `version_no` int(11) NOT NULL,
  `draft_revision` bigint(20) NOT NULL DEFAULT 0,
  `status` varchar(16) NOT NULL DEFAULT 'DRAFT',
  `payload_schema_version` int(11) NOT NULL DEFAULT 1,
  `payload_json` text NOT NULL,
  `previous_document_id` varchar(36) DEFAULT NULL,
  `previous_snapshot_hash` varchar(64) DEFAULT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `analysis_assignment_set_id` varchar(36) DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `deleted_by` varchar(50) DEFAULT NULL,
  `deletion_reason` varchar(300) NOT NULL DEFAULT '',
  `active_protocol_no` varchar(100) GENERATED ALWAYS AS (case when `deleted_at` is null then `protocol_no` else NULL end) VIRTUAL,
  `version_label` varchar(4) DEFAULT NULL,
  PRIMARY KEY (`document_id`),
  UNIQUE KEY `uq_document_active_identity` (`document_type`,`active_protocol_no`,`version_no`),
  KEY `template_id` (`template_id`),
  KEY `status` (`status`),
  KEY `previous_document_id` (`previous_document_id`),
  KEY `created_by` (`created_by`),
  KEY `fk_document_analysis_study` (`study_id`,`analysis_assignment_set_id`),
  KEY `deleted_by` (`deleted_by`),
  KEY `idx_document_deleted_at` (`deleted_at`),
  CONSTRAINT `bda_study_document_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_study_document_ibfk_2` FOREIGN KEY (`document_type`) REFERENCES `bda_document_type` (`code`),
  CONSTRAINT `bda_study_document_ibfk_3` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_study_document_ibfk_4` FOREIGN KEY (`status`) REFERENCES `bda_document_status` (`code`),
  CONSTRAINT `bda_study_document_ibfk_5` FOREIGN KEY (`previous_document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_study_document_ibfk_6` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_study_document_ibfk_7` FOREIGN KEY (`deleted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_document_analysis_study` FOREIGN KEY (`study_id`, `analysis_assignment_set_id`) REFERENCES `bda_analysis_assignment_set` (`study_id`, `assignment_set_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`version_no` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_audit_change` (
  `change_id` varchar(36) NOT NULL,
  `event_id` varchar(36) NOT NULL,
  `document_id` varchar(36) DEFAULT NULL,
  `template_id` varchar(36) DEFAULT NULL,
  `study_id` varchar(36) DEFAULT NULL,
  `field_key` varchar(100) DEFAULT NULL,
  `section_key` varchar(180) NOT NULL DEFAULT '',
  `block_key` varchar(180) NOT NULL DEFAULT '',
  `before_json` longtext NOT NULL,
  `after_json` longtext NOT NULL,
  `before_hash` varchar(64) NOT NULL,
  `after_hash` varchar(64) NOT NULL,
  `actor_roles` varchar(200) NOT NULL,
  `request_id` varchar(36) NOT NULL,
  `occurred_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `field_definition_id` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`change_id`),
  KEY `event_id` (`event_id`),
  KEY `document_id` (`document_id`),
  KEY `template_id` (`template_id`),
  KEY `study_id` (`study_id`),
  KEY `field_key` (`field_key`),
  KEY `field_definition_id` (`field_definition_id`),
  CONSTRAINT `bda_audit_change_ibfk_1` FOREIGN KEY (`event_id`) REFERENCES `ba_audit_events` (`event_id`),
  CONSTRAINT `bda_audit_change_ibfk_2` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_audit_change_ibfk_3` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_audit_change_ibfk_4` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_audit_change_ibfk_5` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_audit_change_ibfk_6` FOREIGN KEY (`field_definition_id`) REFERENCES `bda_field_definition` (`field_definition_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_concentration` (
  `level_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `level_kind` varchar(20) NOT NULL,
  `level_key` varchar(30) NOT NULL,
  `sort_order` int(11) NOT NULL,
  `concentration` decimal(24,8) NOT NULL,
  `unit_code` varchar(20) NOT NULL,
  `unit_json` text NOT NULL,
  `unit_hash` varchar(64) NOT NULL,
  PRIMARY KEY (`level_id`),
  UNIQUE KEY `document_id` (`document_id`,`level_kind`,`level_key`),
  UNIQUE KEY `document_id_2` (`document_id`,`level_kind`,`sort_order`),
  KEY `unit_code` (`unit_code`),
  CONSTRAINT `bda_document_concentration_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_concentration_ibfk_2` FOREIGN KEY (`unit_code`) REFERENCES `bda_unit` (`unit_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_resource` (
  `selection_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `role_code` varchar(24) NOT NULL,
  `slot_key` varchar(60) NOT NULL,
  `sort_order` int(11) NOT NULL,
  `resource_id` varchar(36) NOT NULL,
  `resource_revision_id` varchar(36) NOT NULL,
  `lot_id` varchar(36) DEFAULT NULL,
  `lot_revision_id` varchar(36) DEFAULT NULL,
  `content_json` text NOT NULL,
  `content_hash` varchar(64) NOT NULL,
  PRIMARY KEY (`selection_id`),
  UNIQUE KEY `document_id` (`document_id`,`slot_key`),
  UNIQUE KEY `document_id_2` (`document_id`,`role_code`,`sort_order`),
  KEY `resource_id` (`resource_id`,`resource_revision_id`),
  KEY `resource_id_2` (`resource_id`,`lot_id`),
  KEY `lot_id` (`lot_id`,`lot_revision_id`),
  CONSTRAINT `bda_document_resource_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_resource_ibfk_2` FOREIGN KEY (`resource_id`, `resource_revision_id`) REFERENCES `bda_resource_revision` (`resource_id`, `resource_revision_id`),
  CONSTRAINT `bda_document_resource_ibfk_3` FOREIGN KEY (`resource_id`, `lot_id`) REFERENCES `bda_resource_lot` (`resource_id`, `lot_id`),
  CONSTRAINT `bda_document_resource_ibfk_4` FOREIGN KEY (`lot_id`, `lot_revision_id`) REFERENCES `bda_resource_lot_revision` (`lot_id`, `lot_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_resource_history` (
  `history_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `selection_id` varchar(36) NOT NULL,
  `action` varchar(12) NOT NULL,
  `resource_id` varchar(36) NOT NULL,
  `resource_revision_id` varchar(36) NOT NULL,
  `lot_id` varchar(36) DEFAULT NULL,
  `lot_revision_id` varchar(36) DEFAULT NULL,
  `content_json` text NOT NULL,
  `content_hash` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`history_id`),
  KEY `document_id` (`document_id`),
  KEY `created_by` (`created_by`),
  KEY `resource_id` (`resource_id`,`resource_revision_id`),
  KEY `lot_id` (`lot_id`,`lot_revision_id`),
  CONSTRAINT `bda_document_resource_history_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_resource_history_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_document_resource_history_ibfk_3` FOREIGN KEY (`resource_id`, `resource_revision_id`) REFERENCES `bda_resource_revision` (`resource_id`, `resource_revision_id`),
  CONSTRAINT `bda_document_resource_history_ibfk_4` FOREIGN KEY (`lot_id`, `lot_revision_id`) REFERENCES `bda_resource_lot_revision` (`lot_id`, `lot_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_resource_state` (
  `document_id` varchar(36) NOT NULL,
  `role_code` varchar(24) NOT NULL,
  `value_state` varchar(20) NOT NULL,
  `na_reason` varchar(300) NOT NULL DEFAULT '',
  PRIMARY KEY (`document_id`,`role_code`),
  KEY `value_state` (`value_state`),
  CONSTRAINT `bda_document_resource_state_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_resource_state_ibfk_2` FOREIGN KEY (`value_state`) REFERENCES `bda_field_value_state` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_snapshot` (
  `snapshot_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `payload_schema_version` int(11) NOT NULL,
  `content_json` longtext NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`snapshot_id`),
  UNIQUE KEY `document_id` (`document_id`,`draft_revision`),
  UNIQUE KEY `uq_snapshot_document_owner` (`document_id`,`snapshot_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_document_snapshot_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_snapshot_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_text_request` (
  `document_id` varchar(36) NOT NULL,
  `request_key` varchar(80) NOT NULL,
  `actor_id` varchar(50) NOT NULL,
  `request_sha256` varchar(64) NOT NULL,
  `response_json` text NOT NULL,
  `event_id` varchar(36) DEFAULT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`document_id`,`request_key`),
  KEY `actor_id` (`actor_id`),
  KEY `event_id` (`event_id`),
  CONSTRAINT `bda_document_text_request_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_text_request_ibfk_2` FOREIGN KEY (`actor_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_document_text_request_ibfk_3` FOREIGN KEY (`event_id`) REFERENCES `ba_audit_events` (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_section_data_state` (
  `document_id` varchar(36) NOT NULL,
  `section_id` varchar(36) NOT NULL,
  `state` varchar(24) NOT NULL DEFAULT 'IN_PROGRESS',
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `confirmed_at` timestamp NULL DEFAULT NULL,
  `confirmed_by` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`document_id`,`section_id`),
  KEY `section_id` (`section_id`),
  KEY `state` (`state`),
  KEY `confirmed_by` (`confirmed_by`),
  CONSTRAINT `bda_section_data_state_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_section_data_state_ibfk_2` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_section_data_state_ibfk_3` FOREIGN KEY (`state`) REFERENCES `bda_section_data_status` (`code`),
  CONSTRAINT `bda_section_data_state_ibfk_4` FOREIGN KEY (`confirmed_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_field` (
  `document_id` varchar(36) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `value_state` varchar(20) NOT NULL,
  `value_text` varchar(4000) DEFAULT NULL,
  `value_decimal` decimal(24,8) DEFAULT NULL,
  `value_date` date DEFAULT NULL,
  `unit_code` varchar(20) DEFAULT NULL,
  `na_reason` varchar(500) NOT NULL DEFAULT '',
  `source_type` varchar(20) NOT NULL DEFAULT 'MANUAL',
  `entered_by` varchar(50) NOT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `raw_ast_json` longtext DEFAULT NULL,
  `raw_display_text` longtext DEFAULT NULL,
  `resolved_ast_json` longtext DEFAULT NULL,
  `resolved_text` longtext DEFAULT NULL,
  `dependency_snapshot_json` longtext DEFAULT NULL,
  `source_snapshot_hash` varchar(64) DEFAULT NULL,
  `parser_version` varchar(40) DEFAULT NULL,
  `field_definition_id` varchar(36) DEFAULT NULL,
  `catalog_revision_id` varchar(36) DEFAULT NULL,
  `template_binding_revision` bigint(20) DEFAULT NULL,
  `updated_at_utc` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`document_id`,`field_key`),
  KEY `field_key` (`field_key`),
  KEY `value_state` (`value_state`),
  KEY `unit_code` (`unit_code`),
  KEY `entered_by` (`entered_by`),
  KEY `fk_text_catalog` (`catalog_revision_id`,`field_definition_id`,`field_key`),
  CONSTRAINT `bda_study_field_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_study_field_ibfk_2` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_study_field_ibfk_3` FOREIGN KEY (`value_state`) REFERENCES `bda_field_value_state` (`code`),
  CONSTRAINT `bda_study_field_ibfk_4` FOREIGN KEY (`unit_code`) REFERENCES `bda_unit` (`unit_code`),
  CONSTRAINT `bda_study_field_ibfk_5` FOREIGN KEY (`entered_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_text_catalog` FOREIGN KEY (`catalog_revision_id`, `field_definition_id`, `field_key`) REFERENCES `bda_field_catalog_entry` (`catalog_revision_id`, `field_definition_id`, `field_key`),
  CONSTRAINT `ck_text_canonical` CHECK (case when `raw_ast_json` is null then case when `resolved_ast_json` is null and `parser_version` is null then 1 else 0 end else case when `resolved_ast_json` is not null and `resolved_text` is not null and `source_snapshot_hash` is not null and `parser_version` is not null and `field_definition_id` is not null and `catalog_revision_id` is not null and `template_binding_revision` is not null then 1 else 0 end end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_study_resource_use` (
  `use_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `role_code` varchar(24) NOT NULL,
  `usage_key` varchar(180) NOT NULL,
  `resource_id` varchar(36) NOT NULL,
  `resource_revision_id` varchar(36) NOT NULL,
  `lot_id` varchar(36) DEFAULT NULL,
  `lot_revision_id` varchar(36) DEFAULT NULL,
  `display_order` int(11) NOT NULL CHECK (`display_order` > 0),
  `include_in_document` tinyint(1) NOT NULL DEFAULT 1,
  `usage_state` varchar(12) NOT NULL DEFAULT 'ACTIVE' CHECK (case `usage_state` when 'ACTIVE' then 1 when 'INACTIVE' then 1 else 0 end = 1),
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `content_json` text NOT NULL,
  `content_hash` varchar(64) NOT NULL,
  `source_document_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_by` varchar(50) DEFAULT NULL,
  `updated_at_utc` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`use_id`),
  UNIQUE KEY `study_id` (`study_id`,`role_code`,`usage_key`),
  KEY `source_document_id` (`source_document_id`),
  KEY `created_by` (`created_by`),
  KEY `updated_by` (`updated_by`),
  KEY `resource_id` (`resource_id`,`resource_revision_id`),
  KEY `resource_id_2` (`resource_id`,`lot_id`),
  KEY `lot_id` (`lot_id`,`lot_revision_id`),
  KEY `idx_study_resource_order` (`study_id`,`role_code`,`display_order`,`use_id`),
  CONSTRAINT `bda_study_resource_use_ibfk_1` FOREIGN KEY (`source_document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_study_resource_use_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_study_resource_use_ibfk_3` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_study_resource_use_ibfk_4` FOREIGN KEY (`study_id`, `role_code`) REFERENCES `bda_study_resource_set` (`study_id`, `role_code`),
  CONSTRAINT `bda_study_resource_use_ibfk_5` FOREIGN KEY (`resource_id`, `resource_revision_id`) REFERENCES `bda_resource_revision` (`resource_id`, `resource_revision_id`),
  CONSTRAINT `bda_study_resource_use_ibfk_6` FOREIGN KEY (`resource_id`, `lot_id`) REFERENCES `bda_resource_lot` (`resource_id`, `lot_id`),
  CONSTRAINT `bda_study_resource_use_ibfk_7` FOREIGN KEY (`lot_id`, `lot_revision_id`) REFERENCES `bda_resource_lot_revision` (`lot_id`, `lot_revision_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_review_event` (
  `review_event_id` varchar(36) NOT NULL,
  `group_id` varchar(36) NOT NULL,
  `item_revision_id` varchar(36) DEFAULT NULL,
  `from_status` varchar(20) NOT NULL,
  `to_status` varchar(20) NOT NULL,
  `content_hash` varchar(64) NOT NULL,
  `actor_id` varchar(50) NOT NULL,
  `approval_policy` varchar(24) NOT NULL DEFAULT 'TWO_PERSON',
  `change_id` varchar(36) NOT NULL,
  `recorded_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`review_event_id`),
  KEY `group_id` (`group_id`),
  KEY `item_revision_id` (`item_revision_id`),
  KEY `actor_id` (`actor_id`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_analysis_review_event_ibfk_1` FOREIGN KEY (`group_id`) REFERENCES `bda_analysis_code_group` (`group_id`),
  CONSTRAINT `bda_analysis_review_event_ibfk_2` FOREIGN KEY (`item_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `bda_analysis_review_event_ibfk_3` FOREIGN KEY (`actor_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_analysis_review_event_ibfk_4` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_analysis_word_copy` (
  `copy_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `trial_id` varchar(36) NOT NULL,
  `engine_version` varchar(40) NOT NULL,
  `template_hash` varchar(64) NOT NULL,
  `trial_hash` varchar(64) NOT NULL,
  `outline_revision` bigint(20) NOT NULL,
  `object_id` varchar(36) NOT NULL,
  `manifest_json` text NOT NULL,
  `manifest_sha256` varchar(64) NOT NULL,
  `change_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`copy_id`),
  UNIQUE KEY `study_id` (`study_id`,`template_id`,`trial_id`,`outline_revision`,`engine_version`),
  KEY `template_id` (`template_id`),
  KEY `trial_id` (`trial_id`),
  KEY `object_id` (`object_id`),
  KEY `change_id` (`change_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_analysis_word_copy_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_analysis_word_copy_ibfk_2` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_analysis_word_copy_ibfk_3` FOREIGN KEY (`trial_id`) REFERENCES `bda_analysis_code_trial` (`trial_id`),
  CONSTRAINT `bda_analysis_word_copy_ibfk_4` FOREIGN KEY (`object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_analysis_word_copy_ibfk_5` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_analysis_word_copy_ibfk_6` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_audit_document_impact` (
  `change_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `section_id` varchar(36) NOT NULL,
  PRIMARY KEY (`change_id`,`document_id`,`section_id`),
  KEY `document_id` (`document_id`),
  KEY `section_id` (`section_id`),
  CONSTRAINT `bda_audit_document_impact_ibfk_1` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_audit_document_impact_ibfk_2` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_audit_document_impact_ibfk_3` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_audit_impact` (
  `change_id` varchar(36) NOT NULL,
  `field_key` varchar(100) NOT NULL,
  `section_id` varchar(36) NOT NULL,
  `block_id` varchar(36) NOT NULL,
  PRIMARY KEY (`change_id`,`field_key`,`section_id`,`block_id`),
  KEY `field_key` (`field_key`),
  KEY `section_id` (`section_id`),
  KEY `block_id` (`block_id`),
  CONSTRAINT `bda_audit_impact_ibfk_1` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_audit_impact_ibfk_2` FOREIGN KEY (`field_key`) REFERENCES `bda_field_definition` (`field_key`),
  CONSTRAINT `bda_audit_impact_ibfk_3` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_audit_impact_ibfk_4` FOREIGN KEY (`block_id`) REFERENCES `bda_template_block` (`block_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_mvr_draft_checkpoint` (
  `checkpoint_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `checkpoint_revision` bigint(20) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `change_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`checkpoint_id`),
  UNIQUE KEY `draft_id` (`draft_id`,`checkpoint_revision`),
  UNIQUE KEY `draft_id_2` (`draft_id`,`draft_revision`),
  KEY `change_id` (`change_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_mvr_draft_checkpoint_ibfk_1` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_mvr_draft_checkpoint_ibfk_2` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_mvr_draft_checkpoint_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_plan_source` (
  `source_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `snapshot_id` varchar(36) NOT NULL,
  `source_kind` varchar(32) NOT NULL DEFAULT 'P1_DATA_CONFIRMED',
  `purpose` varchar(16) NOT NULL DEFAULT 'TEST_ONLY',
  `policy_revision` varchar(40) NOT NULL,
  `snapshot_sha256` varchar(64) NOT NULL,
  `mapping_sha256` varchar(64) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `confirmed_by` varchar(50) NOT NULL,
  `confirmed_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`source_id`),
  UNIQUE KEY `snapshot_id` (`snapshot_id`,`sha256`),
  KEY `document_id` (`document_id`),
  KEY `confirmed_by` (`confirmed_by`),
  KEY `change_id` (`change_id`),
  KEY `ix_plan_source_study` (`study_id`,`confirmed_at`),
  CONSTRAINT `bda_plan_source_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_plan_source_ibfk_2` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_plan_source_ibfk_3` FOREIGN KEY (`snapshot_id`) REFERENCES `bda_document_snapshot` (`snapshot_id`),
  CONSTRAINT `bda_plan_source_ibfk_4` FOREIGN KEY (`confirmed_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_plan_source_ibfk_5` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`source_kind` = 'P1_DATA_CONFIRMED'),
  CONSTRAINT `CONSTRAINT_2` CHECK (`purpose` = 'TEST_ONLY')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_revision` (
  `project_revision_id` varchar(36) NOT NULL,
  `project_id` varchar(36) NOT NULL,
  `revision_no` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `reason` varchar(300) NOT NULL,
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`project_revision_id`),
  UNIQUE KEY `project_id` (`project_id`,`revision_no`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_project_revision_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_project_revision_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_project_revision_ibfk_3` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`revision_no` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_project_schedule` (
  `schedule_id` varchar(36) NOT NULL,
  `project_id` varchar(36) NOT NULL,
  `schedule_code_id` varchar(36) NOT NULL,
  `planned_date` date DEFAULT NULL,
  `actual_date` date DEFAULT NULL,
  `planned_status` varchar(24) NOT NULL DEFAULT 'UNSET',
  `actual_status` varchar(24) NOT NULL DEFAULT 'UNSET',
  `planned_reason` varchar(300) NOT NULL DEFAULT '',
  `actual_reason` varchar(300) NOT NULL DEFAULT '',
  `source_document_version_id` varchar(36) DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `created_by` varchar(50) NOT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_by` varchar(50) NOT NULL,
  `updated_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`schedule_id`),
  UNIQUE KEY `project_id` (`project_id`,`schedule_code_id`),
  KEY `schedule_code_id` (`schedule_code_id`),
  KEY `source_document_version_id` (`source_document_version_id`),
  KEY `created_by` (`created_by`),
  KEY `updated_by` (`updated_by`),
  CONSTRAINT `bda_project_schedule_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_project_schedule_ibfk_2` FOREIGN KEY (`schedule_code_id`) REFERENCES `system_codes` (`code_id`),
  CONSTRAINT `bda_project_schedule_ibfk_3` FOREIGN KEY (`source_document_version_id`) REFERENCES `bda_document_snapshot` (`snapshot_id`),
  CONSTRAINT `bda_project_schedule_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_project_schedule_ibfk_5` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`planned_status` = 'VALUE' and `planned_date` is not null or `planned_status` = 'UNSET' and `planned_date` is null or `planned_status` = 'NOT_APPLICABLE' and `planned_date` is null and octet_length(trim(`planned_reason`)) > 0),
  CONSTRAINT `CONSTRAINT_2` CHECK (`actual_status` = 'VALUE' and `actual_date` is not null or `actual_status` = 'UNSET' and `actual_date` is null or `actual_status` = 'NOT_APPLICABLE' and `actual_date` is null and octet_length(trim(`actual_reason`)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_map_revision` (
  `mapping_id` varchar(36) NOT NULL,
  `layer` varchar(24) NOT NULL,
  `scope_key` varchar(80) NOT NULL,
  `source_template_id` varchar(36) DEFAULT NULL,
  `target_template_id` varchar(36) NOT NULL,
  `revision_no` bigint(20) NOT NULL,
  `purpose` varchar(16) NOT NULL DEFAULT 'TEST_ONLY',
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`mapping_id`),
  UNIQUE KEY `layer` (`layer`,`scope_key`,`revision_no`),
  KEY `source_template_id` (`source_template_id`),
  KEY `target_template_id` (`target_template_id`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_report_map_revision_ibfk_1` FOREIGN KEY (`layer`) REFERENCES `bda_report_mapping_layer` (`code`),
  CONSTRAINT `bda_report_map_revision_ibfk_2` FOREIGN KEY (`source_template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_report_map_revision_ibfk_3` FOREIGN KEY (`target_template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_report_map_revision_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_map_revision_ibfk_5` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`revision_no` > 0),
  CONSTRAINT `CONSTRAINT_2` CHECK (`purpose` = 'TEST_ONLY')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_result_source` (
  `source_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `storage_object_id` varchar(36) NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `file_name` varchar(200) NOT NULL,
  `file_kind` varchar(12) NOT NULL,
  `parser_version` varchar(40) NOT NULL,
  `inventory_object_id` varchar(36) NOT NULL,
  `inventory_sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`source_id`),
  UNIQUE KEY `draft_id` (`draft_id`,`sha256`),
  KEY `study_id` (`study_id`),
  KEY `storage_object_id` (`storage_object_id`),
  KEY `inventory_object_id` (`inventory_object_id`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  KEY `ix_report_source_draft` (`draft_id`,`created_at`),
  CONSTRAINT `bda_report_result_source_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_report_result_source_ibfk_2` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_report_result_source_ibfk_3` FOREIGN KEY (`storage_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_report_result_source_ibfk_4` FOREIGN KEY (`inventory_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_report_result_source_ibfk_5` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_result_source_ibfk_6` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resolution_request` (
  `request_id` varchar(36) NOT NULL,
  `study_id` varchar(36) NOT NULL,
  `document_id` varchar(36) DEFAULT NULL,
  `request_type` varchar(12) NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'REQUESTED',
  `template_id` varchar(36) DEFAULT NULL,
  `section_id` varchar(36) DEFAULT NULL,
  `block_id` varchar(36) DEFAULT NULL,
  `field_key` varchar(100) NOT NULL DEFAULT '',
  `source_context` text NOT NULL,
  `context_hash` varchar(64) NOT NULL,
  `open_key` varchar(64) DEFAULT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `assigned_to` varchar(50) DEFAULT NULL,
  `resolution_ref` varchar(36) DEFAULT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`request_id`),
  UNIQUE KEY `open_key` (`open_key`),
  KEY `request_type` (`request_type`),
  KEY `status` (`status`),
  KEY `template_id` (`template_id`),
  KEY `section_id` (`section_id`),
  KEY `block_id` (`block_id`),
  KEY `created_by` (`created_by`),
  KEY `assigned_to` (`assigned_to`),
  KEY `resolution_ref` (`resolution_ref`),
  KEY `ix_resolution_document` (`document_id`,`status`),
  KEY `ix_resolution_study` (`study_id`,`status`),
  CONSTRAINT `bda_resolution_request_ibfk_1` FOREIGN KEY (`study_id`) REFERENCES `bda_study` (`study_id`),
  CONSTRAINT `bda_resolution_request_ibfk_10` FOREIGN KEY (`resolution_ref`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_resolution_request_ibfk_2` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_resolution_request_ibfk_3` FOREIGN KEY (`request_type`) REFERENCES `bda_resolution_type` (`code`),
  CONSTRAINT `bda_resolution_request_ibfk_4` FOREIGN KEY (`status`) REFERENCES `bda_resolution_status` (`code`),
  CONSTRAINT `bda_resolution_request_ibfk_5` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_resolution_request_ibfk_6` FOREIGN KEY (`section_id`) REFERENCES `bda_template_section` (`section_id`),
  CONSTRAINT `bda_resolution_request_ibfk_7` FOREIGN KEY (`block_id`) REFERENCES `bda_template_block` (`block_id`),
  CONSTRAINT `bda_resolution_request_ibfk_8` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_resolution_request_ibfk_9` FOREIGN KEY (`assigned_to`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_snapshot_word_output` (
  `output_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `snapshot_id` varchar(36) NOT NULL,
  `mapping_snapshot_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `engine_version` varchar(40) NOT NULL,
  `input_hash` varchar(64) NOT NULL,
  `mapping_hash` varchar(64) NOT NULL,
  `template_hash` varchar(64) NOT NULL,
  `allow_partial` tinyint(1) NOT NULL,
  `word_object_id` varchar(36) NOT NULL,
  `report_object_id` varchar(36) NOT NULL,
  `summary_json` text NOT NULL,
  `change_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`output_id`),
  UNIQUE KEY `snapshot_id` (`snapshot_id`,`engine_version`,`allow_partial`),
  KEY `mapping_snapshot_id` (`mapping_snapshot_id`),
  KEY `template_id` (`template_id`),
  KEY `word_object_id` (`word_object_id`),
  KEY `report_object_id` (`report_object_id`),
  KEY `change_id` (`change_id`),
  KEY `created_by` (`created_by`),
  KEY `document_id` (`document_id`,`snapshot_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_2` FOREIGN KEY (`mapping_snapshot_id`) REFERENCES `bda_mapping_snapshot` (`mapping_snapshot_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_3` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_4` FOREIGN KEY (`word_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_5` FOREIGN KEY (`report_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_6` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_7` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_snapshot_word_output_ibfk_8` FOREIGN KEY (`document_id`, `snapshot_id`) REFERENCES `bda_document_snapshot` (`document_id`, `snapshot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_program_compile` (
  `compile_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `compile_no` int(11) NOT NULL,
  `program_revision` bigint(20) NOT NULL,
  `compiler_version` varchar(40) NOT NULL,
  `definition_hash` varchar(64) NOT NULL,
  `source_hash` varchar(64) NOT NULL,
  `manifest_json` mediumtext NOT NULL,
  `manifest_hash` varchar(64) NOT NULL,
  `word_object_id` varchar(36) NOT NULL,
  `word_hash` varchar(64) NOT NULL,
  `change_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`compile_id`),
  UNIQUE KEY `template_id` (`template_id`,`compile_no`),
  UNIQUE KEY `template_id_2` (`template_id`,`definition_hash`,`compiler_version`),
  KEY `word_object_id` (`word_object_id`),
  KEY `change_id` (`change_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_word_program_compile_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_word_program_compile_ibfk_2` FOREIGN KEY (`word_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_word_program_compile_ibfk_3` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_word_program_compile_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_review_event` (
  `event_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `action` varchar(12) NOT NULL,
  `from_status` varchar(16) NOT NULL,
  `to_status` varchar(16) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `snapshot_id` varchar(36) DEFAULT NULL,
  `compile_id` varchar(36) DEFAULT NULL,
  `actor` varchar(50) NOT NULL,
  `reason` varchar(1000) NOT NULL DEFAULT '',
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `related_submit_event_id` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`event_id`),
  KEY `from_status` (`from_status`),
  KEY `to_status` (`to_status`),
  KEY `snapshot_id` (`snapshot_id`),
  KEY `compile_id` (`compile_id`),
  KEY `actor` (`actor`),
  KEY `idx_review_event_document` (`document_id`,`created_at_utc`),
  KEY `fk_review_related_submit` (`related_submit_event_id`),
  CONSTRAINT `bda_document_review_event_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_review_event_ibfk_2` FOREIGN KEY (`from_status`) REFERENCES `bda_document_status` (`code`),
  CONSTRAINT `bda_document_review_event_ibfk_3` FOREIGN KEY (`to_status`) REFERENCES `bda_document_status` (`code`),
  CONSTRAINT `bda_document_review_event_ibfk_4` FOREIGN KEY (`snapshot_id`) REFERENCES `bda_document_snapshot` (`snapshot_id`),
  CONSTRAINT `bda_document_review_event_ibfk_5` FOREIGN KEY (`compile_id`) REFERENCES `bda_word_program_compile` (`compile_id`),
  CONSTRAINT `bda_document_review_event_ibfk_6` FOREIGN KEY (`actor`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_review_related_submit` FOREIGN KEY (`related_submit_event_id`) REFERENCES `bda_document_review_event` (`event_id`),
  CONSTRAINT `ck_review_event_action` CHECK (case `action` when 'SUBMIT' then 1 when 'REJECT' then 1 when 'APPROVE' then 1 when 'SUPERSEDE' then 1 when 'WITHDRAW' then 1 else 0 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_plan_import_preview` (
  `preview_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `source_id` varchar(36) NOT NULL,
  `mapping_id` varchar(36) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `expires_at` timestamp NOT NULL,
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`preview_id`),
  KEY `draft_id` (`draft_id`),
  KEY `source_id` (`source_id`),
  KEY `mapping_id` (`mapping_id`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_plan_import_preview_ibfk_1` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_plan_import_preview_ibfk_2` FOREIGN KEY (`source_id`) REFERENCES `bda_plan_source` (`source_id`),
  CONSTRAINT `bda_plan_import_preview_ibfk_3` FOREIGN KEY (`mapping_id`) REFERENCES `bda_report_map_revision` (`mapping_id`),
  CONSTRAINT `bda_plan_import_preview_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_plan_import_preview_ibfk_5` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_plan_source_event` (
  `event_id` varchar(36) NOT NULL,
  `source_id` varchar(36) NOT NULL,
  `action` varchar(16) NOT NULL DEFAULT 'INVALIDATE',
  `change_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`event_id`),
  UNIQUE KEY `source_id` (`source_id`),
  KEY `change_id` (`change_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_plan_source_event_ibfk_1` FOREIGN KEY (`source_id`) REFERENCES `bda_plan_source` (`source_id`),
  CONSTRAINT `bda_plan_source_event_ibfk_2` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `bda_plan_source_event_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`action` = 'INVALIDATE')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_result_dataset` (
  `dataset_id` varchar(36) NOT NULL,
  `source_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `profile_json` text NOT NULL,
  `profile_sha256` varchar(64) NOT NULL,
  `content_object_id` varchar(36) NOT NULL,
  `content_sha256` varchar(64) NOT NULL,
  `validation_state` varchar(24) NOT NULL,
  `issues_json` text NOT NULL,
  `row_count` int(11) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`dataset_id`),
  UNIQUE KEY `source_id` (`source_id`,`profile_sha256`),
  KEY `draft_id` (`draft_id`),
  KEY `content_object_id` (`content_object_id`),
  KEY `validation_state` (`validation_state`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  KEY `ix_report_dataset_source` (`source_id`,`created_at`),
  CONSTRAINT `bda_report_result_dataset_ibfk_1` FOREIGN KEY (`source_id`) REFERENCES `bda_report_result_source` (`source_id`),
  CONSTRAINT `bda_report_result_dataset_ibfk_2` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_report_result_dataset_ibfk_3` FOREIGN KEY (`content_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_report_result_dataset_ibfk_4` FOREIGN KEY (`validation_state`) REFERENCES `bda_report_validation_state` (`code`),
  CONSTRAINT `bda_report_result_dataset_ibfk_5` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_result_dataset_ibfk_6` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`row_count` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_result_source_event` (
  `event_id` varchar(36) NOT NULL,
  `source_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`event_id`),
  UNIQUE KEY `source_id` (`source_id`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_report_result_source_event_ibfk_1` FOREIGN KEY (`source_id`) REFERENCES `bda_report_result_source` (`source_id`),
  CONSTRAINT `bda_report_result_source_event_ibfk_2` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_result_source_event_ibfk_3` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_word_check` (
  `check_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `mapping_id` varchar(36) NOT NULL,
  `template_sha256` varchar(64) NOT NULL,
  `mapping_sha256` varchar(64) NOT NULL,
  `validation_state` varchar(24) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`check_id`),
  KEY `template_id` (`template_id`),
  KEY `mapping_id` (`mapping_id`),
  KEY `validation_state` (`validation_state`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_report_word_check_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_report_word_check_ibfk_2` FOREIGN KEY (`mapping_id`) REFERENCES `bda_report_map_revision` (`mapping_id`),
  CONSTRAINT `bda_report_word_check_ibfk_3` FOREIGN KEY (`validation_state`) REFERENCES `bda_report_validation_state` (`code`),
  CONSTRAINT `bda_report_word_check_ibfk_4` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_word_check_ibfk_5` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resolution_event` (
  `event_id` varchar(36) NOT NULL,
  `request_id` varchar(36) NOT NULL,
  `request_revision` bigint(20) NOT NULL,
  `action` varchar(24) NOT NULL,
  `comment_text` varchar(2000) NOT NULL,
  `actor_id` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`event_id`),
  UNIQUE KEY `request_id` (`request_id`,`request_revision`),
  KEY `actor_id` (`actor_id`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_resolution_event_ibfk_1` FOREIGN KEY (`request_id`) REFERENCES `bda_resolution_request` (`request_id`),
  CONSTRAINT `bda_resolution_event_ibfk_2` FOREIGN KEY (`actor_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_resolution_event_ibfk_3` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_render_snapshot` (
  `render_snapshot_id` varchar(36) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `source_sha256` varchar(64) NOT NULL,
  `render_engine_version` varchar(100) NOT NULL,
  `state` varchar(24) NOT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  `source_mode` varchar(16) NOT NULL DEFAULT 'SOURCE',
  `source_object_id` varchar(36) DEFAULT NULL,
  `source_compile_id` varchar(36) DEFAULT NULL,
  `source_output_id` varchar(36) DEFAULT NULL,
  `source_document_id` varchar(36) DEFAULT NULL,
  `request_key` varchar(64) DEFAULT NULL,
  `requested_by` varchar(50) DEFAULT NULL,
  `job_state` varchar(16) NOT NULL DEFAULT 'LEGACY',
  `worker_token` varchar(36) DEFAULT NULL,
  `progress_pages` int(11) NOT NULL DEFAULT 0,
  `page_count` int(11) NOT NULL DEFAULT 0,
  `error_code` varchar(60) DEFAULT NULL,
  `error_message` varchar(300) DEFAULT NULL,
  `heartbeat_at_utc` timestamp NULL DEFAULT NULL,
  `completed_at_utc` timestamp NULL DEFAULT NULL,
  `pdf_object_id` varchar(36) DEFAULT NULL,
  `manifest_json` longtext DEFAULT NULL,
  `manifest_hash` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`render_snapshot_id`),
  KEY `template_id` (`template_id`),
  KEY `source_object_id` (`source_object_id`),
  KEY `source_compile_id` (`source_compile_id`),
  KEY `source_output_id` (`source_output_id`),
  KEY `source_document_id` (`source_document_id`),
  KEY `requested_by` (`requested_by`),
  KEY `pdf_object_id` (`pdf_object_id`),
  KEY `idx_word_preview_queue` (`job_state`,`created_at_utc`),
  KEY `idx_word_preview_cache` (`request_key`,`job_state`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_2` FOREIGN KEY (`source_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_3` FOREIGN KEY (`source_compile_id`) REFERENCES `bda_word_program_compile` (`compile_id`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_4` FOREIGN KEY (`source_output_id`) REFERENCES `bda_snapshot_word_output` (`output_id`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_5` FOREIGN KEY (`source_document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_6` FOREIGN KEY (`requested_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_template_render_snapshot_ibfk_7` FOREIGN KEY (`pdf_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (case `state` when 'PENDING_ENGINE' then 1 when 'READY' then 1 when 'FAILED' then 1 else 0 end = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_program_config` (
  `template_id` varchar(36) NOT NULL,
  `row_revision` bigint(20) NOT NULL DEFAULT 0,
  `compiled_id` varchar(36) DEFAULT NULL,
  `execution_policy` varchar(32) NOT NULL DEFAULT 'LEGACY_V021',
  PRIMARY KEY (`template_id`),
  KEY `compiled_id` (`compiled_id`),
  CONSTRAINT `bda_word_program_config_ibfk_1` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_word_program_config_ibfk_2` FOREIGN KEY (`compiled_id`) REFERENCES `bda_word_program_compile` (`compile_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_document_approval` (
  `approval_id` varchar(36) NOT NULL,
  `document_id` varchar(36) NOT NULL,
  `review_event_id` varchar(36) NOT NULL,
  `snapshot_id` varchar(36) NOT NULL,
  `snapshot_sha256` varchar(64) NOT NULL,
  `template_id` varchar(36) NOT NULL,
  `template_sha256` varchar(64) NOT NULL,
  `compile_id` varchar(36) NOT NULL,
  `manifest_sha256` varchar(64) NOT NULL,
  `field_catalog_revision_ids` varchar(1000) NOT NULL,
  `project_id` varchar(36) NOT NULL,
  `project_revision_no` bigint(20) NOT NULL,
  `project_snapshot_sha256` varchar(64) NOT NULL,
  `output_docx_sha256` varchar(64) NOT NULL,
  `policy_json` text NOT NULL,
  `approved_by` varchar(50) NOT NULL,
  `approver_assignment_id` varchar(36) NOT NULL,
  `approved_at_utc` varchar(20) NOT NULL,
  `approval_sha256` varchar(64) NOT NULL,
  `output_storage_object_id` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`approval_id`),
  UNIQUE KEY `uq_document_approval` (`document_id`),
  UNIQUE KEY `uq_approved_docx_object` (`output_storage_object_id`),
  KEY `review_event_id` (`review_event_id`),
  KEY `snapshot_id` (`snapshot_id`),
  KEY `template_id` (`template_id`),
  KEY `compile_id` (`compile_id`),
  KEY `project_id` (`project_id`),
  KEY `approved_by` (`approved_by`),
  KEY `approver_assignment_id` (`approver_assignment_id`),
  CONSTRAINT `bda_document_approval_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_document_approval_ibfk_2` FOREIGN KEY (`review_event_id`) REFERENCES `bda_document_review_event` (`event_id`),
  CONSTRAINT `bda_document_approval_ibfk_3` FOREIGN KEY (`snapshot_id`) REFERENCES `bda_document_snapshot` (`snapshot_id`),
  CONSTRAINT `bda_document_approval_ibfk_4` FOREIGN KEY (`template_id`) REFERENCES `bda_document_template` (`template_id`),
  CONSTRAINT `bda_document_approval_ibfk_5` FOREIGN KEY (`compile_id`) REFERENCES `bda_word_program_compile` (`compile_id`),
  CONSTRAINT `bda_document_approval_ibfk_6` FOREIGN KEY (`project_id`) REFERENCES `bda_project` (`project_id`),
  CONSTRAINT `bda_document_approval_ibfk_7` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_document_approval_ibfk_8` FOREIGN KEY (`approver_assignment_id`) REFERENCES `bda_project_user_assignment` (`assignment_id`),
  CONSTRAINT `fk_approved_docx_object` FOREIGN KEY (`output_storage_object_id`) REFERENCES `bda_storage_object` (`object_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_plan_import_batch` (
  `batch_id` varchar(36) NOT NULL,
  `preview_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `source_id` varchar(36) NOT NULL,
  `mapping_id` varchar(36) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `imported_by` varchar(50) NOT NULL,
  `imported_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`batch_id`),
  UNIQUE KEY `preview_id` (`preview_id`),
  UNIQUE KEY `draft_id` (`draft_id`,`draft_revision`),
  KEY `source_id` (`source_id`),
  KEY `mapping_id` (`mapping_id`),
  KEY `imported_by` (`imported_by`),
  KEY `change_id` (`change_id`),
  KEY `ix_import_batch_draft` (`draft_id`,`draft_revision`),
  CONSTRAINT `bda_plan_import_batch_ibfk_1` FOREIGN KEY (`preview_id`) REFERENCES `bda_plan_import_preview` (`preview_id`),
  CONSTRAINT `bda_plan_import_batch_ibfk_2` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_plan_import_batch_ibfk_3` FOREIGN KEY (`source_id`) REFERENCES `bda_plan_source` (`source_id`),
  CONSTRAINT `bda_plan_import_batch_ibfk_4` FOREIGN KEY (`mapping_id`) REFERENCES `bda_report_map_revision` (`mapping_id`),
  CONSTRAINT `bda_plan_import_batch_ibfk_5` FOREIGN KEY (`imported_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_plan_import_batch_ibfk_6` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_dataset_verification` (
  `verification_id` varchar(36) NOT NULL,
  `dataset_id` varchar(36) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `verified_by` varchar(50) NOT NULL,
  `verified_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`verification_id`),
  UNIQUE KEY `dataset_id` (`dataset_id`),
  KEY `verified_by` (`verified_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_report_dataset_verification_ibfk_1` FOREIGN KEY (`dataset_id`) REFERENCES `bda_report_result_dataset` (`dataset_id`),
  CONSTRAINT `bda_report_dataset_verification_ibfk_2` FOREIGN KEY (`verified_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_dataset_verification_ibfk_3` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_result_apply` (
  `apply_id` varchar(36) NOT NULL,
  `request_key` varchar(36) NOT NULL,
  `dataset_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `target_field` varchar(100) NOT NULL,
  `mapping_id` varchar(36) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `content_json` text NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`apply_id`),
  UNIQUE KEY `request_key` (`request_key`),
  UNIQUE KEY `draft_id` (`draft_id`,`draft_revision`),
  KEY `dataset_id` (`dataset_id`),
  KEY `target_field` (`target_field`),
  KEY `mapping_id` (`mapping_id`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  CONSTRAINT `bda_report_result_apply_ibfk_1` FOREIGN KEY (`dataset_id`) REFERENCES `bda_report_result_dataset` (`dataset_id`),
  CONSTRAINT `bda_report_result_apply_ibfk_2` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_report_result_apply_ibfk_3` FOREIGN KEY (`target_field`) REFERENCES `bda_report_field` (`field_key`),
  CONSTRAINT `bda_report_result_apply_ibfk_4` FOREIGN KEY (`mapping_id`) REFERENCES `bda_report_map_revision` (`mapping_id`),
  CONSTRAINT `bda_report_result_apply_ibfk_5` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_result_apply_ibfk_6` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_result_observation` (
  `dataset_id` varchar(36) NOT NULL,
  `row_no` int(11) NOT NULL,
  `observation_key` varchar(64) NOT NULL,
  `batch_id` varchar(100) NOT NULL,
  `sample_id` varchar(100) NOT NULL,
  `validation_item` varchar(100) NOT NULL,
  `qc_level` varchar(60) NOT NULL,
  `repeat_no` int(11) NOT NULL,
  `nominal_value` varchar(100) NOT NULL,
  `measured_value` varchar(100) NOT NULL,
  `qualifier` varchar(12) NOT NULL,
  `unit_code` varchar(20) NOT NULL,
  `unit_revision_id` varchar(36) NOT NULL,
  `source_row` int(11) NOT NULL,
  PRIMARY KEY (`dataset_id`,`row_no`),
  UNIQUE KEY `dataset_id` (`dataset_id`,`observation_key`),
  KEY `qualifier` (`qualifier`),
  KEY `unit_code` (`unit_code`),
  KEY `unit_revision_id` (`unit_revision_id`),
  CONSTRAINT `bda_report_result_observation_ibfk_1` FOREIGN KEY (`dataset_id`) REFERENCES `bda_report_result_dataset` (`dataset_id`),
  CONSTRAINT `bda_report_result_observation_ibfk_2` FOREIGN KEY (`qualifier`) REFERENCES `bda_report_result_qualifier` (`code`),
  CONSTRAINT `bda_report_result_observation_ibfk_3` FOREIGN KEY (`unit_code`) REFERENCES `bda_unit` (`unit_code`),
  CONSTRAINT `bda_report_result_observation_ibfk_4` FOREIGN KEY (`unit_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_revision_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`repeat_no` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_word_output` (
  `output_id` varchar(36) NOT NULL,
  `draft_id` varchar(36) NOT NULL,
  `draft_revision` bigint(20) NOT NULL,
  `check_id` varchar(36) NOT NULL,
  `checkpoint_id` varchar(36) NOT NULL,
  `storage_object_id` varchar(36) NOT NULL,
  `sha256` varchar(64) NOT NULL,
  `manifest_json` text NOT NULL,
  `manifest_sha256` varchar(64) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `change_id` varchar(36) NOT NULL,
  PRIMARY KEY (`output_id`),
  UNIQUE KEY `draft_id` (`draft_id`,`draft_revision`,`check_id`),
  KEY `check_id` (`check_id`),
  KEY `checkpoint_id` (`checkpoint_id`),
  KEY `storage_object_id` (`storage_object_id`),
  KEY `created_by` (`created_by`),
  KEY `change_id` (`change_id`),
  KEY `ix_report_output_draft` (`draft_id`,`draft_revision`),
  CONSTRAINT `bda_report_word_output_ibfk_1` FOREIGN KEY (`draft_id`) REFERENCES `bda_mvr_draft` (`draft_id`),
  CONSTRAINT `bda_report_word_output_ibfk_2` FOREIGN KEY (`check_id`) REFERENCES `bda_report_word_check` (`check_id`),
  CONSTRAINT `bda_report_word_output_ibfk_3` FOREIGN KEY (`checkpoint_id`) REFERENCES `bda_mvr_draft_checkpoint` (`checkpoint_id`),
  CONSTRAINT `bda_report_word_output_ibfk_4` FOREIGN KEY (`storage_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `bda_report_word_output_ibfk_5` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `bda_report_word_output_ibfk_6` FOREIGN KEY (`change_id`) REFERENCES `bda_audit_change` (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_resolution_notification` (
  `notification_id` varchar(36) NOT NULL,
  `request_id` varchar(36) NOT NULL,
  `event_id` varchar(36) NOT NULL,
  `recipient_id` varchar(50) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `seen_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`notification_id`),
  UNIQUE KEY `event_id` (`event_id`,`recipient_id`),
  KEY `request_id` (`request_id`),
  KEY `ix_resolution_notification_inbox` (`recipient_id`,`seen_at`),
  CONSTRAINT `bda_resolution_notification_ibfk_1` FOREIGN KEY (`request_id`) REFERENCES `bda_resolution_request` (`request_id`),
  CONSTRAINT `bda_resolution_notification_ibfk_2` FOREIGN KEY (`event_id`) REFERENCES `bda_resolution_event` (`event_id`),
  CONSTRAINT `bda_resolution_notification_ibfk_3` FOREIGN KEY (`recipient_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_render_page` (
  `render_snapshot_id` varchar(36) NOT NULL,
  `page_index` int(11) NOT NULL,
  `image_object_id` varchar(36) NOT NULL,
  `page_label` varchar(50) NOT NULL,
  `image_width` int(11) DEFAULT NULL,
  `image_height` int(11) DEFAULT NULL,
  PRIMARY KEY (`render_snapshot_id`,`page_index`),
  KEY `image_object_id` (`image_object_id`),
  CONSTRAINT `bda_template_render_page_ibfk_1` FOREIGN KEY (`render_snapshot_id`) REFERENCES `bda_template_render_snapshot` (`render_snapshot_id`),
  CONSTRAINT `bda_template_render_page_ibfk_2` FOREIGN KEY (`image_object_id`) REFERENCES `bda_storage_object` (`object_id`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`page_index` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_preview_target` (
  `render_snapshot_id` varchar(36) NOT NULL,
  `target_key` varchar(64) NOT NULL,
  `story_part` varchar(150) NOT NULL,
  `target_kind` varchar(24) NOT NULL,
  `source_path` varchar(1000) NOT NULL,
  `location_state` varchar(24) NOT NULL,
  `location_message` varchar(300) NOT NULL DEFAULT '',
  PRIMARY KEY (`render_snapshot_id`,`target_key`),
  CONSTRAINT `bda_word_preview_target_ibfk_1` FOREIGN KEY (`render_snapshot_id`) REFERENCES `bda_template_render_snapshot` (`render_snapshot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_report_plan_reference` (
  `document_id` varchar(36) NOT NULL,
  `plan_approval_id` varchar(36) NOT NULL,
  `created_by` varchar(50) NOT NULL,
  `created_at_utc` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`document_id`),
  KEY `plan_approval_id` (`plan_approval_id`),
  KEY `created_by` (`created_by`),
  CONSTRAINT `bda_report_plan_reference_ibfk_1` FOREIGN KEY (`document_id`) REFERENCES `bda_study_document` (`document_id`),
  CONSTRAINT `bda_report_plan_reference_ibfk_2` FOREIGN KEY (`plan_approval_id`) REFERENCES `bda_document_approval` (`approval_id`),
  CONSTRAINT `bda_report_plan_reference_ibfk_3` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_template_render_occurrence` (
  `render_snapshot_id` varchar(36) NOT NULL,
  `page_index` int(11) NOT NULL,
  `occurrence_id` varchar(64) NOT NULL,
  `ordinal` int(11) NOT NULL,
  `box_x` decimal(9,6) NOT NULL,
  `box_y` decimal(9,6) NOT NULL,
  `box_width` decimal(9,6) NOT NULL,
  `box_height` decimal(9,6) NOT NULL,
  PRIMARY KEY (`render_snapshot_id`,`page_index`,`occurrence_id`,`ordinal`),
  KEY `occurrence_id` (`occurrence_id`),
  CONSTRAINT `bda_template_render_occurrence_ibfk_1` FOREIGN KEY (`occurrence_id`) REFERENCES `bda_template_marker_occurrence` (`occurrence_id`),
  CONSTRAINT `bda_template_render_occurrence_ibfk_2` FOREIGN KEY (`render_snapshot_id`, `page_index`) REFERENCES `bda_template_render_page` (`render_snapshot_id`, `page_index`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`box_x` >= 0 and `box_y` >= 0 and `box_width` > 0 and `box_height` > 0 and `box_x` + `box_width` <= 1 and `box_y` + `box_height` <= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `bda_word_preview_box` (
  `render_snapshot_id` varchar(36) NOT NULL,
  `target_key` varchar(64) NOT NULL,
  `page_index` int(11) NOT NULL,
  `ordinal` int(11) NOT NULL,
  `box_x` decimal(9,6) NOT NULL,
  `box_y` decimal(9,6) NOT NULL,
  `box_width` decimal(9,6) NOT NULL,
  `box_height` decimal(9,6) NOT NULL,
  PRIMARY KEY (`render_snapshot_id`,`target_key`,`page_index`,`ordinal`),
  KEY `render_snapshot_id` (`render_snapshot_id`,`page_index`),
  CONSTRAINT `bda_word_preview_box_ibfk_1` FOREIGN KEY (`render_snapshot_id`, `target_key`) REFERENCES `bda_word_preview_target` (`render_snapshot_id`, `target_key`),
  CONSTRAINT `bda_word_preview_box_ibfk_2` FOREIGN KEY (`render_snapshot_id`, `page_index`) REFERENCES `bda_template_render_page` (`render_snapshot_id`, `page_index`),
  CONSTRAINT `CONSTRAINT_1` CHECK (`box_x` >= 0 and `box_y` >= 0 and `box_width` > 0 and `box_height` > 0 and `box_x` + `box_width` <= 1 and `box_y` + `box_height` <= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- The nullable current-revision references are attached after both tables exist.
ALTER TABLE `bda_resource`
  ADD CONSTRAINT `bda_resource_ibfk_1` FOREIGN KEY (`resource_id`, `current_revision_id`) REFERENCES `bda_resource_revision` (`resource_id`, `resource_revision_id`);

ALTER TABLE `bda_resource_lot`
  ADD CONSTRAINT `bda_resource_lot_ibfk_2` FOREIGN KEY (`lot_id`, `current_revision_id`) REFERENCES `bda_resource_lot_revision` (`lot_id`, `lot_revision_id`);

ALTER TABLE `bda_analysis_code_item`
  ADD CONSTRAINT `fk_analysis_approved_owner` FOREIGN KEY (`item_id`, `approved_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_id`, `item_revision_id`);

ALTER TABLE `bda_analysis_code_item`
  ADD CONSTRAINT `fk_bda_analysis_current_revision` FOREIGN KEY (`item_id`, `current_revision_id`) REFERENCES `bda_analysis_code_item_revision` (`item_id`, `item_revision_id`);

CREATE ALGORITHM=UNDEFINED SQL SECURITY DEFINER VIEW `vw_bda_analysis_code_usage` AS select `g`.`group_id` AS `group_id`,`g`.`group_key` AS `group_key`,`g`.`field_key` AS `field_key`,`s`.`template_id` AS `template_id`,`s`.`section_id` AS `section_id`,`l`.`block_id` AS `block_id`,NULL AS `binding_id`,'FIELD_LINK' AS `usage_kind` from ((`bda_analysis_code_group` `g` join `bda_template_section_field` `l` on(`l`.`field_key` = `g`.`field_key`)) join `bda_template_section` `s` on(`s`.`section_id` = `l`.`section_id`)) union all select `g`.`group_id` AS `group_id`,`g`.`group_key` AS `group_key`,`g`.`field_key` AS `field_key`,`b`.`template_id` AS `template_id`,`b`.`section_id` AS `section_id`,`b`.`block_id` AS `block_id`,`b`.`binding_id` AS `binding_id`,'WORD_BINDING' AS `usage_kind` from (`bda_analysis_code_group` `g` join `bda_template_binding` `b` on(`b`.`field_key` = `g`.`field_key`));

DELIMITER //
CREATE TRIGGER code_assignment_guard BEFORE INSERT ON bda_analysis_code_assignment FOR EACH ROW BEGIN DECLARE istate VARCHAR(12); DECLARE gstate VARCHAR(12); IF NEW.item_id IS NOT NULL THEN SELECT state INTO gstate FROM bda_analysis_code_group WHERE group_id=NEW.group_id FOR UPDATE; SELECT state INTO istate FROM bda_analysis_code_item WHERE item_id=NEW.item_id FOR UPDATE; IF istate='DELETED' OR gstate='DELETED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_DELETED'; END IF; IF (istate<>'ACTIVE' OR gstate<>'ACTIVE') AND NOT EXISTS(SELECT 1 FROM bda_analysis_code_assignment a JOIN bda_analysis_assignment_set oldset ON oldset.assignment_set_id=a.assignment_set_id JOIN bda_analysis_assignment_set newset ON newset.assignment_set_id=NEW.assignment_set_id WHERE oldset.study_id=newset.study_id AND a.item_id=NEW.item_id AND a.item_revision_id=NEW.item_revision_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_INACTIVE'; END IF; END IF; END//

CREATE TRIGGER code_group_delete_guard BEFORE DELETE ON bda_analysis_code_group FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_PHYSICAL_DELETE_FORBIDDEN'//

CREATE TRIGGER code_group_update_guard BEFORE UPDATE ON bda_analysis_code_group FOR EACH ROW BEGIN IF NEW.group_key<>OLD.group_key OR NOT(NEW.field_key <=> OLD.field_key) OR (OLD.state='DELETED' AND NEW.state<>'DELETED') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_KEY_OR_DELETED_IMMUTABLE'; END IF; IF NEW.state='DELETED' AND OLD.state<>'DELETED' AND (OLD.group_key='UNIT' OR EXISTS(SELECT 1 FROM bda_analysis_code_assignment WHERE group_id=OLD.group_id) OR EXISTS(SELECT 1 FROM bda_analysis_code_trial_selection WHERE group_id=OLD.group_id) OR EXISTS(SELECT 1 FROM bda_analysis_code_rule_ref WHERE group_id=OLD.group_id) OR EXISTS(SELECT 1 FROM bda_template_section_field WHERE field_key=OLD.field_key) OR EXISTS(SELECT 1 FROM bda_template_binding WHERE field_key=OLD.field_key) OR EXISTS(SELECT 1 FROM bda_analysis_code_item WHERE group_id=OLD.group_id AND state<>'DELETED')) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_IN_USE'; END IF; END//

CREATE TRIGGER code_item_delete_guard BEFORE DELETE ON bda_analysis_code_item FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_PHYSICAL_DELETE_FORBIDDEN'//

CREATE TRIGGER code_item_update_guard BEFORE UPDATE ON bda_analysis_code_item FOR EACH ROW BEGIN DECLARE refs BIGINT DEFAULT 0; DECLARE n BIGINT DEFAULT 0; IF NEW.item_key<>OLD.item_key OR NEW.group_id<>OLD.group_id OR (OLD.state='DELETED' AND (NEW.state<>'DELETED' OR NOT(NEW.current_revision_id <=> OLD.current_revision_id))) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_KEY_OR_DELETED_IMMUTABLE'; END IF; IF NEW.state='DELETED' AND OLD.state<>'DELETED' THEN SELECT COUNT(*) INTO n FROM bda_analysis_code_assignment WHERE item_id=OLD.item_id FOR UPDATE; SET refs=refs+n; SELECT COUNT(*) INTO n FROM bda_analysis_code_trial_selection s JOIN bda_analysis_code_item_revision r ON r.item_revision_id=s.item_revision_id WHERE r.item_id=OLD.item_id FOR UPDATE; SET refs=refs+n; SELECT COUNT(*) INTO n FROM bda_analysis_code_rule_ref WHERE item_id=OLD.item_id FOR UPDATE; SET refs=refs+n; SELECT COUNT(*) INTO n FROM bda_study_field f JOIN bda_unit u ON u.unit_code=f.unit_code JOIN bda_analysis_code_item_revision r ON r.item_revision_id=u.analysis_item_revision_id WHERE r.item_id=OLD.item_id FOR UPDATE; SET refs=refs+n;  IF refs>0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_IN_USE'; END IF; END IF; END//

CREATE TRIGGER project17_code_use_delete BEFORE UPDATE ON bda_analysis_code_item FOR EACH ROW BEGIN IF NEW.state='DELETED' AND OLD.state<>'DELETED' AND EXISTS(SELECT 1 FROM bda_project_code_use WHERE item_id=OLD.item_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_CODE_IN_USE'; END IF; END//

CREATE TRIGGER code_revision_delete_guard BEFORE DELETE ON bda_analysis_code_item_revision FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_REVISION_IMMUTABLE'//

CREATE TRIGGER code_revision_update_guard BEFORE UPDATE ON bda_analysis_code_item_revision FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_REVISION_IMMUTABLE'//

CREATE TRIGGER code_rule_guard BEFORE INSERT ON bda_analysis_code_rule_ref FOR EACH ROW BEGIN DECLARE istate VARCHAR(12); DECLARE gstate VARCHAR(12); SELECT state INTO gstate FROM bda_analysis_code_group WHERE group_id=NEW.group_id FOR UPDATE; IF gstate<>'ACTIVE' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_INACTIVE'; END IF; IF NEW.item_id IS NOT NULL THEN SELECT state INTO istate FROM bda_analysis_code_item WHERE item_id=NEW.item_id FOR UPDATE; IF istate<>'ACTIVE' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_INACTIVE'; END IF; END IF; END//

CREATE TRIGGER code_trial_guard BEFORE INSERT ON bda_analysis_code_trial_selection FOR EACH ROW BEGIN DECLARE istate VARCHAR(12); DECLARE gstate VARCHAR(12); SELECT state INTO gstate FROM bda_analysis_code_group WHERE group_id=NEW.group_id FOR UPDATE; IF gstate='DELETED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_DELETED'; END IF; IF NEW.item_revision_id IS NOT NULL THEN SELECT i.state INTO istate FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_id=i.item_id WHERE r.item_revision_id=NEW.item_revision_id FOR UPDATE; IF istate='DELETED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_DELETED'; END IF; END IF; END//

CREATE TRIGGER g4a_bda_document_approval_update BEFORE UPDATE ON bda_document_approval FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_APPROVAL_IMMUTABLE'//

CREATE TRIGGER g4a_bda_document_review_event_update BEFORE UPDATE ON bda_document_review_event FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_REVIEW_IMMUTABLE'//

CREATE TRIGGER g4a_bda_document_snapshot_update BEFORE UPDATE ON bda_document_snapshot FOR EACH ROW BEGIN IF EXISTS(SELECT 1 FROM bda_document_approval WHERE snapshot_id=OLD.snapshot_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVED_SNAPSHOT_IMMUTABLE'; END IF; END//

CREATE TRIGGER review_bda_document_snapshot_update BEFORE UPDATE ON bda_document_snapshot FOR EACH ROW BEGIN IF EXISTS(SELECT 1 FROM bda_document_review_event WHERE action='SUBMIT' AND snapshot_id=OLD.snapshot_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='SUBMITTED_SNAPSHOT_IMMUTABLE'; END IF; END//

CREATE TRIGGER text_request_update BEFORE UPDATE ON bda_document_text_request FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Document text request is immutable'//

CREATE TRIGGER stable_field_alias_delete BEFORE DELETE ON bda_field_alias FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_ALIAS_DELETE_FORBIDDEN'//

CREATE TRIGGER stable_field_alias_update BEFORE UPDATE ON bda_field_alias FOR EACH ROW BEGIN IF NOT(BINARY NEW.alias_path <=> BINARY OLD.alias_path) OR NOT(BINARY NEW.field_definition_id <=> BINARY OLD.field_definition_id) OR NOT(NEW.created_at_utc <=> OLD.created_at_utc) OR NOT(BINARY NEW.created_by <=> BINARY OLD.created_by) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_ALIAS_OWNER_IMMUTABLE'; END IF; END//

CREATE TRIGGER bda_field_catalog_entry_delete BEFORE DELETE ON bda_field_catalog_entry FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_CATALOG_IMMUTABLE'//

CREATE TRIGGER bda_field_catalog_entry_update BEFORE UPDATE ON bda_field_catalog_entry FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_CATALOG_IMMUTABLE'//

CREATE TRIGGER bda_field_catalog_revision_delete BEFORE DELETE ON bda_field_catalog_revision FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_CATALOG_IMMUTABLE'//

CREATE TRIGGER bda_field_catalog_revision_update BEFORE UPDATE ON bda_field_catalog_revision FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_CATALOG_IMMUTABLE'//

CREATE TRIGGER stable_field_identity_delete BEFORE DELETE ON bda_field_definition FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_IDENTITY_DELETE_FORBIDDEN'//

CREATE TRIGGER stable_field_identity_update BEFORE UPDATE ON bda_field_definition FOR EACH ROW BEGIN IF NOT(BINARY NEW.field_definition_id <=> BINARY OLD.field_definition_id) OR NOT(BINARY NEW.immutable_allocation_key <=> BINARY OLD.immutable_allocation_key) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='FIELD_IDENTITY_IMMUTABLE'; END IF; END//

CREATE TRIGGER mvr_checkpoint_update_guard BEFORE UPDATE ON bda_mvr_draft_checkpoint FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='MVR_CHECKPOINT_IMMUTABLE'//

CREATE TRIGGER plan_evidence_4_update BEFORE UPDATE ON bda_plan_import_batch FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE'//

CREATE TRIGGER plan_evidence_3_update BEFORE UPDATE ON bda_plan_import_preview FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE'//

CREATE TRIGGER plan_evidence_0_update BEFORE UPDATE ON bda_plan_source FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE'//

CREATE TRIGGER plan_evidence_1_update BEFORE UPDATE ON bda_plan_source_event FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE'//

CREATE TRIGGER project17_project_insert BEFORE INSERT ON bda_project FOR EACH ROW BEGIN DECLARE n INT; DECLARE active_value INT; DECLARE group_value VARCHAR(40); IF NEW.model_version=17 THEN SELECT COUNT(*),MAX(g.group_key),MAX(CASE WHEN g.state='ACTIVE' AND i.state='ACTIVE' AND i.current_revision_id=r.item_revision_id THEN 1 ELSE 0 END) INTO n,group_value,active_value FROM bda_analysis_code_item_revision r JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE r.item_revision_id=NEW.species_code_revision_id FOR UPDATE; IF n<>1 OR group_value<>'SPECIES' OR (NOT FALSE AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ANALYSIS_CODE_GROUP_MISMATCH'; END IF; SELECT COUNT(*),MAX(g.group_key),MAX(CASE WHEN g.state='ACTIVE' AND i.state='ACTIVE' AND i.current_revision_id=r.item_revision_id THEN 1 ELSE 0 END) INTO n,group_value,active_value FROM bda_analysis_code_item_revision r JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE r.item_revision_id=NEW.matrix_code_revision_id FOR UPDATE; IF n<>1 OR group_value<>'MATRIX' OR (NOT FALSE AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ANALYSIS_CODE_GROUP_MISMATCH'; END IF; IF NEW.test_facility_org_id IS NOT NULL THEN SELECT COUNT(*),MAX(organization_type),MAX(is_active) INTO n,group_value,active_value FROM bda_organization WHERE organization_id=NEW.test_facility_org_id FOR UPDATE; IF n<>1 OR group_value<>'B' OR (NOT FALSE AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ORGANIZATION_ROLE_MISMATCH'; END IF; END IF; IF NEW.sponsor_org_id IS NOT NULL THEN SELECT COUNT(*),MAX(organization_type),MAX(is_active) INTO n,group_value,active_value FROM bda_organization WHERE organization_id=NEW.sponsor_org_id FOR UPDATE; IF n<>1 OR group_value<>'S' OR (NOT FALSE AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ORGANIZATION_ROLE_MISMATCH'; END IF; END IF; IF NEW.reference_drug_manufacturer_org_id IS NOT NULL THEN SELECT COUNT(*),MAX(organization_type),MAX(is_active) INTO n,group_value,active_value FROM bda_organization WHERE organization_id=NEW.reference_drug_manufacturer_org_id FOR UPDATE; IF n<>1 OR group_value<>'S' OR (NOT FALSE AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ORGANIZATION_ROLE_MISMATCH'; END IF; END IF; IF NEW.project_type='SA' AND (NEW.sponsor_org_id IS NULL OR NEW.test_product_name IS NULL OR NEW.reference_product_name IS NULL) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='SA_REQUIRED_FIELDS'; END IF; END IF; END//

CREATE TRIGGER project17_project_update BEFORE UPDATE ON bda_project FOR EACH ROW BEGIN DECLARE n INT; DECLARE active_value INT; DECLARE group_value VARCHAR(40); IF NEW.model_version=17 THEN SELECT COUNT(*),MAX(g.group_key),MAX(CASE WHEN g.state='ACTIVE' AND i.state='ACTIVE' AND i.current_revision_id=r.item_revision_id THEN 1 ELSE 0 END) INTO n,group_value,active_value FROM bda_analysis_code_item_revision r JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE r.item_revision_id=NEW.species_code_revision_id FOR UPDATE; IF n<>1 OR group_value<>'SPECIES' OR (NOT (NEW.species_code_revision_id <=> OLD.species_code_revision_id) AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ANALYSIS_CODE_GROUP_MISMATCH'; END IF; SELECT COUNT(*),MAX(g.group_key),MAX(CASE WHEN g.state='ACTIVE' AND i.state='ACTIVE' AND i.current_revision_id=r.item_revision_id THEN 1 ELSE 0 END) INTO n,group_value,active_value FROM bda_analysis_code_item_revision r JOIN bda_analysis_code_item i ON i.item_id=r.item_id JOIN bda_analysis_code_group g ON g.group_id=i.group_id WHERE r.item_revision_id=NEW.matrix_code_revision_id FOR UPDATE; IF n<>1 OR group_value<>'MATRIX' OR (NOT (NEW.matrix_code_revision_id <=> OLD.matrix_code_revision_id) AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ANALYSIS_CODE_GROUP_MISMATCH'; END IF; IF NEW.test_facility_org_id IS NOT NULL THEN SELECT COUNT(*),MAX(organization_type),MAX(is_active) INTO n,group_value,active_value FROM bda_organization WHERE organization_id=NEW.test_facility_org_id FOR UPDATE; IF n<>1 OR group_value<>'B' OR (NOT (NEW.test_facility_org_id <=> OLD.test_facility_org_id) AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ORGANIZATION_ROLE_MISMATCH'; END IF; END IF; IF NEW.sponsor_org_id IS NOT NULL THEN SELECT COUNT(*),MAX(organization_type),MAX(is_active) INTO n,group_value,active_value FROM bda_organization WHERE organization_id=NEW.sponsor_org_id FOR UPDATE; IF n<>1 OR group_value<>'S' OR (NOT (NEW.sponsor_org_id <=> OLD.sponsor_org_id) AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ORGANIZATION_ROLE_MISMATCH'; END IF; END IF; IF NEW.reference_drug_manufacturer_org_id IS NOT NULL THEN SELECT COUNT(*),MAX(organization_type),MAX(is_active) INTO n,group_value,active_value FROM bda_organization WHERE organization_id=NEW.reference_drug_manufacturer_org_id FOR UPDATE; IF n<>1 OR group_value<>'S' OR (NOT (NEW.reference_drug_manufacturer_org_id <=> OLD.reference_drug_manufacturer_org_id) AND active_value<>1) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ORGANIZATION_ROLE_MISMATCH'; END IF; END IF; IF NEW.project_type='SA' AND (NEW.sponsor_org_id IS NULL OR NEW.test_product_name IS NULL OR NEW.reference_product_name IS NULL) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='SA_REQUIRED_FIELDS'; END IF; IF (NEW.project_type<>OLD.project_type OR NEW.study_no<>OLD.study_no) AND (EXISTS(SELECT 1 FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id WHERE s.project_id=OLD.project_id) OR EXISTS(SELECT 1 FROM bda_mvr_draft d JOIN bda_study s ON s.study_id=d.study_id WHERE s.project_id=OLD.project_id)) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_IDENTIFIER_IN_USE'; END IF; END IF; END//

CREATE TRIGGER bda_project_code_use_update BEFORE UPDATE ON bda_project_code_use FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_REVISION_IMMUTABLE'//

CREATE TRIGGER bda_project_organization_use_update BEFORE UPDATE ON bda_project_organization_use FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_REVISION_IMMUTABLE'//

CREATE TRIGGER bda_project_revision_update BEFORE UPDATE ON bda_project_revision FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_REVISION_IMMUTABLE'//

CREATE TRIGGER report_result_4_update BEFORE UPDATE ON bda_report_dataset_verification FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER plan_evidence_2_update BEFORE UPDATE ON bda_report_map_revision FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE'//

CREATE TRIGGER report_plan_reference_update BEFORE UPDATE ON bda_report_plan_reference FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_PLAN_REFERENCE_IMMUTABLE'//

CREATE TRIGGER report_result_5_update BEFORE UPDATE ON bda_report_result_apply FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER report_result_2_update BEFORE UPDATE ON bda_report_result_dataset FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER report_result_3_update BEFORE UPDATE ON bda_report_result_observation FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER report_result_0_update BEFORE UPDATE ON bda_report_result_source FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER report_result_1_update BEFORE UPDATE ON bda_report_result_source_event FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER report_result_6_update BEFORE UPDATE ON bda_report_word_check FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER report_result_7_update BEFORE UPDATE ON bda_report_word_output FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE'//

CREATE TRIGGER bda_reset_execution_delete BEFORE DELETE ON bda_reset_execution FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_REVISION_IMMUTABLE'//

CREATE TRIGGER bda_reset_execution_update BEFORE UPDATE ON bda_reset_execution FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_REVISION_IMMUTABLE'//

CREATE TRIGGER resolution_event_update_guard BEFORE UPDATE ON bda_resolution_event FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='RESOLUTION_EVENT_IMMUTABLE'//

CREATE TRIGGER review_bda_storage_object_update BEFORE UPDATE ON bda_storage_object FOR EACH ROW BEGIN IF EXISTS(SELECT 1 FROM bda_document_approval WHERE output_storage_object_id=OLD.object_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVED_DOCX_IMMUTABLE'; END IF; END//

CREATE TRIGGER project17_study_insert BEFORE INSERT ON bda_study FOR EACH ROW BEGIN DECLARE m INT; DECLARE pt VARCHAR(2); DECLARE sn VARCHAR(120); SELECT MAX(model_version),MAX(project_type),MAX(study_no) INTO m,pt,sn FROM bda_project WHERE project_id=NEW.project_id; IF m=17 AND (NEW.project17_id IS NULL OR NEW.project17_id<>NEW.project_id OR NEW.study_no<>sn OR NEW.analysis_kind<>CASE pt WHEN 'MV' THEN 'METHOD_VALIDATION' ELSE 'SAMPLE_ANALYSIS' END) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_STUDY_OWNER_MISMATCH'; END IF; END//

CREATE TRIGGER project17_study_update BEFORE UPDATE ON bda_study FOR EACH ROW BEGIN DECLARE m INT; DECLARE pt VARCHAR(2); DECLARE sn VARCHAR(120); SELECT MAX(model_version),MAX(project_type),MAX(study_no) INTO m,pt,sn FROM bda_project WHERE project_id=NEW.project_id; IF OLD.project17_id IS NOT NULL AND (NOT(NEW.project17_id <=> OLD.project17_id) OR NOT(NEW.project_id <=> OLD.project_id)) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_STUDY_OWNER_IMMUTABLE'; END IF; IF m=17 AND (NEW.project17_id IS NULL OR NEW.project17_id<>NEW.project_id OR NEW.study_no<>sn OR NEW.analysis_kind<>CASE pt WHEN 'MV' THEN 'METHOD_VALIDATION' ELSE 'SAMPLE_ANALYSIS' END) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_STUDY_OWNER_MISMATCH'; END IF; END//

CREATE TRIGGER project17_document_insert BEFORE INSERT ON bda_study_document FOR EACH ROW BEGIN DECLARE pt VARCHAR(2); SELECT MAX(p.project_type) INTO pt FROM bda_study s JOIN bda_project p ON p.project_id=s.project_id WHERE s.study_id=NEW.study_id AND p.model_version=17; IF (pt='MV' AND NEW.document_type NOT IN ('METHOD_VALIDATION_PROTOCOL','METHOD_VALIDATION_REPORT')) OR (pt='SA' AND NEW.document_type NOT IN ('SAMPLE_ANALYSIS_PROTOCOL','SAMPLE_ANALYSIS_REPORT')) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_DOCUMENT_TYPE_MISMATCH'; END IF; END//

CREATE TRIGGER g4a_bda_study_document_insert BEFORE INSERT ON bda_study_document FOR EACH ROW BEGIN IF NEW.status IN ('REVIEW','APPROVED','SUPERSEDED') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_STATUS_REQUIRES_REVIEW'; END IF; END//

CREATE TRIGGER project17_document_update BEFORE UPDATE ON bda_study_document FOR EACH ROW BEGIN DECLARE pt VARCHAR(2); SELECT MAX(p.project_type) INTO pt FROM bda_study s JOIN bda_project p ON p.project_id=s.project_id WHERE s.study_id=NEW.study_id AND p.model_version=17; IF NEW.study_id<>OLD.study_id THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_STUDY_IMMUTABLE'; END IF; IF (pt='MV' AND NEW.document_type NOT IN ('METHOD_VALIDATION_PROTOCOL','METHOD_VALIDATION_REPORT')) OR (pt='SA' AND NEW.document_type NOT IN ('SAMPLE_ANALYSIS_PROTOCOL','SAMPLE_ANALYSIS_REPORT')) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PROJECT_DOCUMENT_TYPE_MISMATCH'; END IF; END//

CREATE TRIGGER g4a_bda_study_document_update BEFORE UPDATE ON bda_study_document FOR EACH ROW BEGIN IF OLD.status IN ('APPROVED','SUPERSEDED') AND NOT (OLD.status='APPROVED' AND NEW.status='SUPERSEDED' AND NEW.study_id<=>OLD.study_id AND NEW.document_type<=>OLD.document_type AND NEW.template_id<=>OLD.template_id AND NEW.template_sha256<=>OLD.template_sha256 AND NEW.protocol_no<=>OLD.protocol_no AND NEW.version_no<=>OLD.version_no AND NEW.draft_revision<=>OLD.draft_revision AND NEW.payload_json<=>OLD.payload_json AND NEW.deleted_at<=>OLD.deleted_at) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVED_DOCUMENT_IMMUTABLE'; END IF; IF NEW.status='APPROVED' AND OLD.status<>'APPROVED' AND NOT EXISTS(SELECT 1 FROM bda_document_approval WHERE document_id=NEW.document_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='APPROVAL_RECORD_REQUIRED'; END IF; END//

CREATE TRIGGER plan_version_label_guard BEFORE UPDATE ON bda_study_document FOR EACH ROW BEGIN IF NOT(NEW.version_label<=>OLD.version_label) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='DOCUMENT_VERSION_LABEL_IMMUTABLE'; END IF; END//

CREATE TRIGGER word_compile_update BEFORE UPDATE ON bda_word_program_compile FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Compiled Word records are immutable'//
DELIMITER ;

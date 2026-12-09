CREATE TABLE bda_report_validation_state(code VARCHAR(24) PRIMARY KEY);
INSERT INTO bda_report_validation_state VALUES ('VALIDATED'),('VALIDATION_ERROR');
CREATE TABLE bda_report_result_qualifier(code VARCHAR(12) PRIMARY KEY);
INSERT INTO bda_report_result_qualifier VALUES ('VALUE'),('ND'),('BLQ');
INSERT INTO bda_report_value_type VALUES ('COLLECTION');
INSERT INTO bda_report_field VALUES ('result.observations','검증 결과 행 목록','COLLECTION','RESULT_FILE',NULL,220);

CREATE TABLE bda_report_result_source (
 source_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id),
 storage_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),
 sha256 VARCHAR(64) NOT NULL, file_name VARCHAR(200) NOT NULL, file_kind VARCHAR(12) NOT NULL,
 parser_version VARCHAR(40) NOT NULL,
 inventory_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), inventory_sha256 VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id), UNIQUE(draft_id,sha256)
);
CREATE TABLE bda_report_result_source_event (
 event_id VARCHAR(36) PRIMARY KEY, source_id VARCHAR(36) NOT NULL UNIQUE REFERENCES bda_report_result_source(source_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id)
);
CREATE TABLE bda_report_result_dataset (
 dataset_id VARCHAR(36) PRIMARY KEY, source_id VARCHAR(36) NOT NULL REFERENCES bda_report_result_source(source_id),
 draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id),
 profile_json TEXT NOT NULL, profile_sha256 VARCHAR(64) NOT NULL,
 content_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), content_sha256 VARCHAR(64) NOT NULL,
 validation_state VARCHAR(24) NOT NULL REFERENCES bda_report_validation_state(code), issues_json TEXT NOT NULL,
 row_count INT NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(source_id,profile_sha256), CHECK(row_count>=0)
);
CREATE TABLE bda_report_result_observation (
 dataset_id VARCHAR(36) NOT NULL REFERENCES bda_report_result_dataset(dataset_id), row_no INT NOT NULL,
 observation_key VARCHAR(64) NOT NULL, batch_id VARCHAR(100) NOT NULL, sample_id VARCHAR(100) NOT NULL,
 validation_item VARCHAR(100) NOT NULL, qc_level VARCHAR(60) NOT NULL, repeat_no INT NOT NULL,
 nominal_value VARCHAR(100) NOT NULL, measured_value VARCHAR(100) NOT NULL,
 qualifier VARCHAR(12) NOT NULL REFERENCES bda_report_result_qualifier(code),
 unit_code VARCHAR(20) NOT NULL REFERENCES bda_unit(unit_code),
 unit_revision_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_item_revision(item_revision_id), source_row INT NOT NULL,
 PRIMARY KEY(dataset_id,row_no), UNIQUE(dataset_id,observation_key), CHECK(repeat_no>0)
);
CREATE TABLE bda_report_dataset_verification (
 verification_id VARCHAR(36) PRIMARY KEY, dataset_id VARCHAR(36) NOT NULL UNIQUE REFERENCES bda_report_result_dataset(dataset_id),
 content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 verified_by VARCHAR(50) NOT NULL REFERENCES users(user_id), verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id)
);
CREATE TABLE bda_report_result_apply (
 apply_id VARCHAR(36) PRIMARY KEY, request_key VARCHAR(36) NOT NULL UNIQUE,
 dataset_id VARCHAR(36) NOT NULL REFERENCES bda_report_result_dataset(dataset_id),
 draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id), target_field VARCHAR(100) NOT NULL REFERENCES bda_report_field(field_key),
 mapping_id VARCHAR(36) NOT NULL REFERENCES bda_report_map_revision(mapping_id), draft_revision BIGINT NOT NULL,
 content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(draft_id,draft_revision)
);
CREATE TABLE bda_report_word_check (
 check_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 mapping_id VARCHAR(36) NOT NULL REFERENCES bda_report_map_revision(mapping_id),
 template_sha256 VARCHAR(64) NOT NULL, mapping_sha256 VARCHAR(64) NOT NULL,
 validation_state VARCHAR(24) NOT NULL REFERENCES bda_report_validation_state(code), content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id)
);
CREATE TABLE bda_report_word_output (
 output_id VARCHAR(36) PRIMARY KEY, draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id),
 draft_revision BIGINT NOT NULL, check_id VARCHAR(36) NOT NULL REFERENCES bda_report_word_check(check_id),
 checkpoint_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft_checkpoint(checkpoint_id),
 storage_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), sha256 VARCHAR(64) NOT NULL,
 manifest_json TEXT NOT NULL, manifest_sha256 VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(draft_id,draft_revision,check_id)
);
CREATE INDEX ix_report_source_draft ON bda_report_result_source(draft_id,created_at);
CREATE INDEX ix_report_dataset_source ON bda_report_result_dataset(source_id,created_at);
CREATE INDEX ix_report_output_draft ON bda_report_word_output(draft_id,draft_revision);

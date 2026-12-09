-- W00 verified. UNIT metadata is retained; V15 explicitly moves generic UNIT definitions on user instruction.
ALTER TABLE bda_unit ADD CONSTRAINT uq_bda_unit_common_code UNIQUE(common_code_id);
CREATE TABLE bda_analysis_revision_status(code VARCHAR(20) PRIMARY KEY);
INSERT INTO bda_analysis_revision_status VALUES('DRAFT'),('IN_REVIEW'),('APPROVED'),('RETIRED');
CREATE TABLE bda_comment_candidate_category(code VARCHAR(30) PRIMARY KEY);
INSERT INTO bda_comment_candidate_category VALUES('COMMENT_CODE_CANDIDATE'),('COMMENT_CONDITION'),('COMMENT_EDIT'),('COMMENT_BUSINESS_NOTE'),('UNCLASSIFIED');
CREATE TABLE bda_analysis_code_group(
 group_id VARCHAR(36) PRIMARY KEY, group_key VARCHAR(40) NOT NULL UNIQUE, name_ko VARCHAR(100) NOT NULL,
 field_key VARCHAR(100) NULL REFERENCES bda_field_definition(field_key), selection_mode VARCHAR(12) NOT NULL DEFAULT 'SINGLE',
 scope_policy VARCHAR(12) NOT NULL DEFAULT 'PROJECT', allow_not_applicable BOOLEAN NOT NULL DEFAULT FALSE,
 status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_analysis_revision_status(code), test_only BOOLEAN NOT NULL DEFAULT TRUE,
 approved_by VARCHAR(50) NULL REFERENCES users(user_id), approved_at TIMESTAMP NULL, source_hash VARCHAR(64) NOT NULL
);
CREATE TABLE bda_analysis_code_item(
 item_id VARCHAR(36) PRIMARY KEY, group_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_group(group_id), item_key VARCHAR(50) NOT NULL,
 current_revision_id VARCHAR(36) NULL, sort_order INT NOT NULL DEFAULT 0, status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_analysis_revision_status(code), UNIQUE(group_id,item_key)
);
CREATE TABLE bda_analysis_code_item_revision(
 item_revision_id VARCHAR(36) PRIMARY KEY, item_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_item(item_id), revision_no INT NOT NULL,
 label_ko VARCHAR(150) NOT NULL, label_en VARCHAR(150) NOT NULL, output_ko VARCHAR(300) NOT NULL, output_en VARCHAR(300) NOT NULL,
 valid_from DATE NULL, valid_to DATE NULL, status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_analysis_revision_status(code),
 approved_by VARCHAR(50) NULL REFERENCES users(user_id), approved_at TIMESTAMP NULL,
 attributes_json TEXT NOT NULL DEFAULT '{}', content_hash VARCHAR(64) NOT NULL, reason VARCHAR(300) NOT NULL, created_by VARCHAR(50) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(item_id,revision_no), UNIQUE(item_id,item_revision_id), CHECK(revision_no>0)
);
ALTER TABLE bda_analysis_code_item ADD CONSTRAINT fk_bda_analysis_current_revision FOREIGN KEY(item_id,current_revision_id) REFERENCES bda_analysis_code_item_revision(item_id,item_revision_id);
ALTER TABLE bda_unit ADD COLUMN analysis_item_revision_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item_revision(item_revision_id);
CREATE TABLE bda_analysis_unit_migration(
 old_code_id VARCHAR(36) PRIMARY KEY, unit_code VARCHAR(40) NOT NULL, item_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_item(item_id),
 item_revision_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_item_revision(item_revision_id), legacy_json TEXT NOT NULL, legacy_sha256 VARCHAR(64) NOT NULL,
 event_id VARCHAR(36) NOT NULL, recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_analysis_seed_batch(
 seed_id VARCHAR(36) PRIMARY KEY, profile_code VARCHAR(80) NOT NULL UNIQUE, manifest_sha256 VARCHAR(64) NOT NULL,
 template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id), source_hash VARCHAR(64) NOT NULL,
 manifest_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_analysis_code_trial(
 trial_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 scope_key VARCHAR(100) NOT NULL, trial_revision BIGINT NOT NULL, content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 previous_trial_id VARCHAR(36) NULL REFERENCES bda_analysis_code_trial(trial_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(scope_key,trial_revision), UNIQUE(study_id,trial_revision), CHECK(trial_revision>0)
);
CREATE TABLE bda_analysis_code_trial_selection(
 trial_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_trial(trial_id), group_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_group(group_id),
 selection_state VARCHAR(20) NOT NULL REFERENCES bda_field_value_state(code), item_revision_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item_revision(item_revision_id),
 na_reason VARCHAR(500) NOT NULL DEFAULT '', output_snapshot_json TEXT NOT NULL, PRIMARY KEY(trial_id,group_id)
);
CREATE TABLE bda_template_comment_batch(
 batch_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id), source_hash VARCHAR(64) NOT NULL,
 comment_xml_hash VARCHAR(64) NOT NULL, comment_xml_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),
 evidence_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), classification_sha256 VARCHAR(64) NOT NULL,
 extractor_version VARCHAR(40) NOT NULL, summary_json TEXT NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(template_id,source_hash,extractor_version)
);
CREATE TABLE bda_template_comment_candidate(
 candidate_id VARCHAR(36) PRIMARY KEY, batch_id VARCHAR(36) NOT NULL REFERENCES bda_template_comment_batch(batch_id), comment_id VARCHAR(30) NOT NULL,
 category VARCHAR(30) NOT NULL REFERENCES bda_comment_candidate_category(code), comment_text TEXT NOT NULL, locations_json TEXT NOT NULL,
 basis VARCHAR(1000) NOT NULL, approval_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_analysis_revision_status(code),
 assigned_to VARCHAR(50) NULL REFERENCES users(user_id), UNIQUE(batch_id,comment_id)
);
CREATE VIEW vw_bda_analysis_code_usage AS
 SELECT g.group_id,g.group_key,g.field_key,s.template_id,s.section_id,l.block_id,NULL binding_id,'FIELD_LINK' usage_kind
 FROM bda_analysis_code_group g JOIN bda_template_section_field l ON l.field_key=g.field_key JOIN bda_template_section s ON s.section_id=l.section_id
 UNION ALL
 SELECT g.group_id,g.group_key,g.field_key,b.template_id,b.section_id,b.block_id,b.binding_id,'WORD_BINDING' usage_kind
 FROM bda_analysis_code_group g JOIN bda_template_binding b ON b.field_key=g.field_key;
INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order,menu_group,icon)
 VALUES('analysis-codes','분석 조건 코드 관리','/admin/analysis-workbench/codes','AUTHENTICATED',88,'문서 자동화 관리','code');

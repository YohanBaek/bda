-- Additive working-copy configuration. Original templates and prior snapshots remain immutable.
CREATE TABLE bda_word_program_rule(
 rule_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 rule_key VARCHAR(50) NOT NULL, label VARCHAR(150) NOT NULL, rule_kind VARCHAR(30) NOT NULL,
 field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key), expected_value VARCHAR(100) NOT NULL,
 group_id VARCHAR(36) NULL REFERENCES bda_analysis_code_group(group_id), item_id VARCHAR(36) NULL,
 is_active BOOLEAN NOT NULL DEFAULT TRUE, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_by VARCHAR(50) NULL REFERENCES users(user_id),
 FOREIGN KEY(group_id,item_id) REFERENCES bda_analysis_code_item(group_id,item_id), UNIQUE(template_id,rule_key)
);
CREATE TABLE bda_word_program_map(
 map_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 target_key VARCHAR(64) NOT NULL, locator_json TEXT NOT NULL,
 field_key VARCHAR(100) NULL REFERENCES bda_field_definition(field_key),
 rule_id VARCHAR(36) NULL REFERENCES bda_word_program_rule(rule_id), format_code VARCHAR(30) NOT NULL DEFAULT 'TEXT',
 is_active BOOLEAN NOT NULL DEFAULT TRUE, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_by VARCHAR(50) NULL REFERENCES users(user_id),
 UNIQUE(template_id,target_key)
);
CREATE TABLE bda_word_program_comment(
 template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id), comment_id VARCHAR(30) NOT NULL,
 category VARCHAR(20) NOT NULL, text_hash VARCHAR(64) NOT NULL, remove_from_working BOOLEAN NOT NULL DEFAULT FALSE,
 classified_by VARCHAR(50) NOT NULL REFERENCES users(user_id), classified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(template_id,comment_id)
);
CREATE TABLE bda_word_program_compile(
 compile_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 compile_no INT NOT NULL, program_revision BIGINT NOT NULL, compiler_version VARCHAR(40) NOT NULL,
 definition_hash VARCHAR(64) NOT NULL, source_hash VARCHAR(64) NOT NULL,
 manifest_json MEDIUMTEXT NOT NULL, manifest_hash VARCHAR(64) NOT NULL,
 word_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), word_hash VARCHAR(64) NOT NULL,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(template_id,compile_no), UNIQUE(template_id,definition_hash,compiler_version)
);
CREATE TABLE bda_word_program_config(
 template_id VARCHAR(36) PRIMARY KEY REFERENCES bda_document_template(template_id),
 row_revision BIGINT NOT NULL DEFAULT 0, compiled_id VARCHAR(36) NULL REFERENCES bda_word_program_compile(compile_id)
);
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable)
 VALUES('method.validation_type','밸리데이션 구분 (전체·부분)','TEXT','STUDY_FIELD','',TRUE);
-- The field dictionary participates in mapping snapshots; advance editable baselines only.
UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE status='DRAFT';
UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1
 WHERE document_id IN(SELECT document_id FROM bda_study_document WHERE status='DRAFT');
INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason)
 VALUES('v21-word-program-migration','SYSTEM_MIGRATION','WORD_PROGRAM_SCHEMA','SYSTEM','V21','Word 작업본 설정 추가; 기존 원본/동결 기록 보존; DRAFT 입력 기준 재확인','밸리데이션 구분 및 표식·조건 설정 추가');

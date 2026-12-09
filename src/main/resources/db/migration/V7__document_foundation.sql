-- Additive document foundation. Existing operation/AI tables and legacy BAP codes stay intact.
CREATE TABLE bda_template_status (code VARCHAR(12) PRIMARY KEY);
INSERT INTO bda_template_status VALUES ('DRAFT'),('REVIEW'),('APPROVED'),('RETIRED');
CREATE TABLE bda_binding_status (code VARCHAR(16) PRIMARY KEY);
INSERT INTO bda_binding_status VALUES ('PROPOSED'),('CONFIRMED');
CREATE TABLE bda_study_status (code VARCHAR(16) PRIMARY KEY);
INSERT INTO bda_study_status VALUES ('DRAFT'),('CLOSED'),('WITHDRAWN');
CREATE TABLE bda_document_status (code VARCHAR(16) PRIMARY KEY);
INSERT INTO bda_document_status VALUES ('DRAFT'),('WITHDRAWN'),('REVIEW'),('APPROVED'),('SUPERSEDED');
CREATE TABLE bda_document_type (
 code VARCHAR(40) PRIMARY KEY, legacy_code VARCHAR(8) NOT NULL UNIQUE,
 display_name_ko VARCHAR(100) NOT NULL, display_name_en VARCHAR(150) NOT NULL,
 enabled BOOLEAN NOT NULL, description VARCHAR(500) NOT NULL
);
INSERT INTO bda_document_type VALUES
 ('METHOD_VALIDATION_PROTOCOL','MVP','분석법밸리데이션 계획서','Method Validation Protocol',TRUE,'1단계. 기존 분석방법 검증 계획서와 동일 문서 유형.'),
 ('METHOD_VALIDATION_REPORT','MVR','분석법밸리데이션 보고서','Method Validation Report',FALSE,'2단계. 승인된 MVP 버전 참조 후 작성.'),
 ('SAMPLE_ANALYSIS_PROTOCOL','BAP','분석계획서','Sample Analytical Study Protocol',FALSE,'3단계. SAP 기술 코드 및 기존 검체분석 계획서와 동일 유형. 승인된 MVR 참조.'),
 ('SAMPLE_ANALYSIS_REPORT','BAR','임상시험검체분석성적서','Sample Analysis Report',FALSE,'4단계. 기존 검체분석 보고서와 동일 유형. 승인된 BAP 참조.');

CREATE TABLE bda_storage_object (
 object_id VARCHAR(36) PRIMARY KEY, content LONGBLOB NOT NULL,
 sha256 VARCHAR(64) NOT NULL, byte_size BIGINT NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_document_template (
 template_id VARCHAR(36) PRIMARY KEY, document_type VARCHAR(40) NOT NULL REFERENCES bda_document_type(code),
 form_no VARCHAR(80) NOT NULL, effective_date DATE NOT NULL, template_revision INT NOT NULL,
 status VARCHAR(12) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_template_status(code), storage_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),
 sha256 VARCHAR(64) NOT NULL, file_name VARCHAR(200) NOT NULL, section_count INT NOT NULL,
 inspection_json TEXT NOT NULL, inspection_status VARCHAR(16) NOT NULL DEFAULT 'CLEARED',
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, row_revision BIGINT NOT NULL DEFAULT 0,
 approved_by VARCHAR(50) NULL REFERENCES users(user_id), approved_at TIMESTAMP NULL,
 valid_from DATE NULL, valid_to DATE NULL,
 UNIQUE(document_type,form_no,effective_date,template_revision),
 CHECK(template_revision>0)
);
CREATE TABLE bda_template_binding (
 binding_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 binding_key VARCHAR(100) NOT NULL, target_scope VARCHAR(16) NOT NULL,
 target_locator_type VARCHAR(20) NOT NULL, target_locator VARCHAR(500) NOT NULL,
 entity_path VARCHAR(150) NOT NULL, binding_type VARCHAR(20) NOT NULL,
 format_code VARCHAR(40) NOT NULL DEFAULT '', validation_rule VARCHAR(300) NOT NULL DEFAULT '',
 required_when VARCHAR(300) NOT NULL DEFAULT '', section_key VARCHAR(80) NOT NULL DEFAULT '',
 sort_order INT NOT NULL DEFAULT 0, status VARCHAR(16) NOT NULL DEFAULT 'PROPOSED' REFERENCES bda_binding_status(code),
 confirmed_by VARCHAR(50) NULL REFERENCES users(user_id), row_revision BIGINT NOT NULL DEFAULT 0,
 UNIQUE(template_id,binding_key)
);
CREATE TABLE bda_template_asset (
 asset_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 asset_role VARCHAR(40) NOT NULL, part_name VARCHAR(250) NOT NULL, sha256 VARCHAR(64) NOT NULL,
 UNIQUE(template_id,part_name)
);
CREATE TABLE bda_template_section (
 section_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 section_key VARCHAR(80) NOT NULL, anchor_start VARCHAR(500) NOT NULL, anchor_end VARCHAR(500) NOT NULL,
 condition_expression_id VARCHAR(80) NULL, approved_content_profile TEXT NULL,
 UNIQUE(template_id,section_key)
);
CREATE TABLE bda_template_release_test (
 test_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 test_case_id VARCHAR(40) NOT NULL, result VARCHAR(12) NOT NULL,
 evidence_object_id VARCHAR(36) NULL REFERENCES bda_storage_object(object_id),
 verified_by VARCHAR(50) NOT NULL REFERENCES users(user_id), verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_organization (
 organization_id VARCHAR(36) PRIMARY KEY, organization_code VARCHAR(40) NOT NULL UNIQUE,
 name_ko VARCHAR(150) NOT NULL, name_en VARCHAR(200) NOT NULL, address VARCHAR(500) NOT NULL DEFAULT '',
 phone VARCHAR(80) NOT NULL DEFAULT '', website VARCHAR(250) NOT NULL DEFAULT '',
 is_active BOOLEAN NOT NULL DEFAULT TRUE, row_revision BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE bda_study (
 study_id VARCHAR(36) PRIMARY KEY, study_no VARCHAR(80) NOT NULL UNIQUE,
 title VARCHAR(250) NOT NULL, specimen_test_no VARCHAR(100) NOT NULL DEFAULT '', service_code VARCHAR(80) NOT NULL DEFAULT '',
 analysis_start DATE NULL, experiment_start DATE NULL, experiment_end DATE NULL, analysis_end DATE NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_study_status(code),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), row_revision BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_study_members (
 study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id), user_id VARCHAR(50) NOT NULL REFERENCES users(user_id),
 role_code VARCHAR(30) NOT NULL, PRIMARY KEY(study_id,user_id,role_code)
);
CREATE TABLE bda_study_clinical (
 study_id VARCHAR(36) PRIMARY KEY REFERENCES bda_study(study_id), clinical_study_no VARCHAR(100) NOT NULL DEFAULT '',
 clinical_study_title VARCHAR(2000) NOT NULL DEFAULT '', design_summary VARCHAR(2000) NOT NULL DEFAULT ''
);
CREATE TABLE bda_study_organization (
 study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id), role_code VARCHAR(30) NOT NULL,
 organization_id VARCHAR(36) NOT NULL REFERENCES bda_organization(organization_id), snapshot_json TEXT NOT NULL,
 PRIMARY KEY(study_id,role_code)
);
CREATE TABLE bda_study_user (
 study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id), role_code VARCHAR(30) NOT NULL,
 user_id VARCHAR(50) NOT NULL REFERENCES users(user_id), snapshot_json TEXT NOT NULL,
 PRIMARY KEY(study_id,role_code)
);
CREATE TABLE bda_sample_logistics (
 study_id VARCHAR(36) PRIMARY KEY REFERENCES bda_study(study_id),
 collection_start DATE NULL, collection_end DATE NULL, ship_expected_date DATE NULL,
 ship_actual_analysis_date DATE NULL, ship_actual_storage_date DATE NULL,
 sample_count_expected INT NULL, sample_count_actual INT NULL,
 CHECK(sample_count_expected IS NULL OR sample_count_expected>=0), CHECK(sample_count_actual IS NULL OR sample_count_actual>=0)
);
CREATE TABLE bda_unit (
 unit_code VARCHAR(20) PRIMARY KEY, dimension_code VARCHAR(20) NOT NULL, symbol VARCHAR(40) NOT NULL,
 base_factor DECIMAL(24,12) NOT NULL, is_active BOOLEAN NOT NULL DEFAULT TRUE,
 approval_status VARCHAR(12) NOT NULL DEFAULT 'DRAFT', revision INT NOT NULL DEFAULT 1
);
INSERT INTO bda_unit(unit_code,dimension_code,symbol,base_factor) VALUES ('s','TIME','s',1),('min','TIME','min',60),('h','TIME','hr',3600);
CREATE TABLE bda_sample_collection_timepoint (
 timepoint_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 period_no INT NOT NULL, sequence_no INT NOT NULL, time_value DECIMAL(18,6) NOT NULL,
 time_unit_code VARCHAR(20) NOT NULL REFERENCES bda_unit(unit_code), is_active BOOLEAN NOT NULL DEFAULT TRUE,
 UNIQUE(study_id,period_no,sequence_no), CHECK(period_no>0), CHECK(time_value>=0)
);
CREATE TABLE bda_study_document (
 document_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 document_type VARCHAR(40) NOT NULL REFERENCES bda_document_type(code),
 template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id), template_sha256 VARCHAR(64) NOT NULL,
 protocol_no VARCHAR(100) NOT NULL, version_no INT NOT NULL, draft_revision BIGINT NOT NULL DEFAULT 0,
 status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_document_status(code), payload_schema_version INT NOT NULL DEFAULT 1, payload_json TEXT NOT NULL,
 previous_document_id VARCHAR(36) NULL REFERENCES bda_study_document(document_id), previous_snapshot_hash VARCHAR(64) NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(document_type,protocol_no,version_no), CHECK(version_no>0)
);
CREATE TABLE bda_document_snapshot (
 snapshot_id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 draft_revision BIGINT NOT NULL, payload_schema_version INT NOT NULL, content_json TEXT NOT NULL,
 sha256 VARCHAR(64) NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(document_id,draft_revision)
);

INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order) VALUES
 ('studies','과제·계획서','/studies','AUTHENTICATED',1),
 ('organizations','기관 관리','/admin/organizations','ADMIN',82),
 ('document-templates','문서 템플릿','/admin/document-templates','ADMIN',84);
INSERT INTO user_menu_action_permissions(user_id,menu_id,action_code)
 SELECT DISTINCT u.user_id,m.menu_id,'WRITE' FROM users u CROSS JOIN system_menus m
 WHERE m.menu_id IN ('studies','organizations','document-templates') AND u.is_active=TRUE
 AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN')
 AND EXISTS(SELECT 1 FROM user_menu_action_permissions p WHERE p.user_id=u.user_id AND p.menu_id='permissions' AND p.action_code='WRITE');

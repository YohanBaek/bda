-- Expand only: V7 records, originals, snapshots and audit events remain intact.
CREATE TABLE bda_field_value_state (code VARCHAR(20) PRIMARY KEY);
INSERT INTO bda_field_value_state VALUES ('UNSET'),('NOT_APPLICABLE'),('VALUE');
CREATE TABLE bda_section_data_status (code VARCHAR(24) PRIMARY KEY);
INSERT INTO bda_section_data_status VALUES ('IN_PROGRESS'),('VALIDATION_REQUIRED'),('CONFIRMED'),('RECHECK_REQUIRED');
UPDATE system_menus SET menu_group='문서 자동화 관리',row_revision=row_revision+1
 WHERE menu_id IN ('organizations','document-templates');
INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order,menu_group,icon)
 VALUES('document-mappings','문서 매핑','/admin/document-mappings','ADMIN',86,'문서 자동화 관리','signature');
INSERT INTO user_menu_action_permissions(user_id,menu_id,action_code)
 SELECT DISTINCT u.user_id,'document-mappings','WRITE' FROM users u
 WHERE u.is_active=TRUE AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN')
 AND EXISTS(SELECT 1 FROM user_menu_action_permissions p WHERE p.user_id=u.user_id AND p.menu_id='permissions' AND p.action_code='WRITE');

ALTER TABLE bda_document_template ADD COLUMN outline_revision BIGINT NOT NULL DEFAULT 0;
ALTER TABLE bda_template_section ADD COLUMN parent_id VARCHAR(36) NULL REFERENCES bda_template_section(section_id);
ALTER TABLE bda_template_section ADD COLUMN scope VARCHAR(16) NOT NULL DEFAULT 'BODY';
ALTER TABLE bda_template_section ADD COLUMN display_number VARCHAR(40) NOT NULL DEFAULT '';
ALTER TABLE bda_template_section ADD COLUMN title VARCHAR(250) NOT NULL DEFAULT '';
ALTER TABLE bda_template_section ADD COLUMN outline_level INT NOT NULL DEFAULT 0;
ALTER TABLE bda_template_section ADD COLUMN sort_order INT NOT NULL DEFAULT 0;
ALTER TABLE bda_template_section ADD COLUMN source_locator VARCHAR(200) NOT NULL DEFAULT '';
ALTER TABLE bda_template_section ADD COLUMN source_hash VARCHAR(64) NOT NULL DEFAULT '';
ALTER TABLE bda_template_section ADD COLUMN review_state VARCHAR(16) NOT NULL DEFAULT 'PROPOSED' REFERENCES bda_binding_status(code);
ALTER TABLE bda_template_section ADD COLUMN row_revision BIGINT NOT NULL DEFAULT 0;

CREATE TABLE bda_template_block (
 block_id VARCHAR(36) PRIMARY KEY, section_id VARCHAR(36) NOT NULL REFERENCES bda_template_section(section_id),
 block_key VARCHAR(180) NOT NULL, block_type VARCHAR(20) NOT NULL,
 parent_block_id VARCHAR(36) NULL REFERENCES bda_template_block(block_id), sort_order INT NOT NULL,
 label VARCHAR(250) NOT NULL, source_locator VARCHAR(200) NOT NULL, source_hash VARCHAR(64) NOT NULL,
 preview_json TEXT NOT NULL, anchor_kind VARCHAR(20) NOT NULL DEFAULT 'SOURCE_CANDIDATE',
 anchor_id VARCHAR(150) NOT NULL DEFAULT '', repeat_source VARCHAR(150) NOT NULL DEFAULT '',
 row_revision BIGINT NOT NULL DEFAULT 0, UNIQUE(section_id,block_key)
);
CREATE TABLE bda_field_definition (
 field_key VARCHAR(100) PRIMARY KEY, label VARCHAR(150) NOT NULL, value_type VARCHAR(16) NOT NULL,
 authority_type VARCHAR(24) NOT NULL, authority_path VARCHAR(100) NOT NULL,
 dimension_code VARCHAR(20) NOT NULL DEFAULT '', na_allowed BOOLEAN NOT NULL DEFAULT FALSE,
 required_value BOOLEAN NOT NULL DEFAULT FALSE, editable BOOLEAN NOT NULL DEFAULT FALSE,
 row_revision BIGINT NOT NULL DEFAULT 0
);
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,required_value,editable) VALUES
 ('study.study_no','Study No.','TEXT','STUDY','study_no',TRUE,FALSE),
 ('study.title','과제명','TEXT','STUDY','title',TRUE,FALSE),
 ('study.clinical_study_no','Clinical Study No.','TEXT','CLINICAL','clinical_study_no',FALSE,FALSE),
 ('study.clinical_study_title','Clinical Study Title','TEXT','CLINICAL','clinical_study_title',FALSE,FALSE),
 ('document.protocol_no','Protocol No.','TEXT','DOCUMENT','protocol_no',TRUE,FALSE),
 ('document.version_no','문서 버전','TEXT','DOCUMENT','version_no',TRUE,FALSE),
 ('method.analyte_display_name','분석물질명','TEXT','DOCUMENT_PAYLOAD','analyteDisplayName',TRUE,TRUE),
 ('document.purpose','분석 목적','TEXT','DOCUMENT_PAYLOAD','purpose',TRUE,TRUE),
 ('document.validation_scope','검증 범위','TEXT','DOCUMENT_PAYLOAD','validationScope',FALSE,TRUE),
 ('facility.name_ko','시험기관 국문명','TEXT','ORGANIZATION_SNAPSHOT','TEST_FACILITY.name_ko',TRUE,FALSE),
 ('facility.name_en','시험기관 영문명','TEXT','ORGANIZATION_SNAPSHOT','TEST_FACILITY.name_en',TRUE,FALSE),
 ('sponsor.name_ko','의뢰기관 국문명','TEXT','ORGANIZATION_SNAPSHOT','SPONSOR.name_ko',TRUE,FALSE),
 ('person.analysis_lead','분석책임자','TEXT','PERSON_SNAPSHOT','ANALYSIS_DIRECTOR.user_name',TRUE,FALSE),
 ('person.operations_lead','운영책임자','TEXT','PERSON_SNAPSHOT','OPERATIONS_DIRECTOR.user_name',FALSE,FALSE),
 ('template.form_no','양식번호','TEXT','TEMPLATE_META','form_no',TRUE,FALSE),
 ('template.effective_date','시행일','TEXT','TEMPLATE_META','effective_date',TRUE,FALSE),
 ('method.summary','분석방법 요약','TEXT','DERIVED','',FALSE,FALSE);
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path) VALUES
 ('study.specimen_test_no','검체 시험번호','TEXT','STUDY','specimen_test_no'),
 ('study.service_code','용역코드','TEXT','STUDY','service_code'),
 ('study.analysis_start','분석 개시일','DATE','STUDY','analysis_start'),
 ('study.experiment_start','실험 개시일','DATE','STUDY','experiment_start'),
 ('study.experiment_end','실험 종료일','DATE','STUDY','experiment_end'),
 ('study.analysis_end','분석 종료일','DATE','STUDY','analysis_end');
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,dimension_code,required_value,editable,na_allowed) VALUES
 ('records.retention_duration','기록 보관기간','DECIMAL','STUDY_FIELD','','TIME',TRUE,TRUE,FALSE),
 ('records.retention_note','기록 보관 정책 메모','TEXT','STUDY_FIELD','','',TRUE,TRUE,TRUE);

CREATE TABLE bda_template_section_field (
 link_id VARCHAR(36) PRIMARY KEY, section_id VARCHAR(36) NOT NULL REFERENCES bda_template_section(section_id),
 block_id VARCHAR(36) NOT NULL REFERENCES bda_template_block(block_id),
 field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key),
 ui_type VARCHAR(20) NOT NULL DEFAULT 'TEXT', required_when VARCHAR(40) NOT NULL DEFAULT 'FIELD_POLICY',
 sort_order INT NOT NULL DEFAULT 0, UNIQUE(block_id,field_key)
);
CREATE TABLE bda_field_dependency (
 dependency_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 source_field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key),
 derived_field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key),
 dependency_type VARCHAR(20) NOT NULL DEFAULT 'DISPLAY', formula_version VARCHAR(80) NOT NULL DEFAULT '',
 activation_condition VARCHAR(40) NOT NULL DEFAULT 'ALWAYS', UNIQUE(template_id,source_field_key,derived_field_key)
);
ALTER TABLE bda_template_binding ADD COLUMN section_id VARCHAR(36) NULL REFERENCES bda_template_section(section_id);
ALTER TABLE bda_template_binding ADD COLUMN block_id VARCHAR(36) NULL REFERENCES bda_template_block(block_id);
ALTER TABLE bda_template_binding ADD COLUMN field_key VARCHAR(100) NULL REFERENCES bda_field_definition(field_key);

CREATE TABLE bda_study_field (
 document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key), value_state VARCHAR(20) NOT NULL REFERENCES bda_field_value_state(code),
 value_text VARCHAR(4000) NULL, value_decimal DECIMAL(24,8) NULL, value_date DATE NULL,
 unit_code VARCHAR(20) NULL REFERENCES bda_unit(unit_code), na_reason VARCHAR(500) NOT NULL DEFAULT '',
 source_type VARCHAR(20) NOT NULL DEFAULT 'MANUAL', entered_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 row_revision BIGINT NOT NULL DEFAULT 0, PRIMARY KEY(document_id,field_key)
);
CREATE TABLE bda_section_data_state (
 document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 section_id VARCHAR(36) NOT NULL REFERENCES bda_template_section(section_id),
 state VARCHAR(24) NOT NULL DEFAULT 'IN_PROGRESS' REFERENCES bda_section_data_status(code), row_revision BIGINT NOT NULL DEFAULT 0,
 confirmed_at TIMESTAMP NULL, confirmed_by VARCHAR(50) NULL REFERENCES users(user_id),
 PRIMARY KEY(document_id,section_id)
);
CREATE TABLE bda_audit_change (
 change_id VARCHAR(36) PRIMARY KEY, event_id VARCHAR(36) NOT NULL REFERENCES ba_audit_events(event_id),
 document_id VARCHAR(36) NULL REFERENCES bda_study_document(document_id),
 template_id VARCHAR(36) NULL REFERENCES bda_document_template(template_id),
 study_id VARCHAR(36) NULL REFERENCES bda_study(study_id),
 field_key VARCHAR(100) NULL REFERENCES bda_field_definition(field_key),
 section_key VARCHAR(180) NOT NULL DEFAULT '', block_key VARCHAR(180) NOT NULL DEFAULT '',
 before_json TEXT NOT NULL, after_json TEXT NOT NULL, before_hash VARCHAR(64) NOT NULL, after_hash VARCHAR(64) NOT NULL,
 actor_roles VARCHAR(200) NOT NULL, request_id VARCHAR(36) NOT NULL, occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_audit_impact (
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key),
 section_id VARCHAR(36) NOT NULL REFERENCES bda_template_section(section_id),
 block_id VARCHAR(36) NOT NULL REFERENCES bda_template_block(block_id),
 PRIMARY KEY(change_id,field_key,section_id,block_id)
);
CREATE TABLE bda_audit_document_impact (
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 section_id VARCHAR(36) NOT NULL REFERENCES bda_template_section(section_id),
 PRIMARY KEY(change_id,document_id,section_id)
);
CREATE TABLE bda_mapping_snapshot (
 mapping_snapshot_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 outline_revision BIGINT NOT NULL, definition_hash VARCHAR(64) NOT NULL,
 storage_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(template_id,outline_revision,definition_hash)
);

-- UNIT is a system common-code group; bda_unit holds only dimensional/version attributes.
INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order)
 SELECT 'unit-time-s','UNIT','단위','s','초 (s)',10 WHERE NOT EXISTS(SELECT 1 FROM system_codes WHERE group_code='UNIT' AND code_value='s');
INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order)
 SELECT 'unit-time-min','UNIT','단위','min','분 (min)',20 WHERE NOT EXISTS(SELECT 1 FROM system_codes WHERE group_code='UNIT' AND code_value='min');
INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order)
 SELECT 'unit-time-h','UNIT','단위','h','시간 (hr)',30 WHERE NOT EXISTS(SELECT 1 FROM system_codes WHERE group_code='UNIT' AND code_value='h');
ALTER TABLE bda_unit ADD COLUMN common_code_id VARCHAR(36) NULL REFERENCES system_codes(code_id);
UPDATE bda_unit SET common_code_id=(SELECT c.code_id FROM system_codes c WHERE c.group_code='UNIT' AND c.code_value=bda_unit.unit_code);

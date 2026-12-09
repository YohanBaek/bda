-- Extend the one existing dictionary; there is no independent parallel field master.
ALTER TABLE bda_field_definition ADD COLUMN physical_source_path VARCHAR(150) NULL;
ALTER TABLE bda_field_definition ADD COLUMN read_adapter_id VARCHAR(40) NULL;
ALTER TABLE bda_field_definition ADD COLUMN selector_json TEXT NULL;
UPDATE bda_field_definition SET physical_source_path=CONCAT('bda_project.',authority_path),read_adapter_id='STRING',selector_json='{}'
 WHERE field_key IN ('project.study_no','project.analyte_name','project.test_product_name','project.reference_product_name');
UPDATE bda_field_definition SET physical_source_path='bda_organization.name_ko',read_adapter_id='ORGANIZATION_NAME_KO',selector_json='{"role":"TEST_FACILITY"}' WHERE field_key='organization.test_facility.name_ko';
UPDATE bda_field_definition SET physical_source_path='bda_organization.name_en',read_adapter_id='ORGANIZATION_NAME_EN',selector_json='{"role":"TEST_FACILITY"}' WHERE field_key='organization.test_facility.name_en';
UPDATE bda_field_definition SET physical_source_path='bda_organization.name_ko',read_adapter_id='ORGANIZATION_NAME_KO',selector_json='{"role":"SPONSOR"}' WHERE field_key='organization.sponsor.name_ko';
UPDATE bda_field_definition SET physical_source_path='bda_organization.name_ko',read_adapter_id='ORGANIZATION_NAME_KO',selector_json='{"role":"REFERENCE_MANUFACTURER"}' WHERE field_key='organization.reference_drug_manufacturer.name_ko';
UPDATE bda_field_definition SET physical_source_path='users.user_name',read_adapter_id='PERSON_NAME',selector_json='{"role_code":"ANALYSIS_DIRECTOR"}' WHERE field_key='person.analysis_lead';
UPDATE bda_field_definition SET physical_source_path='users.user_name',read_adapter_id='PERSON_NAME',selector_json='{"role_code":"OPERATION_DIRECTOR"}' WHERE field_key='person.operations_lead';
UPDATE bda_field_definition SET physical_source_path='users.user_name',read_adapter_id='PERSON_NAME',selector_json='{"role_code":"ANALYST"}' WHERE field_key='person.analyst';
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,physical_source_path,read_adapter_id,selector_json) VALUES
 ('person.qc_officer','품질관리 담당자','TEXT','PROJECT','person.qc_officer',FALSE,'users.user_name','PERSON_NAME','{"role_code":"QC_OFFICER"}'),
 ('person.qa_officer','신뢰성보증 담당자','TEXT','PROJECT','person.qa_officer',FALSE,'users.user_name','PERSON_NAME','{"role_code":"QA_OFFICER"}');
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,physical_source_path,read_adapter_id,selector_json)
 SELECT CONCAT('schedule.',code_value,'.planned'),CONCAT(code_name,' 예정일'),'DATE','PROJECT',CONCAT('schedule.',code_value,'.planned'),FALSE,'bda_project_schedule.planned_date','DATE_YYYY_MM_DD',CONCAT('{"schedule_code":"',code_value,'"}') FROM system_codes WHERE group_code='PROJECT_SCHEDULE_TYPE';
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable,physical_source_path,read_adapter_id,selector_json)
 SELECT CONCAT('schedule.',code_value,'.actual'),CONCAT(code_name,' 실제일'),'DATE','PROJECT',CONCAT('schedule.',code_value,'.actual'),FALSE,'bda_project_schedule.actual_date','DATE_YYYY_MM_DD',CONCAT('{"schedule_code":"',code_value,'"}') FROM system_codes WHERE group_code='PROJECT_SCHEDULE_TYPE';
CREATE TABLE bda_template_binding_group (
 binding_group_id VARCHAR(36) PRIMARY KEY,template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 binding_group_key VARCHAR(100) NOT NULL,field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key),
 selector_json TEXT NOT NULL,read_adapter_id VARCHAR(40) NOT NULL,format_id VARCHAR(40) NOT NULL DEFAULT 'DEFAULT',
 scope_semantics VARCHAR(200) NOT NULL,row_revision BIGINT NOT NULL DEFAULT 0,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_by VARCHAR(50) NOT NULL REFERENCES users(user_id),updated_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(template_id,binding_group_key),UNIQUE(template_id,binding_group_id)
);
CREATE TABLE bda_template_marker_occurrence (
 occurrence_id VARCHAR(64) PRIMARY KEY,template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 story_part VARCHAR(150) NOT NULL,xml_anchor VARCHAR(1000) NOT NULL,raw_marker VARCHAR(2000) NOT NULL,
 normalized_token VARCHAR(500) NOT NULL,section_key VARCHAR(200) NOT NULL,block_key VARCHAR(200) NOT NULL,
 semantic_cohort VARCHAR(200) NOT NULL,semantic_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
 binding_group_id VARCHAR(36) NULL,status VARCHAR(24) NOT NULL DEFAULT 'PENDING_FIELD',
 row_revision BIGINT NOT NULL DEFAULT 0,change_reason VARCHAR(300) NOT NULL DEFAULT '신규저장',
 FOREIGN KEY(template_id,binding_group_id) REFERENCES bda_template_binding_group(template_id,binding_group_id),
 CHECK(CASE status WHEN 'PENDING_FIELD' THEN 1 WHEN 'PENDING_REPEAT' THEN 1 WHEN 'PENDING_CONDITION' THEN 1 WHEN 'TOC_ONLY' THEN 1 WHEN 'FIXED_TEXT' THEN 1 WHEN 'MAPPED' THEN 1 ELSE 0 END=1),
 CHECK((status='MAPPED' AND binding_group_id IS NOT NULL) OR (status<>'MAPPED' AND binding_group_id IS NULL))
);
CREATE INDEX idx_occurrence_template ON bda_template_marker_occurrence(template_id,status);
CREATE TABLE bda_template_mapping_issue (
 issue_id VARCHAR(36) PRIMARY KEY,template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 occurrence_id VARCHAR(64) NULL REFERENCES bda_template_marker_occurrence(occurrence_id),
 issue_type VARCHAR(40) NOT NULL,state VARCHAR(24) NOT NULL DEFAULT 'OPEN',resolution VARCHAR(1000) NOT NULL DEFAULT '',
 created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_template_render_snapshot (
 render_snapshot_id VARCHAR(36) PRIMARY KEY,template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 source_sha256 VARCHAR(64) NOT NULL,render_engine_version VARCHAR(100) NOT NULL,state VARCHAR(24) NOT NULL,
 created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, CHECK(CASE state WHEN 'PENDING_ENGINE' THEN 1 WHEN 'READY' THEN 1 WHEN 'FAILED' THEN 1 ELSE 0 END=1)
);
CREATE TABLE bda_template_render_page (
 render_snapshot_id VARCHAR(36) NOT NULL REFERENCES bda_template_render_snapshot(render_snapshot_id),page_index INT NOT NULL,
 image_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),page_label VARCHAR(50) NOT NULL,
 PRIMARY KEY(render_snapshot_id,page_index),CHECK(page_index>=0)
);
CREATE TABLE bda_template_render_occurrence (
 render_snapshot_id VARCHAR(36) NOT NULL,page_index INT NOT NULL,occurrence_id VARCHAR(64) NOT NULL REFERENCES bda_template_marker_occurrence(occurrence_id),
 ordinal INT NOT NULL,box_x DECIMAL(9,6) NOT NULL,box_y DECIMAL(9,6) NOT NULL,box_width DECIMAL(9,6) NOT NULL,box_height DECIMAL(9,6) NOT NULL,
 PRIMARY KEY(render_snapshot_id,page_index,occurrence_id,ordinal),
 FOREIGN KEY(render_snapshot_id,page_index) REFERENCES bda_template_render_page(render_snapshot_id,page_index),
 CHECK(box_x>=0 AND box_y>=0 AND box_width>0 AND box_height>0 AND box_x+box_width<=1 AND box_y+box_height<=1)
);

-- v0.17 expand/cutover. Existing records are not inferred, merged or deleted by migration.
CREATE TABLE bda_project_type(code VARCHAR(2) PRIMARY KEY);
INSERT INTO bda_project_type VALUES('MV'),('SA');
ALTER TABLE bda_project ADD COLUMN model_version INT NOT NULL DEFAULT 16;
ALTER TABLE bda_project ADD COLUMN project_type VARCHAR(2) NULL REFERENCES bda_project_type(code);
ALTER TABLE bda_project ADD COLUMN study_no VARCHAR(120) NULL;
ALTER TABLE bda_project ADD COLUMN species_code_revision_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item_revision(item_revision_id);
ALTER TABLE bda_project ADD COLUMN matrix_code_revision_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item_revision(item_revision_id);
ALTER TABLE bda_project ADD COLUMN analyte_name VARCHAR(255) NULL;
ALTER TABLE bda_project ADD COLUMN test_product_name VARCHAR(500) NULL;
ALTER TABLE bda_project ADD COLUMN reference_product_name VARCHAR(500) NULL;
ALTER TABLE bda_project ADD COLUMN test_facility_org_id VARCHAR(36) NULL REFERENCES bda_organization(organization_id);
ALTER TABLE bda_project ADD COLUMN sponsor_org_id VARCHAR(36) NULL REFERENCES bda_organization(organization_id);
ALTER TABLE bda_project ADD COLUMN reference_drug_manufacturer_org_id VARCHAR(36) NULL REFERENCES bda_organization(organization_id);
ALTER TABLE bda_project ADD COLUMN value_states_json TEXT NULL;
ALTER TABLE bda_project ADD COLUMN updated_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_project ADD COLUMN updated_at TIMESTAMP NULL;
ALTER TABLE bda_project ADD COLUMN deleted_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_project ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE bda_project ADD CONSTRAINT uq_project17_type_no UNIQUE(project_type,study_no);
ALTER TABLE bda_project ADD CONSTRAINT ck_project17_required CHECK(model_version=16 OR (model_version=17 AND project_type IS NOT NULL AND study_no IS NOT NULL AND species_code_revision_id IS NOT NULL AND matrix_code_revision_id IS NOT NULL AND analyte_name IS NOT NULL AND test_facility_org_id IS NOT NULL AND value_states_json IS NOT NULL AND updated_by IS NOT NULL AND updated_at IS NOT NULL));
ALTER TABLE bda_study ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE bda_study ADD COLUMN deleted_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_study ADD COLUMN project17_id VARCHAR(36) NULL UNIQUE REFERENCES bda_project(project_id);
ALTER TABLE bda_study ADD COLUMN validation_type_code_revision_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item_revision(item_revision_id);
ALTER TABLE bda_study ADD COLUMN updated_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_study ADD COLUMN updated_at TIMESTAMP NULL;
ALTER TABLE bda_study ADD CONSTRAINT ck_project17_same_owner CHECK(project17_id IS NULL OR (project_id IS NOT NULL AND project17_id=project_id));
CREATE TABLE bda_project_revision(
 project_revision_id VARCHAR(36) PRIMARY KEY,project_id VARCHAR(36) NOT NULL REFERENCES bda_project(project_id),
 revision_no BIGINT NOT NULL,content_json TEXT NOT NULL,sha256 VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 reason VARCHAR(300) NOT NULL,change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(project_id,revision_no),CHECK(revision_no>=0)
);
CREATE TABLE bda_reset_execution(
 reset_id VARCHAR(36) PRIMARY KEY,scope VARCHAR(80) NOT NULL,backup_sha256 VARCHAR(64) NOT NULL,
 counts_json TEXT NOT NULL,created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,reason VARCHAR(300) NOT NULL
);
CREATE TABLE bda_project_code_use(
 project_id VARCHAR(36) NOT NULL REFERENCES bda_project(project_id),
 item_revision_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_item_revision(item_revision_id),
 item_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_item(item_id),
 group_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_group(group_id),
 PRIMARY KEY(project_id,item_revision_id)
);
CREATE TABLE bda_project_organization_use(
 project_id VARCHAR(36) NOT NULL REFERENCES bda_project(project_id),role_code VARCHAR(40) NOT NULL,
 organization_id VARCHAR(36) NOT NULL REFERENCES bda_organization(organization_id),
 PRIMARY KEY(project_id,role_code,organization_id)
);
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,required_value,editable)
VALUES('project.study_no','과제번호 (Study No.)','TEXT','PROJECT','study_no',TRUE,FALSE),
('project.species','종 (Species)','TEXT','PROJECT','species_output',TRUE,FALSE),
('project.matrix','생체 매질 (Matrix)','TEXT','PROJECT','matrix_output',TRUE,FALSE),
('project.analyte_name','분석물질 (Analyte)','TEXT','PROJECT','analyte_name',TRUE,FALSE),
('project.test_product_name','시험약 제품명','TEXT','PROJECT','test_product_name',FALSE,FALSE),
('project.reference_product_name','대조약 제품명','TEXT','PROJECT','reference_product_name',FALSE,FALSE),
('organization.test_facility.name_ko','검체분석기관 국문명','TEXT','PROJECT','facility_name_ko',TRUE,FALSE),
('organization.test_facility.name_en','검체분석기관 영문명','TEXT','PROJECT','facility_name_en',TRUE,FALSE),
('organization.sponsor.name_ko','의뢰사 국문명','TEXT','PROJECT','sponsor_name_ko',FALSE,FALSE),
('organization.reference_drug_manufacturer.name_ko','대조약 제조사 국문명','TEXT','PROJECT','manufacturer_name_ko',FALSE,FALSE);
UPDATE bda_field_definition SET na_allowed=TRUE WHERE field_key IN('project.test_product_name','project.reference_product_name');

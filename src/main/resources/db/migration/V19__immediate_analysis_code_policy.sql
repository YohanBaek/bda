-- User confirmed v0.10 on 2026-11-30. Keep all old approval/review evidence; use separate operational state.
ALTER TABLE bda_analysis_code_group ADD COLUMN state VARCHAR(12) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE bda_analysis_code_group ADD COLUMN deleted_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_analysis_code_group ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE bda_analysis_code_item ADD COLUMN state VARCHAR(12) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE bda_analysis_code_item ADD COLUMN row_revision BIGINT NOT NULL DEFAULT 0;
ALTER TABLE bda_analysis_code_item ADD COLUMN current_content_hash VARCHAR(64) NULL;
ALTER TABLE bda_analysis_code_item ADD COLUMN updated_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_analysis_code_item ADD COLUMN updated_at TIMESTAMP NULL;
ALTER TABLE bda_analysis_code_item ADD COLUMN deleted_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_analysis_code_item ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE bda_analysis_code_group ADD CONSTRAINT ck_code_group_state CHECK(CASE state WHEN 'ACTIVE' THEN 1 WHEN 'INACTIVE' THEN 1 WHEN 'DELETED' THEN 1 ELSE 0 END=1);
ALTER TABLE bda_analysis_code_item ADD CONSTRAINT ck_code_item_state CHECK(CASE state WHEN 'ACTIVE' THEN 1 WHEN 'INACTIVE' THEN 1 WHEN 'DELETED' THEN 1 ELSE 0 END=1);
-- Unconfirmed old trial seeds are not silently activated by a policy migration.
UPDATE bda_analysis_code_group SET state='INACTIVE' WHERE test_only=TRUE OR status='RETIRED';
UPDATE bda_analysis_code_item SET state='INACTIVE' WHERE status='RETIRED' OR group_id IN(SELECT group_id FROM bda_analysis_code_group WHERE state='INACTIVE');
UPDATE bda_analysis_code_item SET state='INACTIVE' WHERE current_revision_id IN(SELECT analysis_item_revision_id FROM bda_unit WHERE is_active=FALSE);
CREATE TABLE bda_analysis_code_rule_ref(
 reference_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 rule_key VARCHAR(150) NOT NULL, group_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_group(group_id), item_id VARCHAR(36) NULL,
 FOREIGN KEY(group_id,item_id) REFERENCES bda_analysis_code_item(group_id,item_id), UNIQUE(template_id,rule_key,group_id,item_id)
);

-- Additive only. Existing trials, manual fields, snapshots and code content stay unchanged.
ALTER TABLE bda_analysis_code_group ADD COLUMN row_revision BIGINT NOT NULL DEFAULT 0;
ALTER TABLE bda_analysis_code_group ADD COLUMN created_by VARCHAR(50) NOT NULL DEFAULT 'SYSTEM_MIGRATION';
ALTER TABLE bda_analysis_code_group ADD COLUMN last_edited_by VARCHAR(50) NOT NULL DEFAULT 'SYSTEM_MIGRATION';
ALTER TABLE bda_analysis_code_group ADD COLUMN submitted_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_analysis_code_group ADD COLUMN submitted_at TIMESTAMP NULL;
ALTER TABLE bda_analysis_code_group ADD COLUMN review_hash VARCHAR(64) NULL;
ALTER TABLE bda_analysis_code_group ADD CONSTRAINT uq_analysis_group_field UNIQUE(field_key);
UPDATE bda_analysis_code_group SET created_by=(SELECT MIN(b.created_by) FROM bda_analysis_seed_batch b WHERE b.source_hash=bda_analysis_code_group.source_hash),last_edited_by=(SELECT MIN(b.created_by) FROM bda_analysis_seed_batch b WHERE b.source_hash=bda_analysis_code_group.source_hash)
 WHERE EXISTS(SELECT 1 FROM bda_analysis_seed_batch b WHERE b.source_hash=bda_analysis_code_group.source_hash);
ALTER TABLE bda_analysis_code_item ADD COLUMN approved_revision_id VARCHAR(36) NULL;
ALTER TABLE bda_analysis_code_item ADD CONSTRAINT uq_analysis_item_group_owner UNIQUE(group_id,item_id);
ALTER TABLE bda_analysis_code_item ADD CONSTRAINT fk_analysis_approved_owner FOREIGN KEY(item_id,approved_revision_id) REFERENCES bda_analysis_code_item_revision(item_id,item_revision_id);
-- Content revisions remain INSERT/SELECT only. Review state has a separate mutable head.
CREATE TABLE bda_analysis_revision_review(
 item_revision_id VARCHAR(36) PRIMARY KEY REFERENCES bda_analysis_code_item_revision(item_revision_id),
 status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_analysis_revision_status(code),
 row_revision BIGINT NOT NULL DEFAULT 0, submitted_by VARCHAR(50) NULL REFERENCES users(user_id), submitted_at TIMESTAMP NULL,
 approved_by VARCHAR(50) NULL REFERENCES users(user_id), approved_at TIMESTAMP NULL, review_hash VARCHAR(64) NULL
);
INSERT INTO bda_analysis_revision_review(item_revision_id,status,approved_by,approved_at)
 SELECT item_revision_id,status,approved_by,approved_at FROM bda_analysis_code_item_revision;
CREATE TABLE bda_analysis_review_event(
 review_event_id VARCHAR(36) PRIMARY KEY, group_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_group(group_id),
 item_revision_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item_revision(item_revision_id),
 from_status VARCHAR(20) NOT NULL, to_status VARCHAR(20) NOT NULL,
 content_hash VARCHAR(64) NOT NULL, actor_id VARCHAR(50) NOT NULL REFERENCES users(user_id),
 approval_policy VARCHAR(24) NOT NULL DEFAULT 'TWO_PERSON',
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id), recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE bda_analysis_assignment_set(
 assignment_set_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 scope_type VARCHAR(12) NOT NULL DEFAULT 'PROJECT', scope_ref_id VARCHAR(36) NOT NULL, scope_key VARCHAR(100) NOT NULL,
 assignment_revision BIGINT NOT NULL, content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 previous_set_id VARCHAR(36) NULL REFERENCES bda_analysis_assignment_set(assignment_set_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, reason VARCHAR(300) NOT NULL,
 UNIQUE(scope_key,assignment_revision), UNIQUE(study_id,assignment_revision), UNIQUE(study_id,assignment_set_id),
 CHECK(scope_type='PROJECT'), CHECK(scope_ref_id=study_id), CHECK(assignment_revision>0)
);
CREATE TABLE bda_analysis_code_assignment(
 assignment_set_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_assignment_set(assignment_set_id),
 group_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_group(group_id), field_key VARCHAR(100) NOT NULL REFERENCES bda_field_definition(field_key),
 selection_state VARCHAR(20) NOT NULL REFERENCES bda_field_value_state(code), item_id VARCHAR(36) NULL REFERENCES bda_analysis_code_item(item_id),
 item_revision_id VARCHAR(36) NULL, na_reason VARCHAR(500) NOT NULL DEFAULT '', output_snapshot_json TEXT NOT NULL,
 PRIMARY KEY(assignment_set_id,group_id), UNIQUE(assignment_set_id,field_key),
 FOREIGN KEY(item_id,item_revision_id) REFERENCES bda_analysis_code_item_revision(item_id,item_revision_id),
 FOREIGN KEY(group_id,item_id) REFERENCES bda_analysis_code_item(group_id,item_id),
 CHECK((selection_state='VALUE' AND item_id IS NOT NULL AND item_revision_id IS NOT NULL AND na_reason='') OR
       (selection_state='UNSET' AND item_id IS NULL AND item_revision_id IS NULL AND na_reason='') OR
       (selection_state='NOT_APPLICABLE' AND item_id IS NULL AND item_revision_id IS NULL AND na_reason<>''))
);
ALTER TABLE bda_study_document ADD COLUMN analysis_assignment_set_id VARCHAR(36) NULL;
ALTER TABLE bda_study_document ADD CONSTRAINT fk_document_analysis_study FOREIGN KEY(study_id,analysis_assignment_set_id) REFERENCES bda_analysis_assignment_set(study_id,assignment_set_id);

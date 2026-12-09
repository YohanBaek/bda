-- Expand only. Existing studies retain their IDs, values, documents and frozen snapshots.
-- bda_study is reused as the analysis execution unit; legacy ownership is assigned explicitly.
CREATE TABLE bda_analysis_kind (code VARCHAR(24) PRIMARY KEY);
INSERT INTO bda_analysis_kind VALUES ('UNCLASSIFIED'),('METHOD_VALIDATION'),('SAMPLE_ANALYSIS');
CREATE TABLE bda_mvr_report_kind (code VARCHAR(12) PRIMARY KEY);
INSERT INTO bda_mvr_report_kind VALUES ('UNSET'),('INTERIM'),('FINAL');
CREATE TABLE bda_project (
 project_id VARCHAR(36) PRIMARY KEY, project_no VARCHAR(80) NOT NULL UNIQUE,
 title VARCHAR(250) NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' REFERENCES bda_study_status(code),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, row_revision BIGINT NOT NULL DEFAULT 0,
 CHECK(row_revision>=0)
);
ALTER TABLE bda_study ADD COLUMN project_id VARCHAR(36) NULL REFERENCES bda_project(project_id);
ALTER TABLE bda_study ADD COLUMN analysis_kind VARCHAR(24) NOT NULL DEFAULT 'UNCLASSIFIED' REFERENCES bda_analysis_kind(code);
ALTER TABLE bda_study ADD CONSTRAINT ck_mv_workspace_required CHECK(analysis_kind<>'METHOD_VALIDATION' OR project_id IS NOT NULL);
ALTER TABLE bda_study ADD CONSTRAINT uq_study_kind UNIQUE(study_id,analysis_kind);
CREATE INDEX ix_study_project ON bda_study(project_id,analysis_kind);

-- Isolated authoring preparation, NOT an approved document, plan import or operational report.
CREATE TABLE bda_mvr_draft (
 draft_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL UNIQUE,
 analysis_kind VARCHAR(24) NOT NULL DEFAULT 'METHOD_VALIDATION',
 purpose VARCHAR(24) NOT NULL DEFAULT 'PREPARATION_ONLY',
 report_no VARCHAR(100) NOT NULL, report_revision VARCHAR(40) NOT NULL,
 report_kind VARCHAR(12) NOT NULL DEFAULT 'UNSET' REFERENCES bda_mvr_report_kind(code),
 template_id VARCHAR(36) NULL REFERENCES bda_document_template(template_id),
 template_sha256 VARCHAR(64) NULL, fields_json TEXT NOT NULL,
 row_revision BIGINT NOT NULL, checkpoint_revision BIGINT NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 edited_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 edited_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(study_id,analysis_kind) REFERENCES bda_study(study_id,analysis_kind),
 UNIQUE(report_no,report_revision),
 CHECK(analysis_kind='METHOD_VALIDATION'), CHECK(purpose='PREPARATION_ONLY'),
 CHECK(row_revision>0), CHECK(checkpoint_revision>0)
);
CREATE TABLE bda_mvr_draft_checkpoint (
 checkpoint_id VARCHAR(36) PRIMARY KEY, draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id),
 checkpoint_revision BIGINT NOT NULL, draft_revision BIGINT NOT NULL,
 content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(draft_id,checkpoint_revision), UNIQUE(draft_id,draft_revision)
);

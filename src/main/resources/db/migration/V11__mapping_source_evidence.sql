-- Source-backed candidate mappings; no document values or approval states are changed here.
CREATE TABLE bda_mapping_source (
 source_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 source_key VARCHAR(80) NOT NULL, source_role VARCHAR(40) NOT NULL, file_name VARCHAR(250) NOT NULL,
 sha256 VARCHAR(64) NOT NULL, storage_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),
 metadata_json TEXT NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(template_id,sha256)
);
CREATE TABLE bda_mapping_batch (
 batch_id VARCHAR(36) PRIMARY KEY, template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 profile_code VARCHAR(80) NOT NULL, manifest_sha256 VARCHAR(64) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PROPOSED',
 issues_json TEXT NOT NULL, coverage_json TEXT NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(template_id,profile_code)
);
CREATE TABLE bda_mapping_evidence (
 evidence_id VARCHAR(36) PRIMARY KEY, batch_id VARCHAR(36) NOT NULL REFERENCES bda_mapping_batch(batch_id),
 binding_id VARCHAR(36) NOT NULL REFERENCES bda_template_binding(binding_id),
 source_id VARCHAR(36) NOT NULL REFERENCES bda_mapping_source(source_id),
 source_locator VARCHAR(500) NOT NULL, observed_json TEXT NOT NULL,
 review_state VARCHAR(24) NOT NULL DEFAULT 'REVIEW_REQUIRED', note VARCHAR(1000) NOT NULL DEFAULT '',
 UNIQUE(batch_id,binding_id,source_id,source_locator)
);
CREATE INDEX ix_bda_mapping_batch_template ON bda_mapping_batch(template_id);
CREATE INDEX ix_bda_mapping_evidence_binding ON bda_mapping_evidence(binding_id);

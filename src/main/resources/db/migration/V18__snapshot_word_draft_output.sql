-- Outputs reference immutable input + mapping snapshots, not mutable current project values.
ALTER TABLE bda_document_snapshot ADD CONSTRAINT uq_snapshot_document_owner UNIQUE(document_id,snapshot_id);
CREATE TABLE bda_snapshot_word_output(
 output_id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 snapshot_id VARCHAR(36) NOT NULL, mapping_snapshot_id VARCHAR(36) NOT NULL REFERENCES bda_mapping_snapshot(mapping_snapshot_id),
 template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 engine_version VARCHAR(40) NOT NULL, input_hash VARCHAR(64) NOT NULL, mapping_hash VARCHAR(64) NOT NULL, template_hash VARCHAR(64) NOT NULL,
 allow_partial BOOLEAN NOT NULL, word_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id),
 report_object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), summary_json TEXT NOT NULL,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id), created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(document_id,snapshot_id) REFERENCES bda_document_snapshot(document_id,snapshot_id),
 UNIQUE(snapshot_id,engine_version,allow_partial)
);

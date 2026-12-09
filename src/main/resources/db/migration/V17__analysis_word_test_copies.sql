-- Immutable verification outputs; no document payload, approval or original is changed.
CREATE TABLE bda_analysis_word_copy(
 copy_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id), trial_id VARCHAR(36) NOT NULL REFERENCES bda_analysis_code_trial(trial_id),
 engine_version VARCHAR(40) NOT NULL, template_hash VARCHAR(64) NOT NULL, trial_hash VARCHAR(64) NOT NULL, outline_revision BIGINT NOT NULL,
 object_id VARCHAR(36) NOT NULL REFERENCES bda_storage_object(object_id), manifest_json TEXT NOT NULL, manifest_sha256 VARCHAR(64) NOT NULL,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(study_id,template_id,trial_id,outline_revision,engine_version)
);

ALTER TABLE ba_ai_models ADD COLUMN default_model BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE ba_ai_models ADD COLUMN context_window_tokens INT NULL;
ALTER TABLE ba_ai_models ADD COLUMN provider_metadata_json TEXT NULL;
ALTER TABLE ba_ai_models ADD COLUMN allowed_options_json TEXT NULL;
ALTER TABLE ba_ai_models ADD COLUMN price_verified_at DATE NULL;
ALTER TABLE ba_ai_models ADD COLUMN newsletter_enabled BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE ba_ai_models SET default_model=TRUE WHERE model_id IN (SELECT model_id FROM ba_ai_model_policies WHERE model_id IS NOT NULL);
CREATE TABLE ba_ai_import_runs (
 run_id VARCHAR(36) PRIMARY KEY, source_label VARCHAR(100) NOT NULL, requested_by VARCHAR(50) NOT NULL,
 services_added INT NOT NULL, models_added INT NOT NULL, services_skipped INT NOT NULL, models_skipped INT NOT NULL,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE ba_ai_crm_mappings (
 source_type VARCHAR(12) NOT NULL, source_key VARCHAR(100) NOT NULL, target_id VARCHAR(36) NOT NULL,
 imported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(source_type,source_key), UNIQUE(source_type,target_id)
);

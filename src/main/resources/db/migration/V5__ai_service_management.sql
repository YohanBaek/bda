CREATE TABLE ba_ai_services (
 service_id VARCHAR(36) PRIMARY KEY, service_code VARCHAR(40) NOT NULL UNIQUE, service_name VARCHAR(100) NOT NULL,
 provider_type VARCHAR(30) NOT NULL, adapter_type VARCHAR(30) NOT NULL, service_kind VARCHAR(12) NOT NULL,
 base_url VARCHAR(300) NOT NULL, docs_url VARCHAR(300) NOT NULL DEFAULT '', pricing_url VARCHAR(300) NOT NULL DEFAULT '',
 auth_type VARCHAR(12) NOT NULL, credential_ref TEXT NULL, credential_revision BIGINT NOT NULL DEFAULT 0,
 connect_timeout_ms INT NOT NULL DEFAULT 5000, read_timeout_ms INT NOT NULL DEFAULT 180000,
 enabled BOOLEAN NOT NULL DEFAULT FALSE, external_transfer_allowed BOOLEAN NOT NULL DEFAULT FALSE,
 policy_verified_at DATE NULL, memo VARCHAR(1000) NOT NULL DEFAULT '',
 row_revision BIGINT NOT NULL DEFAULT 0, settings_revision BIGINT NOT NULL DEFAULT 0,
 connection_status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN', auth_status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
 last_checked_at TIMESTAMP NULL, last_sync_at TIMESTAMP NULL, last_sync_status VARCHAR(30) NOT NULL DEFAULT 'NONE',
 last_sync_summary VARCHAR(500) NOT NULL DEFAULT '', created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE ba_ai_models (
 model_id VARCHAR(36) PRIMARY KEY, service_id VARCHAR(36) NOT NULL REFERENCES ba_ai_services(service_id),
 model_code VARCHAR(200) NOT NULL, display_name VARCHAR(200) NOT NULL, registration_origin VARCHAR(12) NOT NULL,
 provider_availability VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN', provider_display_name VARCHAR(200) NOT NULL DEFAULT '',
 provider_input_limit INT NULL, provider_output_limit INT NULL, text_generation_supported BOOLEAN NULL,
 last_discovered_at TIMESTAMP NULL, last_sync_job_id VARCHAR(36) NULL,
 billing_type VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN', enabled BOOLEAN NOT NULL DEFAULT FALSE,
 max_output_tokens INT NOT NULL DEFAULT 512, temperature DECIMAL(4,2) NOT NULL DEFAULT 0.10,
 json_mode VARCHAR(20) NOT NULL DEFAULT 'NONE', thinking_mode VARCHAR(20) NOT NULL DEFAULT 'UNSUPPORTED',
 quota_description VARCHAR(1000) NOT NULL DEFAULT '', generation_test_status VARCHAR(20) NOT NULL DEFAULT 'NONE',
 generation_tested_at TIMESTAMP NULL, row_revision BIGINT NOT NULL DEFAULT 0,
 UNIQUE(service_id,model_code), UNIQUE(service_id,model_id)
);
CREATE TABLE ba_ai_sync_jobs (
 job_id VARCHAR(36) PRIMARY KEY, service_id VARCHAR(36) NOT NULL REFERENCES ba_ai_services(service_id),
 job_kind VARCHAR(12) NOT NULL, model_id VARCHAR(36) NULL,
 settings_revision BIGINT NOT NULL, service_revision BIGINT NOT NULL, credential_revision BIGINT NOT NULL, model_revision BIGINT NULL,
 trigger_type VARCHAR(12) NOT NULL, state VARCHAR(20) NOT NULL, requested_by VARCHAR(50) NOT NULL,
 discovered_count INT NOT NULL DEFAULT 0, inserted_count INT NOT NULL DEFAULT 0, updated_count INT NOT NULL DEFAULT 0,
 not_listed_count INT NOT NULL DEFAULT 0, page_count INT NOT NULL DEFAULT 0, message VARCHAR(500) NOT NULL DEFAULT '',
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, started_at TIMESTAMP NULL, finished_at TIMESTAMP NULL,
 FOREIGN KEY(service_id,model_id) REFERENCES ba_ai_models(service_id,model_id)
);
CREATE INDEX ix_ai_jobs_service_created ON ba_ai_sync_jobs(service_id,created_at);
CREATE TABLE ba_ai_service_job_locks (
 service_id VARCHAR(36) PRIMARY KEY REFERENCES ba_ai_services(service_id), active_job_id VARCHAR(36) NULL,
 lease_until TIMESTAMP NULL
);
CREATE TABLE ba_ai_generation_tests (
 test_id VARCHAR(36) PRIMARY KEY, job_id VARCHAR(36) NOT NULL UNIQUE REFERENCES ba_ai_sync_jobs(job_id),
 service_id VARCHAR(36) NOT NULL, model_id VARCHAR(36) NOT NULL,
 settings_revision BIGINT NOT NULL, credential_revision BIGINT NOT NULL, model_revision BIGINT NOT NULL,
 state VARCHAR(20) NOT NULL, response_hash VARCHAR(64) NULL, tested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(service_id,model_id) REFERENCES ba_ai_models(service_id,model_id)
);
CREATE TABLE ba_ai_model_policies (
 task_code VARCHAR(30) PRIMARY KEY, service_id VARCHAR(36) NULL, model_id VARCHAR(36) NULL,
 allow_paid BOOLEAN NOT NULL DEFAULT FALSE, max_output_tokens INT NOT NULL DEFAULT 32, row_revision BIGINT NOT NULL DEFAULT 0,
 FOREIGN KEY(service_id,model_id) REFERENCES ba_ai_models(service_id,model_id)
);
INSERT INTO ba_ai_model_policies(task_code) VALUES('AI_TEST');
INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order,is_active,menu_group,icon)
VALUES('ai-services','AI 서비스 관리','/admin/ai-services','ADMIN',80,TRUE,'시스템 관리','grid');
-- Existing operating administrators can manage the new facility. VIEW stays implicit for SYSTEM_ADMIN.
INSERT INTO user_menu_action_permissions(user_id,menu_id,action_code)
SELECT r.user_id,'ai-services','WRITE' FROM user_system_roles r
WHERE r.role_code='SYSTEM_ADMIN' AND EXISTS(SELECT 1 FROM user_menu_action_permissions p WHERE p.user_id=r.user_id AND p.menu_id='users' AND p.action_code='WRITE');

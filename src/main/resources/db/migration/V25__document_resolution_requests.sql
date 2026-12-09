-- Workflow metadata only. No document data, source mappings or approvals are seeded.
CREATE TABLE bda_resolution_status(code VARCHAR(16) PRIMARY KEY);
INSERT INTO bda_resolution_status VALUES('REQUESTED'),('IN_PROGRESS'),('RESOLVED'),('REJECTED'),('CLOSED'),('REOPENED');
CREATE TABLE bda_resolution_type(code VARCHAR(12) PRIMARY KEY,menu_id VARCHAR(40) NOT NULL REFERENCES system_menus(menu_id));
INSERT INTO bda_resolution_type VALUES('CODE','analysis-codes'),('MASTER','document-resources'),('MAPPING','document-mappings');
CREATE TABLE bda_resolution_request(
 request_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 document_id VARCHAR(36) NULL REFERENCES bda_study_document(document_id),
 request_type VARCHAR(12) NOT NULL REFERENCES bda_resolution_type(code),
 status VARCHAR(16) NOT NULL DEFAULT 'REQUESTED' REFERENCES bda_resolution_status(code),
 template_id VARCHAR(36) NULL REFERENCES bda_document_template(template_id),
 section_id VARCHAR(36) NULL REFERENCES bda_template_section(section_id),
 block_id VARCHAR(36) NULL REFERENCES bda_template_block(block_id),field_key VARCHAR(100) NOT NULL DEFAULT '',
 source_context TEXT NOT NULL, context_hash VARCHAR(64) NOT NULL, open_key VARCHAR(64) NULL UNIQUE,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 assigned_to VARCHAR(50) NULL REFERENCES users(user_id),resolution_ref VARCHAR(36) NULL REFERENCES bda_audit_change(change_id),
 row_revision BIGINT NOT NULL DEFAULT 0,updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_resolution_document ON bda_resolution_request(document_id,status);
CREATE INDEX ix_resolution_study ON bda_resolution_request(study_id,status);
CREATE TABLE bda_resolution_event(
 event_id VARCHAR(36) PRIMARY KEY,request_id VARCHAR(36) NOT NULL REFERENCES bda_resolution_request(request_id),
 request_revision BIGINT NOT NULL,action VARCHAR(24) NOT NULL,comment_text VARCHAR(2000) NOT NULL,
 actor_id VARCHAR(50) NOT NULL REFERENCES users(user_id),created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),UNIQUE(request_id,request_revision)
);
CREATE TABLE bda_resolution_notification(
 notification_id VARCHAR(36) PRIMARY KEY,request_id VARCHAR(36) NOT NULL REFERENCES bda_resolution_request(request_id),
 event_id VARCHAR(36) NOT NULL REFERENCES bda_resolution_event(event_id),recipient_id VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,seen_at TIMESTAMP NULL,UNIQUE(event_id,recipient_id)
);

CREATE INDEX ix_resolution_notification_inbox ON bda_resolution_notification(recipient_id,seen_at);

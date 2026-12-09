CREATE TABLE management_lock (lock_id INT PRIMARY KEY);
INSERT INTO management_lock VALUES (1);
CREATE TABLE system_role_types(role_code VARCHAR(30) PRIMARY KEY);
INSERT INTO system_role_types VALUES ('SYSTEM_ADMIN'),('AI_ADMIN'),('AUDITOR');
CREATE TABLE system_action_types(action_code VARCHAR(12) PRIMARY KEY);
INSERT INTO system_action_types VALUES ('VIEW'),('WRITE'),('DELETE'),('DOWNLOAD'),('UPLOAD');
CREATE TABLE signature_state_types(state VARCHAR(12) PRIMARY KEY);
INSERT INTO signature_state_types VALUES ('ACTIVE'),('REPLACED'),('REVOKED');
CREATE TABLE users (
 user_id VARCHAR(50) PRIMARY KEY, password VARCHAR(100) NOT NULL,
 user_name VARCHAR(80) NOT NULL, email VARCHAR(150) NOT NULL,
 is_active BOOLEAN NOT NULL DEFAULT TRUE, must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
 row_revision BIGINT NOT NULL DEFAULT 0, auth_epoch BIGINT NOT NULL DEFAULT 0,
 signature_revision BIGINT NOT NULL DEFAULT 0, failed_count INT NOT NULL DEFAULT 0,
 locked_until TIMESTAMP NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE user_system_roles (
 user_id VARCHAR(50) NOT NULL REFERENCES users(user_id), role_code VARCHAR(30) NOT NULL REFERENCES system_role_types(role_code),
 PRIMARY KEY(user_id,role_code)
);
CREATE TABLE system_menus (
 menu_id VARCHAR(30) PRIMARY KEY, menu_name VARCHAR(80) NOT NULL, menu_url VARCHAR(150) NOT NULL UNIQUE,
 required_role VARCHAR(30) NOT NULL, sort_order INT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT TRUE,
 row_revision BIGINT NOT NULL DEFAULT 0
);
INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order) VALUES
 ('users','사용자 관리','/admin/users','SYSTEM_ADMIN',10),
 ('menus','메뉴 관리','/admin/menus','SYSTEM_ADMIN',20),
 ('permissions','권한 관리','/admin/permissions','SYSTEM_ADMIN',30),
 ('codes','코드 관리','/admin/codes','SYSTEM_ADMIN',40),
 ('notices','공지 관리','/admin/notices','SYSTEM_ADMIN',50),
 ('audit-events','감사이력','/admin/audit-events','AUDITOR',60),
 ('access-logs','접속이력','/admin/access-logs','AUDITOR',70);
CREATE TABLE user_menu_action_permissions (
 user_id VARCHAR(50) NOT NULL REFERENCES users(user_id), menu_id VARCHAR(30) NOT NULL REFERENCES system_menus(menu_id),
 action_code VARCHAR(12) NOT NULL REFERENCES system_action_types(action_code), PRIMARY KEY(user_id,menu_id,action_code)
);
CREATE TABLE system_codes (
 code_id VARCHAR(36) PRIMARY KEY, group_code VARCHAR(40) NOT NULL, group_name VARCHAR(80) NOT NULL,
 code_value VARCHAR(40) NOT NULL, code_name VARCHAR(100) NOT NULL, sort_order INT NOT NULL DEFAULT 0,
 is_active BOOLEAN NOT NULL DEFAULT TRUE, row_revision BIGINT NOT NULL DEFAULT 0,
 UNIQUE(group_code,code_value)
);
INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order) VALUES
 ('doc-bap','BA_DOCUMENT_TYPE','문서 종류','BAP','검체분석 계획서',10),
 ('doc-bar','BA_DOCUMENT_TYPE','문서 종류','BAR','검체분석 보고서',20),
 ('doc-mvp','BA_DOCUMENT_TYPE','문서 종류','MVP','분석방법 검증 계획서',30),
 ('doc-mvr','BA_DOCUMENT_TYPE','문서 종류','MVR','분석방법 검증 보고서',40);
CREATE TABLE system_notices (
 notice_id VARCHAR(36) PRIMARY KEY, title VARCHAR(200) NOT NULL, content TEXT NOT NULL,
 author_id VARCHAR(50) NOT NULL REFERENCES users(user_id), is_active BOOLEAN NOT NULL DEFAULT TRUE,
 start_date DATE NOT NULL, end_date DATE NULL, row_revision BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE ba_audit_events (
 event_id VARCHAR(36) PRIMARY KEY, actor_id VARCHAR(50) NOT NULL, action VARCHAR(60) NOT NULL,
 target_type VARCHAR(30) NOT NULL, target_id VARCHAR(80) NOT NULL, summary VARCHAR(500) NOT NULL,
 reason VARCHAR(300) NOT NULL, recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE system_access_logs (
 log_id VARCHAR(36) PRIMARY KEY, user_id VARCHAR(50) NOT NULL, event_type VARCHAR(30) NOT NULL,
 path VARCHAR(180) NOT NULL, http_status INT NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE user_signature_versions (
 signature_id VARCHAR(36) PRIMARY KEY, user_id VARCHAR(50) NOT NULL REFERENCES users(user_id),
 signature_version BIGINT NOT NULL, image_data BLOB NOT NULL, sha256 VARCHAR(64) NOT NULL,
 width_px INT NOT NULL, height_px INT NOT NULL, state VARCHAR(12) NOT NULL REFERENCES signature_state_types(state),
 reason VARCHAR(300) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(user_id,signature_version)
);

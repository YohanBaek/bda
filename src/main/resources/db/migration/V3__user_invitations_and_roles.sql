INSERT INTO system_role_types(role_code) VALUES ('ADMIN'),('USER');
INSERT INTO user_system_roles(user_id,role_code)
SELECT user_id,'ADMIN' FROM user_system_roles WHERE role_code='AI_ADMIN';
UPDATE system_menus SET required_role='ADMIN' WHERE required_role='AI_ADMIN';
DELETE FROM user_system_roles WHERE role_code='AI_ADMIN';
DELETE FROM system_role_types WHERE role_code='AI_ADMIN';

ALTER TABLE users ADD COLUMN invitation_pending BOOLEAN NOT NULL DEFAULT FALSE;
CREATE TABLE user_invitations (
    user_id VARCHAR(50) PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL,
    auth_epoch BIGINT NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    issued_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP NULL,
    delivery_status VARCHAR(30) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

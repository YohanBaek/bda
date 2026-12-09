ALTER TABLE system_menus ADD COLUMN menu_group VARCHAR(40) NOT NULL DEFAULT '시스템 관리';
ALTER TABLE system_menus ADD COLUMN icon VARCHAR(20) NOT NULL DEFAULT '◫';
ALTER TABLE system_notices ADD COLUMN is_pinned BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE system_notices ADD COLUMN is_popup BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE system_notices ADD COLUMN view_count BIGINT NOT NULL DEFAULT 0;
ALTER TABLE system_access_logs ADD COLUMN menu_name VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE system_access_logs ADD COLUMN request_method VARCHAR(10) NOT NULL DEFAULT '';
ALTER TABLE system_access_logs ADD COLUMN result VARCHAR(12) NOT NULL DEFAULT '';
ALTER TABLE system_access_logs ADD COLUMN client_ip VARCHAR(64) NOT NULL DEFAULT '';
ALTER TABLE system_access_logs ADD COLUMN user_agent VARCHAR(500) NOT NULL DEFAULT '';
UPDATE system_access_logs SET result=CASE WHEN http_status>=500 THEN 'ERROR' WHEN http_status=401 OR http_status=403 THEN 'DENIED' WHEN http_status>=400 THEN 'FAILURE' WHEN http_status>=300 THEN 'REDIRECT' ELSE 'SUCCESS' END;
UPDATE system_access_logs SET request_method=event_type,event_type='MENU_ACCESS' WHERE event_type='GET' OR event_type='POST';
CREATE INDEX ix_access_created_id ON system_access_logs(created_at,log_id);
CREATE INDEX ix_access_user_created ON system_access_logs(user_id,created_at);
CREATE INDEX ix_access_event_result ON system_access_logs(event_type,result);
CREATE INDEX ix_notice_publication ON system_notices(is_active,start_date,end_date);
DELETE FROM user_menu_action_permissions WHERE menu_id IN ('audit-events','access-logs') AND action_code<>'VIEW';
INSERT INTO user_menu_action_permissions(user_id,menu_id,action_code)
SELECT p.user_id,p.menu_id,'DELETE' FROM user_menu_action_permissions p
JOIN user_system_roles r ON r.user_id=p.user_id AND r.role_code='SYSTEM_ADMIN'
WHERE p.action_code='WRITE' AND p.menu_id IN ('users','menus','codes','notices')
AND NOT EXISTS(SELECT 1 FROM user_menu_action_permissions x WHERE x.user_id=p.user_id AND x.menu_id=p.menu_id AND x.action_code='DELETE');

-- Like USTV, code/notice access can be delegated by explicit menu actions.
UPDATE system_menus SET required_role='AUTHENTICATED' WHERE menu_id IN ('codes','notices');

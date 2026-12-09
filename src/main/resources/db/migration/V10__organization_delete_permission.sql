-- Enable the new institution delete action for existing operating system administrators.
-- Other administrators continue to require an explicit DELETE grant through permission management.
INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason)
SELECT UUID(),'SYSTEM_MIGRATION','PERMISSIONS_SAVE','USER',u.user_id,'기관 DELETE 권한 추가; V10','기관 삭제 기능 추가'
FROM users u JOIN user_system_roles r ON r.user_id=u.user_id
JOIN user_menu_action_permissions p ON p.user_id=u.user_id AND p.menu_id='organizations' AND p.action_code='WRITE'
WHERE u.is_active=TRUE AND r.role_code='SYSTEM_ADMIN'
AND NOT EXISTS (SELECT 1 FROM user_menu_action_permissions d WHERE d.user_id=u.user_id AND d.menu_id='organizations' AND d.action_code='DELETE');

-- Invalidate stale permission forms and cached sessions when privileges change.
UPDATE users SET row_revision=row_revision+1,auth_epoch=auth_epoch+1
WHERE is_active=TRUE AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=users.user_id AND r.role_code='SYSTEM_ADMIN')
AND EXISTS(SELECT 1 FROM user_menu_action_permissions p WHERE p.user_id=users.user_id AND p.menu_id='organizations' AND p.action_code='WRITE')
AND NOT EXISTS(SELECT 1 FROM user_menu_action_permissions d WHERE d.user_id=users.user_id AND d.menu_id='organizations' AND d.action_code='DELETE');

INSERT INTO user_menu_action_permissions(user_id,menu_id,action_code)
SELECT DISTINCT u.user_id,'organizations','DELETE'
FROM users u JOIN user_system_roles r ON r.user_id=u.user_id
JOIN user_menu_action_permissions p ON p.user_id=u.user_id AND p.menu_id='organizations' AND p.action_code='WRITE'
WHERE u.is_active=TRUE AND r.role_code='SYSTEM_ADMIN'
AND NOT EXISTS (SELECT 1 FROM user_menu_action_permissions d WHERE d.user_id=u.user_id AND d.menu_id='organizations' AND d.action_code='DELETE');

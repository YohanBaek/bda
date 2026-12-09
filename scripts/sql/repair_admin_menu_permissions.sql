-- Explicit, targeted repair for the existing admin account. Review before execution.
-- Does not grant AUDITOR/AI_ADMIN roles or change menu state/passwords.
USE bda;
START TRANSACTION;
SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE;

INSERT INTO user_menu_action_permissions(user_id,menu_id,action_code)
SELECT u.user_id,m.menu_id,g.action_code
FROM users u
JOIN user_system_roles r ON r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN'
JOIN (
 SELECT 'users' menu_id,'VIEW' action_code UNION ALL
 SELECT 'users','WRITE' UNION ALL SELECT 'users','DELETE' UNION ALL
 SELECT 'menus','VIEW' UNION ALL SELECT 'menus','WRITE' UNION ALL SELECT 'menus','DELETE' UNION ALL
 SELECT 'permissions','VIEW' UNION ALL SELECT 'permissions','WRITE' UNION ALL
 SELECT 'codes','VIEW' UNION ALL SELECT 'codes','WRITE' UNION ALL SELECT 'codes','DELETE' UNION ALL
 SELECT 'notices','VIEW' UNION ALL SELECT 'notices','WRITE' UNION ALL SELECT 'notices','DELETE'
) g ON 1=1
JOIN system_menus m ON m.menu_id=g.menu_id AND m.is_active=TRUE
WHERE u.user_id='admin' AND u.is_active=TRUE
AND NOT EXISTS (
 SELECT 1 FROM user_menu_action_permissions p
 WHERE p.user_id=u.user_id AND p.menu_id=m.menu_id AND p.action_code=g.action_code
);
SET @bda_admin_added_grants = ROW_COUNT();

UPDATE users SET row_revision=row_revision+1,auth_epoch=auth_epoch+1
WHERE user_id='admin' AND @bda_admin_added_grants>0;

INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason)
SELECT UUID(),'DB_MAINTENANCE','PERMISSIONS_REPAIR','USER','admin',
 CONCAT('Missing foundation menu grants restored: ',@bda_admin_added_grants),
 'Explicit repair of existing SYSTEM_ADMIN menu permissions'
WHERE @bda_admin_added_grants>0;
COMMIT;

SELECT @bda_admin_added_grants AS added_grants;
SELECT menu_id,action_code FROM user_menu_action_permissions
WHERE user_id='admin' ORDER BY menu_id,action_code;
-- Sign in again after execution: auth_epoch invalidates the old session.

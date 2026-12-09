-- These are delegated document operations: explicit VIEW/action grants remain mandatory.
-- Core system administration and audit-role restrictions are unchanged.
INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason)
SELECT UUID(),'SYSTEM_MIGRATION','MENU_ACCESS_POLICY','MENU',menu_id,
 '문서 자동화 메뉴 역할 조건 ADMIN → AUTHENTICATED; 명시적 VIEW/작업 권한 유지','부여된 문서 자동화 권한 반영'
FROM system_menus WHERE menu_id IN ('organizations','document-templates','document-mappings') AND required_role='ADMIN';
UPDATE system_menus SET required_role='AUTHENTICATED',row_revision=row_revision+1
WHERE menu_id IN ('organizations','document-templates','document-mappings') AND required_role='ADMIN';

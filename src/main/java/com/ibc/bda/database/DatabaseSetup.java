package com.ibc.bda.database;
import java.sql.*;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.ibc.bda.foundation.FoundationService;
/** Standalone CLI. Never starts the web app or imports its datasource configuration. */
public final class DatabaseSetup {
    private DatabaseSetup() {
    }
    private static String env(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(key + " 환경변수가 필요합니다.");
        return value;
    }
    public static void main(String[] args) {
        try {
            execute(args);
        }
        catch (Exception e) {
            // JDBC exception text can contain credential-bearing CREATE USER statements.
            String message = (e instanceof IllegalArgumentException || e instanceof IllegalStateException)                 ? e.getMessage() : "DB 작업을 완료하지 못했습니다. 대상 경로·계정 권한·기존 사용자 여부를 확인하세요.";
            System.err.println(message);
            System.exit(1);
        }
    }
    private static void execute(String[] args) throws Exception {
        String url = env("BDA_MIGRATION_URL"), user = env("BDA_MIGRATION_USER"), password = env("BDA_MIGRATION_PASSWORD");
        if (!url.equals(env("BDA_MIGRATION_APPROVE_TARGET"))) throw new IllegalArgumentException("대상 DB 확인값이 일치하지 않습니다.");
        if (!(url.startsWith("jdbc:h2:file:") || url.startsWith("jdbc:mariadb:"))) throw new IllegalArgumentException("지원하지 않는 DB입니다.");
        if (args.length != 1) throw new IllegalArgumentException("migrate 또는 bootstrap 명령이 필요합니다.");
        if (args[0].equals("migrate")) {
            // Optional upper bound so later migrations can be applied in a separate, deliberate run.
            String target = System.getenv("BDA_MIGRATION_TARGET");
            var config = Flyway.configure().dataSource(url,user,password).initSql(url.startsWith("jdbc:h2:")?"SET TIME ZONE 'UTC'":"SET time_zone = '+00:00'").cleanDisabled(true).baselineOnMigrate(false);
            if (target != null && !target.isBlank()) {
                if (!target.matches("\\d{1,4}")) throw new IllegalArgumentException("BDA_MIGRATION_TARGET은 숫자 버전이어야 합니다.");
                // The H2 runtime grants below name tables of every version, so a partial H2 migration is refused.
                if (url.startsWith("jdbc:h2:")) throw new IllegalArgumentException("BDA_MIGRATION_TARGET은 MariaDB에서만 사용할 수 있습니다.");
                config.target(target);
            }
            var result = config.load().migrate();
            System.out.println("적용한 migration " + result.migrationsExecuted + "개, 현재 버전 " + result.targetSchemaVersion);
            if (url.startsWith("jdbc:h2:")) {
                String runtimePassword = env("BDA_DB_PASSWORD");
                try (Connection c = DriverManager.getConnection(url,user,password); Statement s = c.createStatement()) {
                    // First creation only. No implicit password rotation for an existing runtime user.
                    try (PreparedStatement p = c.prepareStatement("SELECT COUNT(*) FROM INFORMATION_SCHEMA.USERS WHERE UPPER(USER_NAME)='BDA'")) {
                        try (ResultSet r = p.executeQuery()) {
                            r.next();
                            if(r.getInt(1)==0) s.execute("CREATE USER bda PASSWORD '"+runtimePassword.replace("'","''")+"'");
                        }
                    }
                    for (String table : new String[] {
                        "bda_template_binding_group","bda_template_marker_occurrence","bda_template_mapping_issue","bda_template_render_snapshot","bda_template_render_page","bda_template_render_occurrence","bda_project_role_policy","bda_project_role_separation","bda_project_user_assignment","bda_project_schedule","bda_resolution_request","bda_resolution_notification","bda_project","bda_mvr_draft","bda_resource","bda_resource_lot","bda_document_resource","bda_document_resource_state","bda_document_concentration","bda_word_program_config","bda_word_program_rule","bda_word_program_map","bda_word_program_comment","bda_template_block","bda_template_section_field","bda_field_dependency","bda_study_field","bda_section_data_state","bda_document_type","bda_document_template","bda_template_binding","bda_template_asset","bda_template_section","bda_organization","bda_study","bda_study_members","bda_study_clinical","bda_study_organization","bda_study_user","bda_unit","bda_study_document","ba_ai_import_runs","ba_ai_crm_mappings","ba_ai_services","ba_ai_models","ba_ai_sync_jobs","ba_ai_service_job_locks","ba_ai_generation_tests","ba_ai_model_policies","user_invitations","users","user_system_roles","system_menus","user_menu_action_permissions","system_codes","system_notices","management_lock","user_signature_versions"
                    }
                    )                         s.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON " + table + " TO bda");
                    s.execute("GRANT SELECT, INSERT ON ba_audit_events TO bda");
                    s.execute("GRANT SELECT, INSERT ON bda_storage_object TO bda");
                    s.execute("GRANT SELECT, INSERT ON bda_document_text_request TO bda");
                    s.execute("GRANT SELECT, INSERT ON bda_document_snapshot TO bda");
                    for(String table:new String[]{"bda_document_review_event","bda_document_approval"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    for(String table:new String[]{"bda_plan_source","bda_plan_source_event","bda_report_map_revision","bda_plan_import_preview","bda_plan_import_batch"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    s.execute("GRANT SELECT ON bda_report_field TO bda");
                    for(String table:new String[]{"bda_report_result_source","bda_report_result_source_event","bda_report_result_dataset","bda_report_result_observation","bda_report_dataset_verification","bda_report_result_apply","bda_report_word_check","bda_report_word_output"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    for(String table:new String[]{"bda_project_revision","bda_project_code_use","bda_project_organization_use","bda_reset_execution"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    for(String table:new String[]{"bda_project_type","bda_report_validation_state","bda_report_result_qualifier"})s.execute("GRANT SELECT ON "+table+" TO bda");
                    for(String table:new String[]{"bda_report_value_type","bda_report_source_mode","bda_report_mapping_layer"})s.execute("GRANT SELECT ON "+table+" TO bda");
                    for(String table:new String[]{"bda_audit_change","bda_audit_impact","bda_audit_document_impact","bda_mapping_snapshot","bda_mapping_source","bda_mapping_batch","bda_mapping_evidence"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    s.execute("GRANT SELECT ON bda_field_definition TO bda");
                    for(String table:new String[]{"bda_field_catalog_revision","bda_field_catalog_entry"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    s.execute("GRANT SELECT, INSERT, UPDATE ON bda_field_alias TO bda");
                    s.execute("GRANT SELECT, INSERT, UPDATE ON bda_analysis_code_item TO bda");
                    for(String table:new String[]{"bda_analysis_code_group","bda_analysis_revision_review"})s.execute("GRANT SELECT, INSERT, UPDATE ON "+table+" TO bda");
                    for(String table:new String[]{"bda_resolution_event","bda_mvr_draft_checkpoint","bda_resource_revision","bda_resource_lot_revision","bda_document_resource_history","bda_word_program_compile","bda_analysis_code_item_revision","bda_analysis_code_trial","bda_analysis_code_trial_selection","bda_analysis_code_rule_ref","bda_snapshot_word_output","bda_analysis_word_copy","bda_analysis_review_event","bda_analysis_assignment_set","bda_analysis_code_assignment"})s.execute("GRANT SELECT, INSERT ON "+table+" TO bda");
                    for(String table:new String[]{"bda_analysis_seed_batch","bda_analysis_unit_migration","bda_template_comment_batch","bda_template_comment_candidate","bda_analysis_revision_status","bda_comment_candidate_category","vw_bda_analysis_code_usage"})s.execute("GRANT SELECT ON "+table+" TO bda");
                    s.execute("GRANT SELECT, INSERT ON system_access_logs TO bda");
                    for(String table:new String[] {
                        "bda_resolution_status","bda_resolution_type","bda_analysis_kind","bda_mvr_report_kind","system_role_types","system_action_types","signature_state_types","bda_template_status","bda_binding_status","bda_study_status","bda_document_status","bda_field_value_state","bda_section_data_status","bda_block_content_policy"
                    }
                    )s.execute("GRANT SELECT ON "+table+" TO bda");
                }
            }
            System.out.println("Migration complete. Runtime credentials are separate; no web auto-migration.");
        }
        else if (args[0].equals("bootstrap")) {
            String id=env("BDA_BOOTSTRAP_USER"), secret=env("BDA_BOOTSTRAP_PASSWORD");
            FoundationService.validId(id);
            FoundationService.validatePassword(secret);
            try (Connection c=DriverManager.getConnection(url,user,password)) {
                c.setAutoCommit(false);
                try {
                    try (Statement s=c.createStatement()) {
                        s.executeQuery("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE").close();
                    }
                    try (Statement s=c.createStatement(); ResultSet r=s.executeQuery("SELECT COUNT(*) FROM users")) {
                        r.next();
                        if(r.getInt(1)!=0) throw new IllegalStateException("사용자가 이미 존재합니다. 최초 등록만 가능합니다.");
                    }
                    try (PreparedStatement p=c.prepareStatement("INSERT INTO users(user_id,password,user_name,email) VALUES(?,?,?,?)")) {
                        p.setString(1,id);
                        p.setString(2,new BCryptPasswordEncoder().encode(secret));
                        p.setString(3,"시스템 관리자");
                        p.setString(4,env("BDA_BOOTSTRAP_EMAIL"));
                        p.executeUpdate();
                    }
                    for(String role:new String[] {
                        "SYSTEM_ADMIN","AUDITOR","ADMIN"
                    }
                    ) try(PreparedStatement p=c.prepareStatement("INSERT INTO user_system_roles VALUES(?,?)")) {
                        p.setString(1,id);
                        p.setString(2,role);
                        p.executeUpdate();
                    }
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO user_menu_action_permissions SELECT ?,menu_id,'VIEW' FROM system_menus")) {
                        p.setString(1,id);
                        p.executeUpdate();
                    }
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO user_menu_action_permissions SELECT ?,menu_id,'WRITE' FROM system_menus")) {
                        p.setString(1,id);
                        p.executeUpdate();
                    }
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO user_menu_action_permissions SELECT ?,menu_id,'DELETE' FROM system_menus WHERE menu_id IN ('users','menus','codes','notices','organizations','analysis-codes')")){p.setString(1,id);p.executeUpdate();}
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason) VALUES(?,?,'BOOTSTRAP','USER',?,'최초 관리자 등록','설치 초기화')")) {
                        p.setString(1,UUID.randomUUID().toString());
                        p.setString(2,id);
                        p.setString(3,id);
                        p.executeUpdate();
                    }
                    c.commit();
                }
                catch(Exception e) {
                    c.rollback();
                    throw e;
                }
            }
            System.out.println("First administrator created. Password change is required at first login.");
        }
        else throw new IllegalArgumentException("지원하지 않는 명령입니다.");
    }
}

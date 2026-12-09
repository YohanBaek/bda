package com.ibc.bda.database;

import java.net.URI;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import tools.jackson.databind.json.JsonMapper;

/** Standalone, localhost/bda-only maintenance. Does not start Spring, HTTP, email, or AI. */
public final class LocalG1SetupMain {
    private LocalG1SetupMain() { }

    public static void main(String[] args) {
        String phase = "configuration";
        try {
            quietLogs();
            List<String> options = Arrays.asList(args);
            Path root = Path.of(value(options, "--root", ".")).toAbsolutePath().normalize();
            StandardEnvironment env = environment(root);
            String url = env.getRequiredProperty("spring.datasource.url");
            requireLocalTarget(url);
            String user = env.getRequiredProperty("spring.datasource.username");
            String password = env.getProperty("spring.datasource.password", "");
            boolean apply = options.contains("--apply");
            if (apply && !options.contains("--confirm-local-bda")) throw new IllegalArgumentException("EXPLICIT_LOCAL_BDA_CONFIRMATION_REQUIRED");
            String actor = value(options, "--actor", "");
            try (Connection c = DriverManager.getConnection(url, user, password)) {
                if (!"bda".equals(c.getCatalog())) throw new IllegalArgumentException("LOCAL_BDA_ONLY");
                try (var statement = c.createStatement()) { statement.execute("SET time_zone = '+00:00'"); }
                if (apply) requireAdministrator(c, actor);
            }
            if (options.contains("--migrate")) {
                if (!apply) throw new IllegalArgumentException("MIGRATION_REQUIRES_APPLY");
                phase = "migration";
                Flyway.configure().dataSource(url, user, password).initSql("SET time_zone = '+00:00'")
                        .cleanDisabled(true).baselineOnMigrate(false).load().migrate();
            }
            if (options.contains("--reset-projects")) {
                if (apply && !options.contains("--no-backup")) throw new IllegalArgumentException("EXPLICIT_NO_BACKUP_POLICY_REQUIRED");
                phase = "project-reset";
                try (Connection c = DriverManager.getConnection(url, user, password)) {
                    try (var statement = c.createStatement()) { statement.execute("SET time_zone = '+00:00'"); }
                    Map<String, String> before = preservedChecksums(c);
                    var result = LocalProjectDataReset.execute(c, apply, current -> {
                        if (!before.equals(preservedChecksums(current))) throw new SQLException("PROTECTED_TABLE_CHANGED_BEFORE_COMMIT");
                    });
                    Map<String, String> after = preservedChecksums(c);
                    if (!before.equals(after)) throw new IllegalStateException("PROTECTED_TABLE_CHANGED");
                    var report = new TreeMap<String, Object>();
                    report.put("environment", "LOCAL_BDA");
                    report.put("mode", apply ? "APPLIED" : "PREVIEW");
                    report.put("scope", "PROJECT_STUDY_DRAFTS_V071");
                    report.put("backup_mode", "NONE_USER_REQUEST");
                    report.put("backup_created", false);
                    report.put("recorded_utc", Instant.now().toString());
                    report.put("selected_bands", bands(result.selected()));
                    report.put("deleted_bands", bands(result.deleted()));
                    report.put("preserved_table_checksums_equal", true);
                    report.put("preserved_table_names", before.keySet());
                    report.put("restored_delete_guards", result.restoredGuards());
                    report.put("foreign_key_checks_disabled", false);
                    if (apply) {
                        String resetId = UUID.randomUUID().toString();
                        try (var p = c.prepareStatement("INSERT INTO bda_reset_execution(reset_id,scope,backup_sha256,counts_json,created_by,reason,backup_mode) VALUES(?,? ,NULL,?,?,?,'NONE_USER_REQUEST')")) {
                            p.setString(1, resetId); p.setString(2, "PROJECT_STUDY_DRAFTS_V071");
                            p.setString(3, JsonMapper.builder().build().writeValueAsString(result.deleted()));
                            p.setString(4, actor); p.setString(5, "사용자 명시 요청에 따른 로컬 초안 과제 초기화. 복구용 백업 미생성."); p.executeUpdate();
                        }
                        report.put("reset_execution_id", resetId);
                    }
                    Path output = root.resolve("docs/bda/v0.7.1/G1/local_reset_" + (apply ? "result" : "preview") + ".json");
                    Files.createDirectories(output.getParent());
                    Files.writeString(output, JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report), StandardCharsets.UTF_8);
                    System.out.println("LOCAL_PROJECT_RESET_" + (apply ? "APPLIED" : "PREVIEW") + "; protected tables unchanged; report=" + root.relativize(output));
                }
            }
            System.out.println("G1_LOCAL_SETUP_FINISHED; application not started; no business values or credentials printed");
        } catch (Exception e) {
            // Drivers and Flyway may include credentials or row values in their exception messages.
            System.err.println("G1_LOCAL_SETUP_FAILED; phase=" + phase + "; type=" + e.getClass().getSimpleName());
            System.exit(1);
        }
    }

    static StandardEnvironment environment(Path root) throws Exception {
        var env = new StandardEnvironment(); var loader = new YamlPropertySourceLoader();
        for (Path file : List.of(root.resolve("src/main/resources/application.yaml"), root.resolve("application-local.yaml")))
            if (Files.exists(file)) for (var property : loader.load(file.toString(), new FileSystemResource(file))) env.getPropertySources().addFirst(property);
        return env;
    }

    static void requireLocalTarget(String url) {
        if (!url.startsWith("jdbc:mariadb:")) throw new IllegalArgumentException("LOCAL_MARIADB_BDA_ONLY");
        URI uri = URI.create(url.substring(5));
        if (!Set.of("localhost", "127.0.0.1", "::1", "[::1]").contains(Objects.toString(uri.getHost(), ""))
                || !"/bda".equals(uri.getPath()) || uri.getUserInfo() != null)
            throw new IllegalArgumentException("LOCAL_MARIADB_BDA_ONLY");
    }

    static void requireAdministrator(Connection c, String actor) throws SQLException {
        try (var p = c.prepareStatement("SELECT COUNT(*) FROM users u JOIN user_system_roles r ON r.user_id=u.user_id WHERE u.user_id=? AND r.role_code='SYSTEM_ADMIN' AND u.is_active=TRUE AND u.is_resigned=FALSE AND u.invitation_pending=FALSE AND u.must_change_password=FALSE")) {
            p.setString(1, actor);
            try (var r = p.executeQuery()) { r.next(); if (r.getInt(1) != 1) throw new IllegalArgumentException("ACTIVE_SYSTEM_ADMIN_REQUIRED"); }
        }
    }

    private static Map<String, String> preservedChecksums(Connection c) throws SQLException {
        var result = new TreeMap<String, String>();
        for (String table : List.of("users", "user_system_roles", "user_menu_action_permissions", "system_menus", "system_codes", "system_notices",
                "system_access_logs", "ba_audit_events", "ba_ai_services", "ba_ai_models", "ba_ai_model_policies",
                "bda_organization", "bda_analysis_code_group", "bda_analysis_code_item", "bda_analysis_code_item_revision",
                "bda_resource", "bda_resource_revision", "bda_resource_lot", "bda_resource_lot_revision",
                "bda_field_definition", "bda_field_alias", "bda_field_catalog_revision", "bda_field_catalog_entry",
                "bda_document_template", "bda_template_asset", "bda_template_section", "bda_template_block", "bda_template_binding")) {
            try (var s = c.createStatement(); var r = s.executeQuery("CHECKSUM TABLE `" + table + "` EXTENDED")) {
                r.next(); String checksum = r.getString(2);
                if (checksum == null) throw new SQLException("PROTECTED_TABLE_CHECKSUM_UNAVAILABLE");
                result.put(table, checksum);
            }
        }
        return result;
    }

    private static Map<String, String> bands(Map<String, Long> counts) {
        var result = new TreeMap<String, String>();
        counts.forEach((table, n) -> result.put(table, n == 0 ? "0" : n < 10 ? "1-9" : n < 100 ? "10-99" : n < 1000 ? "100-999" : "1000+"));
        return result;
    }

    private static String value(List<String> args, String key, String fallback) {
        int at = args.indexOf(key); if (at < 0) return fallback;
        if (at + 1 >= args.size()) throw new IllegalArgumentException("MISSING_ARGUMENT");
        return args.get(at + 1);
    }

    static void quietLogs() {
        if (org.slf4j.LoggerFactory.getILoggerFactory() instanceof ch.qos.logback.classic.LoggerContext context)
            context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).setLevel(ch.qos.logback.classic.Level.OFF);
    }
}

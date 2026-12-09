package com.ibc.bda.database;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.flywaydb.core.Flyway;
import tools.jackson.databind.json.JsonMapper;

/** Explicit additive G1-2 schema setup. Never starts the web app, resets data, or confirms mappings. */
public final class TemplateReviewSetupMain {
    private TemplateReviewSetupMain() { }
    private static final List<String> PROTECTED = List.of(
        "users", "user_system_roles", "user_menu_action_permissions", "system_menus", "system_codes",
        "system_notices", "system_access_logs", "ba_audit_events", "bda_organization",
        "bda_analysis_code_group", "bda_analysis_code_item", "bda_analysis_code_item_revision",
        "bda_resource", "bda_resource_revision", "bda_resource_lot", "bda_resource_lot_revision",
        "ba_ai_services", "ba_ai_models", "bda_project", "bda_study", "bda_study_document",
        "bda_document_template", "bda_template_marker_occurrence", "bda_template_mapping_issue",
        "bda_storage_object", "bda_word_program_compile", "bda_field_catalog_revision");

    public static void main(String[] args) {
        String phase = "options";
        try {
            LocalG1SetupMain.quietLogs();
            var options = Arrays.asList(args);
            if (!options.contains("--apply")) {
                System.out.println("G12_SCHEMA_PLAN_ONLY; no connection, reset, seed or mapping confirmation");
                return;
            }
            if (!options.contains("--confirm-local-bda")) throw new IllegalArgumentException("EXPLICIT_LOCAL_BDA_CONFIRMATION_REQUIRED");
            Path root = Path.of(option(options, "--root", ".")).toAbsolutePath().normalize();
            String actor = option(options, "--actor", "");
            var env = LocalG1SetupMain.environment(root);
            String url = env.getRequiredProperty("spring.datasource.url");
            LocalG1SetupMain.requireLocalTarget(url);
            String user = env.getRequiredProperty("spring.datasource.username"), password = env.getProperty("spring.datasource.password", "");
            Map<String,String> before;
            phase = "preflight";
            try (var c = DriverManager.getConnection(url, user, password)) {
                requireDatabase(c); LocalG1SetupMain.requireAdministrator(c, actor);
                before = checksums(c);
            }
            phase = "migration";
            // Never baseline, repair, clean, or re-run the prior Project reset.
            var migration = Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'")
                    .cleanDisabled(true).baselineOnMigrate(false).target("47").load();
            var current = migration.info().current();
            if (current == null || !Set.of("46", "47").contains(Objects.toString(current.getVersion())))
                throw new IllegalStateException("EXPECTED_G1_V46_OR_V47");
            for (var pending : migration.info().pending())
                if (!"47".equals(Objects.toString(pending.getVersion()))) throw new IllegalStateException("UNAPPROVED_PENDING_MIGRATION");
            var validation = migration.validateWithResult();
            if (!validation.validationSuccessful) {
                for (var invalid : validation.invalidMigrations)
                    System.err.println("G12_VALIDATION; version=" + invalid.version + "; code=" + invalid.errorDetails.errorCode);
                // Explicit validate reports the new, intentionally pending V47. Applied history must still match.
                if (validation.invalidMigrations.stream().anyMatch(invalid -> !"47".equals(invalid.version)
                        || !"RESOLVED_VERSIONED_MIGRATION_NOT_APPLIED".equals(invalid.errorDetails.errorCode.toString())))
                    throw new IllegalStateException("MIGRATION_HISTORY_MISMATCH");
            }
            migration.migrate();
            phase = "verification";
            var report = new LinkedHashMap<String,Object>();
            try (var c = DriverManager.getConnection(url, user, password)) {
                requireDatabase(c);
                boolean preserved = before.equals(checksums(c));
                if (!preserved) throw new IllegalStateException("PROTECTED_DATA_CHANGED");
                report.put("environment", "LOCAL_BDA"); report.put("recorded_utc", Instant.now().toString());
                report.put("latest_migration", Objects.toString(migration.info().current().getVersion()));
                report.put("protected_tables", PROTECTED); report.put("protected_checksums_equal", true);
                report.put("review_schema_columns_verified", reviewColumns(c));
                report.put("mapping_auto_confirmed", false); report.put("project_reset_repeated", false);
                report.put("application_started", false); report.put("original_rows_exported", false);
                report.put("result", "APPLIED_AND_METADATA_VERIFIED");
            }
            Path output = root.resolve("docs/bda/v0.7.2/G1-2/local_migration_verification.json");
            Files.createDirectories(output.getParent());
            Files.writeString(output, JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report), StandardCharsets.UTF_8);
            System.out.println("G12_SCHEMA_APPLIED; protected data unchanged; no reset/seed/approval/application restart");
        } catch (Exception e) {
            // Driver errors can contain credentials or row contents. Report only phase/type.
            System.err.println("G12_SCHEMA_FAILED; phase=" + phase + "; type=" + e.getClass().getSimpleName());
            System.exit(1);
        }
    }
    private static String option(List<String> options, String key, String fallback) {
        int i = options.indexOf(key); return i >= 0 && i+1 < options.size() ? options.get(i+1) : fallback;
    }
    private static void requireDatabase(Connection c) throws SQLException {
        if (!"bda".equals(c.getCatalog())) throw new IllegalArgumentException("LOCAL_BDA_ONLY");
        try (var s = c.createStatement()) { s.execute("SET time_zone = '+00:00'"); }
    }
    private static Map<String,String> checksums(Connection c) throws SQLException {
        var result = new TreeMap<String,String>();
        for (String table : PROTECTED) {
            // Fixed internal allowlist, never request-supplied SQL identifiers.
            try (var s = c.createStatement(); var r = s.executeQuery("CHECKSUM TABLE `" + table + "`")) {
                if (!r.next() || r.getObject(2) == null) throw new SQLException("CHECKSUM_UNAVAILABLE");
                result.put(table, r.getString(2));
            }
        }
        return result;
    }
    private static int reviewColumns(Connection c) throws SQLException {
        var expected = new LinkedHashMap<String,List<String>>();
        expected.put("bda_template_binding_group", List.of("field_definition_id", "catalog_revision_id", "catalog_entry_hash", "verification_json", "verification_hash", "verified_by", "verified_at_utc", "review_reason"));
        expected.put("bda_template_mapping_issue", List.of("review_evidence"));
        int count = 0;
        for (var entry : expected.entrySet()) for (String column : entry.getValue()) {
            boolean found = false;
            try (var rows = c.getMetaData().getColumns(c.getCatalog(), c.getSchema(), entry.getKey(), column)) {
                while (rows.next()) if (entry.getKey().equalsIgnoreCase(rows.getString("TABLE_NAME"))
                        && column.equalsIgnoreCase(rows.getString("COLUMN_NAME"))) found = true;
            }
            if (!found) throw new SQLException("REVIEW_SCHEMA_COLUMN_MISSING");
            count++;
        }
        return count;
    }
}

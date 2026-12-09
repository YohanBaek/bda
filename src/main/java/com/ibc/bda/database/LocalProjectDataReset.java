package com.ibc.bda.database;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/** Explicit local maintenance only; no web endpoint, global FK bypass, or data backup. */
public final class LocalProjectDataReset {
    private LocalProjectDataReset() { }

    private static final Set<String> ALLOWED = Set.of(
        "bda_project", "bda_study", "bda_project_revision", "bda_project_code_use", "bda_project_organization_use",
        "bda_project_user_assignment", "bda_project_schedule", "bda_study_members", "bda_study_clinical",
        "bda_study_organization", "bda_study_user", "bda_study_field", "bda_study_document",
        "bda_document_concentration", "bda_document_resource", "bda_document_resource_history",
        "bda_document_resource_state", "bda_document_snapshot", "bda_document_text_request",
        "bda_study_resource_set", "bda_study_resource_use", "bda_section_data_state", "bda_snapshot_word_output",
        "bda_analysis_assignment_set", "bda_analysis_code_assignment", "bda_analysis_code_trial",
        "bda_analysis_code_trial_selection", "bda_analysis_review_event", "bda_analysis_word_copy",
        "bda_mvr_draft", "bda_mvr_draft_checkpoint", "bda_plan_source", "bda_plan_source_event",
        "bda_plan_import_preview", "bda_plan_import_batch", "bda_report_map_revision",
        "bda_report_result_source", "bda_report_result_source_event", "bda_report_result_dataset",
        "bda_report_result_observation", "bda_report_dataset_verification", "bda_report_result_apply",
        "bda_report_word_check", "bda_report_word_output", "bda_resolution_request", "bda_resolution_event",
        "bda_resolution_notification", "bda_audit_change", "bda_audit_document_impact", "bda_audit_impact",
        "bda_template_render_snapshot", "bda_template_render_page", "bda_template_render_occurrence",
        "bda_word_preview_box", "bda_word_preview_target", "bda_word_program_compile", "bda_word_program_config");

    private record ForeignKey(String child, String parent, List<String> from, List<String> to) { }
    private record Guard(String name, String table, String createSql) { }
    public record Result(Map<String, Long> selected, Map<String, Long> deleted, int restoredGuards) { }
    @FunctionalInterface
    public interface BeforeCommit { void verify(Connection c) throws SQLException; }

    private static String q(String name) {
        if (!name.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("UNSAFE_SCHEMA_IDENTIFIER");
        return "`" + name + "`";
    }

    /** Caller must verify localhost/catalog and authorize apply; previews never alter business rows. */
    public static Result execute(Connection c, boolean apply) throws SQLException {
        return execute(c, apply, connection -> { });
    }

    public static Result execute(Connection c, boolean apply, BeforeCommit verification) throws SQLException {
        if (!c.getAutoCommit()) throw new SQLException("RESET_REQUIRES_OWN_CONNECTION");
        requireDraftsOnly(c);
        Map<String, List<String>> keys = primaryKeys(c);
        List<ForeignKey> fks = foreignKeys(c, keys.keySet());
        Set<String> scope = new TreeSet<>(Set.of("bda_project", "bda_study"));
        boolean expanded;
        do {
            expanded = false;
            for (ForeignKey fk : fks) if (scope.contains(fk.parent())) expanded |= scope.add(fk.child());
        } while (expanded);
        if (!ALLOWED.containsAll(scope)) throw new SQLException("UNREVIEWED_DEPENDENT_TABLE");
        for (String table : scope) {
            if (!keys.containsKey(table) || keys.get(table).isEmpty()) throw new SQLException("TARGET_PRIMARY_KEY_REQUIRED");
            sql(c, "CREATE TEMPORARY TABLE " + temp(table) + " AS SELECT " + columns(keys.get(table), "")
                    + " FROM " + q(table) + " WHERE 1=0");
            if (c.getMetaData().getDatabaseProductName().equals("H2"))
                for (String column : keys.get(table)) sql(c, "ALTER TABLE " + temp(table) + " ALTER COLUMN " + q(column) + " SET NOT NULL");
            sql(c, "ALTER TABLE " + temp(table) + " ADD PRIMARY KEY (" + columns(keys.get(table), "") + ")");
        }
        for (String root : List.of("bda_project", "bda_study"))
            sql(c, "INSERT INTO " + temp(root) + " SELECT " + columns(keys.get(root), "") + " FROM " + q(root));
        propagate(c, scope, keys, fks);
        Map<String, Long> selected = counts(c, scope);
        if (selected.getOrDefault("bda_analysis_review_event", 0L) > 0)
            throw new SQLException("CODE_REVIEW_EVENT_RESET_FORBIDDEN");
        if (!apply) return new Result(selected, Map.of(), 0);

        // Preserve exactly the original trigger definitions, in memory, and restore on every path.
        List<Guard> guards = deleteGuards(c, selected);
        List<String> order = deletionOrder(scope, fks);
        List<Guard> removed = new ArrayList<>();
        Map<String, Long> deleted = new TreeMap<>();
        Throwable failure = null;
        try {
            for (Guard guard : guards) {
                sql(c, "DROP TRIGGER " + q(guard.name()));
                removed.add(guard);
            }
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false);
            for (String root : List.of("bda_project", "bda_study")) {
                try (var s = c.createStatement(); var rows = s.executeQuery("SELECT " + columns(keys.get(root), "") + " FROM " + q(root) + " FOR UPDATE")) {
                    while (rows.next()) { /* include next-key gaps at the reset roots */ }
                }
            }
            requireDraftsOnly(c);
            for (String root : List.of("bda_project", "bda_study")) {
                long actual = scalar(c, "SELECT COUNT(*) FROM " + q(root));
                if (actual != selected.get(root)) throw new SQLException("ROOT_CHANGED_RETRY_RESET");
            }
            // Lock parents and repeat the closure so newly inserted descendants cannot be missed.
            for (int pass = 0; pass <= scope.size(); pass++) {
                var parentFirst = new ArrayList<>(order);
                Collections.reverse(parentFirst);
                lockTargets(c, parentFirst, keys);
                if (propagate(c, scope, keys, fks) == 0) break;
                if (pass == scope.size()) throw new SQLException("DEPENDENCY_CLOSURE_UNSTABLE");
            }
            selected = counts(c, scope);
            stageStorage(c, scope, keys, fks);
            for (String table : order) {
                long total = 0, affected;
                do {
                    StringBuilder statement = new StringBuilder("DELETE FROM ").append(q(table))
                            .append(" WHERE EXISTS(SELECT 1 FROM ").append(temp(table)).append(" k WHERE ")
                            .append(equal(keys.get(table), q(table), keys.get(table), "k")).append(')');
                    List<String> conditions = new ArrayList<>();
                    int n = 0;
                    for (ForeignKey fk : fks) if (fk.child().equals(table) && fk.parent().equals(table)) {
                        String alias = "ch" + n++;
                        conditions.add("NOT EXISTS(SELECT 1 FROM " + q(table) + " " + alias + " WHERE "
                                + equal(fk.from(), alias, fk.to(), q(table)) + ")");
                    }
                    if (!conditions.isEmpty()) statement.append(" AND ").append(String.join(" AND ", conditions));
                    affected = update(c, statement.toString());
                    total += affected;
                } while (affected > 0);
                if (scalar(c, "SELECT COUNT(*) FROM " + q(table) + " t JOIN " + temp(table)
                        + " k ON " + equal(keys.get(table), "t", keys.get(table), "k")) != 0)
                    throw new SQLException("SELF_REFERENCE_CYCLE_OR_OUTSIDE_REFERENCE");
                deleted.put(table, total);
            }
            deleted.put("bda_storage_object", deleteOrphanStorage(c, fks));
            if (scalar(c, "SELECT COUNT(*) FROM bda_project") != 0 || scalar(c, "SELECT COUNT(*) FROM bda_study") != 0)
                throw new SQLException("RESET_ROOTS_NOT_EMPTY");
            verification.verify(c);
            c.commit();
        } catch (SQLException | RuntimeException | Error e) {
            failure = e;
            try { if (!c.getAutoCommit()) c.rollback(); }
            catch (SQLException rollback) { failure.addSuppressed(rollback); }
        } finally {
            c.setAutoCommit(true);
            for (Guard guard : removed) {
                try { sql(c, guard.createSql()); }
                catch (SQLException restore) {
                    if (failure == null) failure = new SQLException("TRIGGER_RESTORE_FAILED");
                    failure.addSuppressed(restore);
                }
            }
        }
        if (failure instanceof SQLException sqlFailure) throw sqlFailure;
        if (failure instanceof RuntimeException runtimeFailure) throw runtimeFailure;
        if (failure instanceof Error error) throw error;
        return new Result(Collections.unmodifiableMap(selected), Collections.unmodifiableMap(deleted), removed.size());
    }

    private static void requireDraftsOnly(Connection c) throws SQLException {
        if (scalar(c, "SELECT COUNT(*) FROM bda_study_document WHERE status NOT IN ('DRAFT','WITHDRAWN')") != 0)
            throw new SQLException("FORMAL_OR_REVIEW_DOCUMENTS_RESET_FORBIDDEN");
    }

    private static Map<String, List<String>> primaryKeys(Connection c) throws SQLException {
        Map<String, List<String>> result = new TreeMap<>();
        String schema = c.getMetaData().getDatabaseProductName().equals("H2") ? c.getSchema() : null;
        try (var tables = c.getMetaData().getTables(c.getCatalog(), schema, "%", new String[] {"TABLE", "BASE TABLE"})) {
            while (tables.next()) {
                String table = tables.getString("TABLE_NAME");
                if (!table.equals(table.toLowerCase(Locale.ROOT))) continue;
                var ordered = new TreeMap<Short, String>();
                try (var pk = c.getMetaData().getPrimaryKeys(c.getCatalog(), schema, table)) {
                    while (pk.next()) ordered.put(pk.getShort("KEY_SEQ"), pk.getString("COLUMN_NAME"));
                }
                if (!ordered.isEmpty()) result.put(table, new ArrayList<>(ordered.values()));
            }
        }
        return result;
    }

    private static List<ForeignKey> foreignKeys(Connection c, Set<String> tables) throws SQLException {
        var result = new ArrayList<ForeignKey>();
        String schema = c.getMetaData().getDatabaseProductName().equals("H2") ? c.getSchema() : null;
        for (String table : tables) {
            var groups = new LinkedHashMap<String, TreeMap<Short, List<String>>>();
            try (var r = c.getMetaData().getImportedKeys(c.getCatalog(), schema, table)) {
                while (r.next()) groups.computeIfAbsent(r.getString("FK_NAME"), k -> new TreeMap<>())
                        .put(r.getShort("KEY_SEQ"), List.of(r.getString("PKTABLE_NAME"), r.getString("FKCOLUMN_NAME"), r.getString("PKCOLUMN_NAME")));
            }
            for (var group : groups.values()) {
                var rows = new ArrayList<>(group.values());
                result.add(new ForeignKey(table, rows.get(0).get(0), rows.stream().map(r -> r.get(1)).toList(), rows.stream().map(r -> r.get(2)).toList()));
            }
        }
        return result;
    }

    private static long propagate(Connection c, Set<String> scope, Map<String, List<String>> keys, List<ForeignKey> fks) throws SQLException {
        long total = 0, pass;
        do {
            pass = 0;
            for (ForeignKey fk : fks) if (scope.contains(fk.parent()) && scope.contains(fk.child()) && !fk.child().equals(fk.parent())) {
                pass += update(c, "INSERT IGNORE INTO " + temp(fk.child()) + " SELECT DISTINCT " + columns(keys.get(fk.child()), "ch")
                        + " FROM " + q(fk.child()) + " ch JOIN " + q(fk.parent()) + " p ON " + equal(fk.from(), "ch", fk.to(), "p")
                        + " JOIN " + temp(fk.parent()) + " k ON " + equal(keys.get(fk.parent()), "p", keys.get(fk.parent()), "k"));
            }
            total += pass;
        } while (pass != 0);
        return total;
    }

    private static List<String> deletionOrder(Set<String> scope, List<ForeignKey> fks) throws SQLException {
        var remaining = new TreeSet<>(scope); var order = new ArrayList<String>();
        while (!remaining.isEmpty()) {
            List<String> leaves = remaining.stream().filter(parent -> fks.stream().noneMatch(fk -> fk.parent().equals(parent)
                    && !fk.child().equals(parent) && remaining.contains(fk.child()))).toList();
            if (leaves.isEmpty()) throw new SQLException("CROSS_TABLE_FK_CYCLE");
            order.addAll(leaves); remaining.removeAll(leaves);
        }
        return order;
    }

    private static List<Guard> deleteGuards(Connection c, Map<String, Long> selected) throws SQLException {
        if (!c.getMetaData().getDatabaseProductName().contains("MariaDB")) return List.of();
        var guards = new ArrayList<Guard>();
        try (var s = c.prepareStatement("SELECT TRIGGER_NAME,EVENT_OBJECT_TABLE,ACTION_STATEMENT FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA=? AND EVENT_MANIPULATION='DELETE'")) {
            s.setString(1, c.getCatalog());
            try (var r = s.executeQuery()) { while (r.next()) {
                String name = r.getString(1), table = r.getString(2), body = r.getString(3);
                if (selected.getOrDefault(table, 0L) == 0) continue;
                if (!body.strip().startsWith("SIGNAL SQLSTATE '45000'")) throw new SQLException("UNREVIEWED_DELETE_TRIGGER");
                try (var show = c.createStatement(); var definition = show.executeQuery("SHOW CREATE TRIGGER " + q(name))) {
                    definition.next();
                    guards.add(new Guard(name, table, definition.getString("SQL Original Statement")));
                }
            }}
        }
        return guards;
    }

    private static void stageStorage(Connection c, Set<String> scope, Map<String, List<String>> keys, List<ForeignKey> fks) throws SQLException {
        // Temporary keys are delete operands, never a recovery copy of source data.
        sql(c, "CREATE TEMPORARY TABLE g1_storage_keys(object_id VARCHAR(36) PRIMARY KEY)");
        for (ForeignKey fk : fks) if (fk.parent().equals("bda_storage_object") && scope.contains(fk.child()))
            update(c, "INSERT IGNORE INTO g1_storage_keys SELECT p.object_id FROM bda_storage_object p JOIN " + q(fk.child())
                    + " ch ON " + equal(fk.from(), "ch", fk.to(), "p") + " JOIN " + temp(fk.child())
                    + " k ON " + equal(keys.get(fk.child()), "ch", keys.get(fk.child()), "k"));
    }

    private static long deleteOrphanStorage(Connection c, List<ForeignKey> fks) throws SQLException {
        var conditions = new ArrayList<String>();
        for (ForeignKey fk : fks) if (fk.parent().equals("bda_storage_object"))
            conditions.add("NOT EXISTS(SELECT 1 FROM " + q(fk.child()) + " ch WHERE " + equal(fk.from(), "ch", fk.to(), "bda_storage_object") + ")");
        return update(c, "DELETE FROM bda_storage_object WHERE object_id IN (SELECT object_id FROM g1_storage_keys)"
                + (conditions.isEmpty() ? "" : " AND " + String.join(" AND ", conditions)));
    }

    private static void lockTargets(Connection c, List<String> tables, Map<String, List<String>> keys) throws SQLException {
        for (String table : tables) try (var s = c.createStatement(); var rows = s.executeQuery("SELECT " + columns(keys.get(table), "t")
                + " FROM " + q(table) + " t JOIN " + temp(table) + " k ON " + equal(keys.get(table), "t", keys.get(table), "k") + " FOR UPDATE")) {
            while (rows.next()) { /* lock selected rows without exporting identifiers */ }
        }
    }

    private static Map<String, Long> counts(Connection c, Set<String> scope) throws SQLException {
        var result = new TreeMap<String, Long>();
        for (String table : scope) result.put(table, scalar(c, "SELECT COUNT(*) FROM " + temp(table)));
        return result;
    }
    private static String temp(String table) { return q("g1_" + table); }
    private static String columns(List<String> names, String alias) { return names.stream().map(n -> (alias.isBlank() ? "" : alias + ".") + q(n)).collect(Collectors.joining(",")); }
    private static String equal(List<String> left, String a, List<String> right, String b) {
        var parts = new ArrayList<String>();
        for (int n = 0; n < left.size(); n++) parts.add(a + "." + q(left.get(n)) + "=" + b + "." + q(right.get(n)));
        return String.join(" AND ", parts);
    }
    private static void sql(Connection c, String text) throws SQLException { try (var s = c.createStatement()) { s.execute(text); } }
    private static int update(Connection c, String text) throws SQLException { try (var s = c.createStatement()) { s.setQueryTimeout(30); return s.executeUpdate(text); } }
    private static long scalar(Connection c, String text) throws SQLException { try (var s = c.createStatement(); var r = s.executeQuery(text)) { r.next(); return r.getLong(1); } }
}

package com.ibc.bda.document;

import java.sql.*;
import java.util.*;

/** H2 counterpart of the V51 MariaDB triggers (approval records, review history, approved documents). */
public class DocumentApprovalSqlGuard implements org.h2.api.Trigger {
    private static final Set<String> LOCKED = Set.of("APPROVED", "SUPERSEDED");
    /** Columns that must stay equal when an approved document is only marked SUPERSEDED. */
    private static final List<String> FROZEN = List.of("study_id", "document_type", "template_id", "template_sha256", "protocol_no", "version_no",
            "draft_revision", "payload_json", "deleted_at");
    private String table;
    private final Map<String, Integer> cols = new HashMap<>();

    @Override public void init(Connection c, String schema, String trigger, String t, boolean before, int type) throws SQLException {
        table = t.toLowerCase(Locale.ROOT);
        try (var s = c.createStatement(); var r = s.executeQuery("SELECT * FROM " + t + " WHERE 1=0")) {
            var m = r.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++) cols.put(m.getColumnLabel(i).toLowerCase(Locale.ROOT), i - 1);
        }
    }

    private Object v(Object[] row, String key) { return row == null ? null : row[cols.get(key)]; }

    private static void reject(String code) throws SQLException { throw new SQLException(code, "45000"); }

    private static boolean exists(Connection c, String sql, Object arg) throws SQLException {
        try (var s = c.prepareStatement(sql)) {
            s.setObject(1, arg);
            try (var r = s.executeQuery()) { return r.next(); }
        }
    }

    @Override public void fire(Connection c, Object[] old, Object[] n) throws SQLException {
        switch (table) {
            case "bda_document_review_event" -> reject("DOCUMENT_REVIEW_IMMUTABLE");
            case "bda_document_approval" -> reject("DOCUMENT_APPROVAL_IMMUTABLE");
            case "bda_document_snapshot" -> {
                if (exists(c, "SELECT 1 FROM bda_document_approval WHERE snapshot_id=?", v(old, "snapshot_id"))) reject("APPROVED_SNAPSHOT_IMMUTABLE");
            }
            case "bda_study_document" -> document(c, old, n);
            default -> { }
        }
    }

    private void document(Connection c, Object[] old, Object[] n) throws SQLException {
        String before = (String) v(old, "status"), after = (String) v(n, "status");
        if (old == null) {
            if (Set.of("REVIEW", "APPROVED", "SUPERSEDED").contains(after)) reject("DOCUMENT_STATUS_REQUIRES_REVIEW");
            return;
        }
        if (n == null) {
            if (LOCKED.contains(before)) reject("APPROVED_DOCUMENT_IMMUTABLE");
            return;
        }
        if (LOCKED.contains(before)) {
            boolean superseding = "APPROVED".equals(before) && "SUPERSEDED".equals(after);
            for (String col : FROZEN) if (!Objects.equals(v(old, col), v(n, col))) superseding = false;
            if (!superseding) reject("APPROVED_DOCUMENT_IMMUTABLE");
        }
        if ("APPROVED".equals(after) && !"APPROVED".equals(before)
                && !exists(c, "SELECT 1 FROM bda_document_approval WHERE document_id=?", v(n, "document_id"))) reject("APPROVAL_RECORD_REQUIRED");
    }
}

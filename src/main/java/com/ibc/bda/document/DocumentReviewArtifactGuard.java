package com.ibc.bda.document;

import java.sql.Connection;
import java.sql.SQLException;

/** Embedded database counterpart of the submitted-input and archived-DOCX guards. */
public class DocumentReviewArtifactGuard implements org.h2.api.Trigger {
    private String lookup;
    private String error;
    private int key;

    @Override
    public void init(Connection connection, String schema, String trigger, String table, boolean before, int type)
            throws SQLException {
        boolean snapshot = "bda_document_snapshot".equalsIgnoreCase(table);
        String column = snapshot ? "snapshot_id" : "object_id";
        lookup = snapshot ? "SELECT 1 FROM bda_document_review_event WHERE action='SUBMIT' AND snapshot_id=?"
                : "SELECT 1 FROM bda_document_approval WHERE output_storage_object_id=?";
        error = snapshot ? "SUBMITTED_SNAPSHOT_IMMUTABLE" : "APPROVED_DOCX_IMMUTABLE";
        try (var query = connection.createStatement(); var rows = query.executeQuery("SELECT * FROM " + table + " WHERE 1=0")) {
            key = rows.findColumn(column) - 1;
        }
    }

    @Override
    public void fire(Connection connection, Object[] oldRow, Object[] newRow) throws SQLException {
        try (var query = connection.prepareStatement(lookup)) {
            query.setObject(1, oldRow[key]);
            try (var rows = query.executeQuery()) {
                if (rows.next()) throw new SQLException(error, "45000");
            }
        }
    }
}

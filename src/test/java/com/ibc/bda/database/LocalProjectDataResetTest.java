package com.ibc.bda.database;

import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocalProjectDataResetTest {
    private Connection fixture() throws SQLException {
        var c = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE", "sa", "");
        for (String sql : new String[] {
            "CREATE TABLE users(user_id VARCHAR(36) PRIMARY KEY)",
            "CREATE TABLE bda_project(project_id VARCHAR(36) PRIMARY KEY)",
            "CREATE TABLE bda_study(study_id VARCHAR(36) PRIMARY KEY,project_id VARCHAR(36) REFERENCES bda_project)",
            "CREATE TABLE bda_study_document(document_id VARCHAR(36) PRIMARY KEY,study_id VARCHAR(36) REFERENCES bda_study,status VARCHAR(24),previous_document_id VARCHAR(36) REFERENCES bda_study_document)",
            "CREATE TABLE bda_storage_object(object_id VARCHAR(36) PRIMARY KEY,content VARCHAR(100))",
            "CREATE TABLE bda_document_template(template_id VARCHAR(36) PRIMARY KEY,object_id VARCHAR(36) REFERENCES bda_storage_object)",
            "CREATE TABLE bda_snapshot_word_output(output_id VARCHAR(36) PRIMARY KEY,document_id VARCHAR(36) REFERENCES bda_study_document,object_id VARCHAR(36) REFERENCES bda_storage_object)",
            "INSERT INTO users VALUES('fixture-user')", "INSERT INTO bda_project VALUES('P')",
            "INSERT INTO bda_study VALUES('S','P')", "INSERT INTO bda_study_document VALUES('D1','S','DRAFT',NULL)",
            "INSERT INTO bda_study_document VALUES('D2','S','DRAFT','D1')",
            "INSERT INTO bda_storage_object VALUES('shared','template'),('derived','test-output')",
            "INSERT INTO bda_document_template VALUES('T','shared')",
            "INSERT INTO bda_snapshot_word_output VALUES('O1','D1','shared'),('O2','D2','derived')"
        }) try (var s = c.createStatement()) { s.execute(sql); }
        return c;
    }

    @Test void previewDoesNotDeleteAndApplyHandlesSelfReferencesAndSharedStorage() throws Exception {
        try (var c = fixture()) {
            var result = LocalProjectDataReset.execute(c, false);
            assertEquals(2L, result.selected().get("bda_study_document"));
            assertEquals(1, count(c, "bda_project"));
            assertTrue(result.deleted().isEmpty());
        }
        try (var c = fixture()) {
            var result = LocalProjectDataReset.execute(c, true);
            assertEquals(0, count(c, "bda_project")); assertEquals(0, count(c, "bda_study_document"));
            assertEquals(1, count(c, "users")); assertEquals(1, count(c, "bda_document_template"));
            assertEquals(1, count(c, "bda_storage_object"));
            assertEquals(1L, result.deleted().get("bda_storage_object"));
            try (var r = c.createStatement().executeQuery("SELECT object_id FROM bda_storage_object")) { r.next(); assertEquals("shared", r.getString(1)); }
        }
    }

    @Test void approvedDocumentAndUnreviewedDependentTableAbortBeforeDeletion() throws Exception {
        try (var c = fixture()) {
            c.createStatement().executeUpdate("UPDATE bda_study_document SET status='APPROVED'");
            assertThrows(SQLException.class, () -> LocalProjectDataReset.execute(c, true));
            assertEquals(1, count(c, "bda_project"));
        }
        try (var c = fixture()) {
            c.createStatement().execute("CREATE TABLE unexpected_data(id INT PRIMARY KEY,project_id VARCHAR(36) REFERENCES bda_project)");
            assertThrows(SQLException.class, () -> LocalProjectDataReset.execute(c, true));
            assertEquals(1, count(c, "bda_project"));
        }
    }

    @Test void failureAfterChildDeletionRollsBackAllRowsAndBlobs() throws Exception {
        try (var c = fixture()) {
            var reached = new java.util.concurrent.atomic.AtomicBoolean();
            assertThrows(SQLException.class, () -> LocalProjectDataReset.execute(c, true, current -> {
                reached.set(true);
                assertEquals(0, count(current, "bda_project"));
                throw new SQLException("SYNTHETIC_POST_DELETE_VERIFICATION_FAILURE");
            }));
            assertTrue(reached.get(), "failure must be injected after deletion, not during preflight");
            assertTrue(c.getAutoCommit());
            assertEquals(1, count(c, "bda_project")); assertEquals(2, count(c, "bda_study_document"));
            assertEquals(2, count(c, "bda_snapshot_word_output")); assertEquals(2, count(c, "bda_storage_object"));
        }
    }

    @Test void targetGuardRejectsRemoteOtherSchemaAndEmbeddedCredentials() {
        for (String value : new String[] {"jdbc:mariadb://example.test/bda", "jdbc:mariadb://localhost/crm", "jdbc:h2:mem:bda", "jdbc:mariadb://user:secret@localhost/bda", "jdbc:mariadb://localhost/bda/other"})
            assertThrows(IllegalArgumentException.class, () -> LocalG1SetupMain.requireLocalTarget(value));
        assertDoesNotThrow(() -> LocalG1SetupMain.requireLocalTarget("jdbc:mariadb://localhost:3306/bda"));
    }

    @Test void uncheckedVerificationFailureAlsoRollsBackAndCodeReviewEventsAreProtected() throws Exception {
        try (var c = fixture()) {
            var failure = assertThrows(IllegalStateException.class, () -> LocalProjectDataReset.execute(c, true, current -> {
                assertEquals(0, count(current, "bda_project"));
                throw new IllegalStateException("SYNTHETIC_UNCHECKED_FAILURE");
            }));
            assertEquals("SYNTHETIC_UNCHECKED_FAILURE", failure.getMessage());
            assertEquals(1, count(c, "bda_project")); assertEquals(2, count(c, "bda_snapshot_word_output"));
        }
        try (var c = fixture()) {
            c.createStatement().execute("CREATE TABLE bda_analysis_review_event(event_id INT PRIMARY KEY,study_id VARCHAR(36) REFERENCES bda_study)");
            c.createStatement().execute("INSERT INTO bda_analysis_review_event VALUES(1,'S')");
            assertEquals("CODE_REVIEW_EVENT_RESET_FORBIDDEN", assertThrows(SQLException.class, () -> LocalProjectDataReset.execute(c, true)).getMessage());
            assertEquals(1, count(c, "bda_project")); assertEquals(1, count(c, "bda_analysis_review_event"));
        }
    }

    private long count(Connection c, String table) throws SQLException {
        try (var r = c.createStatement().executeQuery("SELECT COUNT(*) FROM " + table)) { r.next(); return r.getLong(1); }
    }
}

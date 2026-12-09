package com.ibc.bda.database;

import java.sql.*;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TemplateV071MigrationTest {
    @Test void additiveMigrationPreservesBackupEvidenceAndAllowsExplicitNoBackup() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url, "sa", "").target("43").load().migrate();
        try (var c = DriverManager.getConnection(url, "sa", "")) {
            c.createStatement().execute("INSERT INTO users(user_id,password,user_name,email) VALUES('fixture','unused','Fixture','fixture@example.test')");
            c.createStatement().execute("INSERT INTO bda_reset_execution(reset_id,scope,backup_sha256,counts_json,created_by,reason) VALUES('old','FIXTURE','" + "a".repeat(64) + "','{}','fixture','fixture')");
        }
        Flyway.configure().dataSource(url, "sa", "").load().migrate();
        try (var c = DriverManager.getConnection(url, "sa", "")) {
            try (var r = c.createStatement().executeQuery("SELECT backup_sha256,backup_mode FROM bda_reset_execution WHERE reset_id='old'")) {
                r.next(); assertEquals("a".repeat(64), r.getString(1)); assertEquals("BACKUP_REFERENCE", r.getString(2));
            }
            c.createStatement().execute("INSERT INTO bda_reset_execution(reset_id,scope,backup_sha256,counts_json,created_by,reason,backup_mode) VALUES('new','FIXTURE',NULL,'{}','fixture','fixture','NONE_USER_REQUEST')");
            assertThrows(SQLException.class, () -> c.createStatement().execute("INSERT INTO bda_reset_execution(reset_id,scope,backup_sha256,counts_json,created_by,reason,backup_mode) VALUES('bad','FIXTURE','fake','{}','fixture','fixture','NONE_USER_REQUEST')"));
            assertThrows(SQLException.class, () -> c.createStatement().execute("DELETE FROM bda_reset_execution WHERE reset_id='old'"));
            c.createStatement().execute("INSERT INTO bda_storage_object(object_id,content,sha256,byte_size) VALUES('fixture-object',X'00','" + "0".repeat(64) + "',1)");
            c.createStatement().execute("INSERT INTO bda_document_template(template_id,document_type,form_no,effective_date,template_revision,storage_object_id,sha256,file_name,section_count,inspection_json,created_by) VALUES('fixture-template','METHOD_VALIDATION_PROTOCOL','FIXTURE',DATE '2026-04-30',1,'fixture-object','" + "0".repeat(64) + "','fixture.docx',1,'{}','fixture')");
            String insert = "INSERT INTO bda_template_marker_occurrence(occurrence_id,template_id,story_part,xml_anchor,raw_marker,normalized_token,section_key,block_key,semantic_cohort,status) VALUES('%s','fixture-template','word/document.xml','0','$$종$$','종','COVER','BLOCK','LOCATION','%s')";
            c.createStatement().execute(insert.formatted("legacy", "PENDING_FIELD"));
            c.createStatement().execute(insert.formatted("review", "REVIEW_REQUIRED"));
            assertThrows(SQLException.class, () -> c.createStatement().execute(insert.formatted("unknown", "NOT_A_STATE")));
            assertThrows(SQLException.class, () -> c.createStatement().execute(insert.formatted("confirmed-without-binding", "CONFIRMED")));
        }
        assertEquals(0, Flyway.configure().dataSource(url, "sa", "").load().migrate().migrationsExecuted);
    }
}

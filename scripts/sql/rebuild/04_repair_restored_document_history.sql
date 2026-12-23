-- Restore the document history structure expected by the current BDA code.
-- Select the restored database on this connection and confirm its name below.
-- USE bda_rebuild;
-- SET @bda_target_schema = 'bda_rebuild';
-- Each ALTER is committed by MariaDB. This script can be rerun after a partial repair.
SET @bda_repaired_history_schema = NULL;

EXECUTE IMMEDIATE 'BEGIN NOT ATOMIC
    IF @bda_target_schema IS NULL OR DATABASE() IS NULL
       OR BINARY DATABASE() <> BINARY @bda_target_schema THEN
        SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''Set @bda_target_schema to the selected restored database name'';
    END IF;
    IF @@session.foreign_key_checks <> 1 OR @@session.check_constraint_checks <> 1 THEN
        SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''Enable foreign key and check constraint validation before repairing document history'';
    END IF;
    IF (SELECT COUNT(*) FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = ''BASE TABLE'' AND ENGINE = ''InnoDB''
          AND TABLE_NAME IN (''bda_document_review_event'', ''bda_document_approval'',
                             ''bda_document_snapshot'', ''bda_storage_object'')) <> 4 THEN
        SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''The restored database is missing the document review foundation'';
    END IF;

    ALTER TABLE bda_document_review_event
        ADD COLUMN IF NOT EXISTS related_submit_event_id VARCHAR(36) NULL;
    ALTER TABLE bda_document_approval
        ADD COLUMN IF NOT EXISTS output_storage_object_id VARCHAR(36) NULL;

    IF NOT EXISTS (SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ''bda_document_review_event''
                     AND CONSTRAINT_NAME = ''fk_review_related_submit'' AND COLUMN_NAME = ''related_submit_event_id''
                     AND REFERENCED_TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME = ''bda_document_review_event''
                     AND REFERENCED_COLUMN_NAME = ''event_id'') THEN
        ALTER TABLE bda_document_review_event ADD CONSTRAINT fk_review_related_submit
            FOREIGN KEY (related_submit_event_id) REFERENCES bda_document_review_event(event_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ''bda_document_approval''
                     AND CONSTRAINT_NAME = ''fk_approved_docx_object'' AND COLUMN_NAME = ''output_storage_object_id''
                     AND REFERENCED_TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME = ''bda_storage_object''
                     AND REFERENCED_COLUMN_NAME = ''object_id'') THEN
        ALTER TABLE bda_document_approval ADD CONSTRAINT fk_approved_docx_object
            FOREIGN KEY (output_storage_object_id) REFERENCES bda_storage_object(object_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ''bda_document_approval''
                     AND INDEX_NAME = ''uq_approved_docx_object''
                   GROUP BY INDEX_NAME HAVING COUNT(*) = 1 AND MAX(NON_UNIQUE) = 0
                     AND MAX(COLUMN_NAME) = ''output_storage_object_id'') THEN
        ALTER TABLE bda_document_approval ADD CONSTRAINT uq_approved_docx_object
            UNIQUE (output_storage_object_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.CHECK_CONSTRAINTS
                   WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = ''bda_document_review_event''
                     AND CONSTRAINT_NAME = ''ck_review_event_action''
                     AND LOCATE(''WHEN ''''WITHDRAW'''' THEN 1'', UPPER(CHECK_CLAUSE)) > 0) THEN
        ALTER TABLE bda_document_review_event
            DROP CONSTRAINT IF EXISTS ck_review_event_action,
            ADD CONSTRAINT ck_review_event_action CHECK (
                CASE action WHEN ''SUBMIT'' THEN 1 WHEN ''REJECT'' THEN 1 WHEN ''APPROVE'' THEN 1
                            WHEN ''SUPERSEDE'' THEN 1 WHEN ''WITHDRAW'' THEN 1 ELSE 0 END = 1
            );
    END IF;

    SET @bda_repaired_history_schema = DATABASE();
END';

-- MariaDB creates triggers outside the compound statement. Each step checks that the repair reached the correct database.
EXECUTE IMMEDIATE IF(BINARY DATABASE() = BINARY @bda_repaired_history_schema,
    'CREATE TRIGGER IF NOT EXISTS review_bda_document_snapshot_update
     BEFORE UPDATE ON bda_document_snapshot FOR EACH ROW
     BEGIN
         IF EXISTS (SELECT 1 FROM bda_document_review_event
                    WHERE action = ''SUBMIT'' AND snapshot_id = OLD.snapshot_id) THEN
             SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''SUBMITTED_SNAPSHOT_IMMUTABLE'';
         END IF;
     END',
    'DO 0');

EXECUTE IMMEDIATE IF(BINARY DATABASE() = BINARY @bda_repaired_history_schema,
    'CREATE TRIGGER IF NOT EXISTS review_bda_storage_object_update
     BEFORE UPDATE ON bda_storage_object FOR EACH ROW
     BEGIN
         IF EXISTS (SELECT 1 FROM bda_document_approval WHERE output_storage_object_id = OLD.object_id) THEN
             SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''APPROVED_DOCX_IMMUTABLE'';
         END IF;
     END',
    'DO 0');

SELECT DATABASE() AS restored_database,
       (SELECT COUNT(*) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND ((TABLE_NAME = 'bda_document_review_event' AND COLUMN_NAME = 'related_submit_event_id')
            OR (TABLE_NAME = 'bda_document_approval' AND COLUMN_NAME = 'output_storage_object_id'))) AS document_history_columns,
       (SELECT COUNT(*) FROM information_schema.TRIGGERS
        WHERE TRIGGER_SCHEMA = DATABASE() AND EVENT_MANIPULATION = 'UPDATE'
          AND TRIGGER_NAME IN ('review_bda_document_snapshot_update', 'review_bda_storage_object_update')) AS history_update_guards
WHERE BINARY DATABASE() = BINARY @bda_repaired_history_schema;

SET @bda_repaired_history_schema = NULL;

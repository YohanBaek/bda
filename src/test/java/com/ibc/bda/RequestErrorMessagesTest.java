package com.ibc.bda;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;import com.ibc.bda.common.RequestErrorMessages;import org.springframework.dao.*;
class RequestErrorMessagesTest {
 @Test void databaseDetailsAreNeverSentToTheBrowser(){String secret="jdbc:private password=secret SQL statement users";for(DataAccessException e:new DataAccessException[]{new DuplicateKeyException(secret),new DataIntegrityViolationException(secret),new DataAccessResourceFailureException(secret),new ConcurrencyFailureException(secret),new InvalidDataAccessResourceUsageException(secret)}){var error=RequestErrorMessages.database(e);assertFalse(error.message().contains("secret"));assertFalse(error.message().contains("users"));}}
 @Test void databaseAvailabilityAndConflictsHaveDifferentStatuses(){assertEquals(503,RequestErrorMessages.database(new DataAccessResourceFailureException("synthetic")).status());assertEquals(409,RequestErrorMessages.database(new DuplicateKeyException("synthetic")).status());assertEquals(409,RequestErrorMessages.database(new DataIntegrityViolationException("synthetic")).status());assertEquals(500,RequestErrorMessages.database(new InvalidDataAccessResourceUsageException("synthetic")).status());}
 @Test void missingReviewHistoryColumnsReturnASafeSchemaMessage() {
  for (String column : java.util.List.of("related_submit_event_id", "a.output_storage_object_id")) {
   var cause = new java.sql.SQLException("Unknown column '" + column + "' in 'field list'", "42S22", 1054);
   var error = RequestErrorMessages.database(new InvalidDataAccessResourceUsageException("synthetic query", cause));
   assertEquals(500, error.status());
   assertEquals("DOCUMENT_HISTORY_SCHEMA_MISMATCH", error.code());
   assertFalse(error.message().contains(column));
   assertTrue(error.message().contains("복원한 DB"));
  }
  var unrelated = new java.sql.SQLException("Unknown column 'unrelated' in 'field list'", "42S22", 1054);
  assertEquals("SAVE_FAILED", RequestErrorMessages.database(
          new InvalidDataAccessResourceUsageException("synthetic query", unrelated)).code());
 }
 @Test void technicalPrefixesAreNotShownAsProductInstructions(){assertEquals("입력값을 확인하세요.",RequestErrorMessages.human("ROW_REVISION_CONFLICT: 입력값을 확인하세요."));assertFalse(RequestErrorMessages.human(null).isBlank());}
}

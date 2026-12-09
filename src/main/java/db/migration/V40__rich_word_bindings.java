package db.migration;

import java.sql.*;import java.util.*;import org.flywaydb.core.api.migration.*;

/** Pins new Word rich slots without rebuilding old working copies or importing any templates. */
public class V40__rich_word_bindings extends BaseJavaMigration {
 @Override public void migrate(Context context)throws Exception {
  Connection c=context.getConnection();boolean h2=c.getMetaData().getDatabaseProductName().equals("H2");
  sql(c,"ALTER TABLE bda_word_program_map ADD COLUMN field_definition_id VARCHAR(36) NULL");
  sql(c,"ALTER TABLE bda_word_program_map ADD COLUMN catalog_revision_id VARCHAR(36) NULL");
  sql(c,"ALTER TABLE bda_word_program_map ADD CONSTRAINT ck_word_field_identity CHECK((field_definition_id IS NULL AND catalog_revision_id IS NULL) OR (field_definition_id IS NOT NULL AND catalog_revision_id IS NOT NULL))");
  sql(c,"ALTER TABLE bda_word_program_map ADD CONSTRAINT fk_word_field_catalog FOREIGN KEY(catalog_revision_id,field_definition_id,field_key) REFERENCES bda_field_catalog_entry(catalog_revision_id,field_definition_id,field_key)");
  sql(c,"ALTER TABLE bda_word_program_map ADD CONSTRAINT ck_word_rich_identity CHECK(CASE WHEN format_code='RICH_TEXT_BLOCK' THEN CASE WHEN field_definition_id IS NOT NULL AND catalog_revision_id IS NOT NULL AND field_key IS NOT NULL AND rule_id IS NULL THEN 1 ELSE 0 END ELSE 1 END=1)");
  for(String action:List.of("UPDATE","DELETE"))sql(c,h2?
   "CREATE TRIGGER word_compile_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON bda_word_program_compile FOR EACH ROW CALL 'db.migration.V37__stable_field_catalog$CatalogGuard'":
   "CREATE TRIGGER word_compile_"+action.toLowerCase(Locale.ROOT)+" BEFORE "+action+" ON bda_word_program_compile FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Compiled Word records are immutable'");
 }
 private static void sql(Connection c,String sql)throws SQLException{try(var s=c.createStatement()){s.execute(sql);}}
}

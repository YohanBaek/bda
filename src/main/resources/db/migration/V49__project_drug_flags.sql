-- Consultation items 1, 4, 5 (user decisions 2026-12-11): three project flags in one migration.
-- NULL means "not entered". Existing projects keep NULL; no existing data is changed.
-- An unset new-drug flag is treated as a new drug by NewDrugTransferPolicy (external AI and lookups blocked).
ALTER TABLE bda_project ADD COLUMN new_drug_state VARCHAR(3) NULL;
ALTER TABLE bda_project ADD COLUMN single_formulation_state VARCHAR(3) NULL;
ALTER TABLE bda_project ADD COLUMN concomitant_drug_state VARCHAR(3) NULL;
ALTER TABLE bda_project ADD CONSTRAINT ck_project_new_drug_state CHECK(new_drug_state IS NULL OR new_drug_state IN ('YES','NO'));
ALTER TABLE bda_project ADD CONSTRAINT ck_project_single_formulation_state CHECK(single_formulation_state IS NULL OR single_formulation_state IN ('YES','NO'));
ALTER TABLE bda_project ADD CONSTRAINT ck_project_concomitant_drug_state CHECK(concomitant_drug_state IS NULL OR concomitant_drug_state IN ('YES','NO'));

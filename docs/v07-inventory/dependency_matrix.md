# Actual dependency inventory

Read-only metadata and static source references; not an approval to remove objects.

## bda.ba_ai_crm_mappings

Rows: 58. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V6__crm_ai_import.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiCrmImportTest.java`

## bda.ba_ai_generation_tests

Rows: 0. Decision: KEEP_PRESERVE.

- FK: ba_ai_generation_tests.service_id → ba_ai_models.service_id
- FK: ba_ai_generation_tests.model_id → ba_ai_models.model_id
- FK: ba_ai_generation_tests.job_id → ba_ai_sync_jobs.job_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.ba_ai_import_runs

Rows: 1. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V6__crm_ai_import.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiCrmImportTest.java`

## bda.ba_ai_model_policies

Rows: 1. Decision: KEEP_PRESERVE.

- FK: ba_ai_model_policies.service_id → ba_ai_models.service_id
- FK: ba_ai_model_policies.model_id → ba_ai_models.model_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V6__crm_ai_import.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.ba_ai_models

Rows: 51. Decision: KEEP_PRESERVE.

- FK: ba_ai_models.service_id → ba_ai_services.service_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V6__crm_ai_import.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiCrmImportTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.ba_ai_service_job_locks

Rows: 9. Decision: KEEP_PRESERVE.

- FK: ba_ai_service_job_locks.service_id → ba_ai_services.service_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.ba_ai_services

Rows: 9. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiCrmImportTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.ba_ai_sync_jobs

Rows: 3. Decision: KEEP_PRESERVE.

- FK: ba_ai_sync_jobs.service_id → ba_ai_models.service_id
- FK: ba_ai_sync_jobs.model_id → ba_ai_models.model_id
- FK: ba_ai_sync_jobs.service_id → ba_ai_services.service_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.ba_audit_events

Rows: 88. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\AutomationAudit.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\TemplateCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\InvitationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V10__organization_delete_permission.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V12__delegated_document_menu_access.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.bda_audit_change

Rows: 42. Decision: RECONCILE_PRESERVE.

- FK: bda_audit_change.event_id → ba_audit_events.event_id
- FK: bda_audit_change.template_id → bda_document_template.template_id
- FK: bda_audit_change.field_key → bda_field_definition.field_key
- FK: bda_audit_change.study_id → bda_study.study_id
- FK: bda_audit_change.document_id → bda_study_document.document_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\AutomationAudit.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_audit_document_impact

Rows: 7. Decision: RECONCILE_PRESERVE.

- FK: bda_audit_document_impact.change_id → bda_audit_change.change_id
- FK: bda_audit_document_impact.document_id → bda_study_document.document_id
- FK: bda_audit_document_impact.section_id → bda_template_section.section_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\AutomationAudit.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_audit_impact

Rows: 16. Decision: RECONCILE_PRESERVE.

- FK: bda_audit_impact.change_id → bda_audit_change.change_id
- FK: bda_audit_impact.field_key → bda_field_definition.field_key
- FK: bda_audit_impact.block_id → bda_template_block.block_id
- FK: bda_audit_impact.section_id → bda_template_section.section_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\AutomationAudit.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_binding_status

Rows: 2. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`

## bda.bda_block_content_policy

Rows: 5. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V13__block_content_policy.sql`

## bda.bda_document_snapshot

Rows: 2. Decision: RECONCILE_PRESERVE.

- FK: bda_document_snapshot.document_id → bda_study_document.document_id
- FK: bda_document_snapshot.created_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_document_status

Rows: 5. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`

## bda.bda_document_template

Rows: 4. Decision: RECONCILE_PRESERVE.

- FK: bda_document_template.document_type → bda_document_type.code
- FK: bda_document_template.storage_object_id → bda_storage_object.object_id
- FK: bda_document_template.status → bda_template_status.code
- FK: bda_document_template.created_by → users.user_id
- FK: bda_document_template.approved_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentAutomationSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\ReferenceMappingImportMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\TemplateCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_document_type

Rows: 4. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_field_definition

Rows: 119. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`

## bda.bda_field_dependency

Rows: 2. Decision: RECONCILE_PRESERVE.

- FK: bda_field_dependency.template_id → bda_document_template.template_id
- FK: bda_field_dependency.source_field_key → bda_field_definition.field_key
- FK: bda_field_dependency.derived_field_key → bda_field_definition.field_key
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_field_value_state

Rows: 3. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`

## bda.bda_mapping_batch

Rows: 1. Decision: RECONCILE_PRESERVE.

- FK: bda_mapping_batch.template_id → bda_document_template.template_id
- FK: bda_mapping_batch.created_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`

## bda.bda_mapping_evidence

Rows: 308. Decision: RECONCILE_PRESERVE.

- FK: bda_mapping_evidence.batch_id → bda_mapping_batch.batch_id
- FK: bda_mapping_evidence.source_id → bda_mapping_source.source_id
- FK: bda_mapping_evidence.binding_id → bda_template_binding.binding_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`

## bda.bda_mapping_snapshot

Rows: 1. Decision: RECONCILE_PRESERVE.

- FK: bda_mapping_snapshot.template_id → bda_document_template.template_id
- FK: bda_mapping_snapshot.storage_object_id → bda_storage_object.object_id
- FK: bda_mapping_snapshot.created_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_mapping_source

Rows: 8. Decision: RECONCILE_PRESERVE.

- FK: bda_mapping_source.template_id → bda_document_template.template_id
- FK: bda_mapping_source.storage_object_id → bda_storage_object.object_id
- FK: bda_mapping_source.created_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`

## bda.bda_organization

Rows: 1. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V9__organization_type_codes.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_sample_collection_timepoint

Rows: 0. Decision: RECONCILE_PRESERVE.

- FK: bda_sample_collection_timepoint.study_id → bda_study.study_id
- FK: bda_sample_collection_timepoint.time_unit_code → bda_unit.unit_code
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_sample_logistics

Rows: 0. Decision: RECONCILE_PRESERVE.

- FK: bda_sample_logistics.study_id → bda_study.study_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_section_data_state

Rows: 7. Decision: RECONCILE_PRESERVE.

- FK: bda_section_data_state.state → bda_section_data_status.code
- FK: bda_section_data_state.document_id → bda_study_document.document_id
- FK: bda_section_data_state.section_id → bda_template_section.section_id
- FK: bda_section_data_state.confirmed_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_section_data_status

Rows: 4. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`

## bda.bda_storage_object

Rows: 12. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentAutomationSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\ReferenceMappingImportMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\TemplateCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_study

Rows: 1. Decision: RECONCILE_PRESERVE.

- FK: bda_study.status → bda_study_status.code
- FK: bda_study.created_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_study_clinical

Rows: 1. Decision: RECONCILE_PRESERVE.

- FK: bda_study_clinical.study_id → bda_study.study_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_study_document

Rows: 2. Decision: RECONCILE_PRESERVE.

- FK: bda_study_document.status → bda_document_status.code
- FK: bda_study_document.template_id → bda_document_template.template_id
- FK: bda_study_document.document_type → bda_document_type.code
- FK: bda_study_document.study_id → bda_study.study_id
- FK: bda_study_document.previous_document_id → bda_study_document.document_id
- FK: bda_study_document.created_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_study_field

Rows: 0. Decision: RECONCILE_PRESERVE.

- FK: bda_study_field.field_key → bda_field_definition.field_key
- FK: bda_study_field.value_state → bda_field_value_state.code
- FK: bda_study_field.document_id → bda_study_document.document_id
- FK: bda_study_field.unit_code → bda_unit.unit_code
- FK: bda_study_field.entered_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_study_members

Rows: 4. Decision: RECONCILE_PRESERVE.

- FK: bda_study_members.study_id → bda_study.study_id
- FK: bda_study_members.user_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_study_organization

Rows: 2. Decision: RECONCILE_PRESERVE.

- FK: bda_study_organization.organization_id → bda_organization.organization_id
- FK: bda_study_organization.study_id → bda_study.study_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_study_status

Rows: 3. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`

## bda.bda_study_user

Rows: 3. Decision: RECONCILE_PRESERVE.

- FK: bda_study_user.study_id → bda_study.study_id
- FK: bda_study_user.user_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`

## bda.bda_template_asset

Rows: 24. Decision: RECONCILE_PRESERVE.

- FK: bda_template_asset.template_id → bda_document_template.template_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\TemplateCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_template_binding

Rows: 166. Decision: RECONCILE_PRESERVE.

- FK: bda_template_binding.status → bda_binding_status.code
- FK: bda_template_binding.template_id → bda_document_template.template_id
- FK: bda_template_binding.field_key → bda_field_definition.field_key
- FK: bda_template_binding.block_id → bda_template_block.block_id
- FK: bda_template_binding.section_id → bda_template_section.section_id
- FK: bda_template_binding.confirmed_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_template_block

Rows: 460. Decision: RECONCILE_PRESERVE.

- FK: bda_template_block.content_policy → bda_block_content_policy.code
- FK: bda_template_block.parent_block_id → bda_template_block.block_id
- FK: bda_template_block.section_id → bda_template_section.section_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V13__block_content_policy.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_template_release_test

Rows: 0. Decision: RECONCILE_PRESERVE.

- FK: bda_template_release_test.template_id → bda_document_template.template_id
- FK: bda_template_release_test.evidence_object_id → bda_storage_object.object_id
- FK: bda_template_release_test.verified_by → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_template_section

Rows: 85. Decision: RECONCILE_PRESERVE.

- FK: bda_template_section.review_state → bda_binding_status.code
- FK: bda_template_section.template_id → bda_document_template.template_id
- FK: bda_template_section.parent_id → bda_template_section.section_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_template_section_field

Rows: 204. Decision: RECONCILE_PRESERVE.

- FK: bda_template_section_field.field_key → bda_field_definition.field_key
- FK: bda_template_section_field.block_id → bda_template_block.block_id
- FK: bda_template_section_field.section_id → bda_template_section.section_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\OutlineCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`

## bda.bda_template_status

Rows: 4. Decision: RECONCILE_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`

## bda.bda_unit

Rows: 3. Decision: RECONCILE_PRESERVE.

- FK: bda_unit.common_code_id → system_codes.code_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\FieldImpactService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`

## bda.flyway_schema_history

Rows: 9. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\AiCrmImportMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\AiExistingSchemaVerifier.java`

## bda.management_lock

Rows: 1. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiCrmImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\ai\AiManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\InvitationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\ManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`

## bda.signature_state_types

Rows: 3. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`

## bda.system_access_logs

Rows: 722. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\config\AccessRecording.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\config\AccountSecurity.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\ManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V2__ustv_management_features.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.system_action_types

Rows: 5. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`

## bda.system_codes

Rows: 7. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\MappingSnapshotCatalog.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\ManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.system_menus

Rows: 12. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\config\AccessRecording.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentAutomationSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\ManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V12__delegated_document_menu_access.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V2__ustv_management_features.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V3__user_invitations_and_roles.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.system_notices

Rows: 1. Decision: KEEP_PRESERVE.

- FK: system_notices.author_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\ManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V2__ustv_management_features.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.system_role_types

Rows: 4. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V3__user_invitations_and_roles.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.user_invitations

Rows: 1. Decision: KEEP_PRESERVE.

- FK: user_invitations.user_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\InvitationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V3__user_invitations_and_roles.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V4__password_reset_purpose.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.user_menu_action_permissions

Rows: 28. Decision: KEEP_PRESERVE.

- FK: user_menu_action_permissions.action_code → system_action_types.action_code
- FK: user_menu_action_permissions.menu_id → system_menus.menu_id
- FK: user_menu_action_permissions.user_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentAutomationSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\ReferenceMappingImportMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V10__organization_delete_permission.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V2__ustv_management_features.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.user_signature_versions

Rows: 1. Decision: KEEP_PRESERVE.

- FK: user_signature_versions.state → signature_state_types.state
- FK: user_signature_versions.user_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\signature\SignatureService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.user_system_roles

Rows: 2. Decision: KEEP_PRESERVE.

- FK: user_system_roles.role_code → system_role_types.role_code
- FK: user_system_roles.user_id → users.user_id
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\config\AccountSecurity.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentAutomationSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\ReferenceMappingImportMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\AutomationAudit.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V10__organization_delete_permission.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V2__ustv_management_features.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V3__user_invitations_and_roles.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`

## bda.users

Rows: 2. Decision: KEEP_PRESERVE.

- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\common\controller\AdminController.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\common\UiIcons.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\config\AccountSecurity.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DatabaseSetup.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentAutomationSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\DocumentSetupMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\database\ReferenceMappingImportMain.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentAutomationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\DocumentService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\document\ReferenceMappingImporter.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\FoundationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\InvitationService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\foundation\ManagementService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\java\com\ibc\bda\signature\SignatureService.java`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V10__organization_delete_permission.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V11__mapping_source_evidence.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V1__operating_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V2__ustv_management_features.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V3__user_invitations_and_roles.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V5__ai_service_management.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V7__document_foundation.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\db\migration\V8__outline_block_mapping.sql`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\admin\permissions.html`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\admin\resource-form.html`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\admin\resource-list.html`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\admin\users.html`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\fragments\icons.html`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\fragments\invitation.html`
- Static reference: `D:\WORKSPACE\bda\src\main\resources\templates\fragments\layout.html`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\AiManagementTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentAutomationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\DocumentFoundationTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\OrganizationTypeTest.java`
- Static reference: `D:\WORKSPACE\bda\src\test\java\com\ibc\bda\ScaffoldApplicationTest.java`


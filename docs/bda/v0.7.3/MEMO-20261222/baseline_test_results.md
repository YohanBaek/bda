# BDA MVP 메모 반영 사전 점검

확인 완료 8건 · 차이 2건 · 착수 차단 1건 · 기준선 시험 미실행 1건

## Git 기준선

브랜치는 `claude/bda-w00`이며 마지막 커밋은 `4a370dc0b1185bf4f4044aa108e6f82e18ab7a66`(2026-12-14 10:41:22 KST)이다. 점검 전 작업 트리에는 추적 파일 수정 90개와 미추적 파일 221개가 있었다. 디렉터리를 접는 기본 `git status`의 169개 항목을 펼치면 총 311개 파일이다.

V52~V59 마이그레이션 8개가 모두 미추적 상태다. 지시서 §3.1의 착수 중단 조건에 해당한다. 전체 목록은 아래에 기록했다. 이 보고서 작성 전 상태이며, 기준선 확정 후 동일 상태에서 기준선 시험을 실행해야 한다. [첨부 개발지시서 §3](<D:/00. DCT-DTx/0-0. BDA 시스템/BDA_MVP_메모반영_1차2차_Codex_개발지시서_20261222.md:75>)

## 자료 확인

| 자료 | SHA-256 | 확인 결과 |
| --- | --- | --- |
| Word 메모 원본 | `012001746814db1a2a237a30ddc31edeb4ab4ad63fad76eb914b4936eee6f88e` | 지시서와 일치. Word 메모 97건과 본문 메모 참조 97건을 확인했다. 지시서에 직접 나타나는 Word 메모 ID 79개는 모두 원본에 있다. 본문에 `$$` 표식이 없다. |
| v1.0 표준물질구분수정 DOCX | `cae6cd00080583925587e6a29d154a17d6be09eb4014334f868dd72209e36d29` | 지시서와 일치. 개정 양식의 출발본이다. |
| v0.7.3 통합 명세 | `9c8e9ed78b9b8ef4493a83f27197971c52049921bed4b5df549413c18f51441d` | 점검 시점 해시를 기록했다. |

## 설계와 소스 대조

| 항목 | 확인 결과 |
| --- | --- |
| 조건문 | `분석구분`의 `FULL`·`PARTIAL` 값과 `if`·`elseif`·`endif`를 지원한다. [TemplateConditionSyntax.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/TemplateConditionSyntax.java:10) |
| 표 경계 | 열린 조건이 표를 가로지르면 오류로 처리한다. [TemplateConditionalProgram.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/TemplateConditionalProgram.java:49) |
| 병용약물 | `concomitantSections`는 정의와 단위 시험에만 등장한다. [ProjectConditions.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/ProjectConditions.java:29) |
| 자재 종류 | `STANDARD`, `REAGENT`, `EQUIPMENT`를 등록할 수 있다. [ResourceCatalog.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/ResourceCatalog.java:17) |
| 생체매질 스냅샷 | 신규 과제 개정에 매질 코드의 `item_key`가 포함된다. 과거 과제 개정에서 키가 누락됐을 때 새 문서 입력 기준을 캡처하는 로직은 분석 구분만 보완한다. D1에는 과거 스냅샷을 수정하지 않고 새 입력 기준에서 누락된 매질 키를 보완하는 처리가 필요하다. [ProjectRegistry.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/ProjectRegistry.java:61) |

## 착수 후 반영할 차이

- 현재 P1은 5.3 생체시료를 제외하고 6장 기기까지 포함한다. 지시서 §3.4의 제외 범위를 코드 기준으로 확인했다. A3에서는 현재 P1의 기기 범위를 유지하며 P2 범위를 추가한다. [TemplateV071Inventory.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/TemplateV071Inventory.java:180) · [DocxMarkerInventory.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/DocxMarkerInventory.java:29)
- 현재 MVP는 검토 중에도 새 작업본을 수정하고 재제출할 수 있다. 제출 당시 입력 기준은 고정된다. 지시서 §1.9는 기존 편집 정책 재사용을 지정하고, T2-16은 검토 중인 문서에서 새 값을 잠그도록 지정한다. 2차 착수 전에 새 항목에도 현재 재제출 정책을 적용할지, 새 항목만 검토 중에 잠글지 확정해야 한다. [DocumentApprovalPolicy.java](D:/WORKSPACE/bda/src/main/java/com/ibc/bda/document/DocumentApprovalPolicy.java:35) · [첨부 개발지시서 T2-16](<D:/00. DCT-DTx/0-0. BDA 시스템/BDA_MVP_메모반영_1차2차_Codex_개발지시서_20261222.md:477>)

## 기준선 시험과 양식 개정

- 기준선 시험 상태는 `NOT_RUN`이다. 코드와 마이그레이션의 Git 기준선이 확정되면 실행한다. 이전 작업의 시험 결과는 이번 기준선 결과에 포함하지 않았다.
- 시험 코드상 `BDA_TEST_TEMPLATE`은 저장소의 v0.7 기준 양식, `BDA_TEST_STANDARD_TEMPLATE`은 v1.0 표준물질구분수정 양식, `BDA_TEST_UPLOAD_TEMPLATE`은 v0.9 한글별칭 양식을 사용한다.
- 양식 개정은 확인한 v1.0 출발본에서 시작한다. 1차 기능과 함께 v1.1 개정 초안을 만들고, 1차 결과 확인 후 2차 기능과 함께 v1.2 개정 초안을 만든다. 각 개정에서 추가한 표식과 수정한 문구를 Word 메모에 연결하고 서명 페이지, 목차, 표의 형식을 확인한다.
- 이번 점검에서 만든 파일은 이 보고서 1개다. 개발, 양식 개정, 운영 DB 접속 및 적용은 시작하지 않았다.

## 점검 전 미커밋 파일 목록

`git status --porcelain=v1 --untracked-files=all` 결과다. `M`은 추적 파일 수정, `??`는 미추적 파일이다.

```text
 M src/main/java/com/ibc/bda/common/controller/DocumentController.java
 M src/main/java/com/ibc/bda/common/controller/DocumentResourceController.java
 M src/main/java/com/ibc/bda/common/controller/DocumentWritingController.java
 M src/main/java/com/ibc/bda/common/controller/HomeController.java
 M src/main/java/com/ibc/bda/common/controller/MvWorkspaceController.java
 M src/main/java/com/ibc/bda/common/controller/PageAdvice.java
 M src/main/java/com/ibc/bda/common/controller/ProjectRegistryController.java
 M src/main/java/com/ibc/bda/common/controller/StudyCollectionController.java
 M src/main/java/com/ibc/bda/common/controller/TemplateMappingReviewController.java
 M src/main/java/com/ibc/bda/config/SecurityConfig.java
 M src/main/java/com/ibc/bda/document/AnalysisCodeAssignmentService.java
 M src/main/java/com/ibc/bda/document/AnalysisCodeManagementService.java
 M src/main/java/com/ibc/bda/document/AnalysisUnitService.java
 M src/main/java/com/ibc/bda/document/DocumentApprovalPolicy.java
 M src/main/java/com/ibc/bda/document/DocumentApprovalService.java
 M src/main/java/com/ibc/bda/document/DocumentAutomationService.java
 M src/main/java/com/ibc/bda/document/DocumentResources.java
 M src/main/java/com/ibc/bda/document/DocumentService.java
 M src/main/java/com/ibc/bda/document/DocumentUi.java
 M src/main/java/com/ibc/bda/document/DocumentWritingService.java
 M src/main/java/com/ibc/bda/document/DocxInspector.java
 M src/main/java/com/ibc/bda/document/FieldImpactService.java
 M src/main/java/com/ibc/bda/document/FrozenWordValues.java
 M src/main/java/com/ibc/bda/document/MappingSnapshotCatalog.java
 M src/main/java/com/ibc/bda/document/ProjectConditions.java
 M src/main/java/com/ibc/bda/document/ProjectOperations.java
 M src/main/java/com/ibc/bda/document/ProjectRegistry.java
 M src/main/java/com/ibc/bda/document/ProjectStartService.java
 M src/main/java/com/ibc/bda/document/ResourceCatalog.java
 M src/main/java/com/ibc/bda/document/ResourceData.java
 M src/main/java/com/ibc/bda/document/RichDocumentTextService.java
 M src/main/java/com/ibc/bda/document/StableFieldCatalog.java
 M src/main/java/com/ibc/bda/document/StudyCollections.java
 M src/main/java/com/ibc/bda/document/TemplateCatalog.java
 M src/main/java/com/ibc/bda/document/TemplateMappingReviewService.java
 M src/main/java/com/ibc/bda/document/TemplateMarkerSyntax.java
 M src/main/java/com/ibc/bda/document/TemplateReviewMessages.java
 M src/main/java/com/ibc/bda/document/TemplateV071Inventory.java
 M src/main/java/com/ibc/bda/document/TemplateV071SdtCompiler.java
 M src/main/java/com/ibc/bda/document/TemplateV071Service.java
 M src/main/java/com/ibc/bda/document/TemplateV071WordRenderer.java
 M src/main/java/com/ibc/bda/document/WordProgramEngine.java
 M src/main/resources/static/css/document-write.css
 M src/main/resources/static/css/documents.css
 M src/main/resources/static/css/template-review.css
 M src/main/resources/static/js/common-errors.js
 M src/main/resources/static/js/document-inline.js
 M src/main/resources/static/js/document-write.js
 M src/main/resources/static/js/project-operations.js
 M src/main/resources/static/js/project-registry.js
 M src/main/resources/static/js/study-collections.js
 M src/main/resources/static/js/template-review.js
 M src/main/resources/templates/documents/document-level-edit.html
 M src/main/resources/templates/documents/document-resource-edit.html
 M src/main/resources/templates/documents/document-resources.html
 M src/main/resources/templates/documents/document.html
 M src/main/resources/templates/documents/guide.html
 M src/main/resources/templates/documents/outline.html
 M src/main/resources/templates/documents/project17.html
 M src/main/resources/templates/documents/resource-edit.html
 M src/main/resources/templates/documents/resource-fields.html
 M src/main/resources/templates/documents/resource-list.html
 M src/main/resources/templates/documents/resource-lot-edit.html
 M src/main/resources/templates/documents/resource-lots.html
 M src/main/resources/templates/documents/rich-text.html
 M src/main/resources/templates/documents/studies.html
 M src/main/resources/templates/documents/study-collections.html
 M src/main/resources/templates/documents/study.html
 M src/main/resources/templates/documents/template-review.html
 M src/main/resources/templates/documents/templates.html
 M src/main/resources/templates/documents/write.html
 M src/main/resources/templates/fragments/layout.html
 M src/main/resources/templates/home.html
 M src/test/java/com/ibc/bda/DocumentApprovalTest.java
 M src/test/java/com/ibc/bda/DocumentFoundationTest.java
 M src/test/java/com/ibc/bda/DocumentResourceTest.java
 M src/test/java/com/ibc/bda/MvWorkspaceTest.java
 M src/test/java/com/ibc/bda/ProjectRegistryTest.java
 M src/test/java/com/ibc/bda/ProjectStartFlowTest.java
 M src/test/java/com/ibc/bda/RichDocumentTextTest.java
 M src/test/java/com/ibc/bda/StableFieldCatalogTest.java
 M src/test/java/com/ibc/bda/StudyCollectionTest.java
 M src/test/java/com/ibc/bda/TemplateG3RenderTest.java
 M src/test/java/com/ibc/bda/TemplateMappingReviewServiceTest.java
 M src/test/java/com/ibc/bda/TemplateV071ServiceTest.java
 M src/test/java/com/ibc/bda/document/ResourceDataTest.java
 M src/test/java/com/ibc/bda/document/TemplateV071InventoryTest.java
 M src/test/js/document-inline.test.cjs
 M src/test/js/document-write.test.cjs
 M src/test/js/study-collections.test.cjs
?? .claude/settings.json
?? ".temp-bda - BdaA-args-1797901835720.txt"
?? "bda - BdaApplication.launch"
?? docs/bda/status/BDA_진행현황_및_남은개발.md
?? docs/bda/status/codex/BDA_최종_통합정의서_20261214.md
?? docs/bda/status/codex/DASHBOARD_IMPLEMENTATION_20261216.md
?? docs/bda/status/codex/EQUIPMENT_COLLECTION_FIX_20261214.md
?? docs/bda/status/codex/MAPPING_SELECTION_표시수정_20261214.md
?? docs/bda/status/codex/PREVIEW_SCHEDULE_DATE_FIX_20261215.md
?? docs/bda/status/codex/PROJECT_DOCUMENT_TABS_VERSION_HISTORY_20261215.md
?? docs/bda/status/codex/PROJECT_REGISTRATION_DOCUMENT_UIUX_20261215.md
?? docs/bda/status/codex/RESOURCE_ENTRY_UIUX_20261214.md
?? docs/bda/status/codex/RESOURCE_PICKER_NAVIGATION_FIX_20261217.md
?? docs/bda/status/codex/RESOURCE_WORKSPACE_IFRAME_FIX_20261217.md
?? docs/bda/status/codex/STANDARD_MATERIAL_CLASSIFICATION_LABELS_20261221.md
?? docs/bda/status/codex/TEMPLATE_CONDITIONS_AND_PROJECT_BASICS_20261215.md
?? docs/bda/status/codex/TEMPLATE_DEFINED_MARKERS_PROGRESS_20261216.md
?? docs/bda/status/codex/TEMPLATE_MARKER_GROUPS_TEMPERATURE_20261215.md
?? docs/bda/status/codex/TEMPLATE_REGISTRATION_EFFECTIVE_DATE_FIX_20261216.md
?? docs/bda/status/codex/TEMPLATE_SIGNATURE_PAGE_FIX_20261217.md
?? docs/bda/status/codex/UIUX_P1_development_validation.json
?? docs/bda/status/codex/UIUX_P1_java_initial_results.json
?? docs/bda/status/codex/UIUX_P1_java_retry_results.json
?? docs/bda/status/codex/UIUX_P1_개발결과_20261214.md
?? docs/bda/status/codex/V073_검토_매핑_성능_개발결과_20261214.md
?? docs/bda/status/codex/WRITING_SAVE_UNIT_CODE_FIX_20261217.md
?? docs/bda/status/codex/_schema_build/AnalysisDivisionMetadata.java
?? docs/bda/status/codex/_schema_build/LiveSchemaRead.java
?? docs/bda/status/codex/_schema_build/SchemaDoc.java
?? docs/bda/status/codex/_schema_build/auto_apply.args
?? docs/bda/status/codex/_schema_build/auto_benchmark.args
?? docs/bda/status/codex/_schema_build/auto_mapping.args
?? docs/bda/status/codex/_schema_build/build_final.py
?? docs/bda/status/codex/_schema_build/classes/LiveSchemaRead.class
?? docs/bda/status/codex/_schema_build/classes/SchemaDoc$Trace.class
?? docs/bda/status/codex/_schema_build/classes/SchemaDoc.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/database/AnalysisDivisionMetadata.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/AnalysisCodeSqlGuard.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/DocumentApprovalSqlGuard.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/MvrCheckpointSqlGuard.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/PlanEvidenceSqlGuard.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/Project17SqlGuard.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/ResolutionEventSqlGuard.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/StableFieldIdentity.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/TemplateSourceRules$Link.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/TemplateSourceRules$Rule.class
?? docs/bda/status/codex/_schema_build/classes/com/ibc/bda/document/TemplateSourceRules.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V15__unit_codes_to_analysis_catalog.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V20__code_reference_guards.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V24__mvr_checkpoint_immutability.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V26__resolution_event_immutability.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V28__plan_evidence_immutability.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V30__report_result_immutability.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V32__project_registry_guards.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V35__remove_unwired_empty_legacy_tables.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V36__active_document_identity.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V37__stable_field_catalog$AliasGuard.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V37__stable_field_catalog$CatalogGuard.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V37__stable_field_catalog$Columns.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V37__stable_field_catalog$IdentityGuard.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V37__stable_field_catalog.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V38__user_employment_codes.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V39__document_text_foundation.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V40__rich_word_bindings.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V41__limited_collection_tables.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V42__project_code_label_fields.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V44__template_v071_inventory_contract.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V46__canonical_occurrence_state_constraints.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V47__template_mapping_review_metadata.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V48__template_source_rules$NewField.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V48__template_source_rules.class
?? docs/bda/status/codex/_schema_build/classes/db/migration/V51__document_review_approval.class
?? docs/bda/status/codex/_schema_build/classpath.txt
?? docs/bda/status/codex/_schema_build/collection_recovery.args
?? docs/bda/status/codex/_schema_build/collection_recovery_apply.args
?? docs/bda/status/codex/_schema_build/compile.args
?? docs/bda/status/codex/_schema_build/division_compile.args
?? docs/bda/status/codex/_schema_build/division_read.args
?? docs/bda/status/codex/_schema_build/live_appendix.md
?? docs/bda/status/codex/_schema_build/live_compile.args
?? docs/bda/status/codex/_schema_build/live_run.args
?? docs/bda/status/codex/_schema_build/narrative.md
?? docs/bda/status/codex/_schema_build/narrative_v073.md
?? docs/bda/status/codex/_schema_build/plan_history_apply.args
?? docs/bda/status/codex/_schema_build/project_registration_apply.args
?? docs/bda/status/codex/_schema_build/repair_mapping.args
?? docs/bda/status/codex/_schema_build/revise_v073.py
?? docs/bda/status/codex/_schema_build/run.args
?? docs/bda/status/codex/_schema_build/uiux_extra.md
?? docs/bda/status/codex/_schema_build/v073_review_addendum.md
?? docs/bda/status/codex/final_definition_preservation_before.json
?? docs/bda/status/codex/final_definition_validation.json
?? docs/bda/status/codex/final_schema_evidence.json
?? docs/bda/status/codex/live_mariadb_schema_evidence.json
?? docs/bda/status/codex/uiux_gap_analysis.md
?? docs/bda/status/codex/uiux_template_evidence.json
?? docs/bda/status/codex/v073_definition_validation.json
?? docs/bda/status/codex/추가필드_88개_출처검토_20261214.md
?? docs/bda/v0.7.3/BDA_v0.7.3_Standalone_Integrated_Final.md
?? docs/bda/v0.7.3/G0/ADR-001-data-access.md
?? docs/bda/v0.7.3/G1/V52_local_metadata_repair.json
?? docs/bda/v0.7.3/G1/V53_local_plan_history.json
?? docs/bda/v0.7.3/G1/V54_local_registration_ui.json
?? docs/bda/v0.7.3/G1/V55_local_template_conditions.json
?? docs/bda/v0.7.3/G1/V56_local_marker_groups.json
?? docs/bda/v0.7.3/G1/automatic_mapping_first_apply.json
?? docs/bda/v0.7.3/G1/automatic_mapping_plan.json
?? docs/bda/v0.7.3/G1/automatic_mapping_result.json
?? docs/bda/v0.7.3/G1/document_collection_recovery_first_apply.json
?? docs/bda/v0.7.3/G1/document_collection_recovery_preview.json
?? docs/bda/v0.7.3/G1/document_collection_recovery_result.json
?? docs/bda/v0.7.3/G1/eclipse_and_test_validation.json
?? docs/bda/v0.7.3/G1/equipment_collection_fix_validation.json
?? docs/bda/v0.7.3/G1/mapping_selection_display_validation.json
?? docs/bda/v0.7.3/G1/marker_group_regression_20261215.json
?? docs/bda/v0.7.3/G1/microliter_unit_local_20261217.json
?? docs/bda/v0.7.3/G1/migration_preservation.json
?? docs/bda/v0.7.3/G1/preview_schedule_cold_jvm_check_20261215.json
?? docs/bda/v0.7.3/G1/preview_schedule_regression_20261215.json
?? docs/bda/v0.7.3/G1/preview_schedule_repair_20261215.json
?? docs/bda/v0.7.3/G1/project_document_history_compatibility.json
?? docs/bda/v0.7.3/G1/project_document_history_regression.json
?? docs/bda/v0.7.3/G1/project_document_history_validation.json
?? docs/bda/v0.7.3/G1/registration_document_uiux_regression.json
?? docs/bda/v0.7.3/G1/registration_document_uiux_validation.json
?? docs/bda/v0.7.3/G1/regression_results.json
?? docs/bda/v0.7.3/G1/resource_entry_uiux_validation.json
?? docs/bda/v0.7.3/G1/resource_picker_navigation_validation_20261217.json
?? docs/bda/v0.7.3/G1/resource_picker_readonly_20261217.json
?? docs/bda/v0.7.3/G1/resource_workspace_iframe_validation_20261217.json
?? docs/bda/v0.7.3/G1/standard_material_labels_local_20261221.json
?? docs/bda/v0.7.3/G1/standard_material_validation_20261221.json
?? docs/bda/v0.7.3/G1/template_conditions_eclipse_verification.json
?? docs/bda/v0.7.3/G1/template_conditions_validation.json
?? docs/bda/v0.7.3/G1/template_defined_markers_progress_validation_20261216.json
?? docs/bda/v0.7.3/G1/template_finding_policy_readonly_20261216.json
?? docs/bda/v0.7.3/G1/template_registration_validation_20261216.json
?? docs/bda/v0.7.3/G1/template_signature_page_validation_20261217.json
?? docs/bda/v0.7.3/G1/v08_condition_source_validation.json
?? docs/bda/v0.7.3/G1/writing_input_after_unit_20261217.json
?? docs/bda/v0.7.3/G1/writing_input_readonly_20261217.json
?? docs/bda/v0.7.3/G1/writing_save_unit_validation_20261217.json
?? docs/bda/v0.7.3/G1/writing_unit_diagnostics_20261217.json
?? docs/bda/v0.7.3/G2/dashboard_ac_plan.md
?? docs/bda/v0.7.3/G2/dashboard_gap_analysis.md
?? docs/bda/v0.7.3/G2/dashboard_local_readonly_20261216.json
?? docs/bda/v0.7.3/G2/dashboard_role_permission_matrix.md
?? docs/bda/v0.7.3/G2/dashboard_validation_20261216.json
?? output/documents/BDA_MVP_Template_v0.8_한글별칭.docx
?? output/documents/BDA_MVP_Template_v1.0_한글별칭_서명페이지수정.docx
?? output/documents/BDA_MVP_Template_v1.0_한글별칭_표준물질구분수정.docx
?? src/main/java/com/ibc/bda/common/controller/DashboardController.java
?? src/main/java/com/ibc/bda/common/controller/DocumentVersionComparisonController.java
?? src/main/java/com/ibc/bda/common/controller/DocumentWorkspaceController.java
?? src/main/java/com/ibc/bda/common/controller/ProjectDocumentPage.java
?? src/main/java/com/ibc/bda/database/DocumentCollectionRecoveryMain.java
?? src/main/java/com/ibc/bda/database/MicroliterUnitSetupMain.java
?? src/main/java/com/ibc/bda/database/PlanHistorySetupMain.java
?? src/main/java/com/ibc/bda/database/PreviewScheduleRepairMain.java
?? src/main/java/com/ibc/bda/database/ProjectRegistrationSetupMain.java
?? src/main/java/com/ibc/bda/database/StandardMaterialLabelSetupMain.java
?? src/main/java/com/ibc/bda/database/TemplateAliasSetupMain.java
?? src/main/java/com/ibc/bda/database/TemplateAutomaticMappingMain.java
?? src/main/java/com/ibc/bda/database/TemplateMappingRepairMain.java
?? src/main/java/com/ibc/bda/database/TemplateMarkerGroupSetupMain.java
?? src/main/java/com/ibc/bda/document/DashboardFilter.java
?? src/main/java/com/ibc/bda/document/DashboardService.java
?? src/main/java/com/ibc/bda/document/DocumentCollectionRecovery.java
?? src/main/java/com/ibc/bda/document/DocumentReviewArtifactGuard.java
?? src/main/java/com/ibc/bda/document/DocumentVersionAudit.java
?? src/main/java/com/ibc/bda/document/DocumentVersionComparison.java
?? src/main/java/com/ibc/bda/document/DocumentVersionDiff.java
?? src/main/java/com/ibc/bda/document/DocumentVersionSqlGuard.java
?? src/main/java/com/ibc/bda/document/DocumentVersions.java
?? src/main/java/com/ibc/bda/document/DocumentWorkspaceService.java
?? src/main/java/com/ibc/bda/document/PlanDocumentHistory.java
?? src/main/java/com/ibc/bda/document/ProjectDocumentService.java
?? src/main/java/com/ibc/bda/document/ReportDocumentPolicy.java
?? src/main/java/com/ibc/bda/document/ReportPlanReferenceGuard.java
?? src/main/java/com/ibc/bda/document/TemplateConditionSyntax.java
?? src/main/java/com/ibc/bda/document/TemplateConditionalProgram.java
?? src/main/java/com/ibc/bda/document/TemplateDocumentInputs.java
?? src/main/java/com/ibc/bda/document/TemplateDraftUsePolicy.java
?? src/main/java/com/ibc/bda/document/TemplateMappingProgress.java
?? src/main/java/com/ibc/bda/document/TemplateMarkerAliases.java
?? src/main/java/com/ibc/bda/document/TemplateMarkerGroups.java
?? src/main/java/com/ibc/bda/document/TemplateOperationalSourceRules.java
?? src/main/java/com/ibc/bda/document/TemplateRegistrationError.java
?? src/main/java/com/ibc/bda/document/TemplateSourcePicker.java
?? src/main/java/db/migration/V52__mapping_physical_sources.java
?? src/main/java/db/migration/V53__plan_number_history.java
?? src/main/java/db/migration/V54__report_version_plan_reference.java
?? src/main/java/db/migration/V55__template_alias_and_validation_source.java
?? src/main/java/db/migration/V56__project_temperature_marker.java
?? src/main/java/db/migration/V57__standard_material_label_sources.java
?? src/main/java/db/migration/V58__study_mapping_sources.java
?? src/main/java/db/migration/V59__review_resubmission_and_approved_docx.java
?? src/main/resources/static/css/dashboard.css
?? src/main/resources/static/css/document-workspace.css
?? src/main/resources/static/css/project-resource-embed.css
?? src/main/resources/static/js/dashboard.js
?? src/main/resources/static/js/document-resources.js
?? src/main/resources/static/js/document-workspace.js
?? src/main/resources/static/js/project-page.js
?? src/main/resources/templates/documents/document-version-comparison.html
?? src/main/resources/templates/documents/project-document-panel.html
?? src/main/resources/templates/documents/project-editor.html
?? src/main/resources/templates/documents/study-collections-page.html
?? src/main/resources/templates/fragments/dashboard.html
?? src/main/resources/templates/fragments/document-resources.html
?? src/test/java/com/ibc/bda/DashboardTest.java
?? src/test/java/com/ibc/bda/TemplateAutomaticMappingTest.java
?? src/test/java/com/ibc/bda/TemplateMarkerGroupTest.java
?? src/test/java/com/ibc/bda/TemplateRegistrationTest.java
?? src/test/java/com/ibc/bda/WritingInputTest.java
?? src/test/java/com/ibc/bda/document/TemplateConditionsTest.java
?? src/test/java/com/ibc/bda/document/TemplateMappingProgressTest.java
?? src/test/java/com/ibc/bda/document/TemplateMarkerGroupsTest.java
?? src/test/js/document-resources.test.cjs
?? src/test/js/project-page.test.cjs
?? src/test/js/template-review.test.cjs
```

-- P1 evidence is TEST_ONLY; these records never grant document approval or electronic signature.
CREATE TABLE bda_plan_source (
 source_id VARCHAR(36) PRIMARY KEY, study_id VARCHAR(36) NOT NULL REFERENCES bda_study(study_id),
 document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 snapshot_id VARCHAR(36) NOT NULL REFERENCES bda_document_snapshot(snapshot_id),
 source_kind VARCHAR(32) NOT NULL DEFAULT 'P1_DATA_CONFIRMED',
 purpose VARCHAR(16) NOT NULL DEFAULT 'TEST_ONLY', policy_revision VARCHAR(40) NOT NULL,
 snapshot_sha256 VARCHAR(64) NOT NULL, mapping_sha256 VARCHAR(64) NOT NULL,
 content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 confirmed_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 confirmed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(snapshot_id,sha256), CHECK(source_kind='P1_DATA_CONFIRMED'), CHECK(purpose='TEST_ONLY')
);
CREATE TABLE bda_plan_source_event (
 event_id VARCHAR(36) PRIMARY KEY, source_id VARCHAR(36) NOT NULL UNIQUE REFERENCES bda_plan_source(source_id),
 action VARCHAR(16) NOT NULL DEFAULT 'INVALIDATE',
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(action='INVALIDATE')
);
CREATE INDEX ix_plan_source_study ON bda_plan_source(study_id,confirmed_at);

-- Report canonical fields have their own namespace. Direct/actual/results are never plan-import targets.
CREATE TABLE bda_report_value_type (code VARCHAR(16) PRIMARY KEY);
INSERT INTO bda_report_value_type VALUES ('TEXT'),('DATE');
CREATE TABLE bda_report_source_mode (code VARCHAR(16) PRIMARY KEY);
INSERT INTO bda_report_source_mode VALUES ('IMPORT_PLAN'),('REPORT_INPUT'),('RESULT_FILE');
CREATE TABLE bda_report_mapping_layer (code VARCHAR(24) PRIMARY KEY);
INSERT INTO bda_report_mapping_layer VALUES ('PLAN_TO_REPORT'),('SOURCE_FILE_TO_REPORT'),('REPORT_TO_WORD');
CREATE TABLE bda_report_field (
 field_key VARCHAR(100) PRIMARY KEY, label VARCHAR(150) NOT NULL,
 value_type VARCHAR(16) NOT NULL REFERENCES bda_report_value_type(code),
 source_mode VARCHAR(16) NOT NULL REFERENCES bda_report_source_mode(code),
 actual_field_key VARCHAR(100) NULL, sort_order INT NOT NULL
);
INSERT INTO bda_report_field VALUES
 ('planned.study_no','계획서 · MV 과제번호','TEXT','IMPORT_PLAN',NULL,10),
 ('planned.analyte','계획서 · 분석물질명','TEXT','IMPORT_PLAN',NULL,20),
 ('planned.facility','계획서 · 분석기관','TEXT','IMPORT_PLAN',NULL,30),
 ('planned.sponsor','계획서 · 의뢰사','TEXT','IMPORT_PLAN',NULL,40),
 ('planned.analysis_lead','계획서 · 분석책임자','TEXT','IMPORT_PLAN',NULL,50),
 ('planned.analysis_start','계획서 · 분석 개시 예정일','DATE','IMPORT_PLAN','analysis_start_actual',60),
 ('planned.experiment_start','계획서 · 실험 개시 예정일','DATE','IMPORT_PLAN','experiment_start_actual',70),
 ('planned.experiment_end','계획서 · 실험 종료 예정일','DATE','IMPORT_PLAN','experiment_end_actual',80),
 ('planned.analysis_end','계획서 · 분석 종료 예정일','DATE','IMPORT_PLAN','analysis_end_actual',90),
 ('analysis_start_actual','보고서 · 분석 개시일 (실제)','DATE','REPORT_INPUT',NULL,110),
 ('experiment_start_actual','보고서 · 실험 개시일 (실제)','DATE','REPORT_INPUT',NULL,120),
 ('experiment_end_actual','보고서 · 실험 종료일 (실제)','DATE','REPORT_INPUT',NULL,130),
 ('analysis_end_actual','보고서 · 분석 종료일 (실제)','DATE','REPORT_INPUT',NULL,140),
 ('conclusion','보고서 · 결론 초안','TEXT','REPORT_INPUT',NULL,150),
 ('deviation','보고서 · 계획 대비 변경·일탈','TEXT','REPORT_INPUT',NULL,160),
 ('notes','보고서 · 작성 비고','TEXT','REPORT_INPUT',NULL,170),
 ('result.qc_summary','검증 결과 · QC 요약 (연계 준비)','TEXT','RESULT_FILE',NULL,210);

-- The three layers are independently versioned candidates, not bda_template_binding locators.
CREATE TABLE bda_report_map_revision (
 mapping_id VARCHAR(36) PRIMARY KEY, layer VARCHAR(24) NOT NULL REFERENCES bda_report_mapping_layer(code), scope_key VARCHAR(80) NOT NULL,
 source_template_id VARCHAR(36) NULL REFERENCES bda_document_template(template_id),
 target_template_id VARCHAR(36) NOT NULL REFERENCES bda_document_template(template_id),
 revision_no BIGINT NOT NULL, purpose VARCHAR(16) NOT NULL DEFAULT 'TEST_ONLY',
 content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(layer,scope_key,revision_no), CHECK(revision_no>0), CHECK(purpose='TEST_ONLY')
);
CREATE TABLE bda_plan_import_preview (
 preview_id VARCHAR(36) PRIMARY KEY, draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id),
 source_id VARCHAR(36) NOT NULL REFERENCES bda_plan_source(source_id),
 mapping_id VARCHAR(36) NOT NULL REFERENCES bda_report_map_revision(mapping_id),
 draft_revision BIGINT NOT NULL, content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 expires_at TIMESTAMP NOT NULL, change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id)
);
CREATE TABLE bda_plan_import_batch (
 batch_id VARCHAR(36) PRIMARY KEY, preview_id VARCHAR(36) NOT NULL UNIQUE REFERENCES bda_plan_import_preview(preview_id),
 draft_id VARCHAR(36) NOT NULL REFERENCES bda_mvr_draft(draft_id),
 source_id VARCHAR(36) NOT NULL REFERENCES bda_plan_source(source_id),
 mapping_id VARCHAR(36) NOT NULL REFERENCES bda_report_map_revision(mapping_id),
 draft_revision BIGINT NOT NULL, content_json TEXT NOT NULL, sha256 VARCHAR(64) NOT NULL,
 imported_by VARCHAR(50) NOT NULL REFERENCES users(user_id), imported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 change_id VARCHAR(36) NOT NULL REFERENCES bda_audit_change(change_id),
 UNIQUE(draft_id,draft_revision)
);
CREATE INDEX ix_import_batch_draft ON bda_plan_import_batch(draft_id,draft_revision);

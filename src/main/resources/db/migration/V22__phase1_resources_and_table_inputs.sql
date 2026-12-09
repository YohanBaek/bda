-- Additive business inputs. No sample chemicals, lots, equipment or selections are seeded.
CREATE TABLE bda_resource (
 resource_id VARCHAR(36) PRIMARY KEY, resource_key VARCHAR(50) NOT NULL UNIQUE, resource_kind VARCHAR(20) NOT NULL,
 state VARCHAR(12) NOT NULL DEFAULT 'ACTIVE', current_revision_id VARCHAR(36) NULL,
 row_revision BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE bda_resource_revision (
 resource_revision_id VARCHAR(36) PRIMARY KEY, resource_id VARCHAR(36) NOT NULL REFERENCES bda_resource(resource_id),
 revision_no INT NOT NULL, content_json TEXT NOT NULL, content_hash VARCHAR(64) NOT NULL,
 change_reason VARCHAR(300) NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(resource_id,revision_no),
 UNIQUE(resource_id,resource_revision_id)
);
ALTER TABLE bda_resource ADD FOREIGN KEY(resource_id,current_revision_id) REFERENCES bda_resource_revision(resource_id,resource_revision_id);
CREATE TABLE bda_resource_lot (
 lot_id VARCHAR(36) PRIMARY KEY, resource_id VARCHAR(36) NOT NULL REFERENCES bda_resource(resource_id),
 lot_key VARCHAR(80) NOT NULL, state VARCHAR(12) NOT NULL DEFAULT 'ACTIVE', current_revision_id VARCHAR(36) NULL,
 row_revision BIGINT NOT NULL DEFAULT 0, UNIQUE(resource_id,lot_key), UNIQUE(resource_id,lot_id)
);
CREATE TABLE bda_resource_lot_revision (
 lot_revision_id VARCHAR(36) PRIMARY KEY, lot_id VARCHAR(36) NOT NULL REFERENCES bda_resource_lot(lot_id),
 revision_no INT NOT NULL, content_json TEXT NOT NULL, content_hash VARCHAR(64) NOT NULL,
 change_reason VARCHAR(300) NOT NULL, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(lot_id,revision_no), UNIQUE(lot_id,lot_revision_id)
);
ALTER TABLE bda_resource_lot ADD FOREIGN KEY(lot_id,current_revision_id) REFERENCES bda_resource_lot_revision(lot_id,lot_revision_id);
CREATE TABLE bda_document_resource (
 selection_id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 role_code VARCHAR(24) NOT NULL, slot_key VARCHAR(60) NOT NULL, sort_order INT NOT NULL,
 resource_id VARCHAR(36) NOT NULL, resource_revision_id VARCHAR(36) NOT NULL,
 lot_id VARCHAR(36) NULL, lot_revision_id VARCHAR(36) NULL, content_json TEXT NOT NULL, content_hash VARCHAR(64) NOT NULL,
 FOREIGN KEY(resource_id,resource_revision_id) REFERENCES bda_resource_revision(resource_id,resource_revision_id),
 FOREIGN KEY(resource_id,lot_id) REFERENCES bda_resource_lot(resource_id,lot_id),
 FOREIGN KEY(lot_id,lot_revision_id) REFERENCES bda_resource_lot_revision(lot_id,lot_revision_id),
 UNIQUE(document_id,slot_key), UNIQUE(document_id,role_code,sort_order)
);
CREATE TABLE bda_document_resource_history (
 history_id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 selection_id VARCHAR(36) NOT NULL, action VARCHAR(12) NOT NULL,
 resource_id VARCHAR(36) NOT NULL, resource_revision_id VARCHAR(36) NOT NULL,
 lot_id VARCHAR(36) NULL, lot_revision_id VARCHAR(36) NULL,
 content_json TEXT NOT NULL, content_hash VARCHAR(64) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(resource_id,resource_revision_id) REFERENCES bda_resource_revision(resource_id,resource_revision_id),
 FOREIGN KEY(lot_id,lot_revision_id) REFERENCES bda_resource_lot_revision(lot_id,lot_revision_id)
);
CREATE TABLE bda_document_resource_state (
 document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id), role_code VARCHAR(24) NOT NULL,
 value_state VARCHAR(20) NOT NULL REFERENCES bda_field_value_state(code), na_reason VARCHAR(300) NOT NULL DEFAULT '',
 PRIMARY KEY(document_id,role_code)
);
CREATE TABLE bda_document_concentration (
 level_id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 level_kind VARCHAR(20) NOT NULL, level_key VARCHAR(30) NOT NULL, sort_order INT NOT NULL,
 concentration DECIMAL(24,8) NOT NULL, unit_code VARCHAR(20) NOT NULL REFERENCES bda_unit(unit_code),
 unit_json TEXT NOT NULL, unit_hash VARCHAR(64) NOT NULL,
 UNIQUE(document_id,level_kind,level_key), UNIQUE(document_id,level_kind,sort_order)
);
ALTER TABLE bda_word_program_map ADD COLUMN repeat_source VARCHAR(24) NULL;
ALTER TABLE bda_word_program_map ADD COLUMN fixed_text VARCHAR(500) NULL;
ALTER TABLE bda_organization ADD COLUMN address_en VARCHAR(500) NOT NULL DEFAULT '';
INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order,menu_group,icon)
 VALUES('document-resources','물질·시약·기기 관리','/admin/document-resources','AUTHENTICATED',88,'문서 자동화 관리','codes');
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable) VALUES
 ('facility.address_en','시험기관 영문 주소','TEXT','ORGANIZATION_SNAPSHOT','TEST_FACILITY.address_en',FALSE),
 ('phase1.calibration_display','검량 농도 목록','TEXT','RESOURCE_SNAPSHOT','calibration_display',FALSE),
 ('phase1.qc_display','QC 농도 목록','TEXT','RESOURCE_SNAPSHOT','qc_display',FALSE),
 ('phase1.concentration_unit','농도 단위','TEXT','RESOURCE_SNAPSHOT','concentration_unit',FALSE);
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable) VALUES
 ('phase1.reagents','시약 선택 목록','TEXT','RESOURCE_SNAPSHOT','REAGENT.__count',FALSE),
 ('phase1.equipment','기기 선택 목록','TEXT','RESOURCE_SNAPSHOT','EQUIPMENT.__count',FALSE),
 ('phase1.stabilizer','안정화제 표시','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.detection','검출 방법 표시','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.assay_volume','검체 사용량 표시 (단위 포함)','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.regression','회귀선 표시','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.weighting','가중치 표시','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.quantification','정량 방법 표시','TEXT','STUDY_FIELD','',TRUE);
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable) VALUES
 ('phase1.matrix_description','생체시료 영문 표시','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.matrix_pooled','통합 시료 설명','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.matrix_individual','개별 시료 설명','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.matrix_special','특수 시료 설명','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.matrix_alternative','대체 시료 설명','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.matrix_storage','생체시료 보관조건','TEXT','STUDY_FIELD','',TRUE),
 ('phase1.previous_protocol_no','기존 밸리데이션 계획서 번호','TEXT','STUDY_FIELD','',TRUE);
UPDATE bda_field_definition SET value_type='DECIMAL',dimension_code='VOLUME' WHERE field_key='phase1.assay_volume';
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable)
 SELECT 'facility.phone','시험기관 전화','TEXT','ORGANIZATION_SNAPSHOT','TEST_FACILITY.phone',FALSE
 WHERE NOT EXISTS(SELECT 1 FROM bda_field_definition WHERE field_key='facility.phone');
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable)
 SELECT 'facility.website','시험기관 웹사이트','TEXT','ORGANIZATION_SNAPSHOT','TEST_FACILITY.website',FALSE
 WHERE NOT EXISTS(SELECT 1 FROM bda_field_definition WHERE field_key='facility.website');
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable)
 SELECT 'person.analyst','분석담당자','TEXT','PERSON_SNAPSHOT','ANALYST.user_name',FALSE
 WHERE NOT EXISTS(SELECT 1 FROM bda_field_definition WHERE field_key='person.analyst');
-- Scalar fields for both standard roles; rows, labels and values are explicitly mapped by the user.
INSERT INTO bda_field_definition(field_key,label,value_type,authority_type,authority_path,editable)
 SELECT CONCAT('material.',r.role_key,'.',f.field_key),CONCAT(r.role_name,' · ',f.label),'TEXT','RESOURCE_SNAPSHOT',CONCAT(r.role_code,'.',f.field_key),FALSE
 FROM (SELECT 'analyte' role_key,'분석물질 표준품' role_name,'ANALYTE_STANDARD' role_code UNION ALL SELECT 'istd','내부표준물질','INTERNAL_STANDARD') r
 CROSS JOIN (
 SELECT 'name_en' field_key,'영문명' label UNION ALL SELECT 'display_name','분석 표시명' UNION ALL SELECT 'cas_no','CAS 번호'
 UNION ALL SELECT 'lot_label','Lot/Batch 라벨' UNION ALL SELECT 'lot_number','Lot/Batch 번호'
 UNION ALL SELECT 'quality_label','순도/함량 라벨' UNION ALL SELECT 'quality_display','순도/함량·수분'
 UNION ALL SELECT 'formula','분자식' UNION ALL SELECT 'molecular_weight_display','분자량 표시'
 UNION ALL SELECT 'storage_display','보관온도·차광·건조' UNION ALL SELECT 'manufacturer','제조원'
 UNION ALL SELECT 'coa_issuer','성적서 발급처' UNION ALL SELECT 'expiry_display','유효기간 표시'
 ) f;
UPDATE bda_study_document SET draft_revision=draft_revision+1 WHERE status='DRAFT';
UPDATE bda_section_data_state SET state='RECHECK_REQUIRED',confirmed_by=NULL,confirmed_at=NULL,row_revision=row_revision+1
 WHERE document_id IN(SELECT document_id FROM bda_study_document WHERE status='DRAFT');
INSERT INTO ba_audit_events(event_id,actor_id,action,target_type,target_id,summary,reason)
 VALUES('v22-phase1-inputs-migration','SYSTEM_MIGRATION','PHASE1_INPUT_SCHEMA','SYSTEM','V22','물질/Lot/기기 및 문서 선택·농도 입력 추가; 이전 원본/입력 기록 보존','표지~기기 실제 데이터와 반복표 연결');

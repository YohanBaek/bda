-- Additive migration. Original documents, signatures and frozen revisions are retained.
ALTER TABLE users ADD COLUMN department_name VARCHAR(100) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN team_name VARCHAR(100) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN position_code_id VARCHAR(36) NULL REFERENCES system_codes(code_id);
ALTER TABLE users ADD COLUMN grade_code_id VARCHAR(36) NULL REFERENCES system_codes(code_id);
ALTER TABLE users ADD COLUMN job_duty VARCHAR(500) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN hire_date DATE NULL;
ALTER TABLE users ADD COLUMN is_resigned BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN resignation_date DATE NULL;
ALTER TABLE users ADD COLUMN updated_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE users ADD COLUMN updated_at_utc TIMESTAMP NULL;
ALTER TABLE users ADD CONSTRAINT ck_user_employment CHECK
 ((is_resigned=FALSE OR resignation_date IS NOT NULL) AND
 (hire_date IS NULL OR resignation_date IS NULL OR hire_date<=resignation_date));

INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order) VALUES
 ('v18-role-director','PROJECT_PERSONNEL_ROLE','과제 담당 역할','ANALYSIS_DIRECTOR','분석책임자',10),
 ('v18-role-analyst','PROJECT_PERSONNEL_ROLE','과제 담당 역할','ANALYST','분석담당자',20),
 ('v18-role-qc','PROJECT_PERSONNEL_ROLE','과제 담당 역할','QC_OFFICER','품질관리 담당자',30),
 ('v18-role-qa','PROJECT_PERSONNEL_ROLE','과제 담당 역할','QA_OFFICER','신뢰성보증 담당자',40),
 ('v18-role-operation','PROJECT_PERSONNEL_ROLE','과제 담당 역할','OPERATION_DIRECTOR','운영책임자',50),
 ('v18-schedule-analysis-start','PROJECT_SCHEDULE_TYPE','과제 일정 유형','ANALYSIS_START','분석 개시',10),
 ('v18-schedule-experiment-start','PROJECT_SCHEDULE_TYPE','과제 일정 유형','EXPERIMENT_START','실험 개시',20),
 ('v18-schedule-experiment-end','PROJECT_SCHEDULE_TYPE','과제 일정 유형','EXPERIMENT_END','실험 종료',30),
 ('v18-schedule-analysis-end','PROJECT_SCHEDULE_TYPE','과제 일정 유형','ANALYSIS_END','분석 종료',40);
CREATE TABLE bda_project_role_policy (
 role_code_id VARCHAR(36) PRIMARY KEY REFERENCES system_codes(code_id),
 max_active_assignees INT NULL,
 CHECK(max_active_assignees IS NULL OR max_active_assignees>=1)
);
INSERT INTO bda_project_role_policy VALUES
 ('v18-role-director',1),('v18-role-analyst',NULL),('v18-role-qc',NULL),('v18-role-qa',NULL),('v18-role-operation',1);
-- Only explicit, locally configured separation rules are enforced. No invented SOP.
CREATE TABLE bda_project_role_separation (
 first_role_id VARCHAR(36) NOT NULL REFERENCES bda_project_role_policy(role_code_id),
 second_role_id VARCHAR(36) NOT NULL REFERENCES bda_project_role_policy(role_code_id),
 PRIMARY KEY(first_role_id,second_role_id), CHECK(first_role_id<>second_role_id)
);
CREATE TABLE bda_project_user_assignment (
 assignment_id VARCHAR(36) PRIMARY KEY,
 project_id VARCHAR(36) NOT NULL REFERENCES bda_project(project_id),
 user_id VARCHAR(50) NOT NULL REFERENCES users(user_id),
 role_code_id VARCHAR(36) NOT NULL REFERENCES bda_project_role_policy(role_code_id),
 is_active BOOLEAN NOT NULL DEFAULT TRUE,
 effective_from DATE NULL, effective_to DATE NULL, display_order INT NOT NULL DEFAULT 0,
 row_revision BIGINT NOT NULL DEFAULT 0, change_reason VARCHAR(300) NOT NULL,
 created_by VARCHAR(50) NOT NULL REFERENCES users(user_id), created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_by VARCHAR(50) NOT NULL REFERENCES users(user_id), updated_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(effective_from IS NULL OR effective_to IS NULL OR effective_from<=effective_to)
);
CREATE INDEX idx_pua_project ON bda_project_user_assignment(project_id,role_code_id,is_active);
CREATE INDEX idx_pua_user ON bda_project_user_assignment(user_id,is_active);
CREATE TABLE bda_project_schedule (
 schedule_id VARCHAR(36) PRIMARY KEY, project_id VARCHAR(36) NOT NULL REFERENCES bda_project(project_id),
 schedule_code_id VARCHAR(36) NOT NULL REFERENCES system_codes(code_id),
 planned_date DATE NULL, actual_date DATE NULL,
 planned_status VARCHAR(24) NOT NULL DEFAULT 'UNSET', actual_status VARCHAR(24) NOT NULL DEFAULT 'UNSET',
 planned_reason VARCHAR(300) NOT NULL DEFAULT '', actual_reason VARCHAR(300) NOT NULL DEFAULT '',
 source_document_version_id VARCHAR(36) NULL REFERENCES bda_document_snapshot(snapshot_id),
 row_revision BIGINT NOT NULL DEFAULT 0, created_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 updated_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(project_id,schedule_code_id),
 CHECK((planned_status='VALUE' AND planned_date IS NOT NULL) OR (planned_status='UNSET' AND planned_date IS NULL) OR (planned_status='NOT_APPLICABLE' AND planned_date IS NULL AND LENGTH(TRIM(planned_reason))>0)),
 CHECK((actual_status='VALUE' AND actual_date IS NOT NULL) OR (actual_status='UNSET' AND actual_date IS NULL) OR (actual_status='NOT_APPLICABLE' AND actual_date IS NULL AND LENGTH(TRIM(actual_reason))>0))
);
-- Stable IDs permit resumable provenance checks. No Study dates are changed or discarded.
INSERT INTO bda_project_schedule(schedule_id,project_id,schedule_code_id,planned_date,planned_status,created_by,updated_by)
 SELECT CONCAT(SUBSTRING(p.project_id,1,30),'-',c.sort_order),p.project_id,c.code_id,
 CASE c.code_value WHEN 'ANALYSIS_START' THEN s.analysis_start WHEN 'EXPERIMENT_START' THEN s.experiment_start WHEN 'EXPERIMENT_END' THEN s.experiment_end ELSE s.analysis_end END,
 CASE WHEN (CASE c.code_value WHEN 'ANALYSIS_START' THEN s.analysis_start WHEN 'EXPERIMENT_START' THEN s.experiment_start WHEN 'EXPERIMENT_END' THEN s.experiment_end ELSE s.analysis_end END) IS NULL THEN 'UNSET' ELSE 'VALUE' END,
 p.created_by,p.created_by FROM bda_project p JOIN bda_study s ON s.project17_id=p.project_id
 CROSS JOIN system_codes c WHERE c.group_code='PROJECT_SCHEDULE_TYPE';
INSERT INTO bda_project_user_assignment(assignment_id,project_id,user_id,role_code_id,change_reason,created_by,updated_by)
 SELECT CONCAT(SUBSTRING(p.project_id,1,29),'-',c.sort_order),p.project_id,u.user_id,c.code_id,'v0.18 기존 담당자 이관',p.created_by,p.created_by
 FROM bda_project p JOIN bda_study s ON s.project17_id=p.project_id JOIN bda_study_user u ON u.study_id=s.study_id
 JOIN system_codes c ON c.group_code='PROJECT_PERSONNEL_ROLE' AND c.code_value=CASE WHEN u.role_code='OPERATIONS_DIRECTOR' THEN 'OPERATION_DIRECTOR' ELSE u.role_code END;

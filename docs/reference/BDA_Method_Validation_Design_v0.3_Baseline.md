# BDA 분석방법 검증 계획서 자동 생성 기능 — 통합 개발 명세 v0.3

- **작성일:** 2026-11-24
- **상태:** **기술 설계 기준선 확정(Implementation Baseline)** / 업무별 계산·출력 규칙은 승인 게이트 적용
- **시스템:** `bda.` — Bioanalytical Document Automation & Intelligence
- **주 대상:** 분석방법 검증 계획서(Method Validation Protocol) Word 자동 생성
- **향후 확장:** 검체분석 계획서/보고서, 분석방법 검증 보고서 등 별도 `document_type`으로 확장
- **범위 제한:** 본 명세는 소스 코드 구현 완료나 최종 업무 승인 기록이 아님. 미확정사항은 개발 기본값으로 임의 확정하지 않음.

## 0. 근거 자료 및 사실성 경계

1. 「BDA 설계 v0.2 검토 결과 및 보완 방향.md」(2026-11-23): 신규 방침, 보완 5건, 보조 의견 및 미결 질문.
2. 「BDA 분석방법 검증 계획서 자동 생성 설계 v0.1 검토 결과.docx」: v0.1 소스 대조 및 누락 요건.
3. 예시 Word 「[분석법밸리데이션 계획서]_Tamsulosin_DDS26-482_TAM_FV_Final_260728.docx」.
4. Excel 「분석법 검증시험 계획서_DDS25-558-TAM_FV_!!!분석담당자이름!!!(1).xls」.

**중요:** Excel과 Word는 **서로 다른 과제** 자료이며 정답 매핑 쌍이 아니다. Excel의 값/수식/서식은 참고용, Word는 템플릿 형태·출력 대상 예시다. 실제 승인값/계산·출력 검증에는 *동일 과제의 승인된 시스템 입력 세트 + 기대 Word 결과물*을 사용한다.

### 확정 등급

- **F (설계 확정):** 데이터 흐름, 테이블 책임, 범용 매핑 엔진, 검증·감사·버전 정책. 구현 착수 가능.
- **P (정책 제안):** 업무 확인 전 기본안. 화면/DB 골격은 구현할 수 있지만 계산·출력은 승인 전 활성화 금지.
- **H (Hold):** 실제 업무 전문가 및 QA 승인, 추가 원천 자료 또는 정답 자료 필요.

> 본 문서의 '확정'은 **F 범위의 기술 설계 기준선**을 뜻한다. 아래 H 항목의 승인 없이 전체 기능의 규제 적합성·최종 출력 정확도가 확정된 것으로 해석하지 않는다.

## 1. 목표·비목표·우선순위 [F]

### 1.1 목표

- 과제에 등록한 Study No., Protocol No., 검체 시험번호, 용역코드, 일정, 분석물질 및 담당자를 단일 진실 원천으로 관리한다.
- 기관·사용자·표준품/로트·시약·장비·단위 등 재사용 데이터는 BDA 마스터로 관리하고 과제에서 선택한다.
- 기존 Word 양식의 **표지, 본문, 표, 머리글, 바닥글, 이미지 대체텍스트 및 조건부 영역**까지 버전별 매핑한다.
- Excel은 입력 보조로만 사용하고, 모든 제안값은 사용자 검토와 확인 후 정식 데이터가 된다.
- 검증 엔진의 승인된 계산 결과·표시 단위를 입력으로 Word를 생성한다. 생성기는 도메인 계산을 재수행하지 않는다.
- 생성 때 사용한 원본 데이터·템플릿·마스터 스냅샷·단위 변환계수·수식 버전·생성 로그를 보존하여 문서 재현성을 확보한다.

### 1.2 비목표(초기)

- Excel의 계산 결과열이나 수식을 신뢰하여 그대로 저장하는 기능.
- AI가 원천값, 분석 조건 또는 계산식을 자율적으로 결정하는 기능.
- 일반화되지 않은 외부/타 프로젝트 DB와 런타임 직접 결합.
- 임상시험용 전자서명 규정 전체 준수 여부를 본 기능만으로 주장하는 것.
- 검체분석 보고서 및 분석방법 검증 보고서의 완성형 출력(공통 엔진 확장 가능하게만 설계).

### 1.3 단계

- **Phase 1a / G2a:** 과제/기관/사용자/일정/문서 메타데이터·표지·머리글·바닥글·고정/단순 문단의 매핑, Word PoC 및 스냅샷.
- **Phase 1b / G2b:** UNIT, 표준품/로트, 반복 시약·조제표·검량/QC·LC/MS·전처리, 계산 검증, 가변 표/조건부 문단, 목차 갱신.
- **Phase 2:** AI 문장 작성 보조(출처 표시 및 사용자의 확정 필수), 검체분석 계획서/보고서 및 분석방법 검증 보고서 타입 확장.

## 2. 업무 데이터의 권위 및 입력 체계 [F]

| 데이터 종류 | 권위 있는 원천 | 화면 동작 | 예 |
|---|---|---|---|
| 과제 식별/일정 | 과제 등록·수정 이력 | 직접 입력/검증 | `study_no`, `protocol_no`, specimen_test_no, service_code, 개시/종료일 |
| 기관·역할별 사용자 | BDA 기관/사용자 마스터 + 과제 선택 | 검색·선택 후 스냅샷 | 기관명/주소/전화, 분석책임자, 분석담당자, 운영책임자 |
| 시험별 분석 조건 | 과제별 구조화 입력 및 승인 | 숫자+단위, 참조 선택 | 분석물질, 매트릭스, 항응고제, 주입량, 분석 조건 |
| 반복 데이터 | 구조화 하위행 | 추가/수정/삭제/정렬 | 조제·희석·QC·검량·전처리 단계·시약 |
| 템플릿 고정정보 | 버전 관리된 Word/템플릿 메타 | 템플릿 등록·검증 | 양식번호, 시행일, 고정 준거 문구 |
| Excel 참고값 | 격리 임시 가져오기 | 제안/차이/경고 표시 → 사용자 **명시적 확정** | 칭량·원료·첨가량·희석량·용매 |
| 계산 결과 | 승인된 독립 검증 엔진 | 자동 계산·검토 | 최종농도, 칭량 보정값, QC 계산결과 |

**우선권:** 확정된 과제/마스터·시험 입력이 유일한 출력 데이터다. Import는 우선순위 체인에 들어가지 않는다. Import 승인 시에만 변경 이력과 함께 정식 입력을 갱신한다. 충돌 시 자동 덮어쓰기 금지.

### 2.1 데이터 분류 결정 규칙

- 과제마다 다르고 단발성인 값: `bda_study` 및 `bda_study_field` 등 단순 입력.
- 반복 재사용되는 업체/사람/자산/표준품 기본정보: 마스터 테이블 + 과제별 참조 + 생성 시점 스냅샷.
- 로트/시험조건/조제 이력: 마스터 또는 과제별 상세 테이블에서 `parent_id`로 참조. 자료가 아직 없으면 과제별 입력 허용하되 소스 출처 표시.
- 각 항목에 `source_type`(MANUAL/MASTER/CONFIRMED_IMPORT/CALCULATED), `source_ref`, `confirmed_by`, `confirmed_at`, `row_revision`을 기록.

## 3. 파일 가져오기 흐름 [F]

`업로드 → 검역/유형 검사 → 격리 파일 저장 → 파싱 → 후보 입력값 추출 → 코드/원료 매핑 → 제안 미리보기 및 충돌/검증 경고 → 사용자 확인 → 정식 저장 및 감사 추적`

1. 허용형식: `.xls`, `.xlsx`(설정으로 제한); MIME·매직바이트·크기·안티멀웨어 점검. 매크로·외부 링크/데이터 연결 실행 금지; 파서는 명시적 allowlist 방식.
2. 샘플 Excel의 예시 시트, 안내문, 표 제목/병합 셀, 결과열 및 수식 결과 **수집 제외**. 빨간 글꼴은 입력 후보 탐색 보조 신호일 뿐 자동 확정 규칙이 아님.
3. 가져오기 지원 입력 필드: 칭량량, 원료 이름(참조 ID 해석), 첨가량, 희석량/용해량, 용매, 검토된 기본 단위 후보. 범위 확대는 별도 매핑 스키마 버전 및 승인 필요.
4. 수식 캐시값·계산 결과열(E열 등) **정식 데이터 저장 금지**. Excel 82/117행 유형의 이름/참조 불일치는 REVIEW; Excel 파일 수정 강제 아님.
5. 단위가 미매핑되거나 차원이 틀리면 REVIEW 및 관련 문서 생성 차단. 사용자가 매핑 사전을 임의 우회하지 못함.
6. 후보값별 `target_path`, `old_value`, `suggested_value`, `unit_candidate`, `warning`, `accepted` 등을 나열. 사용자 확인 전 정식 테이블에 기록 금지.
7. 원본 파일의 해시, 파일명, 업로더, 업로드 일시, 격리 경로 및 수용/폐기 사유 기록. 보존기한/암호화/삭제 정책은 조직 보안정책 승인 후 설정하며 임의 기간을 법정 요건으로 주장하지 않는다.

## 4. 단위·공통 코드 설계 [F / 일부 P]

### 4.1 독립 BDA 코드 원칙 [F: 기술 기본안]

- `bda_common_code_group` / `bda_common_code`: `UNIT` 그룹을 **BDA 독립 스키마**로 구축한다. 기존 USTV의 UI/구조를 참고할 수 있으나 **USTV 테이블에 직접 FK/런타임 참조하지 않음**.
- 복합 단위(`mg/mL`, `mL/min`, `g/mol`)는 **단일 `unit_code` + 차원/변환 속성**으로 표현하는 기본안을 채택한다. 국제단위계 차원 조합 엔진은 초기 범위에서 제외.
- 코드 필드: `unit_code`, `symbol_ko`, `symbol_en`, `dimension_code`, `base_unit_code`, `factor_to_base`, `offset_to_base`(온도 등 affine 변환 대비), `is_active`, `sort_order`, `revision`, `approved_by`, `approved_at`.
- 코드 변경은 기존 코드의 의미를 재정의하는 대신 신규 버전/코드 발급이 원칙. 생성 시 표시문자, 환산계수 및 코드 버전을 스냅샷.
- `bda_unit_alias`: `raw_label`, `normalized_label`, `unit_code`, `source_context`, `is_active`, `approved_at`. `Mol/l`/`mol/l` 같은 별칭은 승인된 사전으로 정규화.
- 표시 전환: 숫자는 `DECIMAL`, 계산은 `BigDecimal`; 단위 환산을 매번 코드 마스터에서 불러와 승인 규칙에 따라 계산한다.
- 단위 적용 범위: 농도, 부피, 질량, 온도, 압력, 전압, 유속, 시간, 회전속도, 분자량, 비율 등. 온도는 무조건 배수만 적용하지 말고 offset 또는 별도 변환 전략 사용.

### 4.2 기준/기본 단위

- 제안 기본값: 원액 `mg/mL`, 작업액·검량·QC `ng/mL`(현재 샘플 기준). 다른 과제는 프로젝트 설정으로 변경 가능.
- `1 mg/mL = 1,000,000 ng/mL`은 승인된 단위 변환의 예. 숫자 `1000000`을 희석 수식 안에 하드코딩하지 않음.
- DB의 모든 물리량은 `value_decimal` + `unit_code` 또는 명명된 `{field}_value`/`{field}_unit_code` 쌍. 문자열 `unit` 칼럼 금지.
- 수치 조건 LC/MS(`run_time`, `flow_rate`, `injection_volume`, `oven_temperature`, `source_temperature`, `ion_spray_voltage`, `gas` 수치항목) 및 `DP/EP/CE/CXP` 모두 대응 단위코드 컬럼. 각 필드에서 필요한 `dimension_code` 제약.

**보류:** UNIT의 업무 소유자/승인 절차는 QA·분석사업실 협의가 필요하다. 임시로 시스템 관리자에게 최종 승인권을 자동 부여하지 않으며, 미승인 단위는 생성 불가.

## 5. 데이터 모델 — 엔터티 및 주요 컬럼 [F]

> SQL 유형은 MariaDB 기준 권장. 다음은 엔터티 계약이며 실제 DDL은 별도 마이그레이션으로 생성. 모든 테이블에 `id BIGINT`, 생성·수정자/시간, `row_revision`, `is_deleted`(필요 시) 및 FK를 둔다. 권한에 따라 `row_revision` 낙관적 잠금과 감사 이력을 강제한다.

| 테이블 | 책임 | 핵심 컬럼/관계 |
|---|---|---|
| `bda_study` | 과제 식별/일정 | `study_no` UNIQUE(조직 내 정책), `protocol_no`, `specimen_test_no`, `service_code`, `document_type`, `status`, `planned_*_date`, `facility_id` |
| `bda_organization` | 기관 마스터 | `name_ko`, `name_en`, `address`, `phone`, `active`, `organization_type` |
| `bda_user` | 사용자 마스터 | `login_id`, `display_name_ko/en`, `organization_id`, `active`; 인증 비밀정보 분리 |
| `bda_study_organization` | 과제별 기관·역할 | `study_id`, `organization_id`, `role_code`, `effective_from`, `effective_to` |
| `bda_study_person_role` | 분석책임/담당/운영책임 선택 | `study_id`, `user_id`, `role_code`, `active` |
| `bda_analyte` | 분석물질 마스터 | `display_name_en`, `display_name_ko`, `particle_pronunciation_override`, `cas_no`, `active` |
| `bda_study_method` (기존 `bda_method_input` 포함·승계) | 분석방법 핵심 입력 | `study_id`, `analyte_id`, `internal_standard_id`, `matrix_code`, `anticoagulant_code`, `stabilizer_code`, `prep_method_code`, `detection_method_code`, `weighting_code`, `quantification_code`, `concomitant_drug_flag`, `assay_volume_value/unit_code` |
| `bda_study_field` | 미리 정의한 문서 전용 단순 확장 필드 | `study_id`, `field_key`, `value_type`, `value_text/value_decimal/value_date`, `unit_code`, `source_type`, `approval_status` (중요 계산값의 무분별한 EAV 저장 금지) |
| `bda_material` | 표준품/시약 등 기본 마스터 | `name`, `material_type`, `cas_no`, `manufacturer`, `chemical_formula` |
| `bda_material_lot` | 로트 상세 | `material_id`, `lot_no`, `internal_management_no`, `purity_value/unit_code`, `water_content_value/unit_code`, `molecular_weight_value/unit_code`, `analyte_equivalent_mw_value/unit_code`, `expiry_date`, `storage_condition`, `coa_ref` |
| `bda_study_material` | 과제별 표준품·시약 연결 | `study_id`, `material_lot_id` 또는 승인 전 사용자 입력 스냅샷, `usage_role`, `sort_order`, `include_flag` |
| `bda_instrument` | 장비 마스터 | `manufacturer`, `model`, `instrument_no`, `display_name`, `active`; 예: `TQ6500(2)` 파싱/표시 분리 |
| `bda_study_instrument` | 과제별 장비 선택 | `study_id`, `instrument_id`, `role_code`, `sort_order` |
| `bda_reagent_preparation` | 시약 조제 절차 | `study_id`, `reagent_material_id`, `solvent_id`, `composition`, `target_volume_value/unit_code`, `storage`, `expiry_rule`, `sort_order` |
| `bda_preparation` | 원액·표준용액·QC·안정성 조제 | `study_id`, `kind`, `series`, `solution_name`, `parent_preparation_id`, `weighing_value/unit_code`, `dissolution_volume_value/unit_code`, `source_solvent_id`, `add_volume_value/unit_code`, `diluent_volume_value/unit_code`, `diluent_material_id`, `concentration_value/unit_code`, `formula_version_id`, `sort_order` |
| `bda_calibration_level` | 검량 수준 | `study_id`, `level_code`, `working_solution_id`, `spike_volume_value/unit_code`, `blank_matrix_volume_value/unit_code`, `target_concentration_value/unit_code`, `sort_order` |
| `bda_qc_level` | QC 수준 | `study_id`, `level_code`, `series`, `working_solution_id`, `spike_volume_value/unit_code`, `blank_matrix_volume_value/unit_code`, `target_concentration_value/unit_code`, `sort_order` |
| `bda_dilution_step` | 다단 희석 QC 및 일반 희석 | `parent_type`, `parent_id`, `step_no`, `source_preparation_id`, `source_volume_value/unit_code`, `diluent_volume_value/unit_code`, `output_concentration_value/unit_code` |
| `bda_chromatography_condition` | LC 조건 | `study_id`, `column_id`, `mobile_phase_text`, `flow_rate_value/unit_code`, `run_time_value/unit_code`, `injection_volume_value/unit_code`, `oven_temp_value/unit_code`, `other_conditions_json` |
| `bda_ms_condition` | MS 공통 조건 | `study_id`, `instrument_id`, `source_temp_value/unit_code`, `ion_spray_voltage_value/unit_code`, `gas_values_json`(각 측정값별 단위코드 포함), `ion_mode`, `other_conditions_json` |
| `bda_ms_transition` | 분석물질/ISTD 전이 | `ms_condition_id`, `compound_role`, `q1_value/unit_code`, `q3_value/unit_code`, `dp_value/unit_code`, `ep_value/unit_code`, `ce_value/unit_code`, `cxp_value/unit_code` |
| `bda_pretreatment_section` | 전처리 시나리오/구간 | `study_id`, `section_code`, `section_name`, `protocol_target_section`, `approval_status`, `order_no` |
| `bda_pretreatment_step` | 전처리 개별 단계 | `section_id`, `step_order`, `step_type`, `content_template`, `include_in_protocol`, `target_section_code`, `cross_ref_key`, `approval_status` |
| `bda_pretreatment_variable` | 단계 내 단일 수치 원천 | `step_id`, `var_key`, `source_field_path`, `literal_value`(예외만), `value_decimal`, `unit_code`, `is_derived` |
| `bda_common_code_group`, `bda_common_code`, `bda_unit_alias` | 코드·단위 | §4 참조 |
| `bda_formula_version` | 승인 계산 정의 | `formula_code`, `version`, `expression_spec`, `rounding_mode`, `scale`, `status`, `approved_by/at` |
| `bda_template` | DOCX 템플릿 메타 | `document_type`, `template_version`, `form_no`, `effective_date`, `source_file_id`, `status` |
| `bda_template_binding` | 영역별 문서 매핑 | `template_id`, `tag_key`, `source_path`, `scope`, `binding_type`, `validation_rule`, `format_rule`, `required_flag`, `repeat_key`, `sort_order` |
| `bda_document_draft`, `bda_document_version` | 미리보기·산출물 버전 | `study_id`, `template_id`, `status`, `file_hash`, `storage_ref`, `snapshot_ref`, `validation_run_id`, `generated_by/at` |
| `bda_document_snapshot` | 생성 근거 고정 | `document_version_id`, `source_json`, `unit_catalog_snapshot`, `formula_version_snapshot`, `template_hash`, `render_engine_version` |
| `bda_import_batch`, `bda_import_candidate` | 후보 가져오기 | `study_id`, `file_hash`, `parse_status`, `candidate_path`, `suggested_value`, `warning`, `decision`, `confirmed_by/at` |
| `bda_validation_run`, `bda_validation_issue` | 계산/매핑 검증 | `study_id`, `ruleset_version`, `severity`, `field_path`, `expected/actual`, `message`, `blocking` |
| `bda_audit_log` | 변경/접근 감사 | `actor_id`, `event_type`, `entity/id`, `before_hash`, `after_hash`, `occurred_at`, `request_id` |

### 5.1 고유성·무결성

- Study No.는 기관/조직 스코프의 명시적 UNIQUE를 적용하고 형식은 접미사 `_TAM_FV` 등을 허용하도록 **관리자 설정식 정규식**으로 구현. 정확한 정규식은 업무 승인 전 임의 확정 금지.
- `protocol_no`는 Study No.와 별개 저장. 버전 문자열은 문서 버전 테이블에서 독립 관리.
- `bda_preparation`의 이름은 전역 유일하지 않음. `(study_id, kind, series, solution_name, ...필요시 순서)` 범위 내 중복 검토; 원료 참조는 이름이 아니라 `parent_preparation_id`로 연결.
- 미활성 기관·사용자·장비·단위의 신규 과제 선택 금지; 기존 문서 재현에는 스냅샷 활용.
- lot와 내부 관리번호는 **별도 컬럼**; 상호 관계를 1:1이라고 가정하지 않음(업무 승인 H-06).
- 템플릿 태그가 참조하는 `study.analyte_display_name`, `study.facility`, `study.qc_levels[]`, `study.reagents[]`는 각각 `bda_study_method`+`bda_analyte`, `bda_study_organization`, `bda_qc_level`, `bda_study_material` 또는 `bda_reagent_preparation`으로 확정적 경로를 등록한다. 매핑 런타임에서 임의 SQL이나 스크립트 평가 금지.

## 6. Word 매핑/렌더링 계약 [F]

### 6.1 대상 영역

- 표지/본문 문단/본문 표/머리글/바닥글/표 머리글/중첩 표/조건부 절/자동 목차·쪽번호/그림 대체텍스트 및 메타데이터.
- 첨부 샘플 Word는 1 section, 기본 머리글·바닥글 형태. 엔진은 first/even/section별 영역도 스캔하도록 설계.
- 기존 `!!!항목!!!` 및 내부적으로 여러 run으로 분리된 텍스트를 모두 탐색·치환하고, 신규 템플릿은 Word Content Control(SDT) 또는 고유 태그를 우선 고려. 교차 run을 안전하게 처리하면서 서식 유지.
- 숨은 `!!!그림설명!!!`을 포함하여 DOCX ZIP XML 속성 전체에서 미치환 기호를 검사. **본문 16곳, 바닥글 1곳**, 이미지 대체텍스트 두 위치가 XML상 4회 표기된다는 검토 근거를 반영. 일괄 횟수 대신 **최종 모든 관련 XML의 잔존 0건**이 기준.

### 6.2 매핑 유형

| 유형 | 예시 | 소스/처리 |
|---|---|---|
| `SCALAR` | 표지 Study No., Protocol No., 분석물질 | `bda_study`, `bda_study_method` |
| `MASTER_SNAPSHOT` | 기관명·주소·전화, 분석책임·운영책임 | 과제별 선택 관계 + 생성 시점 스냅샷 |
| `TEMPLATE_META` | 양식번호, 시행일, 고정 문구 | `bda_template` |
| `REPEAT_TABLE` | 표준품·시약·표준원액·검량·QC | 관련 상세 테이블, 승인된 정렬·반복 조건 |
| `DYNAMIC_HEADER` | `Volume of 50% acetonitrile`, 농도 `(ng/mL)` | 표 헤더에 사용된 용매/단위 마스터 표시값 |
| `CONDITIONAL_BLOCK` | 병용약물효과, 전혈 안정성, 안정화제 | 과제 조건 + 승인된 템플릿 규칙 |
| `FORMATTED_TEXT` | `Tamsulosin의`, `tamsulosin을`, 한/영 매트릭스 | 승인 사전+한글 조사 엔진, 필요 시 한글명 발음 override |
| `PRETREATMENT_SECTION` | 전처리 단계별 출력 위치 | 단계의 `include_in_protocol`, `target_section_code`, `cross_ref_key` |
| `DOCUMENT_FIELD` | 목차·쪽번호 | 렌더 후 Word 호환 엔진에서 갱신/검수 |

### 6.3 매핑 예시

| 템플릿 키 | 원천 경로 | 적용영역 |
|---|---|---|
| `study.study_no` | `bda_study.study_no` | 표지, 본문 |
| `study.protocol_no` | `bda_study.protocol_no` | 표지, 머리글 |
| `study.specimen_test_no` | `bda_study.specimen_test_no` | 관련 본문 |
| `study.service_code` | `bda_study.service_code` | 필요한 영역 |
| `facility.name` / `facility.address` / `facility.phone` | 과제별 기관 스냅샷 | 표지, 본문, 바닥글 |
| `person.analysis_lead` / `person.analyst` / `person.operations_lead` | 과제별 역할/사용자 스냅샷 | 서명란, 분석관련자 |
| `method.analyte_display_name` | `bda_study_method.analyte_id`→`bda_analyte` | 제목, 머리글, 본문 |
| `method.injection_volume` | LC 조건 구조화 필드 | LC 표, 검량선 문장, 전처리 단계 |
| `template.form_no`, `template.effective_date` | `bda_template` | 바닥글 |
| `method.qc_levels[]`, `method.reagents[]` | `bda_qc_level`, `bda_study_material` | 반복표 |

- `form_no`/`effective_date`를 과제 테이블에 복제하지 않는다.
- 동일 값은 여러 곳에 **단일 필드 경로**로 바인딩. 주입량(샘플 Word 5 μL vs Excel 4 μL)은 자동 합치지 않고 충돌 경고로 표시.
- 표제명 `LC/MS/MS를 이용한 사람 혈장 중 ...` 같은 제목은 문구/조사/분석물질/매트릭스 템플릿으로 결정적으로 조립. AI는 값 확정에 관여하지 않음.
- 표 7 시약 정렬은 Word 샘플의 알파벳순을 *권장*하나 문서 타입별 승인된 정렬 규칙이 우선. Methanol 등 조건부 시약은 용도/포함조건의 명시적 값으로 처리.
- 표 10/11 등의 복수 헤더·병합 셀, 표 안의 중첩 표 및 조건부 반복행은 PoC 필수.

## 7. 전처리 단계 출력 [F: 구조 / H: 각 구간 규칙]

- 단계 텍스트에 `100 μL`, `5 μL`, rpm, 분/초 등을 자유 문장으로 **중복 저장하지 않는다**. `content_template`에서 `${assayVolume}`, `${injectionVolume}` 등 승인된 구조화 변수 참조를 사용.
- 단계별 `step_type`(ALIQUOT/ADD/MIX/CENTRIFUGE/INJECT/RECORD 등), `include_in_protocol`, `target_section_code`를 관리하며 과제별 또는 양식별 승인한다.
- 주입 단계는 실제 Word처럼 전처리 절이 아닌 '검량선 작성' 절로 이동할 수 있다. `cross_ref_key`로 내보낸 제목/번호와 참조를 함께 갱신.
- 단계 번호는 Excel의 음수 셀 값이 아니라 보여야 할 의미상 단계/출력 구간에 따라 별도로 생성.
- **불허:** 전체 구간에 일괄 '1~8단계' 규칙 적용.
- 검토상 일반 전처리에는 안내문 '(1)~(8)', 안정성 구간에는 안내문 '(1)~(9)'와 실제 Word의 1~4단계가 상충한다. **구간별 기준 확정(H-05)** 전에는 해당 절의 승인 문서 생성 차단; 임시 미리보기에는 '미확정' 표시.

## 8. 계산/검증 엔진 [F: 아키텍처 / P: 개별 공식]

### 8.1 분리된 책임

1. **입력 관리자:** 과제·마스터·사용자 확정 데이터 저장.
2. **검증/계산 서비스:** 단위 변환, 수식 계산, 희석 계보, 품질규칙, 경고 및 차단 판정 수행. 모든 결과는 `formula_version`과 규칙 버전으로 고정.
3. **Word 생성기:** 계산 완료된 `render_model`만 읽고 문자열·표·서식 렌더. 도메인 재계산 금지.
4. **후처리 검증기:** 전체 XML 태그·목차·쪽번호·형식/누락 검사 및 Word 엔진 렌더 비교.

### 8.2 검증 대상 공식(승인 전 활성화 금지)

- 용액 희석 후보식: `C_final = C_source × V_source/(V_source+V_diluent)`; 분모가 전체 실제 최종부피인지, 부피 가산 가정·특수 제조 절차 예외는 전문가 승인 필요.
- 검량/QC 후보식: `C_matrix = C_working × V_spike/(V_spike+V_blank_matrix)`; 조제 방식(최종 매트릭스 부피 기준 여부)에 따라 다를 수 있음. **원액 농도/단위·스파이크·공매트릭스 부피 일치**를 자동 검증하도록 구조 마련.
- 다단 희석 QC: `bda_dilution_step`을 순서대로 계산하고 원료 참조 ID 및 단계 간 일관성 확인.
- 칭량 보정식: `칭량량 × 분자량 비 × 순도 보정 × 수분 보정`은 예시 공식; 정확한 변수, 곱/나눗셈 방향, 기준 정의는 `formula_version`의 승인 기록 필요.
- 정밀도/반올림: `BigDecimal` 사용, 수치 산출은 원본 정밀도 보존, 출력 자리수/반올림 모드/표현 규칙은 **승인된 시스템 규칙**에서만 취득. Excel 셀 표시서식은 근거가 아니다.
- 사용 단위는 코드 스냅샷의 차원/환산을 기준으로 처리; 하드코딩 없음.
- Excel 82행/117행의 원료 이름-계산 불일치는 샘플 회귀 테스트로, 입력 후보 분석 결과에 REVIEW 생성. 수식을 가져오거나 확정값으로 저장하지 않음.

### 8.3 차단 원칙

`BLOCK`: 필수 필드 미입력, 미활성 기관·사용자, 미매핑 UNIT, 차원 불일치, 미승인 공식/전처리 규칙, 원료 참조 미해결, 수식 불일치, 태그 잔존, 목차/쪽번호 검증 실패(최종 발행 시), 문서 템플릿 미승인.

`REVIEW`: Excel 후보와 기존 확정값 충돌, 참고자료 내 수식 참조 불일치, 템플릿 지원 대상 밖 선택 항목, 의심스러운 값. REVIEW는 사용자 확인/해소를 기록하고, 치명적 검증 실패의 우회 수단이 될 수 없음.

## 9. Word 출력/문서 생명주기 [F]

- 사용자 입력 확정 → 사전검증 → 스냅샷 생성 → DOCX 미리보기(DRAFT 워터마크/상태 표시) → 검토/수정 → 최종검증 → 승인된 버전 발행 → 변경 시 다음 버전.
- 스냅샷: 과제/기관/인력/조건/장비/LOT/UNIT 표시·환산값/수식버전/템플릿 해시/엔진 버전 및 포함·제외 조건과 정렬 규칙.
- Word 발행 후 관련 마스터 수정은 **기발행본 불변**. 재생성은 새로운 문서 버전·변경사유 필수.
- Apache POI XWPF는 본문 렌더에 활용할 수 있으나 목차와 쪽번호 재계산 기능을 보장하지 않음. Word/호환 렌더 엔진을 통한 필드 업데이트 및 PDF/페이지 시각 검수 PoC를 릴리스 조건으로 설정.
- DOCX ZIP 내부 검사: `word/document.xml`, `header*.xml`, `footer*.xml`, `comments*.xml`(있으면), `drawing` 및 `docPr` 대체텍스트 등 대상. 잔존 플레이스홀더와 XML 구조 이상을 검사.
- 템플릿 수정·발행 권한 분리. `DRAFT`/`REVIEW`/`APPROVED`/`RETIRED` 템플릿 상태와 승인자·일시 관리.

## 10. 화면/권한/보안 [F]

### 10.1 화면

| 화면 | 필수 기능 |
|---|---|
| 과제 등록/조회 | Study No. 고유성, Protocol No., 시험번호·용역코드, 기관/사용자 선택, 일정, 문서 타입 |
| 분석정보/방법 입력 | 분석물질·ISTD·매트릭스·항응고제·검량/QC·조건·반복행 |
| 마스터 관리 | 기관·사용자·시약·표준품·로트·장비·UNIT 및 별칭, 활성 이력 |
| Excel 가져오기 | 업로드·파싱 결과·입력 후보·충돌 비교·확정(1건/일괄) |
| 템플릿/매핑 관리 | DOCX 등록, 범위·태그 경로/검증규칙/조건/반복표/버전 |
| 문서 미리보기/발행 | 사전 검증 결과·미해결 경고, 버전 이력·다운로드 |
| 검증/감사 조회 | 규칙 결과·결정 근거·변경 전후/사용자/일시/파일 해시 |

### 10.2 보안

- 최소권한: 관리자, 마스터 관리(승인 권한은 정책 확정 필요), 과제 편집자, 검토자, 문서 승인/발행자, 열람자 구분.
- 마스터 수정, Import 확정, 계산 규칙 승인, 문서 발행 이벤트 불변 감사 추적; 동시 수정은 `row_revision`으로 차단.
- 업로드 파일 및 생성 파일을 승인된 저장소에 권한 제어하여 보관하고 전송 암호화 적용. 악성 문서·확장자 위장·파일 크기 및 Zip Bomb/외부 연결 리스크 제한.
- 데이터 보존기간, 암호화 키, 관리자·승인 역할 분리 방식은 사내 정책 및 QA 검토를 거쳐 운영 설정으로 확정한다.
- 서명란에 책임자 이름을 출력하는 기능과 Part 11 전자서명은 별도 개념. 실제 전자서명 적용은 별도 URS/CSV 범위 승인 필요.

## 11. 수용 기준(AC) [F: 시험 정의 / H: 해당 업무 규칙 승인]

| ID | 우선 단계 | 수용 기준 | 판정 방식 |
|---|---|---|---|
| AC-01 | 1a | Study No. 유일성 및 기관·사용자 활성 검증; 접미사 포함 식별자 처리 | 유효/중복/비활성 시나리오 |
| AC-02 | 1a | 표지/본문의 과제·기관·사용자·일정이 확정 입력과 일치 | 태그 단위 대응표 |
| AC-03 | 1a | 머리글/바닥글에 Protocol No., 기관, 양식번호·시행일 정확 매핑 | DOCX XML + 시각 비교 |
| AC-04 | 1a | 본문·표·머리글·바닥글·이미지 대체텍스트 등 **미치환 `!!!` 0건** | ZIP XML 전체 검색 |
| AC-05 | 1b | 계보 참조/희석 계산 정확성; 82/117행 유형 경고 검출 | 승인 공식 입력 세트 및 불일치 샘플 |
| AC-06 | 1b | 검량·QC 농도/첨가량/공매트릭스·2단 희석 QC 계산/출력 일치 | 계산 독립 시험 + Word 비교 |
| AC-07a | 1b | 일반 전처리: 승인된 구간별 포함 단계·상호참조/목적 절 출력 | 구간별 승인 샘플 |
| AC-07b | 1b | 안정성 전처리: 승인된 구간별 포함 단계·결번/공란·주입 위치 처리 | 구간별 승인 샘플 |
| AC-08 | 1b | UNIT 별칭 매핑 결과 미해결 0건, 모든 수치 필드의 차원 일치 | 미매핑·오매핑 음성 시험 |
| AC-09 | 1b | 단위 환산은 코드 기준, 생성 시 단위 스냅샷 고정 | 변경 전후 재현 시험 |
| AC-10 | 1b | 표 2행 병합 머리글/중첩 표/가변 행 및 용매명 헤더 정확 | DOCX 구조/시각 비교 |
| AC-11 | 1b | 병용약물·전혈 안정성·안정화제 조건부 구간 완전 포함/제외 | 조건별 회귀시험 |
| AC-12 | 1b | 주입량/사용 혈장량 등 동일 구조화 수치는 모든 위치에 일관되게 출력 | 다중 바인딩 검사 |
| AC-13 | 1b | 승인 공식·반올림 버전과 계산 로그 일치; 미승인 수식은 발행 차단 | 버전/오류 시험 |
| AC-14 | 1b | 목차/쪽번호 갱신, 표지 및 전체 페이지 렌더 시각 검수 | Office 호환 결과 비교 |
| AC-15 | 1a/1b | Excel 제안값은 확정 전 정식 테이블 변경 0건; 결과열/수식 값 미반입 | Import 전후 DB 비교 |
| AC-16 | 1a | 템플릿 버전/문서 버전/생성 스냅샷·해시 및 변경 감사 추적 | 재생성/마스터 변경 시험 |
| AC-17 | 1a | 악성/대형/위장/외부참조 파일 거부 및 접근 권한 제어 | 보안 음성 시험 |
| AC-18 | 1b | 시약 표 정렬 및 조건부 Methanol 등 포함 규칙 준수 | 승인 템플릿 대비 확인 |
| AC-19 | 1a/1b | 미입력/미승인 조건·미활성 마스터 상태에서 최종 발행 차단 | 상태 전이·권한 시험 |
| AC-20 | 1b | 동일 과제 **승인 입력 세트↔최종 Word** 골든 데이터 비교 | 정답 쌍 회귀시험 |

**통과 기준:** 각 게이트 필수 AC가 전부 PASS이고 BLOCK 이슈 0건, 승인/테스트 증적이 남아야 함. 골든 쌍이 없는 G2a는 기술 범위만 통과 가능. G2b는 업무별 승인 규칙과 골든 세트 필요.

## 12. 게이트·승인 절차 [F]

| 게이트 | 확정 내용 | 통과 조건 |
|---|---|---|
| G0 | 원천 사실/데이터 사전과 범위 | 원본 파일 해시 및 차이 목록 기록, 문서 타입 지정 |
| G1 | 데이터 모델·권위 원천·단위 및 매핑 아키텍처 | F 결정 반영, 누락 경로/컬럼 0건 |
| **G2a** | 표지·기관·사용자·일정·템플릿 메타, 기본 Word 렌더 | AC-01~04, AC-15~17 중 1a 적용, AC-19 통과. 동일 과제 Excel-Word 쌍 불요 |
| **G2b** | UNIT/공식/검량·QC/LC-MS/전처리·가변 표/목차 | 업무 책임자 승인 규칙, AC-05~14, AC-18~20 통과; 골든 세트 필요 |
| G3 | 배포 및 CSV/QA 검토 | URS/FS/RTM, 시험 증적, 미결 편차, 변경 영향 검토, 배포 승인 |

- G2a 통과를 G2b 자동 승인으로 간주하지 않는다.
- 추가 자료가 제출되면 변경 요청→데이터 출처 평가→매핑 차이 분석→영향평가→승인→마이그레이션/테스트→템플릿 및 규칙 버전 갱신 순으로 반영한다.
- `H` 항목은 **무응답을 동의로 간주하지 않는다.** UI 및 공통 저장구조 개발은 가능하지만 해당 계산/출력·최종 발행은 통제한다.

## 13. 미결정 항목 및 개발 기본안(Decision Register)

| ID | 구분 | 검토 문서의 미결 질문 | 기본 제안/보류 범위 | 승인 주체(제안) | 필요한 증적 |
|---|---|---|---|---|---|
| H-01 | F 기본안의 운영 승인 | USTV 공통코드 재사용 여부 | **BDA 독립 UNIT 테이블** 채택; USTV 직접 참조 금지 | 개발책임자/시스템 소유자 | ADR/DB 경계 검토 |
| H-02 | F 기술 기본안 | 복합 단위 분리 여부 | **단일 코드+차원** 채택; 복합 계산 예외 시 확장 | 개발책임자+분석실 | 단위 목록/환산 테스트 |
| **H-03** | H | UNIT 코드 관리 책임·신규 단위 승인 절차 | 승인 전 신규 코드 발행 차단 | QA/분석사업실 | 운영 SOP/권한 정의 |
| H-04 | F 입력 범위 / 확장 승인 | Import 대상 입력값만 읽기 확정 여부 | **칭량/원료/첨가/희석/용매만 제안**, 결과값·수식 배제 | 분석사업실 | 시트-필드 매핑 승인 |
| **H-05** | H | 안정성 구간 전처리 포함 단계(1~4 vs 1~9) | 절별 `include_in_protocol`과 출력 위치 등록; **현재 범위 미확정** | 분석책임자 | 동일 과제 승인 계획서/단계표 |
| **H-06** | H | 표준품 관리번호와 Lot 관계 | 별도 필드, 관계 1:1 가정 금지 | 표준품 담당/분석책임자 | SOP 및 실데이터 예시 |
| **H-07** | H | 칭량·희석·검량/QC의 계산 공식/정밀도/표시 규칙 | 승인된 `formula_version` 없으면 해당 출력 불가 | 분석책임자/QA | 계산 규칙표 및 예시 정답 |
| **H-08** | H | Word 시약 정렬·조건부 섹션 및 표현 규칙 | 템플릿 규칙 설정 가능, 배포 전 확정 | 분석책임자/템플릿 소유자 | 승인된 표·문단 샘플 |
| **H-09** | H | 파일 보존·암호화·삭제 및 문서 승인 권한 | 정책 외 임의 기간/권한 확정 금지 | 시스템 소유자/QA/보안 | 운영·CSV 정책 |
| **H-10** | H | 실제 출력 대조 자료 | 동일 과제의 승인 시스템 입력 세트 + 최종 Word 필요 | 분석사업실 | 골든 쌍, 테스트 서명 |

## 14. 구현 순서/개발 산출물 [F]

1. **설계 기준선:** 이 문서 + 필드 사전 + 결정 기록(ADR) + 템플릿 태그 맵 + AC-RTM.
2. **독립 프로젝트 골격:** BDA 자체 DB/공통코드/사용자·권한 및 감사 기능; 기존 USTV 코드 구조는 참고만 하고 런타임 의존성은 두지 않음.
3. **1a:** 과제/기관/역할/템플릿 메타 CRUD, 바인딩·스냅샷·미리보기·발행 상태·header/footer PoC.
4. **1b 사전:** UNIT/동의어/소재·로트/조제·QC·LC/MS 데이터 모델과 Excel 제안값 Import.
5. **업무 규칙 승인:** 전처리 구간, 공식, 반올림, 정렬, Lot 관계 및 단위 승인자 확정.
6. **1b 구현:** 독립 계산/검증 → 구조화 `render_model` → Word 가변표/조건부 블록 → 목차/페이지 후처리.
7. **회귀 검증:** 샘플 Excel 오류 경고, 동일 과제 골든 세트 Word 비교, 변경/이력/보안 시험, RTM/QA 검토.

## 15. v0.2 검토 5건 반영 추적

| 검토 우선 항목 | v0.3 반영 위치 | 상태 |
|---|---|---|
| 1. 전처리 구간 일반화 위험 | §7, §11 AC-07a/07b, H-05 | 구조 확정 / 구간 승인 보류 |
| 2. 수치 중복 보관 | §5 변수 테이블, §6 단일 바인딩, §7 | 확정 |
| 3. 계산/출력 컬럼 부족 | §4~5 prep/lot/calibration/qc/dilution/LC-MS | 확정 |
| 4. 미정의 태그 엔터티/컬럼 | §5~6 조직/방법/시약/QC/binding | 확정 |
| 5. v0.1 필수 요구·신규 방침 누락 | §2~4, §9~12 Import·보안·검증/게이트 | 확정 |

### 최종 결론

**v0.3은 공통 데이터 모델, 사용자 입력/마스터 구분, Excel 제안값 흐름, 단위 및 문서 매핑/버전 엔진의 구현 기준선으로 확정한다.** 단, H-03/H-05~H-10의 업무·운영 승인과 G2b 시험 증적 전에는 자동 생성된 완성 문서를 '최종 확정' 또는 '규제 검증 완료'로 발행하지 않는다.

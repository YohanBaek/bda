# BDA 통합 문서 자동생성 설계 v0.4 — 실제 검체분석 계획서 템플릿 적용

- 기준일: 2026-11-24
- 상태: **기술 설계 기준선(F) / 업무 매핑 및 출력 검증은 승인 게이트 적용(P/H)**
- 대상 시스템: `bda.` (Bioanalytical Document Automation & Intelligence)
- 새 문서 유형: `SAMPLE_ANALYSIS_PROTOCOL` (검체분석 계획서, SAP)
- 추가된 **실제 Word 템플릿**: `BPF-ANA-D-031_05 분석계획서_발효일 2026.04.30.docx`
- 원본 템플릿 식별: `BPF/ANA/D/031_05`, Effective Date `2026/04/30`
- 기존 문서 유형: `METHOD_VALIDATION_PROTOCOL` (분석방법 검증 계획서, MVP) — 기존 v0.3의 범위·마스터·계산 구조 유지.

> 이 명세는 이전 `BDA_Method_Validation_Design_v0.3_Baseline.md`를 **대체하지 않고 확장**한다. 별도 서술하지 않은 공통 요구사항(UNIT/검증/감사/스냅샷/파일 보안/G2a·G2b)은 v0.3을 따른다. 해당 Word는 실무상 *양식 원본*이며, 예시 값(빨간색 글씨·`[]`·`***`·`or` 선택지)을 **실제 값으로 확정한 문서가 아니다.** 원본을 수정하지 않고 등록·버전·해시로 보존한다.

## 1. 현물 템플릿 조사 결과 [F]

| 항목 | 실제 파일 관찰 결과 | 처리 원칙 |
|---|---|---|
| 문서 성격 | `Sample Analytical Study Protocol`, 검체분석 계획서 | MVP용 `BPF/ANA/D/023_05`와 **별도 문서 유형** |
| 양식번호/시행일 | `BPF/ANA/D/031_05`, `2026/04/30` | **템플릿 메타**에서 읽고 출력 스냅샷에 저장. 과제번호와 혼동 금지 |
| 구조 | Word OOXML: 단일 섹션, 본문 표 **23개** | 표 위치는 검증 시 보조 정보; **테이블 인덱스만으로 바인딩 금지** |
| 머리글 | `Sample Analytical Study Protocol No.` / `Analytical Compound` / 기존 회사 로고 | 헤더 문구와 그림은 템플릿 부품을 최대한 보존하며 과제·물질 필드 치환 |
| 바닥글 | `Page`, 양식번호, 발효일, 회사 영문명 | 필드/쪽번호·바닥글 서식 보존, 양식 메타·기관 스냅샷 연계 |
| 표지 | 분석명, 임상시험명, Study No., Clinical Study No., Protocol No., 분석의뢰자, 기관 | 서로 다른 식별번호를 **분리 필드**로 저장 |
| 본문 | 검체분석 목적, 기관·분석책임자, 서명, 일정, 매트릭스, 분석방법, 검체 처리·운송, 검량/QC, ISR 등 | 프로젝트/마스터/시험정보/반복행/조건부 선택지로 분리 |
| 원본 값 | `Analyte`, `DDS**-6**AN`, `[임상센터 명]`, `yyyy/mm/dd`, `or`, `***` 등 | **치환 후보**. 적색 서식만으로 전부 판정하거나 자동 승인 금지 |
| 목차 | 문서 내 기존 5장 목차와 페이지 숫자 | 편집 후 실제 문서 기준 갱신 필수; 정적 페이지만 믿지 않음 |
| 회사/로고 | `INVITES BIOCORE`, 국문 기관명, 로고 표시 | 기관 마스터 및 `template_asset`의 승인 로고로 관리; 원본 우선 보존 가능 |

검토에 사용한 자료는 이전 MVP Word와 다른 시험 유형이다. 따라서 같은 `study_id` 아래에 여러 `document_type`을 생성할 수 있지만, **SAP에 MVP 필드를 무조건 강제하면 안 된다.** 연결되는 FV/PV 문서는 승인된 관련 문서 참조로만 인용한다.

## 2. 문서 유형별 템플릿 등록 [F]

### 2.1 문서 마스터

| 코드 | 표시명 | 원본 Word | 상태 |
|---|---|---|---|
| `METHOD_VALIDATION_PROTOCOL` | 분석방법 검증 계획서 | `BPF/ANA/D/023_05` 계열 실제 사례 및 승인 양식 확인 필요 | 기존 v0.3 유지 |
| **`SAMPLE_ANALYSIS_PROTOCOL`** | **검체분석 계획서** | **`BPF-ANA-D-031_05 분석계획서_발효일 2026.04.30.docx`** | **이번 등록 대상** |
| `METHOD_VALIDATION_REPORT` | 분석방법 검증 보고서 | 미제공 | 구조만 예약; 작성·출력 불가 |
| `SAMPLE_ANALYSIS_REPORT` | 검체분석 보고서 | 미제공 | 구조만 예약; 작성·출력 불가 |

### 2.2 템플릿 테이블 계약

- `bda_document_type`: `code`, `display_name_ko/en`, `enabled`, `description`.
- `bda_document_template`: `document_type`, `form_no` (`BPF/ANA/D/031_05`), `effective_date` (`2026-04-30`), `template_revision`, `status` (`DRAFT/REVIEW/APPROVED/RETIRED`), `storage_object_id`, `sha256`, `file_name`, `section_count`, `approved_by/at`, `valid_from/to`.
- `bda_template_asset`: `template_id`, `asset_role` (`HEADER_LOGO`, `FOOTER_LOGO` 등), `organization_id` (옵션), `storage_object_id`, `sha256`.
- `bda_template_binding`: `template_id`, `binding_key`, `target_scope` (`COVER/HEADER/FOOTER/BODY/TABLE/CELL/ALT_TEXT`), `target_locator_type` (`SDT_TAG/BOOKMARK/TEXT_ANCHOR/TABLE_ANCHOR`), `target_locator`, `entity_path`, `binding_type`, `format_code`, `validation_rule`, `required_when`, `section_key`, `sort_order`, `status`, `confirmed_by`.
- `bda_template_section`: `template_id`, `section_key`, `anchor_start/end`, `condition_expression_id`, `approved_content_profile`.
- `bda_template_release_test`: `template_id`, `test_case_id`, `result`, `evidence_object_id`, `verified_by/at`.

**등록 시각적 품질 보존 원칙:** 원본 Word를 그대로 기초로 사용. 최초 등록한 파일은 불변으로 보관하며, 치환 친화적 **내부 작업 사본**에만 content control(SDT)/bookmark를 부착할 수 있다. 내부 작업 사본의 섹션/표/페이지 스타일이 원본과 다른지 비교 후 승인한다. 원본이 색상으로 지시한 입력 안내문은 최종 생성본에 남기지 않는다.

## 3. 실제 Word 영역별 1차 매핑 카탈로그 [F: 데이터 귀속 / P: 실문구·위치 최종 승인]

| Word 실제 영역 | 표시·입력 예시 | `entity_path` (제안) | 입력/관리 형태 | 검증 |
|---|---|---|---|---|
| 표지/머리글 | `Sample Analytical Study Protocol No.` | `study_document.protocol_no`, `study_document.version_no` | **과제 문서별 입력** | 번호·버전 유효성 |
| 표지 | `Sample Analytical Study No.` | `study.study_no` | **과제 등록** | 조직·문서별 중복 검증 |
| 표지 | `Clinical Study No.` | `study.clinical_study_no` | **과제 등록** | 별도 번호 저장, 예시값 사용 금지 |
| 표지 | `Clinical Study Title` | `study.clinical_study_title` | 과제 직접 입력 / 임상 연계자료 추후 참조 | 긴 제목 줄바꿈 검증 |
| 표지/1.1 | `[종] [생체 매질] 중 Analyte` | `study_method.species_code`, `matrix_code`, `analyte_id` | 분석물질 마스터 + 과제 설정 | 국·영문·조사 변형 |
| 표지/2.1/서명 | `[분석의뢰자명]` | `study_organization[SPONSOR].snapshot.*` | **기관 마스터 선택** | 활성·주소·연락처 |
| 표지/2.2/서명/바닥글 | `인바이츠바이오코아㈜` 등 | `study_organization[TEST_FACILITY].snapshot.*` | **검체분석기관 마스터** | 국/영문명·주소·전화·웹 |
| 2.3/서명 | 분석책임자 성명·주소 | `study_user[ANALYSIS_DIRECTOR].snapshot.*` | **사용자 선택/과제 역할** | 활성·역할·소속 |
| 서명 | 운영책임자·의뢰기관 대표이사 | `study_user[OPERATIONS_DIRECTOR]`, `study_signatory[SPONSOR_SIGNATORY]` | 사용자 선택 또는 승인된 과제별 서명권자 정보 | 서명 공란과 서명 이미지 구별 |
| 1.2/6/References | FV/PV Method Validation Study No. | `study_related_document[VALIDATION_FV/PV]` | 승인된 연계 문서 선택/필요 시 입력 | 없을 경우 미확정 차단 여부 업무 승인 |
| 1.3/1.4 | 시험·대조물질 IUPAC/CAS | `study_material_role` → `material_master` | 물질 마스터 선택 + 예외 입력 | `해당사항 없음`은 승인 상태값 |
| 4장 | 분석개시/실험개시/실험종료/분석종료 | `study_schedule.*` | 과제 일정 직접 입력 | 날짜 선후 관계 |
| 6장/표 4 | ISTD, matrix, anticoagulant, stabilizer, extraction, mode | `study_method.*` | 과제 분석조건 + 승인 공통코드 | 여러 본문 위치 간 일치 |
| 표 4 | 사용 검체량, 농도단위, 회귀·가중치, 검량 범위, QC | `study_method.assay_volume_*`, `unit_code`, `calibration_levels[]`, `qc_levels[]` | 숫자+단위/반복행/코드 | 단위 차원/검량·QC 일치 |
| 7.1 | 표준품·ISTD Lot, 순도, 수분, 분자량, 구조·제조사·보관조건 | `study_material_lot[]` → `material_lot` | **마스터+Lot 선택**, 필요 시 과제 입력 | Lot-관리번호 관계, 수치 검증 |
| 7.2 | 시약 4열 표 | `study_reagent[]` | 시약 마스터 + 과제 목록 | 표 정렬·시험별 포함 조건 |
| 7.3/7.4 | 매트릭스, 항응고제, 검체 보관 | `study_sample_matrix`, `sample_logistics.*` | 코드 + 과제별 입력 | 시험/분석시료 내용 구별 |
| 7.4 | 임상센터, 채혈일정, 검체 이송, 입고 예정/실제, 예상/실 검체 수 | `study_clinical_site[]`, `sample_logistics`, `sample_collection_timepoint[]` | 기관 마스터 및 **반복/단순 입력** | 미래 예정/실제 상태 구별 |
| 7.4.9 | 0 hr, 5 min ... 채혈 시점 표 | `sample_collection_timepoint[]` | **반복 시간 + UNIT 코드** | 시간 축 순서/중복/기수 |
| 7.5 | LC, MS/MS 모델·제조사·국가 | `study_instrument[]` → `instrument_master` | 장비 마스터 | 모델/호기/표시명 분리 |
| 7.6 | 시약 조제·보관·유효기간 | `study_reagent_preparation[]` | 조제 단계 구조화 반복 | 산출값·보관/유효기간 |
| 7.7 | Stock/Working 용액 표 | `study_preparation[]` | 원료 참조ID + 부피·농도 | 독립 계산·UNIT |
| 7.8 | 검량·QC 조제표 | `calibration_levels[]`, `qc_levels[]` | 반복행 | 혼합 비율·농도 계산 |
| 7.9 | 검체 처리·전처리 단계 | `pretreatment_section[]`, `pretreatment_step[]` | 승인 문장 템플릿+변수 | 단계별 출력 위치/공통 변수 |
| 7.10 | LC / MS conditions | `chromatography_condition`, `ms_condition`, `ms_transition[]` | 조건 값+단위/반복 | 이온화 방식별 조건부 표 |
| 7.11 | 데이터 처리, 유효숫자, 단위 | `study_data_processing_rule` | 규칙 마스터 선택+과제 설정 | 계산/표시 규칙 버전 |
| 8.1–8.5 | 직선성, QC, 재분석, 재적분, ISR 기준 | `study_acceptance_rule[]`, `sop_reference[]` | **승인된 규칙·SOP 마스터** + 과제 선택 | 자유 AI 생성 금지 |
| 10장 | 의뢰자 제공 자료 | `study_sponsor_deliverable[]` | 문서 유형 마스터 + 과제별 선택 | 필수 자료 여부 확인 |
| 11장 | 기록 보관·반송/폐기/기한 | `study_archive_policy`, `sample_retention_policy` | 승인 정책 마스터 + 과제별 선택 | `or` 대안이 최종본에 남지 않음 |
| 12장 | 참고문헌 | `study_reference[]` | 참고문헌/규정 버전 마스터+추가 입력 | 승인 연도·적용성 검토 |
| 머리글 | 기관 로고·분석물질·Protocol No. | `template_asset`, `study_method.analyte`, `study_document.protocol_no` | 로고 자산/동일 과제 스냅샷 | 이미지·대체텍스트·번호 검증 |
| 바닥글 | 양식번호/시행일/기관 영문명/페이지 | `template.form_no`, `template.effective_date`, `organization_snapshot.name_en`, Word PAGE 필드 | **템플릿 메타 + 마스터** | 페이지 실제 갱신 |

**중요:** 본 표의 `entity_path`는 **설계상 논리 경로**이다. 실제 문서에 해당 경로의 바인딩이 이미 구현되었다는 뜻이 아니다. 등록 단계에서 `.docx` 파트별 앵커/SDT/북마크 매핑을 확인해 `bda_template_binding`에 개별 레코드로 저장한다.

## 4. SAP 전용 추가 데이터 모델 [F: 테이블 역할 / P: 업무 필드 확정]

다음 테이블은 v0.3의 공통 `bda_study`, `bda_study_organization`, `bda_study_user`, `bda_organization`, `bda_user`, `bda_material_lot`, `bda_preparation`, `bda_calibration_level`, `bda_qc_level`, `bda_instrument`, `bda_chromatography_condition`, `bda_ms_condition`을 **재사용**한다. 다른 프로젝트(USTV/CRM) DB 직접 참조는 하지 않는다.

| 테이블 | 주요 컬럼 (예시) | 책임 |
|---|---|---|
| `bda_study_document` | `study_id`, `document_type`, `template_id`, `protocol_no`, `version_no`, `draft_revision`, `status` | 한 과제의 문서 종류별 번호·개정 관리 |
| `bda_study_clinical` | `study_id`, `clinical_study_no`, `clinical_study_title`, `design_summary`, `clinical_site_id` | 임상시험 식별·제목·시험디자인 |
| `bda_study_related_document` | `study_id`, `relation_type`, `related_document_id`(nullable), `external_ref_no`, `version`, `status` | FV/PV 등 관련 자료 인용 |
| `bda_study_signatory` | `study_id`, `role_code`, `organization_id`, `user_id`(nullable), `display_name_snapshot`, `approval_mode` | 기관 대표 등 서명권자; 서명 실행 기능과 분리 |
| `bda_study_material_role` | `study_id`, `role_code`, `material_id`, `lot_id`, `is_not_applicable`, `reason` | 시험물질/대조물질/내부표준물질 역할 |
| `bda_sample_logistics` | `study_id`, `clinical_site_id`, `collection_start/end`, `ship_expected_date`, `ship_actual_analysis_date`, `ship_actual_storage_date`, `sample_count_expected/actual`, `transport_method_code`, `temperature_value`, `temperature_unit_code` | 검체 채혈·이송·입고·보관 |
| `bda_sample_collection_timepoint` | `study_id`, `period_no`, `sequence`, `time_value`, `time_unit_code`, `display_override`(승인 시), `is_active` | 채혈 시점 반복표 |
| `bda_study_reagent_preparation` | `study_id`, `sequence`, `reagent_id`, `target_concentration_value/unit_code`, `final_volume_value/unit_code`, `storage_code`, `expiry_duration_value/unit_code`, `formula_version` | 이동상/세척액 등 조제 |
| `bda_study_sop_reference` | `study_id`, `sop_master_id`, `sop_version`, `used_in_section` | 재분석·재적분·ISR 등 SOP 인용 |
| `bda_study_acceptance_rule` | `study_id`, `rule_master_id`, `rule_revision`, `parameter_json`, `section_key`, `approved_by` | 기준문구·수치·적용 조건 |
| `bda_study_archive_policy` | `study_id`, `archive_facility_id`, `retention_trigger_code`, `retention_duration_value/unit_code`, `approved_policy_id` | 문서 보존·반송/폐기 정책 |
| `bda_study_reference` | `study_id`, `reference_master_id`, `display_order`, `version_label` | 관련 규정·가이드·참고문헌 |
| `bda_study_sponsor_deliverable` | `study_id`, `document_kind_code`, `required_flag`, `display_order` | 의뢰자 제공 자료 목록 |

규칙: 수치 항목은 `DECIMAL + unit_code`; 날짜·시간 상태(예정/실제)는 서로 다른 컬럼; 여러 값을 하나의 문자열에 포장하지 않는다. 관련 문서 번호·SOP 번호는 별도 마스터 키와 표시 스냅샷을 보유한다. 일부 항목이 향후 CTMS/EDC 등 원천에서 공급되더라도 **기존 논리 경로는 유지**하고 `source_adapter`·`source_type`만 추가한다.

## 5. 선택지·예시값 제거와 조건부 문단 [F]

첨부 Word에는 `EDTA-K2 / Sodium heparin`, `Protein precipitation / Liquid-liquid extraction / Solid phase extraction`, `ESI or APCI`, `Positive or Negative`, `[해당시 작성] / 해당사항 없음`, `(입고 전)/(입고 후)`, `or`로 갈라진 보관 문구와 ISR 상황별 대안 문단이 있다.

1. 원본의 선택지 텍스트는 최종 출력 문구가 아니라 **조건부 분기 명세 후보**로 취급한다.
2. `bda_template_section`에 조건별 승인 구간을 저장. 사용자가 승인된 선택지 하나를 고르면 해당 문단만 출력한다. 여러 값 동시 선택이 필요한 항목은 목록형으로 구현한다.
3. ISR 기준(`1000개 이하 10%`, 그 초과 시 다른 계산)과 `67%/±20%` 등 문구는 **원본에 기술되어 있으나** 별도의 업무 승인 없이 계산 구현하거나 최신 규제 기준으로 자동 갱신하지 않는다.
4. `Draft01`, `TBD`, `yyyy/mm/dd`, `[ ]`, `***`, 안내용 빨간색 텍스트, 중간의 대안 표시가 **출력에 남으면 검증 차단**. 다만 부정검증 리스트에 포함된 `*`는 실제 주석·곱셈기호를 훼손하지 않도록 토큰 문맥을 구분한다.
5. 본문 `analyte/analyte-2/analyte-3`는 시험물질이 한 개인지 다중인지에 따라 반복 출력. 단일 문자열 수동 치환으로 고정하지 않는다.
6. 실험 수행 부위와 임상센터(의뢰기관/분석기관과 다른 조직)는 `organization_role` 분리.

## 6. 실제 템플릿 치환 엔진 요구사항 [F]

### 6.1 매핑 위치

- DOCX `word/document.xml` 본문/표/텍스트박스, `word/header*.xml`, `word/footer*.xml`, `word/_rels`의 이미지 자산, 그림 대체텍스트, 탭·필드·중첩 표를 검사한다.
- 스타일·셀 병합·페이지 구분·표 폭·줄간격·서체·양식번호를 보존한다. `run`이 분할된 문자열을 단순 `run.text.replace`로 치환하지 않는다.
- 안정적인 바인딩 방식은 **SDT Tag 또는 Bookmark + 템플릿 바인딩 레지스트리**를 우선한다. 원본 DOCX에 SDT가 없다면 내부 작업 사본에 부착; 검색·치환은 PoC의 임시 수단만 허용한다.
- 임의 테이블 인덱스보다 **섹션 키 + 표 머리글 텍스트 + 앵커**를 우선한다. 동일한 표준용액 표가 반복되므로 종류(`analyte_stock`, `analyte_working`, `istd_stock`, `istd_working`, `calibration`, `qc`)까지 구분한다.
- 삽입 반복행은 원본 헤더 2행·병합 셀·단위 포함 제목(예: `Volume of [solvent-2] (mL)`)을 보존/수정하고, 최종 농도는 검증 엔진의 결과만 표시한다.
- PAGE/NUMPAGES/TOC 필드의 최신화는 지정된 문서 렌더링 검증 단계에서 수행; 실패 시 발행 차단. 매핑 엔진만으로 페이지 수를 예측하지 않는다.

### 6.2 생성 파이프라인

`APPROVED 템플릿 선택 → 과제 문서·마스터 스냅샷 생성 → 필수 입력/UNIT/SOP/조건부 선택 검증 → 승인 계산 결과 확정 → 임시 DOCX 복제 → SDT/반복행/조건부 구간/표지/헤더/푸터 바인딩 → DOCX 구조 검사 → 문서 렌더링(목차·필드 갱신) → PDF/페이지 시각 비교 → 검토자 승인 → 문서 버전 및 입력 스냅샷 보관`.

오류 처리: `BLOCK`(필수값/단위/규칙/잔존 치환표시/목차/본문 불일치), `REVIEW`(원천 값 불일치/확인 필요), `INFO`(형식 안내) 구분. 생성 실패 시 이전 승인 문서·템플릿 원본 수정 금지.

### 6.3 원본 Word 양식의 실제 표 구조

확인된 Word 표 23개(0부터 시작하는 기술상 인덱스; **운영 바인딩 키로 사용 금지**):

| 표 번호 | 구조 | 의미 |
|---|---|---|
| 0–2 | 2행×4열 | 분석책임자·운영책임자·의뢰자 서명 |
| 3 | 4행×2열 | 분석 일정 |
| 4 | 15행×2열 | Method Description |
| 5–6 | 각 10행×2열 | Standard Material / ISTD |
| 7 | 7행×4열 | 시약 목록 |
| 8 | 3행×7열 | 채혈 시점표 |
| 9 | 3행×4열 | LC/MS 기기 |
| 10 | 3행×5열 | 분석물질 Stock |
| 11–13 | 11/7/6행×5열 | 작업액 단계별 조제 |
| 14 | 2행×5열 | ISTD Stock |
| 15 | 5행×5열 | ISTD Working |
| 16–18 | 10/5/5행×6/6/9열 | 검량 및 QC 등 조제 데이터 |
| 19 | 8행×2열 | LC 조건 |
| 20–22 | 7/7/8행×2열 | 이온화 방식별 MS 조건(조건부 구간 검증 필요) |

위 표 구조는 **첨부 Word 원본 기준**이다. 운영 양식 개정으로 행/열이 변하면 새 템플릿 버전 및 바인딩 검증을 요구한다.

## 7. 화면 변경 [F]

- **과제 등록:** SAP/MVP 여부와 무관하게 Study No., 임상시험명/번호, 검체시험번호, Protocol No.는 서로 구분; 실제 Protocol No.는 문서별로 별도 저장. 의뢰기관/시험기관/임상센터 및 분석책임자 선택.
- **검체분석 계획서 입력 메뉴(SAP 전용):** ① 과제·임상정보 ② 기관·담당자·서명권자 ③ 분석방법 ④ 표준품/시약/장비 ⑤ 채혈·검체 운송/보관/시점 ⑥ 조제/검량/QC/전처리 ⑦ LC/MS ⑧ 적합기준·ISR·SOP ⑨ 기록/보관·References ⑩ Word 미리보기·비교·확정.
- **템플릿 관리:** `문서유형 → 양식번호 → 시행일 → 버전 → 원본 DOCX → 매핑 레지스트리 → PoC 결과 → 사용 승인`. 동일 양식번호에 새 시행일이 나오면 별도 버전.
- **매핑 확인:** Word 위치(섹션/머리글/표 셀), 원본 표시값, 출처(과제/기관/사용자/마스터/계산/고정), 입력 위젯, 필수 여부, 대안 선택, 승인 상태를 표로 검토.
- **누락 데이터 대응:** 필드에 원천 자료가 없는 경우 과제별 직접 입력과 마스터 등록 중 분류하되, 승인 전에는 테스트용 제안만 표시. 향후 자료 추가 시 기존 확정값의 일괄 덮어쓰기 금지.

## 8. 템플릿 PoC 및 수용 기준 [F: 검증 방법 / H: 업무 승인]

| ID | 수용 기준 | 게이트 |
|---|---|---|
| SAP-AC-01 | 원본 DOCX의 해시·양식번호·발효일·템플릿 버전을 저장하고 원본 재다운로드 시 바이너리 일치 | G2a |
| SAP-AC-02 | 표지의 Study/Clinical Study/Protocol 번호를 각각 독립 입력해 서로 섞이지 않음 | G2a |
| SAP-AC-03 | 표지/본문/머리글/바닥글의 기관·분석물질·번호가 동일 승인 스냅샷에서 생성 | G2a |
| SAP-AC-04 | 기관/담당자·서명권자를 마스터/과제 역할에서 선택하고 퇴사·비활성 사용자 선택 제한 | G2a |
| SAP-AC-05 | 회사 로고·스타일·서명란·원본 표 골격 보존, 원본/결과 페이지별 육안 비교 기록 | G2a |
| SAP-AC-06 | 임상시험 제목, 날짜, 채혈 시점(단위 포함) 입력/수정 및 문서 반영 | G2b |
| SAP-AC-07 | 23개 표 중 동적 바인딩 대상별 병합 머리글·반복행·표 제목 변수 및 표내 데이터 검사 | G2b |
| SAP-AC-08 | `Analyte`, `[ ]`, `***`, `yyyy/mm/dd`, 선택지 `or`, 안내 문구 등 미확정 템플릿 토큰 0건(정상 문장 오탐 배제) | G2b |
| SAP-AC-09 | 단위 미매핑 0건·필드 차원 일치·검량/QC 수치 독립 검증 PASS | G2b |
| SAP-AC-10 | 채혈·운송/입고 예정·실제 날짜 및 시료 수의 논리 검증 PASS | G2b |
| SAP-AC-11 | 승인된 FV/PV 참조, SOP, ISR, 적합기준, 문서보존 정책만 최종 문서에 표시 | G2b |
| SAP-AC-12 | 조건부 전처리·이온화·보관·ISR 문단이 선택 조건당 정확히 출력되고 미선택 대안은 제거 | G2b |
| SAP-AC-13 | Word 필드/목차 페이지 갱신 완료, 생성본 문서 손상·누락 없음 | G2b |
| SAP-AC-14 | 값/템플릿/규칙 변경 후 새 문서 버전 생성 및 이전 버전의 재현성·감사 추적 확보 | G2b |
| SAP-AC-15 | 동일 과제 확정 입력 세트와 업무상 기대 Word 결과를 비교하여 핵심 수치/표/문구 일치(허용 오차 사전 승인) | G2b |

**기존 v0.3 AC는 계속 유효**하며, 위 SAP-AC는 문서 유형별 추가 검증이다. 단순 문서 생성 성공만으로 규제 준수/업무 검증 PASS로 간주하지 않는다.

## 9. 개발 게이트 및 승인 필요 목록

### Gate SAP-G0 — 실제 템플릿 등록 [F]

- 원본 `BPF/ANA/D/031_05` 보존, SHA-256 기록, 문서유형/발효일/문서 메타 등록.
- 템플릿에서 표지/머리글/바닥글/전체 23개 표/텍스트 선택지 식별.
- 문서 유형별 별도 binding registry 구성.

### Gate SAP-G2a — 공통 데이터 매핑 PoC

- Study/Clinical Study/Protocol 번호, 기관 및 담당자, 일정, 템플릿 메타·회사 로고를 매핑한 작업 사본 생성.
- 표지·머리글·바닥글 보존 및 예시 문자열 잔존 검사.
- SAP-AC-01~05 PASS.

### Gate SAP-G2b — 실제 계획서 전체 생성 승인

- 담당 부서와 아래 확인사항 승인 후, 전체 반복표·단위·수식·조건부 문단·ISR·SOP·참고문헌 적용.
- 승인된 과제 입력 세트 + 실제 기대 결과 Word를 확보하여 SAP-AC-06~15 PASS.

| 결정 ID | 확인 필요사항 | 임의 확정 금지 이유 |
|---|---|---|
| SAP-D01 | 양식 `BPF/ANA/D/031_05`의 운영 승인 상태, 색상 안내문/회색 예시 문장 제거 규칙 | 승인 원본과 작업 사본의 책임 구분 |
| SAP-D02 | Study No.·Clinical Study No.·SAP Protocol No. 실제 번호 생성/중복/개정 정책 | 표지 식별번호 오염 방지 |
| SAP-D03 | 분석책임자·운영책임자·의뢰자 대표 서명란의 입력 및 서명 정책 | 자동 이름 삽입 ≠ 전자서명 |
| SAP-D04 | 채혈 시점/운송/검체 수 계산 방식과 시험 일정 원천 | 임상 시험 운영자료 추가 가능 |
| SAP-D05 | LC/MS 이온화 방식별 표 포함·삭제 규칙과 검량/QC 작업액 세트 | 출력 일관성 확보 |
| SAP-D06 | ISR 분기 문구 및 적합기준의 최신 SOP·규제 적용 범위 | 원본 선택지=확정 규칙 아님 |
| SAP-D07 | `FV`/`PV` 관련 문서 인용의 필수 여부 및 승인된 문서 목록 | 미확정 보고서 인용 방지 |
| SAP-D08 | 보존기산일/기간·반송/폐기 정책과 실제 회사 SOP | 원본 `or` 문구의 선택 필요 |
| SAP-D09 | 원본 문서 머리글 로고/기관명·주소를 그대로 유지할지 회사 마스터로 동적 교체할지 | 서식 자산 변조 예방 |
| SAP-D10 | 동일 과제의 검체분석 계획서 승인 입력 세트 + 기대 문서 확보 | 최종 정답 비교 시험 필요 |

## 10. 구현 산출물 및 착수 순서

1. `bda_document_type`에 `SAMPLE_ANALYSIS_PROTOCOL` 추가 및 **첨부 원본 DOCX를 템플릿 스토리지에 등록**(경로는 개발환경 구성에 따름; 디자인 문서에는 로컬 개발 PC 경로를 임의 생성하지 않음).
2. 신규 데이터 테이블 마이그레이션/DTO, 과제별 문서 설정 화면, 기관·사용자 선택 UX.
3. `BPF/ANA/D/031_05` 작업 사본의 텍스트·표·그림·헤더/푸터 매핑 레지스트리 작성, G2a Word PoC.
4. 추가 임상·검체 물류·채혈 시점·ISR/SOP/보관 데이터 화면 구현과 독립 검증.
5. 반복 표/조건부 구간/목차 갱신 렌더링, G2b 문서 비교·생성 이력 시험.
6. 업무 담당자·QA 검토 기록과 승인 후 해당 템플릿 상태를 `APPROVED`로 전환.

**결론:** 첨부 Word를 **검체분석 계획서의 공식 개발 대상 템플릿 원본**으로 지정할 수 있다. 다만 원본 파일을 등록하는 것과 *완성된 실제 양식 매핑/업무 승인*은 별개다. 동일한 기술 엔진으로 MVP와 SAP를 처리하지만 문서 유형별 매핑 레지스트리, 필수 필드, 계산/조건부 규칙 및 승인 테스트는 분리한다.

## 부록 A. 원본 템플릿 증거 식별

- 파일 SHA-256: `e26b9d5055f42b2c5e1ad1c9758955ec5298aef872d9ed32944397e146e47df6`
- SHA-256는 업로드된 이 파일에 대한 값이며 회사의 승인/진본 확인을 대신하지 않는다.

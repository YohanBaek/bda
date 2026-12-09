# BDA v0.7 추가 명세 보완본 v0.2 — 분석 조건 코드 및 목차·블록 매핑

- **문서 상태:** 개발 입력용 개정 검토안 — 분석사업실/QA 승인 전에는 규칙 및 코드값을 운영 확정으로 취급하지 않음
- **작성일:** 2026-11-25
- **기준선:** `BDA_Integrated_Development_Baseline_v0.7.md` (v0.7 원본 보존)
- **개정 대상:** `BDA_v0.7_Project_Code_Master_Mapping_Addendum.md` (기존 부록 대체 목적)
- **검토 입력:** `BDA 통합 개발 기준선 v0.7 및 분석 조건 코드 부록 검토 결과.md`; `BPF-ANA-D-023_05 분석법밸리데이션 계획서_발효일 2026.04.30(1).docx`
- **적용 문서 유형:** MVP 우선, SAP 일반화 검증, MVR/SAR는 실양식 확보 후 확장

> 본 파일은 **추가 명세 부록**이며, 기존 v0.7의 공통 기능 보존·CSV·전자기록·전자서명·Audit Trail 요구사항을 축소하지 않는다. 충돌하는 부분에서는 본 개정안의 명시적 정합성 결정이 우선하되, QA 승인 및 실제 DB 조사 전에는 DDL을 그대로 실행하지 않는다.

## 0. 검토 결과 10건 반영 매트릭스

| 검토 번호 | 조치 | 반영 절 | 상태 |
|---|---|---|---|
| 1 | `UNIT`, 값 3상태, 필드 테이블 명칭 일원화 | §1, §3 | 설계 반영; 물리 공통코드 테이블명 확인 필요 |
| 2 | W00 읽기 전용 인벤토리만 선행; expand→migrate→contract | §2 | 설계 반영; 삭제 실행 승인 별도 |
| 3 | MVP 빈 원본 확보, 12절 및 주석 44건 직접 확인 | §4, 부록 A | 파일 확인 완료; 업무상 양식 승인 확인 필요 |
| 4 | G2a-1 경량화, 관리 UI·승인·범용 조건 엔진 후속 | §9 | 설계 반영 |
| 5 | 불변 항목 버전, 선택 당시 revision, 승인정보 | §5 | 설계 반영 |
| 6 | DRAFT/FROZEN 문서별 개정 전파 정책 | §6 | 설계 반영 |
| 7 | nullable FK에 의존하지 않는 scope 식별자 유일성 | §5.4 | 설계 반영 |
| 8 | 조건 DSL 단일화·절/블록 타깃·사용처 VIEW | §7 | 설계 반영 |
| 9 | Word 주석 전수 분류 및 OOXML 정리 검증 | §4, 부록 A | 전수 후보 분류 완료(44/44); 업무 승인 전 |
| 10 | `과제 코드` → `분석 조건 코드`로 UI·문서 용어 통일 | §1 | 설계 반영 |

## 1. 명칭·공통 개념의 단일 정의

### 1.1 화면명 및 데이터 영역

- **메뉴명:** `분석 조건 코드 관리`; **과제 화면 탭:** `분석 조건`.
- `분석 조건 코드`는 종(`SPECIES`), 생체 매질(`MATRIX`), 항응고제(`ANTICOAGULANT`), 전처리법(`PREPARATION_METHOD`) 등 여러 과제에서 재사용되는 업무 선택값 정의를 의미한다. **Study No., Protocol No., 용역코드는 별도의 식별자**이다.
- 기관·사용자·기기·분석물질·표준품 및 Lot은 독립 속성이 있는 **업무 마스터**, 농도·시간 등 계량 단위는 **시스템 공통코드 `UNIT`**, 과제별 선택값은 **분석 조건 코드 할당**으로 구분한다.

### 1.2 UNIT 경계 결정

- **결정:** BDA에 기존 구현된 **자체 공통코드 기능의 `UNIT` 코드 그룹**을 재사용한다. 외부 USTV DB/테이블 직접 참조는 금지한다.
- 일반 코드 테이블에 단위의 `dimension`, `base_unit_code`, `conversion_factor`, `symbol_ko`, `symbol_en`, `precision_policy` 등을 안전하게 수용할 수 없다면 **1:1 속성 확장 테이블**(`bda_unit_metadata`, `common_code_item_id` 유일 FK)을 만든다. 기존 범용 코드 자체를 복제하지 않는다.
- 복합단위 `mg/mL`, `mL/min`도 하나의 UNIT 항목으로 등록하고 차원·기준 단위 환산을 검증한다. 절대온도 등 오프셋이 있는 단위 환산은 곱셈계수만으로 처리하지 않고 별도 변환 정책을 승인한다.
- 공통코드 물리 테이블명·컬럼명은 **W00 소스/DDL 실사 후 확정**. 이 절의 `bda_unit_metadata`는 개념명이다.

### 1.3 상태 및 필드 스키마 정합

- 값의 3상태는 `UNSET` / `NOT_APPLICABLE` / `VALUE`로 **전 문서 통일**한다. 이전 부록의 `MISSING/NA/VALUE`는 사용하지 않는다.
- `NOT_APPLICABLE`은 명시적인 사용자 선택과 허용 규칙·사유를 갖는다. 빈 문자열, `-`, `NULL`을 자동으로 NA로 치환하지 않는다.
- 기존 v0.7의 **`bda_field_definition`**(필드 정의), **`bda_template_section_field`**(절/블록별 배치), **`bda_template_binding`**(Word 위치)을 유지한다. 이전 부록의 `bda_template_field` 신규 생성 제안은 폐기한다.
- `source_type`에 `ANALYSIS_CODE`를 추가한다(이전 부록 `PROJECT_CODE` 표현은 마이그레이션 매핑명으로만 사용). `PROJECT`, `MASTER`, `REPEAT`, `DERIVED`, `UNIT`은 기존 개념을 유지한다.

## 2. 개발 착수와 기존 기능 정리: W00 → 병행 구현 → 선택적 정리

1. **W00 (읽기 전용):** 현행 소스, 라우트, Controller/Service/Mapper, 테이블, FK, 데이터 행수, 메뉴, 예약 작업, 연관 서비스, 규제기록 유무를 조사하여 `KEEP/REPLACE/RETAIN-RECORD/UNKNOWN` 인벤토리 작성. **G2a-1 선행조건은 W00 결과뿐**이다.
2. 기존 기본 기능(사용자·권한·메뉴·공지사항·공통코드·인증·감사 기반)은 유지한다. 기존 `과제·계획서`, `문서 템플릿` 화면은 신규 기능과 **별도 네임스페이스 및 경로**에서 병행 구현한다.
3. 이름이 충돌하면 **expand(신규 스키마/라우트 추가) → migrate(승인된 데이터만 검증 이관) → contract(의존성 제거 후 구기능 비활성/삭제)** 원칙을 적용한다. 동일 용도 테이블의 무분별한 영구 중복은 금지하지만, 전환 중 일시 병행은 허용한다.
4. 기존 기능 물리 삭제는 **후속 독립 게이트**에서만 실행한다. 백업, 복원 리허설, FK/코드 참조, 데이터 분류, QA·운영 승인 후 처리한다. G2a-1은 삭제 완료를 요구하지 않는다.
5. **공식 전자기록, 전자서명, Audit Trail, CSV 증적, 보존 대상 데이터는 무조건 삭제 대상에서 제외**한다. 구 기능 내 실제 운영 기록 유무는 H-02로 유지한다.

## 3. 통합 필드-목차-블록-매핑 관계

```text
BDA 문서 유형 → Template Version
  ├─ COVER / HEADER / FOOTER (본문 목차 외 scope)
  └─ Section(의미 키) → Block(의미 키: TABLE/PARAGRAPH/CONDITIONAL/...)
        └─ bda_template_section_field → bda_field_definition
              ├─ ANALYSIS_CODE → bda_analysis_code_assignment → item_revision
              ├─ PROJECT / MASTER / REPEAT / DERIVED / UNIT
              └─ bda_template_binding → content-control/bookmark 실제 위치
```

- `7.3`, `9.12`는 **표시 번호**이며 논리 키는 `MVP.SEC.CALIB_QC_PREP`, `MVP.SEC.CONCOMITANT_DRUG_EFFECT`처럼 의미 기반으로 한다.
- 한 값이 표지·4장·방법표·9장에 반복 출력되어도 실제 업무 데이터는 한 번만 저장하고 바인딩 N개로 연결한다.
- `bda_field_dependency`가 파생값, 단위, 코드 버전 및 표시명 사용처까지 추이적으로 영향 분석한다. 순환 의존은 등록 차단한다.
- 사용처 목록은 `bda_template_section_field` + `bda_template_binding` + 규칙의 참조 경로에서 **조회 VIEW**로 산출하며, 이전 부록의 물리 테이블 `bda_code_usage`는 만들지 않는다.

## 4. MVP 실제 빈 템플릿 재확인 및 주석 관리

### 4.1 확인된 사실

- 현재 제공된 `BPF-ANA-D-023_05` Word는 **템플릿 형태의 문서**로 확보되었으며 양식 식별자는 `BPF/ANA/D/023_05`, 발효일은 `2026/04/30`이다. 이는 **내부 업무상 승인 상태의 객관적 확인과 구분**한다.
- 본문 실제 목차에 **12. 첨부자료 및 [Attachment 1. Reference]**가 있다. 따라서 v0.7의 `12절 부재/HOLD` 가정은 **이번 템플릿 버전에서는 해소**하되, 과거 Tamsulosin 사례 버전과 혼동하지 않는다.
- Word 패키지의 `word/comments.xml`에 주석 **44개**, ID 최솟값 0·최댓값 120, 범위 시작 태그 **44개**가 확인된다. ID 0~120은 **연속된 121건이 아니다**. 부록 A에 44건 전체를 후보 유형으로 분류했다.
- 문서의 `List Paragraph`·`outlineLvl`·`numPr` 등 실제 구조에서 목차/번호를 재구성한다. `_Toc` 자동 북마크 및 페이지 번호는 고정 앵커로 사용하지 않는다.

### 4.2 메모 추출 및 분류-승격 절차

1. OOXML의 `comments.xml`과 본문 `commentRangeStart/End`, `commentReference`의 관계를 파싱한다. 대상 절·블록·문장·run 근거를 보존하고 누락·고아 참조를 경고한다.
2. **모든 실재 주석 ID**에 `COMMENT_CODE_CANDIDATE`, `COMMENT_CONDITION`, `COMMENT_EDIT`, `COMMENT_BUSINESS_NOTE` 중 **한 분류**와 근거·담당자·승인상태를 부여한다. 부록 A는 시스템 도입 전 **초기 분류 후보**이지 승인된 규칙이 아니다.
3. 코드·조건 후보의 중복/충돌 검사 후 분석사업실 검토 및 QA 정책 승인 시에만 코드/조건 DSL로 승격한다. 모호한 편집 지시·업무 설명은 자동 코드 생성 금지.
4. 원본 DOCX와 원본 주석 XML·추출 결과(해시, 추출 시각, 파일 버전)를 증적으로 보존한다. 승인된 **작업용 템플릿 복제본**에서만 메모, 선택 후보, 검토용 Draft 문구를 제거한다.
5. 서식 색상(빨강/회색)만으로 삭제를 결정하지 않고 주석 분류와 승인된 편집/출력 규칙에 따른다. 공식 생성본의 OOXML `comments.xml`, 관계 파일, `commentRangeStart/End`, `commentReference` 잔존 여부 및 미해결 후보 문구를 자동 검사한다. 단, 실제 업무 데이터의 정당한 'Draft'라는 표현이 있는 경우 정책상 예외를 명시한다.
6. G2a-1 종료 시 해당 템플릿의 **주석 분류 상태 미분류 0건**과 OOXML 구조 검증 PASS를 요구한다. 주석 44건의 후보 분류만으로 업무 승인 완료를 주장하지 않는다.

## 5. 분석 조건 코드 DB 명세(논리 모델)

### 5.1 마스터 및 불변 버전

| 엔터티 | 주요 컬럼 및 제약 | 목적 |
|---|---|---|
| `bda_analysis_code_group` | `group_id` PK, `group_key` UNIQUE, 명칭, `selection_mode`, `scope_policy`, `status`, `approved_by`, `approved_at`, 감사 필드 | 업무 코드 그룹 정의/승인 |
| `bda_analysis_code_item` | `item_id` PK, `group_id` FK, `item_key`, `current_revision_id`, `status`, `approved_by`, `approved_at`, UNIQUE(`group_id`,`item_key`) | 안정적인 코드 식별자 |
| `bda_analysis_code_item_revision` | `item_revision_id` PK, `item_id` FK, `revision_no`, `label_ko/en`, `output_ko/en`, `valid_from/to`, `status`, `approved_by/at`, `reason`, 내용 해시; UNIQUE(`item_id`,`revision_no`) | 승인된 표기·문구의 **불변 이력** |
| `bda_analysis_code_alias` | `alias_id`, `item_revision_id`, `source_type`, `locale`, `alias_text`, 상태/승인정보 | Excel 등 외부 표현 동의어; 충돌은 REVIEW |
| `bda_analysis_code_assignment` | `assignment_id`, `study_id`, `scope_type`, `scope_ref_id`, `scope_key`, `group_id`, `item_id`, `item_revision_id`, `selection_state`, `confirmed_by/at`, `change_reason`, `active`, `record_revision` | 과제별 선택과 **선택 시점 revision 참조** |

**명칭 변경 원칙:** 기존 부록의 `bda_project_code_*`는 신규 설계에서 `bda_analysis_code_*`로 치환한다. 실제 DB에 기존 물리 테이블이 있을 경우 W00 조사 후 중복 생성이 아닌 이관/이름 변경 전략을 확정한다.

**불변성:** 승인 revision은 UPDATE 금지(재승인 시 신규 revision INSERT). 과거 선택·문서는 당시 `item_revision_id`를 유지하며 표시명·출력문구를 스냅샷에 보존한다. 항목 retire는 신규 선택만 막고 과거 조회·복원을 허용한다.

### 5.2 승인 및 데이터 상태

- 그룹·항목·revision의 `DRAFT → IN_REVIEW → APPROVED → RETIRED`는 관리 승인 워크플로 상태이고, 과제 선택값의 `UNSET/NOT_APPLICABLE/VALUE`와 구분한다.
- `VALUE`이면 항목 + 승인 revision이 반드시 존재해야 하고, `NOT_APPLICABLE`은 해당 그룹의 `allow_not_applicable` 정책과 사유를 필요로 한다.
- 코드 항목과 revision은 유효기간이 지난 경우에도 기존 스냅샷 조회 가능해야 한다.

### 5.3 과제 선택과 문서 상태별 전파

| 이벤트 | 작성 중(DRAFT) | 고정/승인(FROZEN/APPROVED/SIGNED) |
|---|---|---|
| **과제별 선택값 변경** | 새로운 할당 revision 기록, 관련 필드·파생값·절·블록 `RECHECK_REQUIRED`, 미리보기 재생성 | 기존 버전 불변; 개정본 생성 후 변경 적용 |
| **코드 마스터 표시명/출력명 개정** | 정책에 따라 새 revision 적용 제안, 자동 덮어쓰기 금지; 수용 시 영향 절 재확인 | 기존 버전 불변; 새 문서/개정본에만 새 revision 사용 |
| **조건 규칙·UNIT·계산식 변경** | 해당 문서의 버전 매핑 영향분석·재확인; 승인 전 자동 승격 금지 | 과거 스냅샷 불변, 개정본에만 적용 |

- `RECHECK_REQUIRED`는 **업무상 목차별 데이터 확인 상태**이며 규제 전자서명 상태와 별개다.
- 감사 이력은 변경 사건당 원본 이벤트 한 건, 영향받는 필드/절의 관계는 링크 목록으로 기록한다.

### 5.4 nullable UNIQUE 문제 방지

- 이전 설계의 UNIQUE(`study_id`,`document_id`,`method_id`,`group_id`)는 MariaDB NULL 때문에 **PROJECT 범위 단일 선택의 중복을 막지 못한다**.
- `scope_type`은 `PROJECT/METHOD/DOCUMENT`이며, `scope_ref_id`는 각 범위의 확정 ID(비NULL)로 저장한다. `scope_key`는 정규화된 scope 토큰(예: `PROJECT:123`)으로 고정하고, 서버 검증으로 `scope_type`과 `scope_ref_id` 일치를 보장한다.
- SINGLE의 현재 유효 선택을 1건만 유지하려면 `active_slot` 같은 **활성 행 전용 생성 열**(활성시 `1`, 비활성시 NULL)과 UNIQUE(`scope_key`,`group_id`,`active_slot`)를 사용한다. MULTI는 UNIQUE(`scope_key`,`group_id`,`item_id`,`active_slot`)를 별도로 적용하고 SINGLE/MULTI 혼재 제약은 DB 제약 + 트랜잭션 잠금/서비스 검증으로 보강한다.
- **주의:** DB 버전별 생성 열/인덱스 지원, 실제 과제 ID 정합, 동시성 시나리오는 DDL 작성 전에 검증한다. 단순 UNIQUE만으로 여러 선택 모드를 완벽히 강제했다고 주장하지 않는다.

## 6. 분석 조건 코드와 연결되는 업무 규칙

- 초기 시드 그룹: `SPECIES`, `MATRIX`, `ANTICOAGULANT`, `PREPARATION_METHOD`만 G2a-1에서 선택·조회 가능하게 한다. 업무 승인 전 seed는 **테스트 데이터**로 표기한다.
- `VALIDATION_TYPE`, `WEIGHTING_FACTOR`, `FILTRATION_USED`, `ISTD_ISOTOPE_LABELED`, `PRODUCT_COMPOSITION`, 안정성 조건 등은 **G2a-1b/G2b**에서 승인 후 활성화한다.
- 분석물질명·Lot·기기 모델·책임자·시약 제조사 등은 분석 조건 코드로 임의 등록하지 않는다.

## 7. 조건 표현식(DSL)·표시/검증/적용 규칙의 단일화

### 7.1 정의

- 모든 조건은 버전관리되는 `bda_condition_rule`(단일 소스)과 승인된 **제한형 JSON AST/DSL**을 사용한다.
- 적용목적(`purpose`): `REQUIRED_WHEN`, `VISIBLE_WHEN`, `ACTIVATE_WHEN`, `INCLUDE`, `EXCLUDE`, `SELECT_TEXT`, `VALIDATE` 등. 이전 `required_when`, `visibility_condition`, `activation_condition`, `bda_code_rule.condition_json`은 중복 평가 코드를 만들지 않고 **해당 규칙 ID 참조**로 치환한다.
- 대상(`target_type`): `SECTION/BLOCK/FIELD/BINDING`; `target_section_id` 및 `target_block_id`는 서로 모순 없이 유형에 맞춰 지정한다. **9.12 병용약물처럼 절 전체 조건부 포함/제외 가능**해야 한다.
- 운영 중 임의 자바스크립트/SQL/SpEL/OGNL 실행 금지; 허용된 비교·논리·존재/집합 연산만 지원하고 버전·타임아웃·순환의존을 검증한다.

### 7.2 예시(개념 JSON)

```json
{
  "rule_key": "MVP.CONCOMITANT_DRUG_SECTION_VISIBLE",
  "target_type": "SECTION",
  "target_key": "MVP.SEC.CONCOMITANT_DRUG_EFFECT",
  "purpose": "VISIBLE_WHEN",
  "expression": {
    "op": "AND",
    "args": [
      {"op":"EQ","field":"analysis.product_composition","value":"COMBINATION"},
      {"op":"GT","field":"analysis.concomitant_drug_count","value":0}
    ]
  }
}
```

*이는 검토용 예시이며 실제 '단일제제 시 삭제' 및 병용약물 조건은 분석사업실 확인 후 승인한다.*

### 7.3 사용처 VIEW 및 영향 추적

- `bda_code_usage` **물리 테이블 신규 생성 금지**. `vw_bda_analysis_code_usage`를 `bda_template_section_field` / `bda_template_binding` / `bda_condition_rule` 참조를 기반으로 조회한다.
- `bda_field_dependency`를 통해 코드 → 파생 문구 → 모든 사용 목차·블록을 재귀 순회하여 영향 대상 조회. 문서 버전 및 승인 상태를 함께 적용한다.

## 8. UI·CSV·전자기록/전자서명/Audit Trail

### 8.1 화면 범위

| 화면 | G2a-1 | G2a-1b/G2b |
|---|---|---|
| MVP 목차·블록/Word 앵커 탐색 | 구현 | 세부 편집 고도화 |
| 종·매질·항응고제·전처리법 시드값 선택 | **제한된 테스트 입력** | 승인 코드 운영 선택 |
| 분석 조건 코드 마스터 관리 화면 | 제외 | 그룹·항목·revision·승인 이력 |
| 조건 DSL 편집/승인 화면 | 제외 | 조건 및 절/블록 프리뷰 |
| Word 주석 전수 분류 목록 | 출력 가능한 검토 증적 확보 | 편집·승인 워크플로 |
| SAP/MVR/SAR 매핑 화면 | 제외 | SAP G2a-2, MVR/SAR 후속 |

- 매핑 UI에는 `목차 > 블록 > 표/행/열 > Word anchor`의 breadcrumb와 선택 결과·원천·필수 여부·값 상태·코드 revision·사용처를 표시한다.
- `COVER`, `HEADER`, `FOOTER`는 본문 목차와 별도 scope로 유지한다.

### 8.2 GCLP/Part 11 및 CSV 통제

- 코드/조건/revision 생성·승인·폐기, 과제 선택값 변경, 목차·블록·바인딩 변경, 템플릿 개정, 문서 생성·검토·서명은 위험평가에 따라 변경 전후 값·시각(UTC)·사용자·사유·대상 식별자·correlation ID를 감사 추적한다.
- **데이터 변경과 Audit Trail 저장을 동일 트랜잭션**으로 수행하고 감사 저장 실패 시 업무 변경을 실패 처리한다. 원본 감사 이벤트는 불변으로 두고, 영향 대상은 관계 테이블로 별도 연결한다.
- 공식 전자기록에는 `template_version`, `code_item_revision_id`, `rule_revision`, `UNIT`·계산 규칙 버전, 데이터 스냅샷, 생성 DOCX 해시를 연결한다. 동결/승인 문서의 무단 변경을 차단하고 전자서명은 실제 기록 버전/해시에 연결한다.
- Word 주석은 설계 증적으로 보존하지만 **최종 생성 Word에 주석을 남겨 승인된 기록으로 오인시키지 않는다**.
- 기존 v0.5 Part 11 기능 요건과 CSV 영향평가·URS·RTM·OQ/PQ·VSR 절차에 별도 추적 항목을 추가한다. 기능 구현이 곧 법적 Part 11 적용 또는 CSV 완료를 뜻하지 않는다.

## 9. 개발 게이트 및 수용 기준

| 단계 | 범위 | 통과조건 |
|---|---|---|
| **W00** | 읽기 전용 현행 소스/DB 조사 | KEEP/REPLACE/보존대상 분류와 리스크 목록; 삭제/복원 리허설은 요구하지 않음 |
| **G2a-1** | MVP 단일 템플릿의 목차·블록·자체 Word anchor·저장·원자적 Audit Trail + 4개 시드 그룹 | 아래 대표 블록 4개 위치 확인 및 데이터 매핑 PoC, 주석 분류 44/44·미분류 0, 기본 기능 회귀 PASS |
| **G2a-1b** | 코드 관리자/승인·불변 revision·조건 DSL·Word 작업용 템플릿 정리 | 코드/규칙 승인 및 재현성 시험, 조건/편집 지시 적용 |
| **G2a-2** | SAP 원본으로 공통 엔진 일반화 | 별도 목차·블록·Word 출력, 공통 데이터 재사용 PASS |
| **G2b** | 전체 반복표·계산·검증·전자기록/서명 연계 | 승인된 골든 입력·DOCX 대조, Part 11 적용성에 따른 CSV 시험 PASS |
| **후속** | MVR/SAR 확보 후 추가 | 실양식별 별도 바인딩·업무 승인 및 CSV 영향평가 |

**G2a-1 대표 블록 정확히 4개:** (1) **표지**의 종·생체 매질 문장, (2) **4장 분석방법 요약표**의 항응고제, (3) **7.3 검량표준시료 및 품질관리시료**의 검량 농도 반복표, (4) **9.12 병용약물효과**의 조건부 절 앵커/모의 평가. 단, 네 번째는 G2a-1에서 **조건 규칙 엔진 구현이 아니라 앵커 탐지·조건 표시 모의시험**만 완료하고, 실제 포함·제외 엔진은 G2a-1b에 포함한다.

### 9.1 추가 수용 기준

| ID | 수용 기준 |
|---|---|
| PCM-AC-01 | `UNIT`과 분석 조건 코드의 저장·권한·출력 경계가 혼합되지 않는다. |
| PCM-AC-02 | 승인된 코드 revision이 변경되지 않으며 과제 선택 당시 revision을 참조한다. |
| PCM-AC-03 | 작성 중 문서만 승인된 새 표시명을 명시적 확인 후 적용하고 연결 절을 재확인한다. 동결/서명본은 바뀌지 않는다. |
| PCM-AC-04 | PROJECT 범위 SINGLE 할당에 동시 중복 저장이 없다(NULL 포함 시험). |
| PCM-AC-05 | 조건 DSL 하나로 SECTION/BLOCK/FIELD/BINDING의 표시·필수·포함 규칙을 평가하고 충돌을 차단한다. |
| PCM-AC-06 | 주석 총 44건을 전수 분류(미분류 0건), 주석 ID 불연속을 정상 처리한다. |
| PCM-AC-07 | 생성 DOCX에서 comments 관련 part 및 참조 태그, 미승인 후보 문구 잔존이 0건이다. |
| PCM-AC-08 | 확정된 템플릿 버전 기준 12절의 존재·목차 계층·블록 바인딩을 검증한다. |
| PCM-AC-09 | Audit Trail 저장 실패 시 과제 코드 변경·매핑 변경은 함께 롤백된다. |
| PCM-AC-10 | 기존 기본 기능 회귀시험 PASS, 기존 공식 기록 무손실 및 전용 소스/DB 물리 삭제를 착수조건으로 강제하지 않는다. |

## 10. 미결·업무 승인 필요 사항 (HOLD)

| ID | 항목 | 상태/다음 행동 |
|---|---|---|
| H-01 | 이번 MVP 템플릿의 12절 | **존재 확인 완료.** 운영 승인된 양식 버전과 내용 확정은 QA/업무 확인 |
| H-02 | 기존 `과제·계획서`와 `문서 템플릿` 데이터의 법적 성격 | 실제 DB 미확인. 운영기록/테스트 분류 후 삭제 여부 결정 |
| H-03 | 주석 44건의 후보 분류와 문구 | XML 전수 분류했으나 **분석사업실/QA 승인 전**. 조건·코드 카탈로그 확정 필요 |
| H-04 | `UNIT`의 물리 코드 테이블 구조 | 재사용 정책 결정, **실제 DDL/확장가능성 확인 전** |
| H-05 | 계산식·전처리·부분 검증/복합제제 조건·전자서명 정책 | 업무/QA 승인 후 활성화 |
| H-06 | 실제 매핑 Content Control/Bookmark 작성 및 워드 렌더 재현성 | 작업용 템플릿 준비/검증 후 게이트 PASS |

## 부록 A. 실제 Word 주석 전체 44건 — 초기 설계 분류표

아래 텍스트는 Word `comments.xml`에서 직접 추출한 내용이다. 주석 ID는 연속 번호가 아니며 **주석 분류는 개발자 예비 제안**으로, 업무 승인 전까지 코드/규칙에 자동 반영하지 않는다.

| 주석 ID | 주석 원문(정규화, 일부는 긴 문장) | 예비 유형 | 업무 승인 |
|---:|---|---|---|
| 0 | Final시 삭제 | 편집 지시 | 미승인 |
| 1 | Ex: 사람, 랫트, 비글견 | 코드 선택 후보 | 미승인 |
| 2 | 혈장, 전혈, 혈청, 뇨 | 코드 선택 후보 | 미승인 |
| 3 | 분석물질 영문명 | 업무 설명/마스터 | 미승인 |
| 6 | 관련법규에 따라 관련 용어를 적용한다. | 업무 설명/마스터 | 미승인 |
| 17 | 정규연 : 분석책임자가 검체 분석시험 계획서에 서명한 날 | 업무 설명/마스터 | 미승인 |
| 18 | 정규연 : 최초의 시험특유 자료가 수집된 날 | 업무 설명/마스터 | 미승인 |
| 19 | 정규연 : 검체분석 시험으로부터 자료가 직접 수집된 마지막 날 (마지막 시료분석 일자) | 업무 설명/마스터 | 미승인 |
| 20 | 정규연 : 분석책임자가 최종보고서 또는 임상시험검체분석성적서에 서명한 날 | 업무 설명/마스터 | 미승인 |
| 25 | Ver01 내용만 쓰며 나머지 추가되는 내용은 따로 기재 | 편집 지시 | 미승인 |
| 26 | 문구 수정 | 편집 지시 | 미승인 |
| 27 | 전처리법 중 1 선택 | 코드 선택 후보 | 미승인 |
| 28 | 단일제제 경우 삭제 | 조건/표현 규칙 | 미승인 |
| 29 | 전처리법 중 1 선택 | 코드 선택 후보 | 미승인 |
| 30 | FV에서 변경된 사항 및 분석법 부분 밸리데이션 항목 기재 | 조건/표현 규칙 | 미승인 |
| 31 | 항응고제 중 1 선택 | 코드 선택 후보 | 미승인 |
| 32 | 처리방법 중 1 선택 | 코드 선택 후보 | 미승인 |
| 33 | /로 통일 | 편집 지시 | 미승인 |
| 34 | 방법 중 1 선택 | 코드 선택 후보 | 미승인 |
| 35 | 가중치 중 1 선택 | 코드 선택 후보 | 미승인 |
| 46 | 항응고제 중 1 선택 | 코드 선택 후보 | 미승인 |
| 53 | Waters 기기이면서 세척액이 다를 경우 (자동시료주입기 세척액 (Weak wash or Strong wash)) 구분하여 작성함 | 조건/표현 규칙 | 미승인 |
| 58 | 여과액(필터 사용시) 외에는 전부 상층액 | 조건/표현 규칙 | 미승인 |
| 61 | 내부표준물질이 분석물질의 동위원소 치환체가 아닌 경우 작성 | 조건/표현 규칙 | 미승인 |
| 62 | 내부표준물질이 분석물질의 동위원소 치환체가 아닌 경우 작성 | 조건/표현 규칙 | 미승인 |
| 65 | Weak Wash SolventStrong Wash Solvent | 조건/표현 규칙 | 미승인 |
| 66 | SCIEX일 경우 작성법 (Waters의 경우 삭제) | 조건/표현 규칙 | 미승인 |
| 67 | Waters일 경우 작성법 (SCIEX 의 경우 삭제) | 조건/표현 규칙 | 미승인 |
| 70 | 중 1 선택 | 코드 선택 후보 | 미승인 |
| 71 | 중 1 선택 | 코드 선택 후보 | 미승인 |
| 72 | 중 1 선택 | 코드 선택 후보 | 미승인 |
| 73 | 중 1 선택 | 코드 선택 후보 | 미승인 |
| 74 | 확인 후 삭제 | 편집 지시 | 미승인 |
| 82 | 생체시료가 전혈일 경우 문구 삭제함 | 조건/표현 규칙 | 미승인 |
| 87 | 중 1 선택 | 코드 선택 후보 | 미승인 |
| 94 | 내부표준물질이 동위원소 치환체가 아닐 경우 삭제 | 조건/표현 규칙 | 미승인 |
| 95 | QA의견 반영 | 편집 지시 | 미승인 |
| 110 | 단일제제 경우 삭제 | 조건/표현 규칙 | 미승인 |
| 111 | 분석물질 외 성분이 두 종류일 경우 추가 행에 작성 | 조건/표현 규칙 | 미승인 |
| 116 | 중 1개 작성 | 코드 선택 후보 | 미승인 |
| 117 | 복합제제일 경우 삭제 | 조건/표현 규칙 | 미승인 |
| 118 | 해동 조건에 따라 택 1 | 코드 선택 후보 | 미승인 |
| 119 | 전혈일 경우 삭제 | 조건/표현 규칙 | 미승인 |
| 120 | 중 1개 작성 | 코드 선택 후보 | 미승인 |

## 부록 B. 변경 이력 및 후속 개발 입력

- **개정이력:** v0.7 부록 초안 → v0.2 추가 명세 (2026-11-25): 검토 의견 10건 반영; 실제 MVP Word의 12절 및 주석 44건 직접 확인; 테이블/상태/조건/게이트 정합화.
- **개발 전 확인 입력:** (1) BDA 현행 공통코드 DDL, (2) 실제 프로젝트 DB/소스 인벤토리, (3) QA가 승인한 Word 템플릿 버전 식별 및 작업용 매핑본, (4) 분석사업실 주석 분류 승인표.
- **본 추가 명세로 확정하지 않은 것:** 물리 테이블 즉시 생성/삭제, 기존 운영기록 삭제, 주석 해석의 법적 승인, Part 11 자동 적용, 모든 4종 양식의 업무/CSV 최종 승인.

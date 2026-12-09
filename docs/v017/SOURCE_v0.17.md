# BDA `bda_project` · `bda_study` · `bda_organization` 데이터 모델 및 과제 등록 통합 보완 명세 v0.17

> **개발 기준선 개정 / Codex 적용용**  
> 작성 기준일: 2026-12-02 (KST)  
> 선행 문서: `BDA_4Types_Integrated_Development_UIUX_Final_v0.16.md`  
> 우선순위: **본 v0.17의 Project/Study/Organization/문서 관계 정책이 v0.16 및 이전 버전의 해당 정책보다 우선**한다. 그 외 Word SDT 엔진, 템플릿·필드 매핑, 보고서 직접 입력, CSV/Audit Trail, v0.10 UI/UX 기반 설계는 기존 통합 명세를 유지한다.  
> 상태: **목표 설계 확정, 현재 DB 구현·데이터 이관은 Codex W00 실사 후 수행**. 본 문서의 SQL은 신규 설치 시 목표 구조 참고이며 실제 운영 DB에 무검증 실행 금지.

## 0. 최우선 업무 결정사항 — 이전 버전의 충돌 규칙 대체

| ID | 확정 결정 | Codex 필수 조치 |
|---|---|---|
| DEC17-01 | **MV(Method Validation)와 SA(Sample Analysis)는 서로 관련 없는 별도 과제** | Project/FK/자동 매핑에서 MV↔SA 연결 제거. 두 Project를 하나로 묶거나 MV의 `project_id`를 SA로 복사하지 않는다. |
| DEC17-02 | `bda_project` **최초 등록 시 과제유형(`MV`/`SA`)과 Study No.를 입력**하고 업무 식별키로 사용 | MV: `DDS26-482_TAM_FV`, SA: `DDS26-661AN`은 사례값. 두 유형을 구분해 식별·검색·중복 검증한다. |
| DEC17-03 | **최초 과제 등록 시 종(Species), 생체 매질(Matrix), 분석물질(Analyte)을 입력·선택** | 과제 기본 필드의 단일 저장 원천을 `bda_project`로 정의. 문서별 중복 입력 금지. |
| DEC17-04 | **시험약 제품명, 대조약 제품명도 최초 `bda_project` 등록에서 기록** | SA에서 입력·유지하고 SAP/SAR에 공유. MV에서는 업무 비적용 가능하되 컬럼을 동일하게 제공. |
| DEC17-05 | 검체분석기관, 의뢰사, **대조약 제조사**는 `bda_organization` 기존 등록 항목을 선택 | `bda_project`에 기관별 FK 컬럼 3개. 대조약 제조사는 **`bda_organization`에 '의뢰사' 구분으로 등록**하고 `bda_project.reference_drug_manufacturer_org_id`에 저장. |
| DEC17-06 | `bda_project` 하위에 MVP/MVR 또는 SAP/SAR 관계를 각각 구성 | MV Project → MVP 승인 → MVR 작성·승인. SA Project → SAP 승인 → SAR 작성·승인. 서로 다른 Project 간 승계 금지. |
| DEC17-07 | `bda_study`는 `bda_project`의 **상세 수행 정보**를 관리 | `bda_project.study_no`가 정본(canonical). `bda_study`와 프로젝트가 단일 Study No.를 중복 보유·수정하지 않도록 정규화. |
| DEC17-08 | 이전 `D-SA-WORKSPACE`(SAP/SAR 소속 미결정)는 **이번 업무 지시로 해소** | SA 전용 Project/Study Workspace에 SAP/SAR 포함을 확정한다. MVP/MVR 개발 완료 후 동일 Workspace 포함 여부를 묻는 구 게이트 제거. |
| DEC17-09 | SAP 원본의 과거 MV 번호 언급은 **관련 과제 연결 근거로 사용하지 않음** | 템플릿 재현상 필요한 경우 **문서 작성용 독립 자유 텍스트/참고 기재**만 허용. MV FK·조회·자동승계·연관 과제 카드는 금지. |
| DEC17-10 | 분석 조건 코드, 문서 매핑, 기관·마스터·문서 승인 이력의 보존 정책 유지 | 승인된 계획서·보고서는 사용 당시 데이터 및 기관 표시값 스냅샷과 연결하여 보존. |

### v0.16과 명시적으로 달라지는 부분

- `bda_analysis_study.kind` 중심의 **유형 미정/SA 소속 보류**에서, `bda_project.project_type` 중심의 **서로 독립된 MV Project / SA Project**로 변경한다.
- 이전 `bda_project.project_no`와 `bda_analysis_study.study_no`의 분리 가정은 이번 요구에 맞게 재검토한다. **업무 구분키 Study No.는 `bda_project`에서 최초 수집**한다.
- `validated_method_study_id`, `VALIDATED_METHOD_REFERENCE`, MV↔SA link table, 동일 Project 자동 병합을 **신규 생성하지 않는다**. 기존 물리 컬럼/기록이 있으면 W00 후 참조 목록·공식 기록·CSV 영향 확인 및 단계적 단절을 실시한다(즉시 DROP 금지).
- `D-SA-WORKSPACE`, `BLOCKED_BY_DECISION`, `SAME_WORKSPACE/SEPARATE_WORKSPACE` 선택 경로는 구버전 정책으로 보고 **더 이상 개발 정지 조건이 아니다**. SA용 독립 Project 컨텍스트를 사용한다.
- **W00 이후 MVP P1과 MVR 기능 병행 개발**은 유지하되, 운영 MVR 생성은 공식 승인된 MVP 버전을 요구한다. SAP→SAR도 동일하다.

## 1. 실제 첨부 Word의 근거와 해석

| 출처 문서 | 실제 표시/관찰 | v0.17 반영 |
|---|---|---|
| `BPF-ANA-D-023_05 분석법밸리데이션 계획서_발효일 2026.04.30_byh.docx` | 표지 `Method Validation Study No. : $$DDS**-***_***_FV$$`, 제목 `$$[종]$$ $$[생체 매질]$$ 중 $$Analyte$$`, 머리글 Analytical Compound | `project_type='MV'`에서 Study No., species, matrix, analyte를 **프로젝트 등록 시** 확정. Word 원본 표식은 필드 사전에 정규화. |
| MVP 실제 문서(Tamsulosin) | Study `DDS26-482_TAM_FV`, 계획서 `DDS26-482_TAM_FV_P`, 사람·혈장·Tamsulosin | Project Study No.와 **개별 문서번호/Revision** 구분. |
| MVR 실제 문서(Tamsulosin) | 동일 Study `DDS26-482_TAM_FV`, 보고서 `DDS26-482_TAM_FV_R_Interim_V2` | 동일 MV Project 안에서 **승인된 MVP→MVR** 데이터 승계. |
| SAP 실제 문서(Tamsulosin) | Study `DDS26-661AN`, Clinical Study `DDS26-005BE`, `!!!의뢰사이름!!!`, `!!!시험약제품명!!!`, `!!!대조약제조사이름!!!`, `!!!대조약제품명!!!` | SA Project 고유 Study No.; Clinical No. 별도. 의뢰사·대조약 제조사 Organization 선택 + 시험약·대조약명 등록. |
| SAR 실제 문서(Tamsulosin) | 동일 SA Study `DDS26-661AN`, 보고서 `DDS26-661AN_R`, SAP와 동일 의뢰사·제품 후보 | **승인 SAP→SAR** 데이터 승계. |

**근거와 업무 결정 구분**: 샘플 SAP 본문에는 별도의 MV 번호(`DDS26-482_TAM_FV`)가 한 번 참고 문맥으로 나타나지만, 이 사실만으로 시스템상의 MV·SA 소속 관계가 생성되지는 않는다. **이번 사용자 결정(관련성 없음)이 데이터 관계 설계에 우선**한다. 과거 참고 문구를 출력할 필요가 있다면 Project FK가 아닌 `document.reference_text` 등 **문서별 독립 문자열**로만 취급하고 자동조회/연계하지 않는다.

`!!!...!!!`은 이름이 붙은 미해결 표식이지 실제 기관/제품 데이터가 아니다. 샘플의 회사 이름·분석물질·임상시험번호·날짜·농도를 신규 Project의 운영 기본값으로 자동 등록하지 않는다.

## 2. 목표 도메인 구조 및 업무 식별자

```mermaid
flowchart TB
  MV["bda_project: project_type=MV<br/>study_no=DDS26-482_TAM_FV"] --> MVS["bda_study: MV 상세 정보"]
  MVS --> MVP["MVP 계획서<br/>승인 버전"]
  MVP -->|"동일 프로젝트, 승인본만 승계"| MVR["MVR 보고서<br/>직접 입력 + 결과 + 승인"]
  SA["bda_project: project_type=SA<br/>study_no=DDS26-661AN"] --> SAS["bda_study: SA 상세 정보"]
  SAS --> SAP["SAP 계획서<br/>승인 버전"]
  SAP -->|"동일 프로젝트, 승인본만 승계"| SAR["SAR 보고서<br/>직접 입력 + 결과 + 승인"]
  ORG["bda_organization<br/>검체분석기관 / 의뢰사"] --> MV
  ORG --> SA
```

> MV와 SA 사이에는 업무 FK·관계선이 **없다**. 그림은 두 개의 독립 과제 예시이다.

### 2.1 Project와 Study의 역할 및 정규화

| 엔터티 | 책임 | 핵심 식별자 | 데이터 소유권 |
|---|---|---|---|
| `bda_project` | 과제 등록·목록·Workspace 헤더·공통 선택값 | `project_id` PK, **(`project_type`, `study_no`) UNIQUE** | Study No., 종·매질·분석물질, 시험약·대조약 제품명, 기관 FK, 과제 상태 |
| `bda_study` | 과제별 분석 수행/계획 상세 | `study_id` PK, `project_id` UNIQUE FK | Clinical Study No.(SA), 일정, 분석 담당/수행 정보 및 계획 수행 상태. **Study No. 정본 중복 생성 금지** |
| `bda_document` | 프로젝트의 MVP/MVR/SAP/SAR 문서 인스턴스 | `document_id` PK, `study_id` FK | 문서유형, 문서번호, 상태, 템플릿 선택 |
| `bda_document_version` | 승인/개정 문서의 불변 기록 | `document_version_id` PK | 승인자·일시, 바인딩·입력 데이터 스냅샷, 파일·해시·서명 |
| `bda_document_relation` | **동일 Study 계획서→보고서** | source/target 문서 버전 | `MVR_FROM_APPROVED_MVP` 또는 `SAR_FROM_APPROVED_SAP`만 |
| `bda_organization` | 기관 기본정보 마스터 | `organization_id` PK | 기관유형(검체분석기관/의뢰사), 이름·주소·전화·사용 상태 |

- 1차 목표는 **과제 1개당 Study No. 1개**. `bda_project(1) — (1)bda_study`로 구현하되, 현재 DB가 `bda_analysis_study`나 다른 명칭의 동등 데이터를 갖고 있다면 W00에서 식별·연계·마이그레이션한다.
- 이미 존재하는 `bda_study.study_no`는 W00에서 사용처를 조사하고, 이행 기간에는 **`bda_project.study_no`에 대한 읽기 전용 호환 필드/view**로 유지할 수 있다. Project와 Study 양쪽에서 서로 다른 Study No.를 별도로 편집하는 기능 금지.
- 모든 Project는 `MV` 또는 `SA` 중 정확히 하나이다. **한 Project 안에 MV와 SA를 함께 등록하는 기능 금지**.
- `bda_project.study_no`는 문서번호가 아니다. 예: MV Study `DDS26-482_TAM_FV` ≠ MVP 문서 `..._P` ≠ MVR 문서 `..._R_Interim_V2`.
- `Clinical Study No.` (`DDS26-005BE`)는 SA의 별도 항목으로서 `bda_project.study_no` 또는 MV Study No.를 대체하지 않는다.

## 3. `bda_project` 목표 컬럼 명세

> 컬럼명은 본 명세의 **목표 정식명**이다. 실제 사용 중인 물리 컬럼명/PK/FK는 Codex W00에서 확인하여 기존 컬럼을 되도록 재사용한다. 표의 필수 여부는 화면·업무 검증을 포함한 목표 규칙이다.

| 컬럼(권장형) | MV | SA | 설명·출처 및 검증 |
|---|---|---|---|
| `project_id BIGINT` | 필수 | 필수 | 내부 PK. 사용자에게는 Study No. 표시 |
| `project_type VARCHAR(2)` | `MV` | `SA` | 첫 단계에서 선택. 생성 후 과제·문서 사용 이력이 있으면 변경 불가 |
| **`study_no VARCHAR(120)`** | 필수 | 필수 | 최초 등록 시 **Method Validation Study No. / Sample Analytical Study No.**로 다른 라벨 표시. `(project_type, study_no)` 유니크. 정규식·접두부 구조를 추측하지 않음 |
| **`species_code_revision_id BIGINT`** | 필수 | 필수 | `$$[종]$$`에 대응. 분석 조건 코드의 **선택된 revision** 보존. 표기 예시: 사람 |
| **`matrix_code_revision_id BIGINT`** | 필수 | 필수 | `$$[생체 매질]$$`에 대응. 선택된 revision 보존. 예: 혈장 |
| **`analyte_name VARCHAR(255)`** | 필수 | 필수 | `$$Analyte$$` 입력 또는 분석물질 마스터 선택으로 확정한 표시명. 예: Tamsulosin. 대·소문자 출력은 템플릿 서식/출력 규칙 적용 |
| `analyte_id BIGINT NULL` | 선택 | 선택 | 기존 `bda_analyte` 마스터가 있는 경우 참조. `analyte_name`은 생성 당시 사용자가 확정한 이름. 마스터 삭제/개정 시 추적 |
| **`test_product_name VARCHAR(500)`** | 비적용 가능 | 등록 대상 | `!!!시험약제품명!!!`. 최초 Project 등록, SAP/SAR 공통 사용 |
| **`reference_product_name VARCHAR(500)`** | 비적용 가능 | 등록 대상 | `!!!대조약제품명!!!`. 최초 Project 등록, SAP/SAR 공통 사용 |
| **`test_facility_org_id BIGINT`** | 필수 | 필수 | 검체분석기관. `bda_organization`에서 검색/선택 |
| **`sponsor_org_id BIGINT NULL`** | 선택/비적용 | 필수 | 의뢰사(의뢰기관). `bda_organization` 의뢰사 유형 조회/선택 |
| **`reference_drug_manufacturer_org_id BIGINT NULL`** | 선택/비적용 | 등록 대상 | 대조약 제조사. **`bda_organization`의 의뢰사 유형 조직**을 선택하되 프로젝트에는 **별도의 제조사 역할 컬럼**으로 보관 |
| `project_title VARCHAR(500) NULL` | 선택 | 선택 | 사용자 입력 과제명. 샘플 문서 제목을 자동 시드하지 않음 |
| `project_status VARCHAR(24)` | 필수 | 필수 | `ACTIVE`, `INACTIVE`, `CLOSED` 등 기존 상태 체계와 정합성 확보 |
| `row_revision BIGINT` | 필수 | 필수 | 낙관적 잠금·동시 입력 충돌 방지 |
| `created_by`, `created_at_utc` | 필수 | 필수 | 등록자·시각(UTC) |
| `updated_by`, `updated_at_utc` | 필수 | 필수 | 수정자·시각(UTC) |
| `inactivated_by`, `inactivated_at_utc` | 조건부 | 조건부 | 이미 사용된 Project 미사용 처리용. 실제 삭제 정책과 별도 |

### 3.1 중요한 컬럼 소유권 결정

1. **Study No.는 오직 `bda_project.study_no`가 정본**이다. `bda_study.study_no`를 별도로 신규 입력하지 않는다. v0.3의 `study.study_no` 바인딩은 새 정본 경로로 교체한다.
2. Species/Matrix/Analyte는 **최초 Project의 공통 항목**이며 `bda_study_method`와 `bda_analysis_code_assignment`의 동등 원천과 중복 저장하지 않는다. 이미 물리 테이블에 값이 있다면 한쪽을 정본으로 정하고 매핑·동기화는 **단일 쓰기 경로**로 처리한다.
3. 시험약·대조약 **제품명은 `bda_project` 컬럼**에 저장한다. 제품정보가 추가되더라도 이 두 필드를 다른 제품 마스터로 강제 이관하지 않는다. 문서에 인쇄되는 당시 값을 승인 문서 스냅샷에 보존한다.
4. `test_facility_org_id`, `sponsor_org_id`, `reference_drug_manufacturer_org_id`는 **서로 다른 역할의 별도 FK**다. 동일 기관이 두 역할로 선택될 수 있으나, 한 FK를 다른 FK로 자동 복사하지 않는다.
5. SA에서 `sponsor_org_id`와 제품명 2개는 최초 등록 필수(규정상/업무상 예외가 발생하면 승인된 `NOT_APPLICABLE` 상태로 명시적 관리). 대조약 제조사는 해당하는 과제에서는 반드시 선택하고, 무대조약 분석 등 적용되지 않는 경우 임의 가짜 조직을 입력하지 않고 **NOT_APPLICABLE + 사유**로 관리한다. 현재 Word 샘플은 대조약이 있는 사례다.
6. MV에서는 샘플 양식에 없는 제품명/의뢰사/대조약 제조사 입력을 강제로 요구하지 않는다. 최초 등록 화면은 공통 필드를 제공하되 **MV 비적용 필드**는 접을 수 있고 값 상태를 관리한다.
7. 분석 조건 코드 item은 등록 즉시 활성화되며 CODE_EDITOR 권한으로 변경 가능; **과거 사용 이력 있으면 삭제 불가/사용 중지만 가능**. Project는 선택 당시 코드 item revision ID를 고정한다. 새 버전이 생겨도 자동 바뀌지 않는다.

### 3.2 Project 유형에 따른 라벨·필수 규칙

| 화면 필드 | MV 선택 시 | SA 선택 시 | 실제 원천 |
|---|---|---|---|
| Study No. | `Method Validation Study No.` | `Sample Analytical Study No.` | `bda_project.study_no` |
| 종 | 종(Species) | 종(Species) | `species_code_revision_id` |
| 생체 매질 | 생체 매질(Matrix) | 생체 매질(Matrix) | `matrix_code_revision_id` |
| 분석물질 | 분석물질(Analyte) | 분석물질(Analyte) | `analyte_name` |
| 검체분석기관 | 필수 선택 | 필수 선택 | `test_facility_org_id` |
| 의뢰사 | 선택/비적용 | 필수 선택 | `sponsor_org_id` |
| 시험약 제품명 | 선택/비적용 | 등록 | `test_product_name` |
| 대조약 제품명 | 선택/비적용 | 등록 | `reference_product_name` |
| 대조약 제조사 | 선택/비적용 | 해당 시 필수 선택 | `reference_drug_manufacturer_org_id` |

## 4. `bda_study` 목표 컬럼 및 Project와의 관계

**이번 버전의 의미:** `bda_study`는 별개의 MV/SA 수행단위를 Project로부터 다시 만드는 테이블이 아니라, **최초 등록된 하나의 Project에 부속된 단일 Study 상세정보**를 관리한다.

| 컬럼(권장형) | MV | SA | 설계 내용 |
|---|---|---|---|
| `study_id BIGINT PK` | 필수 | 필수 | 내부 Study ID |
| **`project_id BIGINT NOT NULL UNIQUE`** | 필수 | 필수 | `bda_project.project_id` 참조. Project 1:1 Study(현재 범위) |
| `clinical_study_no VARCHAR(120) NULL` | 비적용 | 선택/해당 시 필수 | SA 문서의 `Clinical Study No. : DDS26-005BE`. **SA Study No.와 다름** |
| `clinical_study_title TEXT NULL` | 비적용 | 선택 | SAP/SAR 임상시험 상세 제목(시험약·대조약명을 포함하는 원문은 문안/필드별 템플릿으로 생성 가능) |
| `validation_type_code_revision_id BIGINT NULL` | Full/Partial 등 | 비적용 | MV 검증 유형·조건부 문단 적용. Project 종/매질과 구분 |
| `planned_analysis_start_date DATE NULL` | 가능 | 가능 | 계획 분석 개시일 |
| `planned_experiment_start_date DATE NULL` | 가능 | 가능 | 계획 실험개시일 |
| `planned_experiment_end_date DATE NULL` | 가능 | 가능 | 계획 실험종료일 |
| `planned_analysis_end_date DATE NULL` | 가능 | 가능 | 계획 분석종료일 |
| `study_status VARCHAR(24)` | 필수 | 필수 | 연구 상세 작성 상태. 문서 승인 상태와 혼동 금지 |
| `row_revision BIGINT` | 필수 | 필수 | 동시 수정 방지 |
| `created_by/at_utc`, `updated_by/at_utc` | 필수 | 필수 | 작성·수정 감사 정보 |

- 최초 Project 저장 시, Study 상세 레코드를 **동일 트랜잭션**에서 생성하여 연결한다. 등록 화면에서 별도의 'Study 생성' 화면으로 이동시키지 않는다.
- `bda_study`에는 `study_no`, species, matrix, analyte, 제품명, 기관 FK를 **새로운 중복 입력 컬럼으로 만들지 않는다**. 기존 호환 필드는 읽기 전용으로 관리한다.
- 실적 일정, 검증 결과, ISR 등은 `bda_study`의 계획 날짜를 덮어쓰지 않고 **문서별 보고서 데이터/결과 데이터 엔터티**에서 관리한다.
- 문서유형별 출력 라벨이 다를 수 있다(MVP `실험개시 예정일`, MVR `실험개시일`). 이 차이는 템플릿 매핑/직접입력 원천으로 분리한다.
- 기존 `bda_analysis_study`가 실물로 존재하면 `bda_study`와 동등 여부를 W00에서 판정한다. **물리 두 테이블에 동일한 Study 상세 레코드를 병행 생성하는 행위 금지**. 기존 구조를 확장할지 명칭을 이관할지는 참조·데이터 안전성 검사 뒤 결정한다.

## 5. `bda_organization` 선택·참조 정책

### 5.1 기관 등록과 선택의 분리

- 기관 정보는 관리 메뉴의 **`bda_organization` 마스터에 사전 등록**한다. 신규 Project 작성자가 기관 이름·주소·전화번호를 프로젝트마다 다시 타이핑하도록 하지 않는다.
- Project 최초 등록 중 기관이 없는 경우 **모달/Drawer에서 조직 등록(권한자) 또는 추가 요청(일반 사용자)**을 수행하고 **원래 Project 입력 폼/스크롤/선택 상태로 복귀**한다. 전용 관리자 화면 강제 이동 금지(v0.10~v0.16 UX 유지).
- **검체분석기관** 선택: `organization_type=TEST_FACILITY` 또는 현행 DB에서 검체분석기관에 해당하는 유형만 노출. 실제 코드명은 W00 조사 후 매핑.
- **의뢰사** 선택: `organization_type=SPONSOR`(화면 표시 ‘의뢰사’) 또는 이에 대응하는 현행 코드값만 노출.
- **대조약 제조사** 선택: **별도 제조사 유형을 요구하지 않는다**. `bda_organization`에 '의뢰사' 유형으로 등록한 레코드만 검색·선택하여 **`bda_project.reference_drug_manufacturer_org_id`**에 저장한다.
- 기관 레코드 사용 중지 시 **신규 선택에서는 제외**하되 이미 선택된 Project와 승인 문서의 스냅샷은 유지한다. 사용 이력 및 보존 요건에 따른 삭제 보호를 적용한다.

### 5.2 참조 컬럼별 역할

| Project 컬럼 | Organization 유형 필터 | 사용자 입력 UI | 출력 예시 |
|---|---|---|---|
| `test_facility_org_id` | 검체분석기관 (`TEST_FACILITY`) | `검체분석기관 [검색·선택]` | 표지 Test Facility, 기관명·주소·전화, 머리글/바닥글 |
| `sponsor_org_id` | 의뢰사 (`SPONSOR`) | `의뢰사 [검색·선택]` | SAP/SAR 의뢰기관, 본문 의뢰사 주소·전화 |
| **`reference_drug_manufacturer_org_id`** | **의뢰사 (`SPONSOR`)** | `대조약 제조사 [의뢰사 목록 검색·선택]` | SAP/SAR `!!!대조약제조사이름!!!` |

`organization_type` 값 `SPONSOR`, `TEST_FACILITY`는 **설계 개념 코드**다. 실물 `bda_organization.organization_type` 값이 `CLIENT`/`ANALYTICAL_LAB` 등이라면 Codex W00에서 표준 라벨과 코드 매핑을 정의하며, 확인 없이 별도 유형을 중복 생성하지 않는다.

### 5.3 기관 선택값의 표시·승인 스냅샷

- Project에는 **org ID**를 기록한다. UI는 `bda_organization`의 표시명/주소/전화/유형을 함께 보여준다.
- MVP/SAP 작성 초안은 해당 Project의 선택기관 정보를 초기값으로 제안한다. 사용자가 승인된 문안/역할 범위 내에서 확인·수정할 수 있게 한다.
- **MVR/SAR에서 기관 정보를 가져올 때는 '최신 기관 마스터'가 아니라 승인된 MVP/SAP 문서의 당시 스냅샷이 우선**이다. 실제 보고서 작성 시 달라진 기관 정보를 표시할 경우 차이 비교·사유·검토를 요구한다.
- 조직 마스터 개정으로 **승인된 문서의 이름·주소·전화번호를 자동 재작성하면 안 된다**.
- 프로젝트 FK와 문서 스냅샷의 차이를 자동 데이터 정합성 실패로 보지 말고, 변경 시점/승인 원천을 화면에서 비교하도록 한다.

## 6. 실제 Word·기존 표식 → Project/Study/Organization 항목 매핑

| Word 문서·위치 | 기존 표기 | Canonical 필드 | Source | 원본 데이터 소유자 |
|---|---|---|---|---|
| MVP 표지 | `Method Validation Study No.` | `project.study_no` | PROJECT | `bda_project.study_no` (`MV`) |
| MVR 표지/확인서 | `Method Validation Study No.` / 시험번호 | `project.study_no` | PLAN_APPROVED_SNAPSHOT | 승인 MVP의 Project Study No. |
| SAP 표지 | `Sample Analytical Study No.` | `project.study_no` | PROJECT | `bda_project.study_no` (`SA`) |
| SAR 표지/확인서 | `Sample Analytical Study No.` / 시험번호 | `project.study_no` | PLAN_APPROVED_SNAPSHOT | 승인 SAP의 Project Study No. |
| MVP 작성용 표지·개요 | `$$[종]$$`, `$$[Species]$$` | `project.species` | ANALYSIS_CODE | `bda_project.species_code_revision_id` |
| MVP 작성용 표지·개요 | `$$[생체 매질]$$`, `$$[matrix]$$` | `project.matrix` | ANALYSIS_CODE | `bda_project.matrix_code_revision_id` |
| MVP 작성용 표지·머리글·본문 | `$$Analyte$$`, `$$analyte$$` | `project.analyte_name` | PROJECT | `bda_project.analyte_name` |
| SAP/SAR 분석 제목 | `사람 혈장 중 Tamsulosin` 등 | `project.species` / `project.matrix` / `project.analyte_name` | PROJECT | 등록값; 샘플 표현을 기본값으로 저장하지 않음 |
| MVP/MVR/SAP/SAR 표지·헤더/푸터 | `!!!검체분석기관이름!!!` 등 | `organization.test_facility.*` | ORGANIZATION / SNAPSHOT | `project.test_facility_org_id` → `bda_organization` |
| SAP/SAR 표지·본문 | `!!!의뢰사이름!!!`, `!!!의뢰사주소!!!`, `!!!의뢰사전화번호!!!` | `organization.sponsor.*` | ORGANIZATION / SNAPSHOT | `project.sponsor_org_id` → `bda_organization` |
| SAP/SAR 표지·본문 | `!!!대조약제조사이름!!!` | `organization.reference_drug_manufacturer.name` | ORGANIZATION / SNAPSHOT | **`project.reference_drug_manufacturer_org_id` → 의뢰사 유형 조직** |
| SAP/SAR 표지·본문 | `!!!시험약제품명!!!` | `project.test_product_name` | PROJECT / SNAPSHOT | `bda_project.test_product_name` |
| SAP/SAR 표지·본문 | `!!!대조약제품명!!!` | `project.reference_product_name` | PROJECT / SNAPSHOT | `bda_project.reference_product_name` |
| SAP/SAR 표지 | `Clinical Study No.` | `study.clinical_study_no` | STUDY | `bda_study.clinical_study_no` (`SA`) |
| MVP/MVR 및 SAP/SAR 표지/머리글 | `..._P`, `..._R`, `(Ver. 01)` 등 | `document.document_no` / `document.revision` | DOCUMENT | `bda_document` 및 `bda_document_version` |

**표식 컴파일 지침:** 사용자가 제공한 `$$[종]$$`와 같은 옛 표기는 작성용 템플릿의 **레거시 식별 문자열**일 뿐 신규 표식 v0.8 문법의 정상 key가 아니다. `project.species`/`project.matrix`/`project.analyte_name` canonical field와 `{{species.ko}}`, `{{matrix.ko}}`, `$$project.analyte_name$$` 등 정식 표식으로 정규화 후 SDT/manifest 앵커를 생성한다. 기존 Word의 본문·서식·표·머리글·바닥글은 변경 최소화.

**주의:** `project.species`와 `project.matrix`는 프로젝트에 고정된 코드 revision에서 확정 출력명을 선택하는 읽기 모델이다. 동등 값을 `bda_study_method`에 재기록하여 별도 원천을 만들지 않는다.

## 7. 계획서→보고서 데이터 승계와 승인 워크플로

### 7.1 MV Project — MVP→MVR

```text
MV Project 생성 (Study No., 종/매질/분석물질, 기관 등 등록)
  └─ bda_study 상세/분석 계획
      └─ MVP 작성 → 필드 저장 → 문서 검증 → 전체 DOCUMENT_APPROVED
          └─ MVR 작성 가능
              ├─ 승인 MVP 버전 선택(원천 ID/hash·승인자·승인일 확인)
              ├─ 가져올 항목 미리보기(원천/현재값/계획값/변경 사유)
              ├─ MVR 직접 입력·실적 및 Excel/PDF 결과자료 연결
              └─ MVR 검증 → 별도 DOCUMENT_APPROVED
```

- **운영용 MVR 작성 시작 조건:** 현재 **동일 MV Project + 동일 `bda_study`**에 속한 MVP가 전체 `DOCUMENT_APPROVED` 상태여야 한다.
- P1 범위의 내부 `DATA_APPROVED` 스냅샷은 **`TEST_ONLY` 시험 생성·승계**에 한해 사용한다. 실제 운영 MVR 발행·승인 원천이 될 수 없다.
- 승인된 MVP에서 가져온 값은 MVR Draft에 `source_plan_document_version_id`, `field_key`, `mapping_revision`, `snapshot_sha256`, `source_value_revision` 등으로 출처를 남긴다.
- MVP 승인본 이후 Project 마스터 또는 코드가 수정되어도 **MVR 가져오기 원천이 자동 변경되지 않는다**. 재가져오기는 대상/차이/사유 확인 후 트랜잭션 적용한다.
- MVR 고유 결과(분석 실적, Figure/Table, 검량/QC/통계 등)는 MVP 값을 복사하지 않고 보고서 직접 입력/검증된 결과자료로 관리한다.

### 7.2 SA Project — SAP→SAR

```text
SA Project 생성 (Study No., Clinical No., 종/매질/분석물질, 제품명 2개, 기관 3역할)
  └─ bda_study 상세/검체분석 계획
      └─ SAP 작성 → 저장 → 검증 → 전체 DOCUMENT_APPROVED
          └─ SAR 작성 가능
              ├─ 동일 SA Project의 승인 SAP 버전 선택
              ├─ Study No./제품명/조직·제목/계획조건 승계
              ├─ 실제 검체결과·ISR·QC 등 보고서 고유 데이터 입력/업로드
              └─ SAR 검증 → 별도 DOCUMENT_APPROVED
```

- **운영 SAR 작성 시작 조건:** 동일 SA Project + 동일 `bda_study`의 SAP `DOCUMENT_APPROVED`.
- SAR의 실제 검체농도·ISR 결과는 SAP의 계획값으로 대체할 수 없다. `ND/BLQ/0/UNSET` 등 결과 상태 유지.
- SA Project 생성 시 MV Project 조회/연결/승계 버튼을 보여주지 않는다.
- SAP 원문에 존재하는 과거 MV 번호 문구는 사용자가 필요 시 SAP 문서 특정 필드의 **독립 참고 텍스트**로 입력/출력한다. MV Project와 연결된 식별자·FK·외래키 검증을 요구하지 않는다.
- **기존 승인 계획서 이관:** BDA 도입 전 승인 Word 사용은 v0.16의 QA 승인된 `LEGACY_APPROVED_VERIFIED` 증적 등록 정책을 유지한다. 단, 이관 대상은 반드시 **같은 유형·같은 Project의 계획서**여야 하며, 파일명만으로 자동 승인 금지.

### 7.3 문서 유형 제약

| Project 유형 | 생성 가능한 문서 | 계획서 필수 승인 관계 | 허용하지 않는 관계 |
|---|---|---|---|
| `MV` | `MVP`, `MVR` | `MVR ← APPROVED MVP` | SAP/SAR, MVR←SAP, MV↔SA |
| `SA` | `SAP`, `SAR` | `SAR ← APPROVED SAP` | MVP/MVR, SAR←MVP, SA↔MV |

문서 생성 API, 수정 API, import API, 문서 FK, 권한, 메뉴 모두 이 표를 검증한다. 유형 불일치 시 `409 PROJECT_DOCUMENT_TYPE_MISMATCH` 또는 `409 PLAN_REPORT_PROJECT_MISMATCH`.

## 8. 사용자 UI/UX — **최초 Project 등록에서 한 번에 입력**

### 8.1 Project 생성 Wizard/단일 화면

**첫 화면의 필드 노출 순서** (모바일/PC에서 동일한 논리 순서):

1. **과제 유형 선택:** `[분석방법 검증(MV)] [검체분석(SA)]` — 선택 후 Study No. 입력 라벨을 자동 전환.
2. **Study No.:** `[DDS26-482_TAM_FV     ]` 또는 `[DDS26-661AN    ]` — 예시는 placeholder이며 실제 기본값이 아님. 입력 즉시 유형+번호 중복 검증.
3. **공통 분석정보:** `종 [검색 ▼]`, `생체 매질 [검색 ▼]`, `분석물질 [선택/직접 입력]`.
4. **기관 선택:** `검체분석기관 [검색 ▼]`; SA는 `의뢰사 [검색 ▼]`, `대조약 제조사 [의뢰사 목록에서 검색 ▼]` 추가. 각 검색에는 **이름/주소/연락처 미리보기** 제공.
5. **제품정보:** SA에서 `시험약 제품명 [입력]`, `대조약 제품명 [입력]`. MV에서도 필요 시 확인 가능한 선택 입력 영역(기본 접힘).
6. **Study 상세:** SA는 `Clinical Study No.` 및 시험 제목(필요 시), MV는 검증 유형 및 분석 일정(초기값 없으면 후속 입력).
7. **저장:** `[과제 생성 및 문서 작성]` 단일 버튼. `bda_project`와 `bda_study`를 **한 트랜잭션**에 등록하고, 생성한 Workspace의 올바른 문서 유형 화면으로 이동.

- **조직 등록이 필요한 경우:** 모달 내 `[기관 추가 요청]` 또는 권한자 `[새 기관 등록]`; 닫으면 같은 Project 폼·스크롤·입력값 유지. 예전 검색/등록 화면 강제 이동 금지.
- **코드 값이 없으면:** 코드 권한자는 Drawer에서 등록(등록 즉시 ACTIVE); 일반 사용자는 `[코드 추가 요청]` 후 해당 필드를 UNSET/미완료로 남김. 필수값 미해결 상태에서 공식 문서 생성 차단.
- 기본값은 시스템에서 확정된 기관/사용자 프로파일만 제안한다. **Tamsulosin 샘플의 Study No., 제품명, 사람/혈장 등은 실제 사용자 입력 없이 운영 DB에 자동 저장하지 않는다**.
- `bda_study` 별도 화면에 다시 들어가 Study No./분석물질/기관을 재입력하도록 만들지 않는다.
- 저장 성공 후 상단 Sticky 컨텍스트: `[과제 유형] > [Study No.] > [MVP/MVR 또는 SAP/SAR] > [문서 상태]`.
- 취소/모달/검증 실패 시 이미 입력한 값·선택 항목을 보존하고, 중복 입력 오류는 해당 필드 옆에 직접 안내한다.

### 8.2 Workspace 문서 카드 및 단계별 활성화

| 현재 상태 | MV Workspace | SA Workspace |
|---|---|---|
| Project 최초 등록 | `MVP 작성` 활성, `MVR 작성` 비활성(승인 대기) | `SAP 작성` 활성, `SAR 작성` 비활성(승인 대기) |
| 계획서 작성 중 | 목차별 MVP 입력·Word 위치 표시 | 목차별 SAP 입력·Word 위치 표시 |
| 계획서 승인 완료 | `MVR 작성` 활성, 승인 MVP 데이터 가져오기 | `SAR 작성` 활성, 승인 SAP 데이터 가져오기 |
| 보고서 작성 중 | 원천 계획값/직접 입력값/결과자료를 한 화면에서 구분 | 동일 방식 재사용 |
| 보고서 승인 완료 | 과제 Workspace에서 MVP/MVR 승인본·이력 조회 | 과제 Workspace에서 SAP/SAR 승인본·이력 조회 |

- 문서 작성 중 관리 메뉴 이동 **0회**(v0.16 UX 원칙). 코드/기관 검색은 인라인 Drawer/Modal.
- 좌측 목차(템플릿 순서) + 중앙 입력/선택 + 우측 Word 미리보기, 원천/수정 출처 표시, 이전 목차/스크롤/초안 복구와 다중 편집 충돌 처리 유지.
- MVR/SAR는 보고서 생성 Stepper(승인 계획서 선택→가져오기→직접 입력→결과자료→Word 확인) 방식 유지.
- MV/SA는 **별도 Workspace**이므로 문서 선택에서 반대 유형의 서식/부모 과제를 검색하지 못한다.

## 9. 권장 DB 제약 및 목표 DDL 예시 (MariaDB)

**주의**: 아래는 **신규 DB용 개념 DDL**이다. 현재 DB에서 `CREATE`/`ALTER`/`DROP` 직접 수행하기 전에 **W00: SHOW CREATE TABLE 및 현행 Mapper/Controller/데이터 인벤토리** 필수. `bda_organization`의 실제 PK, 코드 revision PK, FK 이름, 인증 사용자 ID 타입, 컬럼 명세에 맞춰 변형한다. 이 예시는 기존 레코드 이관을 포함하지 않는다.

```sql
-- [TARGET MODEL ONLY] 기존 실물 테이블이 있으면 CREATE 금지, 단계별 ALTER 작성.
CREATE TABLE bda_project (
    project_id BIGINT NOT NULL AUTO_INCREMENT,
    project_type VARCHAR(2) NOT NULL,                 -- MV / SA
    study_no VARCHAR(120) NOT NULL,
    species_code_revision_id BIGINT NOT NULL,
    matrix_code_revision_id BIGINT NOT NULL,
    analyte_id BIGINT NULL,
    analyte_name VARCHAR(255) NOT NULL,
    test_product_name VARCHAR(500) NULL,
    reference_product_name VARCHAR(500) NULL,
    test_facility_org_id BIGINT NOT NULL,
    sponsor_org_id BIGINT NULL,
    reference_drug_manufacturer_org_id BIGINT NULL,
    project_title VARCHAR(500) NULL,
    project_status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    row_revision BIGINT NOT NULL DEFAULT 0,
    created_by BIGINT NOT NULL,
    created_at_utc DATETIME(6) NOT NULL,
    updated_by BIGINT NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    inactivated_by BIGINT NULL,
    inactivated_at_utc DATETIME(6) NULL,
    PRIMARY KEY (project_id),
    CONSTRAINT ck_bda_project_type CHECK (project_type IN ('MV','SA')),
    CONSTRAINT uk_bda_project_type_study_no UNIQUE (project_type, study_no),
    KEY idx_bda_project_facility (test_facility_org_id),
    KEY idx_bda_project_sponsor (sponsor_org_id),
    KEY idx_bda_project_reference_manufacturer (reference_drug_manufacturer_org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE bda_study (
    study_id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    clinical_study_no VARCHAR(120) NULL,
    clinical_study_title TEXT NULL,
    validation_type_code_revision_id BIGINT NULL,
    planned_analysis_start_date DATE NULL,
    planned_experiment_start_date DATE NULL,
    planned_experiment_end_date DATE NULL,
    planned_analysis_end_date DATE NULL,
    study_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    row_revision BIGINT NOT NULL DEFAULT 0,
    created_by BIGINT NOT NULL,
    created_at_utc DATETIME(6) NOT NULL,
    updated_by BIGINT NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    PRIMARY KEY (study_id),
    CONSTRAINT uk_bda_study_project UNIQUE (project_id),
    CONSTRAINT fk_bda_study_project FOREIGN KEY (project_id)
        REFERENCES bda_project(project_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 실제 bda_organization PK / 코드 Revision PK를 W00에서 확인한 뒤 FK 추가.
-- 예시:
-- ALTER TABLE bda_project ADD CONSTRAINT fk_project_facility
--   FOREIGN KEY(test_facility_org_id) REFERENCES bda_organization(organization_id) ON DELETE RESTRICT;
-- ALTER TABLE bda_project ADD CONSTRAINT fk_project_sponsor
--   FOREIGN KEY(sponsor_org_id) REFERENCES bda_organization(organization_id) ON DELETE RESTRICT;
-- ALTER TABLE bda_project ADD CONSTRAINT fk_project_ref_mfr
--   FOREIGN KEY(reference_drug_manufacturer_org_id) REFERENCES bda_organization(organization_id) ON DELETE RESTRICT;
```

**반드시 추가해야 할 서버/API 검증** (SQL CHECK만으로 불충분):

1. MV/SA 구분별 문서유형 및 승계 부모 유형/Study 일치.
2. `sponsor_org_id`와 `reference_drug_manufacturer_org_id`가 모두 **의뢰사 유형** 조직인지 검증, 검체분석기관 FK가 검체분석기관 유형인지 검증. MariaDB 단순 CHECK는 **참조 테이블의 유형을 비교하지 못한다**. 서비스 검증 + DB 무결성/동시성 정책을 병행한다.
3. 종/매질 Revision FK의 그룹 일치(SPECIES/MATRIX), ACTIVE 신규 선택, 이전 revision 사용 이력 보존.
4. SA의 필수 제품명/의뢰사 및 해당 시 대조약 제조사 유효성, 문서 승인 조건.
5. 중복 `study_no`: 공백·문자 정규화, DB collation에 의한 대소문자 비교 정책, Project 유형별 고유성. 문서번호 정규식은 임의 가정 금지.
6. 이미 문서에 사용된 Project의 `project_type`/`study_no` 변경은 차단하거나 승인된 변경관리·새 Project 이관 경로로 처리. 승인 문서의 식별자/해시는 바꾸지 않음.
7. `bda_project` 등록·`bda_study` 생성·기관 선택·코드 revision 연결·Audit Trail은 **원자적 트랜잭션**. 중복 번호 경합에는 DB UNIQUE 오류를 UI 필드 오류로 매핑.
8. Project 중복 KEY를 `study_no` 단독으로 전체 유형에 걸쳐 강제할 필요가 있는지는 **현재 업무 규칙에 없는 추론**이므로 `(project_type,study_no)` 유니크를 기준으로 한다. 동일 번호가 서로 다른 유형에서 나타나더라도 서로 다른 Project임을 UI에 표시.
9. `bda_document`는 `study_id` FK로 소속을 알 수 있다. Project FK가 별도로 존재하면 **Study→Project와 다른 값 저장 금지**.

### 9.1 선택 쿼리 개념

```sql
-- 의뢰사와 대조약 제조사 선택 모달: 동일한 '의뢰사' 등록 목록을 재사용.
SELECT organization_id, name_ko, name_en, address, phone
FROM bda_organization
WHERE organization_type = :actual_sponsor_type
  AND active = 1
  AND (name_ko LIKE :query OR name_en LIKE :query)
ORDER BY name_ko;

-- Project 구분 + Study No.로 조회 (반대 유형과 같은 Workspace를 만들지 않음).
SELECT p.*, s.study_id, s.clinical_study_no
FROM bda_project p
JOIN bda_study s ON s.project_id = p.project_id
WHERE p.project_type = :project_type
  AND p.study_no = :study_no;
```

> `:actual_sponsor_type`, `active`, `name_ko` 등은 예시. 현행 `bda_organization`의 PK/컬럼 및 유형 코드 실제값을 W00에서 확인하여 MyBatis Mapper에 매핑한다.

## 10. API 및 화면 전환 계약

| API 후보 | 요청/검증 | 응답/UX |
|---|---|---|
| `POST /api/bda/projects` | `projectType`, `studyNo`, species/matrix revision, analyte, 제품명, 3기관 ID, 상세 Study | Project/Study 원자적 등록 후 `projectId`, `studyId`, URL 반환 |
| `GET /api/bda/projects/check-study-no?projectType=MV&studyNo=...` | 유형+번호 중복 사전 검사(실제 최종 판단은 DB UNIQUE) | 필드 옆 인라인 표시 |
| `GET /api/bda/organizations?role=TEST_FACILITY&q=...` | 검체분석기관 유형만 검색 | 기관 선택 Drawer |
| `GET /api/bda/organizations?role=SPONSOR&q=...` | 의뢰사/대조약 제조사 **양쪽에서 재사용** | 별도 FK에 선택한 `organizationId` 반환 |
| `GET /api/bda/projects/{id}` | Project+Study+기관 레이블/상태 | Sticky 컨텍스트/상세 등록 내역 |
| `PATCH /api/bda/projects/{id}` | rowRevision, 필드 변경 사유/영향/권한 | 승인 문서 영향 경고·감사·동시 수정 충돌 처리 |
| `GET /api/bda/projects/{id}/documents` | 유형에 맞는 계획서/보고서만 | MV면 MVP/MVR, SA면 SAP/SAR |
| `POST /api/bda/projects/{id}/reports` | 보고서 유형+승인 계획서 revision+동일 Study 검증 | 미승인 시 409, 맞으면 5-step 입력 UI로 이동 |

**API 응답 오류 표준**: `409 STUDY_NO_DUPLICATE`, `422 ORGANIZATION_ROLE_MISMATCH`, `422 ANALYSIS_CODE_GROUP_MISMATCH`, `409 PROJECT_DOCUMENT_TYPE_MISMATCH`, `409 PLAN_DOCUMENT_NOT_APPROVED`, `409 PLAN_REPORT_PROJECT_MISMATCH`, `409 ROW_REVISION_CONFLICT`, `403 ACCESS_DENIED`.

실제 URI는 W00의 기존 인증/메뉴/Controller 패턴을 최대한 재사용한다. 신규 중복 컨트롤러를 무조건 생성하지 않는다.

### 10.1 등록 요청 JSON 개념 예시

```json
{
  "projectType": "SA",
  "studyNo": "DDS26-661AN",
  "speciesCodeRevisionId": 101,
  "matrixCodeRevisionId": 202,
  "analyteName": "Tamsulosin",
  "testProductName": "<user-entered-test-product>",
  "referenceProductName": "<user-entered-reference-product>",
  "testFacilityOrgId": 501,
  "sponsorOrgId": 601,
  "referenceDrugManufacturerOrgId": 602,
  "study": {
    "clinicalStudyNo": "DDS26-005BE",
    "clinicalStudyTitle": "<user-confirmed-title>"
  }
}
```

**주의:** 위 숫자 `101/202/501/601/602`는 API 예시용 가짜 ID이며 실제 DB 레코드 존재를 뜻하지 않는다. Study No./분석물질 또한 **첨부 문서의 사례 표현**일 뿐 자동 등록 seed가 아니다.

## 11. W00 기존 테이블·소스 점검 및 안전한 이관

### 11.1 Codex의 필수 As-Is 인벤토리

- `SHOW CREATE TABLE`: `bda_project`, `bda_study`, `bda_analysis_study`, `bda_organization`, `bda_document`, `bda_document_version`, `bda_document_relation`, 분석 조건 코드·필드값 및 감사 테이블(존재하는 것만).
- Project 생성/수정 화면, Controller/Service/Mapper(MyBatis), Unique 인덱스, FK, `study_no` 참조 SQL, `project_no` 용도, `/project` 및 `/study` URL과 검색/사용자 권한.
- 현행 기관 유형값과 조직 데이터의 `name_ko`, `name_en`, 전화, 주소, 활성/미사용, 대표자 구분 등을 확인한다. **임의로 `SPONSOR` enum 추가하지 않는다**.
- `bda_study.study_no`와 `bda_analysis_study.study_no`가 존재하면 **행 수·중복·값 불일치·소유 참조** 조사. 하나의 정본으로 이관하기 전 서명/공식 기록/생성본 데이터 연결을 점검한다.
- 기존 SA↔MV relation/reference/FK가 있다면 **연결 사용처를 전수 조회**. 신규 연결 생성을 중단하고, 역사적/승인 기록 참조 보존 필요성 확인 후 차단·비활성·계약 단계에서 제거. 레거시 기록의 물리 삭제 금지.

### 11.2 Expand → Migrate → Contract

1. **EXPAND:** 기존 Project/Study에 필요한 nullable 후보 컬럼·인덱스·API 호환 필드·읽기 전용 뷰 추가. 신규 UI와 기존 화면 동시 운영 시 단일 쓰기 경로 강제.
2. **BACKFILL:** 기존 Study No.와 Project ID 1:1 매핑. 겹치는 번호는 유형과 당시 문서 종류로 식별; **유형 불명/중복/불일치 기록은 자동 병합 금지**. 실제 마스터 데이터만 FK 매핑하고 `!!!` 자리표시자는 UNSET.
3. **VERIFY:** Word/DB 상호 확인, Project→Study→Document→Version/승인/해시 그래프 확인, org ID 역할·유형 검사, 문서 출처 동등성 검증, 손실/중복 0.
4. **CUTOVER:** 신규 API/화면에서 Project 최초등록이 정본이며 Study Number/Species/Matrix/Analyte/Organization의 단일 쓰기 경로만 사용. 이전 엔드포인트는 deprecated/호환 read-only.
5. **CONTRACT:** 실제 사용자/QA 변경관리 승인, 백업·회귀시험·복구 시험 후에만 옛 중복 컬럼/화면·필요 없는 FK를 정리. 전자기록·Audit Trail의 원천/스냅샷은 유지.

### 11.3 과거 데이터 처리의 경계

- 기존 `bda_analysis_study`가 이미 사용 중이면 무조건 `bda_study` 신규 테이블을 만들어 데이터를 복제하지 않는다. **논리 이름은 `bda_study`지만 실제 물리 구현은 W00 후 동등 테이블을 재사용·개명하는 방식 중 선택**한다.
- 과거 승인 문서/서명과 연결된 원본 Study No.는 신규 Project로 이관하더라도 **승인 버전 스냅샷 값**을 그대로 보존한다.
- 기존에 독립된 MV Study와 SA Study를 한 Project에 함께 보관했던 실물 데이터가 확인되면 **유형별 새 Project로 분리해야 한다는 업무 규칙**을 적용하되, 사용자 연결/권한/파일/승인·감사 영향을 전수 검증하고 마이그레이션 계획서에 사례별 처리 내역을 남긴다.
- `project_type`, `study_no`, 기관 FK, 종/매질 코드 ID 등의 실제 값 검증/이관이 불가능하면 임의 데이터로 보정하지 않고 `MIGRATION_REVIEW_REQUIRED` 목록으로 남긴다.

## 12. 코드·기관·매핑·Master 사용 이력 정책(v0.16 유지)

| 대상 | 신규 등록·수정 | 사용 중지 | 삭제 |
|---|---|---|---|
| 분석 조건 코드 | 등록 즉시 ACTIVE; 수정은 새 revision | 가능 | **과제 할당·시험 생성·문서/규칙 등 사용 이력 1회 이상이면 삭제 불가** |
| 기관(`bda_organization`) | 유형·명칭 등 권한 내 수정·이력 기록 | 가능 | 사용 중 또는 과거 문서/감사/보존 관계가 있으면 삭제 불가. 미사용이면 정책상 논리 삭제 가능 |
| 문서 매핑 항목 | 템플릿 신규 revision에서 수정 | 가능 | 실제 사용/승인 이력이 있으면 불변 보존. 미사용 초안 항목만 삭제 |
| Project/Study | 수정은 영향분석·이력 | 가능 | 문서/승인/기본값 참조/사용 이력 있으면 삭제 금지. 순수 미사용 초안만 논리 삭제 검토 |
| 공식 승인 문서 | 새 버전 발행 | 폐기/무효화 상태 | 직접 삭제 불가(보존/규정에 따른 별도 절차) |

수정된 기관·코드·프로젝트 정보는 **새 초안에만 선택적으로 적용**하며, 이미 승인된 MVP/SAP 및 해당 승인본을 참조하는 MVR/SAR 값은 자동 갱신하지 않는다.

## 13. 단계별 Codex 개발 지시 및 승인 게이트

| 게이트 | 개발 내용 | PASS 조건 |
|---|---|---|
| **W00** | 실물 Project/Study/Organization/문서·코드 DB, As-Is 버튼·화면 이동·Mapper 조사 | 엔터티 중복·FK·데이터 영향·이관 설계/리스크 보고 |
| **P0-DB17** | Project type+Study No. 정본 전환, `bda_study` 1:1 상세, 기관 3역할 FK, 종/매질/분석물질/제품명, 제약·마이그레이션 | 유형·번호 유니크, 기관 필터, 감사·승인본 데이터 보존 PASS |
| **P1-MVP / P1-MVR-PARALLEL** | MV Project 등록+MVP 표지~6장 입력; MVR 작성 UI/목차·직접입력 개발 착수 | 승인 전 운영 MVR 작성 차단, P1 TEST_ONLY 격리 |
| **G-UX-P1** | 최초 Project 등록과 MVP 입력, MVR 작성 클릭 프로토타입/UAT | 관리 화면 이동 0회, Draft/Drawer 상태 복귀, 중복 번호·기관 없음 안내 및 정량 UX 시험 |
| **P2-MV-FULL** | MVP 전체 Word·매핑 승인 + MVR 승인 MVP 가져오기·결과·보고서 작성/승인 | 같은 MV Project + MVP 공식 승인 버전, 원천 해시·감사·필드 차이 PASS |
| **G-MV-DONE** | MVP/MVR 기능·CSV·운영검증 완료 | MV 프로젝트 간/SA 유형 교차 승계 0건 |
| **P3-SAP** | **별도 SA Project** 최초 등록(제품/기관/임상정보) + SAP 작성/승인 | MV 관계 없음, SA 고유 Study No., 의뢰사 유형 2역할 저장 |
| **P4-SAR** | 승인 SAP→SAR 직접 입력·결과·Word 생성/승인 | 같은 SA Project, SAP 승인 원천 고정, 제품/기관 승계, 실적/ISR 검증 |
| **G-OPS** | 4종 CSV/QA·SOP/운영 승인 | 데이터 소유권·이관·Audit Trail·상태·사용성 종합 PASS |

**구 `D-SA-WORKSPACE` 결정 게이트는 종료(OBSOLETE)**. 본 업무 결정으로 SA Project를 MV와 별개로 등록하며 SAP/SAR는 SA Project 내에 존재한다. Codex는 해당 결정을 재질문하거나 MV 완료 후에 다시 판단하지 않는다.

## 14. 수용 기준 (v0.17 신규 RTM 항목)

| ID | 수용 기준 및 시험 방식 |
|---|---|
| `DB17-AC-01` | 신규 등록 시 `MV`/`SA` 구분을 선택하고 Study No.가 `bda_project`의 업무 식별키로 저장·조회된다. Project type 라벨 전환 시험. |
| `DB17-AC-02` | `(project_type,study_no)` 중복 등록(동시 실행 포함)이 DB UNIQUE/서버에서 거부되며 사용자에게 해당 필드 오류가 표시된다. |
| `DB17-AC-03` | MV와 SA는 별도 Project/Study이며 상대 유형 문서 카드·FK·자동 문서 승계가 없다. |
| `DB17-AC-04` | Project 생성 단일 작업이 `bda_project`와 `bda_study`를 원자적으로 등록하며 중간 실패 시 두 레코드 모두 롤백된다. |
| `DB17-AC-05` | Species, Matrix 코드는 각 Revision으로 선택되고 analyte는 최초 Project에 저장되어 MVP/SAP 표지·본문·머리글에 동일 출처로 매핑된다. |
| `DB17-AC-06` | 시험약·대조약 제품명을 SA Project 최초 등록에서 입력하고, SAP 승인 후 SAR에 정확히 승계한다. |
| `DB17-AC-07` | 검체분석기관은 검체분석기관 유형, 의뢰사는 의뢰사 유형에서만 선택 가능. 다른 유형 org ID 직접 POST도 거절된다. |
| `DB17-AC-08` | 대조약 제조사는 **의뢰사 유형**에서 선택되며 `reference_drug_manufacturer_org_id`에 저장된다. `sponsor_org_id` 값으로 덮어쓰지 않는다. |
| `DB17-AC-09` | 동일 `bda_organization`을 두 프로젝트 역할에 사용해도 FK 역할 및 당시 문서 스냅샷이 구분·보존된다. |
| `DB17-AC-10` | SAP의 Clinical Study No.는 SA Study No.와 분리되어 저장되고 SAR에 계획서 승인 원천을 통해 표시된다. |
| `DB17-AC-11` | 동일 MV Project의 전체 승인 MVP가 없으면 운영 MVR 생성·승계 불가. `DATA_APPROVED`는 TEST_ONLY에만 사용. |
| `DB17-AC-12` | 동일 SA Project의 전체 승인 SAP가 없으면 운영 SAR 생성·승계 불가. |
| `DB17-AC-13` | 다른 Project/다른 유형 계획서 가져오기는 API·서비스·DB 관계 검증으로 차단된다. |
| `DB17-AC-14` | MVP/SAP 프로젝트 정보 개정 이후에도 승인된 문서 및 보고서의 원천 plan snapshot/hash가 자동 변경되지 않는다. |
| `DB17-AC-15` | SAP 원본에 과거 MV 번호 문자열이 있어도 Project FK/related study 자동 매핑이 발생하지 않는다. 별도 참고 텍스트는 허용한다. |
| `DB17-AC-16` | Code/Organization 비활성화 후 신규 선택 목록에서 제외, 기존 Project/승인 문서/감사 재현은 정상. |
| `DB17-AC-17` | Project/Study/Org 변경·보고서 승계·삭제 시도 결과가 actor/UTC/이전·신규 값/사유와 함께 Audit Trail에 기록되고 감사 실패는 업무 트랜잭션 롤백. |
| `DB17-AC-18` | Project 작성 중 기관·코드 Drawer를 열고 닫아도 미저장 입력, 선택 유형, 원래 필드 포커스/스크롤이 보존된다. |
| `DB17-AC-19` | `bda_study.study_no`, `bda_analysis_study.study_no`의 기존 데이터가 있다면 W00 이관 시 `bda_project.study_no`와 불일치·중복이 0건이거나 예외목록/승인된 처리결과를 보관한다. |
| `DB17-AC-20` | MVP/MVR/SAP/SAR Word 표지 Study No.·문서번호·종/매질/분석물질·기관·제품명/제조사가 출처와 일치하며 샘플 placeholder(`$$`, `!!!`)는 미해결 상태로 발행되지 않는다. |
| `DB17-AC-21` | v0.16에 정의된 `G-UX-P1`/MVR 5단계 작성 UX·목차 미리보기·필드값 출처·동시 수정 보호가 Project/Study 변경 후에도 정상이다. |
| `DB17-AC-22` | `D-SA-WORKSPACE` 보류 로직이 제거되고 SA는 **별도 Project**로 생성되며 SAP/SAR만 제공한다. MV Workspace에 SA 문서가 나타나지 않는다. |

### v0.16 RTM 연결/정정

- `DEC-03`, `DEC-12`, `DEC-17` 중 **SA 소속 보류/후속 의사결정** 관련 부분은 본 문서 `DEC17-01`, `DEC17-08`, `DB17-AC-03/22`로 대체한다.
- 기존 `MVR_FROM_MVP`, `SAR_FROM_SAP` 문서 관계·승인 원천·템플릿/SDT/필드매핑·감사/CSV·UX 수용 기준은 **그대로 유지하되 '동일 bda_project + bda_study' 조건으로 보완**한다.
- 기존 `validated_method_study_id` 또는 cross-study reference 관련 RTM은 **DISABLED_BY_DEC17-01**로 표시하고 이행 시험/변경관리에서 제거 여부 확인.
- `bda_project`와 `bda_study`의 중복 데이터 필드 owner 테스트, 기관 필터, 코드 revision, Project 생성 트랜잭션 및 PLAN_APPROVED 승계 테스트를 v0.16 매핑/보고서 수용기준에 필수 연결한다.

## 15. Codex 실행 지시문 (개발자용)

```text
기준선: BDA v0.16 + 본 v0.17(동일 주제 충돌 시 v0.17 우선).
1. W00에서 bda_project, bda_study, bda_analysis_study, bda_organization,
   bda_document, 버전/승인/문서승계, org/code master 실제 DDL·Mapper·UI를 읽기 전용 조사한다.
2. 신규 과제 Project의 유형은 MV 또는 SA. 최초 bda_project 등록 시
   Study No., species, matrix, analyte, test/reference product name,
   test facility/sponsor/reference drug manufacturer org ID를 받는다.
   Study No.는 project_type+study_no 구분 키이며, Study 상세 bda_study는
   같은 트랜잭션에서 1:1 생성한다. 단일 쓰기 정본을 지킨다.
3. reference_drug_manufacturer_org_id는 bda_organization에서
   '의뢰사(SPONSOR)' 유형으로 등록한 조직을 선택하도록 구현한다.
   의뢰사 sponsor_org_id와 완전히 별개의 프로젝트 컬럼을 사용한다.
4. MV와 SA는 독립 Project. MV↔SA FK/자동승계/related project 카드를 만들지 않는다.
   기존 문서 SAP의 MV 번호 언급은 문서 참고 문자열일 뿐 시스템 관계가 아니다.
5. MV Project에는 MVP(승인)→MVR(작성/승인), SA Project에는
   SAP(승인)→SAR(작성/승인)만 허용한다. 각 Report는 같은 Project 및
   Study의 전체 승인 Plan revision에서만 운영 데이터를 가져온다.
6. 사용자 과제 등록은 1개 화면에서 처리하고 기관·코드는 Drawer/Modal로 선택한다.
   문서 작성은 목차별 입력 + Word 미리보기 + 5단계 보고서 UX 유지.
7. v0.16의 D-SA-WORKSPACE 결정 유보 및 후속 질문은 폐기한다.
   SA의 독립 Workspace 소속을 이 v0.17에서 확정했으므로 재질문하지 않는다.
8. 기존 테이블/공식 승인문서/감사·서명 데이터를 삭제하지 않는다.
   Expand→Migrate→Contract, 필드별 마이그레이션 검증, UAT/CSV를 수행한다.
9. DB17-AC-01~22를 기존 RTM에 등록하고 MV/SA 교차연계 차단,
   승인 문서 승계 및 조직 선택 화면/버튼/복귀를 E2E 테스트한다.
```

## 16. 명시적 범위·미검증 사항

- **확정:** MV와 SA 독립 Project; Project별 Study No. 및 공통 입력; MVP→MVR, SAP→SAR; 검체분석기관/의뢰사/대조약 제조사 Org ID 역할; 대조약 제조사 기관유형='의뢰사'.
- **Codex W00 대상:** 현행 DB 테이블·컬럼, 사용된 `project_no`/`study_no`의 외부 참조, 실제 기관유형 DB 코드, 분석 조건 코드 revision PK, Project↔Study 물리 관계, SQL/Controller, 기존 승인 문서 보존 영향. 확인 전 물리 삭제/무조건 신규 생성 금지.
- **QA/CSV 대상:** 승인된 문서의 계획/보고서 선후관계, 데이터·기관 스냅샷, 레거시 승인 계획서 이관 정책, 문서 생성·감사 변경관리 검증. Word 파일명 `Final`만으로 승인 추정 금지.
- **샘플 한계:** Tamsulosin 샘플은 기능·매핑 검증용이며 실제 의뢰사/제조사/제품명은 `!!!...!!!` 상태다. 사업실 등록 데이터로 자동 대체 금지.

## 변경 이력

| 버전 | 날짜 | 변경내용 |
|---|---|---|
| v0.16 | 2026-12-01 | 4종 문서, 계획→보고서 승계, UI/UX 정량 기준 및 W00 등 기존 통합 기준선 |
| **v0.17** | **2026-12-02** | **MV/SA 분리 확정**, `bda_project` 최초 Study No./species/matrix/analyte/제품명/기관 3역할 소유, `bda_study` 상세 1:1, `bda_organization` 의뢰사 유형 대조약 제조사 선택, 문서 승인·승계/UX/DB 마이그레이션 및 수용기준 변경 |

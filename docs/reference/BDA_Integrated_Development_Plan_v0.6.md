# BDA 4종 문서 목차 기반 매핑·전자기록·전자서명·Audit Trail 통합 개발계획서 v0.6

- 작성일: 2026-11-24
- 시스템: **bda. — Bioanalytical Document Automation & Intelligence**
- 문서 상태: **통합 기술 개발계획 기준선(제안)**. 미확정 보고서 템플릿·규제 적용성·업무 승인 규칙은 HOLD. 본 문서 자체는 QA 승인 완료 문서가 아님.
- 적용: 검체분석 계획서/보고서 및 분석방법 검증 계획서/보고서 4종
- 기술 전제: 독립 BDA 서비스·DB; 기존 CRM/USTV 데이터베이스 직접 참조하지 않음. Spring Boot·MyBatis·MariaDB 기반 구현을 가정하되 버전/인프라는 ADR 승인 후 확정.
- 선행 기준: `BDA_Method_Validation_Design_v0.3_Baseline.md`, `BDA_Sample_Analysis_Protocol_Design_v0.4.md`, `BDA_Part11_ER_ES_AuditTrail_Design_v0.5.md`, v0.2 검토 의견, 제공된 2종 Word 및 Excel 예시.

## 0. 근거 및 확정 범위

| 구분 | 문서 유형 코드 | 근거 자료/양식 | 현재 확정 수준 | 개발 가능 범위 |
|---|---|---|---|---|
| 분석방법 검증 계획서 | `METHOD_VALIDATION_PROTOCOL` (MVP) | `1. [분석법밸리데이션 계획서]_Tamsulosin_DDS26-482_TAM_FV_Final_260728.docx` (실제 작성 사례; `BPF/ANA/D/023_05` 표기) | 목차 사용자 제공·예시 내용 확인. **승인된 빈 원본 템플릿 여부 검증 필요** | 목차·공통 필드·PoC, 실제 위치 확정은 승인본 대조 후 |
| 검체분석 계획서 | `SAMPLE_ANALYSIS_PROTOCOL` (SAP) | `BPF-ANA-D-031_05 분석계획서_발효일 2026.04.30.docx` (`BPF/ANA/D/031_05`, 발효일 2026-04-30) | 양식 원본 및 목차 확인 | 실제 템플릿 등록·위치 추출·바인딩 PoC |
| 분석방법 검증 보고서 | `METHOD_VALIDATION_REPORT` (MVR) | **원본 Word 미제공** | 문서 유형과 공통 모델만 결정 | UI/DB 스키마 공통 지원. 목차·필수값·생성은 HOLD |
| 검체분석 보고서 | `SAMPLE_ANALYSIS_REPORT` (SAR) | **원본 Word 미제공** | 문서 유형과 공통 모델만 결정 | UI/DB 스키마 공통 지원. 목차·필수값·생성은 HOLD |

**주의:** 사용자가 제시한 MVP 목차의 `12. 첨부자료`는 해당 사례 Word의 기존 11절 뒤에 추가된 *목표 목차*로 관리한다. 승인된 원본에 12절이 실제로 존재하는 것으로 가정하지 않고 변경관리 후 반영한다. SAP 양식의 본문 목차는 1~12절로 **MVP와 번호/제목이 다르므로** 두 문서의 목차를 공유·강제하지 않는다. 보고서 2종의 목차를 임의로 작성하지 않는다.

## 1. 목표와 범위

### 1.1 목표
1. **문서 유형별 독립 목차 트리**를 데이터 입력·저장·검증·Word 매핑의 진입점으로 제공한다. 표지는 별도 탭, 머리글/바닥글은 공통 영역 탭으로 관리한다.
2. 각 목차에서 **입력항목 목록·원천·실제 Word 위치·상태·미리보기**를 한눈에 확인한다.
3. 공통 Study/기관/사용자/물질/단위/계산/버전 데이터는 **한 번 저장, 여러 문서·위치에서 재사용**한다.
4. Word 템플릿별 실제 OOXML 위치(SDT, Bookmark, 앵커)를 버전 고정하고 표·문단·조건부 구간·머리글·바닥글·대체텍스트까지 검증한다.
5. GCLP 관련 CSV 및 **위험 기반 Part 11 대응 기능**: 불변 전자기록·전자서명·Append-only Audit Trail·검토·반출·복구·RTM을 설계 및 시험한다.
6. 새로운 원천 자료·보고서 Word를 등록할 때 **목차 차이 분석 → 매핑 승인 → 시험 → 템플릿 발행** 단계로 확장한다.

### 1.2 비목표/제약
- Excel은 최종 데이터 원천이 **아닌 사용자 확인 전 제안값**. 수식/결과열은 가져오지 않고 서버 승인 계산 규칙으로 재계산.
- AI는 문구 초안·누락 제안용. 공식 수치, 검증 계산, 기관/사용자/서명, 원본 기록을 자동 승인하거나 직접 덮어쓰지 않음.
- GCLP 관련성 ≠ 모든 기록의 FDA 21 CFR Part 11 자동 적용. `bda_regulatory_assessment`에서 기록 유형별 적용 근거를 평가하고 QA 승인.
- Word 서명란에 이름 출력/스캔 이미지 부착 ≠ 검증된 BDA 전자서명.

## 2. 화면 및 사용자 흐름

**메인 정보 구조**: `과제 선택 → 문서 유형(4종) → 문서 버전·템플릿 선택 → [표지] [본문 목차 트리] [머리글·바닥글] [매핑 검증] [문서 미리보기] [변경이력] [검토/서명]`.

**목차 선택 화면 3영역**:
- **왼쪽**: 템플릿 버전의 목차 트리(번호·제목·깊이·상태·오류 수). 상위/하위 펼침, 검색, 미확정 필터.
- **중앙**: 선택한 목차의 입력 항목(단순/마스터/숫자·UNIT/반복표/조건부 문안/첨부/자동계산), 원천 및 변경 사유; 공통 값인 경우 `공통 데이터 편집` 표시.
- **오른쪽**: 해당 Word 영역의 페이지/문단/표 미리보기, 바인딩 태그 강조, 동일 필드가 출력되는 **기타 위치 목록**. 페이지는 참고값이며 안정 식별자는 앵커.

**목차 상태**: `NOT_STARTED → IN_PROGRESS → VALIDATION_REQUIRED → COMPLETE → CONFIRMED`; 데이터·템플릿·공식·관련 마스터 변경 시 `RECHECK_REQUIRED`. 이는 **입력 확인 상태**이며 문서 `APPROVED`나 전자서명 상태와 별개.

**운영 흐름**:
1. 템플릿 등록·해시·버전·목차 추출(Word Heading 스타일+번호/TOC+OOXML) 및 사람의 목차 검토.
2. 과제에서 템플릿 버전 선택 → 목차별 필드 자동 구성 → 공통 마스터/기존 확정 데이터 자동 연결.
3. 사용자가 해당 목차에서 직접 입력·마스터 선택·반복행 저장; Excel은 가져오기 후보 화면에서 미리보기·채택/거부 후 확정.
4. 섹션 검증(필수값/참조/단위/계산/조건부 규칙) → 확인 상태 저장.
5. Word 위치 검사와 섹션별 미리보기 → 전체 문서 생성 → 템플릿 토큰 미치환/목차·쪽번호/다중 바인딩 검사.
6. 문서 freeze 후 불변 전자기록 버전 생성 → 검토·서명(활성화된 범위만) → 보존·반출.

**동시편집**: 값 변경은 `row_revision` 낙관적 잠금. 충돌 시 409 및 변경 비교, 확인 없이 덮어쓰기 금지. 확정 섹션의 변경은 사유 및 재확인 요구.

## 3. 4종 문서 유형별 목차 전략

### 3.1 분석방법 검증 계획서(MVP): 사용자 제공 목차를 최초 기준으로 등록

| 상위 절 | 하위 목차 | 입력/매핑 주요 데이터(예시) |
|---|---|---|
| 1. 서명 | - | 시험기관·분석책임자·운영책임자, 서명권자 선택(전자서명 실행과 분리) |
| 2. 개요 | 2.1 제목, 2.2 목적, 2.3 관련자, 2.4 일정 | 분석물질·생체시료·목적 문안·과제 역할·예정일 |
| 3. 목차 | - | 출력 엔진 필드 갱신(직접 입력 금지) |
| 4. 분석법밸리데이션 분석방법 | - | 분석방법·전처리·평가항목·적용 지침 |
| 5. 분석재료 | 5.1 표준품, 5.2 시약, 5.3 생체시료 | 물질/Lot·CAS·순도·분자량·제조원·매트릭스·항응고제 |
| 6. 기기 | - | LC/MS 장비 마스터·호기·제조사·제조국 |
| 7. 분석방법 | 7.1 시약조제, 7.2 원액/표준용액, 7.3 검량/QC, 7.4 안정성 평가시료, 7.5 크로마토그래피, 7.6 데이터 처리 | 조제·희석 계보·검량/QC·안정성·LC/MS·분석 소프트웨어(반복 구조/단위 검증) |
| 8. 기록 | - | 기록관리·보관 기준 문안 및 승인 SOP |
| 9. 적합기준 | **9.1~9.16** 사용자가 제시한 선택성, 감도, 직선성, QC, 정확성·정밀성, 회수율, 캐리오버, 특이성, 생체시료 효과, 배치사이즈, 희석의 타당성, 병용약물효과, 재주입 재현성, 안정성, 재분석 및 재주입, 재적분 | **각 하위 절을 개별 `section_key`**로 등록. 승인 문안 마스터 + 과제별 파라미터 + 조건부 적용 여부. 기준 임의 생성 금지 |
| 10. 계획서 변경·일탈 | - | 승인 문안 및 관련 SOP |
| 11. References | - | 참고문헌 마스터·버전·인용순서 |
| **12. 첨부자료(목표)** | - | 첨부목록·저장소·해시·반영 위치; **원본 템플릿 개정 승인 후 활성** |

절별 안정 키 예: `MVP.SEC.07.03`, `MVP.SEC.09.14`. Word 표시 번호/제목/위치는 템플릿 버전별 속성. 논리 키와 별개로 복제된 `section_id`로 템플릿 버전 역사를 추적한다.

### 3.2 검체분석 계획서(SAP): 제공된 BPF/ANA/D/031_05 목차 사용

| 원본 장 | 관리 대상 |
|---|---|
| 1. 검체분석 종류, 시험물질·대조물질 식별 | 1.1 제목, 1.2 목적, 1.3 시험물질, 1.4 대조물질 |
| 2. 분석의뢰자·검체분석기관 | 2.1 의뢰자, 2.2 분석기관, 2.3 분석책임자 |
| 3. 서명 | 분석기관/의뢰기관 서명권자 |
| 4. 분석 일정 | 시작/종료 예정일 |
| 5. 목차 | Word 필드/쪽번호 자동 갱신 |
| 6. 검체분석방법 | 시험방법·분석법 검증 참조·생체시료 |
| 7. 기타사항 | 7.1 표준품, 7.2 시약, 7.3 생체시료, 7.4 분석시료, 7.5 기기, 7.6 시약조제, 7.7 원액/표준용액, 7.8 검량/QC, 7.9 검체분석, 7.10 크로마토그래피, 7.11 데이터 처리 |
| 8. 적합기준 | 8.1 직선성, 8.2 QC, 8.3 재분석·재주입, 8.4 재적분, 8.5 ISR |
| 9. 계획서 변경·일탈 | SOP·변경 문안 |
| 10. 의뢰자 제공 자료 | 제공 자료 목록 |
| 11. 기록 | 11.1 계획서·기초자료·보고서, 11.2 시험물질·대조물질 검체 |
| 12. References | 참고문헌 |

SAP는 `BPF/ANA/D/031_05` 원본 자체를 변경하지 않고 승인된 작업 템플릿을 생성하여 SDT/Bookmark를 부여한다. 원본에 삽입된 예시·빨간색·`[]`·`***`·`or` 선택지 등은 실제 과제 값으로 검증 및 치환.

### 3.3 분석방법 검증 보고서(MVR)·검체분석 보고서(SAR)

- 각 문서 유형을 `bda_document_type`에 등록하되 **템플릿·목차 승인 전 생성 기능은 disabled**.
- 공식 DOCX 확보 시: 원본 해시·양식번호·발효일 기록 → 실제 목차/서식/표/헤더·푸터 조사 → 필드 사전 → MVR/SAR 전용 추가 엔터티 정의 → 매핑과 계산/출력 규칙 승인 → Golden set 비교.
- 보고서의 결과·표·차트·원천 분석 데이터는 새 자료를 확보한 뒤 설계하며, **계획서 목차나 필드를 그대로 복사하지 않는다**. 공통 마스터·과제·계산 메타·서명·감사 모듈만 공유.

## 4. 데이터 귀속 및 매핑 규칙

### 4.1 단일 권위 원천(Single Source of Truth)

| 데이터 유형 | 권위 저장소(기존 모델) | 목차 연결 방식 |
|---|---|---|
| Study/Protocol No., 일정 | `bda_study`, `bda_study_document` | 공통 경로 여러 절·표지·헤더에 바인딩 |
| 기관/책임자 | `bda_organization`, `bda_study_organization`, `bda_study_person_role`, `bda_study_signatory` | 참조 + 생성시 이름/주소/역할 스냅샷 |
| 물질/Lot/장비 | `bda_material_lot`, `bda_study_material`, `bda_instrument` 등 | 마스터 참조 + 과제 선택 |
| 분석방법·농도·계산 | `bda_study_method`, `bda_preparation`, `bda_calibration_level`, `bda_qc_level`, LC/MS 엔터티 | 반복표 및 계산 규칙에 바인딩 |
| 수치 단위 | BDA 독립 `UNIT` 코드·단위 별칭 | `value_decimal + unit_code`; 승인 환산 규칙 |
| 고정·조건부 적합기준 문안 | `bda_study_acceptance_rule`, 승인 문안/규칙 마스터 | 특정 절 문안·파라미터 |
| 문서 전용 단순 추가값 | `bda_study_field` | 정의된 필드만 저장(무제한 EAV 금지) |
| 문서 첨부 | 저장소 객체·해시·문서-첨부 연결 | 해당 절 첨부 표시/참조 |
| Excel | `bda_import_batch` + candidate | 제안값 승인 후 **상기 권위 데이터에 반영**, 직접 마스터 수정 금지 |

### 4.2 목차별 매핑 기본 계약

- 한 `section`에 여러 `field_definition`을 연결하고 **하나의 필드는 복수 section/Word 위치에 재사용**할 수 있다.
- `section_field`는 **화면 배치/필수 여부/표시 순서/입력 유도/조건**만 가진다. 실제 값은 엔터티 혹은 `bda_study_field`에 저장.
- `section_data_state`는 `(study_document_id, template_section_id, data_revision)`을 참조하며 `confirmed_by/at`, 검증 이슈·재확인 이유를 저장. **값 복사 금지**.
- Word 바인딩은 `template_version_id + section_id + scope + anchor_id + field_key + binding_type`으로 고정; 동일 위치 중복 바인딩, 해소 안 된 태그, 미승인 참조 경로 차단.
- `COVER/HEADER/FOOTER`는 목차 `BODY`와 **분리된 scope**. 표지 제외 요구를 지키면서 공통 매핑 정보는 통합 관리.
- 문서·문단 매핑은 페이지번호나 Word 표 인덱스만으로 식별하지 않음. SDT Tag 우선, Bookmark 보조, 문자열/표 인덱스는 초도 변환 도구에서만 사용하고 발행 전 고정 앵커로 변환.
- 생성 시 **필드 원천, 매핑 규칙, 렌더 버전, 단위·수식, 템플릿 SHA-256, 확정 입력 스냅샷** 함께 고정.

## 5. DB 논리모델: 추가·변경 명세

> 물리 DDL은 DB 버전/기존 마이그레이션 확인 후 별도 승인. 기존 v0.3~v0.5 테이블과 같은 의미의 중복 테이블을 새로 만들지 않는다.

| 엔터티 | 필수 키/속성 | 설계 포인트 |
|---|---|---|
| `bda_document_type`(기존) | `document_type_code`, `name`, `is_enabled` | 4종 코드 등록; 보고서 생성 플래그 OFF |
| `bda_document_template`(기존) | `template_version_id`, `document_type_code`, `form_no`, `effective_date`, `sha256`, `status` | v0.3 `bda_template`와 **하나로 통합**; 버전 불변 |
| **`bda_template_section`**(확장) | `section_id PK`, `template_version_id FK`, `parent_section_id`, `section_key`, `section_no`, `section_title`, `section_type`, `display_order`, `anchor_start/end`, `required`, `status` | `BODY/TOC/SYSTEM` 구분; 트리 순환 방지; `UNIQUE(template_version_id,section_key)` |
| **`bda_field_definition`** | `field_key PK`, `label`, `value_type`, `authoritative_entity_path`, `dimension_code`, `validation_ruleset_id`, `active` | 공통 필드 카탈로그; 허용 경로 화이트리스트 |
| **`bda_template_section_field`** | `section_field_id`, `section_id`, `field_key`, `field_order`, `widget_type`, `required_when`, `editable_policy`, `visibility_condition` | 한 필드 여러 절 등록; 값 중복 저장 금지 |
| **`bda_section_data_state`** | `study_document_id`, `section_id`, `data_revision`, `status`, `validation_run_id`, `confirmed_by/at`, `last_invalidated_at` | 입력 상태·확정/재확인 이력. **실제 값 컬럼 없음** |
| **`bda_section_instance`**(조건부) | `instance_id`, `study_document_id`, `section_id`, `business_entity_id`, `instance_order`, `active` | 반복 블록/절. 실데이터는 연결된 반복 엔터티에서 조회 |
| `bda_template_binding`(기존 확장) | `binding_id`, `template_version_id`, `section_id NULL`, `field_key`, `target_scope`, `locator_type`, `locator_value`, `binding_type`, `format_code`, `validation_rule_id`, `required_when`, `approved_by/at`, `row_revision` | `section_id NULL`이면 COVER/HEADER/FOOTER. 매핑 승인 전 배포 금지 |
| `bda_document_snapshot`(기존) | `record_version_id`, `input_snapshot_hash`, `mapping_manifest_hash`, `unit/formula/render_versions` | 감사/재현 단위에 목차·바인딩 버전 추가 |
| `bda_audit_log`, `bda_audit_change`(v0.5) | `event_id`, `section_id`, `field_key`, `binding_id`, `entity_type/id`, `before/after`, `reason`, `request_id`, `event_time_utc` | 목차 변경과 실제 데이터 변경 연결; Append-only |
| `bda_audit_review`(v0.5) | `scope`, `period`, `reviewer`, `findings`, `action` | QA 검토·이상 추적 |
| `bda_record_registry`, `bda_e_signature`(v0.5) | `record_id`, `record_version_id`, `content_hash`, `signature_manifest` | 목차 상태와 **법적 기록/서명 상태 분리** |

**FK/제약:** `(study_document_id,section_id)`는 문서가 선택한 동일 템플릿 버전에 한함. 템플릿 발행 후 목차·binding UPDATE 금지(개정본 생성). 문서 freeze 후 section_state 및 연결 값의 기존 revision 직접 변경 금지. 외래키·unique·row_revision·유효상태를 DB+서비스 양쪽에서 검증.

### 5.1 신규 핵심 API(예시)

```text
GET    /api/bda/document-types
GET    /api/bda/templates/{templateVersionId}/sections?tree=true
GET    /api/bda/study-documents/{id}/sections/{sectionId}/fields
PATCH  /api/bda/study-documents/{id}/sections/{sectionId}/values   # row_revision + reason, 엔터티에 저장
POST   /api/bda/study-documents/{id}/sections/{sectionId}/validate
POST   /api/bda/study-documents/{id}/sections/{sectionId}/confirm
GET    /api/bda/study-documents/{id}/sections/{sectionId}/preview
GET    /api/bda/templates/{id}/bindings?sectionId=...
POST   /api/bda/templates/{id}/bindings/validate
POST   /api/bda/study-documents/{id}/generate-draft
POST   /api/bda/study-documents/{id}/freeze
GET    /api/bda/study-documents/{id}/audit?sectionId=...
POST   /api/bda/record-versions/{id}/signature-requests
POST   /api/bda/signature-requests/{id}/sign
```

서버에서 document/section/field/과제 스코프와 상태를 매번 확인한다. 클라이언트가 전송한 `entity_path`/SQL/동적 스크립트를 실행하지 않는다. `PATCH`는 변경 사유·낙관적 잠금 및 감사 쓰기를 원자적으로 처리.

## 6. Word 템플릿 위치 추출·매핑/렌더링

1. **수집**: 원본 DOCX 불변 저장(해시/형식/악성·외부참조 검사); 템플릿 메타·유효일·문서 종류 확인.
2. **목차 분석**: Heading 스타일 및 번호 구조/TOC 필드와 실제 본문 절 대조. 1:N 제목·누락/중복·텍스트 직접번호를 보고서에 표시하며 **사람이 확정**.
3. **OOXML 영역 탐색**: 표지·본문·표(중첩/병합)·머리글·바닥글·첫/짝수 페이지 섹션·도형/텍스트 상자·대체텍스트·각종 field instruction 등 누락 영역 점검.
4. **작업 템플릿 생성**: 해당 절 경계 및 변수에 SDT/Bookmark 부여. 본문/표/조건부 블록은 단락·행 수준. 문구가 run에 나뉘어도 태그 추출 가능해야 함.
5. **매핑 승인**: 절·필드·태그·반복/조건부·원천/표시형식/검증규칙·원본 위치 스크린샷 매핑 카탈로그 발행.
6. **생성**: 검증된 데이터만 렌더; `REPEAT_TABLE`, `CONDITIONAL_SECTION`, `SCALAR`, `RICH_TEXT_APPROVED`, `IMAGE`, `TEMPLATE_META`, `SIGNATURE_MANIFEST` 구분.
7. **사후 검사**: 필수 태그 100% 해소, 미치환 안내 토큰 0건(오탐 예외 승인), 계산/단위/조사/상호참조·표 병합·페이지/목차·로고 유지, Word 렌더 결과 육안 대조.
8. **버전 고정**: 최종 파일·PDF(사용 시)·스냅샷·태그-원천 manifest·해시·검증 증적을 record_version에 연결.

**목차 페이지 미리보기**는 편집 시 이동 가능하므로 참고용 좌표로 제공하되, 발행 결정은 **앵커+OOXML 경계 기반**으로 한다. Word/LibreOffice 갱신 방식은 검증된 환경/버전 지정 필요. DOCX/렌더 PDF의 시각·의미 동등성 시험 수행.

## 7. CSV 관점 Audit Trail 통합 설계

### 7.1 대상 및 사건 분류

| 분류 | 기록 이벤트 | 연계 식별자 |
|---|---|---|
| 목차/템플릿 구성 | 목차 추가·이동·제목수정·삭제/비활성, 필드 정의/필수조건 변경, 매핑 태그 변경, 템플릿 승인/발효/폐기 | `template_version_id`, `section_id`, `binding_id`, `field_key` |
| 데이터 입력 | 목차 필드 최초입력/수정/삭제 시도, 마스터 선택 변경, 반복행 추가/이동/제외, 입력 확정·재확인 | `study_id`, `study_document_id`, `section_id`, `entity_type/id`, `field_key` |
| 원천/계산 | Excel 업로드·후보 생성·채택/거부, 계산식/UNIT/검증 규칙 변경, 경고·차단·override 승인 | `import_batch_id`, `formula_version_id`, `validation_run_id` |
| 문서/기록 | 미리보기·검증·생성·freeze·서명요청·반려·승인·개정·반출·보존·복구 | `record_id`, `record_version_id`, `document_version_id` |
| 보안/운영 | 역할·접근권 변경, 계정 정지, 로그인 실패, 서명 실패, 시간·보존·시스템 설정 변경 | `actor_id`, `request_id`, `policy_version_id` |
| AI(향후) | 제안 생성·채택·수정·기각, 모델/프롬프트/입력·출력 버전 | `ai_run_id`, `record_version_id`, `section_id` |

### 7.2 감사 이벤트 필수 필드 및 보호

- `event_id`, `event_time_utc`(서버), `actor_id`/표시명·역할 스냅샷, `study_id`, `study_document_id`, `document_type`, `template_version_id`, `section_id`, `field_key`, `binding_id`(해당 시), `entity_type`, `entity_id`, `event_type`, `action_result`, `reason_code`, `reason_text`, `request_id`, `session_id`, `source_ip`, `before_hash`, `after_hash`, `record_version_id`, `integrity_marker`.
- 필드별 `bda_audit_change`에 **변경 전후값(민감정보 마스킹 정책 적용)** 및 값 유형/단위. 해시만 기록하지 않고 승인된 조회 권한으로 원값·스냅샷을 복원 가능해야 함. 비밀번호·OTP·비밀키는 기록 금지.
- 업무 데이터 변경과 감사 기록 쓰기는 **같은 DB 트랜잭션** 우선; 비동기 outbox 사용 시 유실방지·재처리 검증. 감사 실패 시 규제 영향 변경 성공 응답 불가.
- 일반 앱·관리자 계정으로 Audit UPDATE/DELETE 불가; 별도 쓰기 권한·읽기 권한·백업·무결성 감시, DBA 접근은 별도 통제·감사. Hash chain만으로 물리적 불변을 보증한다고 주장하지 않음.
- `section_id`는 매핑·입력 인터페이스 맥락. 공통 데이터가 한 절에서 수정되면 **실제 값 변경 이벤트 1건 + 영향받는 다른 목차/문서의 재확인 대상 연결**; N개 절마다 중복 데이터변경 이벤트를 만들지 않음.
- 동일 기록의 이전 버전과 감사 로그·서명 기록을 보존정책 기간 동안 함께 검색·읽기·반출/복구 가능.

### 7.3 감사 검토(Review)

- 필터: 과제, 문서유형, Template 버전, 목차, 필드, 변경자, 기간, 변경 사유, 서명/발행, 미검토/위험 이벤트.
- 검토 역할 `QA_REVIEWER/AUDITOR`; 검토 범위·시각·판단·이슈·CAPA/Deviation 링크 기록. QA가 정의한 주기/트리거로 검토하도록 SOP 승인.
- 과제 목차 UI에 **해당 섹션의 변경이력** 버튼을 제공하고 Audit 조회 화면에서는 변경 전후값과 연결된 Word 위치, 데이터 영향 절을 함께 표시.

### 7.4 Part 11 전자기록·전자서명 연결

- `bda_record_registry`, `bda_record_version`/기존 문서 버전, `bda_document_snapshot` 연계; `freeze` 후 해당 바이트/해시/매핑/데이터 고정, 수정은 **새 버전**.
- 서명 대상은 `record_version_id + content SHA-256 + snapshot SHA-256`, 서명자/서명 일시/서명 의미의 **Signature Manifest**를 기록과 출력/반출본에 포함.
- 신원확인·서명 권한·두 구성요소 기반 비생체 전자서명·연속 세션 규칙은 **승인된 서명정책**으로 구현 및 시험. MFA 로그인과 전자서명은 별도 평가.
- 서명·검토·거부·무효화·실패 시도 및 서명 후 버전 변경은 감사 기록. 서명 무단 이전/복제 금지.
- FDA Part 11 적용 여부와 §11.100(c) 인증 제출 책임은 기관의 규제 평가·SOP로 관리(제품만으로 충족되지 않음).

## 8. 보안·운영·데이터 무결성

- 역할: `STUDY_EDITOR`, `ANALYST`, `TEMPLATE_EDITOR`, `TEMPLATE_APPROVER`, `QA_REVIEWER`, `SIGNATORY`, `RECORD_ADMIN`, `SECURITY_ADMIN`, `AUDITOR`; 사용자별 Study 범위 + 문서 상태 + 액션 검증. 실제 권한 정책은 RACI 승인.
- 공통 코드 `UNIT`은 BDA 독립. 값은 Decimal+unit_code, 차원/환산/표시/반올림 승인 버전을 스냅샷. 미등록·차원 불일치 시 최종 생성 차단.
- 데이터·파일 보안: TLS/저장 암호화 정책, 서버형 업로드 검증(확장자/MIME/ZIP bomb/매크로/외부 관계/악성 파일), 파일·문서 해시·접근로그, 개인정보 최소화.
- 기록 생명주기: 생성·검토·freeze·승인·대체·보존·법적보류·파기 승인, 백업/복구/DRP, 시간 동기화(UTC+표시 Offset).
- 변경관리: 템플릿·매핑·목차·필드·단위·수식·서명/감사 정책 변경마다 위험평가·RTM·회귀시험·승인; 과거 기록 역영향 금지.

## 9. 개발 Workstream / 순서 / 산출물

| Phase / Gate | 범위 | 주요 산출물 | 통과 조건 |
|---|---|---|---|
| **P0 / G0** | GCLP/Part 11 적용성·공식 기록 분류, 기존 v0.3~v0.5 충돌 통합, 요구사항/규제 위험평가 | GxP IA, ER/ES Assessment, CSV VMP/RA, URS 초안, ADR, 소스 템플릿 목록 | 시스템 소유자·분석사업실·QA 범위 승인 |
| **P1 / G1** | 4종 문서 유형, 목차 트리/필드 카탈로그, 공통 데이터 엔터티, 역할/권한, 감사 이벤트 기반 | FS/DS, ERD/DDL 초안, 화면 시안, 이벤트 사전, RTM 초기본 | 4종 코드 등록, 없는 템플릿은 HOLD, 중복 저장 0건 |
| **P2 / G2a** | MVP/SAP 목차 등록·표지/헤더/푸터, 단순/마스터 입력, SDT/Bookmark PoC, Audit Trail 쓰기/조회, 기본 불변 기록 | 실물 템플릿 바인딩 카탈로그, 템플릿 버전, OQ/단위시험 증적 | 목차 탐색·값 저장·매핑·변경 전후 로그·오류차단 PASS |
| **P3 / G2b** | MVP/SAP 반복표·조건부 문단·UNIT/공식·QC/LC/MS/전처리, 목차·쪽번호, 전체 Word 및 섹션 미리보기, 감사 검토 | 승인 계산 규칙, Golden 입력 세트+출력 Word, PQ/UAT, 재현시험 | 사용자 승인 규칙/골든 세트/수용기준 PASS; BLOCK 0건 |
| **P4 / G3-ER** | 기록 freeze·보존·반출·복구, QA 감사검토, 전자서명(적용성 및 정책 승인된 범위) | ER/ES OQ/PQ, RTM, 보존·서명·접근 SOP, VSR | 기록·서명·감사 원본 무결성, 승인된 CSV 및 운영 전환 |
| **P5 / G4-REPORT** | MVR/SAR 원본 수령 후 별도 목차 추출·전용 데이터 매핑·보고서 자동 생성 | 각 양식 데이터사전/매핑/골든셋/CSV 변경평가 | **보고서별** QA/업무 매핑 승인 및 PQ PASS 후 개별 발행 허용 |
| **P6(선택)** | AI 문안 초안·근거제시·검토 | AI 위험평가/Prompt·모델 버전/평가셋/추가 OQ/PQ | AI가 공식 값·전자서명/감사를 우회할 수 없음 |

**의존성:** P2 진행과 동시에 P0/P1 검증 문서는 승인되어야 한다. 공식 GCLP 사용 전 해당 기능 CSV 검증 및 VSR/운영승인 필요. 보고서 두 종의 미제공 템플릿 때문에 MVP/SAP 개발을 차단하지 않는다. 전자서명은 적용성·정책·CSV 승인 전 운영 사용 금지.

### 9.1 세부 구현 작업(WBS 제안)

| ID | 개발 작업 | 선행 | 결과물 |
|---|---|---|---|
| W01 | 기존 3개 설계 용어/테이블명 통합 및 ADR | - | 통합 데이터사전 |
| W02 | 4종 docType·Template Registry·파일 해시 | W01 | 마스터/API |
| W03 | 목차 트리 OOXML 추출·승인·버전 비교 | W02 | `section` 관리 UI/API |
| W04 | 필드 사전·목차-필드 연결·공통 값 편집 | W03 | `section_field`, 입력화면 |
| W05 | Word 바인딩/미리보기/변수 표식 | W03,W04 | Binding Registry/Preview |
| W06 | Audit 이벤트·상세 변경·원자적 저장·감사 조회 | W01,W04 | Audit Log/Review, OQ |
| W07 | 단위/공식/조제·반복표 검증 | W04 | Validation Engine |
| W08 | Word 생성·목차 갱신·문서 스냅샷 | W05,W07 | 생성기/해시 |
| W09 | Freeze/Retention/Export/Restore | W06,W08 | ER 서비스/DR 시험 |
| W10 | 전자서명/인증/서명 Manifest | W09 | ES 서비스/시험(승인 후) |
| W11 | MVR 템플릿 Onboarding | W02~W09 + 원본 수령 | MVR 매핑/골든셋 |
| W12 | SAR 템플릿 Onboarding | W02~W09 + 원본 수령 | SAR 매핑/골든셋 |
| W13 | RTM/OQ/PQ/UAT/VSR/SOP 및 운영 승인 | 각 W 단계 | CSV 패키지 |

## 10. 사용자 요구사항(URS) 및 수용 기준(AC) — 추가분

| URS ID | 요구사항 | 시험 ID | 합격 조건 |
|---|---|---|---|
| TOC-URS-001 | 문서유형별 독립 목차 트리를 템플릿 버전으로 관리 | TOC-AC-01 | MVP/SAP 실제 절·순서/계층 일치; MVR/SAR 미등록 차단 |
| TOC-URS-002 | 목차 선택 시 입력항목/Word 위치/원천 표시 | TOC-AC-02 | 섹션-필드-앵커 양방향 조회 및 미리보기 |
| TOC-URS-003 | 공통 값 한 번 저장, 다중 영역 반영 | TOC-AC-03 | 분석물질·책임자 변경이 모든 매핑에 반영, 중복 저장 0 |
| TOC-URS-004 | 목차별 저장/검증/확정/재확인 | TOC-AC-04 | 오류차단·확정 후 의존값 변경 시 재확인 요구 |
| TOC-URS-005 | 템플릿 개정에도 이전 기록 재현 | TOC-AC-05 | 이전 입력·바인딩·템플릿·출력 해시 동일 |
| TOC-URS-006 | 표지/헤더/푸터 별도 영역, 절과 동일 필드 재사용 | TOC-AC-06 | 세 영역 및 본문 값 일치, 위치 미해결 0 |
| TOC-URS-007 | 목차 번호 이동과 논리 키 분리 | TOC-AC-07 | 절 이동 후 잘못된 데이터 재연결 0, 승인된 재매핑만 반영 |
| TOC-URS-008 | 보고서 양식 미등록 시 발행 차단 | TOC-AC-08 | MVR/SAR 활성화 전 생성 불가, 승인 후 독립 Onboarding |
| AT-URS-006 | 섹션/필드/바인딩별 전후값·행위자·시각·사유 조회 | AT-AC-01 | 모든 규제 영향 변경 이벤트 조회, 해시와 스냅샷 연결 |
| AT-URS-007 | 같은 공통 필드의 영향 목차 추적 | AT-AC-02 | 1건의 데이터 변경 + 모든 영향 절 RECHECK; 이력 중복 없음 |
| AT-URS-008 | 감사쓰기 실패 시 데이터 정합성 유지 | AT-AC-03 | 강제 실패 실험 시 비감사 변경 커밋 0건 |
| AT-URS-009 | 감사 변경·삭제 방지, QA 검토 및 반출 | AT-AC-04 | 미권한 UPDATE/DELETE 거부, 검토·반출 증빙 |
| ER-URS-007 | 섹션 검증된 스냅샷으로 불변 기록 동결 | ER-AC-01 | freeze 후 기존 레코드 변조 차단, 새 버전만 허용 |
| ES-URS-008 | 특정 버전에 전자서명·서명정보 출력 | ES-AC-01 | 이름/시각/의미·파일 해시 연결 및 변경 감지 |
| CSV-URS-001 | 모든 URS→RA→FS/DS→시험→증적 RTM 연결 | CSV-AC-01 | 승인 범위 추적 누락 0건, 위험 기반 시험 PASS |

**기존 수용기준 승계:** MVP `AC-01~20`, SAP `SAP-AC-01~15`, Part11 `P11-AC-01~22`는 유효하며 위 신규 ID를 **추가**한다. 중복 시험은 한 번 수행하되 RTM에서 여러 URS로 연결 가능. G2a/G2b 범위를 충족해도 G3-ER 승인 전 공식 서명 기능을 사용할 수 없다.

### 10.1 필수 음성 시험

- 위조한 `section_id`/`field_key`/과제 ID 요청, 비활성 마스터, 동시 수정 충돌, 누락 필드, 미등록 단위/차원 오류, 승인 안 된 수식, 동일 앵커 중복 바인딩.
- 목차 제목 변경·위치 이동·템플릿 삭제 후 이전 기록 해시, 부분 오류가 있는 DOCX, 머리글 이미지 대체텍스트 잔존 토큰, 계산과 표시 수치 불일치, 미갱신 목차/페이지.
- Audit 실패·DB 권한 우회·시각 오류·백업 복원 불일치·권한 승격 시도·전자서명 없는 승인 표시·서명 대상 해시 치환·서명 중복요청.
- Excel 결과열 값/수식 직접 DB 확정 차단, 사용자 거부된 후보와 문서 생성 결과의 분리.

## 11. CSV 산출물·검토 및 승인 체계

| 단계 | 작성/갱신 산출물 | 책임(제안) |
|---|---|---|
| 적용성/계획 | GCLP 영향평가, Part 11 ER/ES 적용성, CSV Policy 적용 검토, 시스템 위험평가(RA), VMP | 시스템 소유자·QA/RA |
| 요구·설계 | URS(TOC/ER/ES/AT 포함), FS, DS/ERD/ADR, 보안·권한 매트릭스, RTM | 분석사업실·개발팀·QA 검토 |
| 개발·시험 | 소스/코드리뷰/UT, IQ/OQ/PQ, Word 골든 세트, Audit/서명 부정시험, 편차·CAPA | 개발팀·분석사업실·QA 검토 |
| 운영 준비 | 계정/서명 SOP, 문서·템플릿 변경 SOP, Audit Review SOP, 보존/백업복구/DRP, 교육훈련, VSR, Release Approval | 시스템 운영·QA·승인권자 |
| 변경 이후 | 템플릿/목차/필드/계산/AI 변경 영향평가, 회귀 RTM, 문서별 CSV 추가증적 | 변경 요청자·개발·QA |

**독립 운영 전제:** CSV 증적은 개발 중 실시간 확보한다. 테스트 환경/계정/파일/버전·시험 결과를 식별 가능하게 기록한다. 규제 영향을 받는 기능은 배포 전 VSR 및 승인 필요. 개발팀이 모든 독립 품질검토를 자체 승인하지 않도록 역할 분리.

## 12. 미확정 사항 및 승인/HOLD 레지스터

| ID | 남은 결정/자료 | 제안 기본값 | 승인 필요자 | HOLD 영향 |
|---|---|---|---|---|
| H-01 | MVP의 승인된 실제 Word 원본과 12절 첨부자료 포함 여부 | 사례 문서로 PoC, 정식 템플릿 등록은 확인 후 | 양식 소유자/QA | MVP 정식 템플릿 배포 |
| H-02 | MVR/SAR 실제 Word 파일·목차·데이터 원천 | 4종 공통 플랫폼만 개발 | 분석사업실/QA | 두 보고서 매핑·생성 |
| H-03 | 서명 역할·순서·수단/외부서명·Part 11 적용 기록 | 전자서명 UI 비활성 유지 | QA/RA/시스템 소유자 | 운영 전자서명 |
| H-04 | Audit Review 주기, 감사 보존·법적보류·개인정보 표시 정책 | 기술적으로 설정 가능, 운영값 미확정 | QA/정보보안 | 규제 운영 승인 |
| H-05 | UNIT 코드 책임자, 수식·반올림 승인 | 미승인 계산 발행 차단 | 분석책임자/QA | 계산 포함 최종 생성 |
| H-06 | 안정성 전처리 포함 범위·출력 위치, 표준품 Lot-관리번호 관계 | 각 구간/참조 분리 관리 | 분석책임자 | 해당 절 최종 확정 |
| H-07 | Word 변환·TOC 갱신·PDF 엔진과 OS/서버 구성 | PoC 비교로 확정 | 개발팀/QA | 전체 출력 적격성 |
| H-08 | 문서 간 데이터 공유 수준, 공식 원천 시스템, 마스터 변경 전파 정책 | Study 공통 마스터 + 기록 시점 스냅샷 | 시스템 소유자/분석사업실 | 공통 데이터 이행 |
| H-09 | 배포 스택/라이브러리 버전/DB 스키마 migration, USTV 참조 방식 | BDA 독립 구조, 코드는 참고만 | 개발책임자 | 실제 구현 확정 |
| H-10 | 개발 우선순위와 사용 시나리오별 검증 범위 | MVP/SAP → ER/AT → ES → 보고서2종 | 시스템 소유자/QA | 일정/자원 산정 |

의사결정이 필요한 항목을 **가정으로 확정하여 개발 완료로 표시하지 않는다**. 결재 대기 중이라도 공통 UI/DB/예시 데이터 기반 PoC는 진행 가능하되 공식 문서 발행과 전자서명은 해당 Gate를 충족해야 한다.

## 13. 최종 권장 구조 및 착수 순서

```text
BDA Study & Master Data (authoritative, versioned)
           │
           ├── Document Type Registry (MVP, SAP, MVR, SAR)
           │        └── Template Version
           │              ├── COVER / HEADER / FOOTER (common scopes)
           │              └── Section Tree ── Section Fields ── Binding Registry
           │                                       │
           └────────── Field Definitions / Approved Calculations / UNIT Codes
                                                   │
                               Section Validation + Preview
                                                   │
                        Word Render + Output Validation
                                                   │
                      Frozen Record / Snapshot / Export
                                                   │
                          Signature (policy-controlled)

Cross-cutting: Append-only Audit Event + Field Changes + QA Audit Review
Cross-cutting: RBAC / Retention / CSV-RTM / Change Control
```

**즉시 착수 우선순위**: (1) v0.3~v0.5 엔터티·용어 통합 및 ER/ES 영향평가, (2) 4종 `document_type` 레지스트리, (3) MVP/SAP 실제 목차·필드·앵커 카탈로그, (4) 공통 데이터 입력/목차 UI와 Audit Trail을 **동시에 구현**, (5) 문서 생성·freeze/보존·CSV 검증, (6) 전자서명은 승인된 규제 범위에서 활성화, (7) 보고서 원본 수령 후 각자 온보딩.

## 부록 A. 근거 문서·연계 규격

- `BDA_Method_Validation_Design_v0.3_Baseline.md`: 승인 데이터 모델, 단위·Excel 참고값 정책, G2a/G2b, MVP AC.
- `BDA_Sample_Analysis_Protocol_Design_v0.4.md`: 실물 SAP Word(양식번호 BPF/ANA/D/031_05) 등록, SAP 필드와 SAP-AC.
- `BDA_Part11_ER_ES_AuditTrail_Design_v0.5.md`: ER/ES/AT URS·테이블·P11-AC-01~22 및 법적 적용성 유보.
- `BDA 설계 v0.2 검토 결과 및 보완 방향.md`: 데이터 단위/전처리/계산/원천 파일 경계.
- `1. [분석법밸리데이션 계획서]_Tamsulosin_DDS26-482_TAM_FV_Final_260728.docx`: MVP 문서 실제 예시.
- `BPF-ANA-D-031_05 분석계획서_발효일 2026.04.30.docx`: SAP 실제 템플릿.
- 외부 규정 참고(적용성은 별도 평가): 21 CFR Part 11 https://www.ecfr.gov/current/title-21/chapter-I/subchapter-A/part-11 ; FDA Guidance Scope and Application https://www.fda.gov/regulatory-information/search-fda-guidance-documents/part-11-electronic-records-electronic-signatures-scope-and-application

---

**문서 관리:** v0.6은 통합 개발계획과 신규 요구사항의 상위 기준선이며, v0.3/v0.4/v0.5의 상세 필드·수용 기준을 삭제하지 않는다. 상충 시 v0.6의 목차 기반 데이터 귀속 및 공통 감사 연결 정책을 우선하되, 실무 규칙/법적 범위는 해당 분야의 승인 문서가 우선한다.

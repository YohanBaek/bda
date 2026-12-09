# G1 템플릿·매핑 — 1차 보고 (시연 대비)

- 작성일: 2026-12-09 (KST), 작성: Claude Code
- 승인 근거: 사용자 요청 "G1 템플릿·매핑 단계부터 진행" (2026-12-09). 업무·QA 승인이 아니다.
- 기준선: v0.7.2 MD `6b852289…0723ae`, HTML `44cf4da5…dcc2a4`, Word `a8e50b45…a27473`
- 브랜치: `claude/bda-w00` (로컬 커밋만, push 안 함)
- 상태: **REVIEW_READY (부분)** — 전체 G1 완료가 아니다.

## 1. 확인 결과

G1의 핵심 기능(웹 업로드→자동 스캔, 관리자 4탭, 위치별 기술 매핑 확정, 후보 분류, SDT manifest 컴파일)은 Codex가 2026-12-09 오전 'G1-2'로 이미 구현해 두었고 스냅샷 커밋에 포함돼 있었다. 이번 작업은 실제 기준 Word로 이 흐름을 검증하고 시연에 방해되는 문제를 고쳤다.

| 항목 | 결과 | 근거 |
|---|---|---|
| 실제 Word 구조 | 95위치·59종·기존 SDT 48·생성 47·반복 셀 8, 원본 불변 | `TemplateG12SourceContractTest` (기준 Word 지정 실행) PASS |
| 웹 업로드→자동 스캔 | 원래 파일명 그대로 업로드 시 95위치 저장, 기본정보 탭 "표식 95위치 / 59종" | `TemplateG1DemoFlowTest` PASS |
| 4탭 화면 | 기본정보·매핑 항목·확정 필요·버전 관리 모두 200 | 같은 테스트 |
| 매핑 확정 | 추천 항목으로 1개 위치 CONFIRMED | 같은 테스트 |

## 2. 이번 변경

| 변경 | 파일 | 이유 |
|---|---|---|
| 위치별 **추천 입력 항목**: 확정과 같은 서버 검증을 통과하는 항목만 ★로 표시, 1개뿐이면 미리 선택 | `TemplateMappingReviewService.java`, `template-review.html` | 54개 항목 목록에서 직접 찾던 작업을 줄임. 확정은 여전히 사람이 사유와 함께 수행 |
| 한글 별칭 표식(`$$분석책임자$$` 등)은 이름이 같은 항목만 추천 | 같은 파일 | 별칭 표식은 컬럼 정보가 없어 모든 항목이 검증을 통과했음 |
| **검증 누락 수정**: 반복표 셀에 단일 값 항목(예: 과제번호)을 연결할 수 있던 문제 차단 | `TemplateMappingReviewService.verify` | 반복표 셀은 행마다 값이 필요하므로 COLLECTION_ITEM만 허용 |
| 템플릿 목록 첫 화면: 업무 단계 띠 제거, 템플릿이 없으면 등록 폼을 펼치고 양식번호 기본값 입력 | `templates.html` | 명세 §7.3.2(단계 안내 띠 제거), 초기화 직후 시연 첫 화면 |
| 새 버전 등록 폼 발효일 기본값 2026-04-30 | `template-review.html` | 등록 시 서버가 요구하는 값 |
| 실제 Word 시연 흐름 테스트 추가(`BDA_TEST_TEMPLATE` 지정 시에만 실행) | `TemplateG1DemoFlowTest.java` | 회귀 방지 |

## 3. 매핑 가능 범위 (현재 Field Catalog 기준)

95위치 중 **38위치**는 검증된 원천 어댑터가 있어 바로 확정할 수 있다. 나머지 **57위치**는 원천 어댑터가 아직 없어 확정할 수 없고, 따라서 **SDT 작업본 컴파일(95개 전부 확정 필요)도 아직 불가**하다.

| 확정 가능 (38) | 확정 불가 — 어댑터 필요 (57) |
|---|---|
| 분석물질명 10, 기관명(한글) 8·(영문) 2, 과제번호 1 | 종 코드 7, 매질 코드 10, 분석조건 코드 영문 표시 2 |
| 분석책임자·운영책임자·분석담당자 4, 일정(분석 개시·종료, 실험 개시·종료) 4 | 문서번호·버전·상태 5, 기관 주소·영문주소·전화·웹 4, 단위 1 |
| 분석방법 문안 1, 시약 반복 셀 4, 기기 반복 셀 4 | 표준품 10, 내부표준품 10, 분석조건(검량범위·QC·회귀선 등) 9 |

주의: `$$분석개시일$$`의 추천은 일정 **명칭**(`schedule.ANALYSIS_START.label`)이다. 날짜가 필요한 위치인지 업무 확인이 필요하다. 추천은 확정이 아니며 담당자가 의미를 확인해야 한다.

## 4. 테스트

- 전체 Java 467건 PASS(실패·건너뜀 0, 기준 Word 지정 실행), JS 52건 PASS.
- 중간에 `DocumentAutomationTest` 1건이 실패했다(단계 띠를 지우면서 "화면별 사용 매뉴얼" 링크도 빠짐). 제목 옆 매뉴얼 링크로 복구 후 재실행해 통과했다.
- 실제 Word 의존 테스트 2종은 환경변수 `BDA_TEST_TEMPLATE`에 기준 Word 경로를 줄 때만 실행된다.
- 앱 화면은 임시 H2 DB(새로 생성, 실제 MariaDB·`application-local.yaml` 미사용)로 띄워 로그인·템플릿 목록까지 확인했다. 브라우저 파일 업로드 도구가 없어 화면에서의 업로드는 MockMvc 테스트로 대신 검증했다.

## 5. 남은 일 (G1 잔여)

1. 57위치의 원천 어댑터 추가(코드 revision 표시, 문서 메타데이터, 기관 부가 정보, 단위, 표준품/내부표준품, 분석조건) — Field Catalog 새 revision과 migration 필요.
2. 95위치 확정 후 SDT 작업본·manifest 컴파일, 후보 362건(P1 47건 우선) 분류.
3. 코드 ACTIVE/승인 revision 분리, UNIT 단일 정본, 권한 capability 10종.
4. 실제 MariaDB에서의 화면·트리거 검증.

## 6. 시연 전 사용자 작업 (실제 DB — 제가 실행하지 않음)

1. 로컬 MariaDB의 `flyway_schema_history` 최신 버전이 47인지 확인한다(읽기 전용 조회). 47 미만이면 앱을 중지하고 DB 백업 후 별도 migration 계정으로 `.\scripts\Update-Database.ps1 -MigrationUser <migration 계정>`을 실행한다(README "기존 MariaDB 업데이트" 절차).
2. 앱 재시작(포트 8180) 후 `문서 템플릿` → `새 원본·버전 등록`에서 `BDA_MVP_Template_v0.7.docx` 업로드(문서 유형 MVP, 양식번호 BPF/ANA/D/023_05, 시행일 2026-04-30, 버전 1).
3. 기본정보 탭에서 "표식 95위치 / 59종" 확인 → 매핑 항목 탭에서 ★ 추천 위치 확정 시연.

**STOP** — 다음 작업은 사용자 확인 후 진행한다.

---

# G1 2차 — 57위치 원천 연결 (2026-12-09)

- 승인 근거: 사용자 "다음 단계 개발 진행해줘" (2026-12-09). 업무·QA 승인이 아니다.
- 순서 판단: 57위치의 원천이 모두 기존 테이블·입력 항목에 있어 G2 테이블 없이 연결 가능 → G1 잔여를 먼저 수행.

## 변경

| 변경 | 파일 |
|---|---|
| 검토된 원천 연결 규칙 37개(항목별 원천 경로·선택자·저장 컬럼·FK·허용 한글 별칭을 고정) | `document/TemplateSourceRules.java` (신규) |
| 확정 검증: 규칙 항목은 메타데이터가 규칙과 정확히 같아야 하고, FK·컬럼 타입(TEXT/NUMBER)을 DB에서 확인 | `TemplateMappingReviewService.verify` |
| 한글 별칭 표식을 규칙이 소유하면 그 항목에만 확정 가능(예: `$$표준품_CASNO$$`는 `material.analyte.cas_no`만) — 1차 보고의 별칭 약점을 규칙 대상 위치에 한해 차단 | 같은 파일 |
| V48 migration: 누락 정의 5개 추가(없을 때만), 37개 정의에 원천 메타데이터 기록, 입력 항목 사전 새 revision 발행. 업무 데이터 변경·삭제 없음 | `db/migration/V48__template_source_rules.java` (신규) |
| 실제 Word로 95위치 전부 확정 → SDT 작업본 컴파일(TEST_ONLY)까지 자동 테스트 | `TemplateG1DemoFlowTest` |

## 연결 내역 (57위치)

| 표식 | 연결 항목 | 원천 |
|---|---|---|
| 종 7 / 매질 10 | `project.species` / `project.matrix` | `bda_project.*_code_revision_id` → 코드 revision `output_ko` |
| `output_en` 2 (항응고제·전처리법) | `method.anticoagulant` / `method.preparation_method` | 과제 분석조건 배정 → 코드 revision `output_en` (같은 표식이라 2개 추천, 담당자가 행 보고 선택) |
| 문서번호 2·버전 2·상태 1 | `document.protocol_no/version_no/status` | `bda_study_document` |
| 기관 주소·영문주소·전화·웹 | `facility.*` | 시험기관 `bda_organization` |
| 표준품 10 / 내부표준품 10 | `material.analyte.*` / `material.istd.*` | 문서 물질 선택 `bda_document_resource` |
| 내부표준물질 | `material.istd.display_name` | 같은 원천 |
| 안정화제·정량·회귀선및가중치 | `phase1.stabilizer/quantification/regression` | 과제 입력값 `bda_study_field.value_text` |
| 생체매질량 / 단위 | `phase1.assay_volume` / `phase1.assay_volume_unit` | `bda_study_field.value_decimal` / `unit_code`→`bda_unit.symbol` |
| 농도단위 / 검량범위 / 품질관리시료 | `phase1.concentration_unit/calibration_display/qc_display` | 문서 농도 수준 `bda_document_concentration` |

## 업무 확인 필요 (기술 연결만 됨)

1. `$$회귀선및가중치$$` → 회귀선 항목 하나에 연결. 가중치(`phase1.weighting`)는 별도 항목이라 합쳐 출력되지 않음.
2. `$$검량범위$$` → 검량 농도 **목록** 항목. "최저~최고" 범위 표시가 필요하면 출력 형식 추가 필요.
3. `$$bda_study_document.status$$` → 상태 코드(DRAFT 등) 그대로. 표지 문구(Draft/Final 등) 변환 규칙 필요.
4. `$$분석개시일$$` (1차 보고) — 답변 대기, 변경하지 않음.
5. 위 연결은 "어디서 읽는가"의 검증이다. 실제 값 채움(G3 해석기)은 아직 아니다.

## 시연 전 사용자 DB 작업 변경

로컬 MariaDB를 **V48**까지 올려야 95위치 추천·컴파일이 된다(V47만이면 38위치). `scripts/Update-Database.ps1`로 적용. `TemplateReviewSetupMain`은 V47 고정이므로 사용하지 않는다.

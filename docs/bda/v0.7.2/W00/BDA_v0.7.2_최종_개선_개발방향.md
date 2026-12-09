# BDA v0.7.2 최종 개선·개발 방향

- 작성일: 2026-12-09 (KST)
- 작성: Claude Code (읽기 전용 소스 검토 기반 제안서)
- 상태: **제안(REVIEW_READY)** — 승인 기록이 아니다. 아래 G0~G5는 사람이 게이트별로 승인한 뒤에만 시작한다.
- 기준선(유일한 개발 규범)

| 파일 | SHA-256 |
|---|---|
| `docs/bda/v0.7.2/baseline/BDA_v0.7.2_Standalone_Integrated_Final.md` | `6b85228962232a96e13f1cf6491614999fc96f40ef51b21034f58248d20723ae` |
| `docs/bda/v0.7.2/baseline/BDA_UIUX_Offline_Preview_v0.7.2.html` | `44cf4da57a893d9a64fe191ad4f818f8c345ad469418cdb61ddf0b8b96dcc2a4` |
| `docs/bda/v0.7.2/baseline/BDA_MVP_Template_v0.7.docx` | `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473` |

이전 버전 문서(v0.6~v0.21, v0.3.2, `docs/reference/`, `docs/v0xx/` 등)는 개발 기준이 아니며 이력으로만 참조한다. 이 문서와 기준선 MD가 다르면 기준선 MD가 우선한다.

---

## 0. 요약

| 영역 | 현재 진단 | 최종 방향 |
|---|---|---|
| 방법론 | 기준선이 자주 바뀌고, git·사람 승인 기록이 없으며, 무백업 초기화 이력이 있다 | v0.7.2 단일 기준선 + git + 게이트별 사람 승인. **과제 영역 데이터를 백업 후 초기화하고 G0부터 다시 시작** |
| 설계 | 긴 한 줄·`Map` 기반·메서드당 SQL 다수. 서비스가 SQL·권한·검증·문구를 모두 떠안음. 같은 개념이 여러 테이블·경로(V071·Legacy·TEST_ONLY)에 중복 | 기능별 패키지 + 4계층(Web/Application/Domain/Repository), 타입 있는 record, 권한·감사·메시지 공통화, **canonical 모델 하나로 통합** |
| 기능 | 공통 운영은 완성, 문서 자동화는 기반만 있고 끝까지 쓰는 흐름이 없음 | G0 정리 → G1 템플릿 → G2 과제·입력 → G3 Word 출력 → G4 승인·MVR 승계 → G5 UAT 준비 |
| UI/UX | 화면 경유가 많고 새 탭·3영역·Stepper·중복 버튼, 템플릿 관리가 흩어짐 | 목록→바로 편집, 등록 Modal, 2영역+Drawer, 관리자 4탭, 같은 탭 안에서 모든 작업 |

---

## 1. 방법론 — v0.7.2 기준 최종

### 1.1 원칙

1. **단일 기준선**: v0.7.2 MD·HTML·Word 3개 파일(위 해시)만 사용한다. 세션 시작마다 해시를 대조하고 다르면 HOLD한다(명세 §2.5).
2. **한 번에 한 게이트**: W00 → G0 → G1 → … 순서. 각 게이트는 산출물·`ac_results.csv`·`handoff.md`·`approval_request.md`를 내고 **STOP**한다. 다음 게이트는 사람의 명시적 승인 후 새 요청에서만 시작한다(명세 §2.2).
3. **사람 승인과 에이전트 보고 분리**: 에이전트는 `REVIEW_READY`/`HOLD`까지만 보고한다. `APPROVED`, 전자서명, 운영 전환은 권한 있는 사람만 한다.
4. **재사용 우선, 재작성 금지**: 공통 운영 기능(로그인·사용자·권한·메뉴·공통코드·공지·감사·서명·AI)은 유지한다. 문서 자동화는 기존 엔진(SDT 컴파일러, Word 프로그램, 미리보기 렌더러)을 재사용하되 새 구조로 옮긴다.
5. **git 기반 변경관리**: 모든 변경은 브랜치(`claude/bda-<gate>`) → 커밋 → 사람 리뷰. `git push`, `reset --hard`, 대량 삭제는 사람이 수행한다.
6. **migration 불변**: 기존 V1~V47 파일은 수정하지 않는다. 모든 스키마 변경은 V48 이후 새 migration으로만 한다. 웹 실행 시 자동 migration은 하지 않고 별도 migration 계정의 `dbMigrate`로만 적용한다.
7. **증적 최소화**: 버전마다 문서를 쌓지 않는다. 게이트 폴더(`docs/bda/v0.7.2/<게이트>/`)의 정해진 산출물(명세 §2.4)만 만든다.

### 1.2 과제 영역 초기화 후 재시작 (사용자 결정 반영)

사용자 결정: **과제 관련 테이블과 데이터를 삭제·초기화한 뒤 v0.7.2 기준으로 다시 진행한다.**
명세 §2.2(“파괴적 DDL·데이터 삭제는 별도 승인”)와 §7.5.2(“Audit 직접 삭제 금지”)에 맞춰 아래 절차로 수행한다. 실행은 G0의 첫 작업이며, 사람 승인과 백업 확인 후에만 한다.

#### 1) 범위

| 구분 | 대상 | 처리 |
|---|---|---|
| **삭제(데이터)** | 과제·문서 영역: `bda_project*`, `bda_study*`, `bda_study_document`, `bda_document_snapshot/resource*/concentration/text_request`, `bda_section_data_state`, `bda_mvr_draft*`, `bda_plan_*`, `bda_report_*`, `bda_resolution_*`, `bda_analysis_assignment_set/code_assignment/code_trial*/review_event/word_copy`, `bda_snapshot_word_output`, `bda_word_preview_*`, `bda_word_program_compile/config`, `bda_template_render_*`, 과제 관련 `bda_storage_object` | 기존 `LocalProjectDataReset`(목록 57개 테이블)을 재사용해 FK 순서대로 삭제 |
| **삭제(데이터)** | 문서 템플릿·매핑: `bda_document_template`, `bda_template_section/block/binding`, 매핑 스냅샷·후보·SDT manifest | v0.7 Word를 G1에서 새로 등록하므로 함께 초기화 |
| **삭제(테이블)** | 새 canonical 모델로 대체되는 중복·구 경로 테이블(V071 전용, Legacy, TEST_ONLY 시험 기록) | G0에서 목록을 확정하고 **새 migration(V48+)으로 DROP**. 기존 migration 수정 금지 |
| **보존** | 사용자·역할·메뉴·권한, 공통코드, 기관, 분석조건 코드/UNIT, 물질·시약·기기 마스터와 Lot, AI 설정, 공지, 서명, Field ID 사전 | 변경 없음. 초기화 전후 행 수·해시 대조 |
| **보존** | 감사 원장(`bda_audit_*`), 접속 이력 | **삭제하지 않는다.** 초기화 자체를 `PROJECT_DATA_RESET` 감사 이벤트로 남긴다 |

> 감사 기록 보존은 명세 §7.5.2·§7.12의 요구다. 감사까지 지워야 하는 사유가 있다면 QA 승인과 변경관리 번호를 받은 뒤 별도로 결정한다.

#### 2) 절차

1. **사전 준비**: git 저장소 생성·스냅샷 커밋(STEP0 0-4). 앱·Eclipse 서버 중지.
2. **백업**: DBA 또는 사용자가 `mysqldump`로 스키마+데이터 전체 백업을 만들어 보호된 위치에 보관하고 해시를 기록한다. **2026-12-03처럼 백업 없이 초기화하지 않는다.**
3. **미리보기**: `gradlew resetLocalProjectDrafts`(기본은 preview)로 대상 테이블·건수를 출력하고 사람이 확인한다.
4. **승인**: 대상 목록·건수·백업 해시를 `docs/bda/v0.7.2/G0/reset_approval_request.md`로 제출하고 사람이 승인한다.
5. **실행**: 승인된 로컬 개발 DB에만 `-PbdaLocalResetApply=true -PbdaConfirmLocal=true`로 실행한다. 운영 DB에는 실행하지 않는다. 트리거 해제가 필요하면 해제·복원 정의를 같은 작업에서 검증한다.
6. **테이블 정리**: 확정된 구 테이블 DROP을 V48 migration으로 작성해 `dbMigrate`로 적용한다(빈 테이블·참조 0 사전 검사 포함).
7. **검증**: 대상 테이블 0건, 보존 테이블 행 수·해시 불변, FK 고아 0, 트리거 복원을 `G0/reset_verification.json`에 기록한다.

### 1.3 게이트 운영표

| 게이트 | 목적 | 종료 산출물 | 정지점 |
|---|---|---|---|
| W00 | 현황 조사(완료: 2026-12-08 Codex 보고서 + 본 문서) | W00 보고서 일체 | 사람 승인 후 G0 |
| **G0 (신설)** | git·초기화·구조 정리·품질 도구 | `G0_report.md`, `reset_verification.json`, `architecture.md` | 사람 승인 후 G1 |
| G1 | 템플릿 등록·스캔·매핑·SDT·관리자 4탭 | 명세 §2.4 G1 산출물 | 매핑 기술 검증과 업무 문안 승인 분리 |
| G2 | 과제 등록·통합 편집·분석조건·마스터 선택 | G2 산출물 + `uiux_verification.md` | — |
| G3 | P1 Word 시험 출력·미리보기 Drawer | G3 산출물 | 시험 출력(TEST_ONLY)만 |
| G4 | 승인 상태머신·스냅샷·MVR 승계·이력/비교 | G4 산출물 | 실제 승인·서명은 사람 |
| G5 | UAT·CSV·QA 준비물, SAP/SAR 범위 결정자료 | G5 산출물 | 준비물까지만 |

> G0는 명세의 게이트 체계에 없는 **준비 작업 단위**다. 기능 추가 없이 구조 정리·초기화만 하며, 명세 §2.2에 따라 별도 승인 범위로 다룬다.

### 1.4 품질 기준 (모든 게이트 공통)

- 테스트: 합성 fixture만 사용. H2 단위 테스트 + **MariaDB 통합 테스트(Testcontainers 또는 로컬 시험 DB)** 를 함께 통과해야 한다. 트리거·불변성은 MariaDB에서 반드시 검증한다.
- 정적 검사: 포매터(Spotless + Eclipse/Google 스타일), Checkstyle(줄 120자, 한 줄 한 문장), ArchUnit(계층 의존 규칙).
- 리뷰: 게이트마다 변경 파일 목록·diff를 사람이 검토할 수 있는 크기로 나눈다(PR 1개 = 기능 1개).
- 문서: README는 “현재 기준” 한 페이지로 줄이고 과거 이력은 `docs/history/`로 옮긴다. 명세 링크는 저장소 안 `docs/bda/v0.7.2/baseline/` 상대경로를 쓴다.

---

## 2. 설계 — 가독성·책임 분리·중복 제거

### 2.1 문제와 개선 방향

| 문제 | 원인 | 개선 |
|---|---|---|
| 긴 한 줄(300자 초과 1,106줄, 최대 3,593자) | 여러 문장·필드 선언을 한 줄에 압축 | 포매터 일괄 적용(기능 변경 없는 별도 커밋), Checkstyle로 재발 차단 |
| 타입 없는 `Map<String,Object>` | `queryForList` 결과를 그대로 화면·로직에 전달 | 도메인별 `record`(예: `Project`, `StudyDocument`, `TemplateBinding`) + `RowMapper`. 화면 모델도 record로 |
| 메서드마다 SQL 수십 개 | 서비스가 직접 `JdbcTemplate` 호출 | **Repository 계층**으로 SQL 이동. `JdbcClient`/`NamedParameterJdbcTemplate`, 긴 SQL은 `resources/sql/<도메인>/*.sql` 파일로 분리 |
| 서비스가 SQL·권한·검증·문구·감사를 모두 처리 | 계층 부재 | 아래 4계층 + 공통 컴포넌트로 분리 |
| 같은 개념의 중복(예: `bda_document_field_value` 표식 vs 실제 `bda_study_field`, V071·Legacy·TEST_ONLY 경로) | 버전별로 기능을 덧붙임 | 명세 §7.1의 **canonical 모델 하나**로 통합, 구 경로 제거 |

### 2.2 목표 구조

```text
com.ibc.bda
├─ common/            공통: 오류 코드, 메시지, 감사, 권한, 동시성, 시간
├─ foundation/        사용자·역할·메뉴·공통코드·공지·서명 (현행 유지, 점진 정리)
├─ ai/                AI 서비스 관리 (현행 유지)
├─ master/            기관·사용자 인사·물질·시약·기기·Lot·분석조건 코드·UNIT
├─ template/          템플릿 등록·스캔·Field Catalog·매핑·SDT manifest·후보 분류
├─ project/           Project·Study·담당자·일정·등록 Modal
├─ document/          문서·Draft·필드 값·목차 편집·자동저장
├─ word/              Word 컴파일·출력·미리보기 렌더
├─ approval/          검토·승인 상태머신·스냅샷·승계·버전 비교
└─ (각 기능 패키지 내부)
     web/            Controller, 요청·응답 DTO(record), 화면 모델
     application/    유스케이스 서비스: 트랜잭션 경계, 권한 확인, 감사 호출
     domain/         record·enum·정책(검증 규칙, 상태 전이) — Spring·SQL 의존 없음
     repository/     SQL 전담(JdbcClient), RowMapper
```

의존 방향: `web → application → domain ← repository`. ArchUnit 테스트로 강제한다(예: `domain`은 `JdbcTemplate`·`HttpServletRequest`를 참조할 수 없음).

### 2.3 공통 컴포넌트

| 컴포넌트 | 역할 | 대체하는 현행 코드 |
|---|---|---|
| `PermissionGuard` + `@RequiresPermission("documents:WRITE")` | 메뉴·행위 권한, Project scope 검사 | 서비스 곳곳의 `foundation.require(...)` |
| `AuditWriter` | 같은 트랜잭션에서 감사 기록, 실패 시 롤백. 사유 필수 매트릭스(명세 §7.6.4) 적용 | `foundation.audit(...)`, `AutomationAudit` 분산 호출 |
| `RevisionGuard` | `row_revision`/`If-Match` 확인, 409 `DOCUMENT_REVISION_CONFLICT` | 메서드별 `changed(db.update(...))` |
| `ErrorCode` enum + `messages_ko.properties` | 오류 코드와 한국어 문구 분리, 422 필드 위치 포함 | 서비스 안의 한국어 문자열 `bad("...")` |
| `Clock`/`IdGenerator` | UTC 시각·ID 생성 주입(테스트 가능) | `FoundationService.id()` 정적 호출 |

### 2.4 canonical 데이터 모델 (명세 §7.1 기준)

| 개념 | 테이블 | 비고 |
|---|---|---|
| 과제 | `bda_project` (MV/SA, study_no, 종·매질 코드 revision, analyte, 기관 역할) | 기존 테이블 확장 |
| Study | `bda_study` (project 1:1) | `bda_study_clinical` 등 분산 속성 통합 |
| 담당자·일정 | `bda_project_personnel`, `bda_project_schedule` | `bda_study_user`, `bda_study_members`, `bda_project_user_assignment` 통합 |
| 문서 | `bda_document` (MVP/MVR/SAP/SAR, 상태) | `bda_study_document` 대체 |
| 문서 버전 | `bda_document_version` (템플릿·매핑·데이터 스냅샷, 출력 해시, 승인 기록) | `bda_document_snapshot`, `bda_mvr_draft_checkpoint` 통합 |
| 문서 관계 | `bda_document_relation` (승인 MVP→MVR, 같은 Project만) | `bda_plan_source` 계열 정리 |
| 필드 값 | `bda_document_field_value` (field_id, 상태 VALUE/NOT_APPLICABLE/UNSET, 원천, revision) | `bda_study_field`와 표식 이름 불일치 해소 |
| 템플릿 | `bda_template` + `bda_template_version` (원본/컴파일/승인 revision, 해시) | `bda_document_template` + V071 계열 통합 |
| 매핑 | `bda_template_binding` + SDT manifest(95개 1:1) | Legacy/TEST_ONLY 매핑 경로 제거 |

- 초기화(§1.2) 이후 진행하므로 **기존 과제 데이터 이관은 필요 없다**. 테이블 정리는 expand(새 테이블) → 코드 전환 → contract(구 테이블 DROP) 순서로 새 migration에서 한다.
- 구 경로(V071 클래스, Legacy 쓰기 guard, TEST_ONLY 화면) 제거 목록은 G0 `architecture.md`에서 확정하고 사람이 승인한다. 내부 클래스 이름의 `V071` 접두어는 기능 이름(`TemplateInventory` 등)으로 바꾼다.

### 2.5 적용 순서 (위험 최소화)

1. 포매터 일괄 적용 — 동작 변경 0, 테스트 전부 통과 확인 후 단독 커밋.
2. 공통 컴포넌트(PermissionGuard·AuditWriter·RevisionGuard·ErrorCode) 추가, 기존 호출을 하나씩 대체.
3. 게이트별로 **손대는 기능부터** 새 패키지 구조로 이동(G1: template, G2: project/document …). 손대지 않는 공통 운영 기능은 그대로 둔다.
4. 이동이 끝난 기능의 구 테이블·구 경로를 contract migration으로 제거.

---

## 3. 기능 — 단계별 진행

예비 공수는 1인 기준이며 실제 스키마·SOP·Word 환경 확인 후 재산정한다(Codex W00 추정 31~57인일 + G0 신설분).

### G0. 준비·정리 (예비 5~8인일)

| 작업 | 완료 조건 |
|---|---|
| git 저장소·`.gitignore` 확인·스냅샷 커밋 | 커밋 해시 기록 |
| CLAUDE.md 병합(기존 로컬 규칙 5개 + 인수용 지침) | 사람 확인 |
| 백업 → 과제 영역 초기화(§1.2) | `reset_verification.json` |
| 포매터·Checkstyle·ArchUnit·MariaDB 통합 테스트 환경 | 기존 테스트 전부 통과(H2 + MariaDB) |
| 공통 컴포넌트 4종, canonical 모델 V48 expand migration | 마이그레이션 시험·rollback 확인 |
| 구 경로·구 테이블 제거 목록 확정 | `architecture.md` 사람 승인 |
| README 한 페이지화, 이력 `docs/history/` 이동 | 링크 깨짐 0 |

### G1. 템플릿·매핑 (예비 8~14인일)

| 작업 | 완료 조건 |
|---|---|
| 관리자 **문서 템플릿 4탭**(기본정보·매핑 항목·확정 필요·버전 관리) | 별도 매핑 메뉴 경유 없음, 구 URL은 탭으로 redirect |
| 웹 업로드 1회 → **자동 스캔** → 요약 표시 | 45목차/248블록, 표식 95위치·59종, SDT 48/47 재현 |
| 95개 위치의 실제 원천(컬럼·FK·타입·역할·selector) 매핑 | 없음·모호는 `REVIEW_REQUIRED`, 자동 확정은 검증 통과분만 |
| SDT manifest 95개 1:1 영속화, 원본/컴파일 해시 분리 | tag/id 충돌 0, 원본 불변 |
| 후보 362건 분류(P1 47건 우선) — 분류·근거·사유·요청 상태 | 자동 STATIC_APPROVED 금지 |
| 코드 ACTIVE/승인 revision 분리, UNIT 공통코드 단일 정본, 권한 capability(`TEMPLATE_UPLOAD` 등 10종) | 자기 승인 차단 |

### G2. 과제 등록·통합 작성 (예비 7~12인일)

| 작업 | 완료 조건 |
|---|---|
| 과제·문서 목록(검색·상태), **등록 Modal**(유형 → 적격 템플릿 → 기본정보) | Project+Study+Draft+템플릿 버전+감사 **한 트랜잭션** |
| **통합 편집**: 문서 탭(MVP/MVR), 좌측 목차 + 중앙 입력 2영역 | 별도 작업공간·상세 화면 제거 |
| 기본정보·표지/헤더/푸터·1~4장·5.1 표준품·5.2 시약·6 기기 입력 | 공통 필드는 같은 Draft 안에서 즉시 동기화 |
| 분석조건 9항목·단위·회귀/가중치·검량/QC 농도 | 코드·Decimal·FK 검증 |
| 마스터 검색·선택 Modal/Drawer, 추가 요청 → UNSET 유지 | 작성자에게 마스터 수정 권한 확대 없음 |
| 자동저장 `AUDITED_PERSISTED_DRAFT`(2~3초 debounce), 409/422 처리 | 감사 실패 시 저장 롤백, last-write-wins 금지 |
| 5.3·7~12장은 `TOC_ONLY`/확인 필요 표시 | 임의 입력폼 없음 |

### G3. Word 출력·미리보기 (예비 6~12인일)

| 작업 | 완료 조건 |
|---|---|
| P1 범위 SDT 치환 출력(TEST_ONLY), 시약·기기 0/1/N행 | 잔존 표식 0, 서식 유지 |
| **미리보기 Drawer**(기본 닫힘, 현재 목차/전체, 위치 강조, 오류 필드 이동) | 닫으면 목차·스크롤·포커스 복구 |
| 목차·번호·교차참조 정합성, 렌더 비교 | 고정 쪽수로 합격 판정하지 않음 |

### G4. 승인·MVR 승계·이력 (예비 7~14인일)

| 작업 | 완료 조건 |
|---|---|
| 문서 상태머신(DRAFT→IN_REVIEW→DOCUMENT_APPROVED→…), 승인 스냅샷 고정 | 승인본 불변, 새 revision으로만 변경 |
| 같은 Project의 승인 MVP → MVR 생성, **항목 가져오기**(비교·선택 적용·재치환·직접 입력) | 다른 Project 원천 차단, 무음 덮어쓰기 금지 |
| 필드별 감사 조회·내보내기, **버전 비교** Drawer | 타 Project 값 노출 없음 |
| 승인 경로는 합성 fixture로만 시험 | 실제 승인·서명은 사람 |

### G5. UAT·운영 준비 (예비 3~5인일)

UAT 계획·시나리오, CSV/RTM·증거 인덱스, QA 체크리스트, SAP/SAR 적용 범위 결정자료 작성. 실제 UAT·서명·운영 전환은 사람이 수행한다.

---

## 4. UI/UX — 직관적이고 사용자 친화적으로

### 4.1 설계 원칙

1. **한 화면에서 끝낸다**: 목록에서 과제를 열면 바로 편집 화면. 등록·선택·가져오기·미리보기·이력은 모두 Modal/Drawer로 처리하고 같은 브라우저 탭을 유지한다.
2. **보이는 버튼은 최소로**: 주 행동은 `[저장]`, `[저장 및 다음]` 두 개. 나머지는 `[Word 미리보기]`, `[더보기]`로 모은다.
3. **상태를 잃지 않는다**: 목록 검색·필터, 현재 목차, 스크롤, 커서, 미저장 입력을 모든 이동·닫기 후에도 복원한다.
4. **사용자 언어로 보여준다**: 개발 게이트·P1/P2·내부 확정 같은 개발 용어 카드를 운영 화면에서 없앤다. 도움말은 메뉴명 옆 `?` 아이콘으로 옮긴다. 단, 오류·권한·TEST_ONLY·미확정·발행 차단 표시는 남긴다.
5. **오류는 고칠 수 있게**: 422는 해당 필드로 포커스 이동 + 무엇을 고칠지 안내, 409는 내 값/서버 값 비교 후 선택. 저장 상태(`변경사항 있음 → 저장 중 → 자동저장 완료/실패—재시도`)를 항상 표시한다.

### 4.2 화면별 개선 (시안과의 차이 → 개선)

| 화면 ID | 현재 | 개선 후 | 게이트 |
|---|---|---|---|
| UX-LIST 과제·문서 | `/studies` → 작업공간 → 상세 → 문서 → 목차, 여러 번 이동 | 메뉴명 **과제·문서** 하나. Study No./과제명/유형 검색, 계획서·보고서 상태 배지, 행 클릭 → 바로 편집 | G2 |
| UX-REG 등록 | 기본정보 저장 후 별도 양식 선택·문서 등록 | 목록 위 **Modal**: ① MV/SA ② 적격 템플릿(매핑 완료율·확정 필요 수 표시) ③ 필수 기본정보 → `[등록]` 한 번으로 생성, 같은 탭 기본정보로 이동 | G2 |
| UX-EDIT 통합 편집 | 진입 버튼 분산, 상시 3영역, MVR 5단계 Stepper | 상단 `[← 과제 목록]` + 문서 탭(MVP/MVR) + 저장 상태. 좌측 목차·중앙 입력 **2영역**. Stepper 제거, 보고서 작업은 현재 목차의 문맥 버튼으로 | G2 |
| UX-PICK 마스터 선택 | 일부 dialog, 마스터 등록은 관리자 화면으로 이동 | 필드 옆 `[검색]` → Drawer에서 검색·선택, 없으면 `[추가 요청]`(요청번호 표시, 값은 UNSET 유지). 닫으면 원래 필드로 포커스 복귀 | G2 |
| UX-PREVIEW 미리보기 | 별도 화면, 새 탭(`_blank`) | 우측 **Drawer**(기본 닫힘). 현재 목차/전체 전환, 입력 위치 강조, 오류 클릭 시 해당 필드로 이동. 미저장 값이면 `미저장 미리보기` 표시 | G3 |
| UX-IMPORT 가져오기 | 별도 단계 화면 | Modal: 승인 원천 버전 선택 → 원천/현재값 나란히 비교 → 체크한 항목만 적용(사유 입력) | G4 |
| UX-HISTORY 이력 | 목차별 감사 화면 | `[더보기] → 변경 이력 / 버전 비교` Drawer. 필드·사용자·기간 검색, 내보내기 | G4 |
| UX-TEMPLATE 관리자 | 목록·구조·매핑·word-program·preview가 각각 별도 화면 | **4탭 한 화면**: 기본정보(업로드→자동 스캔 요약) / 매핑 항목(원문·위치·상세 3영역) / 확정 필요(미해결 수 배지) / 버전 관리 | G1 |
| UX-MASTER 마스터 | 기관·코드·자재 화면 개별 | 현행 화면 유지·정리. 사용 이력·미사용·삭제 가능 여부를 목록에 표시 | G1/G2 |

### 4.3 공통 개선 항목

| 항목 | 현재 | 개선 |
|---|---|---|
| 새 탭 열기 | 문서 화면 `target="_blank"` 10곳 + JS 1곳 | 전부 제거. 다운로드는 현재 화면 유지 |
| 이탈 보호 | 일부 화면만 | 뒤로/새로고침/탭 닫기 시 미저장 확인 공통 적용 |
| 인라인 style | 24곳 | CSS 클래스로 이동 |
| CSS | 6개 파일, 수동 `?v=` 버전 | 디자인 토큰(색·간격·글자) 정리, 빌드 해시 기반 캐시 무효화 |
| 접근성 | aria 87곳 | ARIA tablist/dialog, Modal focus trap·ESC·포커스 복귀, 키보드 탭 순서 검증 |
| 좁은 화면 | 사이드바 서랍만 | 목차 접기, 입력 1열, Drawer 전체 폭 |
| 빈 상태·로딩 | 화면마다 다름 | 공통 컴포넌트: 빈 결과·로딩·권한 없음·네트워크 오류 안내 |

### 4.4 UX 검증

게이트마다 `uiux_verification.md`에 화면 ID·역할·viewport(1440×900 / 768×1024 / 390×844)·조작 경로·기대/실제 결과를 기록한다. 측정 지표 예시: 과제 등록까지 클릭 수, 목록→입력 시작까지 화면 전환 수(목표 0), 저장 실패 후 입력 유지율(목표 100%). HTML 시안 시연은 UAT 합격이 아니다.

---

## 5. 결정 요청 (사람 확인 필요)

| # | 결정 사항 | 제안 |
|---|---|---|
| D1 | 과제 영역 초기화 시 감사 원장 처리 | **보존**(초기화를 감사 이벤트로 기록) |
| D2 | 초기화 전 DB 백업 | 필수(mysqldump + 해시 기록) |
| D3 | 템플릿·매핑 데이터도 함께 초기화 | 예(G1에서 v0.7 Word 재등록) |
| D4 | 구 경로(V071·Legacy·TEST_ONLY) 제거 범위 | G0 `architecture.md`에서 목록 확정 후 승인 |
| D5 | G0 신설(구조 정리·초기화 전용 단위) | 승인 요청 |
| D6 | MariaDB 통합 테스트 방식 | Testcontainers 우선, 불가 시 로컬 시험 DB |
| D7 | CLAUDE.md 병합 | 기존 5개 규칙을 “로컬 운영 규칙” 절로 유지 |

---

## 6. 정지

이 문서는 검토·제안이며 코드·설정·DDL·데이터·권한·템플릿을 변경하지 않았다. 앱·Gradle·DB를 실행하지 않았다. 다음 작업(G0)은 위 결정 요청에 대한 사람의 명시적 승인 후 새 요청에서 시작한다. **REVIEW_READY / STOP**.

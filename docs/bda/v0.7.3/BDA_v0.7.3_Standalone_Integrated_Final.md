# BDA v0.7.3 단일 통합 개발 최종 명세 — 2026-12-09 (KST)

## 0. 적용 계약
이 문서만 개발 규범으로 사용한다. 이전 MD는 필요하지 않다. 동봉 Word는 작성용 업로드 후보이며 운영 승인본이 아니다. 현행 소스 분석 제안의 진단은 §2.6에 통합하되 실제 DB·소스·W00 증적은 본 개정 작성 시 독립 재검증하지 않았으므로 W00에서 확인한다. 기존 기능을 재사용하고 불필요한 재개발을 금지한다. Spring Boot/MyBatis/MariaDB/Thymeleaf를 목표 기술로 적용하고 현행 버전·호환성은 W00에서 확인한다. 데이터 접근은 MyBatis 중심이며 JdbcTemplate 예외는 §2.7만 따른다. CRM과 독립된 데이터 및 권한 경계를 유지한다.

**기준선 식별:** 명세 v0.7.3 + `BDA_MVP_Template_v0.7.docx`(§11의 SHA-256). UI/UX 참조 파일은 `BDA_UIUX_Offline_Preview_v0.7.2.html` (SHA-256 `44cf4da57a893d9a64fe191ad4f818f8c345ad469418cdb61ddf0b8b96dcc2a4`). 이번 개정은 Word 파일을 변경하지 않는다. 문서의 절 번호는 현재 문서만 참조하며, 기존 AC ID는 추적용으로 유지한다. §2의 실행·승인 통제가 모든 기능·API·AC에 우선한다. 기능 명세는 §1~9, 수용 기준은 §10, 원본 증거는 §11, 실행 프롬프트는 §12이다. 예시 물리명·ID·샘플값은 확정된 운영 데이터가 아니다. 화면·탭·이동·조작 설계의 기준은 §7.3 및 동봉 HTML이며, 업무/데이터/보안/승인/개발 게이트 규칙은 본 MD가 우선한다. HTML이 없어도 §7.3으로 구현 가능하며 이전 MD/HTML은 요구하지 않는다. HTML의 mock 데이터·승인·메모리 저장·역할 전환은 실제 시스템 구현 근거가 아니다.

**개정 이력:** v0.7 → v0.7.1: W00 승인 정지점, 데이터 최소화, 게이트별 재개/증적 계약, AC 전수 게이트 배정, 구 인벤토리 의존 제거, SDT 검증 및 자리표시자 분류, 렌더 환경 기준을 보완. P1/P2 범위와 기존 Template 원본은 유지. v0.7.1 → v0.7.2: 기존 독립 실행형 HTML 시안 기반으로 화면 이동·탭·모달·Drawer·템플릿 관리·UX 수용 기준을 통합하고 구 화면 설계를 대체한다.

**v0.7.3 신규 기준선 확정(BUSINESS_FIXED / ENGINEERING_BASELINE):** 2026-12-09 사용자 결정 및 현행 개선안 통합. G0 신설, Git·회귀시험·기능별 계층화, MyBatis 중심 Repository, 과제 영역 개발 DB DROP/재생성 예외, 템플릿·매핑 확정 후 초기 운영 INSERT SQL, Working Draft와 승인 Snapshot 분리, 전용 TEST_ONLY 기능 및 DATA_APPROVED 부분 승인 제거. 이 기준선 확정은 개별 게이트 실행·파괴적 DDL 실행·업무/QA 승인·운영 배포 승인이 아니다.

**정책 우선순위:** §2.8은 최초 운영 배포 전 개발·시험 전용 데이터 정리에만 적용되는 유일한 예외로 §7.5.2와 §8의 업무 기록 삭제 제한을 변경하지 않는다. §2.9는 시험 경로 폐지 및 최초 운영 Seed의 정본이다. 기존 HTML/Word는 원본 그대로 참조하되 HTML 내 TEST_ONLY/부분 내부 확정/시험 전용 선택·다운로드 요소는 구현하지 않는다. 실제 운영 발행은 전체 필수 요건·승인·QA 조건을 충족할 때만 가능하다.

## 1. 업무 및 범위
MV와 SA는 독립 Project이며 서로 연결하지 않는다. MV는 MVP 승인 후 MVR 작성·승인, SA는 SAP 승인 후 SAR 작성·승인. 보고서는 승인 계획서 버전을 선택하여 동일 Project에 생성한다. 계획서 승인 당시 값 기본 승계, 사용자 명시 선택 시 현재 값으로 재치환하고 차이·사유 기록. 보고서 직접 입력과 승계 원천을 구분한다. 승인된 기록은 변경하지 않고 새 개정으로 처리한다.
P1은 MVP 표지/헤더/푸터, 1~4장, 5.1 표준품, 5.2 시약, 6 기기까지 실제 등록·출력. 5.3 및 7~12장은 전체 계층 등록 및 확인 필요 관리만 수행한다. MVR 기반은 W00/G0 승인 이후 G1~G4에서 승인된 범위 내 병행 개발한다. 부분 내부 승인은 사용하지 않으며 승인된 전체 MVP만 정식 승계 원천이다. P1 출력 검증은 격리 개발환경에서 동일 렌더러로 수행한다. 전체 문서 미해결 항목이 있으면 정식 승인·발행 금지. SAP/SAR의 Workspace 통합 여부는 MVP/MVR 완료 후 결정. 범용 조건·반복 및 결과 계산은 보류한다.

## 2. 단일 게이트 및 개발 실행 통제 (필수)

### 2.1 게이트 범위·종료 증거

| 게이트 | 허용 작업 및 종료 증거 | 사람 승인·정지점 |
|---|---|---|
| W00 | 읽기 전용 소스/DDL/migration/UI/권한/DB 현황 조사, IMPLEMENTED/PARTIAL/MISSING/REWORK_REQUIRED/UNVERIFIABLE 분류, 실제 컬럼·FK·역할·scope 대조, HTML 기준 화면/route/버튼/탭 차이 조사, 데이터 보존/마이그레이션 제안, AC 게이트 검증 계획, 공수 재산정 | 보고서 제출 후 STOP. 개발책임자 승인 및 필요 시 업무/QA 영향 검토 전 G0 금지 |
| G0 | Git 기준선·개발 DB 초기화 및 정리 계획, 백업/복원, 품질 도구·MariaDB 시험환경, 공통 컴포넌트·MyBatis 구조 정비, 구 경로 폐지 계획 (§2.6~2.9) | 승인 범위의 정비/정리와 검증 후 STOP. 다음 G1은 사람 승인 후 새 요청 |
| G1 | 승인된 변경 범위 내 마스터·템플릿 등록, 파서·카탈로그·SDT·자리표시자·버전·권한 구현/시험. 원본/컴파일 해시 및 확인 필요 목록 | 구현/시험 결과 제출 후 STOP. 매핑 기술 검증과 업무 문안 승인 분리. 사람 승인 없이 운영 템플릿 승인 금지 |
| G2 | 과제 등록 및 분석조건·표준품·시약·기기·담당자·일정 CRUD, 권한·감사·동시성 시험 | 증적 및 DB 변경 검증 제출 후 STOP |
| G3 | P1 Word 렌더 검증(격리 개발환경의 동일 렌더러), 반복행·서식·목차·잔존 표식 검사, Word 렌더 비교 | 부분 범위는 미리보기 및 개발 검증 산출물에 한정. 공식 다운로드·승인·승계 차단. 업무 확인 요청 및 STOP |
| G4 | 승인 상태머신·스냅샷·변경 대비표·MVR 승계 구현 및 격리 개발환경의 합성 fixture 검증 | 결과 제출 후 STOP. 실제 업무 문서 승인/전자서명은 권한 있는 사람만 수행. 미완성 문서는 DRAFT 유지·공식 발행 차단 |
| G5 | 후속 목차 및 SAP/SAR 범위 결정자료, 잔여 구현·검증 계획, UAT/CSV/QA 운영 승인 준비물 작성. 별도 승인된 후속 개발 슬라이스만 구현·시험 | 기본 요청은 준비물 및 승인된 격리 환경 seed 재현 검증까지만. 업무/QA의 실제 UAT·CSV 평가·서명·운영 전환은 사람이 수행. G5 종료 보고 후 STOP; 승인 없으면 QA_HOLD |

P1/P2는 개발 범위 명칭이며 별도 게이트가 아니다. W00 및 G0 승인 이후 MVR 기반 작업을 G1~G4의 승인된 작업 범위에 포함해 병행할 수 있으나 별도 게이트 생략이나 미승인 병행 실행은 금지한다. G5는 후속 기능의 자동 구현·배포 승인이 아니다. §2.9의 SQL 작성 및 격리 환경 재현 검증은 승인된 G5 준비 범위에 포함한다. 후속 범위는 사람이 확정한 후 동일 G1~G4 체계의 별도 작업 단위로 검증하고 G5 준비물을 갱신한다.

### 2.2 실행 단위·승인 정지점

- 첫 요청은 W00만 수행한다. **코드·설정·DDL·migration·데이터·권한·템플릿 변경, seed, 배포, git commit/push 및 운영 승인 호출 금지.** 읽기 전용 조사 및 아래 문서 산출물 생성만 허용. 읽기 전용으로 보이는 API/UI라도 감사/세션/상태 쓰기가 발생하는지 확인하고, 안전한 격리 환경이 없으면 실행하지 않는다. 자동 migration/seed가 실행되는 앱 기동 및 테스트 금지.
- W00 보고서를 작성하고 종료한다. 문서 생성, 이전 게이트의 PASS 또는 프롬프트의 포괄적 개발 지시는 다음 게이트 승인으로 해석하지 않는다. 사용자/개발책임자가 특정 게이트·대상 변경·환경·조건을 명시적으로 승인한 후 새 요청에서만 시작한다. QA/업무 승인 필요 항목은 해당 역할의 승인 기록도 필요하다.
- G0~G4는 한 요청당 승인된 한 게이트(또는 명시적으로 승인된 하위 작업)만 수행. DB 변경은 §2.8의 승인된 개발/시험 환경·대상·조건에 한정하며 운영 DB 적용 금지. 최초 운영 배포 전 폐기 가능한 과제 영역은 migration 없이 DROP/재생성할 수 있다. 승인 범위 밖 파괴적 DDL·삭제·권한 확대·배포는 HOLD 후 별도 승인. 보존 대상은 삭제하지 않으며 백업·복원 검증·감사 보존 필수.
- 게이트 상태는 `NOT_STARTED`, `IN_PROGRESS`, `REVIEW_READY`, `HOLD`, `APPROVED`, `REJECTED`로 구분. 에이전트는 구현·검증 결과에 근거해 REVIEW_READY/HOLD를 보고할 수 있으나 사람 승인 기록 없이 APPROVED로 바꾸지 않는다. 테스트 결과 `PASS/FAIL/BLOCKED/NOT_RUN/NOT_APPLICABLE`과 게이트 상태는 별개. N/A는 근거 및 승인 필요. 미실행/접근 불가를 PASS로 간주하지 않는다.
- 각 게이트 종료 시 변경 파일, 실제 테스트 명령·환경·결과, 실패/편차, 미해결 AC, 승인 필요 사항을 기록하고 정지한다. 승인자는 승인 대상 기준선 hash, commit/revision, 산출물 hash, 허용 범위·환경, 결정/조건, 승인자 역할·식별자·UTC, 변경관리 번호를 남긴다. 입력/코드/DB/Template/시험환경이 변경되면 영향 평가 후 재승인 또는 재시험한다. 승인 기록의 자동 생성·서명·소급 입력 금지.

### 2.3 W00 데이터 거버넌스

1. 조사 우선순위: 저장소 소스/DDL/migration/테스트/설계 → 비운영 환경의 schema metadata → 승인된 마스킹 추출본 또는 제한된 읽기 전용 조회. 운영 연결은 업무·보안 담당자의 명시적 승인, 목적·대상·기간·최소 권한 계정 확인 후에만 허용. 운영 DB write 계정이나 관리자 계정으로 조사하지 않는다. 승인된 경로가 없으면 `UNVERIFIABLE`/`BLOCKED`로 기록하고 추정하지 않는다.
2. 데이터 확인은 schema, FK, 건수, NULL/중복/길이/형식/상태 분포 등 필요한 집계로 제한한다. 원본 검체·대상자·임상시험 데이터, 사용자 실명, 실제 시험번호, 자유문안, 계정정보·토큰·접속문자열을 보고서/CSV/로그/스크린샷/AI 입력/저장소에 복사하지 않는다. 소수 집계나 식별 가능 패턴도 마스킹/범주화. 값 검증이 불가하면 합성 예시와 검증 한계를 명시한다. 무단 외부 전송·서비스 업로드 금지.
3. 테스트는 합성 fixture 우선. 제공된 참고 Word/샘플의 사용도 승인된 범위 내에서만 수행하며 원본 값을 운영 기본값으로 삼지 않는다. 기존 명세에 포함된 예시 값은 참고용이고 W00 운영 조회 증거가 아니다. 실제 자료가 필요한 경우 별도 데이터 이용 승인·비식별 검토·접근 통제·보존/파기 정책을 따른다.
4. DB 확인은 SELECT/metadata 등 허용된 조회만, 대량 조회/lock/부하 유발 금지. 읽기 전용 transaction 및 계정 권한 확인, 대상 환경과 승인된 범위, 실행 시각, 조회 목적·건수·오류만 기록. 보안상 위험한 쿼리·실제 비밀값은 기록하지 않는다. 접근 실패는 `UNVERIFIABLE`이며 미구현/미존재로 오판하지 않는다.

### 2.4 산출물 경로·파일 계약

저장소 루트 기준 `docs/bda/v0.7.3/` 아래 게이트별 폴더를 사용한다. W00에서 저장소 정책과 충돌 시 보고서에 대체 경로를 제안하고 승인받는다. 산출물에는 실제 비밀값/원본 데이터가 포함되지 않아야 한다. 승인된 보안 저장소에 보관해야 할 증거는 권한 제한 참조 ID와 hash만 기록한다.

| 위치 (위 루트 상대경로) | 파일 | 필수 내용 |
|---|---|---|
| W00/ | `W00_report.md` | 기준선·commit·환경·조사 범위/제약·기능별 현황·실제 테이블/컬럼/FK 대조·UI/권한·HTML 화면 차이·SDT/자리표시자 현황·공수/리스크·결정 요청·STOP |
| W00/ | `change_targets.csv` | target_id, kind, path_or_schema, current_state, evidence_ref, action(REUSE/MODIFY/ADD/REMOVE/NO_CHANGE), gate, impact, dependency, approval_required |
| W00/ | `db_change_proposal.md` | 현행→목표 모델·변경 필요성·DDL 후보(실행 금지)·DROP allowlist·보존/이관 필요 여부/복원·검증 계획·위험/승인 필요 사항 |
| W00/ | `ac_gate_map_and_verification_plan.md` | §10의 전체 AC ID별 primary_gate·후속 검증·테스트 ID/환경/fixture/기대값·증거·상태·책임자·미결 사유. RETIRE도 추적하되 실행 제외 |
| W00/ | `template_findings_inventory.csv` | revision/hash, finding_id, part, section/block, anchor/fingerprint, 유형, 안전한 원문 또는 마스킹, 검토 상태, 조치/담당, 근거. 표식 95건과 별도 후보 집계 |
| W00/ | `uiux_gap_analysis.md` | HTML hash·화면 ID별 As-Is 증거/route/버튼·To-Be·재사용/변경/호환·권한·게이트·AC·미검증 항목. 실제 UI 조사 불가 시 BLOCKED |
| G0/ | `G0_report.md`, `architecture.md`, `reset_approval_request.md`, `reset_verification.json`, `db_reset_and_schema_verification.md` | Git 기준선, ADR, DROP/보존 목록, 백업 및 복원 시험, 초기화 전후 정합성, 정적 검사·MariaDB·회귀시험, 구 경로 제거 계획 |
| G1/ | `G1_report.md`, `mapping_manifest_review.md`, `template_findings_review.csv` | 파서/SDT/관계 레지스트리·자동/수동 매핑 결과·후보 분류·컴파일 hash·미해결 사항 |
| G2/ | `G2_report.md`, `db_schema_verification.md`, `data_model_verification.md` | 승인된 변경 목록·DROP/재생성 또는 migration·복원 시험·CRUD/권한/감사·동시성·데이터 정합성 |
| G3/ | `G3_report.md`, `word_render_verification.md` | 격리 개발환경 렌더 검증 산출물 참조·입력 snapshot/hash·0/1/N행·잔존 검사·Word 환경/페이지/레이아웃 비교 |
| G4/ | `G4_report.md`, `approval_and_inheritance_verification.md` | 승인 경로의 합성 fixture 시험·승계/직접입력·변경 대비표·Audit·공식 발행 차단 결과 |
| G5/ | `G5_readiness_report.md`, `UAT_plan.md`, `CSV_RTM_and_evidence_index.md`, `QA_release_checklist.md`, `followup_scope_decisions.md`, `release_seed_manifest.md`, `release_seed_verification.md` | §2.9 초기 운영 INSERT SQL 검증·재현성·정리 증거, UAT/CSV 준비·편차·잔여 시험·후속 범위/결정 요청·사람 승인 대기. 서명·실제 승인·운영 전환 미수행 |
| G1~G4/ | `uiux_verification.md` | 해당 화면 ID·AC·브라우저/viewport·사용자 역할·조작 경로·탭/모달/Drawer·실제 API 응답·오류/복귀·마스킹된 증거 및 편차. G5에서 UAT 계획에 연결 |
| 각 게이트/ | `ac_results.csv`, `handoff.md`, `approval_request.md` | AC별 시험/증거/결과(미실행 포함), 다음 작업 재개 정보, 승인 요청 범위 및 정지 상태 |

`ac_results.csv`: ac_id, gate, test_id, result, evidence_ref, environment_id, baseline_hash, code_revision, deviation_id, reviewer_status. `handoff.md`: 기준선 파일명/hash, 작업 범위, 실제 commit/working tree 상태, 승인 참조, 변경 파일/DDL 적용 여부, 테스트 결과 및 미결 AC, 다음 작업 제안, 재개 전 검증 항목. 승인 기록은 사람이 제공하는 통제된 문서/티켓 참조로 연결한다. 에이전트가 승인 파일을 위조하거나 PASS를 승인으로 바꾸지 않는다.

### 2.5 세션 재개 및 공수

각 요청 시작 시 현재 MD, Template/HTML hash, 저장소의 실제 지침(`AGENTS.md`, 해당 도구의 `CLAUDE.md` 등이 존재하는 경우), 직전 `handoff.md`와 승인 기록 및 관련 AC 결과를 확인한다. 필요한 소스·시험 증거는 직접 읽고, 이전 버전 MD를 요구하지 않는다. 불일치·승인 누락·작업 트리 변경은 HOLD 후 확인 요청. 세션/사용량 제한이 발생하면 현재 작업과 미완료 테스트를 기록하고 정지하며 자동으로 다음 게이트를 시작하지 않는다. W00에서 기존 기능 재사용/수정/신규 개발, 자리표시자 분류량, 접근 제한 및 UAT/CSV를 분리해 잔여 공수를 재산정한다. 특정 AI 서비스의 시간/주간 사용량은 고정 개발 기준이 아니다.

### 2.6 개발 방법론·현행 진단 및 게이트별 실행 계획

#### 2.6.1 현행 진단(재검증 대상)

2026-12-09 개선안은 Claude Code의 읽기 전용 소스 검토에 따른 보고이며, 2026-12-08 Codex W00 보고서가 있었다고 기술한다. 본 기준선은 진단을 계획 입력으로 사용하되 W00 완료/승인이나 실제 스키마 적합성을 자동 인정하지 않는다. W00 산출물·commit·환경·근거·사람 승인 기록이 이미 있으면 새 기준선 영향 차이와 누락 항목만 읽기 전용 보완하고 재승인한다.

| 보고된 문제(실제 검증 필요) | 변경 방향 |
|---|---|
| Git 및 승인 증적 부족, 2026-12-03 무백업 초기화 이력 | Git 기준선, 백업/복원 및 게이트 승인 |
| 300자 초과 1,106줄, 최장 3,593자, Map 기반 모델 | 포매터·Checkstyle, 타입 명시 DTO/record, 책임 분리 |
| Service 내 JdbcTemplate·다수 SQL·권한/감사 혼재 | MyBatis Mapper/Repository 중심 전환, 공통 정책 |
| V071·Legacy 및 시험 전용 중복 테이블/경로 | §7.1 canonical 모델·§2.8 개발 데이터 정리 |
| 과제·문서 기능이 여러 화면에 분산 | §7.3 통합 화면·동일 탭·상태 복원 |
| 45목차/248블록, 후보 362건(P1 47건) | W00/G1 파서 재현 및 원본 대비 증적 확보; 확정 수치는 §11의 인벤토리 외 추정 금지 |

#### 2.6.2 Git·개발 품질 기준

- G0에서 기존 Git 유무, .gitignore(비밀값·DB dump·개인정보·빌드 출력 제외), 실제 AGENTS.md/CLAUDE.md를 확인한다. 기존 로컬 규칙(보고된 5개 포함)은 실제 내용 확인 후 충돌을 해결해 유지한다. 기준선 스냅샷 commit과 작업 전후 revision·diff를 기록한다.
- 작업 브랜치 예: `bda/v073-g0` 또는 `claude/bda-<gate>`. 승인 범위의 작은 기능 단위 변경·commit·사람 리뷰; 강제 reset/push, 대량 삭제, 원격 전송은 별도 승인. 포매터 일괄 변경은 기능 변경과 분리한 commit으로 한다.
- 기존 로그인·사용자·권한·메뉴·공통코드·공지·감사·서명·AI·Word SDT 컴파일러/Word 프로그램/미리보기 렌더러를 우선 재사용한다. 공통 운영 기능 전체를 구조 개선 명목으로 재작성하지 않는다. 변경되는 기능부터 점진적으로 전환한다.
- Spotless(Eclipse/Google 스타일 중 W00/G0 실제 프로젝트에 맞게 선택), Checkstyle(120자 기준, 한 줄 한 문장; 생성 코드/불가피한 예외 명시), ArchUnit(계층 의존성), 단위 테스트(기존 H2 포함 가능), MariaDB 통합 테스트(Testcontainers 우선, 불가 시 전용 로컬 시험 DB)를 사용한다. MariaDB의 FK·트리거·잠금·트랜잭션·감사 불변성·스키마 재현은 H2 결과로 대체하지 않는다.
- 기존 테스트 측정 → 설정/포매터 단독 적용 → 공통 컴포넌트 추가·회귀 → 기능별 전환·구 경로 제거 → 전체 회귀. 기존 실패는 근거·영향·편차 기록 후 처리하고 성공한 것으로 간주하지 않는다.
- README는 현행 기준 및 실행 방법 중심으로 유지하고 과거 명세는 `docs/history/` 등 기존 정책에 맞춰 이동하되 링크와 변경 이력을 보존한다. 저장소 `docs/bda/v0.7.3/baseline/`에 현재 MD·HTML·Word 참조(또는 승인된 위치)를 둔다. 게이트 산출물은 §2.4만 사용하고 불필요한 버전별 중복 보고서 생성 금지.

#### 2.6.3 게이트별 구현·예비 공수

| 게이트 | 작업 및 구현 종료 조건 | 예비 인일 |
|---|---|---:|
| W00 | 읽기 전용 현황·물리명·삭제/보존 목록·기술 스택·AC 계획 재검증; 이전 조사 증거 활용 가능 | 별도 재산정 |
| G0-A | Git·현행 테스트·백업 복원·격리 MariaDB 환경·ADR·로컬 지침 확보 | G0 포함 |
| G0-B | §2.8 승인된 과제 개발 데이터 초기화·폐기 가능 구 테이블 DROP, 파일/감사 보호 및 정합성 확인 | G0 포함 |
| G0-C | 포매터/Checkstyle/ArchUnit, 공통 컴포넌트와 회귀 기반, 제거 대상 목록/DDL 계획. 기능별 canonical 변경은 G1~G4에서 수행 | G0 합계 5~8 |
| G1 | 4탭·자동 스캔·95 occurrence/59종·SDT 48/47·매핑/후보 분류·기술 확정/업무 승인 분리·확정 템플릿 및 매핑 seed 원천 정리 | 8~14 |
| G2 | 과제·Study·Draft 원자 등록, 2영역 편집·목차/탭, 분석조건 9항목·표준품/시약/기기·마스터 검색·자동저장/409/422, TOC_ONLY | 7~12 |
| G3 | 동일 Word 렌더러의 P1 검증·반복 0/1/N·서식/교차참조·미리보기 Drawer; 공식 발행 차단 | 6~12 |
| G4 | 전체 승인 상태머신·불변 Snapshot·동일 Project MVR 승계/선택 적용·감사·비교·발행 통제; 합성 fixture | 7~14 |
| G5 | UAT/CSV/QA 및 최초 운영 INSERT SQL·클린 스키마/seed 검증·테스트 잔존 0·SAP/SAR 범위 결정자료 | 3~5 |
| 합계 | W00 추가 공수·실제 UAT/QA/운영 전환/후속 개발 제외 | 36~65 |

G0-A/B/C는 승인된 G0 내부 하위 작업으로, 사용자 승인 범위에 따라 각 단위 종료 후 정지할 수 있다. 전체 계획의 승인과 실제 DDL 적용 승인은 구분한다. 게이트 종료 증적·STOP은 §2.1~2.5를 따른다. 공수는 기존 제안 수치(기능 G1~G5 31~57 + G0 5~8)를 합산한 잠정치이며 seed·MyBatis 전환·추가 확인 필요 범위에 따라 W00에서 재산정한다.

### 2.7 목표 아키텍처 — MyBatis 중심

```text
com.ibc.bda                      # 실제 루트 패키지는 W00 확인
  common/                        # 안전한 공통 정책/지원
  foundation/                    # 기존 사용자·권한·메뉴 등 유지
  ai/                            # 기존 AI 서비스 유지
  master/                        # 코드·기관·사용자·물질·기기·Lot
  template/                      # 등록·파서·catalog·mapping·manifest
  project/                       # Project·Study·담당자·일정
  document/                      # Working Draft·field·편집·자동저장
  word/                          # 공통 컴파일/렌더/미리보기
  approval/                      # 승인·snapshot·승계·비교
  # 각 변경 대상 기능 패키지 내부
    web/                         # Controller, DTO, Thymeleaf view model
    application/                 # use case, 트랜잭션, 권한·감사 orchestration
    domain/                      # record/enum/업무 정책, Spring·SQL 비의존
    repository/                  # Repository port 구현, MyBatis Mapper
resources/
  mapper/<domain>/*.xml          # 복잡 SQL·resultMap·동적 조회 allowlist
```

- Web → Application → Domain; Application은 Repository interface/port를 통해 데이터 접근, 구현체는 Mapper/DB에 의존하며 Domain은 Spring·SQL·Servlet·Repository 구현을 참조하지 않는다. 기능 간 직접 타 도메인 테이블 쓰기를 금지하고 소유 서비스/검증된 읽기 어댑터를 사용한다.
- **MyBatis 중심 확정:** 신규 및 변경 대상 DAL은 MyBatis Mapper 인터페이스/XML(단순 SQL은 annotation 허용), typed DTO/record·resultMap·type handler, 명시적 PK/FK·Decimal·UTC·enum 변환을 사용한다. 기존 JdbcTemplate 의존 코드는 W00에서 목록화하고 해당 기능 정비 시 Mapper로 점진 전환하며 검증 이전 일괄 재작성은 금지한다.
- JdbcTemplate/NamedParameterJdbcTemplate/JdbcClient를 별도 정본 DAL로 도입하지 않는다. MyBatis로 해결하기 어려운 명확한 요구(예: 검증된 성능/배치/특수 DB 작업)가 입증된 경우에만 비교 시험·대안·영향·transaction/Audit/RBAC 적용 방식·책임 범위를 ADR 및 사람 승인에 남기고 최소 범위로 예외 추가한다.
- 모든 SQL은 Mapper/Repository 책임. 값은 MyBatis `#{...}` bind parameter 사용; 사용자 입력을 `${...}` 또는 raw SQL/JOIN/테이블명으로 치환 금지. 동적 정렬/조회는 내부 allowlist/enum으로만 선택. 템플릿 참조 표현식은 §3/§7.4의 resolver를 통해 해석한다. SQL injection·scope 누출·N+1·페이징·동시성·감사 원자성을 실제 MariaDB로 검증한다.
- 단일 DataSource 및 동일 transaction manager를 기본으로 하고 업무 데이터와 감사가 같은 DB 트랜잭션에서 커밋/롤백되도록 한다. MyBatis batch/update affected rows와 row_revision 검사 및 감사 실패 롤백을 시험한다. DB 계정은 업무 DML과 관리 DDL 권한을 분리한다.

| 공통 컴포넌트 | 책임 |
|---|---|
| PermissionGuard / 행위 권한 어노테이션(필요 시) | 메뉴·capability와 Project scope, 서버 최종 검증, 기존 권한 확대 금지 |
| AuditWriter | §7.6.4 변경 사유·before/after·actor·UTC·revision, 동일 트랜잭션 append, 실패 롤백 |
| RevisionGuard | If-Match·row_revision 기반 갱신, 409 DOCUMENT_REVISION_CONFLICT |
| ErrorCode enum / messages_ko.properties | 일관된 오류 코드·한국어 메시지·word_location·remediation_action |
| Clock / IdGenerator | UTC / 안정 ID 생성 주입 및 테스트 가능성 |

기존 중복 Mapper/서비스는 동일 기능 회귀시험 후 제거한다. 보고된 현행 이름 foundation.require, foundation.audit, AutomationAudit 등은 W00에서 확인할 후보이며 새 기능 이름은 실제 코드와 대조한다.

### 2.8 최초 운영 배포 전 개발 DB 정리 및 스키마 관리 — 사용자 확정 정책

**과제 관련 개발·시험 테이블은 미사용 또는 설계 변경으로 폐기/재생성할 때 기존 데이터를 이관하는 migration 없이 DROP 후 진행할 수 있다.** 최초 운영 배포 전까지 반복적으로 허용하되 격리 개발/시험 환경의 폐기 가능한 데이터라는 사실과 승인 범위를 확인한다. 실제 운영 기록 또는 보존 대상에 이 예외를 적용하지 않는다. 최초 운영 배포 시점은 QA/개발책임자가 기록하며 이후 데이터 보존형 변경관리로 전환한다.

| 대상(물리명 후보는 W00 확인) | 최초 운영 배포 전 처리 |
|---|---|
| 과제/Study/담당자/일정/문서 Draft·snapshot·승계·필드값·분석조건/사용행·출력/preview/compile 등 폐기 가능한 개발 전용 데이터 | 미사용 또는 설계 변경 시 DROP, 필요하면 목표 DDL로 재생성; 데이터 이관 불필요 |
| 중복 V071·Legacy·시험 전용 경로 테이블, 기존 과제 관련 storage object | 참조·파일 소유권·보존 확인 후 DROP/삭제; 기존 정본과 공유하는 파일/테이블은 보호 |
| 문서 템플릿·매핑·목차/블록·binding·SDT manifest·후보 등 | **전체 초기화는 개발용 시험 데이터에 한정**, 운영 원천/정본은 보존; 확정 시 §2.9 SQL로 최초 운영 데이터 등록 |
| 사용자/역할/메뉴/권한/공지/AI/서명, 기관·코드·UNIT·물질/시약/기기/Lot·Field ID 사전 | 기존 공통 데이터 및 식별자 보존, 임의 DROP/재등록 금지 |
| Audit 원장·접속 이력 및 실제 업무 기록·승인본·전자서명·보존 대상 파일 | 삭제 금지, hash chain·외부 checkpoint·참조 해석 가능성 유지 |

기존 제안의 LocalProjectDataReset(57개 목록), `bda_project*`, `bda_study*`, bda_mvr_draft/plan/report/resolution/word_preview/word_program 등은 **조사 후보**일 뿐 실행 allowlist가 아니다. 테이블 prefix/wildcard나 기존 reset 도구 목록 전체를 무조건 실행하지 않는다.

#### 2.8.1 실행 계약

1. W00은 읽기 전용으로 source/DDL·FK·trigger·view·routine·batch·Mapper·파일 저장소·audit 참조와 데이터 분류를 대조한다. 물리 테이블별 `KEEP/DROP/RECREATE/DELETE_TEST_ROWS`, 사유(미사용·설계변경 등), 건수/참조, 새 DDL, 담당 게이트, 보존·복원 방식을 명시한다.
2. G0 및 설계 변경 게이트마다 Git commit, 정확한 DB endpoint/schema/환경 ID·계정 권한·운영 배포 이력·비운영 격리 여부, 실행 SQL hash, 명시적 DROP allowlist와 의존 그래프를 검토한다. 승인된 로컬/격리 DB 전용 관리 계정 사용. 운영 접속이나 개발 여부 불명 시 HOLD. 앱/worker/Eclipse 서버 기동 및 자동 seed/migration을 중단한다.
3. DB schema+data 전체 백업 및 관련 원본/첨부/CoA/생성본 파일 백업을 보호된 저장소에 보관하고 hash 및 복원 시험을 검증한다. DB DDL은 implicit commit 가능하므로 단순 transaction rollback을 복구 방법으로 삼지 않는다. 승인 범위·건수·삭제될 파일·복원 리허설을 사람이 확인한다.
4. 승인 후 명시 대상만 FK 의존 순서로 DROP/삭제한다. 구 테이블의 개발 테스트 데이터를 이관할 필요가 없으므로 별도 데이터 migration 파일이나 expand→migrate→contract 일괄 절차를 강제하지 않는다. 같은 이름 재생성 시 정본 DDL을 기준으로 제약/인덱스/트리거·권한을 복원하고 Mapper/서비스/route를 동일 작업 범위에서 갱신한다. 기존 V1~V47 등 적용 이력은 수정/위조하지 않는다; 새 개발 DB는 승인된 현재 정본 schema bootstrap(버전/해시 관리)으로 재현한다. 기존 공통 기능과 운영 기록을 위한 보존형 migration은 별도 승인으로 수행할 수 있다. 자동 앱 시작 migration/seed 금지.
5. 초기화 결과·대상 0건 또는 제거 확인·보존 테이블 행수/hash·FK orphan 0·트리거/권한·audit hash chain·DB/파일 연결 및 회귀시험 결과 기록. `PROJECT_DATA_RESET` 또는 DDL 변경관리 이벤트를 기록하고, 삭제된 테스트 참조는 원래 안정 식별자/증거와 연결해 감사 해석 가능성을 유지한다. 보존 자료의 FK가 DROP을 막으면 우회하지 않고 HOLD 후 안전한 대안을 확정한다.
6. 실패·예상 외 데이터/참조·보존 hash 변동 시 추가 변경을 중지하고 승인된 백업으로 복원·검증한다. 개발에서 최초 운영으로 전환한 이후의 환경은 이 초기화 기능/스크립트 실행 자체를 차단한다.

### 2.9 전용 시험 기능 폐지 및 최초 운영 배포 데이터

#### 2.9.1 전용 시험 경로 제거

- TEST_ONLY 및 DATA_APPROVED는 **폐지 대상 이름**이며 신규 상태/DB 컬럼/테이블/flag/권한/route/UI 버튼/다운로드 유형/워터마크/부분 승인 checkpoint를 만들지 않는다. 레거시 class(V071 등), 임시 write guard, 전용 화면/테이블은 G0 목록화 후 해당 게이트에서 권한·보존 점검 및 대체 일반 경로 검증 뒤 제거한다. 운영 API는 구 시험 상태/파라미터를 수용하거나 공식 승인으로 자동 변환하지 않는다.
- 확정된 Word 템플릿/매핑 항목 기준으로 일반 Project→Study→DRAFT→저장→미리보기→검토→승인 경로를 개발한다. 구현 완료 P1과 미확정 후속 목차의 범위 관리는 §1/§6을 준수한다. 부분 승인 대체 상태를 신설하지 않고 공식 문서 상태는 §7.2.2만 사용한다.
- 단위/통합/UAT 시험 자체는 제거하지 않는다. 격리 개발·시험 DB와 합성 fixture(또는 승인된 비식별 자료), 동일 Mapper·도메인·렌더러·승인 검증 로직으로 시험한다. 승인 승계 테스트는 해당 테스트 DB에서 전체 승인 요건을 충족하는 fixture를 생성하여 검증하고, 결과 기록은 운영으로 이관하지 않는다. 개발 검증 DOCX는 접근 제한된 증거 경로에만 저장하며 업무 다운로드/발행/승계에는 제공하지 않는다. 테스트 fixture/테스트 소스는 회귀를 위해 보존할 수 있으나 운영 seed와 분리한다.
- 실제 공식 발행은 전체 필수 값·매핑·원천·서명/QA 등 기존 조건 충족 시만 허용. UI/API/직접 호출로 미완성 문서 발행을 우회할 수 없고 미리보기와 공식 다운로드를 구분한다. 개발 편의를 위한 운영 예외 flag 금지.

#### 2.9.2 확정 템플릿/매핑 → INSERT SQL → 최초 운영 데이터 등록

1. G1부터 실제 확정된 template/version·목차/블록·field ID·binding/occurrence·relation/selector 및 collection·SDT manifest·후보 분류/정적 예외·원본/컴파일 파일 hash를 관리한다. 업무 문안/기술 매핑/QA 승인 구분, 원천 revision/권한 검증. 미확정 항목이나 단순 샘플은 운영용 데이터로 확정하지 않는다.
2. 확정본의 데이터만 DB에서 검증된 allowlist 기준으로 추출/정리하여 Git 관리되는 최초 운영 **INSERT SQL**을 만든다. 예시 경로: `db/bootstrap/schema.sql`, `db/bootstrap/seed/10_template.sql`, `20_mapping.sql`, `30_manifest_findings.sql`; 실제 물리명과 분할은 W00/G1에서 확정한다. 개발용 과제/Draft/합성 값/시험 사용자·전자서명·승인 이력/비밀정보는 넣지 않는다. 기존 공통 코드/마스터/Field ID 사전은 보존한 정본의 키와 참조하고 필요한 신규 운영 정본은 별도 승인된 INSERT만 추가한다.
3. FK 삽입 순서·안정 ID/revision·UTF-8/NFC·Decimal·UTC·NULL/UNSET·exact alias·원본/컴파일 파일 참조·hash를 검증한다. 파일 내용/템플릿 원본이 필요한 경우 승인된 파일 배치 manifest를 동반한다. 승인 상태/서명/actor 값을 임의 SQL로 만들어 공식 승인처럼 보이게 하지 않는다. 실제 운영 승인 필요 시 사람 승인 증적과 운영 승인 절차로 활성화한다.
4. 템플릿·매핑이 확정되면 SQL과 원본 파일 manifest를 먼저 보존·검증하고, 적용 전 §2.8에 따라 기존 개발용 시험 테이블/데이터를 정리(DROP/재생성 또는 개발 전용 행 제거)한다. 빈 신규 canonical 스키마 또는 정본 공통 마스터를 갖춘 깨끗한 격리 staging 환경에서 SQL을 적용하고, 목표 건수·정확한 FK/unique·참조 관계·hash·95 occurrence/정적 예외·권한·Word 결과를 검증한다. 동일 버전 SQL의 중복 실행은 사전 version/hash 검사로 안전하게 중지하거나 승인된 재현 절차(깨끗한 DB 재생성)로 처리하며 중복/무음 UPDATE 금지.
5. G5에서 schema/seed SQL 해시, 승인 대상 행 목록/건수, template 및 mapping revision, 파일 hash, 실제 시험 명령·결과, 초기화 확인·보존 검증, rollback/복원 및 운영 배포 순서를 release_seed_manifest.md와 release_seed_verification.md에 제출한다. 테스트 전용 테이블/경로 및 fixture 업무 데이터가 목표 운영 DB에 0건인지 확인한다.
6. G5는 최초 운영 배포 준비·검증까지만. 실제 운영 SQL 적용, source 승인·전자서명·활성화·운영 전환은 별도 배포 승인 및 권한자 절차에 따른다. 최초 운영 배포 이후 §2.8 DROP 예외 종료, 기존 적용 SQL/manifest immutable 및 데이터 보존형 후속 변경관리 적용.

### 2.10 Canonical 모델 전환 및 Draft/Snapshot 경계

§7.1의 엔터티 책임·필드 제약이 정본이다. 다음 현행 이름은 소스 분석 보고서의 후보이며 실제 DB 확인 후 목록을 확정한다.

| 목표 | 정리 후보 | 책임 |
|---|---|---|
| bda_project / bda_study | bda_study_clinical 등 | Project 유형·study_no·분석조건 소유권, Project:Study 1:1 |
| bda_project_personnel / bda_project_schedule | bda_study_user, bda_study_members, bda_project_user_assignment | 역할별 담당자/예정·실제 일정 |
| bda_document / bda_document_field_value | bda_study_document, bda_study_field | 문서 정본 및 가변 Working Draft |
| bda_document_version | bda_document_snapshot, bda_mvr_draft_checkpoint | 버전/체크포인트/승인 snapshot (아래 경계 필수) |
| bda_document_relation | bda_plan_source 등 | 동일 Project 승인 원천/승계 provenance |
| bda_template / bda_template_version / bda_template_binding | bda_document_template, V071·중복 매핑 | 원본/컴파일/manifest 단일 정본 |

- Working Draft는 소유 문서의 현재 가변 값·row_revision에만 UPDATE 허용. 자동저장과 수동 저장은 §7.6의 Audit와 원자 처리. 체크포인트는 당시 Working revision의 보존 참조 또는 불변 복사본으로 관리한다.
- 승인 Snapshot은 승인 당시 template/manifest/raw/resolved/원천 revision·파일 hash·승인 기록을 고정한 불변 레코드이다. 물리 테이블 통합 시에도 discriminator(예: version_kind=DRAFT_CHECKPOINT/APPROVED_SNAPSHOT), 별도 키/제약, Mapper 쓰기 경로 분리, 권한·DB trigger 등으로 lifecycle을 강제한다. discriminator 변경이나 승인 Snapshot UPDATE/DELETE로 Draft 전환 금지. 실제 물리 방식은 ADR로 확정한다.
- 승인 후 수정은 승인본을 변경하지 않고 새 Draft revision을 만든다. 보고서 원천은 APPROVED_SNAPSHOT의 적격 공식 버전만 FK/버전 hash로 선택하고, 변경된 마스터/Working 값은 승인 원천을 바꾸지 못한다. 동일 트랜잭션에서 승인 snapshot·승인 이벤트 연결. 동시 요청·직접 UPDATE/DELETE·권한 위반·Rollback 회귀를 MariaDB에서 시험한다.
- §2.8의 개발·시험 데이터 정리 예외는 업무 애플리케이션의 snapshot 불변성을 약화시키는 기능이 아니다. 실제 승인 기록 및 보존 대상은 예외 없이 유지한다.

## 3. Template 계약
원본 한글 alias는 유지한다. 실제 DB 컬럼 치환은 내부 binding/manifest에서만 수행한다. 직접 컬럼 표식도 실제 존재 및 의미, scope, 권한, cardinality 검증 후 확정. 참조형은 저장 ID와 출력 표시값 분리. SQL/JOIN/함수 직접 입력 금지. 다음 문법만 허용한다.
```ebnf
identifier = ascii_letter_or_underscore, { ascii_letter_or_digit_or_underscore } ;
column = identifier, ".", identifier ;
alias = korean_or_ascii_letter, { korean_or_ascii_letter_or_digit_or_underscore } ;
reference = column, [ ":", column ] ;
mapping = alias | reference ;
scalar = "$$", mapping, "$$" ;
repeat = "{%repeat=", mapping, "%}" ;
compound = "{$", mapping, "$}" ;
```
NFC 정규화, exact alias lookup, 모호한 키 자동 선택 금지. split-run은 같은 문단/셀 안에서만 병합하며 field code/문단 경계를 넘지 않는다. 원본 SDT tag/alias/text 불일치 검사. 컴파일 시 occurrence별 고유 SDT tag `bda.binding.<uuid>` 생성 또는 유지; 원본 위치 번호는 탐색 힌트일 뿐이다. 개정 간 tag와 문맥 fingerprint(앞뒤 텍스트, section, table role)를 비교하고 불일치 시 관리자 재확인. 같은 업무 필드는 하나의 field ID, 다른 역할은 별도 ID. 원본 불변, 컴파일본 별도 해시. 승인 manifest는 immutable. Word 원본에 표식이 있어도 업로드 가능하나 생성본에는 남아서는 안 된다.
`binding_id, template_revision_id, field_definition_id, occurrence_id, sdt_tag, section_id, source_column, display_column, relation_key, selector_key, collection_key, format_type, required, state` 저장. relation registry는 사전 구현한 resolver만 허용. 사용자 역할/기관 역할/일정 이벤트/코드 그룹별 selector 필수. `$$bda_project_user_assignment.user_id:users.user_name$$`는 예시이며 실제 FK 검증 전 확정 금지. 서명 블록 분석책임자/운영책임자, 개요 분석책임자/분석담당자를 분리하고 분석책임자는 동일 field ID. 서명 성명 출력은 전자서명이 아니다. 단일 역할 0/복수 오류; N명 서명 반복은 보류. 코드 ID는 표시명으로 출력. 범용 EAV/JSON 컬럼은 의미 확인 없이 매핑 금지. DB 연결 실패는 매핑 REVIEW_REQUIRED 및 원인 UNVERIFIABLE, 없는 테이블/컬럼은 REVIEW_REQUIRED, 기능 부재는 REVIEW_REQUIRED 및 원인 FEATURE_MISSING. 한글명도 동일 정책. 관리자가 신규 기능 개발 및 템플릿 개정 후 확정한다.

### 3.1 SDT 원본 검증 및 컴파일 수용 조건

동봉 원본에는 95개 표식 발생 위치 중 48개 기존 SDT(48개 고유 tag), 47개 미생성 SDT가 있다. 기존 48개의 `w:alias`는 원문 토큰과 동일하다. 이는 원본 작성용 메타데이터이지 승인된 업무 의미 또는 실제 DB 컬럼 검증의 증거가 아니다. 원본 수정 없이 G1 컴파일본에서 처리한다.

- `w:tag`는 발생 위치별 안정 식별자, `w:alias`는 사람이 읽을 업무 표시명, `w:sdtContent`는 해당 위치의 작성용 토큰 또는 컴파일용 표시 내용이다. 원본 alias가 토큰인 경우 그 자체로 오류는 아니며, field catalog의 승인 표시명으로 컴파일본에서 정규화한다. 직접 컬럼/alias/참조형/반복형을 동일하게 검사한다.
- 원본의 48개 tag는 유일성·형식·part·문맥·역할·토큰·manifest 대응이 확인된 경우에만 유지한다. 충돌/중첩/불일치/동일 tag의 복수 위치는 REVIEW_REQUIRED로 기록. 47개 미생성 위치는 §11 후보 tag를 대조해 신규 SDT 생성; 후보는 원본에 이미 존재하는 것으로 간주하지 않는다. Word의 기존 SDT를 무조건 중첩하지 않는다. `w:id`와 `w:tag`의 유일성을 검증한다.
- 반복표의 4개 셀은 각각 occurrence를 갖고 같은 collection_key 및 행 identity를 사용한다. 행 단위 SDT를 별도 생성하는 구현은 셀 occurrence의 1:1 관계를 유지하고 추가 구조 SDT를 별도 집계한다. 생성본의 N행 복제 시 출력 인스턴스 ID를 구분한다. 95개 원본 occurrence 수와 생성본 N행 수는 별도 지표이다.
- 동일 의미 필드의 여러 위치는 같은 안정 field ID를 공유하되 occurrence tag는 서로 달라야 한다. 문단 번호/쪽수/표 번호만으로 매핑을 승계하지 않는다. 승인된 범위의 컴파일본에는 미변환 작성용 표식이 없어야 하며, 보류 범위의 미해결 내용은 명시적 finding으로 보존하고 공식 발행 차단. 생성본에서는 미해결 SDT가 없어야 하며, 정상적인 해석 완료 SDT는 승인된 출력 정책에 따라 제거 또는 잠금 처리한다.

### 3.2 상태 사전 (정본)

| 축 | 상태 및 의미 |
|---|---|
| 스키마/현행 조사 | IMPLEMENTED, PARTIAL, MISSING, REWORK_REQUIRED, UNVERIFIABLE; 접근 실패는 UNVERIFIABLE, 조사 작업은 BLOCKED 가능 |
| 매핑 상태 | UNMAPPED, REVIEW_REQUIRED, AUTO_CONFIRMED, CONFIRMED, DEFERRED; FEATURE_MISSING/UNVERIFIABLE 등은 원인 코드이며 매핑 상태와 분리 |
| 자리표시자 분류/처리 | REVIEW_REQUIRED, MAPPING_REQUIRED, INPUT_REQUIRED, STATIC_APPROVED, AUTHOR_NOTE, RESOLVED (§6) |
| 값 상태 | UNSET, NOT_APPLICABLE, VALUE (`NA`는 기존 UI/예시의 약칭일 뿐 영속 정본 아님) |
| 목차 범위 | TOC_ONLY, PARTIAL, MAPPED_CANDIDATE, SUPPORTED_COLLECTION_TABLE 등은 화면/범위 표시이며 매핑 확정 또는 승인 상태가 아님 |
| 템플릿 | DRAFT, MAPPED_APPROVED 및 ACTIVE/INACTIVE/RETIRED 등 생명주기; 매핑 승인 범위 P1/FULL과 발행 가능 여부를 별도 기록 |
| 문서/시험/게이트 | §7.2.2의 문서 상태와 §2.2의 실행 상태를 별도 관리; 개발환경 구분은 인프라/권한으로 관리 |

기존 구현에 다른 상태명이 있으면 W00에서 대응표와 §2.8에 따른 삭제/재생성 또는 보존·전환 계획을 작성한다. 자리표시자 원인(복합 문안/고정 문구/역할·컬렉션)은 reason/category로 관리하며 별도 상태를 증식하지 않는다. 미해결 항목을 단순 상태명 변경으로 해결 처리하지 않는다.

## 4. 분석조건 및 표준품 모델 (G2 필수)
기존 물리 테이블 재사용 우선. 아래는 목표 논리 모델로 W00에서 대응 컬럼과 §2.8에 따른 스키마 변경 방법을 확정한다. 모든 가변 엔터티는 PK, project/study FK, row_revision, created/updated actor/time, 상태 및 audit 연결. Decimal은 정밀도/scale 업무 승인 후 적용, float 금지.
| 엔터티 후보 | 필드 및 제약 |
|---|---|
| bda_study_analysis_method | study_id unique, internal_standard_usage_id, stabilizer_state, stabilizer_usage_id, detection_method_code_revision_id, assay_volume decimal, volume_unit_id, regression_code_revision_id, weighting_code_revision_id, quantification_code_revision_id, concentration_unit_id |
| bda_study_calibration_level | method_id FK, sequence unique per method, concentration decimal, unit_id 또는 method 단위 상속; 중복 농도·음수 금지, 승인된 범위 규칙 적용 |
| bda_study_qc_level | method_id FK, qc_type_code_revision_id, sequence, concentration decimal, unit_id; 유형별 cardinality 검증 |
| bda_study_material_usage | study_id, material_id, lot_id nullable, purpose STANDARD/INTERNAL_STANDARD/STABILIZER, sequence, 적용값 및 원천 revision |
| material master/lot | name, CAS, structure/formula, molecular weight 및 analyte/ISTD 기준 분자량, purity/assay, water content, storage condition, manufacturer, CoA issuer/file, expiration date 또는 승인된 비적용/Current Lot 상태 |

내부표준물질은 선택된 INTERNAL_STANDARD 사용행에서 출력. 안정화제는 VALUE/NOT_APPLICABLE/UNSET 구분. 분석방법·정량·회귀선·가중치는 코드 선택, 생체매질량은 수치와 UNIT 공통코드. 농도단위도 UNIT 공통코드이며 별도 중복 단위 마스터 금지. 검량범위는 정렬된 농도 목록, QC는 유형 표시명과 농도 목록을 renderer에서 조합. 예: Linear (Weighting factor 1/x2), 0.1, 0.2, 0.5, 1, 2, 5, 10, 50, LLOQ : 0.1, QL : 0.3, QM : 15, QH : 40. 예시는 기본값이 아니다. 분석결과 계산은 범위 밖. 단위 변환은 검증된 규칙 없으면 금지. 요약표와 5.1은 동일 material usage를 참조하며 중복 입력 금지.
5.1 두 표 각각 10개 alias는 물질 역할별로 별도 selector를 사용한다. 순도 및 수분, 구조 및 분자식, 분자량은 여러 정규화 속성의 승인된 표시 조합이며 단일 물리 컬럼인 것처럼 자동 확정하지 않는다. 실제 모델 없으면 REVIEW_REQUIRED 후 G2 구현. 고정 라벨과 표 레이아웃 보존. 표준품 다중 N행 자동 반복은 보류하고 단일 역할 cardinality 검증; 여러 물질이 필요한 경우 업무 승인 후 개정한다.

## 5. 시약·기기 반복 및 원천 정책
시약/기기 표만 제한형 repeat 지원. 동일 과제 사용행에서 4개 셀을 해석, 순서 고정, prototype 1행만 복제. 빈 예시행 시약 4개/기기 1개 제거(동봉본에서 제거 완료). 고정 헤더/각주/테두리/병합 보존. 0행은 필수 여부에 따라 오류 또는 승인 비적용 문구, 1/N행 정확히 출력. 시약 규격·제조사 최종 출력은 과제 사용행 확정값, 원천 LOT_COA/MASTER/APPROVED_OVERRIDE/NOT_APPLICABLE, 원천 revision, 근거 및 사유 저장. 계획서 Lot 미확정이면 승인 예정 규격 가능, 보고서는 실제 사용 Lot/CoA 확인(관리 비대상은 근거 필요). Lot 누락과 비적용 구분. CoA 규격 각주 유지. 승인 후 원천 변경은 기존 문서에 반영 금지.

## 6. 자리표시자 및 발행 게이트
본문/표/헤더/푸터/각주/텍스트박스 등 출력 가능한 모든 story를 검사. 대괄호, 별표 숫자, 날짜 예시, !!!, TBD, or/슬래시 선택지, 샘플 기관명, 회색 예시, 댓글 및 미지원 지시어 탐지. 정상 SOP 번호·Expected value 별표·References는 자동 삭제 금지. 탐지 후보마다 위치·문맥·fingerprint·원문·분류·담당자·사유·검토 revision 저장. REVIEW_REQUIRED/MAPPING_REQUIRED/INPUT_REQUIRED/STATIC_APPROVED/AUTHOR_NOTE/RESOLVED 상태. 작성 메모는 원본 보존 후 컴파일본 제외. 정적 승인 예외는 해당 위치와 revision에만 적용. 템플릿 승인(매핑 범위 승인)과 공식 문서 발행 가능 상태 분리: 확정된 P1 매핑 범위는 격리 개발환경에서 일반 Draft 경로로 작성/검증 가능하며 미해결 후속 범위가 있으면 공식 승인/발행 차단. 최종 생성본 다시 스캔하여 미해결 SDT/표식/댓글/예시 차단. 개발 검증 산출물은 격리 환경·증거 저장소에서만 보관하고 업무 다운로드/승계 원천으로 노출하지 않는다. 별도 시험 문서 상태·워터마크·출력 기능은 만들지 않는다. 서명란 날짜 공백은 승인된 서명 프로세스에 한해 예외. 원본의 Full/Partial 문안은 업무 검토 없이 선택하지 않는다.

### 6.1 후보 분류 작업량 및 완료 기준

W00에서 동봉 Word의 모든 출력 story별 표식과 비표식 후보를 별도 집계한다. 후보 탐지 규칙 버전, 원문 위치, 문맥, 중복 제거 방식, 후보 유형/건수, P1/후속 범위, 예상 검토 공수와 담당 역할을 기록한다. 이전 소스 분석 제안의 362건(P1 47건)은 재현 대상 잠정 수치이며 확정 건수로 사용하지 않는다. `or`는 단어 경계, 별표·날짜·대괄호는 문맥과 정상 고정 문구를 고려한다. 텍스트박스/도형/필드/각주 등 지원되지 않는 story는 누락하지 말고 UNVERIFIABLE/지원 필요로 보고한다.

G1에서는 관리자 확인 필요 목록을 P1 우선으로 분류한다. 동일 문구 일괄 분류는 위치·의미·revision·영향 건수 미리보기 및 명시 승인 후에만 허용. 원본 메모/예시/선택지를 조용히 삭제하거나 정상 고정 문구로 자동 승인하지 않는다. 분류 상태와 실제 조치 결과를 별도 기록하고, 매핑/입력 필요는 검증된 binding 및 값 확인까지 미해결이다. AUTHOR_NOTE는 컴파일본 제외 및 생성본 잔존 검사까지, STATIC_APPROVED는 위치·문맥·revision 승인까지 완료되어야 해결로 인정한다. 재업로드 시 변경된 후보는 재검토한다.

G3/G4는 출력 전후 검증에서 P1/전체 범위를 구분한다. P1은 미해결 위치를 미리보기/검증 결과에 표시하고 격리 개발환경에서 동일 렌더러로 검증한다. 공식 생성·다운로드·승계는 차단한다. 전체 공식 문서는 미해결 필수 항목·선택지·작성 메모·지원 불가 영역이 0건이며 승인 예외가 검증되어야 한다. 탐지 후보 0건 자체는 완전성 증거가 아니므로 업무 담당자의 원문 대조와 QA 검토가 필요하다. 실제 운영 문서 승인/발행은 사람이 수행한다.

## 7. 통합 기능 상세 계약
### 7.1 도메인 데이터 모델·소유권

§2.10의 Canonical 모델 전환 및 Working Draft/승인 Snapshot 분리를 적용한다.

```mermaid
flowchart LR
  P1["MV Project\nproject_type=MV"] --> S1["bda_study 1:1"]
  S1 --> MVP["MVP 계획서"]
  S1 --> MVR["MVR 보고서"]
  MVP -- "공식 승인된 문서 버전 및 resolved snapshot" --> MVR
  P2["SA Project\nproject_type=SA"] --> S2["bda_study 1:1"]
  S2 --> SAP["SAP 계획서"]
  S2 --> SAR["SAR 성적서"]
  SAP -- "공식 승인된 문서 버전 및 resolved snapshot" --> SAR
```

**교차 Project 관계:** MV↔SA FK·parent·sponsor 공유 자동 구성·프로젝트 자동 연결 없음. 같은 Tamsulosin이라도 별개 Project다. `bda_project.study_no`는 사용자 정본 번호이며 문서 번호/Clinical Study No.와 다름.

#### 7.1.1 프로젝트별 엔터티 책임

| 개념 테이블 | PK/필수 FK | 소유 데이터/주요 규칙 |
|---|---|---|
| `bda_project` | `project_id` | `project_type`, `study_no`, species/matrix code revision, analyte, 시험약·대조약 제품, 기관 역할 FK, project status, `row_revision` |
| `bda_study` | `study_id`, `project_id UNIQUE FK` | SA Clinical Study No./Title, MV Full/Partial 검증 유형, Study 상태. `study_no` 중복 신규 저장 금지 |
| `bda_organization` | `organization_id` | 기관명(ko/en)·주소·전화·유형·ACTIVE·제조사 선택 자격 |
| `bda_user`(또는 현행 사용자 테이블 확장) | `user_id` | 계정, 조직/부서/팀/직책/직급/직무/입사일/퇴사여부·퇴사일/active |
| `bda_project_personnel` | `project_personnel_id`, `project_id`, `user_id` | `PROJECT_PERSONNEL_ROLE` 코드 revision, 유효기간, 다중담당 가능 여부 |
| `bda_project_schedule` | `schedule_id`, `project_id` | `ANALYSIS_START`, `EXPERIMENT_START`, `EXPERIMENT_END`, `ANALYSIS_END` 계획·실제 날짜, 수정 사유 |
| `bda_document` | `document_id`, `study_id` | `MVP\|MVR\|SAP\|SAR`, 문서번호, draft/검토/승인 상태, 템플릿 |
| `bda_document_version` | `document_version_id`, `document_id` | 변경·승인 버전, 템플릿·매핑·데이터 스냅샷, 출력 DOCX/PDF 해시, 승인/서명 기록; §2.10의 버전 종류 및 승인 불변 제약 |
| `bda_document_field_value` | field value PK, `document_id` FK, `field_definition_id` FK | Working Draft 값/상태/원천/row_revision; 승인 snapshot과 분리 |
| `bda_template`, `bda_template_version`, `bda_template_binding` | template/version/binding PK와 FK | 템플릿 원본·컴파일·매핑·manifest·안정 field/occurrence ID, §3 계약 |
| `bda_document_relation` | `relation_id`, source/target version FK | 동일 Project/Study에서 승인 MVP→MVR 또는 SAP→SAR. MV↔SA 참조 금지 |

#### 7.1.2 `bda_project` 목표 속성과 유효성

| 컬럼명(목표) | 유형 | MV | SA | 규칙 |
|---|---|---|---|---|
| `project_id` | BIGINT PK | 필수 | 필수 | 내부 안정 ID |
| `project_type` | VARCHAR(2) | `MV` | `SA` | 사용 이력 후 유형 변경 금지 |
| `study_no` | VARCHAR(120) | 필수 | 필수 | `(project_type,study_no)` UNIQUE. Regex 강제 전 업무 검증 |
| `species_code_revision_id` | BIGINT FK | 필수 | 필수 | `종` 코드 선택; 한글·영문 표시 별도 |
| `matrix_code_revision_id` | BIGINT FK | 필수 | 필수 | `생체 매질` 선택 |
| `analyte_name` | VARCHAR(255) | 필수 | 필수 | 분석물질 표시, code/alias 필요 시 연동 |
| `analyte_id` | BIGINT NULL | 선택 | 선택 | 마스터가 실제 존재할 때만 FK 확정 |
| `test_product_name` | VARCHAR(500) | 선택/NA | 입력 | 시험약 제품명, 조직명과 분리 |
| `reference_product_name` | VARCHAR(500) | 선택/NA | 입력 | 대조약 제품명 |
| `test_facility_org_id` | BIGINT FK | 필수 | 필수 | `TEST_FACILITY`, ACTIVE |
| `sponsor_org_id` | BIGINT NULL FK | 선택/NA | 필수 | `SPONSOR`, ACTIVE |
| `reference_drug_manufacturer_org_id` | BIGINT NULL FK | 선택/NA | 해당 시 | `SPONSOR` + `manufacturer_eligible=true`, ACTIVE |
| `project_title` | VARCHAR(500) | 선택 | 선택 | 샘플 제목 임의 채움 금지 |
| `project_status` | VARCHAR(24) | 필수 | 필수 | ACTIVE/INACTIVE/CLOSED |
| `row_revision` | BIGINT | 필수 | 필수 | 갱신 시 낙관적 잠금 |
| `created_by/at_utc`, `updated_by/at_utc` | audit columns | 필수 | 필수 | 서버 UTC |

#### 7.1.3 `bda_study` 목표 속성

| 컬럼 | 목적 |
|---|---|
| `study_id BIGINT PK`, `project_id BIGINT UNIQUE NOT NULL` | Project 1:1 Study 상세; 최초 Project 등록 트랜잭션에서 생성 |
| `clinical_study_no VARCHAR(120)` | SA 별도 임상시험 번호 (예 `DDS26-005BE`). `bda_project.study_no`와 혼합 금지 |
| `clinical_study_title TEXT` | SA 임상시험 제목. 시험약·대조약 제품명/의뢰사 최신 수정으로 승인 제목 자동 변경 금지 |
| `validation_type_code_revision_id BIGINT NULL` | MV FULL/PARTIAL 구분. `{%if}` 파서와 별개: **실제 문안 자동 선택 기능은 P1 보류** |
| `study_status`, `row_revision`, `created_by/at_utc`, `updated_by/at_utc` | 상세 상태·동시성·감사 |

일정의 정본은 아래 `bda_project_schedule`이며 기존 `bda_study.study_no`·planned 날짜 컬럼이 있으면 W00 조사 후 호환 읽기전용/이관으로 정리한다. 물리 이중 정본 입력 금지.

#### 7.1.4 `bda_organization` 역할과 eligibility

- `organization_type`의 표준 의미는 `TEST_FACILITY`(검체분석기관), `SPONSOR`(의뢰사). 실제 DB 코드가 다른 경우 W00에서 매핑하고 중복 유형을 생성하지 않는다.
- `manufacturer_eligible` boolean은 **SPONSOR에만 유효**하다. 기존 SPONSOR 행을 무조건 true로 바꾸지 않는다.
- `[대조약 제조사 검색]`은 `state=ACTIVE`, `organization_type=SPONSOR`, `manufacturer_eligible=true`를 UI와 API 모두에서 강제한다. 위반은 **422 `REFERENCE_MANUFACTURER_NOT_ELIGIBLE`**(다른 조직 유형 오류와 구별). 실패·거부를 감사/보안 이벤트에 기록한다.
- Project에는 기관 ID만 저장하고 화면에는 기관 한글·영문명/주소/전화/유형을 읽어 표시한다. 생성본은 **승인 시점의 당시 기관 데이터 스냅샷**을 보존한다.
- 기존에 참조된 기관이 INACTIVE가 되어도 구문서·과제 조회는 유지. 신규 선택에서만 제외한다.

#### 7.1.5 사용자 인사정보 및 사용 가능 판단

| 필드 | 규칙 |
|---|---|
| `department_id`/`team_id`(또는 label+master 참조) | 사용자 부서·팀. W00에서 실제 조직도 마스터 재사용 여부 확인 |
| `position_code_revision_id` | 직책(코드성) |
| `grade_code_revision_id` | 직급(코드성) |
| `job_duty` / `job_role_code` | 직무(자유기술 또는 현행 코드 체계) |
| `hire_date` | 입사일 |
| `is_terminated`, `termination_date` | 퇴사 여부·일자. 퇴사 true이면 termination_date 필수 |
| `is_active` | 계정 활성화 플래그. 퇴사 여부와 별개 |

**로그인/토큰/메뉴 접근 허용조건:** `is_active=true AND is_terminated=false AND (termination_date IS NULL OR termination_date > current_local_date)`; 보안상 future termination date·입사일 등 기존 정책 확인. **퇴사 처리 계정은 세션/API 토큰 무효화**, 기록의 원작성자 FK/표시명은 삭제하지 않는다. 관리자에 의한 복직·재활성 시 인사변경 증적과 권한 재검토가 필요하다.

#### 7.1.6 프로젝트 담당자 및 일정

`PROJECT_PERSONNEL_ROLE` 예: `ANALYSIS_DIRECTOR`, `ANALYST`, `QC_OFFICER`, `QA_OFFICER`, `OPERATIONS_DIRECTOR`. 사용자 검색은 ACTIVE 비퇴사자 대상; 필요한 경우 복수 담당자 허용하며 `valid_from`/`valid_to`, 대표 담당 여부, 사용자 변경 이력, 문서별 역할→서명란/작성자명 바인딩을 유지한다. **서명란 표시 이름 ≠ 전자서명 이벤트**.

`bda_project_schedule`는 `event_type` (`ANALYSIS_START`, `EXPERIMENT_START`, `EXPERIMENT_END`, `ANALYSIS_END`)·`planned_date`·`actual_date`·`confirmed_by/at`·`row_revision`을 가진다. 계획서의 예정일과 보고서의 실제일은 **별도 값**이고 서로 무조건 덮어쓰지 않는다. 날짜 라벨도 MVP의 `실험개시 예정일`과 MVR의 `실험개시일`을 구분한다. 일정 이벤트의 업무 정의와 원천은 W00 대조표 및 G2의 승인된 필드 카탈로그/규칙 레지스트리에 기록한다.

#### 7.1.7 분석 조건 코드 및 최소 업무 마스터

- 코드 그룹: `SPECIES`, `MATRIX`, `ANTICOAGULANT`, `PREPARATION_METHOD`, `VALIDATION_TYPE`, `STORAGE_TEMPERATURE`, `IONIZATION_METHOD`, `REGRESSION_WEIGHTING`, `CONCENTRATION_UNIT` 등. `CONCENTRATION_UNIT`은 UNIT과 **동일 단위 코드 신규 복제 금지**, 기존 `UNIT` 공통코드 참조.
- 시드의 사람/랫트/비글견, 혈장/전혈/혈청/뇨, EDTA-K2/Sodium heparin 등은 **원본 작성 메모의 예시**이며 자동 승인된 허용값 목록이 아니다. `CODE_EDITOR`가 등록하고 권한 있는 업무 담당자가 승인한 코드 revision만 신규 업무 선택에 사용한다. 승인 완료 후 수정은 기존 승인 revision을 덮어쓰지 않고 새 revision을 생성·승인한다. 기존 ACTIVE/승인 상태는 분리하며 W00에서 현행 구현과 대조 후 적용한다.
- 최소 마스터: `bda_reference_material_master`, `bda_reference_material_lot`, `bda_reagent_master`, (Lot 존재 시) `bda_reagent_lot`, `bda_equipment_master`, `bda_study_reagent_use`(P1 신규/기존 재사용 후보), `bda_study_equipment_use`. **`물질-시약-기기 관리`**에서 마스터를 등록하되 Project별 실제 사용 목록은 `bda_study_*_use`의 별도 연관 행으로 관리한다. 5.1 표준품의 순도/함량, Lot, 보관(온도+차광), 유효일, 제조원; **5.2 시약**은 **Name/CAS/Specification/Manufacturer** 4열(Word에 Lot 열 없음). **6. 기기**는 **Name/Model/Manufacturer/Country** 4열(Word에 호기 열 없음). **시약·기기 두 표는 Project 연결 데이터 0..N행 출력**하고 샘플 5/2행을 기본 등록하지 않는다.
- 동봉 Template의 5.3 생체시료에는 혈장·전혈이 동시에 제시되어 있으므로 **단일 매질 자동 선택으로 불필요 문단 삭제 금지**. 이번 P1은 TOC_ONLY 또는 검증된 수동 정적 내용에 한정한다.

### 7.2 프로젝트·문서 상태 머신 및 저장 소유권

#### 7.2.1 Project 등록

1. `[과제 등록]` 클릭 → `MV / SA` 유형 선택. 이후 **해당 유형의 `MAPPED_APPROVED` 및 ACTIVE 템플릿 버전 중 하나를 먼저 선택** (운영은 전체 범위 승인 필수; 격리 개발 검증의 P1은 승인된 기술 매핑 범위를 명시하여 동일 흐름으로 검증, 전체 업무 승인으로 승격 금지). 목록에는 양식번호/문서유형/버전/발효일/매핑 완료율/확정 필요 수/미지원 기능을 표시한다. **유형 선택 후 템플릿 선택이 선행되어야 한다.**
2. 템플릿 선택 후 Study No.·Species·Matrix·Analyte를 입력/선택 → 기관/의뢰사/제조사·제품명 선택 → 담당자 검색·일정 입력. 선택 범위의 매핑 승인이 없는 템플릿은 등록 UI에서 비활성화하고 `확정 필요` 사유를 표시한다. 격리 개발환경에서는 확정된 P1 매핑의 템플릿을 동일 등록 흐름으로 검증한다. 운영 환경 신규 등록에는 승인된 전체 운영 적격 템플릿만 선택할 수 있다. 시험 전용 선택지·상태는 없다.
3. `검증` → 422 누락/유형/중복 상세 표시 → `등록` 시 **`bda_project` + `bda_study` + 계획서 DRAFT + 선택된 immutable template_version_id를 한 트랜잭션으로 생성**하고 감사 INSERT. 서버에서 템플릿 버전의 적격성과 해시를 재검사한다.
4. 등록 완료 후 별도 '과제 작업공간 등록' 없이 동일 과제·문서 편집 화면의 `기본정보` 탭에서 후속 데이터를 입력한다. MVP/MVR 상단 문서 탭을 보여주며(SAP/SAR은 G5 결정 전 확정 구현하지 않음), 목록 검색·필터·현재 목차 컨텍스트를 유지한다.
5. 보고서 신규 작성은 새 Project를 만들지 않고 **동일 MV/SA Project의 승인된 MVP/SAP 버전을 먼저 선택**해 원천 snapshot을 가져온다. 보고서 템플릿도 해당 유형의 승인·매핑 버전을 선택한다. 이 로직은 §7.2.1 및 §7.2.3의 등록·승계 계약을 따른다.

#### 7.2.2 문서 상태

```text
DRAFT → IN_REVIEW → DOCUMENT_APPROVED → (SIGNED / ISSUED) → RETIRED/SUPERSEDED
  ↑          │
  └──────────┘ (REJECTED: 사유·검토이력 보존 → 새 Draft revision)
```

- 별도 부분 내부 승인 상태 없이 Working Draft의 체크포인트는 §7.6에 따라 관리한다. 값 저장이나 일부 매핑 확정은 공식 `DOCUMENT_APPROVED`가 아니다. 전체 검증 및 권한자 승인 전 DRAFT/IN_REVIEW로만 관리한다.
- 검토/승인 전에는 동일 renderer로 고정된 검토 입력 revision 및 hash를 생성해 승인자가 미리보기로 검토한다. 공식 다운로드/발행과 구분되며, 승인 시 해당 revision/hash를 재대조해 불변 Snapshot을 고정한다.
- 승인 시 사용한 `template_version_id`·manifest hash·AST/raw/resolved·field_catalog_revision·code/org/user/unit/figure/table/attachment refs·문서 파일 hash·승인자·UTC를 snapshot으로 고정한다.
- MVR 운영 생성은 같은 MV의 공식 `DOCUMENT_APPROVED` MVP를 참조; SAR은 같은 SA의 공식 승인 SAP 참조. 보고서에는 승인 원천과 별도로 보고서 고유 실측값·결론·분석 결과·일탈을 기록한다.
- Word 파일명 `Final`/표시 서명란에 이름이 있는 것만으로 **승인된 공식 전자기록**으로 판단하지 않는다.

#### 7.2.3 계획서→보고서 승계 기본 규칙

| 대상 | 계획서 원천 | 기본 값 | 사용자가 할 수 있는 작업 |
|---|---|---|---|
| MVR | 동일 MV Project의 승인 MVP version | **승인 당시 resolved snapshot** | 읽기·선택 가져오기, 차이보기, MVR 직접값 입력; 원문 재평가는 명시 선택+변경 사유+Draft 한정 |
| SAR | 동일 SA Project의 승인 SAP version | **승인 당시 resolved snapshot** | 동일. 결과 데이터 파일은 별도 VERIFIED 원천 |

가져오기 순서: 적격 원천 조회→snapshot hash 검증→field_mapping_revision로 대상 필드에 매핑→현 보고서 값 대비 미리보기→선택 적용(If-Match)→보고서 Draft·provenance·Audit 원자 저장. **전체 덮어쓰기/무음 덮어쓰기 금지**. 원천 승인 버전 변경 이후 기존 보고서 초안은 자동 재승계하지 않고 `SOURCE_REVISION_CHANGED` 표시 후 선택 비교.

**계획서 승인 문안의 Rich Text:** 기본은 `resolved_rich_text_snapshot` 자체를 복사한다(굵게·기울임·밑줄·위/아래첨자·줄바꿈 유지). 원본 AST는 이력 조회용으로 보존하되 기본 가져오기에서 Project 최신값으로 다시 평가하지 않는다.

**이미 BDA 도입 전 승인된 Word 계획서:** `LEGACY_APPROVED_VERIFIED` 절차(§7.8)의 QA 승인 증빙·필드 대조가 없으면 운영 가져오기 금지. 미검증 필드는 UNSET이며 결과를 추측하지 않는다.

### 7.3 화면 구성·버튼/이동 UX 계약 (v0.7.3 정본)

#### 7.3.1 UI/UX 참조 기준 및 사용자 IA

`BDA_UIUX_Offline_Preview_v0.7.2.html`을 공식 화면/사용 흐름 참조 시안으로 지정한다. 이전 UI 명세의 별도 Workspace 상세 경유, 상시 3영역 편집, 강제 5단계 보고서 이동, 템플릿 Stepper를 본 절로 대체한다. 디자인은 기존 BDA 공통 레이아웃·브랜드·컴포넌트를 재사용하며 시안의 CSS를 그대로 복제할 의무는 없다. 색상/여백보다 정보 구조·동작·접근성·상태 보존이 합격 기준이다. 시안은 네트워크/서버/DB 없이 작동하는 프로토타입으로 실제 권한·전자기록·검증·승인·파일 생성의 증거가 아니다.

| 화면 ID | 메뉴/화면 | 필수 구성 및 진입 | 주 게이트 |
|---|---|---|---|
| UX-LIST | 과제·문서 | Study No./과제명/유형 검색, 계획서·보고서 상태, 과제 등록, 행 열기 | G2 |
| UX-REG | 과제·문서 등록 Modal | 계획서/보고서 선택, MV/SA, 적격 Template, 기본정보 또는 승인 원천 | G2/G4 |
| UX-EDIT | 통합 문서 편집 | 기본정보, 문서 탭, 좌측 목차+중앙 입력, 저장/저장 및 다음 | G2 |
| UX-PICK | 마스터 검색/선택 Modal/Drawer | 기관·사용자·코드·물질·시약·기기, 검색/선택/추가 요청 | G2 |
| UX-PREVIEW | Word 미리보기 Drawer | 현재 목차/전체 문서 전환, 입력 기준·출력 상태, 닫기/다운로드 | G3 |
| UX-IMPORT | 승인 계획서 항목 가져오기 Modal/Drawer | 원천 버전·비교·선택 적용·재치환·직접 입력 분리 | G4 |
| UX-HISTORY | 변경 이력/버전 비교 Drawer | 필드 감사 및 검색/다운로드, 버전 대비표 | G4 |
| UX-TEMPLATE | 문서 템플릿 관리자 | 기본정보/매핑 항목/확정 필요/버전 관리 4탭 | G1 |
| UX-MASTER | 기존 마스터 관리자 | 기관·사용자·코드·물질·시약·기기, 승인/사용 이력/미사용 | G1/G2 |

일반 작성자는 과제·문서 메뉴에서 직접 작성하며 관리자 전용 메뉴·버튼은 권한에 따라 숨기고 서버에서도 거부한다. 시안의 역할 선택기는 운영에 구현하지 않는다. `Study Workspace`는 Project/Study 데이터 소유권 및 통합 편집 컨텍스트를 뜻하며 별도 생성/필수 상세 화면이 아니다. MV와 SA는 독립. SAP/SAR의 탭/등록 흐름은 설계 참고 및 시연일 뿐이며 MVP/MVR 완료 후 사람이 동일 Workspace 적용 여부를 결정한다(§1, G5).

#### 7.3.2 일반 사용자 편집 화면 — 2영역, 문서 탭, 필요 시 Drawer

```text
bda. / 과제·문서 작성 [?]                         (사용자 메뉴)
[← 과제 목록]  Study No. / 과제명   상태  [Word 미리보기] [더보기]
[MVP 계획서] [MVR 보고서]          문서 revision · Template · 저장 상태
(보고서일 때만) 승인 계획서 원천 Rev ...  [항목 가져오기]
┌──────────────────┬────────────────────────────────────────────┐
│ 기본정보          │ 선택 목차의 입력 폼 / 표 / 원천값          │
│ 표지·헤더·푸터    │ 공통 필드·코드·마스터 검색                 │
│ 1. 서명           │ 필수/미입력/비적용/출처 표시                │
│ 2. 개요           │                                           │
│ ... 전체 목차     │                 [저장] [저장 및 다음]      │
└──────────────────┴────────────────────────────────────────────┘
Word 미리보기는 요청 시 우측 Drawer; 닫으면 원래 화면 그대로.
```

- 과제 목록에서 과제를 열면 별도 상세 경유 없이 편집 화면으로 진입한다. 상단 문서 탭은 같은 Project의 계획서/보고서를 전환한다. 신규 보고서는 현재 Project의 적격 승인 계획서만 선택 가능; 다른 Project로 자동 이동/대체 금지. 미작성/초안/승인 상태를 표시한다. 승인된 계획서 탭은 읽기 전용, 보고서 Draft 수정은 승인 계획서나 승인 snapshot을 바꾸지 않는다.
- 신규 등록은 목록의 `[과제 등록]` Modal에서 처리. 계획서는 MV/SA 선택 → 적격 템플릿 선택 → 필수 기본정보(Study No., 종, 매질, Analyte 등) 입력 → 등록. 템플릿 선택 전 기본정보 입력 및 등록 불가. 보고서는 동일 계열 승인 계획서 version → 보고서 템플릿 → 생성. 프로젝트 탭에서 진입하면 현재 Project로 제한. §7.2.1의 서버 검증·원자적 생성·감사 계약 적용. 등록 후 같은 브라우저 탭의 기본정보로 이동한다. 운영 적격성은 서버에서 검증하며 개발 전용 선택지·배지는 제공하지 않는다.
- `기본정보`를 먼저 저장하고 실제 선택된 template_version의 전체 목차를 동적으로 표시한다. §9의 MVP 전체 계층은 초기 검증 기준이다. 목차 미확정 항목은 TOC_ONLY/확인 필요 표시, 임의 입력폼·추측 매핑 금지. 표지/머리글/바닥글은 별도 블록으로 접근. 화면 번호·제목은 원본 기준, 데이터는 안정 ID로 식별한다.
- 동일 업무 의미의 공통 필드는 하나의 canonical field를 읽고 쓴다. 다른 목차에서 수정·저장하면 같은 Draft의 앞/뒤 목차와 미리보기에 즉시 반영. 승인본·다른 보고서·다른 Project에 무음 전파 금지. 수정 전/후 값·출처·동시성·감사는 §7.6, §7.9 적용.
- 보고서의 원천 선택/비교·가져오기/직접 입력/결과자료/생성 전 검증은 내부 업무 상태이며 강제 화면 단계가 아니다. 현재 목차에서 바로 입력·가져오기·오류 수정 가능. 원천/현재값/실측값은 비교 Modal/Drawer에서 나란히 표시. §7.2.3, §7.7의 승인·원천 검증·필수 입력은 서버에서 강제하며 UI 자유 탐색으로 우회할 수 없다.
- Word 미리보기는 기본 닫힘. 요청 시 우측 Drawer에서 현재 목차/전체 문서 선택, 해당 위치 강조, snapshot revision/문서 승인·발행 상태, 오류 목록 및 해당 필드 이동을 제공한다. 원본과 치환 생성본을 구분. 다운로드는 서버 preflight·권한·승인·QA 조건을 충족한 공식 생성본만 허용. 미완성 Draft는 미리보기만 가능. 미리보기에서 현재 미저장 입력을 사용한다면 `미저장 미리보기`로 명확히 구분하고 공식 생성에 사용하지 않는다. Drawer 닫기 후 선택 목차·스크롤·커서·미저장값·포커스 복구. 실제 Word 렌더는 G3 검증 대상.
- 동일 브라우저 탭을 사용한다. `target=_blank`, `window.open` 또는 새 브라우저 탭/창을 여는 업무 버튼 금지. 파일 다운로드는 현재 컨텍스트 유지. 화면 전환은 과제 목록↔편집 및 관리자 메뉴 등 독립 업무 진입에만 사용. 탭·목차·모달·Drawer로 내부 기능 처리. 브라우저 뒤로/앞으로·새로고침·이탈 시 미저장 변경 확인 및 저장/취소 선택; 복구 가능한 Draft만 서버 정책에 따라 복원. 사용자 변경/로그아웃 시 이전 사용자 데이터 노출 금지.
- 메뉴명 우측 도움말 아이콘(키보드 접근·aria-label)으로 화면별 매뉴얼을 제공한다. 운영 화면에서 공통 업무 단계 안내 띠, 개발 게이트, P1/P2 설명 카드, 구 내부 확정 버튼 및 중복 이동 버튼을 제거한다. 실제 업무의 오류·권한·미확정·발행 차단 표시는 제거하지 않는다. 대표 기본 행동은 `[저장]`, `[저장 및 다음]`; 부가 기능은 더보기/문맥 액션. 저장 및 다음은 저장 성공 후만 이동, 실패 시 입력/목차 유지. §7.6의 자동저장·감사 정책 준수.
- 키보드 탭 순서/ARIA tablist·dialog·상태 라벨·오류 포커스·ESC/닫기·모달 focus trap/복귀를 검증. 작은 화면은 목차 접기 또는 가로 스크롤, 입력 1열, Drawer 전체 폭 등으로 적응하며 기능을 숨기지 않는다. 중복 제출 방지, 로딩/빈 결과/권한 없음/409/422/네트워크 오류에 대한 명확한 복구 안내를 제공한다.

#### 7.3.2A 분석조건·표준품·시약·기기 입력

- `4. 분석법밸리데이션 분석방법`에서 §4의 분석조건 9항목과 생체매질량 단위, 회귀선/가중치 분리, 검량 농도 행 목록 및 QC 유형별 농도 행을 입력. 단위는 UNIT 공통코드, 저장은 정규화 모델. 5.1 표준품/내부표준품을 역할별 검색·선택하고 Lot/CoA·과제 적용값·출처를 확인한다. 시안의 자유 텍스트 입력은 실제 FK/코드/Decimal/상태 검증을 대체하지 않는다.
- `5.2 시약`, `6. 기기`는 현재 Study 사용 목록 4열(Word 헤더 동일)과 행 수, 검색/선택, 행 상세/정렬/제외를 제공. 마스터 검색 Modal/Drawer에서 추가하고 닫으면 현재 목차 복귀. 전사 마스터 전체를 출력하지 않는다. 규격·제조사·Lot/CoA·예정값·비적용·출처는 §5 적용. 누락 시 마스터 추가 요청 후 UNSET 유지. 승인된 사용 기록 삭제/변경 금지, Draft 사용행 제외는 마스터 삭제가 아니다. Word 미리보기에서 동일 N행 및 대상 표를 확인한다.

#### 7.3.3 버튼별 이동/복귀 정확 계약

| 사용자 동작 | 도착·화면 반응 | 유지해야 할 상태 |
|---|---|---|
| 과제 등록 | 목록 위 Modal → 적격 템플릿/원천 선택 → 생성 성공 시 기본정보 | 목록 검색/필터, 입력값 |
| 과제 열기 / 문서 탭 | 통합 편집 / 동일 Project의 문서 전환 | Project, 문서별 목차·Draft·revision |
| 목차 / 저장 및 다음 | 현재 폼 교체 / 저장 성공 후 다음 목차 | 필드 값, 오류 위치, scroll |
| 항목 가져오기 | 원천·현재값 비교 후 선택 적용 | 원천 snapshot, 보고서 직접값 |
| 매핑항목 조회 | 한글명+실제 ID, 출처·타입·단위, 커서에 토큰 삽입 | 원문·커서·목차 |
| 마스터 선택 / 추가 요청 | 검색/선택 또는 요청 Modal/Drawer, 요청번호 | 선택한 과제/필드, 나머지 입력 |
| Word 미리보기 / Word 위치 확인 | 우측 Drawer 및 binding_key 강조 | 입력값·scroll·focus |
| 더보기 → 변경 이력 / 버전 비교 | 감사 조회·다운로드 / 동일 문서 version diff | 현재 필드·문서 |
| 뒤로 / 닫기 / ESC | 목록 또는 원래 편집 위치, 필요 시 이탈 확인 | 목록 필터·목차·커서·미저장값 |

#### 7.3.4 입력 기본값 우선순위

- MVP/SAP: ① 확정 Project/Study 입력값 → ② 관련 ACTIVE 마스터/코드 → ③ 회사에서 승인한 default 프로파일 → ④ `UNSET`.
- MVR/SAR: ① **사용자가 선택한 적격 승인 계획서의 resolved snapshot** → ② Project/Study(차이·출처 표시) → ③ Master → ④ 승인 default → ⑤ `UNSET`.
- 샘플 Word의 사람 이름/기관명/시약 규격/농도/날짜 등은 자동 default로 채우지 않는다.
- 필드 상태는 `VALUE|NOT_APPLICABLE|UNSET`, 원천은 `PROJECT|STUDY|ORGANIZATION|USER|ANALYSIS_CODE|MASTER|MANUAL|PLAN_APPROVED|LEGACY_VERIFIED|VERIFIED_DATASET|DERIVED` 등으로 구분한다.
- `UNSET`은 **활성·필수 필드**에 대해 공식 문서 발행 차단, `NOT_APPLICABLE`은 사유/승인 출력형식이 있는 경우에만 사용.

#### 7.3.5 시스템 개발자 겸 관리자: 문서 템플릿 4탭

`문서 템플릿 관리` 단일 메뉴에서 Word 업로드, 스캔, 매핑, 확인 필요, 원본/버전 관리까지 처리한다. 별도 문서 매핑 메뉴를 만들지 않는다. 기존 메뉴/route가 있으면 W00에서 사용처와 권한을 확인하고 승인 후 canonical 탭으로 이동/호환 처리한다. 관리자 매핑에 한하여 Word 원문/발생 위치/매핑 상세를 동시에 확인하는 3영역(좁은 화면은 순차 탐색)을 허용한다. 일반 작성자 화면에는 적용하지 않는다.

| 탭 | 표시 및 동작 |
|---|---|
| 기본정보 | 문서유형/양식번호/버전/발효일/상태/해시, 원본 업로드·다운로드·미리보기, 자동 스캔 결과 요약 |
| 매핑 항목 | 위치/목차·원본 Word/표식 강조·필드 연결 상세, 검색/필터, 실제 DB 컬럼 및 표시 컬럼/역할/selector, 동일 의미 일괄 적용 영향 확인, SDT/manifest |
| 확정 필요 | 미등록·모호·미지원·자리표시자 후보 목록, 원문 위치 이동, 분류·근거·조치·요청 상태·재검증, 미해결 수 |
| 버전 관리 | 원본/컴파일/승인 revision, 비교·수정본 업로드·사용처·미사용·삭제 적격성, 승인 요청/미리보기·검증 |

- 파일 1회 업로드 시 자동 스캔 후 결과 표시. 별도 강제 단계 버튼 없음. 탭 탐색은 자유롭되 승인/발행/삭제는 서버 상태·권한·검증으로 제한. 미확정 클릭 시 해당 Word 위치와 상세에 연결, 수정 후 필터·페이지·선택 발생 위치 유지. 재스캔은 명시 요청 시만 실행하고 idempotent 처리. 기존 95 occurrence/59종 및 48/47 SDT 검증은 §3/§11 준수.
- 직접 컬럼 존재만으로 자동 확정하지 않으며 승인 카탈로그/타입/역할/scope/관계 검증을 통과한 경우만 자동 확정. 한글 alias 원문 보존. 미확정 항목은 관리자 검토 및 승인 근거 기록, 누락 기능은 확인 필요로 관리. 기술 ID와 한글명을 함께 표시. 원본/치환 미리보기 구분 및 헤더/푸터/표지/본문/표/목차 탐색. 승인된 버전은 불변. 사용 이력 있으면 삭제 금지, 미사용 처리/새 revision. 미사용·미승인 Draft만 삭제 적격성 검증 후 처리. 일반 작성자는 관리자 확인 요청만 가능.

#### 7.3.6 HTML 시안 적용 및 W00 검증 방법

- HTML에는 MVP 전체 목차와 실제 Word 95개 발생 위치 인벤토리, 역할별 연결/자리표시자 분류 예시, 구조화 분석조건, 시약·기기 선택, 승인 예시 기반 보고서 복사 및 선택 승계, 2영역 편집·미리보기 Drawer가 포함된다. 모든 시연 데이터는 메모리에서만 유지되고 새로고침 시 초기화된다. SAP/SAR 및 MVR 목차는 예시이며 실제 선택된 템플릿 기준으로 교체한다. 실제 DOCX 업로드/파싱/다운로드/렌더, 전자서명, 영속 저장, 완전한 버전 비교/감사, 권한 검증은 MD 계약으로 개발해야 한다. 시안의 역할 전환·승인 예시·수동 입력을 운영 기능으로 복사하지 않는다.
- W00: HTML을 브라우저에서 열어 UX-LIST~UX-MASTER 화면별 조작과 현행 route/Thymeleaf/JS/컨트롤러/API를 대조한다. 실제 환경 접근은 §2의 읽기 전용 조건 준수. `uiux_gap_analysis.md`에 기존 화면/증거/문제/대체 UI/호환 route/재사용 여부/권한/게이트/AC를 기록하고 승인 전 변경하지 않는다.
- G1~G4: 해당 게이트 UI에 대해 마스킹/합성 fixture로 실제 화면을 검증하고 `uiux_verification.md`에 테스트 ID·환경·브라우저/viewport·조작·기대/실제·증거·편차를 기록. 화면 비교는 픽셀 일치가 아니라 동작/정보구조/접근성 기준. 시안 시험 성공을 실제 BDA AC PASS로 전환 금지. G5 정식 UAT는 §7.11 승인 조건을 따른다.

#### 7.3.7 화면별 리팩터링 목표 (시안과의 차이 → 개선)

| 화면 ID | 기존 분석 제안(재검증 대상) | 개선 후 | 게이트 |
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

#### 7.3.8 공통 UI 정비

| 항목 | 기존 분석 제안(재검증 대상) | 개선 |
|---|---|---|
| 새 탭 열기 | 문서 화면 `target="_blank"` 10곳 + JS 1곳 | 전부 제거. 다운로드는 현재 화면 유지 |
| 이탈 보호 | 일부 화면만 | 뒤로/새로고침/탭 닫기 시 미저장 확인 공통 적용 |
| 인라인 style | 24곳 | CSS 클래스로 이동 |
| CSS | 6개 파일, 수동 `?v=` 버전 | 디자인 토큰(색·간격·글자) 정리, 빌드 해시 기반 캐시 무효화 |
| 접근성 | aria 87곳 | ARIA tablist/dialog, Modal focus trap·ESC·포커스 복귀, 키보드 탭 순서 검증 |
| 좁은 화면 | 사이드바 서랍만 | 목차 접기, 입력 1열, Drawer 전체 폭 |
| 빈 상태·로딩 | 화면마다 다름 | 공통 컴포넌트: 빈 결과·로딩·권한 없음·네트워크 오류 안내 |

#### 7.3.9 UX 검증 보완

게이트마다 `uiux_verification.md`에 화면 ID·역할·viewport(1440×900 / 768×1024 / 390×844)·조작 경로·기대/실제 결과를 기록한다. 측정 지표 예시(§7.11 승인 전 잠정): 과제 등록까지 클릭 수, 목록→입력 시작까지 화면 전환 수(목록에서 편집 직접 진입, 중간 경유 화면 0), 저장 실패 후 입력 유지율(목표 100%). HTML 시안 시연은 UAT 합격이 아니다.


### 7.4 복합 문안 엔진의 활성 명세

#### 7.4.1 `$$...$$` 참조는 '물리 컬럼 직접 SQL'이 아니다

**표시용**: `$$bda_project.study_no$$`처럼 `table.column` 형태를 유지해 작성자가 식별하기 쉽도록 한다. **영속 정본**: `field_definition_id` + `field_catalog_revision_id` + `source_kind` + 승인된 출력 adapter. `bda_field_alias`의 별칭 text/valid_from/valid_to는 문서·이관을 위한 기록이며 **과거 alias를 다른 field_id에 재할당 금지**.

`FIELD_REF`는 등록된 사전의 읽기전용 data resolver만 사용한다. SQL identifier injection을 막기 위해 임의 table/column 조합·반입된 SQL/템플릿 expression·함수 호출을 허용하지 않는다. 예 `bda_project.analyte_name` → 내부 `project.analyte_name` stable definition → Project의 특정 스냅샷/현재 Draft 값.

#### 7.4.2 복합 문안 저장 구조

`RICH_TEXT_BLOCK`에는 `raw_editor_json`(Rich Text 마크, 텍스트/토큰), `ast_json`(text/runs/field_ref nodes), `resolved_rich_text_json`, `resolved_plain_text`, `source_refs`(token→field ID/revision/value/state/unit), editor/schema version, template binding, Draft/Document version, actor/UTC, snapshot hash를 저장한다. 기존 `raw_value_text` 컬럼이 있다면 읽기전용/마이그레이션 수단이지 **서버 정본이 아님**. 쓰기 경로는 구조화 AST만 허용한다.

**허용 서식**: 일반 텍스트, **굵게·기울임·밑줄·위첨자·아래첨자·줄바꿈**. Hyperlink/HTML/매크로/임의 CSS/스크립트/외부 이미지/머리글 서식 변경 등은 P1 제외. HTML 입력은 텍스트로 이스케이프/검증. Word 생성 시 마크별 대응 OOXML run을 생성하며 위/아래첨자 보존 테스트 수행.

#### 7.4.3 처리 흐름·단일 패스 보장

```text
Word 템플릿의 {$...$} occurrence 클릭 → RICH_TEXT_BLOCK editor 호출
     ↓
[매핑항목 조회] 한글명 + bda_project.study_no + 데이터 상태/단위/출처 확인
     ↓
커서 위치에 $$alias$$ field chip 삽입 → 내부 stable field_definition_id로 AST 생성
     ↓
저장 시 parser/alias/canonical catalog/권한/토큰 한도/단위/UNSET 검사
     ↓
공식 Draft 저장 + Audit delta + row_revision(단일 트랜잭션)
     ↓
미리보기: AST 노드 1회 walk → 승인된 데이터 resolver 호출 → resolved snapshot
     ↓
Word 발생위치의 고유 binding_key/SDT에 resolved Rich Text 구조 삽입
     ↓
생성 후 OOXML/가시 출력/표식 잔존/권한/파일 hash 검사
```

**방어**: 빈값, 중복 alias, 원천 미등록, 코드 revision 불일치, 문서 컨텍스트 없는 필드, 권한 부재, RichText→RichText 참조, 임의 재귀/2차 문자열 평가를 차단. **치환된 값 안에 `$$...$$`가 들어 있어도 다시 평가하지 않는다**. `RICH_TEXT_BLOCK`/다른 문안 슬롯을 field ref 원천 allowlist에서 제외한다. 키별 데이터 상태는 `VALUE|NOT_APPLICABLE|UNSET`; 미해결 활성 필수 항목은 발행 차단.

**한국어 조사:** `은/는`, `이/가`, `을/를`, `와/과`, `로/으로`, `의`, `에서` 등은 **예시 목록일 뿐 전수 목록 아님**. 엔진은 자동 조사 변경을 하지 않는다. 토큰 직후 조사 결합이 의심되면 lint warning·수동 미리보기 확인을 요구한다. **의미가 바뀔 수 있는 문장 자동 고침 금지**.

**UNIT:** 기존 BDA 공통코드 그룹 `UNIT`을 참조. 숫자/시간/농도/온도 단위는 `unit_revision_id`와 승인된 표시형식·환산 규칙을 적용. 단위코드와 실제 표시 문자열을 분리하며 `μL`, `ng/mL`, `%` 등 기호를 신규 표식 구분자로 사용하지 않는다.

#### 7.4.4 입력 검증과 오류 코드

| 코드 | HTTP | 발생 조건 | UI 동작 |
|---|---:|---|---|
| `INVALID_FIELD_MARKER` | 422 | 닫힘 누락·미등록 포맷 | 해당 토큰 강조·수정 안내 |
| `UNKNOWN_FIELD_ALIAS` | 422 | 비등록 별칭 | 매핑항목 조회 Drawer |
| `AMBIGUOUS_FIELD_ALIAS` | 422 | 같은 별칭이 여러 의미로 해석 | 직접 ID 선택, 자동 첫 항목 금지 |
| `FIELD_NOT_AVAILABLE_IN_SCOPE` | 422/403 | 문서·역할·Project 컨텍스트 불일치 | 사용불가 사유 표시 |
| `FIELD_VALUE_UNSET` | 422 | 활성 필수 필드 미설정 | 원천 위치로 이동 |
| `RICH_TEXT_REF_FORBIDDEN` | 422 | Rich Text/다른 복합 슬롯을 참조 | 삽입·저장 차단 |
| `RICH_TEXT_LIMIT_EXCEEDED` | 422 | 입력 길이/토큰수 상한 초과 | 현재 카운트·허용 범위 표시 |
| `UNSUPPORTED_TEMPLATE_DIRECTIVE` | 422 | 활성 범위에 `{%if}` 또는 **MVP 시약·기기 표 2개 이외의** `{%repeat}` 존재; 허용 표도 컴파일되지 않은 레거시 표식 잔존 시 `COLLECTION_LEGACY_MARKER_REMAINS` | 공식 생성 차단·보류 상태 표시 |
| `RENDERED_MARKER_REMAINS` | 422 | generated DOCX/PDF에 원래 표식 잔존 | 생성 중단·검증 리포트 |
| `RICH_TEXT_FORMAT_UNSUPPORTED` | 422 | P1 외 서식/HTML | 허용 서식 목록 제시 |
| `DOCUMENT_REVISION_CONFLICT` | 409 | 문서 Draft row_revision 충돌 | 필드별 비교·재시도 |
| `PLAN_SNAPSHOT_NOT_APPROVED` | 409 | 미승인/타 Project 원천 | 승인 계획서 선택으로 복귀 |
| `REFERENCE_MANUFACTURER_NOT_ELIGIBLE` | 422 | ACTIVE SPONSOR+manufacturer_eligible 위반 | 대조약 제조사 재선택 |
| `CHANGE_REASON_REQUIRED` | 422 | 사유 매트릭스 해당 | 이유 입력 팝업 |

**입력 제한(잠정):** 복합 문안 20,000 Unicode code point, 참조 토큰 100개, 깊이 0단계(재귀 금지), 감사 검색 page_size 50/최대100, 동기 export 10,000행/30초, 비동기 export 100,000행 상한. 회사 QA 승인 후 값 조정 가능하며 재시험 필요.

### 7.5 관리·개발 권한과 데이터 수명주기

#### 7.5.1 역할 권한

| 역할(개념) | 과제/문서 데이터 | 코드·조직·마스터 | Word 매핑/템플릿 | Audit·버전 비교 | 승인·서명 |
|---|---|---|---|---|---|
| `DOCUMENT_AUTHOR` | 배정된 과제 Draft 생성·수정 | 조회·추가 요청 | 조회, 오류 요청 | 권한 있는 범위 조회 | 요청 가능 |
| `PROJECT_MANAGER` | 배정 과제/담당자/일정 관리 | 기존 마스터 선택 | 조회 | 과제별 조회 | 정책별 |
| `CODE_EDITOR` | 관계 있는 문서 조회 | 분석조건 코드 등록·개정·INACTIVE/미사용 삭제 | 없음(별도 권한) | 코드 이력 조회 | 없음 |
| `MASTER_ADMIN` | 마스터 등록·개정 | 기관/기기/시약/표준품 관리 | 없음 | 사용처 조회 | 없음 |
| **`SYSTEM_DEV_ADMIN` (개발자 겸 시스템 관리자)** | 문서 데이터는 필요한 최소 조회 | **Field Catalog/원천 어댑터·관리 설정(역할 부여 범위)** | **템플릿 업로드·재업로드·표식 스캔·자동확정 검증·수동 매핑 확정·테스트 컴파일·원본 다운로드·미사용 삭제·승인 요청을 한 메뉴에서 수행** | 감사·변경 이력 남김 | **업무 승인·QA 승인과는 별도 권한** |
| `TEMPLATE_ADMIN`/`MAPPING_ADMIN` (기존 호환 권한) | 문서의 매핑 출처만 조회 | 필드사전 관리 권한 | **SYSTEM_DEV_ADMIN의 메뉴 권한에 매핑; 별도 사용자 메뉴를 새로 만들지 않음** | 템플릿/매핑 이력 | 자기 승인 금지 |
| `QA_REVIEWER` | 승인 대상 검토 | QA 정책/증적 | 승인·변경 영향평가 | 필요 범위 조회/내보내기 | SOP에 따른 승인·검토 |
| `AUDIT_REVIEWER` | 제한적 읽기 | 없음 | 없음 | 검색·필터·승인된 내보내기 | 없음 |
| `SYSTEM_ADMIN` | 인프라 및 권한 | 계정·권한 | 운영 관리 | DB append-only 접근은 최소 권한 | 자기 승인·권한 상승 금지 |

실물 ROLE·MENU·AUTH 구조는 W00에서 기존 구현을 우선 확인하여 기능 권한만 추가한다. 현행 공통 로그인/메뉴/사용자/공통코드/공지 등을 임의 제거하지 않는다.

#### 7.5.2 사용 이력과 DELETE 구분

아래 업무 삭제 정책은 실사용·보존 대상 및 사용자 UI/API에 항상 적용한다. §2.8에서 승인된 최초 운영 배포 전 개발·시험 전용 과제/템플릿·매핑 데이터의 별도 DB 정리 작업은 예외이며, 운영·업무 사용 이력이나 감사 원장을 지워 삭제 제한을 우회할 수 없다.

| 엔터티 | ACTIVE에서 수정 | INACTIVE | 미사용 삭제 | 사용 후 삭제 |
|---|---|---|---|---|
| 분석 조건 코드 item/group | 새 revision+영향 안내·승인 | 가능 | 이력0이고 보존 의무 없으면 논리 삭제 | **불가(현재 참조0이어도)** |
| 필드/목차/Word binding | 새 template/mapping revision | 다음 신규 버전에서 제외 | 미승인·이력0일 때만 가능 | 기존 승인 manifest 보존·삭제 불가 |
| 조직/사용자/시약/표준품/기기 | 보존 정책에 따른 revision | 가능 | 참조·보존 의무 없을 때만 | 기존 과제/문서 참조 및 감사 보존, 물리 삭제 금지 |
| 공식 문서/서명/Audit | 새 document revision | SUPERSEDED/RETIRED | 정책 승인 시에만 폐기 절차 | 직접 덮어쓰기·삭제 금지 |

`INACTIVE`는 신규 선택에서만 제외하고 과거 값/문서/스냅샷은 계속 조회 가능하다. `DELETE` 감사 이벤트는 **실제 논리 삭제가 일어난 경우에만** 기록하고, 상태 비활성화는 `DEACTIVATE`로 따로 기록한다. 삭제 거부도 기록한다. UI 비활성 + API `409 CODE_IN_USE` + DB FK `ON DELETE RESTRICT` + 동일 트랜잭션 경쟁 잠금으로 강제한다. DELETED 키 재사용 금지.

#### 7.5.3 운영 역할·메뉴 권한 결정 (`BUSINESS_FIXED`)

- **`SYSTEM_DEV_ADMIN`: 문서 템플릿 등록 및 Word 필드 매핑을 수행하는 일차 담당자**. 동일 사용자가 개발과 시스템 관리를 맡아도 **기술 매핑 수행자** 역할만을 의미하며, 임상·GCLP 업무 문서 최종 승인/전자서명까지 자동 부여하지 않는다.
- **`DOCUMENT_AUTHOR/PROJECT_MANAGER`: 과제 기본정보와 계획서·보고서 입력/검증**. 사용자 본인의 Word 매핑 변경·템플릿 교체·전사 마스터 정본 수정은 불가. 마스터 검색·선택 Drawer와 [추가 요청] 기능을 제공.
- **`TEMPLATE_APPROVER/QA_REVIEWER`: 공식 템플릿 승인·변경관리·CSV 영향 검토**. 회사 SOP에서 분리 권한이 필요하다면 `SYSTEM_DEV_ADMIN`의 자기 승인 금지.
- **권한을 세분화하되 메뉴 수는 최소화**: `TEMPLATE_UPLOAD`, `TEMPLATE_SCAN`, `MAPPING_EDIT`, `MAPPING_CONFIRM`, `TEMPLATE_REPLACE`, `TEMPLATE_SOFT_DELETE`, `TEMPLATE_SOURCE_DOWNLOAD`, `TEMPLATE_COMPILE_TEST`, `TEMPLATE_APPROVE_REQUEST`, `TEMPLATE_APPROVE`. 기존 Role/Permission 테이블·메뉴 코드를 W00에서 재사용.
- **추가 메뉴 금지:** `문서 매핑 관리`를 반드시 별도 화면으로 이동하도록 설계하지 않는다. 기존 링크가 있다면 안전한 리다이렉트 또는 동일 상세 컴포넌트 공유로 기존 즐겨찾기·권한 기능과 호환.
- **감사:** 등록·해시/scan/자동 판정·수동 매핑·자동 전파·변경/삭제/삭제 거부·재업로드·원본 다운로드·컴파일·검증/승인 요청 모두 행위자/UTC/결과·사유·대상 revision과 연결한다.


### 7.6 자동저장·Audit Trail: 모순 없는 유일한 정책 정본

**이 절 외의 표에 자동저장 정책을 다시 정의하지 않는다. 모든 API/화면/CSV/RTM은 이 절을 참조한다.**

#### 7.6.1 운영 기본값 — `AUDITED_PERSISTED_DRAFT` (`ENGINEERING_BASELINE`)

- debounce 초깃값 2~3초(잠정). 서버 DB의 `bda_document_field_value` 또는 다른 **영속 Draft working 값**을 업데이트하는 순간 **동일 트랜잭션**으로 field delta Audit와 working row revision을 기록한다. 수정 중인 동일 필드를 묶어 한 트랜잭션에 기록 가능하며 *키스트로크마다 공식 문서 version을 만들 필요 없음*.
- `임시저장` 버튼은 명시적 체크포인트이며 working 데이터와 Audit를 저장한 뒤 `draft_checkpoint_revision`을 남긴다. `자동저장됨`은 서버 트랜잭션 성공 뒤에만 표시.
- Audit append 실패 시 Draft 갱신도 실패/롤백. 상태는 `변경사항 있음` → `저장 중` → `자동저장 완료` 또는 `저장 실패—재시도`/`수정 충돌`로 표시. 실패 상태에서 이탈하면 경고.
- 승인 문서, 템플릿, 감사 로그 등 불변 테이블로 직접 수정하지 않는다.
- Draft 동시 수정은 `If-Match`/`row_revision` 확인. 충돌은 **409 `DOCUMENT_REVISION_CONFLICT`**, 다른 사용자/시각/서버값/내값 비교 후 필드별 해결. last-write-wins 금지.

#### 7.6.2 대체 후보 — `NON_RECORD_RECOVERY_BUFFER` (`QA_HOLD`)

- 회복 버퍼는 공식/영속 Draft/승인 snapshot을 수정하지 않는 암호화·접근 제한 저장소의 별도 비공식 데이터다. `document_id`, `user_id`, `field_id`, `editor_state`, TTL, access log, 버전/소유자, 폐기 시점 기록.
- QA가 '규제 영향 전자기록이 아니다'라는 적용성/위험평가를 승인하고 변경관리 번호·CSV 영향·SOP·RTM과 운영 feature flag를 승인하기 전 **운영 OFF**. OFF 상태에서 정본 데이터를 조용히 버퍼로만 저장해 Audit 의무를 우회하면 안 된다.
- 승인 후에도 정본으로 `[임시저장]`/`[저장]`을 수행하는 순간 10.1과 같은 Audit/revision을 원자적으로 생성한다.
- 권장 TTL 초기 제안 7일, 명시 저장·사용자 퇴사·문서 승인·TTL 경과 때 폐기/잠금; 버퍼의 삭제가 공식 감사/승인 snapshot을 지우지 않는지 시험한다.

#### 7.6.3 기능 플래그 전환·정책 결정 증적

- `AUTO_SAVE_MODE` 기본 `AUDITED_PERSISTED_DRAFT`, 다른 값은 `QA_CHANGE_APPROVED=true` + `change_control_id` + `csv_impact_assessment_id` + 유효일 + 승인자/QA 전자 또는 문서승인증적 없으면 서버가 시작 시 **설정 오류 또는 안전모드**로 강제한다.
- 모드 변경은 `SYSTEM_ADMIN` 혼자 불가, QA·업무 결재자 승인 + 운영 변경배포 승인. 전환 시 기존 미저장 working 값/복구 버퍼의 소유자·최종 수정시각을 비교해 명시적 저장/폐기/보류 처리; 승인 이전 버퍼를 자동 공식 입력으로 승격하지 않음.
- `DECISION_REGISTER`에는 결정 ID, 이전·신규 정책, 결정자, 승인자·UTC, 업무/QA 서명 증거, 변경관리 번호, CSV 영향평가, 시행일, 회귀시험 ID, 롤백조건 기록. 없는 항목은 `TBD/QA_HOLD`로 표시하고 **승인했다고 간주하지 않는다**.

#### 7.6.4 사유 필수 매트릭스

| 상태/이력 | 이벤트 | 사유 | Audit operation |
|---|---|---|---|
| 신규 DRAFT, 제출·검토 이력 없음 | 일반 필드 최초 입력/수정 | 선택(회사 업무 SOP 우선) | INSERT/UPDATE |
| 한 번이라도 제출·검토 이력 있는 문서(반려되어 Draft 복귀 포함) | 필드 수정/삭제 | **필수** | UPDATE/DELETE |
| 모든 상태 | 프로젝트 Study No.·분석물질·기관·중요 담당자·일정 실제일 변경 | **필수** | UPDATE |
| 모든 상태 | 코드 개정·마스터 주요값·사용 중지·논리 삭제·바인딩 변경 | **필수** | UPDATE/DEACTIVATE/DELETE |
| 모든 상태 | 원천 계획서 재선택·resolved 재평가·충돌해소·매핑 원천 변경 | **필수** | IMPORT/UPDATE |
| 모든 상태 | 승인 요청/반려/철회/승인/무효화/서명 취소 | **필수** | STATE_CHANGE |
| 시스템 자동저장 | 제출 이전 일반 Draft field delta | 선택, 이벤트의 자동저장 원인 고정 | UPDATE |

사유 누락은 `422 CHANGE_REASON_REQUIRED`로 거부. 승인된 기록의 '수정'은 기존 승인본 UPDATE가 아니라 신규 document revision 생성이다.

### 7.7 계획서/보고서 별도 입력·승계·결과 파일 매핑

#### 7.7.1 3층 매핑 엔진 (서로 섞지 않음)

1. `PLAN_TO_REPORT`: 승인 MVP/SAP `field_definition_id`/snapshot → 해당 MVR/SAR 대상 필드. source version, mapping revision, 가져오기 시간·실행자·변경 reason까지 보존.
2. `SOURCE_TO_REPORT`: ZIP/XLSX/CSV/PDF/기기 원천값 → VERIFIED Dataset → 보고서 고유 결과 필드/표/첨부. 원본 hash, 시트·셀·배치/날짜·unit·단위환산·검증자 보존.
3. `REPORT_TO_WORD`: 보고서 Project/Study/직접 입력/승계/결과 데이터 → Word `section/block/binding/occurrence` 단위 출력. 공식 생성 전에 모든 활성 필수 항목/미해결 표식 검증.

서버 API와 UI에서는 각 필드에 `data_origin=PLAN_APPROVED|DIRECT|VERIFIED_DATASET|MASTER|PROJECT|DERIVED|NA`와 source snapshot hash를 표시한다. 사용자가 Field source를 바꾸면 과거 provenance 수정 금지, 새 revision/사유/Audit 저장.

#### 7.7.2 실제 샘플 기반 우선 매핑 사전

| 원천 → 대상 | 원천 데이터 | 대상 표시/필드 | 기본 처리 |
|---|---|---|---|
| MVP→MVR | Method Validation Study No. | MVR 표지/확인서 Study No. | 승인 시점 동일값 |
| MVP→MVR | 분석물질·종·매질·기관·담당자 | MVR 표지·개요·분석 관련자 | 승인 시점 값. 역할 차이 검토 |
| MVP→MVR | 분석 목적·분석방법 | MVR 계획/방법 설명 | Rich Text resolved 승계(원문 재평가 기본 금지) |
| MVP→MVR | 계획 일정·검량/QC 분석 조건 | MVR 계획 대비 실적 | 예정일/실제일 분리 + 결과 데이터 검증 |
| MVR 직접 | Interim/Final, 분석 이력·실험 진행·결과·결론 | `MVR` 고유 필드 | 별도 입력/검증/Audit |
| MVR 결과파일 | Validation Result_QC/Quan/Figure, COA/PDF | QC/검량/안정성 Figure/Table | VERIFIED 원천만 공식 출력 |
| SAP→SAR | Sample Analytical Study No., Clinical Study No. | SAR 표지·시험번호 | 승인값 승계 |
| SAP→SAR | 의뢰사·시험약/대조약·제조사·검체분석기관 | SAR 기관/시험 개요 | 승인 시점 데이터 |
| SAP→SAR | 검체분석 계획·분석 일정 | SAR 계획 대비 실적/기록 | 실적 입력 별도 |
| SAR 직접 | 실험 종료일·검체분석 결과/결론/일탈 | SAR 고유 필드 | 별도 입력 |
| SAR 결과파일 | Quan_QC/Result_QC/농도표/ISR/Figure | 검체농도·QC·ISR·Figure/Table | VERIFIED 원천만 |

**샘플과 실제 업무 구분:** MVR 문서 이력의 `Interim_V1/V2` 등은 공식 문서 버전 이벤트와 실제 분석기간 이벤트를 소스로 파생할 수 있지만 이력과 일정이 모순되면 자동으로 어느 한쪽을 정답으로 선택하지 않는다. MVP 예정일 `2026/11/13`과 MVR의 실험기간 값이 달라 확인이 필요한 샘플 사례가 있다.

#### 7.7.3 가져오기 화면·충돌 정책

- 보고서 등록 Modal의 `[승인 계획서 선택]`: 동일 Project/Study·같은 문서계열·`DOCUMENT_APPROVED`(또는 QA 검증 `LEGACY_APPROVED_VERIFIED`)만 표시.
- 편집 화면의 `[항목 가져오기]` 비교 Modal/Drawer: `항목명 / 승인 계획서 값 / 보고서 현재값 / 최신 Project 값 / 가져오기 방법 / 상태` 비교. 필드별 `가져오기`, `기존 보고서값 유지`, `이번 항목 제외`, `차이 보기` 선택.
- 기본은 **계획서 승인 당시 resolved snapshot 복사**, 결과값·보고서 직접 입력값은 건드리지 않는다.
- `[원문 재평가]`는 메뉴 깊숙이 숨기지 않되 경고·변경 사유·영향 필드 목록 확인 후 **Draft에서만** 수행. 기존 plan snapshot은 불변.
- 매핑 불명 또는 필수 UNSET 시 요청 기능(`REQUESTED→IN_PROGRESS→RESOLVED/REJECTED→CLOSED`)으로 연결. 관리자가 답한 뒤 사용자 필드에서 **다시 선택·확인**해야 요청이 RESOLVED다.
- 보고서의 현재 field revision 충돌 시 원자적 적용을 취소하고 UI 비교 패널을 제시. 일부 적용 성공/일부 실패가 몰래 남지 않도록 transaction boundary 지정.

#### 7.7.4 원천파일 등록·데이터 검증 순서

`RAW_UPLOADED` → `STAGED` → `DATA_MAPPED` → `VERIFIED` → `APPROVED_FOR_USE`. `Study No.`, analyte, 검체 매질, 채혈/분석 기간, 단위, Lot/COA, 계산식과 결과 값이 해당 문서와 일치하는지 확인한다. 이전 과제번호(`DDS25-558...`)가 들어 있는 XLS는 **현재 MV·SA 시험의 자동 원천으로 선택 금지**.

Excel 셀에 `!!!분석담당자이름!!!` 등이 남아 있으면 값이 아닌 unresolved marker로 분류. 스캔 PDF의 실험값을 검증 없이 자동 추출해 공식 수치에 넣지 않는다. `Figure/Table/첨부`는 제목/그림/해시/출처·revision을 등록하지만 P1에서 자동 반복 Word 출력은 보류.

### 7.8 BDA 도입 이전 승인 계획서의 검증 이관

`LEGACY_APPROVED_VERIFIED` 기능은 **QA 사전 정책승인 전 운영에서 비활성**한다. 필요한 항목과 비교 UI는 구현 가능하나, 승인 증거가 없으면 'Final' 문구만으로 사용하지 않는다.

1. **원본 등록**: DOCX/PDF immutable 업로드, SHA-256, 과제/문서 유형/번호, 원본 등록자·UTC, 승인 증빙 별도 첨부, 출처.
2. **추출**: Word 문단·표·헤더/푸터의 필드값을 후보로 만들고 어떤 문단/표/셀인지 `source_location` 저장. 서식 있는 문장은 굵게/기울임/밑줄/위·아래첨자/줄바꿈 구조로 추출해 Rich Text snapshot 후보로 보존한다.
3. **필드 대조**: QA/업무 담당자가 원본 Word과 후보 snapshot을 side-by-side 비교. 기본문구/값/단위·서식/날짜/문서 revision 차이를 기록. 미확인 `!!!`·서식 훼손·해석 불가의 값은 `UNSET`/`UNVERIFIED`이며 임의 보완 금지.
4. **승인 증빙**: 원문에 있는 빈 서명란만으로 승인 판정하지 않는다. 실제 승인자·서명자/역할/일시·서명된 공식본 또는 확인 가능한 승인기록을 연결.
5. **QA 검증**: 원본 DOCX hash, 승인 증빙 hash, 필드별 대조 결과, Rich Text diff, 검증자/서명·UTC, `verification_record_hash`, `snapshot_hash` 저장. 실패는 `NEEDS_CORRECTION`/`REJECTED`.
6. **운영 승계**: QA 정책·개별 등록 승인 후 `LEGACY_APPROVED_VERIFIED` 상태에서 검증된 필드만 보고서로 가져오기. 원본 없는 AST를 *최신 Project 값으로 임의 구성하지 않는다*.
7. 이후 재추출/추가 검증은 원래 snapshot 수정이 아니라 새 검증 revision·차이표·사유·Audit로 처리.

### 7.9 버전 변경 대비표 및 필드별 감사 조회

#### 7.9.1 버전별 변경 대비표

**대상:** MVP v1↔MVP v2, MVR v1↔MVR v2, SAP v1↔SAP v2, SAR v1↔SAR v2 같은 **동일 문서의 서로 다른 버전**. MVP↔MVR은 '계획 대비 실적' 비교이며 버전 diff로 취급하지 않는다.

- 사용자 상단 `[버전 비교]` → 승인/체크포인트 버전 선택 → `section_key/block_key/field_definition_id/occurrence` 의미키 기준 비교(Word 표시번호/페이지 번호 사용 금지).
- 비교 범위: 프로젝트 공통값, 기관·사용자, 문서별 값, Rich Text 원문/치환/서식, Figure/Table/첨부의 신규·변경·삭제, 단위·서식·조건·출처, 문서번호/템플릿 버전.
- 변화 유형: `ADDED`, `MODIFIED`, `REMOVED`, `UNCHANGED`, `FORMAT_ONLY`, `SOURCE_CHANGED`, `NOT_COMPARABLE`, `FIELD_DIFF_UNAVAILABLE`. 승인본 snapshot이 없으면 값을 만들어내지 않는다.
- 결과: 목차별 변경 건수, 변경 전/후, 변경자/사유/시각(연결 Audit), Word 위치 링크. CSV/XLSX/PDF 다운로드 시 권한·개인정보·hash·사용자·다운로드로그 기록.
- 승인 원천 비교는 **당시 고정 snapshot**을 사용. 외부 Project 수정으로 과거 diff 결과가 바뀌지 않아야 한다.

#### 7.9.2 필드별 Audit Trail

| 검색 기준 | 주요 검색/출력 |
|---|---|
| Project | Project ID, MV/SA 유형, Study No. |
| 문서 | MVP/MVR/SAP/SAR, 문서번호, 버전, 기간 |
| 목차/블록/필드 | `section_key`, `block_key`, `field_definition_id`, 한글명/표시 ID |
| 행위자/이벤트 | 사용자 ID/표시명, INSERT/UPDATE/DELETE/DEACTIVATE/APPROVE/IMPORT 등 |
| 날짜/사유 | UTC/로컬표시, 사유 여부/키워드, 상태 |

출력 컬럼: `event_id`, `server_utc`, `actor_id`, project/document/version, section/block/field, operation, old_value, new_value, reason, row_revision, request_id/correlation_id, provenance. **old/new의 개인정보는 권한별 마스킹**. 조회/다운로드 자체도 별도 접근 로그/감사 이벤트를 남긴다. 대량 내보내기는 서버 job·권한·임시파일 TTL·CSV formula injection 방어 필수.

#### 7.9.3 감사 불변·변조 탐지 검증

- 일반 DB 계정으로 Audit 테이블 UPDATE/DELETE/TRUNCATE 시도 시 실패. 관리 계정 접근/백업 복구도 별도 통제/로그/일관성 검사.
- 이벤트 해시 체인(이전 event hash 포함), 외부 체크포인트, 이중화/DR 복구 후 누락·변조 탐지. 실패 시 공식 레코드 생성·갱신 차단.
- 21 CFR Part 11 적용성은 해당 전자기록의 FDA 규제상 역할과 실제 사용환경에 따라 QA/RA에서 평가. `IQ/OQ/PQ` 등 문서 명칭 자체가 Part 11에 의해 일률 지정된 것으로 기술하지 않는다.

### 7.10 REST API 계약 (제안 경로, W00 후 실제 라우트로 조정)

| API | method | 입력·권한/검증 | 핵심 응답/오류 |
|---|---|---|---|
| `/api/bda/projects` | GET/POST | 조건 검색/프로젝트 MV/SA, 기관·코드 revision, role | duplicate Study No. 409, role mismatch 422 |
| `/api/bda/projects/{id}` | GET/PATCH | Project main, `If-Match`, reason | 409 `PROJECT_REVISION_CONFLICT` |
| `/api/bda/projects/{id}/personnel` | GET/POST/PUT | role_code, user_id, 기간/담당구분 | 422 INACTIVE_USER |
| `/api/bda/projects/{id}/schedule` | GET/PUT | event_type, planned_date, actual_date, revision | 422 DATE_INCONSISTENT |
| `/api/bda/organizations?type=...&eligible=...` | GET | ACTIVE role-filter; tenant/권한 검증 | 제조사 필터 조건 |
| `/api/bda/analysis-codes/{group}/items` | GET/POST/PUT | CODE_EDITOR, revision, 사용 이력 | 409 CODE_IN_USE |
| `/api/bda/templates` | GET/POST | DOCX hash, template type, form code | 422 INVALID_DOCX |
| `/api/bda/templates/{id}/scan` | POST | Word run/parts, 실제 comment registry, markers | deferred_count, unmapped_count |
| `/api/bda/templates/{id}/sections` | GET | 목차+scope+mapping states | TOC_ONLY 표시 |
| `/api/bda/templates/{id}/occurrences` | GET | page/section/block/table/paragraph | Word 위치/marker 리스트 |
| `/api/bda/templates/{id}/bindings` | PUT | binding_key, stable field ID, catalog rev, reason | 422 AMBIGUOUS_ALIAS |
| `/api/bda/templates/{id}/compile` | POST | 활성 마커 검증, deferred guard | 422 UNSUPPORTED_TEMPLATE_DIRECTIVE |
| `/api/bda/documents` | GET/POST | project_id, document_type, eligible document | 422 DOC_TYPE_PROJECT_MISMATCH |
| `/api/bda/documents/{id}/fields/{fieldId}` | GET/PUT | AST, value_state, `If-Match`, reason | 409 DOCUMENT_REVISION_CONFLICT |
| `/api/bda/documents/{id}/autosave` | PUT | 공식 Draft working delta+Audit, version | 409 revision conflict; 실패 시 rollback |
| `/api/bda/documents/{id}/checkpoint` | POST | 임시저장 revision/Audit | checkpoint_id |
| `/api/bda/documents/{id}/plan-candidates` | GET | 같은 Project 승인 source 후보 | approval state/version/hash |
| `/api/bda/documents/{id}/import-preview` | POST | source_version_id, map_rev | conflicts/changes; 저장 NO |
| `/api/bda/documents/{id}/import-commit` | POST | 선택 필드/If-Match/reason | `import_application_id`, new row revision |
| `/api/bda/documents/{id}/validate` | POST | required, source, marker/deferred, unit | 항목별 error code+breadcrumb |
| `/api/bda/documents/{id}/preview` | POST/GET | 승인된 mapping/권한/revision 및 발행 적격성 | generated preview hash |
| `/api/bda/documents/{id}/versions/compare` | GET/POST | from/to version_id, same document | diff summary/CSV link |
| `/api/bda/audit-events` | GET | project/doc/section/field/event/date/user | paginated, permission-filtered |
| `/api/bda/audit-export` | POST/GET | 기간/필터/다운로드 권한, job | export job/hash/expiry |
| `/api/bda/legacy-plan-imports` | POST/GET | QA HOLD, 원본/승인증빙 hash | verification state |
| `/api/bda/requests` | POST/GET/PATCH | CODE/MASTER/MAPPING 요청/담당자/상태 | audit correlation |

**공통 API 응답**: `code`, `message_ko`, `field_id`, `section_key`, `block_key`, `binding_key`, `word_location`, `correlation_id`, `remediation_action`, `current_revision`를 필요시 제공. 보안상 타 프로젝트 정보나 미권한 old/new는 노출하지 않는다. `If-Match`의 실패는 409이고, 422는 입력 의미 검증 실패와 **정확한 도메인 에러코드**를 사용한다.

#### 7.10.1 대표 API DTO 예시(개념)

```json
{
  "projectType": "MV",
  "templateVersionId": 5001,
  "studyNo": "DDS26-482_TAM_FV",
  "speciesCodeRevisionId": 1001,
  "matrixCodeRevisionId": 2001,
  "analyteName": "Tamsulosin",
  "testFacilityOrgId": 3001,
  "sponsorOrgId": null,
  "referenceDrugManufacturerOrgId": null,
  "personnel": [
    {"roleCode":"ANALYSIS_DIRECTOR","userId":4001},
    {"roleCode":"ANALYST","userId":4002}
  ],
  "schedule": [
    {"eventType":"ANALYSIS_START","plannedDate":"2026-07-28"},
    {"eventType":"EXPERIMENT_START","plannedDate":"2026-07-28"},
    {"eventType":"EXPERIMENT_END","plannedDate":"2026-11-13"},
    {"eventType":"ANALYSIS_END","plannedDate":"2026-11-20"}
  ]
}
```

> 수치형 ID 및 날짜는 **참고 샘플/가상 ID**이고 실제 검증된 운영 계정·조직·Code revision을 의미하지 않는다. SAP/SA 등록 DTO는 추가로 시험약·대조약 제품명, 의뢰사/제조사 ID, 임상시험번호를 사용한다.

#### 7.10.2 P1 시약·기기 사용 목록 / Word 표 컬렉션 API

| API (W00 후 실제 라우트 조정) | method | 권한·기능 | 오류/응답 |
|---|---|---|---|
| `/api/bda/master/reagents` / `/api/bda/master/equipment` | GET/POST/PATCH | `물질-시약-기기 관리` 마스터 검색·등록·이력 (쓰기: `MASTER_ADMIN`) | ACTIVE 필터, `revision`, 사용처 수 |
| `/api/bda/projects/{projectId}/reagent-usages` | GET/POST/PATCH | 해당 MV Project의 시약 사용행 조회·추가·변경·제외·정렬 | `study_reagent_use_id`, `display_order`, resolved 4셀, 409 충돌 |
| `/api/bda/projects/{projectId}/equipment-usages` | GET/POST/PATCH | 해당 MV Project의 기기 사용행 조회·추가·변경·제외·정렬 | `study_equipment_use_id`, resolved 4셀, 409 충돌 |
| `/api/bda/templates/{templateId}/collection-bindings` | GET/PUT | 관리자만 두 block의 source/4열/앵커·해시 매핑 | 허용된 두 block 이외 422 |
| `/api/bda/documents/{documentId}/collection-preview` | POST | Draft 기준 컬렉션 snapshot N행·Word 대상 표 미리보기 | `row_count`, `row_checks`, `word_location`, 오류 목록 |
| `/api/bda/documents/{documentId}/collection-diff` | GET | 동일 문서의 두 버전 사용행/순서/셀 차이 | 추가/제외/이동/수정 diff |

**PATCH 요청 필수**: `If-Match` 또는 `row_revision`, `reason`(사유 매트릭스 해당 시), `correlation_id`. `collection-preview`는 서버에서 실제 `project_id`, `study_id`, `document_type=MVP`를 검증하고 검증된 템플릿 바인딩만 사용한다. **클라이언트가 임의 SQL/테이블 경로나 타 과제 사용행을 직접 지정할 수 없다.**

#### 7.10.3 단일 관리자 템플릿 관리 + 출력 API (개념 경로)

| API | 행위 | 권한 | 출력/예외 |
|---|---|---|---|
| `POST /api/bda/templates/uploads` | 신규 원본 DOCX 등록/해시·기초 스캔 작업 생성 | `SYSTEM_DEV_ADMIN` | `templateVersionId`, `scanJobId`, `scanSummary` |
| `GET /api/bda/templates/{versionId}/source` | **원본 DOCX 다운로드** | 업로더/승인된 관리자 권한 | 원본 SHA-256 일치·다운로드 감사 |
| `GET /api/bda/templates/{versionId}/preview` | **원본 Word 렌더/목차·표식 overlay** | 템플릿 조회 권한 | 페이지·OOXML anchor·상태·error |
| `POST /api/bda/templates/{versionId}/scan` | 전체 부위 재진단·자동 매핑 판정 | `SYSTEM_DEV_ADMIN` | `autoConfirmed`, `reviewRequired`, `unmapped`, `deferred`, `failed`, `scanVersion` |
| `GET /api/bda/templates/{versionId}/mapping-items` | **전체/확정/미확정 상태별 발생 위치 조회** | 관리자 | `status, section, page, part, candidate, reason`, paging |
| `GET /api/bda/field-catalog/options` | 한글명/물리 별칭/안정 ID 검색 | 관리자 | `source_adapter`, 타입, UNIT, scope, active, revision |
| `PUT /api/bda/templates/{versionId}/occurrences/{occurrenceId}/binding` | 관리자 수동 연결·확정 | `SYSTEM_DEV_ADMIN` | `If-Match`, `mappingStatus=CONFIRMED`, `auditEventId` |
| `POST /api/bda/templates/{versionId}/bindings/propagate-preview` | 동일 의미 발생 위치 자동 전파 **미리보기만** | 관리자 | `candidateOccurrences`, `excludedReasons` |
| `POST /api/bda/templates/{versionId}/bindings/propagate-commit` | 선택된 위치에 원자적 적용 | 관리자 | `If-Match`, affected_count, audit |
| `POST /api/bda/templates/{versionId}/replace` | **수정 DOCX 재업로드·새 버전 생성·차이 비교** | `SYSTEM_DEV_ADMIN` | `newVersionId`, `diff`, revalidation_required |
| `DELETE /api/bda/templates/{versionId}` | 사용 이력0·보존 의무 없음 **논리 삭제** | `SYSTEM_DEV_ADMIN` | `409 TEMPLATE_IN_USE`, usage_summary |
| `POST /api/bda/templates/{versionId}/deactivate` | 사용된 템플릿 신규 사용 중지 | 관리자 | `INACTIVE/RETIRED` + audit |
| `POST /api/bda/templates/{versionId}/render-preview` | 매핑 치환·고정문구 검증 미리보기(동일 렌더러) | 관리자 | validation report, generated preview(공식 발행 아님) |
| `POST /api/bda/templates/{versionId}/submit-approval` | 원본/manifest/검증 결과 승인 요청 | `SYSTEM_DEV_ADMIN` | approval request ID, HOLD reason |
| `POST /api/bda/templates/{versionId}/approve` | **업무/QA 공식 승인** | 분리된 승인 권한 | 승인 hash+증빙 필수, 자기 승인 금지(해당 SOP) |
| `POST /api/bda/documents/{documentId}/render-preview` | **과제값 치환 + 고정 문구 보존 Word 미리보기** | `DOCUMENT_AUTHOR` | 문서/오류 상태·출력위치·검증결과 |
| `GET /api/bda/documents/{documentId}/download` | 검증된 **생성본 DOCX 다운로드** | 문서 읽기/발행 권한 | 전체 승인/QA·발행 적격성 확인, file hash, audit |

**공통 처리**: 서버 필드 단위 권한·Project 소유 검증, 오류 코드+한글 메시지+`word_location`+`remediation_action`, 다운로드 감사, 저장/감사 원자성. 지연 작업은 완료 전 성공을 표시하지 않는다. 동기 API/비동기 job 설계와 실제 URL은 W00에서 기존 라우팅 및 Spring Boot/MyBatis 구현을 확인한 후 확정한다.

**전용 오류 예시**: `422 TEMPLATE_FIELD_NOT_IN_CATALOG`, `422 TEMPLATE_MAPPING_REVIEW_REQUIRED`, `422 TEMPLATE_SOURCE_ADAPTER_UNVERIFIED`, `422 TEMPLATE_UNSUPPORTED_DIRECTIVE`, `409 TEMPLATE_IN_USE`, `409 TEMPLATE_MAPPING_VERSION_CONFLICT`, `422 TEMPLATE_UPLOAD_INVALID`, `403 TEMPLATE_ADMIN_PERMISSION_REQUIRED`, `422 DOCUMENT_REQUIRED_VALUE_UNSET`, `422 DOCUMENT_OUTPUT_HAS_UNRESOLVED_MARKER`.

### 7.11 UX·성능 시험 설계 (수치 제안, 정식 승인 전 PASS 불가)

#### 7.11.1 UAT 정량 목표의 분모/계측 정의

| 지표 | 제안 목표 | 측정 정의 |
|---|---|---|
| 작성 중 관리자 메뉴 이동 | **0회** | `document editor` 외 관리 route 전환 수; 모달/Drawer는 예외 허용 |
| 목록→기존 문서 편집 route 전환 | **1회** | 목록에서 과제 열기 1회, 별도 Workspace 상세 경유 0회 |
| 편집 중 새 브라우저 탭/관리 route/강제 단계 전환 | **0회** | 실제 창/탭 생성 및 편집 route 이탈, 강제 Stepper 전환 계측; 내부 탭·목차·Modal/Drawer는 별도 |
| 보고서 등록 및 승계 핵심 조작 | **6회 이하 (잠정)** | 등록 Modal 내 선택/생성/가져오기 열기/선택 적용의 대표 과업에서 클릭/탭 조작 측정, 필드별 선택은 별도 계측 |
| 일반 필드 입력→서버 저장 | **3회 이하 조작** | 키 입력 개수 제외, focus/input/save UI 클릭/탭 활성 액션 수. 자동저장 실측 별도 |
| UAT 대상 | **5명 이상, 3개 대표 과업** | 새 사용자(또는 기존 경험 없는 업무자), MVP 작성·MVR 가져오기·오류 해결 등의 과업 |
| UAT 성공률 | **90% 이상** | `(성공한 과업 시도 수)/(실제 수행 과업 시도 수)`; 5명×3과업=15회라면 최소 **14/15=93.3%**. 통계적 신뢰구간 주장 금지 |
| 도움 요청 | **0건** | 사전에 정한 독립 도움 요청 사건, 시스템 오류에 따른 QA 지원과 구분 |
| Drawer 복귀 상태 | **100%** | 선택 Project/문서/목차/스크롤/커서/미저장값 유지한 테스트 케이스 비율 |
| 접근성 | **키보드만으로 핵심 작업 가능** | 문서 탭/목차/모달/비교패널/오류 메시지/포커스 복귀 시험 |

**G5 정식 UAT의 진입조건:** 분석사업실·QA가 `UX_ACCEPTANCE_TARGETS`의 **승인된 revision**, 평가시나리오·분모·관찰양식·대상자·환경을 등록해야 **정식 UAT 수행 가능**. 미승인은 시연/예비시험만 가능. 시험 후 목표 변경 시 영향평가와 해당 테스트 재수행.

#### 7.11.2 NFR 잠정 성능·규모

| 항목 | 잠정 목표 | 시험 데이터/부하/기록 |
|---|---|---|
| MVR 섹션 Word 미리보기 | p95 ≤5초 | 80쪽, 표 66개, 동시2명, cold/warm 캐시 분리 |
| MVR 두 버전 비교 | p95 ≤10초 | 두 버전 80쪽/표 66개/표·필드·서식 변경 사례 |
| Audit 검색 첫 페이지 | p95 ≤3초 | 감사 이벤트 100,000건, 동시2명, permission+date+field 인덱스 |
| 동기 audit export | 10,000행/30초 이내 | 동시2명, 필터·마스킹·CSV injection 방어 |
| 대량 export 작업 | 최대100,000행(제안) | 비동기 서버 작업, TTL, 취소, 쿼터, 파일 해시 |
| 복합 입력 문안 | 최대20,000자·100 FIELD_REF | Unicode codepoint 길이, 정상/경계/초과 테스트 |

**p95 시험법:** 동일 시나리오당 **최소 100건의 성공/실패 요청을 수집**하고 응답시간 오름차순 정렬 후 `ceil(0.95*N)`번째 nearest-rank 값을 p95로 정의한다. 오류/타임아웃은 별도로 건수·원인 보고하고 성공 요청만 골라 개선 성능인 것처럼 제외하지 않는다. 동시 사용자는 최소 2명(제안), 대상 HW·JDK·Spring/DB·스토리지·네트워크·도구·cold/warm 캐시·테스트시간대를 `BDA_LIMIT_POLICY_REV`에 기록한다. 추후 QA 승인 시 더 엄격/완화할 수 있으며 명세의 제안값만으로 정식 PASS 선언 불가.

### 7.12 CSV·전자기록·서명·규제 영향평가

- 회사 SOP·GCLP 실사용 범위에 맞춰 `URS`(요구사항), `FS/DS`(기능·설계), 위험평가, `RTM`(요구사항-시험 연결), `IQ/OQ/PQ` 또는 승인된 적격성/UAT 전략, `VSR`(편차·최종 검증 결론)을 작성. 문서 이름 전부가 Part 11 조항에 직접 적힌 의무라고 주장하지 않는다.
- Audit Trail의 actor·UTC·before/after·reason·event/result·record revision 필수. 전자서명(해당 시)은 signer identity/서명 의미/서명 일시/기록 hash/취소·재서명 정책 연결. **서명란에 표시된 이름/문서 스캔 이미지 ≠ 시스템 전자서명**.
- 문서 template / mapping / CODE / USER / PROJECT / STUDY / REPORT_IMPORT / DOC_VERSION / AUDIT_REVIEW / EXPORT / LEGACY_VERIFICATION 등의 권한·승인·변경관리 범위를 위험도 기반 시험.
- 운영 최종 발행은 `REGULATORY_APPLICABILITY_ASSESSMENT`와 QA 승인 SOP·CSV 문서/보존정책/환경·시험증적을 충족한 뒤 활성화한다. 미완료면 `QA_HOLD`. 개발 검증은 격리 환경에서 실제 업무와 동일한 경로로 수행하며 운영 공식 발행 권한을 부여하지 않는다.



## 8. DB/API 보완 및 화면 계약
기존 상세 API는 경로 후보이며 W00에서 현행 라우트에 통합한다. §1~6 및 §7의 통합 계약을 적용한다. §7.10과 아래 경로는 동일 기능의 후보이며 W00에서 하나의 canonical API와 필요한 호환 라우트만 확정한다. 중복 엔드포인트·서비스 신규 개발 금지. 별도 문서 매핑 메뉴는 템플릿 상세 탭으로 통합한다. 사용자 화면에는 개발 게이트·내부 확정 버튼·공통 설명 제거. 메뉴명 우측 도움말 아이콘. 과제 목록에서 등록 Modal/Drawer: MV/SA 및 계획서/보고서 선택, 계획서는 매핑 승인 템플릿 선택 후 기본정보 저장(Project/Study/Draft/감사 원자적 생성), 보고서는 승인 계획서 선택 후 해당 Project에 생성. 기본정보와 목차별 입력은 동일 편집 화면, 저장/다음/미리보기/다운로드. 공통값 수정은 같은 Draft의 동일 업무 필드 위치에 반영하며 승인본·다른 문서에는 자동 전파하지 않는다. §7.3의 통합 편집·문서 탭·2영역·미리보기 Drawer·관리자 4탭을 적용한다. 관리자 확인 요청은 팝업으로 처리. 미저장 이탈 확인, 오류 필드 포커스, 이전 위치 복원. 사용자 ID 대신 성명, 한글명과 실제 컬럼 ID 병기.
| API 후보 | 계약 |
|---|---|
| POST /api/bda/templates/{id}/scan | 원본 hash 및 occurrence/placeholder inventory, idempotent |
| PATCH /api/bda/templates/{id}/bindings/{bindingId} | field ID, relation/selector, row_revision; 409 충돌, 422 미검증 |
| PATCH /api/bda/templates/{id}/findings/{id} | 분류·사유·근거·revision, 감사 |
| POST /api/bda/templates/{id}/compile | immutable manifest, unique SDT, hash, readiness |
| PUT /api/bda/studies/{id}/analysis-method | typed method DTO, revision, transaction audit |
| PUT /api/bda/studies/{id}/calibration-levels | ordered decimal list, revision, audit |
| PUT /api/bda/studies/{id}/qc-levels | typed QC list, revision, audit |
| PUT /api/bda/studies/{id}/material-usages | role/material/lot/confirmed values, revision, audit |
| POST /api/bda/documents/{id}/preflight | unresolved list, scope, snapshot revision, no side effect |
| POST /api/bda/documents/{id}/render | 공식 발행만, server-side preflight/승인/QA gate, output hash |
모든 API는 project scope/RBAC/CSRF 검증, allowlist, prepared statements, optimistic locking, 감사 실패 시 rollback. 승인 snapshot과 렌더 입력 동일 revision 검증. 파일 저장은 staging 후 원자적 publish/outbox 및 실패 복구. 업무 UI/API 삭제는 한번이라도 사용된 코드·매핑·마스터·템플릿이면 금지, 미사용 처리만 가능; 미사용·미승인 데이터만 삭제, 과거 사용 이력 제거로 삭제 우회 금지. 최초 운영 배포 전 개발·시험 DB의 별도 관리자 정리 작업만 §2.8 예외 적용. 코드 승인 완료 후 수정은 새 revision으로 허용하고 기존 승인 기록 고정.

## 9. 전체 목차
| 안정 section_key 예시 | 문서 목차 표시명 | 최초 상태(권장) | P1 처리 |
|---|---|---|---|
| `MVP.SEC.SIGNATURE` | 1. 서명 | `PARTIAL / REVIEW_REQUIRED` | 기관/역할/서명자 문맥 확인 후 고정 2블록 우선 |
| `MVP.SEC.OVERVIEW` | 2. 개요 | `PARTIAL` | 서술적인 제목/목적/담당자/일정 매핑 |
| `MVP.SEC.OVERVIEW.TITLE` | 2.1 서술적인 제목 | `MAPPED_CANDIDATE` | 종·매질·Analyte 변환 |
| `MVP.SEC.OVERVIEW.OBJECTIVE` | 2.2 밸리데이션 목적 | `REVIEW_REQUIRED` | 직접 표식 및 고정 문안 검증 |
| `MVP.SEC.OVERVIEW.PERSONNEL` | 2.3 분석 관련자 | `REVIEW_REQUIRED` | 역할별 2행 확인 |
| `MVP.SEC.OVERVIEW.SCHEDULE` | 2.4 분석 일정 | `REVIEW_REQUIRED` | 일정 이벤트별 4행 |
| `MVP.SEC.TOC` | 3. 목차 | `TOC_ONLY` | 목차 구조/필드 업데이트 검증 |
| `MVP.SEC.METHOD_SUMMARY` | 4. 분석법밸리데이션 분석방법 | `REVIEW_REQUIRED` | 요약표 9개 항목 및 단위 구현 |
| `MVP.SEC.MATERIALS` | 5. 분석재료 | `PARTIAL` | 마스터 연결 |
| `MVP.SEC.MATERIALS.STANDARD` | 5.1 표준품 | `REVIEW_REQUIRED` | 표준품 및 내부표준품 정규화 모델 구현 |
| `MVP.SEC.REAGENTS` | 5.2 시약 | `SUPPORTED_COLLECTION_TABLE` | 과제 선택된 시약 N행 (4열) |
| `MVP.SEC.BIOLOGICAL` | 5.3 생체시료 | `TOC_ONLY` | 내용/조건/반복 미확정. 목록에만 표시 |
| `MVP.SEC.EQUIPMENT` | 6. 기기 | `SUPPORTED_COLLECTION_TABLE` | 과제 선택된 기기 N행 (4열) |
| `MVP.SEC.ANALYSIS_METHOD` | 7. 분석방법 | `TOC_ONLY` | 후속 범위, 현재 본문 고정 텍스트 보존 |
| `MVP.SEC.ANALYSIS_METHOD.REAGENT_PREP` | 7.1 시약조제 | `TOC_ONLY` | 후속 |
| `MVP.SEC.ANALYSIS_METHOD.STOCK_WORKING` | 7.2 표준원액 및 표준용액 조제 | `TOC_ONLY` | 후속 |
| `MVP.SEC.ANALYSIS_METHOD.CAL_QC` | 7.3 검량표준시료 및 품질관리시료 | `TOC_ONLY` | 후속 |
| `MVP.SEC.ANALYSIS_METHOD.STABILITY` | 7.4 표준원액 및 표준용액 안정성 평가시료 | `TOC_ONLY` | 후속 |
| `MVP.SEC.ANALYSIS_METHOD.CHROM` | 7.5 크로마토그래피 조건 | `TOC_ONLY` | 후속 |
| `MVP.SEC.ANALYSIS_METHOD.DATA_SYS` | 7.6 데이터 처리 및 컴퓨터 시스템 | `TOC_ONLY` | 후속 |
| `MVP.SEC.RECORDS` | 8. 기록 | `TOC_ONLY` | 후속 |
| `MVP.SEC.CRITERIA` | 9. 적합기준 | `TOC_ONLY` | 9.1~9.16 하위 등록 |
| `MVP.SEC.CHANGES` | 10. 분석계획서의 변경 및 일탈 | `TOC_ONLY` | 후속 |
| `MVP.SEC.REFERENCES` | 11. References | `TOC_ONLY` | 후속 |
| `MVP.SEC.ATTACHMENTS` | 12. 첨부자료 | `TOC_ONLY` | `Attachment 1. Reference` 하위 등록, 후속 |

**9. 적합기준 하위 목차(16개):**

| 목차 | 항목명 | 현재 상태 |
|---|---|---|
| 9.1 | 선택성 (Selectivity) | `TOC_ONLY` |
| 9.2 | 감도 (Sensitivity) | `TOC_ONLY` |
| 9.3 | 직선성 (Linearity) | `TOC_ONLY` |
| 9.4 | 품질관리 (Quality Control) | `TOC_ONLY` |
| 9.5 | 정확성 (Accuracy) 및 정밀성 (Precision) | `TOC_ONLY` |
| 9.6 | 회수율 (Recovery) | `TOC_ONLY` |
| 9.7 | 캐리오버 (Carryover) | `TOC_ONLY` |
| 9.8 | 특이성 (Specificity) | `TOC_ONLY` |
| 9.9 | 생체시료 효과 (Matrix Effect) | `TOC_ONLY` |
| 9.10 | 배치사이즈 (Batch Size) | `TOC_ONLY` |
| 9.11 | 희석의 타당성 (Dilution Integrity) | `TOC_ONLY` |
| 9.12 | 병용약물효과 (Concomitant Drug Effect) | `TOC_ONLY` |
| 9.13 | 재주입 재현성 (Re-injection Reproducibility) | `TOC_ONLY` |
| 9.14 | 안정성 (Stability) | `TOC_ONLY` |
| 9.15 | 재분석 및 재주입 (Repeat Analysis and Reinjection) | `TOC_ONLY` |
| 9.16 | 재적분 (Reintegration) | `TOC_ONLY` |

`MVP.SEC.ATTACHMENTS.REFERENCE_1`은 `Attachment 1. Reference` 레이블의 하위 목차로 등록한다. **표지/머리글/바닥글**은 목차에 포함하지 않지만 `COVER`/`HEADER`/`FOOTER` 블록과 occurrence를 별도로 등록하여 미리보기와 매핑에서 탐색할 수 있게 한다.


## 10. 수용 기준 및 이전 AC 추적표

이 표는 현행 실행 기준이다. 기존 201개 ID를 보존하고 KEEP(유지), REVISE(이 문서에서 수정), RETIRE(구 원본 전용 기준 폐기)로 분류한다. RETIRE는 대체 시험만 실행한다. 모든 ID는 W00에서 검증 계획에 등록하되 W00에서는 읽기 전용 조사만 수행한다. 주 게이트는 구현/시험 책임 단계이며 후속 게이트는 재검증 또는 실제 업무/QA 승인 의존 단계이다. 후속 표기가 없더라도 영향 변경 시 회귀시험한다. G5의 정식 UAT/CSV 및 승인 AC는 에이전트가 PASS/승인하지 않고 사람의 증거를 기다린다. SAP/SAR 및 후속 목차 관련 시험은 승인된 범위가 마련되기 전 NOT_RUN/HOLD로 기록하며 P1 완료로 전체 합격을 선언하지 않는다.

| 기존 ID | 처리 | 현행 수용 기준 (RETIRE는 역사적 요약) | 주 게이트 | 후속/대체 |
|---|---|---|---|---|
| V06-AC-01 | RETIRE | 신규 원본 38종/74위치 재현; header/footer 중복 없음 | — | V07-01 |
| V06-AC-02 | KEEP | 분할 run 표식 치환 후 서식 보존 | G1 | — |
| V06-AC-03 | REVISE | 한글 alias는 Word 원본에 유지하고 내부 binding에서 실제 컬럼·역할·참조 관계를 검증한다. | G1 | — |
| V06-AC-04 | REVISE | 미등록 alias 원문 유지, REVIEW_REQUIRED 및 FEATURE_MISSING 등 원인 표시. | G1 | — |
| V06-AC-05 | KEEP | 없는 테이블/컬럼 각각 확인 필요 표시 | G1 | — |
| V06-AC-06 | KEEP | 존재하지만 다른 의미 컬럼 자동확정 금지 | G1 | — |
| V06-AC-07 | KEEP | 참조형 사용자 ID 대신 성명 출력 | G3 | G4 |
| V06-AC-08 | KEEP | 분석책임자 두 위치 동일값; 운영책임자/분석담당자 구분 | G3 | G4 |
| V06-AC-09 | KEEP | 역할 0/복수 서명 차단 | G2 | G3 |
| V06-AC-10 | KEEP | 일정 4개 event 분리 및 계획/실제 구분 | G2 | G3/G4 |
| V06-AC-11 | KEEP | 종/매질 ID 대신 승인 표시값 | G3 | — |
| V06-AC-12 | KEEP | output_en 두 위치 다른 selector | G1 | — |
| V06-AC-13 | KEEP | UNIT 미존재 시 보류 | G1 | G2/G3 |
| V06-AC-14 | REVISE | 시약 0/1/N행 및 과제별 확정 규격·Lot/CoA/MASTER/비적용 원천 정합. | G3 | G4 |
| V06-AC-15 | KEEP | 기기 0/1/N행 정확성 및 행별 4열 정합 | G3 | — |
| V06-AC-16 | KEEP | 타 과제 사용행 조회 차단 | G2 | — |
| V06-AC-17 | KEEP | 미지원 반복/조건 실행 금지 | G1 | — |
| V06-AC-18 | KEEP | SQL/함수/중첩 콜론 거부 | G1 | — |
| V06-AC-19 | REVISE | 원본 불변, 컴파일본 별도 revision 및 hash·manifest 연결. | G1 | — |
| V06-AC-20 | KEEP | 미해결 매핑 공식 발행 차단 | G3 | G4 |
| V06-AC-21 | KEEP | 사용자명 변경 후 승인 snapshot 불변 | G4 | — |
| V06-AC-22 | KEEP | 동시 수정 충돌 및 Audit 실패 롤백 | G2 | — |
| V06-AC-23 | REVISE | Full/Partial 포함 비표식 후보를 분류하고 미해결 시 공식 발행 차단. | G3 | — |
| V06-AC-24 | KEEP | 기존 4종 문서 및 승인 승계 회귀 시험 | G4 | — |
| CORE03-AC-01 | REVISE | 현행 단일 MD만으로 데이터/UI/API/게이트/시험을 정의하고 구 MD를 요구하지 않는다. | W00 | — |
| CORE03-AC-02 | KEEP | 일반 표시 문법은 `$$...$$`·`{$...$}`만 활성이다. MVP 시약/기기 2개 표는 등록된 제한형 행 컬렉션 앵커만 활성이고, 다른 `{%repeat}`와 모든 `{%if}`는 `DEFERRED`다. | G1 | — |
| CORE03-AC-03 | KEEP | 승인된 MVP 시약/기기 2개 표가 컴파일된 경우를 제외하고, 보류 지시어가 활성 출력범위에 있으면 공식 DOCX/PDF 생성이 중단된다. 허용 표에도 미컴파일 표식 잔존 시 중단된다. | G3 | — |
| CORE03-AC-04 | KEEP | MV/SA는 별도 Project이며 연계 FK·자동 Project 연결이 없다. | G2 | — |
| CORE03-AC-05 | REVISE | W00 승인 전 코드·DB·설정·권한·데이터 변경 금지; 기존 공통 기능·보존 데이터 보호, 승인된 개발 과제 정리는 §2.8에 한정. | W00 | G0~G5 |
| CORE03-AC-06 | REVISE | Project/Study/문서 상태와 게이트 상태를 분리하고 전용 시험 상태 없이 일반 Draft/승인 상태만 사용한다. | G4 | — |
| PRJ03-AC-01 | KEEP | (`project_type`,`study_no`) 유일성과 Project 1:1 Study 등록이 트랜잭션으로 보장된다. | G2 | — |
| PRJ03-AC-02 | KEEP | MV Project에 MVP/MVR, SA Project에 SAP/SAR만 생성할 수 있다. | G2 | — |
| PRJ03-AC-03 | KEEP | Project 최초 등록에서 species/matrix/analyte/기관/제품 입력, 타입별 필수/NA 적용. | G2 | — |
| PRJ03-AC-04 | KEEP | 검체분석기관/의뢰사/대조약 제조사의 역할별 FK가 별도 저장된다. | G2 | — |
| PRJ03-AC-05 | KEEP | eligible=false 또는 INACTIVE 기관은 대조약 제조사로 신규 선택할 수 없다. | G2 | — |
| PRJ03-AC-06 | KEEP | 사용자 ACTIVE/퇴사 조건에 따라 로그인과 현재 세션이 제어되며 옛 기록 작성자 정보는 보존된다. | G2 | — |
| PRJ03-AC-07 | KEEP | 분석책임/분석담당/QC/QA 역할을 코드로 지정하고 실제 사용자 검색 선택한다. | G2 | — |
| PRJ03-AC-08 | KEEP | 예정일·실제일이 별도 원천으로 저장되며 MVP/MVR 라벨이 구분된다. | G2 | — |
| PRJ03-AC-09 | REVISE | 승인된 코드 revision만 신규 선택 가능; 승인 후 수정은 새 revision·재승인, 사용 이력 있으면 삭제 금지, INACTIVE 가능. | G1 | G2/G4 |
| PRJ03-AC-10 | KEEP | 미사용 코드 삭제 후 같은 item_key 재사용 불가. | G1 | — |
| MAP03-AC-01 | KEEP | Word 페이지에서 일반 `$$...$$` 클릭 후 한글명+물리 ID/안정 필드 ID를 보고 연결한다. | G1 | — |
| MAP03-AC-02 | KEEP | 동일 의미 필드의 header/footer/body occurrence가 일괄 연결되고 관리자에서 대상 확인한다. | G1 | — |
| MAP03-AC-03 | REVISE | 같은 문자열의 서로 다른 역할·Rich Text 슬롯은 별도 field_definition_id로 맵핑된다. | G1 | — |
| MAP03-AC-04 | KEEP | alias의 field owner 변경·폐기 후 재할당이 불가하다. | G1 | — |
| MAP03-AC-05 | KEEP | 미등록/모호 토큰은 검증 오류+조치 Drawer를 표시하고 자동 첫 후보 선택 금지. | G1 | — |
| MAP03-AC-06 | KEEP | 5.3 및 7. 분석방법 등 미매핑 항목은 목차만 표시한다. | G1 | G2/G3 |
| MAP03-AC-07 | KEEP | 원본/승인 템플릿 개정은 hash·manifest·change-control·승인자/UTC와 함께 새 버전이다. | G1 | — |
| MAP03-AC-08 | KEEP | 사용 이력 있는 mapping/field 정의는 기존 승인 사용처를 훼손하지 않는다. | G1 | — |
| MAP03-AC-09 | KEEP | Word run 분할·표·머리글·바닥글에서 표식 위치가 정확히 스캔된다. | G1 | — |
| MAP03-AC-10 | REVISE | 업로드 원본별 실제 Word 댓글 전수 등록·원문/anchor/분류 대조 및 생성본 제거. 동봉본은 0건; 댓글 포함 합성 fixture로 양성 시험. | G1 | G3 |
| TXT03-AC-01 | KEEP | 원문 `$$table.column$$`은 안정 field ID+catalog revision AST로 저장된다. | G1 | — |
| TXT03-AC-02 | REVISE | 복합 슬롯은 개수와 무관하게 발생 위치별 고유 binding 및 업무 의미별 field ID로 독립 저장/출력. 동봉본 0개; 복수 슬롯 합성 fixture로 검증. | G1 | G3 |
| TXT03-AC-03 | KEEP | Rich Text 굵게/기울임/밑줄/위·아래첨자/줄바꿈이 미리보기·DOCX에서 유지된다. | G3 | — |
| TXT03-AC-04 | KEEP | FIELD_REF는 단일 패스. 치환된 데이터에 `$$`가 있어도 재귀 평가하지 않는다. | G3 | — |
| TXT03-AC-05 | KEEP | RICH_TEXT_BLOCK은 다른 문안의 참조 원천으로 선택할 수 없다. | G2 | — |
| TXT03-AC-06 | KEEP | 한글 조사는 자동 변경하지 않고 위험 인접 문구는 warning/수동 검토를 요구한다. | G3 | — |
| TXT03-AC-07 | KEEP | UNIT의 revision/표시/환산은 기존 공통 코드 기반이고 별도 단위 마스터 중복 생성 금지. | G1 | G2/G3 |
| TXT03-AC-08 | KEEP | 미해결 필수 필드·표식/legacy `!!!`가 공식 출력에 남으면 발행 중단. | G3 | — |
| TXT03-AC-09 | KEEP | 입력길이 20,000자·토큰100개 잠정 한도를 넘으면 위치/수를 알리고 서버가 거부한다. | G2 | — |
| TXT03-AC-10 | KEEP | 코드/필드 revision 변경 후 기존 승인 resolved snapshot은 변하지 않는다. | G4 | — |
| IMP03-AC-01 | KEEP | 운영 MVR은 동일 MV 승인 MVP, SAR은 동일 SA 승인 SAP만 가져올 수 있다. | G4 | — |
| IMP03-AC-02 | KEEP | 기본 import는 승인 당시 resolved Rich Text/값을 고정해 재사용한다. | G4 | — |
| IMP03-AC-03 | KEEP | 명시적 원문 재평가는 Draft/사유/차이확인 후만 가능하고 원본 승인값 불변. | G4 | — |
| IMP03-AC-04 | KEEP | 결과 파일의 시험번호 불일치·UNIT/검증상태 불일치가 공식 사용을 차단한다. | G4 | G5 |
| IMP03-AC-05 | KEEP | MVR/SAR 직접 입력·실적값은 승인 계획서 데이터를 덮어쓰지 않는다. | G4 | — |
| IMP03-AC-06 | KEEP | 레거시 승인 계획서는 QA 증거/서식 대조/해시/승인 기록 없으면 운영 승계 금지. | G4 | — |
| IMP03-AC-07 | KEEP | legacy Rich Text의 mark 손실·`!!!` 미해결을 UNVERIFIED로 표시하고 임의 복원하지 않는다. | G4 | — |
| IMP03-AC-08 | KEEP | 계획서 원천 변경 시 보고서에 출처 변경 알림만 표시하고 자동 재승계 금지. | G4 | — |
| UX03-AC-01 | KEEP | 문서 작성 필수 작업은 관리 메뉴 이동 없이 완수한다. | G2 | G4/G5 |
| UX03-AC-02 | REVISE | 2영역 편집·문서 탭·목차 탐색에서 context·미저장 입력이 유지되고 별도 Workspace 경유/강제 단계 전환이 없다. | G2 | G4/G5 |
| UX03-AC-03 | KEEP | Drawer/모달 뒤로/닫기 후 목차·scroll·focus·cursor·입력값 복구가 100%다. | G2 | G5 |
| UX03-AC-04 | KEEP | 코드·마스터·매핑 누락 시 추가/요청/상태/담당자/원래 필드 재연결이 존재한다. | G2 | — |
| UX03-AC-05 | REVISE | G5 정식 UAT 전 UX_ACCEPTANCE_TARGETS 승인 revision·시험 계획 필요; 에이전트 예비시험은 별도. | G5 | — |
| UX03-AC-06 | KEEP | 5명×3과업=15회 시도에서 90%는 14회 이상 성공이고 통계적 보증이라고 표현하지 않는다. | G5 | — |
| UX03-AC-07 | REVISE | 목록→편집 1회, 편집 중 새 탭/관리 route/강제 단계 전환 0회, 보고서 핵심 조작≤6회, 일반 저장≤3조작은 §7.11의 측정 정의 및 잠정 목표에 따라 평가한다. | G5 | — |
| UX03-AC-08 | REVISE | 키보드만으로 핵심 폼·문서 탭·목차·Drawer·Modal·오류 이동을 수행하고 포커스가 복귀한다. | G2 | — |
| AUD03-AC-01 | KEEP | 서버 영속 Draft 자동저장마다 Audit delta·working revision이 같은 transaction으로 저장된다. | G2 | G4 |
| AUD03-AC-02 | KEEP | QA 변경 승인 전 비공식 복구 버퍼 모드가 운영 활성화되지 않는다. | G4 | — |
| AUD03-AC-03 | KEEP | 자동저장 모드 전환시 승인증거·기존 버퍼 정리·전환 Audit가 필요하다. | G4 | — |
| AUD03-AC-04 | KEEP | 제출/검토 이력 있는 문서의 필드 수정/삭제는 반려 Draft라도 사유 필수다. | G2 | — |
| AUD03-AC-05 | KEEP | 일반 DB 계정으로 Audit UPDATE/DELETE/TRUNCATE가 실패한다. | G2 | — |
| AUD03-AC-06 | KEEP | 필드 감사 조회는 project/document/section/field/user/action/time/reason 검색과 old/new 다운로드를 지원한다. | G4 | — |
| AUD03-AC-07 | KEEP | Audit의 권한 없는 데이터 old/new는 조회/다운로드 모두 가려진다. | G4 | — |
| AUD03-AC-08 | KEEP | 버전 비교는 같은 문서끼리 snapshot 기반 의미 키로 계산되며 승인 값 재계산 금지다. | G4 | — |
| AUD03-AC-09 | KEEP | 비교 불가능한 레거시 필드는 FIELD_DIFF_UNAVAILABLE로 노출한다. | G4 | — |
| AUD03-AC-10 | KEEP | 삭제 거부 및 코드 사용 중지 event를 실제 DELETE와 구분한다. | G2 | — |
| DOC03-AC-01 | REVISE | 동봉 v0.7 Word SHA-256과 원본/컴파일본 hash·보존을 검증한다. | G1 | — |
| DOC03-AC-02 | REVISE | 동봉본은 작성용 업로드 후보이며 승인된 컴파일본이 아니다. §11의 95 occurrence/59종/48 기존 SDT/47 미생성 SDT 및 실제 댓글 0건 검증. | G1 | — |
| DOC03-AC-03 | KEEP | `{%if}` 보류지시어 방침은 단 하나: 파서 실행/자동제거 안함. 활성 범위 공식 발행 차단. | G1 | G3/G4 |
| DOC03-AC-04 | REVISE | 승인된 활성 범위의 컴파일본 작성용 표식 0건; 공식 생성본 전체 미해결 표식·SDT·댓글 0건. 보류 범위는 미리보기·격리 환경 검증만 허용하고 공식 발행 차단. | G3 | G4 |
| DOC03-AC-05 | KEEP | Word header/footer/TOC/표 번호·이미지·서식이 적격성 시험 환경에서 문서별로 시각 검증된다. | G3 | — |
| DOC03-AC-06 | KEEP | 템플릿 수정은 승인자·변경관리·새 SHA-256·manifest 연계 후 이전 버전을 보존한다. | G1 | — |
| NFR03-AC-01 | KEEP | p95 요청≥100개·nearest-rank 방식과 timeout/오류를 별도로 집계한다. | G5 | — |
| NFR03-AC-02 | KEEP | 부하 데이터량·동시사용자·HW/DB/네트워크·캐시·버전을 명시하지 않으면 PASS 불가. | G5 | — |
| NFR03-AC-03 | KEEP | MVR 섹션 미리보기 5초·diff 10초·Audit 검색 3초는 잠정 기준과 승인 기준을 구분한다. | G5 | — |
| NFR03-AC-04 | KEEP | 대량 export의 파일권한·쿼터·TTL·취소·CSV injection 방어가 동작한다. | G4 | — |
| CSV03-AC-01 | KEEP | URS/FS/DS/RA/RTM/테스트케이스·편차·최종 VSR이 기능별로 연결된다. | G5 | — |
| CSV03-AC-02 | KEEP | 전자서명은 서명 표시란과 구분해 승인된 공식기록 hash/의미/시각에 연결된다. | G4 | — |
| CSV03-AC-03 | KEEP | 규제 적용성/UX/NFR/자동저장 정책·레거시 이관 QA_HOLD가 승인 없이는 운영 PASS 되지 않는다. | G5 | — |
| CSV03-AC-04 | KEEP | 원본·결과·서명·Audit·변경 전후 snapshot이 보존 정책·DRP/복구 시험과 연결된다. | G5 | — |
| CSV03-AC-05 | REVISE | W00 결과 근거로 승인된 범위에서 기존 기능 재사용·중복 구조 개선 및 §2.8에 따른 DROP/재생성 또는 필요한 보존형 이관을 수행한다. 승인 전 변경 금지. | W00 | G0~G5 |
| REP03-AC-01 | REVISE | 동봉 MVP의 5.2 시약 및 6. 기기 표만 안정 block_key와 헤더/문맥으로 식별; 표 번호·쪽수는 힌트. | G1 | G3 |
| REP03-AC-02 | KEEP | 시약·기기 등록은 마스터와 Project별 실제 사용 목록으로 분리되며 **마스터 전체가 자동 출력되지 않는다**. | G2 | G3 |
| REP03-AC-03 | KEEP | 시약 표는 Name/CAS/Specification/Manufacturer 4열이며 Project의 선택 N행과 Word 출력 N행이 정확히 일치한다. | G3 | — |
| REP03-AC-04 | KEEP | 기기 표는 Name/Model/Manufacturer/Country 4열이며 Project 선택 N행과 Word 출력 N행이 정확히 일치한다. | G3 | — |
| REP03-AC-05 | KEEP | 레거시 예시행의 `{%repeat=`와 `%}`는 **허용 표의 컴파일 과정에서만** 사라지고, 다른 `{%repeat}`/`{%if}`는 자동 해석되지 않는다. | G1 | — |
| REP03-AC-06 | KEEP | 등록되지 않은 예시 Acetic acid/LC/MS-MS/placeholder 값이 문서에 자동 기본 출력되지 않는다. | G3 | — |
| REP03-AC-07 | KEEP | `display_order`·포함 여부 변경이 Word 행 순서·행 수에 즉시 반영되고 변경 감사가 남는다. | G2 | — |
| REP03-AC-08 | KEEP | 시약 규격/제조사 및 기기 4열 값은 실제 Master/Lot/Study 사용 revision을 표시하며 샘플값을 덮어쓰기 기본값으로 사용하지 않는다. | G3 | G4 |
| REP03-AC-09 | KEEP | Project별 사용 목록이 0건이거나 필수 4열이 UNSET일 때 승인 규칙 없는 `-`/예시로 대체하지 않고 공식 생성이 차단된다. | G3 | — |
| REP03-AC-10 | KEEP | `물질-시약-기기 관리` Drawer에서 선택 후 Project·MVP·목차·스크롤·미저장 입력이 100% 보존되고 관리자 메뉴 이동은 0회다. | G2 | — |
| REP03-AC-11 | KEEP | `row_revision` 경합·다중 선택/재정렬이 무음 덮어쓰기로 처리되지 않고 오류 및 비교 화면을 제공한다. | G2 | — |
| REP03-AC-12 | KEEP | 승인 MVP의 행 스냅샷은 Master/Study 사용행이 바뀌어도 불변이며, MVR 기본 가져오기는 승인 당시 행 값을 사용한다. | G4 | — |
| REP03-AC-13 | KEEP | 사용행 및 표 행 차이를 신규/수정/제외/순서 변경으로 분류하고 Audit에서 Project·목차·행·열·사용자·UTC·사유 검색 가능하다. | G4 | — |
| REP03-AC-14 | KEEP | 시약/기기 표 Word 렌더 후 머리글·4열 서식·테두리·표 순서가 유지되고 표의 미해결 반복 토큰이 0건이다. | G3 | — |
| REP03-AC-15 | KEEP | 허용되지 않은 표/문서 유형에서 컬렉션 엔진 호출 시 `COLLECTION_BINDING_UNSUPPORTED`를 반환하고 발행을 차단한다. | G3 | — |
| REP03-AC-16 | KEEP | 시약/기기 기능만 정상이어도 활성 범위에 미지원 `{%if}` 등이 남으면 공식 문서는 여전히 발행 불가다. | G3 | — |
| TBL032-AC-01 | REVISE | 시약 5행 합성/승인된 참고 fixture를 현재 Word 시약 헤더·안정 block_key에 연결한다. 구 byh 파일 불필요. | G1 | — |
| TBL032-AC-02 | REVISE | 시약 4행/5행 별개 fixture를 구분하고 Methanol 등 다른 과제 데이터가 자동 추가되지 않는다. | G3 | — |
| TBL032-AC-03 | KEEP | `Acetic acid` 규격 `≥99.0%` / `0.995-1.005 mol/l` 차이를 과제별 출력 snapshot으로 유지하고 임의 덮어쓰지 않는다. | G3 | — |
| TBL032-AC-04 | KEEP | 이미지의 시약 제조사와 실 MVP `-` 간 차이를 source/value_state로 설명하고 임의 default 복제하지 않는다. | G3 | — |
| TBL032-AC-05 | KEEP | 기기 `- LC-40`, `TQ5500+(2)`, `Japan`, `USA`를 정확히 유지하고 Model 문자열에서 가상 호기를 추출하지 않는다. | G3 | — |
| TBL032-AC-06 | KEEP | 현행 마스터 CRUD의 실 구현/부분/미구현/검증불가 상태를 소스 위치와 테스트 근거로 기록한다. | W00 | G1/G2 |
| TBL032-AC-07 | KEEP | 현행 Project별 시약·기기 사용목록의 별도 소유권/다중 선택 기능을 실 DB·API로 확인한다. | W00 | G2 |
| TBL032-AC-08 | KEEP | 8개 열의 원천 조회·override·revision·UNSET/NA 처리 가능 여부를 실 코드/DB에서 확인한다. | W00 | G2/G3 |
| TBL032-AC-09 | KEEP | 실제 Template→Word 표→컬렉션 바인딩이 존재하는지 증명하고, 없다면 미구현으로 분류한다. | W00 | G1/G3 |
| TBL032-AC-10 | KEEP | 작성용 예시 행→canonical 행→Project N행 Word 출력 실제 구현과 샘플 잔존 검사 유무를 확인한다. | W00 | G3 |
| TBL032-AC-11 | KEEP | 현행 사용자 화면에서 관리 메뉴 이동 없이 Master 선택 Drawer→MVP 복귀 및 미리보기를 끝낼 수 있다. | W00 | G2/G3 |
| TBL032-AC-12 | KEEP | 시약·기기 행의 승인 snapshot 및 row_revision/Audit/Diff 동작을 시스템 근거로 확인한다. | W00 | G4 |
| TBL032-AC-13 | KEEP | 5/4/2/0행 실제 Word 테스트 결과가 존재하고 행 수·4열·순서·원천값이 일치한다. | G3 | — |
| TBL032-AC-14 | KEEP | `UNVERIFIABLE`을 미구현이나 PASS로 오기록하지 않고 실제 코드·테이블·테스트 증거로 등급을 판정한다. | W00 | — |
| TBL032-AC-15 | KEEP | 관리자 Word 표 클릭 시 한글 표시명+stable field ID 4개가 제안되고 검토·승인 후 매핑된다. | G1 | — |
| TBL032-AC-16 | KEEP | Word 표 인덱스/페이지/표시 목차가 바뀌어도 section_key/block_key/헤더 fingerprint·앵커로 대상 두 표를 식별한다. | G1 | — |
| TBL032-AC-17 | KEEP | 프로젝트별 선택 목록 N개만 출력하고 마스터 전체 또는 원본 예시 5행/2행은 자동 출력하지 않는다. | G3 | — |
| TBL032-AC-18 | KEEP | Word 렌더러는 정확히 4열로 시약/기기 사용행을 생성하고 헤더·표 테두리·서식을 보존한다. | G3 | — |
| TBL032-AC-19 | KEEP | 출력 셀을 위한 참조 키가 stable field_definition_id에 묶이고 물리 컬럼명 변경 후에도 같은 매핑이 유지된다. | G1 | — |
| TBL032-AC-20 | KEEP | 미사용/제외/정렬·동시 변경이 Audit/row_revision 규칙을 따르고 승인된 행 snapshot을 변조하지 않는다. | G2 | — |
| TBL032-AC-21 | KEEP | 등록 없음을 마스터 0건/과제 사용 0건/Template 미연결/UNSET으로 구분해 메시지와 해결 버튼을 표시한다. | G2 | — |
| TBL032-AC-22 | KEEP | 교차 Project 정보 참조와 허용 외 `{%repeat}` 실행을 서버에서 거부하고 오류/감사 기록을 남긴다. | G3 | — |
| TBL032-AC-23 | KEEP | 문서 생성 완료 시 rendered row N=사용목록 snapshot N, 미해결 표식 0, 샘플값 누출 0을 자동 대조한다. | G3 | — |
| TBL032-AC-24 | REVISE | 이 명세 단독으로 개발 에이전트가 W00 증거·게이트별 승인된 구현/시험·manifest·RTM을 제출한다. | W00 | G0~G5 |
| V04-AC-01 | KEEP | W00에서 기관·코드·표준품·시약·기기 마스터의 현행 기능·실제 테이블·API·화면과 누락 기능을 근거로 판정한다. | W00 | — |
| V04-AC-02 | KEEP | 미사용/사용 중 코드·마스터의 수정·비활성/삭제 정책과 이력·동시성을 DB·API·UI에서 동일하게 적용한다. | G2 | — |
| V04-AC-03 | KEEP | 시약·기기 마스터 0건, 과제 선택 0건, 선택 N건을 구분한다. | G2 | — |
| V04-AC-04 | REVISE | 관리자가 문서 템플릿 단일 메뉴의 기본정보/매핑 항목/확정 필요/버전 관리 4탭에서 업로드부터 미확정 해결까지 완료한다. | G1 | — |
| V04-AC-05 | KEEP | 일반 작성자는 템플릿 업로드·매핑 수정·교체/삭제 API와 UI에 접근할 수 없다. | G1 | — |
| V04-AC-06 | KEEP | 원본 DOCX 업로드 후 원본 SHA-256·버전·양식번호·발효일·업로더를 기록한다. | G1 | — |
| V04-AC-07 | KEEP | 템플릿 원본을 권한 범위에서 바이트 동일하게 다운로드하며 다운로드 감사를 남긴다. | G1 | — |
| V04-AC-08 | REVISE | 표지·본문·표·서명·목차·header/footer 등 지원 story의 scalar/compound/제한형 repeat 발생 위치 등록. | G1 | — |
| V04-AC-09 | KEEP | 동일 표식이 여러 페이지에 있어도 각 위치는 고유 occurrence/binding_key를 가진다. | G1 | — |
| V04-AC-10 | KEEP | 실제 DB 컬럼만 존재하고 승인된 Field Catalog/유효 어댑터가 없으면 AUTO_CONFIRMED가 되지 않는다. | G1 | — |
| V04-AC-11 | KEEP | 활성 Field Catalog 단일 별칭·실제 어댑터·타입/locale/role/scope가 모두 일치하면 AUTO_CONFIRMED가 된다. | G1 | — |
| V04-AC-12 | REVISE | 같은 문자열이 다른 역할을 의미하면 자동 확정·일괄 전파 금지; 역할별 안정 field ID와 selector 확인. | G1 | — |
| V04-AC-13 | KEEP | 동일 의미/role/locale 일반 필드가 여러 위치에 있으면 영향 N건을 제시한 후 안전하게 전파한다. | G1 | — |
| V04-AC-14 | REVISE | 동일 문자열의 복합 슬롯 N곳은 업무 의미별 독립 필드 및 고유 occurrence로 매핑. 현재 원본 0개; 합성 fixture로 회귀시험. | G1 | G3 |
| V04-AC-15 | KEEP | 미등록/모호/보류 필드는 REVIEW_REQUIRED/UNMAPPED/DEFERRED로 보이고 위치·수정 경로를 제공한다. | G1 | — |
| V04-AC-16 | KEEP | 연결 가능한 소스 필드가 없을 때 요청번호·상태로 관리자 필드 보완을 관리하고 추측값으로 확정하지 않는다. | G1 | — |
| V04-AC-17 | KEEP | 매핑 확정 상태와 값 UNSET/NA/VALUE, 템플릿 승인 상태가 UI와 DB에서 분리된다. | G1 | G2/G4 |
| V04-AC-18 | KEEP | 미확정 목록 필터 및 Word 위치 탐색은 한 클릭/동일 메뉴에서 가능하고 현재 작업 컨텍스트가 유지된다. | G1 | — |
| V04-AC-19 | KEEP | 표식 감지 실패 또는 unsupported part가 있으면 숨기지 않고 오류·사용자 조치 안내를 표시한다. | G1 | — |
| V04-AC-20 | KEEP | 수정 DOCX 재업로드는 원본 overwrite가 아니라 신규 template version과 변경 대비 결과를 생성한다. | G1 | — |
| V04-AC-21 | KEEP | 재업로드 후 일치 매핑은 승계 후보로 제시하되 변경된 위치·표는 재검토하고 자동 승인하지 않는다. | G1 | — |
| V04-AC-22 | REVISE | 실제 사용 이력이 있는 템플릿 삭제가 UI/API/DB에서 차단되고 사용처와 미사용 처리 경로가 표시된다. §2.8의 승인된 개발 전용 초기화만 예외. | G1 | — |
| V04-AC-23 | KEEP | 이력 없는 미승인 Draft 템플릿은 논리 삭제 가능하고 해시/감사/보존 규칙을 따른다. | G1 | — |
| V04-AC-24 | KEEP | 템플릿의 원본 미리보기와 생성본 치환 미리보기를 명확히 구분한다. | G1 | — |
| V04-AC-25 | KEEP | 일반 고정 문구·스타일·표·레이아웃은 Word 생성 시 의도한 그대로 유지된다. | G3 | — |
| V04-AC-26 | KEEP | `$$`는 승인된 안정 필드 ID 값으로, `{$`는 occurrence별 복합 문안 resolved 값으로 출력된다. | G3 | — |
| V04-AC-27 | KEEP | 헤더·푸터·표지·서명·목차에 포함된 모든 매핑값과 Word 필드/쪽번호 갱신을 검증한다. | G3 | — |
| V04-AC-28 | KEEP | MVP 시약·기기 Word 두 표는 Project 선택 N행·각 4열·출력 순서·스타일을 보존한다. | G3 | — |
| V04-AC-29 | KEEP | 범위 외 `{%if}`/`{%repeat}`와 미확정 필수 표식이 활성 출력에 남으면 공식 생성·승인이 차단된다. | G3 | G4 |
| V04-AC-30 | KEEP | 생성된 문서의 일반 텍스트와 치환값은 데이터/매핑 버전 스냅샷 및 SHA-256으로 재현 가능하다. | G3 | — |
| V04-AC-31 | KEEP | [원본 다운로드](관리자)와 [생성본 다운로드](작성자)가 권한/URL/이력/해시를 별도로 사용한다. | G3 | — |
| V04-AC-32 | REVISE | 공식 문서 다운로드는 전체 승인/QA 조건으로 제한되며 미완성 문서는 미리보기만 허용; 별도 시험용 다운로드 기능 없음. | G4 | — |
| V04-AC-33 | KEEP | 등록·자동 판정·수동 확정·전파·재업로드·삭제 거부·다운로드·생성 이벤트가 감사 정책에 따라 남는다. | G1 | — |
| V04-AC-34 | KEEP | 감사 실패·동시 수정 충돌 시 해당 작업은 성공 처리되지 않으며 재시도/차이 확인이 가능하다. | G1 | — |
| V04-AC-35 | KEEP | 템플릿 담당자와 문서 작성자의 작업 화면을 구분하되 작성 중 관리자 메뉴 이동 0회를 유지한다. | G2 | — |
| V04-AC-36 | REVISE | 관리자 4탭에서 업로드 자동진단·미확정 해결·미리보기·검증의 업무 상태를 표시하고 강제 단계 이동 없이 오류·복귀를 검증한다. | G1 | — |
| V04-AC-37 | REVISE | W00/G0~G5 각 게이트의 조사/구현 증거·편차·시험 결과·사람 승인 및 정지점 기록. | W00 | G0~G5 |
| V04-AC-38 | REVISE | 현행 단일 MD만으로 개발 가능하며 이전 MD를 선행 입력으로 요구하지 않는다. | W00 | — |
| V05-AC-01 | KEEP | 신규 과제 등록은 MV/SA 유형 선택 후 **승인·매핑 템플릿 선택** 없이 다음으로 진행·저장할 수 없다. | G2 | — |
| V05-AC-02 | RETIRE | 문서 템플릿 화면에서 Word 26종 표식, 96개 논리 발생 위치를 원본과 1:1로 인벤토리하며 split-run을 처리한다. | — | V07-01 |
| V05-AC-03 | KEEP | 실제 DB 테이블이 없거나 컬럼이 없는 표식은 `REVIEW_REQUIRED`로 등록되고 `AUTO_CONFIRMED`가 되지 않는다. | G1 | — |
| V05-AC-04 | KEEP | 스키마 조회 권한 부재/환경 접속 실패는 `UNVERIFIABLE`로 표시하며 `TABLE_NOT_FOUND`로 오판하지 않는다. | G1 | — |
| V05-AC-05 | RETIRE | `$$bda_document_resource.content_json$$` 25곳이 각각 확인 필요로 등록되며 Word 위치와 별개 관리자 조치가 가능하다. | — | V05-AC-06 |
| V05-AC-06 | REVISE | 범용 JSON/EAV 컬럼은 존재만으로 자동 확정 금지. 업무 속성·타입·원천·resolver 검증 필요; 동봉본에는 해당 표식 없음. | G1 | G2 |
| V05-AC-07 | RETIRE | `$$system_codes.code_name$$` 8개 occurrence가 서명/관련자/일정 역할별로 구분되고 하나의 코드값으로 일괄 출력되지 않는다. | — | V06-AC-08, V05-AC-10 |
| V05-AC-08 | REVISE | 서명 분석책임자·운영책임자 고정 블록에 역할별 표시명 출력; DB ID/UUID 또는 전자서명으로 오인 금지. | G3 | — |
| V05-AC-09 | KEEP | 사용자 0명/복수 연결, 동일 역할 충돌, 미정 역할 등은 `COLLECTION_CARDINALITY_MISMATCH`로 출력 차단한다. | G2 | G3 |
| V05-AC-10 | KEEP | 분석 일정 4행의 `planned_date`는 서로 다른 승인된 `event_code` 기준으로 출력되고 무음 중복되지 않는다. | G2 | — |
| V05-AC-11 | RETIRE | 동일한 `{$bda_document_field_value.value_text$}` 2곳은 서로 다른 고유 `binding_key`로 저장·입력한다. | — | TXT03-AC-02, V04-AC-14 |
| V05-AC-12 | REVISE | §9 전체 목차 계층 등록, 후속 범위 TOC_ONLY; 표준품/분석조건 P1 포함. | G1 | G2/G3 |
| V05-AC-13 | KEEP | 실제 소속이 없는 추정 테이블을 임의 생성하지 않으며 설계 변경은 QA/업무 변경관리와 DB 마이그레이션을 따른다. | W00 | — |
| V05-AC-14 | KEEP | 과제 등록의 템플릿 버전 FK/Project/Study/계획서 Draft/감사가 **한 트랜잭션**으로 성공하거나 전부 롤백한다. | G2 | — |
| V05-AC-15 | KEEP | 다른 문서 유형/비활성/매핑 미승인 버전을 신규 과제 등록에서 선택·위조할 수 없다. | G2 | — |
| V05-AC-16 | KEEP | 동일 의미 공통 필드는 최초 등록 후 다른 목차에 재사용되고 Draft 수정이 화면/미리보기에 동기화되지만 과거 승인본 스냅샷은 변하지 않는다. | G2 | — |
| V05-AC-17 | KEEP | `5.2 시약`/`6. 기기`는 원본 예시 5/2행에 고정되지 않고 Project 선택 N행의 실제 4열 값으로 출력된다. | G3 | — |
| V05-AC-18 | KEEP | 서명/담당자/일정 반복 처리 때문에 **범용** `{%repeat}` 기능이 무단 활성화되지 않는다. | G1 | — |
| V05-AC-19 | KEEP | 원본 Word 일반 고정 텍스트, 머리글·바닥글, 서식, 목차 계층을 임의 삭제·재작성하지 않는다. | G3 | — |
| V05-AC-20 | KEEP | 원본/수정본/승인본의 해시와 템플릿·필드/컬렉션 바인딩 revision을 생성 문서까지 추적한다. | G1 | — |
| V05-AC-21 | KEEP | 일반 사용자는 문서 작성 중 관리자 메뉴로 이동하지 않으며 필요 시 `확인 요청` Modal/Drawer로 처리한다. | G2 | — |
| V05-AC-22 | REVISE | REVIEW_REQUIRED/MAPPING_REQUIRED/INPUT_REQUIRED 등 미해결 필수 항목 또는 미검증 영역이 있으면 공식 승인·발행 차단. | G3 | G4 |

### 10.1 신규 및 유지 필수 시험
| ID | 주 게이트 | 후속/선행 확인 | 합격 기준 |
|---|---|---|---|
| V07-01 | G1 | W00 | 동봉 Word hash/59종·95위치 및 분할 run 재현; 원본/컴파일 후보 구분 |
| V07-02 | G1 | G3 | alias 원본 유지, 역할별 field ID, occurrence별 unique SDT, 재업로드 충돌 확인 |
| V07-03 | G2 | G3/G4 | 분석조건 9개 항목 및 단위 저장·조회·수정·출력·승계, 구조화 코드/농도 목록 |
| V07-04 | G2 | G3 | 표준품 두 표 20개 alias 역할별 원천 검증, 미등록 데이터 차단 |
| V07-05 | G3 | G1 | 시약/기기 표 헤더 1행·prototype 1행 확인, 빈 예시행 0, 0/1/N행·각주 보존 |
| V07-06 | G3 | G4 | Lot/CoA, 예정 규격, 비적용, 누락 구분 및 승인 snapshot 불변 |
| V07-07 | G1 | G3/G4 | 비표식 후보 탐지·분류·예외 승인·작성 메모 제거·공식 발행 차단 |
| V07-08 | G3 | G4 | 5.3 및 7~12 미해결 상태에서 공식 발행·정식 MVR 승계 차단, 격리 개발환경에서 렌더 검증 가능 |
| V07-09 | G4 | G5 | 승인된 전체 MVP 버전 선택 후 MVR 직접 입력/승계/재치환/차이·감사; 합성 fixture와 실제 승인 분리 |
| V07-10 | G2 | G4 | 신규 과제 템플릿 우선 선택, 보고서 기존 Project 재사용, 중복/위조/동시성 차단 |
| V07-11 | G4 | G5 | Audit I/U/D, 사용자/UTC/사유/이전값/신규값 검색·다운로드, 버전 비교·접근권한 |
| V07-12 | G3 | G4 | 원본/컴파일/생성본 hash, 목차/페이지 갱신, 미해결 표식·댓글 제거 |
| V071-01 | W00 | G0~G5 | W00 읽기 전용 조사 및 필수 산출물 제출 후 정지; 승인 전 코드/DDL/데이터 변경 0건, 승인 기록 없으면 다음 게이트 거부 |
| V071-02 | W00 | G0~G5 | 최소 권한·마스킹·집계·원본값 미기록, 접근 불가 UNVERIFIABLE; 비운영 합성 fixture 우선 |
| V071-03 | W00 | G0~G5 | 전체 AC 게이트 배정·시험 ID·증거·상태 계획, RETIRE 제외 및 누락/중복 ID 0건 |
| V071-04 | G1 | G3 | 기존 SDT 48개 검증·47개 신규 생성 대상 대조, alias 표시명 정규화·tag 충돌/중첩 검출, 95 occurrence 1:1 manifest |
| V071-05 | G1 | G3/G4 | 자리표시자 후보 전수 집계·P1/후속 분류·revision별 승인 예외·미해결 차단; 정상 고정 문구 보존 |
| V071-06 | G3 | G5 | Microsoft Word 검증 환경 및 페이지/TOC/표/머리글 비교 기록; 고정 32/34쪽을 합격 기준으로 사용하지 않음 |
| V071-07 | G5 | — | UAT/CSV/QA 준비물·잔여 범위·편차·승인 대기 기록; 에이전트 승인/전자서명/운영 전환 금지 |
| V071-08 | W00 | G0~G5 | handoff 및 승인 참조로 세션 재개; hash/commit/범위 불일치 시 HOLD; 게이트별 승인 없이 연속 실행 금지 |

| V072-01 | W00 | G1~G4 | HTML hash와 UX-LIST~UX-MASTER 화면별 As-Is/To-Be/route/권한/AC 차이 및 재사용 계획을 작성하고 승인 전 정지. |
| V072-02 | G2 | G4/G5 | 과제 목록→편집 직접 진입, 별도 Workspace 생성/경유 없음; MV/SA→적격 Template→기본정보 Modal; 부적격 선택 차단. |
| V072-03 | G2 | G4/G5 | 동일 Project 문서 탭, 기본정보+전체 목차 2영역, 공통 Draft 필드 수정 동기화, 미확정 TOC_ONLY 및 승인본 불변. |
| V072-04 | G3 | G4/G5 | Word 미리보기 기본 닫힘/우측 Drawer, 위치 강조/현재 또는 전체 선택, 닫기 후 목차·입력·포커스 복구; 미리보기와 공식 발행 구분, 시험 전용 상태·버튼 없음. |
| V072-05 | G1 | G5 | 관리자 4탭, 자동 스캔, 매핑·확정 필요·버전 탐색, 원본/생성본 구분, 일반 작성자 관리자 UI/API 차단. |
| V072-06 | G4 | G5 | 동일 과제 승인 계획서만 보고서 원천으로 선택, 강제 단계 없이 선택 승계/직접 입력/결과자료/검증, 승인 원천 불변 및 다른 Project 자동 대체 금지. |
| V072-07 | G2 | G3/G4/G5 | 새 브라우저 탭/창·개발용 설명/중복 버튼 없음, 메뉴명 도움말, 모달/Drawer/탭·목차 접근성·미저장 이탈·오류/409/422 복구. |
| V072-08 | G2 | G3 | 분석조건 구조화 입력·표준품 역할별 선택·시약/기기 N행 선택/제외를 관리자 메뉴 이동 없이 수행. |
| V072-09 | G5 | — | HTML 예비 검증과 실제 BDA UAT 구분, §7.11 승인된 목표·시나리오·사람 검증 증거 확보 전 정식 UAT/운영 승인 금지. |

### 10.1A v0.7.3 신규 수용 기준

| ID | 주 게이트 | 후속 | 수용 기준 |
|---|---|---|---|
| V073-01 | G0 | G1~G5 | Git 기준선·실제 지침 확인·branch/commit/diff·비밀정보 제외 및 사람 리뷰 증적 |
| V073-02 | G0 | G5 | DB 및 관련 파일 백업 hash, 별도 환경 restore·연결 참조 복원 성공 |
| V073-03 | G0 | G1~G5 | 테이블별 DROP/보존 allowlist, 미사용/설계변경·환경·승인/참조 증거; prefix 일괄 삭제 금지 |
| V073-04 | G0 | G1~G5 | 최초 운영 전 격리 개발용 과제 DROP/재생성에 기존 데이터 migration 불필요; canonical DDL 재현 및 FK/trigger/index/권한 검증 |
| V073-05 | G0 | G5 | 운영/실데이터/보존 대상 DROP 및 초기화 차단; 최초 운영 이후 개발 예외 종료 |
| V073-06 | G0 | G5 | 보존 데이터 및 파일 hash/건수·FK orphan 0·감사 hash chain과 참조 해석 검증, RESET 이벤트 보존 |
| V073-07 | G0 | G1~G4 | 포매터 독립 commit, Checkstyle/ArchUnit·단위/실 MariaDB 회귀시험 및 기존 실패 편차 |
| V073-08 | G0 | G1~G4 | MyBatis 중심 ADR 및 Mapper/Repository/typed record; JdbcTemplate 계열 예외는 필요성 입증·승인 및 범위 검증 |
| V073-09 | G0 | G1~G4 | 권한·감사·revision·오류·Clock 공통화; 감사 실패 원자 rollback/409/422/Project scope regression |
| V073-10 | G0 | G1~G4 | 구/중복 구현 및 전용 시험 상태·테이블·API·UI 제거 계획, 실제 제거과정 회귀 및 보존 대상 보호 |
| V073-11 | G0 | G1~G5 | DDL 실패 시 복원 시험; 자동 앱 migration/seed·운영 DDL 실행 차단 |
| V073-12 | G0 | — | G0 증적·사람 승인·STOP; W00 보고만으로 자동 진입 불가 |
| V073-13 | G1 | G5 | 실제 확정 template/mapping 데이터만 최초 운영 seed allowlist로 추출; 개발용 전체 초기화와 운영 정본 보호 구분 |
| V073-14 | G4 | G5 | 물리 통합 여부 무관 Draft/승인 Snapshot 분리, 승인본 직접 변경/삭제/상태 위조·타 Project 승계 차단 |
| V073-15 | G5 | — | 확정 템플릿/매핑 INSERT SQL, schema/파일 manifest/hash 및 FK/정본 참조 검증, 클린 DB 재현, 중복 적용 방지, 승인 위조 금지 |
| V073-16 | G5 | — | 운영 후보에서 시험 전용 테이블/데이터/상태·API/UI 부재; 미완성 발행 및 승계 차단, 실제 운영 적용/승인 미실행 |


### 10.2 AC 집계 및 검증 계획 계약
기존 201개 ID: KEEP 159, REVISE 37, RETIRE 5. V07 12개, V071 8개, V072 9개 및 V073 16개. 전체 246개 ID, 실행 대상 241개(폐기 5개 제외). 기존 230개 ID를 모두 보존한다.

| 주 게이트 | 실행 대상 AC 수 |
|---|---:|
| W00 | 21 |
| G0 | 12 |
| G1 | 73 |
| G2 | 47 |
| G3 | 48 |
| G4 | 27 |
| G5 | 13 |
| 합계 | 241 |

W00의 `ac_gate_map_and_verification_plan.md`는 이 배정을 시작점으로 사용한다. 실제 구현·테스트 ID·선행 의존·검증 환경·증거 위치·담당자·예상 공수·상태를 보완한다. 주 게이트 변경이 필요하면 근거·영향·대체 게이트를 제안하고 승인받는다. W00 주 게이트 AC는 조사/계획 결과로만 판정하며 구현 시험은 해당 승인된 후속 게이트에서 실행한다. 승인 전까지 모든 미실행 AC는 NOT_RUN이며 현재 문서 자체가 PASS 증거가 아니다. G5 승인 의존 AC는 QA/업무 담당자 증거가 없으면 BLOCKED/QA_HOLD로 유지한다.

## 11. 동봉 Word 인벤토리
파일: `BDA_MVP_Template_v0.7.docx`

SHA256: `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473`

총 95 위치, 59종(본문 91, 머리글 3, 바닥글 1). 기존 SDT 48개/고유 tag 48개, 미생성 SDT 47개, 기존 SDT alias 48개는 원문 토큰과 일치. 시약/기기 반복표 각각 헤더 1행+prototype 1행, 댓글 part 없음. v0.7.2에서 동봉 파일을 OOXML로 재검증한 결과를 그대로 계승했으며 실제 BDA 업로드/컴파일 성공 증거나 v0.7.3의 재검증 결과가 아니다. 원본 대비 표준품 20개 및 생체매질량 단위 1개 추가. 위치 번호는 0-based 진단용. `existing SDT`는 원본 tag, `compile SDT`는 컴파일 후보이며 아직 원본에 없다. §3.1에 따라 대조·정규화한다. 표 번호는 도구의 인덱스 기준에 따라 달라질 수 있으므로 안정 block_key와 헤더/문맥을 기준으로 식별한다.

**렌더링 기준:** 이전 보고의 LibreOffice 32쪽과 제공된 검토 의견의 34쪽은 서로 다르며 동일 환경에서 재현한 수치가 아니다. 이번 개정에서는 렌더를 재실행하지 않았다. 페이지 수를 고정 합격 기준에서 제외한다. G3에서 실제 Microsoft Word 버전, OS, 글꼴/대체 글꼴, 프린터/용지 설정, 렌더러, TOC/필드 갱신 여부, 원본/컴파일/생성본 hash와 페이지 수를 기록하고 페이지별 레이아웃·표·머리글/바닥글·쪽번호·잘림을 확인한다. Word 환경 접근 불가 시 BLOCKED로 기록하고 대체 렌더는 예비 증거로만 사용한다.

| part | 문단 | 표식 | tag | 상태 |
|---|---:|---|---|---|
| /word/document.xml | 1 | $$bda_study_document.status$$ | bda.binding.638abf6f6d4a5fb3be4e109bddf9571b | existing SDT |
| /word/document.xml | 3 | $$bda_project.analyte_name$$ | bda.binding.4382d9c513735794b42fda4b90cc3a17 | existing SDT |
| /word/document.xml | 3 | $$bda_project.matrix_code_revision_id$$ | bda.binding.3531d899299750af8b3b8666fda400fe | existing SDT |
| /word/document.xml | 3 | $$bda_project.species_code_revision_id$$ | bda.binding.2b60ea0f3af854549dd7e5698160d7dd | existing SDT |
| /word/document.xml | 5 | $$bda_project.study_no$$ | bda.binding.8e18b1570e435e8c8a929d10f0f0ba34 | existing SDT |
| /word/document.xml | 6 | $$bda_study_document.version_no$$ | bda.binding.135e01051376507a88e66c1201a1dc88 | existing SDT |
| /word/document.xml | 6 | $$bda_study_document.protocol_no$$ | bda.binding.2e0b245127415d43abfbaa4cdc53a86d | existing SDT |
| /word/document.xml | 10 | $$bda_organization.name_ko$$ | bda.binding.91a956b1660d5ff08dcc8dbfdcf1cbd8 | existing SDT |
| /word/document.xml | 14 | $$bda_organization.address_en$$ | bda.binding.40e137e547c85ec2857efffa9f16b43e | existing SDT |
| /word/document.xml | 14 | $$bda_organization.name_en$$ | bda.binding.4433ccce2fe55719b8fdedfd026291a6 | existing SDT |
| /word/document.xml | 15 | $$bda_organization.website$$ | bda.binding.b0ac53d24ee35e4780fd636eed60d582 | existing SDT |
| /word/document.xml | 15 | $$bda_organization.phone$$ | bda.binding.06e5a96a60de5c35bf8bce06d669576a | existing SDT |
| /word/document.xml | 20 | $$bda_organization.address$$ | bda.binding.edc4e76fb72d5f2f96f30d905bc7de89 | existing SDT |
| /word/document.xml | 20 | $$bda_organization.name_ko$$ | bda.binding.23bd7042a0e45d93819ddf0023a0d18f | existing SDT |
| /word/document.xml | 25 | $$bda_organization.name_ko$$ | bda.binding.a9421718b8665c39a1f222a6983b852e | existing SDT |
| /word/document.xml | 27 | $$분석책임자$$ | bda.binding.a24a8358e7495a76b9883832f8fce387 | compile SDT |
| /word/document.xml | 35 | $$bda_organization.name_ko$$ | bda.binding.439fffb135915ecfa2b9ea34eba01e05 | existing SDT |
| /word/document.xml | 37 | $$운영책임자$$ | bda.binding.0ee137b875035f208f0a9faf2d8d0230 | compile SDT |
| /word/document.xml | 43 | $$bda_project.analyte_name$$ | bda.binding.5c543522d4b95abf96cf0fac7367dac5 | existing SDT |
| /word/document.xml | 43 | $$bda_project.matrix_code_revision_id$$ | bda.binding.db06cf8e9577582c8a26635c32de02f6 | existing SDT |
| /word/document.xml | 43 | $$bda_project.species_code_revision_id$$ | bda.binding.d9865f4fd3aa57b1944ec2e94a84e9b5 | existing SDT |
| /word/document.xml | 46 | $$bda_project.analyte_name$$ | bda.binding.91d1554ab0e35b739aa9b1f50c28b771 | existing SDT |
| /word/document.xml | 46 | $$bda_project.matrix_code_revision_id$$ | bda.binding.bb51da3f2f3a5eb492de4748a8a718ba | existing SDT |
| /word/document.xml | 46 | $$bda_project.species_code_revision_id$$ | bda.binding.e64269fe241d5d30b755d104ad84a10f | existing SDT |
| /word/document.xml | 46 | $$bda_organization.name_ko$$ | bda.binding.a48ccb6c9e3f59db8681c4786f2bacdd | existing SDT |
| /word/document.xml | 48 | $$bda_project.analyte_name$$ | bda.binding.06c82ff5ef4f5e86af9817b6d5d4e72a | existing SDT |
| /word/document.xml | 48 | $$bda_project.matrix_code_revision_id$$ | bda.binding.e1a656e7186952c797f5046b03c4e163 | existing SDT |
| /word/document.xml | 48 | $$bda_project.species_code_revision_id$$ | bda.binding.5f688ed6e9d1551bbb120e2b18f853fc | existing SDT |
| /word/document.xml | 48 | $$bda_organization.name_ko$$ | bda.binding.9f1fe865b1345a6c8105d743ec4ff19e | existing SDT |
| /word/document.xml | 52 | $$분석책임자$$ | bda.binding.56f6f10cf98359b09c1f24acca45c1d4 | compile SDT |
| /word/document.xml | 54 | $$분석담당자$$ | bda.binding.3a07265cfe3f52909a41d7e79820d31e | compile SDT |
| /word/document.xml | 58 | $$분석개시일$$ | bda.binding.222e511fcccb5e5ab5b374fa35a5e8aa | compile SDT |
| /word/document.xml | 60 | $$실험개시_예정일$$ | bda.binding.be68e8a82a085bfd99322c05b8f413e6 | compile SDT |
| /word/document.xml | 62 | $$실험종료_예정일$$ | bda.binding.1fdefcf749bd508d86395bc25671d05e | compile SDT |
| /word/document.xml | 64 | $$분석종료_예정일$$ | bda.binding.77e5cfea1dcb5464a3c486c3fe5876df | compile SDT |
| /word/document.xml | 117 | $$bda_organization.name_ko$$ | bda.binding.1a3ad49f841d50d19173826dab4adefd | existing SDT |
| /word/document.xml | 117 | $$bda_project.analyte_name$$ | bda.binding.c80e76b70a2b5fc0abfbe478b3a9f8b7 | existing SDT |
| /word/document.xml | 117 | $$bda_project.matrix_code_revision_id$$ | bda.binding.dee07fba6e565062ad41183437d464cc | existing SDT |
| /word/document.xml | 117 | $$bda_project.species_code_revision_id$$ | bda.binding.08875966235f58a7b1d77234a9b69e0c | existing SDT |
| /word/document.xml | 118 | $$bda_project.analyte_name$$ | bda.binding.b45cdd5473945bbaa7768c1de7b6b576 | existing SDT |
| /word/document.xml | 118 | $$bda_project.matrix_code_revision_id$$ | bda.binding.434053b7e49154e895b381f165e15410 | existing SDT |
| /word/document.xml | 121 | $$bda_organization.name_ko$$ | bda.binding.9ec90c851f7e58aca546e55598283990 | existing SDT |
| /word/document.xml | 121 | $$bda_project.analyte_name$$ | bda.binding.66ecb6ff02ce57a48cf946a410bbe672 | existing SDT |
| /word/document.xml | 121 | $$bda_project.matrix_code_revision_id$$ | bda.binding.63aa78d01fb453d380a09d64ec5c1ec5 | existing SDT |
| /word/document.xml | 121 | $$bda_project.species_code_revision_id$$ | bda.binding.6af6bc4d00a75a80a7520d2453b2e99b | existing SDT |
| /word/document.xml | 122 | $$bda_project.analyte_name$$ | bda.binding.5ee1a3d011a656a19e4fe34eef20bc94 | existing SDT |
| /word/document.xml | 122 | $$bda_project.matrix_code_revision_id$$ | bda.binding.aed3c3111e5c538aa77eebb21dd697c1 | existing SDT |
| /word/document.xml | 126 | $$bda_project.analyte_name$$ | bda.binding.df737a58e7eb5519a54de094024e4c93 | existing SDT |
| /word/document.xml | 128 | $$내부표준물질$$ | bda.binding.e39763a694c85147bf358a6aba56c3c1 | compile SDT |
| /word/document.xml | 130 | $$bda_project.matrix_code_revision_id$$ | bda.binding.c89079e428c85bb9837b01360f411617 | existing SDT |
| /word/document.xml | 130 | $$bda_project.species_code_revision_id$$ | bda.binding.3cea0e95cc0c513d93797862972c2787 | existing SDT |
| /word/document.xml | 132 | $$bda_analysis_code_item_revision.output_en$$ | bda.binding.afa98d9e2d0350d8861b2922ff60bf1b | existing SDT |
| /word/document.xml | 134 | $$안정화제$$ | bda.binding.59dd2bc780c4553ca0a513fecb04aea8 | compile SDT |
| /word/document.xml | 136 | $$bda_analysis_code_item_revision.output_en$$ | bda.binding.69b293add0ca506486a839ee985b4e0e | existing SDT |
| /word/document.xml | 138 | $$분석방법$$ | bda.binding.d51b7c0a27ef5871855b78ca6b76bf76 | compile SDT |
| /word/document.xml | 139 | $$bda_project.matrix_code_revision_id$$ | bda.binding.b2058e772ae35fb8823de946d43bf137 | existing SDT |
| /word/document.xml | 140 | $$생체매질량_단위$$ | bda.binding.04b00a4545a9541baf87351f8095d2d4 | compile SDT |
| /word/document.xml | 140 | $$생체매질량$$ | bda.binding.858832224bb95566ae08782f409f0698 | compile SDT |
| /word/document.xml | 143 | $$회귀선및가중치$$ | bda.binding.4550259b061c5aa8b492e9ec16eb01d3 | compile SDT |
| /word/document.xml | 145 | $$정량$$ | bda.binding.4af5929222405802a2687e33ce3b7ef4 | compile SDT |
| /word/document.xml | 147 | $$bda_unit.symbol$$ | bda.binding.eee3eedc26bb581db66f970c8ce905e0 | existing SDT |
| /word/document.xml | 149 | $$검량범위$$ | bda.binding.657c927c7ea85dcfa72f0704480cefea | compile SDT |
| /word/document.xml | 151 | $$품질관리시료$$ | bda.binding.1f22ee38cfa55f70980ea8d52daba522 | compile SDT |
| /word/document.xml | 157 | $$표준품_물질명$$ | bda.binding.9112c7193702599aa6dab84a52c94f8a | compile SDT |
| /word/document.xml | 159 | $$표준품_CASNO$$ | bda.binding.d3ce58d8c81e58f0af93450d2d2afdb2 | compile SDT |
| /word/document.xml | 161 | $$표준품_Lot번호$$ | bda.binding.58447b185bb55629b2ada2dddd2cdbf1 | compile SDT |
| /word/document.xml | 163 | $$표준품_순도및수분$$ | bda.binding.cd490168ff555114a54c627f75430c18 | compile SDT |
| /word/document.xml | 165 | $$표준품_구조및분자식$$ | bda.binding.a7c034b005c95551b84dd01b88d41c87 | compile SDT |
| /word/document.xml | 167 | $$표준품_분자량$$ | bda.binding.60eb1a4b097c55a0b62214f69c63c771 | compile SDT |
| /word/document.xml | 169 | $$표준품_보관조건$$ | bda.binding.e5d544c5bd6758a090d98458796eee7c | compile SDT |
| /word/document.xml | 171 | $$표준품_제조사$$ | bda.binding.82b7e603c42f54eb956c82264b21ccbb | compile SDT |
| /word/document.xml | 173 | $$표준품_CoA발급처$$ | bda.binding.e44850d36618539a859dfcc4bfb46af8 | compile SDT |
| /word/document.xml | 175 | $$표준품_유효기간$$ | bda.binding.e44b5cdbd2255d778c7fb6ddf6304019 | compile SDT |
| /word/document.xml | 178 | $$내부표준품_물질명$$ | bda.binding.4fe86eb8b97e5a6f93676cacdbb92f09 | compile SDT |
| /word/document.xml | 180 | $$내부표준품_CASNO$$ | bda.binding.1e1e736083495f60ac3e86faeb5640d0 | compile SDT |
| /word/document.xml | 182 | $$내부표준품_Lot번호$$ | bda.binding.a1105a3658425ba7ba164a956e03f42f | compile SDT |
| /word/document.xml | 184 | $$내부표준품_순도및수분$$ | bda.binding.dd14be8f703b50be983f9e300e2ee3ce | compile SDT |
| /word/document.xml | 186 | $$내부표준품_구조및분자식$$ | bda.binding.93755efcb8955c96af00aa963f00aa9c | compile SDT |
| /word/document.xml | 188 | $$내부표준품_분자량$$ | bda.binding.abdea1ef79755d89b599a7943c618807 | compile SDT |
| /word/document.xml | 190 | $$내부표준품_보관조건$$ | bda.binding.b1f9f707ea8c54e480efc7a8b4ef0c16 | compile SDT |
| /word/document.xml | 192 | $$내부표준품_제조사$$ | bda.binding.165586c4c5e456e689237cc13dda1ad8 | compile SDT |
| /word/document.xml | 194 | $$내부표준품_CoA발급처$$ | bda.binding.c12b1319b6af5ec9ac595e97818c55f3 | compile SDT |
| /word/document.xml | 196 | $$내부표준품_유효기간$$ | bda.binding.e66899bccaef5713ba5a2d6e2eafeb5f | compile SDT |
| /word/document.xml | 202 | {%repeat=시약명%} | bda.binding.681f9165f03157f892db2d9a12dc24e8 | compile SDT |
| /word/document.xml | 203 | {%repeat=시약_CASNO%} | bda.binding.3cdf61768bc55e45b3b351a898974019 | compile SDT |
| /word/document.xml | 204 | {%repeat=시약_사양%} | bda.binding.623f1d87e3af5793a7a2b2ac723aad42 | compile SDT |
| /word/document.xml | 205 | {%repeat=시약_제조사%} | bda.binding.e0b072c81da35ecb9032009188f49990 | compile SDT |
| /word/document.xml | 225 | {%repeat=기기명%} | bda.binding.4c7ef959d541557badb108bf3d593254 | compile SDT |
| /word/document.xml | 226 | {%repeat=기기_모델명%} | bda.binding.ca3b829b9c6b5e1badb2269feb5c79fc | compile SDT |
| /word/document.xml | 227 | {%repeat=기기_제조사%} | bda.binding.d006bcf68ea656e5a4ecf5874145e0a9 | compile SDT |
| /word/document.xml | 228 | {%repeat=기기_제조국가%} | bda.binding.6a938e291a905e7c94280700d3fcd6c6 | compile SDT |
| /word/header1.xml | 0 | $$bda_study_document.version_no$$ | bda.binding.3569ca99d5775a04b61c8212e82fdac0 | compile SDT |
| /word/header1.xml | 0 | $$bda_study_document.protocol_no$$ | bda.binding.2a4f61a982f15f4ea6f697591e6d7a87 | existing SDT |
| /word/header1.xml | 1 | $$bda_project.analyte_name$$ | bda.binding.2e4f8377988c51e18f3f224de78d11c0 | compile SDT |
| /word/footer1.xml | 1 | $$bda_organization.name_en$$ | bda.binding.1e5f78bb4d67542ea120e3d43f61b53d | existing SDT |

## 12. 개발 에이전트 전달 지시 (Codex/Claude Code 공통)

### 12.1 최초 요청 — W00 전용

```text
BDA_v0.7.3_Standalone_Integrated_Final.md를 유일한 개발 기준선으로 적용하고,
BDA_MVP_Template_v0.7.docx의 SHA-256을 명세 §11과 대조한다.
BDA_UIUX_Offline_Preview_v0.7.2.html의 SHA-256을 §0과 대조하고 §7.3의 화면 계약을 적용한다.
이전 MD는 필요하지 않다. 저장소의 실제 AGENTS.md/CLAUDE.md 등 지침을 확인한다.

이번 요청은 W00만 수행한다. §2.2~2.4의 읽기 전용·데이터 최소화 규칙을 준수한다.
소스·DB schema·권한·UI·기존 기능을 조사하고 REUSE/MODIFY/ADD/REMOVE/NO_CHANGE를 제안한다.
실제 데이터는 승인된 읽기 전용 계정/마스킹 추출본에서 건수·형식 등 최소 집계만 확인한다.
§2.6~2.10에 따라 MyBatis 현황, 기존 시험 경로 및 DROP/보존 후보, 최초 운영 INSERT SQL 계획을 추가 조사한다.
원본 검체·개인정보·시험번호·비밀값을 보고서/로그/AI 입력에 복사하지 않는다.
접근 불가 항목은 UNVERIFIABLE/BLOCKED로 기록한다. 없는 컬럼은 확인 필요로 둔다.
코드·설정·DDL·migration·운영/시험 데이터·권한·템플릿 변경, 자동 seed, 배포를 금지한다.

저장소 docs/bda/v0.7.3/W00/에 W00_report.md, change_targets.csv,
db_change_proposal.md, ac_gate_map_and_verification_plan.md,
template_findings_inventory.csv, uiux_gap_analysis.md 및 §2.4 공통 산출물을 작성한다.
HTML의 화면 ID별 현행 route/화면/버튼/탭/권한 차이와 재사용·수정·신규 계획을 작성한다.
§10 전체 246개 ID를 대조하고 RETIRE 5개를 제외한 241개 실행 대상의 게이트/시험/증거 계획을 작성한다.
실제 스키마·FK·역할별 selector, SDT 48/47, 비표식 후보, 분석조건/표준품 모델,
시약·기기 반복, 공식 발행 차단, 기존 기능 재사용, 변경 위험 및 잔여 공수를 확인한다.

보고서와 승인 요청을 제출한 뒤 반드시 정지한다.
사용자/개발책임자의 명시적 승인 및 필요한 QA/업무 승인 전 G0를 시작하지 않는다.
```

### 12.1A G0 전용 요청

```text
v0.7.3 기준선과 W00 결과·승인 기록·실제 환경을 확인하고 G0 승인 범위만 수행한다.
§2.6~2.9를 적용한다. Git 기준선, 회귀시험 환경, 정적 검사 및 MyBatis ADR, 보존/삭제 목록을 준비한다.
초기화/DROP은 승인된 개발·시험 DB의 allowlist에 대해서만 백업·복원 시험 후 실행한다.
설계 변경으로 폐기 가능한 과제 테이블은 기존 데이터를 이관하지 않고 DROP/재생성한다.
기존 사용자·권한·공통 마스터·감사·실제 기록 및 승인 원천은 보호한다.
공통 컴포넌트는 기능 변경과 분리해 정리하고 구 경로 제거 목록을 확정한다.
G0 결과, 신규 AC 시험 증거, handoff, approval_request를 작성하고 STOP한다.
```

### 12.2 후속 요청 — 한 게이트씩

```text
직전 게이트 handoff.md, 실제 승인 기록, AC 결과 및 현재 기준선/Template/HTML hash를 확인한다.
이번 요청은 승인된 [G1/G2/G3/G4 중 하나] 범위만 수행한다.
승인된 환경·파일·DDL 범위를 벗어나면 HOLD 후 별도 승인 요청한다.
실제 구현과 합성 fixture 시험, AC별 증거, 실패/편차, §2.8 DROP/재생성 또는 migration 및 복원(해당 시)을 기록한다.
§7.3 화면 계약과 해당 V072/V073 AC를 실제 UI에서 검증하고 uiux_verification.md에 기록한다.
§2.4의 해당 게이트 산출물 및 handoff.md, approval_request.md를 작성하고 정지한다.
다음 게이트를 자동 실행하지 않는다. 실제 문서 승인·전자서명·운영 배포는 수행하지 않는다.
```

### 12.3 G5 요청 — 준비 및 격리 재현 검증 한정

```text
G5는 §2.9 최초 운영 INSERT SQL 및 seed manifest/정리·재현 시험 증적, 후속 범위 결정자료, UAT 계획, CSV/RTM 및 증거 인덱스, 편차·잔여시험,
QA 운영 승인 체크리스트를 작성한다. 승인된 격리 환경에서 clean schema/INSERT SQL 재현 및 테스트 데이터 잔존 0을 검증한다. 합성 데이터 기반 예비시험과 정식 UAT를 구분한다.
MVP/MVR 완료 이후 SAP/SAR Workspace 구조 결정 요청을 제출한다.
후속 개발은 별도 승인된 작업 단위로만 진행한다.
정식 UAT·CSV 평가·업무/QA 승인·전자서명·운영 전환은 권한 있는 사람이 수행한다.
준비물 제출 후 정지하고 승인 미완료는 QA_HOLD로 유지한다.
```

## 13. 이번 개정의 검증 범위 및 미결 사항

- v0.7.2 및 이전 개정에서 검증한 실제 동봉 Word SHA-256, 표식 95위치/59종, 본문/헤더/푸터 91/3/1, SDT 48개 및 tag 집합, 미생성 47개, 반복표 2행 구조, 댓글 part 부재를 OOXML로 확인했다. Word 원본은 변경하지 않았다.
- v0.7.2에서 기존 201개 AC ID 및 V07 12개·V071 8개를 보존하고 UI 관련 기존 AC 5개를 수정, V072 9개를 추가했다. v0.7.3에서는 기존 ID를 전수 유지하고 변경된 시험 기준 및 V073 AC를 반영했다. §10의 게이트 배정은 개발 계획의 초기 기준이며 실제 시험 ID/환경/증거는 W00에서 확정한다.
- 현재 시스템 소스/실제 DB/운영 데이터에 접근하지 않았다. 실제 BDA 업로드·컴파일·Word 렌더·기능 시험·QA 승인은 미수행이다. W00/G1/G3 및 사람 승인으로 검증해야 한다. 페이지 수 및 비표식 후보 총량은 미확정이다.
- 코드 승인 완료 후 개정 허용 정책을 §7.1.7과 PRJ03-AC-09에 일치시켰다. 기존 구현이 다를 경우 W00에서 영향 및 이관 방안을 제출한다. 업무 범위 확대 또는 운영 전환을 승인한 것으로 해석하지 않는다.

- v0.7.2에서 Word SHA-256 일치를 확인하고 기존 §11의 95행 인벤토리를 HTML에 내장했다. HTML은 JavaScript 구문 검사 및 Chromium의 인라인 HTML 로딩 방식으로 유형→템플릿→등록, 공통값 동기화, 후속 목차, 시약 선택/미리보기, 미승인 보고서 차단, 승인 예시의 보고서 분리/선택 승계, 관리자 매핑/후보 분류를 시험했다. 해당 시나리오에서 JS 오류 및 외부 HTTP 요청은 없었다. 검증 환경의 file:// 접근 제한 때문에 로컬 파일 직접 열기는 재현하지 못했다. 실제 사용자의 브라우저 및 BDA 운영 환경은 W00 이후 확인한다. 시안은 실제 DB/서버/Word 렌더/업로드·다운로드·전자서명/QA 승인/전체 감사 및 버전 비교 구현이 아니다.

- v0.7.3은 두 v0.7.2 MD를 통합하고 사용자 확정 정책을 전 게이트·상태·API·AC에 반영한 신규 개발 기준선이다. 원본 두 파일은 이력으로 보존한다. HTML/Word는 변경하지 않았으며 이번 작성에서 실제 원본 파일 hash 재계산, 소스/DB 실행, DDL·INSERT SQL 실행, 업무/QA 승인은 하지 않았다. 45목차/248블록/362후보(P1 47) 및 기존 물리명·도구/버전은 W00 재현 전 미확정이다. 최초 운영 SQL은 확정된 실제 스키마·템플릿·매핑을 확보하기 전 작성·실행한 것으로 간주하지 않는다.

# v0.7.2 기준선 전환 검토 — G1-1 As-Is 재평가

2026-12-08 KST. 사용자 요청 범위는 G1 1차 개발·로컬 반영 검토와 다음 개발 제안이다. **REVIEW_READY_LIMITED / 전체 W00·G1 HOLD / STOP**. 이번에는 읽기 전용 조사 및 산출물만 작성했다. 이전 작업을 소급 취소하거나 초기화를 반복하지 않는다.

## 1. 기준선·환경

새 v0.7.2 MD만 업무/DB/API/보안/승인/Audit 정본, 새 HTML은 UX 참조, Word v0.7은 원본·매핑 기준이다. [UI/UX 차이 분석](uiux_gap_analysis.md) §1과 [증거](review_evidence.json)에 hash/범위/제약을 기록했다. 소스375파일 fingerprint가 G1 인계와 일치하고 과거 제출 manifest21파일을 검증했다. Git 저장소가 없어 commit은 N/A다. Windows/PowerShell, cwd `D:/WORKSPACE/bda`, 기준일2026-12-08 KST.

AGENTS.md/CLAUDE.md는 workspace와 D:/WORKSPACE, D:/ 상위에서 발견되지 않았다. 내부 V071 클래스/저장 contract는 호환 식별자이며 이전 MD의 계속 적용을 뜻하지 않는다. 설정의 비밀값을 보고서로 복사하지 않았다.

## 2. G1 소스·DB 증적 판정

| 영역 | 현재 조사 판정 | 근거·잔여 |
|---|---|---|
| 파서/인벤토리·구조/검토 목록 | IMPLEMENTED (기술 기반) | TemplateMarkerSyntax/TemplateV071Inventory/Service/Controller 및 template-structure.html. 업무 매핑 완료와 다름 |
| SDT compiler | PARTIAL | 기존48/신규47 처리 기반·합성 fixture; 실제95개 verified binding+DB manifest 연결 미완성 |
| 로컬 migration/reset/등록 | 과거 적용 증적 확인, 현재 DB UNVERIFIABLE | 기존 V46/root0/FK374·고아0/trigger66/보호28, 95/59·후보362 DRAFT/확정0. [기존 DB 검증](../../v0.7.1/G1/db_migration_verification.md) |
| 과제 등록/작성 | REWORK_REQUIRED | workspace 경유·Template 후선택·별도 문서 생성. 검색/폼/권한·상태 유지 재사용 가능 |
| 템플릿 관리/매핑 | PARTIAL/REWORK_REQUIRED | 구조·검색/재스캔 있음. 4탭·검토/확정·웹 upload 자동scan 미완성 |
| 기관/사용자/코드/자재 | PARTIAL | CRUD/lot/revision/use 재사용. 실제 화면/현재DB 미검증. 코드 승인 revision/UNIT 정본 차이 |
| Word 페이지·좌표 | PARTIAL | 서비스/job/이미지/box 기반. 실제 출력/95 manifest/Drawer는 G3 |
| 승인/MVR·감사/비교 | PARTIAL | TEST_ONLY 비교/부분 원천·checkpoint·감사 기반. 정식 승인 원천/승계·통합 비교/export는 G4 |
| 공통 운영 | NO_CHANGE 제안 | 로그인/사용자·서명/메뉴/권한/공지/접속·감사/AI 유지 |

기존 테스트27 PASS/0FAIL·Eclipse411파일 비교는 **당시 증거**다. 이번에는 테스트/Gradle/Flyway/DB/앱 HTTP를 실행하지 않았다. 현재 실행 앱에 이 빌드가 반영됐는지 미확인이다.

## 3. 화면과 데이터 구조 재사용

[uiux_gap_analysis.md](uiux_gap_analysis.md)에 UX-LIST/REG/EDIT/PICK/PREVIEW/IMPORT/HISTORY/TEMPLATE/MASTER 9개를 대조했다. 목록→직접 작성, Template 우선 등록 Modal·원자 생성, 같은 Project 문서 탭·2영역, 필요 시 Drawer, 관리자4탭, 같은 브라우저 탭·입력/포커스 유지가 핵심 변경이다. HTML의 메모리 데이터·role switch·승인 예시/모의 Word·JS 저장을 운영으로 옮기지 않는다. 시안의 메뉴 그룹/CSS를 이유로 기존 운영 기능을 제거하지 않는다.

[change_targets.csv](change_targets.csv)에 REUSE/MODIFY/ADD/NO_CHANGE와 게이트/영향/의존을, [screen_route_inventory.csv](screen_route_inventory.csv)에 route/버튼/권한/AC/검증 한계를, [schema_reuse_crosswalk.csv](schema_reuse_crosswalk.csv)에 물리 구조의 source 근거를 기록했다. 실제 컬럼/FK가 지금 적용·정합하다는 주장은 하지 않는다. [db_change_proposal.md](db_change_proposal.md)는 현행→목표·보존/이관/rollback 제안이며 DDL 실행문을 적용하지 않았다.

## 4. Word·매핑·자리표시자

동일 Word hash에 연결된 G1 인벤토리를 재사용한다. 45목차/248블록, scalar87+repeat cell8=95발생/59종, 본문91/헤더3/푸터1. 기존SDT48/미생성47, split-run70, compound0, 문법오류0/위험표식0. 후보362는 P1 47/후속315로 검토 범위를 나눈 것이며 승인 의미가 아니다.

후보: ASTERISK197, BRACKET64, DATE_EXAMPLE2, DATE_LITERAL1, ORGANIZATION_LITERAL1, OR_CHOICE26, SLASH_CONTEXT71. [template_findings_inventory.csv](template_findings_inventory.csv)는 실제 Java anchor/fingerprint 기반457행(표식95+후보362)을 보존하고 원문은 새로 마스킹했다. 원문 개인정보/시험값을 새로 복사하지 않았으며 자동 CONFIRMED/STATIC_APPROVED/RESOLVED를 하지 않았다. Word 시각/전체 페이지·0/1/N 출력은 재검증하지 않았다.

문법/NFC/exact lookup·원본 보존·source/compiled 분리는 재사용한다. 실제 source/display/FK·역할/selector/cardinality·catalog revision 확인 및 95개 1:1 SDT manifest 영속화는 다음 G1이다. ID를 성명/기관명/코드 표시값과 혼동하거나 JSON에 있다는 이유로 자동 매핑하지 않는다.

## 5. AC 검증 계획 및 제약

새 MD 전체 230개 ID: KEEP 162 / REVISE 34 / RETIRE 5 / 추가 29. 실행 225개이며 W00 21 / G1 72 / G2 47 / G3 48 / G4 26 / G5 11개다. [계획](ac_gate_map_and_verification_plan.md)과 [결과](ac_results.csv)는 과거 PASS를 이월하지 않는다. W00 PASS는 조사/계획 확인만, 실제 UI/DB/Word 실행 조사는 BLOCKED, 후속 구현은 NOT_RUN이다.

- BLOCKED-UI: 사용자 직접 확인 방침에 따라 현행 앱 브라우저/viewport/역할·Modal/Drawer 동작 미관측.
- BLOCKED-REF: HTML file URL 브라우저 정책 차단, 우회 없이 원문 분석만 수행.
- BLOCKED-DB: 승인된 RO/마스킹 스키마 미확인, 기존 관리자 local 설정으로 조사하지 않음. 현재 행/컬럼/FK·사용 이력 추측 금지.
- QA_HOLD: 회사 SOP·직무분리/자기 승인, 업무/QA 증거, UAT 목표/Word 검증 환경·변경관리. 사람 승인을 생성하지 않음.

빈 테이블을 미사용으로 추정해 삭제하지 않았다. 이전 reset/등록을 반복하지 않았고 원본/공통 운영/일반 감사·마스터를 변경하지 않았다.

## 6. 다음 제안·정지

다음은 [G1-2 관리자4탭 + 실제 매핑/후보·manifest](next_development_plan.md)다. G1 코드 승인/UNIT·capability 잔여 후 G2 통합작성·typed 입력, G3 실제 Word Drawer/N행, G4 공식 승인/MVR·이력, G5 사람 UAT/CSV 준비로 간다. 예비 공수·위험/종료조건은 같은 계획서에 있다.

[승인 요청](approval_request.md)은 다음 범위의 검토 요청이며 승인 기록이 아니다. 이번 요청은 검토이므로 코드·DDL·설정·권한·데이터·템플릿·앱 프로세스 변경 없이 **STOP**한다.

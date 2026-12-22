# BDA 최종 통합 현황·시스템·데이터 정의서

작성일: 2026-12-14 (Asia/Seoul)  
대상: `D:/WORKSPACE/bda`, `claude/bda-w00`, 조사 시작 commit `4a370dc`  
성격: 현재 구현·실 DB 정의·검토 결과·남은 개발을 합친 최종 문서. 운영 승인서나 새로운 개발 기준선 승인서는 아니다.

## 0. 읽는 방법과 근거

이 문서는 첨부한 **BDA 진행 현황 및 남은 개발**을 현재 소스와 대조하여 보완했다. 최초 조사와 변경 후 확인은 `bda/application-local.yaml` 설정을 메모리에서 읽어 MariaDB SELECT 전용 트랜잭션으로 수행했다. 계정·비밀번호·접속 문자열, 사용자 개인정보, 시험 원자료, 문서 입력값을 보고서에 싣지 않았다. 최초 조사에서는 SELECT만 수행했다. 이번 사용자 요청 범위에서 V52 메타데이터 보정·95건 기술 매핑 확정 및 UI/입력 서비스를 보완했다. 설정·계정 권한·DDL·기존 과제/승인/파일 데이터는 변경하지 않았다. 첨부 문서 안의 개발·초기화 지시문은 검토 자료로 읽었으며 이번 문서 작성 권한으로 실행하지 않았다.

업무·보안 정본은 저장소에 확보한 **BDA_v0.7.3_Standalone_Integrated_Final.md**, UI 참조는 v0.7.2 HTML, MVP 양식은 v0.7 Word다. 이전 MD를 규범 기준으로 병행 적용하지 않는다. 현황 기록과 목표 요구를 분리하며 실제 코드가 목표를 충족하지 못한 항목은 미완료·편차로 표시한다.

확인 수준을 다음과 같이 분리한다.

| 구분 | 의미 |
|---|---|
| LIVE-DB | 이번 로컬 MariaDB 읽기 전용 트랜잭션에서 확인한 메타데이터·집계 |
| SOURCE | 현재 Java·SQL·Thymeleaf·CSS·JS 정적 소스에서 확인 |
| ISOLATED | 실제 업무 DB와 분리한 H2 메모리 DB 재구성·회귀 결과(기존 상세 스키마 덤프 V51, 이번 테스트 V52) |
| HISTORY | 첨부·기존 개발 보고서의 당시 기록. 이번에 같은 시험을 수행했다는 뜻이 아님 |
| PROPOSED | 다음 개발·정책 제안. 미구현·미승인 |
| UNVERIFIED | 브라우저·Word 시각 검사·실제 업무 흐름 등 이번에 확인하지 않은 부분 |

실행 환경의 빌드가 조사한 소스와 일치하는지, 각 화면이 정상 동작하는지는 아직 별도 확인 대상이다. 애플리케이션을 기동·재시작하거나 사용자의 화면을 조작하지 않았다. 이번 Word 검토는 OOXML 구조·표식·해시 검사이며 페이지별 시각 검수는 아니다.

바로가기: [전체 테이블 정의](#schema) · [전체 필드 사전](#fields) · [매핑 원천 규칙](#source-rules) · [전체 AC](#acceptance)

목차: §1 현황·정정 / §2 구성·기능 / §3 데이터 소유권 / §4 권한·승인·감사 / §5 Word·매핑 / §6 UI/UX / §7 남은 개발·결정·검증 / §8 전체 테이블 / §9 전체 필드 / §10 원천 규칙 / §11 트리거 / §12 HTTP / §13 초기 코드 / §14 AC / §15 이력·지문 / §16 작성 검증.

## 0A. v0.7.3 재검토와 적용 판정 — 2026-12-14

본 통합 정의서의 **규범 기준은 v0.7.3**이다. UI/UX 참조는 v0.7.2 HTML, Word는 MVP v0.7 원본을 유지한다. 현행 테이블·코드가 목표 모델과 다르면 구현 사실(As-Is)과 목표 요구(To-Be)를 분리한다. 테이블 정의에 존재한다고 목표 정책까지 충족한 것은 아니다.

확인한 v0.7.3 사본: `D:/00. DCT-DTx/0-0. BDA 시스템/bak/BDA_v0.7.3_Standalone_Integrated_Final.md`, SHA-256 `9c8e9ed78b9b8ef4493a83f27197971c52049921bed4b5df549413c18f51441d`. 저장소 `docs/bda/v0.7.3/BDA_v0.7.3_Standalone_Integrated_Final.md`에 동일 바이트로 보관했다. 종전 ‘v0.7.3 정본을 확인하지 못함’은 당시 조사 한계였으며 이번 정의서의 기준으로 유지하지 않는다. 사용자가 말한 공유폴더의 별도 원본과의 위치 동일성까지 추정하지 않는다.

### 검토 의견별 처리

| 지적 | 판정 | 정정·조치 |
|---|---|---|
| v0.7.3·G0·DROP·seed·시험 전용 폐지 누락 | 타당 | 아래 계약과 §14 전체 AC에 통합. G0 자동 승인·DROP 실행·운영 seed 적용은 하지 않음 |
| MyBatis와 JdbcTemplate 충돌 | 타당 | 목표는 MyBatis. 현재는 JdbcTemplate이며 승인된 예외 ADR을 확인하지 못함. 예외·점진 전환 검토서를 PROPOSED로 관리; 기존 코드 존재를 승인 근거로 삼지 않음 |
| AC 개수·문구 | 타당 | v0.7.3 원문 246 ID, RETIRE 5 제외 실행 241로 교체. V073 16개와 기존 변경 문구를 모두 반영. 종전 생성기의 실제 고유 ID는 230개였음 |
| 상태 대응표 누락 | 타당 | 문서·템플릿·매핑·자리표시자 분류를 아래 표로 분리 |
| REVIEW 편집 정책 미결 표현 | 타당 | ‘REVIEW Working Draft 편집 허용’은 업무 결정으로 기록. 현재 DRAFT 전용 UI/API는 구현 편차이며 정책 자체가 미결인 것은 아님. 제출 snapshot 불변·재제출 조건은 아래 설계로 관리 |
| 추가 88 필드 출처·중복 | 타당 | 초기 118과 실제 206을 구분. 이력 카탈로그와 현재 스키마·안정 ID로 추적하고 출처 확인 불가를 숨기지 않음. 무단 삭제/ID 재할당 금지; 분석방법 1개는 V52에서 정식 원천 보완 |
| 없는 테이블 경로 4개 | 메타데이터 오류는 타당 | 종전 RICH_TEXT_SNAPSHOT 어댑터는 가상 경로를 실제 resolved_text로 변환했지만 physical_source_path 명칭과 불일치. V52에서 실제 `bda_study_field.resolved_text`로 정정하며 기존 ID·과거 catalog는 보존 |
| 40 규칙 대 V48 37 검사 | 현행 소스 기준 일부 정정 | 현재 V48은 37 하드코딩이 아니라 `TemplateSourceRules.all().size()`와 갱신 수를 대조. 기존 40 규칙을 수정하지 않고 V52 분석방법 1개를 별도 런타임 레지스트리에 추가(운영 41). 실제 DB metadata와 각 규칙을 대조하며 언제 생성됐는지 증거 없는 소급 주장은 하지 않음 |
| MariaDB 전용 project17_code_use_delete | 일부 정정 | 이름이 같은 H2 트리거는 없으나 AnalysisCodeSqlGuard→AnalysisCodeUsage.used가 bda_project_code_use를 검사해 논리 삭제를 차단한다. 기존 H2 ProjectRegistryTest의 사용 중 코드 삭제 거부도 통과. MariaDB BEFORE UPDATE의 PROJECT_CODE_IN_USE와 H2 CODE_IN_USE 오류·경합 동등성은 별도 |
| BAP/BAR 설명의 MVR 참조 | 타당 | DB의 BAP 설명에 남은 승인 MVR 참조를 V52에서 제거. MV→MVP/MVR, 독립 SA→SAP/SAR만 사용 |
| 분석개시일 결정 연결 누락 | 타당 | MVP의 ‘분석개시일’ 표식은 계획일과 같은 원천(`schedule.ANALYSIS_START.planned`). 실제일을 덮어쓰는 결정이 아님. legacy Study NULL 대 계획일 불일치는 저장 투영 편차이며 업무 날짜를 임의 수정하지 않음 |
| 세분 역할·저장·감사 체인·LEGACY·출처·분석방법·Part 11 | 타당 | 아래 목표 정책·구현 차이를 명시. 관련 법규 적용 여부나 업무/QA 승인을 에이전트가 확정하지 않음 |
| Markdown 표·반복 13.L·WITHDRAWN | 타당 | 모든 표 행 사이 공백 제거, 코드 사전 소제목 고유 번호, 철회 상태와 구현 여부 구분 |

### 규범 상태와 실제 저장 상태 대응

| 영역 | v0.7.3 규범 상태 | 실제 상태·표현 | 구현·판정 |
|---|---|---|---|
| 문서 | DRAFT | DRAFT | 작성 중 가변 Working Draft |
| 문서 | IN_REVIEW | REVIEW | 제출 snapshot은 고정. Working Draft 편집 정책은 아래 계약으로 정합화 필요 |
| 문서 | DOCUMENT_APPROVED | APPROVED | 시스템 문서 승인 기록. 전자서명·공식 발행과 다름 |
| 문서 | SIGNED / ISSUED | 대응 상태 없음 | 자필 서명 이미지 등록이나 APPROVED를 대신 사용하지 않음. 후속 개발·QA 대상 |
| 문서 | RETIRED / SUPERSEDED | SUPERSEDED(새 버전 대체) | 독립 RETIRED·승인 취소 정책은 별도. 두 개념을 무음 통합하지 않음 |
| 문서 | 철회 | WITHDRAWN | 코드 사전에는 존재. 실제 철회 API/권한/사유/전이 완성은 확인되지 않음 |
| 템플릿 | MAPPED_APPROVED + ACTIVE | status/mapping_approval_state/lifecycle_state/매핑 범위·해시·적격성 플래그 | 문자열 하나가 아닌 조합. occurrence 95 CONFIRMED는 기술 확인이며 MAPPED_APPROVED 업무 승인 아님 |
| 필드 위치 | 미확정 / 확정 | REVIEW_REQUIRED / CONFIRMED + semantic_confirmed | Field ID·catalog revision·selector·원천 검증 증거와 연결 |
| 후보 문안 | STATIC_APPROVED | 목표 분류, 현행 일반 classify에서 허용하지 않음 | 업무/QA의 정적 문안 승인 절차 필요. 자동 기술 매핑으로 생성하지 않음 |
| 후보 문안 | AUTHOR_NOTE | 분류 저장 지원 | 작성 메모 후보 분류와 실제 작업본 제거·업무 확인을 구분 |
| 후보 문안 | REVIEW_REQUIRED / MAPPING_REQUIRED / INPUT_REQUIRED | 현행 분류 지원 | 필수 미결이면 공식 승인·발행 차단 |
| 값 | UNSET / NA / VALUE | UNSET / NOT_APPLICABLE / VALUE | 매핑·문서 승인 상태와 별개 |

철회 전이의 목표는 DRAFT/IN_REVIEW에서 권한·사유·revision·감사를 갖춘 WITHDRAWN이다. APPROVED 문서의 철회/무효화는 승인 기록을 변경하는 단순 UPDATE로 처리하지 않고 별도 통제 이벤트·후속 개정·QA 정책으로 설계한다. 이 전이를 현재 사용 가능한 기능으로 표시하지 않는다.

### REVIEW Working Draft와 제출 snapshot

업무 확정: REVIEW라는 이유만으로 **Working Draft 전체를 잠그지 않는다**. 현행 작성 UI·DocumentAutomationService의 DRAFT 전용 저장 제한은 이를 아직 충족하지 못한다. 이번 매핑·입력 일원화 요청으로 승인 상태 API를 임의 해제하지 않는다.

후속 구현 계약: 제출 시 `submitted_working_revision + snapshot ID/hash + template/compile/catalog revision`을 고정한다. REVIEW 중 편집은 Working revision과 delta Audit만 증가시키고 제출 snapshot·승인 기록을 수정하지 않는다. 제출 이후 편집을 ‘재검토 필요’로 표시하고 기존 승인 요청과 연결한다. **현재 Working revision과 제출 revision이 다르면 승인 API는 409 REVIEW_BASELINE_STALE로 거부**한다. 작성자는 현재 Working Draft를 새 snapshot으로 재제출하고, 이전 요청은 취소/대체 이벤트로 보존한다. 승인자는 이전 제출본과 새 제출본을 비교한다. 따라서 ‘편집 허용’은 오래된 제출본을 현재 작업본인 것처럼 승인하도록 허용하는 정책이 아니다. 반려·철회·재제출·동시 승인 경합도 동일 Study/문서 잠금 및 revision 검사로 직렬화한다.

### v0.7.3 실행·구조·초기 운영 계약

| 항목 | 확정 목표 | 현행과 필요한 조치 |
|---|---|---|
| G0 | W00 다음 Git·격리 MariaDB·백업/복원·정리·공통 정책·ADR·품질 기반 | 기존 G1~G4 코드가 있어도 G0 증적/사람 승인을 소급 생성하지 않음. 이번 요청은 지정한 매핑/성능/입력 하위 작업으로 한정 |
| 개발 DB DROP | 최초 운영 전 승인된 격리 개발/시험의 폐기 가능 과제 영역만 allowlist·참조·복원 검증 후 DROP/재생성 가능 | 운영/업무/감사/보존 자료는 금지. prefix 일괄 삭제·무백업 초기화 정책으로 확대하지 않음. 본 작업에서 DROP하지 않음 |
| 로컬 규칙 충돌 | v0.7.3 예외와 CLAUDE.md의 기존 migration 수정 금지 모두 검토 | 이번에는 기존 V1~V51을 그대로 두고 V52로 작은 metadata 정정. 파괴적 정리의 우선순위 변경을 실행하지 않음 |
| DAL | 신규/변경 대상 MyBatis Mapper/Repository·typed DTO/record | 현재 JdbcTemplate 서비스는 기술 부채/편차. 근거·대안·비교 시험·권한/Audit·책임을 ADR에 남기고 예외는 사람 승인 필요. 자동으로 ACCEPTED 처리하지 않음 |
| 품질 | Spotless/Checkstyle/ArchUnit·단위/H2 및 실제 MariaDB 격리 회귀 | H2를 MariaDB FK/trigger/잠금/권한 검증의 대체 증거로 쓰지 않음 |
| Working / 승인 | 현재 가변 값과 불변 승인 snapshot을 논리·물리적으로 분리 | 현재 snapshot/event/approval 재사용 검토. 직접 승인 기록 수정/다른 과제 원천 연결 금지 |
| TEST_ONLY 폐지 | 전용 시험 상태·테이블·API·UI를 운영 후보에서 제거, 동일 흐름/렌더러로 격리 검증 | 현행 시험 기능은 LEGACY 제거·재현 검토 대상. G4-b에서 시험 원천/이력/테이블을 공식 자료로 재분류하지 않음. 재사용은 검증된 순수 변환·값 해석 로직을 canonical 경로로 이식하는 것 |
| 운영 seed | 확정된 template/매핑·catalog·정적 필수 코드만 allowlist INSERT SQL, 실제 객체 manifest/hash, FK·안정 ID·중복 적용 검증 | 개발 DB 전체 dump나 사용자/과제/감사/가짜 승인 복사를 금지. 클린 DB 재현·검토 후 G5에서 제출. 기술 확정만으로 운영 승인·seed 실행 권한이 생기지 않음 |
| 운영 전환 | 전체 필수 미결 0·QA/업무 승인·사람의 게이트 판정 | 부분 P1 미리보기를 정식 승인·발행·정식 MVR 승계로 승격하지 않음 |

목표 세분 역할은 `SYSTEM_DEV_ADMIN`, `DOCUMENT_AUTHOR`, `QA_REVIEWER`, `TEMPLATE_APPROVER` 및 기존 호환 `TEMPLATE_ADMIN/MAPPING_ADMIN`, 코드 등록·승인 역할 등이다. SYSTEM_DEV_ADMIN은 기술 업로드·매핑·원천 관리 담당이며 업무/QA 승인·전자서명 권한을 자동 취득하지 않는다. 현행 SYSTEM_ADMIN/ADMIN/AUDITOR/USER 및 메뉴 권한은 이 목표에 대한 As-Is 대응·이관 대상이다. 역할명을 바꾸거나 자기 승인 금지를 해제했다고 주장하지 않는다.

### 저장·출처·감사·레거시·분석방법·규제 적용

v0.7.3 §7.6을 유일한 저장 정책 정본으로 사용한다. Working Draft field delta와 revision 및 Audit는 같은 transaction으로 저장한다. 자동저장은 서버 성공 후에만 ‘완료’로 표시하고 일반 제출 전 delta의 변경 사유는 선택·자동 원인 기록이 가능하다. 명시적 수정·원천 변경·승인 후 개정 등 사유 필수 작업은 누락 시 **422 REASON_REQUIRED**, revision/If-Match 충돌은 **409 DOCUMENT_REVISION_CONFLICT**로 처리한다. 디바운스·중복 요청·네트워크 실패에서 POST 자동 재전송/전체 값 덮어쓰기를 금지하고 입력·목차를 유지한다. 명시적 체크포인트는 working revision과 구분한다. 현행 서비스별 400/409/422·자동저장 사유 구현의 차이는 회귀/공통 정책 정비 대상이다.

각 값에는 `data_origin=PLAN_APPROVED|DIRECT|VERIFIED_DATASET|MASTER|PROJECT|DERIVED|NA` 및 source snapshot hash를 표시·보존해야 한다. 현행은 일부 authority/adapter·snapshot으로 이를 표현하지만 단일 data_origin 계약 전체 구현은 미완료다. 출처 변경은 과거 provenance 수정이 아닌 새 revision·사유·감사로 남긴다.

감사 append-only/이벤트 hash와 **이전 event hash를 연결한 해시 체인·외부 checkpoint·복구 후 무결성 검증**은 구별한다. 현재 일부 객체 SHA-256·DB 트리거·승인 해시가 있다고 전체 감사 체인까지 구현된 것으로 판정하지 않는다. LEGACY는 원천·ID·참조·보존 의무·정본 이관 승인·원장 해석 가능성을 갖춘 crosswalk와 격리/읽기 정책으로 관리한다. 추가 88 필드는 출처를 확인하고 canonical 의미/ID와 매핑하되 같은 표시명만으로 합치거나 FK를 끊어 삭제하지 않는다.

분석방법 목표 모델은 v0.7.3의 마스터·개정·분석 조건 값·시약/기기 사용 목록과 Project 선택/승인 snapshot을 연결하는 모델이다. 현재 `bda_analysis_code_*`와 Project 배정 세트는 선택 원천의 재사용 구현이며, 새 물리 `analysis_method` 정본 전체가 구현됐다는 뜻은 아니다. 이번 `method.detection`은 Word의 분석방법 코드 출력 원천을 바로잡는 제한된 보완이다. 마스터 개정이 승인 snapshot을 자동 덮어쓰지 않도록 한다.

21 CFR Part 11 적용성·전자기록/전자서명 범위는 QA/RA가 실제 규제상 역할·사용환경을 영향평가한다. 자필 서명 이미지나 현행 단일 시스템 승인을 Part 11 적합 전자서명으로 표시하지 않는다. IQ/OQ/PQ 같은 문서 명칭 자체가 해당 조항의 일률적 의무라고 기술하지 않는다. URS/FS/DS·위험평가·RTM·적격성/UAT 전략·편차·VSR·보존/복구 증거와 QA 판정을 G5 준비물에 연결한다.


## 1. 현재 진행 상태와 첨부 문서의 정정

| 항목 | 최종 확인 내용 | 근거 수준 |
|---|---|---|
| DB 적용 | MariaDB 11.4.2, Flyway 최신 V52 성공. 이력 48행은 V5 BASELINE 1행 + V6~V52 47행이다. V1~V4 개별 이력이 없다고 누락 적용으로 판정하면 안 된다 | LIVE-DB |
| 테이블 | 업무 142개 + Flyway 관리 1개 + 뷰 1개, 전체 컬럼 1,320개 | LIVE-DB·ISOLATED |
| 필드 사전 | 실제 DB **206개**. V51 초기 사전은 **118개**, 당시 실제 DB 추가 메타데이터 88개. V52 신규 DB 재현은 119개이며 로컬은 ID를 보존한 206개다. ‘약 150개’로 고정하지 않는다 | LIVE-DB·ISOLATED |
| 원천 규칙 | V48 역사 규칙은 **40개**, V52 후속 `TemplateOperationalSourceRules`는 **41개**. 37 고정 검사는 현행 V48에 없음 | SOURCE·ISOLATED |
| G1 관리자 | 기본정보·매핑 항목·확정 필요·버전 관리 4탭, 매핑 검색·원천 상세·후보 분류·SDT 컴파일/manifest 저장 경로 존재 | SOURCE |
| 실제 MVP 템플릿 | 첨부 Word와 같은 SHA-256의 개정 2 / V071 / DRAFT가 DB에 있음. 95개 발생 위치 모두 Field ID/원천 검증 후 CONFIRMED. 업무 승인 DRAFT, 공식 발행 false, 해당 개정 컴파일 0건 | LIVE-DB |
| 구 템플릿 | 다른 해시의 LEGACY 개정 1이 별도로 있음. 구 버전의 시험 컴파일 1건을 현재 MVP 개정 2 완료 증거로 사용하면 안 됨 | LIVE-DB |
| G2 | Project+Study+첫 계획서 Draft의 트랜잭션 등록, 실제 양식 목차 작성, 값 자동 저장·충돌 안내가 소스에 있음. 단일 목록·검색·등록 Modal·계획/보고서 탭·과제 공통 편집이 구현됨. 분석 조건도 최초 등록에서 저장하며 새 초안에 연결. 실제 화면 UAT는 별도 | SOURCE |
| G3 | SDT 값 치환, 스냅샷 기준 생성, 시약·기기 N행 시험 출력 경로 존재. 95개 기술 확정은 완료. 후보 문구 업무 확인·값 완결·운영 컴파일·쪽번호·레이아웃 QA는 미완료 | SOURCE·HISTORY·LIVE-DB |
| G4-a | 검토 요청·반려·승인·대체 상태, 불변 승인 기록·해시·SQL 가드 구현 및 V51 실제 적용 확인. 현재 실제 문서 집계는 DRAFT 1건이므로 승인 E2E 성공을 증명하지 않음 | SOURCE·LIVE-DB |
| G4-b/c | 공식 MVP→MVR 이월, 감사 통합 검색·변경 비교·내보내기는 후속 개발. 기존 TEST_ONLY 준비 기능과 혼동 금지 | SOURCE·HISTORY |
| 승인 DOCX 보관 | `STORE_APPROVED_DOCX=false`: 승인 때 만든 DOCX의 해시만 기록. 승인 파일 보관·공식 재다운로드 정책 미정 | SOURCE |
| DB 앱 권한 | 이번 설정으로 연결한 계정에는 SELECT뿐 아니라 전역 UPDATE/DELETE/CREATE/DROP/GRANT 가능한 권한이 관측됨. append-only 최소 권한 충족으로 볼 수 없음 | LIVE-DB |
| REVIEW 편집 | 업무 정책은 Working Draft 비잠금으로 확정되어 있으나 `write.html`과 `DocumentAutomationService`는 DRAFT에서만 편집 허용. 화면 문구도 승인·반려까지 수정 금지. 정책·구현 불일치 | SOURCE·HISTORY |
| 기준·시험 증거 | 과거 49/49·50/50·승인 테스트 3/3 등은 당시 보고 결과. 이번 변경 관련 자동화 테스트 결과는 §16. 전체 Java 회귀·브라우저 E2E·UAT·QA 수행 증거는 아님 | HISTORY·UNVERIFIED |

`G4a_design_V51.md`에는 과거 ‘설계만/아직 migration 없음’과 이후 구현 기록이 함께 남아 있다. 현재 상태는 V51·서비스 코드·실 DB로 판단하며 과거 표현을 개발 미착수 증거로 쓰지 않는다.

## 2. 시스템 구성과 구현 기능

### 2.1 구조

독립 Spring Boot 애플리케이션이며 기존 운영 기준 포트는 8180이다. 이번에 설정 파일을 수정하거나 포트로 HTTP 요청하지 않았다. `build.gradle`은 Java 17, Spring Boot 4.1.2, Spring MVC·Security·Validation·JDBC·Mail·Thymeleaf, Flyway, MariaDB JDBC, Apache POI OOXML 6.0.0, PDFBox 3.0.8을 선언한다. 현재 업무 저장은 JDBC 기반 서비스·트랜잭션을 중심으로 확인했으며 과거 CRM의 MyBatis 설정을 현행 데이터 접근 구현으로 설명하지 않는다.

웹 앱은 업무 기능을 제공하고, DB migration·초기 등록·CRM 가져오기는 별도 명시적 CLI 경로로 분리돼 있다. `dbMigrate`, `setupTemplateV071` 등의 task가 있다는 사실이 자동 실행 권한은 아니다. 기존 migration을 수정하여 재적용하지 않으며 변경은 후속 migration으로 제안한다.

### 2.2 기능 범위

| 영역 | 현재 기능·재사용 대상 | 남은 확인·제약 |
|---|---|---|
| 로그인·내 정보 | 로그인, 비밀번호 변경·재설정 이메일, 사용자 초대·초기 설정, 프로필, 자필 서명 이미지 버전 | 메일 실제 수신·만료·재사용·없는 ID 안내, 개인정보 노출 정책 회귀 |
| 사용자·권한 | SYSTEM_ADMIN/ADMIN/AUDITOR/USER, 메뉴별 VIEW/WRITE/DELETE/UPLOAD/DOWNLOAD, 부서·직책·직급 코드 | 역할은 메뉴·프로젝트 범위·업무 역할과 별개. 시스템관리자 예외의 경계 회귀 |
| 공지·운영 | 공지 CRUD·기간·상단 고정·팝업, 공통코드·메뉴 관리, 접속·감사 기록 | 상단 고정은 목록 정렬, 팝업은 별도 속성. 대시보드 표시와 같은 기능으로 설명 금지 |
| AI 서비스 | 서비스·모델 관리, 연결·인증 확인, 모델 동기화 작업·잠금, 생성 시험, CRM 단방향 가져오기 이력 | AI 관리 연동이 문서 원자료 AI 자동 입력 구현을 뜻하지 않음. 키·자격증명 원문 노출 금지 |
| 기관 | S/B 유형 + 3자리 코드, 등록·수정·사용처 기반 삭제 제어 | 신규 사유 기본값/수정 필수 및 기존 사용처 보호 회귀 |
| 분석 조건 코드 | 목록·그룹·항목·개정·단위, ACTIVE 즉시 사용 정책, 사용처·영향·시험 선택·배정 | 이전 검토 테이블은 보존 잔재. 존재 자체를 신규 승인 절차로 되살리지 않음 |
| 물질·시약·기기 | 마스터·로트·개정, 시험별 선택·보존 값, 문서 자원·변경 이력·농도 | 컬럼 마스터·시약조제 마스터·구조식 이미지·AI 추출은 미결/후속 |
| 과제·문서 | MV/SA 독립 Project·Study·계획서 Draft, 담당자·일정·기관·코드·입력 스냅샷 | UI 일원화 및 공식 보고서 이월 후속 |
| 템플릿·매핑 | 원본 불변 보존·스캔·목차·문단/표·필드 연결·원천 규칙·후보·SDT·manifest·버전 비교 경로 | 실제 MVP 개정 2 기술 확정 95/95, 업무 승인·compile·공식 사용 적격성은 별도 |
| 검토·승인 | 단일 분석책임자 승인, 자기 승인 금지, 불변 승인 이벤트·해시, 새 버전 승인 시 대체 | 승인 파일 보관, REVIEW 정책 불일치, 전자서명·운영 QA는 별도 |
| 보고서 시험 기반 | 결과 파일·관측 값·검증 프로파일·데이터셋·매핑·MVR 준비·체크포인트 | TEST_ONLY 결과를 정식 보고서 승계·발행으로 승격 금지 |

### 2.3 문서 유형과 진행 순서

MV: 분석법밸리데이션 계획서(MVP) → 분석법밸리데이션 보고서(MVR). SA: 분석계획서(SAP, 기존 BAP) → 임상시험검체분석성적서(SAR, 기존 BAR). 화면 명칭·legacy code·DB document_type은 구별한다. 문서 유형의 개발·업무 나열 순서는 MVP→MVR→SAP→SAR이다. MV와 SA는 독립 Project이며 SAP/BAP 등록·작성에 MVR을 필수 또는 선택 선행 원천으로 연결하지 않는다. MVR→MVP, SAR/BAR→SAP/BAP만 동일 Project 승인본을 참조한다. 현행 P1의 실제 MVP 출력 범위와 나머지 유형의 준비 기능·미구현 범위를 구분한다.

## 3. 데이터 소유권과 관계

### 3.1 단일 원천

| 업무 값 | 현재 저장·조회 원천 | 문서 반영 |
|---|---|---|
| 공통 식별·분석물질·종·생체매질 | `bda_project`, 종·매질 등 코드 개정 FK | 역할·코드 출력 어댑터를 통해 표시값 조회; UUID를 문안으로 출력하지 않음 |
| 기관 | `bda_organization`, Project의 의뢰사·분석기관·제조사 FK | 국/영문명·주소를 역할별 구분 |
| 담당자 | `users` + `bda_project_user_assignment` + 역할 공통코드 | 담당 역할·활성·유효기간·퇴사 여부·단일성 검증 후 표시값 |
| 일정 | `bda_project_schedule` + 일정 코드 | 예정일/실제일을 구분. 기존 Study 분석개시일은 투영 값이므로 별도 입력 원천으로 병행 관리하지 않도록 보완 |
| 조건 코드 | `bda_analysis_code_item_revision` + 선택·배정 세트 | 선택 개정/출력 문구 고정; 현재 코드 수정이 과거 문서에 자동 전파되지 않음 |
| 자원·로트 | `bda_resource*` → `bda_study_resource_use`·`bda_document_resource` | 선택한 개정·내용 JSON 보존 및 반복표 출력 |
| 문서 직접 입력 | `bda_study_field`, 제한된 문안·payload | 필드 정의의 editable/type/required/NA를 검증 |
| 템플릿 위치 | 원본 객체·표식 occurrence·binding group·field stable ID | 컴파일 SDT manifest와 해시로 원본·매핑 버전 추적 |
| 검토 대상 | `bda_document_snapshot` + SUBMIT 이벤트가 참조한 compile | 승인 때 임의의 최신 입력/최신 양식으로 대체하지 않음 |
| 승인 기록 | `bda_document_approval`, `bda_document_review_event` | 스냅샷·출력 해시·정책·승인자 고정 |
| 감사 | `ba_audit_events` + `bda_audit_change/impact/document_impact` | 운영 변경 이벤트와 상세 전후값·영향을 연결; 접속 로그는 별도 |

```mermaid
erDiagram
  bda_project ||--o{ bda_study : project17_id
  bda_project ||--o{ bda_project_user_assignment : project_id
  bda_project ||--o{ bda_project_schedule : project_id
  bda_study ||--o{ bda_study_document : study_id
  bda_document_template ||--o{ bda_study_document : template_id
  bda_document_template ||--o{ bda_template_marker_occurrence : template_id
  bda_document_template ||--o{ bda_word_program_compile : template_id
  bda_study_document ||--o{ bda_study_field : document_id
  bda_study_document ||--o{ bda_document_snapshot : document_id
  bda_study_document ||--o{ bda_document_review_event : document_id
  bda_study_document ||--o| bda_document_approval : document_id
```

도식은 주요 관계만 표시한다. 실제 모든 복합 FK·NULL·고유 제약은 §8이 기준이며 어댑터의 의미 관계를 FK처럼 추가하지 않는다. 과거 개념 테이블명과 현재 물리명은 1:1일 필요가 없다. `bda_document_field_value` 등의 과거 개념명을 보고 신규 테이블을 중복 생성하지 않고 현재 `bda_study_field` 및 snapshot 구조와 대조한다.

### 3.2 삭제·버전·자료형

문서·코드·마스터의 활성·사용중지·삭제 상태와 불변 개정은 분리한다. 사용 이력이 있는 레코드를 목록에서 숨기는 것과 물리 삭제는 다르다. 과거 ‘초기화’ 요청이 이번 모든 데이터 삭제 권한은 아니다. 사용하지 않는 것처럼 보이는 테이블도 FK·트리거·CLI·기존 시험 경로·감사를 조사하기 전 DROP 대상으로 확정하지 않는다.

문서번호/유형/버전 등의 중복 제약은 DB에서 최종 차단하고, 서비스는 입력 화면을 유지한 오류 안내·낙관적 개정 충돌을 제공해야 한다. 발생했던 duplicate 오류를 해결하기 위해 정상 이력을 임의 삭제하는 방식을 공통 정책으로 삼지 않는다. payload·JSON의 크기·스키마·타입·선택조건 검증은 해당 서비스의 제한을 유지하고 전체 공통 검증을 회귀 대상으로 둔다.

## 4. 권한·문서 승인·보안·감사

### 4.1 역할은 세 계층으로 분리

시스템 역할(SYSTEM_ADMIN/ADMIN/AUDITOR/USER), 메뉴별 동작 권한, 프로젝트 담당 역할(분석책임자 등) 및 Study 접근 범위는 서로 다르다. SYSTEM_ADMIN 메뉴 조회 예외가 자기 승인 금지나 과제 역할 정책까지 무조건 우회함을 뜻하지 않는다. 분석책임자 배정만으로 `bda_study_members` 접근 권한이 자동 생기는 것도 아니다. 승인 수행자는 과제·문서 접근과 `studies:WRITE`, 유효한 분석책임자 배정을 함께 충족해야 한다.

부서·직책·직급은 업무 승인 역할이 아니다. 사용자 필드의 코드 FK와 시스템 공통코드는 §8/§13에 정의한다. 실제 사용자별 권한은 보고서에 노출하지 않는다.

### 4.2 G4-a 승인 정책과 현재 한계

`DocumentApprovalPolicy`, `DocumentApprovalService` 기준으로 분석책임자(ANALYSIS_DIRECTOR)가 단일 단계로 결정하며 재인증은 하지 않는다. **법적 전자서명 기능이 아니다.** 문서 작성자 및 마지막 입력 저장자는 승인·반려할 수 없다. 후보 사용자의 유효기간·활성·퇴사 상태와 역할 배정을 검사한다.

| 전이 | 처리 |
|---|---|
| DRAFT→REVIEW | 현재 개정 확인, 최신 compile 참조, 입력 snapshot 고정, 엄격 readiness 검사, SUBMIT 이벤트·감사 저장 |
| REVIEW→DRAFT | 적격 승인자의 필수 반려 사유(최대 1,000자), 개정 증가, REJECT 이벤트·감사 |
| REVIEW→APPROVED | SUBMIT이 고정한 snapshot/compile로 생성·재검증, 승인 불변 기록·APPROVE 이벤트·감사 |
| DRAFT/REVIEW→WITHDRAWN | 목표 철회 전이. 코드 사전에만 있으며 현재 철회 API/권한/이벤트 완성 증거 없음 |
| APPROVED→SUPERSEDED | 연결된 새 문서 버전 승인 시 이전 승인본 대체 처리. 승인 기록·입력 보존 |

엄격 readiness에서는 UNSET/BLOCKED가 남으면 승인하지 않는다. NA는 허용 필드와 사유를 갖추어야 한다. 시험 생성에서 표식이 사라진 것과 모든 입력이 준비된 것은 다르다. 과거 G3 기록의 VALUE 85/UNSET 12/BLOCKED 2는 성공한 공식 승인 결과가 아니다.

승인 테이블의 `review_event_id`는 **승인 대상 SUBMIT 이벤트**를 참조한다. `approval_sha256`은 `G4A-1` 정규화 계약의 22항목(승인·문서·유형·번호·버전·초안 개정, snapshot/hash, template/hash, compile/manifest, 카탈로그 개정 목록, project/revision/hash, DOCX hash, policy hash, 승인자/배정, UTC 시각, hash version)을 묶는다. 물리 승인 테이블 19컬럼과 정규화 항목 22개는 다른 수치다. UTC 문자열 형식과 정규화 순서를 바꾸면 과거 해시 재검증 영향이 있다.

승인 기록·검토 이벤트는 UPDATE/DELETE 금지, 승인 snapshot 보호, APPROVED/SUPERSEDED 문서의 9개 고정 컬럼 보호가 SQL 가드에 있다. 다만 **가드가 DB 계정 권한 분리를 대체하지 않는다.** 실 접속 계정의 전역 권한은 후속 최소 권한 정비 대상이며 이번에는 GRANT/REVOKE하지 않았다. `DatabaseSetup`의 SELECT/INSERT GRANT는 H2 분기에 있으므로 MariaDB 권한 적용 근거로 사용할 수 없다.

출력 표지 상태를 DRAFT로 유지하는 협의와 UI APPROVED 상태는 현재 별도다. 이것을 공식 RELEASED 문서 발행 완료로 해석하지 않는다. 승인 시각 이후 상태·전자서명 표시를 바꾸어 새 바이트의 배포본을 만들 경우 검토 snapshot·승인 DOCX 해시·배포 객체 사이의 연결과 의미 동등성 검증을 별도 확정해야 한다.

### 4.3 감사·운영 보안

감사는 `ba_audit_events`를 중심으로 전후값·영향 상세 테이블을 연결하고 접속 로그(`system_access_logs`)와 구별한다. 감사 실패 시 업무 저장도 롤백하는 경로를 유지하며 개인정보·API key·password·서명 원문을 오류/감사 로그에 넣지 않는다. 감사 전체 검색·비교·내보내기는 §7의 G4-c 후속이다.

원본 DOCX·외부 자료는 ZIP 확장 크기·압축률·경로 이동·외부 관계를 검증하고 OOXML/XML 외부 엔티티/DTD/네트워크 참조를 차단해야 한다. 잘못된 XML 제어문자 처리, 매크로·외부 실행 금지, 사용자 텍스트 escape, CSRF·scope·업로드/다운로드 권한 검증을 공식 회귀 범위로 둔다. 이번 일부 회귀 검증을 모든 보안 항목의 시험 완료로 확대하지 않는다.

신약 여부 미정은 신약으로 취급하여 외부 AI·외부 CAS 등 전송을 금지하는 `NewDrugTransferPolicy`가 있다. AI 서비스 연결 시험은 문서 데이터 처리와 다르다. 추후 AI 추출은 원천 파일/hash/위치/모델/판독 후보/사람 확정을 기록하고 확정 전 문서 값을 덮어쓰지 않아야 한다.

## 5. MVP Word 템플릿·매핑 검토

### 5.1 실제 첨부 파일 확인

Word SHA-256: `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473`. 저장소 기준선, 실 DB MVP 개정 2의 선언 해시 및 DB에 보관한 실제 원본 바이트 SHA-256이 모두 일치한다. 실제 보관 크기는 125,313바이트이며 선언 크기와 같다. 본문 1,110문단·30표, 본문 SDT 46개 + 헤더/푸터 각 1개 = 48개를 확인했다. 주석 참조와 추적 삽입·삭제는 본문/헤더/푸터 검사에서 0개다. 주석 파일 존재 및 기타 프로그램 표식 검사는 별도 구조 목록에 기록한다.

문단 안 run 분할을 합쳐 탐지한 `$$...$$` 87위치 + `{%...%}` 8위치 = **95위치**이며 `{$...$}`는 첨부 원본에서 탐지되지 않았다. 전체 시스템이 지원하는 복합 문안 문법과 실제 이 파일의 사용 여부를 구분한다. 기존 공식 inventory의 59종·95위치·기존 SDT48/생성대상47 및 후보362개는 탐지기 버전·후보 정의에 따른 수치다. 단순 문자열 집계와 후보 분류 수를 혼합하지 않는다. §17 부록에 실제 첨부의 95위치 목록을 싣는다.

### 5.2 매핑 계약

`$$table.column$$` 표면 문법을 유지하되 내부 연결은 변하지 않는 Field ID, 카탈로그/매핑 개정, occurrence 고유 ID, 원천 어댑터, selector, 원본·compile·manifest 해시로 관리한다. ‘Word에 지정한 고유 이름’은 SDT 태그나 bookmark와 같은 출력 대상의 기계 식별자이며 화면 표시명이나 페이지 번호가 아니다. 사람이 UUID를 골라 넣는 UI가 아니라 한글명·출처 단계·업무 역할을 선택하고 시스템이 위치 연결을 관리하는 방식이어야 한다.

동일 문자열이라도 의뢰사/분석기관, 분석책임자/운영책임자, 예정일/실제일 등의 역할이 다르면 독립 연결이다. 동일 의미·역할·locale·scope만 공유 그룹으로 처리하고 전파 영향 N곳을 알려야 한다. JSON/EAV 컬럼이 존재한다는 이유만으로 필드 의미·타입·row selector를 생략해 확정하지 않는다.

현재 DB의 MVP 개정 2는 **기술 확정 95/95**, 컴파일 0건이다. 이번 사용자 요청으로 Field ID·원천·역할·일정·반복표를 검증하고 원자 저장했다. 같은 요청을 다시 수행한 결과 신규 확정 0·기존 동일 95였다. 템플릿 업무 승인 DRAFT와 공식 발행 false는 유지했다. 후보 문구 업무/QA 확인·운영 적격성·canonical compile/manifest가 남으므로 공식 작성·발행 준비 완료로 판정하지 않는다.

### 5.3 반복·고정 문구·미리보기

P1 시약·기기 표는 선택한 N행·각 4열·출력 순서를 유지한다. 범용 `{%repeat}`·임의 코드 실행·지원하지 않는 조건문은 활성화하지 않는다. 단일 표 셀 템플릿 반복과 Word 7.1.N 같은 번호 문단 반복은 다른 기능이다. 본문/표/헤더/푸터/구역별 표식을 점검하고 unsupported 영역·잔여 필수 표식을 숨기지 않는다.

고정 문구·매핑 필요·입력 필요·선택·혼합·작성 메모 후보 분류는 입력 값 상태 및 템플릿/문서 승인과 별개다. 분류 저장만으로 고정 문구의 QA 승인이 완료되지는 않는다. 새 버전은 원본 덮어쓰기를 금지하고 ‘문서에만 있음/매핑에만 있음/위치 변경’ 비교·재검토를 거쳐야 한다.

현재 템플릿 관리자 원본 위치는 구조 좌표·문단 발췌다. **실제 Word 페이지 렌더가 아니다.** P1 generated DOCX 다운로드와 페이지 미리보기 Drawer도 다른 기능이다. 실제 페이지 미리보기는 렌더 엔진·원본/생성본 구분·동일 template+compile+snapshot hash·occurrence 좌표 연결을 검증해야 한다.

## 6. UI/UX 적용 검토와 보완 요구사항

추가로 첨부된 HTML의 SHA-256은 `44cf4da57a893d9a64fe191ad4f818f8c345ad469418cdb61ddf0b8b96dcc2a4`로 기존 v0.7.2 참조 시안과 같다. 기존 W00 `uiux_gap_analysis.md`가 있으나 2026-12-08의 G1 초기 상태와 미접속 DB 기준이다. 최신 결과는 **이 문서와 같은 폴더의 `uiux_gap_analysis.md`** 및 아래 표로 갱신했다. 과거 W00 증적 자체는 덮어쓰지 않았다.

시안의 예시 데이터·브라우저 메모리 저장·역할 전환 스위치는 운영 로직으로 복사하지 않는다. 업무·DB·API·권한·Audit는 MD와 서버 검증이 우선이다.

| ID | HTML 기대 흐름 | 현재 소스·실 DB 확인 | 판정·보완 |
|---|---|---|---|
| UX-01 | 과제·문서 단일 목록, 검색, 계획/보고서 상태 | `/studies` 단일 검색·페이지 목록, 구 workspace redirect; DB 메뉴 명칭과 실제 진입을 분리 | 단일 목록·직접 작성 소스 적용. 메뉴 명칭·실제 화면 UAT 후속 |
| UX-02 | 목록 위 등록 Modal, 유형→적격 템플릿→기본정보 | 목록의 등록 Modal, ProjectStartService의 Project+Study+첫 Draft 원자 저장 | 소스 적용·H2 회귀 확인, 실제 화면 확인 별도 |
| UX-03 | 승인·매핑 적격 양식만 선택 | 서버가 승인·활성·동일 유형·범위·compile 적격성 검사. 실제 MVP 기술 95확정/업무 DRAFT/compile 0 | 실제 MVP를 운영 적격으로 위장하지 않음. 미완료 안내 및 서버 재검증 |
| UX-04 | 같은 Project의 계획서/보고서 탭 | 같은 Project의 계획/보고서 문서 전환 탭과 현재 작성 입력 탭을 분리 | 문서 전환 소스 적용, 공식 이월·원천 승인 흐름 후속 |
| UX-05 | 일반 작성 화면 목차+입력 2영역 | 새 `write-layout` 경로와 과거 outline 3영역 병존 | 새 작성 canonical 지정, 상시 3영역은 관리자 매핑에 제한 |
| UX-06 | 작성 화면 내 담당자·일정 편집 | 공통 project-panel 편집 dialog, 새 브라우저 탭 없음 | 과제 공통정보·분석 조건·담당자·일정 통합 편집 소스 적용 |
| UX-07 | 필요할 때 Word 미리보기 Drawer | 현재 DOCX 받기·구조 발췌/별도 미리보기 경로 | 실제 렌더링·위치 연동 Drawer는 완료 아님 |
| UX-08 | 관리자 4탭 | `template-review.html`에 4탭·검색·분류·버전·compile/manifest UI 있음 | 탭별 SQL 제한 조회·페이지 50행·선택 시 후보 분석, 원본 hash 캐시 적용. 실제 화면 UAT 별도 |
| UX-09 | 입력 항목 검색·업무 의미 선택 | 필드 한글명·Field ID 검색, 물리 원천/어댑터/selector 상세 있음 | 기존 출처/단계 검색을 유지하고 원천 검증 후보·기술 95 일괄 확정 추가 |
| UX-10 | 항목 전환·저장 후 작업 위치 유지 | template-review.js에 sessionStorage 스크롤 복원, write 자동 저장 큐 존재 | 입력 자체는 메모리 보관과 서버 저장을 구별; 실패·탭 이동 회귀 |
| UX-11 | 자료 선택 Modal·행 추가/제외·N행 반영 | document-inline 허용 경로·검색·적용·dirty/복귀 처리 및 자원 화면 존재 | 원천 마스터 권한과 문서 선택 권한 유지, 실제 렌더 회귀 |
| UX-12 | 저장 상태·저장/저장후다음 일관성 | 새 작성은 자동 저장, 구 화면은 form/버튼 혼합 | 저장 완료·실패·진행 중 명확화, 중복 저장 동작 제거 |
| UX-13 | 일반 작성 강제 Stepper 없음 | help steps·MVR 준비 단계·별도 화면 잔존 | 안내 단계와 저장 차단 조건 분리, 무의미 경유 제거 |
| UX-14 | 공식 원천 선택 이월 Modal | TEST_ONLY 계획 원천·MVR 준비만 존재 | 공식 승인 MVP 선택·항목별 이월은 G4-b |
| UX-15 | 변경 이력·비교·내보내기 | 감사/접속 메뉴와 일부 목차 감사 경로 있음 | 문서 전체 통합 비교·권한별 export는 G4-c |
| UX-16 | 팝업 오류·입력 보존·포커스 복귀 | 일부 JS에 유지·충돌 처리 있음. 승인 오류는 inline 문구도 있음 | 모든 화면 공통 팝업 요구의 경로별 적용 시험 필요 |
| UX-17 | 직관적 한글 표현 | 일부 raw Field key·adapter·hash·영어 상태 노출 | 업무명 우선, 기술 정보 접기/도움말; 관리자 상세는 유지 |
| UX-18 | 접근성·반응형 | tablist/aria/dialog·복귀 소스 일부 존재 | Tab/ShiftTab/Escape·포커스·200% 확대·좁은 화면 UAT 필요 |
| UX-19 | REVIEW 정책과 버튼 설명 일치 | 실제 작성 화면은 REVIEW 잠금, 협의서는 비잠금 | 확정된 Working Draft 편집 허용 정책을 UI/API와 stale 제출본 차단·재제출 snapshot 계약으로 구현 필요 |
| UX-20 | 실제 DB 영속화 | 시스템은 JDBC·transaction, HTML은 메모리 시연 | 시안 저장 함수를 실 시스템에 도입하지 않음 |

## 7. 남은 개발·결정·수용 계획

### 7.1 권장 순서와 완료 조건

| 순서 | 작업 | 재사용·추가 범위 | 완료 판단 |
|---|---|---|---|
| 1 | 현행 정합·시험 준비 | REVIEW 편집·재제출 구현, runtime 최소 권한, 95 기술 확정 이후 후보 검토·compile 저장 | 적격 템플릿/필드/selector 전수 근거·필수 미결 차단·DB 권한 확인 |
| 2 | G4-a E2E·회귀 | 작성자·별도 유효 분석책임자·Study 접근 배정, UNSET/NA/동시 수정/자기승인/반려/대체 | 별도 시험 과제에서 요청→승인/반려, snapshot/해시/감사·금지 SQL 검사 증거 |
| 3 | 승인 DOCX 보관 | 아래 보관 정책 확정 후 파일 객체·승인 연결·보존·다운로드 | 승인 당시 바이트 회수·hash 재검증, 접근 거부, 실패 원자성 |
| 4 | UI/UX 정합 | 단일 목록, 등록 Modal, 계획/보고서 탭, 새 탭 제거, 미리보기 Drawer | §6 모든 흐름의 실제 화면·키보드·저장·오류·복귀 시험 |
| 5 | G4-b 공식 이월 | 승인 source·snapshot·version/hash 계약, 선택 항목 미리보기·확정·감사 | 동일 Project/유형·버전 고정, 중복·경합·다른 과제·TEST_ONLY 거부 |
| 6 | G4-c 감사 | 통합 검색·변경 대비표·마스킹·내보내기 | 권한·scope·누락 없음·다운로드 이벤트·CSV 주입 방어 |
| 7 | 조건부 Word 개정 | 병용약·온도 표식·조건문, 새 template 버전·차이/매핑·렌더 | 허용/비허용/미입력 별 문단·번호·참조·동일 필드 출력 회귀 |
| 8 | G5 준비·사람 검수 | 전체 AC 결과, UAT script·QA checklist·편차·운영 인계 | 담당자 명시 판정, P1 한계/TEST_ONLY/정식 발행 경계 문서화 |
| 9 | 후속 범위 | 결과 AI·표준물 AI·컬럼·시약조제·SAP/SAR | 별도 업무 결정·양식·설계·게이트 승인 후 진행 |

이번 요청은 §5의 95개 기술 매핑 확정·관리자 조회 성능·최초 과제 분석 조건 입력 일원화만 수행했다. 위 잔여 전체 게이트를 완료하거나 업무/QA 승인·운영 seed·DROP·권한 축소를 수행한 것이 아니다.

### 7.2 승인 파일 보관 결정

| 선택 | 장점 | 필요한 통제 | 판정 |
|---|---|---|---|
| 기존 DB 객체 재사용 | 파일·메타데이터·승인 연결의 트랜잭션 일관성이 쉬움 | 크기·성능·불변성·백업·다운로드·보존 정책 | 초기 소규모 운영의 우선 검토안 |
| 서버 파일 경로 | 구현 단순·DB 부하 적음 | 임의 경로 금지·임시→원자 확정·ACL·유실/백업·검증 | 경로만 문자열 저장하면 불충분 |
| 승인 전용 보관소 | 불변 보존·확장·분리 용이 | 객체 버전·보존기간·권한·서명 URL·장애 보상 | 운영 요구에 맞추어 검토 |
| 파일 미보관(현재) | 추가 저장 없음 | 바이트 재현성과 원본 회수 불충분 | 정식 배포·규제 보존 완료로 인정하지 않음 |

제안: `bda_storage_object`의 기존 불변 저장 경로를 검토하고 승인 레코드에 approved-output object 참조를 후속 migration으로 추가한다. 저장·approval·event·audit가 일부만 성공하지 않도록 한다. 이 제안은 현재 존재하는 컬럼처럼 정의하지 않으며 다음 migration 번호도 예약하지 않는다.

### 7.3 G4-b 공식 MVP→MVR 이월 설계안

기존 TEST_ONLY 전용 `bda_plan_source`, `bda_plan_import_*`, `bda_mvr_draft*` 경로·테이블·이력은 운영 후보 제거·격리 검토 대상이다. 이를 정식 이월 저장소나 공식 원천으로 재분류하지 않는다. 재사용은 검증 가능한 순수 값 변환·대응 로직을 canonical 계약으로 이식하는 것으로 한정한다. 동일 Project/MV·승인 상태·기록 해시가 검증된 MVP만 선택하고 문서 ID/버전/approval ID/snapshot ID/hash/template/compile/catalog/policy를 고정한다. SUPERSEDED 원천 허용 여부는 정책으로 결정해 표시하며 묵시적으로 최신 승인본으로 치환하지 않는다.

항목별 source/target Field ID·값 상태·출처를 표시하는 preview를 만들고 선택한 것만 확정 반영한다. preview는 공식 초안을 변경하지 않는다. 확정은 target draft revision·원천 승인 상태/해시·중복 request key를 재검증하고 이월 기록·새 초안 값·영향·감사를 원자 저장한다. 충돌은 입력을 유지한 팝업과 최신 비교를 제공한다. 공식 이월 기록은 TEST_ONLY 경로와 분리된 canonical 헤더/행 모델로 검토하되 §8의 As-Is와 명확히 구별한다.

### 7.4 G4-c 감사 설계안

`ba_audit_events` + `bda_audit_change/impact/document_impact` 및 문서 검토·승인 이벤트를 삭제 없이 연결한다. 조회 조건은 기간·프로젝트/문서·수행자·동작·필드·변경 사유·관련 승인 버전이며 동일 시각은 고유 event ID로 안정 정렬한다. 역할·과제 scope를 서버에서 검증하고 사용자/보안 정보는 마스킹한다.

변경 대비표는 before/after 값만이 아니라 Field ID·출처 개정·NA 사유·단위·반영 문서/영향을 함께 보여준다. 당시 catalog/정책을 기준으로 복원하고 원천 JSON을 브라우저가 임의 해석하지 않도록 한다. 대량 내보내기는 비동기 job·권한 재검증·생성 hash·만료·다운로드 감사가 필요하다. CSV 수식 주입·HTML 실행 방어를 적용한다. `system_access_logs`는 문서 내용 변경 이력과 혼합하지 않는다.

### 7.5 협의 항목별 잔여 결정

| 협의 | 현재 | 결정·개발 필요 |
|---|---|---|
| 1 단일제제 | V49 Project 상태 컬럼·화면 추가 | Word 조건 범위·필드 출력 필요 여부 |
| 2 결과 파일+AI | 결과 workbook·시험 dataset 기반 있음 | 대상 포맷·수식·이미지 출력·추출 후보·사람 확정·원천 근거·AI 범위 |
| 3 template 개정 | 원본 버전·구조조사·비교 UI/차이 서비스 있음 | 실제 바뀐 양식의 추가/삭제/이동·동일어 역할 변경 전수 시험 |
| 4 신약 보호 | V49 및 외부 전송 차단 정책 소스 있음 | 모든 향후 AI/CAS 경로에서 서버 차단·감사 회귀 |
| 5 병용약 | YES/NO/미정 기반 조건 판단 존재 | 9.14.2만/9.14.3/9.12·Word4 범위, 문구 유지·번호·참조 결정 후 양식 개정 |
| 6 실온/냉장 | V50 Project 온도 및 정책 있음 | Word4·9.14.1·Bench top·전혈 같은 값인지 결정, 반복 입력 없이 공통 필드 연결 |
| 7 표준물 AI | CAS·분자식·분자량 마스터, 이미지/AI 미구현 | PDF/CAS 출처·저작/업무 승인·구조식 이미지·후보/확정; 신약 외부 전송 금지 |
| 7.5.1 컬럼 | 별도 컬럼 마스터 미확정 | resource kind 확장 vs 전용 마스터, 규격·단위·로트·선택조건 |
| 8 생체시료 | P1 범위 외·단일 매질 자동 삭제 금지 | urine 자동 삭제는 기존 §7.1.7과 충돌. 제어된 기준/양식 개정 후 조건·삭제 대상 결정 |
| 9 시약조제 | 시약 이름·CAS·규격·제조사 기반 있음 | 조제용액 마스터·개정·사용 선택·계산·7.1.N 문단 반복 설계 |
| 10 수동 입력 | Project/master/derived/manual 값 혼재 | 모든 값을 중복 수동 입력하지 않음. 소유 화면·직접 편집/선택/파생/읽기전용/매핑 분류 승인 |

### 7.6 운영·검증 보완

승인 문서와 후속 개정은 잠그고 REVIEW Working Draft는 편집 가능하다는 정책을 적용한다. 제출 snapshot 고정·stale 승인 거부·재제출 비교 설계는 §0A에 정의하며 구현은 미완료다. 단순히 UI의 disabled만 해제하면 안 된다. 승인 당시 입력과 승인 시 변경된 원천을 혼용하지 않도록 한다.

분석개시일은 계획일과 동일 원천을 사용한다는 확정 결정이다. 실 DB 집계상 Study 1건의 legacy `analysis_start`가 NULL이고, Project의 `PROJECT_SCHEDULE_TYPE / ANALYSIS_START` 예정 일정 1건이 연결되어 있으며 두 저장 값의 불일치 1건을 확인했다. 원본 업무 날짜는 싣지 않았다. 소스에서 Project 편집은 planned_date를 우선 투영하므로, 후속 단계에서 모든 작성·snapshot·Word 경로가 같은 원천을 쓰는지 확인해야 한다. 이번에 업무 날짜를 임의 보정하지 않았다.

PDF/페이지 미리보기 선택지는 Word 자동화(Windows 서비스 격리·라이선스·동시성), 격리 LibreOffice runner(레이아웃 차이 회귀), 상용 변환 엔진(비용·자료 반출 정책), 사용자 PDF 업로드(원본 hash·페이지 정합)다. 자동 외부 업로드나 보안 정책 우회는 하지 않는다. 채택 후 헤더/푸터/구역/TOC/표 N행/폰트/쪽번호·좌표 연결을 실제 양식으로 검수한다.

화면 정리는 `studies`/workspace/legacy outline/새 write의 읽기·쓰기 호환 경로부터 분류한다. 기존 사용 중 문서·URL·권한·감사·저장 객체가 남은 채 메뉴만 숨긴 것은 폐기 완료가 아니다. DB 테이블 삭제는 별도 의존·보존 검토 후 migration으로만 처리한다.

시험용 계정·과제 생성은 이번에 하지 않았다. 시험 계획은 작성자 A, 별도 분석책임자 B, 무권한 C, 감사 담당 D, 시스템관리자 E로 구분하고 실 개인정보를 문서에 넣지 않는다. 템플릿 적격성/0·1·복수 담당자/유효기간/퇴사/다른 Study/자기 승인/UNSET·NA/동시 변경/감사 실패/중복 요청/반려/대체/해시 훼손/금지 UPDATE·DELETE/승인 파일 다운로드 권한을 포함한다. 실행 SQL 중 변경·가드 거부 시험은 격리 fixture부터 수행한다.

G5는 전체 AC별 증거·편차·UAT 시나리오·QA 승인란·운영 계정/권한·보존/백업/장애 복구·배포/되돌림·사용자 매뉴얼·SAP/SAR 후속 범위 결정을 준비하는 단계다. 자동화 테스트 통과로 사람의 운영 사용 승인을 대신하지 않는다.


### 7.7 게이트 재기준화

v0.7.3 순서는 W00→G0→G1→G2→G3→G4→G5다. 기존 기능의 구현 이력은 재사용 증거이며 새 게이트 승인 기록이 아니다. G0의 MyBatis ADR·격리 MariaDB/복원·정리 allowlist·품질 도구·권한·LEGACY/TEST_ONLY 제거 계획을 먼저 보완한다. G1은 후보 문안 검토·업무 매핑 승인·compile/manifest, G2는 독립 MV/SA·저장 계약·세분 역할, G3은 canonical Word/실제 페이지 검증, G4는 Working Draft 재검토·공식 승인/이월/감사, G5는 전체 AC/UAT/QA·운영 seed·Part 11 영향평가를 완료 조건으로 사용한다. 실제 판정은 담당자의 승인 증거로 남긴다.

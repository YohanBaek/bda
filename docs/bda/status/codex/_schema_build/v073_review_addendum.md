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
| MariaDB 전용 project17_code_use_delete | 타당 | 보호 효과·대상 이벤트별 동등성 확인이 필요. 트리거 이름·개수 차이만으로 H2 동등성 PASS로 판정하지 않음. 실 MariaDB 거부 시험은 별도 격리 환경 대상 |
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


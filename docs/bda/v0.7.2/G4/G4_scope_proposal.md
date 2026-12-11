# G4 범위 제안 — 공식 검토·승인 snapshot과 MVP→MVR 승계 (2026-12-11)

상태: **제안. 사람 승인 전에는 구현하지 않는다**(G1~G4 요청 틀: 게이트별 사람 승인 후 진행).
근거: 명세 v0.7.2 §7.2.2~7.2.3, §7.7~7.9, §7.12, W00 `ac_plan.csv`의 primary_gate=G4 AC 26개, 현재 코드.
실제 승인·전자서명·운영 전환은 사람이 한다. 시험은 합성 승인 fixture(실제 서명 아님)와 임시 H2로만 한다.

## 1. 현재 시스템에 이미 있는 것 (시험용 P1 수준)

| 기능 | 코드 | 현재 한계 |
|---|---|---|
| 계획서 원천의 시험용 내부 확정(불변) | `PlanSourceService` (`P1_DATA_CONFIRMED`, `TEST_ONLY`) | 공식 승인 아님 |
| 승계 적격성 단일 정책 | `ApprovedPlanEligibility` | `OPERATIONAL`은 항상 `MVP_APPROVAL_REQUIRED`로 거부 |
| MVR 준비 영역으로 미리보기·선택 가져오기 | `PlanReportImportService`, `/studies/{study}/mvr/plan-import` | 보고서 본 입력(REPORT_INPUT)은 건드리지 않음 |
| 결과 파일 원본→검증→데이터셋 | `ReportResultService`, `/mvr/results`, `/mvr/datasets` | TEST_ONLY 데이터셋 |
| MVR 불변 체크포인트 | `/mvr/checkpoints`, `MvrCheckpointSqlGuard` | 데이터 체크포인트(DATA_APPROVED 성격) |
| 매핑 불명 요청 | `ResolutionRequests`, `/mvr/requests` | — |
| MVR Word 시험 출력 | `/mvr/word-output` | 시험본 |
| 섹션 감사 조회(관리자 매핑) | `/admin/document-mappings/.../audit` | 필드 감사 검색·다운로드 아님 |
| 양식 버전 비교(문서에만 있는 표식) | `TemplateVersionComparison` (오늘 추가) | 양식 비교이지 문서 버전 비교 아님 |

## 2. G4 AC별 상태와 할 일

| AC | 요구 | 상태(판단) | 할 일 |
|---|---|---|---|
| CORE03-AC-06 | 과제·문서 상태와 TEST_ONLY/승인 상태 구분 | 부분 | 공식 문서 상태 컬럼·화면 표시 |
| V06-AC-21, TXT03-AC-10, REP03-AC-12 | 승인 snapshot은 사용자명·코드·필드·마스터 변경 후에도 불변 | 부분(P1 원천은 불변) | 공식 승인 snapshot 테이블 + 불변 트리거 |
| IMP03-AC-01, V072-06 | 같은 MV의 승인 MVP만 MVR 원천 | 정책 틀 있음 | `OPERATIONAL` 경로를 공식 승인 snapshot에 연결 |
| IMP03-AC-02 | 승인 당시 resolved 값·Rich Text 재사용 | 부분 | 승인 snapshot에서 읽도록 가져오기 원천 교체 |
| IMP03-AC-03 | 원문 재평가는 Draft·사유·차이확인 후만 | 확인 필요 | 재평가 경로 추가 또는 확인 |
| IMP03-AC-04 | 결과 파일 시험번호·단위·검증상태 불일치 시 공식 사용 차단 | 부분(검증 단계 있음) | 공식 사용 차단 검사 확인 |
| IMP03-AC-05 | 보고서 직접값이 승인 계획서 데이터를 덮어쓰지 않음 | 부분 | 회귀 시험 |
| IMP03-AC-08 | 원천 변경 시 `SOURCE_REVISION_CHANGED` 알림만, 자동 재승계 금지 | 없음 | 알림 표시 |
| V07-09 | 승인 MVP 선택 → MVR 직접입력·승계·재치환·차이·감사 | 부분 | 위 항목 묶음 |
| V06-AC-24 | 기존 4종 문서·승계 회귀 | — | 회귀 시험 |
| V04-AC-32 | 공식 다운로드는 승인 조건, 시험본 TEST_ONLY 표시 | 부분(시험본 표시 있음) | 공식 다운로드 조건 |
| AUD03-AC-06, AUD03-AC-07, V07-11 | 필드 감사 검색·old/new 다운로드·권한별 마스킹 | 없음(섹션 감사만) | 감사 검색 화면·다운로드 |
| AUD03-AC-08, AUD03-AC-09 | 같은 문서 버전끼리 의미키 비교, 비교 불가 `FIELD_DIFF_UNAVAILABLE` | 없음 | 문서 버전 비교 |
| REP03-AC-13 | 표 행 차이 신규/수정/제외/순서 분류, 감사 검색 | 없음 | 버전 비교에 포함 |
| NFR03-AC-04 | 대량 export 권한·쿼터·TTL·취소·CSV injection 방어 | 없음 | 내보내기 job |
| AUD03-AC-02, AUD03-AC-03 | 비공식 복구 버퍼 모드는 QA 승인 전 비활성, 전환 감사 | 확인 필요 | 확인 후 결정 |
| IMP03-AC-06, IMP03-AC-07 | 레거시 승인 계획서는 QA 증거 없으면 승계 금지, `!!!`·서식 손실 UNVERIFIED | 차단은 됨(`legacyEnabled=false`) | QA 정책 전까지 비활성 유지 + 회귀 시험 |
| CSV03-AC-02 | 전자서명은 서명란과 구분해 공식기록 hash·의미·시각에 연결 | 없음 | 서명 기록 구조만(실제 서명은 사람·QA) |

"부분/확인 필요" 판단은 오늘 코드 훑어보기 기준이다. G4 시작 시 AC별로 시험으로 확정한다.

## 3. 제안 묶음 (순서대로, 각 묶음 끝에 전체 테스트)

1. **G4-a 공식 검토·승인 상태와 승인 snapshot**
   - 상태: `DRAFT → IN_REVIEW → DOCUMENT_APPROVED`, 반려 `REJECTED`(사유·검토이력 보존 → 새 Draft revision). `DATA_APPROVED`(P1 체크포인트)와 분리.
   - 승인 시 고정: template_version_id, manifest hash, resolved 값·Rich Text, field_catalog_revision, 코드·기관·사용자·단위 참조, 문서 파일 hash, 승인자, UTC.
   - DB: 새 migration **V51**(검토·승인 기록, 승인 snapshot, 불변 트리거). 적용은 사용자가 한다.
2. **G4-b 공식 MVP→MVR 승계**: `ApprovedPlanEligibility`의 `OPERATIONAL`을 승인 snapshot에 연결, 가져오기 원천 교체, `SOURCE_REVISION_CHANGED` 알림, 공식 다운로드 조건.
3. **G4-c 감사 검색·문서 버전 비교·내보내기**: 필드 감사 검색과 마스킹, 같은 문서 버전 비교(표 행 포함), 내보내기 job(TTL·CSV injection 방어).
4. **유지(구현 안 함)**: 레거시 승계(QA 정책 전 비활성), 실제 전자서명, 복구 버퍼 모드 운영 활성화.

예상 공수(W00 추정): G4 전체 7~14인일. G4-a 3~5, G4-b 2~4, G4-c 3~5.

## 4. 사람이 정할 것 (G4 시작 전)

| 번호 | 질문 | 선택에 따른 차이 |
|---|---|---|
| G4-Q1 | 위 범위·순서(G4-a → b → c, 4번 유지)로 진행해도 되는가? | 승인 시 G4-a부터 개발. 일부만 승인하면 그 묶음만. |
| G4-Q2 | 승인 흐름: 검토자 1명 + 승인자 1명(2단계)인가, 승인자 1명(1단계)인가? 각 역할은 어떤 권한(예: QA, 분석책임자)인가? | 2단계면 IN_REVIEW에서 검토 완료 단계와 화면이 하나 더 생긴다. |
| G4-Q3 | 본인이 작성한 문서를 본인이 승인하는 것을 막는가? | 막으면 작성자≠승인자 검사가 추가된다(일반적인 GxP 관행). |
| G4-Q4 | 승인 시 비밀번호 재입력(전자서명 성격)을 요구하는가, 승인 기록만 남기는가? | 재입력은 Part 11 평가 대상이 되어 QA 검토가 필요하다. 기록만 남기면 "시스템 승인 기록"이고 공식 서명은 별도. |
| G4-Q5 | V51 migration을 G4-a에서 만들어도 되는가?(적용은 사용자) | 거절하면 G4-a를 시작할 수 없다. |

## 5. G5 준비물 (G4 이후)

명세 §12.3: 후속 범위 결정자료, UAT 계획, CSV/RTM·증거 인덱스, 편차·잔여시험, QA 운영 승인 체크리스트, SAP/SAR Workspace 구조 결정 요청. G4 결과가 RTM·증거의 입력이므로 G4 이후에 작성한다. 정식 UAT·CSV 평가·QA 승인·전자서명·운영 전환은 사람이 한다.

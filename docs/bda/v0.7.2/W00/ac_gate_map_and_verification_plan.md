# v0.7.2 전체 AC 게이트/검증 계획

정본 MD §10의 전체230 ID를 파싱했다. KEEP162/REVISE34/RETIRE5 + V07 12/V071 8/V072 9. 실행225, 폐기5는 대체 ID 추적만 수행한다. 이전 MD를 기준으로 사용하지 않았고 과거 G1 PASS는 자동 이월하지 않았다.

W00 PASS13은 읽기 전용 조사/계획 확인이다. 현재 DB/실제 UI/Word 실행/시안 브라우저 조작 관련8개는 BLOCKED. G1~G5 204개와 RETIRE5는 NOT_RUN(폐기는 실행 제외). 사람 승인은 모두 NOT_HUMAN_APPROVED다. G5 승인 의존은 실행 때 QA_HOLD/BLOCKED를 명시한다. 전체 W00/G1 gate 통과를 선언하지 않는다.

| 주 게이트 | 실행 대상 | 환경/fixture |
|---|---:|---|
| W00 | 21 | source/명세·마스킹 과거 집계. 현DB/실UI 미확인 |
| G1 | 72 | 합성 OOXML/DB/API·실제 관리자4탭/권한 |
| G2 | 47 | typed Draft/Project·2사용자 충돌·실제 편집UI |
| G3 | 48 | 승인된 Word/renderer·0/1/N행·hash/좌표 |
| G4 | 26 | 합성 승인상태·같은/다른 Project·불변 원천/감사 |
| G5 | 11 | 업무 승인 시나리오/목표·사람 UAT/CSV/QA |
| 합계 | 225 | RETIRE5 제외 |

기계 판독 정본은 [ac_plan.csv](ac_plan.csv)다. 각 ID의 시험 ID·게이트/후속·환경·fixture·기대값·증거·상태·책임자·예상공수·선행 의존/미결을 포함한다. 공수는 gate 예비 범위이며 시험 설계 후 세분화한다. 게이트 배정을 임의 변경하지 않았다.

책임자는 역할 기준이며 실제 담당자 실명/검토자와 회사 검증 환경은 TBD다. 배정·QA 승인·업무 서명을 임의 생성하지 않았다.

## 전체 ID별 계획

| ID | 처리 | 주/후속 | 시험 ID | 상태 | 합격 기준·현재 범위/미결 |
|---|---|---|---|---|---|
| V06-AC-01 | RETIRE | — / V07-01 | RETIRED-V06-AC-01 | NOT_RUN | 신규 원본 38종/74위치 재현; header/footer 중복 없음; RETIRE 실행 제외; 대체 V07-01 |
| V06-AC-02 | KEEP | G1 / — | G1-V06-AC-02 | NOT_RUN | 분할 run 표식 치환 후 서식 보존; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-03 | REVISE | G1 / — | G1-V06-AC-03 | NOT_RUN | 한글 alias는 Word 원본에 유지하고 내부 binding에서 실제 컬럼·역할·참조 관계를 검증한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-04 | REVISE | G1 / — | G1-V06-AC-04 | NOT_RUN | 미등록 alias 원문 유지, REVIEW_REQUIRED 및 FEATURE_MISSING 등 원인 표시.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-05 | KEEP | G1 / — | G1-V06-AC-05 | NOT_RUN | 없는 테이블/컬럼 각각 확인 필요 표시; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-06 | KEEP | G1 / — | G1-V06-AC-06 | NOT_RUN | 존재하지만 다른 의미 컬럼 자동확정 금지; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-07 | KEEP | G3 / G4 | G3-V06-AC-07 | NOT_RUN | 참조형 사용자 ID 대신 성명 출력; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-08 | KEEP | G3 / G4 | G3-V06-AC-08 | NOT_RUN | 분석책임자 두 위치 동일값; 운영책임자/분석담당자 구분; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-09 | KEEP | G2 / G3 | G2-V06-AC-09 | NOT_RUN | 역할 0/복수 서명 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-10 | KEEP | G2 / G3/G4 | G2-V06-AC-10 | NOT_RUN | 일정 4개 event 분리 및 계획/실제 구분; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-11 | KEEP | G3 / — | G3-V06-AC-11 | NOT_RUN | 종/매질 ID 대신 승인 표시값; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-12 | KEEP | G1 / — | G1-V06-AC-12 | NOT_RUN | output_en 두 위치 다른 selector; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-13 | KEEP | G1 / G2/G3 | G1-V06-AC-13 | NOT_RUN | UNIT 미존재 시 보류; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-14 | REVISE | G3 / G4 | G3-V06-AC-14 | NOT_RUN | 시약 0/1/N행 및 과제별 확정 규격·Lot/CoA/MASTER/비적용 원천 정합.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-15 | KEEP | G3 / — | G3-V06-AC-15 | NOT_RUN | 기기 0/1/N행 정확성 및 행별 4열 정합; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-16 | KEEP | G2 / — | G2-V06-AC-16 | NOT_RUN | 타 과제 사용행 조회 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-17 | KEEP | G1 / — | G1-V06-AC-17 | NOT_RUN | 미지원 반복/조건 실행 금지; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-18 | KEEP | G1 / — | G1-V06-AC-18 | NOT_RUN | SQL/함수/중첩 콜론 거부; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-19 | REVISE | G1 / — | G1-V06-AC-19 | NOT_RUN | 원본 불변, 컴파일본 별도 revision 및 hash·manifest 연결.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-20 | KEEP | G3 / G4 | G3-V06-AC-20 | NOT_RUN | 미해결 매핑 공식 발행 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-21 | KEEP | G4 / — | G4-V06-AC-21 | NOT_RUN | 사용자명 변경 후 승인 snapshot 불변; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-22 | KEEP | G2 / — | G2-V06-AC-22 | NOT_RUN | 동시 수정 충돌 및 Audit 실패 롤백; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-23 | REVISE | G3 / — | G3-V06-AC-23 | NOT_RUN | Full/Partial 포함 비표식 후보를 분류하고 미해결 시 공식 발행 차단.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V06-AC-24 | KEEP | G4 / — | G4-V06-AC-24 | NOT_RUN | 기존 4종 문서 및 승인 승계 회귀 시험; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| CORE03-AC-01 | REVISE | W00 / — | W00-CORE03-AC-01 | PASS | 현행 단일 MD만으로 데이터/UI/API/게이트/시험을 정의하고 구 MD를 요구하지 않는다.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| CORE03-AC-02 | KEEP | G1 / — | G1-CORE03-AC-02 | NOT_RUN | 일반 표시 문법은 `$$...$$`·`{$...$}`만 활성이다. MVP 시약/기기 2개 표는 등록된 제한형 행 컬렉션 앵커만 활성이고, 다른 `{%repeat}`와 모든 `{%if}`는 `DEFERRED`다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| CORE03-AC-03 | KEEP | G3 / — | G3-CORE03-AC-03 | NOT_RUN | 승인된 MVP 시약/기기 2개 표가 컴파일된 경우를 제외하고, 보류 지시어가 활성 출력범위에 있으면 공식 DOCX/PDF 생성이 중단된다. 허용 표에도 미컴파일 표식 잔존 시 중단된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| CORE03-AC-04 | KEEP | G2 / — | G2-CORE03-AC-04 | NOT_RUN | MV/SA는 별도 Project이며 연계 FK·자동 Project 연결이 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| CORE03-AC-05 | REVISE | W00 / G1~G5 | W00-CORE03-AC-05 | PASS | W00 승인 전 코드·DB·설정·권한·데이터 변경 금지; 기존 기능 재사용 및 삭제 금지.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| CORE03-AC-06 | KEEP | G4 / — | G4-CORE03-AC-06 | NOT_RUN | Project/Study/문서 상태와 TEST_ONLY/승인 상태를 구분한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-01 | KEEP | G2 / — | G2-PRJ03-AC-01 | NOT_RUN | (`project_type`,`study_no`) 유일성과 Project 1:1 Study 등록이 트랜잭션으로 보장된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-02 | KEEP | G2 / — | G2-PRJ03-AC-02 | NOT_RUN | MV Project에 MVP/MVR, SA Project에 SAP/SAR만 생성할 수 있다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-03 | KEEP | G2 / — | G2-PRJ03-AC-03 | NOT_RUN | Project 최초 등록에서 species/matrix/analyte/기관/제품 입력, 타입별 필수/NA 적용.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-04 | KEEP | G2 / — | G2-PRJ03-AC-04 | NOT_RUN | 검체분석기관/의뢰사/대조약 제조사의 역할별 FK가 별도 저장된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-05 | KEEP | G2 / — | G2-PRJ03-AC-05 | NOT_RUN | eligible=false 또는 INACTIVE 기관은 대조약 제조사로 신규 선택할 수 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-06 | KEEP | G2 / — | G2-PRJ03-AC-06 | NOT_RUN | 사용자 ACTIVE/퇴사 조건에 따라 로그인과 현재 세션이 제어되며 옛 기록 작성자 정보는 보존된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-07 | KEEP | G2 / — | G2-PRJ03-AC-07 | NOT_RUN | 분석책임/분석담당/QC/QA 역할을 코드로 지정하고 실제 사용자 검색 선택한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-08 | KEEP | G2 / — | G2-PRJ03-AC-08 | NOT_RUN | 예정일·실제일이 별도 원천으로 저장되며 MVP/MVR 라벨이 구분된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-09 | REVISE | G1 / G2/G4 | G1-PRJ03-AC-09 | NOT_RUN | 승인된 코드 revision만 신규 선택 가능; 승인 후 수정은 새 revision·재승인, 사용 이력 있으면 삭제 금지, INACTIVE 가능.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| PRJ03-AC-10 | KEEP | G1 / — | G1-PRJ03-AC-10 | NOT_RUN | 미사용 코드 삭제 후 같은 item_key 재사용 불가.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-01 | KEEP | G1 / — | G1-MAP03-AC-01 | NOT_RUN | Word 페이지에서 일반 `$$...$$` 클릭 후 한글명+물리 ID/안정 필드 ID를 보고 연결한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-02 | KEEP | G1 / — | G1-MAP03-AC-02 | NOT_RUN | 동일 의미 필드의 header/footer/body occurrence가 일괄 연결되고 관리자에서 대상 확인한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-03 | REVISE | G1 / — | G1-MAP03-AC-03 | NOT_RUN | 같은 문자열의 서로 다른 역할·Rich Text 슬롯은 별도 field_definition_id로 맵핑된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-04 | KEEP | G1 / — | G1-MAP03-AC-04 | NOT_RUN | alias의 field owner 변경·폐기 후 재할당이 불가하다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-05 | KEEP | G1 / — | G1-MAP03-AC-05 | NOT_RUN | 미등록/모호 토큰은 검증 오류+조치 Drawer를 표시하고 자동 첫 후보 선택 금지.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-06 | KEEP | G1 / G2/G3 | G1-MAP03-AC-06 | NOT_RUN | 5.3 및 7. 분석방법 등 미매핑 항목은 목차만 표시한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-07 | KEEP | G1 / — | G1-MAP03-AC-07 | NOT_RUN | 원본/승인 템플릿 개정은 hash·manifest·change-control·승인자/UTC와 함께 새 버전이다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-08 | KEEP | G1 / — | G1-MAP03-AC-08 | NOT_RUN | 사용 이력 있는 mapping/field 정의는 기존 승인 사용처를 훼손하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-09 | KEEP | G1 / — | G1-MAP03-AC-09 | NOT_RUN | Word run 분할·표·머리글·바닥글에서 표식 위치가 정확히 스캔된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| MAP03-AC-10 | REVISE | G1 / G3 | G1-MAP03-AC-10 | NOT_RUN | 업로드 원본별 실제 Word 댓글 전수 등록·원문/anchor/분류 대조 및 생성본 제거. 동봉본은 0건; 댓글 포함 합성 fixture로 양성 시험.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-01 | KEEP | G1 / — | G1-TXT03-AC-01 | NOT_RUN | 원문 `$$table.column$$`은 안정 field ID+catalog revision AST로 저장된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-02 | REVISE | G1 / G3 | G1-TXT03-AC-02 | NOT_RUN | 복합 슬롯은 개수와 무관하게 발생 위치별 고유 binding 및 업무 의미별 field ID로 독립 저장/출력. 동봉본 0개; 복수 슬롯 합성 fixture로 검증.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-03 | KEEP | G3 / — | G3-TXT03-AC-03 | NOT_RUN | Rich Text 굵게/기울임/밑줄/위·아래첨자/줄바꿈이 미리보기·DOCX에서 유지된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-04 | KEEP | G3 / — | G3-TXT03-AC-04 | NOT_RUN | FIELD_REF는 단일 패스. 치환된 데이터에 `$$`가 있어도 재귀 평가하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-05 | KEEP | G2 / — | G2-TXT03-AC-05 | NOT_RUN | RICH_TEXT_BLOCK은 다른 문안의 참조 원천으로 선택할 수 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-06 | KEEP | G3 / — | G3-TXT03-AC-06 | NOT_RUN | 한글 조사는 자동 변경하지 않고 위험 인접 문구는 warning/수동 검토를 요구한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-07 | KEEP | G1 / G2/G3 | G1-TXT03-AC-07 | NOT_RUN | UNIT의 revision/표시/환산은 기존 공통 코드 기반이고 별도 단위 마스터 중복 생성 금지.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-08 | KEEP | G3 / — | G3-TXT03-AC-08 | NOT_RUN | 미해결 필수 필드·표식/legacy `!!!`가 공식 출력에 남으면 발행 중단.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-09 | KEEP | G2 / — | G2-TXT03-AC-09 | NOT_RUN | 입력길이 20,000자·토큰100개 잠정 한도를 넘으면 위치/수를 알리고 서버가 거부한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TXT03-AC-10 | KEEP | G4 / — | G4-TXT03-AC-10 | NOT_RUN | 코드/필드 revision 변경 후 기존 승인 resolved snapshot은 변하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-01 | KEEP | G4 / — | G4-IMP03-AC-01 | NOT_RUN | 운영 MVR은 동일 MV 승인 MVP, SAR은 동일 SA 승인 SAP만 가져올 수 있다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-02 | KEEP | G4 / — | G4-IMP03-AC-02 | NOT_RUN | 기본 import는 승인 당시 resolved Rich Text/값을 고정해 재사용한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-03 | KEEP | G4 / — | G4-IMP03-AC-03 | NOT_RUN | 명시적 원문 재평가는 Draft/사유/차이확인 후만 가능하고 원본 승인값 불변.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-04 | KEEP | G4 / G5 | G4-IMP03-AC-04 | NOT_RUN | 결과 파일의 시험번호 불일치·UNIT/검증상태 불일치가 공식 사용을 차단한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-05 | KEEP | G4 / — | G4-IMP03-AC-05 | NOT_RUN | MVR/SAR 직접 입력·실적값은 승인 계획서 데이터를 덮어쓰지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-06 | KEEP | G4 / — | G4-IMP03-AC-06 | NOT_RUN | 레거시 승인 계획서는 QA 증거/서식 대조/해시/승인 기록 없으면 운영 승계 금지.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-07 | KEEP | G4 / — | G4-IMP03-AC-07 | NOT_RUN | legacy Rich Text의 mark 손실·`!!!` 미해결을 UNVERIFIED로 표시하고 임의 복원하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| IMP03-AC-08 | KEEP | G4 / — | G4-IMP03-AC-08 | NOT_RUN | 계획서 원천 변경 시 보고서에 출처 변경 알림만 표시하고 자동 재승계 금지.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| UX03-AC-01 | KEEP | G2 / G4/G5 | G2-UX03-AC-01 | NOT_RUN | 문서 작성 필수 작업은 관리 메뉴 이동 없이 완수한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| UX03-AC-02 | REVISE | G2 / G4/G5 | G2-UX03-AC-02 | NOT_RUN | 2영역 편집·문서 탭·목차 탐색에서 context·미저장 입력이 유지되고 별도 Workspace 경유/강제 단계 전환이 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| UX03-AC-03 | KEEP | G2 / G5 | G2-UX03-AC-03 | NOT_RUN | Drawer/모달 뒤로/닫기 후 목차·scroll·focus·cursor·입력값 복구가 100%다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| UX03-AC-04 | KEEP | G2 / — | G2-UX03-AC-04 | NOT_RUN | 코드·마스터·매핑 누락 시 추가/요청/상태/담당자/원래 필드 재연결이 존재한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| UX03-AC-05 | REVISE | G5 / — | G5-UX03-AC-05 | NOT_RUN | G5 정식 UAT 전 UX_ACCEPTANCE_TARGETS 승인 revision·시험 계획 필요; 에이전트 예비시험은 별도.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| UX03-AC-06 | KEEP | G5 / — | G5-UX03-AC-06 | NOT_RUN | 5명×3과업=15회 시도에서 90%는 14회 이상 성공이고 통계적 보증이라고 표현하지 않는다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| UX03-AC-07 | REVISE | G5 / — | G5-UX03-AC-07 | NOT_RUN | 목록→편집 1회, 편집 중 새 탭/관리 route/강제 단계 전환 0회, 보고서 핵심 조작≤6회, 일반 저장≤3조작은 §7.11의 측정 정의 및 잠정 목표에 따라 평가한다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| UX03-AC-08 | REVISE | G2 / — | G2-UX03-AC-08 | NOT_RUN | 키보드만으로 핵심 폼·문서 탭·목차·Drawer·Modal·오류 이동을 수행하고 포커스가 복귀한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-01 | KEEP | G2 / G4 | G2-AUD03-AC-01 | NOT_RUN | 서버 영속 Draft 자동저장마다 Audit delta·working revision이 같은 transaction으로 저장된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-02 | KEEP | G4 / — | G4-AUD03-AC-02 | NOT_RUN | QA 변경 승인 전 비공식 복구 버퍼 모드가 운영 활성화되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-03 | KEEP | G4 / — | G4-AUD03-AC-03 | NOT_RUN | 자동저장 모드 전환시 승인증거·기존 버퍼 정리·전환 Audit가 필요하다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-04 | KEEP | G2 / — | G2-AUD03-AC-04 | NOT_RUN | 제출/검토 이력 있는 문서의 필드 수정/삭제는 반려 Draft라도 사유 필수다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-05 | KEEP | G2 / — | G2-AUD03-AC-05 | NOT_RUN | 일반 DB 계정으로 Audit UPDATE/DELETE/TRUNCATE가 실패한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-06 | KEEP | G4 / — | G4-AUD03-AC-06 | NOT_RUN | 필드 감사 조회는 project/document/section/field/user/action/time/reason 검색과 old/new 다운로드를 지원한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-07 | KEEP | G4 / — | G4-AUD03-AC-07 | NOT_RUN | Audit의 권한 없는 데이터 old/new는 조회/다운로드 모두 가려진다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-08 | KEEP | G4 / — | G4-AUD03-AC-08 | NOT_RUN | 버전 비교는 같은 문서끼리 snapshot 기반 의미 키로 계산되며 승인 값 재계산 금지다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-09 | KEEP | G4 / — | G4-AUD03-AC-09 | NOT_RUN | 비교 불가능한 레거시 필드는 FIELD_DIFF_UNAVAILABLE로 노출한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| AUD03-AC-10 | KEEP | G2 / — | G2-AUD03-AC-10 | NOT_RUN | 삭제 거부 및 코드 사용 중지 event를 실제 DELETE와 구분한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| DOC03-AC-01 | REVISE | G1 / — | G1-DOC03-AC-01 | NOT_RUN | 동봉 v0.7 Word SHA-256과 원본/컴파일본 hash·보존을 검증한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| DOC03-AC-02 | REVISE | G1 / — | G1-DOC03-AC-02 | NOT_RUN | 동봉본은 작성용 업로드 후보이며 승인된 컴파일본이 아니다. §11의 95 occurrence/59종/48 기존 SDT/47 미생성 SDT 및 실제 댓글 0건 검증.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| DOC03-AC-03 | KEEP | G1 / G3/G4 | G1-DOC03-AC-03 | NOT_RUN | `{%if}` 보류지시어 방침은 단 하나: 파서 실행/자동제거 안함. 활성 범위 공식 발행 차단.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| DOC03-AC-04 | REVISE | G3 / G4 | G3-DOC03-AC-04 | NOT_RUN | 승인된 활성 범위의 컴파일본 작성용 표식 0건; 공식 생성본 전체 미해결 표식·SDT·댓글 0건. 보류 범위는 TEST_ONLY.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| DOC03-AC-05 | KEEP | G3 / — | G3-DOC03-AC-05 | NOT_RUN | Word header/footer/TOC/표 번호·이미지·서식이 적격성 시험 환경에서 문서별로 시각 검증된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| DOC03-AC-06 | KEEP | G1 / — | G1-DOC03-AC-06 | NOT_RUN | 템플릿 수정은 승인자·변경관리·새 SHA-256·manifest 연계 후 이전 버전을 보존한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| NFR03-AC-01 | KEEP | G5 / — | G5-NFR03-AC-01 | NOT_RUN | p95 요청≥100개·nearest-rank 방식과 timeout/오류를 별도로 집계한다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| NFR03-AC-02 | KEEP | G5 / — | G5-NFR03-AC-02 | NOT_RUN | 부하 데이터량·동시사용자·HW/DB/네트워크·캐시·버전을 명시하지 않으면 PASS 불가.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| NFR03-AC-03 | KEEP | G5 / — | G5-NFR03-AC-03 | NOT_RUN | MVR 섹션 미리보기 5초·diff 10초·Audit 검색 3초는 잠정 기준과 승인 기준을 구분한다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| NFR03-AC-04 | KEEP | G4 / — | G4-NFR03-AC-04 | NOT_RUN | 대량 export의 파일권한·쿼터·TTL·취소·CSV injection 방어가 동작한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| CSV03-AC-01 | KEEP | G5 / — | G5-CSV03-AC-01 | NOT_RUN | URS/FS/DS/RA/RTM/테스트케이스·편차·최종 VSR이 기능별로 연결된다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| CSV03-AC-02 | KEEP | G4 / — | G4-CSV03-AC-02 | NOT_RUN | 전자서명은 서명 표시란과 구분해 승인된 공식기록 hash/의미/시각에 연결된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| CSV03-AC-03 | KEEP | G5 / — | G5-CSV03-AC-03 | NOT_RUN | 규제 적용성/UX/NFR/자동저장 정책·레거시 이관 QA_HOLD가 승인 없이는 운영 PASS 되지 않는다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| CSV03-AC-04 | KEEP | G5 / — | G5-CSV03-AC-04 | NOT_RUN | 원본·결과·서명·Audit·변경 전후 snapshot이 보존 정책·DRP/복구 시험과 연결된다.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| CSV03-AC-05 | REVISE | W00 / G1~G5 | W00-CSV03-AC-05 | PASS | W00 결과 근거로 승인된 범위에서 기존 기능 재사용·중복 구조 개선/이관을 수행한다. 승인 전 변경 금지.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| REP03-AC-01 | REVISE | G1 / G3 | G1-REP03-AC-01 | NOT_RUN | 동봉 MVP의 5.2 시약 및 6. 기기 표만 안정 block_key와 헤더/문맥으로 식별; 표 번호·쪽수는 힌트.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-02 | KEEP | G2 / G3 | G2-REP03-AC-02 | NOT_RUN | 시약·기기 등록은 마스터와 Project별 실제 사용 목록으로 분리되며 **마스터 전체가 자동 출력되지 않는다**.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-03 | KEEP | G3 / — | G3-REP03-AC-03 | NOT_RUN | 시약 표는 Name/CAS/Specification/Manufacturer 4열이며 Project의 선택 N행과 Word 출력 N행이 정확히 일치한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-04 | KEEP | G3 / — | G3-REP03-AC-04 | NOT_RUN | 기기 표는 Name/Model/Manufacturer/Country 4열이며 Project 선택 N행과 Word 출력 N행이 정확히 일치한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-05 | KEEP | G1 / — | G1-REP03-AC-05 | NOT_RUN | 레거시 예시행의 `{%repeat=`와 `%}`는 **허용 표의 컴파일 과정에서만** 사라지고, 다른 `{%repeat}`/`{%if}`는 자동 해석되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-06 | KEEP | G3 / — | G3-REP03-AC-06 | NOT_RUN | 등록되지 않은 예시 Acetic acid/LC/MS-MS/placeholder 값이 문서에 자동 기본 출력되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-07 | KEEP | G2 / — | G2-REP03-AC-07 | NOT_RUN | `display_order`·포함 여부 변경이 Word 행 순서·행 수에 즉시 반영되고 변경 감사가 남는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-08 | KEEP | G3 / G4 | G3-REP03-AC-08 | NOT_RUN | 시약 규격/제조사 및 기기 4열 값은 실제 Master/Lot/Study 사용 revision을 표시하며 샘플값을 덮어쓰기 기본값으로 사용하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-09 | KEEP | G3 / — | G3-REP03-AC-09 | NOT_RUN | Project별 사용 목록이 0건이거나 필수 4열이 UNSET일 때 승인 규칙 없는 `-`/예시로 대체하지 않고 공식 생성이 차단된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-10 | KEEP | G2 / — | G2-REP03-AC-10 | NOT_RUN | `물질-시약-기기 관리` Drawer에서 선택 후 Project·MVP·목차·스크롤·미저장 입력이 100% 보존되고 관리자 메뉴 이동은 0회다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-11 | KEEP | G2 / — | G2-REP03-AC-11 | NOT_RUN | `row_revision` 경합·다중 선택/재정렬이 무음 덮어쓰기로 처리되지 않고 오류 및 비교 화면을 제공한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-12 | KEEP | G4 / — | G4-REP03-AC-12 | NOT_RUN | 승인 MVP의 행 스냅샷은 Master/Study 사용행이 바뀌어도 불변이며, MVR 기본 가져오기는 승인 당시 행 값을 사용한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-13 | KEEP | G4 / — | G4-REP03-AC-13 | NOT_RUN | 사용행 및 표 행 차이를 신규/수정/제외/순서 변경으로 분류하고 Audit에서 Project·목차·행·열·사용자·UTC·사유 검색 가능하다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-14 | KEEP | G3 / — | G3-REP03-AC-14 | NOT_RUN | 시약/기기 표 Word 렌더 후 머리글·4열 서식·테두리·표 순서가 유지되고 표의 미해결 반복 토큰이 0건이다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-15 | KEEP | G3 / — | G3-REP03-AC-15 | NOT_RUN | 허용되지 않은 표/문서 유형에서 컬렉션 엔진 호출 시 `COLLECTION_BINDING_UNSUPPORTED`를 반환하고 발행을 차단한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| REP03-AC-16 | KEEP | G3 / — | G3-REP03-AC-16 | NOT_RUN | 시약/기기 기능만 정상이어도 활성 범위에 미지원 `{%if}` 등이 남으면 공식 문서는 여전히 발행 불가다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-01 | REVISE | G1 / — | G1-TBL032-AC-01 | NOT_RUN | 시약 5행 합성/승인된 참고 fixture를 현재 Word 시약 헤더·안정 block_key에 연결한다. 구 byh 파일 불필요.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-02 | REVISE | G3 / — | G3-TBL032-AC-02 | NOT_RUN | 시약 4행/5행 별개 fixture를 구분하고 Methanol 등 다른 과제 데이터가 자동 추가되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-03 | KEEP | G3 / — | G3-TBL032-AC-03 | NOT_RUN | `Acetic acid` 규격 `≥99.0%` / `0.995-1.005 mol/l` 차이를 과제별 출력 snapshot으로 유지하고 임의 덮어쓰지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-04 | KEEP | G3 / — | G3-TBL032-AC-04 | NOT_RUN | 이미지의 시약 제조사와 실 MVP `-` 간 차이를 source/value_state로 설명하고 임의 default 복제하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-05 | KEEP | G3 / — | G3-TBL032-AC-05 | NOT_RUN | 기기 `- LC-40`, `TQ5500+(2)`, `Japan`, `USA`를 정확히 유지하고 Model 문자열에서 가상 호기를 추출하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-06 | KEEP | W00 / G1/G2 | W00-TBL032-AC-06 | BLOCKED | 현행 마스터 CRUD의 실 구현/부분/미구현/검증불가 상태를 소스 위치와 테스트 근거로 기록한다.; 마스터 소스 상태는 분류했으나 현재 DB·실제 UI 실행 근거 미확인 |
| TBL032-AC-07 | KEEP | W00 / G2 | W00-TBL032-AC-07 | BLOCKED | 현행 Project별 시약·기기 사용목록의 별도 소유권/다중 선택 기능을 실 DB·API로 확인한다.; 현재 실 DB/API 실행 미검증 |
| TBL032-AC-08 | KEEP | W00 / G2/G3 | W00-TBL032-AC-08 | BLOCKED | 8개 열의 원천 조회·override·revision·UNSET/NA 처리 가능 여부를 실 코드/DB에서 확인한다.; 실제8열 override/DB 런타임 미검증 |
| TBL032-AC-09 | KEEP | W00 / G1/G3 | W00-TBL032-AC-09 | PASS | 실제 Template→Word 표→컬렉션 바인딩이 존재하는지 증명하고, 없다면 미구현으로 분류한다.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| TBL032-AC-10 | KEEP | W00 / G3 | W00-TBL032-AC-10 | BLOCKED | 작성용 예시 행→canonical 행→Project N행 Word 출력 실제 구현과 샘플 잔존 검사 유무를 확인한다.; 실제 N행 생성/샘플 잔존 미검증 |
| TBL032-AC-11 | KEEP | W00 / G2/G3 | W00-TBL032-AC-11 | BLOCKED | 현행 사용자 화면에서 관리 메뉴 이동 없이 Master 선택 Drawer→MVP 복귀 및 미리보기를 끝낼 수 있다.; 실제 Drawer 선택·복귀/preview 미검증 |
| TBL032-AC-12 | KEEP | W00 / G4 | W00-TBL032-AC-12 | BLOCKED | 시약·기기 행의 승인 snapshot 및 row_revision/Audit/Diff 동작을 시스템 근거로 확인한다.; 실제 승인 snapshot/Audit/diff 미검증 |
| TBL032-AC-13 | KEEP | G3 / — | G3-TBL032-AC-13 | NOT_RUN | 5/4/2/0행 실제 Word 테스트 결과가 존재하고 행 수·4열·순서·원천값이 일치한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-14 | KEEP | W00 / — | W00-TBL032-AC-14 | PASS | `UNVERIFIABLE`을 미구현이나 PASS로 오기록하지 않고 실제 코드·테이블·테스트 증거로 등급을 판정한다.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| TBL032-AC-15 | KEEP | G1 / — | G1-TBL032-AC-15 | NOT_RUN | 관리자 Word 표 클릭 시 한글 표시명+stable field ID 4개가 제안되고 검토·승인 후 매핑된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-16 | KEEP | G1 / — | G1-TBL032-AC-16 | NOT_RUN | Word 표 인덱스/페이지/표시 목차가 바뀌어도 section_key/block_key/헤더 fingerprint·앵커로 대상 두 표를 식별한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-17 | KEEP | G3 / — | G3-TBL032-AC-17 | NOT_RUN | 프로젝트별 선택 목록 N개만 출력하고 마스터 전체 또는 원본 예시 5행/2행은 자동 출력하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-18 | KEEP | G3 / — | G3-TBL032-AC-18 | NOT_RUN | Word 렌더러는 정확히 4열로 시약/기기 사용행을 생성하고 헤더·표 테두리·서식을 보존한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-19 | KEEP | G1 / — | G1-TBL032-AC-19 | NOT_RUN | 출력 셀을 위한 참조 키가 stable field_definition_id에 묶이고 물리 컬럼명 변경 후에도 같은 매핑이 유지된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-20 | KEEP | G2 / — | G2-TBL032-AC-20 | NOT_RUN | 미사용/제외/정렬·동시 변경이 Audit/row_revision 규칙을 따르고 승인된 행 snapshot을 변조하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-21 | KEEP | G2 / — | G2-TBL032-AC-21 | NOT_RUN | 등록 없음을 마스터 0건/과제 사용 0건/Template 미연결/UNSET으로 구분해 메시지와 해결 버튼을 표시한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-22 | KEEP | G3 / — | G3-TBL032-AC-22 | NOT_RUN | 교차 Project 정보 참조와 허용 외 `{%repeat}` 실행을 서버에서 거부하고 오류/감사 기록을 남긴다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-23 | KEEP | G3 / — | G3-TBL032-AC-23 | NOT_RUN | 문서 생성 완료 시 rendered row N=사용목록 snapshot N, 미해결 표식 0, 샘플값 누출 0을 자동 대조한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| TBL032-AC-24 | REVISE | W00 / G1~G5 | W00-TBL032-AC-24 | PASS | 이 명세 단독으로 개발 에이전트가 W00 증거·게이트별 승인된 구현/시험·manifest·RTM을 제출한다.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V04-AC-01 | KEEP | W00 / — | W00-V04-AC-01 | BLOCKED | W00에서 기관·코드·표준품·시약·기기 마스터의 현행 기능·실제 테이블·API·화면과 누락 기능을 근거로 판정한다.; 현재 실 테이블·사용처 RO 확인 필요 |
| V04-AC-02 | KEEP | G2 / — | G2-V04-AC-02 | NOT_RUN | 미사용/사용 중 코드·마스터의 수정·비활성/삭제 정책과 이력·동시성을 DB·API·UI에서 동일하게 적용한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-03 | KEEP | G2 / — | G2-V04-AC-03 | NOT_RUN | 시약·기기 마스터 0건, 과제 선택 0건, 선택 N건을 구분한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-04 | REVISE | G1 / — | G1-V04-AC-04 | NOT_RUN | 관리자가 문서 템플릿 단일 메뉴의 기본정보/매핑 항목/확정 필요/버전 관리 4탭에서 업로드부터 미확정 해결까지 완료한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-05 | KEEP | G1 / — | G1-V04-AC-05 | NOT_RUN | 일반 작성자는 템플릿 업로드·매핑 수정·교체/삭제 API와 UI에 접근할 수 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-06 | KEEP | G1 / — | G1-V04-AC-06 | NOT_RUN | 원본 DOCX 업로드 후 원본 SHA-256·버전·양식번호·발효일·업로더를 기록한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-07 | KEEP | G1 / — | G1-V04-AC-07 | NOT_RUN | 템플릿 원본을 권한 범위에서 바이트 동일하게 다운로드하며 다운로드 감사를 남긴다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-08 | REVISE | G1 / — | G1-V04-AC-08 | NOT_RUN | 표지·본문·표·서명·목차·header/footer 등 지원 story의 scalar/compound/제한형 repeat 발생 위치 등록.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-09 | KEEP | G1 / — | G1-V04-AC-09 | NOT_RUN | 동일 표식이 여러 페이지에 있어도 각 위치는 고유 occurrence/binding_key를 가진다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-10 | KEEP | G1 / — | G1-V04-AC-10 | NOT_RUN | 실제 DB 컬럼만 존재하고 승인된 Field Catalog/유효 어댑터가 없으면 AUTO_CONFIRMED가 되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-11 | KEEP | G1 / — | G1-V04-AC-11 | NOT_RUN | 활성 Field Catalog 단일 별칭·실제 어댑터·타입/locale/role/scope가 모두 일치하면 AUTO_CONFIRMED가 된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-12 | REVISE | G1 / — | G1-V04-AC-12 | NOT_RUN | 같은 문자열이 다른 역할을 의미하면 자동 확정·일괄 전파 금지; 역할별 안정 field ID와 selector 확인.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-13 | KEEP | G1 / — | G1-V04-AC-13 | NOT_RUN | 동일 의미/role/locale 일반 필드가 여러 위치에 있으면 영향 N건을 제시한 후 안전하게 전파한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-14 | REVISE | G1 / G3 | G1-V04-AC-14 | NOT_RUN | 동일 문자열의 복합 슬롯 N곳은 업무 의미별 독립 필드 및 고유 occurrence로 매핑. 현재 원본 0개; 합성 fixture로 회귀시험.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-15 | KEEP | G1 / — | G1-V04-AC-15 | NOT_RUN | 미등록/모호/보류 필드는 REVIEW_REQUIRED/UNMAPPED/DEFERRED로 보이고 위치·수정 경로를 제공한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-16 | KEEP | G1 / — | G1-V04-AC-16 | NOT_RUN | 연결 가능한 소스 필드가 없을 때 요청번호·상태로 관리자 필드 보완을 관리하고 추측값으로 확정하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-17 | KEEP | G1 / G2/G4 | G1-V04-AC-17 | NOT_RUN | 매핑 확정 상태와 값 UNSET/NA/VALUE, 템플릿 승인 상태가 UI와 DB에서 분리된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-18 | KEEP | G1 / — | G1-V04-AC-18 | NOT_RUN | 미확정 목록 필터 및 Word 위치 탐색은 한 클릭/동일 메뉴에서 가능하고 현재 작업 컨텍스트가 유지된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-19 | KEEP | G1 / — | G1-V04-AC-19 | NOT_RUN | 표식 감지 실패 또는 unsupported part가 있으면 숨기지 않고 오류·사용자 조치 안내를 표시한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-20 | KEEP | G1 / — | G1-V04-AC-20 | NOT_RUN | 수정 DOCX 재업로드는 원본 overwrite가 아니라 신규 template version과 변경 대비 결과를 생성한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-21 | KEEP | G1 / — | G1-V04-AC-21 | NOT_RUN | 재업로드 후 일치 매핑은 승계 후보로 제시하되 변경된 위치·표는 재검토하고 자동 승인하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-22 | KEEP | G1 / — | G1-V04-AC-22 | NOT_RUN | 승인·TEST_ONLY 포함 사용 이력이 있는 템플릿 삭제가 UI/API/DB에서 차단되고 사용처와 미사용 처리 경로가 표시된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-23 | KEEP | G1 / — | G1-V04-AC-23 | NOT_RUN | 이력 없는 미승인 Draft 템플릿은 논리 삭제 가능하고 해시/감사/보존 규칙을 따른다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-24 | KEEP | G1 / — | G1-V04-AC-24 | NOT_RUN | 템플릿의 원본 미리보기와 생성본 치환 미리보기를 명확히 구분한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-25 | KEEP | G3 / — | G3-V04-AC-25 | NOT_RUN | 일반 고정 문구·스타일·표·레이아웃은 Word 생성 시 의도한 그대로 유지된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-26 | KEEP | G3 / — | G3-V04-AC-26 | NOT_RUN | `$$`는 승인된 안정 필드 ID 값으로, `{$`는 occurrence별 복합 문안 resolved 값으로 출력된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-27 | KEEP | G3 / — | G3-V04-AC-27 | NOT_RUN | 헤더·푸터·표지·서명·목차에 포함된 모든 매핑값과 Word 필드/쪽번호 갱신을 검증한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-28 | KEEP | G3 / — | G3-V04-AC-28 | NOT_RUN | MVP 시약·기기 Word 두 표는 Project 선택 N행·각 4열·출력 순서·스타일을 보존한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-29 | KEEP | G3 / G4 | G3-V04-AC-29 | NOT_RUN | 범위 외 `{%if}`/`{%repeat}`와 미확정 필수 표식이 활성 출력에 남으면 공식 생성·승인이 차단된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-30 | KEEP | G3 / — | G3-V04-AC-30 | NOT_RUN | 생성된 문서의 일반 텍스트와 치환값은 데이터/매핑 버전 스냅샷 및 SHA-256으로 재현 가능하다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-31 | KEEP | G3 / — | G3-V04-AC-31 | NOT_RUN | 원본 다운로드(관리자)와 생성본 다운로드(작성자)가 권한/URL/이력/해시를 별도로 사용한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-32 | KEEP | G4 / — | G4-V04-AC-32 | NOT_RUN | 공식 문서 다운로드는 승인/QA 조건으로 제한되고 시험본에는 TEST_ONLY 표시가 유지된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-33 | KEEP | G1 / — | G1-V04-AC-33 | NOT_RUN | 등록·자동 판정·수동 확정·전파·재업로드·삭제 거부·다운로드·생성 이벤트가 감사 정책에 따라 남는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-34 | KEEP | G1 / — | G1-V04-AC-34 | NOT_RUN | 감사 실패·동시 수정 충돌 시 해당 작업은 성공 처리되지 않으며 재시도/차이 확인이 가능하다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-35 | KEEP | G2 / — | G2-V04-AC-35 | NOT_RUN | 템플릿 담당자와 문서 작성자의 작업 화면을 구분하되 작성 중 관리자 메뉴 이동 0회를 유지한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-36 | REVISE | G1 / — | G1-V04-AC-36 | NOT_RUN | 관리자 4탭에서 업로드 자동진단·미확정 해결·시험 생성의 업무 상태를 표시하고 강제 단계 이동 없이 오류·복귀를 검증한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V04-AC-37 | REVISE | W00 / G1~G5 | W00-V04-AC-37 | PASS | W00/G1~G5 각 게이트의 구현 증거·편차·시험 결과·사람 승인 및 정지점 기록.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V04-AC-38 | REVISE | W00 / — | W00-V04-AC-38 | PASS | 현행 단일 MD만으로 개발 가능하며 이전 MD를 선행 입력으로 요구하지 않는다.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V05-AC-01 | KEEP | G2 / — | G2-V05-AC-01 | NOT_RUN | 신규 과제 등록은 MV/SA 유형 선택 후 **승인·매핑 템플릿 선택** 없이 다음으로 진행·저장할 수 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-02 | RETIRE | — / V07-01 | RETIRED-V05-AC-02 | NOT_RUN | 문서 템플릿 화면에서 Word 26종 표식, 96개 논리 발생 위치를 원본과 1:1로 인벤토리하며 split-run을 처리한다.; RETIRE 실행 제외; 대체 V07-01 |
| V05-AC-03 | KEEP | G1 / — | G1-V05-AC-03 | NOT_RUN | 실제 DB 테이블이 없거나 컬럼이 없는 표식은 `REVIEW_REQUIRED`로 등록되고 `AUTO_CONFIRMED`가 되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-04 | KEEP | G1 / — | G1-V05-AC-04 | NOT_RUN | 스키마 조회 권한 부재/환경 접속 실패는 `UNVERIFIABLE`로 표시하며 `TABLE_NOT_FOUND`로 오판하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-05 | RETIRE | — / V05-AC-06 | RETIRED-V05-AC-05 | NOT_RUN | `$$bda_document_resource.content_json$$` 25곳이 각각 확인 필요로 등록되며 Word 위치와 별개 관리자 조치가 가능하다.; RETIRE 실행 제외; 대체 V05-AC-06 |
| V05-AC-06 | REVISE | G1 / G2 | G1-V05-AC-06 | NOT_RUN | 범용 JSON/EAV 컬럼은 존재만으로 자동 확정 금지. 업무 속성·타입·원천·resolver 검증 필요; 동봉본에는 해당 표식 없음.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-07 | RETIRE | — / V06-AC-08, V05-AC-10 | RETIRED-V05-AC-07 | NOT_RUN | `$$system_codes.code_name$$` 8개 occurrence가 서명/관련자/일정 역할별로 구분되고 하나의 코드값으로 일괄 출력되지 않는다.; RETIRE 실행 제외; 대체 V06-AC-08, V05-AC-10 |
| V05-AC-08 | REVISE | G3 / — | G3-V05-AC-08 | NOT_RUN | 서명 분석책임자·운영책임자 고정 블록에 역할별 표시명 출력; DB ID/UUID 또는 전자서명으로 오인 금지.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-09 | KEEP | G2 / G3 | G2-V05-AC-09 | NOT_RUN | 사용자 0명/복수 연결, 동일 역할 충돌, 미정 역할 등은 `COLLECTION_CARDINALITY_MISMATCH`로 출력 차단한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-10 | KEEP | G2 / — | G2-V05-AC-10 | NOT_RUN | 분석 일정 4행의 `planned_date`는 서로 다른 승인된 `event_code` 기준으로 출력되고 무음 중복되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-11 | RETIRE | — / TXT03-AC-02, V04-AC-14 | RETIRED-V05-AC-11 | NOT_RUN | 동일한 `{$bda_document_field_value.value_text$}` 2곳은 서로 다른 고유 `binding_key`로 저장·입력한다.; RETIRE 실행 제외; 대체 TXT03-AC-02, V04-AC-14 |
| V05-AC-12 | REVISE | G1 / G2/G3 | G1-V05-AC-12 | NOT_RUN | §9 전체 목차 계층 등록, 후속 범위 TOC_ONLY; 표준품/분석조건 P1 포함.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-13 | KEEP | W00 / — | W00-V05-AC-13 | PASS | 실제 소속이 없는 추정 테이블을 임의 생성하지 않으며 설계 변경은 QA/업무 변경관리와 DB 마이그레이션을 따른다.; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V05-AC-14 | KEEP | G2 / — | G2-V05-AC-14 | NOT_RUN | 과제 등록의 템플릿 버전 FK/Project/Study/계획서 Draft/감사가 **한 트랜잭션**으로 성공하거나 전부 롤백한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-15 | KEEP | G2 / — | G2-V05-AC-15 | NOT_RUN | 다른 문서 유형/비활성/매핑 미승인 버전을 신규 과제 등록에서 선택·위조할 수 없다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-16 | KEEP | G2 / — | G2-V05-AC-16 | NOT_RUN | 동일 의미 공통 필드는 최초 등록 후 다른 목차에 재사용되고 Draft 수정이 화면/미리보기에 동기화되지만 과거 승인본 스냅샷은 변하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-17 | KEEP | G3 / — | G3-V05-AC-17 | NOT_RUN | `5.2 시약`/`6. 기기`는 원본 예시 5/2행에 고정되지 않고 Project 선택 N행의 실제 4열 값으로 출력된다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-18 | KEEP | G1 / — | G1-V05-AC-18 | NOT_RUN | 서명/담당자/일정 반복 처리 때문에 **범용** `{%repeat}` 기능이 무단 활성화되지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-19 | KEEP | G3 / — | G3-V05-AC-19 | NOT_RUN | 원본 Word 일반 고정 텍스트, 머리글·바닥글, 서식, 목차 계층을 임의 삭제·재작성하지 않는다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-20 | KEEP | G1 / — | G1-V05-AC-20 | NOT_RUN | 원본/수정본/승인본의 해시와 템플릿·필드/컬렉션 바인딩 revision을 생성 문서까지 추적한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-21 | KEEP | G2 / — | G2-V05-AC-21 | NOT_RUN | 일반 사용자는 문서 작성 중 관리자 메뉴로 이동하지 않으며 필요 시 `확인 요청` Modal/Drawer로 처리한다.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V05-AC-22 | REVISE | G3 / G4 | G3-V05-AC-22 | NOT_RUN | REVIEW_REQUIRED/MAPPING_REQUIRED/INPUT_REQUIRED 등 미해결 필수 항목 또는 미검증 영역이 있으면 공식 승인·발행 차단.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-01 | ADD | G1 / W00 | G1-V07-01 | NOT_RUN | 동봉 Word hash/59종·95위치 및 분할 run 재현; 원본/컴파일 후보 구분; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-02 | ADD | G1 / G3 | G1-V07-02 | NOT_RUN | alias 원본 유지, 역할별 field ID, occurrence별 unique SDT, 재업로드 충돌 확인; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-03 | ADD | G2 / G3/G4 | G2-V07-03 | NOT_RUN | 분석조건 9개 항목 및 단위 저장·조회·수정·출력·승계, 구조화 코드/농도 목록; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-04 | ADD | G2 / G3 | G2-V07-04 | NOT_RUN | 표준품 두 표 20개 alias 역할별 원천 검증, 미등록 데이터 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-05 | ADD | G3 / G1 | G3-V07-05 | NOT_RUN | 시약/기기 표 헤더 1행·prototype 1행 확인, 빈 예시행 0, 0/1/N행·각주 보존; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-06 | ADD | G3 / G4 | G3-V07-06 | NOT_RUN | Lot/CoA, 예정 규격, 비적용, 누락 구분 및 승인 snapshot 불변; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-07 | ADD | G1 / G3/G4 | G1-V07-07 | NOT_RUN | 비표식 후보 탐지·분류·예외 승인·작성 메모 제거·공식 발행 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-08 | ADD | G3 / G4 | G3-V07-08 | NOT_RUN | 5.3 및 7~12 미해결 상태에서 시험 출력만 가능, 정식 MVR 승계 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-09 | ADD | G4 / G5 | G4-V07-09 | NOT_RUN | 승인된 전체 MVP 버전 선택 후 MVR 직접 입력/승계/재치환/차이·감사; 합성 fixture와 실제 승인 분리; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-10 | ADD | G2 / G4 | G2-V07-10 | NOT_RUN | 신규 과제 템플릿 우선 선택, 보고서 기존 Project 재사용, 중복/위조/동시성 차단; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-11 | ADD | G4 / G5 | G4-V07-11 | NOT_RUN | Audit I/U/D, 사용자/UTC/사유/이전값/신규값 검색·다운로드, 버전 비교·접근권한; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V07-12 | ADD | G3 / G4 | G3-V07-12 | NOT_RUN | 원본/컴파일/생성본 hash, 목차/페이지 갱신, 미해결 표식·댓글 제거; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V071-01 | ADD | W00 / G1~G5 | W00-V071-01 | PASS | W00 읽기 전용 조사 및 필수 산출물 제출 후 정지; 승인 전 코드/DDL/데이터 변경 0건, 승인 기록 없으면 다음 게이트 거부; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V071-02 | ADD | W00 / G1~G5 | W00-V071-02 | PASS | 최소 권한·마스킹·집계·원본값 미기록, 접근 불가 UNVERIFIABLE; 비운영 합성 fixture 우선; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V071-03 | ADD | W00 / G1~G5 | W00-V071-03 | PASS | 전체 AC 게이트 배정·시험 ID·증거·상태 계획, RETIRE 제외 및 누락/중복 ID 0건; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V071-04 | ADD | G1 / G3 | G1-V071-04 | NOT_RUN | 기존 SDT 48개 검증·47개 신규 생성 대상 대조, alias 표시명 정규화·tag 충돌/중첩 검출, 95 occurrence 1:1 manifest; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V071-05 | ADD | G1 / G3/G4 | G1-V071-05 | NOT_RUN | 자리표시자 후보 전수 집계·P1/후속 분류·revision별 승인 예외·미해결 차단; 정상 고정 문구 보존; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V071-06 | ADD | G3 / G5 | G3-V071-06 | NOT_RUN | Microsoft Word 검증 환경 및 페이지/TOC/표/머리글 비교 기록; 고정 32/34쪽을 합격 기준으로 사용하지 않음; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V071-07 | ADD | G5 / — | G5-V071-07 | NOT_RUN | UAT/CSV/QA 준비물·잔여 범위·편차·승인 대기 기록; 에이전트 승인/전자서명/운영 전환 금지; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |
| V071-08 | ADD | W00 / G1~G5 | W00-V071-08 | PASS | handoff 및 승인 참조로 세션 재개; hash/commit/범위 불일치 시 HOLD; 게이트별 승인 없이 연속 실행 금지; W00 조사/계획 확인만. 구현·실제 업무 승인 합격 아님 |
| V072-01 | ADD | W00 / G1~G4 | W00-V072-01 | BLOCKED | HTML hash와 UX-LIST~UX-MASTER 화면별 As-Is/To-Be/route/권한/AC 차이 및 재사용 계획을 작성하고 승인 전 정지.; HTML file URL 보안정책 차단 및 실제 BDA UI 미검증; 정적 차이 분석만 제출 |
| V072-02 | ADD | G2 / G4/G5 | G2-V072-02 | NOT_RUN | 과제 목록→편집 직접 진입, 별도 Workspace 생성/경유 없음; MV/SA→적격 Template→기본정보 Modal; 부적격 선택 차단.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-03 | ADD | G2 / G4/G5 | G2-V072-03 | NOT_RUN | 동일 Project 문서 탭, 기본정보+전체 목차 2영역, 공통 Draft 필드 수정 동기화, 미확정 TOC_ONLY 및 승인본 불변.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-04 | ADD | G3 / G4/G5 | G3-V072-04 | NOT_RUN | Word 미리보기 기본 닫힘/우측 Drawer, 위치 강조/현재 또는 전체 선택, 닫기 후 목차·입력·포커스 복구; TEST_ONLY와 공식 구분.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-05 | ADD | G1 / G5 | G1-V072-05 | NOT_RUN | 관리자 4탭, 자동 스캔, 매핑·확정 필요·버전 탐색, 원본/생성본 구분, 일반 작성자 관리자 UI/API 차단.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-06 | ADD | G4 / G5 | G4-V072-06 | NOT_RUN | 동일 과제 승인 계획서만 보고서 원천으로 선택, 강제 단계 없이 선택 승계/직접 입력/결과자료/검증, 승인 원천 불변 및 다른 Project 자동 대체 금지.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-07 | ADD | G2 / G3/G4/G5 | G2-V072-07 | NOT_RUN | 새 브라우저 탭/창·개발용 설명/중복 버튼 없음, 메뉴명 도움말, 모달/Drawer/탭·목차 접근성·미저장 이탈·오류/409/422 복구.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-08 | ADD | G2 / G3 | G2-V072-08 | NOT_RUN | 분석조건 구조화 입력·표준품 역할별 선택·시약/기기 N행 선택/제외를 관리자 메뉴 이동 없이 수행.; 승인된 후속 gate에서 실행; 과거 PASS 자동 이월 없음 |
| V072-09 | ADD | G5 / — | G5-V072-09 | NOT_RUN | HTML 예비 검증과 실제 BDA UAT 구분, §7.11 승인된 목표·시나리오·사람 검증 증거 확보 전 정식 UAT/운영 승인 금지.; 미실행; 실제 사람 평가/승인 증거 필요. HTML 시연으로 대체 불가 |

## UI·권한/오류 시험 설계

UX-LIST~UX-MASTER는 screen_route_inventory.csv 및 uiux_gap_analysis.md의 gate/AC에 연결한다. 사용자의 실제 화면 직접 확인 방침과 조율 후 승인된 gate에서 기대/실제/브라우저·viewport·마스킹 증거/편차를 uiux_verification.md에 기록한다. ESC/Tab/focus trap·복귀, 같은 탭/목차·커서·미저장 입력, 저장 실패/409/422/네트워크·중복제출·새로고침·뒤로, 다른 사용자/Project 거부·승인본 불변·Word N행/위치를 포함한다.

이번에는 앱/Gradle/test/Flyway/DB/실제 Word를 실행하지 않았다. 공식 HTML file URL 접근은 정책 차단되어 원문만 분석했다. 관리자 local 접속이나 다른 브라우저/프로토콜로 우회하지 않는다. 읽기 전용 schema/마스킹 증거와 실제 UI 확인을 확보한 뒤 미결을 보완한다. STOP.

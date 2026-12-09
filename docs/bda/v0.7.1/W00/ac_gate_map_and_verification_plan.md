# W00 전체 AC 게이트 배정 및 검증 계획

기준선 §10의 **221개 ID 전부**를 기록했다. 실행 대상216: W00 20 / G1 71 / G2 43 / G3 47 / G4 25 / G5 10. RETIRE5개는 추적만 하고 실행 제외한다. primary/followup은 원문 배정을 유지했다. 자동 생성한 계획은 구현·사람 승인·시험 수행 증거가 아니다.

## 환경 및 결과 해석

- ENV-W00-FS-20261208: Windows workspace의 읽기 전용 소스/DDL/기존 시험 소스·OOXML 정적 분석 + 보고서 일관성 검사. Python stdlib만 사용. DB/서버/브라우저/Word/Gradle/test 실행 없음.
- ENV-LOCAL-RO-TBD: 사용자 지정 local 환경. 제공 설정은 privileged account라 연결하지 않음. 승인 최소권한 read-only grants/범위 또는 마스킹 metadata 추출본 필요. API/UI도 쓰기 부작용 때문에 W00 실제 실행하지 않음.
- ENV-G1/G2/G4-ISOLATED-SYNTHETIC-TBD: 승인된 별도 비운영 MariaDB와 합성 사용자/프로젝트/템플릿 fixture. 실제 환경·migration/seed 허용 범위를 사람이 명시한 뒤만 기동/시험.
- ENV-G3-WORD-TBD: 승인된 Word build/bitness·폰트·OS/JDK/locale/프린터/변환기·input/compiled hash. 기존 페이지 수 재사용 금지.
- ENV-G5-HUMAN-APPROVED-TBD: 승인 UX_ACCEPTANCE_TARGETS/BDA_LIMIT_POLICY_REV·UAT/CSV 전략·평가자·환경이 있어야 정식 검증. 현재 BLOCKED/QA_HOLD.

PASS는 **현재 W00 읽기 조사 계약**에 한정한다. 예컨대 renderer 소스를 찾은 PASS는 N행 출력 동작/레이아웃 합격이 아니다. 실제 runtime AC는 NOT_RUN/BLOCKED이며 기존441개 시험 메서드를 이번 실행 증거로 쓰지 않았다. 후속 전체 gate를 요구하는 W00 primary AC는 W00 계획만 완료한 뒤 NOT_RUN으로 유지한다. N/A는 사유·사람 승인 필요하므로 임의 생성하지 않았다.

## 공통 시험·증거 계약

각 시험은 test_id, 승인 환경/fixture revision·명령/도구, 시작/종료 UTC, expected/actual·부작용, 원본/compiled/input/output hash, source revision, masking·보존 위치/참조 ID, 로그/화면/파일 증거와 편차를 기록한다. 아래 fixture는 **향후 합성 데이터 설계**이며 W00에서 seed하지 않았다. current source는 재사용 후보만 가리킨다. FAIL/BLOCKED를 숨기거나 사람의 승인·서명을 만들어내지 않는다.

G1: 문법·source resolver·alias ambiguity·SDT48/47/95·자리표시자·권한·코드 승인 정책. G2: typed aggregate/CRUD·승인 template-first atomic create·material/unit/provenance·동시성·감사/저장. G3: 2표0/1/N·서식·whole-story postflight·TEST_ONLY·실제 Word 렌더. G4: 합성 fixture 공식 승인 state machine·snapshot/승계·동일 문서 비교·audit/export. G5: 준비물과 잔여 범위 결정자료; 정식 업무 평가/QA 승인/운영 전환은 사람 책임이다. 각 종료는 별도 handoff/approval_request 후 STOP이다.

## 편차/제약 ID

| ID | 내용 / 해소 조건 |
|---|---|
| DEV-DB-01 | privileged 설정으로 DB 미접속. 승인 RO grants+schema metadata 또는 마스킹 추출본으로 실제 구조·바인딩·최소 집계 확인 |
| DEV-UI-01 | UI/API access 감사 쓰기. 승인 격리 시험 환경과 G1 이후 실행 범위에서 실제 Drawer/복귀/preview 확인 |
| DEV-GATE-01 | W00 primary지만 전 gate 구현/승인을 요구하는 기준은 W00 계획만 완료. 후속 승인·실행 증거로 닫음 |
| DEV-QA-01 | G5 목표 revision/환경/정식 UAT·CSV·사람 평가 증거 부재. 에이전트는 준비물 제출까지만 |

## AC별 계획

전체 데이터의 기계 판독본은 `ac_plan.csv`, 현재 결과는 `ac_results.csv`이다. 각 항목의 기대값은 현행 MD 문구이며 과거 기준을 재정의하지 않았다. 후속 게이트 표기 외에도 영향 변경 시 회귀시험한다.

## W00 — 20건

### CORE03-AC-01

- 처리/주 게이트/후속: REVISE / W00 / —. 기준선 L832.
- 시험 ID·환경: `T-W00-CORE03-AC-01` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 현행 단일 MD만으로 데이터/UI/API/게이트/시험을 정의하고 구 MD를 요구하지 않는다.
- 소스·조사 증거: W00_report.md; preservation_after.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. v0.7.1와 실제 소스/Template만 규범·증거로 사용했다. 이전 MD를 선행 입력으로 요구하지 않음.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CORE03-AC-05

- 처리/주 게이트/후속: REVISE / W00 / G1~G5. 기준선 L836.
- 시험 ID·환경: `T-W00-CORE03-AC-05` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: W00 승인 전 코드·DB·설정·권한·데이터 변경 금지; 기존 기능 재사용 및 삭제 금지.
- 소스·조사 증거: W00_report.md; preservation_after.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. 보호 파일 hash 전후 대조·쓰기 제한으로 W00 승인 전 코드/DB/설정/권한/템플릿 변경0을 확인.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CSV03-AC-05

- 처리/주 게이트/후속: REVISE / W00 / G1~G5. 기준선 L908.
- 시험 ID·환경: `T-W00-CSV03-AC-05` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: W00 결과 근거로 승인된 범위에서 기존 기능 재사용·중복 구조 개선/이관을 수행한다. 승인 전 변경 금지.
- 소스·조사 증거: W00_report.md; change_targets.csv.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **NOT_RUN**. W00 재사용/이관 제안 완료. 승인된 범위의 실제 수정/이관은 G1 이후이므로 전 AC PASS로 닫지 않음.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-06

- 처리/주 게이트/후속: KEEP / W00 / G1/G2. 기준선 L930.
- 시험 ID·환경: `T-W00-TBL032-AC-06` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 현행 마스터 CRUD의 실 구현/부분/미구현/검증불가 상태를 소스 위치와 테스트 근거로 기록한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. ResourceCatalog/ResourceData/DocumentResources/StudyCollections 및 기존 시험 소스를 읽어 현 구현·부분·보완을 분류. 실제 CRUD 실행 합격 주장이 아님.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-07

- 처리/주 게이트/후속: KEEP / W00 / G2. 기준선 L931.
- 시험 ID·환경: `T-W00-TBL032-AC-07` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 현행 Project별 시약·기기 사용목록의 별도 소유권/다중 선택 기능을 실 DB·API로 확인한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **BLOCKED**. 실 DB 및 API 실행 기반 소유권 검증은 관리자 설정/쓰기 부작용 때문에 불가. 소스의 Study 소유 collection만 확인.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-08

- 처리/주 게이트/후속: KEEP / W00 / G2/G3. 기준선 L932.
- 시험 ID·환경: `T-W00-TBL032-AC-08` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부.
- 기대값: 8개 열의 원천 조회·override·revision·UNSET/NA 처리 가능 여부를 실 코드/DB에서 확인한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **BLOCKED**. 8열 원천·override·revision·UNSET/NA 소스 부분 구현을 대조했으나 실제 DB 값/권한/적용 상태 미확인.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-09

- 처리/주 게이트/후속: KEEP / W00 / G1/G3. 기준선 L933.
- 시험 ID·환경: `T-W00-TBL032-AC-09` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 실제 Template→Word 표→컬렉션 바인딩이 존재하는지 증명하고, 없다면 미구현으로 분류한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **BLOCKED**. 실제 저장 Template→Word→collection binding 행 존재 확인 불가. 관련 소스 존재를 실제 데이터로 대체하지 않음.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-10

- 처리/주 게이트/후속: KEEP / W00 / G3. 기준선 L934.
- 시험 ID·환경: `T-W00-TBL032-AC-10` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 작성용 예시 행→canonical 행→Project N행 Word 출력 실제 구현과 샘플 잔존 검사 유무를 확인한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. CollectionWordProgram/WordTableProgram의 prototype/canonical clone N행·샘플 잔존 검사 소스 존재를 확인. Word 출력 실행/서식 합격은 G3 NOT_RUN.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-11

- 처리/주 게이트/후속: KEEP / W00 / G2/G3. 기준선 L935.
- 시험 ID·환경: `T-W00-TBL032-AC-11` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 현행 사용자 화면에서 관리 메뉴 이동 없이 Master 선택 Drawer→MVP 복귀 및 미리보기를 끝낼 수 있다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **BLOCKED**. 인증 화면/API는 access audit 쓰기가 있어 W00 실행 금지. Drawer 복귀·미리보기 실제 UX 확인 불가.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-12

- 처리/주 게이트/후속: KEEP / W00 / G4. 기준선 L936.
- 시험 ID·환경: `T-W00-TBL032-AC-12` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 시약·기기 행의 승인 snapshot 및 row_revision/Audit/Diff 동작을 시스템 근거로 확인한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **BLOCKED**. 시험 snapshot/row revision/field audit 코드 일부 존재. 공식 승인 snapshot·실제 Diff 동작과 DB 무결성은 미검증.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-14

- 처리/주 게이트/후속: KEEP / W00 / —. 기준선 L938.
- 시험 ID·환경: `T-W00-TBL032-AC-14` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부.
- 기대값: `UNVERIFIABLE`을 미구현이나 PASS로 오기록하지 않고 실제 코드·테이블·테스트 증거로 등급을 판정한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. 실 DB/actual binding/계정 grants는 UNVERIFIABLE로 기록하고 source presence와 구분.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-24

- 처리/주 게이트/후속: REVISE / W00 / G1~G5. 기준선 L948.
- 시험 ID·환경: `T-W00-TBL032-AC-24` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 이 명세 단독으로 개발 에이전트가 W00 증거·게이트별 승인된 구현/시험·manifest·RTM을 제출한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **NOT_RUN**. W00 증거/RTM 계획은 완료; G1~G5 승인된 구현·시험·manifest 제출은 아직 시작하지 않음.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-01

- 처리/주 게이트/후속: KEEP / W00 / —. 기준선 L949.
- 시험 ID·환경: `T-W00-V04-AC-01` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: W00에서 기관·코드·표준품·시약·기기 마스터의 현행 기능·실제 테이블·API·화면과 누락 기능을 근거로 판정한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **BLOCKED**. 마스터 소스·DDL·route·화면 템플릿만 대조. actual schema·실 UI·적용 데이터는 미확인.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-37

- 처리/주 게이트/후속: REVISE / W00 / G1~G5. 기준선 L985.
- 시험 ID·환경: `T-W00-V04-AC-37` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: W00/G1~G5 각 게이트의 구현 증거·편차·시험 결과·사람 승인 및 정지점 기록.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **NOT_RUN**. W00 종료 증거·STOP을 기록. G1~G5 시험/승인/편차 증거는 각 gate가 실제 끝난 뒤에만 생성.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-38

- 처리/주 게이트/후속: REVISE / W00 / —. 기준선 L986.
- 시험 ID·환경: `T-W00-V04-AC-38` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 현행 단일 MD만으로 개발 가능하며 이전 MD를 선행 입력으로 요구하지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. 단일 현행 MD의 요구/게이트/전체 AC로 계획을 작성.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-13

- 처리/주 게이트/후속: KEEP / W00 / —. 기준선 L999.
- 시험 ID·환경: `T-W00-V05-AC-13` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 실제 소속이 없는 추정 테이블을 임의 생성하지 않으며 설계 변경은 QA/업무 변경관리와 DB 마이그레이션을 따른다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. 추정 물리 테이블 생성0; 목표 논리명은 DB 제안서로만 기록.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-01

- 처리/주 게이트/후속: ADD / W00 / G1~G5. 기준선 L1025.
- 시험 ID·환경: `T-W00-V071-01` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부.
- 기대값: W00 읽기 전용 조사 및 필수 산출물 제출 후 정지; 승인 전 코드/DDL/데이터 변경 0건, 승인 기록 없으면 다음 게이트 거부
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. W00 문서 제출만 수행. 사람 승인 기록 없음/G1 NOT_STARTED/STOP.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-02

- 처리/주 게이트/후속: ADD / W00 / G1~G5. 기준선 L1026.
- 시험 ID·환경: `T-W00-V071-02` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 최소 권한·마스킹·집계·원본값 미기록, 접근 불가 UNVERIFIABLE; 비운영 합성 fixture 우선
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. 관리 설정으로 연결하지 않음; 계정/URL/비밀값·원본 업무값 미기록, 후보 원문 마스킹.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-03

- 처리/주 게이트/후속: ADD / W00 / G1~G5. 기준선 L1027.
- 시험 ID·환경: `T-W00-V071-03` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 전체 AC 게이트 배정·시험 ID·증거·상태 계획, RETIRE 제외 및 누락/중복 ID 0건
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. 221개 ID 중복/누락0, 216 실행/5 RETIRE 추적 및 게이트별 fixture/시험/증거 계획.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-08

- 처리/주 게이트/후속: ADD / W00 / G1~G5. 기준선 L1032.
- 시험 ID·환경: `T-W00-V071-08` / `ENV-W00-FS-20261208`.
- fixture: FS-TPL-METADATA + SOURCE-ONLY.
- 검증: 파일/DDL/시험 소스/원본 OOXML를 읽기만 하고 요구의 존재·부분·누락·접근 제한을 판정. 앱/테스트/DB 쓰기 실행0. 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: handoff 및 승인 참조로 세션 재개; hash/commit/범위 불일치 시 HOLD; 게이트별 승인 없이 연속 실행 금지
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: W00/ac_results.csv; W00 증거 색인.
- 현재 결과: **PASS**. handoff/기준선·Template·source revision/hash/승인 요청을 기록. 실제 승인 기록 미제공, 재개 전 재검증 요구.
- 책임: W00 조사 담당 + 개발책임자 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

## G1 — 71건

### V06-AC-02

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L809.
- 시험 ID·환경: `T-G1-V06-AC-02` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-RICH-SINGLE-PASS + FX-RETENTION-USE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 분할 run 표식 치환 후 서식 보존
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-03

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L810.
- 시험 ID·환경: `T-G1-V06-AC-03` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 한글 alias는 Word 원본에 유지하고 내부 binding에서 실제 컬럼·역할·참조 관계를 검증한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-04

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L811.
- 시험 ID·환경: `T-G1-V06-AC-04` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: 미등록 alias 원문 유지, REVIEW_REQUIRED 및 FEATURE_MISSING 등 원인 표시.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-05

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L812.
- 시험 ID·환경: `T-G1-V06-AC-05` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 없는 테이블/컬럼 각각 확인 필요 표시
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-06

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L813.
- 시험 ID·환경: `T-G1-V06-AC-06` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 존재하지만 다른 의미 컬럼 자동확정 금지
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-12

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L819.
- 시험 ID·환경: `T-G1-V06-AC-12` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: output_en 두 위치 다른 selector
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-13

- 처리/주 게이트/후속: KEEP / G1 / G2/G3. 기준선 L820.
- 시험 ID·환경: `T-G1-V06-AC-13` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부.
- 기대값: UNIT 미존재 시 보류
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-17

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L824.
- 시험 ID·환경: `T-G1-V06-AC-17` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 미지원 반복/조건 실행 금지
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-18

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L825.
- 시험 ID·환경: `T-G1-V06-AC-18` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: SQL/함수/중첩 콜론 거부
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-19

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L826.
- 시험 ID·환경: `T-G1-V06-AC-19` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 원본 불변, 컴파일본 별도 revision 및 hash·manifest 연결.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CORE03-AC-02

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L833.
- 시험 ID·환경: `T-G1-CORE03-AC-02` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-COLLECTION-0-1-N.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 일반 표시 문법은 `$$...$$`·`{$...$}`만 활성이다. MVP 시약/기기 2개 표는 등록된 제한형 행 컬렉션 앵커만 활성이고, 다른 `{%repeat}`와 모든 `{%if}`는 `DEFERRED`다.
- 소스·조사 증거: W00_report.md; preservation_after.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-09

- 처리/주 게이트/후속: REVISE / G1 / G2/G4. 기준선 L846.
- 시험 ID·환경: `T-G1-PRJ03-AC-09` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT + FX-RETENTION-USE.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 승인된 코드 revision만 신규 선택 가능; 승인 후 수정은 새 revision·재승인, 사용 이력 있으면 삭제 금지, INACTIVE 가능.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-10

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L847.
- 시험 ID·환경: `T-G1-PRJ03-AC-10` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-RETENTION-USE.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 미사용 코드 삭제 후 같은 item_key 재사용 불가.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-01

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L848.
- 시험 ID·환경: `T-G1-MAP03-AC-01` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV + FX-UX-FLOW.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: Word 페이지에서 일반 `$$...$$` 클릭 후 한글명+물리 ID/안정 필드 ID를 보고 연결한다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-02

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L849.
- 시험 ID·환경: `T-G1-MAP03-AC-02` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 동일 의미 필드의 header/footer/body occurrence가 일괄 연결되고 관리자에서 대상 확인한다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-03

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L850.
- 시험 ID·환경: `T-G1-MAP03-AC-03` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-RICH-SINGLE-PASS.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교.
- 기대값: 같은 문자열의 서로 다른 역할·Rich Text 슬롯은 별도 field_definition_id로 맵핑된다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-04

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L851.
- 시험 ID·환경: `T-G1-MAP03-AC-04` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: alias의 field owner 변경·폐기 후 재할당이 불가하다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-05

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L852.
- 시험 ID·환경: `T-G1-MAP03-AC-05` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-UX-FLOW.
- 검증: 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 미등록/모호 토큰은 검증 오류+조치 Drawer를 표시하고 자동 첫 후보 선택 금지.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-06

- 처리/주 게이트/후속: KEEP / G1 / G2/G3. 기준선 L853.
- 시험 ID·환경: `T-G1-MAP03-AC-06` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 5.3 및 7. 분석방법 등 미매핑 항목은 목차만 표시한다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-07

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L854.
- 시험 ID·환경: `T-G1-MAP03-AC-07` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 원본/승인 템플릿 개정은 hash·manifest·change-control·승인자/UTC와 함께 새 버전이다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-08

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L855.
- 시험 ID·환경: `T-G1-MAP03-AC-08` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 사용 이력 있는 mapping/field 정의는 기존 승인 사용처를 훼손하지 않는다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-09

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L856.
- 시험 ID·환경: `T-G1-MAP03-AC-09` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: Word run 분할·표·머리글·바닥글에서 표식 위치가 정확히 스캔된다.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### MAP03-AC-10

- 처리/주 게이트/후속: REVISE / G1 / G3. 기준선 L857.
- 시험 ID·환경: `T-G1-MAP03-AC-10` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 업로드 원본별 실제 Word 댓글 전수 등록·원문/anchor/분류 대조 및 생성본 제거. 동봉본은 0건; 댓글 포함 합성 fixture로 양성 시험.
- 소스·조사 증거: template_mapping_review.md; template_sdt_metadata.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java; src/test/java/com/ibc/bda/document/WordProgramEngineTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-01

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L858.
- 시험 ID·환경: `T-G1-TXT03-AC-01` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-REVISION-AUDIT.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 원문 `$$table.column$$`은 안정 field ID+catalog revision AST로 저장된다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-02

- 처리/주 게이트/후속: REVISE / G1 / G3. 기준선 L859.
- 시험 ID·환경: `T-G1-TXT03-AC-02` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-WORD-ENV.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 복합 슬롯은 개수와 무관하게 발생 위치별 고유 binding 및 업무 의미별 field ID로 독립 저장/출력. 동봉본 0개; 복수 슬롯 합성 fixture로 검증.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-07

- 처리/주 게이트/후속: KEEP / G1 / G2/G3. 기준선 L864.
- 시험 ID·환경: `T-G1-TXT03-AC-07` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-REVISION-AUDIT.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: UNIT의 revision/표시/환산은 기존 공통 코드 기반이고 별도 단위 마스터 중복 생성 금지.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### DOC03-AC-01

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L894.
- 시험 ID·환경: `T-G1-DOC03-AC-01` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RETENTION-USE + FX-WORD-ENV.
- 검증: 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 동봉 v0.7 Word SHA-256과 원본/컴파일본 hash·보존을 검증한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### DOC03-AC-02

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L895.
- 시험 ID·환경: `T-G1-DOC03-AC-02` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 동봉본은 작성용 업로드 후보이며 승인된 컴파일본이 아니다. §11의 95 occurrence/59종/48 기존 SDT/47 미생성 SDT 및 실제 댓글 0건 검증.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### DOC03-AC-03

- 처리/주 게이트/후속: KEEP / G1 / G3/G4. 기준선 L896.
- 시험 ID·환경: `T-G1-DOC03-AC-03` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: `{%if}` 보류지시어 방침은 단 하나: 파서 실행/자동제거 안함. 활성 범위 공식 발행 차단.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### DOC03-AC-06

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L899.
- 시험 ID·환경: `T-G1-DOC03-AC-06` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-RETENTION-USE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 템플릿 수정은 승인자·변경관리·새 SHA-256·manifest 연계 후 이전 버전을 보존한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-01

- 처리/주 게이트/후속: REVISE / G1 / G3. 기준선 L909.
- 시험 ID·환경: `T-G1-REP03-AC-01` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 동봉 MVP의 5.2 시약 및 6. 기기 표만 안정 block_key와 헤더/문맥으로 식별; 표 번호·쪽수는 힌트.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-05

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L913.
- 시험 ID·환경: `T-G1-REP03-AC-05` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 레거시 예시행의 `{%repeat=`와 `%}`는 **허용 표의 컴파일 과정에서만** 사라지고, 다른 `{%repeat}`/`{%if}`는 자동 해석되지 않는다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-01

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L925.
- 시험 ID·환경: `T-G1-TBL032-AC-01` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 시약 5행 합성/승인된 참고 fixture를 현재 Word 시약 헤더·안정 block_key에 연결한다. 구 byh 파일 불필요.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-15

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L939.
- 시험 ID·환경: `T-G1-TBL032-AC-15` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE + FX-WORD-ENV + FX-UX-FLOW.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 관리자 Word 표 클릭 시 한글 표시명+stable field ID 4개가 제안되고 검토·승인 후 매핑된다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-16

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L940.
- 시험 ID·환경: `T-G1-TBL032-AC-16` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: Word 표 인덱스/페이지/표시 목차가 바뀌어도 section_key/block_key/헤더 fingerprint·앵커로 대상 두 표를 식별한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-19

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L943.
- 시험 ID·환경: `T-G1-TBL032-AC-19` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 출력 셀을 위한 참조 키가 stable field_definition_id에 묶이고 물리 컬럼명 변경 후에도 같은 매핑이 유지된다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-04

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L952.
- 시험 ID·환경: `T-G1-V04-AC-04` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 시스템 개발자 겸 관리자가 `문서 템플릿 관리` 한 메뉴에서 업로드부터 미확정 해결까지 이동 없이 완료한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-05

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L953.
- 시험 ID·환경: `T-G1-V04-AC-05` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-RETENTION-USE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 일반 작성자는 템플릿 업로드·매핑 수정·교체/삭제 API와 UI에 접근할 수 없다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-06

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L954.
- 시험 ID·환경: `T-G1-V04-AC-06` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 원본 DOCX 업로드 후 원본 SHA-256·버전·양식번호·발효일·업로더를 기록한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-07

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L955.
- 시험 ID·환경: `T-G1-V04-AC-07` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 템플릿 원본을 권한 범위에서 바이트 동일하게 다운로드하며 다운로드 감사를 남긴다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-08

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L956.
- 시험 ID·환경: `T-G1-V04-AC-08` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 표지·본문·표·서명·목차·header/footer 등 지원 story의 scalar/compound/제한형 repeat 발생 위치 등록.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-09

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L957.
- 시험 ID·환경: `T-G1-V04-AC-09` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 동일 표식이 여러 페이지에 있어도 각 위치는 고유 occurrence/binding_key를 가진다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-10

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L958.
- 시험 ID·환경: `T-G1-V04-AC-10` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 실제 DB 컬럼만 존재하고 승인된 Field Catalog/유효 어댑터가 없으면 AUTO_CONFIRMED가 되지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-11

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L959.
- 시험 ID·환경: `T-G1-V04-AC-11` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 활성 Field Catalog 단일 별칭·실제 어댑터·타입/locale/role/scope가 모두 일치하면 AUTO_CONFIRMED가 된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-12

- 처리/주 게이트/후속: REVISE / G1 / —. 기준선 L960.
- 시험 ID·환경: `T-G1-V04-AC-12` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 같은 문자열이 다른 역할을 의미하면 자동 확정·일괄 전파 금지; 역할별 안정 field ID와 selector 확인.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-13

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L961.
- 시험 ID·환경: `T-G1-V04-AC-13` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 동일 의미/role/locale 일반 필드가 여러 위치에 있으면 영향 N건을 제시한 후 안전하게 전파한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-14

- 처리/주 게이트/후속: REVISE / G1 / G3. 기준선 L962.
- 시험 ID·환경: `T-G1-V04-AC-14` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: 동일 문자열의 복합 슬롯 N곳은 업무 의미별 독립 필드 및 고유 occurrence로 매핑. 현재 원본 0개; 합성 fixture로 회귀시험.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-15

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L963.
- 시험 ID·환경: `T-G1-V04-AC-15` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 미등록/모호/보류 필드는 REVIEW_REQUIRED/UNMAPPED/DEFERRED로 보이고 위치·수정 경로를 제공한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-16

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L964.
- 시험 ID·환경: `T-G1-V04-AC-16` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 연결 가능한 소스 필드가 없을 때 요청번호·상태로 관리자 필드 보완을 관리하고 추측값으로 확정하지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-17

- 처리/주 게이트/후속: KEEP / G1 / G2/G4. 기준선 L965.
- 시험 ID·환경: `T-G1-V04-AC-17` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 매핑 확정 상태와 값 UNSET/NA/VALUE, 템플릿 승인 상태가 UI와 DB에서 분리된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-18

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L966.
- 시험 ID·환경: `T-G1-V04-AC-18` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV + FX-UX-FLOW.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 미확정 목록 필터 및 Word 위치 탐색은 한 클릭/동일 메뉴에서 가능하고 현재 작업 컨텍스트가 유지된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-19

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L967.
- 시험 ID·환경: `T-G1-V04-AC-19` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-TPL-V07-GRAMMAR.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: 표식 감지 실패 또는 unsupported part가 있으면 숨기지 않고 오류·사용자 조치 안내를 표시한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-20

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L968.
- 시험 ID·환경: `T-G1-V04-AC-20` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 수정 DOCX 재업로드는 원본 overwrite가 아니라 신규 template version과 변경 대비 결과를 생성한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-21

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L969.
- 시험 ID·환경: `T-G1-V04-AC-21` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 재업로드 후 일치 매핑은 승계 후보로 제시하되 변경된 위치·표는 재검토하고 자동 승인하지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-22

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L970.
- 시험 ID·환경: `T-G1-V04-AC-22` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-RETENTION-USE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 승인·TEST_ONLY 포함 사용 이력이 있는 템플릿 삭제가 UI/API/DB에서 차단되고 사용처와 미사용 처리 경로가 표시된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-23

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L971.
- 시험 ID·환경: `T-G1-V04-AC-23` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT + FX-RETENTION-USE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 이력 없는 미승인 Draft 템플릿은 논리 삭제 가능하고 해시/감사/보존 규칙을 따른다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-24

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L972.
- 시험 ID·환경: `T-G1-V04-AC-24` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 템플릿의 원본 미리보기와 생성본 치환 미리보기를 명확히 구분한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-33

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L981.
- 시험 ID·환경: `T-G1-V04-AC-33` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-RETENTION-USE + FX-AUDIT-EXPORT-DIFF.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 등록·자동 판정·수동 확정·전파·재업로드·삭제 거부·다운로드·생성 이벤트가 감사 정책에 따라 남는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-34

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L982.
- 시험 ID·환경: `T-G1-V04-AC-34` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 감사 실패·동시 수정 충돌 시 해당 작업은 성공 처리되지 않으며 재시도/차이 확인이 가능하다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-36

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L984.
- 시험 ID·환경: `T-G1-V04-AC-36` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 템플릿 등록→미확정 해결→시험 생성 절차를 신규 관리자에게 제공하여 버튼 역할·이전 상태·오류 해결을 검증한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-03

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L989.
- 시험 ID·환경: `T-G1-V05-AC-03` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: 실제 DB 테이블이 없거나 컬럼이 없는 표식은 `REVIEW_REQUIRED`로 등록되고 `AUTO_CONFIRMED`가 되지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-04

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L990.
- 시험 ID·환경: `T-G1-V05-AC-04` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 스키마 조회 권한 부재/환경 접속 실패는 `UNVERIFIABLE`로 표시하며 `TABLE_NOT_FOUND`로 오판하지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-06

- 처리/주 게이트/후속: REVISE / G1 / G2. 기준선 L992.
- 시험 ID·환경: `T-G1-V05-AC-06` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 범용 JSON/EAV 컬럼은 존재만으로 자동 확정 금지. 업무 속성·타입·원천·resolver 검증 필요; 동봉본에는 해당 표식 없음.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-12

- 처리/주 게이트/후속: REVISE / G1 / G2/G3. 기준선 L998.
- 시험 ID·환경: `T-G1-V05-AC-12` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-WORD-ENV.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: §9 전체 목차 계층 등록, 후속 범위 TOC_ONLY; 표준품/분석조건 P1 포함.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-18

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L1004.
- 시험 ID·환경: `T-G1-V05-AC-18` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 서명/담당자/일정 반복 처리 때문에 **범용** `{%repeat}` 기능이 무단 활성화되지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-20

- 처리/주 게이트/후속: KEEP / G1 / —. 기준선 L1006.
- 시험 ID·환경: `T-G1-V05-AC-20` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 원본/수정본/승인본의 해시와 템플릿·필드/컬렉션 바인딩 revision을 생성 문서까지 추적한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-01

- 처리/주 게이트/후속: KEEP_NEW_V07 / G1 / W00. 기준선 L1013.
- 시험 ID·환경: `T-G1-V07-01` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 동봉 Word hash/59종·95위치 및 분할 run 재현; 원본/컴파일 후보 구분
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-02

- 처리/주 게이트/후속: KEEP_NEW_V07 / G1 / G3. 기준선 L1014.
- 시험 ID·환경: `T-G1-V07-02` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-TPL-V07-GRAMMAR + FX-REVISION-AUDIT.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: alias 원본 유지, 역할별 field ID, occurrence별 unique SDT, 재업로드 충돌 확인
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-07

- 처리/주 게이트/후속: KEEP_NEW_V07 / G1 / G3/G4. 기준선 L1019.
- 시험 ID·환경: `T-G1-V07-07` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 비표식 후보 탐지·분류·예외 승인·작성 메모 제거·공식 발행 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-04

- 처리/주 게이트/후속: ADD / G1 / G3. 기준선 L1028.
- 시험 ID·환경: `T-G1-V071-04` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-REVISION-AUDIT.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 기존 SDT 48개 검증·47개 신규 생성 대상 대조, alias 표시명 정규화·tag 충돌/중첩 검출, 95 occurrence 1:1 manifest
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-05

- 처리/주 게이트/후속: ADD / G1 / G3/G4. 기준선 L1029.
- 시험 ID·환경: `T-G1-V071-05` / `ENV-G1-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT + FX-RETENTION-USE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 자리표시자 후보 전수 집계·P1/후속 분류·revision별 승인 예외·미해결 차단; 정상 고정 문구 보존
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: G1/ac_results.csv; G1 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

## G2 — 43건

### V06-AC-09

- 처리/주 게이트/후속: KEEP / G2 / G3. 기준선 L816.
- 시험 ID·환경: `T-G2-V06-AC-09` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 역할 0/복수 서명 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-10

- 처리/주 게이트/후속: KEEP / G2 / G3/G4. 기준선 L817.
- 시험 ID·환경: `T-G2-V06-AC-10` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 일정 4개 event 분리 및 계획/실제 구분
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-16

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L823.
- 시험 ID·환경: `T-G2-V06-AC-16` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: 타 과제 사용행 조회 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-22

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L829.
- 시험 ID·환경: `T-G2-V06-AC-22` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 동시 수정 충돌 및 Audit 실패 롤백
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CORE03-AC-04

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L835.
- 시험 ID·환경: `T-G2-CORE03-AC-04` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: MV/SA는 별도 Project이며 연계 FK·자동 Project 연결이 없다.
- 소스·조사 증거: W00_report.md; preservation_after.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-01

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L838.
- 시험 ID·환경: `T-G2-PRJ03-AC-01` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: (`project_type`,`study_no`) 유일성과 Project 1:1 Study 등록이 트랜잭션으로 보장된다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-02

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L839.
- 시험 ID·환경: `T-G2-PRJ03-AC-02` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-APPROVAL-INHERITANCE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: MV Project에 MVP/MVR, SA Project에 SAP/SAR만 생성할 수 있다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-03

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L840.
- 시험 ID·환경: `T-G2-PRJ03-AC-03` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0.
- 기대값: Project 최초 등록에서 species/matrix/analyte/기관/제품 입력, 타입별 필수/NA 적용.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-04

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L841.
- 시험 ID·환경: `T-G2-PRJ03-AC-04` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 검체분석기관/의뢰사/대조약 제조사의 역할별 FK가 별도 저장된다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-05

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L842.
- 시험 ID·환경: `T-G2-PRJ03-AC-05` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: eligible=false 또는 INACTIVE 기관은 대조약 제조사로 신규 선택할 수 없다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-06

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L843.
- 시험 ID·환경: `T-G2-PRJ03-AC-06` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-RETENTION-USE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 사용자 ACTIVE/퇴사 조건에 따라 로그인과 현재 세션이 제어되며 옛 기록 작성자 정보는 보존된다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-07

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L844.
- 시험 ID·환경: `T-G2-PRJ03-AC-07` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-METHOD-MATERIAL + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 분석책임/분석담당/QC/QA 역할을 코드로 지정하고 실제 사용자 검색 선택한다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### PRJ03-AC-08

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L845.
- 시험 ID·환경: `T-G2-PRJ03-AC-08` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 예정일·실제일이 별도 원천으로 저장되며 MVP/MVR 라벨이 구분된다.
- 소스·조사 증거: db_change_proposal.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/AnalysisCodeWorkflowTest.java; src/test/java/com/ibc/bda/AnalysisConditionTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/UserEmploymentCodesTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-05

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L862.
- 시험 ID·환경: `T-G2-TXT03-AC-05` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-APPROVAL-INHERITANCE.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: RICH_TEXT_BLOCK은 다른 문안의 참조 원천으로 선택할 수 없다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-09

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L866.
- 시험 ID·환경: `T-G2-TXT03-AC-09` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 입력길이 20,000자·토큰100개 잠정 한도를 넘으면 위치/수를 알리고 서버가 거부한다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-01

- 처리/주 게이트/후속: KEEP / G2 / G4/G5. 기준선 L876.
- 시험 ID·환경: `T-G2-UX03-AC-01` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 문서 작성 필수 작업은 관리 메뉴 이동 없이 완수한다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-02

- 처리/주 게이트/후속: KEEP / G2 / G4/G5. 기준선 L877.
- 시험 ID·환경: `T-G2-UX03-AC-02` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-WORD-ENV.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 3영역/Stepper·목차 병행 탐색에서 context·미저장 입력이 유지된다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-03

- 처리/주 게이트/후속: KEEP / G2 / G5. 기준선 L878.
- 시험 ID·환경: `T-G2-UX03-AC-03` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-WORD-ENV + FX-UX-FLOW.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: Drawer/모달 뒤로/닫기 후 목차·scroll·focus·cursor·입력값 복구가 100%다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-04

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L879.
- 시험 ID·환경: `T-G2-UX03-AC-04` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-METHOD-MATERIAL.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부.
- 기대값: 코드·마스터·매핑 누락 시 추가/요청/상태/담당자/원래 필드 재연결이 존재한다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-08

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L883.
- 시험 ID·환경: `T-G2-UX03-AC-08` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-UX-FLOW.
- 검증: 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 키보드만으로 핵심 폼·Drawer·Stepper·오류 이동을 수행할 수 있다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-01

- 처리/주 게이트/후속: KEEP / G2 / G4. 기준선 L884.
- 시험 ID·환경: `T-G2-AUD03-AC-01` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 서버 영속 Draft 자동저장마다 Audit delta·working revision이 같은 transaction으로 저장된다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-04

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L887.
- 시험 ID·환경: `T-G2-AUD03-AC-04` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-RETENTION-USE.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 제출/검토 이력 있는 문서의 필드 수정/삭제는 반려 Draft라도 사유 필수다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-05

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L888.
- 시험 ID·환경: `T-G2-AUD03-AC-05` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 일반 DB 계정으로 Audit UPDATE/DELETE/TRUNCATE가 실패한다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-10

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L893.
- 시험 ID·환경: `T-G2-AUD03-AC-10` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-RETENTION-USE.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 삭제 거부 및 코드 사용 중지 event를 실제 DELETE와 구분한다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-02

- 처리/주 게이트/후속: KEEP / G2 / G3. 기준선 L910.
- 시험 ID·환경: `T-G2-REP03-AC-02` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-COLLECTION-0-1-N + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 시약·기기 등록은 마스터와 Project별 실제 사용 목록으로 분리되며 **마스터 전체가 자동 출력되지 않는다**.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-07

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L915.
- 시험 ID·환경: `T-G2-REP03-AC-07` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-WORD-ENV.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: `display_order`·포함 여부 변경이 Word 행 순서·행 수에 즉시 반영되고 변경 감사가 남는다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-10

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L918.
- 시험 ID·환경: `T-G2-REP03-AC-10` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-COLLECTION-0-1-N + FX-REVISION-AUDIT + FX-RETENTION-USE + FX-WORD-ENV + FX-UX-FLOW.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: `물질-시약-기기 관리` Drawer에서 선택 후 Project·MVP·목차·스크롤·미저장 입력이 100% 보존되고 관리자 메뉴 이동은 0회다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-11

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L919.
- 시험 ID·환경: `T-G2-REP03-AC-11` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-UX-FLOW + FX-AUDIT-EXPORT-DIFF.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: `row_revision` 경합·다중 선택/재정렬이 무음 덮어쓰기로 처리되지 않고 오류 및 비교 화면을 제공한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-20

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L944.
- 시험 ID·환경: `T-G2-TBL032-AC-20` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT + FX-RETENTION-USE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 미사용/제외/정렬·동시 변경이 Audit/row_revision 규칙을 따르고 승인된 행 snapshot을 변조하지 않는다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-21

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L945.
- 시험 ID·환경: `T-G2-TBL032-AC-21` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 등록 없음을 마스터 0건/과제 사용 0건/Template 미연결/UNSET으로 구분해 메시지와 해결 버튼을 표시한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-02

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L950.
- 시험 ID·환경: `T-G2-V04-AC-02` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-REVISION-AUDIT + FX-RETENTION-USE.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 미사용/사용 중 코드·마스터의 수정·비활성/삭제 정책과 이력·동시성을 DB·API·UI에서 동일하게 적용한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-03

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L951.
- 시험 ID·환경: `T-G2-V04-AC-03` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 시약·기기 마스터 0건, 과제 선택 0건, 선택 N건을 구분한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-35

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L983.
- 시험 ID·환경: `T-G2-V04-AC-35` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-UX-FLOW.
- 검증: 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 템플릿 담당자와 문서 작성자의 작업 화면을 구분하되 작성 중 관리자 메뉴 이동 0회를 유지한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-01

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L987.
- 시험 ID·환경: `T-G2-V05-AC-01` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 신규 과제 등록은 MV/SA 유형 선택 후 **승인·매핑 템플릿 선택** 없이 다음으로 진행·저장할 수 없다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-09

- 처리/주 게이트/후속: KEEP / G2 / G3. 기준선 L995.
- 시험 ID·환경: `T-G2-V05-AC-09` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 사용자 0명/복수 연결, 동일 역할 충돌, 미정 역할 등은 `COLLECTION_CARDINALITY_MISMATCH`로 출력 차단한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-10

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L996.
- 시험 ID·환경: `T-G2-V05-AC-10` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 분석 일정 4행의 `planned_date`는 서로 다른 승인된 `event_code` 기준으로 출력되고 무음 중복되지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-14

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L1000.
- 시험 ID·환경: `T-G2-V05-AC-14` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 과제 등록의 템플릿 버전 FK/Project/Study/계획서 Draft/감사가 **한 트랜잭션**으로 성공하거나 전부 롤백한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-15

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L1001.
- 시험 ID·환경: `T-G2-V05-AC-15` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 다른 문서 유형/비활성/매핑 미승인 버전을 신규 과제 등록에서 선택·위조할 수 없다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-16

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L1002.
- 시험 ID·환경: `T-G2-V05-AC-16` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-WORD-ENV + FX-UX-FLOW.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 동일 의미 공통 필드는 최초 등록 후 다른 목차에 재사용되고 Draft 수정이 화면/미리보기에 동기화되지만 과거 승인본 스냅샷은 변하지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-21

- 처리/주 게이트/후속: KEEP / G2 / —. 기준선 L1007.
- 시험 ID·환경: `T-G2-V05-AC-21` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-UX-FLOW.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 일반 사용자는 문서 작성 중 관리자 메뉴로 이동하지 않으며 필요 시 `확인 요청` Modal/Drawer로 처리한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-03

- 처리/주 게이트/후속: KEEP_NEW_V07 / G2 / G3/G4. 기준선 L1015.
- 시험 ID·환경: `T-G2-V07-03` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT + FX-WORD-ENV.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 분석조건 9개 항목 및 단위 저장·조회·수정·출력·승계, 구조화 코드/농도 목록
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-04

- 처리/주 게이트/후속: KEEP_NEW_V07 / G2 / G3. 기준선 L1016.
- 시험 ID·환경: `T-G2-V07-04` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-TPL-V07-GRAMMAR + FX-METHOD-MATERIAL + FX-APPROVAL-INHERITANCE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 표준품 두 표 20개 alias 역할별 원천 검증, 미등록 데이터 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-10

- 처리/주 게이트/후속: KEEP_NEW_V07 / G2 / G4. 기준선 L1022.
- 시험 ID·환경: `T-G2-V07-10` / `ENV-G2-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 신규 과제 템플릿 우선 선택, 보고서 기존 Project 재사용, 중복/위조/동시성 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G2/ac_results.csv; G2 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

## G3 — 47건

### V06-AC-07

- 처리/주 게이트/후속: KEEP / G3 / G4. 기준선 L814.
- 시험 ID·환경: `T-G3-V06-AC-07` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 참조형 사용자 ID 대신 성명 출력
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-08

- 처리/주 게이트/후속: KEEP / G3 / G4. 기준선 L815.
- 시험 ID·환경: `T-G3-V06-AC-08` / `ENV-G3-WORD-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 분석책임자 두 위치 동일값; 운영책임자/분석담당자 구분
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-11

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L818.
- 시험 ID·환경: `T-G3-V06-AC-11` / `ENV-G3-WORD-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 종/매질 ID 대신 승인 표시값
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-14

- 처리/주 게이트/후속: REVISE / G3 / G4. 기준선 L821.
- 시험 ID·환경: `T-G3-V06-AC-14` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-METHOD-MATERIAL + FX-RICH-SINGLE-PASS + FX-APPROVAL-INHERITANCE.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 시약 0/1/N행 및 과제별 확정 규격·Lot/CoA/MASTER/비적용 원천 정합.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-15

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L822.
- 시험 ID·환경: `T-G3-V06-AC-15` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 기기 0/1/N행 정확성 및 행별 4열 정합
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-20

- 처리/주 게이트/후속: KEEP / G3 / G4. 기준선 L827.
- 시험 ID·환경: `T-G3-V06-AC-20` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: 미해결 매핑 공식 발행 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-23

- 처리/주 게이트/후속: REVISE / G3 / —. 기준선 L830.
- 시험 ID·환경: `T-G3-V06-AC-23` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증.
- 기대값: Full/Partial 포함 비표식 후보를 분류하고 미해결 시 공식 발행 차단.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CORE03-AC-03

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L834.
- 시험 ID·환경: `T-G3-CORE03-AC-03` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-COLLECTION-0-1-N + FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 승인된 MVP 시약/기기 2개 표가 컴파일된 경우를 제외하고, 보류 지시어가 활성 출력범위에 있으면 공식 DOCX/PDF 생성이 중단된다. 허용 표에도 미컴파일 표식 잔존 시 중단된다.
- 소스·조사 증거: W00_report.md; preservation_after.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-03

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L860.
- 시험 ID·환경: `T-G3-TXT03-AC-03` / `ENV-G3-WORD-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-WORD-ENV.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: Rich Text 굵게/기울임/밑줄/위·아래첨자/줄바꿈이 미리보기·DOCX에서 유지된다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-04

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L861.
- 시험 ID·환경: `T-G3-TXT03-AC-04` / `ENV-G3-WORD-TBD`.
- fixture: FX-RICH-SINGLE-PASS.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교.
- 기대값: FIELD_REF는 단일 패스. 치환된 데이터에 `$$`가 있어도 재귀 평가하지 않는다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-06

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L863.
- 시험 ID·환경: `T-G3-TXT03-AC-06` / `ENV-G3-WORD-TBD`.
- fixture: FX-CORE-CONTRACT.
- 검증: 합성 정상·필수값 누락·잘못된 상태/타입·경계·재시도 사례를 기준별로 구성하고 요구된 UI/API/데이터 결과와 부작용을 대조.
- 기대값: 한글 조사는 자동 변경하지 않고 위험 인접 문구는 warning/수동 검토를 요구한다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-08

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L865.
- 시험 ID·환경: `T-G3-TXT03-AC-08` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 미해결 필수 필드·표식/legacy `!!!`가 공식 출력에 남으면 발행 중단.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### DOC03-AC-04

- 처리/주 게이트/후속: REVISE / G3 / G4. 기준선 L897.
- 시험 ID·환경: `T-G3-DOC03-AC-04` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 승인된 활성 범위의 컴파일본 작성용 표식 0건; 공식 생성본 전체 미해결 표식·SDT·댓글 0건. 보류 범위는 TEST_ONLY.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### DOC03-AC-05

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L898.
- 시험 ID·환경: `T-G3-DOC03-AC-05` / `ENV-G3-WORD-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-WORD-ENV.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: Word header/footer/TOC/표 번호·이미지·서식이 적격성 시험 환경에서 문서별로 시각 검증된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-03

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L911.
- 시험 ID·환경: `T-G3-REP03-AC-03` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-COLLECTION-0-1-N + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 시약 표는 Name/CAS/Specification/Manufacturer 4열이며 Project의 선택 N행과 Word 출력 N행이 정확히 일치한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-04

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L912.
- 시험 ID·환경: `T-G3-REP03-AC-04` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-COLLECTION-0-1-N + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 기기 표는 Name/Model/Manufacturer/Country 4열이며 Project 선택 N행과 Word 출력 N행이 정확히 일치한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-06

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L914.
- 시험 ID·환경: `T-G3-REP03-AC-06` / `ENV-G3-WORD-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 등록되지 않은 예시 Acetic acid/LC/MS-MS/placeholder 값이 문서에 자동 기본 출력되지 않는다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-08

- 처리/주 게이트/후속: KEEP / G3 / G4. 기준선 L916.
- 시험 ID·환경: `T-G3-REP03-AC-08` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-METHOD-MATERIAL + FX-REVISION-AUDIT.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 시약 규격/제조사 및 기기 4열 값은 실제 Master/Lot/Study 사용 revision을 표시하며 샘플값을 덮어쓰기 기본값으로 사용하지 않는다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-09

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L917.
- 시험 ID·환경: `T-G3-REP03-AC-09` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-APPROVAL-INHERITANCE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: Project별 사용 목록이 0건이거나 필수 4열이 UNSET일 때 승인 규칙 없는 `-`/예시로 대체하지 않고 공식 생성이 차단된다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-14

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L922.
- 시험 ID·환경: `T-G3-REP03-AC-14` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-RICH-SINGLE-PASS + FX-WORD-ENV.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 시약/기기 표 Word 렌더 후 머리글·4열 서식·테두리·표 순서가 유지되고 표의 미해결 반복 토큰이 0건이다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-15

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L923.
- 시험 ID·환경: `T-G3-REP03-AC-15` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 허용되지 않은 표/문서 유형에서 컬렉션 엔진 호출 시 `COLLECTION_BINDING_UNSUPPORTED`를 반환하고 발행을 차단한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-16

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L924.
- 시험 ID·환경: `T-G3-REP03-AC-16` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 시약/기기 기능만 정상이어도 활성 범위에 미지원 `{%if}` 등이 남으면 공식 문서는 여전히 발행 불가다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-02

- 처리/주 게이트/후속: REVISE / G3 / —. 기준선 L926.
- 시험 ID·환경: `T-G3-TBL032-AC-02` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 시약 4행/5행 별개 fixture를 구분하고 Methanol 등 다른 과제 데이터가 자동 추가되지 않는다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-03

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L927.
- 시험 ID·환경: `T-G3-TBL032-AC-03` / `ENV-G3-WORD-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: `Acetic acid` 규격 `≥99.0%` / `0.995-1.005 mol/l` 차이를 과제별 출력 snapshot으로 유지하고 임의 덮어쓰지 않는다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-04

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L928.
- 시험 ID·환경: `T-G3-TBL032-AC-04` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 이미지의 시약 제조사와 실 MVP `-` 간 차이를 source/value_state로 설명하고 임의 default 복제하지 않는다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-05

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L929.
- 시험 ID·환경: `T-G3-TBL032-AC-05` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부.
- 기대값: 기기 `- LC-40`, `TQ5500+(2)`, `Japan`, `USA`를 정확히 유지하고 Model 문자열에서 가상 호기를 추출하지 않는다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-13

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L937.
- 시험 ID·환경: `T-G3-TBL032-AC-13` / `ENV-G3-WORD-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 5/4/2/0행 실제 Word 테스트 결과가 존재하고 행 수·4열·순서·원천값이 일치한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-17

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L941.
- 시험 ID·환경: `T-G3-TBL032-AC-17` / `ENV-G3-WORD-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 프로젝트별 선택 목록 N개만 출력하고 마스터 전체 또는 원본 예시 5행/2행은 자동 출력하지 않는다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-18

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L942.
- 시험 ID·환경: `T-G3-TBL032-AC-18` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-RICH-SINGLE-PASS + FX-RETENTION-USE + FX-WORD-ENV.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: Word 렌더러는 정확히 4열로 시약/기기 사용행을 생성하고 헤더·표 테두리·서식을 보존한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-22

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L946.
- 시험 ID·환경: `T-G3-TBL032-AC-22` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 교차 Project 정보 참조와 허용 외 `{%repeat}` 실행을 서버에서 거부하고 오류/감사 기록을 남긴다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TBL032-AC-23

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L947.
- 시험 ID·환경: `T-G3-TBL032-AC-23` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 문서 생성 완료 시 rendered row N=사용목록 snapshot N, 미해결 표식 0, 샘플값 누출 0을 자동 대조한다.
- 소스·조사 증거: template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentResourceTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/ResourceDataTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-25

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L973.
- 시험 ID·환경: `T-G3-V04-AC-25` / `ENV-G3-WORD-TBD`.
- fixture: FX-WORD-ENV.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 일반 고정 문구·스타일·표·레이아웃은 Word 생성 시 의도한 그대로 유지된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-26

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L974.
- 시험 ID·환경: `T-G3-V04-AC-26` / `ENV-G3-WORD-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: `$$`는 승인된 안정 필드 ID 값으로, `{$`는 occurrence별 복합 문안 resolved 값으로 출력된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-27

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L975.
- 시험 ID·환경: `T-G3-V04-AC-27` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 헤더·푸터·표지·서명·목차에 포함된 모든 매핑값과 Word 필드/쪽번호 갱신을 검증한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-28

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L976.
- 시험 ID·환경: `T-G3-V04-AC-28` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-COLLECTION-0-1-N + FX-RETENTION-USE + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: MVP 시약·기기 Word 두 표는 Project 선택 N행·각 4열·출력 순서·스타일을 보존한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-29

- 처리/주 게이트/후속: KEEP / G3 / G4. 기준선 L977.
- 시험 ID·환경: `T-G3-V04-AC-29` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 범위 외 `{%if}`/`{%repeat}`와 미확정 필수 표식이 활성 출력에 남으면 공식 생성·승인이 차단된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-30

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L978.
- 시험 ID·환경: `T-G3-V04-AC-30` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-APPROVAL-INHERITANCE.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 생성된 문서의 일반 텍스트와 치환값은 데이터/매핑 버전 스냅샷 및 SHA-256으로 재현 가능하다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-31

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L979.
- 시험 ID·환경: `T-G3-V04-AC-31` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: [원본 다운로드](관리자)와 [생성본 다운로드](작성자)가 권한/URL/이력/해시를 별도로 사용한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-08

- 처리/주 게이트/후속: REVISE / G3 / —. 기준선 L994.
- 시험 ID·환경: `T-G3-V05-AC-08` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 서명 분석책임자·운영책임자 고정 블록에 역할별 표시명 출력; DB ID/UUID 또는 전자서명으로 오인 금지.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-17

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L1003.
- 시험 ID·환경: `T-G3-V05-AC-17` / `ENV-G3-WORD-TBD`.
- fixture: FX-RBAC-SCOPE + FX-COLLECTION-0-1-N + FX-WORD-ENV.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: `5.2 시약`/`6. 기기`는 원본 예시 5/2행에 고정되지 않고 Project 선택 N행의 실제 4열 값으로 출력된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-19

- 처리/주 게이트/후속: KEEP / G3 / —. 기준선 L1005.
- 시험 ID·환경: `T-G3-V05-AC-19` / `ENV-G3-WORD-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-RETENTION-USE + FX-WORD-ENV.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 원본 Word 일반 고정 텍스트, 머리글·바닥글, 서식, 목차 계층을 임의 삭제·재작성하지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V05-AC-22

- 처리/주 게이트/후속: REVISE / G3 / G4. 기준선 L1008.
- 시험 ID·환경: `T-G3-V05-AC-22` / `ENV-G3-WORD-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: REVIEW_REQUIRED/MAPPING_REQUIRED/INPUT_REQUIRED 등 미해결 필수 항목 또는 미검증 영역이 있으면 공식 승인·발행 차단.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-05

- 처리/주 게이트/후속: KEEP_NEW_V07 / G3 / G1. 기준선 L1017.
- 시험 ID·환경: `T-G3-V07-05` / `ENV-G3-WORD-TBD`.
- fixture: FX-COLLECTION-0-1-N + FX-RETENTION-USE.
- 검증: 시약/기기 4열을0/1/N행·순서/제외/동일값 다른행·긴값/페이지나눔으로 검증;8cell identity·header/각주/테두리·샘플 잔존과 허용표 외 거부 / 사용중/과거 사용/승인/참조중 삭제 거부, 미사용 미승인만 허용; 보존·expand/migrate/contract·불가역 단계와 승인 scope 대조.
- 기대값: 시약/기기 표 헤더 1행·prototype 1행 확인, 빈 예시행 0, 0/1/N행·각주 보존
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-06

- 처리/주 게이트/후속: KEEP_NEW_V07 / G3 / G4. 기준선 L1018.
- 시험 ID·환경: `T-G3-V07-06` / `ENV-G3-WORD-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-APPROVAL-INHERITANCE.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: Lot/CoA, 예정 규격, 비적용, 누락 구분 및 승인 snapshot 불변
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-08

- 처리/주 게이트/후속: KEEP_NEW_V07 / G3 / G4. 기준선 L1020.
- 시험 ID·환경: `T-G3-V07-08` / `ENV-G3-WORD-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-WORD-ENV.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 5.3 및 7~12 미해결 상태에서 시험 출력만 가능, 정식 MVR 승계 차단
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-12

- 처리/주 게이트/후속: KEEP_NEW_V07 / G3 / G4. 기준선 L1024.
- 시험 ID·환경: `T-G3-V07-12` / `ENV-G3-WORD-TBD`.
- fixture: FX-TPL-V07-GRAMMAR + FX-WORD-ENV.
- 검증: 원본 hash/95·59·48/47과 위치·역할·revision 대조; 분할 run/중복 tag·alias/미지원 지시어·field 경계·비허용 SQL을 정상/음성 fixture로 검증 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단.
- 기대값: 원본/컴파일/생성본 hash, 목차/페이지 갱신, 미해결 표식·댓글 제거
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-06

- 처리/주 게이트/후속: ADD / G3 / G5. 기준선 L1030.
- 시험 ID·환경: `T-G3-V071-06` / `ENV-G3-WORD-TBD`.
- fixture: FX-WORD-ENV + FX-AUDIT-EXPORT-DIFF.
- 검증: 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: Microsoft Word 검증 환경 및 페이지/TOC/표/머리글 비교 기록; 고정 32/34쪽을 합격 기준으로 사용하지 않음
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: G3/ac_results.csv; G3 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

## G4 — 25건

### V06-AC-21

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L828.
- 시험 ID·환경: `T-G4-V06-AC-21` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-APPROVAL-INHERITANCE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 사용자명 변경 후 승인 snapshot 불변
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V06-AC-24

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L831.
- 시험 ID·환경: `T-G4-V06-AC-24` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 기존 4종 문서 및 승인 승계 회귀 시험
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CORE03-AC-06

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L837.
- 시험 ID·환경: `T-G4-CORE03-AC-06` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-APPROVAL-INHERITANCE.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: Project/Study/문서 상태와 TEST_ONLY/승인 상태를 구분한다.
- 소스·조사 증거: W00_report.md; preservation_after.json.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/ProjectRegistryTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### TXT03-AC-10

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L867.
- 시험 ID·환경: `T-G4-TXT03-AC-10` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL + FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 코드/필드 revision 변경 후 기존 승인 resolved snapshot은 변하지 않는다.
- 소스·조사 증거: template_mapping_review.md; ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/RichDocumentTextTest.java; src/test/java/com/ibc/bda/RichTextProgramTest.java; src/test/java/com/ibc/bda/RichWordIntegrationTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-01

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L868.
- 시험 ID·환경: `T-G4-IMP03-AC-01` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 운영 MVR은 동일 MV 승인 MVP, SAR은 동일 SA 승인 SAP만 가져올 수 있다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-02

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L869.
- 시험 ID·환경: `T-G4-IMP03-AC-02` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-APPROVAL-INHERITANCE.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 기본 import는 승인 당시 resolved Rich Text/값을 고정해 재사용한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-03

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L870.
- 시험 ID·환경: `T-G4-IMP03-AC-03` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 명시적 원문 재평가는 Draft/사유/차이확인 후만 가능하고 원본 승인값 불변.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-04

- 처리/주 게이트/후속: KEEP / G4 / G5. 기준선 L871.
- 시험 ID·환경: `T-G4-IMP03-AC-04` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-METHOD-MATERIAL.
- 검증: 승인/미승인/비활성 revision·UNSET/NA/VALUE·경계 Decimal/단위·역할별 material/lot·원천/근거와 표시 조합을 검증; 미설정/부적격 선택 거부.
- 기대값: 결과 파일의 시험번호 불일치·UNIT/검증상태 불일치가 공식 사용을 차단한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-05

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L872.
- 시험 ID·환경: `T-G4-IMP03-AC-05` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: MVR/SAR 직접 입력·실적값은 승인 계획서 데이터를 덮어쓰지 않는다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-06

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L873.
- 시험 ID·환경: `T-G4-IMP03-AC-06` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RICH-SINGLE-PASS + FX-APPROVAL-INHERITANCE.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교 / 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 레거시 승인 계획서는 QA 증거/서식 대조/해시/승인 기록 없으면 운영 승계 금지.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-07

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L874.
- 시험 ID·환경: `T-G4-IMP03-AC-07` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RICH-SINGLE-PASS.
- 검증: 구조화 AST·허용 마크·위/아래첨자·Unicode 한도·토큰100 경계, field ref 권한/UNSET·RichText 참조·HTML·재평가 금지와 위치별 출력 비교.
- 기대값: legacy Rich Text의 mark 손실·`!!!` 미해결을 UNVERIFIED로 표시하고 임의 복원하지 않는다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### IMP03-AC-08

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L875.
- 시험 ID·환경: `T-G4-IMP03-AC-08` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 계획서 원천 변경 시 보고서에 출처 변경 알림만 표시하고 자동 재승계 금지.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-02

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L885.
- 시험 ID·환경: `T-G4-AUD03-AC-02` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: QA 변경 승인 전 비공식 복구 버퍼 모드가 운영 활성화되지 않는다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-03

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L886.
- 시험 ID·환경: `T-G4-AUD03-AC-03` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT + FX-UX-FLOW.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 작성자 핵심 과업의 상태/커서/스크롤/미저장값·포커스 복귀를 키보드/마우스·오류 팝업 경로로 확인; 관리자 route 이동 수 기록.
- 기대값: 자동저장 모드 전환시 승인증거·기존 버퍼 정리·전환 Audit가 필요하다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-06

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L889.
- 시험 ID·환경: `T-G4-AUD03-AC-06` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-REVISION-AUDIT + FX-AUDIT-EXPORT-DIFF.
- 검증: 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 필드 감사 조회는 project/document/section/field/user/action/time/reason 검색과 old/new 다운로드를 지원한다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-07

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L890.
- 시험 ID·환경: `T-G4-AUD03-AC-07` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: Audit의 권한 없는 데이터 old/new는 조회/다운로드 모두 가려진다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-08

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L891.
- 시험 ID·환경: `T-G4-AUD03-AC-08` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-AUDIT-EXPORT-DIFF.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 버전 비교는 같은 문서끼리 snapshot 기반 의미 키로 계산되며 승인 값 재계산 금지다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### AUD03-AC-09

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L892.
- 시험 ID·환경: `T-G4-AUD03-AC-09` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-AUDIT-EXPORT-DIFF.
- 검증: 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 비교 불가능한 레거시 필드는 FIELD_DIFF_UNAVAILABLE로 노출한다.
- 소스·조사 증거: ui_permission_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): 신규 시나리오 정의 필요; 기존 테스트 재사용 여부 G1 확정.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### NFR03-AC-04

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L903.
- 시험 ID·환경: `T-G4-NFR03-AC-04` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 대량 export의 파일권한·쿼터·TTL·취소·CSV injection 방어가 동작한다.
- 소스·조사 증거: ac_gate_map_and_verification_plan.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/WordPreviewGeometryTest.java; src/test/java/com/ibc/bda/WordPreviewTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CSV03-AC-02

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L905.
- 시험 ID·환경: `T-G4-CSV03-AC-02` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 전자서명은 서명 표시란과 구분해 승인된 공식기록 hash/의미/시각에 연결된다.
- 소스·조사 증거: W00_report.md; change_targets.csv.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-12

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L920.
- 시험 ID·환경: `T-G4-REP03-AC-12` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행.
- 기대값: 승인 MVP의 행 스냅샷은 Master/Study 사용행이 바뀌어도 불변이며, MVR 기본 가져오기는 승인 당시 행 값을 사용한다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### REP03-AC-13

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L921.
- 시험 ID·환경: `T-G4-REP03-AC-13` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT + FX-WORD-ENV + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 승인 Word/폰트/locale/출력 환경 revision에서 원본 대비 레이아웃·TOC/PAGE·hash·preview 좌표·원문 연결 검사; 생성본 잔존·미지원 story 차단 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 사용행 및 표 행 차이를 신규/수정/제외/순서 변경으로 분류하고 Audit에서 Project·목차·행·열·사용자·UTC·사유 검색 가능하다.
- 소스·조사 증거: change_targets.csv; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java; src/test/java/com/ibc/bda/PlanReportInheritanceTest.java; src/test/java/com/ibc/bda/ReportResultTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V04-AC-32

- 처리/주 게이트/후속: KEEP / G4 / —. 기준선 L980.
- 시험 ID·환경: `T-G4-V04-AC-32` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-AUDIT-EXPORT-DIFF.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: 공식 문서 다운로드는 승인/QA 조건으로 제한되고 시험본에는 TEST_ONLY 표시가 유지된다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-09

- 처리/주 게이트/후속: KEEP_NEW_V07 / G4 / G5. 기준선 L1021.
- 시험 ID·환경: `T-G4-V07-09` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-APPROVAL-INHERITANCE + FX-REVISION-AUDIT.
- 검증: 같은 Project/type의 공식 승인 snapshot만 원천 허용; P1 checkpoint/미승인/타 Project 거부, 명시 재치환·기본 보존·diff/사유·hash 고정 확인. G4 이전 공식 경로 미실행 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인.
- 기대값: 승인된 전체 MVP 버전 선택 후 MVR 직접 입력/승계/재치환/차이·감사; 합성 fixture와 실제 승인 분리
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V07-11

- 처리/주 게이트/후속: KEEP_NEW_V07 / G4 / G5. 기준선 L1023.
- 시험 ID·환경: `T-G4-V07-11` / `ENV-G4-ISOLATED-SYNTHETIC-TBD`.
- fixture: FX-RBAC-SCOPE + FX-REVISION-AUDIT + FX-AUDIT-EXPORT-DIFF.
- 검증: 허용/거부 역할·비배정/타 Project·비활성/퇴사 계정·위조 ID를 서버에서도 검증; 거부 시 쓰기/민감정보 노출0 / 동시 동일 revision 2회·재시도·audit 실패·파일 publish 실패를 주입;409/원자 rollback·before/after·actor/UTC/reason/impact와 입력 복귀 확인 / 권한/field 마스킹·필터/범위·CSV injection·0/경계/초과·취소/TTL/job hash·동일 문서 버전/row/Rich Text 비교 검증.
- 기대값: Audit I/U/D, 사용자/UTC/사유/이전값/신규값 검색·다운로드, 버전 비교·접근권한
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/ProjectRegistryTest.java; src/test/java/com/ibc/bda/StableFieldCatalogTest.java; src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java.
- 확보할 증거: G4/ac_results.csv; G4 gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. 후속 게이트 미승인·미실행. 소스/기존 시험 존재를 이번 기능 시험 PASS로 간주하지 않음.
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 사람 검토 대기.

## G5 — 10건

### UX03-AC-05

- 처리/주 게이트/후속: REVISE / G5 / —. 기준선 L880.
- 시험 ID·환경: `T-G5-UX03-AC-05` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: G5 정식 UAT 전 UX_ACCEPTANCE_TARGETS 승인 revision·시험 계획 필요; 에이전트 예비시험은 별도.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-06

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L881.
- 시험 ID·환경: `T-G5-UX03-AC-06` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: 5명×3과업=15회 시도에서 90%는 14회 이상 성공이고 통계적 보증이라고 표현하지 않는다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### UX03-AC-07

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L882.
- 시험 ID·환경: `T-G5-UX03-AC-07` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: 보고서 전환≤6회, 일반 저장≤3조작은 잠정 목표로 측정 증거와 기준 승인상태를 표시한다.
- 소스·조사 증거: ui_permission_review.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/MvWorkspaceTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### NFR03-AC-01

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L900.
- 시험 ID·환경: `T-G5-NFR03-AC-01` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: p95 요청≥100개·nearest-rank 방식과 timeout/오류를 별도로 집계한다.
- 소스·조사 증거: ac_gate_map_and_verification_plan.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/WordPreviewGeometryTest.java; src/test/java/com/ibc/bda/WordPreviewTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### NFR03-AC-02

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L901.
- 시험 ID·환경: `T-G5-NFR03-AC-02` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: 부하 데이터량·동시사용자·HW/DB/네트워크·캐시·버전을 명시하지 않으면 PASS 불가.
- 소스·조사 증거: ac_gate_map_and_verification_plan.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/WordPreviewGeometryTest.java; src/test/java/com/ibc/bda/WordPreviewTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### NFR03-AC-03

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L902.
- 시험 ID·환경: `T-G5-NFR03-AC-03` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: MVR 섹션 미리보기 5초·diff 10초·Audit 검색 3초는 잠정 기준과 승인 기준을 구분한다.
- 소스·조사 증거: ac_gate_map_and_verification_plan.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/WordPreviewGeometryTest.java; src/test/java/com/ibc/bda/WordPreviewTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CSV03-AC-01

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L904.
- 시험 ID·환경: `T-G5-CSV03-AC-01` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: URS/FS/DS/RA/RTM/테스트케이스·편차·최종 VSR이 기능별로 연결된다.
- 소스·조사 증거: W00_report.md; change_targets.csv.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CSV03-AC-03

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L906.
- 시험 ID·환경: `T-G5-CSV03-AC-03` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: 규제 적용성/UX/NFR/자동저장 정책·레거시 이관 QA_HOLD가 승인 없이는 운영 PASS 되지 않는다.
- 소스·조사 증거: W00_report.md; change_targets.csv.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### CSV03-AC-04

- 처리/주 게이트/후속: KEEP / G5 / —. 기준선 L907.
- 시험 ID·환경: `T-G5-CSV03-AC-04` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: 원본·결과·서명·Audit·변경 전후 snapshot이 보존 정책·DRP/복구 시험과 연결된다.
- 소스·조사 증거: W00_report.md; change_targets.csv.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentFoundationTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

### V071-07

- 처리/주 게이트/후속: ADD / G5 / —. 기준선 L1031.
- 시험 ID·환경: `T-G5-V071-07` / `ENV-G5-HUMAN-APPROVED-TBD`.
- fixture: FX-UAT-NFR-CSV-PLAN.
- 검증: 기본은 준비물 작성만. 승인 target revision/대표과업/측정분모·HW/SW·cold/warm·동시2명·시나리오별100회/p95 nearest-rank·오류 포함 계획을 작성. 실제 UAT/CSV 평가·서명은 지정 사람의 증거 전 BLOCKED/QA_HOLD..
- 기대값: UAT/CSV/QA 준비물·잔여 범위·편차·승인 대기 기록; 에이전트 승인/전자서명/운영 전환 금지
- 소스·조사 증거: W00_report.md; handoff.md; approval_request.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/StudyCollectionTest.java; src/test/java/com/ibc/bda/WordProgramTest.java; src/test/java/com/ibc/bda/document/CollectionBorderTest.java; src/test/java/com/ibc/bda/document/RichWordProgramTest.java.
- 확보할 증거: G5/ac_results.csv; G5 gate report + test command/log/hash + deviations.
- 현재 결과: **BLOCKED**. 미승인 수치/시험 환경 및 사람 UAT/CSV/QA 평가 증거 부재. 준비물만 후속 승인 범위에서 작성; QA_HOLD.
- 책임: 업무 담당/QA/검증 책임자(사람) / 실명·배정 미정. 검토 상태: 사람 검토 대기.

## RETIRE — 실행 제외5건

### V06-AC-01

- 처리/주 게이트/후속: RETIRE / — / V07-01. 기준선 L808.
- 시험 ID·환경: `RETIRE-V06-AC-01` / `NONE_RETIRED`.
- fixture: NONE_RETIRED.
- 검증: 기준선 RETIRE로 실행 제외. 후속/대체 V07-01를 별도 실행 추적하며 N/A 또는 PASS로 바꾸지 않음..
- 기대값: 신규 원본 38종/74위치 재현; header/footer 중복 없음
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: —/ac_results.csv; — gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. RETIRE_BY_BASELINE_EXECUTION_EXCLUDED
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 기준선 RETIRE.

### V05-AC-02

- 처리/주 게이트/후속: RETIRE / — / V07-01. 기준선 L988.
- 시험 ID·환경: `RETIRE-V05-AC-02` / `NONE_RETIRED`.
- fixture: NONE_RETIRED.
- 검증: 기준선 RETIRE로 실행 제외. 후속/대체 V07-01를 별도 실행 추적하며 N/A 또는 PASS로 바꾸지 않음..
- 기대값: 문서 템플릿 화면에서 Word 26종 표식, 96개 논리 발생 위치를 원본과 1:1로 인벤토리하며 split-run을 처리한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: —/ac_results.csv; — gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. RETIRE_BY_BASELINE_EXECUTION_EXCLUDED
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 기준선 RETIRE.

### V05-AC-05

- 처리/주 게이트/후속: RETIRE / — / V05-AC-06. 기준선 L991.
- 시험 ID·환경: `RETIRE-V05-AC-05` / `NONE_RETIRED`.
- fixture: NONE_RETIRED.
- 검증: 기준선 RETIRE로 실행 제외. 후속/대체 V05-AC-06를 별도 실행 추적하며 N/A 또는 PASS로 바꾸지 않음..
- 기대값: `$$bda_document_resource.content_json$$` 25곳이 각각 확인 필요로 등록되며 Word 위치와 별개 관리자 조치가 가능하다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: —/ac_results.csv; — gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. RETIRE_BY_BASELINE_EXECUTION_EXCLUDED
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 기준선 RETIRE.

### V05-AC-07

- 처리/주 게이트/후속: RETIRE / — / V06-AC-08, V05-AC-10. 기준선 L993.
- 시험 ID·환경: `RETIRE-V05-AC-07` / `NONE_RETIRED`.
- fixture: NONE_RETIRED.
- 검증: 기준선 RETIRE로 실행 제외. 후속/대체 V06-AC-08, V05-AC-10를 별도 실행 추적하며 N/A 또는 PASS로 바꾸지 않음..
- 기대값: `$$system_codes.code_name$$` 8개 occurrence가 서명/관련자/일정 역할별로 구분되고 하나의 코드값으로 일괄 출력되지 않는다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: —/ac_results.csv; — gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. RETIRE_BY_BASELINE_EXECUTION_EXCLUDED
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 기준선 RETIRE.

### V05-AC-11

- 처리/주 게이트/후속: RETIRE / — / TXT03-AC-02, V04-AC-14. 기준선 L997.
- 시험 ID·환경: `RETIRE-V05-AC-11` / `NONE_RETIRED`.
- fixture: NONE_RETIRED.
- 검증: 기준선 RETIRE로 실행 제외. 후속/대체 TXT03-AC-02, V04-AC-14를 별도 실행 추적하며 N/A 또는 PASS로 바꾸지 않음..
- 기대값: 동일한 `{$bda_document_field_value.value_text$}` 2곳은 서로 다른 고유 `binding_key`로 저장·입력한다.
- 소스·조사 증거: change_targets.csv; template_mapping_review.md; db_change_proposal.md.
- 기존 시험 추적 후보(미실행·AC 커버리지 미확정): src/test/java/com/ibc/bda/DocumentAutomationTest.java; src/test/java/com/ibc/bda/DocumentFoundationTest.java; src/test/java/com/ibc/bda/DocumentInlineTest.java; src/test/java/com/ibc/bda/DocumentResourceTest.java.
- 확보할 증거: —/ac_results.csv; — gate report + test command/log/hash + deviations.
- 현재 결과: **NOT_RUN**. RETIRE_BY_BASELINE_EXECUTION_EXCLUDED
- 책임: 개발자(기술) + 업무/QA 검토 / 실명·배정 미정. 검토 상태: 기준선 RETIRE.

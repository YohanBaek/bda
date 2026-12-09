# BDA v0.7.1 W00 현행 시스템 검토 보고서

2026-12-08 (Asia/Seoul). **W00 산출물 제출 / 게이트 HOLD / G1 NOT_STARTED / STOP.** 코드·설정·DDL·migration·데이터·권한·템플릿을 변경하지 않았다. 실제 DB 확인은 미완료이며, 기능 개발·초기화·템플릿 등록·기능 시험을 시작하지 않았다.

## 1. 기준선·범위·환경

| 구분 | 식별 / 검증 수준 |
|---|---|
| 유일 규범 | BDA_v0.7.1_Standalone_Integrated_Final.md, §12.1 W00만. 구 MD는 개발 규범으로 사용하지 않음 |
| MD SHA-256 | `71e73a400a4c7620e2415393656495430617b8ff9d59d5de8ce1c9f67d510d82` |
| MVP 원본 | BDA_MVP_Template_v0.7.docx, `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473`; §11과 일치 |
| 소스 fingerprint | `SRC_SHA256:a73f854fd4fec6300894184e8c28db6f4843d6ede834b11ba02750005a30fdd5`; src 전체 파일+build.gradle의 정렬 경로/hash 목록 기반 |
| commit / working tree | `.git` 없음. commit·clean/dirty 상태는 확인 불가. 기존 작업을 clean이라 선언하지 않음; 파일별 SHA로 조사 기준 고정 |
| 로컬 지침 | repo·상위 경로에서 적용 AGENTS.md/CLAUDE.md 발견0. 현행 사용자 요청·명세 게이트 통제 적용 |
| 조사 도구 | PowerShell·bundled Python stdlib; 파일·OOXML·migration·기존 시험 소스 읽기 및 보고서 일관성 검사 |
| DB | 사용자 지정 application-local.yaml/local 환경. privileged 계정 설정으로 확인되어 연결0·업무조회0. grants/FK/건수/실데이터 UNVERIFIABLE |
| 실행하지 않은 작업 | Gradle/build/test, 앱·Eclipse 재시작, 브라우저 로그인/UI/API 실행, native Word/PDF 렌더, 외부 SMTP/AI 호출, git commit/push, seed/reset/DDL |

기준선 §2.2는 인증 GET의 쓰기 부작용도 금지하고, §2.3은 승인된 최소권한 읽기 또는 마스킹 추출본을 요구한다. `src/main/java/com/ibc/bda/config/AccessHistoryFilter.java:1`은 인증된 메뉴 요청을 접속 이력에 기록한다. 따라서 현 UI를 열어본 결과나 관리자 계정 접속을 읽기 전용 증거로 사용하지 않았다. 계정명·접속 문자열·비밀번호·실제 사용자/시험번호/본문값은 산출물에 수록하지 않았다.

## 2. 소스·기존 구현 검토

현행 build.gradle은 **Spring Boot4.1.2 / Java17 toolchain**과 JdbcTemplate·Thymeleaf·Security·MariaDB JDBC·Flyway·POI6.0.0·PDFBox3.0.8을 선언한다. 기존 build/diagnostics/runtime-classpath.txt의 jar 메타데이터는 Spring JDBC7.0.10 / Security7.1.2 / HikariCP7.0.2 / Thymeleaf3.1.5.RELEASE / MariaDB JDBC3.5.10 / Flyway12.4.0이다. 이는 저장된 빌드 메타데이터이며 현재 실행 프로세스/JDK·실 MariaDB server 버전 확인은 아니다. **실 persistence는 JdbcTemplate이고 MyBatis 의존성/mapper는 없으며 검색1건은 주석이다.** 새 MyBatis 계층을 추가해 기존 서비스를 중복 개발할 필요가 없다.

소스 기준 구현 존재와 v0.7.1 계약 충족을 구분했다. IMPLEMENTED도 **해당 소스 경로의 구현 존재**를 뜻하며 이번 기능 실행 PASS가 아니다. PARTIAL은 재사용 기반이 있으나 일부 계약이 부족, REWORK_REQUIRED는 정책/구조 차이, MISSING은 조사한 현행 source에 해당 목표 기능 없음, UNVERIFIABLE은 접근/실행 제한으로 미판정이다.

`change_targets.csv`에 **44개 변경/보존 대상**을 분류했다. 동작 보존이 우선이며 새 서비스를 중복 생성하지 않는다. 상세 분류는 아래와 같다.

| 영역 | 현황 | 판단 / 후속 게이트 |
|---|---|---|
| 기본 운영·독립 AI | 로그인/사용자·내정보·이메일·공지·메뉴/권한·접속/감사·AI 관리 소스 존재 | 기존 운영 유지, 영향 회귀만. SMTP/AI 실제 연결 미실행 |
| 사용자·기관·Project | 부서/직책/직급·입퇴사·auth_epoch, S/B 기관, UUID MV/SA Project·Study·revision 존재 | 재사용. 제조사 eligibility·예정 퇴사일·새 역할·일정 확인 정보 보강(G1/G2) |
| 코드/UNIT | immutable revision·사용처·이력과 검토 구조가 있으나 현재 즉시 ACTIVE 사용 | **REWORK_REQUIRED**: 새 기준선의 코드 승인/생명주기 분리와 승인 revision 선택. UNIT bridge를 보존하며 정본 결정(G1) |
| 등록 흐름 | Project+Study 생성과 문서 생성이 서로 분리됨 | 승인 template 선택 후 최초 Draft+감사까지 원자 생성하도록 수정(G2) |
| Field catalog·매핑·compiler | stable ID/alias/catalog revision/manifest·snapshot·2표 collection 기반 존재 | exact NFC/관계 allowlist, SDT48/47·95 identity, finding 상태/원인·정식 승인 범위 보강(G1) |
| 4장·5.1 | resource master/lot와 표시 조합, 문서 소유 농도 및 generic 필드 존재 | typed Study method/calibration/QC·material usage와 근거/이미지/단위 승인 계약 부족(G2). 마스터 재생성 금지 |
| 시약·기기 | Study 소유 use 행·순서/제외·immutable content/hash·N행 renderer 존재 | 8cell occurrence 연결, 최종 원천/confirmed evidence·NA·Lot/CoA 정책 보완(G1~G3) |
| 자동저장·Rich Text | AST/서식·입력 유지·브라우저 상태 일부 재사용 가능 | 서버 AUDITED_PERSISTED_DRAFT 원자 자동저장 부족; 특정 슬롯 하드코딩 수정. 원본 compound0개 위치 결정 필요(G2) |
| snapshot·출력·실제 페이지 preview | frozen mapping/input, DOCX 엔진, native Word/PDF 좌표 코드 존재 | 새 원본/SDT로 G3 검증 필요. TEST_ONLY 유지, 기존 페이지 수를 새 원본 합격 기준으로 전용 금지 |
| MVR | 5단계 preparation·checkpoint·승계 diff·3층 매핑·result dataset 기반 존재 | 정식 승인 원천 경로/문서 상태머신·동일 Project·resolved rich snapshot 승계 보강(G4) |
| 감사·동일 문서 비교 | field delta/impact·scope·transaction audit 있음 | masking/search/review/export job 및 동일 문서 버전 비교 보강(G4). 실제 append-only grants 미검증 |

주요 근거: `src/main/java/com/ibc/bda/document/ProjectRegistry.java:23`, `src/main/java/com/ibc/bda/document/AnalysisCodeManagementService.java:1`, `src/main/java/com/ibc/bda/document/StableFieldCatalog.java:1`, `src/main/java/com/ibc/bda/document/WordProgramCompiler.java:1`, `src/main/java/com/ibc/bda/document/StudyCollections.java:1`, `src/main/java/com/ibc/bda/document/CollectionWordProgram.java:1`, `src/main/java/com/ibc/bda/document/ApprovedPlanEligibility.java:1`, `src/main/java/com/ibc/bda/document/AutomationAudit.java:1`. 기능별 실제 파일/선언/기존 시험 메서드 색인은 technical_inventory.json 및 change_targets.csv에 있다.

## 3. DB 스키마·소유권 검토

**실 DB 확인 미완료**다. 제공 설정을 읽어 계정 권한 유형만 분류했으며 연결/권한 조회를 하지 않았다. live schema/FK/index/migration 적용 이력·NULL/중복/길이/상태 분포·실제 binding·사용 이력·실제 권한은 UNVERIFIABLE이다. 원천 조회 불가를 테이블 부재나 기능 미구현으로 오판하지 않았다.

소스에 SQL28/Java15 migration, 과거 CREATE 선언143종이 있다. 현재 DB의 실제 테이블 수/최종 형태로 간주하지 않는다. 소스상 canonical Project UUID와 bda_study.project17_id 1:1, project role/schedule 및 code/unit/material/lot revision FK, template/catalog/occurrence/snapshot과 report source 구조를 대조했다. `src/main/resources/db/migration/V31__project_registry_v017.sql:1`, `src/main/resources/db/migration/V33__user_personnel_schedule_v018.sql:1`, `src/main/resources/db/migration/V22__phase1_resources_and_table_inputs.sql:1`, `src/main/java/db/migration/V41__limited_collection_tables.java:1`가 주요 근거다.

`source_schema_crosswalk.csv`는 선언 위치와 일부 SQL 컬럼/FK 색인이다. 전체 live DDL 또는 적용 결과로 보지 않는다. `db_change_proposal.md`는 **기존 UUID·마스터·revision·snapshot 재사용 우선**으로 14개 변경 묶음, 상태 대응·이관·보존·rollback 시험을 제안한다. DDL 파일을 생성하거나 적용하지 않았다.

사용자가 요청한 G1 초기화는 `scope_reset_proposal.md`에 반영했다. 정확한 대상 환경/테이블/참조/파일/보존 목록은 실제 DB 검증 후 확정해야 한다. 이전 migration의 DROP 소스만으로 현재 미사용/빈 테이블을 단정할 수 없다. **삭제·복구용 백업 모두0건**이며 기존 사용자/메뉴/코드·정식 문서/감사/운영 기록을 이번 W00에서 변경하지 않았다.

## 4. UI/UX 검토

현재 문서 자동화 관리의 기관·템플릿·매핑·분석조건·자재, 과제/문서 및 MVR preparation 흐름을 소스·템플릿 파일로 조사했다. `ui_permission_review.md`에 화면별 재사용과 변경 경계를 기록했다.

문서 매핑은 템플릿 상세 탭으로 통합하고 기존 URL은 scope/RBAC 검사 후 호환해야 한다. 사용자 화면은 계획/보고서 선택→승인 원천 선택→동일 편집 화면에서 기본/목차 입력·저장·미리보기로 정리한다. 기존 panel/원문·preview를 재사용하며 단계/기관/역할 출처별 검색·필터, 목차 연결수, 저장 후 위치·커서·미저장값 복귀를 검증한다. 공통 오류 팝업은 재사용하고 code+한글 설명+위치+조치의409/422 응답을 보강한다. 화면에 개발 gate·내부 확정 버튼을 노출하지 않는다.

실제 클릭·Drawer 복귀·스크롤 안정·미리보기 속도·접근성·SMTP/AI 동작은 **NOT_RUN**이다. 사용자 직접 UI 확인 선호도 유지한다. G1 이후 허용된 격리 환경의 기술 시험과 G5 사람 UAT를 구분한다.

## 5. 권한·운영·보안 검토

현행 SYSTEM_ADMIN/ADMIN/AUDITOR/USER와 VIEW/WRITE/DELETE/UPLOAD/DOWNLOAD, 명시적 메뉴 권한·Study membership·퇴사/초대/비밀번호 변경 gate를 재사용한다. SYSTEM_ADMIN 자동 메뉴 허용은 현행 기능이고, **업무/QA 승인·전자서명을 기술관리 권한과 동일시할 수 없다**. v0.7.1 논리 역할/capability 대응과 사람 승인 직무분리 정책은 DEC-RBAC-01이다.

기존 DocxInspector는 ZIP 한도·경로·외부 참조 검사와 XML DTD/외부 엔티티 차단을 구현한다(`src/main/java/com/ibc/bda/document/DocxInspector.java:97`). 새 scanner/compiler도 이 경로를 재사용하고 비허용 XML 문자·XXE/ZIP·매크로/외부 이미지·권한/SQL identifier injection·scope 우회를 합성 음성 시험으로 검증해야 한다. W00에서 공격 입력이나 네트워크 시험은 실행하지 않았다.

서명란 성명과 자필 서명 자산은 시스템 전자서명 실행이 아니다. 실제 승인/서명·운영 전환은 권한 있는 사람과 QA SOP/CSV 준비가 필요하다. 현재 ApprovedPlanEligibility는 operational 승인 원천을 차단하고 test-only checkpoint만 허용하는 안전 경로가 있으므로 이 차단을 유지해 공식 승인 기능을 구현한다.

## 6. Template·표식·자리표시자 검토

원본 hash 일치, **95발생/59종·본문91/header3/footer1·기존 SDT48/미생성47**을 재현했다. 기존 tag/id 각각48유일·alias=text48이며 §11의95행/48tag 집합과 일치한다. **70위치 split-run**, scalar87/repeat8/**compound0**, comments part0이다. source existing SDT의 업무 역할/원천은 아직 승인되지 않았다.

반복표2개는 header1+prototype1·4열이며 예시 추가행0이다. 8개cell identity와 공통행 identity/출력 instance를 유지해야 한다. 기존 compiler BDA_ tag·중첩 위험 및 특정 Rich Text 슬롯 하드코딩은 새 계약과 달라 수정 대상이다. 새 binding/field ID나 매핑 데이터를 등록하지 않았다.

비표식 탐지 후보는 **362위치(P1 47 / 후속315)**이며 표식95와 별도로 관리한다. 별표197/slash71/대괄호64/or26/날짜예시2/기관1/날짜리터럴1이다. 오류 확정 수가 아니며 정상 SOP·Expected value*·References를 자동 삭제하지 않았다. 원문을 마스킹하고 위치/fingerprint/분류/담당/사유/검토 revision을 CSV에 남겼다. 아직 업무 분류/정적 승인/해결은 하지 않았다.

footnotes/endnotes는 텍스트0이나 제품 scanner 지원이 부족하여 일반적인 각주/미주 처리 보완이 필요하다. TOC1/PAGEREF42/PAGE1의 실제 업데이트·페이지 수/폰트·레이아웃은 NOT_RUN_G3이다. 렌더 결과가 없으므로 32/34쪽 같은 숫자를 고정하지 않았다. 상세59종 원천 후보는 `template_mapping_candidates.csv`, 구조 검토는 `template_mapping_review.md`를 참조한다.

## 7. 전체 AC·증거·게이트 계획

221개를 누락/중복 없이 추적했다. **216 실행 대상: W00 20 / G1 71 / G2 43 / G3 47 / G4 25 / G5 10**, RETIRE5개 실행 제외. 각 ID의 primary/followup/test ID/환경/fixture/기대값/증거/책임·미결을 `ac_gate_map_and_verification_plan.md`와 ac_plan.csv에 기록했다.

현재 ac_results: **PASS11, BLOCKED16, NOT_RUN194**. 이 중 W00 primary20은 PASS11/BLOCKED6/NOT_RUN3이다. PASS는 읽기 조사 계약 충족만 뜻한다. BLOCKED16은 실제 DB/UI 확인6+G5 사람 평가/승인 전제10이다. NOT_RUN에는 미승인 후속 기능 시험·전 gate 증거가 필요한 W00 기준3 및 RETIRE5가 포함된다. 기존 **441개 시험 메서드**는 정적 재사용 후보이고 이번 실행0건이다. 기능/운영/QA 승인 PASS로 전용하지 않는다.

게이트 제출물은 REVIEW_READY이나 **W00 전체 게이트는 HOLD**이다. DEV-DB-01/DEV-UI-01과 필요한 결정·사람 승인 기록이 미해결이며 G1은 NOT_STARTED다. 테스트 결과와 게이트 승인 상태를 섞지 않았다.

## 8. 잔여 공수·리스크 재산정

1명 개발자, 기존 기능 재사용, 승인된 격리 시험 환경 및 RO metadata가 제공된다는 가정의 잠정 인일이다. 작업 목록/환경이 확정되지 않아 약속된 일정이 아니며 분석사업실·QA 평가·승인 대기는 포함하지 않는다. G1~G4 MVR 기반은 각 승인된 범위 안에서 병행 가능하나 게이트 승인 생략은 불가하다.

| 게이트 | 예상 개발·기술 검증 공수 | 주요 요인 |
|---|---:|---|
| G1 | 9~14인일 | 승인정책/권한·UNIT·alias/SDT95·finding/템플릿 탭; 실 DB 차이 해소 후 재산정 |
| G2 | 10~16인일 | typed method/cal/QC/material·source provenance·atomic Project/Draft·autosave·concurrency |
| G3 | 6~10인일 | 2표0/1/N·서식/TOC·whole-story 검사·Word 환경/좌표·TEST_ONLY |
| G4 | 10~16인일 | 승인 state machine·MVR 승계·동일 문서 diff·Audit masking/export/review |
| G5 준비물 | 3~5인일 | RTM/UAT/CSV/QA 준비·SAP/SAR/후속 범위 결정자료, 실제 승인/전환 제외 |
| 합계(잠정) | **38~61인일** | 실제 DB 차이·새로운 업무 결정·후속 5.3/7~12 구현·운영 전환은 별도 |

362후보의 업무 최초 검토는 위치당2~5분 가정 약12~30시간으로 별도 배정한다. 95위치/59종 원천 기술 대조는 G1 공수에 포함하되 업무/QA 의미·레이아웃 재검토는 별도 일정이다. 정식 UAT/CSV는 승인 전략·대상·분모·환경과 사람 평가가 있어야 산정 가능하다. 준비물 작성만으로 완료로 보지 않는다.

주요 위험은 실제 스키마 미확인, UNIT 정본과 코드 승인 정책 전환, 기존 SDT 중첩/95identity, compound0개와 실제 편집 위치 차이, material 복합표시·Lot/CoA 근거, native Word 환경 차이, 전 문서 후보 미해결에 따른 공식 발행 금지다. P1 시험 출력 완성으로 전체 문서/MVR 공식 승계·SAP/SAR까지 완료라 선언하지 않는다.

## 9. 결정·승인 요청 및 정지

| ID | 필요한 결정/제공 | 담당 |
|---|---|---|
| DEV-DB-01 | 승인된 최소권한 RO 설정/권한 범위 또는 마스킹 schema·FK·migration/최소 집계 추출본. 비밀값은 채팅/보고서에 입력하지 않음 | DB/보안 담당 |
| DEC-CODE-01 | v0.7.1 코드 승인정책과 기존 ACTIVE revision 처리·과거 기록 보존 | 업무/QA·개발책임자 |
| DEC-UNIT-01 | UNIT 단일 논리정본의 물리 저장/기존 FK·revision bridge 보존 | 업무/DB·개발책임자 |
| DEC-RBAC-01 | 논리 역할·세부 capability·업무/QA 승인 직무분리·기존 권한 이관 | 보안/업무/QA |
| DEC-RICH-01 | 원본 compound0개인 상태에서 실제 복합 문안 편집 위치/원본 개정 또는 binding 방식 | 업무·템플릿 승인자 |
| DEC-DATA-01 | 후속 초기화의 정확한 대상/환경/보존·무백업 조건·파일 root·실행 증적 | 개발책임자·DB/업무/QA |
| DEC-LIMIT-01 | Decimal precision/scale 및 UAT/NFR 정책 revision·평가 전략 | 업무/QA |

`approval_request.md`는 위 한계와 변경 묶음 검토를 요청하는 문서이며 승인 기록이 아니다. 사람 승인자·UTC·변경관리번호·허용 gate/변경 대상/환경·조건·기준선/source/artifact hash가 아직 제공되지 않았다. 후속 시작은 해당 기록을 받은 **새 요청**에서 hash와 변경 범위를 재확인한 뒤에만 가능하다.

**W00 산출물 제출 후 STOP. G1 개발·데이터 삭제·템플릿 등록을 시작하지 않는다.**

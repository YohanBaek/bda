# v0.7.2 UI/UX 차이 분석 — G1 1차 개발 및 로컬 DB 반영 검토

검토일: 2026-12-08 KST. **REVIEW_READY_LIMITED / 전체 W00·G1 HOLD / 구현 변경 없음.** 이번 요청은 현행 개발 결과 검토와 다음 개발 제안이다.

## 1. 기준선과 확인 범위

유일한 업무·DB·API·보안·승인·Audit 정본은 [v0.7.2 MD](<D:/00. DCT-DTx/0-0. BDA 시스템/BDA_v0.7.2_Standalone_Integrated_Final.md>)다. [공식 HTML](<D:/00. DCT-DTx/0-0. BDA 시스템/BDA_UIUX_Offline_Preview_v0.7.2.html>)은 UI/UX 참조, [MVP Word](<D:/00. DCT-DTx/0-0. BDA 시스템/BDA_MVP_Template_v0.7.docx>)는 원본·매핑 기준이다. 이전 MD/HTML을 개발 기준으로 사용하지 않았다. `docs/bda/v0.7.1/G1/`은 과거 실행 증거로만 참조했다.

| 대상 | 새로 확인한 SHA-256 |
|---|---|
| MD | `6b85228962232a96e13f1cf6491614999fc96f40ef51b21034f58248d20723ae` |
| HTML | `44cf4da57a893d9a64fe191ad4f818f8c345ad469418cdb61ddf0b8b96dcc2a4` — MD §0 일치 |
| Word | `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473` — MD §11 및 기존 G1 원본 일치 |
| 소스 | `SRC_SHA256:2bcc80e531232c52c33a3aab03aaf6bad8474012cad5bb613f346425742d371f` — G1 인계와 일치 |

소스 fingerprint는 `src/**`와 `build.gradle` 375파일의 상대경로→SHA-256 사전을 정렬한 compact JSON의 SHA-256이다. Git 저장소가 없어 commit/clean 상태를 만들어내지 않았다.

- **실제 BDA UI: UNVERIFIABLE / 조사 BLOCKED.** 정상 동작은 사용자께서 직접 확인한다는 기존 방침을 유지했다. 앱 기동·재시작·로그인·화면 조작을 하지 않았다. 아래 As-Is는 실제 브라우저 관측이 아닌 현행 Thymeleaf/JS/서버 소스 근거다. 실행 프로세스의 빌드 반영 상태는 미확인이다.
- **시안 브라우저 조작: BLOCKED.** `file://` 열기를 브라우저 URL 보안 정책이 거부했다. 다른 브라우저·프로토콜·서버로 우회하지 않았다. HTML/CSS/JS 원문은 확인했으나 Modal/Drawer 실행·키보드 동작을 검증했다고 주장하지 않는다.
- **현재 실 DB: UNVERIFIABLE.** 승인된 읽기 전용 설정 또는 마스킹 스키마 추출본이 확인되지 않아 DB에 접속하지 않았다. 기존 local 설정을 W00 관리자 조사에 사용하지 않았다. `AccessHistoryFilter.java:18`은 인증된 GET도 접속 이력을 쓰므로 앱 HTTP를 통한 우회 조회도 하지 않았다.
- 소스의 IMPLEMENTED/PARTIAL/MISSING/REWORK_REQUIRED, 과거 DB 적용 증거, 현재 실 DB, 실제 UI 시험, AC PASS와 사람 승인을 구분한다. 원본 개인정보·시험번호·비밀값·시안의 예시 데이터는 보고서에 옮기지 않았다.

## 2. G1 1차 및 로컬 반영 검토

### G1 1차 개발 검토

| 항목 | 판정 및 재사용 | 근거·제약 |
|---|---|---|
| G1 증적 무결성 | 제출 manifest 21파일 hash 일치, 현행 소스 fingerprint 일치 | [G1 인계](../../v0.7.1/G1/handoff.md), [manifest](../../v0.7.1/G1/submission_manifest.json); 테스트 재실행 아님 |
| 로컬 DB 적용 | **과거 기록상** V44~V46, Project/Study/문서 0, FK 374개 검사 고아 0, trigger 66개 복원, 보호 테이블 28개 checksum 동일 | [local 검증](../../v0.7.1/G1/local_verification.json), [DB 검증](../../v0.7.1/G1/db_migration_verification.md); 기록시각 2026-12-08 14:47:07 KST. 현재값 재조회 없음 |
| 템플릿 조사 | 기존 기록상 버전2 DRAFT, 45목차/248블록, 표식95위치·59종, 기존SDT48/생성대상47, 후보362 | [등록 결과](../../v0.7.1/G1/template_registration_result.json); 동일 Word hash라 조사 기반 재사용 가능 |
| 실제 매핑/적격성 | 의미 매핑 확정0, 정적 승인·해결0, `test_enabled=false`, `official_release_allowed=false` | 95개 등록은 95개 연결 완료가 아님. P1 시험 작성 적격성도 미완료 |
| 파서/컴파일 기반 | 문법/NFC/exact allowlist, 원본/컴파일 분리, SDT 기반, 멱등 스캔·legacy 쓰기 차단 재사용 | 실제 원본 전체95의 binding/영속 manifest/값 치환 완료 아님 |
| 시험/Eclipse | 과거 합성 fixture 27 PASS/실패0, `bin/main` 411파일 누락·차이0 | [시험](../../v0.7.1/G1/test_results.json), [Eclipse](../../v0.7.1/G1/eclipse_build_check.json); 새 V072 AC·실제 화면·Word 합격으로 승격하지 않음 |

**G1-1 기반은 유지하고 전체 G1은 미완료로 본다.** 새 관리자4탭·실제 원천/매핑·후보 분류·코드 승인/UNIT/capability를 G1 잔여로 편입한다. 내부 `V071` 클래스/저장 contract는 호환 식별자로 유지 검토하며 이전 MD를 적용한다는 뜻이 아니다.

### 로컬 DB 반영 검토

V46/초기화/템플릿 등록은 위 표의 과거 적용 증거로 확인했다. 현재 DB를 재조회하지 않아 이후 변경 유무는 미확인이다. 원본 hash와 소스가 동일하므로 템플릿 재업로드·과제/매핑 재초기화·코드/일반 감사 삭제를 반복하지 않는다. 필요한 현행 스키마·사용 이력 조사는 승인된 RO/마스킹 증거를 확보한 뒤 수행한다.

## 3. 화면 ID별 As-Is / To-Be

### UX-LIST — 과제·문서 목록

**REWORK_REQUIRED / G2.** HTML `list()` 38행, `openProject()` 78행은 검색·문서 상태·등록·행 열기를 제공한다. 현재 `/studies` → 과제 입력 또는 `/studies/workspaces` → 상세 → 문서 기본 → 목차 입력으로 분산된다. `studies.html:2–5`, `workspaces.html:2`, `MvWorkspaceController.java:18–21`에 별도 작업공간 경유가 있다. 통합 검색/두 문서 상태도 부족하다.

메뉴명 ‘과제·문서’, Study No./과제명/유형 검색·계획서/보고서 상태·행→직접 편집으로 변경한다. Project/Study 소유권·목록/접근 검사는 재사용한다. `/studies`는 유지·확장하고 구 workspace GET은 인증·소유권 확인 후 canonical 편집 또는 등록 Modal로 호환한다. 문서가 없다고 임의 생성하지 않는다. 권한: 배정 과제 `studies:VIEW`. AC: V072-02, V072-07, V07-10.

### UX-REG — 과제·문서 등록 Modal

**REWORK_REQUIRED / G2, 보고서 G4.** HTML `reg()` 58행/등록 분기 60행/생성 action 80행 참조. 현재 `/studies/new`는 workspace 등록으로 이동한다. `project17.html:27–29`는 기본정보 저장 후 별도 양식 선택·문서 등록 form이며 `POST /api/bda/projects`도 상세 URL을 반환한다. Project/Study와 문서 생성은 별도 호출이다.

목록 위 Modal에서 계획서/보고서·MV/SA 선택, **적격 Template 선선택 후 기본정보**를 입력한다. Project+Study+Draft+immutable template version+Audit를 한 transaction으로 생성하고 같은 탭의 기본정보로 진입한다. 보고서는 같은 Project의 승인 원천만 선택한다. P1 시험용과 공식 적격성은 분리한다. 기존 번호 중복/기관·코드/담당자/일정 검증과 `POST /api/bda/projects`를 확장하며 중복 등록 API를 만들지 않는다. 권한: `studies:WRITE`+Project scope. AC: V072-02, V07-10, V072-07. 현재 DRAFT 템플릿을 임의 승인해 등록을 열지 않는다.

### UX-EDIT — 통합 문서 편집

**REWORK_REQUIRED / G2.** HTML `editor()` 39행은 같은 Project 문서 tablist, 기본정보+전체 목차, 2영역을 제시한다. 현재 `document.html:2–7`에 조건/자재/목차/원천/출력 진입이 흩어져 있고 `outline.html:19–38` 및 `documents.css:9`는 desktop 3영역이다. `mvr-preparation.html:2,14`는 5단계 panel+상시 원문 영역이다. `mvr-preparation.js:29–36`상 단계는 자유 클릭 가능하므로 선행 완료를 강제하는 서버 구현으로 단정하지 않는다. 다만 입력을 5단계 화면으로 분절하는 UI는 변경 대상이다.

같은 Project 계획서/보고서 탭, 기본정보·표지/헤더/푸터·실제 Template 전체 목차, 목차+입력 2영역으로 통합한다. 가져오기/직접 입력/결과/검증은 현재 문서의 문맥 동작으로 제공한다. 5.3 및 7~12는 TOC_ONLY/확인 필요로 남기고 승인본은 읽기 전용으로 유지한다. 관리자 매핑만 3영역을 허용한다.

`document-outline.js`의 AJAX/history/미저장값·scroll·focus 보존, 공통 field/값 상태·사유·충돌 비교를 재사용한다. 기존 `/studies/documents/{id}/outline`를 통합 편집 canonical 후보로 확장하고 구 document GET은 진입 어댑터로 둔다. ‘저장’/‘저장 및 다음’은 각 1곳, 저장 성공 후만 다음 목차로 이동한다. 권한: 배정 Draft WRITE/승인본 READ_ONLY. AC: V072-03, V072-06, V072-07, V07-03, V07-04.

### UX-PICK — 마스터 검색·선택/추가 요청

**PARTIAL / G2.** HTML `usage()` 52행/검색 선택 분기 참조. 현재 `project-registry.js:9–14`, `document-inline.js:14–30`, `study-collections.js`에 Modal/dialog·사용 목록·포커스 복귀가 있다. `DocumentInline.java:9–24`의 코드/기관/마스터 직접 등록은 별도 관리자 권한을 요구하는 기존 경로다. 실제 실행은 미검증이다.

작성자는 현재 문서에서 검색·선택·추가 요청, 관리자는 마스터 정본 변경으로 구분한다. 표준품/내부표준품 역할·Lot/CoA·규격/제조사 원천·override·UNSET와 시약/기기 4열 사용목록·정렬·제외를 명확히 한다. 마스터가 없으면 요청번호+UNSET 유지. 기존 master/lot/use/요청 서비스와 dialog를 재사용하고 관리자 메뉴 이동을 요구하지 않는다. 사용행 제외는 마스터 삭제가 아니다. 문서 WRITE를 마스터 WRITE로 확대하지 않는다. AC: V072-08, V07-03, V07-04, V07-06, TBL032-AC-11.

### UX-PREVIEW — Word 미리보기 Drawer

**PARTIAL/REWORK_REQUIRED / G3.** HTML `layer()` 59행은 실제 Word가 아닌 모의 종이 화면이다. 현재 `WordPreviewController.java:15–27`, `WordPreviewService.java:33–59`에 SOURCE/WORKING/OUTPUT·job/이미지/box/PDF 기반이 있으나 별도 화면이며 `word-preview.html:19`는 새 탭이다. 작성자 미리보기는 생성 output ID 중심으로 현재 Draft Drawer 계약이 미완성이다. renderer/실제 Word는 실행하지 않았다.

기본 닫힘 우측 Drawer, 현재 목차/전체·binding_key 위치 강조·원본/생성본·snapshot revision/TEST_ONLY·오류 필드 이동으로 바꾼다. 닫기 후 목차/scroll/커서/입력/focus 복구. 미저장 입력 사용 시 ‘미저장 미리보기’를 별도 표시하고 공식 생성과 분리한다. 기존 렌더/좌표 서비스는 재사용하되 작성자에게 매핑 관리자 권한을 주지 말고 문서 scope adapter로 연결한다. 다운로드는 현재 컨텍스트를 유지한다. G1의 구조 위치를 실제 페이지 완성으로 표시하지 않는다. 권한: 문서 VIEW/DOWNLOAD+preflight. AC: V072-04, V07-05, V07-12, V071-06.

### UX-IMPORT — 승인 계획서 선택·항목 가져오기

**PARTIAL / G4.** 시안의 승인 예시는 실제 원천이 아니다. 현재 `PlanReportController.java:17–26`, `plan-import-panel.html`, `plan-import-preview.html`은 부분 내부 확정 TEST_ONLY 비교/선택/적용 기반이다. `ReportPreparationService`는 전체 승인 원천 승계 미구현을 차단한다. 시험용 원천을 공식 승인으로 재명명하지 않는다.

같은 Project/Study의 승인 version/resolved snapshot/hash만 선택, 원천/현재값/실측값 비교·필드 선택·재치환·직접 입력·사유/동시성/Audit, 승인 원천 불변으로 구현한다. 기존 비교/실제값 보존/3층 매핑을 재사용하되 적격성을 교체 검증한다. 별도 강제 단계/새 탭 없이 Modal/Drawer로 제공한다. G2 보고서 탭은 승인 대기 상태를 표시하고 G4를 완료한 것으로 표시하지 않는다. 권한: 동일 Project 원천 READ/보고서 WRITE. AC: V072-06, V07-09, V07-11.

### UX-HISTORY — 변경 이력/버전 비교 Drawer

**PARTIAL / G4.** HTML의 history/diff는 시연 메모리 log/예시다. 현재 `AutomationAudit.java`, `section-audit.html`, `document-audit.js:11–28`, 감사 테이블/관리 화면·checkpoint 기반은 있으나 통합 필드 이력·불변 version 비교·다운로드 Drawer는 미완성이다.

더보기에서 권한 있는 문서/필드의 I/U/D·이전/이후·사용자·UTC·사유 검색/페이지/내보내기와 동일 문서 version diff를 제공한다. 기존 감사 저장/조회와 scope facade를 재사용한다. 작성자 문서 감사와 시스템 전체 감사 권한을 구분하고 타 Project 값 노출을 금지한다. 브라우저 log를 영속 Audit로 대체하지 않는다. AC: V07-11, V072-07, V072-06.

### UX-TEMPLATE — 관리자 4탭

**PARTIAL/REWORK_REQUIRED / G1 우선.** HTML `admin()` 53행의 기본정보/매핑 항목/확정 필요/버전 관리 4탭이 목표다. 현재 `templates.html:5–10`의 목록/업로드/검사/다운로드와 `template-structure.html:43–89`의 입력 표식/문구 확인 검색·페이지를 재사용할 수 있다. 매핑/word-program/preview가 별도 route이며 V071는 구조 조회만 연결되고 이전 매핑·컴파일 쓰기는 서버 차단된다.

**웹 업로드 후 자동 스캔 연결이 추가로 필요하다.** `DocumentController.register → DocumentService.register → TemplateCatalog.register`는 파일 검사와 V071 DRAFT 플래그 설정을 수행하나 `TemplateV071Service.scan`은 호출하지 않는다. CLI `registerBaseline`/명시 scan에는 95/362 스캔이 있다. 웹 1회 업로드→동일 상세 자동 인벤토리 표시로 연결한다.

canonical 후보는 `/admin/document-templates?templateId={id}&tab=info|mapping|findings|versions`다. 구조/검토 조회·명시적 멱등 재스캔을 재사용하고 실제 source/display/FK/role/selector·안정 field ID·영향/SDT/manifest, 후보 분류·사유·근거·요청, 원본/컴파일/승인 revision·사용처를 통합한다. 탭/필터/페이지/선택 위치를 유지한다. 구 mapping GET은 권한 확인 후 탭 redirect/공유 컴포넌트, POST는 공통 검증 서비스 또는 명시 거부를 유지한다. V071 guard를 통째로 해제하지 않는다.

권한은 논리 SYSTEM_DEV_ADMIN의 기술 capability이며 업무/QA 승인은 별도다. 일반 작성자는 관리자 UI/API 거부. 관리자 매핑만 원문/발생/상세 3영역 허용. AC: V072-05, V071-04, V071-05, V07-02, V07-07. 실제95개 binding과 manifest 영속화가 UI와 함께 필요하다.

### UX-MASTER — 기존 기본 데이터 관리자

**PARTIAL / G1/G2.** HTML `masters()` 54행은 실제 CRUD 미지원 예시다. 현재 기관/사용자/코드/자재·lot·revision/use를 재사용한다. `FoundationService.java:16–26,59–64`의 물리 역할은 SYSTEM_ADMIN/ADMIN/AUDITOR/USER이며 메뉴+행위 기반이다. `AnalysisCodeManagementService`/`AnalysisUnitService`는 즉시 사용 및 분석 코드 UNIT+bda_unit bridge 방식이다.

v0.7.2는 승인 코드 revision 선택, ACTIVE와 승인 분리, UNIT 공통코드 단일 정본 참조, 사용 이력/삭제 적격성을 요구한다. 기존 resource 통합 모델을 역할별 adapter로 재사용하고 논리 마스터명이 다르다는 이유로 중복 테이블을 만들지 않는다. UNIT은 실제 FK/차원/snapshot 대조 후 bridge 이관을 설계한다. 일반 작성자 선택은 UX-PICK에서 처리한다. 기존 운영 메뉴/브랜드/로그인·공지·AI 등은 유지한다. 시안의 메뉴 그룹/CSS를 그대로 복제할 의무는 없다. 권한: MASTER_ADMIN/CODE_EDITOR 분리; SYSTEM_ADMIN 기술 메뉴 자동 접근을 업무/QA 자기 승인으로 확대하지 않음. AC: V072-08, V06-AC-13, V04-AC-01, V05-AC-13.

## 4. 요청하신 다섯 개선 대상

| 대상 | 확인한 문제 | 제안·게이트 |
|---|---|---|
| 별도 과제 작업공간 | 목록/상세/문서/목차 경유 | 데이터 소유권은 유지, 목록→직접 편집. G2 |
| 강제 Stepper | 보고서5단계 panel·공통 업무 순서 띠. 현재 단계는 자유 클릭 가능 | 단계 화면 분절 제거, 문맥 UI로 변경. 서버 필수 검증 유지. G2/G4, 관리자 탭 G1 |
| 중복 버튼 | 자재/목차/원천/출력 진입 분산·개발 안내 | 상단 목록/미리보기/더보기, 저장/저장 및 다음 일원화. 내부 확정/개발 설명은 관리자·도움말로 정리. G2 |
| 새 브라우저 탭 | 문서 관련 HTML6개에 `_blank` 10개, `common-errors.js:93` 동적 action1개 | 같은 탭·Modal/Drawer, 다운로드 컨텍스트 보존. 오류의 기존 문서 열기도 이탈 확인. G1 해당 UI/G2 공통/G3·G4 기능별 |
| 상시 3영역 | 일반 목차/MVR desktop 편집 | 일반 작성2영역+기본 닫힌 Drawer, 관리자 매핑만3영역. 좁은 화면 목차 접기/입력1열/Drawer 전체폭. G2/G3 |

`help.html:2–7`의 업무 순서 띠는 매뉴얼 자산으로 재사용하고 메뉴명 옆 키보드 접근 가능한 도움말로 옮긴다. TEST_ONLY·미확정·권한·발행 차단은 실제 상태이므로 제거하지 않는다.

## 5. 저장·화면 상태·오류

| 항목 | 현행/차이 | 운영 계약 |
|---|---|---|
| HTML 저장 | `save()` 77행은 메모리 `saved=true`, `state.log`도 메모리. 외부 resource/DB 없음 | 예시 데이터/role switch/승인 예시/모의 Word/JS 저장을 운영에 복사 금지 |
| Draft 영속 저장 | form/JSON POST·transaction Audit·checkpoint 존재. 공통 AUTO_SAVE_MODE/canonical autosave 구현은 소스에서 미발견 | §7.6 AUDITED_PERSISTED_DRAFT 기본. Draft delta+row revision+field Audit 같은 transaction, 감사 실패 rollback |
| 자동저장 표시 | MVR JS는 명시 임시저장 방식 | debounce2~3초는 잠정. 서버 성공 후만 완료 표시, 입력중/저장중/실패/충돌 구분. QA 미승인 회복 버퍼 OFF |
| 공통 값 | 공통 field·inline 저장 이벤트 기반 | 같은 Draft의 동일 업무 field만 여러 위치에 반영. 다른 문서/승인본 무음 전파 금지 |
| 409/422 | 충돌 비교·오류 dialog·입력 유지 재사용 | row_revision/If-Match, 정확한 code/한글/field 위치/복구 action. 서버/내값 비교, last-write-wins 금지. 실패 후 다음 이동 금지 |
| 화면 복구 | outline history/scroll/focus/drafts 보존 기반 | 문서별 목차·커서·미저장값, ESC/닫기 focus 복귀, 사용자 변경/로그아웃 시 이전 사용자 노출 차단. 실제 조작 미검증 |
| 브라우저 저장소 | common.js의 사이드바/오늘 공지는 UI 취향 데이터 | 문서·승인·Audit 영속 저장과 구분; 시연 메모리 저장으로 대체 금지 |

## 6. 권한·route 호환성과 우선순위

현행 Field Catalog/Word preview는 `document-mappings:VIEW/WRITE`를 요구한다. 메뉴만 숨기면 새 템플릿 탭에서 403이 생길 수 있으므로 기존 권한을 최소 범위 capability로 bridge한다. SYSTEM_ADMIN의 기술 메뉴 접근은 보존하되 TEMPLATE_APPROVE/업무·QA 승인에는 별도 정책을 적용한다. 시안 역할 선택기를 운영에 도입하거나 전 계정에 새 role을 자동 부여하지 않는다.

§7.10/§8 API는 경로 후보다. 기존 등록/scan/저장/렌더/원천 비교 서비스를 재사용하고 중복 CRUD/API를 만들지 않는다. 구 GET은 scope/권한 확인 후 안전하게 호환하고 POST는 body/CSRF/revision 검증을 보존한다. 등록·스캔·매핑/전파·중지/삭제·거부·원본 다운로드·컴파일·검증/승인 요청은 actor/UTC/result/reason/revision과 감사로 연결한다.

원천 명칭도 실제 스키마와 구분해야 한다. 현재 rich text의 논리 표식 `bda_document_field_value.value_text`와 실제 저장 테이블 `bda_study_field`가 다르다(`V8__outline_block_mapping.sql:90`, `DocumentAutomationService.java:113–114`, `RichDocumentTextService.java:59–60`). 다음 G1에서 adapter·문서/field scope·snapshot 의미를 검증하며 표식 문자열만 보고 동명 테이블이 존재한다고 확정하지 않는다.

**다음 제안은 G1-2:** 실제 catalog/FK/selector·95개 binding/manifest·후보 분류와 관리자4탭/웹 업로드→스캔부터 진행한다. G1 코드 승인/UNIT·capability를 정리한 뒤 G2 통합 작성, G3 실제 Word Drawer, G4 승인·MVR 승계·감사/비교, G5 사람 UAT/CSV 준비 순서다. [다음 계획](next_development_plan.md), [route 표](screen_route_inventory.csv), [DB 제안](db_change_proposal.md), [전체 AC](ac_gate_map_and_verification_plan.md) 참조.

새 기준선은 전체 230개 ID / 실행 225개 / RETIRE 5개다. 주 게이트는 W00 21개, G1 72개, G2 47개, G3 48개, G4 26개, G5 11개다. 과거 G1 PASS를 새 V072 PASS로 이월하지 않는다. 실제 UI·DB·시안 브라우저 검증 불가 항목은 BLOCKED로 유지한다.

후속 gate의 `uiux_verification.md`에는 브라우저/viewport·역할·동작·기대/실제·API·마스킹 증거/편차를 기록한다. 잠정 viewport1440×900/768×1024/390×844, 키보드/ESC/focus trap·복귀, 같은 탭·목차/입력 유지, 저장실패/409/422/네트워크/중복제출/뒤로·새로고침, 관리자 API 거부, 동일 Project 원천 제한, 실제 Word/N행을 검증한다. 회사 검증 환경과 사용자 직접 확인 방식을 반영해 확정한다. HTML 시연 성공은 BDA UAT PASS가 아니다.

보고서 제출 후 **STOP**. 코드·DDL·설정·데이터·권한·템플릿·앱 프로세스 변경0. 다음 범위의 [승인 요청](approval_request.md)은 승인 기록이 아니며 명시적 개발 요청·필요한 업무/QA 조건 확인 전 실행하지 않는다.

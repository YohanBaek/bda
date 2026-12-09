# 기본 운영 + 사용자 서명 개발 기록

> 문서 개발 최신 상태: [v0.16 W00 및 첫 증분](v016/W00_as_is.md). 기존 운영 기능은 유지하며 작업공간/MV 소속과 격리된 MVR 작성 준비를 추가했다. 전체 P1·MVR·UX/QA 게이트 완료를 의미하지 않는다.

기준: v0.3 / 추가 요청: CRM을 참고한 본인 서명 등록 / 작성: 2026-11-19.

## 범위

- F0: 독립 Java17/Spring Boot·JDBC/Flyway/H2 파일 DB로 구성. USTV/CRM 비밀·DB 데이터 접근 없음.
- F1: 로그인/사용자/역할/메뉴/작업 권한/코드/공지/감사/접속이력 구현.
- 추가: 본인 자필 서명 그리기/PNG 등록, 본인 재인증, 버전·해시·교체·철회·접근 격리.
- F2 AI 연결/동기화 및 F3 전체 운영 수용은 미완료. 실제 MariaDB·백업/복구·운영 권한 검증은 별도 필요.
- 문서 기능·문서 서명 적용·전자서명 인증/법적 효력은 구현하지 않음.

## 소스 참고

USTV의 기존 명세에 기록된 공통 테이블/역할/보안/레이아웃·색상과 CRM
`admin/user/controller/MyPageController.java`, `repository/SignatureMapper.java`, `dto/UserSignatureDTO.java`,
`templates/mypage.html`을 정적 확인했다. CRM은 user_signatures의 단일 data URL upsert 구조다.
BDA는 이를 그대로 복사하지 않고 정규화 PNG 바이너리와 불변 이미지 버전·SHA-256·철회 이력으로 확장했다.
클라이언트의 userId는 서명 소유자 결정에 사용하지 않고 인증된 계정만 사용한다.

## 스키마·계정 경계

- V1__operating_foundation.sql: 공통 기능 및 user_signature_versions만 생성. 후속 문서/AI 테이블 미생성.
- runtime 계정은 감사/접속 로그 SELECT/INSERT만 허용. 관리 명령은 별도 DB 계정으로 수행.
- 감사 저장 실패 시 업무 변경 롤백, 재인증 시도는 독립 트랜잭션으로 실패 카운트를 보존.
- row_revision 또는 signature_revision으로 동시 갱신 충돌을 거부.
- 실제 문서 서명은 signature_id/version/hash와 문서 snapshot/승인 이벤트를 별도 연결해야 한다.
  서명 교체로 과거 문서의 서명 이미지를 치환하지 않으며 철회 효력/위임/재인증 절차는 문서 단계에서 확정한다.

## 검증 결과

검증 실행 완료 후 아래에 실제 결과를 기록한다. 자동 시험과 운영 수용 완료는 구분한다.

### 2026-11-19 실행 결과

- `gradlew.bat --offline --no-daemon test bootJar`: PASS. 자동 통합 시험 **15개, 실패 0**.
- 시험 내용: 전체 화면 렌더링, 실제 로그인 POST·강제 변경/잠금·세션 무효화, 직접 URL/CSRF,
  최종 관리자/권한 보호, 계정 생성, 코드 stale revision/감사 실패 롤백, 공지 게시 기간,
  본인 서명 등록/교체/철회·타인 접근 차단·잘못된 PNG/빈 이미지,
  재인증 실패 카운트 보존/잠금, 서명 감사 실패 롤백 및 동시 등록 단일 승자.
- H2 별도 비관리자 계정의 감사 UPDATE/DELETE/TRUNCATE 거부: PASS.
- `scripts/Initialize-Local.ps1`, `Start-Local.ps1`: PowerShell 구문 분석 PASS.
  대화형 입력 스크립트 자체를 실제 사용자 비밀값으로 실행하지는 않았다.
- 실제 파일 DB의 별도 프로세스 migration → bootstrap → runtime bda 계정 웹 실행: PASS.
- Chrome headless/Playwright: 최초 로그인→강제 비밀번호 변경→재로그인,
  사용자 등록→권한 저장→코드 등록→캔버스 서명 저장: PASS.
- 1440px 및 390px 화면 캡처, 390px 문서 가로 넘침 없음, 브라우저 JS 오류 없음.
- 최종 브라우저 결과/캡처: `build/qa/smoke-1795048891510/` (`result.json`, PNG 6개).
- 실행 JAR: `build/libs/bda-0.0.1-SNAPSHOT.jar`.

| 명세 수용 기준 | 이번 확인 | 남은 범위 |
| --- | --- | --- |
| BA-AC-01/02/09/13 | 공통 계정/권한/충돌/감사 롤백 PASS(H2) | 후속 문서별 확장 |
| BA-AC-17 | 식별 코드 불변·기본 문서 코드 보호 및 비활성 정책 구현 | 후속 문서 표시명 스냅샷 |
| BA-AC-19 | 독립 파일 DB·제한 runtime 계정 실행 PASS | 다른 앱 종료 상태를 강제로 조작하는 시험은 미실행 |
| BA-AC-30 | USTV 소스/토큰 참고, 실제 데스크톱/모바일 캡처 확인 | 실제 USTV 실행 화면과 전 화면 대조 수용 |
| BA-AC-36 | 시스템 역할+메뉴 작업 권한 PASS | 과제/문서 직무 분리·템플릿 승인 |
| BA-AC-37 | H2 감사 append-only DB 권한/원자성 PASS | MariaDB 운영 계정 권한 검사 |
| BA-AC-40 | 미구현 문서/AI 경로 접근 차단 PASS | F2 구현 후 AI 수용 |
| BA-AC-41 | H2 경합·FK 및 제한 계정 시험 | MariaDB 및 백업/복구 NOT RUN |

F1 운영 기반과 요청한 사용자 서명 기능은 구현/시험했으나, 전체 1차 수용(F2/F3)을 완료한 것으로 표시하지 않는다.

## 2026-11-19 MariaDB 실행 설정 보완

- 기본 datasource를 MariaDB bda로 구성하고 루트 application-local.yaml import 추가.
- Eclipse 공유 launch에서 고정 H2 URL/계정 제거, BDA 8180 유지.
- 기존 로컬 설정 파일은 변경하지 않음. 실제 MariaDB 연결·migration·업무 데이터 열람은 수행하지 않음.
- H2는 명시적 h2 프로필, 자동 시험은 test 프로필로 분리해 실제 로컬 비밀 설정 import 제외.

## 2026-11-19 Eclipse 파라미터 이름 누락 수정

- 원인 로그: 요청 인자 이름을 명시하지 않았고 Eclipse class 파일에 MethodParameters가 없어 Spring MVC 바인딩 실패.
- AccountController/AdminController의 RequestParam/PathVariable에 name 명시.
- Gradle eclipse.jdt 및 현재 JDT 프로젝트 설정에 methodParameters=generate 추가.
- 정상 Gradle 조건 회귀 시험 16개 PASS.
- 별도 init script로 -parameters와 디버그 정보를 제외하고 재컴파일: javap에서 MethodParameters 없음 확인,
  동일 통합 시험 16개 PASS 및 bootJar 성공. 실제 DB/로컬 비밀 설정을 사용하지 않은 test 프로필로 실행.
- Eclipse 반영: 앱 종료 → F5 → Gradle Refresh → Project Clean(bda) → Spring Boot App 재실행.

## USTV 관리 화면/DB 확장

정적 확인: USTV AdminController/AdminModels/admin list·form, system notices,
AccessLogController/AccessLogModels/access-logs 템플릿. USTV의 삭제는 비활성화이며 접속 이력은 조회 전용임을 확인했다.

### 변경 사항

- 공통 관리 목록/서버 검색/상태 필터/25건 페이지, 별도 등록·수정 폼, 삭제 사유 및 확인.
- 삭제·상태 변경에 DELETE 권한 적용; VIEW가 없는 WRITE/DELETE의 직접 요청 거부.
- 메뉴 그룹/아이콘/등록/경로 allowlist, 고정 시스템 경로 보호. 역할·메뉴 권한 정책 유지.
- 공지 고정·팝업·게시 기간·오늘 하루 숨김·상세 조회수. HTML은 텍스트 escape.
- 일반 사용자의 공지/코드 위임 권한 지원; 사용자/메뉴는 관리자, 접속이력은 AUDITOR.
- Security filter에서 정상/거부된 메뉴 요청 기록, 로그인/로그아웃은 인증 handler에서 기록.
  IP는 remoteAddr, 쿼리·비밀·본문은 제외. UTC 저장/KST 조회 범위와 표시.
- V2 migration: 메뉴 2개 메타데이터, 공지 3개 기능 필드, 접속이력 상세 필드/검색 인덱스.
  기존 GET/POST 로그를 MENU_ACCESS로 정규화하고 처리 결과를 상태 코드로 보완한다.
- 기존 관리자 WRITE에 대응하는 DELETE 부여, 미지원 이력 쓰기 권한 제거. V1 파일은 변경하지 않았다.
- scripts/Update-Database.ps1: bda MariaDB 대상·별도 migration 계정·숨김 비밀번호·자동 baseline 금지.

실제 사용 중인 MariaDB와 application-local.yaml은 변경하거나 접속하지 않았다. 소스/빌드와 합성 DB만 검증하며, 운영 반영은 명시 migration 절차가 필요하다.

### 최종 검증(2026-11-19)

- `gradlew --offline --no-daemon test bootJar`: PASS, 통합 시험 23개/실패 0.
- 신규 검증: 별도 등록·수정 폼/목록 검색, DELETE 없는 상태 변경 우회 거부,
  삭제·복원/최종 관리자·핵심 메뉴·기본 코드 보호, 메뉴 URL 검증,
  공지 고정·팝업·조회수·XSS escape·삭제 후 상세 차단,
  접속 거부 기록·필터·일반 사용자의 공통코드 위임 및 사용자 관리 차단.
- 독립 H2에 V1과 기존 사용자/공지/이력을 적재한 뒤 V2 적용: 데이터·비밀번호 보존 PASS.
- 실제 합성 파일 DB와 제한 runtime 계정에서 Chrome/Playwright QA PASS:
  코드 등록→수정→삭제→복원, 공지 팝업/오늘 숨김/조회수, 메뉴 등록, 접속이력,
  기존 로그인/권한/서명, 모바일 가로 넘침 없음.
- KST 표시 시각이 실제 현재 시각과 일치하는지 브라우저에서 추가 검증 PASS.
  JDBC Timestamp의 JVM 변환을 중복 적용하지 않고 LocalDateTime으로 읽어 UTC→KST를 한 번 수행한다.
- 최종 QA: build/qa/smoke-1795055252854/, 캡처 9개. 코드 목록 화면 육안 검수 수행.
- Update-Database.ps1 구문 분석 PASS. 실제 MariaDB 적용·운영 계정 권한/부하·백업복구 시험은 NOT RUN.

## 등록 권한 진단(읽기 전용)

2026-11-19 사용자 요청과 첨부 화면에 따라 실제 bda DB를 READ ONLY 트랜잭션으로 조회했다.
자격증명은 출력하지 않았고 변경 쿼리/migration을 실행하지 않았다.

- admin: SYSTEM_ADMIN, is_active=true, must_change_password=false.
- system_menus 7개: 모두 활성.
- admin의 메뉴별 VIEW/WRITE/DELETE: 7개 모두 0.
- 따라서 FoundationService의 역할+메뉴 VIEW+WRITE 검사와 PageAdvice writeMenus 구성에서 등록 버튼이 숨겨지는 것이 확인됨.
- 역할만 수동 등록한 상태는 bootstrapAdmin과 다르다. bootstrapAdmin은 역할과 메뉴 작업 권한을 함께 생성한다.
- 기존 DB에 쓰기 작업은 하지 않았다. 검토/실행 가능한 scripts/sql/repair_admin_menu_permissions.sql을 준비했다.
  대상은 활성 SYSTEM_ADMIN인 admin, 기본 관리 5개 메뉴의 14개 작업만이며 이미 있는 권한은 건드리지 않는다.
  감사이력 및 auth_epoch 갱신을 포함하고 AUDITOR/AI_ADMIN을 자동 부여하지 않는다.

## 2026-11-19 아이콘·버튼·공지 팝업 디자인 보완

- 글꼴 의존 문자 아이콘을 SVG fragment와 서버 whitelist(UiIcons)로 교체.
  기존 DB 문자 값은 변경 없이 메뉴 ID별 기본 SVG로 표시하고 아이콘 선택은 명명된 목록 제공.
- 수정/권한/삭제 액션의 크기·아이콘·간격·테두리 및 키보드 포커스 일관성 보완.
- 공지 팝업 본문과 하단 footer 분리. 오늘 숨김은 왼쪽, 상세/닫기는 오른쪽의 독립 영역.
  모바일은 체크박스/버튼 영역을 두 줄로 배치, 버튼 높이 44px, checkbox padding 및 여백 명시.
  닫기에 autofocus를 두고 포커스 가시성은 유지. dialog 접근성 제목 연결 추가.
- CSS 캐시 버전 ui3 반영. DB·권한·application-local.yaml 변경 없음.
- 아이콘/관리 액션 변경 후 기존 통합 시험 23개 PASS.
- 최종 bootJar PASS 및 브라우저 QA PASS: build/qa/smoke-1795062862342/.
  데스크톱/모바일 팝업 겹침·가로 넘침 없음, SVG 표시·수정 버튼 테두리/높이 검사,
  등록/수정/삭제/복원·오늘 숨김·서명 흐름 정상. 최종 PC/모바일 캡처 육안 검수 수행.
- 적용: 앱 종료 → Eclipse F5/Project Clean → 재실행 → 브라우저 Ctrl+F5.

## 2026-11-19 내 정보 수정 추가

- GET/POST /account/profile: 인증된 본인 계정의 성명·이메일만 변경.
- 아이디는 읽기 전용, 사용자 ID/역할/활성 여부 등 추가 요청값은 바인딩하지 않음.
- row_revision CAS 및 활성/강제 비밀번호 변경 상태 검사, 감사와 사용자 변경의 원자성 유지.
- 입력 오류/충돌 시 비민감 입력을 보존하고 최신 정보 다시 불러오기 제공.
  충돌한 revision은 그대로 유지해 재제출만으로 최신 값을 덮어쓰지 않음.
- 이름/이메일 변경은 auth_epoch·비밀번호·역할을 변경하지 않아 저장 후 계속 사용 가능.
  사이드바/대시보드 성명은 다음 렌더링에 즉시 반영.
- 좌측 내 정보 및 대시보드 수정 링크, 모바일 폼 추가. 기존 users 컬럼 사용으로 migration 없음.
- 자동 시험 26개 PASS: 본인 수정/타인 ID·권한 주입 차단/비밀번호 불변/입력 검증/CSRF/
  강제 변경 계정 차단/충돌/감사 실패 롤백 포함.
- 최종 브라우저 QA PASS: build/qa/smoke-1795063095379/, profile 저장 및 즉시 이름 반영,
  1440px/390px 캡처 육안 확인·모바일 가로 넘침 없음. 기존 팝업/관리/서명 흐름도 PASS.

## 2026-11-19 bda. 브랜드·왼쪽 메뉴 구성 개선

- 추천/적용: 보라색 문서 윤곽+분석 흐름 심볼과 소문자 bda. SVG 워드마크 구성.
  로그인/사이드바/상단 명칭/파비콘 일관화, 중복 BDA 워크스페이스 박스 제거.
- 워크스페이스(대시보드·공지사항)와 시스템 관리 구분. 메뉴 그룹은 원래 권한 데이터에서 필터링.
- 상단 버튼으로 사이드바 전체 숨김/펼침, 데스크톱 선호 localStorage 보존.
- 모바일 기본 닫힘/서랍형 메뉴, backdrop·닫기·Escape 지원. 닫힌 메뉴 inert/aria-hidden,
  토글 aria-expanded 갱신 및 모바일 Tab 순환/포커스 복귀, reduced-motion 지원.
- 내 정보/내 서명/비밀번호/로그아웃을 하단 사용자명 native details 계정 메뉴로 통합.
  숨겨진 상태는 상단 계정 버튼 또는 대시보드 계정 설정에서 동일 메뉴 열기.
- 공지사항 1개 진입점: 관리 VIEW 사용자는 전체 공지 및 작업 권한별 CRUD 화면,
  일반 사용자는 게시 중인 공지만 조회. 기존 /admin/notices URL 및 서비스 권한 검사 유지.
- DB/기존 메뉴 행/권한 값/application-local.yaml 변경 및 실제 DB 접속 없음.

검증: test bootJar PASS, 통합 시험 28개(중복 주 메뉴/계정 메뉴 그룹화, 관리/일반 공지 노출 범위 추가).
최종 브라우저 QA PASS: build/qa/smoke-1795064748849/, 캡처 15개.
메뉴 접기→새로고침 후 유지→펼치기, 계정 메뉴 진입/본인 정보 저장, 모바일 서랍/Escape,
공지·관리·서명 전체 흐름 확인. 뷰포트 전환 애니메이션 완료 후 모바일 가로 넘침 없음.
PC 로고/계정 팝오버/모바일 서랍 및 모바일 본문 캡처 육안 검수 완료.

## 2026-11-19 첨부 브랜드 이미지 적용

- 첨부 원본의 아이콘(문서/분석/톱니바퀴)과 bda. 워드마크를 로그인·사이드바 공통 브랜드로 사용.
- 원본 이미지는 static/branding/bda-reference.png에 그대로 보존하고 CSS viewport로 로고 영역을 표시.
- 국문: AI 기반 검체분석·분석방법 검증 문서 자동화
- 영문: Bioanalytical Document Automation & Intelligence
- 설명은 이미지 축소 대신 HTML 텍스트로 제공해 로그인/좁은 메뉴에서 독립적인 크기·줄바꿈 적용.
- 기존 짧은 설명/중복 문구 제거, 모바일 닫기 버튼과 브랜드 영역 간격 확보.
- 로그인에서 공개 로고 리소스 허용, 강제 비밀번호 변경 화면에서도 표시, 자산 요청은 접속이력 제외.
- DB/권한/로컬 비밀 설정 변경 없음. test bootJar PASS(기존 28개).
- 최종 브라우저 QA PASS: build/qa/smoke-1795069550364/, 캡처 16개.
  원본 이미지 decode 및 국/영문 설명 존재, PC/모바일 로그인 가로 넘침 없음,
  사이드바/계정 메뉴/공지/기존 관리·서명 흐름 확인. 로그인·모바일 메뉴 화면 육안 검수 완료.

## 2026-11-19 공지 상단 고정 동작 확인

- 기존 구현 확인: pinned 요청값(default false) → is_pinned 저장 → 고정 DESC/등록일 DESC 정렬.
- 의미: 목록 내 우선 정렬. 대시보드 공지 section 위치/게시 여부 또는 popup 여부와 독립.
- 실제 bda DB를 READ ONLY 트랜잭션으로 확인: 게시 중 1건, active=true, pinned=false,
  popup=true, 게시 기간 2026-11-19~2026-11-22. DB 값 변경 없이 조회만 수행.
- 현재 한 건이라 순서 차이가 없고, 활성/게시 기간 충족으로 대시보드 공지 목록에 계속 노출되는 것이 정상.
- UI 보완: 체크박스 ‘공지 목록 상단 고정’, 게시/팝업과의 차이 설명, 대시보드 고정 상태 배지.
- 새 회귀 시험: 오래된 고정/최근 일반 공지의 순서, 체크 해제 요청(파라미터 생략)의 false 저장,
  일반 순서 복귀·대시보드 노출 유지·재체크 정렬 복원 확인.
- test bootJar PASS: 통합 시험 29개, 실패 0. DB migration 없음.

## 2026-11-19 사용자 등록 이메일 및 역할 통합 (V3)

- 신규 등록 시 비밀번호 생략 지원. 계정/초대 트랜잭션 성공 후 이메일 발송, 최초 설정 전 로그인·재인증 차단.
- /activate 공개 GET/CSRF 보호 POST, 24시간/1회용 링크, SHA-256 해시만 DB 저장, 이메일·auth_epoch 고정.
- 발송 상태 및 1분 간격 관리자 재발송, 이전 링크 폐기. SMTP 장애 시 계정은 대기 상태로 유지. 자동 재시도는 없음.
- CRM 형식의 spring.mail SMTP/STARTTLS/환경변수 지원. BDA_MAIL_* 우선, CRM_MAIL_* 대체값. 기본 발송 비활성.
- V3 migration: AI_ADMIN → ADMIN 역할·메뉴 요구 역할 이관, USER 추가, 기존 비밀번호·기능 권한 유지.
- 신규 화면 USER 기본 선택, 선택 비밀번호 입력 배치 정리, 설정 대기 표시 및 재발송 화면 추가.
- test bootJar PASS: 통합 시험 32개, 실패 0. 모의 메일 발송으로 활성화/CSRF/재사용/만료/실패/재발송/권한/롤백/계정 변경 후 무효화 검증.
- 브라우저 QA PASS: build/qa/smoke-1795072228476/, 캡처 18개. 합성 H2 DB 및 제한된 runtime 계정 사용.
  빈 비밀번호 등록·USER 기본 선택·메일 미설정 상태/재발송 UI·기존 관리/서명/모바일 흐름 확인. 신규 등록/초대 상태 화면 육안 검수 완료.
- 실제 bda DB 변경 및 실제 SMTP 이메일 발송은 수행하지 않음. 적용 절차: docs/USER_INVITATION_MAIL.md.

## 2026-11-19 SYSTEM_ADMIN 자동 조회 및 ADMIN 이력 메뉴 접근

- SYSTEM_ADMIN은 계정 활성/최초 비밀번호 설정 완료 상태에서 모든 활성 메뉴를 명시적 VIEW 권한 없이 조회한다. 메뉴 요구 역할도 충족한 것으로 처리한다.
- WRITE/DELETE는 별도 명시적 권한이 필요하며, 미구현 작업은 capabilities 검사로 거부한다. 자동 조회만으로 사용자 등록/수정/삭제를 허용하지 않는다.
- ADMIN은 AUDITOR와 함께 감사이력·접속이력 메뉴의 역할 조건을 충족한다. 각 메뉴의 명시적 VIEW가 있어야 메뉴 표시 및 URL 접근이 가능하다.
- 메뉴 조회와 require 접근 검사에 공통 역할 조건을 적용했다. 일반 USER는 이력 VIEW만 부여받아도 역할 조건을 충족하지 못한다.
- 권한 관리 화면에서 SYSTEM_ADMIN 대상 VIEW는 자동 선택/변경 불가로 표시한다. 비조회 작업 저장 시 자동 VIEW를 인정한다.
- 최종 운영 SYSTEM_ADMIN의 users/permissions WRITE 2개 보호는 유지하고, 명시적 VIEW 2개는 더 이상 요구하지 않는다.
- 기존 DB의 메뉴 요구 역할·사용자 역할·기능 권한 데이터는 변경하지 않는다. 스키마 migration 불필요.
- 브라우저 QA PASS: build/qa/smoke-1795074870521/, 캡처 19개. 합성 H2에서 명시적 VIEW 제거 후 재로그인·이력 메뉴 표시·권한 화면 자동 VIEW 상태 확인 및 육안 검수 완료.
- 최종 통합·회귀 시험 PASS: 35개, 실패 0. SYS 무권한 조회/비조회 차단, ADMIN·AUDITOR 이력 조회, 일반 USER 및 권한 제거 후 차단, 최종 관리자 WRITE 보호 검증.

## 2026-11-19 로그인 비밀번호 초기화 및 회사 로고

- 로그인 화면에 비밀번호 초기화 링크 추가: 아이디 입력 후 활성 계정의 등록 이메일로 변경 링크 발송. 기존 SMTP/발송 활성화 설정 재사용.
- /password-reset 요청 및 /reset-password 비밀번호 설정 공개 경로, CSRF 보호 POST. 비회원·비활성·요청 제한은 동일한 안내로 응답.
- RESET 링크 30분/1회, 원문 토큰 미저장, 이메일/auth_epoch 고정, 기존 가입 초대(INVITATION,24시간)와 용도 구분. 새 발급 시 이전 링크 폐기.
- 요청 또는 메일 실패 시 기존 비밀번호 유지. 완료 시 새 비밀번호 해시 저장·잠금 해제·auth_epoch 증가로 기존 세션 무효화. 기존 비밀번호 재사용 금지.
- 요청 제한: 계정당 1분, IP당 15분 5회, IP 메모리 항목 최대 4096 및 만료 정리.
- V4__password_reset_purpose.sql 준비. 실제 bda DB에는 적용하지 않았으며 런타임 테이블 권한 추가는 불필요.
- 회사 제공 PNG 원본을 static/branding/invites-biocore.png로 복사하여 로그인/초기화/설정 화면 하단에 비율 유지 표시. application-local.yaml 수정 없음.
- 브라우저 QA PASS: build/qa/smoke-1795077522621/, 캡처 21개. SMTP 비활성 합성 H2에서 초기화 요청 및 PC/모바일 회사 로고 로딩·레이아웃을 검증하고 육안 확인.
- 설정·적용 안내: docs/USER_INVITATION_MAIL.md의 로그인 화면 비밀번호 초기화(V4) 절. 실제 이메일 발송 없음.
- 최종 통합·회귀 시험 PASS: 38개, 실패 0. 초기화 요청·메일·변경 완료/세션 무효화, CSRF, 만료·재발급·용도 혼용·이메일 변경 후 차단, SMTP 실패 시 비밀번호 유지, 요청 제한 및 로고 공개 접근 검증.

## 2026-11-19 계정 이메일 디자인 및 실제 로고

- 가입/비밀번호 초기화 메일을 공통 Thymeleaf 메일 템플릿으로 구성: 카드 배경·실제 상단 BDA 로고·인사말·사용자 ID·등록/요청일(KST)·보라색 버튼·하단 회사 로고·발신 전용 문구.
- 기존 웹 화면과 동일한 bda-reference.png 및 invites-biocore.png 원본을 CID 인라인으로 첨부. 외부 이미지 요청 및 HTML 내 스크립트/외부 CSS 없이 표와 인라인 스타일 사용.
- 메일 종류별 실제 링크와 유효기간 유지: 가입 /activate·24시간·설정하기, 초기화 /reset-password·30분·변경하기. 텍스트 대체 본문 및 복사용 링크 제공.
- 사용자 입력 HTML 이스케이프, 실제 원본 이미지 바이트 일치, MIME inline/CID 및 두 종류 링크를 검증.
- test bootJar PASS: 통합·회귀 39개, 실패 0. 실제 DB/SMTP/로컬 비밀 설정 변경 및 실제 이메일 발송 없음.
- 합성 미리보기: build/qa/email-design/registration.html 및 password-reset.html. 실제 토큰/개인정보 없이 독립 HTML 생성.
- Chromium PC(900px)/모바일(390px) 미리보기 4개 PASS. 이미지 디코딩·링크·가로 넘침 검사 및 가입 PC/초기화 모바일 화면 육안 확인 완료.
- 추가 DB migration 없음. 앱 재시작 후 발송/재발송하는 이메일부터 새 디자인 적용.

## 2026-11-19 비밀번호 초기화의 미등록 아이디 오류

- requestReset 결과를 구분하여 없는 아이디/형식에 맞지 않는 아이디에는 HTTP 400 및 초기화 화면의 오류 메시지 표시.
- 문구: ‘등록되지 않은 아이디입니다. 아이디를 확인해 주세요.’ 입력한 아이디를 유지한다.
- 미등록 요청에서는 토큰 생성·이메일 발송을 하지 않는다. 기존 CSRF 및 요청 횟수 제한 유지. 정상 계정/비활성 계정 처리 유지.
- DB 및 로컬 설정 변경 없음. BdaApplication 재시작 후 적용.
- test bootJar PASS: 통합·회귀 39개, 실패 0. 미등록 아이디 오류/입력값 유지/메일·토큰 미생성 및 정상 초기화·요청 제한 검증.

## 2026-11-20 CRM 기반 AI 서비스 및 모델 관리 구현

- CRM의 AI 관리 Controller/서비스/Provider 클라이언트/DTO/화면 계약을 참고하여 BDA의 /admin/ai-services 경로로 통일 구현. CRM DB 데이터·API Key 복사 없음.
- 서비스 설정(CAS), 환경변수 credential 참조 및 직접 키 AES-256-GCM 암호화, 공란 유지/명시적 삭제/교체 revision, 안전한 조회 DTO.
- OLLAMA/OPENAI/GEMINI/ANTHROPIC/OPENAI_COMPATIBLE 및 외부 호출 없는 MOCK Adapter. 공식 API 계약 확인 및 로컬 HTTP stub으로 인증·목록·생성 요청 검증.
- 서비스별 DB lease·제한된 실행 큐, 비동기 작업 상태/집계/API polling, 중복 실행 재사용, 설정 변경 STALE, 저장 중 새 설정 자동 동기화, 중단/만료 회수·재시도.
- 네트워크 호출 중 DB transaction/row lock 유지하지 않음. 전체/유효 목록만 원자 반영, 페이지 반복·빈 목록·부분 실패로 기존 모델 삭제/일괄 비활성화 금지.
- 모델 수동 등록·표시명·요금·활성·출력/JSON/Thinking·AI_TEST 기본 설정, 발견 모델 upsert 시 관리자 설정 보존, 미발견 UNAVAILABLE 유지.
- 모델 생성 테스트는 고정 문장만 전송, 비용 확인 및 외부 전송/유료·미확인 정책 적용. 응답 hash 및 성공/실패/STALE 이력 보관. 성공 후 서비스 활성화 가능.
- SYSTEM_ADMIN 자동 VIEW/별도 WRITE, ADMIN VIEW+WRITE 권한, CSRF 및 감사 이력. 새 AI 메뉴 및 기존 운영 SYSTEM_ADMIN WRITE 부여 migration 준비.
- V5__ai_service_management.sql: 서비스/모델/job/lease/생성 테스트/AI_TEST 정책 6개 테이블. H2 runtime grants 추가. 실제 bda DB migration 및 외부 Provider 호출은 수행하지 않음.
- AI SQL TIMESTAMP는 JDBC LocalDateTime으로 읽어 DB UTC 세션과 JVM Asia/Seoul 사이 시간대 변환으로 lease 비교가 어긋나지 않도록 처리. AI 통합 시험도 UTC DB 세션에서 실행.
- 최종 test bootJar PASS: 기존 39개 + AI 관리 8개 + Provider 프로토콜 2개 = 49개, 실패 0.
- 최종 브라우저 QA PASS: build/qa/smoke-1795150217336/, 캡처 24개. 별도 합성 H2·제한된 runtime DB 계정·MOCK만 사용.
  서비스 등록/자동 sync/모델 활성·수정/생성 테스트/서비스 활성, 기존 로그인·권한·공지·서명 흐름, PC/모바일 레이아웃 및 실제 UTC 시각 표시 검증. AI PC/모바일 화면 육안 검수 완료.
- 테스트 JAR는 QA 디렉토리로 복사해 concurrent rebuild에 의한 classpath 교체를 방지. 좁은 화면 표는 내부 가로 스크롤 적용.
- 사용자 적용·설정 안내: docs/AI_SERVICE_MANAGEMENT.md. application-local.yaml 및 기존 CRM 소스 수정 없음.

## 2026-11-20 AI 서비스 활성 선택 시 저장 차단 개선

- 사용자 첨부 오류는 암호화 master key와 별개인 ‘검증 전 활성화’ 검증에서 발생. 기존에는 최초 활성 요청/설정 변경/생성 테스트 미완료 시 전체 저장을 rollback했다.
- 검증 전 활성 요청도 유효한 서비스 설정을 비활성 상태로 저장하도록 변경. 설정 저장과 실제 활성화 조건을 분리하고 자동 동기화 선택 시 작업을 계속 시작한다.
- 화면에 저장 완료 및 비활성 저장 사유/다음 단계 안내 배너 추가. 연결·인증·활성 모델 생성 테스트 성공 후 명시적으로 다시 활성 저장해야 실제 enabled=true 적용.
- 설정/credential 변경 시 재검증, 외부 전송/비용 정책, 키 암호화·권한·CSRF 및 낙관적 잠금 유지. 감사 기록에 활성 요청과 실제 활성 결과 포함.
- 최초 등록 및 미검증 수정 저장, 입력값/credential 유지, 검증 후 활성, 활성 서비스 설정 변경 시 비활성 전환 검증.
- test bootJar PASS: 통합·회귀 50개, 실패 0. DB migration 및 application-local.yaml 변경 없음.
- 브라우저 QA PASS: build/qa/smoke-1795155132125/, 캡처 25개. MOCK 서비스 활성 체크 후 저장 안내·자동 동기화·모델 테스트·서비스 활성 및 기존 흐름 확인. 실제 Provider 호출 없음.

## 2026-11-24 문서 자동화 공통 기반 및 MVP 입력 단계

- 신규 v0.3 기준선과 SAP v0.4, 사용자가 제공한 실제 Word 4종을 검토했다. 기존 기능을 유지하며 MVP → MVR → BAP(SAP) → BAR 순서로 진행한다.
- 신규 메뉴: 과제·계획서 `/studies`, 기관 관리 `/admin/organizations`, 문서 템플릿 `/admin/document-templates`.
- 기관 등록/수정/비활성, 과제 식별·임상정보·일정·기관/담당자 선택, 선택 스냅샷, 과제 접근 제어 및 개정 충돌 검사.
- 비활성 기존 기관/담당자는 같은 과제의 같은 역할에서 보존 가능하며 UI에서 ‘기존 선택’으로 구분한다. 비활성 대상의 신규 지정은 차단한다.
- Study/Clinical Study/검체시험/용역 코드와 문서 Protocol No.를 분리했다. MVP 초안은 템플릿 ID·해시·문서 버전을 고정한다.
- 원본 DOCX 불변 객체 저장·해시 재검증·재다운로드, 구조/분할 run/중첩 표/헤더/푸터/Word 필드/치환 후보 조사, 허용 출처 경로 기반 매핑 후보 레지스트리.
- DTD/XXE/경로 이동/압축 팽창/실행 및 외부 내용 Word 필드 차단. 파일 경로 하이퍼링크 원본은 실행/접속 없이 격리 보관하며 작성에 사용하지 못한다.
- 초안 입력 스냅샷은 문서 개정별 불변 JSON·해시로 보존한다. 이전 스냅샷을 덮어쓰지 않으며 최대 UTF-8 60,000바이트를 검증한다.
- 실제 MariaDB `bda`에 V7 적용 완료. 원본 4종을 등록하고 재다운로드 바이트 일치를 검증했다. 모두 DRAFT, 승인 0건. MVR만 QUARANTINED(외부 파일 경로 링크 2개), 나머지 3종은 구조 검사 CLEARED.
- 읽기 전용 확인: 기존 AI 서비스 9개, 모델 51개, 사용자 2개 유지. 운영 admin의 신규 메뉴 WRITE 3개 확인. application-local.yaml 및 외부 원본 Word 수정 없음.
- 전체 자동 시험 70개 PASS: 기존 기반 39 + AI 관리 10 + Provider 2 + CRM 가져오기 5 + 문서 기반 14. 기존 권한 시험은 신규 메뉴 수 11개를 포함하도록 확장했다.
- `test bootJar syncEclipseOutput` PASS. Eclipse 실행 클래스/리소스 반영. 실제 화면 확인은 사용자가 직접 수행하므로 브라우저 QA/서비스 재시작은 수행하지 않았다.
- 아직 G2a Word 출력·목차/페이지 비교 또는 G2b 계산/업무 승인을 통과한 상태가 아니다. 다음 개발은 MVP Word 작업 사본의 영역별 매핑·DRAFT 미리보기이며 MVR/BAP/BAR 작성은 후속 순서로 연결한다.
- 상세 검토·개발 계획: `docs/DOCUMENT_DEVELOPMENT_PLAN.md`. 검토 원문은 `docs/reference/`에 보존했다.

## 2026-11-24 v0.7 문서 자동화 관리 및 목차·블록 단계

- 사용자 요구대로 문서 템플릿·문서 매핑·기관 관리를 ‘문서 자동화 관리’ 대메뉴에 분리했다. 새 메뉴 `/admin/document-mappings` 및 기존 권한 체계 유지.
- 표지 설정이 첫 항목이며 BODY/HEADER/FOOTER는 별도 scope다. 문서 유형·템플릿 버전마다 독립 트리를 저장한다. 첨부자료 유무/11절/12절을 공통 강제하지 않는다.
- 실제 OOXML outlineLvl/상속 스타일/번호 목록을 조사해 의미 키 기반 절·블록 후보를 생성한다. `_Toc` 자동 북마크·표 순서·페이지 번호는 영구 키로 사용하지 않는다.
- 실제 bda MariaDB V8 적용 완료. MVP 45개(BODY 42 + 3 scopes), SAP 40개(BODY 37 + 3 scopes) 후보를 등록했다. 두 유형의 최상위 BODY 절은 각각 12개이며 각자의 실제 제목을 유지한다.
- SAP의 초기 중복 번호는 하위 목록 선행 시 추출기의 암묵적 상위 카운터 초기화 누락으로 확인하여 보완했다. 원본은 변경하지 않고 row_revision=0/PROPOSED인 자동 번호 후보만 감사와 함께 교정한다. 사용자 수정·확정 항목은 건드리지 않으며 일반 번호 충돌 검증은 유지한다.
- 한 필드의 권위 원천을 여러 절·블록·표지·헤더/푸터에서 재사용한다. 실제 값의 블록별 복제 없이 직접·파생 사용처를 표시하고 이동한다.
- 입력 3상태, 필수/NA 정책, Decimal·UNIT 차원·단위 승인 상태 검증. 반복 농도/조제·공식 계산은 별도 G2b 범위다.
- 원천/UNIT/매핑 변경은 영향받는 DRAFT 절만 재확인 처리하고 초안 개정을 올려 오래된 화면의 확정·수정을 거부한다. 승인 버전의 과거 상태/스냅샷은 보호한다.
- 기존 ba_audit_events에 추가 변경 상세·해시·권한·request ID와 다중 영향 관계를 연결했다. 감사 실패 시 값·개정·영향 상태를 함께 롤백한다.
- 입력 스냅샷 v2와 불변 매핑/필드/단위 정의 객체를 연결하고 JSON 반출을 제공한다. 기존 v1 입력 스냅샷 다운로드는 유지한다.
- 실제 사전 인벤토리: 테이블 45개, 소스 100개, 원본 4종. 사후 검증: 기존 테이블 건수 감소 0, 원본 해시 불일치 0, FK 87개 관계 고아 행 0. 기존 AI 서비스 9개·모델 51개·사용자 2개 유지.
- 전체 회귀 86개 PASS. 최종 문서 모듈 18개 PASS 및 서버 렌더 확인. bootJar / syncEclipseOutput 완료. application-local.yaml 수정·GUI 점검·서비스 재시작 없음.
- 공식 게이트 승인·전체 백업 복구 리허설·레거시 삭제/비활성화는 수행하지 않았다. Word 페이지 렌더/최종 생성·전자서명·CSV 운영 승인은 후속 단계다.
- 적용 내역: `docs/DOCUMENT_AUTOMATION_V07.md`. 실제 인벤토리·보존/롤백 계획: `docs/v07-inventory/`.


- 번호 추출 보완 후 미수정 자동 후보만 SAP 15건 교정(MVP 0건). 원본·의미 키·관계 보존 및 감사 기록 완료. 수정/확정된 후보는 교정하지 않는다.

### 2026-11-24 문서 자동화 입력 편의·한글화·사용 매뉴얼

- 목차·문단·표·사용처 선택과 저장을 부분 갱신으로 변경. 목차 검색/접기/스크롤, 페이지 위치, 같은 선택의 입력 영역/펼침 상태 유지. 저장 후 블록 선택을 유지하는 리다이렉트 보완.
- 영역별 스크롤·간결한 양식 선택·문단 선택 상자·좁은 화면 입력/원문 전환을 적용. 미저장 이동 확인, 오류 시 입력 유지, 다른 미저장 항목 보존/최신 값 충돌 차단, 처리 중 중복 요청 및 입력 차단 추가.
- 상태·정보 출처·입력 형식·위치 방식·과제 식별정보 한글 표시. 다중 행 문자 입력, 날짜 입력, 상태에 따른 값/해당 없음 사유 입력 표시.
- `/help/documents` 로그인 접근 매뉴얼 추가. 기관 관리 → 문서 템플릿 → 문서 매핑 → 과제·계획서 → 목차별 입력 → 입력 기준 보존의 화면 절차/완료 기준/권한/문제 해결 설명. 각 화면 상단 연결.
- 전체 Java 테스트 90개 PASS(문서 자동화 20개 포함), Node 테스트 3개 PASS. `bootJar / syncEclipseOutput` PASS, Eclipse 리소스 차이 0. 결과 `build/qa/document-ux-regression.json`, 빌드 로그 `build/qa/document-ux-build.log`.
- 실제 DB·Flyway 파일·로컬 설정 유지. 운영 서비스 재시작과 GUI 확인은 사용자 담당.

### 2026-11-25 기관 유형 코드 / 최초 매핑 저장 / 목차별 Audit Trail

- V9: 기관 유형 S(의뢰사)/B(분석기관), 정확히 3자리 숫자 번호로 서버에서 S001/B001 구성. 유형·번호 조합 유일성/코드 정합성 제약, 중복 409, 등록 후 코드·유형·번호 변경 차단. 기존 기관은 유형 미분류로 보존하고 일반 정보 수정 가능.
- 최초 매핑 저장은 양식·표지/목차별 사용자 설정/항목 연결/출력 위치 이력으로 판단. 기본 자동 링크·목차 조사·번호 교정 제외. template 잠금 안에서 최초 사유 `신규저장` 자동 기록, 이후 변경 사유 필수. 최초 기록 식별자를 변경 JSON에 남겨 같은 초의 이력도 등록 요약을 구분.
- 매핑 화면 Audit Trail 버튼과 읽기 전용 dialog 추가. 양식/목차 소속·VIEW 권한 검증, 해당 템플릿의 직접 변경과 원본 목차 일괄 등록만 KST/20건 페이지 조회. 과제·문서 입력 이력과 변경 전후 JSON은 조회하지 않음. 현재 사용자명과 당시 ID를 함께 표시하며 기록이 없는 과거 이력은 생성하지 않음.
- 최초 저장 후 사유 입력란이 나타나도 다른 폼의 미저장 매핑 값을 잘못된 충돌로 판단하지 않도록 보완. 팝업은 편집 영역 밖에서 열려 입력·스크롤 유지.
- 전체 문서 자동화 Audit Trail 통합 조회(1c)와 변경 대비표(1d)는 단계별 개발 계획에 명시. 화면별 사용 매뉴얼도 갱신.
- 자동 검증: 전체 Java 회귀 97개, Node 6개 PASS. bootJar/syncEclipseOutput 완료, Eclipse 리소스 차이 0건. `build/qa/organization-audit-regression.json`, `build/qa/organization-audit-build.log`에 결과 보존.
- 실제 bda V8→V9 적용: 기존 테이블 57개 건수 감소 0, 원본 4종 해시 보존, 기존 기관 1건 정보·코드 보존. 근거 `docs/v09-validation.txt`. application-local.yaml 및 운영 서비스는 변경/재시작하지 않음. 실제 화면 정상 동작 확인은 사용자 담당.

### 2026-11-25 신규 등록 사유 공통화 / 기관 삭제

- 사용자·코드·공지·메뉴·AI 서비스/모델·기관·과제·계획서·원본/매핑 후보·입력 기준 기록·최초 서명 등 신규 등록의 사유 입력란을 숨기고 서버에서 `신규저장`으로 기록. 수정에는 사유 필수. 문서 항목 최초 입력도 적용하며 기존 값 수정/삭제 후 재입력은 이전 저장 이력을 기준으로 판단.
- 공통 Thymeleaf 사유 fragment 및 FoundationService.registrationReason을 사용. 생성 여부는 각 서비스의 실제 생성/기존 객체 검사와 연동하며 클라이언트 기본값만 신뢰하지 않음. 권한 변경·삭제·입력 검토·서명 철회와 같은 별도 작업의 사유는 유지.
- 기관 목록에 DELETE 권한 기반 삭제 폼 추가. CSRF·삭제 사유·행 잠금·개정 CAS 및 현재 과제/보존 스냅샷 참조 검사. 미사용 기관만 물리 삭제하고 코드/명칭/대상 ID를 감사에 보존. 감사 INSERT 실패 시 삭제 롤백. 참조 기관은 비활성화로 관리.
- V10: 기존 활성 SYSTEM_ADMIN + 기관 WRITE 보유자 중 DELETE 미보유자에게만 권한 추가. 권한 추가 감사와 row_revision/auth_epoch 증가로 이전 권한 화면·세션 무효화. 신규 bootstrap도 기관 DELETE 포함. 다른 계정은 권한 관리에서 명시적으로 부여.
- 전체 Java 104개 및 Node 6개 PASS. bootJar/syncEclipseOutput 완료, Eclipse 리소스 차이 0. 결과 `build/qa/create-reason-delete-regression.json`, 로그 `build/qa/create-reason-delete-build.log`.
- 실제 bda V9→V10 적용. 기존 57개 테이블 건수 감소 없음, 기관 2건과 원본 4종 해시 보존. `docs/v10-validation.txt`에 기록. 기관 데이터는 자동 삭제하지 않았으며 application-local.yaml·서비스 실행 상태를 수정하지 않음. 화면 확인·재시작은 사용자 담당.

### 2026-11-25 제공 자료 기반 MVP 문서 매핑 (V11)

- 사용자 제공 양식·완성 예시 Word·XLS·QUANT/LCMS/시약 COA PDF·표준물질 사용기록 이미지로 실제 MVP 양식 버전의 매핑을 등록했다. 중복 이미지 1개를 합쳐 서로 다른 자료 8개를 해시와 원본 객체로 보존했다.
- 항목 정의 110개 중 94개 신규, 출력 위치 166개와 목차·블록 연결 157개 신규. 위치에 사용한 항목은 109개이며 표준물질 관리번호는 제조번호와 혼동하지 않도록 근거 항목으로만 보존한다.
- V11의 자료/등록 단위/근거 3개 테이블에 308개 근거와 45개 영역 조사 범위, 충돌·검토 쟁점 12개를 저장했다. 기본 상태는 PROPOSED이며 값·서명·승인을 자동 적용하지 않는다.
- 기존 기관/담당자/과제/문서의 권위 원천은 재사용한다. 원본 Word 4종·기존 입력값·승인 문서·과거 입력 기준 기록을 보존하며 영향받는 초안만 재확인 처리한다. 동일 프로파일/명세 재실행은 중복 생성하지 않는다.
- 실제 DB 등록 단위 `924a100e-50d5-4499-9f24-a362e5baff48`. 적용 내역과 검토 쟁점은 `docs/MVP_REFERENCE_MAPPING_20261125.md`, 재현 명세는 `docs/mappings/MVP_023_05_REFERENCE_20261125.json`, 읽기 전용 SQL은 `docs/sql/MVP_REFERENCE_MAPPING_CHECKS.sql`에 보존했다.

### 2026-11-25 USER의 문서 자동화 메뉴 접근 보완 (V12)

- 원인: yohan.baek은 USER 역할이며 기관·템플릿·매핑의 명시적 VIEW가 저장되어 있었지만 세 메뉴의 ADMIN 역할 조건과 함께 검사되어 사이드바/엔드포인트 접근이 모두 차단되었다.
- V12로 이 세 메뉴의 요구 역할만 AUTHENTICATED로 변경하고 감사 기록/메뉴 개정을 추가했다. 사용자 역할과 부여된 작업 권한은 변경하지 않는다. VIEW와 작업별 권한 검증, 시스템 관리 메뉴와 감사이력/접속이력 역할 제한은 유지한다.
- 실제 bda V11→V12 적용 완료. 기존 60개 테이블 건수 감소 없음, 당시 기관 1건과 원본 4종 해시 보존. 읽기 전용 FoundationService 조회 결과 notices/organizations/document-templates/document-mappings가 반환되며 기관 WRITE/DELETE 허용, 템플릿 WRITE 거부를 확인했다. studies는 VIEW 미부여로 계속 숨겨진다.
- 전체 Java 회귀 106개 PASS, `test bootJar syncEclipseOutput` 성공. Eclipse 리소스 차이 0. 실제 DB 조회용 SQL 6개 실행 완료. 근거: `docs/v12-validation.txt`, `build/qa/mapping-menu-regression.json`, `build/qa/mapping-menu-readback.log`, `build/qa/delegated-menu-build.log`.
- application-local.yaml 변경 없음. 운영 서비스 재시작과 GUI 정상 동작 확인은 사용자 담당이다.

### 2026-11-25 문서 매핑 항목 출처·내용 구분·연결 현황·위치 미리보기 (V13)

- 항목 선택을 입력 화면 > 구역 > 항목 경로로 표시하고 출처별 묶음·검색·선택 설명을 추가했다. 과제 식별정보/기관·과제 담당자/분석 일정/기관 기본정보/문서 기본정보/양식 정보를 구분하며 동일 경로의 중복 명칭에는 항목 코드를 덧붙인다. 기관·담당자는 선택 시점의 보존 정보임을 표시한다.
- 왼쪽 매핑 목차의 ‘검토 전’을 연결된 원문 블록/전체 원문 블록으로 바꿨다. 같은 블록의 여러 연결은 한 곳으로 세며 자신의 블록과 모든 하위 목차를 합산한다. 원문 위치 없는 공통 관리 그룹은 제외한다. 고정 수·구분 미확인 수·위치 미지정 필터를 추가하고 문서 입력 모드의 기존 입력 상태는 유지한다.
- V13은 블록별 내용 구분(미확인/고정/직접 입력/선택·원천 연결/혼합)과 코드 테이블을 추가한다. 전체 문단·표 점검 팝업에서 분류·연결·정보 출처·출력 위치를 검색하고 해당 위치로 이동한다. 고정/선택/입력 분류는 자동 추측하지 않는다.
- 내용 구분 최초 저장은 신규저장, 이후 수정은 사유 필수. WRITE·CSRF·템플릿/블록 소속·초안/검사 상태·개정 CAS를 검사하고 목차 Audit Trail에 기록한다. 연결된 항목/위치가 있는 블록의 고정 지정과 고정 블록의 새 항목 연결을 차단한다. 초안 재확인·감사 실패 롤백·과거 스냅샷 보존을 검증했다.
- 출력 위치는 선택한 원문 문단·표를 기본으로 지정한다. 표 셀 클릭/행·셀 번호·원문에서 한 번만 나오는 문구로 후보를 저장하며 원본 해시를 고정한다. 원문 미리보기에 연결 항목을 표시하고 셀·문구와 반복 표의 제목 행 이후 영역을 강조한다. 기존 자료 매핑의 대소문자 검색 규칙은 유지하고 실제 원문 문자열로 강조한다.
- Word 콘텐츠 컨트롤 태그/책갈피 이름 지정은 고급 방식으로 분리했다. 이름의 Word 등록 절차·길이·유일성·_Toc 금지·실제 사본의 존재/범위 검증 필요를 설명한다. 원문 위치 미리보기는 실제 Word 페이지 배치·최종 값 치환 또는 반복 행 생성 완료를 의미하지 않는다.
- 실제 bda V12→V13 적용 완료. 기존 60개 테이블 건수 감소 없음, 원본 4종·기존 기관 1건 보존. 기존 과제 입력값·권한·서명·매핑을 변경하지 않았다. MVP 원문 블록 252개 중 연결 80개, 내용 구분은 모두 미확인. 서명 3/3, 개요 5/6(하위 포함), 목차 0/0. 원래 자료 기반 위치 후보 166/166 미리보기 일치 확인.
- 전체 Java 111개 회귀 PASS 후 반복 표/대소문자 보완에 대한 최종 문서 모듈 30개 PASS(고유 검증 113종), Node 8개 PASS. bootJar/syncEclipseOutput 성공, Eclipse 리소스 차이 0. 근거: `build/qa/mapping-workspace-final-verification.json`, `build/qa/mapping-workspace-readback.log`, `docs/v13-validation.txt`.
- 화면 매뉴얼 `/help/documents` 및 `docs/MAPPING_WORKSPACE_GUIDE.md`를 갱신했다. application-local.yaml 수정·서비스 재시작·GUI 확인은 수행하지 않았다. 사용자가 BdaApplication 재시작과 화면 확인을 진행한다.

### 2026-11-25 분석 조건 추가안 v0.2 / UNIT 과제 코드 이전 (V14–V15)

- 현행 W00 읽기 전용 조사: 테이블 61개·소스 118개·원본 4종. 기존 UNIT는 system_codes 3건과 bda_unit 3건에 1:1로 연결되어 있고 이전 분석 조건/과제 코드 테이블은 없었다. 조사 시점 인벤토리를 `docs/analysis-conditions/w00/`에 보존했다.
- 사용자 직접 지시가 첨부안 §1.2보다 우선하므로 공통코드 UNIT를 과제 코드의 UNIT 그룹으로 이전했다. 실제 system_codes UNIT 3건 삭제 완료(잔여 0). 기존 단위 코드·차원·기준 계수·활성/승인 상태 3건은 보존하고 bda_unit을 새 item revision에 연결했다. 이전 원문·SHA·ID 대응은 bda_analysis_unit_migration 및 감사에 보존했다.
- 문서 자동화 관리 → 분석 조건 코드 관리 메뉴 추가. UNIT 등록/수정은 이 화면으로 이동하며 새 revision INSERT, 사유·CAS·권한·감사 롤백·DRAFT 영향 처리를 검증했다. 공통코드 UNIT 재생성은 차단한다. 기존 코드 작업 권한을 대응 이전하고 auth_epoch를 갱신했다. 새 정의 기준 보존을 위해 DRAFT 개정/재확인만 갱신하며 승인·동결 버전과 기존 payload는 유지한다.
- 종·생체 매질·항응고제·전처리법 4개 시험 그룹과 12개 DRAFT revision 등록. 기존 과제에서 별도 `/analysis-workbench/studies/{id}` 시험 선택·3상태·불변 선택 문구/개정·동시성·이력 JSON 기능 제공. 시험 선택을 실제 문서 값이나 공식 입력 스냅샷으로 자동 적용하지 않는다. 실제 과제 시험 기록은 자동 생성 0건.
- 원본 주석 44개를 전수 분류 제안으로 저장했다. 편집 6·코드 후보 17·업무 설명 6·조건 후보 15, 미분류/범위 경고 0, 업무 승인 0. 원본 XML·추출 근거·해시 보존 및 조회/인쇄 화면 추가.
- 필드·Word 위치 사용처 VIEW 재사용. 대표 블록 4/4 위치 확인 및 시험 데이터 증적 JSON, 기존 매핑 166건 보존. 실제 Word 작업 사본 앵커 작성/렌더, 코드·조건 승인·공식 할당·단일 DSL·계산 검증은 후속 게이트다. 전체 G2a-1 통과 또는 CSV 완료로 표시하지 않는다.
- 전체 Java 123개, Node 8개 PASS. Eclipse 산출물 반영 완료. 실제 V14/V15 적용에서 기존 원본 4종, 보존 객체/스냅샷/payload 16개, UNIT 매개변수 보존을 대조했고 허가된 system_codes 3건 외 테이블 건수 감소 없음. application-local.yaml과 서비스 실행 상태는 유지했다.
- 검토·단계별 계획: `docs/analysis-conditions/DEVELOPMENT_RECONCILIATION.md`. 사용 안내/SQL: 같은 폴더의 USER_GUIDE.md/VERIFY.sql. 근거: v14-v15-validation.txt 및 `build/analysis/conditions/`.


### 2026-11-26 코드 검토·승인 / 과제·초안 명시적 적용 (V16)

- 코드 그룹·불변 내용 개정의 등록/수정, 검토 요청·승인·반려·사용 종료, 내용 및 승인 이력을 추가했다. 상태는 별도 review head에 보관하고 내용 행은 수정하지 않는다.
- 사용자 추가 지시에 따라 SYSTEM_ADMIN은 별도 메뉴 권한 없이 모든 구현된 작업을 수행하며 본인 등록·검토 요청 건도 승인한다. 권한 화면·버튼·공통 서버 검사를 일치시키고 검토 이력에 SYSTEM_ADMIN 정책을 남긴다. 일반 ADMIN의 다른 사람 승인 규칙과 최종 운영 시스템 관리자 보호는 유지한다.
- 공식 PROJECT/SINGLE 선택을 새 불변 할당 세트에 저장한다. 승인 상태·개정 소유·유효기간·검토 해시·3상태/해당 없음 사유·동시 저장을 검사한다. 과제 선택과 초안 원천 전환은 각각 명시적 동작이며 기존 시험 기록/수동 필드는 자동 전환하지 않는다. 해제 시 보관한 수동 입력을 다시 사용한다.
- 실제 MariaDB V16 적용: 기존 72개 테이블의 2,916개 행을 이전 열 기준으로 대조해 보존했다. 원본 4종, 보존 객체/스냅샷/payload 해시 19개, UNIT 매개변수 3건 보존. 내용 15개는 DRAFT 검토 head로 보완했고 자동 승인·할당·문서 연결은 0건이다. 역할/개별 권한 행은 변경하지 않았다.
- 전체 Java 137개, Node 8개 PASS. 한글 원천 경로·고정 항목 표시 보완 후 해당 승인/문서 연결 14개 재검증 PASS. bootJar/syncEclipseOutput 성공, Eclipse 167개 class/resource 해시 차이 0. 실제 DB 읽기 전용으로 관리자 지원 작업 30개와 코드 5그룹·주석 44건을 확인했다.
- 근거: `docs/analysis-conditions/v16-validation.txt`, `build/analysis/conditions/v16-final-verification.json`, `v16-full-results/`, `v16-full-build.log`, `v16-final-workflow-build.log`, `v16-readback.log`. application-local.yaml 변경·서비스 재시작·브라우저 조작은 수행하지 않았다.
- 사용 절차/남은 단계: `docs/analysis-conditions/V16_REVIEW_AND_ASSIGNMENT.md`. 실제 Word 작업 사본·앵커/치환/반복표/렌더, 동의어·그룹 새 버전·다중 선택·조건 DSL, 전체 Audit Trail/변경 대비표·문서 서명/발행은 후속 단계다.

### 2026-11-26 MVP Word 검증 사본 (V17)

- 저장된 과제 시험 입력에 기반한 별도 DOCX 검증 사본과 책갈피 4곳을 추가했다. 표지 종/매질·요약표 항응고제·별도 검증 반복표·명시적 절 모의 포함/생략을 처리한다. run 분할 치환, XML 문자·원본/입력 해시·주석/책갈피 경계·반복 행 한도를 검사한다.
- bda_analysis_word_copy에 불변 보존 객체·생성 근거·SHA·시험/템플릿/엔진/구조 버전·감사 연결을 기록한다. 생성은 과제 WRITE, 다운로드는 과제 VIEW 및 소속을 검사하며 CSRF·동시 중복·감사 롤백을 적용한다. SYSTEM_ADMIN 정책은 유지한다.
- 전체 Java 142개·Node 8개 PASS. 원본 Word를 기반으로 포함/미지정 35쪽, 생략 34쪽의 내부 QA PDF/PNG를 확인했다. 기본 렌더러의 LibreOffice 부재를 진단하고 설치된 Word의 숨김 별도 인스턴스로 읽기 전용 변환했다. 앱의 Word/Office 의존 기능을 추가한 것은 아니다.
- 실제 V16→V17 적용: 기존 76개 테이블·3,130개 행·원본 4종·보존 객체/스냅샷/payload 해시 19개·UNIT 매개변수 3건 보존. 실제 과제·시험·검증 사본을 자동 생성하지 않았다. application-local.yaml 및 앱 실행 상태는 유지했다.
- 전체 문서 매핑·실제 조제표·계산/조건 엔진·목차/번호/교차참조 갱신·업무 승인·최종 발행은 후속 범위다. 남은 단계/사용 절차는 docs/analysis-conditions/REMAINING_DEVELOPMENT_STAGES.md, 실제 DB 증적은 v17-validation.txt를 참고한다.

### 2026-11-30 v0.10 즉시 사용 코드와 입력 기준 Word 초안 (V18~V20)

- 사용자 확정에 따라 코드 등록 즉시 ACTIVE로 바꾸고 코드 승인 동작을 제거했다. 기존 검토/승인 이력은 보존한다. 사용 중 삭제 보호, 논리 삭제/키 재사용 금지, DB 내용 개정 UPDATE/DELETE 차단, 삭제 거부 감사, 영향 과제 확인 및 새 개정의 명시적 수용을 추가했다. UNIT 과제 코드 관리와 문서 자동화 관리 메뉴, SYSTEM_ADMIN의 자동 작업 권한은 유지한다.
- 불변 입력·매핑 스냅샷에서 MVP 표지~기기까지 스칼라 Word 초안과 누락/충돌/미치환 점검표를 생성한다. 7장 이후 본문은 보존하고 공통 머리글/바닥글은 전체 페이지에 적용한다. 미검증 반복/조건/계산/목차 갱신은 실행하지 않으며 모든 출력은 TEST_ONLY 부분 미리보기다.
- 첨부 `_byh`는 기존 원본과 별개인 템플릿 버전 2 DRAFT로 등록했다. 목차 후보 45개, 본문 표 26개(중첩 포함 30), 1차 업무 표 9개, 주석 21/44건 분류안, 표식 113/118건 조사를 제공한다. 실제 렌더에서 목차의 ‘6. 기기’와 본문의 ‘5. 기기’ 불일치를 확인하고 의미 키로 범위를 고정했다.
- 실제 DB V17→V20 적용: 기존 77개 테이블 3,185행 대조, 기존 원본 4종·보존 해시 20개·UNIT 메타데이터 3건 유지. DRAFT 문서 2건의 기준 개정/재확인만 갱신했다. 새 과제/코드 승인/공식 할당/출력 이력의 자동 생성은 없다.
- 전체 Java 161개와 Node 8개 PASS. 최종 보완 관련 검사 9개 PASS, MariaDB 직접 SQL 보호 7개 PASS/시험 행 전부 롤백, 실제 조회 모델 PASS, Eclipse 산출물 195개 해시 일치. 합성 값 Word 사본과 새 원본은 36쪽이며 원본 표 30개 보존 및 페이지 이미지 비교를 확인했다.
- 현재 사용/다음 단계와 검증 한계는 [v0.10 통합 적용 안내](phase1/V010_IMPLEMENTATION.md)에 기록했다. 정규화·컴파일·조건·물질 Lot/시약 반복/기기 입력·9개 표 전체 사례 비교는 다음 G2a-1b/1c 범위다. 전체 Audit Trail/변경 대비표·문서 승인/서명·최종 발행은 후속 단계다. application-local.yaml과 앱 실행 상태는 유지했으며 실제 화면 확인은 사용자가 진행한다.

### 2026-11-30 분석 조건 코드 목록 및 개별 처리 화면

- 긴 인라인 등록·수정 폼을 코드·단위 목록과 그룹 관리 목록으로 교체했다. 그룹·검색어·상태 필터, 서버 조회 25건 페이징, 행별 수정·사용 중지/재개·삭제·사용처/이력 버튼을 제공한다. UNIT의 별도 중복 영역은 표시하지 않는다.
- 추가·수정은 선택한 항목의 전용 화면, 삭제·상태 변경은 대상·사유 확인 화면으로 처리한다. 최초 사유 숨김/신규저장, 수정·상태 변경 사유 필수, 사용 중 삭제 제한·새 개정·권한·감사를 유지한다. 저장·취소 후 보던 검색 조건과 페이지로 돌아가며 검색어의 `+`, `%`, `&`도 보존한다.
- 목록은 전체 개정 이력과 편집 폼을 미리 조회하지 않는다. 사용 건수는 집계로 조회하고, 개정·사용처 및 그룹의 문서 매핑 사용처는 선택한 항목을 25건씩 조회한다. 그룹 삭제 사용 판정도 개별 항목 순회에서 직접 참조 존재 조회로 변경했다.
- 전체 Java 165개 PASS, 최종 사용처/편집/삭제 확인 관련 검사 3개 PASS. 실제 MariaDB 읽기 전용 조회 8개 PASS, JAR 빌드·Eclipse class/resource 202개 해시 일치. DB 스키마·데이터 변환, application-local.yaml 수정, BdaApplication 재시작 또는 실제 화면 조작은 수행하지 않았다.
- [목록 사용 안내](phase1/CODE_LIST_USER_GUIDE.md), [검증 증적](phase1/code-list-verification.json), [MariaDB 조회 증적](phase1/code-list-read-validation.txt)을 참고한다.

### 2026-12-03 v0.21 기반 1단계: 안정 Field ID·카탈로그 개정 (V37)

- 기존 필드 185개의 문자열 참조를 유지하면서 불변 ID/최초 배정 키를 추가했다. 검토용 Word의 기존 항목 54개에는 같은 ID를 사용하고, 미등록 후보 17개는 생성하지 않았다.
- 필드 사전 개정/항목 및 영구 별칭 소유권을 DB에 저장한다. 공유 물리 경로의 모호성, 별칭 중지 후 다른 항목으로 재할당, ID/카탈로그 기록의 수정·삭제를 차단했다. 새 Word 연결과 매핑 스냅샷은 ID·카탈로그 개정·항목 해시를 고정한다.
- 실제 MariaDB V37 적용과 백업/롤백 검사를 완료했다. 기존 134개 테이블 3,467행의 구 컬럼 해시·원본 Word 5개·UNIT/기관·설정 값을 보존했다. 변경 없는 실제 DB 카탈로그 동결은 같은 개정·해시를 재사용한다.
- Java 347건 검증(전체 346건 통과 후 새 시험 자료 1건 수정·재검사 통과), JS 22건 통과. JAR/Eclipse/main 산출물 339개 해시 일치. application-local.yaml, 포트 8180 유지; BdaApplication 재시작·실제 UI 확인 없음.
- [적용 범위와 다음 단계](D:/WORKSPACE/bda/docs/v021-foundation/README.md), [검증 증적](D:/WORKSPACE/bda/docs/v021-foundation/verification.json)을 참고한다. 복합 문안 AST·필드별 감사·공식 Word 컴파일/승인은 후속 범위다.

### 2026-12-03 사용자 인사 코드 및 선택 입력 (V38)

- 부서 USER_DEPARTMENT(분석사업실 1개), 직책 USER_POSITION(팀원·팀장·본부장·대표이사 4개), 직급 USER_GRADE(사원~사장 11개)를 등록하고 사용자 등록·수정 화면을 선택 입력으로 보완했다.
- 부서는 기존 users에 코드 FK를 추가하고 기존 부서명·직책/직급 배정을 보존했다. 유일한 기존 명칭과 일치하는 부서만 연결하며 미연결 기존 부서는 명시적으로 유지할 수 있다. 비활성 코드는 기존 배정 유지에만 허용한다.
- 사용자 목록과 과제 담당자 조회에 현재 부서 코드 명칭을 반영한다. 시스템 역할/메뉴 권한과 과거 문서·감사 스냅샷은 유지한다.
- 실제 bda DB V38 적용: 코드 16개 추가, 기존 사용자 부서 연결 1건, 구 컬럼 3,844행·원본 Word 5개 보존. Java 전체 359건 PASS, 실행 JAR/Eclipse/main 파일 342개 일치. 설정·포트 8180 유지, 앱 재시작·실제 화면 확인·메일 발송 없음.
- [사용 방법과 적용 범위](D:/WORKSPACE/bda/docs/user-employment-codes/README.md), [검증 증적](D:/WORKSPACE/bda/docs/user-employment-codes/verification.json)을 참고한다.

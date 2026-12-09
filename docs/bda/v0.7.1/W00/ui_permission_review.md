# W00 UI·권한 검토

2026-12-08. **소스 정적 검토이며 실행 확인은 NOT_RUN**. 실제 사용자 권한·메뉴 행은 DB 미접속으로 UNVERIFIABLE이다. 원본 사용자 값·접속 문자열을 수록하지 않았다.

## 기존 운영 화면

로그인/초대/비밀번호·내정보·서명 자산, 사용자·메뉴·코드·공지·감사/접속이력, AI 서비스는 보존 대상이다. 독립 BDA 경계와 기존 인증·CSRF를 재사용한다. 이번 조사에서 UI 정상 동작 또는 실제 SMTP/AI 연결을 새로 확인한 것은 아니다.

- 메뉴와 서버 행위 검사: `src/main/java/com/ibc/bda/foundation/FoundationService.java:16`, `src/main/java/com/ibc/bda/config/SecurityConfig.java:1`.
- 인증 GET도 접속 감사 쓰기가 발생: `src/main/java/com/ibc/bda/config/AccessHistoryFilter.java:1`. W00에서 브라우저 로그인/화면·API 호출을 하지 않았다.
- 오류 팝업: `src/main/resources/static/js/common-errors.js:1`. 입력/선택/스크롤 보존 경로 재사용 후 409/422 도메인 오류로 보완한다.

## 문서 화면과 목표 흐름

| 현행 소스에서 확인한 구조 | 목표 / 변경 게이트 |
|---|---|
| 기관·템플릿·매핑·분석조건·자재가 문서 자동화 관리 메뉴로 분리됨 | 기관/코드/자재 기존 CRUD 유지, 문서 매핑은 **문서 템플릿 상세 탭**으로 통합(G1). 이전 URL은 권한 검증 후 호환 이동 |
| Project 등록 후 별도 문서 등록 | 과제 목록 등록 Modal/Drawer에서 MV/SA 및 계획/보고서 선택; 계획은 승인 템플릿 선택 후 Project+Study+Draft+Audit 원자적 생성(G2) |
| 목차/블록/공통 필드·표식 연결·원문 발췌 및 Word 페이지 미리보기 코드 존재 | 기존 패널 재사용, 목차별 연결/전체 문단·표 집계·출처/역할별 검색·스크롤/커서 복귀를 실제 신규 템플릿으로 검증(G1/G3) |
| MVR preparation·원천 가져오기·데이터셋·Word 검사 | 하나의 편집 흐름과 Drawer에서 처리; 개발 게이트·내부 확정 버튼은 일반 사용자 업무 UI에서 제거(G2/G4) |
| 브라우저 상태/일부 입력 저장 | 서버 AUDITED_PERSISTED_DRAFT 자동저장·감사·409 충돌과 미저장 이탈 확인 보완(G2). 버퍼는 기본 OFF/QA_HOLD |

근거: `src/main/java/com/ibc/bda/common/controller/TemplateMarkerController.java:1`, `src/main/java/com/ibc/bda/document/ProjectRegistry.java:23`, `src/main/java/com/ibc/bda/document/DocumentService.java:1`, `src/main/java/com/ibc/bda/document/MvWorkspaceService.java:1`, `src/main/java/com/ibc/bda/document/WordPreviewService.java:1`.

## 권한 대응 제안 — 기존 권한 자동 확대 없음

현행 시스템 역할은 SYSTEM_ADMIN/ADMIN/AUDITOR/USER, 메뉴 행위는 VIEW/WRITE/DELETE/UPLOAD/DOWNLOAD이다. SYSTEM_ADMIN은 구현된 메뉴 행위를 자동 허용하고, ADMIN의 감사·접속 조회 특례 및 명시 VIEW/행위 권한을 지원한다. **이 사실은 새 기준선의 업무 승인 권한이 구현되었다는 증거가 아니다.**

| v0.7.1 논리 역할 | 재사용 후보 | 추가 통제 |
|---|---|---|
| DOCUMENT_AUTHOR | USER + Study membership + 문서 WRITE | 배정 scope, field permission, 요청 권한 |
| PROJECT_MANAGER | 프로젝트 관리 행위/멤버십 | 배정·일정 관리와 문서 승인 분리 |
| CODE_EDITOR | analysis-codes WRITE | revision 등록과 승인 분리; 사용중 삭제 방지 |
| MASTER_ADMIN | 기관/자재 WRITE | 마스터 개정·사용처·원천 근거 |
| SYSTEM_DEV_ADMIN | 기존 시스템 관리자의 기술 행위 | upload/scan/map/compile/request 등 세부 capability; 업무 문안 승인 제외 |
| TEMPLATE_APPROVER / QA_REVIEWER | 별도 capability 신규 | 기술 검증, 업무 문안/QA 승인·P1/FULL 범위 구분 |
| AUDIT_REVIEWER | AUDITOR/ADMIN 조회 기반 | field 마스킹·review/export 권한을 별도 정의 |
| SYSTEM_ADMIN | 기존 운영 권한 유지 | 실 문서/코드/템플릿 승인·서명은 사람의 정책별 권한·직무분리 적용 |

최종 부여·이관 정책은 DEC-RBAC-01 업무/QA 승인 대상이다. 이번 W00에서는 역할·메뉴 데이터 변경이 없다. UI 표시만 숨겨 보호하지 않고 서버에서 Project/문서/필드/행위별로 검사해야 한다.

## 담당자·일정과 보안 한계

`src/main/java/com/ibc/bda/foundation/UserEmploymentService.java:1`와 `src/main/java/com/ibc/bda/document/ProjectOperations.java:1`의 부서/직책/직급, 현직 여부, 역할별 cardinality, row_revision·scope·담당자 snapshot은 재사용한다. 물리 역할 OPERATION_DIRECTOR와 논리 OPERATIONS_DIRECTOR는 명시 adapter로 대응한다. 사용자 미래 퇴사일 당일 접근 차단·목록 제외, 신규 승인 역할과 비활성·잠금·초대중 계정 정책은 G1/G2 경계 시험이 필요하다.

DOCX 압축 한도, 경로·외부 관계 검사, XML DTD/외부 엔티티 차단은 `src/main/java/com/ibc/bda/document/DocxInspector.java:97`에 존재한다. 새 파서도 동일 보안 경로를 사용하고 XML 비허용 제어문자·비정상 ZIP·외부 이미지/관계·권한 우회는 G1 음성 시험으로 검증한다. 정식 UAT·접근성·성능 수치는 G5에서 승인 목표 revision과 사람의 시험 증거가 필요하다.

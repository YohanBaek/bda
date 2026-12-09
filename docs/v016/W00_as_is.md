# v0.16 현행 조사와 첫 개발 범위

2026-12-01. 기준 원문은 [SOURCE_v0.16.md](SOURCE_v0.16.md)이다. 첨부의 개발 지시를 무조건 실행하지 않고 사용자 직접 지시, 현재 소스와 DB를 대조했다. 실제 화면 확인은 사용자가 수행한다는 기존 지시에 따라 브라우저 로그인·앱 재시작·실제 UI 계측은 수행하지 않는다. 아래 동선은 소스와 MockMvc로 확인하는 서버 계약이며 실제 클릭·UAT 측정과 구분한다.

## 확인한 현재 상태

[DB 읽기 전용 조사](w00-db-inventory.json): V22, 기존 업무 테이블 91개와 3,846행, 원본 양식 5개. 기존 `bda_study` 1건과 MVP 초안 2건이다. 전체 승인 계획서 이벤트는 없고 MVR은 핵심 문서 등록 서비스에서 차단된다. MVR 양식 1개는 DRAFT/QUARANTINED이며 DB에 등록된 MVR 목차는 0개다. 격리 원본은 보존하며 검사 상태를 CLEARED로 바꾸지 않는다.

현행 동선은 `/studies` → `/studies/{studyId}` → `/studies/documents/{documentId}` → 목차별 입력·자재 입력·입력 기준 기록·Word 출력이다. 문서 관리 기능은 `DocumentController`, `DocumentAutomationController`, `WordProgramController`, `DocumentResourceController`, `SnapshotWordController` 및 해당 Service가 담당한다. 문서 영역의 DB 접근은 JdbcTemplate이며 별도 MyBatis Mapper로 중복 구현하지 않는다. 개별 라우트 근거는 `w00-route-inventory.json`에 기록한다.

`bda_study`가 분석 수행 번호·일정·기관/담당자 선택·접근 권한을 소유하고 `bda_study_document`는 문서별 번호·초안 개정·양식 참조를 소유한다. 원본은 `bda_storage_object`, 입력 기준은 `bda_document_snapshot`, 매핑 기준은 `bda_mapping_snapshot`, Word 작업본은 `bda_word_program_compile`로 보존된다. `AutomationAudit`은 업무 트랜잭션에 참여하는 `ba_audit_events`와 `bda_audit_change/impact`를 사용한다. 템플릿의 APPROVED 코드 또는 파일명만으로 전체 문서 승인 증적을 대신할 수 없다.

## 유지·확장 판단

| 대상 | 처리 | 근거 |
|---|---|---|
| 로그인, 계정, 메일, 서명 자산, 권한, 코드, AI, 공지, 접속/감사 이력 | KEEP | 기존 운영 기능과 사용자 확정 정책 유지 |
| `bda_study` 및 기관/담당자·접근 권한 | EXPAND | 분석 수행단위 의미를 재사용. 같은 의미의 `bda_analysis_study`를 중복 생성하지 않음 |
| 과제 작업공간 | ADD | 동등 부모 엔터티가 없어 `bda_project` 추가. 과제 관리번호와 Study No. 구분 |
| 기존 과제 소속 | EXPLICIT LINK | 기존 행은 UNCLASSIFIED 유지. 사용자가 작업공간에서 연결한 뒤 MV로 분류. 자동 Project 생성·샘플 시딩 없음 |
| MVP 문서·스냅샷·Word 엔진 | KEEP/EXPAND | 기존 ID·출력·해시 유지. 명시적 MV 연결 뒤 새 입력 기준만 schemaVersion 5로 보존 |
| MVR 실제 입력 준비 | ADD ISOLATED | `bda_mvr_draft`는 승인/운영 문서가 아닌 PREPARATION_ONLY. 체크포인트는 불변·해시·감사 연결 |
| 기존 분석 조건 시험 화면 | KEEP | 의존성·사용 이력이 있어 삭제하지 않음. 후속 인라인 작성 화면에서 선택적으로 통합 |
| SAP/SAR 작업공간 | HOLD | G-MV-DONE 이후에만 D-SA-WORKSPACE 결정. 현재 카드·자동 소속 생성 없음 |

## 지시·명세 충돌 정리

사용자가 직접 확정한 **UNIT의 과제 코드 저장**을 유지한다. v0.16 §4.3/§7의 공통코드 UNIT 회귀 문구는 적용하지 않는다. 현재 공통코드 UNIT 0건, 과제 코드 단위 정의 3건이다. 코드 승인 절차도 복구하지 않는다.

MVR 개발을 MVP 전체 완료 후로 미루던 이전 개발 계획은 v0.16의 P1 병행 트랙으로 대체한다. 개발 병행은 승인되지 않은 계획값의 운영 승계를 허용한다는 뜻이 아니다. §3.13의 선행 원천 없는 직접 입력은 격리된 작성 준비로 구현하고 운영 MVR 등록·승계·발행과 구분한다.

## 이번 작업의 완료 범위와 남은 게이트

첫 증분은 W00 소스/DB 조사, Project→MV 연결, 기존 MVP 경로 연결, MVR 5단계 비선형 작성 준비, 원문 구조 후보 조회, 실제 날짜·결론/일탈/비고 임시저장, 충돌 비교, 불변 체크포인트다. 원문 조회는 안전한 XML 구조 조사이며 격리된 양식의 Word 실행·공식 사용 허용이 아니다.

계획서 승인 증적과 eligibility 확장, 부분 데이터 내부 확정·시험 승계, 3레이어 매핑 승인, 코드/마스터 Drawer 및 확인 요청, 실제 결과 파일 등록·검증, 자동저장, Word 생성·서명·발행은 다음 증분이다. MVP 5.3/7장 이후 TOC_ONLY의 새 작성 UX 통합 및 검사는 P1-MVP-BASE에서 별도 적용·검증한다. 현재 문서 전체 승인 또는 G-UX-P1/G-MV-DONE PASS를 선언하지 않는다.

실제 브라우저 계측·5명×3과업 UAT·80쪽/66표 미리보기 p95는 미실행이다. 정량 수용 목표는 PENDING_ACCEPTANCE_TARGET_APPROVAL, 레거시 도입 정책은 PENDING_QA_POLICY로 유지한다. 화면의 후속 기능은 사유를 표시하고 비활성화하며 동작 완료로 가장하지 않는다.

## 이번 증분 검증 결과

전체 Java 자동 검사 222건과 JavaScript 검사 8건이 통과했다. V23/V24를 실제 MariaDB에 적용하고 기존 91개 테이블의 3,846행을 이전 칼럼값 해시로 대조했다. 원본 양식 5개와 기존 스냅샷·문서 개정은 그대로다. 신규 업무 테이블 3개는 비어 있고, 기존 과제는 자동 분류·연결하지 않았다. 실제 DB 읽기 전용 조회·권한·트리거·단위 정책 10건도 확인했다.

Eclipse와 JAR의 클래스/리소스 252개가 일치한다. 기존 합성 MVP 작업본·전체/부분 Word 파일은 바이트 해시가 일치하고 이전 V1 작업본도 재현했다. 새 Word 파일을 전달하거나 기존 양식의 격리를 해제하지 않았다. application-local.yaml과 서비스 실행 상태는 변경하지 않았다. [검증 요약](verification.json), [DB 보존 대조](v24-preservation.txt), [읽기 전용 조회](read-model-validation.txt)를 참고한다.

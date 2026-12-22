# 표준물질 선택 조회와 분석재료 화면 이동 개선

- 작성일: 2026-12-17 (Asia/Seoul)
- 범위: 표준물질 선택 조회, Lot 등록 후 복귀, 분석재료 입력 화면의 이동 버튼과 검량·QC 농도 탭

## 1. 표준물질 조회 누락 원인 및 보완

승인된 `application-local.yaml` 설정을 사용하여 로컬 MariaDB에서 읽기 전용 트랜잭션으로 집계했다. 활성 표준물질 기본정보는 2건이고 선택 가능한 활성 Lot은 0건이었다. 기존 선택 목록은 기본정보와 활성 Lot을 함께 갖춘 항목만 추가하므로 기본정보가 등록되어 있어도 선택 화면이 빈 목록으로 표시되었다.

조회 결과에는 Lot이 없는 활성 기본정보도 표시하고, 해당 항목은 `선택 가능한 Lot 없음`으로 구분한다. 선택 화면에 `Lot 등록이 필요한 항목`을 표시하며, 자재 관리 수정 권한이 있는 사용자는 이 화면에서 기존 Lot 등록 양식을 열 수 있다. 권한이 없는 사용자는 담당자 등록 안내를 받는다.

Lot 저장 후에는 문서·역할·기존 선택 ID·검색 조건을 유지하여 선택 화면으로 돌아오며 새 Lot을 선택 상태로 표시한다. 이 시점에는 문서 선택이나 문서 개정을 변경하지 않는다. 사용자가 `선택 저장`을 누르면 기존 저장 절차로 자재 및 Lot 개정과 출력값을 보존한다. 입력하지 않은 Lot 번호·순도 등은 임의로 생성하지 않는다. 따라서 현재 등록된 두 표준물질을 새로 문서에 연결하려면 실제 Lot 정보 등록이 필요하다.

이전 문서에서 선택한 Lot이 사용 중지되어도 기존 보존 선택을 유지할 수 있다. 신규 선택과 명시적 갱신은 활성 자재·Lot만 허용한다. 다른 과제 접근 제한, 자재 관리 권한, CSRF, 문서 개정 충돌 검사와 감사 기록을 유지한다.

## 2. 공통 화면 이동

분석재료 선택 목록과 과제 시약·기기 사용 목록에서 같은 공통 UI 조각을 사용한다.

| 위치 | 이동 항목 |
| --- | --- |
| 분석재료·기기·농도 목록 및 과제 시약·기기 사용 목록 | `← 과제·문서 목록`, `문서 작성으로` |
| 자재 선택·수정 및 농도 레벨 등록·수정 | 위 항목과 `← 입력 목록` |
| 문서에서 진입한 Lot 등록 | 공통 이동 항목과 `취소·선택 화면으로` |
| 공통정보 안의 iframe | 바깥 과제 목록·문서 이동은 생략하고 입력 목록 복귀는 유지 |

공통정보 안의 입력 화면에서 목록 추가 버튼까지 숨겨지던 광범위한 스타일을 제거했다. iframe 허용 대상은 동일 출처의 지정된 GET 화면으로 한정하며 문서 안의 Lot 등록 화면을 추가했다. 신규 브라우저 탭은 열지 않는다.

## 3. 검량·QC 농도 전용 탭

기존 `resources?role=ANALYTE_STANDARD#levels` 이동을 `resources?role=LEVELS`로 변경했다. 농도 탭에는 농도 목록과 등록·수정·삭제 UI를 표시하고, 표준품·시약·기기 선택 목록은 해당 자재 탭에서만 표시한다. 선택된 탭은 `aria-current="page"`로 구분한다.

농도 저장·삭제·취소 및 입력 목록 복귀는 농도 탭으로 돌아온다. 기존 자재 페이지의 `#levels` 주소도 JavaScript로 전용 농도 탭에 연결하며 문맥 경로와 다른 조회 조건은 유지한다. `LEVELS`는 화면 조회용 구분으로만 추가하며 자재 저장 역할에는 추가하지 않았다.

공통정보 안에서 자재·농도를 저장하면 같은 출처의 부모 화면에 저장 상태만 알린다. 다른 탭의 미저장 입력을 새로고침하거나 이동시키지 않는다.

## 4. 변경 파일

- `src/main/java/com/ibc/bda/document/DocumentResources.java`: 조회 상태, Lot 등록 문맥·권한 검사, 선택 상태와 농도 탭 모델
- `src/main/java/com/ibc/bda/common/controller/DocumentResourceController.java`: Lot 등록/복귀 경로, 농도 저장 후 이동
- `src/main/java/com/ibc/bda/config/SecurityConfig.java`: 동일 출처 Lot 등록 GET 화면의 iframe 허용
- `src/main/resources/templates/fragments/document-resources.html`: 공통 화면 이동 및 탭
- `src/main/resources/templates/documents/document-resources.html`
- `src/main/resources/templates/documents/document-resource-edit.html`
- `src/main/resources/templates/documents/document-level-edit.html`
- `src/main/resources/templates/documents/resource-lot-edit.html`
- `src/main/resources/templates/documents/study-collections-page.html`
- `src/main/resources/static/css/project-resource-embed.css`
- `src/main/resources/static/js/document-resources.js`

## 5. 검증 결과 및 적용

| 검증 | 결과 |
| --- | --- |
| `DocumentResourceTest` | 15건 통과 |
| `StudyCollectionTest` | 15건 통과 |
| `document-resources.test.cjs` | 3건 통과 |
| `project-page.test.cjs` | 2건 통과 |
| 로컬 MariaDB 집계 | 읽기 전용 조회·ROLLBACK, 데이터 변경 없음 |
| 변경 파일 공백 검사 | 통과 |
| 기존 v0.8 한글 별칭 Word 산출물 | SHA-256 유지: `2bf86ba602a8ed84440932a51cf28a127d2f2766854efb0c6dfc82774a32fc13` |

검증 중 사용한 데이터 등록·수정·삭제는 격리된 H2 테스트 DB에서만 수행했다. 로컬 MariaDB의 실제 Lot을 생성하거나 기존 문서 선택을 변경하지 않았다. DDL, 적용된 마이그레이션, 접속 설정 및 Word 원본을 수정하지 않았다.

테스트를 통과한 클래스와 화면 리소스를 `syncEclipseOutput`으로 `bin/main`에 반영한다. 애플리케이션 시작·종료·재시작은 수행하지 않는다. 실행 중인 서버에서 새 Java 코드를 확인하려면 사용자가 BDA 서버를 재시작해야 한다. 실행 중인 로컬 서버의 브라우저 시각 검증은 수행하지 않았으며 화면 렌더링과 동작은 MockMvc 통합 테스트로 확인했다.

집계 근거: `docs/bda/v0.7.3/G1/resource_picker_readonly_20261217.json`

검증 근거: `docs/bda/v0.7.3/G1/resource_picker_navigation_validation_20261217.json`

## 6. 공통정보 iframe 후속 보완

시약·기기 화면이 공통정보 iframe에서 목차 팝업용 화면으로 열리던 누락은 [분석재료 공통 탭과 목차 팝업 분리 보완](RESOURCE_WORKSPACE_IFRAME_FIX_20261217.md)에서 수정·검증했다. 해당 보완은 다섯 탭의 공통 헤더를 재사용하고 실제 목차 팝업과 일반 입력 영역을 명시적으로 분리한다.

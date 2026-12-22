# 분석재료 공통 탭과 목차 팝업 분리 보완

- 작성일: 2026-12-17 (Asia/Seoul)
- 대상: 분석물질 표준품, 내부표준물질, 시약, 기기, 검량·QC 농도 입력

## 1. 시약 탭 공통 UI 및 닫기 동작

이전 보완에서는 일반 페이지의 공통 이동 버튼과 탭을 적용했으나 공통정보 안의 iframe 경로를 놓쳤다. `StudyCollectionController`가 모든 iframe 요청을 목차 팝업용 간략 편집 화면으로 처리하면서 시약 탭의 공통 제목과 다섯 탭이 사라졌다.

간략 화면의 `닫기·목차로`는 부모 창에 `bda-collection-close` 메시지를 전송한다. 공통정보의 자재 입력 영역은 팝업이 아니므로 닫을 대상이 없고 부모의 팝업 닫기 처리도 연결되지 않았다. 기존 `window.name` 기반 버튼 숨김에 의존하지 않도록 변경했다.

일반 페이지와 공통정보 안의 iframe은 모두 공통 화면을 사용한다. 목차의 `과제 시약 사용 목록` 또는 `과제 기기 사용 목록` 버튼이 실제 팝업을 열 때만 `view=dialog`를 명시한다. 서버는 이 값과 iframe 요청을 함께 확인한 경우에만 간략 화면과 닫기 버튼을 표시한다.

팝업 안의 검색, 행 선택, 새 행 추가, 저장, 행 제외, 이동, 순서 저장에서도 팝업 문맥을 유지한다. 같은 출처와 실제 팝업 iframe에서 온 닫기 요청만 처리하며 부모 문서의 미저장 입력과 스크롤 위치를 유지한다. 자재 입력 탭에는 `닫기·목차로`를 표시하지 않는다.

## 2. 기기 탭 공통 UI 확인

기기도 시약과 같은 잘못된 iframe 분기를 사용하고 있어 함께 수정했다. 표준물질 화면과 시약·기기 화면이 다음 공통 UI 조각을 재사용한다.

- `workspaceHeader`: 화면 제목, 문서번호·초안 개정, 저장 안내, 도움말, 다섯 탭
- `tabs`: 분석물질 표준품·내부표준물질·시약·기기·검량·QC 농도와 활성 탭 표시
- `navigation`: 단독 화면의 과제·문서 목록 및 문서 작성 이동, 입력 편집 화면의 목록 복귀

기기 및 시약을 선택하거나 수정·저장한 뒤에도 공통 화면과 현재 탭을 유지한다. 공통정보 iframe에는 `data-embedded-document`를 적용하여 바깥쪽 메뉴·헤더를 중복 표시하지 않는다. 실제 목차 팝업은 필요한 간략 편집 UI만 제공한다.

## 3. 검량·QC 농도 탭 공통 UI 확인

`role=LEVELS`는 표준물질·시약·기기와 같은 공통 헤더 및 다섯 탭을 사용한다. 농도 탭을 선택하면 농도 목록만 표시하고 활성 탭을 표시한다. 농도 추가·수정·저장·삭제·취소 후 전용 농도 탭으로 돌아오는 기존 보완도 함께 재검증했다.

| 입력 탭 | 일반 페이지 | 공통정보 iframe | 팝업 닫기 버튼 |
| --- | --- | --- | --- |
| 분석물질 표준품 | 공통 UI | 공통 UI | 표시하지 않음 |
| 내부표준물질 | 공통 UI | 공통 UI | 표시하지 않음 |
| 시약 | 공통 UI | 공통 UI | 실제 목차 팝업에서만 표시 |
| 기기 | 공통 UI | 공통 UI | 실제 목차 팝업에서만 표시 |
| 검량·QC 농도 | 공통 UI | 공통 UI | 표시하지 않음 |

## 4. 변경 대상

- `StudyCollectionController.java`: 일반 작업 화면과 명시적인 목차 팝업 분리, 변경 후 화면 문맥 보존
- `fragments/document-resources.html`: 다섯 탭이 공유하는 헤더 및 팝업 문맥 입력
- `document-resources.html`, `study-collections-page.html`: 공통 헤더 적용 및 iframe 속성 통일
- `study-collections.html`: 실제 팝업에만 닫기 버튼 표시, 검색·폼·링크의 팝업 문맥 보존
- `study-collections.js`: 명시적 팝업 진입, 문맥에 맞는 닫기 처리, 출처 검사
- `outline.html`: 팝업 스크립트 캐시 버전 갱신
- `DocumentResourceTest`, `StudyCollectionTest`, `study-collections.test.cjs`: 실제 iframe 분기와 공통 탭, 팝업 복귀 회귀 검증

## 5. 검증 및 적용

| 검증 | 결과 |
| --- | --- |
| `DocumentResourceTest` | 15건 통과 |
| `StudyCollectionTest` | 18건 통과 |
| `study-collections.test.cjs` | 7건 통과 |
| `document-resources.test.cjs` | 3건 통과 |
| `project-page.test.cjs` | 2건 통과 |
| 합계 | 45건 통과 |

통합 테스트는 H2의 합성 데이터로 다섯 탭의 렌더링과 활성 표시, iframe 경로, 일반 저장 후 탭 유지, 팝업의 검색·선택·저장·제외·순서 변경 후 화면 유지, 권한·CSRF·기존 문서 선택 보존을 확인했다. JavaScript 테스트는 실제 팝업 생성 시 `view=dialog` 적용, 닫기 메시지 처리, 다른 출처·창의 요청 거절, 미저장 문안·스크롤 보존을 확인했다.

검증용 렌더링은 `build/resource-workspace-verification/*-workspace.html`에 저장한다. 이 파일들은 합성 테스트 데이터이며 실제 과제 원본 데이터를 포함하지 않는다. 실행 중인 로컬 서버를 재시작하거나 브라우저에서 새 서버 코드를 검증하지 않았다. 실행 중인 BDA 서버의 재시작 후 새 화면을 확인해야 한다.

`syncEclipseOutput`으로 통과한 클래스와 화면 리소스를 `bin/main`에 반영하고 파일 해시 일치를 확인한다. 로컬 MariaDB, DDL, 접속 설정 및 Word 템플릿은 변경하지 않는다.

검증 기록: `docs/bda/v0.7.3/G1/resource_workspace_iframe_validation_20261217.json`

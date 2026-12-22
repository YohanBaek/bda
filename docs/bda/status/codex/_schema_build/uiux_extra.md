### 소스·화면·데이터 연결 근거

경로는 모두 `D:/WORKSPACE/bda/` 기준이다. 아래는 브라우저 관측이 아닌 현재 소스 근거다.

| 영역 | 소스 근거 | 서버·데이터 연결 |
|---|---|---|
| 과제 목록·경유 | `src/main/resources/templates/documents/studies.html:2`, `workspaces.html:2`, `src/main/java/com/ibc/bda/common/controller/MvWorkspaceController.java` | `bda_project`·`bda_study`, 목록/접근 scope. 기존 목록과 workspace 목록 동시 존재 |
| 최초 등록 | `src/main/java/com/ibc/bda/document/ProjectStartService.java`, `templates/documents/project17.html`, `MvWorkspaceController.java` | `@Transactional` Project+Study+문서 생성. template 우선 선택 및 공식 적격성은 저장 시 재검증 필요 |
| 일반 작성·목차 | `templates/documents/write.html`, `document/DocumentWritingService.java` | 원본 목차·occurrence·binding group·field definition·study field 기반. 빈 곳을 값 입력 완료로 계산하지 않음 |
| 저장·충돌 | `src/main/resources/static/js/document-write.js`, `document/DocumentAutomationService.java` | 초안 공통 개정번호·단일 저장 큐. 409 충돌 시 큐 차단·입력 유지, 서버 권한·상태·타입 검사 |
| 담당자·일정 새 탭 | `templates/documents/write.html:54`, `DocumentWritingService.ownerLink()` | Project 링크가 있으면 새 탭/별도 화면. 공식 시안의 단일 화면 흐름과 다름 |
| 선택·확인 패널 | `static/js/document-inline.js`, `templates/documents/inline-tools.html` | same-origin 경로 allowlist, dialog, 검색, dirty 입력·닫기 확인·포커스 복귀, POST 적용. 인증·권한은 서버에서 별도 검사 |
| 관리자 4탭 | `templates/documents/template-review.html`, `static/js/template-review.js`, `static/css/template-review.css` | `/admin/document-templates`, occurrence·field ID·source/selector·후보 분류·버전 조회 |
| 관리자 매핑 저장 | `template-review.html`의 `/review/confirm` form | occurrence revision·catalog revision·Field ID·사유 전달. 실제 컬럼·어댑터·역할·타입 검증 후 기술 확정. 업무/QA 승인과 별개 |
| 관리자 버전·SDT | `template-review.html`의 `/review/compile`, `/review/compiles/{id}/manifest`, `/word` | `bda_word_program_compile`·저장 객체·원본/Word/manifest 해시. 실제 새 MVP 버전에는 아직 compile 없음 |
| 구조·원문 보기 | `template-review.html` 원본 위치·후보 위치 dialog | XML anchor·문단 발췌. 실제 Word 페이지·쪽 번호가 아님 |
| 새 원본 업로드 | `template-review.html:94`, `document/TemplateV071Service.java` | 새 버전 등록·구조 조사·원본 보존·version comparison. 같은 버전 덮어쓰기 금지 |
| 자원·반복표 | `templates/documents/resource-usage.html`, `resource-list.html`, `document/TemplateV071WordRenderer.java` | 자원 선택·개정·보존 값 기반 시약/기기 표 N행. 실제 Word QA 별도 |
| 검토·승인 | `templates/documents/write.html:13`, `document/DocumentApprovalService.java` | DRAFT/REVIEW/APPROVED/SUPERSEDED, 고정 snapshot·compile·approval hash·이벤트·감사 |
| 레거시 화면 | `templates/documents/outline.html`, `mvr-preparation.html`, `workspace-new.html` | 과거 경로가 남아 있음. 신규 canonical과 호환·읽기·쓰기·삭제 범위를 먼저 결정 |
| 메뉴 영역 | `templates/fragments/layout.html`, `system_menus` 메타데이터 | 실제 문서 자동화 관리 대메뉴에 기관·템플릿·매핑·분석 코드·자원 메뉴가 있음. 시안의 기본 데이터 관리와 항목 분류 차이는 서버 권한 유지하면서 정리 |

`templates/...`, `document/...` 같은 줄임 경로는 각각 `src/main/resources/`, `src/main/java/com/ibc/bda/` 하위다. 구 `workspace-new.html`의 과거 문구나 경로가 남았다는 이유만으로 현재 신규 등록의 유일한 경로라고 단정하지 않는다.

### MD에 추가해 관리할 UI/UX 계약

1. **Canonical 경로:** 과제·문서 메뉴는 한 목록을 사용한다. 기존 workspace URL은 scope 검증 후 정상 canonical로 연결하며 강제 빈 데이터 생성이나 다른 Project 이동이 없어야 한다. legacy 데이터 정리와 UI 경로 정리는 별도 작업이다.
2. **등록:** 같은 화면 Modal에서 MV/SA·계획/보고서·적격 template 버전을 선택하고 입력한다. 서버는 template 상태/유형/매핑/정책을 다시 검사한다. Project+Study+Draft+Audit는 전부 성공 또는 전부 롤백한다. 불명확한 네트워크 응답 뒤 중복 등록하지 않도록 재시도 식별·결과 확인을 제공한다.
3. **작성:** 일반 화면은 목차+입력 2영역을 기본으로 한다. 관리자의 기술 매핑 3영역은 일반 작성에 상시 강제하지 않는다. 작성자는 관리자 메뉴로 이동하지 않고 값의 소유권에 맞는 선택·편집·확인 요청을 한다.
4. **공통 값:** 과제·기관·사용자·일정·자원의 값은 출처를 보여주고 같은 의미를 중복 입력하지 않는다. 여러 위치에 출력되는 값은 영향 수와 연결 목차를 표시한다. 서로 다른 역할의 동명 값은 섞지 않는다.
5. **저장:** 저장 중/완료/실패/미저장/읽기 전용 상태를 구별한다. 저장 성공 전 다음 항목으로 넘어가서 성공으로 보이지 않게 한다. 자동 저장과 수동 저장의 책임을 명확히 하고 중복 버튼을 정리한다. 서버가 수락한 revision만 반영한다.
6. **오류·이탈:** 입력값을 유지한 공통 오류 dialog를 사용하고 문제가 된 필드로 복귀한다. 409는 충돌 정보·비교/재시도 경로, 422는 입력 오류를 제공한다. 인증 만료·네트워크·중복 요청도 별도 안내한다. 기술 SQL·비밀번호·서명·API key가 표시되지 않아야 한다. 미저장 이탈·Modal 취소 시 복구 정책을 적용한다.
7. **입력 항목 검색:** 한글명·업무 단계·소유 화면·역할·원천 분류로 필터/정렬하고, `과제 식별정보 > 과제번호`처럼 계층을 표시한다. Field ID·어댑터·selector는 기술 상세에서 조회한다. UI 검색은 허용 후보만 좁히며 서버 검증을 대체하지 않는다.
8. **미리보기:** 기본 닫힘의 우측 Drawer에서 원본/현재 생성본·현재 목차/전체를 선택한다. 실제 페이지와 매핑 위치 하이라이트를 연결하고 template/compile/snapshot/revision이 오래되면 갱신을 안내한다. 닫으면 목차·스크롤·입력·포커스를 복구한다. 문단 발췌를 실제 페이지 미리보기라고 표시하지 않는다.
9. **문서 전환·이월:** 같은 Project의 계획/보고서 탭을 제공하고 원천 문서 버전·승인·값 출처를 보여준다. 이월 preview와 적용은 분리하며 선택 값만 반영한다. 다른 과제·시험 원천·미승인 원천은 공식 이월 후보가 아니다.
10. **사유·감사:** 신규 등록의 사유 기본값과 변경 필수 정책을 각 작업 유형에 적용한다. 기술 매핑 확정의 검토 근거와 단순 신규 사유는 구별한다. Audit Trail 버튼은 권한 범위의 등록자·일시·전후값·사유를 조회한다. 단순 분류 저장을 업무 승인으로 표시하지 않는다.
11. **승인 상태:** REVIEW 편집 정책을 확정한 뒤 버튼·안내·API·DB·snapshot을 함께 맞춘다. APPROVED/SUPERSEDED 불변성·자기 승인 금지·정식 발행 준비 검사를 유지한다. TEST_ONLY 생성본과 공식 승인/배포본을 다른 상태로 표시한다.
12. **접근성·반응형:** 일반 작성·관리자 tablist·dialog·Drawer의 키보드 조작과 포커스 복귀를 검증한다. 모바일/좁은 창·큰 글씨·200% 확대에서도 저장/닫기·오류 안내가 가려지지 않아야 한다. 접근성 속성 존재만으로 실제 합격을 선언하지 않는다.

### 적용 우선순위와 확인 방법

| 우선순위 | 변경·검증 | 검증 근거 |
|---|---|---|
| P0 | REVIEW 정책·과도 DB 권한·MVP 0/95 매핑·공식 template 적격성 | 정책 결정·DB 읽기/거부 시험·서버 API 부적격/위조 거부 |
| P1 | 단일 목록·등록 Modal·계획/보고서 탭·workspace/새 탭 경유 제거 | 실제 화면 동선과 요청/응답·transaction·scope·오류 입력 유지 |
| P1 | 미저장·저장 실패·충돌·포커스·스크롤 복구 | 409/422·인증 만료·네트워크·두 창 동시 변경·취소/재진입 |
| P2 | Word 실제 페이지 Drawer·매핑 하이라이트 | 렌더 엔진 결정, 실제 양식 0/1/N 표·구역/머리글/목차·좌표 동등성 |
| P2 | 공식 이월·감사 검색/비교/export | G4-b/c AC와 권한·불변성·중복/경합·내보내기 감사 |
| P3 | 후속 SAP/SAR·AI 추출·조제/컬럼·구조식 | 별도 업무 범위·양식·권한·전송·사람 확정 정책 승인 |

현재 상태는 **소스 부분 적용 / 실 DB의 첨부 MVP 등록 확인 / 실제 매핑·컴파일 미완료 / 실제 화면 UAT 미수행**이다. 시안과 동일하게 모두 처리됐다고 판정하지 않는다.

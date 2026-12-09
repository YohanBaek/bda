# W00-c. 화면·라우트·API·권한 · HTML 시안(UX-LIST~UX-MASTER) 대조

공통 규칙: 이번 세션은 W00(읽기 전용)의 하위 단계 하나만 수행한다. CLAUDE.md의 절대 규칙을 따른다. 코드·설정·DDL·데이터·권한·템플릿을 변경하지 않고, 앱 기동·Gradle·DB 접속을 하지 않는다. 쓰기는 docs/bda/v0.7.2/W00/ 아래 문서뿐이다. 승인·PASS를 만들지 않는다. 접근 불가·미확인은 UNVERIFIABLE/BLOCKED로 기록하고 추정하지 않는다. 실제 데이터·비밀값·개인정보를 문서에 옮기지 않는다. 끝나면 W00/handoff.md에 이 단계 결과와 미완료 항목을 추가하고 정지한다.

읽을 명세: §7.2 (234–269행), §7.3 (270–363행), §7.5 (425–463행), §7.10 (588–687행), §8 (729–744행). HTML 시안(docs/bda/v0.7.2/baseline/BDA_UIUX_Offline_Preview_v0.7.2.html)은 정적 소스로 읽는다. 브라우저 조작 시험은 하지 않고 NOT_RUN으로 기록한다.

수행:
1. 현행 route/컨트롤러/Thymeleaf/JS/API 목록을 만들고, 화면 ID(UX-LIST, UX-REG, UX-EDIT, UX-PICK, UX-PREVIEW, UX-IMPORT, UX-HISTORY, UX-TEMPLATE, UX-MASTER)별로 As-Is 화면·route·버튼·탭·권한과 To-Be(명세 §7.3), 재사용/수정/호환/신규 계획을 대응시킨다.
2. 명세 §7.3 규칙 점검(정적): 새 브라우저 탭/창(target=_blank, window.open) 사용, 시안의 역할 선택기 이식 여부, 개발 게이트·P1/P2 안내 카드 같은 개발용 문구, 메뉴명 옆 도움말 아이콘, 템플릿 관리 4탭(기본정보/매핑 항목/확정 필요/버전 관리) 및 별도 '문서 매핑 관리' 메뉴 존재 여부, Study Workspace 별도 상세 경유 여부, 미리보기 Drawer, 저장 및 다음 동작.
3. 권한: ROLE/MENU/AUTH 구조와 명세 §7.5.1·7.5.3의 역할(SYSTEM_DEV_ADMIN, DOCUMENT_AUTHOR 등) 대응, 서버 측 검증(일반 작성자의 템플릿 API 차단) 유무를 코드로 확인한다.
4. API: 명세 §7.10·§8의 후보 경로와 현행 라우트를 대응시켜 canonical 경로 후보 하나씩을 제안한다. 중복 엔드포인트·서비스는 통합 대상으로 표시한다. If-Match/row_revision, 오류 코드(422/409 코드명) 구현 여부도 기록한다.
5. 기존 템플릿 스캔·컴파일·미리보기·생성(render)·preflight 구현이 있으면 진입점과 흐름을 기록한다(실행하지 않는다).

산출물:
- W00/uiux_gap_analysis.md : HTML hash, 화면 ID별 표(As-Is 증거·route·버튼·To-Be·재사용/변경/호환·권한·게이트·AC·미검증).
- W00/W00_report.md 섹션 G(UI·권한·API) 추가.
- change_targets.csv에 UI/API 행 추가, handoff.md 갱신.

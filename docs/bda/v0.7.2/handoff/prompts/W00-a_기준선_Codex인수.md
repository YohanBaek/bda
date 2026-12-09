# W00-a. 기준선 확인 · Codex 작업 인수 조사

공통 규칙: 이번 세션은 W00(읽기 전용)의 하위 단계 하나만 수행한다. CLAUDE.md의 절대 규칙을 따른다. 코드·설정·DDL·데이터·권한·템플릿을 변경하지 않고, 앱 기동·Gradle·DB 접속을 하지 않는다. 쓰기는 docs/bda/v0.7.2/W00/ 아래 문서뿐이다. 승인·PASS를 만들지 않는다. 접근 불가·미확인은 UNVERIFIABLE/BLOCKED로 기록하고 추정하지 않는다. 실제 데이터·비밀값·개인정보를 문서에 옮기지 않는다. 끝나면 W00/handoff.md에 이 단계 결과와 미완료 항목을 추가하고 정지한다.

읽을 명세: §0~§2 (명세 3–68행), §12 (1162–1213행). 다른 절은 읽지 않는다.

수행:
1. docs/bda/v0.7.2/baseline/ 세 파일의 SHA-256을 SHA256SUMS.txt 및 명세 §0·§11과 대조한다(PowerShell Get-FileHash 또는 동등 방법; 쓰기 없음).
2. 저장소 상태를 읽기 전용 git 명령으로 기록한다: 현재 브랜치, 최근 로그, remote 유무, 스냅샷 커밋과 현재 작업 트리의 차이(git diff --stat, git status --short). git commit/checkout/reset/init은 하지 않는다.
3. Codex 흔적을 파악한다: .agents/·AGENTS.md 등의 유무와 내용, docs/ 아래 기존 BDA·Codex 보고서/로그. 이 저장소에 .git이 없다면 버전 이력 없음으로 기록하고, 인수 시점은 사람이 만든 스냅샷 커밋(있는 경우)으로 본다. 파일은 수정하지 않는다. 기존 docs/bda 폴더가 있으면 v0.7.2 산출물 경로와 충돌하는지 확인하고, 충돌하면 대체 경로를 제안만 한다.
4. 스택 확인: build.gradle(.kts)/settings.gradle에서 Java·Spring Boot·MyBatis·Thymeleaf·DB 드라이버 버전을 기록한다. 명세의 Spring Boot/MyBatis/MariaDB/Thymeleaf 가정과 비교한다.
5. 자동 migration/seed 위험을 찾는다: Flyway/Liquibase 의존성, schema.sql/data.sql, ddl-auto, 앱 기동 시 실행되는 초기화 코드(@PostConstruct, ApplicationRunner 등). 위치와 영향만 기록하고 실행하지 않는다.
6. 인코딩·줄바꿈: .settings/org.eclipse.core.resources.prefs, .gitattributes, 소스의 BOM/CRLF 혼재 여부를 샘플링해 기록한다.
7. 소스 범위 식별: 저장소 전체가 BDA 대상이므로 패키지·mapper XML·템플릿(html)·정적 JS·SQL 파일을 영역별로 목록화한다. CRM에서 가져온 것으로 보이는 코드·테이블·공통 모듈(사용자/로그인/메뉴/공통코드)과 CRM과 공유하는 DB·인증·권한 지점을 별도 표로 만들고, BDA가 CRM과 독립된 데이터·권한 경계를 갖는지 판정한다(IMPLEMENTED/PARTIAL/MISSING/UNVERIFIABLE).
8. 최상위 폴더(design, scripts, outputs, backups, data, docs)의 용도를 이름·파일 목록 수준으로 기록한다. data/outputs/backups의 파일 내용은 읽지 않는다. scripts는 읽되 접속정보·비밀값은 옮기지 않는다.
9. Codex 작업물 인벤토리: 스냅샷 시점 기준으로 BDA 관련 파일을 영역별(스캔/파서, 매핑/바인딩, 템플릿 관리 UI, 과제·문서 화면, 마스터, 문서 출력, 승인/감사, 기타)로 분류하고, 각 영역에 '명세 §번호'와 현황 등급을 붙인다. 근거는 파일 경로와 심볼명으로 쓴다.

산출물(없으면 생성, 있으면 이어 쓰기):
- W00/W00_report.md : 섹션 A(기준선·환경·인코딩), B(Codex 작업 인벤토리), C(폴더 용도·CRM 경계), D(자동 실행 위험) 작성. 이후 하위 단계가 나머지 섹션을 채운다.
- W00/change_targets.csv : 헤더(target_id, kind, path_or_schema, current_state, evidence_ref, action(REUSE/MODIFY/ADD/NO_CHANGE), gate, impact, dependency, approval_required)와 이번 단계에서 식별한 행.
- W00/handoff.md

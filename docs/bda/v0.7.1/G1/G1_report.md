# G1-1 개발·로컬 DB 적용 결과

2026-12-08. **로컬 초기화와 템플릿 조사 기반 G1-1 완료 / 제출물 REVIEW_READY. 전체 G1은 미완료/HOLD이며 G2는 시작하지 않았다.** 기존 운영·사용자/권한/기관/코드/자재/AI 기능을 유지했다. 사용자 요청의 실 DB 작업은 localhost bda에만 적용했다.

## 적용한 사항

1. V44~V46 적용: 기존 template/occurrence/issue 구조 확장, 정본 매핑 상태·기존 CHECK 호환, 가짜 backup hash 없는 명시 무백업 reset 증적.
2. 기존 Project·Study·초안과 연결된 선택/일정/담당자·시험 snapshot/output·field audit 참조 초기화. 보호28테이블 checksum 동일, 기존 DELETE guard3개 복원. 복구용 백업0. 이미 제거된 미사용 표3개에 추가 DROP0.
3. v0.7.1 원본을 **템플릿 버전2 DRAFT**로 등록. 전체 목차45/블록248, 정식 표식95위치·59종, 기존 SDT48/신규 생성대상47, 비표식 검토 후보362 저장. 의미 매핑/후보를 자동 확정·승인하지 않았다.
4. strict grammar/NFC exact lookup·미등록/다의 alias 차단, source 경계·whole-story 검토·SDT 충돌/중첩 검사, 별도 hash/manifest를 반환하는 SDT compiler 기반. 원본은 바꾸지 않았다.
5. 문서 템플릿의 **구조·검토 목록** 화면: 목차별 수량, 입력 표식·문구 확인 목록, 검색·종류 필터·50건 페이지, 권한/CSRF/409 보호와 멱등 재조사. V071에 이전 매핑·조건 저장 경로 사용은 차단, LEGACY는 유지.
6. 명시 실행 Gradle task setupTemplateV071/resetLocalProjectDrafts 제공. 기본값은 오프라인 조사/초기화 preview; build/test/startup에 DB 초기화가 연결되지 않는다.

## 실제 DB 검증

최종 migration V46. Project/Study/문서 root는 모두0건이다. FK 374개 제약 점검에서 고아 참조0, 기존 trigger66개 본문이 사전 metadata와 같다. FK checks=1. 원본 Blob SHA가 제공 Word hash와 일치하고 양식번호·시행일·버전·등록자 존재 조건을 확인했다. 재등록 시 template ID·scan_revision1·95/362가 그대로 유지됐다.

공통 application.yaml, application-local.yaml, Eclipse launch/project/classpath와 MD/Word 원본 파일 hash는 그대로다. 현재 template mapping approval=DRAFT / official_release_allowed=false / semantic_confirmed0 / 정적 승인·해결0이다. 새 업무 승인 기록·전자서명을 생성하지 않았다. 상세 [DB 검증](db_migration_verification.md), local_verification.json, registration_idempotency.json 참조.

## 시험 및 Eclipse 반영

최종 **27건 통과 / 실패0**: 새 시험15건과 기존 WordProgram 회귀12건. 실제 DB가 아닌 H2 합성 DB·OOXML fixture·MockMvc만 사용했다. SQL/비검사 예외 rollback, 공유 Blob·code review 보호, 외부/다른 DB 거부, 원본·SDT·repeat cell identity, parser/alias, 실제 저장·audit 실패 rollback·idempotency·권한/CSRF·뷰 렌더와 이전 경로 보호를 검증했다.

`test_results.json`에 최종27개의 방법/상태/시간/실제 명령·XML 증거를 기록했다. 개발 중 발견한 H2 임시 PK nullable, synthetic MIME, 기존 occurrence CHECK와 canonical 상태 충돌, JSON key 순서 멱등성 문제는 수정·재검증했다. Gradle task 옵션 순서 오류도 수정 후 재실행했다. 최종 Java 소스 compile과 test/syncEclipseOutput이 성공했다.

Eclipse bin/main의 **411개 class/resource 파일**을 빌드 출력과 SHA 비교해 누락/차이0을 확인했다. BdaApplication을 기동·재시작하거나 실제 브라우저 화면을 조작하지 않았다. 사용자는 Eclipse에서 `bda - BdaApplication`을 재시작해 [사용 안내](user_guide.md)의 경로를 확인한다.

## 미완료·정지점

이 결과는 전체 G1 승인 또는 실제 Word 출력 완료가 아니다. 현재 실제 원천·역할 binding0이며, 95개 전체 business manifest/DB compile 연결·후보 분류/사유/업무 검토 UI·코드 승인 revision 정책·UNIT 단일 정본·세부 capability/직무분리·매핑 탭 통합이 G1-2에 남아 있다. G1 primary71개 중 완결된 조사/등록 기준3개만 PASS이며 나머지는 NOT_RUN으로 보존했다. 과거 W00 결과는 해당 당시 증거로 유지했고 새로운 DB 접속을 소급 W00 PASS로 만들지 않았다.

G2 typed method/calibration/QC/material·Project/Draft 원자 생성, G3 시험 Word/N행/실제 렌더·좌표, G4 정식 승인/MVR 승계·Audit 비교, G5 사람 UAT/CSV 준비는 아직 진행하지 않았다. 과제 초기화는 이미 완료됐으므로 다음 재개 때 반복하지 않는다.

## 식별·인계

유일 MD hash71e73a400a4c7620e2415393656495430617b8ff9d59d5de8ce1c9f67d510d82 / Word hasha8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473. source `SRC_SHA256:2bcc80e531232c52c33a3aab03aaf6bad8474012cad5bb613f346425742d371f`. Git 없음. 변경/추가23개 파일은 changed_files.csv, 보호·입력 보존은 preservation_check.json, 승인 대상 파일 hash는 submission_manifest.json에 있다.

사용자 추가 지시와 환경은 execution_scope.md/request_observation.json에 기록했다. 사람 업무/QA 승인·승인자 역할/UTC·변경관리 번호는 미제공이다. [인계서](handoff.md)와 [검토 요청](approval_request.md)을 제출하고 **STOP**한다.

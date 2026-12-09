# G1-1 handoff — STOP

기준선 MD v0.7.1 / hash71e73a400a4c7620e2415393656495430617b8ff9d59d5de8ce1c9f67d510d82. Word a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473. source revision `SRC_SHA256:2bcc80e531232c52c33a3aab03aaf6bad8474012cad5bb613f346425742d371f`. Git 없음; changed_files.csv 및 파일 SHA로 고정한다.

사용자가 새 요청에서 단계별 개발·실DB 초기화·local DB를 명시했다(request_observation.json). G1-1 실행 범위를 execution_scope.md에 기록했다. W00 HOLD/과거 결과를 소급 APPROVED로 바꾸지 않았고, 사람 업무/QA 승인·전자서명·변경관리 번호를 만들어내지 않았다.

완료: V44~V46 local 적용, Project/Study/Draft와 연결 행 초기화(무백업), protected28 checksum/trigger66 복원·FK 고아0, baseline template version2 DRAFT 등록,45목차/248블록/95표식/362후보, strict parser·SDT compiler 기반·구조 확인 화면·서버 legacy write 차단·멱등 재조사. 실제 원본 hash 불변. 상세 G1_report.md / local_verification.json / test_results.json.

코드·DDL·데이터 변경은 의도된 G1 범위다. application-local.yaml/공통 application.yaml/launch/project classpath 설정은 그대로다. syncEclipseOutput으로 bin/main 반영; 웹 앱을 기동/재시작하거나 사용자 화면을 조작하지 않았다.

## 현재 정지점과 남은 G1

**G1-1 제출물 REVIEW_READY / 전체 G1 HOLD(미완료)**. 완료된 부분을 전체 gate 통과로 선언하지 않는다. G2로 자동 진행하지 않는다.

1. G1-2: 실제 field catalog/alias/컬럼·FK·기관/담당자/일정 selector·read adapter 검증,95개 실제 binding·48/47 전체 compiled manifest의 DB 보존/버전 연결.
2. G1-2: 후보 분류/위치별 정적 문안·작성 메모 처리와 변경 사유·검토 revision·audit·권한 UI. 정상 고정 문구의 업무 승인은 사람이 수행.
3. G1 나머지: 코드 즉시 ACTIVE 구현→승인 revision eligibility, UNIT 단일 정본/기존 bridge 이관, 기술/업무/QA capability·직무분리와 templates mapping 탭 통합 완료.
4. G1 종료 시험/사람 검토 후 G2 typed method/calibration/QC/material source·template-first atomic Project/Draft. G3 Word output/render, G4 formal workflow/MVR 승계, G5 사람 UAT/CSV 준비는 아직 미실행이다.

재개 시 source·기준선/Word·산출물 hash·지침·실제 migration46와 승인 범위를 확인한다. 삭제는 이미 끝났으므로 재개/일반 build 때 초기화 작업을 반복하지 않는다. 실제 사용자 테스트용 새 과제는 후속 입력 모델/승인 템플릿 조건이 갖춰진 뒤 등록한다.

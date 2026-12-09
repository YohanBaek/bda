# G1-1 실행 범위 및 사용자 지시 추적

현재 단계: G1-1 로컬 초기화 + v0.7.1 템플릿 구조/문법/SDT 검증 기반. 전체 G1의 코드 승인·역할/UNIT 이관·업무 문안 승인까지 완료로 선언하지 않는다.

사용자의 이번 새 요청: “단계별 개발 진행해줘”, “실 DB 변경·초기화도 진행해줘”, “local DB”. 이전에 G1 시작 시 기존 미사용 테이블·Project/Study 데이터 초기화와 복구용 백업 미생성을 지시했다. 이를 **로컬 bda DB의 G1-1 변경/초기화 실행 지시**로 추적한다. 사람 업무/QA 승인·전자서명·운영 전환 승인 기록을 만들어내지 않는다. 접수 시각은 도구 실행 관찰 UTC로만 기록하고 사용자 승인 시각/역할을 추정하지 않는다.

## 환경·보존

workspace D:/WORKSPACE/bda. application-local.yaml을 메모리로 읽되 수정/비밀값 출력하지 않는다. JDBC 대상은 MariaDB의 localhost/127.0.0.1/::1, catalog bda만 허용한다. 외부/운영 호스트·다른 DB는 중단한다. 앱/웹/메일/AI를 실행하지 않고 standalone JDBC CLI로 변경한다. 사용자 직접 화면 확인 원칙을 유지한다.

실 DB 사전 확인: MariaDB11.4.2, V43 적용 성공,141 base tables(과거 CREATE143합집합과 구분). 현재 문서·템플릿 상태는 DRAFT이며 정식 승인/서명/발행 문서가 없는 것을 집계로 확인했다. 기존 V35의 미사용 표3개는 이미 없다. 별도 근거 없는 추가 DROP은 하지 않는다.

기존 Project/Study 및 연결된 초안/시험 snapshot·선택·일정·담당자·출력·참조 감사는 FK별 실제 행 범위를 계산해 초기화한다. 사용자/권한/메뉴·기관·코드/revision/승인 이력·자재/master/lot·독립 AI·일반 공지·과제와 무관한 감사·템플릿 원본/전역 카탈로그를 보존한다. 공유 파일/Blob은 미참조가 된 초기화 대상의 파생 object만 삭제한다. FK 검사를 비활성화하지 않으며, 해당 초안의 불변 DELETE trigger만 잠시 제거하고 원상 복구한다. 단일 DELETE transaction 실패 시 rollback하고 trigger 복구를 확인한다. MariaDB DDL implicit commit 한계를 구분한다. 복구용 데이터 백업은 만들지 않는다.

## 개발·검증

- 기존 template/occurrence/mapping_issue 구조를 확장하는 V44 및 정본 상태·기존 CHECK 호환을 보완하는 V45/V46. 기존 reset 증거의 backup hash 필수를 nullable+명시 backup_mode로 보완하여 가짜 hash 없이 무백업 실행을 기록한다.
- strict scalar/repeat/compound grammar, NFC·동일 문단/셀 및 field 경계 검사, 기존 SDT48/신규 후보47·95개 occurrence·분할 run·반복 8cell 메타데이터 조사.
- 기존 원본을 별도 v0.7.1 계약으로 등록/스캔; 업무 의미 미확인 mapping은 REVIEW_REQUIRED. 원본 및 과거 승인 record를 소급 수정하지 않는다.
- 기존 템플릿 상세에서 v0.7.1 조사 상태/발생 위치·findings를 확인할 수 있는 화면/API. 서비스 권한·원자 저장·audit·idempotency를 기존 기반에 연결한다.
- isolated synthetic DB/순수 OOXML 시험. local실DB는 migration/초기화/등록 전후 보존·FK·trigger·개수·hash만 검증; 사용자 원본값은 보고서 미기록.

G1-1 종료 시 report·AC 결과·증적·미결·handoff·승인 요청을 작성하고 STOP. G2를 자동 시작하지 않는다. W00 원본 산출물/manifest는 수정하지 않는다.

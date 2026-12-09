# G1-2 개발 결과

2026-12-09 KST. v0.7.2 MD 단일 기준, 동일 Word v0.7 및 공식 HTML 정보구조를 적용했다. 사용자 G1-2 개발 요청/재시도로 착수했으며 업무·QA 승인이나 전자서명을 생성하지 않았다.

## 구현

- 문서 템플릿의 **기본정보/매핑 항목/확정 필요/버전 관리**4탭. 기존 V071 조회 경로는 canonical 탭으로 연결하고 일반 legacy 양식 기능은 유지했다. 기존 템플릿 메뉴 권한 사용자는 중복 매핑 메뉴를 숨기고, 기존 mapping-only 조회 사용자의 진입은 유지했다.
- 웹 대상 원본 등록과 초기 스캔을 같은 transaction으로 처리. 재스캔은 명시적·멱등 요청이며 원본을 보존한다. 검색/페이지/발생 위치를 URL로, 저장 후 스크롤 복귀를 UI로 연결했다. 공통 오류 팝업·CSRF·미저장 이탈 확인을 사용한다.
- 실제 source/display column·FK·타입·역할/selector·카탈로그 revision/hash·source fingerprint 확인 후 위치별 **기술 연결 확정**. 모호/미지원/누락 원천은 거부하며 명시 사유/개정·행위자/Audit를 보존한다. 일반 SQL/임의 source 입력을 실행하지 않는다.
- 확인 필요 후보의 원본 위치 조회·분류/근거/사유/개정 저장. STATIC_APPROVED/RESOLVED는 이 기술 검토 경로에서 허용하지 않는다. AUTHOR_NOTE도 원본 삭제/해결 처리가 아니다.
- 실제 source ID와 영속 occurrence ID를 대응해 기존 compiler/storage/compile 테이블에 불변 SDT manifest·작업본을 저장한다. stable field/catalog/source/display/selector/cardinality·검증 hash·source/compiled hash를 고정한다. 동일 정의는 재사용하며 다운로드 때 hash/권한/Audit를 확인한다. 감사 실패 시 저장/컴파일도 rollback된다.
- 기존 mapping-only 조회 권한의 읽기 bridge를 추가했으나 쓰기·원본/작업본 다운로드 권한은 확대하지 않았다. 기술 매핑 확정으로 업무·QA 승인/발행 적격성을 부여하지 않는다.

## DB와 빌드

V47은 기존 binding group의 stable field/catalog FK를 재사용하고 검증 hash/JSON·검토자/시각·사유와 finding 근거 컬럼만 추가한다. 중단 작업의 미적용 SQL 중복본/미사용 verifier를 정리하여 V47을 하나로 유지했다. 데이터 seed/승인/삭제는 없다.

로컬 bda에 V47 적용 완료. 보호27테이블 checksum 전후 동일, 검토 메타데이터9컬럼 확인. 초기 explicit validate가 의도된 미적용47을 거부하여 안전한 코드 `RESOLVED_VERSIONED_MIGRATION_NOT_APPLIED`만 허용하도록 수정했다. 기존 적용 이력 불일치는 계속 거부하며 baseline/repair/clean을 하지 않았다. [local_migration_verification.json](local_migration_verification.json) 참조.

Eclipse 출력 동기화 및 main class/resource hash 비교는 [eclipse_build_check.json](eclipse_build_check.json) 참조. 설정/원본/launch 파일은 그대로이며 앱은 기동/재시작하지 않았다.

## 검증 및 한계

최종 통합 시험 **54건 통과/실패0/생략0**, Eclipse main class/resource **420파일** hash 비교 누락·차이0이다. 관리자/조회자/기존 매핑 조회자의4탭 서버 렌더를 포함했다.

[test_results.json](test_results.json)에 격리 H2/MockMvc/OOXML 시험 결과를 기록한다. 실제 원본95위치/59종을 합성 field ID로 컴파일하여 기존48+신규47 SDT·고유tag·원본불변·재현성/TEST_ONLY를 검증했다. 이는 **실제95개 업무 매핑의 일괄 확정 증거가 아니다.** 기존 actual template와 미확정 상태를 자동 변경하지 않았다.

4탭 화면은 합성 fixture의 서버 렌더/권한 응답으로 확인한다. 실제 브라우저 동작/키보드/상태 복구·실제 Word 페이지는 미검증이며 [uiux_verification.md](uiux_verification.md)에 구분했다. 사용자 직접 확인 방침을 유지한다.

현재 원천/adapter가 없는 항목은 FEATURE_MISSING/REVIEW_REQUIRED로 남는다. 실제95개 의미 매핑·업무 분류/승인, 세부 capability/자기 승인·코드 승인 revision/UNIT 정본은 전체 G1 잔여다. 일반 작성2영역은 G2, 실제 Word 페이지/값 치환·반복 출력은 G3, 업무 승인/MVR 승계·전체 비교는 G4다. 새 compile은 관리자 TEST_ONLY 작업본이며 기존 writer 출력 엔진을 자동 활성화하지 않는다.

**G1-2 기술 기능 제출 / 전체 G1 HOLD.** 사용 안내와 다음 범위를 제출하고 정지한다. G2로 자동 진행하지 않는다.

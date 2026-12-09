# 시약·기기 W00 증거 판정

소유자: 개발 담당. 브라우저 캡처와 실제 로그인/화면 조작은 사용자 확인 범위이므로 미수행이다. `IMPLEMENTED_E2E_VERIFIED`는 아래에 명시한 API·DB·Word 자동 시험 범위만 뜻하며 운영 승인이나 전체 UX 통과가 아니다.

| ID | 변경 전 | 변경 후 / 증거 | 남은 항목 |
|---|---|---|---|
| TBL032-W00-01 마스터 CRUD | PARTIAL: CRUD·개정 존재, 실제 데이터 0건 | IMPLEMENTED_E2E_VERIFIED(API/DB): `ResourceCatalog`, `ResourceController`, `DocumentResourceTest`, `StudyCollectionTest`; 이미지 마스터 7개 실제 등록 | 사용자 실제 화면 확인 |
| TBL032-W00-02 과제 사용 연결 | PARTIAL: 문서별 선택만 존재 | IMPLEMENTED_E2E_VERIFIED(API/DB/Word): `StudyCollections`, `bda_study_resource_set/use`, `/studies/documents/{document}/collections/{role}`; 같은 과제 초안 간 공유·권한·포함 목록 출력 시험 | 실제 다중 사용자 업무 UAT |
| TBL032-W00-03 출력 8개 열 | PARTIAL: Lot 필수/모델·호기 합성, 일부 override | IMPLEMENTED_E2E_VERIFIED: 8개 고정 열, 마스터/Lot 개정·과제 override·VALUE/UNSET·원문 '-' 보존. 기기 모델은 호기 자동 결합 없음 | 승인된 NOT_APPLICABLE 정책 |
| TBL032-W00-04 Word 컬렉션 매핑 | PARTIAL: 헤더 기반 범용 연결 코드, DB 등록 0건 | IMPLEMENTED_E2E_VERIFIED: 의미 구역+헤더 fingerprint+OOXML 경로+원본 해시와 열 ID/카탈로그 고정. 2개 실제 템플릿에 4개 표 연결 등록 | 정식 양식 승인/변경관리 |
| TBL032-W00-05 행 렌더러 | PARTIAL: 첫 예시 행 반복, 범용 경계/NA 처리 차이 | IMPLEMENTED_E2E_VERIFIED: canonical 1행, 예시 제거, 선택 N행, 0행 머리글만, 1/2/3/4/5행 시험·첫/끝 테두리 보존 | 이후 장의 반복은 보류 |
| TBL032-W00-06 작성 UX | PARTIAL: 별도 자재 입력 화면 | PARTIAL: 같은 목차의 dialog/iframe에서 검색·추가·수정·제외·순서 이동, 부모 미저장 입력·스크롤 유지 JS 시험, 실제 출력값 표 제공 | 실제 브라우저 UAT, 실제 Word 페이지/행 양방향 강조·추가 요청 UI |
| TBL032-W00-07 스냅샷·감사 | PARTIAL: 기존 문서별 스냅샷/감사 존재 | PARTIAL: 과제 목록·행 개정, 필드 상세 N:1 감사, 롤백·낙관 잠금, 이전 입력 스냅샷 보존 시험 | 정식 승인→MVR 컬렉션 승계·전체 Audit Trail 검색/변경 대비표 |
| TBL032-W00-08 오류·E2E | PARTIAL: 기존 일반 반복 시험 | PARTIAL: 실제 DOCX 5/4/0행 및 기기 1/2/3행, 4열/순서/값·원문/표식·잘못된 사전/권한·CSRF·감사 실패 검증 | 전체 UI 및 공식 문서 적격성 시험 |

소스 증거 경로·줄은 [inventory](source-inventory.json), 실제 DB 객체/건수는 [db-asis](db-asis.json), 등록 후 값/ID는 [registration](../../v032-collections/registration.json), 출력/행 대응은 [Word 증거](../../v032-collections/word-output-evidence.json), 최종 시험·파일 동기화는 [verification](../../v032-collections/verification.json)을 참고한다. 접근 가능했던 기능을 UNVERIFIABLE로 숨기거나 미수행 브라우저 검증을 PASS로 기록하지 않았다.

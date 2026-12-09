# v0.3.2 시약·기기 현행 조사

기준일: 2026-12-03. 대상은 사용자 제공 `BDA_v0.3.2_Standalone_Final_Reagent_Equipment_Template_Mapping_AsIs_Verification.md`의 제한형 시약·기기 표와 현재 물질·시약·기기 메뉴다. 첨부 문서의 광범위한 후속 요구사항을 이번 단계에서 모두 완료한 것으로 간주하지 않는다.

## 조사 결과

기존 마스터는 `ResourceCatalog`와 `/admin/document-resources`, 물질/Lot은 `bda_resource`, `bda_resource_revision`, `bda_resource_lot`, `bda_resource_lot_revision`에 구현돼 있었다. 기존 `DocumentResources`는 **문서별** 선택을 `bda_document_resource`에 저장했다. `WordTableProgram`에는 4열 반복과 예시 행 복제 기능이 있었으나 과제 공용 사용 목록·포함 여부·의미 구역 allowlist·8개 열의 불변 ID 연결·빈 목록 정책은 v0.3.2와 차이가 있었다.

읽기 전용 실제 DB 조사에서는 스키마 V40, 마스터/Lot/선택/과제/문서/템플릿/Word 매핑·컴파일 모두 0건이었다. [DB 원본 조사](db-asis.json)를 참고한다. 새로 초기화하거나 이전 데이터를 삭제하지 않았다. Git 저장소가 없으므로 커밋 SHA 대신 [소스 경로·줄·해시](source-inventory.json)를 기록한다.

## 재사용과 확장

| 영역 | 처리 |
|---|---|
| 물질·시약·기기 마스터 / Lot | 기존 테이블·등록 서비스·개정·상태·삭제 보호 재사용 |
| 분석 표준품·농도 및 기존 문서 자재 | 기존 문서별 저장과 과거 스냅샷 유지 |
| 과제 시약·기기 사용 목록 | 기존 구조는 문서 소유이므로 `bda_study_resource_set/use`로 과제 소유를 추가. 시약/기기별로 중복 마스터나 별도 장비 테이블을 만들지 않음 |
| 사용 이력 | 기존 `bda_document_resource_history` 재사용 |
| 컬렉션 매핑 | 기존 `bda_word_program_map.collection_json` 확장. 별도 중복 template collection 테이블 없음 |
| 문서 표 행 기준 | 기존 입력 스냅샷의 `phase1Resources.studyCollections` 확장. 별도 collection snapshot 정본 테이블 없음 |
| 실행 정책 | 새 설정은 `MVP_COLLECTION_032`. 과거 `LEGACY_V021` 정의/파일은 보존. 새 정책은 범용 조건·반복 실행을 거부 |
| 검증 | H2·MockMvc·Node와 실제 MariaDB 등록/읽기 확인 및 Word 읽기 전용 렌더. BdaApplication 재시작·브라우저 조작은 실시하지 않음 |

DB 변경과 등록은 [V41 결과](../../v032-collections/db-apply-verification.json), [실제 등록 증적](../../v032-collections/registration.json)으로 구분했다. 사용자 요청에 따라 이미지의 7개 마스터와 시험 템플릿/매핑을 명시적으로 등록했다. 과제·문서·사용 행이나 가짜 Lot을 만들지 않았다. 복구용 백업도 생성하지 않았다.

현행 판정과 남은 항목은 [8개 조사 항목](BDA_REAGENT_EQUIPMENT_ASIS_EVIDENCE.md), [RTM](BDA_REAGENT_EQUIPMENT_GAP_RTM.md)에 기록한다. 실제 화면의 최종 사용성·Word 페이지 위치 연동·QA 적격성 평가는 자동 시험으로 대체하지 않는다.

# V41 추가·확장 테이블의 논리명

UUID는 기존 시스템과 같은 `VARCHAR(36)`을 사용한다. 시각은 UTC로 기록한다. 기존 마스터·문서 자재·감사·스냅샷 테이블은 재사용한다.

| 테이블 | 한글 논리명 | 소유 범위 |
|---|---|---|
| `bda_study_resource_set` | 과제 시약·기기 목록 개정 | Study + 시약/기기 구분 |
| `bda_study_resource_use` | 과제 시약·기기 사용 목록 | Study + 개별 사용 행 |

| 테이블 | 컬럼 | 한글 컬럼명 | 주요 제약 |
|---|---|---|---|
| 목록 개정 | `study_id` | 과제 Study ID | PK, Study FK |
| 목록 개정 | `role_code` | 자재 구분 | PK, REAGENT/EQUIPMENT |
| 목록 개정 | `row_revision` | 목록 개정 | 낙관적 잠금 |
| 사용 목록 | `use_id` | 사용 행 ID | PK |
| 사용 목록 | `study_id`, `role_code` | 과제 Study ID, 자재 구분 | 목록 개정 복합 FK |
| 사용 목록 | `usage_key` | 사용 식별 키 | 같은 과제·구분 내 유일 |
| 사용 목록 | `resource_id`, `resource_revision_id` | 마스터 ID, 선택 마스터 개정 ID | 마스터 개정 복합 FK |
| 사용 목록 | `lot_id`, `lot_revision_id` | 선택 Lot ID, Lot 개정 ID | 선택 항목, 복합 FK |
| 사용 목록 | `display_order` | 표시 순서 | 양수, 포함 행 1..N 정렬 |
| 사용 목록 | `include_in_document` | 문서 포함 여부 | BOOLEAN |
| 사용 목록 | `usage_state` | 사용 상태 | ACTIVE/INACTIVE |
| 사용 목록 | `row_revision` | 사용 행 개정 | 낙관적 잠금 |
| 사용 목록 | `content_json`, `content_hash` | 보존 출력값·원천 정보, 내용 해시 | 열별 상태/문자/원천/override 보존 |
| 사용 목록 | `source_document_id` | 최초 선택 문서 ID | 문서 FK, 사용 목록의 소유자는 Study |
| 사용 목록 | `created_by`, `created_at_utc` | 등록자, 등록 UTC | 사용자 FK |
| 사용 목록 | `updated_by`, `updated_at_utc` | 최종 수정자, 수정 UTC | 사용자 FK |

| 기존 테이블 확장 | 컬럼 | 한글 컬럼명 / 목적 |
|---|---|---|
| `bda_word_program_config` | `execution_policy` | 실행 정책 — 새 설정 MVP_COLLECTION_032, 이전 설정 LEGACY_V021 |
| `bda_word_program_map` | `collection_json` | 표 컬렉션 연결 명세 — 의미 키·헤더 지문·경로·원본 해시·8개 열 ID/사전 개정 |
| `bda_document_template` | `test_enabled` | 시험용 양식 표시 |
| `bda_resource_revision.content_json` | `specification`, `source_reference` | 시약 규격, 등록 근거 — 기존 개정 JSON 내 속성 |
| 기존 입력 스냅샷 | `phase1Resources.studyCollections` | 당시 과제 사용 행·포함 순서·값·원천·개정 — 새 정본 테이블 없음 |

공식 감사는 기존 `ba_audit_events` + `bda_audit_change`를 사용하며, 필드의 안정 ID와 변경 전후 값을 N:1로 저장한다. 사용 이력은 기존 `bda_document_resource_history`를 재사용한다. 업무 저장과 감사 실패는 함께 롤백된다.

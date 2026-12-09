# V43 실제 Word 페이지 미리보기 테이블 정의

추가 테이블과 기존 렌더 테이블의 추가 컬럼이다. 기존 XML 매핑·Field ID·매핑 버전은 수정하지 않는다. 원본 자료는 기존 `bda_storage_object`에 보존한다.

| 물리 테이블명 | 한글 논리명 | 역할 |
|---|---|---|
| `bda_template_render_snapshot` | Word 페이지 생성 작업·기준 기록 | 기존 테이블 확장, 파일·문서 소속·작업 상태·결과 무결성 |
| `bda_template_render_page` | Word 실제 페이지 | 기존 테이블 확장, PNG 저장 객체와 실제 이미지 크기 |
| `bda_word_preview_target` | Word 미리보기 표식 | 스냅샷별 불변 표식 ID와 원문 위치·확인 상태 |
| `bda_word_preview_box` | Word 미리보기 표시 영역 | 표식별·페이지별 실제 좌표, 한 표식의 여러 줄·여러 페이지 지원 |

## Word 페이지 생성 작업·기준 기록 추가 컬럼

| 물리 컬럼명 | 한글 논리명 | 형식·의미 |
|---|---|---|
| `source_mode` | 보기 기준 구분 | VARCHAR(16), SOURCE / WORKING / OUTPUT |
| `source_object_id` | 기준 Word 파일 ID | VARCHAR(36), 저장 객체 FK |
| `source_compile_id` | 시험용 작업본 생성 ID | VARCHAR(36), 작업본 FK, 해당 시만 |
| `source_output_id` | 문서 출력 ID | VARCHAR(36), 보존 출력 FK, 해당 시만 |
| `source_document_id` | 과제 문서 ID | VARCHAR(36), 문서 FK, 해당 시만 |
| `request_key` | 범위별 캐시 식별 해시 | VARCHAR(64), 템플릿·구분·문서·출력·파일·해시·엔진 기준 |
| `requested_by` | 생성 요청자 | VARCHAR(50), 사용자 FK |
| `job_state` | 페이지 생성 작업 상태 | VARCHAR(16), LEGACY / QUEUED / RUNNING / READY / FAILED |
| `worker_token` | 작업자 소유 토큰 | VARCHAR(36), 중단·재시작된 작업의 뒤늦은 게시 차단 |
| `progress_pages` | 처리 완료 페이지 수 | INT |
| `page_count` | 전체 페이지 수 | INT |
| `error_code` | 실패 분류 코드 | VARCHAR(60), 내부 상세·파일 경로는 화면에 노출하지 않음 |
| `error_message` | 한글 실패 안내 | VARCHAR(300) |
| `heartbeat_at_utc` | 작업 생존 확인 시각 | TIMESTAMP, UTC |
| `completed_at_utc` | 작업 완료 시각 | TIMESTAMP, UTC |
| `pdf_object_id` | 링크 제거된 PDF 파일 ID | VARCHAR(36), 저장 객체 FK |
| `manifest_json` | 페이지·해시·렌더 근거 명세 | LONGTEXT, 페이지별 그림·좌표 해시 포함 |
| `manifest_hash` | 명세 SHA-256 | VARCHAR(64) |

기존 `source_sha256`은 기준 Word 파일 해시, `render_engine_version`은 실제 엔진 버전이다. 기존 `state`와 과거 렌더 데이터는 보존한다. 대기열 `(job_state,created_at_utc)`, 캐시 `(request_key,job_state)` 인덱스를 추가했다.

## Word 실제 페이지 추가 컬럼

| 물리 컬럼명 | 한글 논리명 | 형식 |
|---|---|---|
| `image_width` | 페이지 그림 너비 | INT, 픽셀 |
| `image_height` | 페이지 그림 높이 | INT, 픽셀 |

기존 PK는 `(render_snapshot_id,page_index)`이며 페이지 인덱스는 0부터 시작한다.

## Word 미리보기 표식

| 물리 컬럼명 | 한글 논리명 | 형식·제약 |
|---|---|---|
| `render_snapshot_id` | 페이지 생성 기준 ID | VARCHAR(36), PK·생성 기준 FK |
| `target_key` | 원본 위치별 표식 ID | VARCHAR(64), 복합 PK |
| `story_part` | 원문 XML 파일 영역 | VARCHAR(150), 본문·머리글·바닥글 |
| `target_kind` | 표식 종류 | VARCHAR(24) |
| `source_path` | 원문 XML 위치 경로 | VARCHAR(1000) |
| `location_state` | 실제 위치 확인 상태 | VARCHAR(24), LOCATED / UNLOCATED |
| `location_message` | 위치 확인 안내 | VARCHAR(300) |

## Word 미리보기 표시 영역

| 물리 컬럼명 | 한글 논리명 | 형식·제약 |
|---|---|---|
| `render_snapshot_id` | 페이지 생성 기준 ID | VARCHAR(36), 복합 PK |
| `target_key` | 표식 ID | VARCHAR(64), 복합 PK·표식 복합 FK |
| `page_index` | 실제 페이지 인덱스 | INT, 복합 PK·페이지 복합 FK |
| `ordinal` | 같은 페이지 안의 표시 영역 순번 | INT, 복합 PK |
| `box_x` | 왼쪽 시작 좌표 비율 | DECIMAL(9,6) |
| `box_y` | 위쪽 시작 좌표 비율 | DECIMAL(9,6) |
| `box_width` | 표시 영역 너비 비율 | DECIMAL(9,6) |
| `box_height` | 표시 영역 높이 비율 | DECIMAL(9,6) |

좌상단 원점, 0~1 비율이며 시작점≥0, 너비·높이>0, 끝점≤1 CHECK를 적용한다. PDF 회전·잘라내기 영역을 반영한 실제 표시 좌표다. XML 매핑의 출력 위치를 페이지 번호로 대체하지 않는다.

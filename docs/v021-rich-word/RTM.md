# 문안 Word 연결·서식 출력 수용 기준

| 요구사항 | 구현 및 자동 검증 |
|---|---|
| 네 문안의 개별 연결 | `WordProgramSource` / `WordProgramService`, 4개 고유 SDT·불변 ID·필드 사전 개정 확인 |
| 잘못된 의미 연결 차단 | `RichWordProgram.requireSlot`, 책갈피의 전체/부분·목적/방법 불일치 거부 |
| 누락 슬롯과 범위 통제 | 미연결 문안 슬롯의 부분 컴파일 거부, 잘못된 문법·생체시료 범위 거부 |
| 기존 양식 구조 지원 | run 분할·표 셀·기존 인라인/블록 SDT·문단 바깥 책갈피, 문단 속성 보존 |
| 원본·V1/V2 보존 | V39→V40 보존 시험, 기존 V2 정의 JSON·해시·컴파일 bytes 동일 |
| Word 내부 식별정보 | 개별 고유 태그와 custom XML 메타데이터, 동일 입력의 결정적 bytes, POI 패키지 열기 |
| 저장된 문안·서식 출력 | `RichWordText`, 5개 marks·줄바꿈·탭·20,000자·기본 글꼴 및 문단/표 보존 |
| 재조회·재치환 금지 | 입력 스냅샷만 사용, literal 표식 보존·잔여 슬롯과 구별, FIELD_REF가 남은 치환 AST 거부 |
| 개정·무결성 검사 | Field ID·파서·원천 기록·연결 개정과 AST/문자열 일치 검사, 이전 입력/작업본 변경 없음 |
| 전체/부분 조건 유지 | 상위 조건 콘텐츠 컨트롤 보존, 제외된 영역의 미입력 문안은 요구하지 않음 |
| 원자 저장·보안 | 잘못된 ID/사전 개정에서 연결 및 목차 링크 롤백, WRITE/CSRF 검사, 한국어 화면 MockMvc |
| DB 불변성 | 문안 ID·사전 복합 FK/필수 검사, 컴파일 UPDATE/DELETE 금지, 오염된 새 컴파일도 런타임 해시 검사 |
| 실제 DB 보존 | V40만 적용, 기존 136개 테이블 2,549행 비교, 업무 재등록·백업 없음 |

주요 시험: `RichWordProgramTest` 10건, `RichWordIntegrationTest` 7건과 기존 `WordProgramTest`, `WordProgramEngineTest`, 전체 회귀 시험. H2·MockMvc·Node 및 MariaDB 스키마 검증을 사용한다. 실제 Word 페이지/브라우저 확인은 실시하지 않는다.

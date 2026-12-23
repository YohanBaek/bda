# BDA 데이터 초기화 및 기본 데이터 등록

현재 소스의 MariaDB V59 구조를 기준으로 작성했다. 이 SQL 세트로 기존 과제·문서 데이터를 초기화하거나 빈 DB에 같은 구조를 만들 수 있다.

## SQL 편집기에서 과제·문서 초기화

SQL 편집기에서 `00_reset_project_documents.sql` 파일을 연다. 파일 상단의 `USE`와 `SET` 예시 두 줄에서 `--`를 지우고 두 곳의 `bda_rebuild`에 실제 초기화 대상 스키마 이름을 입력한다. 편집기의 전체 스크립트 실행 기능으로 파일을 실행한다. 대상 DB를 사용하는 애플리케이션의 쓰기 작업은 실행 전에 중지한다.

```sql
USE bda_rebuild;
SET @bda_target_schema = 'bda_rebuild';
```

`SOURCE`와 `DELIMITER`는 클라이언트에서 해석하는 명령이다. `SOURCE`를 쿼리로 전송하거나 편집기가 `DELIMITER`를 서버에 그대로 전달하면 1064가 발생한다. 편집기가 `DELIMITER`를 처리할 수 없는 경우 아래 명령줄 실행 방법을 사용한다.

- 과제, Study, 템플릿, 계획서·보고서 버전, 문서에 연결된 매핑, 스냅샷, 검토·승인 이력과 저장 파일을 지운다. 사용자, 기관, 코드, 자재 마스터와 공통 감사·접속 기록은 유지한다. 감사 상세와 코드 검토 이벤트에서는 삭제 대상 과제·문서에 연결된 행만 제거한다.
- 기존 코드에서 제거 대상으로 확인된 `bda_sample_collection_timepoint`, `bda_sample_logistics`, `bda_template_release_test`가 있으면 삭제한다. `vw_bda_analysis_code_usage`는 분석 조건 코드의 사용처 조회에 필요하다.
- 과제·문서 이력과 보관 파일에 대한 `DELETE` 트리거 27개를 제거한다. 승인 상태 검증과 `INSERT`·`UPDATE` 트리거, 외래 키, 필드·코드 마스터의 삭제 보호는 유지한다.
- MariaDB에서 트리거와 구형 테이블을 제거하는 DDL은 즉시 확정된다. 과제·문서 데이터 삭제 중 오류가 발생하면 행 삭제는 트랜잭션 단위로 롤백된다. 스크립트는 완료 시 남은 과제·Study·템플릿 수를 표시한다.

## SQL 편집기에서 빈 DB 생성

```sql
CREATE DATABASE bda_rebuild CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

`01_create_schema.sql`, `02_insert_defaults.sql` 순서로 파일을 연다. 각 파일의 맨 위에 위 초기화 절차처럼 대상 DB를 지정하는 `USE`와 `SET` 두 줄을 넣고 전체 스크립트를 실행한다.

기본값은 문서 유형·상태, 메뉴, 코드와 필드 카탈로그를 포함한다. 사용자 계정, 기관·자재 마스터, 새 과제 및 Study는 실제 값으로 등록한다. 빈 DB에서는 첫 관리자 계정을 등록하고 비밀번호 변경을 마친 뒤 양식 등록 스크립트를 사용할 수 있다.

## MVP 기본 양식 초안 등록

기존 DB를 초기화했거나 새 DB에 기본값을 넣은 후 `03_insert_mvp_draft_template.sql` 파일을 연다. 파일 상단의 아래 세 줄에서 `--`를 지우고 대상 DB와 활성 시스템 관리자 아이디를 지정한다. 같은 연결에서 전체 스크립트를 실행한다.

```sql
USE bda_rebuild;
SET @bda_target_schema = 'bda_rebuild';
SET @bda_template_actor = 'admin';
```

`BDA_MVP_Template_v1.0_한글별칭_표준물질구분수정.docx`와 원본 검사·표식 조사 결과를 MVP 양식 버전 1의 초안으로 등록한다. 매핑 검토와 양식 승인은 시스템에서 진행한다.

등록 작업은 `EXECUTE IMMEDIATE` 한 문장에 들어 있으며 `DELIMITER` 설정 없이 실행할 수 있다. 양식 ID를 생성하는 구문과 각 `INSERT`가 같은 트랜잭션에서 실행된다. 개별 `INSERT`를 따로 실행하면 해당 구문의 로컬 변수를 참조할 수 없다.

## 백업 복원 후 문서 이력 구조 보완

복원 후 `related_submit_event_id` 또는 `output_storage_object_id`에 대한 `1054 Unknown column`이 발생하면 `04_repair_restored_document_history.sql`을 연다. 대상 DB에 대한 BDA 쓰기 작업을 중지하고, 상단 두 줄의 주석을 풀어 복원 대상 DB 이름을 지정한다. 같은 SQL 세션에서 파일 전체를 실행한다.

현재 작성 화면이 사용하는 V59 문서 이력 컬럼·제약과 보관 파일·제출 스냅샷의 수정 방지 트리거를 보완한다. 기존 과제, 문서, 검토·승인 행과 Flyway 이력은 그대로 둔다. 복원본에 보관 DOCX 연결값이 없으면 비워 둔다. MariaDB DDL은 각 단계에서 확정되며, 중간에 오류가 발생한 경우 원인을 해결한 뒤 같은 파일을 다시 실행할 수 있다.

결과에서 `document_history_columns`와 `history_update_guards`가 각각 `2`인지 확인한다.

## MariaDB 명령줄에서 파일 실행

`mariadb.exe`로 연결한 뒤 `MariaDB [...]>` 프롬프트에 입력한다. `bda_rebuild`는 실제 작업 대상의 스키마 이름으로 바꾼다.

```text
USE bda_rebuild;
SET @bda_target_schema = 'bda_rebuild';
SOURCE D:/WORKSPACE/bda/scripts/sql/rebuild/00_reset_project_documents.sql
```

빈 DB를 생성하는 경우 대상 DB를 만든 뒤 같은 방법으로 `01_create_schema.sql`과 `02_insert_defaults.sql`을 차례로 불러온다. 양식 등록 시 `SET @bda_template_actor = 'admin';`으로 등록자를 지정한 다음 `03_insert_mvp_draft_template.sql`을 불러온다.

## 검증 결과

격리된 MariaDB 11.4.2에서 빈 DB 생성, 기본값 INSERT, 기존 삭제 트리거가 있는 과제·문서의 초기화와 재실행을 확인했다. MVP 양식 초안을 두 번 등록해도 행이 중복되지 않았고, 원본 SHA-256과 조사된 표식 109곳을 확인했다. 실제 BDA DB에는 적용하지 않았다.

문서 이력 보완 SQL도 같은 버전의 격리 DB에서 확인했다. V59 문서 이력 컬럼이 없는 스키마에서 오류 `1054`를 재현했고, 보완 후 기존 검토 기록 조회, 검토 회수의 이전 제출 건 연결, 제출 스냅샷 수정 차단, 스크립트 재실행을 검증했다.

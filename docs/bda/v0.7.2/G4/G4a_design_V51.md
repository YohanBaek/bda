# G4-a 설계안 — 검토·승인 상태와 승인 스냅샷 (V51 필요, 2026-12-14)

상태: **설계안. V51 승인 전이라 코드는 만들지 않았다.** 사용자 선택 "설계만 더 다듬기"(2026-12-14): V51은 만들지 않고 승인 기능은 보류한다. 승인자 자격은 사용자 선택(2026-12-14) **(가) 과제 담당자 중 분석책임자**로 확정.

 사용자 선택 "G4-a만 먼저"(2026-12-13)에 따른 범위다. G4-b(공식 승계)·G4-c(감사·비교·내보내기)는 포함하지 않는다.

## 0. 구현 현황 (2026-12-14, 사용자 선택 "V51 만들고 G4-a 시작", C1~C5 기본안 확정)

- 구현: `V51__document_review_approval`(Java migration), `DocumentApprovalSqlGuard`(H2), `DocumentApprovalPolicy`, `DocumentApprovalService`, `ApprovalReadiness`/`StrictApprovalReadiness`, 작성 화면 상태·버튼, 실행 계정 SELECT·INSERT 권한. 커밋 4e25d09(로컬 WIP).
- 설계와 다른 점:
  - 승인 시각 `approved_at_utc`는 TIMESTAMP가 아니라 hash에 넣은 ISO 문자열 그대로(VARCHAR(20)) 저장한다. 세션 시간대와 무관하게 hash를 다시 검증하기 위해서다.
  - 검토 이력에 `snapshot_id`·`compile_id`를 둔다. 검토 요청 시점에 입력값과 작업본을 고정하고, 승인은 그 고정본으로 렌더한다.
  - 필드 카탈로그 개정은 템플릿 매핑에 쓰인 개정 id 전체(`field_catalog_revision_ids`, 쉼표 구분)를 기록한다.
  - 승인 DOCX는 저장하지 않고 hash만 남긴다(보관 위치 미정, `STORE_APPROVED_DOCX=false`).
  - 완성도 검사: 렌더 결과에 BLOCKED·UNSET이 하나라도 있으면 검토 요청·승인을 거부한다(`DOCUMENT_INPUT_INCOMPLETE`).
  - "마지막 저장자": 감사 기록에서 이 문서의 가장 최근 편집 행위자(스냅샷·시험 렌더·검토 행위 제외, 같은 시각이면 모두).
- C1(분석책임자 여러 명): 기존 역할 정책(V33 `bda_project_role_policy`)이 분석책임자 활성 지정을 과제당 1명으로 제한하므로 실제로는 1명이다.
- **발견(확인 필요)**: 과제 담당자로 지정돼도 문서 접근 권한(과제 생성자·`bda_study_members`·시스템 관리자)은 생기지 않는다. 분석책임자가 생성자나 관리자가 아니면 문서를 열 수 없어 승인할 수 없다. 테스트에서는 `bda_study_members`에 직접 넣었다. 접근 규칙을 바꾸는 것은 권한 결정이라 손대지 않았다.

## 1. 기존 테이블·컬럼으로 되는 것과 안 되는 것

| 필요한 것 | 기존 구조 | 판단 |
|---|---|---|
| 문서 상태 | `bda_study_document.status` + 코드표 `bda_document_status`(DRAFT, REVIEW, APPROVED, SUPERSEDED, WITHDRAWN) | **재사용 가능.** 명세 IN_REVIEW=REVIEW, DOCUMENT_APPROVED=APPROVED로 대응. REJECTED는 상태가 아니라 "REVIEW→DRAFT + 사유" 이벤트로 둔다. |
| 승인 전 수정 차단 | 서비스가 이미 DRAFT일 때만 저장(`DocumentService` 152행 등) | 화면·서비스 경로는 재사용 가능 |
| 승인 당시 입력값 고정 | `bda_document_snapshot`(content_json, sha256, 문서+draft_revision 유일) | 값 고정은 재사용 가능. 다만 이 행이 "승인본"이라는 표시, 승인자·UTC가 없다. |
| 승인 기록(승인자, UTC, 템플릿 버전, 매핑 컴파일·manifest hash, 필드 카탈로그 개정, 과제 개정, 출력 파일 hash) | 저장할 컬럼·테이블 없음 | **새 테이블 필요** |
| 검토 이력(제출·반려 사유·승인) | `ba_audit_events`에 남길 수는 있음 | 감사 기록만으로는 "이 문서의 공식 승인본"을 조회·검증하기 어렵다. 전용 이력 테이블 권장 |
| 승인본 직접 수정·삭제 차단(DB 수준) | `bda_study_document`·`bda_document_snapshot`에 해당 트리거 없음 | **트리거 필요(migration)**. 서비스 검사만으로는 DB 직접 수정을 막지 못한다. |

결론: 상태 값은 기존 것으로 충분하지만, **승인 스냅샷 기록과 승인본 불변 보장에는 V51이 꼭 필요하다.** 승인 기록 없이 상태만 APPROVED로 바꾸면 근거 없는 승인 문서가 생기므로, 상태 전환만 먼저 만드는 것도 하지 않았다.

## 2. V51 제안 (적용은 사용자)

```sql
-- 검토 이력: 제출·반려·승인·철회. 수정·삭제 불가.
CREATE TABLE bda_document_review_event(
 event_id VARCHAR(36) PRIMARY KEY,
 document_id VARCHAR(36) NOT NULL REFERENCES bda_study_document(document_id),
 action VARCHAR(12) NOT NULL,            -- SUBMIT / REJECT / APPROVE / WITHDRAW (CASE 형식 CHECK)
 from_status VARCHAR(16) NOT NULL REFERENCES bda_document_status(code),
 to_status VARCHAR(16) NOT NULL REFERENCES bda_document_status(code),
 draft_revision BIGINT NOT NULL,
 actor VARCHAR(50) NOT NULL REFERENCES users(user_id),
 reason VARCHAR(1000) NOT NULL DEFAULT '',
 created_at_utc TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP);

-- 공식 승인 스냅샷: 문서 버전당 1건. 수정·삭제 불가.
CREATE TABLE bda_document_approval(
 approval_id VARCHAR(36) PRIMARY KEY,
 document_id VARCHAR(36) NOT NULL UNIQUE REFERENCES bda_study_document(document_id),
 snapshot_id VARCHAR(36) NOT NULL REFERENCES bda_document_snapshot(snapshot_id),
 snapshot_sha256 VARCHAR(64) NOT NULL,
 template_id VARCHAR(36) NOT NULL, template_sha256 VARCHAR(64) NOT NULL,
 compile_id VARCHAR(36) NOT NULL, manifest_sha256 VARCHAR(64) NOT NULL,
 field_catalog_revision_id VARCHAR(36) NOT NULL,
 project_revision_no BIGINT NOT NULL, project_snapshot_sha256 VARCHAR(64) NOT NULL,
 output_docx_sha256 VARCHAR(64) NOT NULL,
 output_object_id VARCHAR(36) NULL,        -- §7 (1)안이면 bda_storage_object FK
 approver_assignment_id VARCHAR(36) NOT NULL REFERENCES bda_project_user_assignment(assignment_id), -- 승인 근거(분석책임자 지정)
 policy_json TEXT NOT NULL,              -- 승인 당시 적용한 규칙(단계 수, 자기 승인 금지, 재인증 여부)
 approved_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 approved_at_utc TIMESTAMP NOT NULL,
 approval_sha256 VARCHAR(64) NOT NULL);  -- 위 값 전체의 hash(변조 탐지)
-- 권한 체계는 바꾸지 않는다: system_action_types·capabilities에 APPROVE를 추가하지 않는다.
```

트리거와 권한은 §6, 승인 hash 구성은 §8을 따른다. 기존 행·데이터는 바꾸지 않는다(기존 문서는 현재 상태 유지).

## 3. 동작

1. **검토 요청**(작성자 또는 문서 작성 권한자, studies WRITE): DRAFT → REVIEW. 미해결 필수 항목·표식이 있으면 거부(G3 검사 재사용). 이후 저장은 기존 DRAFT 검사로 막힌다.
2. **반려**(승인자 자격자, §5.3): REVIEW → DRAFT, 사유 필수, draft_revision+1. 이력 보존.
3. **승인**(승인자 자격자, §5.3): REVIEW → APPROVED. 한 transaction에서:
   - 현재 draft 스냅샷 고정(없으면 생성), 최신 검증 컴파일(`latestForDocument`)·manifest hash, 필드 카탈로그 개정, 과제 개정 번호·hash 수집
   - 고정 스냅샷으로 DOCX를 렌더해 파일 hash 기록(보관 위치 후보는 §7)
   - `bda_document_approval`·검토 이력·`ba_audit_events`(APPROVE) 원자 저장. 실패하면 전체 롤백.
4. **화면**: 작성 화면 상단에 상태 배지와 [검토 요청]/[반려]/[승인] 버튼(권한별 표시). 승인 문서는 읽기 전용 + 승인 정보(승인자·UTC·hash).
5. **TEST_ONLY 구분**: 기존 P1 내부 확정(`DATA_APPROVED` 성격)과 공식 APPROVED를 화면·코드에서 분리 표시(CORE03-AC-06).
6. 이번 범위에서 `ApprovedPlanEligibility`의 OPERATIONAL 거부는 그대로 둔다(공식 승계는 G4-b).

## 4. 기본안 — 한 곳(`DocumentApprovalPolicy`)에 모아 바꾸기 쉽게

| 항목 | 기본안 | 상태 |
|---|---|---|
| 승인 단계 | 승인자 1단계 | **확정**(2026-12-14 지시) |
| 자기 승인 | 금지(작성자·마지막 수정자 ≠ 승인자) | **확정** |
| 재인증 | 하지 않음. 승인 기록만 남김(전자서명 아님) | **확정** |
| 승인자 자격 | (가) 과제 담당자 중 분석책임자(§5.3) | **확정**(사용자 선택) |
| 승인 DOCX 보관 위치 | 미정. §7 후보 중 선택 | **확인 필요** |


## 5. 승인자 자격 — **(가) 확정** (아래 5.2는 선택 당시 비교 기록)

### 5.1 현재 권한 구조 (코드 확인)

- 화면·기능 권한은 `FoundationService.require(actor, menu, action)`(foundation/FoundationService.java 62행) 한 곳에서 검사한다.
  - 먼저 메뉴별 허용 동작 목록 `capabilities(menu)`(245행)에 그 동작이 있어야 한다. `studies`는 VIEW·WRITE만 허용한다.
  - 다음으로 사용자 계정 상태, `system_menus`(메뉴별 required_role), 시스템 역할(`user_system_roles`: SYSTEM_ADMIN·AI_ADMIN·AUDITOR) 또는 사용자별 메뉴·동작 권한(`user_menu_action_permissions`)을 확인한다.
  - 동작 코드표 `system_action_types`는 VIEW·WRITE·DELETE·DOWNLOAD·UPLOAD다. **APPROVE는 없다.**
- 문서 작성 서비스는 `require(actor,"studies","WRITE")`(29곳)·`"VIEW"`(13곳)만 쓴다.
- 과제 담당자는 `bda_project_user_assignment`(과제·사용자·역할·유효기간·활성)에 있고, 역할은 `PROJECT_PERSONNEL_ROLE` 코드(분석책임자 ANALYSIS_DIRECTOR, 운영책임자 OPERATION_DIRECTOR, 분석담당자 ANALYST, 신뢰성보증 담당자 QA_OFFICER)다(V33). 지금은 Word 출력용 이름 표시(`person.*` 필드)에만 쓰고 권한 검사에는 쓰지 않는다.

### 5.2 비교

| 기준 | (가) 과제 담당자 중 분석책임자 | (나) 승인 권한 신설 |
|---|---|---|
| 승인자 판정 | 그 과제의 `bda_project_user_assignment`에서 역할=ANALYSIS_DIRECTOR, 활성, 승인 시점이 유효기간 안 + `studies` WRITE | 동작 코드 APPROVE 추가 후 `require(actor,"studies","APPROVE")` |
| 권한 모델 변경 범위 | 권한 체계는 그대로. 승인 서비스에 과제 역할 검사 1개 추가 | `system_action_types`에 APPROVE 행, `capabilities("studies")`에 APPROVE 추가, 권한 관리 화면에 체크 항목 추가 |
| 기존 메뉴·권한 테이블 영향 | 없음(읽기만) | `system_action_types` 1행 추가(V51에 포함), `user_menu_action_permissions`에 사람별 부여 행이 생김. 메뉴 테이블은 그대로 |
| 과제별 차이 | 과제마다 승인자가 다름(담당자 지정이 곧 승인 자격) | 과제와 무관한 전사 권한. 과제별 제한이 필요하면 별도 검사 추가 |
| 감사 영향 | 승인자 자격의 근거가 담당자 지정 이력(`change_reason`, 기존 과제 개정 감사)에 남는다. 승인 기록에 assignment_id를 같이 저장해야 근거 추적이 된다 | 권한 부여·회수가 기존 권한 관리 감사(`ba_audit_events`)에 남는다. 승인 기록에는 승인 시점 권한 보유 사실만 남는다 |
| 자기 승인 금지와의 관계 | 분석책임자가 작성자이면 그 과제는 승인 불가 → 다른 분석책임자 지정 필요 | 다른 권한 보유자가 승인 |
| 담당자 퇴직·교체 | 유효기간·비활성으로 자동 반영(기존 재직 상태 규칙) | 권한 회수를 사람이 해야 함 |
| 되돌리기 난이도 | 낮음: 승인 서비스의 검사 1곳만 바꾸면 됨. DB 변경 없음 | 중간: 동작 코드 행과 부여 이력이 남는다. 코드표 행은 참조 무결성 때문에 지우기 어렵고, 비활성 처리로 되돌려야 한다 |
| 명세 근거 | §7.2.2는 승인자·UTC 고정만 요구, 승인자 자격 규칙은 명세에 없음(확인 필요) | 같음 |

### 5.3 확정 규칙 — (가) 과제 담당자 중 분석책임자

권한 체계(`system_action_types`, `capabilities`, `user_menu_action_permissions`)는 바꾸지 않는다. 승인·반려 가능 조건은 모두 만족해야 한다.

1. `require(actor,"studies","WRITE")` 통과(기존 동작 재사용).
2. 문서가 속한 과제의 `bda_project_user_assignment`에 actor의 행이 있고:
   - 역할 = `PROJECT_PERSONNEL_ROLE`의 **ANALYSIS_DIRECTOR**(분석책임자)
   - `is_active` = TRUE
   - 승인 시점(서버 날짜)이 `effective_from`~`effective_to` 안(비어 있으면 제한 없음)
   - 사용자 계정이 재직·활성(기존 계정 상태 규칙)
3. actor ≠ 문서 작성자, actor ≠ 마지막 저장자(자기 승인 금지).
4. 근거로 쓴 `assignment_id`를 승인 기록(`approver_assignment_id`)과 hash(§8)에 남긴다. 담당자 지정은 기존 과제 담당자 화면·개정 감사를 그대로 쓴다.

화면: 위 조건을 만족하는 사용자에게만 [승인]/[반려] 버튼을 보인다. 서버는 버튼 표시와 무관하게 다시 검사한다.

남은 확인 항목:
- **확인 필요 C1** 한 과제에 분석책임자가 여러 명일 때: 그중 누구든 1명이 승인하면 되는가(기본안), 아니면 대표 1명만인가?
- **확인 필요 C2** 분석책임자 지정이 없거나 모두 비활성·기간 밖이면: 승인 불가로 막고 "분석책임자를 먼저 지정하세요"를 보여준다(기본안). 시스템 관리자 대리 승인은 두지 않는다(기본안) — 맞는가?
- **확인 필요 C3** 분석책임자가 작성자 본인뿐이면: 자기 승인 금지로 승인할 수 없다. 다른 분석책임자를 추가 지정해야 한다 — 맞는가?
- **확인 필요 C4** 검토 요청 후 승인 전에 분석책임자 지정이 바뀌면: 승인 시점의 지정으로 판정한다(기본안).
- **확인 필요 C5** 승인 후 분석책임자 지정이 해제·변경되어도 승인 기록은 그대로 둔다(기본안, 승인 당시 근거를 hash로 고정).

## 6. 트리거·권한 목록 (MariaDB와 임시 H2)

기존 방식(V32 `project_registry_guards`)을 따른다. V47·V48에는 트리거가 없어 V32가 가장 가까운 선례다.
- MariaDB: Java migration이 `CREATE TRIGGER … BEFORE UPDATE/DELETE … SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='…'`를 만든다.
- H2(테스트): 같은 이름의 트리거가 `CALL 'com.ibc.bda.document.<이름>SqlGuard'`로 Java 클래스(`org.h2.api.Trigger`)를 부른다. 선례: `MvrCheckpointSqlGuard`(무조건 거부), `Project17SqlGuard`(행 값을 보고 판정).
- 차이: MariaDB는 트리거 본문 SQL에서 OLD/NEW 컬럼을 직접 비교한다. H2 가드는 Java에서 행 배열을 받으므로, 조건부 판정(예: OLD.status='APPROVED')은 컬럼 위치를 `init`에서 이름으로 찾아야 한다. 두 구현이 같은 규칙인지 테스트로 묶어 확인한다(H2에서만 검증 가능, MariaDB 동작은 사용자 적용 후 확인).
- 권한(MariaDB 실행 계정 `bda`, `DatabaseSetup`): 기존처럼 변경 불가 테이블에는 `GRANT SELECT, INSERT`만 준다. 이미 `bda_document_snapshot`·`bda_storage_object`·`ba_audit_events`가 이 방식이다. 트리거와 권한 두 겹으로 막는다. H2 테스트는 sa 계정이라 권한 겹은 시험되지 않는다.

| 대상 | 시점 | 규칙 | MariaDB | H2 | 실행 계정 권한 |
|---|---|---|---|---|---|
| bda_document_review_event | UPDATE, DELETE | 항상 거부 `DOCUMENT_REVIEW_IMMUTABLE` | SIGNAL | 무조건 거부 가드 | SELECT, INSERT |
| bda_document_approval | UPDATE, DELETE | 항상 거부 `DOCUMENT_APPROVAL_IMMUTABLE` | SIGNAL | 무조건 거부 가드 | SELECT, INSERT |
| bda_study_document | UPDATE | OLD.status='APPROVED'이면 거부. 단 NEW.status='SUPERSEDED'이고 다른 컬럼이 같으면 허용 `APPROVED_DOCUMENT_IMMUTABLE` | SIGNAL(조건문) | 조건부 가드(컬럼 이름 매핑) | 기존 유지 |
| bda_study_document | UPDATE | NEW.status='APPROVED'로 바뀌는데 같은 문서의 `bda_document_approval` 행이 없으면 거부 `APPROVAL_RECORD_REQUIRED`(승인 기록 먼저 INSERT) | SIGNAL(EXISTS) | 조건부 가드(조회) | 기존 유지 |
| bda_study_document | DELETE | OLD.status IN('APPROVED','SUPERSEDED')이면 거부 | SIGNAL | 조건부 가드 | 기존 유지 |
| bda_document_snapshot | UPDATE, DELETE | 승인에 연결된 행이면 거부 `APPROVED_SNAPSHOT_IMMUTABLE` | SIGNAL(EXISTS) | 조건부 가드(조회) | 이미 SELECT, INSERT만 |
| bda_storage_object | DELETE | 승인 DOCX로 연결된 행이면 거부(§7 (1)안일 때) | SIGNAL(EXISTS) | 조건부 가드 | 이미 SELECT, INSERT만 |

주의: `LocalProjectDataReset`(로컬 데이터 초기화 도구)은 참조 없는 `bda_storage_object`를 지운다. 승인 DOCX가 FK로 연결되면 지워지지 않지만, 초기화 도구가 승인 문서 자체를 지우려 하면 위 트리거에 막힌다. 초기화 범위에서 승인 문서를 어떻게 다룰지 확인 필요.

## 7. 승인 DOCX 보관 위치 후보

| 후보 | 내용 | 장점 | 확인 필요 |
|---|---|---|---|
| (1) 기존 DB 파일 저장소 `bda_storage_object` | 템플릿 원본과 같은 방식. 승인 기록에 object_id 저장 | 이미 실행 계정이 추가만 가능(SELECT, INSERT). 백업이 DB 백업에 포함. 추가 인프라 없음 | DB 크기 증가(문서당 수백 KB~수 MB) |
| (2) 서버 파일 경로 | 디스크 폴더에 저장, DB에는 경로·hash | DB가 가벼움 | 현재 코드에 파일 저장 경로 설정이 없음(신설). 폴더 쓰기 권한·백업·변조 방지를 따로 관리해야 함 |
| (3) 승인된 보안 저장소(사내 문서관리시스템·WORM 저장소 등) | 외부 시스템에 보관, DB에는 위치·hash | 전자기록 보관 요건(QA)에 맞추기 쉬움 | 어떤 시스템이 승인되어 있는지, 연동 방식, 장애 시 승인 처리 |
| (4) 저장하지 않음 | 승인 스냅샷과 hash만 저장, 필요 시 재렌더 | 저장 공간 없음 | 렌더러·템플릿이 바뀌면 같은 파일이 다시 나오지 않을 수 있어 hash 검증이 깨짐. 명세 §7.2.2는 "문서 파일 hash"를 고정하라고 함 |

## 8. 승인 hash 구성 (확정 목록)

`approval_sha256` = SHA-256( 아래 항목을 순서대로 `키=값` 한 줄씩, UTF-8, 줄바꿈 \n으로 이은 문자열 ). 값이 없는 항목은 만들지 않고 승인을 거부한다(빈 값 허용 안 함).

1. `hash_version` = `G4A-1` (규칙이 바뀌면 올린다)
2. `approval_id`
3. `document_id`
4. `document_type`
5. `protocol_no`
6. `version_no`
7. `draft_revision` (승인 시점)
8. `snapshot_id`
9. `snapshot_sha256` (`bda_document_snapshot.sha256`: 승인 시점 입력값 전체)
10. `template_id`
11. `template_sha256` (템플릿 원본 파일)
12. `compile_id`
13. `manifest_sha256` (매핑 컴파일 manifest)
14. `field_catalog_revision_id`
15. `project_id`
16. `project_revision_no`
17. `project_snapshot_sha256` (`bda_project_revision.sha256`)
18. `output_docx_sha256` (승인 시 렌더한 DOCX)
19. `policy_json_sha256` (승인 당시 규칙: 1단계, 자기 승인 금지, 재인증 없음, 승인자 자격 `PROJECT_ROLE:ANALYSIS_DIRECTOR`)
20. `approved_by`
21. `approver_assignment_id` (승인 근거인 분석책임자 지정 행)
22. `approved_at_utc` (ISO-8601, 초 단위, Z)

검증: 승인 문서를 열 때 위 값을 다시 읽어 hash를 계산하고, 다르면 `APPROVAL_HASH_MISMATCH`로 표시하고 공식 사용을 막는다. 이전 승인과의 연결(hash chain)은 명세 §7.9.3 감사 체인 범위라 G4-c 이후로 둔다.

## 9. 시험 계획(임시 H2, V51 승인 후)

- 상태 전환 정상·비정상(DRAFT에서 승인 불가, 자기 승인 거부, 반려 사유 필수)
- 승인자 자격: 분석책임자만 승인, 다른 역할·비활성·기간 밖·다른 과제의 분석책임자·studies WRITE 없음은 거부, 지정 없음은 승인 불가
- 승인 후 사용자명·코드·필드·마스터·과제 변경에도 승인 스냅샷 불변(V06-AC-21, TXT03-AC-10, REP03-AC-12)
- 승인본·스냅샷·이력의 DB 직접 UPDATE/DELETE 거부
- 승인 transaction 중 감사 실패 시 전체 롤백
- 권한·CSRF, 화면 표시(CORE03-AC-06)

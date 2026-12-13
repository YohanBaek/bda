# G4-a 설계안 — 검토·승인 상태와 승인 스냅샷 (V51 필요, 2026-12-14)

상태: **설계안. V51 승인 전이라 코드는 만들지 않았다.** 사용자 선택 "G4-a만 먼저"(2026-12-13)에 따른 범위다. G4-b(공식 승계)·G4-c(감사·비교·내보내기)는 포함하지 않는다.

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
 policy_json TEXT NOT NULL,              -- 승인 당시 적용한 규칙(단계 수, 자기 승인 금지, 재인증 여부)
 approved_by VARCHAR(50) NOT NULL REFERENCES users(user_id),
 approved_at_utc TIMESTAMP NOT NULL,
 approval_sha256 VARCHAR(64) NOT NULL);  -- 위 값 전체의 hash(변조 탐지)
```

트리거(MariaDB, Java migration) + 같은 규칙의 H2 테스트 가드:
- `bda_document_review_event`, `bda_document_approval`: UPDATE·DELETE 거부.
- `bda_study_document`: OLD.status='APPROVED'이면 UPDATE 거부. 예외는 status를 SUPERSEDED로만 바꾸는 경우(새 버전 승인 시). 삭제·소프트 삭제(deleted_at 설정) 거부.
- `bda_document_snapshot`: 승인에 연결된 행은 UPDATE·DELETE 거부.
- 기존 행·데이터는 바꾸지 않는다(기존 문서는 모두 DRAFT 등 현재 상태 유지).

## 3. 동작

1. **검토 요청**(작성자, studies WRITE): DRAFT → REVIEW. 미해결 필수 항목·표식이 있으면 거부(G3 검사 재사용). 이후 저장은 기존 DRAFT 검사로 막힌다.
2. **반려**(승인자): REVIEW → DRAFT, 사유 필수, draft_revision+1. 이력 보존.
3. **승인**(승인자): REVIEW → APPROVED. 한 transaction에서:
   - 현재 draft 스냅샷 고정(없으면 생성), 최신 검증 컴파일(`latestForDocument`)·manifest hash, 필드 카탈로그 개정, 과제 개정 번호·hash 수집
   - 고정 스냅샷으로 DOCX를 렌더해 파일 hash 기록(파일은 승인 산출물로 보관 — 보관 위치는 확인 필요)
   - `bda_document_approval`·검토 이력·`ba_audit_events`(APPROVE) 원자 저장. 실패하면 전체 롤백.
4. **화면**: 작성 화면 상단에 상태 배지와 [검토 요청]/[반려]/[승인] 버튼(권한별 표시). 승인 문서는 읽기 전용 + 승인 정보(승인자·UTC·hash).
5. **TEST_ONLY 구분**: 기존 P1 내부 확정(`DATA_APPROVED` 성격)과 공식 APPROVED를 화면·코드에서 분리 표시(CORE03-AC-06).
6. 이번 범위에서 `ApprovedPlanEligibility`의 OPERATIONAL 거부는 그대로 둔다(공식 승계는 G4-b).

## 4. 기본안 — 한 곳(`DocumentApprovalPolicy`)에 모아 바꾸기 쉽게

| 항목 | 기본안 | 상태 |
|---|---|---|
| 승인 단계 | 승인자 1단계 | **확인 필요**(G4-Q2) |
| 자기 승인 | 금지(작성자·마지막 수정자 ≠ 승인자) | **확인 필요**(G4-Q3) |
| 재인증 | 하지 않음. 승인 기록만 남김(전자서명 아님) | **확인 필요**(G4-Q4) |
| 승인자 자격 | 미정. 후보: (가) 과제 담당자 중 분석책임자 역할, (나) 시스템 관리자 지정 권한 신설 | **확인 필요** — 현재 권한 체계에 APPROVE 수준이 없다 |
| 승인 DOCX 보관 위치 | 미정 | **확인 필요** |

## 5. 시험 계획(임시 H2, V51 승인 후)

- 상태 전환 정상·비정상(DRAFT에서 승인 불가, 자기 승인 거부, 반려 사유 필수)
- 승인 후 사용자명·코드·필드·마스터·과제 변경에도 승인 스냅샷 불변(V06-AC-21, TXT03-AC-10, REP03-AC-12)
- 승인본·스냅샷·이력의 DB 직접 UPDATE/DELETE 거부
- 승인 transaction 중 감사 실패 시 전체 롤백
- 권한·CSRF, 화면 표시(CORE03-AC-06)

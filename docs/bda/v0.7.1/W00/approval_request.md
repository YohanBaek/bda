# W00 검토·승인 요청 — 미승인 / STOP

요청일2026-12-08. 제출한 W00 문서 검토를 요청한다. **W00 gate HOLD이며 다음 gate 실행 승인이 아니다.** 이 문서의 작성 자체, W00 일부 PASS 또는 과거 포괄 개발 요청을 G1 승인으로 해석하지 않는다.

사용자 요청 및 유일 기준선 §12.1: **“보고서와 승인 요청을 제출한 뒤 반드시 정지한다. 사용자/개발책임자의 명시적 승인 및 필요한 QA/업무 승인 전 G1을 시작하지 않는다.”**

## 검토할 구체적 대상

- `W00_report.md`의 재사용/수정/신규 판정과 실행 한계·잠정38~61인일, `change_targets.csv` 44개 대상.
- `db_change_proposal.md`의14개 변경 묶음과 기존 UUID·master/revision/snapshot 보존·상태 대응·rollback 계획. 지금은 source-only로 정확한 live DDL 미확정.
- `template_mapping_review.md`, `template_mapping_candidates.csv`, `template_findings_inventory.csv`:95표식/59종·48기존/47신규SDT·70split-run·2repeat표와362개 미분류 후보. 원본 compound0개와 실제 복합 문안 위치의 결정 필요.
- `ac_gate_map_and_verification_plan.md`/ac_results.csv:221개 전수,216실행·5RETIRE. 미실행/DB불가를 PASS 처리하지 않았음.
- `ui_permission_review.md`: 기존 운영/메뉴 권한 보존, templates 탭 통합, 기술 권한과 업무/QA 승인 분리.
- `scope_reset_proposal.md`: G1 후속 초기화는 정확한 목록·환경·보존/무백업 조건을 별도 검토. W00 삭제·백업0.

## 승인 전 미결 및 조건

DEV-DB-01: 지정 설정이 privileged account이므로 DB 미접속. 승인된 RO grants/metadata 또는 마스킹 schema/FK/migration·최소 집계 증거를 확보하고 실제 사용/승인 이력을 검토해야 DB 변경/초기화 범위를 확정할 수 있다. 비밀번호·URL·계정정보를 이 승인 문서/채팅에 적지 않는다.

DEC-CODE-01·DEC-UNIT-01·DEC-RBAC-01·DEC-RICH-01·DEC-DATA-01·DEC-LIMIT-01은 보고서의 결정 표를 검토한다. 새 기준선의 코드 승인정책이 과거 즉시 ACTIVE 구현과 다르며, UNIT은 기존 analysis-code/bda_unit bridge를 보존하는 단일 정본이 필요하다. 기술 관리자가 업무/QA 승인을 자동 수행하는 변경은 하지 않는다. 복합 문안 슬롯 추가나 whole-document 정적 문구 일괄 승인도 이번 문서가 허가하지 않는다.

## 사람의 통제된 승인 기록에 필요한 항목

| 항목 | 현재 값 / 사람이 기록할 내용 |
|---|---|
| 결정 | **미제공** — APPROVED/조건부 승인/보완 요청/REJECTED 및 미결 처리 |
| 승인 대상 gate | W00 검토 결과 + 후속 허용 gate/하위 작업을 명시; 현재 후속 승인 없음 |
| 허용 변경 | change target/DBP ID·파일·schema/데이터·권한·template 범위; 초기화 포함 여부/정확한 목록 별도 |
| 허용 환경·조건 | 비운영 환경 식별·RO/마스킹 증거·시험/migration/seed 범위·보존/무백업·정지점 |
| 기준선 MD hash | 71e73a400a4c7620e2415393656495430617b8ff9d59d5de8ce1c9f67d510d82 |
| Template hash | a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473 |
| source revision / commit | SRC_SHA256:a73f854fd4fec6300894184e8c28db6f4843d6ede834b11ba02750005a30fdd5; Git commit 없음 |
| 산출물 hash | submission_manifest.json의 파일별 hash와 manifest 자체 SHA-256를 승인 시 기록 |
| 승인자 역할·식별자·UTC | **미제공** — 개발책임자, 필요 업무/QA/보안·DB 승인자 실제 기록 |
| 변경관리 번호·보관 참조 | **미제공** — 통제된 티켓/문서 참조; 에이전트 자동 승인 사건 생성 금지 |

이 양식의 미제공 필드는 사람의 승인 기록으로만 채운다. G1 전체 허용이 어려우면 DB/초기화를 제외한 파서/SDT 등 한정 하위 작업을 별도로 명시해 승인할 수 있으나, 에이전트가 이 경계를 임의 결정해 시작하지 않는다. QA/업무 역할 승인이 필요한 문안·원천·권한·보존 변경은 해당 승인도 필요하다.

**현재 제출 후 STOP. G1 개발, DDL/데이터 초기화, 템플릿 업로드·매핑 등록, 운영 승인·전자서명·배포는 수행하지 않는다.**

# W00 handoff — STOP

2026-12-08. 제출물 REVIEW_READY / W00 gate HOLD / G1~G5 NOT_STARTED(승인 없음). 이 문서는 다음 gate 승인 기록이 아니다.

## 기준선·revision

- 유일 MD: `D:/00. DCT-DTx/0-0. BDA 시스템/BDA_v0.7.1_Standalone_Integrated_Final.md`
- MD SHA-256: `71e73a400a4c7620e2415393656495430617b8ff9d59d5de8ce1c9f67d510d82`.
- Word: `D:/00. DCT-DTx/0-0. BDA 시스템/BDA_MVP_Template_v0.7.docx`.
- Word SHA-256: `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473`.
- source revision: `SRC_SHA256:a73f854fd4fec6300894184e8c28db6f4843d6ede834b11ba02750005a30fdd5`.
- `.git` 없음: 실제 commit/working tree clean 여부 확인 불가. 보호 파일383개의 작업 전후 SHA 및 참조2개 hash로 비교. `preservation_before.json` / `preservation_after.json` 참조. 기존 작업을 되돌리거나 덮어쓰지 않았다.

## 수행·변경 경계

소스/DDL/기존 시험 소스/UI template·권한·OOXML 정적 조사와 W00 보고서만 작성했다. 변경 파일은 `docs/bda/v0.7.1/W00/`의 문서/CSV/JSON뿐이다. source·DDL/migration·config·data·permissions·template 변경0. DB 연결0/업무쿼리0/seed/reset0/삭제0/백업0. 앱/Eclipse/Gradle/test/Word 렌더·메일/AI·배포·commit/push 미실행. 설정 파일은 수정하지 않았다.

PowerShell에서 bundled Python stdlib를 stdin으로 실행해 파일 SHA, source metadata·선언·route/test source 색인, DOCX ZIP/OOXML·표식·SDT·후보 탐지, AC 표 추출·계획 및 보고서를 작성했다. 보고서 일관성 검사 결과는 `artifact_validation.json`에 있다. 이는 application 기능 시험이 아니다.

## 산출물과 결과

- `W00_report.md`: 44개 재사용/변경/보존 대상 및 한계·공수·승인 요청.
- `change_targets.csv`, `db_change_proposal.md`, `source_schema_crosswalk.csv`, `ui_permission_review.md`: source-only 현황과 DB/권한·UI 변경 제안.
- `template_findings_inventory.csv`: formal95 + 별도 후보362. `template_mapping_candidates.csv`:59종 원천/selector/adapter 제안. `template_mapping_review.md`, SDT/summary JSON:48/47·분할 run70·repeat2표·compound0 확인.
- `requirements_index.json`, `ac_plan.csv`, `ac_gate_map_and_verification_plan.md`, `ac_results.csv`:221개 ID/216실행/5RETIRE. 결과 PASS11(정적 W00 조사만)/BLOCKED16/NOT_RUN194. W00 primary20중11/6/3. 기존 기능 시험 실행0.
- `scope_reset_proposal.md`: 사용자 후속 G1 초기화 요구를 별도 범위/환경/보존/무백업 조건과 함께 제안만 함.
- `approval_request.md`: 사람 승인 요청 및 미결 결정. `submission_manifest.json`: 제출 파일 hash 목록(자기 파일 제외); 사람은 이 manifest의 SHA도 승인 기록에 고정해야 함.

## 승인·미결

사람 승인 참조/역할·식별자/UTC/변경관리 번호는 **미제공**. 에이전트가 APPROVED 상태·서명·운영 전환을 생성하지 않았다.

DEV-DB-01: 사용자 제공 application-local.yaml은 privileged 계정 설정이어서 명세 §2.3에 따라 접속하지 않았다. local이라는 이유로 허용된 RO 경로로 간주하지 않는다. 승인된 읽기 전용 설정/권한 확인 또는 마스킹 schema/FK/migration·최소 집계 추출본이 필요하다. 실제 stored binding·사용 이력/권한·DB 적용 상태 미확인이다.

DEV-UI-01: 인증 GET도 access 이력 쓰기가 있어 실제 화면 조작을 하지 않았다. DEV-GATE-01: 모든 gate 증거를 요구하는 W00 primary 기준3건은 후속 증거가 나올 때까지 NOT_RUN. DEV-QA-01: G5 승인 target/환경·정식 사람 평가 부재로 QA_HOLD.

결정 ID: DEC-CODE-01(승인 revision 정책), DEC-UNIT-01(단일 정본), DEC-RBAC-01(업무/QA 직무분리), DEC-RICH-01(compound0개와 편집 위치), DEC-DATA-01(정확한 초기화 목록/환경/보존·무백업), DEC-LIMIT-01(Decimal/UAT/NFR). 사람이 승인하지 않은 결정값을 코드·DB에 반영하지 않았다.

## 다음 작업 제안 및 재개 전 확인

1. 현재 MD/Word·source/protected hashes·적용 지침·W00 산출물 manifest와 실제 사람 승인 기록을 직접 대조한다. 변경/불일치·승인 누락이면 HOLD한다.
2. DB/보안 담당이 승인한 RO/마스킹 증거로 실제 schema/FK/적용 이력·최소 집계를 대조하고 UNVERIFIABLE을 해소한다. 관리자 계정으로 우회하지 않는다.
3. 개발책임자와 필요 업무/QA가 **G1의 특정 파일·DDL 후보·환경·조건**을 승인한 새 요청에서만 해당 변경을 시작한다. 미결 DB 작업과 무관한 파서 하위 작업만 먼저 허용하려면 그 경계도 명시적으로 승인되어야 한다. 포괄 개발 승인으로 초기화/권한확대까지 해석하지 않는다.
4. G1에 초기화를 포함하려면 승인된 정확한 대상·보존/무백업·storage root·실행 증적 정책을 별도로 고정한다. 현 source만으로 빈/미사용을 추정해 삭제하지 않는다.
5. G1 출력은 original/compiled/catalog/manifest hash, 95cell occurrence·48기존/47신규SDT, P1 우선 finding 검토, 승인정책/권한·단일 UNIT/역할 selector의 합성 시험과 편차를 제출한 뒤 다시 STOP한다.
6. G2/G3/G4 및 MVR 기반 병행은 각각 명시적으로 승인된 gate 범위에 한정한다. P1이 끝나도 whole-document 미해결 때문에 정식 문서/MVR source 승인을 자동 허용하지 않는다.

**현재 여기서 정지. G1을 시작하지 않았다.**

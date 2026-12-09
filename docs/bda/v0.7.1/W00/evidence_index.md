# W00 증거 색인

각 증거는 파일 시스템 정적 조사 또는 보고서 검증이다. actual DB/실 UI/실제 Word 출력·기능 시험 증거는 없다. 산출물 hash는 submission_manifest.json, 보호 파일 전후는 preservation JSON에 있다.

| 참조 | 내용 / 한계 |
|---|---|
| E-B01 preservation_before.json | baseline/Template hash·size,383 보호 파일 hash, Git/policy 부재 확인 |
| E-B02 preservation_after.json | 동일383 파일과 참조2개 재검증, 보호 경로 추가 파일 검출; report 외 code 변경 없음 |
| E-S01 technical_inventory.json | source revision, V1~V43 SQL28+Java15,143 과거 CREATE 선언,229 route annotation,441 기존 시험 메서드 위치; 실행0 |
| E-S02 source_schema_crosswalk.csv | 소스별 선언과 SQL CREATE/ADD 일부 컬럼·CREATE FK 색인; 최종/live schema 아님 |
| E-S03 change_targets.csv |44개 source/schema/UI/validation 재사용·수정·신규·보존 제안과 의존/승인 |
| E-S05 api_reuse_plan.md |현행 route와 canonical/호환 service 제안; 새 endpoint 등록/호출0 |
| E-S04 ui_permission_review.md | source UI/권한/인증·현직자·보안 대조; actual role/menu 행과 화면 실행 미확인 |
| E-D01 db_access_review.json | 사용자 지정 local 설정의 계정 유형만 검사, privileged이므로 연결0; credentials/URL 미기록 |
| E-D02 db_change_proposal.md |14개 DB 변경 후보·물리 대응·상태/이관/rollback·미결; DDL 미생성/미실행 |
| E-D03 scope_reset_proposal.md | 사용자 후속 초기화 요구의 대상/보호 경계/선행조건; 삭제/백업 미실행 |
| E-T01 template_inventory_summary.json |95/59·48/47·run70·repeat2·comments0·362 후보·story/fields/fonts·원문 미반출 |
| E-T02 template_sdt_metadata.json |48 SDT의 tag/id/alias match와 part/path 메타데이터; 원천 의미 승인 아님 |
| E-T03 template_findings_inventory.csv |95 formal+362 masked candidate 위치·fingerprint·분류/담당/사유/검토 계획. detector version 고정 |
| E-T04 template_mapping_candidates.csv |59종별 source/selector/adapter 제안·현황·gap, 모두 REVIEW_REQUIRED. 실제 field/binding 등록 아님 |
| E-T05 template_mapping_review.md |원본/문법/SDT/전체 story 한계·362 후보 의미·공수·G3 렌더 계획 |
| E-A01 requirements_index.json |단일 MD §10 전체221개 ID·처리/primary/followup/원문 기준·행 번호 |
| E-A02 ac_plan.csv + ac_gate_map_and_verification_plan.md |전수 AC별 test/env/fixture/expected/evidence/status/owner·미결. 미래 시험 계획 |
| E-A03 ac_results.csv + ac_summary.json |현재 결과:W00 정적 PASS11, BLOCKED16, NOT_RUN194. RETIRE5는 제외 추적 |
| E-V01 artifact_validation.json |필수 파일/CSV 계약/전수 ID/수량/hash·source 링크·민감값 정책 일관성 검사; 기능 시험 아님 |
| E-H01 W00_report.md / handoff.md / approval_request.md |조사 결론·미결·재개 통제·승인 요청·STOP. 사람 승인은 미제공 |

실제 조사 명령은 PowerShell Get-Content/rg/rg --files 및 bundled Python stdlib stdin 분석이다. application-local.yaml은 비밀값을 출력하지 않는 계정 유형 판정에만 사용했다. 실행 로그에 원본 데이터/비밀값을 복사하지 않았다. 새 도구 코드 파일을 저장하지 않고 보고서만 작성했다.

형태 검사 계획: UTF-8/CSV BOM 해석, 중복/누락 AC0,216 실행/5 RETIRE, primary 게이트 수 합계,95 formal/362 masked/59종·SDT48/47, 모든 source path 유효, 보호 hash 불변 및 금지 PASS 없음. 결과 상세는 E-V01에 남긴다. 기능 시험/QA 승인 완료로 해석하지 않는다.

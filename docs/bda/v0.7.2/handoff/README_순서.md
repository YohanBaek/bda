# BDA v0.7.2 — Codex 진행분을 Claude Code로 이어받는 순서

대상 저장소: `D:\WORKSPACE\bda` (Gradle·Eclipse 프로젝트, GitHub 미등록, 최상위 목록에 `.git` 없음 — STEP 0에서 확인)
기준: 명세 v0.7.2 + `BDA_MVP_Template_v0.7.docx` + `BDA_UIUX_Offline_Preview_v0.7.2.html` (해시는 `baseline/SHA256SUMS.txt`)

## 원칙
1. Codex가 만든 것은 "미승인 기존 구현"이다. 승인 기록이 없으므로 게이트 상태는 모두 `NOT_STARTED`에서 시작한다. 되돌려 다시 만드는 것이 아니라 W00에서 분류하고 재사용한다.
2. 명세 §2는 첫 요청을 W00(읽기 전용)으로 정하고, 게이트마다 사람 승인 후 새 요청으로 진행하게 한다. 그대로 따른다.
3. 코드·DB를 건드리기 전에 사람이 백업·스냅샷을 만든다(STEP 0). 현재 `.git`이 없는 것으로 보이므로 백업이 유일한 복구 수단이다. 명세가 W00에서 에이전트의 git commit을 금지하므로 저장소 생성과 스냅샷 커밋은 사람이 한다.

## 단계
| 단계 | 누가 | 내용 | 산출물 / 종료 조건 |
|---|---|---|---|
| STEP 0 | 사람 | `STEP0_사전점검_사람수행.md`: Eclipse 정리, 상태 기록, 백업, `.gitignore`·저장소 생성·스냅샷 커밋, 기준선 배치·해시 대조, 마스킹 설정, 작업 브랜치 | 백업 경로·스냅샷 커밋 해시 메모 |
| W00-a | Claude Code | 기준선 확인, Codex 작업 인벤토리, 폴더 역할(design/scripts/outputs/backups), CRM 경계, 자동 migration 위험 | `W00_report.md` A~D, `change_targets.csv` |
| W00-b | Claude Code | 실제 테이블·컬럼·FK 대조, 한글 alias↔컬럼 후보, 변경안(DDL은 후보로만) | `db_change_proposal.md`, `alias_column_map.csv` |
| W00-c | Claude Code | 화면·route·API·권한 vs UX-LIST~UX-MASTER | `uiux_gap_analysis.md` |
| W00-d | Claude Code | 템플릿 95/59, SDT 48/47, 자리표시자 후보 집계 | `template_findings_inventory.csv` |
| W00-e | Claude Code | AC 230/225 게이트 맵, 공수 재산정, 승인 요청 | `ac_gate_map_and_verification_plan.md`, `approval_request.md` |
| 승인 | 사람 | W00 산출물 검토 후 `approval_record_TEMPLATE.md`로 승인 기록(필요 시 업무·QA 포함) | 승인 기록 |
| G1 → G4 | Claude Code | `prompts/G1-G4_공통_요청틀.md`로 게이트 하나씩. 매 게이트 후 정지·사람 승인 | 게이트별 산출물(명세 §2.4) |
| G5 | Claude Code | UAT/CSV/QA 준비물까지. 서명·승인·운영 전환은 사람 | `G5_readiness_report.md` 외 |

각 W00 하위 단계는 새 세션에서 해당 `prompts/W00-x_*.md` 내용을 붙여 넣어 시작한다. 한 세션이 사용량 한도로 끊기면 `W00/handoff.md`에 이어 할 지점이 남도록 지침을 넣었으니, 다음 세션에서 같은 프롬프트를 다시 붙이면 된다.

## 명세 절 지도 (명세 파일의 행 번호; 필요한 절만 읽게 한다)
| 행 | 절 |
|---|---|
| 3–9 | §0 적용 계약 |
| 10–13 | §1 업무 및 범위 |
| 14–68 | §2 게이트·승인·데이터 거버넌스·산출물 계약 |
| 70–107 | §3 템플릿 계약 · §3.1 SDT · §3.2 상태 사전 |
| 108–123 | §4 분석조건·표준품 · §5 시약·기기 |
| 124–134 | §6 자리표시자 |
| 136–233 | §7.1 도메인 모델 |
| 234–269 | §7.2 상태 머신·승계 |
| 270–363 | §7.3 화면 계약 (v0.7.2) |
| 364–424 | §7.4 복합 문안 엔진 |
| 425–502 | §7.5 권한 · §7.6 자동저장·Audit |
| 503–587 | §7.7 승계·결과 · §7.8 레거시 · §7.9 버전 비교·감사 |
| 588–726 | §7.10 API · §7.11 UX·성능 · §7.12 CSV |
| 729–797 | §8 DB/API · §9 목차 |
| 798–1054 | §10 AC |
| 1055–1161 | §11 Word 인벤토리 |
| 1162–1213 | §12 에이전트 지시 |

## 이번 검토에서 확인한 사실
- 첨부 3개 해시가 명세 §0·§11과 일치한다.
- AC 230개(기존 201 = KEEP 162 / REVISE 34 / RETIRE 5, 신규 29), 실행 대상 225개이며 게이트별 W00 21 / G1 72 / G2 47 / G3 48 / G4 26 / G5 11이 §10.2와 일치한다.
- §11 표는 95행(본문 91, 머리글 3, 바닥글 1), 기존 SDT 48·미생성 47로 템플릿과 같은 수치다.
- 명세 파일의 작은 결함: §10.1에서 V071-08(1028행) 다음에 빈 줄(1029행)이 있어 V072-01~09 행이 표에서 떨어져 Markdown 렌더러에서는 표 밖 텍스트로 보일 수 있다. Claude Code가 원문으로 읽는 데는 영향이 없다.

## 이 패키지가 하지 않은 것
- `D:\WORKSPACE\bda`의 소스·DB·데이터는 읽거나 변경하지 않았다(최상위 폴더 이름만 확인). 현재 Codex 진행 단계, 실제 스키마, 구현 범위는 W00에서 확인한다.
- `.claude/settings.json`의 deny 규칙과 PowerShell 명령은 사용자 PC에서 실행해 확인하지 않았다. `/permissions`로 적용 여부를 확인하고 명령은 한 줄씩 실행한다.

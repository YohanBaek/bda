# v0.7.2 DB·API 변경 제안 — 실행하지 않음

2026-12-08 KST. 기존 G1 V44~V46/local 초기화는 과거 적용 증거다. 이번에는 DB 접속을 하지 않아 현재 drift/행/컬럼/FK는 UNVERIFIABLE이다. source-declared schema 및 기존 적용 증거에 근거한 제안이며 DDL/데이터 변경·seed·DROP을 하지 않았다. 최종 물리 설계는 승인된 스키마/사용처 재확인 후 정한다.

## 1. 현행 → 목표

| 대상 | 현행 물리 구조·근거 | 목표·변경 필요성 | 게이트 |
|---|---|---|---|
| Template/occurrence/finding | bda_document_template, bda_template_marker_occurrence, bda_template_mapping_issue, V44~V46의 canonical/legacy CHECK | 기존 contract/scan revision/fingerprint/검토 상태 재사용. 별도 v072 테이블 불필요. mapping approval/lifecycle/P1·FULL/발행 적격성 별도 유지 | G1 |
| field/binding/manifest | bda_field_definition/alias, bda_field_catalog_revision/entry, bda_template_binding/group, bda_word_program_* | 실제 FK/역할/selector를 검증한 catalog revision 연결. 기존 compile 구조에 source/compiled hash·engine version·95개 immutable manifest를 연결 가능한지 대조, 부족한 FK/메타데이터만 확장 | G1 |
| Project/Study/Document | bda_project, bda_study의 project_id/project17 호환, bda_study_document. 등록 호출 분리 | 1Project:1Study/소유권 검증·생성 transaction 통합. MD 논리 bda_document와 이름이 다르다고 두 번째 root 생성 금지. version/원천 관계는 기존 snapshot/관계 우선 | G2/G4 |
| 기관/사용자·담당자/일정 | bda_organization, users, bda_project_user_assignment, bda_project_schedule, system_codes/역할 policy | 논리 bda_user/personnel을 현행에 대응. 실제 FK·성명 표시·역할 selector·event별 계획/실제 날짜 검사. 같은 master 복제 금지 | G1/G2 |
| 코드 적격성 | bda_analysis_code_item/revision/group의 ACTIVE 즉시 사용 | ACTIVE와 승인 revision·증거 분리, 신규 선택은 승인 revision만. 기존 ACTIVE를 일괄 승인하지 않음. 승인 개정 불변/새 revision·snapshot 고정 | G1 |
| UNIT | 분석 코드 UNIT+bda_unit analysis_item_revision_id/차원 bridge | §7.1.7/§7.3.2A의 UNIT 공통코드 단일 정본 참조. system_codes 대응·차원/변환·사용 FK를 검증해 bridge/adapter 이관. CONCENTRATION_UNIT 복제·즉시 삭제/재채번 금지 | G1/G2 |
| 분석조건/검량/QC | 기존 field/분석 조건 선택·bda_document_concentration 등 | 9항목 typed method·ordered Decimal 검량/QC·단위/revision/Audit. 부족한 정규화 구조만 확장. 실제 사용처 조사 전 새 물리 테이블명 확정 금지, JSON만으로 의미를 감추지 않음 | G2 |
| 표준품/시약/기기 | bda_resource/revision/lot/lot_revision, bda_document_resource/history/state, bda_study_resource_set/use | 역할별 master/lot/사용 목록 재사용. provenance/override/확정값/NA·UNSET/순서·승인 snapshot 부족분만 확장. 논리 master명 차이로 중복 신설 금지 | G2/G3 |
| Draft/Audit | 실제 저장은 bda_study_field, bda_audit_change/impact/document_impact, ba_audit_events, snapshot, MVR draft/checkpoint | §7.6 persisted Draft delta+Audit+row revision 원자 저장. 논리 표식 bda_document_field_value.value_text와 실물 테이블을 구분해 adapter로 대응. 부족한 revision/불변 연결·index만 후보. 브라우저 state.log로 대체 금지 | G2/G4 |
| 권한/메뉴 | system_role_types, user_system_roles, system_menus, user_menu_action_permissions, SYSTEM_ADMIN bypass | 메뉴 행위/기술 capability/업무·QA 승인 분리. 구 mapping 권한을 template 탭에 최소 bridge. 시안 role switch를 운영에 사용 금지 | G1 |
| Preview/이력 | render snapshot/page/occurrence, compiled/output object/hash, 감사 | Drawer 전환 자체의 새 DB 테이블 불필요. immutable input/render revision·binding 좌표·export 권한/job 부족분은 기존 구조 우선 확장 | G3/G4 |

[schema_reuse_crosswalk.csv](schema_reuse_crosswalk.csv)의 물리명은 source 근거다. 현재 실 컬럼/FK 전수 확인이 아니다. 개념 명칭을 사실상 구현 테이블로 오인하지 않는다.

추가 확인: `V8__outline_block_mapping.sql:90`은 `bda_study_field`를 생성하고 `DocumentAutomationService.java:113–114`/`RichDocumentTextService.java:59–60`이 여기에 쓴다. `RichWordProgram`/V39 카탈로그의 `bda_document_field_value.value_text`는 현재 논리 원천명으로 사용된다. 이 문자열만으로 실제 동명 테이블/컬럼 존재를 확정하지 말고 read adapter·문서/field scope·snapshot 의미를 검증해야 한다.

## 2. DDL 후보 원칙

정확한 column/FK/index 이름·타입·migration 번호는 현재 스키마 확인 전 미확정이다. 승인된 다음 개발에서 최신 적용 migration/checksum을 확인하고 필요한 경우에만 새 migration을 작성한다. V44~V46 편집·재실행 또는 추정 V47 선점은 하지 않는다.

후보 제약은 binding/occurrence/field/catalog revision 참조·불변 manifest, Study.project_id 유일성, code 승인 revision 연결, Draft optimistic lock/field Audit, use 행의 역할/순서/NA·provenance다. 같은 Project/문서유형·원천 승인/해시는 서비스 검증을 병행하며 복합 FK만으로 모두 강제 가능하다고 가정하지 않는다.

## 3. API 재사용·호환

- 등록은 현행 `POST /api/bda/projects` 확장 후보. 적격 Template/해시+Project/Study/Draft/Audit 원자 생성 및 동일 탭 편집 URL 반환. 기존 form은 같은 DTO/service adapter로 연결한다.
- template/structure scan 서비스 재사용. binding/finding 검토·compile persistence를 공통 검증 서비스에 연결하고 기존 V071 guard를 무조건 해제하지 않는다.
- 구 mapping GET은 template 상세 탭으로 호환. POST redirect로 body/CSRF/revision 검사를 우회하지 않는다. 작성자 preview/Audit API는 문서 scope로 검증하고 관리자 권한을 전역 부여하지 않는다.
- 409/422/code/field/section/binding/word location/correlation/revision과 오류 팝업의 입력 유지 계약을 통일한다. 경로 차이만으로 duplicate API/CRUD를 만들지 않는다.

## 4. 보존·이관·rollback·검증

1. **이번 DB 삭제/이관/백업/초기화0.** 사용자/권한/기관/코드/자재/AI/일반 감사/템플릿/산출물을 보존한다. 이전 무백업 reset 요청·기록은 이전 실행에 한정하며 신규 reset을 묵시 승인하지 않는다.
2. 승인된 변경 전 local BDA 환경·migration·행 수·FK/trigger·사용 이력과 영향 대상을 확인한다. 실제 개인정보/시험값은 산출물로 복사하지 않는다. W00 조사는 승인된 RO/마스킹 스키마로 제한한다.
3. old→new ID/revision/selector 및 승인 snapshot 참조를 보존한다. 사용 이력 있는 code/master/template는 삭제 대신 미사용/새 revision. 빈 표를 보고 DROP하지 않는다.
4. 비운영 합성 fixture에서 migration/rollback을 먼저 시험한다. additive schema/호환 adapter를 우선하고 rollback으로 승인/Audit를 지우지 않는다. 데이터 이관은 승인된 역매핑 또는 forward-fix 절차를 구체화한다. MariaDB DDL의 implicit commit을 고려해 단일 transaction rollback 가능으로 오인하지 않는다.
5. row count/FK orphan/trigger·중복/사용 이력·동시성·Audit 실패 rollback·권한/IDOR·source/compile/output hash·멱등을 검증한다.
6. SOP/CSV 영향·업무/QA 및 다음 gate 환경/변경 범위 승인을 확인한 뒤 시행한다. 현재 승인/전자서명/change control 번호를 생성하지 않았다.

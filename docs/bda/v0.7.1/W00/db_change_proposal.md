# W00 DB 변경 제안 — 실행하지 않음

2026-12-08 / 기준선 v0.7.1. **제안서이며 DDL·migration·seed·데이터·권한 변경 0건**. 실제 DB 미접속으로 적용 이력·FK·데이터 분포·사용 여부는 UNVERIFIABLE이다. 아래 물리명은 소스에 있는 이름과 목표 논리 후보를 구분한다. CREATE/ALTER/DROP 실행 파일은 만들지 않았다.

## 실제 확인 범위와 물리 대응

소스에는 SQL migration28개 + Java migration15개(V1~V43), 고유 CREATE TABLE 선언143종이 있다. 이는 과거 선언의 합집합이며 **현재 DB 테이블143개라는 뜻이 아니다**. Java/SQL 후속 ALTER·DROP, DB별 분기·적용 실패는 실 DB metadata 및 Flyway 이력 없이는 확정할 수 없다. `source_schema_crosswalk.csv`는 SQL CREATE/ADD 일부 컬럼과 CREATE FK, 전체 선언 위치를 묶은 색인이다. Java migration·복합 제약/삭제를 포함한 정본 DDL dump가 아니다. 실제 컬럼·인덱스·FK·grants 대조는 DEV-DB-01로 막혀 있다.

| 영역 / 현재 소스 물리 구조 | 현재 소스 컬럼·FK | 목표와 재사용 판단 |
|---|---|---|
| users / 시스템 역할·메뉴 | user_id VARCHAR(50), department/position/grade code FK, hire/resignation, auth_epoch; user_system_roles·user_menu_action_permissions | UUID/BIGINT 사용자로 재생성하지 않는다. 현직자/예정 퇴사일·세부 capability만 보완 |
| bda_project | project_id VARCHAR(36), project_type MV/SA, study_no, species/matrix item_revision FK, 기관 역할별 FK; UNIQUE(project_type,study_no) | Project 정본 재사용, MV↔SA 링크 금지. lifecycle ACTIVE/INACTIVE/CLOSED와 문서 Draft 상태를 분리 |
| bda_study | study_id VARCHAR(36); project17_id UNIQUE FK→project, legacy project_id도 존재 | 새 Study 중복 생성 금지. 기존 호환 컬럼 의미·실 FK를 확인하고 1:1 canonical 소유 관계 명시 |
| bda_organization | organization_id UUID, S/B 유형·3자리 코드, name_ko/en/address/address_en/phone/website | SPONSOR=S, TEST_FACILITY=B adapter; manufacturer_eligible 추가 제안. 기관 역할 snapshot 재사용 |
| bda_project_user_assignment | project_id FK, user_id FK→users, role_code_id FK→role policy, active/effective/order/revision | 역할별 cardinality·직무분리·사용시점 snapshot 재사용; 논리 OPERATIONS_DIRECTOR↔물리 OPERATION_DIRECTOR adapter 유지 |
| bda_project_schedule | project_id, schedule_code_id FK→system_codes; planned/actual_date/status/reason, source_document_version_id→snapshot; UNIQUE(project,event) | 4일정 이벤트 재사용, 확인자/시각/정책 revision 보강 |
| bda_analysis_code_* / bda_analysis_revision_review | item immutable revision, lifecycle, current pointer, 과거 검토/승인 이력 | 단순 ACTIVE를 승인으로 해석하지 않음. 승인 완료 revision 조회·개정·review event를 기존 구조에 연결 |
| bda_unit | unit_code PK, symbol, dimension, DECIMAL(24,12) factor, approval_status/revision, analysis_item_revision_id bridge | 중복 마스터 신설 금지. DEC-UNIT-01에서 UNIT 단일 정본·승인 revision·기존 FK 보존 방식 확정 |
| bda_resource / revision / lot / lot_revision | UUID, immutable content_json+hash, master/lot current pointer, composite FK | 표준품·시약·기기를 별도 마스터로 다시 만들지 않음. typed whitelist/이미지/CoA 근거 보강 |
| bda_document_resource / concentration | document FK, 역할/slot/순서, master+lot revision, content snapshot; 문서 소유 농도 | 기존 기록 유지. 새 Draft에서 Study 소유 typed method/levels/usage를 정본으로 사용하도록 명시 이관 |
| bda_study_resource_use / set | study FK, REAGENT/EQUIPMENT, master/lot revision, include/order/state, content_json/hash, row_revision | 실제 Study collection 구조 존재. 8열·선택/순서·해시 재사용, 원천 enum·근거·표준품 역할은 보완 |
| bda_document_template / sections / blocks | template UUID, 원본 asset/hash·버전·test_enabled; 목차·블록 | 신규 중복 template master 대신 승인상태·범위·생명주기·manifest 연결 보강 |
| bda_field_definition / alias / catalog_revision / entry | stable definition ID, source path/read adapter/selector, immutable catalog revision | 관계 registry/정규화 exact alias·과거 alias 재할당 금지 추가 검증 |
| bda_template_marker_occurrence / binding_group / mapping_issue | 발생위치·그룹·이슈·render snapshot 구조 | 95 발생 identity·기존 SDT48/신규47·비표식 finding 분류 및 approval evidence로 확장; 동일 문구 자동 해결 금지 |
| bda_word_program_map / compile / mapping_snapshot | mapping JSON, compile artifact/hash, frozen manifest | 원본·compiled·catalog·snapshot revision을 결합; 4cell별 manifest와 추가 구조SDT 집계 |
| bda_study_document / document_snapshot | document FK→Study/template, protocol/version/status/draft_revision, immutable snapshot/hash | 정식 승인/서명·발행·대체 상태와 TEST_ONLY checkpoint 분리; 시험 snapshot 재사용 |
| bda_plan_source / import / MVR draft·checkpoint / report mapping | source snapshot/hash·승계 diff·3층 매핑·CAS | 공식 승인 source eligibility·같은 Project·고정 승인 snapshot·직접입력 provenance 추가 |
| ba_audit_events / bda_audit_change / impacts / system_access_logs | actor·UTC·request·field before/after 및 impact; 접속 사건 별도 | 기록을 복제해 두 감사 정본을 만들지 않음. 업무 사건→field delta/impact 연결, access 이력 목적 구분; 실제 DB append-only 통제 확인 필요 |

증거: V7/V8/V16/V19/V21/V22/V23/V27/V29/V31/V33/V34 SQL, V15/V32/V35/V36/V37/V38/V41 Java, V43 SQL 및 `technical_inventory.json`. 모든 FK 표시는 **선언 근거**이며 live FK 검증이 아니다. lifecycle/상태/유형은 FK만으로 충분하지 않아 서비스 검증과 AC가 필요하다.

## 승인받을 변경 묶음과 DDL 후보

| 제안 ID / 게이트 | 변경 후보(실행 금지) | 핵심 제약 및 검증 |
|---|---|---|
| DBP-01 G1 | 기관 manufacturer_eligible boolean, 승인/비활성 lifecycle 보강 | ACTIVE SPONSOR+eligible만 대조약 제조사로 선택. 기존 행 자동 true 금지, 422 REFERENCE_MANUFACTURER_NOT_ELIGIBLE |
| DBP-02 G1 | 기존 code review/revision 구조에 approved revision eligibility·승인사건·현재 승인 pointer | DRAFT/IN_REVIEW/APPROVED와 ACTIVE/INACTIVE 분리. 새 개정은 과거 승인 snapshot 불변, 미승인 최신 revision 자동 승계 금지 |
| DBP-03 G1 | UNIT canonical reference/adapter·기존 bridge 제약 강화 | 현 analysis catalog+unit bridge와 명세의 common UNIT 논리정본 중 한 저장 체계만 유지. 명칭만 맞추려 복제 금지; 사용 이력·환산 규칙·기존 snapshot 보존 |
| DBP-04 G1 | 기존 template/occurrence/issue에 승인 범위·정식 상태·finding 분류/reason/owner/evidence/revision, binding manifest 관계 | 95 source occurrences, unique(tag,template revision), unique w:id in package, existing SDT 재사용 검증, mapping 상태와 reason 분리, row revision CAS |
| DBP-05 G1 | 세부 template/catalog/QA capability와 승인 이벤트 | 기존 메뉴 VIEW/WRITE와 서버 capability 이중 경계; 원본 다운로드 감사. 사람 업무/QA 승인 별도 |
| DBP-06 G2 | 목표 bda_study_analysis_method 및 calibration/QC level typed 구조 — 해당 의미 정본이 실제 DB에 없는지 먼저 검증 | method study_id UNIQUE FK, material usage FK·코드 revision FK·UNIT revision; Decimal precision/scale 승인 후 결정; sequence UNIQUE, 농도 음수/중복/무단 환산 금지 |
| DBP-07 G2 | Study material usage typed 소유행: 기존 collection 확장 대 별도 bda_study_material_usage 최소 구조 비교 | purpose STANDARD/INTERNAL_STANDARD/STABILIZER 단일 역할 cardinality; master/lot revision·확정값·상태·근거. method 내부표준품과 5.1 동일 usage |
| DBP-08 G2 | collection projected value별 provenance enum·evidence·confirmed revision, Lot/CoA 자산 관계 | LOT_COA/MASTER/APPROVED_OVERRIDE/NOT_APPLICABLE; 기존 STUDY_OVERRIDE는 근거 없는 승인으로 자동 전환 금지. 보고서는 actual Lot/CoA 필수 또는 관리 비대상 승인 근거 |
| DBP-09 G2 | schedule 확인자/UTC·확인 정책 revision, 현직자 검증 | planned/actual 상태별 제약·시점 snapshot, 담당자 future resignation일 경계·단일/복수 cardinality |
| DBP-10 G2 | 서버 Draft aggregate/field revisions·구조화 Rich Text 저장·audit delta/outbox를 기존 snapshot/editor 모델에 추가 | AUDITED_PERSISTED_DRAFT 원자적 저장, audit 실패 rollback, idempotency/CAS/409; raw text는 정본 아님. buffer 기본 OFF |
| DBP-11 G3 | 기존 compile/preview/output과 row output instance 연결 및 postflight 결과 | original/compiled/input/render hash·환경 revision; 0/1/N, header/footer/TOC, unhandled-story 발견 시 발행 차단 |
| DBP-12 G4 | document approval event/version+승인 snapshot+검토/배포 파일 관계·retirement 이력 | DRAFT→IN_REVIEW→DOCUMENT_APPROVED→SIGNED/ISSUED→RETIRED/SUPERSEDED. snapshot 승인, 파일 변환의 의미 동등성·관련 hash 고정; 이벤트 조작 불가 |
| DBP-13 G4 | MVR source eligibility/import/diff·legacy verification 상태 보강 | 공식 승인 문서만 원천, P1 checkpoint 불가, 같은 Project/type, source snapshot 고정; 재치환은 명시 선택·차이/사유 |
| DBP-14 G4 | field audit query/review/export job·동일 문서 version diff index/metadata | field/record/scope/revision/date index, masked value, export TTL/quota/cancel/hash·CSV injection; 원본 감사 UPDATE/DELETE 불가 검증 |

각 변경은 기존 구조의 의미 적합성을 먼저 확인해 ALTER/관계 보강을 우선한다. 신규 논리 모델이 필요할 때만 신규 테이블을 제안하며 정확한 컬럼명·데이터형·제약명은 RO 검증과 업무/QA 변경관리 후 확정한다. 다른 gate 항목을 G1에 묶어 실행하지 않는다.

## 상태 호환 및 값 이관

| 현행 관찰(소스) | 목표 / 주의 |
|---|---|
| code state ACTIVE 즉시 사용, 과거 review 구조 남음 | 승인 완료 revision과 lifecycle 분리. 기존 ACTIVE를 일괄 APPROVED로 승격 금지 |
| mapping PENDING_FIELD/PENDING_REPEAT/PENDING_CONDITION, legacy 검토 상태 | UNMAPPED/REVIEW_REQUIRED/AUTO_CONFIRMED/CONFIRMED/DEFERRED + FEATURE_MISSING/UNVERIFIABLE reason. 라벨 변경만으로 확정 불가 |
| template DRAFT/test_enabled | MAPPED_APPROVED와 ACTIVE/INACTIVE/RETIRED, P1/FULL 범위·발행 가능 여부를 별도 기록 |
| Project/Study 운영 DRAFT, Doc DRAFT/checkpoint | Project lifecycle과 Document 승인 상태 구분. checkpoint=P1_DATA_CONFIRMED도 TEST_ONLY |
| collection LOT_REVISION/MASTER_REVISION/STUDY_OVERRIDE | 새 원천 의미를 증거로 대조. LOT_COA/APPROVED_OVERRIDE 자동 등치 금지; 증거 미확인은 UNSET/REVIEW_REQUIRED |
| UNSET/NOT_APPLICABLE/VALUE 일부 사용, override NA 금지 | 정본 세 값 상태 보강, 누락=NA 금지, NA 사유/허용 범위·출력 문안 승인 |

기존 UUID FK를 새 BIGINT 예시로 치환하지 않는다. EAV/JSON 값은 의미·type·scope·revision·중복/NULL 분포 확인 후 이관한다. source id→target id·hash·상태의 대조표를 제한된 저장소에서 보관하고 원본값을 일반 보고서에 복사하지 않는다.

## 보존·이관·rollback 검증 계획

1. 승인 RO 계정/마스킹 schema extract에서 실제 테이블·컬럼·FK·CHECK·UNIQUE·index·Flyway 이력·계정 grants를 확인한다. 필요한 분포만 집계하고 소수 집계·개인값은 마스킹한다.
2. 허용된 비운영 fixture 환경에서 expand→의미 대조 및 data migration→dual-read 검증→contract를 순차 시험한다. 앱 자동migration 범위를 승인 계획에 고정한다. MariaDB DDL implicit commit 때문에 단일 transaction rollback을 보장한다고 쓰지 않는다.
3. 전후 row count의 범주화 집계·FK orphan/중복/NULL·revision/hash·사용 중 참조·기존 snapshot render 불변을 검증한다. 과거 승인·서명·감사 기록을 새 정책으로 소급 재작성하지 않는다.
4. backfill 실패/감사 실패/동시 저장·409/중간 파일실패/재시작·재시도 시험을 수행한다. 앱 데이터+audit 동일 transaction, 파일 staging→atomic publish/outbox 및 orphan 복구를 검증한다.
5. rollback은 신규 empty schema에서 down/recreate 가능 범위와 불가역 데이터 변환을 분리한다. 보호 대상 복구 정책은 승인된 운영 절차를 따른다. 아래 사용자 요청의 무백업 초기화가 승인되면 삭제된 데이터는 복구 불가이며 일반 이관 rollback과 구분한다.
6. 삭제/contract는 실제 참조·사용 이력·공식 문서·보존 평가와 삭제 목록 승인 후에만 수행한다. 현 단계에는 어느 테이블도 미사용/삭제 가능으로 확정하지 않았다.

## 사용자 요청 초기화 — 별도 후속 승인 대상

사용자는 **G1 시작 시 기존 미사용 테이블 및 기존 Project/Study 관련 데이터를 삭제 후 재처리**하도록 요청했다. W00에서는 이 요청을 제안서에 반영했으며 실행하지 않는다. 이전 대화의 무백업 요구를 보존하되 대상·환경·참조와 정식 기록 보존 충돌을 확인해야 한다. `scope_reset_proposal.md`에 삭제 후보 계열/보호 범위/선행조건을 구체화했다.

기존 V35는 bda_sample_collection_timepoint/bda_sample_logistics/bda_template_release_test의 빈 테이블·외부 FK 확인 후 DROP하는 소스다. **실제 적용/현재 존재 여부는 미확인**이다. migration 파일 존재나 런타임 검색 미검출만으로 현재 미사용·빈 테이블 판정을 하지 않는다. bda_reset_execution은 backup_sha256 필수 구조가 있으므로 사용자 무백업 초기화와 호환되는 실행 증적 설계를 승인받아야 한다. 이를 피하려 임의 backup hash나 승인 기록을 만들지 않는다.

## 미결 결정 및 승인

DEV-DB-01 RO/마스킹 schema 증거, DEC-UNIT-01 UNIT 정본·기존 revision 참조, DEC-CODE-01 승인 정책/이관, DEC-RBAC-01 역할·업무 QA 직무분리, DEC-RICH-01 원본 compound 슬롯 0개의 실제 편집 위치, DEC-DATA-01 초기화 목록/환경/보존·무백업 처리, DEC-LIMIT-01 Decimal·UAT/NFR 목표 revision이 미결이다. 결과 제출 후 STOP. DB 제안 문서가 DDL/삭제/권한 변경 승인으로 작용하지 않는다.

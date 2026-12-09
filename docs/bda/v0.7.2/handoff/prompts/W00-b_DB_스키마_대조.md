# W00-b. DB 테이블·컬럼·FK 대조 · alias 매핑 · 변경안

공통 규칙: 이번 세션은 W00(읽기 전용)의 하위 단계 하나만 수행한다. CLAUDE.md의 절대 규칙을 따른다. 코드·설정·DDL·데이터·권한·템플릿을 변경하지 않고, 앱 기동·Gradle·DB 접속을 하지 않는다. 쓰기는 docs/bda/v0.7.2/W00/ 아래 문서뿐이다. 승인·PASS를 만들지 않는다. 접근 불가·미확인은 UNVERIFIABLE/BLOCKED로 기록하고 추정하지 않는다. 실제 데이터·비밀값·개인정보를 문서에 옮기지 않는다. 끝나면 W00/handoff.md에 이 단계 결과와 미완료 항목을 추가하고 정지한다.

읽을 명세: §3·§3.1·§3.2 (70–107행), §4 (108–120행), §5 (121–123행), §7.1 (136–233행), §8 (729–744행). W00-a의 W00_report.md 섹션 A~D와 W00/input/ 파일을 먼저 읽는다.

입력 우선순위(명세 §2.3): 저장소의 DDL/migration/mapper/엔티티 → 사용자가 제공한 W00/input/schema_nodata.sql(데이터 없는 스키마) → 마스킹 추출본. 이 세션은 DB에 접속하지 않는다. 입력이 없으면 해당 항목은 UNVERIFIABLE이다.

수행:
1. 논리 엔터티별 실제 테이블/컬럼/FK/인덱스/제약 대응표 작성: project, study, organization, user(+인사정보), project_personnel, project_schedule, document, document_version, document_relation, 분석조건(method·calibration_level·qc_level·material_usage), 표준품 master/lot, reagent·equipment master 및 study 사용행, 공통코드(UNIT 등)+revision, field catalog/alias, template/template_version/occurrence/binding/finding, audit, request. 각 행에 IMPLEMENTED/PARTIAL/MISSING/REWORK_REQUIRED/UNVERIFIABLE와 근거(파일:행 또는 스키마 위치)를 쓴다. 명세에 없는 이름으로 이미 구현된 것은 '대응 후보'로만 적고 확정하지 않는다.
2. 저장소의 migration/DDL과 제공된 스키마 덤프의 차이(drift)를 찾는다. Codex가 개발 DB에만 적용하고 저장소에 남기지 않은 변경이 있는지 목록화한다.
3. 템플릿 토큰의 실제 컬럼 대조: template_occurrences_seed.csv의 직접 컬럼 표식($$table.column$$)이 실제 존재하는지(존재/없음/UNVERIFIABLE)만 기록한다. 존재해도 의미·scope·권한·cardinality 검증 전에는 확정하지 않는다. 한글 alias(예: 분석책임자, 표준품_*, 시약명)는 역할별 참조형으로 어떤 컬럼 조합이 필요한지 후보만 제시한다.
4. 상태 사전 대응: 기존 구현의 상태명(매핑·자리표시자·문서 상태)이 명세 §3.2와 다르면 대응표와 이관 계획을 쓴다.
5. 삭제·이력·동시성 규칙(§7.5.2, §7.6)과 FK ON DELETE 정책, row_revision/audit 컬럼 유무를 확인한다.

산출물:
- W00/db_change_proposal.md : 현행→목표 모델, 변경 필요성, DDL 후보(실행 금지, 코드블록으로만), 보존·이관·rollback 방안, 검증 계획, 위험·승인 필요 사항, '하지 않는 것'(삭제·파괴적 DDL 없음).
- W00/W00_report.md 섹션 E(DB 현황), F(alias↔컬럼 대응) 추가.
- W00/template_occurrences_seed.csv 의 mapping_state·note 열 갱신은 하지 말고, 별도 W00/alias_column_map.csv 로 작성한다.
- change_targets.csv에 DB 행 추가, handoff.md 갱신.

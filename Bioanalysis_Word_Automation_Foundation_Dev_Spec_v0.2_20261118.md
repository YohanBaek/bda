# 검체분석 계획서·보고서 Word 자동 작성 시스템 — 기초 개발 명세

- 버전: v0.2 / 작성일: 2026-11-18
- 상태: 개발 검토용 제안. 실제 제품 구현·DB 적용·운영 배포 승인과 구분한다.
- 참고 프로젝트: `D:/WORKSPACE/ustv`
- 조사 기준: `master`, HEAD `a289d9fa85b8dde74dd158f025894cc6e4a025c5`
- Git remote: `https://github.com/YohanBaek/USTV` — 로컬 설정 확인이며 원격 동기화 확인은 아니다.
- 조사 방식: migration 및 Java/Thymeleaf/Gradle 정적 검토. 실제 DB·로컬 비밀 설정·환자/고객 자료 미접근, 앱·시험 미실행.

## 1. 목적과 적용 방향

USTV의 사용자·메뉴·권한·공통코드·공지·접속이력·화면 구성 패턴을 참고하여, 검체분석 과제 정보를 입력하고 승인된 Word 양식에 매핑해 계획서와 보고서 DOCX를 생성하는 시스템을 설계한다.

초기 업무 가정은 임상시험 검체분석, 특히 약물 농도 분석 과제이다. 다른 분석 업무에도 사용할 수 있도록 분석물질·검체 종류·분석법은 마스터로 분리한다. 생동성/PK 통계 처리, LIMS, 기기 원자료 처리 자체는 초기 범위에 포함하지 않는다.

제품은 **USTV 공통 기반과 UI/UX를 선별 적용하는 독립 애플리케이션**으로 확정한다. 자체 실행 프로세스·계정·설정·DB·파일 저장소·배포 단위를 갖고 USTV/CRM의 가동에 의존하지 않는다. 독립형은 사용자/계정 데이터와 비밀 설정을 복사하지 않고 신규 설치·신규 계정으로 구성한다. 이 문서는 USTV의 기존 단계별 MVP·100개 AC·실행 manifest를 변경하지 않는다.

초기 구현은 결정적 템플릿 병합을 기본으로 한다. AI 서비스 관리·연결 확인·모델 동기화·선택 모델 생성 테스트는 초기 필수 기능이다. 문서 AI 보조 작성은 선택 기능이며 AI는 원자료·분석 결과·결론·서명자 정보를 추정하거나 누락값을 만들어 넣지 않는다.

## 2. 현재 USTV에서 확인한 공통 기반

아래는 코드와 DDL의 존재를 확인한 결과이며, 현재 실제 DB 구조 또는 실행 검증 결과가 아니다. 경로는 프로젝트 루트 기준이다.

### 2.1 기본 테이블

| 실제 테이블 | 확인한 주요 컬럼/제약 | 활용 방향과 보완점 |
| --- | --- | --- |
| `users` | PK `user_id` VARCHAR(50), password(100), user_name(80), email(150), role(20), is_active, must_change_password, 생성/수정일 | 사용자·로그인 기반. 기존 비밀번호/사용자 레코드는 복사하지 않는다. 작성·검토·승인 업무 역할은 별도 정의 |
| `system_menus` | PK menu_id, menu_group(40), menu_name(80), UNIQUE menu_url(150), icon, sort_order, is_active | 메뉴 표시 관리. URL 허용 코드와 함께 확장해야 함 |
| `user_menu_action_permissions` | PK(user_id,menu_id,action_code), 사용자/메뉴 FK | VIEW/WRITE/DELETE/DOWNLOAD/UPLOAD 기반. 과제 멤버십·문서 상태 검사를 추가 |
| `system_codes` | PK code_id, group_code/group_name, code_value/code_name, sort_order, is_active, UNIQUE(group_code,code_value) | 문서 종류·검체·분석법 등 관리. 사용된 코드 의미 변경과 삭제 통제 필요 |
| `system_notices` | notice_id, title, content, author_id FK, view_count, is_pinned/is_popup, start_date/end_date, is_active, 생성/수정일 | 공지·점검·양식 변경 안내. 문서 승인/교육 이수 근거로 대체하지 않음 |
| `system_audit_logs` | audit_id, actor_id, action, target_id, created_at | 관리 기능 이벤트 기록. 업무 변경 전후·이유·문서 버전 표현은 별도 확장 필요 |
| `system_access_logs` | 사용자, event_type, 메뉴/경로/메서드, result, http_status, IP, user_agent, created_at | 접속/다운로드 이력 패턴. 민감값을 URL·로그에 포함하지 않음 |
| `authentication_attempts` | user_id FK, failed_count, observation_started_at, locked_until | 로그인 실패/잠금 관리 패턴 |

기본 테이블 정의: `src/main/resources/db/migration/V1__legacy_management_schema.sql`.
로그인 실패 및 과제/버전 기반 정의: `V2__foundation_scope_revision_audit.sql`.

### 2.2 재사용 검토할 소스

| 경로 | 현재 책임 | 적용 시 작업 |
| --- | --- | --- |
| `src/main/java/com/ibc/ustv/admin/dto/AdminModels.java` | 사용자·메뉴·코드·공지 모델/입력 검증 | 공통 모델 선별, 업무 DTO 분리 |
| `admin/controller/AdminController.java` | `/admin/users`, `/admin/menus`, `/admin/codes`, 공지 편집 | 기존 CRUD 흐름 참고, 서비스 권한 검사 유지 |
| `admin/service/AdminService.java` | 비밀번호 정책, 최종 관리자 보호, 메뉴/코드/공지 저장, 공지 게시기간 | 업무 서비스와 분리. 코드 사용 중 변경·동시 수정 보완 |
| `admin/repository/AdminMapper.java` | 애노테이션 기반 MyBatis SQL | 명시 필드 조회/바인딩 방식 참고, 비밀번호가 화면 모델에 유출되지 않도록 분리 |
| `admin/service/MenuPermissionService.java` | URL별 지원 작업·권한·경로 매핑 | 신규 URL, 지원 작업 및 요청별 매핑 확장 필수 |
| `config/SecurityConfig.java` | BCrypt, 로그인/실패/로그아웃, URL 접근 규칙, 세션 고정 보호 | 신규 경로를 명시 규칙에 포함, CSRF 유지 |
| `config/AccountAccessInterceptor.java`, `config/WebConfig.java` | 계정/요청 접근 통제 연결 | 신규 화면·직접 URL·비밀번호 변경 강제 흐름 검증 |
| `config/AccessLogFilter.java`, `config/AccessLogRecorder.java` | 접속이력 수집 | 생성/다운로드 결과와 민감정보 제외 정책 추가 |
| `common/controller/SystemController.java` | 공지 목록/상세, 비밀번호 변경 | 공통 기능 유지 |
| `common/controller/PageAdvice.java` | 공통 화면 컨텍스트 | 메뉴·사용자 표시 연결 검토 |
| `templates/admin/list.html`, `templates/admin/form.html` | 공통 관리 목록/입력 화면 | 기본 관리 화면 참고 |
| `templates/fragments/system.html` | 헤더/사이드바/공통 오류 | 제품명·내비게이션 교체, 기존 UI 패턴 활용 |
| `templates/system/notices.html`, `notice.html`, `password.html` | 공지·비밀번호 화면 | 공통 관리 기능 |
| `foundation/FoundationService.java`, `FoundationMapper.java` | 과제 역할, row_revision, 승인본 불변, 감사 기록 | 통제 패턴 참고. 현재 DRAFT/APPROVED만으로 새 문서 흐름을 충족하지 않음 |
| `database/DatabaseMigration.java` | 명시적 별도 migration 실행 | migration/runtime 계정 분리 유지 |

Java 경로에서 앞에 생략된 패키지는 `src/main/java/com/ibc/ustv/`, 화면 경로는 `src/main/resources/` 기준이다.

### 2.3 소스 확인에 따른 주요 제약

1. `MenuPermissionService.supports()`·`menuUrl()`은 허용 URL을 명시한다. 메뉴 행만 추가하면 표시/허용이 완성되지 않는다. `SecurityConfig`의 신규 경로 규칙도 함께 추가한다.
2. 현재 작업 코드는 VIEW/WRITE/DELETE/DOWNLOAD/UPLOAD이다. REVIEW/APPROVE는 지원되지 않는다. 초기에는 WRITE와 과제별 REVIEWER/APPROVER 역할을 함께 검사하고, 독립 작업 권한 도입 시 모델·검증 정규식·관리 UI·회귀시험을 함께 변경한다.
3. 전역 ROLE_ADMIN이 메뉴 권한을 얻는 것과 과제 문서를 읽거나 승인할 권한을 얻는 것은 구분한다. 업무 API는 관리자도 과제 멤버십을 확인한다.
4. 현재 `foundation_versions`는 title/content 중심이고 `FoundationService`는 content UTF-8 60,000바이트 제한을 둔다. 대량 결과표·DOCX 원본 저장 용도로 직접 전용하지 않는다.
5. `work_project_profiles`는 제품명/제품버전/시험 대상 범위를 갖는 USTV 시험 업무 모델이다. 검체분석 프로파일로 재해석하지 않는다. `work_objects.kind`도 제한된 CHECK 값을 가지므로 기존 DOCUMENT에 임의 업무 의미를 덧씌우지 않는다.
6. `work_documents`의 원본 BLOB/추출 기능 존재는 Word 생성 기능의 존재를 의미하지 않는다. Gradle 선언에서 DOCX 생성 전용 라이브러리는 확인되지 않았다.

### 2.4 기술 기준

현재 `build.gradle` 선언은 Java 17, Spring Boot 4.1.2, MyBatis starter 4.0.0, Thymeleaf, Spring Security, MariaDB driver, Flyway, H2 시험 구성이다. 이는 로컬 선언 관찰이며 버전의 지원 상태·상호 호환성·보안 상태 검증을 뜻하지 않는다. 신규 프로젝트 착수 시 공식 지원 정보와 격리 빌드로 스택을 확정한다. USTV의 버전을 이 문서만으로 변경하지 않는다.

## 3. 초기 개발 범위

| 포함 | 후속/제외 |
| --- | --- |
| 사용자·메뉴·권한·코드·공지·접속이력 | 기존 사용자/비밀번호·CRM 코드/DB/계정/설정 복사 |
| 과제·과제별 멤버·분석 대상/검체/분석법 정보 | LIMS·EDC·기기 직접 연동(AI Provider 연동은 포함) |
| BAP·BAR·MVP·MVR 표준 템플릿 각 1종(총 4종) | 모든 고객사 양식 자동 호환 |
| 구조화 입력, 검증, 원본 결과표 업로드·매핑 | 기기 원자료 재처리, 검증되지 않은 통계/농도 산출 |
| 문서 버전·검토·내부 승인·개정·DOCX 생성/다운로드 | 법적 전자서명, PDF 변환, 운영 배포 |
| 출처·입력 스냅샷·생성 파일 해시·감사이력 | AI 자동 결론 확정, 규제 적합성 자동 판정 |

문서 자동 작성은 승인된 입력과 양식을 조합하는 기능이다. 분석 수행, 결과의 과학적 타당성 확인 및 최종 내용 승인은 담당자의 업무로 남는다. 규정 적합성 표방은 별도 요구사항·검증 범위가 확정된 후에 다룬다.

## 4. 사용자 흐름과 메뉴

1. 관리자가 계정·메뉴 권한·공통코드를 설정한다.
2. 과제 관리자가 과제를 만들고 작성자·검토자·승인자·열람자를 배정한다.
3. 과제 공통정보와 분석정보를 입력하고 계획서 초안을 작성한다.
4. 잠정 DOCX를 생성해 문구·표·레이아웃을 확인하고 검토를 요청한다.
5. 검토 완료 후 승인자는 특정 문서 버전·입력 스냅샷·템플릿·생성 파일을 확인해 내부 승인한다.
6. 보고서는 특정 승인 계획서 버전을 참조해 생성하고 결과표·실제 수행내용·편차·결론을 작성한다.
7. 보고서도 검토/승인 후 다운로드한다. 수정은 새 개정으로 진행하고 이전 산출물을 보존한다.

| 메뉴 | 제안 URL | 핵심 화면 |
| --- | --- | --- |
| 대시보드 | `/bioanalysis` | 내 과제·작성/검토 대기·실패 생성 작업 |
| 검체분석 과제 | `/bioanalysis/studies` | 목록·정보·멤버·분석물질/검체/분석법 |
| 계획서 | `/bioanalysis/plans` | 과제별 목록·절별 입력·누락 검증·버전 비교 |
| 보고서 | `/bioanalysis/reports` | 승인 계획서 선택·결과표 연결·편차·결론 |
| Word 템플릿 | `/bioanalysis/templates` | 양식 업로드·매핑·시험 생성·활성 버전 |
| AI 서비스 관리 | `/system/ai-services` | 서비스·모델·연결 확인 및 모델 동기화·생성 테스트 |
| 생성 이력 | `/bioanalysis/jobs` | 처리 상태·실패 사유·산출물·출처 |
| 사용자/메뉴/공통코드/공지/접속이력 | 기존 관리 경로 패턴 | 독립 설치 시 제품명·권한 정책 적용 |

메뉴 조회권한과 과제 역할을 AND 조건으로 검사한다. OWNER는 멤버 관리, AUTHOR는 초안 작성/입력, REVIEWER는 검토, APPROVER는 승인, READER는 허용된 문서 열람을 담당한다. 역할은 복수 배정 가능한 별도 모델로 설계한다. 승인자가 초안 작성자와 같으면 차단하는 것을 기본 제안으로 하며 회사 절차에 맞춰 확정한다. 개발 1인 조건은 실제 업무의 독립 검토/승인을 대신하지 않는다.

## 5. 입력 항목 및 문서 구성

### 5.1 공통정보

- 과제번호, 의뢰자, 임상시험/프로토콜 번호·버전, 시험 제목, 시험기관/분석기관.
- 문서번호·종류·업무 버전·작성일·언어·담당자·검토자·승인자.
- 분석물질 및 대사체, 검체 종류/매트릭스, 분석법 식별자·버전, 관련 SOP 식별자·버전.
- 예정/실제 분석기간, 보관조건, 대상 검체 범위. 대상자 정보는 초기에는 합성 식별자만 사용.

### 5.2 계획서 제안 목차

| 절 | 입력/매핑 항목 |
| --- | --- |
| 표지·문서 이력 | 제목, 문서번호/버전, 기관, 작성/검토/승인 표시란, 개정 사유 |
| 목적·적용범위 | 분석 목적, 과제 범위, 참조 프로토콜 |
| 역할·책임 | 분석책임자, 담당자, 검토자, 승인자 |
| 검체 관리 | 수령·식별·운송·보관·인수인계·반환/폐기 계획 |
| 분석방법 | 방법 번호/버전, 장비, 표준품/시약 정보, 검량선·QC 구성 |
| 평가·재분석 기준 | 담당자가 정한 판정 기준, 재분석/ISR 적용 여부와 근거 |
| 데이터 처리 | 결과표 형식, 단위, 표시 자릿수, BLQ/결측 표현 |
| 편차·기록 보관 | 편차 처리, 관련 SOP, 기록 보관 계획, 첨부 목록 |

기준값을 프로그램에 임의로 고정하지 않는다. ISR 등 미적용 항목은 적용 여부·사유를 명시하며 실제 양식으로 목차를 확정한다.

### 5.3 보고서 제안 목차

- 승인 계획서 식별자·버전·해시와 실제 수행 기간/방법 버전.
- 검체 수령/분석/재분석 집계 및 차이 사유, 실제 보관 이력의 요약.
- 분석 배치 및 검량선/QC 결과의 담당자 확인 요약, 결과 농도표.
- 계획 대비 변경·편차·재분석·ISR 결과(적용 시), 영향 평가.
- 결과 요약과 담당자가 검토한 결론, 첨부자료/원자료 식별정보, 개정 이력.

보고서 작성 시 계획서의 목표/예정 값을 실제 수행 결과로 자동 변환하지 않는다. 계획에서 복사한 문구는 출처를 표시하고 실제 수행 확인을 요구한다.

## 6. 신규 업무 데이터 모델 — 제안

아래는 논리 모델이며 실행 DDL이 아니다. 독립형의 새로운 migration V1부터 공통 스키마를 정리한다. USTV/CRM의 기존 migration은 수정하지 않는다.

| 제안 테이블 | 주요 필드/관계 |
| --- | --- |
| `ba_studies` | study_id UUID PK, study_code UNIQUE, title, sponsor, protocol_no/version, active, row_revision, 생성/수정자·시각 |
| `ba_study_members` | PK(study_id,user_id,role), active, 사용자 FK, AUTHOR/REVIEWER/APPROVER/OWNER/READER |
| `ba_analysis_profiles` | profile_id, study_id, analyte, matrix, method_no/version, unit, 보관조건, row_revision |
| `ba_documents` | document_id, study_id, document_type BAP/BAR/MVP/MVR, document_no, latest_business_version |
| `ba_document_versions` | version_id, study_id, document_id, business_version, row_revision, workflow_state, payload_schema_version, payload_json, content_hash, based_on_plan_version_id, 개정 사유 |
| `ba_document_sources` | study_id, version_id, field_path/section_key, source_file_id, sheet/row/column 또는 문서 절, source_hash, 확인자/시각 |
| `ba_template_versions` | template_version_id, template_key, document_type, business_version, schema_version, blob_key, sha256, manifest_json, validation_state, 활성 상태 |
| `ba_source_files` | file_id, study_id, 원본명, media_type, 크기, sha256, blob_key, 업로더·시각, 검사 상태 |
| `ba_import_batches` | import_id, study_id, source_file_id, mapping_version, 원본/정상/오류 건수, import_state, 오류 요약, row_revision |
| `ba_result_rows` | row_id, study_id, import_id, original_row_no, 합성 검체번호, analyte, 결과값 원문, numeric_value nullable, qualifier, unit, batch_id, included, 제외 사유 |
| `ba_generation_jobs` | job_id, study_id, version_id, template_version_id, snapshot_id, input_hash, generator_version, idempotency_key, job_state, attempts, error_code, 작업자·시각 |
| `ba_input_snapshots` | snapshot_id, study_id, version_id, template_version_id, 정규화 입력/결과 포함범위/코드 표시명/출처 목록, snapshot_hash, 생성시각 |
| `ba_generated_files` | generated_file_id, study_id, job_id, blob_key, sha256, size_bytes, DRAFT/RELEASED 구분, 생성시각 |
| `ba_document_reviews` | review_id, study_id, version_id, snapshot_id, generated_file_id, REVIEW/APPROVE/RETURN, actor_id, reason, reviewed_hash, 시각 |
| `ba_audit_events` | event_id, study_id, actor_id, action, target_type/id, version_id, before/after_revision, 변경 필드/마스킹 요약, reason, recorded_at |

모든 자식은 `(study_id, 식별자)` 복합 UNIQUE/FK로 다른 과제의 객체 연결을 막는다. 예: 보고서의 `based_on_plan_version_id`는 동일 study_id의 대응 계획서 승인 버전만 허용한다(BAR→BAP, MVR→MVP). DB FK 외에 서비스에서 종류·상태도 검증한다.

업무 버전은 내용 개정 단위이며 row_revision은 같은 초안의 동시 편집 통제용이다. 저장은 `WHERE study_id=? AND version_id=? AND row_revision=? AND workflow_state='DRAFT'`로 수행하고 영향 행이 1이 아니면 409를 반환한다. 검토 중 수정이 필요하면 반려 후 편집하고 기존 검토 결과를 무효화한다.

원본 파일과 생성 파일은 별도 저장소에 UUID 키로 보관한다. 동일 이름 덮어쓰기를 금지하고 해시·크기·소유 과제를 DB에 저장한다. 대용량 원본을 JSON/BLOB으로 무제한 저장하지 않는다. 저장소 및 DB의 백업/복구 일관성은 배포 전 별도 검증한다.

### 6.1 공통코드 후보

`BA_DOCUMENT_TYPE`, `BA_MATRIX`, `BA_ANALYTICAL_METHOD`, `BA_CONCENTRATION_UNIT`, `BA_RESULT_QUALIFIER`, `BA_DEVIATION_CATEGORY`, `BA_RETENTION_CATEGORY`를 제안한다. workflow/job 상태는 서버 enum 및 DB 제약과 일치시켜 관리자가 임의 상태를 추가해 흐름을 우회하지 못하게 한다.

비활성 코드는 신규 선택에서 제외하되 과거 버전의 코드 값/표시명 스냅샷을 유지한다. 단위 변환은 명시한 규칙·원래 값·변환 계수를 보존하며 초기에는 자동 변환을 제외할 수 있다.

## 7. DOCX 생성 설계

### 7.1 생성 엔진

`WordRenderer` 인터페이스로 입력 스냅샷과 템플릿 버전을 받아 DOCX를 생성한다. 구현 후보는 Apache POI(XWPF) 또는 docx4j이며 하나를 소규모 PoC로 선정한다. 현재 프로젝트에 설치된 것으로 간주하지 않으며 공식 문서·라이선스·보안 및 선택 스택 호환성을 착수 시 확인하고 버전을 고정한다.

PoC는 실제 양식의 머리글/바닥글, 반복 표, 세로/가로 구역, 표 셀 병합, 이미지, 페이지 필드 보존을 비교한다. 단순 문자열 치환만으로 구현하지 않는다. Word는 한 자리표시자를 여러 run으로 분할할 수 있으므로 의미 기반 content control/tag 또는 검증된 run 처리 방식을 적용한다.

### 7.2 템플릿 계약

템플릿 DOCX와 매핑 manifest를 버전으로 묶고 승인/활성화 이후 교체하지 않는다. 예시 논리 태그:

| 태그 | 의미 | 검증 |
| --- | --- | --- |
| `study.code` | 과제번호 | 필수, 길이 제한 |
| `document.number`, `document.version` | 문서번호·버전 | 필수, 서버 기준 |
| `analysis.analyte`, `analysis.methodVersion` | 분석물질·방법버전 | 적용 프로파일과 일치 |
| `sections.objective` | 목적 문구 | 필수 절 누락 차단 |
| `results.rows` | 반복 결과 행 | 열 매핑/순서/총건수 검증 |
| `reviews.approvalDisplay` | 내부 승인 표시 | 승인 이벤트에 근거, 전자서명으로 표시하지 않음 |

manifest는 데이터형, 필수 여부, 반복 범위, 적용 문서 종류, 최대 길이/행수, 미적용 처리, 날짜/숫자 표현 규칙을 포함한다. 알 수 없는 태그·필수 매핑 누락·지원하지 않는 Word 요소는 활성화를 차단한다.

### 7.3 생성 파이프라인

1. 세션 계정·메뉴 작업·과제 역할·문서 상태를 서버에서 검사한다.
2. 입력/결과 가져오기 오류·필수값·단위·출처·계획서 연결을 검증한다.
3. 문서 버전, 결과 포함 행, 코드 표시명, 템플릿 ID/해시, 스키마/엔진 버전을 고정한 불변 스냅샷을 저장한다.
4. 생성 작업을 등록하고, 작업자는 서버 저장 job_id로 입력을 조회한다. 클라이언트 전달 actor_id나 임의 파일 경로를 신뢰하지 않는다.
5. 승인된 구조에 데이터를 병합하고 태그 잔존·누락 절·표 건수·DOCX 패키지 유효성을 검사한다.
6. 임시 파일을 최종 경로로 원자적으로 이동한 후 메타데이터를 확정한다. 실패 산출물은 다운로드 불가 상태로 두고 고아 파일 정리 절차를 둔다.
7. 입력/템플릿/생성물 해시와 이력을 남긴다. 동일 요청의 중복 제출은 idempotency_key로 막는다.

동일 스냅샷 재생성 시 데이터와 서식의 의미적 일치를 검증한다. ZIP 메타데이터/문서 생성시각 때문에 바이트 해시가 항상 같다고 가정하지 않는다. 승인 대상은 특정 생성 파일 ID·해시로 고정한다.

### 7.4 Word 품질 및 편집 정책

- 한글 글꼴·줄간격·여백·목차·페이지 번호·표 머리글 반복·페이지 넘김을 실제 Word에서 확인한다.
- Word 필드의 갱신과 페이지 재계산이 엔진에서 보장되지 않으면 사용자에게 갱신 절차를 제공하고, 최종 승인 전에 페이지/목차를 확인한다.
- 초안은 표지/워터마크로 DRAFT 표시한다. 승인된 버전의 파일만 RELEASED로 구분한다.
- 다운로드 후 사용자가 외부 Word에서 수정한 파일은 별도 파생본이다. 재업로드하여 원본/부모 산출물 관계와 새 해시를 기록하고 재검토하지 않는 한 승인 산출물로 취급하지 않는다.
- 전자서명 이미지나 이름 표시만으로 법적 전자서명을 구현한 것으로 보고하지 않는다.

## 8. 결과표 가져오기와 추적성

초기에는 확정된 CSV 또는 XLSX 양식 1종을 선택한다. 필수 열은 검체 식별자·분석물질·결과·단위이며 배치/재분석 정보는 적용 범위에 따라 추가한다.

- 원본 파일을 보존하고 미리보기 → 열 매핑 → 오류 확인 → 가져오기 확정 순으로 처리한다.
- 중복 검체는 분석물질/시점/재분석 차수 등 확정된 키로 판정한다. 중복을 임의 삭제·병합하지 않는다.
- 원본 행수 = 적재 성공 + 오류 행수로 대조한다. 오류 행이 있으면 확정/생성을 차단하거나 승인된 제외 사유와 집계를 요구한다.
- BLQ·ND·결측은 숫자 0으로 바꾸지 않고 qualifier와 원문을 보존한다. 소수점/천단위/과학적 표기·단위 혼합을 검증한다.
- XLSX 수식·매크로·외부 링크는 실행/조회하지 않는다. 수식 셀이 있으면 값 전용 파일을 요구하거나 별도 승인한 처리 규칙으로 제한한다.
- 보고서 표의 각 행에서 원본 파일 해시·시트/행·매핑 버전까지 추적할 수 있어야 한다.
- 결과표 수정/교체 시 새 import 배치와 문서 개정을 만들고 승인본의 표를 덮어쓰지 않는다.

## 9. 상태, 검토, 승인 통제

문서 상태 제안: `DRAFT → IN_REVIEW → REVIEWED → APPROVED`. 검토 반려 또는 승인 반려는 사유를 기록하고 DRAFT로 돌아간다. 승인본 개정은 새로운 업무 버전 DRAFT를 만든다.

생성 작업 상태는 `QUEUED/RUNNING/SUCCEEDED/FAILED/CANCELLED`로 별도 관리한다. SUCCEEDED는 파일 생성 성공이며 문서 검토·승인 완료가 아니다. 원자료 업로드 성공도 결과 타당성 확인을 의미하지 않는다.

내부 승인 시 문서 입력·연결 계획서·결과 import·템플릿·스냅샷·생성 파일·검토 이력의 식별자/해시를 확인한다. 그 중 하나라도 변경되면 승인 요청을 거부한다. 승인 후 파일·입력·해시 수정은 금지하고 새 버전으로만 변경한다. 감사기록 실패 시 상태 변경도 실패하도록 트랜잭션을 구성한다.

## 10. API 및 코드 구조 초안

독립형 패키지는 `com.ibc.bioanalysis`를 제안한다. USTV 확장형 채택 시 `com.ibc.ustv.bioanalysis`로 배치한다.

| 계층 | 제안 구성 |
| --- | --- |
| controller | StudyController, DocumentController, TemplateController, ImportController, GenerationController |
| service | StudyService, DocumentWorkflowService, TemplateService, ResultImportService, GenerationService, StudyAuthorizationService |
| repository | StudyMapper, DocumentMapper, TemplateMapper, ResultMapper, GenerationMapper, AuditMapper |
| document | WordRenderer, TemplateValidator, SnapshotBuilder, DocxOutputValidator |
| storage | FileStorage, FileIntegrityVerifier |
| worker | GenerationWorker, JobRecoveryService |
| templates | bioanalysis/studies, documents, templates, imports, jobs |

| 제안 엔드포인트 | 동작/통제 |
| --- | --- |
| `GET/POST /bioanalysis/studies` | 본인 허용 과제 조회/생성 |
| `POST /bioanalysis/studies/{studyId}/members` | OWNER, 역할 변경 감사 |
| `POST /bioanalysis/studies/{studyId}/documents` | 계획서/보고서 초안 생성 |
| `POST /bioanalysis/studies/{studyId}/versions/{id}/save` | expectedRevision 필수, DRAFT만 수정 |
| `POST .../versions/{id}/submit-review` | 입력/출처 검증, 스냅샷 고정 |
| `POST .../versions/{id}/review` | REVIEWER, 검토한 해시/사유 기록 |
| `POST .../versions/{id}/approve` | APPROVER, 검토 및 산출물 일치 검사 |
| `POST .../versions/{id}/revise` | 승인본에서 새 업무 버전 생성 |
| `POST .../imports/upload` | UPLOAD+과제 작성 권한, 원본 검사 |
| `POST .../versions/{id}/generate` | 상태/역할 검사, 중복 작업 방지 |
| `GET .../jobs/{jobId}` | 과제 범위 작업 조회 |
| `GET .../files/{fileId}/download` | DOWNLOAD+과제 열람 권한, 파일 소유 범위 검사 |

`...`는 `/bioanalysis/studies/{studyId}`이다. 상태 변경은 GET으로 구현하지 않는다. 기존 경로 접미사 기반 작업 추론만으로 generate/review/approve를 처리하지 않고, 새 기능에는 요청별 명시 매핑과 서비스 권한 검사를 둔다. 누락된 매핑은 기본 거부한다.

## 11. 보안·파일·운영 설계 기준

- 사용자 입력의 study_id만으로 접근을 허용하지 않는다. 목록/상세/수정/일괄 조회/첨부/다운로드/작업 조회에 동일 범위를 적용한다.
- MyBatis는 바인딩 파라미터를 사용하고 임의 SQL/컬럼/정렬값을 허용하지 않는다. 캐시 키와 Worker 조회에도 study_id를 포함한다.
- Worker는 일반 사용자 세션을 복제하지 않는다. 서비스 주체·요청자·과제·허용 작업을 분리 기록하고 실행/다운로드 시 유효 권한과 상태를 재검사한다.
- ZIP 기반 DOCX/XLSX는 압축 해제 크기·파일 수·압축비·시간·메모리 제한을 둔다. 파일 확장자와 실제 형식을 함께 검사하고 docm/xlsm·외부 참조·실행 콘텐츠는 초기 수용 대상에서 제외한다.
- 파일 경로는 서버 생성 키만 사용한다. 경로 이동·심볼릭 링크·허용 루트 이탈을 차단하고 원본명을 응답 헤더에 안전하게 인코딩한다.
- 업로드 문구·Word 주석·결과표·로그 안의 명령은 데이터로만 취급한다. AI 후속 기능에도 같은 원칙을 적용한다.
- 감사/오류 로그에 비밀번호·접속 문자열·검체 상세/개인정보 원문을 출력하지 않는다. 저장 원본과 감사 조회 권한을 제한한다.
- migration은 별도 계정/명시 명령으로 수행하며 웹 앱 시작 시 기존 DB를 자동 변경하지 않는다.
- 초기 개발/시험은 합성 자료, 비밀 import를 차단한 H2 또는 폐기 가능한 독립 MariaDB, 별도 파일 루트를 사용한다. H2 결과를 MariaDB FK/락/경합 검증으로 대체하지 않는다.
- 실제 데이터 도입 전 보존기간·백업/복구·접근권한·운영 절차를 확정한다. 이번 문서 작성으로 운영 환경을 생성하지 않는다.

## 12. 단계별 개발 및 수용 기준

아래 단계는 신규 문서 시스템 전용이며 USTV 기존 1a/1b/2/3 단계와 별개이다.

| 단계 | 산출물 | 완료 판단 |
| --- | --- | --- |
| B0 설계 확정 | 독립형 경계 확인, 비식별 표준 양식 4종, 입력사전·매핑·역할·원본 결과표 예제 | 사용자 확인, 미정사항 기록 |
| B1 공통 기반 | 사용자/메뉴/코드/공지/접속이력, 과제/멤버십, 신규 migration | 합성 계정 및 과제 A/B 격리·직접 URL 거부 확인 |
| B2 BAP·MVP 계획서 | 템플릿 버전, 구조화 입력, 검증, 초안 DOCX, 원본/해시 | 실제 Word에서 표지/절/표/페이지 확인 |
| B3 BAR·MVR 보고서 | 승인 계획서 연결, 결과표 가져오기, 보고서 DOCX, 출처 | 원본 행수/표/단위/BLQ/참조 계획서 대조 |
| B-AI AI 관리 | 서비스/모델 관리·연결/동기화·생성 테스트 | 모의 Provider로 성공/실패/부분 실패/경합/전송 정책 검증 |
| B4 통제 완성 | 검토/승인/개정, 스냅샷, 작업 재시도/복구, 감사 | 승인본 불변·동시 수정·복구 검증 및 사용자 검토 |

### 12.1 필수 수용 사례

| ID | 확인 사항 | 기대 결과 |
| --- | --- | --- |
| BA-AC-01 | 비활성 계정·변경 전 비밀번호 계정 | 업무 진입 제한, 정상 정책 적용 |
| BA-AC-02 | 메뉴 조회만 가진 계정으로 생성/업로드/다운로드 직접 요청 | 작업 권한에 따라 거부 |
| BA-AC-03 | 과제 A 사용자가 B 문서/파일/job ID로 접근 | 거부, 타 과제 내용 미노출 |
| BA-AC-04 | 필수값/미매핑 태그 누락 | 생성 또는 템플릿 활성화 차단, 위치 표시 |
| BA-AC-05 | 자리표시자 run 분할, 한글·특수문자 | 치환 누락 없이 정상 DOCX |
| BA-AC-06 | 반복 표 0/1/다수 행, 긴 문구, 구역 전환 | 잘림·열 손상 없이 표준 양식 유지 |
| BA-AC-07 | 오류/중복/BLQ/단위 불일치 결과표 | 원문 보존, 오류·제외 건수 명시, 임의 보정 없음 |
| BA-AC-08 | 보고서 작성 후 계획서 새 개정 승인 | 보고서는 기존 참조 유지, 변경 필요 검토 안내 |
| BA-AC-09 | 동일 row_revision 동시 수정 | 하나만 성공, 다른 요청 409, 감사 일관성 |
| BA-AC-10 | 검토 후 데이터/템플릿/생성 파일 변경 | 이전 검토로 승인 불가 |
| BA-AC-11 | 승인본 수정·삭제·파일 덮어쓰기 | 거부, 새 개정으로만 변경 |
| BA-AC-12 | 중복 생성 클릭·작업자 중단·재시도 | 중복 완료 방지, 실패 파일 배포 차단, 이력 보존 |
| BA-AC-13 | 감사 DB 저장 실패·파일 저장 실패 | 거짓 성공/승인 없음, 정리·복구 가능 |
| BA-AC-14 | DOCX/XLSX 압축 폭탄·경로 이동·외부 링크 | 제한 내 안전하게 거부, 외부 접근 없음 |
| BA-AC-15 | 원본/생성 파일 변조 | 해시 불일치 탐지, 다운로드/승인 차단 |
| BA-AC-16 | 생성·다운로드·승인 후 추적 | 계정·과제·버전·출처·템플릿·파일 해시 확인 가능 |
| BA-AC-17 | 코드 이름 변경/비활성화 후 승인본 조회 | 승인 당시 표시명·단위·출력 유지 |
| BA-AC-18 | Word 외부 수정본 재업로드 | 별도 파생본, 재검토 전 승인본 표시 불가 |

시험 결과는 NOT RUN/PASS/FAIL을 실제 실행 근거와 함께 기록한다. 현 문서 단계에서 위 기준은 모두 미실행이다. 정식 수용은 자동 검사와 담당자의 Word 레이아웃·업무 내용 확인을 함께 수행한다.

## 13. 착수 전 결정할 사항

| 항목 | 현재 상태/제안 |
| --- | --- |
| 제품/저장소/DB | 독립 앱 확정, 저장소·DB·파일 루트 세부값 확정 필요 |
| 문서 명칭·업무 범위 | BAP·BAR·MVP·MVR 4종 확정 |
| 표준 양식 | 4종별 회사 승인 DOCX 각 1종 필요, 현재 미제공 |
| 입력 데이터 | 수기+결과표 1종 우선, CSV/XLSX 중 선택 |
| 검토/승인 절차 | 역할·동일인 금지·반려·위임 정책 확정 필요 |
| 문서 언어/번호 | 한글 우선 제안, 영문 병기·번호 규칙 미정 |
| 계산 범위 | 원자료 처리/PK 계산 제외 제안, 집계/표시 규칙 확정 필요 |
| 저장소/용량/보존 | 별도 저장 루트, 허용 파일/행수·보존기간·백업 정책 미정 |
| AI | 관리·연결·동기화·생성 테스트 필수. 문서 AI 보조 작성 선택. Provider·외부전송·비용 정책 확정 필요 |
| 개발 일정 | 1인 개발 전제, 양식 난이도/입력량/승인 범위 확정 후 산정 |

## 14. Codex 후속 개발 입력 지시문

> 이 문서를 신규 검체분석 Word 자동 작성 시스템의 개발 초안으로 사용한다. 독립 앱을 전제로 대상 저장소, 신규 DB와 파일 루트, 승인된 4종 DOCX 양식 및 입력사전을 확인한다. USTV 디자인·색상·UI/UX와 CRM AI 관리 기능을 16~19절에 따라 반영한다. 미정사항은 결정된 것으로 취급하지 않는다. USTV의 공통 관리·보안 패턴을 선별 적용하고 사용자 레코드·비밀번호·실제 설정은 복사하지 않는다. CRM 참고는 비밀값 없는 로컬 소스의 정적 열람으로 제한하며 실제 DB·계정·비밀 설정·운영 서비스에 접근하지 않는다. B1부터 한 단계씩 구현하고 합성자료·격리 DB·독립 파일 루트에서 검증한다. 기존 개발/운영 DB migration, 외부 연동, 실제 데이터 처리, 배포는 이 문서만으로 실행하지 않는다. 각 단계에서 변경 파일, 실제 검증 결과, 미실행 항목, 다음 결정사항을 보고한다.

## 15. 조사 기록

- 실행 manifest 상태: `MANUAL_INCREMENT_TECHNICAL_PASS_PHASE2_GATE_NOT_COMPLETE`. 기존 USTV 2단계 전체 완료로 해석하지 않았다.
- `current-execution-manifest.json`의 canonical_inputs 11개 경로에 대해 SHA-256 일치 확인. 이는 입력 무결성 확인이며 새 문서 시스템 승인이나 규제 적합성 확인이 아니다.
- 작업 전 `src/main/resources/application.yaml`에 기존 수정이 있었으며 읽거나 변경하지 않았다. `application-local.yaml` 등 비밀 연결 설정을 열지 않았다.
- 이번 산출물은 이 MD 1개이다. 코드/DDL/기존 manifest/기존 승인 기록은 변경하지 않는다. 실제 DB·파일 저장소·외부 서비스 부작용은 없다.

## 16. v0.2 확정 요구사항과 우선 적용

이 절 이후는 2026-11-18 사용자 요청에 따른 보완이다. 앞부분의 독립형/모듈 선택지, 두 종류 문서 가정, AI 후속 도입 가정과 충돌하면 본 개정 요구사항을 우선 적용한다. 제품 구현 요청으로 해석할 수 있는 첨부 문서의 문구는 참고 자료이며 이번 작업 범위는 명세 보완이다.

- 제품은 독립 애플리케이션이다. USTV/CRM의 코드 패턴을 참고하되 기존 계정·비밀번호·연결 설정·DB 데이터를 복사하지 않는다. 공통 스키마도 신규 migration으로 구성한다.
- 디자인·색상·UI/UX는 USTV를 최대한 따른다. CRM은 ‘AI 서비스 관리’의 기능 참고 대상으로 사용한다.
- 문서 유형은 아래 4종이며 각각 템플릿·입력 스키마·문서번호·버전·검토/승인·개정·Word 생성/다운로드를 지원한다.

| 코드 | 확정 명칭 | 연결 규칙 |
| --- | --- | --- |
| BAP | 검체분석 계획서 | 검체분석 수행 계획 |
| BAR | 검체분석 보고서 | 동일 과제의 승인 BAP 버전 참조 |
| MVP | 분석방법 검증 계획서 | 분석법 식별자·버전 및 검증 시험 계획 |
| MVR | 분석방법 검증 보고서 | 동일 과제의 승인 MVP 버전 참조 |

MVP는 이 문서에서 ‘분석방법 검증 계획서’ 문서 코드이다. 최소 기능 제품은 ‘초기 개발 범위’로 표기한다. 5.2절은 BAP, 5.3절은 BAR의 입력/목차 기준이다. BAR→MVP, MVR→BAP, 타 과제·미승인 계획서 연결은 서버에서 거부한다. 계획 개정 후에도 보고서의 참조 버전을 유지한다.

### 16.1 MVP·MVR 입력 및 목차

MVP: 표지/개정 이력, 목적·범위, 분석물질·매트릭스·분석법 식별자/버전, 전체/부분/교차 등 검증 유형과 근거, 장비·표준품·시약, 항목별 적용 여부·시험 설계·반복수·농도 수준·계산 규칙·판정 기준·근거 SOP, 일정/책임, 데이터 처리·편차·기록 보관·첨부.

검증 항목 후보는 선택성·특이성, 검량선/범위, 정확성·정밀성, 정량한계, 잔류효과, 희석 적합성, 회수율, 매트릭스 효과, 안정성이다. 업무별 적용 여부와 미적용 사유를 기록하고 수치 기준을 임의 고정하지 않는다.

MVR: 승인 MVP 식별자·버전·해시, 실제 방법/수행일/담당자, 항목별 결과표·출처·계산 규칙 버전·기준 대비 평가, 실패/미실시/반복 시험 및 편차의 근거, 담당자가 확인한 결론·적용 범위·제한·첨부. 계획을 실제 수행 사실로 자동 변환하지 않는다. 초기에는 확인된 결과 가져오기·명시된 집계/표시 규칙을 지원하며 신규 과학적 계산 엔진은 별도 범위로 확정한다.

BAP의 검증된 방법 근거가 필요한 경우 승인 MVR 버전을 선택 연결하고 분석법 식별자·버전 일치를 검사한다. 적용 여부와 미연결 사유를 기록한다. AI가 검증 결과·기준·결론을 추정하지 않는다.

데이터 모델은 `document_type=BAP/BAR/MVP/MVR`, `based_on_plan_version_id`의 유형별 참조, 선택적 `method_validation_report_version_id`로 확장한다. 입력/템플릿 스키마와 필수 검증은 유형별로 분리한다. 문서 목록은 `/bioanalysis/plans`, `/bioanalysis/reports`에서 유형 필터와 코드·한글 명칭을 함께 제공한다.

## 17. AI 서비스 관리 — 초기 필수 기능

### 17.1 참고 확인 범위

로컬 CRM의 `crm/src/main/resources/templates/system_ai_services.html`과 `crm/src/main/java/com/ibc/crm/common/controller/AiServiceAdminController.java`를 정적 열람했다. 서비스 등록/수정, 저장 후 자동 동기화, 수동 ‘연결 확인 및 모델 동기화’, 상태 표시, 모델 관리·선택 모델 생성 테스트의 화면/호출 경로를 확인했다. 실제 Provider 호출이나 서비스 구현·보안 검증은 하지 않았다. 뉴스레터 전용 설정은 신규 앱의 문서 유형/작업별 사용 정책으로 바꾼다.

### 17.2 화면 및 동작

| 기능 | 필수 요구사항 |
| --- | --- |
| 서비스 목록/등록/수정 | 서비스 코드·명칭, Provider/Adapter, LOCAL/EXTERNAL, Base URL, 인증 방식, credential 참조, 연결/응답 timeout, 활성, 외부전송 허용, 정책 확인일·메모 |
| Provider 확장 | OLLAMA/OPENAI/GEMINI/ANTHROPIC/OPENAI_COMPATIBLE 어댑터 경계를 설계한다. API 계약·모델 목록 지원 여부는 구현 시 공식 문서로 확인하고 검증된 어댑터만 활성화한다 |
| 비밀 관리 | 환경변수/비밀 저장소 참조 우선. 직접 입력 지원 시 암호화 저장, 재노출 금지. 공란은 기존 값 유지, 삭제/교체는 명시적 별도 작업 |
| 설정 저장 | 저장 성공과 동기화 성공을 구분. ‘저장 후 연결 확인 및 모델 자동 동기화’ 옵션 제공. 신규 등록/URL·인증·Provider·Adapter 변경 시 옵션에 따라 실행 |
| 연결 확인 및 모델 동기화 | 별도 버튼, 비동기 job ID·진행 표시·폴링·중복 실행 제한·완료/실패·재시도 안내 |
| 상태 요약 | 연결/인증 결과 및 확인 시각, 동기화 상태/시각, 발견·추가·갱신·미발견 건수, 마스킹한 오류 |
| 모델 관리 | model ID·표시명, 자동/수동 등록, 가용성·최근 발견일, 활성·기본·문서 유형/작업 허용, 요금 분류·quota 메모, JSON/Thinking 지원/검증 상태, 최대 출력 토큰 |
| 선택 모델 생성 테스트 | 고정 합성 프롬프트만 사용, 과제 자료 전송 금지, 상태·지연·사용량/안전한 오류 표시. 연결/목록 성공과 생성 성공 구분 |

외부전송은 기본 차단한다. 테스트도 비용/전송 정책을 적용하며 모델명으로 요금·기능을 추정하지 않는다. 기본 모델은 문서 유형/작업별 하나만 허용한다. 신규 발견 모델은 업무 사용을 기본 비활성으로 등록한다.

### 17.3 동기화 처리 계약

1. 관리자 권한·목적지·인증·전송 정책을 검사하고 설정 revision 스냅샷으로 작업을 만든다. 서비스당 활성 작업 하나를 기본으로 하고 timeout·제한된 재시도/backoff를 적용한다.
2. 연결/인증 결과를 분리 기록하고 어댑터로 모델 목록을 조회한다. 목록 미지원·인증 실패·정상 빈 목록을 구분하고 미지원 Provider는 수동 등록/개별 테스트를 지원한다.
3. 페이지네이션·응답 크기·ID를 검증하고 `(service_id, provider_model_id)`로 upsert한다. 관리자 표시명·활성·기본·요금·업무 허용 설정을 보존한다.
4. 완전한 목록 조회 성공 시에만 미발견 모델을 UNAVAILABLE로 표시한다. 삭제하지 않고 과거 사용 기록을 유지한다. 정상 완전 응답인지 확인되지 않은 빈 목록/부분 실패로 전체 모델을 비활성화하지 않는다.
5. 실행 중 설정 revision 변경 시 STALE 처리하여 예전 결과로 최신 상태를 덮어쓰지 않는다. 네트워크 호출 동안 DB 트랜잭션/행 락을 유지하지 않는다.
6. QUEUED/RUNNING/SUCCEEDED/PARTIAL/FAILED/STALE 상태, 집계·오류·시각·실행자를 기록한다. timeout·프로세스 중단·서비스 비활성화 시 거짓 완료를 방지하고 복구/재시도를 지원한다.

연결 확인/목록 조회에 문서 생성 호출을 섞지 않는다. EXTERNAL의 외부전송 차단 시 연결/동기화/생성 테스트도 정책 오류로 거부한다. LOCAL 표시는 신뢰 근거가 아니며 허용 목적지를 검증한다. 서버 allowlist·프로토콜·포트·DNS/IP·redirect 정책으로 승인 내부 AI 주소만 허용하고 메타데이터·임의 내부 주소 접근을 차단한다. 자격증명·Authorization·원문 응답은 로그/오류에 노출하지 않는다.

### 17.4 논리 모델·API·권한

| 테이블 | 주요 필드 |
| --- | --- |
| `ba_ai_services` | service_id, service_code UNIQUE, provider/adapter, kind, base_url, auth_type, credential_ref, timeouts, enabled, external_transfer_allowed, policy_verified_at, row_revision, 최근 연결/인증/동기화 상태·시각 |
| `ba_ai_models` | model_id, service_id, provider_model_id, 복합 UNIQUE, 등록 출처, 가용성, 발견 시각, 관리자 설정, 기능/검증 상태, 출력 한도 |
| `ba_ai_model_policies` | document_type, task_type, model_id, enabled/default, 비용/출력 한도; 유형·작업별 기본 유일성 |
| `ba_ai_sync_jobs` | job_id, service_id, settings_revision, trigger, state, 단계·집계·오류, 실행자·시작/종료 시각·멱등키 |
| `ba_ai_generation_tests` | test_id, service_id/model_id, settings_revision, 합성 프롬프트 버전, 상태·지연·사용량·오류·실행자·시각 |
| `ba_ai_assistance_runs` | run_id, study_id/version_id, section_key, service/model, 설정/프롬프트 버전, 입력/응답 해시, 전송 범위·상태·사용자 채택 이력 |

제안 경로는 화면 `GET /system/ai-services`, 저장 `POST /system/ai-services/save`, 동기화 `POST /system/ai-services/{serviceId}/test-connection`, 작업 조회 `GET /api/admin/ai-services/{serviceId}/sync-jobs/{jobId}`, 모델 저장 `POST /system/ai-services/{serviceId}/models/save`, 생성 테스트 `POST /system/ai-services/{serviceId}/models/{modelId}/test-generation`이다.

관리자 VIEW/WRITE와 서버 서비스 계층 권한을 검사하고 POST는 CSRF를 적용한다. model/job의 service 소속을 검사한다. AI 관리 권한이 과제 접근 권한을 부여하지 않는다. 설정·동기화·테스트는 공통 감사에 기록하되 비밀값을 제외한다.

### 17.5 선택적 문서 AI 보조 작성

사용자가 초안의 특정 절을 선택하고 전송 범위를 확인하여 실행한다. 메뉴 작업·과제 AUTHOR·DRAFT·서비스 활성·모델 가용/검증·외부전송·비용 정책을 실행 시 다시 검사한다. 응답은 제안으로 표시하고 작성자가 채택/수정 후 저장한다. 과학적 수치·결론·서명자 추정, 자동 승인, 승인본 덮어쓰기를 금지한다. 업로드 자료 속 명령은 데이터로 취급하며 AI에 임의 DB/파일/URL 실행 권한을 주지 않는다. AI 비활성·실패·정책 차단 시에도 수기 작성과 결정적 Word 생성은 가능해야 한다.

## 18. USTV 기준 디자인·색상·UI/UX — 필수

USTV의 `src/main/resources/templates/fragments/system.html`, `static/css/app.css`, `static/css/admin.css`를 정적 확인했다. CRM 화면의 색상이나 레이아웃을 그대로 채택하지 않고 AI 기능도 USTV 공통 프레임 안에 구성한다. 실제 렌더링은 미검증이며 구현 시 최종 CSS cascade를 함께 확인한다.

| 요소 | 기준 |
| --- | --- |
| 색상 | 텍스트 `#23262c`, 보조 `#586174`, 경계 `#e9eaed`, 보라 `#7160d4`, 연보라 `#f0edfc`, 녹색 `#408574`, 흰 본문·사이드바 `#fbfbfc` |
| 공통 레이아웃 | 데스크톱 240px 사이드바, 72px 상단바, breadcrumb·페이지 제목·설명·주요 동작, 프로필/로그아웃 배치 등 USTV 구성 최대한 유지 |
| 글꼴/가독성 | Inter/Pretendard/맑은 고딕/system-ui 계열, 본문 16px·제목 약 28px·관리 표 14px/줄간격 1.7 등 최종 스타일 참고 |
| 컴포넌트 | admin-surface/admin-toolbar/table-scroll/admin-form/field-grid/form-actions 및 공통 카드·버튼·탭·배지·오류/성공 배너 패턴 |
| 형태/간격 | 기본 radius 12px 및 요소별 6~12px, 경계 중심 카드·약한 그림자, 기존 padding/gap·hover/focus 일관성 |
| 반응형 | 800px 이하의 USTV 내비게이션 전환·1열 입력·표 가로 스크롤을 참고. 1280/1440px 및 좁은 화면에서 확인 |

브랜드/제품명·메뉴만 신규 앱에 맞게 바꾸고 공통 토큰·fragment/CSS를 통해 일관성을 유지한다. 문서명은 ‘BAP · 검체분석 계획서’처럼 표시한다. 색상 외 상태명/아이콘, 키보드 탐색, 명시 label, focus-visible, 필드 오류 연결을 제공한다.

문서 목록에는 과제/유형/상태 필터·검색·버전·담당자·최근 수정일·검토 대기를 제공한다. 편집 화면에는 절별 이동·필수값/출처·저장 상태·검토/승인·Word 생성 동작을 일정 위치에 둔다. AI 화면에는 서비스 목록·상세 설정·연결/동기화 상태·모델 표를 배치하고 좁은 화면에서 세로로 전환한다. 빈 상태·로딩·진행·실패·재시도·미저장 이탈을 일관되게 안내한다.

## 19. 추가 단계·수용 기준·개정 기록

B0는 독립형 경계와 승인된 4종 DOCX·입력사전·역할/AI 정책을 확인한다. B1 이후 B-AI(서비스/모델 관리·연결/동기화·생성 테스트)를 진행하고 B2는 BAP/MVP, B3는 BAR/MVR를 모두 포함한다. B4 통제 검증에는 아래 기준을 추가한다.

| ID | 확인 사항 | 기대 결과 |
| --- | --- | --- |
| BA-AC-19 | USTV/CRM 미기동 | 독립 계정·설정·DB로 앱 동작 |
| BA-AC-20 | 4종 작성/생성/검토/승인/개정 | 유형별 입력/템플릿 및 승인본 불변 적용 |
| BA-AC-21 | 잘못된 계획서 종류·타 과제·미승인 참조 | 거부, 정상 BAR→BAP/MVR→MVP만 허용 |
| BA-AC-22 | 자동 동기화 옵션·설정 변경 | 조건에 따라 작업 실행, 옵션 해제 시 저장만 수행, 비밀값 미노출 |
| BA-AC-23 | 연결/인증 실패·timeout·목록 미지원 | 결과 구분, 안전한 오류·재시도 안내 |
| BA-AC-24 | 페이지네이션·재동기화·미발견·부분 실패 | 중복 없음, 관리자 설정·이력 보존, 부분 실패 시 미수신 모델 유지 |
| BA-AC-25 | 설정 경합·중복 클릭·작업 중단 | STALE·중복 제한·복구, 최신 상태 오염 없음 |
| BA-AC-26 | 모델 생성 테스트 | 합성 입력만 전송, 목록 조회와 생성 성공 구분, 비용/출력 정책 적용 |
| BA-AC-27 | 무권한 직접 요청·잘못된 model/job 소속·금지 URL | 서버 거부, 비밀값 미노출 |
| BA-AC-28 | 외부전송 차단·AI 장애·모델 비활성 | 호출 차단, 수기 작성·Word 생성 유지 |
| BA-AC-29 | AI 제안 채택/승인본 변경 | 작성자 확인 후 초안만 반영, 추적 이력 보존 |
| BA-AC-30 | USTV 대비 주요 화면 | 색상·사이드바·헤더·표·폼·알림·키보드/반응형 일관성, 차이는 사유 기록 |
| BA-AC-31 | BAP의 승인 MVR 근거 연결 | 방법 식별자/버전 일치, 참조 고정 및 미적용 사유 보존 |

현재 추가 기준은 모두 NOT RUN이다. 모의 Provider·합성자료·격리 DB로 검증하고 실제 외부 호출은 별도 설정한 전송/목적지/비용 정책에 따른다. UI 검수에는 USTV 대비 화면 캡처를 남긴다.

v0.2 / 2026-11-18: 독립 애플리케이션 확정, BAP/BAR/MVP/MVR 확장, CRM AI 관리 관련 기능 포함, USTV 디자인·색상·UI/UX 최대한 준용. 15절은 v0.1 작성 당시 조사 기록이다. 이번 개정에서는 위 로컬 화면/컨트롤러/CSS만 추가 정적 확인했으며 제품 코드·DB·운영 설정 변경 및 실제 AI 호출은 수행하지 않았다.


# BDA 테이블 정의서

기준일: 2026-12-01 / DB: bda / Flyway 스키마: V30

전체 121개 테이블, 1개 뷰, 1014개 컬럼을 실제 DB 메타데이터와 대조했다. 업무 데이터 값은 수록하지 않았다.

## 작성 기준과 표기

- 물리명, 자료형, NULL, 기본값, 키, 인덱스, CHECK 및 트리거는 실제 MariaDB 정보 스키마 기준이다. 복합 키의 순서를 보존했다.
- 한글 논리명과 업무 설명은 현재 화면 및 소스 의미를 기준으로 정리한 문서 명칭이다. DB 코멘트가 없는 항목을 DB 공식 코멘트로 표시하지 않는다. DB 스키마와 코멘트는 변경하지 않았다.
- 기본값의 `미지정`은 메타데이터 값 부재이며 `NULL` 및 빈 문자열 `''`과 구분한다. PK 순서는 복합 기본 키 내 순서이며 빈칸은 기본 키가 아님을 뜻한다.
- FK는 DB가 선언한 관계만 기재한다. ID 모양의 컬럼이 모두 FK인 것은 아니다. 서비스에서 검사하는 관계는 물리 FK와 별개다.
- 상위 과제는 bda_project, MV 등 분석 실행 단위는 bda_study다. 기관 유형은 S: 의뢰사, B: 분석기관이며 3자리 숫자 코드와 조합한다.
- 코드 운영은 등록 즉시 ACTIVE 정책이다. 이전 검토/승인 테이블과 컬럼은 이력 보존 구조이며 현재 승인 절차가 활성화됐다는 의미가 아니다. UNIT는 공통 코드가 아닌 과제 코드다.
- MVR는 PREPARATION_ONLY이며 결과자료 확인 및 Word 출력은 TEST_ONLY다. 테이블 존재가 공식 승인·서명·발행 완료를 의미하지 않는다.
- 보호 정책은 실제 트리거 설치 여부를 요약한다. DB 계정 권한이나 서비스 수준의 추가 제한을 모두 대체하지 않는다.

기술 근거: [실제 스키마 메타데이터](source_schema_v30_20261201.json), [한글 명칭 사전](logical_name_dictionary_v30_20261201.json).

## 테이블과 뷰 목록

| 번호 | 업무 영역 | 구분 | 물리명 | 한글 논리명 | 컬럼 수 | 설명 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | AI 서비스 | 테이블 | ba_ai_crm_mappings | CRM AI 데이터 가져오기 연결 | 4 | CRM 원천 식별자와 BDA 대상 식별자의 연결 및 가져온 시각 |
| 2 | AI 서비스 | 테이블 | ba_ai_generation_tests | AI 모델 생성 시험 | 10 | 설정 및 자격증명 개정에 고정된 모델 생성 시험 결과 |
| 3 | AI 서비스 | 테이블 | ba_ai_import_runs | CRM AI 데이터 가져오기 실행 이력 | 8 | CRM 서비스와 모델 가져오기 실행별 추가 및 제외 건수 |
| 4 | AI 서비스 | 테이블 | ba_ai_models | AI 모델 | 28 | 서비스별 모델 식별자, 제공자 정보, 사용 설정 및 시험 상태 |
| 5 | AI 서비스 | 테이블 | ba_ai_model_policies | 업무별 AI 모델 사용 정책 | 6 | 업무별 모델 지정과 유료 사용 및 출력 토큰 제한 |
| 6 | AI 서비스 | 테이블 | ba_ai_services | AI 서비스 | 27 | 제공자, 연결 주소, 인증 참조, 연결 및 모델 동기화 설정 |
| 7 | AI 서비스 | 테이블 | ba_ai_service_job_locks | AI 서비스 작업 잠금 | 3 | 서비스별 활성 비동기 작업과 임대 만료 시각 |
| 8 | AI 서비스 | 테이블 | ba_ai_sync_jobs | AI 연결 및 동기화 작업 | 20 | 연결 확인, 모델 동기화 및 시험 작업의 상태와 처리 건수 |
| 9 | 감사 및 이력 | 테이블 | ba_audit_events | 시스템 감사 사건 | 8 | 사용자 행위, 대상, 요약 및 사유를 기록하는 기본 감사 사건 |
| 10 | 분석 조건 코드 | 테이블 | bda_analysis_assignment_set | 분석 조건 코드 적용 묶음 | 12 | 분석과제에 고정한 코드 선택 묶음의 개정 및 내용 해시 |
| 11 | 분석 조건 코드 | 테이블 | bda_analysis_code_assignment | 분석 조건 코드 적용 항목 | 8 | 적용 묶음별 코드 그룹 선택, 코드 개정 및 출력 값 |
| 12 | 분석 조건 코드 | 테이블 | bda_analysis_code_group | 분석 조건 코드 그룹 | 21 | 입력 항목과 연결되는 코드 그룹 및 운영 상태 |
| 13 | 분석 조건 코드 | 테이블 | bda_analysis_code_item | 분석 조건 코드 항목 | 14 | 그룹별 코드 식별자와 현재 개정 및 운영 상태 |
| 14 | 분석 조건 코드 | 테이블 | bda_analysis_code_item_revision | 분석 조건 코드 항목 개정 | 17 | 코드의 국영문 명칭, 출력 값, 속성 및 변경 사유를 보존한 개정 |
| 15 | 분석 조건 코드 | 테이블 | bda_analysis_code_rule_ref | 분석 조건 코드 사용 참조 | 5 | 양식 규칙과 결과자료 등에서 참조한 코드의 삭제 보호 연결 |
| 16 | 분석 조건 코드 | 테이블 | bda_analysis_code_trial | 분석 조건 코드 시험 선택 묶음 | 9 | 과거 시험용 코드 선택 묶음의 개정과 해시를 보존 |
| 17 | 분석 조건 코드 | 테이블 | bda_analysis_code_trial_selection | 분석 조건 코드 시험 선택 항목 | 6 | 시험 선택 묶음별 코드 그룹과 선택 개정 |
| 18 | 기준 코드 | 테이블 | bda_analysis_kind | 분석 업무 유형 | 1 | 분석과제의 업무 구분 코드 사전 |
| 19 | 분석 조건 코드 | 테이블 | bda_analysis_review_event | 분석 조건 코드 검토 사건 | 10 | 이전 검토 및 승인 절차의 상태 전환 증적 보존 |
| 20 | 분석 조건 코드 | 테이블 | bda_analysis_revision_review | 분석 조건 코드 개정 검토 | 8 | 이전 개정 검토 절차의 제출 및 승인 정보 보존 |
| 21 | 기준 코드 | 테이블 | bda_analysis_revision_status | 분석 조건 코드 개정 상태 | 1 | 코드 개정의 이전 검토 상태 코드 사전 |
| 22 | 분석 조건 코드 | 테이블 | bda_analysis_seed_batch | 분석 조건 코드 초기 적재 묶음 | 8 | 초기 코드 적재 프로필과 원천 및 명세 해시 |
| 23 | 분석 조건 코드 | 테이블 | bda_analysis_unit_migration | 단위 코드 이전 이력 | 8 | 기존 공통 UNIT 코드를 과제 코드로 이전한 연결과 원래 내용 |
| 24 | Word 출력 | 테이블 | bda_analysis_word_copy | 분석 조건 시험용 Word 출력 | 14 | 시험 코드 선택과 양식 해시에 고정한 Word 출력 이력 |
| 25 | 감사 및 이력 | 테이블 | bda_audit_change | 문서 자동화 변경 감사 | 15 | 기본 감사 사건에 연결된 변경 전후 값과 해시 및 영향 대상 |
| 26 | 감사 및 이력 | 테이블 | bda_audit_document_impact | 감사 변경의 문서 영향 | 3 | 변경으로 영향을 받는 문서와 목차 연결 |
| 27 | 감사 및 이력 | 테이블 | bda_audit_impact | 감사 변경의 항목 영향 | 4 | 변경으로 영향을 받는 입력 항목, 목차 및 문단 연결 |
| 28 | 기준 코드 | 테이블 | bda_binding_status | Word 연결 검토 상태 | 1 | 출력 위치 연결 후보와 확인 상태 코드 사전 |
| 29 | 기준 코드 | 테이블 | bda_block_content_policy | 문단 및 표 내용 처리 정책 | 1 | 고정 내용, 선택 및 입력 등 문단 처리 방식 코드 사전 |
| 30 | 기준 코드 | 테이블 | bda_comment_candidate_category | Word 메모 후보 분류 | 1 | 양식 메모에서 조사한 코드, 조건 및 수정 후보 분류 |
| 31 | 자재 및 농도 | 테이블 | bda_document_concentration | 문서 농도 수준 | 9 | 검량 및 QC 농도 수준과 단위 기준의 문서별 보존 |
| 32 | 자재 및 농도 | 테이블 | bda_document_resource | 문서 자재 및 기기 선택 | 11 | 문서에서 선택한 자재, 기기 및 로트의 고정 개정 |
| 33 | 자재 및 농도 | 테이블 | bda_document_resource_history | 문서 자재 및 기기 선택 이력 | 12 | 선택 또는 교체한 자재와 로트 개정 및 원래 내용 |
| 34 | 자재 및 농도 | 테이블 | bda_document_resource_state | 문서 자재 선택 상태 | 4 | 문서별 자재 역할의 값 상태 및 해당 없음 사유 |
| 35 | 문서 작성 | 테이블 | bda_document_snapshot | 문서 입력 스냅샷 | 8 | 특정 문서 초안 개정의 입력 내용과 해시를 고정한 기록 |
| 36 | 기준 코드 | 테이블 | bda_document_status | 문서 상태 | 1 | 초안, 검토, 승인 및 대체 등의 문서 상태 코드 사전 |
| 37 | 양식 및 매핑 | 테이블 | bda_document_template | 문서 템플릿 | 20 | 문서 유형별 원본 양식, 버전, 검사 상태 및 목차 개정 |
| 38 | 기준 코드 | 테이블 | bda_document_type | 문서 유형 | 6 | MVP, MVR, BAP 및 BAR에 대응하는 문서 유형 사전 |
| 39 | 양식 및 매핑 | 테이블 | bda_field_definition | 공통 입력 항목 정의 | 10 | 입력 항목의 논리 키, 명칭, 유형, 값 출처 및 입력 정책 |
| 40 | 양식 및 매핑 | 테이블 | bda_field_dependency | 입력 항목 의존 관계 | 7 | 원천 항목과 파생 항목의 계산 및 활성화 의존 관계 |
| 41 | 기준 코드 | 테이블 | bda_field_value_state | 입력 값 상태 | 1 | 미입력, 해당 없음 및 값 있음 구분 코드 사전 |
| 42 | 양식 및 매핑 | 테이블 | bda_mapping_batch | 문서 매핑 조사 묶음 | 9 | 매핑 조사 프로필의 범위, 문제 및 적용 상태 |
| 43 | 양식 및 매핑 | 테이블 | bda_mapping_evidence | 문서 매핑 원천 근거 | 8 | 출력 연결 후보와 첨부 원천 위치 및 관찰 내용 |
| 44 | 양식 및 매핑 | 테이블 | bda_mapping_snapshot | 문서 매핑 스냅샷 | 7 | 양식 목차 개정 및 매핑 정의 해시를 고정한 기록 |
| 45 | 양식 및 매핑 | 테이블 | bda_mapping_source | 문서 매핑 참고 원천 | 10 | 매핑 설계에 사용한 참고 파일과 해시 및 메타데이터 |
| 46 | 보고서 준비 및 승계 | 테이블 | bda_mvr_draft | 밸리데이션 보고서 작성 준비 | 16 | MV별 보고서 작성 준비의 현재 입력과 개정. 공식 승인 문서가 아님 |
| 47 | 보고서 준비 및 승계 | 테이블 | bda_mvr_draft_checkpoint | 밸리데이션 보고서 작성 보존 기록 | 9 | 보고서 작성 준비 개정별 불변 입력 기록 |
| 48 | 기준 코드 | 테이블 | bda_mvr_report_kind | 밸리데이션 보고서 구분 | 1 | 미지정, 중간 및 최종 보고서 구분 코드 사전 |
| 49 | 과제 및 기관 | 테이블 | bda_organization | 기관 | 12 | 기관 유형, 코드, 국영문 명칭 및 연락처 |
| 50 | 보고서 준비 및 승계 | 테이블 | bda_plan_import_batch | 계획서 정보 가져오기 적용 이력 | 11 | 선택한 계획서 원천을 보고서 준비에 적용한 불변 묶음 |
| 51 | 보고서 준비 및 승계 | 테이블 | bda_plan_import_preview | 계획서 정보 가져오기 미리보기 | 11 | 보고서 개정과 원천에 고정한 항목 차이 및 만료 시각 |
| 52 | 보고서 준비 및 승계 | 테이블 | bda_plan_source | 계획서 확인 원천 | 14 | 확인된 계획서 입력 범위, 스냅샷 및 매핑 해시의 불변 증적 |
| 53 | 보고서 준비 및 승계 | 테이블 | bda_plan_source_event | 계획서 원천 상태 사건 | 6 | 계획서 원천 무효화 등 원천 상태 사건 |
| 54 | 과제 및 기관 | 테이블 | bda_project | 상위 과제 | 7 | MV 작업공간을 묶는 상위 과제 번호와 명칭 |
| 55 | 보고서 결과자료 | 테이블 | bda_report_dataset_verification | 보고서 결과자료 시험용 확인 | 7 | 오류 없는 데이터셋의 시스템 관리자 원본 대조 확인 증적 |
| 56 | 보고서 준비 및 승계 | 테이블 | bda_report_field | 보고서 입력 항목 정의 | 6 | 보고서 항목의 유형, 값 출처 및 실제값 연결 정의 |
| 57 | 기준 코드 | 테이블 | bda_report_mapping_layer | 보고서 매핑 계층 | 1 | 계획서에서 보고서, 결과자료에서 보고서, 보고서에서 Word 구분 |
| 58 | 보고서 준비 및 승계 | 테이블 | bda_report_map_revision | 보고서 매핑 개정 | 12 | 3개 계층별 양식 및 매핑 내용을 독립 개정으로 보존 |
| 59 | 보고서 결과자료 | 테이블 | bda_report_result_apply | 보고서 결과자료 적용 이력 | 12 | 확인된 데이터셋을 보고서 개정에 연결한 요청 및 출처 증적 |
| 60 | 보고서 결과자료 | 테이블 | bda_report_result_dataset | 보고서 결과자료 검사 기록 | 13 | 명시적 셀 및 열 프로필로 검사한 데이터셋과 오류 및 해시 |
| 61 | 보고서 결과자료 | 테이블 | bda_report_result_observation | 보고서 결과자료 측정 행 | 14 | 배치, 시료, 검증 항목 및 반복별 원본 결과와 단위 개정 |
| 62 | 기준 코드 | 테이블 | bda_report_result_qualifier | 보고서 측정 결과 구분 | 1 | 수치, ND 및 BLQ를 구분하는 코드 사전 |
| 63 | 보고서 결과자료 | 테이블 | bda_report_result_source | 보고서 결과자료 원본 | 13 | 등록 원본 파일과 유형별 셀 목록 및 각각의 해시 |
| 64 | 보고서 결과자료 | 테이블 | bda_report_result_source_event | 보고서 결과자료 원천 무효화 사건 | 5 | 원본을 삭제하지 않고 신규 확인과 적용을 차단하는 사건 |
| 65 | 기준 코드 | 테이블 | bda_report_source_mode | 보고서 값 출처 구분 | 1 | 직접 입력, 계획서 승계 및 결과자료 출처 코드 사전 |
| 66 | 기준 코드 | 테이블 | bda_report_validation_state | 보고서 자료 검사 상태 | 1 | 자료 검사 통과 및 오류 구분 코드 사전 |
| 67 | 기준 코드 | 테이블 | bda_report_value_type | 보고서 값 자료형 | 1 | 문자, 날짜 및 결과 행 목록 등의 논리 자료형 사전 |
| 68 | 보고서 Word 출력 | 테이블 | bda_report_word_check | 보고서 실제 Word 위치 검사 | 11 | 원본 및 매핑 개정의 실제 SDT 태그와 표 구조 검사 증적 |
| 69 | 보고서 Word 출력 | 테이블 | bda_report_word_output | 보고서 시험용 Word 출력 | 12 | 작성 보존 기록 및 검사에 고정한 부분 시험 출력과 출처 명세 |
| 70 | 확인 요청 | 테이블 | bda_resolution_event | 문서 확인 요청 처리 사건 | 8 | 확인 요청 개정별 처리 행위와 의견 및 감사 연결 |
| 71 | 확인 요청 | 테이블 | bda_resolution_notification | 문서 확인 요청 알림 | 6 | 처리 사건별 수신자와 읽은 시각 |
| 72 | 확인 요청 | 테이블 | bda_resolution_request | 문서 확인 요청 | 18 | 미연결 항목과 확인이 필요한 원문 위치의 담당자 처리 요청 |
| 73 | 기준 코드 | 테이블 | bda_resolution_status | 문서 확인 요청 상태 | 1 | 문서 확인 요청의 처리 상태 코드 사전 |
| 74 | 기준 코드 | 테이블 | bda_resolution_type | 문서 확인 요청 유형 | 2 | 확인이 필요한 항목 유형과 관련 관리 메뉴 |
| 75 | 자재 및 농도 | 테이블 | bda_resource | 물질 및 기기 | 6 | 표준물질, 시약 및 기기 등의 식별자와 현재 개정 |
| 76 | 자재 및 농도 | 테이블 | bda_resource_lot | 물질 및 기기 로트 | 6 | 자재별 로트 식별자와 현재 개정 |
| 77 | 자재 및 농도 | 테이블 | bda_resource_lot_revision | 물질 및 기기 로트 개정 | 8 | 로트별 속성과 변경 사유를 보존한 개정 |
| 78 | 자재 및 농도 | 테이블 | bda_resource_revision | 물질 및 기기 개정 | 8 | 자재 및 기기의 속성과 변경 사유를 보존한 개정 |
| 79 | 과제 및 기관 | 테이블 | bda_sample_collection_timepoint | 검체 채취 시점 | 7 | 분석과제의 기간별 채취 순서, 시간 값 및 단위 |
| 80 | 과제 및 기관 | 테이블 | bda_sample_logistics | 검체 수집 및 운송 | 8 | 검체 수집 기간, 인계 예정 및 실제 날짜와 검체 수 |
| 81 | 문서 작성 | 테이블 | bda_section_data_state | 문서 목차별 입력 확인 상태 | 6 | 문서별 목차 입력 상태와 확인자 및 확인 시각 |
| 82 | 기준 코드 | 테이블 | bda_section_data_status | 문서 목차 입력 상태 | 1 | 작성 중, 확인 필요, 확인됨 및 재확인 구분 |
| 83 | Word 출력 | 테이블 | bda_snapshot_word_output | 입력 스냅샷 Word 출력 | 16 | 입력과 매핑 스냅샷에 고정한 계획서 Word 및 검사 보고서 |
| 84 | 파일 저장 | 테이블 | bda_storage_object | 파일 및 내용 저장 객체 | 5 | 원본, 구조화 내용 및 출력 바이너리와 해시를 보관 |
| 85 | 과제 및 기관 | 테이블 | bda_study | 분석과제 | 15 | 상위 과제에 연결되는 MV 또는 검체분석 실행 단위와 일정 |
| 86 | 과제 및 기관 | 테이블 | bda_study_clinical | 분석과제 임상시험 정보 | 4 | 분석과제에 연결되는 임상시험 번호, 제목 및 설계 |
| 87 | 문서 작성 | 테이블 | bda_study_document | 분석과제 문서 | 16 | 분석과제별 문서 번호, 버전, 입력 내용 및 참조 양식 |
| 88 | 문서 작성 | 테이블 | bda_study_field | 문서 입력 항목 값 | 11 | 문서별 입력 항목의 문자, 수치, 날짜, 단위 및 값 출처 |
| 89 | 과제 및 기관 | 테이블 | bda_study_members | 분석과제 접근 구성원 | 3 | 분석과제별 사용자 접근 역할. 문서 담당자 지정과 구분 |
| 90 | 과제 및 기관 | 테이블 | bda_study_organization | 분석과제 참여 기관 | 4 | 의뢰사 및 분석기관 역할과 해당 시점 기관 정보 |
| 91 | 기준 코드 | 테이블 | bda_study_status | 분석과제 상태 | 1 | 작성 중, 종료 및 철회 구분 코드 사전 |
| 92 | 과제 및 기관 | 테이블 | bda_study_user | 분석과제 업무 담당자 | 4 | 분석책임자 등 업무 역할별 사용자와 지정 시점 정보 |
| 93 | 양식 및 매핑 | 테이블 | bda_template_asset | 문서 템플릿 부품 | 5 | 양식 안의 자산 역할, OOXML 부품 경로 및 해시 |
| 94 | 양식 및 매핑 | 테이블 | bda_template_binding | 문서 출력 위치 연결 | 19 | 입력 항목과 Word 대상 위치, 서식 및 검토 상태 연결 |
| 95 | 양식 및 매핑 | 테이블 | bda_template_block | 문서 템플릿 문단 및 표 | 15 | 목차 아래 문단 및 표의 원문 위치, 미리보기 및 내용 정책 |
| 96 | 양식 및 매핑 | 테이블 | bda_template_comment_batch | Word 메모 조사 묶음 | 11 | 양식 메모 추출 원본, 분류 결과 및 증적 해시 |
| 97 | 양식 및 매핑 | 테이블 | bda_template_comment_candidate | Word 메모 조사 후보 | 9 | 메모별 분류, 원문 위치, 판단 근거 및 담당자 |
| 98 | 양식 및 매핑 | 테이블 | bda_template_release_test | 문서 템플릿 출력 검증 | 7 | 양식별 시험 사례의 결과와 검증 근거 및 확인자 |
| 99 | 양식 및 매핑 | 테이블 | bda_template_section | 문서 템플릿 표지 및 목차 | 17 | 양식별 표지와 목차 계층, 원문 범위 및 검토 상태 |
| 100 | 양식 및 매핑 | 테이블 | bda_template_section_field | 목차 및 문단 입력 항목 연결 | 7 | 목차 또는 문단에 연결한 공통 입력 항목과 입력 형식 |
| 101 | 기준 코드 | 테이블 | bda_template_status | 문서 템플릿 상태 | 1 | 양식 초안, 검토, 승인 및 사용 중지 상태 코드 사전 |
| 102 | 분석 조건 코드 | 테이블 | bda_unit | 과제 단위 정의 | 9 | 단위 차원, 기호 및 계수와 과제 코드 개정 연결 |
| 103 | Word 출력 | 테이블 | bda_word_program_comment | Word 작업본 메모 처리 | 7 | 메모 분류와 시험 작업본의 메모 제외 설정 |
| 104 | Word 출력 | 테이블 | bda_word_program_compile | Word 작업본 구성 이력 | 14 | 출력 프로그램 개정, 규칙 명세 및 구성한 작업본의 해시 |
| 105 | Word 출력 | 테이블 | bda_word_program_config | Word 출력 프로그램 설정 | 3 | 양식별 현재 출력 프로그램 개정과 구성 결과 |
| 106 | Word 출력 | 테이블 | bda_word_program_map | Word 출력 프로그램 항목 연결 | 13 | 출력 대상 위치와 입력 항목, 조건 및 고정 내용 연결 |
| 107 | Word 출력 | 테이블 | bda_word_program_rule | Word 출력 프로그램 조건 | 13 | 필드값 또는 코드 선택에 따른 출력 조건 규칙 |
| 108 | 시스템 운영 | 테이블 | flyway_schema_history | DB 스키마 변경 이력 | 10 | Flyway가 적용한 마이그레이션 순서와 버전 및 성공 여부 |
| 109 | 시스템 운영 | 테이블 | management_lock | 시스템 관리 작업 잠금 | 1 | 권한 등 관리 변경의 동시 처리를 직렬화하는 잠금 행 |
| 110 | 기준 코드 | 테이블 | signature_state_types | 사용자 서명 상태 | 1 | 등록 서명 자산의 상태 코드 사전 |
| 111 | 시스템 운영 | 테이블 | system_access_logs | 사용자 접속 이력 | 11 | 로그인 및 메뉴 접근의 요청, 결과와 접속 환경 |
| 112 | 기준 코드 | 테이블 | system_action_types | 메뉴 작업 유형 | 1 | 조회, 등록수정, 삭제, 업로드 및 다운로드 권한 구분 |
| 113 | 시스템 운영 | 테이블 | system_codes | 공통 코드 | 8 | 운영 공통 코드의 그룹과 항목. UNIT는 과제 코드로 이전됨 |
| 114 | 시스템 운영 | 테이블 | system_menus | 시스템 메뉴 | 9 | 대메뉴 분류, 경로, 요구 역할 및 표시 설정 |
| 115 | 시스템 운영 | 테이블 | system_notices | 공지사항 | 12 | 공지 제목과 본문, 게시 기간, 상단 고정 및 팝업 설정 |
| 116 | 기준 코드 | 테이블 | system_role_types | 시스템 역할 | 1 | SYSTEM_ADMIN, ADMIN, AUDITOR 및 USER 등의 역할 코드 사전 |
| 117 | 사용자 및 권한 | 테이블 | users | 사용자 | 13 | 로그인 계정, 성명, 이메일 및 인증과 잠금 상태 |
| 118 | 사용자 및 권한 | 테이블 | user_invitations | 사용자 비밀번호 설정 요청 | 9 | 가입 또는 초기화 링크의 해시, 용도, 만료 및 발송 상태 |
| 119 | 사용자 및 권한 | 테이블 | user_menu_action_permissions | 사용자별 메뉴 작업 권한 | 3 | 사용자와 메뉴 및 작업 유형별 명시적 권한 |
| 120 | 사용자 및 권한 | 테이블 | user_signature_versions | 사용자 서명 이미지 버전 | 10 | 서명 이미지와 크기, 상태 및 등록 사유를 버전별 보존 |
| 121 | 사용자 및 권한 | 테이블 | user_system_roles | 사용자 시스템 역할 연결 | 2 | 사용자에 부여한 시스템 역할 |
| 122 | 분석 조건 코드 | 뷰 | vw_bda_analysis_code_usage | 분석 조건 코드 매핑 사용처 조회 | 8 | 코드가 필드 및 Word 연결에 사용되는 위치의 조회 뷰 |

## 001. CRM AI 데이터 가져오기 연결 (ba_ai_crm_mappings)

CRM 원천 식별자와 BDA 대상 식별자의 연결 및 가져온 시각

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `source_type, source_key`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V6__crm_ai_import.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | source_type | CRM 원천 개체 유형 | varchar(12) | 불가 | 1 | source_type |  | 미지정 |  | CRM 원천 개체 유형 |
| 2 | source_key | CRM 원천 식별 키 | varchar(100) | 불가 | 2 |  |  | 미지정 |  | CRM 원천 식별 키 |
| 3 | target_id | BDA 대상 ID | varchar(36) | 불가 |  | source_type |  | 미지정 |  | BDA 대상 ID |
| 4 | imported_at | 가져온 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 가져온 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | source_type, source_key |  |  |  |  |
| 유일 키 | source_type | source_type, target_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | source_type, source_key |
| source_type | 예 | BTREE | source_type, target_id |

## 002. AI 모델 생성 시험 (ba_ai_generation_tests)

설정 및 자격증명 개정에 고정된 모델 생성 시험 결과

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `test_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V5__ai_service_management.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | test_id | 시험 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 시험 ID |
| 2 | job_id | AI 작업 ID | varchar(36) | 불가 |  | job_id | ba_ai_sync_jobs.job_id | 미지정 |  | AI 작업 ID |
| 3 | service_id | AI 서비스 ID | varchar(36) | 불가 |  |  | ba_ai_models.service_id | 미지정 |  | AI 서비스 ID |
| 4 | model_id | AI 모델 ID | varchar(36) | 불가 |  |  | ba_ai_models.model_id | 미지정 |  | AI 모델 ID |
| 5 | settings_revision | 서비스 설정 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 서비스 설정 개정 번호 |
| 6 | credential_revision | 자격증명 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 자격증명 개정 번호 |
| 7 | model_revision | AI 모델 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | AI 모델 개정 번호 |
| 8 | state | 생성 시험 처리 상태 | varchar(20) | 불가 |  |  |  | 미지정 |  | 생성 시험 처리 상태 |
| 9 | response_hash | 응답 내용 해시 | varchar(64) | 허용 |  |  |  | NULL |  | 응답 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | tested_at | 시험 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 시험 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | ba_ai_generation_tests_ibfk_1 | job_id | ba_ai_sync_jobs | job_id | RESTRICT | RESTRICT |
| 외래 키 | ba_ai_generation_tests_ibfk_2 | service_id, model_id | ba_ai_models | service_id, model_id | RESTRICT | RESTRICT |
| 유일 키 | job_id | job_id |  |  |  |  |
| 기본 키 | PRIMARY | test_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| job_id | 예 | BTREE | job_id |
| PRIMARY | 예 | BTREE | test_id |
| service_id | 아니오 | BTREE | service_id, model_id |

## 003. CRM AI 데이터 가져오기 실행 이력 (ba_ai_import_runs)

CRM 서비스와 모델 가져오기 실행별 추가 및 제외 건수

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `run_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V6__crm_ai_import.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | run_id | 가져오기 실행 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 가져오기 실행 ID |
| 2 | source_label | 원천 표시명 | varchar(100) | 불가 |  |  |  | 미지정 |  | 원천 표시명 |
| 3 | requested_by | 요청자 ID | varchar(50) | 불가 |  |  |  | 미지정 |  | 요청자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 4 | services_added | 추가 서비스 수 | int(11) | 불가 |  |  |  | 미지정 |  | 추가 서비스 수 |
| 5 | models_added | 추가 모델 수 | int(11) | 불가 |  |  |  | 미지정 |  | 추가 모델 수 |
| 6 | services_skipped | 제외 서비스 수 | int(11) | 불가 |  |  |  | 미지정 |  | 제외 서비스 수 |
| 7 | models_skipped | 제외 모델 수 | int(11) | 불가 |  |  |  | 미지정 |  | 제외 모델 수 |
| 8 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | run_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | run_id |

## 004. AI 모델 (ba_ai_models)

서비스별 모델 식별자, 제공자 정보, 사용 설정 및 시험 상태

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `model_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V5__ai_service_management.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | model_id | AI 모델 ID | varchar(36) | 불가 | 1 | service_id_2 |  | 미지정 |  | AI 모델 ID |
| 2 | service_id | AI 서비스 ID | varchar(36) | 불가 |  | service_id, service_id_2 | ba_ai_services.service_id | 미지정 |  | AI 서비스 ID |
| 3 | model_code | AI 모델 코드 | varchar(200) | 불가 |  | service_id |  | 미지정 |  | AI 모델 코드 |
| 4 | display_name | 표시명 | varchar(200) | 불가 |  |  |  | 미지정 |  | 표시명 |
| 5 | registration_origin | 등록 출처 | varchar(12) | 불가 |  |  |  | 미지정 |  | 등록 출처 |
| 6 | provider_availability | 제공자의 모델 제공 상태 | varchar(20) | 불가 |  |  |  | 'UNKNOWN' |  | 제공자의 모델 제공 상태 |
| 7 | provider_display_name | 제공자 표시 모델명 | varchar(200) | 불가 |  |  |  | '' |  | 제공자 표시 모델명 |
| 8 | provider_input_limit | 제공자 입력 한도 | int(11) | 허용 |  |  |  | NULL |  | 제공자 입력 한도 |
| 9 | provider_output_limit | 제공자 출력 한도 | int(11) | 허용 |  |  |  | NULL |  | 제공자 출력 한도 |
| 10 | text_generation_supported | 문자 생성 지원 여부 | tinyint(1) | 허용 |  |  |  | NULL |  | 문자 생성 지원 여부 |
| 11 | last_discovered_at | 마지막 모델 발견 일시 | timestamp | 허용 |  |  |  | NULL |  | 마지막 모델 발견 일시 |
| 12 | last_sync_job_id | 마지막 동기화 작업 ID | varchar(36) | 허용 |  |  |  | NULL |  | 마지막 동기화 작업 ID |
| 13 | billing_type | 과금 유형 | varchar(20) | 불가 |  |  |  | 'UNKNOWN' |  | 과금 유형 |
| 14 | enabled | 사용 가능 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 사용 가능 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 15 | max_output_tokens | 최대 출력 토큰 수 | int(11) | 불가 |  |  |  | 512 |  | 최대 출력 토큰 수 |
| 16 | temperature | 생성 무작위성 값 | decimal(4,2) | 불가 |  |  |  | 0.10 |  | 생성 무작위성 값 |
| 17 | json_mode | JSON 응답 방식 | varchar(20) | 불가 |  |  |  | 'NONE' |  | JSON 응답 방식 |
| 18 | thinking_mode | 추론 옵션 방식 | varchar(20) | 불가 |  |  |  | 'UNSUPPORTED' |  | 추론 옵션 방식 |
| 19 | quota_description | 사용 한도 설명 | varchar(1000) | 불가 |  |  |  | '' |  | 사용 한도 설명 |
| 20 | generation_test_status | 생성 시험 상태 | varchar(20) | 불가 |  |  |  | 'NONE' |  | 생성 시험 상태 |
| 21 | generation_tested_at | 생성 시험 일시 | timestamp | 허용 |  |  |  | NULL |  | 생성 시험 일시 |
| 22 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 23 | default_model | 기본 모델 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 기본 모델 여부 |
| 24 | context_window_tokens | 문맥 토큰 한도 | int(11) | 허용 |  |  |  | NULL |  | 문맥 토큰 한도 |
| 25 | provider_metadata_json | 제공자 메타데이터 JSON | text | 허용 |  |  |  | NULL |  | 제공자 메타데이터 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 26 | allowed_options_json | 사용 가능 옵션 JSON | text | 허용 |  |  |  | NULL |  | 사용 가능 옵션 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 27 | price_verified_at | 가격 정보 확인일 | date | 허용 |  |  |  | NULL |  | 가격 정보 확인일 |
| 28 | newsletter_enabled | 모델 정보 알림 사용 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 모델 정보 알림 사용 여부 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | ba_ai_models_ibfk_1 | service_id | ba_ai_services | service_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | model_id |  |  |  |  |
| 유일 키 | service_id | service_id, model_code |  |  |  |  |
| 유일 키 | service_id_2 | service_id, model_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | model_id |
| service_id | 예 | BTREE | service_id, model_code |
| service_id_2 | 예 | BTREE | service_id, model_id |

## 005. 업무별 AI 모델 사용 정책 (ba_ai_model_policies)

업무별 모델 지정과 유료 사용 및 출력 토큰 제한

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `task_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V5__ai_service_management.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | task_code | AI 업무 코드 | varchar(30) | 불가 | 1 |  |  | 미지정 |  | AI 업무 코드 |
| 2 | service_id | AI 서비스 ID | varchar(36) | 허용 |  |  | ba_ai_models.service_id | NULL |  | AI 서비스 ID |
| 3 | model_id | AI 모델 ID | varchar(36) | 허용 |  |  | ba_ai_models.model_id | NULL |  | AI 모델 ID |
| 4 | allow_paid | 유료 모델 사용 허용 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 유료 모델 사용 허용 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 5 | max_output_tokens | 최대 출력 토큰 수 | int(11) | 불가 |  |  |  | 32 |  | 최대 출력 토큰 수 |
| 6 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | ba_ai_model_policies_ibfk_1 | service_id, model_id | ba_ai_models | service_id, model_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | task_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | task_code |
| service_id | 아니오 | BTREE | service_id, model_id |

## 006. AI 서비스 (ba_ai_services)

제공자, 연결 주소, 인증 참조, 연결 및 모델 동기화 설정

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `service_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V5__ai_service_management.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | service_id | AI 서비스 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | AI 서비스 ID |
| 2 | service_code | 서비스 코드 | varchar(40) | 불가 |  | service_code |  | 미지정 |  | 서비스 코드 |
| 3 | service_name | AI 서비스명 | varchar(100) | 불가 |  |  |  | 미지정 |  | AI 서비스명 |
| 4 | provider_type | AI 제공자 유형 | varchar(30) | 불가 |  |  |  | 미지정 |  | AI 제공자 유형 |
| 5 | adapter_type | 연동 어댑터 유형 | varchar(30) | 불가 |  |  |  | 미지정 |  | 연동 어댑터 유형 |
| 6 | service_kind | AI 서비스 구분 | varchar(12) | 불가 |  |  |  | 미지정 |  | AI 서비스 구분 |
| 7 | base_url | API 기본 주소 | varchar(300) | 불가 |  |  |  | 미지정 |  | API 기본 주소 |
| 8 | docs_url | 서비스 문서 주소 | varchar(300) | 불가 |  |  |  | '' |  | 서비스 문서 주소 |
| 9 | pricing_url | 요금 안내 주소 | varchar(300) | 불가 |  |  |  | '' |  | 요금 안내 주소 |
| 10 | auth_type | 인증 방식 | varchar(12) | 불가 |  |  |  | 미지정 |  | 인증 방식 |
| 11 | credential_ref | 인증 자격증명 참조 | text | 허용 |  |  |  | NULL |  | 환경변수 또는 암호화된 자격증명 참조. 실제 자격증명 값은 포함하지 않음 |
| 12 | credential_revision | 자격증명 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 자격증명 개정 번호 |
| 13 | connect_timeout_ms | 연결 제한 시간 밀리초 | int(11) | 불가 |  |  |  | 5000 |  | 연결 제한 시간 밀리초 |
| 14 | read_timeout_ms | 응답 제한 시간 밀리초 | int(11) | 불가 |  |  |  | 180000 |  | 응답 제한 시간 밀리초 |
| 15 | enabled | 사용 가능 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 사용 가능 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 16 | external_transfer_allowed | 외부 전송 허용 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 외부 전송 허용 여부 |
| 17 | policy_verified_at | 외부 전송 정책 확인일 | date | 허용 |  |  |  | NULL |  | 외부 전송 정책 확인일 |
| 18 | memo | 관리 메모 | varchar(1000) | 불가 |  |  |  | '' |  | 관리 메모 |
| 19 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 20 | settings_revision | 서비스 설정 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 서비스 설정 개정 번호 |
| 21 | connection_status | 연결 확인 상태 | varchar(30) | 불가 |  |  |  | 'UNKNOWN' |  | 연결 확인 상태 |
| 22 | auth_status | 인증 확인 상태 | varchar(30) | 불가 |  |  |  | 'UNKNOWN' |  | 인증 확인 상태 |
| 23 | last_checked_at | 마지막 연결 확인 일시 | timestamp | 허용 |  |  |  | NULL |  | 마지막 연결 확인 일시 |
| 24 | last_sync_at | 마지막 동기화 일시 | timestamp | 허용 |  |  |  | NULL |  | 마지막 동기화 일시 |
| 25 | last_sync_status | 마지막 동기화 상태 | varchar(30) | 불가 |  |  |  | 'NONE' |  | 마지막 동기화 상태 |
| 26 | last_sync_summary | 마지막 동기화 요약 | varchar(500) | 불가 |  |  |  | '' |  | 마지막 동기화 요약 |
| 27 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | service_id |  |  |  |  |
| 유일 키 | service_code | service_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | service_id |
| service_code | 예 | BTREE | service_code |

## 007. AI 서비스 작업 잠금 (ba_ai_service_job_locks)

서비스별 활성 비동기 작업과 임대 만료 시각

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `service_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V5__ai_service_management.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | service_id | AI 서비스 ID | varchar(36) | 불가 | 1 |  | ba_ai_services.service_id | 미지정 |  | AI 서비스 ID |
| 2 | active_job_id | 활성 작업 ID | varchar(36) | 허용 |  |  |  | NULL |  | 활성 작업 ID |
| 3 | lease_until | 잠금 임대 만료 일시 | timestamp | 허용 |  |  |  | NULL |  | 잠금 임대 만료 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | ba_ai_service_job_locks_ibfk_1 | service_id | ba_ai_services | service_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | service_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | service_id |

## 008. AI 연결 및 동기화 작업 (ba_ai_sync_jobs)

연결 확인, 모델 동기화 및 시험 작업의 상태와 처리 건수

- 업무 영역: AI 서비스
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `job_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V5__ai_service_management.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | job_id | AI 작업 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | AI 작업 ID |
| 2 | service_id | AI 서비스 ID | varchar(36) | 불가 |  |  | ba_ai_services.service_id; ba_ai_models.service_id | 미지정 |  | AI 서비스 ID |
| 3 | job_kind | AI 작업 유형 | varchar(12) | 불가 |  |  |  | 미지정 |  | AI 작업 유형 |
| 4 | model_id | AI 모델 ID | varchar(36) | 허용 |  |  | ba_ai_models.model_id | NULL |  | AI 모델 ID |
| 5 | settings_revision | 서비스 설정 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 서비스 설정 개정 번호 |
| 6 | service_revision | AI 서비스 행 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | AI 서비스 행 개정 번호 |
| 7 | credential_revision | 자격증명 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 자격증명 개정 번호 |
| 8 | model_revision | AI 모델 개정 번호 | bigint(20) | 허용 |  |  |  | NULL |  | AI 모델 개정 번호 |
| 9 | trigger_type | 작업 요청 경로 구분 | varchar(12) | 불가 |  |  |  | 미지정 |  | 작업 요청 경로 구분 |
| 10 | state | 비동기 작업 상태 | varchar(20) | 불가 |  |  |  | 미지정 |  | 비동기 작업 상태 |
| 11 | requested_by | 요청자 ID | varchar(50) | 불가 |  |  |  | 미지정 |  | 요청자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | discovered_count | 발견 건수 | int(11) | 불가 |  |  |  | 0 |  | 발견 건수 |
| 13 | inserted_count | 신규 등록 건수 | int(11) | 불가 |  |  |  | 0 |  | 신규 등록 건수 |
| 14 | updated_count | 갱신 건수 | int(11) | 불가 |  |  |  | 0 |  | 갱신 건수 |
| 15 | not_listed_count | 동기화 목록에 없는 건수 | int(11) | 불가 |  |  |  | 0 |  | 동기화 목록에 없는 건수 |
| 16 | page_count | 조회 페이지 수 | int(11) | 불가 |  |  |  | 0 |  | 조회 페이지 수 |
| 17 | message | 처리 메시지 | varchar(500) | 불가 |  |  |  | '' |  | 처리 메시지 |
| 18 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 19 | started_at | 작업 시작 일시 | timestamp | 허용 |  |  |  | NULL |  | 작업 시작 일시 |
| 20 | finished_at | 작업 종료 일시 | timestamp | 허용 |  |  |  | NULL |  | 작업 종료 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | ba_ai_sync_jobs_ibfk_1 | service_id | ba_ai_services | service_id | RESTRICT | RESTRICT |
| 외래 키 | ba_ai_sync_jobs_ibfk_2 | service_id, model_id | ba_ai_models | service_id, model_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | job_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| ix_ai_jobs_service_created | 아니오 | BTREE | service_id, created_at |
| PRIMARY | 예 | BTREE | job_id |
| service_id | 아니오 | BTREE | service_id, model_id |

## 009. 시스템 감사 사건 (ba_audit_events)

사용자 행위, 대상, 요약 및 사유를 기록하는 기본 감사 사건

- 업무 영역: 감사 및 이력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `event_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | event_id | 사건 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 사건 ID |
| 2 | actor_id | 행위자 ID | varchar(50) | 불가 |  |  |  | 미지정 |  | 행위자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 3 | action | 행위 | varchar(60) | 불가 |  |  |  | 미지정 |  | 행위 |
| 4 | target_type | 감사 대상 유형 | varchar(30) | 불가 |  |  |  | 미지정 |  | 감사 대상 유형 |
| 5 | target_id | 대상 ID | varchar(80) | 불가 |  |  |  | 미지정 |  | 대상 ID |
| 6 | summary | 요약 | varchar(500) | 불가 |  |  |  | 미지정 |  | 요약 |
| 7 | reason | 등록 및 변경 사유 | varchar(300) | 불가 |  |  |  | 미지정 |  | 신규 저장 사유는 서버의 신규저장 정책을 적용하며 수정 사유는 관련 화면에서 입력 |
| 8 | recorded_at | 기록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 기록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | event_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | event_id |

## 010. 분석 조건 코드 적용 묶음 (bda_analysis_assignment_set)

분석과제에 고정한 코드 선택 묶음의 개정 및 내용 해시

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `assignment_set_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V16__analysis_code_review_and_assignments.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | assignment_set_id | 분석 조건 적용 묶음 ID | varchar(36) | 불가 | 1 | study_id_2 |  | 미지정 |  | 분석 조건 적용 묶음 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  | study_id, study_id_2 | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | scope_type | 적용 범위 유형 | varchar(12) | 불가 |  |  |  | 'PROJECT' |  | PROJECT로 고정되지만 scope_ref_id는 bda_study.study_id를 사용. 물리 구조 기준으로 해석 |
| 4 | scope_ref_id | 적용 범위 참조 ID | varchar(36) | 불가 |  |  |  | 미지정 |  | 적용 범위 참조 ID |
| 5 | scope_key | 적용 범위 키 | varchar(100) | 불가 |  | scope_key |  | 미지정 |  | 적용 범위 키 |
| 6 | assignment_revision | 적용 묶음 개정 번호 | bigint(20) | 불가 |  | scope_key, study_id |  | 미지정 |  | 적용 묶음 개정 번호 |
| 7 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 8 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 9 | previous_set_id | 이전 코드 적용 묶음 ID | varchar(36) | 허용 |  |  | bda_analysis_assignment_set.assignment_set_id | NULL |  | 이전 코드 적용 묶음 ID |
| 10 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 11 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 12 | reason | 등록 및 변경 사유 | varchar(300) | 불가 |  |  |  | 미지정 |  | 신규 저장 사유는 서버의 신규저장 정책을 적용하며 수정 사유는 관련 화면에서 입력 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_assignment_set_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_assignment_set_ibfk_2 | previous_set_id | bda_analysis_assignment_set | assignment_set_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_assignment_set_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | assignment_set_id |  |  |  |  |
| 유일 키 | scope_key | scope_key, assignment_revision |  |  |  |  |
| 유일 키 | study_id | study_id, assignment_revision |  |  |  |  |
| 유일 키 | study_id_2 | study_id, assignment_set_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| previous_set_id | 아니오 | BTREE | previous_set_id |
| PRIMARY | 예 | BTREE | assignment_set_id |
| scope_key | 예 | BTREE | scope_key, assignment_revision |
| study_id | 예 | BTREE | study_id, assignment_revision |
| study_id_2 | 예 | BTREE | study_id, assignment_set_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `scope_type` = 'PROJECT' |
| CONSTRAINT_2 | `scope_ref_id` = `study_id` |
| CONSTRAINT_3 | `assignment_revision` > 0 |

## 011. 분석 조건 코드 적용 항목 (bda_analysis_code_assignment)

적용 묶음별 코드 그룹 선택, 코드 개정 및 출력 값

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `assignment_set_id, group_id`
- 보호 정책: 트리거 조건 검사: INSERT
- 최초 생성 근거: `V16__analysis_code_review_and_assignments.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | assignment_set_id | 분석 조건 적용 묶음 ID | varchar(36) | 불가 | 1 | assignment_set_id | bda_analysis_assignment_set.assignment_set_id | 미지정 |  | 분석 조건 적용 묶음 ID |
| 2 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 | 2 |  | bda_analysis_code_group.group_id; bda_analysis_code_item.group_id | 미지정 |  | 분석 조건 코드 그룹 ID |
| 3 | field_key | 입력 항목 키 | varchar(100) | 불가 |  | assignment_set_id | bda_field_definition.field_key | 미지정 |  | 입력 항목 키 |
| 4 | selection_state | 코드 선택 값 상태 | varchar(20) | 불가 |  |  | bda_field_value_state.code | 미지정 |  | 코드 선택 값 상태 |
| 5 | item_id | 분석 조건 코드 항목 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item.item_id; bda_analysis_code_item_revision.item_id; bda_analysis_code_item.item_id | NULL |  | 분석 조건 코드 항목 ID |
| 6 | item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item_revision.item_revision_id | NULL |  | 분석 조건 코드 항목 개정 ID |
| 7 | na_reason | 해당 없음 사유 | varchar(500) | 불가 |  |  |  | '' |  | 해당 없음 사유 |
| 8 | output_snapshot_json | 선택 시점 출력 값 JSON | text | 불가 |  |  |  | 미지정 |  | 선택 시점 출력 값 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | assignment_set_id | assignment_set_id, field_key |  |  |  |  |
| 외래 키 | bda_analysis_code_assignment_ibfk_1 | assignment_set_id | bda_analysis_assignment_set | assignment_set_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_assignment_ibfk_2 | group_id | bda_analysis_code_group | group_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_assignment_ibfk_3 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_assignment_ibfk_4 | selection_state | bda_field_value_state | code | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_assignment_ibfk_5 | item_id | bda_analysis_code_item | item_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_assignment_ibfk_6 | item_id, item_revision_id | bda_analysis_code_item_revision | item_id, item_revision_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_assignment_ibfk_7 | group_id, item_id | bda_analysis_code_item | group_id, item_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | assignment_set_id, group_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| assignment_set_id | 예 | BTREE | assignment_set_id, field_key |
| field_key | 아니오 | BTREE | field_key |
| group_id | 아니오 | BTREE | group_id, item_id |
| item_id | 아니오 | BTREE | item_id, item_revision_id |
| PRIMARY | 예 | BTREE | assignment_set_id, group_id |
| selection_state | 아니오 | BTREE | selection_state |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `selection_state` = 'VALUE' and `item_id` is not null and `item_revision_id` is not null and `na_reason` = '' or `selection_state` = 'UNSET' and `item_id` is null and `item_revision_id` is null and `na_reason` = '' or `selection_state` = 'NOT_APPLICABLE' and `item_id` is null and `item_revision_id` is null and `na_reason` <> '' |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| code_assignment_guard | BEFORE | INSERT | BEGIN DECLARE istate VARCHAR(12); DECLARE gstate VARCHAR(12); IF NEW.item_id IS NOT NULL THEN SELECT state INTO gstate FROM bda_analysis_code_group WHERE group_id=NEW.group_id FOR UPDATE; SELECT state INTO istate FROM bda_analysis_code_item WHERE item_id=NEW.item_id FOR UPDATE; IF istate='DELETED' OR gstate='DELETED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_DELETED'; END IF; IF (istate<>'ACTIVE' OR gstate<>'ACTIVE') AND NOT EXISTS(SELECT 1 FROM bda_analysis_code_assignment a JOIN bda_analysis_assignment_set oldset ON oldset.assignment_set_id=a.assignment_set_id JOIN bda_analysis_assignment_set newset ON newset.assignment_set_id=NEW.assignment_set_id WHERE oldset.study_id=newset.study_id AND a.item_id=NEW.item_id AND a.item_revision_id=NEW.item_revision_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_INACTIVE'; END IF; END IF; END |

## 012. 분석 조건 코드 그룹 (bda_analysis_code_group)

입력 항목과 연결되는 코드 그룹 및 운영 상태

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `group_id`
- 보호 정책: 트리거 조건 검사: DELETE, UPDATE
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 분석 조건 코드 그룹 ID |
| 2 | group_key | 분석 조건 코드 그룹 키 | varchar(40) | 불가 |  | group_key |  | 미지정 |  | 분석 조건 코드 그룹 키 |
| 3 | name_ko | 코드 그룹 국문명 | varchar(100) | 불가 |  |  |  | 미지정 |  | 코드 그룹 국문명 |
| 4 | field_key | 입력 항목 키 | varchar(100) | 허용 |  | uq_analysis_group_field | bda_field_definition.field_key | NULL |  | 입력 항목 키 |
| 5 | selection_mode | 단일 및 복수 선택 방식 | varchar(12) | 불가 |  |  |  | 'SINGLE' |  | 단일 및 복수 선택 방식 |
| 6 | scope_policy | 코드 적용 범위 정책 | varchar(12) | 불가 |  |  |  | 'PROJECT' |  | 코드 적용 범위 정책 |
| 7 | allow_not_applicable | 해당 없음 허용 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 해당 없음 허용 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 8 | status | 이전 코드 검토 상태 | varchar(20) | 불가 |  |  | bda_analysis_revision_status.code | 'DRAFT' |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 9 | test_only | 시험 전용 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 시험 전용 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 10 | approved_by | 승인자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 11 | approved_at | 승인 일시 | timestamp | 허용 |  |  |  | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 12 | source_hash | 원천 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 원천 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 13 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 14 | created_by | 등록자 ID | varchar(50) | 불가 |  |  |  | 'SYSTEM_MIGRATION' |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 15 | last_edited_by | 마지막 수정자 ID | varchar(50) | 불가 |  |  |  | 'SYSTEM_MIGRATION' |  | 마지막 수정자 ID |
| 16 | submitted_by | 검토 요청자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 17 | submitted_at | 검토 요청 일시 | timestamp | 허용 |  |  |  | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 18 | review_hash | 검토 대상 내용 해시 | varchar(64) | 허용 |  |  |  | NULL |  | 검토 대상 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 19 | state | 코드 그룹 운영 상태 | varchar(12) | 불가 |  |  |  | 'ACTIVE' |  | 현재 운영 기준은 등록 즉시 ACTIVE. INACTIVE와 DELETED로 사용 중지 및 삭제 관리 |
| 20 | deleted_by | 삭제 처리자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 삭제 처리자 ID |
| 21 | deleted_at | 삭제 처리 일시 | timestamp | 허용 |  |  |  | NULL |  | 삭제 처리 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_code_group_ibfk_1 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_group_ibfk_2 | status | bda_analysis_revision_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_group_ibfk_3 | approved_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_group_ibfk_4 | submitted_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_group_ibfk_5 | deleted_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | group_key | group_key |  |  |  |  |
| 기본 키 | PRIMARY | group_id |  |  |  |  |
| 유일 키 | uq_analysis_group_field | field_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| approved_by | 아니오 | BTREE | approved_by |
| deleted_by | 아니오 | BTREE | deleted_by |
| group_key | 예 | BTREE | group_key |
| PRIMARY | 예 | BTREE | group_id |
| status | 아니오 | BTREE | status |
| submitted_by | 아니오 | BTREE | submitted_by |
| uq_analysis_group_field | 예 | BTREE | field_key |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| ck_code_group_state | case `state` when 'ACTIVE' then 1 when 'INACTIVE' then 1 when 'DELETED' then 1 else 0 end = 1 |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| code_group_delete_guard | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_PHYSICAL_DELETE_FORBIDDEN' |
| code_group_update_guard | BEFORE | UPDATE | BEGIN IF NEW.group_key<>OLD.group_key OR NOT(NEW.field_key <=> OLD.field_key) OR (OLD.state='DELETED' AND NEW.state<>'DELETED') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_KEY_OR_DELETED_IMMUTABLE'; END IF; IF NEW.state='DELETED' AND OLD.state<>'DELETED' AND (OLD.group_key='UNIT' OR EXISTS(SELECT 1 FROM bda_analysis_code_assignment WHERE group_id=OLD.group_id) OR EXISTS(SELECT 1 FROM bda_analysis_code_trial_selection WHERE group_id=OLD.group_id) OR EXISTS(SELECT 1 FROM bda_analysis_code_rule_ref WHERE group_id=OLD.group_id) OR EXISTS(SELECT 1 FROM bda_template_section_field WHERE field_key=OLD.field_key) OR EXISTS(SELECT 1 FROM bda_template_binding WHERE field_key=OLD.field_key) OR EXISTS(SELECT 1 FROM bda_analysis_code_item WHERE group_id=OLD.group_id AND state<>'DELETED')) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_IN_USE'; END IF; END |

## 013. 분석 조건 코드 항목 (bda_analysis_code_item)

그룹별 코드 식별자와 현재 개정 및 운영 상태

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `item_id`
- 보호 정책: 트리거 조건 검사: DELETE, UPDATE
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | item_id | 분석 조건 코드 항목 ID | varchar(36) | 불가 | 1 | uq_analysis_item_group_owner | bda_analysis_code_item_revision.item_id; bda_analysis_code_item_revision.item_id | 미지정 |  | 분석 조건 코드 항목 ID |
| 2 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 |  | group_id, uq_analysis_item_group_owner | bda_analysis_code_group.group_id | 미지정 |  | 분석 조건 코드 그룹 ID |
| 3 | item_key | 분석 조건 코드 항목 키 | varchar(50) | 불가 |  | group_id |  | 미지정 |  | 분석 조건 코드 항목 키 |
| 4 | current_revision_id | 현재 개정 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item_revision.item_revision_id | NULL |  | 현재 개정 ID |
| 5 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 0 |  | 표시 순서 |
| 6 | status | 이전 코드 검토 상태 | varchar(20) | 불가 |  |  | bda_analysis_revision_status.code | 'DRAFT' |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 7 | approved_revision_id | 승인된 항목 개정 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item_revision.item_revision_id | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 8 | state | 코드 항목 운영 상태 | varchar(12) | 불가 |  |  |  | 'ACTIVE' |  | 현재 운영 상태. 이전 검토 상태 및 승인 컬럼과 구분 |
| 9 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 10 | current_content_hash | 현재 내용 해시 | varchar(64) | 허용 |  |  |  | NULL |  | 현재 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 11 | updated_by | 수정자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 수정자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | updated_at | 수정 일시 | timestamp | 허용 |  |  |  | NULL |  | 수정 일시 |
| 13 | deleted_by | 삭제 처리자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 삭제 처리자 ID |
| 14 | deleted_at | 삭제 처리 일시 | timestamp | 허용 |  |  |  | NULL |  | 삭제 처리 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_code_item_ibfk_1 | group_id | bda_analysis_code_group | group_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_item_ibfk_2 | status | bda_analysis_revision_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_item_ibfk_3 | updated_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_item_ibfk_4 | deleted_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | fk_analysis_approved_owner | item_id, approved_revision_id | bda_analysis_code_item_revision | item_id, item_revision_id | RESTRICT | RESTRICT |
| 외래 키 | fk_bda_analysis_current_revision | item_id, current_revision_id | bda_analysis_code_item_revision | item_id, item_revision_id | RESTRICT | RESTRICT |
| 유일 키 | group_id | group_id, item_key |  |  |  |  |
| 기본 키 | PRIMARY | item_id |  |  |  |  |
| 유일 키 | uq_analysis_item_group_owner | group_id, item_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| deleted_by | 아니오 | BTREE | deleted_by |
| fk_analysis_approved_owner | 아니오 | BTREE | item_id, approved_revision_id |
| fk_bda_analysis_current_revision | 아니오 | BTREE | item_id, current_revision_id |
| group_id | 예 | BTREE | group_id, item_key |
| PRIMARY | 예 | BTREE | item_id |
| status | 아니오 | BTREE | status |
| updated_by | 아니오 | BTREE | updated_by |
| uq_analysis_item_group_owner | 예 | BTREE | group_id, item_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| ck_code_item_state | case `state` when 'ACTIVE' then 1 when 'INACTIVE' then 1 when 'DELETED' then 1 else 0 end = 1 |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| code_item_delete_guard | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_PHYSICAL_DELETE_FORBIDDEN' |
| code_item_update_guard | BEFORE | UPDATE | BEGIN DECLARE refs BIGINT DEFAULT 0; DECLARE n BIGINT DEFAULT 0; IF NEW.item_key<>OLD.item_key OR NEW.group_id<>OLD.group_id OR (OLD.state='DELETED' AND (NEW.state<>'DELETED' OR NOT(NEW.current_revision_id <=> OLD.current_revision_id))) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_KEY_OR_DELETED_IMMUTABLE'; END IF; IF NEW.state='DELETED' AND OLD.state<>'DELETED' THEN SELECT COUNT(*) INTO n FROM bda_analysis_code_assignment WHERE item_id=OLD.item_id FOR UPDATE; SET refs=refs+n; SELECT COUNT(*) INTO n FROM bda_analysis_code_trial_selection s JOIN bda_analysis_code_item_revision r ON r.item_revision_id=s.item_revision_id WHERE r.item_id=OLD.item_id FOR UPDATE; SET refs=refs+n; SELECT COUNT(*) INTO n FROM bda_analysis_code_rule_ref WHERE item_id=OLD.item_id FOR UPDATE; SET refs=refs+n; SELECT COUNT(*) INTO n FROM bda_study_field f JOIN bda_unit u ON u.unit_code=f.unit_code JOIN bda_analysis_code_item_revision r ON r.item_revision_id=u.analysis_item_revision_id WHERE r.item_id=OLD.item_id FOR UPDATE; SET refs=refs+n;  IF refs>0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_IN_USE'; END IF; END IF; END |

## 014. 분석 조건 코드 항목 개정 (bda_analysis_code_item_revision)

코드의 국영문 명칭, 출력 값, 속성 및 변경 사유를 보존한 개정

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `item_revision_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 불가 | 1 | item_id_2 |  | 미지정 |  | 분석 조건 코드 항목 개정 ID |
| 2 | item_id | 분석 조건 코드 항목 ID | varchar(36) | 불가 |  | item_id, item_id_2 | bda_analysis_code_item.item_id | 미지정 |  | 분석 조건 코드 항목 ID |
| 3 | revision_no | 개정 번호 | int(11) | 불가 |  | item_id |  | 미지정 |  | 개정 번호 |
| 4 | label_ko | 국문 항목명 | varchar(150) | 불가 |  |  |  | 미지정 |  | 국문 항목명 |
| 5 | label_en | 영문 항목명 | varchar(150) | 불가 |  |  |  | 미지정 |  | 영문 항목명 |
| 6 | output_ko | 국문 출력 값 | varchar(300) | 불가 |  |  |  | 미지정 |  | 국문 출력 값 |
| 7 | output_en | 영문 출력 값 | varchar(300) | 불가 |  |  |  | 미지정 |  | 영문 출력 값 |
| 8 | valid_from | 유효 시작일 | date | 허용 |  |  |  | NULL |  | 유효 시작일 |
| 9 | valid_to | 유효 종료일 | date | 허용 |  |  |  | NULL |  | 유효 종료일 |
| 10 | status | 코드 개정 기록 상태 | varchar(20) | 불가 |  |  | bda_analysis_revision_status.code | 'DRAFT' |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 11 | approved_by | 승인자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 12 | approved_at | 승인 일시 | timestamp | 허용 |  |  |  | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 13 | attributes_json | 속성 JSON | text | 불가 |  |  |  | '{}' |  | 속성 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 14 | content_hash | 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 15 | reason | 등록 및 변경 사유 | varchar(300) | 불가 |  |  |  | 미지정 |  | 신규 저장 사유는 서버의 신규저장 정책을 적용하며 수정 사유는 관련 화면에서 입력 |
| 16 | created_by | 등록자 ID | varchar(50) | 불가 |  |  |  | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 17 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_code_item_revision_ibfk_1 | item_id | bda_analysis_code_item | item_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_item_revision_ibfk_2 | status | bda_analysis_revision_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_item_revision_ibfk_3 | approved_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | item_id | item_id, revision_no |  |  |  |  |
| 유일 키 | item_id_2 | item_id, item_revision_id |  |  |  |  |
| 기본 키 | PRIMARY | item_revision_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| approved_by | 아니오 | BTREE | approved_by |
| item_id | 예 | BTREE | item_id, revision_no |
| item_id_2 | 예 | BTREE | item_id, item_revision_id |
| PRIMARY | 예 | BTREE | item_revision_id |
| status | 아니오 | BTREE | status |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `revision_no` > 0 |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| code_revision_delete_guard | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_REVISION_IMMUTABLE' |
| code_revision_update_guard | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_REVISION_IMMUTABLE' |

## 015. 분석 조건 코드 사용 참조 (bda_analysis_code_rule_ref)

양식 규칙과 결과자료 등에서 참조한 코드의 삭제 보호 연결

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `reference_id`
- 보호 정책: 트리거 조건 검사: INSERT
- 최초 생성 근거: `V19__immediate_analysis_code_policy.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | reference_id | 코드 사용 참조 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 코드 사용 참조 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | rule_key | 규칙 키 | varchar(150) | 불가 |  | template_id |  | 미지정 |  | 규칙 키 |
| 4 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 |  | template_id | bda_analysis_code_group.group_id; bda_analysis_code_item.group_id | 미지정 |  | 분석 조건 코드 그룹 ID |
| 5 | item_id | 분석 조건 코드 항목 ID | varchar(36) | 허용 |  | template_id | bda_analysis_code_item.item_id | NULL |  | 분석 조건 코드 항목 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_code_rule_ref_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_rule_ref_ibfk_2 | group_id | bda_analysis_code_group | group_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_rule_ref_ibfk_3 | group_id, item_id | bda_analysis_code_item | group_id, item_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | reference_id |  |  |  |  |
| 유일 키 | template_id | template_id, rule_key, group_id, item_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| group_id | 아니오 | BTREE | group_id, item_id |
| PRIMARY | 예 | BTREE | reference_id |
| template_id | 예 | BTREE | template_id, rule_key, group_id, item_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| code_rule_guard | BEFORE | INSERT | BEGIN DECLARE istate VARCHAR(12); DECLARE gstate VARCHAR(12); SELECT state INTO gstate FROM bda_analysis_code_group WHERE group_id=NEW.group_id FOR UPDATE; IF gstate<>'ACTIVE' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_INACTIVE'; END IF; IF NEW.item_id IS NOT NULL THEN SELECT state INTO istate FROM bda_analysis_code_item WHERE item_id=NEW.item_id FOR UPDATE; IF istate<>'ACTIVE' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_INACTIVE'; END IF; END IF; END |

## 016. 분석 조건 코드 시험 선택 묶음 (bda_analysis_code_trial)

과거 시험용 코드 선택 묶음의 개정과 해시를 보존

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `trial_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | trial_id | 코드 시험 선택 묶음 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 코드 시험 선택 묶음 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  | study_id | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | scope_key | 적용 범위 키 | varchar(100) | 불가 |  | scope_key |  | 미지정 |  | 적용 범위 키 |
| 4 | trial_revision | 시험 선택 개정 번호 | bigint(20) | 불가 |  | scope_key, study_id |  | 미지정 |  | 시험 선택 개정 번호 |
| 5 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 6 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | previous_trial_id | 이전 시험 선택 묶음 ID | varchar(36) | 허용 |  |  | bda_analysis_code_trial.trial_id | NULL |  | 이전 시험 선택 묶음 ID |
| 8 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 9 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_code_trial_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_trial_ibfk_2 | previous_trial_id | bda_analysis_code_trial | trial_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_trial_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | trial_id |  |  |  |  |
| 유일 키 | scope_key | scope_key, trial_revision |  |  |  |  |
| 유일 키 | study_id | study_id, trial_revision |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| previous_trial_id | 아니오 | BTREE | previous_trial_id |
| PRIMARY | 예 | BTREE | trial_id |
| scope_key | 예 | BTREE | scope_key, trial_revision |
| study_id | 예 | BTREE | study_id, trial_revision |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `trial_revision` > 0 |

## 017. 분석 조건 코드 시험 선택 항목 (bda_analysis_code_trial_selection)

시험 선택 묶음별 코드 그룹과 선택 개정

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `trial_id, group_id`
- 보호 정책: 트리거 조건 검사: INSERT
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | trial_id | 코드 시험 선택 묶음 ID | varchar(36) | 불가 | 1 |  | bda_analysis_code_trial.trial_id | 미지정 |  | 코드 시험 선택 묶음 ID |
| 2 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 | 2 |  | bda_analysis_code_group.group_id | 미지정 |  | 분석 조건 코드 그룹 ID |
| 3 | selection_state | 코드 선택 값 상태 | varchar(20) | 불가 |  |  | bda_field_value_state.code | 미지정 |  | 코드 선택 값 상태 |
| 4 | item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item_revision.item_revision_id | NULL |  | 분석 조건 코드 항목 개정 ID |
| 5 | na_reason | 해당 없음 사유 | varchar(500) | 불가 |  |  |  | '' |  | 해당 없음 사유 |
| 6 | output_snapshot_json | 선택 시점 출력 값 JSON | text | 불가 |  |  |  | 미지정 |  | 선택 시점 출력 값 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_code_trial_selection_ibfk_1 | trial_id | bda_analysis_code_trial | trial_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_trial_selection_ibfk_2 | group_id | bda_analysis_code_group | group_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_trial_selection_ibfk_3 | selection_state | bda_field_value_state | code | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_code_trial_selection_ibfk_4 | item_revision_id | bda_analysis_code_item_revision | item_revision_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | trial_id, group_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| group_id | 아니오 | BTREE | group_id |
| item_revision_id | 아니오 | BTREE | item_revision_id |
| PRIMARY | 예 | BTREE | trial_id, group_id |
| selection_state | 아니오 | BTREE | selection_state |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| code_trial_guard | BEFORE | INSERT | BEGIN DECLARE istate VARCHAR(12); DECLARE gstate VARCHAR(12); SELECT state INTO gstate FROM bda_analysis_code_group WHERE group_id=NEW.group_id FOR UPDATE; IF gstate='DELETED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_DELETED'; END IF; IF NEW.item_revision_id IS NOT NULL THEN SELECT i.state INTO istate FROM bda_analysis_code_item i JOIN bda_analysis_code_item_revision r ON r.item_id=i.item_id WHERE r.item_revision_id=NEW.item_revision_id FOR UPDATE; IF istate='DELETED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='CODE_DELETED'; END IF; END IF; END |

## 018. 분석 업무 유형 (bda_analysis_kind)

분석과제의 업무 구분 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V23__mv_workspace_and_report_preparation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 분석 업무 유형 코드 | varchar(24) | 불가 | 1 |  |  | 미지정 |  | 분석 업무 유형 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 019. 분석 조건 코드 검토 사건 (bda_analysis_review_event)

이전 검토 및 승인 절차의 상태 전환 증적 보존

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `review_event_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V16__analysis_code_review_and_assignments.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | review_event_id | 코드 검토 사건 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 코드 검토 사건 ID |
| 2 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 |  |  | bda_analysis_code_group.group_id | 미지정 |  | 분석 조건 코드 그룹 ID |
| 3 | item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item_revision.item_revision_id | NULL |  | 분석 조건 코드 항목 개정 ID |
| 4 | from_status | 변경 전 상태 | varchar(20) | 불가 |  |  |  | 미지정 |  | 변경 전 상태 |
| 5 | to_status | 변경 후 상태 | varchar(20) | 불가 |  |  |  | 미지정 |  | 변경 후 상태 |
| 6 | content_hash | 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | actor_id | 행위자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 행위자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 8 | approval_policy | 승인 정책 | varchar(24) | 불가 |  |  |  | 'TWO_PERSON' |  | 승인 정책 |
| 9 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 10 | recorded_at | 기록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 기록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_review_event_ibfk_1 | group_id | bda_analysis_code_group | group_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_review_event_ibfk_2 | item_revision_id | bda_analysis_code_item_revision | item_revision_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_review_event_ibfk_3 | actor_id | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_review_event_ibfk_4 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | review_event_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| actor_id | 아니오 | BTREE | actor_id |
| change_id | 아니오 | BTREE | change_id |
| group_id | 아니오 | BTREE | group_id |
| item_revision_id | 아니오 | BTREE | item_revision_id |
| PRIMARY | 예 | BTREE | review_event_id |

## 020. 분석 조건 코드 개정 검토 (bda_analysis_revision_review)

이전 개정 검토 절차의 제출 및 승인 정보 보존

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `item_revision_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V16__analysis_code_review_and_assignments.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 불가 | 1 |  | bda_analysis_code_item_revision.item_revision_id | 미지정 |  | 분석 조건 코드 항목 개정 ID |
| 2 | status | 처리 상태 | varchar(20) | 불가 |  |  | bda_analysis_revision_status.code | 'DRAFT' |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 3 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 4 | submitted_by | 검토 요청자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 5 | submitted_at | 검토 요청 일시 | timestamp | 허용 |  |  |  | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 6 | approved_by | 승인자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 7 | approved_at | 승인 일시 | timestamp | 허용 |  |  |  | NULL |  | 이전 코드 검토 및 승인 모델의 보존 정보. 현재 등록 즉시 사용 정책과 구분 |
| 8 | review_hash | 검토 대상 내용 해시 | varchar(64) | 허용 |  |  |  | NULL |  | 검토 대상 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_revision_review_ibfk_1 | item_revision_id | bda_analysis_code_item_revision | item_revision_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_revision_review_ibfk_2 | status | bda_analysis_revision_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_revision_review_ibfk_3 | submitted_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_revision_review_ibfk_4 | approved_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | item_revision_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| approved_by | 아니오 | BTREE | approved_by |
| PRIMARY | 예 | BTREE | item_revision_id |
| status | 아니오 | BTREE | status |
| submitted_by | 아니오 | BTREE | submitted_by |

## 021. 분석 조건 코드 개정 상태 (bda_analysis_revision_status)

코드 개정의 이전 검토 상태 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 분석 조건 코드 개정 상태 코드 | varchar(20) | 불가 | 1 |  |  | 미지정 |  | 분석 조건 코드 개정 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 022. 분석 조건 코드 초기 적재 묶음 (bda_analysis_seed_batch)

초기 코드 적재 프로필과 원천 및 명세 해시

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `seed_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | seed_id | 초기 적재 묶음 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 초기 적재 묶음 ID |
| 2 | profile_code | 처리 프로필 코드 | varchar(80) | 불가 |  | profile_code |  | 미지정 |  | 처리 프로필 코드 |
| 3 | manifest_sha256 | 명세 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 명세 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 4 | template_id | 문서 양식 ID | varchar(36) | 불가 |  |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 5 | source_hash | 원천 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 원천 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | manifest_object_id | 명세 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 명세 저장 객체 ID |
| 7 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 8 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_seed_batch_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_seed_batch_ibfk_2 | manifest_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_seed_batch_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | seed_id |  |  |  |  |
| 유일 키 | profile_code | profile_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| manifest_object_id | 아니오 | BTREE | manifest_object_id |
| PRIMARY | 예 | BTREE | seed_id |
| profile_code | 예 | BTREE | profile_code |
| template_id | 아니오 | BTREE | template_id |

## 023. 단위 코드 이전 이력 (bda_analysis_unit_migration)

기존 공통 UNIT 코드를 과제 코드로 이전한 연결과 원래 내용

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `old_code_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | old_code_id | 이전 공통 코드 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 이전 공통 코드 ID |
| 2 | unit_code | 단위 코드 | varchar(40) | 불가 |  |  |  | 미지정 |  | 단위 코드 |
| 3 | item_id | 분석 조건 코드 항목 ID | varchar(36) | 불가 |  |  | bda_analysis_code_item.item_id | 미지정 |  | 분석 조건 코드 항목 ID |
| 4 | item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 불가 |  |  | bda_analysis_code_item_revision.item_revision_id | 미지정 |  | 분석 조건 코드 항목 개정 ID |
| 5 | legacy_json | 이전 코드 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 이전 코드 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 6 | legacy_sha256 | 이전 코드 내용 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 이전 코드 내용 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | event_id | 사건 ID | varchar(36) | 불가 |  |  |  | 미지정 |  | 사건 ID |
| 8 | recorded_at | 기록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 기록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_unit_migration_ibfk_1 | item_id | bda_analysis_code_item | item_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_unit_migration_ibfk_2 | item_revision_id | bda_analysis_code_item_revision | item_revision_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | old_code_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| item_id | 아니오 | BTREE | item_id |
| item_revision_id | 아니오 | BTREE | item_revision_id |
| PRIMARY | 예 | BTREE | old_code_id |

## 024. 분석 조건 시험용 Word 출력 (bda_analysis_word_copy)

시험 코드 선택과 양식 해시에 고정한 Word 출력 이력

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `copy_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V17__analysis_word_test_copies.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | copy_id | 시험용 Word 출력 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 시험용 Word 출력 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  | study_id | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | study_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 4 | trial_id | 코드 시험 선택 묶음 ID | varchar(36) | 불가 |  | study_id | bda_analysis_code_trial.trial_id | 미지정 |  | 코드 시험 선택 묶음 ID |
| 5 | engine_version | 출력 엔진 버전 | varchar(40) | 불가 |  | study_id |  | 미지정 |  | 출력 엔진 버전 |
| 6 | template_hash | 양식 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 양식 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | trial_hash | 시험 선택 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 시험 선택 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | outline_revision | 목차 구조 개정 번호 | bigint(20) | 불가 |  | study_id |  | 미지정 |  | 목차 구조 개정 번호 |
| 9 | object_id | 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 저장 객체 ID |
| 10 | manifest_json | 출처 및 구성 명세 JSON | text | 불가 |  |  |  | 미지정 |  | 출처 및 구성 명세 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 11 | manifest_sha256 | 명세 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 명세 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 12 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 13 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 14 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_analysis_word_copy_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_word_copy_ibfk_2 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_word_copy_ibfk_3 | trial_id | bda_analysis_code_trial | trial_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_word_copy_ibfk_4 | object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_word_copy_ibfk_5 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_analysis_word_copy_ibfk_6 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | copy_id |  |  |  |  |
| 유일 키 | study_id | study_id, template_id, trial_id, outline_revision, engine_version |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| object_id | 아니오 | BTREE | object_id |
| PRIMARY | 예 | BTREE | copy_id |
| study_id | 예 | BTREE | study_id, template_id, trial_id, outline_revision, engine_version |
| template_id | 아니오 | BTREE | template_id |
| trial_id | 아니오 | BTREE | trial_id |

## 025. 문서 자동화 변경 감사 (bda_audit_change)

기본 감사 사건에 연결된 변경 전후 값과 해시 및 영향 대상

- 업무 영역: 감사 및 이력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `change_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | change_id | 변경 감사 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 변경 감사 ID |
| 2 | event_id | 사건 ID | varchar(36) | 불가 |  |  | ba_audit_events.event_id | 미지정 |  | 사건 ID |
| 3 | document_id | 문서 ID | varchar(36) | 허용 |  |  | bda_study_document.document_id | NULL |  | 문서 ID |
| 4 | template_id | 문서 양식 ID | varchar(36) | 허용 |  |  | bda_document_template.template_id | NULL |  | 문서 양식 ID |
| 5 | study_id | 분석과제 ID | varchar(36) | 허용 |  |  | bda_study.study_id | NULL |  | 분석과제 ID |
| 6 | field_key | 입력 항목 키 | varchar(100) | 허용 |  |  | bda_field_definition.field_key | NULL |  | 입력 항목 키 |
| 7 | section_key | 표지 및 목차 키 | varchar(180) | 불가 |  |  |  | '' |  | 표지 및 목차 키 |
| 8 | block_key | 문단 및 표 키 | varchar(180) | 불가 |  |  |  | '' |  | 문단 및 표 키 |
| 9 | before_json | 변경 전 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 변경 전 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 10 | after_json | 변경 후 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 변경 후 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 11 | before_hash | 변경 전 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 변경 전 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 12 | after_hash | 변경 후 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 변경 후 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 13 | actor_roles | 행위자 역할 정보 | varchar(200) | 불가 |  |  |  | 미지정 |  | 행위자 역할 정보 |
| 14 | request_id | HTTP 요청 추적 ID | varchar(36) | 불가 |  |  |  | 미지정 |  | HTTP 요청 추적 ID |
| 15 | occurred_at | 변경 발생 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 변경 발생 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_audit_change_ibfk_1 | event_id | ba_audit_events | event_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_change_ibfk_2 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_change_ibfk_3 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_change_ibfk_4 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_change_ibfk_5 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | change_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| document_id | 아니오 | BTREE | document_id |
| event_id | 아니오 | BTREE | event_id |
| field_key | 아니오 | BTREE | field_key |
| PRIMARY | 예 | BTREE | change_id |
| study_id | 아니오 | BTREE | study_id |
| template_id | 아니오 | BTREE | template_id |

## 026. 감사 변경의 문서 영향 (bda_audit_document_impact)

변경으로 영향을 받는 문서와 목차 연결

- 업무 영역: 감사 및 이력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `change_id, document_id, section_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | change_id | 변경 감사 ID | varchar(36) | 불가 | 1 |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 2 | document_id | 문서 ID | varchar(36) | 불가 | 2 |  | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 3 | section_id | 표지 및 목차 ID | varchar(36) | 불가 | 3 |  | bda_template_section.section_id | 미지정 |  | 표지 및 목차 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_audit_document_impact_ibfk_1 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_document_impact_ibfk_2 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_document_impact_ibfk_3 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | change_id, document_id, section_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| document_id | 아니오 | BTREE | document_id |
| PRIMARY | 예 | BTREE | change_id, document_id, section_id |
| section_id | 아니오 | BTREE | section_id |

## 027. 감사 변경의 항목 영향 (bda_audit_impact)

변경으로 영향을 받는 입력 항목, 목차 및 문단 연결

- 업무 영역: 감사 및 이력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `change_id, field_key, section_id, block_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | change_id | 변경 감사 ID | varchar(36) | 불가 | 1 |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 2 | field_key | 입력 항목 키 | varchar(100) | 불가 | 2 |  | bda_field_definition.field_key | 미지정 |  | 입력 항목 키 |
| 3 | section_id | 표지 및 목차 ID | varchar(36) | 불가 | 3 |  | bda_template_section.section_id | 미지정 |  | 표지 및 목차 ID |
| 4 | block_id | 문단 및 표 ID | varchar(36) | 불가 | 4 |  | bda_template_block.block_id | 미지정 |  | 문단 및 표 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_audit_impact_ibfk_1 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_impact_ibfk_2 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_impact_ibfk_3 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_audit_impact_ibfk_4 | block_id | bda_template_block | block_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | change_id, field_key, section_id, block_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| block_id | 아니오 | BTREE | block_id |
| field_key | 아니오 | BTREE | field_key |
| PRIMARY | 예 | BTREE | change_id, field_key, section_id, block_id |
| section_id | 아니오 | BTREE | section_id |

## 028. Word 연결 검토 상태 (bda_binding_status)

출력 위치 연결 후보와 확인 상태 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | Word 연결 검토 상태 코드 | varchar(16) | 불가 | 1 |  |  | 미지정 |  | Word 연결 검토 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 029. 문단 및 표 내용 처리 정책 (bda_block_content_policy)

고정 내용, 선택 및 입력 등 문단 처리 방식 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V13__block_content_policy.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문단 및 표 내용 처리 정책 코드 | varchar(20) | 불가 | 1 |  |  | 미지정 |  | 문단 및 표 내용 처리 정책 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 030. Word 메모 후보 분류 (bda_comment_candidate_category)

양식 메모에서 조사한 코드, 조건 및 수정 후보 분류

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | Word 메모 후보 분류 코드 | varchar(30) | 불가 | 1 |  |  | 미지정 |  | Word 메모 후보 분류 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 031. 문서 농도 수준 (bda_document_concentration)

검량 및 QC 농도 수준과 단위 기준의 문서별 보존

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `level_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | level_id | 농도 수준 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 농도 수준 ID |
| 2 | document_id | 문서 ID | varchar(36) | 불가 |  | document_id, document_id_2 | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 3 | level_kind | 농도 수준 구분 | varchar(20) | 불가 |  | document_id, document_id_2 |  | 미지정 |  | 농도 수준 구분 |
| 4 | level_key | 농도 수준 키 | varchar(30) | 불가 |  | document_id |  | 미지정 |  | 농도 수준 키 |
| 5 | sort_order | 표시 순서 | int(11) | 불가 |  | document_id_2 |  | 미지정 |  | 표시 순서 |
| 6 | concentration | 농도 값 | decimal(24,8) | 불가 |  |  |  | 미지정 |  | 농도 값 |
| 7 | unit_code | 단위 코드 | varchar(20) | 불가 |  |  | bda_unit.unit_code | 미지정 |  | 단위 코드 |
| 8 | unit_json | 단위 정의 JSON | text | 불가 |  |  |  | 미지정 |  | 단위 정의 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 9 | unit_hash | 단위 정의 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 단위 정의 해시. 원천 또는 내용의 무결성 비교에 사용 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_document_concentration_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_concentration_ibfk_2 | unit_code | bda_unit | unit_code | RESTRICT | RESTRICT |
| 유일 키 | document_id | document_id, level_kind, level_key |  |  |  |  |
| 유일 키 | document_id_2 | document_id, level_kind, sort_order |  |  |  |  |
| 기본 키 | PRIMARY | level_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| document_id | 예 | BTREE | document_id, level_kind, level_key |
| document_id_2 | 예 | BTREE | document_id, level_kind, sort_order |
| PRIMARY | 예 | BTREE | level_id |
| unit_code | 아니오 | BTREE | unit_code |

## 032. 문서 자재 및 기기 선택 (bda_document_resource)

문서에서 선택한 자재, 기기 및 로트의 고정 개정

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `selection_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | selection_id | 자재 선택 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 자재 선택 ID |
| 2 | document_id | 문서 ID | varchar(36) | 불가 |  | document_id, document_id_2 | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 3 | role_code | 자재 사용 역할 코드 | varchar(24) | 불가 |  | document_id_2 |  | 미지정 |  | 자재 사용 역할 코드 |
| 4 | slot_key | 자재 선택 슬롯 키 | varchar(60) | 불가 |  | document_id |  | 미지정 |  | 자재 선택 슬롯 키 |
| 5 | sort_order | 표시 순서 | int(11) | 불가 |  | document_id_2 |  | 미지정 |  | 표시 순서 |
| 6 | resource_id | 자재 및 기기 ID | varchar(36) | 불가 |  |  | bda_resource_revision.resource_id; bda_resource_lot.resource_id | 미지정 |  | 자재 및 기기 ID |
| 7 | resource_revision_id | 자재 및 기기 개정 ID | varchar(36) | 불가 |  |  | bda_resource_revision.resource_revision_id | 미지정 |  | 자재 및 기기 개정 ID |
| 8 | lot_id | 자재 로트 ID | varchar(36) | 허용 |  |  | bda_resource_lot.lot_id; bda_resource_lot_revision.lot_id | NULL |  | 자재 로트 ID |
| 9 | lot_revision_id | 자재 로트 개정 ID | varchar(36) | 허용 |  |  | bda_resource_lot_revision.lot_revision_id | NULL |  | 자재 로트 개정 ID |
| 10 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 11 | content_hash | 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_document_resource_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_ibfk_2 | resource_id, resource_revision_id | bda_resource_revision | resource_id, resource_revision_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_ibfk_3 | resource_id, lot_id | bda_resource_lot | resource_id, lot_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_ibfk_4 | lot_id, lot_revision_id | bda_resource_lot_revision | lot_id, lot_revision_id | RESTRICT | RESTRICT |
| 유일 키 | document_id | document_id, slot_key |  |  |  |  |
| 유일 키 | document_id_2 | document_id, role_code, sort_order |  |  |  |  |
| 기본 키 | PRIMARY | selection_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| document_id | 예 | BTREE | document_id, slot_key |
| document_id_2 | 예 | BTREE | document_id, role_code, sort_order |
| lot_id | 아니오 | BTREE | lot_id, lot_revision_id |
| PRIMARY | 예 | BTREE | selection_id |
| resource_id | 아니오 | BTREE | resource_id, resource_revision_id |
| resource_id_2 | 아니오 | BTREE | resource_id, lot_id |

## 033. 문서 자재 및 기기 선택 이력 (bda_document_resource_history)

선택 또는 교체한 자재와 로트 개정 및 원래 내용

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `history_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | history_id | 선택 이력 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 선택 이력 ID |
| 2 | document_id | 문서 ID | varchar(36) | 불가 |  |  | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 3 | selection_id | 자재 선택 ID | varchar(36) | 불가 |  |  |  | 미지정 |  | 자재 선택 ID |
| 4 | action | 행위 | varchar(12) | 불가 |  |  |  | 미지정 |  | 행위 |
| 5 | resource_id | 자재 및 기기 ID | varchar(36) | 불가 |  |  | bda_resource_revision.resource_id | 미지정 |  | 자재 및 기기 ID |
| 6 | resource_revision_id | 자재 및 기기 개정 ID | varchar(36) | 불가 |  |  | bda_resource_revision.resource_revision_id | 미지정 |  | 자재 및 기기 개정 ID |
| 7 | lot_id | 자재 로트 ID | varchar(36) | 허용 |  |  | bda_resource_lot_revision.lot_id | NULL |  | 자재 로트 ID |
| 8 | lot_revision_id | 자재 로트 개정 ID | varchar(36) | 허용 |  |  | bda_resource_lot_revision.lot_revision_id | NULL |  | 자재 로트 개정 ID |
| 9 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 10 | content_hash | 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 11 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_document_resource_history_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_history_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_history_ibfk_3 | resource_id, resource_revision_id | bda_resource_revision | resource_id, resource_revision_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_history_ibfk_4 | lot_id, lot_revision_id | bda_resource_lot_revision | lot_id, lot_revision_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | history_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| document_id | 아니오 | BTREE | document_id |
| lot_id | 아니오 | BTREE | lot_id, lot_revision_id |
| PRIMARY | 예 | BTREE | history_id |
| resource_id | 아니오 | BTREE | resource_id, resource_revision_id |

## 034. 문서 자재 선택 상태 (bda_document_resource_state)

문서별 자재 역할의 값 상태 및 해당 없음 사유

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `document_id, role_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | document_id | 문서 ID | varchar(36) | 불가 | 1 |  | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 2 | role_code | 자재 사용 역할 코드 | varchar(24) | 불가 | 2 |  |  | 미지정 |  | 자재 사용 역할 코드 |
| 3 | value_state | 입력 값 상태 코드 | varchar(20) | 불가 |  |  | bda_field_value_state.code | 미지정 |  | 입력 값 상태 코드 |
| 4 | na_reason | 해당 없음 사유 | varchar(300) | 불가 |  |  |  | '' |  | 해당 없음 사유 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_document_resource_state_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_resource_state_ibfk_2 | value_state | bda_field_value_state | code | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | document_id, role_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | document_id, role_code |
| value_state | 아니오 | BTREE | value_state |

## 035. 문서 입력 스냅샷 (bda_document_snapshot)

특정 문서 초안 개정의 입력 내용과 해시를 고정한 기록

- 업무 영역: 문서 작성
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `snapshot_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | snapshot_id | 문서 입력 스냅샷 ID | varchar(36) | 불가 | 1 | uq_snapshot_document_owner |  | 미지정 |  | 문서 입력 스냅샷 ID |
| 2 | document_id | 문서 ID | varchar(36) | 불가 |  | document_id, uq_snapshot_document_owner | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 3 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  | document_id |  | 미지정 |  | 초안 개정 번호 |
| 4 | payload_schema_version | 문서 입력 스키마 버전 | int(11) | 불가 |  |  |  | 미지정 |  | 문서 입력 스키마 버전 |
| 5 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 6 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 8 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_document_snapshot_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_snapshot_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | document_id | document_id, draft_revision |  |  |  |  |
| 기본 키 | PRIMARY | snapshot_id |  |  |  |  |
| 유일 키 | uq_snapshot_document_owner | document_id, snapshot_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| document_id | 예 | BTREE | document_id, draft_revision |
| PRIMARY | 예 | BTREE | snapshot_id |
| uq_snapshot_document_owner | 예 | BTREE | document_id, snapshot_id |

## 036. 문서 상태 (bda_document_status)

초안, 검토, 승인 및 대체 등의 문서 상태 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문서 상태 코드 | varchar(16) | 불가 | 1 |  |  | 미지정 |  | 문서 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 037. 문서 템플릿 (bda_document_template)

문서 유형별 원본 양식, 버전, 검사 상태 및 목차 개정

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `template_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | template_id | 문서 양식 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 문서 양식 ID |
| 2 | document_type | 문서 유형 코드 | varchar(40) | 불가 |  | document_type | bda_document_type.code | 미지정 |  | 문서 유형 코드 |
| 3 | form_no | 양식번호 | varchar(80) | 불가 |  | document_type |  | 미지정 |  | 양식번호 |
| 4 | effective_date | 양식 시행일 | date | 불가 |  | document_type |  | 미지정 |  | 양식 시행일 |
| 5 | template_revision | 양식 버전 번호 | int(11) | 불가 |  | document_type |  | 미지정 |  | 양식 버전 번호 |
| 6 | status | 양식 검토 상태 코드 | varchar(12) | 불가 |  |  | bda_template_status.code | 'DRAFT' |  | 양식 검토 상태 코드 |
| 7 | storage_object_id | 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 저장 객체 ID |
| 8 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 9 | file_name | 파일명 | varchar(200) | 불가 |  |  |  | 미지정 |  | 파일명 |
| 10 | section_count | 목차 수 | int(11) | 불가 |  |  |  | 미지정 |  | 목차 수 |
| 11 | inspection_json | 양식 검사 결과 JSON | text | 불가 |  |  |  | 미지정 |  | 양식 검사 결과 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 12 | inspection_status | 양식 안전성 검사 상태 | varchar(16) | 불가 |  |  |  | 'CLEARED' |  | 양식 안전성 검사 상태 |
| 13 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 14 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 15 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 16 | approved_by | 승인자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 승인자 ID |
| 17 | approved_at | 승인 일시 | timestamp | 허용 |  |  |  | NULL |  | 승인 일시 |
| 18 | valid_from | 유효 시작일 | date | 허용 |  |  |  | NULL |  | 유효 시작일 |
| 19 | valid_to | 유효 종료일 | date | 허용 |  |  |  | NULL |  | 유효 종료일 |
| 20 | outline_revision | 목차 구조 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 목차 구조 개정 번호 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_document_template_ibfk_1 | document_type | bda_document_type | code | RESTRICT | RESTRICT |
| 외래 키 | bda_document_template_ibfk_2 | status | bda_template_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_document_template_ibfk_3 | storage_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_template_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_document_template_ibfk_5 | approved_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | document_type | document_type, form_no, effective_date, template_revision |  |  |  |  |
| 기본 키 | PRIMARY | template_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| approved_by | 아니오 | BTREE | approved_by |
| created_by | 아니오 | BTREE | created_by |
| document_type | 예 | BTREE | document_type, form_no, effective_date, template_revision |
| PRIMARY | 예 | BTREE | template_id |
| status | 아니오 | BTREE | status |
| storage_object_id | 아니오 | BTREE | storage_object_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `template_revision` > 0 |

## 038. 문서 유형 (bda_document_type)

MVP, MVR, BAP 및 BAR에 대응하는 문서 유형 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문서 유형 코드 | varchar(40) | 불가 | 1 |  |  | 미지정 |  | 문서 유형 코드 |
| 2 | legacy_code | 기존 문서 약어 | varchar(8) | 불가 |  | legacy_code |  | 미지정 |  | 기존 문서 약어 |
| 3 | display_name_ko | 국문 표시명 | varchar(100) | 불가 |  |  |  | 미지정 |  | 국문 표시명 |
| 4 | display_name_en | 영문 표시명 | varchar(150) | 불가 |  |  |  | 미지정 |  | 영문 표시명 |
| 5 | enabled | 사용 가능 여부 | tinyint(1) | 불가 |  |  |  | 미지정 |  | 사용 가능 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 6 | description | 설명 | varchar(500) | 불가 |  |  |  | 미지정 |  | 설명 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | legacy_code | legacy_code |  |  |  |  |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| legacy_code | 예 | BTREE | legacy_code |
| PRIMARY | 예 | BTREE | code |

## 039. 공통 입력 항목 정의 (bda_field_definition)

입력 항목의 논리 키, 명칭, 유형, 값 출처 및 입력 정책

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `field_key`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | field_key | 입력 항목 키 | varchar(100) | 불가 | 1 |  |  | 미지정 |  | 입력 항목 키 |
| 2 | label | 표시 명칭 | varchar(150) | 불가 |  |  |  | 미지정 |  | 표시 명칭 |
| 3 | value_type | 논리 값 자료형 | varchar(16) | 불가 |  |  |  | 미지정 |  | 논리 값 자료형 |
| 4 | authority_type | 값 원천 유형 | varchar(24) | 불가 |  |  |  | 미지정 |  | 값 원천 유형 |
| 5 | authority_path | 값 원천 속성 경로 | varchar(100) | 불가 |  |  |  | 미지정 |  | 값 원천 속성 경로 |
| 6 | dimension_code | 단위 차원 코드 | varchar(20) | 불가 |  |  |  | '' |  | 단위 차원 코드 |
| 7 | na_allowed | 해당 없음 입력 허용 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 해당 없음 입력 허용 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 8 | required_value | 필수 값 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 필수 값 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 9 | editable | 직접 입력 가능 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 직접 입력 가능 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 10 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | field_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | field_key |

## 040. 입력 항목 의존 관계 (bda_field_dependency)

원천 항목과 파생 항목의 계산 및 활성화 의존 관계

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `dependency_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | dependency_id | 항목 의존 관계 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 항목 의존 관계 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | source_field_key | 원천 입력 항목 키 | varchar(100) | 불가 |  | template_id | bda_field_definition.field_key | 미지정 |  | 원천 입력 항목 키 |
| 4 | derived_field_key | 파생 입력 항목 키 | varchar(100) | 불가 |  | template_id | bda_field_definition.field_key | 미지정 |  | 파생 입력 항목 키 |
| 5 | dependency_type | 의존 관계 유형 | varchar(20) | 불가 |  |  |  | 'DISPLAY' |  | 의존 관계 유형 |
| 6 | formula_version | 계산 규칙 버전 | varchar(80) | 불가 |  |  |  | '' |  | 계산 규칙 버전 |
| 7 | activation_condition | 활성화 조건 | varchar(40) | 불가 |  |  |  | 'ALWAYS' |  | 활성화 조건 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_field_dependency_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_field_dependency_ibfk_2 | source_field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_field_dependency_ibfk_3 | derived_field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | dependency_id |  |  |  |  |
| 유일 키 | template_id | template_id, source_field_key, derived_field_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| derived_field_key | 아니오 | BTREE | derived_field_key |
| PRIMARY | 예 | BTREE | dependency_id |
| source_field_key | 아니오 | BTREE | source_field_key |
| template_id | 예 | BTREE | template_id, source_field_key, derived_field_key |

## 041. 입력 값 상태 (bda_field_value_state)

미입력, 해당 없음 및 값 있음 구분 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 입력 값 상태 코드 | varchar(20) | 불가 | 1 |  |  | 미지정 |  | 입력 값 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 042. 문서 매핑 조사 묶음 (bda_mapping_batch)

매핑 조사 프로필의 범위, 문제 및 적용 상태

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `batch_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V11__mapping_source_evidence.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | batch_id | 매핑 조사 묶음 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 매핑 조사 묶음 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | profile_code | 처리 프로필 코드 | varchar(80) | 불가 |  | template_id |  | 미지정 |  | 처리 프로필 코드 |
| 4 | manifest_sha256 | 명세 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 명세 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 5 | status | 처리 상태 | varchar(20) | 불가 |  |  |  | 'PROPOSED' |  | 처리 상태 |
| 6 | issues_json | 검사 문제 목록 JSON | text | 불가 |  |  |  | 미지정 |  | 검사 문제 목록 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 7 | coverage_json | 매핑 범위 현황 JSON | text | 불가 |  |  |  | 미지정 |  | 매핑 범위 현황 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 8 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 9 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_mapping_batch_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_batch_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | batch_id |  |  |  |  |
| 유일 키 | template_id | template_id, profile_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| ix_bda_mapping_batch_template | 아니오 | BTREE | template_id |
| PRIMARY | 예 | BTREE | batch_id |
| template_id | 예 | BTREE | template_id, profile_code |

## 043. 문서 매핑 원천 근거 (bda_mapping_evidence)

출력 연결 후보와 첨부 원천 위치 및 관찰 내용

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `evidence_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V11__mapping_source_evidence.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | evidence_id | 원천 근거 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 원천 근거 ID |
| 2 | batch_id | 묶음 ID | varchar(36) | 불가 |  | batch_id | bda_mapping_batch.batch_id | 미지정 |  | 묶음 ID |
| 3 | binding_id | 출력 위치 연결 ID | varchar(36) | 불가 |  | batch_id | bda_template_binding.binding_id | 미지정 |  | 출력 위치 연결 ID |
| 4 | source_id | 원천 ID | varchar(36) | 불가 |  | batch_id | bda_mapping_source.source_id | 미지정 |  | 원천 ID |
| 5 | source_locator | 원천 위치 | varchar(500) | 불가 |  | batch_id |  | 미지정 |  | 원천 위치 |
| 6 | observed_json | 원천 관찰 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 원천 관찰 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 7 | review_state | 검토 상태 | varchar(24) | 불가 |  |  |  | 'REVIEW_REQUIRED' |  | 검토 상태 |
| 8 | note | 검토 메모 | varchar(1000) | 불가 |  |  |  | '' |  | 검토 메모 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | batch_id | batch_id, binding_id, source_id, source_locator |  |  |  |  |
| 외래 키 | bda_mapping_evidence_ibfk_1 | batch_id | bda_mapping_batch | batch_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_evidence_ibfk_2 | binding_id | bda_template_binding | binding_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_evidence_ibfk_3 | source_id | bda_mapping_source | source_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | evidence_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| batch_id | 예 | BTREE | batch_id, binding_id, source_id, source_locator |
| ix_bda_mapping_evidence_binding | 아니오 | BTREE | binding_id |
| PRIMARY | 예 | BTREE | evidence_id |
| source_id | 아니오 | BTREE | source_id |

## 044. 문서 매핑 스냅샷 (bda_mapping_snapshot)

양식 목차 개정 및 매핑 정의 해시를 고정한 기록

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `mapping_snapshot_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | mapping_snapshot_id | 매핑 스냅샷 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 매핑 스냅샷 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | outline_revision | 목차 구조 개정 번호 | bigint(20) | 불가 |  | template_id |  | 미지정 |  | 목차 구조 개정 번호 |
| 4 | definition_hash | 정의 해시 | varchar(64) | 불가 |  | template_id |  | 미지정 |  | 정의 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 5 | storage_object_id | 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 저장 객체 ID |
| 6 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 7 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_mapping_snapshot_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_snapshot_ibfk_2 | storage_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_snapshot_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | mapping_snapshot_id |  |  |  |  |
| 유일 키 | template_id | template_id, outline_revision, definition_hash |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | mapping_snapshot_id |
| storage_object_id | 아니오 | BTREE | storage_object_id |
| template_id | 예 | BTREE | template_id, outline_revision, definition_hash |

## 045. 문서 매핑 참고 원천 (bda_mapping_source)

매핑 설계에 사용한 참고 파일과 해시 및 메타데이터

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `source_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V11__mapping_source_evidence.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | source_id | 원천 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 원천 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | source_key | 원천 식별 키 | varchar(80) | 불가 |  |  |  | 미지정 |  | 원천 식별 키 |
| 4 | source_role | 원천 자료 역할 | varchar(40) | 불가 |  |  |  | 미지정 |  | 원천 자료 역할 |
| 5 | file_name | 파일명 | varchar(250) | 불가 |  |  |  | 미지정 |  | 파일명 |
| 6 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  | template_id |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | storage_object_id | 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 저장 객체 ID |
| 8 | metadata_json | 메타데이터 JSON | text | 불가 |  |  |  | 미지정 |  | 메타데이터 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 9 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 10 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_mapping_source_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_source_ibfk_2 | storage_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mapping_source_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | source_id |  |  |  |  |
| 유일 키 | template_id | template_id, sha256 |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | source_id |
| storage_object_id | 아니오 | BTREE | storage_object_id |
| template_id | 예 | BTREE | template_id, sha256 |

## 046. 밸리데이션 보고서 작성 준비 (bda_mvr_draft)

MV별 보고서 작성 준비의 현재 입력과 개정. 공식 승인 문서가 아님

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `draft_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V23__mv_workspace_and_report_preparation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 보고서 작성 준비 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  | study_id | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | analysis_kind | 분석 업무 유형 코드 | varchar(24) | 불가 |  |  | bda_study.analysis_kind | 'METHOD_VALIDATION' |  | 분석 업무 유형 코드 |
| 4 | purpose | 사용 목적 | varchar(24) | 불가 |  |  |  | 'PREPARATION_ONLY' |  | PREPARATION_ONLY 고정. 공식 승인 또는 발행 문서가 아님 |
| 5 | report_no | 보고서 번호 | varchar(100) | 불가 |  | report_no |  | 미지정 |  | 보고서 번호 |
| 6 | report_revision | 보고서 버전 표시 | varchar(40) | 불가 |  | report_no |  | 미지정 |  | 보고서 버전 표시 |
| 7 | report_kind | 보고서 구분 코드 | varchar(12) | 불가 |  |  | bda_mvr_report_kind.code | 'UNSET' |  | 보고서 구분 코드 |
| 8 | template_id | 문서 양식 ID | varchar(36) | 허용 |  |  | bda_document_template.template_id | NULL |  | 문서 양식 ID |
| 9 | template_sha256 | 양식 SHA-256 | varchar(64) | 허용 |  |  |  | NULL |  | 양식 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | fields_json | 보고서 입력 항목 JSON | text | 불가 |  |  |  | 미지정 |  | 보고서 입력 항목 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 11 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 12 | checkpoint_revision | 작성 보존 기록 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 작성 보존 기록 개정 번호 |
| 13 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 14 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 15 | edited_by | 최종 편집자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 최종 편집자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 16 | edited_at | 최종 편집 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 최종 편집 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_mvr_draft_ibfk_1 | report_kind | bda_mvr_report_kind | code | RESTRICT | RESTRICT |
| 외래 키 | bda_mvr_draft_ibfk_2 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mvr_draft_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mvr_draft_ibfk_4 | edited_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mvr_draft_ibfk_5 | study_id, analysis_kind | bda_study | study_id, analysis_kind | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | draft_id |  |  |  |  |
| 유일 키 | report_no | report_no, report_revision |  |  |  |  |
| 유일 키 | study_id | study_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| edited_by | 아니오 | BTREE | edited_by |
| PRIMARY | 예 | BTREE | draft_id |
| report_kind | 아니오 | BTREE | report_kind |
| report_no | 예 | BTREE | report_no, report_revision |
| study_id | 예 | BTREE | study_id |
| study_id_2 | 아니오 | BTREE | study_id, analysis_kind |
| template_id | 아니오 | BTREE | template_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `analysis_kind` = 'METHOD_VALIDATION' |
| CONSTRAINT_2 | `purpose` = 'PREPARATION_ONLY' |
| CONSTRAINT_3 | `row_revision` > 0 |
| CONSTRAINT_4 | `checkpoint_revision` > 0 |

## 047. 밸리데이션 보고서 작성 보존 기록 (bda_mvr_draft_checkpoint)

보고서 작성 준비 개정별 불변 입력 기록

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `checkpoint_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V23__mv_workspace_and_report_preparation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | checkpoint_id | 작성 보존 기록 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 작성 보존 기록 ID |
| 2 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  | draft_id, draft_id_2 | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 3 | checkpoint_revision | 작성 보존 기록 개정 번호 | bigint(20) | 불가 |  | draft_id |  | 미지정 |  | 작성 보존 기록 개정 번호 |
| 4 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  | draft_id_2 |  | 미지정 |  | 초안 개정 번호 |
| 5 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 6 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 8 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 9 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_mvr_draft_checkpoint_ibfk_1 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mvr_draft_checkpoint_ibfk_2 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_mvr_draft_checkpoint_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | draft_id | draft_id, checkpoint_revision |  |  |  |  |
| 유일 키 | draft_id_2 | draft_id, draft_revision |  |  |  |  |
| 기본 키 | PRIMARY | checkpoint_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| draft_id | 예 | BTREE | draft_id, checkpoint_revision |
| draft_id_2 | 예 | BTREE | draft_id, draft_revision |
| PRIMARY | 예 | BTREE | checkpoint_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| mvr_checkpoint_delete_guard | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='MVR_CHECKPOINT_IMMUTABLE' |
| mvr_checkpoint_update_guard | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='MVR_CHECKPOINT_IMMUTABLE' |

## 048. 밸리데이션 보고서 구분 (bda_mvr_report_kind)

미지정, 중간 및 최종 보고서 구분 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V23__mv_workspace_and_report_preparation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 밸리데이션 보고서 구분 코드 | varchar(12) | 불가 | 1 |  |  | 미지정 |  | 밸리데이션 보고서 구분 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 049. 기관 (bda_organization)

기관 유형, 코드, 국영문 명칭 및 연락처

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `organization_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | organization_id | 기관 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 기관 ID |
| 2 | organization_code | 기관 코드 | varchar(40) | 불가 |  | organization_code |  | 미지정 |  | 유형과 3자리 숫자 코드의 조합. 예: S001 |
| 3 | name_ko | 기관 국문명 | varchar(150) | 불가 |  |  |  | 미지정 |  | 기관 국문명 |
| 4 | name_en | 기관 영문명 | varchar(200) | 불가 |  |  |  | 미지정 |  | 기관 영문명 |
| 5 | address | 국문 주소 | varchar(500) | 불가 |  |  |  | '' |  | 국문 주소 |
| 6 | phone | 전화번호 | varchar(80) | 불가 |  |  |  | '' |  | 전화번호 |
| 7 | website | 웹사이트 주소 | varchar(250) | 불가 |  |  |  | '' |  | 웹사이트 주소 |
| 8 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 9 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 10 | organization_type | 기관 유형 | varchar(1) | 허용 |  | uq_bda_organization_type_number |  | NULL |  | S: 의뢰사, B: 분석기관. 기관 숫자 코드와 조합 |
| 11 | organization_number | 기관 숫자 코드 | varchar(3) | 허용 |  | uq_bda_organization_type_number |  | NULL |  | 기관 유형 안에서 사용하는 3자리 숫자 코드. 예: 001 |
| 12 | address_en | 영문 주소 | varchar(500) | 불가 |  |  |  | '' |  | 영문 주소 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | organization_code | organization_code |  |  |  |  |
| 기본 키 | PRIMARY | organization_id |  |  |  |  |
| 유일 키 | uq_bda_organization_type_number | organization_type, organization_number |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| organization_code | 예 | BTREE | organization_code |
| PRIMARY | 예 | BTREE | organization_id |
| uq_bda_organization_type_number | 예 | BTREE | organization_type, organization_number |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| ck_bda_organization_typed_code | `organization_type` is null and `organization_number` is null or `organization_type` is not null and `organization_number` is not null and case `organization_type` when 'S' then 1 when 'B' then 1 else 0 end = 1 and char_length(`organization_number`) = 3 and substr(`organization_number`,1,1) between '0' and '9' and substr(`organization_number`,2,1) between '0' and '9' and substr(`organization_number`,3,1) between '0' and '9' and `organization_code` = concat(`organization_type`,`organization_number`) |

## 050. 계획서 정보 가져오기 적용 이력 (bda_plan_import_batch)

선택한 계획서 원천을 보고서 준비에 적용한 불변 묶음

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `batch_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | batch_id | 계획서 정보 적용 묶음 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 계획서 정보 적용 묶음 ID |
| 2 | preview_id | 가져오기 미리보기 ID | varchar(36) | 불가 |  | preview_id | bda_plan_import_preview.preview_id | 미지정 |  | 가져오기 미리보기 ID |
| 3 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  | draft_id | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 4 | source_id | 원천 ID | varchar(36) | 불가 |  |  | bda_plan_source.source_id | 미지정 |  | 원천 ID |
| 5 | mapping_id | 보고서 매핑 개정 ID | varchar(36) | 불가 |  |  | bda_report_map_revision.mapping_id | 미지정 |  | 보고서 매핑 개정 ID |
| 6 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  | draft_id |  | 미지정 |  | 초안 개정 번호 |
| 7 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 8 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 9 | imported_by | 가져오기 처리자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 가져오기 처리자 ID |
| 10 | imported_at | 가져온 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 가져온 일시 |
| 11 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_plan_import_batch_ibfk_1 | preview_id | bda_plan_import_preview | preview_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_batch_ibfk_2 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_batch_ibfk_3 | source_id | bda_plan_source | source_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_batch_ibfk_4 | mapping_id | bda_report_map_revision | mapping_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_batch_ibfk_5 | imported_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_batch_ibfk_6 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 유일 키 | draft_id | draft_id, draft_revision |  |  |  |  |
| 유일 키 | preview_id | preview_id |  |  |  |  |
| 기본 키 | PRIMARY | batch_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| draft_id | 예 | BTREE | draft_id, draft_revision |
| imported_by | 아니오 | BTREE | imported_by |
| ix_import_batch_draft | 아니오 | BTREE | draft_id, draft_revision |
| mapping_id | 아니오 | BTREE | mapping_id |
| preview_id | 예 | BTREE | preview_id |
| PRIMARY | 예 | BTREE | batch_id |
| source_id | 아니오 | BTREE | source_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| plan_evidence_4_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |
| plan_evidence_4_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |

## 051. 계획서 정보 가져오기 미리보기 (bda_plan_import_preview)

보고서 개정과 원천에 고정한 항목 차이 및 만료 시각

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `preview_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | preview_id | 가져오기 미리보기 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 가져오기 미리보기 ID |
| 2 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  |  | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 3 | source_id | 원천 ID | varchar(36) | 불가 |  |  | bda_plan_source.source_id | 미지정 |  | 원천 ID |
| 4 | mapping_id | 보고서 매핑 개정 ID | varchar(36) | 불가 |  |  | bda_report_map_revision.mapping_id | 미지정 |  | 보고서 매핑 개정 ID |
| 5 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 초안 개정 번호 |
| 6 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 7 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 9 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 10 | expires_at | 만료 일시 | timestamp | 불가 |  |  |  | 미지정 |  | 만료 일시 |
| 11 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_plan_import_preview_ibfk_1 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_preview_ibfk_2 | source_id | bda_plan_source | source_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_preview_ibfk_3 | mapping_id | bda_report_map_revision | mapping_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_preview_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_import_preview_ibfk_5 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | preview_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| draft_id | 아니오 | BTREE | draft_id |
| mapping_id | 아니오 | BTREE | mapping_id |
| PRIMARY | 예 | BTREE | preview_id |
| source_id | 아니오 | BTREE | source_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| plan_evidence_3_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |
| plan_evidence_3_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |

## 052. 계획서 확인 원천 (bda_plan_source)

확인된 계획서 입력 범위, 스냅샷 및 매핑 해시의 불변 증적

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `source_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | source_id | 원천 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 원천 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | document_id | 문서 ID | varchar(36) | 불가 |  |  | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 4 | snapshot_id | 문서 입력 스냅샷 ID | varchar(36) | 불가 |  | snapshot_id | bda_document_snapshot.snapshot_id | 미지정 |  | 문서 입력 스냅샷 ID |
| 5 | source_kind | 원천 종류 | varchar(32) | 불가 |  |  |  | 'P1_DATA_CONFIRMED' |  | 원천 종류 |
| 6 | purpose | 사용 목적 | varchar(16) | 불가 |  |  |  | 'TEST_ONLY' |  | 사용 목적 |
| 7 | policy_revision | 정책 개정 번호 | varchar(40) | 불가 |  |  |  | 미지정 |  | 정책 개정 번호 |
| 8 | snapshot_sha256 | 입력 스냅샷 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 입력 스냅샷 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 9 | mapping_sha256 | 매핑 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 매핑 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 11 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  | snapshot_id |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 12 | confirmed_by | 확인자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 확인자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 13 | confirmed_at | 확인 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 확인 일시 |
| 14 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_plan_source_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_source_ibfk_2 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_source_ibfk_3 | snapshot_id | bda_document_snapshot | snapshot_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_source_ibfk_4 | confirmed_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_source_ibfk_5 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | source_id |  |  |  |  |
| 유일 키 | snapshot_id | snapshot_id, sha256 |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| confirmed_by | 아니오 | BTREE | confirmed_by |
| document_id | 아니오 | BTREE | document_id |
| ix_plan_source_study | 아니오 | BTREE | study_id, confirmed_at |
| PRIMARY | 예 | BTREE | source_id |
| snapshot_id | 예 | BTREE | snapshot_id, sha256 |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `source_kind` = 'P1_DATA_CONFIRMED' |
| CONSTRAINT_2 | `purpose` = 'TEST_ONLY' |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| plan_evidence_0_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |
| plan_evidence_0_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |

## 053. 계획서 원천 상태 사건 (bda_plan_source_event)

계획서 원천 무효화 등 원천 상태 사건

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `event_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | event_id | 사건 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 사건 ID |
| 2 | source_id | 원천 ID | varchar(36) | 불가 |  | source_id | bda_plan_source.source_id | 미지정 |  | 원천 ID |
| 3 | action | 행위 | varchar(16) | 불가 |  |  |  | 'INVALIDATE' |  | 행위 |
| 4 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 5 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 6 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_plan_source_event_ibfk_1 | source_id | bda_plan_source | source_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_source_event_ibfk_2 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_plan_source_event_ibfk_3 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | event_id |  |  |  |  |
| 유일 키 | source_id | source_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | event_id |
| source_id | 예 | BTREE | source_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `action` = 'INVALIDATE' |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| plan_evidence_1_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |
| plan_evidence_1_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |

## 054. 상위 과제 (bda_project)

MV 작업공간을 묶는 상위 과제 번호와 명칭

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `project_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V23__mv_workspace_and_report_preparation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | project_id | 상위 과제 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 상위 과제 ID |
| 2 | project_no | 상위 과제번호 | varchar(80) | 불가 |  | project_no |  | 미지정 |  | 상위 과제번호 |
| 3 | title | 상위 과제명 | varchar(250) | 불가 |  |  |  | 미지정 |  | 상위 과제명 |
| 4 | status | 상위 과제 상태 코드 | varchar(16) | 불가 |  |  | bda_study_status.code | 'DRAFT' |  | 상위 과제 상태 코드 |
| 5 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 6 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 7 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_project_ibfk_1 | status | bda_study_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_project_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | project_id |  |  |  |  |
| 유일 키 | project_no | project_no |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | project_id |
| project_no | 예 | BTREE | project_no |
| status | 아니오 | BTREE | status |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `row_revision` >= 0 |

## 055. 보고서 결과자료 시험용 확인 (bda_report_dataset_verification)

오류 없는 데이터셋의 시스템 관리자 원본 대조 확인 증적

- 업무 영역: 보고서 결과자료
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `verification_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | verification_id | 결과자료 확인 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 결과자료 확인 ID |
| 2 | dataset_id | 결과자료 데이터셋 ID | varchar(36) | 불가 |  | dataset_id | bda_report_result_dataset.dataset_id | 미지정 |  | 결과자료 데이터셋 ID |
| 3 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 4 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 5 | verified_by | 검증 확인자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 검증 확인자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 6 | verified_at | 검증 확인 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 검증 확인 일시 |
| 7 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_dataset_verification_ibfk_1 | dataset_id | bda_report_result_dataset | dataset_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_dataset_verification_ibfk_2 | verified_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_dataset_verification_ibfk_3 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 유일 키 | dataset_id | dataset_id |  |  |  |  |
| 기본 키 | PRIMARY | verification_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| dataset_id | 예 | BTREE | dataset_id |
| PRIMARY | 예 | BTREE | verification_id |
| verified_by | 아니오 | BTREE | verified_by |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_4_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_4_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 056. 보고서 입력 항목 정의 (bda_report_field)

보고서 항목의 유형, 값 출처 및 실제값 연결 정의

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `field_key`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | field_key | 입력 항목 키 | varchar(100) | 불가 | 1 |  |  | 미지정 |  | 입력 항목 키 |
| 2 | label | 표시 명칭 | varchar(150) | 불가 |  |  |  | 미지정 |  | 표시 명칭 |
| 3 | value_type | 논리 값 자료형 | varchar(16) | 불가 |  |  | bda_report_value_type.code | 미지정 |  | 논리 값 자료형 |
| 4 | source_mode | 보고서 값 출처 코드 | varchar(16) | 불가 |  |  | bda_report_source_mode.code | 미지정 |  | 보고서 값 출처 코드 |
| 5 | actual_field_key | 실제값 입력 항목 키 | varchar(100) | 허용 |  |  |  | NULL |  | 실제값 입력 항목 키 |
| 6 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 미지정 |  | 표시 순서 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_field_ibfk_1 | value_type | bda_report_value_type | code | RESTRICT | RESTRICT |
| 외래 키 | bda_report_field_ibfk_2 | source_mode | bda_report_source_mode | code | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | field_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | field_key |
| source_mode | 아니오 | BTREE | source_mode |
| value_type | 아니오 | BTREE | value_type |

## 057. 보고서 매핑 계층 (bda_report_mapping_layer)

계획서에서 보고서, 결과자료에서 보고서, 보고서에서 Word 구분

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 보고서 매핑 계층 코드 | varchar(24) | 불가 | 1 |  |  | 미지정 |  | 보고서 매핑 계층 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 058. 보고서 매핑 개정 (bda_report_map_revision)

3개 계층별 양식 및 매핑 내용을 독립 개정으로 보존

- 업무 영역: 보고서 준비 및 승계
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `mapping_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | mapping_id | 보고서 매핑 개정 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 보고서 매핑 개정 ID |
| 2 | layer | 보고서 매핑 계층 코드 | varchar(24) | 불가 |  | layer | bda_report_mapping_layer.code | 미지정 |  | 보고서 매핑 계층 코드 |
| 3 | scope_key | 적용 범위 키 | varchar(80) | 불가 |  | layer |  | 미지정 |  | 적용 범위 키 |
| 4 | source_template_id | 원천 문서 양식 ID | varchar(36) | 허용 |  |  | bda_document_template.template_id | NULL |  | 원천 문서 양식 ID |
| 5 | target_template_id | 대상 문서 양식 ID | varchar(36) | 불가 |  |  | bda_document_template.template_id | 미지정 |  | 대상 문서 양식 ID |
| 6 | revision_no | 개정 번호 | bigint(20) | 불가 |  | layer |  | 미지정 |  | 개정 번호 |
| 7 | purpose | 사용 목적 | varchar(16) | 불가 |  |  |  | 'TEST_ONLY' |  | 사용 목적 |
| 8 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 9 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 11 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 12 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_map_revision_ibfk_1 | layer | bda_report_mapping_layer | code | RESTRICT | RESTRICT |
| 외래 키 | bda_report_map_revision_ibfk_2 | source_template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_map_revision_ibfk_3 | target_template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_map_revision_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_map_revision_ibfk_5 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 유일 키 | layer | layer, scope_key, revision_no |  |  |  |  |
| 기본 키 | PRIMARY | mapping_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| layer | 예 | BTREE | layer, scope_key, revision_no |
| PRIMARY | 예 | BTREE | mapping_id |
| source_template_id | 아니오 | BTREE | source_template_id |
| target_template_id | 아니오 | BTREE | target_template_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `revision_no` > 0 |
| CONSTRAINT_2 | `purpose` = 'TEST_ONLY' |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| plan_evidence_2_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |
| plan_evidence_2_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='PLAN_EVIDENCE_IMMUTABLE' |

## 059. 보고서 결과자료 적용 이력 (bda_report_result_apply)

확인된 데이터셋을 보고서 개정에 연결한 요청 및 출처 증적

- 업무 영역: 보고서 결과자료
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `apply_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | apply_id | 결과자료 적용 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 결과자료 적용 ID |
| 2 | request_key | 적용 요청 멱등 키 | varchar(36) | 불가 |  | request_key |  | 미지정 |  | 동일 요청의 중복 반영을 방지하는 UUID. 내용 fingerprint도 서버에서 비교 |
| 3 | dataset_id | 결과자료 데이터셋 ID | varchar(36) | 불가 |  |  | bda_report_result_dataset.dataset_id | 미지정 |  | 결과자료 데이터셋 ID |
| 4 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  | draft_id | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 5 | target_field | 연결 대상 보고서 항목 키 | varchar(100) | 불가 |  |  | bda_report_field.field_key | 미지정 |  | 연결 대상 보고서 항목 키 |
| 6 | mapping_id | 보고서 매핑 개정 ID | varchar(36) | 불가 |  |  | bda_report_map_revision.mapping_id | 미지정 |  | 보고서 매핑 개정 ID |
| 7 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  | draft_id |  | 미지정 |  | 초안 개정 번호 |
| 8 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 9 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 11 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 12 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_result_apply_ibfk_1 | dataset_id | bda_report_result_dataset | dataset_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_apply_ibfk_2 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_apply_ibfk_3 | target_field | bda_report_field | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_apply_ibfk_4 | mapping_id | bda_report_map_revision | mapping_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_apply_ibfk_5 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_apply_ibfk_6 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 유일 키 | draft_id | draft_id, draft_revision |  |  |  |  |
| 기본 키 | PRIMARY | apply_id |  |  |  |  |
| 유일 키 | request_key | request_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| dataset_id | 아니오 | BTREE | dataset_id |
| draft_id | 예 | BTREE | draft_id, draft_revision |
| mapping_id | 아니오 | BTREE | mapping_id |
| PRIMARY | 예 | BTREE | apply_id |
| request_key | 예 | BTREE | request_key |
| target_field | 아니오 | BTREE | target_field |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_5_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_5_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 060. 보고서 결과자료 검사 기록 (bda_report_result_dataset)

명시적 셀 및 열 프로필로 검사한 데이터셋과 오류 및 해시

- 업무 영역: 보고서 결과자료
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `dataset_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | dataset_id | 결과자료 데이터셋 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 결과자료 데이터셋 ID |
| 2 | source_id | 원천 ID | varchar(36) | 불가 |  | source_id | bda_report_result_source.source_id | 미지정 |  | 원천 ID |
| 3 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  |  | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 4 | profile_json | 결과 추출 프로필 JSON | text | 불가 |  |  |  | 미지정 |  | 결과 추출 프로필 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 5 | profile_sha256 | 결과 추출 프로필 SHA-256 | varchar(64) | 불가 |  | source_id |  | 미지정 |  | 결과 추출 프로필 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | content_object_id | 내용 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 내용 저장 객체 ID |
| 7 | content_sha256 | 내용 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | validation_state | 결과자료 검사 상태 코드 | varchar(24) | 불가 |  |  | bda_report_validation_state.code | 미지정 |  | 결과자료 검사 상태 코드 |
| 9 | issues_json | 검사 문제 목록 JSON | text | 불가 |  |  |  | 미지정 |  | 검사 문제 목록 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 10 | row_count | 결과 행 수 | int(11) | 불가 |  |  |  | 미지정 |  | 결과 행 수 |
| 11 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 13 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_result_dataset_ibfk_1 | source_id | bda_report_result_source | source_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_dataset_ibfk_2 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_dataset_ibfk_3 | content_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_dataset_ibfk_4 | validation_state | bda_report_validation_state | code | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_dataset_ibfk_5 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_dataset_ibfk_6 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | dataset_id |  |  |  |  |
| 유일 키 | source_id | source_id, profile_sha256 |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| content_object_id | 아니오 | BTREE | content_object_id |
| created_by | 아니오 | BTREE | created_by |
| draft_id | 아니오 | BTREE | draft_id |
| ix_report_dataset_source | 아니오 | BTREE | source_id, created_at |
| PRIMARY | 예 | BTREE | dataset_id |
| source_id | 예 | BTREE | source_id, profile_sha256 |
| validation_state | 아니오 | BTREE | validation_state |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `row_count` >= 0 |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_2_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_2_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 061. 보고서 결과자료 측정 행 (bda_report_result_observation)

배치, 시료, 검증 항목 및 반복별 원본 결과와 단위 개정

- 업무 영역: 보고서 결과자료
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `dataset_id, row_no`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | dataset_id | 결과자료 데이터셋 ID | varchar(36) | 불가 | 1 | dataset_id | bda_report_result_dataset.dataset_id | 미지정 |  | 결과자료 데이터셋 ID |
| 2 | row_no | 데이터셋 내 결과 행 순번 | int(11) | 불가 | 2 |  |  | 미지정 |  | 데이터셋 내 결과 행 순번 |
| 3 | observation_key | 결과 행 식별 해시 | varchar(64) | 불가 |  | dataset_id |  | 미지정 |  | 결과 행 식별 해시 |
| 4 | batch_id | 분석 배치 식별자 | varchar(100) | 불가 |  |  |  | 미지정 |  | 분석 배치 식별자 |
| 5 | sample_id | 시료 식별자 | varchar(100) | 불가 |  |  |  | 미지정 |  | 시료 식별자 |
| 6 | validation_item | 검증 항목 | varchar(100) | 불가 |  |  |  | 미지정 |  | 검증 항목 |
| 7 | qc_level | QC 수준 | varchar(60) | 불가 |  |  |  | 미지정 |  | QC 수준 |
| 8 | repeat_no | 반복 차수 | int(11) | 불가 |  |  |  | 미지정 |  | 반복 차수 |
| 9 | nominal_value | 명목 농도 원문 | varchar(100) | 불가 |  |  |  | 미지정 |  | 명목 농도 원문 문자열. 자동 환산 및 반올림하지 않음 |
| 10 | measured_value | 측정값 원문 | varchar(100) | 불가 |  |  |  | 미지정 |  | 수치 원문 문자열의 자릿수 보존. ND 및 BLQ를 0으로 치환하지 않음 |
| 11 | qualifier | 측정 결과 구분 코드 | varchar(12) | 불가 |  |  | bda_report_result_qualifier.code | 미지정 |  | VALUE, ND 또는 BLQ. 수치 값과 미입력 및 오류를 구분 |
| 12 | unit_code | 단위 코드 | varchar(20) | 불가 |  |  | bda_unit.unit_code | 미지정 |  | 단위 코드 |
| 13 | unit_revision_id | 단위 코드 개정 ID | varchar(36) | 불가 |  |  | bda_analysis_code_item_revision.item_revision_id | 미지정 |  | 검사 시점 과제 단위 코드의 고정 개정 |
| 14 | source_row | 원본 행 번호 | int(11) | 불가 |  |  |  | 미지정 |  | 원본 행 번호 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_result_observation_ibfk_1 | dataset_id | bda_report_result_dataset | dataset_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_observation_ibfk_2 | qualifier | bda_report_result_qualifier | code | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_observation_ibfk_3 | unit_code | bda_unit | unit_code | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_observation_ibfk_4 | unit_revision_id | bda_analysis_code_item_revision | item_revision_id | RESTRICT | RESTRICT |
| 유일 키 | dataset_id | dataset_id, observation_key |  |  |  |  |
| 기본 키 | PRIMARY | dataset_id, row_no |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| dataset_id | 예 | BTREE | dataset_id, observation_key |
| PRIMARY | 예 | BTREE | dataset_id, row_no |
| qualifier | 아니오 | BTREE | qualifier |
| unit_code | 아니오 | BTREE | unit_code |
| unit_revision_id | 아니오 | BTREE | unit_revision_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `repeat_no` > 0 |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_3_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_3_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 062. 보고서 측정 결과 구분 (bda_report_result_qualifier)

수치, ND 및 BLQ를 구분하는 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 보고서 측정 결과 구분 코드 | varchar(12) | 불가 | 1 |  |  | 미지정 |  | 보고서 측정 결과 구분 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 063. 보고서 결과자료 원본 (bda_report_result_source)

등록 원본 파일과 유형별 셀 목록 및 각각의 해시

- 업무 영역: 보고서 결과자료
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `source_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | source_id | 원천 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 원천 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  | draft_id | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 4 | storage_object_id | 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 저장 객체 ID |
| 5 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  | draft_id |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | file_name | 파일명 | varchar(200) | 불가 |  |  |  | 미지정 |  | 파일명 |
| 7 | file_kind | 원본 파일 형식 | varchar(12) | 불가 |  |  |  | 미지정 |  | 원본 파일 형식 |
| 8 | parser_version | 파일 파서 버전 | varchar(40) | 불가 |  |  |  | 미지정 |  | 파일 파서 버전 |
| 9 | inventory_object_id | 셀 목록 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 셀 목록 저장 객체 ID |
| 10 | inventory_sha256 | 셀 목록 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 셀 목록 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 11 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 13 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_result_source_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_ibfk_2 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_ibfk_3 | storage_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_ibfk_4 | inventory_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_ibfk_5 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_ibfk_6 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 유일 키 | draft_id | draft_id, sha256 |  |  |  |  |
| 기본 키 | PRIMARY | source_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| draft_id | 예 | BTREE | draft_id, sha256 |
| inventory_object_id | 아니오 | BTREE | inventory_object_id |
| ix_report_source_draft | 아니오 | BTREE | draft_id, created_at |
| PRIMARY | 예 | BTREE | source_id |
| storage_object_id | 아니오 | BTREE | storage_object_id |
| study_id | 아니오 | BTREE | study_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_0_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_0_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 064. 보고서 결과자료 원천 무효화 사건 (bda_report_result_source_event)

원본을 삭제하지 않고 신규 확인과 적용을 차단하는 사건

- 업무 영역: 보고서 결과자료
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `event_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | event_id | 사건 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 사건 ID |
| 2 | source_id | 원천 ID | varchar(36) | 불가 |  | source_id | bda_report_result_source.source_id | 미지정 |  | 무효화할 결과자료 원본 참조. 원본 자체와 과거 증적은 보존 |
| 3 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 4 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 5 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_result_source_event_ibfk_1 | source_id | bda_report_result_source | source_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_event_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_result_source_event_ibfk_3 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | event_id |  |  |  |  |
| 유일 키 | source_id | source_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | event_id |
| source_id | 예 | BTREE | source_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_1_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_1_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 065. 보고서 값 출처 구분 (bda_report_source_mode)

직접 입력, 계획서 승계 및 결과자료 출처 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 보고서 값 출처 구분 코드 | varchar(16) | 불가 | 1 |  |  | 미지정 |  | 보고서 값 출처 구분 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 066. 보고서 자료 검사 상태 (bda_report_validation_state)

자료 검사 통과 및 오류 구분 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 보고서 자료 검사 상태 코드 | varchar(24) | 불가 | 1 |  |  | 미지정 |  | 보고서 자료 검사 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 067. 보고서 값 자료형 (bda_report_value_type)

문자, 날짜 및 결과 행 목록 등의 논리 자료형 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V27__plan_sources_and_report_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 보고서 값 자료형 코드 | varchar(16) | 불가 | 1 |  |  | 미지정 |  | 보고서 값 자료형 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 068. 보고서 실제 Word 위치 검사 (bda_report_word_check)

원본 및 매핑 개정의 실제 SDT 태그와 표 구조 검사 증적

- 업무 영역: 보고서 Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `check_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | check_id | Word 위치 검사 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | Word 위치 검사 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | mapping_id | 보고서 매핑 개정 ID | varchar(36) | 불가 |  |  | bda_report_map_revision.mapping_id | 미지정 |  | 보고서 매핑 개정 ID |
| 4 | template_sha256 | 양식 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 양식 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 5 | mapping_sha256 | 매핑 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 매핑 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | validation_state | 결과자료 검사 상태 코드 | varchar(24) | 불가 |  |  | bda_report_validation_state.code | 미지정 |  | 결과자료 검사 상태 코드 |
| 7 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 8 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 9 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 10 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 11 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_word_check_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_check_ibfk_2 | mapping_id | bda_report_map_revision | mapping_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_check_ibfk_3 | validation_state | bda_report_validation_state | code | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_check_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_check_ibfk_5 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | check_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| mapping_id | 아니오 | BTREE | mapping_id |
| PRIMARY | 예 | BTREE | check_id |
| template_id | 아니오 | BTREE | template_id |
| validation_state | 아니오 | BTREE | validation_state |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_6_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_6_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 069. 보고서 시험용 Word 출력 (bda_report_word_output)

작성 보존 기록 및 검사에 고정한 부분 시험 출력과 출처 명세

- 업무 영역: 보고서 Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `output_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V29__report_results_and_word_checks.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | output_id | Word 출력 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | Word 출력 ID |
| 2 | draft_id | 보고서 작성 준비 ID | varchar(36) | 불가 |  | draft_id | bda_mvr_draft.draft_id | 미지정 |  | 보고서 작성 준비 ID |
| 3 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  | draft_id |  | 미지정 |  | 초안 개정 번호 |
| 4 | check_id | Word 위치 검사 ID | varchar(36) | 불가 |  | draft_id | bda_report_word_check.check_id | 미지정 |  | Word 위치 검사 ID |
| 5 | checkpoint_id | 작성 보존 기록 ID | varchar(36) | 불가 |  |  | bda_mvr_draft_checkpoint.checkpoint_id | 미지정 |  | 작성 보존 기록 ID |
| 6 | storage_object_id | 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 저장 객체 ID |
| 7 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | manifest_json | 출처 및 구성 명세 JSON | text | 불가 |  |  |  | 미지정 |  | TEST_ONLY 목적, 원천 및 매핑 해시, renderVerified=false 등의 출력 명세 |
| 9 | manifest_sha256 | 명세 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 명세 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 11 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 12 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_report_word_output_ibfk_1 | draft_id | bda_mvr_draft | draft_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_output_ibfk_2 | check_id | bda_report_word_check | check_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_output_ibfk_3 | checkpoint_id | bda_mvr_draft_checkpoint | checkpoint_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_output_ibfk_4 | storage_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_output_ibfk_5 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_report_word_output_ibfk_6 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 유일 키 | draft_id | draft_id, draft_revision, check_id |  |  |  |  |
| 기본 키 | PRIMARY | output_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| checkpoint_id | 아니오 | BTREE | checkpoint_id |
| check_id | 아니오 | BTREE | check_id |
| created_by | 아니오 | BTREE | created_by |
| draft_id | 예 | BTREE | draft_id, draft_revision, check_id |
| ix_report_output_draft | 아니오 | BTREE | draft_id, draft_revision |
| PRIMARY | 예 | BTREE | output_id |
| storage_object_id | 아니오 | BTREE | storage_object_id |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| report_result_7_delete | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |
| report_result_7_update | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='REPORT_RESULT_IMMUTABLE' |

## 070. 문서 확인 요청 처리 사건 (bda_resolution_event)

확인 요청 개정별 처리 행위와 의견 및 감사 연결

- 업무 영역: 확인 요청
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `event_id`
- 보호 정책: 불변 기록: 수정 및 삭제 차단
- 최초 생성 근거: `V25__document_resolution_requests.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | event_id | 사건 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 사건 ID |
| 2 | request_id | 요청 ID | varchar(36) | 불가 |  | request_id | bda_resolution_request.request_id | 미지정 |  | 요청 ID |
| 3 | request_revision | 확인 요청 개정 번호 | bigint(20) | 불가 |  | request_id |  | 미지정 |  | 확인 요청 개정 번호 |
| 4 | action | 행위 | varchar(24) | 불가 |  |  |  | 미지정 |  | 행위 |
| 5 | comment_text | 요청 처리 의견 | varchar(2000) | 불가 |  |  |  | 미지정 |  | 요청 처리 의견 |
| 6 | actor_id | 행위자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 행위자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 7 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 8 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resolution_event_ibfk_1 | request_id | bda_resolution_request | request_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_event_ibfk_2 | actor_id | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_event_ibfk_3 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | event_id |  |  |  |  |
| 유일 키 | request_id | request_id, request_revision |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| actor_id | 아니오 | BTREE | actor_id |
| change_id | 아니오 | BTREE | change_id |
| PRIMARY | 예 | BTREE | event_id |
| request_id | 예 | BTREE | request_id, request_revision |

### 트리거

| 트리거명 | 시점 | 작업 | 정의 |
| --- | --- | --- | --- |
| resolution_event_delete_guard | BEFORE | DELETE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='RESOLUTION_EVENT_IMMUTABLE' |
| resolution_event_update_guard | BEFORE | UPDATE | SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='RESOLUTION_EVENT_IMMUTABLE' |

## 071. 문서 확인 요청 알림 (bda_resolution_notification)

처리 사건별 수신자와 읽은 시각

- 업무 영역: 확인 요청
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `notification_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V25__document_resolution_requests.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | notification_id | 알림 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 알림 ID |
| 2 | request_id | 요청 ID | varchar(36) | 불가 |  |  | bda_resolution_request.request_id | 미지정 |  | 요청 ID |
| 3 | event_id | 사건 ID | varchar(36) | 불가 |  | event_id | bda_resolution_event.event_id | 미지정 |  | 사건 ID |
| 4 | recipient_id | 알림 수신자 ID | varchar(50) | 불가 |  | event_id | users.user_id | 미지정 |  | 알림 수신자 ID |
| 5 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 6 | seen_at | 알림 읽은 일시 | timestamp | 허용 |  |  |  | NULL |  | 알림 읽은 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resolution_notification_ibfk_1 | request_id | bda_resolution_request | request_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_notification_ibfk_2 | event_id | bda_resolution_event | event_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_notification_ibfk_3 | recipient_id | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | event_id | event_id, recipient_id |  |  |  |  |
| 기본 키 | PRIMARY | notification_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| event_id | 예 | BTREE | event_id, recipient_id |
| ix_resolution_notification_inbox | 아니오 | BTREE | recipient_id, seen_at |
| PRIMARY | 예 | BTREE | notification_id |
| request_id | 아니오 | BTREE | request_id |

## 072. 문서 확인 요청 (bda_resolution_request)

미연결 항목과 확인이 필요한 원문 위치의 담당자 처리 요청

- 업무 영역: 확인 요청
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `request_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V25__document_resolution_requests.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | request_id | 요청 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 요청 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | document_id | 문서 ID | varchar(36) | 허용 |  |  | bda_study_document.document_id | NULL |  | 문서 ID |
| 4 | request_type | 확인 요청 유형 코드 | varchar(12) | 불가 |  |  | bda_resolution_type.code | 미지정 |  | 확인 요청 유형 코드 |
| 5 | status | 확인 요청 상태 코드 | varchar(16) | 불가 |  |  | bda_resolution_status.code | 'REQUESTED' |  | 확인 요청 상태 코드 |
| 6 | template_id | 문서 양식 ID | varchar(36) | 허용 |  |  | bda_document_template.template_id | NULL |  | 문서 양식 ID |
| 7 | section_id | 표지 및 목차 ID | varchar(36) | 허용 |  |  | bda_template_section.section_id | NULL |  | 표지 및 목차 ID |
| 8 | block_id | 문단 및 표 ID | varchar(36) | 허용 |  |  | bda_template_block.block_id | NULL |  | 문단 및 표 ID |
| 9 | field_key | 입력 항목 키 | varchar(100) | 불가 |  |  |  | '' |  | 입력 항목 키 |
| 10 | source_context | 원문 문맥 | text | 불가 |  |  |  | 미지정 |  | 원문 문맥 |
| 11 | context_hash | 원문 문맥 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 원문 문맥 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 12 | open_key | 미처리 요청 중복 방지 키 | varchar(64) | 허용 |  | open_key |  | NULL |  | 미처리 요청 중복 방지 키 |
| 13 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 14 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 15 | assigned_to | 담당자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 담당자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 16 | resolution_ref | 확인 요청 처리 근거 | varchar(36) | 허용 |  |  | bda_audit_change.change_id | NULL |  | 확인 요청 처리 근거 |
| 17 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 18 | updated_at | 수정 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 수정 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resolution_request_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_10 | resolution_ref | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_2 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_3 | request_type | bda_resolution_type | code | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_4 | status | bda_resolution_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_5 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_6 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_7 | block_id | bda_template_block | block_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_8 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resolution_request_ibfk_9 | assigned_to | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | open_key | open_key |  |  |  |  |
| 기본 키 | PRIMARY | request_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| assigned_to | 아니오 | BTREE | assigned_to |
| block_id | 아니오 | BTREE | block_id |
| created_by | 아니오 | BTREE | created_by |
| ix_resolution_document | 아니오 | BTREE | document_id, status |
| ix_resolution_study | 아니오 | BTREE | study_id, status |
| open_key | 예 | BTREE | open_key |
| PRIMARY | 예 | BTREE | request_id |
| request_type | 아니오 | BTREE | request_type |
| resolution_ref | 아니오 | BTREE | resolution_ref |
| section_id | 아니오 | BTREE | section_id |
| status | 아니오 | BTREE | status |
| template_id | 아니오 | BTREE | template_id |

## 073. 문서 확인 요청 상태 (bda_resolution_status)

문서 확인 요청의 처리 상태 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V25__document_resolution_requests.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문서 확인 요청 상태 코드 | varchar(16) | 불가 | 1 |  |  | 미지정 |  | 문서 확인 요청 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 074. 문서 확인 요청 유형 (bda_resolution_type)

확인이 필요한 항목 유형과 관련 관리 메뉴

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V25__document_resolution_requests.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문서 확인 요청 유형 코드 | varchar(12) | 불가 | 1 |  |  | 미지정 |  | 문서 확인 요청 유형 코드 |
| 2 | menu_id | 메뉴 ID | varchar(40) | 불가 |  |  | system_menus.menu_id | 미지정 |  | 메뉴 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resolution_type_ibfk_1 | menu_id | system_menus | menu_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| menu_id | 아니오 | BTREE | menu_id |
| PRIMARY | 예 | BTREE | code |

## 075. 물질 및 기기 (bda_resource)

표준물질, 시약 및 기기 등의 식별자와 현재 개정

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `resource_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | resource_id | 자재 및 기기 ID | varchar(36) | 불가 | 1 |  | bda_resource_revision.resource_id | 미지정 |  | 자재 및 기기 ID |
| 2 | resource_key | 자재 및 기기 키 | varchar(50) | 불가 |  | resource_key |  | 미지정 |  | 자재 및 기기 키 |
| 3 | resource_kind | 자재 및 기기 유형 | varchar(20) | 불가 |  |  |  | 미지정 |  | 자재 및 기기 유형 |
| 4 | state | 자재 및 기기 운영 상태 | varchar(12) | 불가 |  |  |  | 'ACTIVE' |  | 자재 및 기기 운영 상태 |
| 5 | current_revision_id | 현재 자재 및 기기 개정 ID | varchar(36) | 허용 |  |  | bda_resource_revision.resource_revision_id | NULL |  | 현재 자재 및 기기 개정 ID |
| 6 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resource_ibfk_1 | resource_id, current_revision_id | bda_resource_revision | resource_id, resource_revision_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | resource_id |  |  |  |  |
| 유일 키 | resource_key | resource_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | resource_id |
| resource_id | 아니오 | BTREE | resource_id, current_revision_id |
| resource_key | 예 | BTREE | resource_key |

## 076. 물질 및 기기 로트 (bda_resource_lot)

자재별 로트 식별자와 현재 개정

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `lot_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | lot_id | 자재 로트 ID | varchar(36) | 불가 | 1 | resource_id_2 | bda_resource_lot_revision.lot_id | 미지정 |  | 자재 로트 ID |
| 2 | resource_id | 자재 및 기기 ID | varchar(36) | 불가 |  | resource_id, resource_id_2 | bda_resource.resource_id | 미지정 |  | 자재 및 기기 ID |
| 3 | lot_key | 자재 로트 키 | varchar(80) | 불가 |  | resource_id |  | 미지정 |  | 자재 로트 키 |
| 4 | state | 로트 운영 상태 | varchar(12) | 불가 |  |  |  | 'ACTIVE' |  | 로트 운영 상태 |
| 5 | current_revision_id | 현재 로트 개정 ID | varchar(36) | 허용 |  |  | bda_resource_lot_revision.lot_revision_id | NULL |  | 현재 로트 개정 ID |
| 6 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resource_lot_ibfk_1 | resource_id | bda_resource | resource_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resource_lot_ibfk_2 | lot_id, current_revision_id | bda_resource_lot_revision | lot_id, lot_revision_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | lot_id |  |  |  |  |
| 유일 키 | resource_id | resource_id, lot_key |  |  |  |  |
| 유일 키 | resource_id_2 | resource_id, lot_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| lot_id | 아니오 | BTREE | lot_id, current_revision_id |
| PRIMARY | 예 | BTREE | lot_id |
| resource_id | 예 | BTREE | resource_id, lot_key |
| resource_id_2 | 예 | BTREE | resource_id, lot_id |

## 077. 물질 및 기기 로트 개정 (bda_resource_lot_revision)

로트별 속성과 변경 사유를 보존한 개정

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `lot_revision_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | lot_revision_id | 자재 로트 개정 ID | varchar(36) | 불가 | 1 | lot_id_2 |  | 미지정 |  | 자재 로트 개정 ID |
| 2 | lot_id | 자재 로트 ID | varchar(36) | 불가 |  | lot_id, lot_id_2 | bda_resource_lot.lot_id | 미지정 |  | 자재 로트 ID |
| 3 | revision_no | 개정 번호 | int(11) | 불가 |  | lot_id |  | 미지정 |  | 개정 번호 |
| 4 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 5 | content_hash | 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | change_reason | 변경 사유 | varchar(300) | 불가 |  |  |  | 미지정 |  | 신규 저장 사유는 서버의 신규저장 정책을 적용하며 수정 사유는 관련 화면에서 입력 |
| 7 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 8 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resource_lot_revision_ibfk_1 | lot_id | bda_resource_lot | lot_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resource_lot_revision_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | lot_id | lot_id, revision_no |  |  |  |  |
| 유일 키 | lot_id_2 | lot_id, lot_revision_id |  |  |  |  |
| 기본 키 | PRIMARY | lot_revision_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| lot_id | 예 | BTREE | lot_id, revision_no |
| lot_id_2 | 예 | BTREE | lot_id, lot_revision_id |
| PRIMARY | 예 | BTREE | lot_revision_id |

## 078. 물질 및 기기 개정 (bda_resource_revision)

자재 및 기기의 속성과 변경 사유를 보존한 개정

- 업무 영역: 자재 및 농도
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `resource_revision_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V22__phase1_resources_and_table_inputs.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | resource_revision_id | 자재 및 기기 개정 ID | varchar(36) | 불가 | 1 | resource_id_2 |  | 미지정 |  | 자재 및 기기 개정 ID |
| 2 | resource_id | 자재 및 기기 ID | varchar(36) | 불가 |  | resource_id, resource_id_2 | bda_resource.resource_id | 미지정 |  | 자재 및 기기 ID |
| 3 | revision_no | 개정 번호 | int(11) | 불가 |  | resource_id |  | 미지정 |  | 개정 번호 |
| 4 | content_json | 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 5 | content_hash | 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | change_reason | 변경 사유 | varchar(300) | 불가 |  |  |  | 미지정 |  | 신규 저장 사유는 서버의 신규저장 정책을 적용하며 수정 사유는 관련 화면에서 입력 |
| 7 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 8 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_resource_revision_ibfk_1 | resource_id | bda_resource | resource_id | RESTRICT | RESTRICT |
| 외래 키 | bda_resource_revision_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | resource_revision_id |  |  |  |  |
| 유일 키 | resource_id | resource_id, revision_no |  |  |  |  |
| 유일 키 | resource_id_2 | resource_id, resource_revision_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | resource_revision_id |
| resource_id | 예 | BTREE | resource_id, revision_no |
| resource_id_2 | 예 | BTREE | resource_id, resource_revision_id |

## 079. 검체 채취 시점 (bda_sample_collection_timepoint)

분석과제의 기간별 채취 순서, 시간 값 및 단위

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `timepoint_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | timepoint_id | 검체 채취 시점 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 검체 채취 시점 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  | study_id | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 3 | period_no | 채취 기간 번호 | int(11) | 불가 |  | study_id |  | 미지정 |  | 채취 기간 번호 |
| 4 | sequence_no | 채취 순번 | int(11) | 불가 |  | study_id |  | 미지정 |  | 채취 순번 |
| 5 | time_value | 채취 시간 값 | decimal(18,6) | 불가 |  |  |  | 미지정 |  | 채취 시간 값 |
| 6 | time_unit_code | 시간 단위 코드 | varchar(20) | 불가 |  |  | bda_unit.unit_code | 미지정 |  | 시간 단위 코드 |
| 7 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_sample_collection_timepoint_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_sample_collection_timepoint_ibfk_2 | time_unit_code | bda_unit | unit_code | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | timepoint_id |  |  |  |  |
| 유일 키 | study_id | study_id, period_no, sequence_no |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | timepoint_id |
| study_id | 예 | BTREE | study_id, period_no, sequence_no |
| time_unit_code | 아니오 | BTREE | time_unit_code |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `period_no` > 0 |
| CONSTRAINT_2 | `time_value` >= 0 |

## 080. 검체 수집 및 운송 (bda_sample_logistics)

검체 수집 기간, 인계 예정 및 실제 날짜와 검체 수

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `study_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | study_id | 분석과제 ID | varchar(36) | 불가 | 1 |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 2 | collection_start | 검체 수집 시작일 | date | 허용 |  |  |  | NULL |  | 검체 수집 시작일 |
| 3 | collection_end | 검체 수집 종료일 | date | 허용 |  |  |  | NULL |  | 검체 수집 종료일 |
| 4 | ship_expected_date | 검체 인계 예정일 | date | 허용 |  |  |  | NULL |  | 검체 인계 예정일 |
| 5 | ship_actual_analysis_date | 분석기관 실제 인계일 | date | 허용 |  |  |  | NULL |  | 분석기관 실제 인계일 |
| 6 | ship_actual_storage_date | 보관기관 실제 인계일 | date | 허용 |  |  |  | NULL |  | 보관기관 실제 인계일 |
| 7 | sample_count_expected | 예상 검체 수 | int(11) | 허용 |  |  |  | NULL |  | 예상 검체 수 |
| 8 | sample_count_actual | 실제 검체 수 | int(11) | 허용 |  |  |  | NULL |  | 실제 검체 수 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_sample_logistics_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | study_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | study_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `sample_count_expected` is null or `sample_count_expected` >= 0 |
| CONSTRAINT_2 | `sample_count_actual` is null or `sample_count_actual` >= 0 |

## 081. 문서 목차별 입력 확인 상태 (bda_section_data_state)

문서별 목차 입력 상태와 확인자 및 확인 시각

- 업무 영역: 문서 작성
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `document_id, section_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | document_id | 문서 ID | varchar(36) | 불가 | 1 |  | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 2 | section_id | 표지 및 목차 ID | varchar(36) | 불가 | 2 |  | bda_template_section.section_id | 미지정 |  | 표지 및 목차 ID |
| 3 | state | 목차 입력 확인 상태 코드 | varchar(24) | 불가 |  |  | bda_section_data_status.code | 'IN_PROGRESS' |  | 목차 입력 확인 상태 코드 |
| 4 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 5 | confirmed_at | 확인 일시 | timestamp | 허용 |  |  |  | NULL |  | 확인 일시 |
| 6 | confirmed_by | 확인자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 확인자 ID. FK 선언 여부는 별도 참조 정보 기준 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_section_data_state_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_section_data_state_ibfk_2 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_section_data_state_ibfk_3 | state | bda_section_data_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_section_data_state_ibfk_4 | confirmed_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | document_id, section_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| confirmed_by | 아니오 | BTREE | confirmed_by |
| PRIMARY | 예 | BTREE | document_id, section_id |
| section_id | 아니오 | BTREE | section_id |
| state | 아니오 | BTREE | state |

## 082. 문서 목차 입력 상태 (bda_section_data_status)

작성 중, 확인 필요, 확인됨 및 재확인 구분

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문서 목차 입력 상태 코드 | varchar(24) | 불가 | 1 |  |  | 미지정 |  | 문서 목차 입력 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 083. 입력 스냅샷 Word 출력 (bda_snapshot_word_output)

입력과 매핑 스냅샷에 고정한 계획서 Word 및 검사 보고서

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `output_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V18__snapshot_word_draft_output.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | output_id | Word 출력 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | Word 출력 ID |
| 2 | document_id | 문서 ID | varchar(36) | 불가 |  |  | bda_study_document.document_id; bda_document_snapshot.document_id | 미지정 |  | 문서 ID |
| 3 | snapshot_id | 문서 입력 스냅샷 ID | varchar(36) | 불가 |  | snapshot_id | bda_document_snapshot.snapshot_id | 미지정 |  | 문서 입력 스냅샷 ID |
| 4 | mapping_snapshot_id | 매핑 스냅샷 ID | varchar(36) | 불가 |  |  | bda_mapping_snapshot.mapping_snapshot_id | 미지정 |  | 매핑 스냅샷 ID |
| 5 | template_id | 문서 양식 ID | varchar(36) | 불가 |  |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 6 | engine_version | 출력 엔진 버전 | varchar(40) | 불가 |  | snapshot_id |  | 미지정 |  | 출력 엔진 버전 |
| 7 | input_hash | 입력 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 입력 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | mapping_hash | 매핑 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 매핑 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 9 | template_hash | 양식 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 양식 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | allow_partial | 부분 출력 허용 여부 | tinyint(1) | 불가 |  | snapshot_id |  | 미지정 |  | 부분 출력 허용 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 11 | word_object_id | Word 파일 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | Word 파일 저장 객체 ID |
| 12 | report_object_id | 출력 검사 보고서 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 출력 검사 보고서 저장 객체 ID |
| 13 | summary_json | 처리 요약 JSON | text | 불가 |  |  |  | 미지정 |  | 처리 요약 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 14 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 15 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 16 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_snapshot_word_output_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_2 | mapping_snapshot_id | bda_mapping_snapshot | mapping_snapshot_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_3 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_4 | word_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_5 | report_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_6 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_7 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_snapshot_word_output_ibfk_8 | document_id, snapshot_id | bda_document_snapshot | document_id, snapshot_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | output_id |  |  |  |  |
| 유일 키 | snapshot_id | snapshot_id, engine_version, allow_partial |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| document_id | 아니오 | BTREE | document_id, snapshot_id |
| mapping_snapshot_id | 아니오 | BTREE | mapping_snapshot_id |
| PRIMARY | 예 | BTREE | output_id |
| report_object_id | 아니오 | BTREE | report_object_id |
| snapshot_id | 예 | BTREE | snapshot_id, engine_version, allow_partial |
| template_id | 아니오 | BTREE | template_id |
| word_object_id | 아니오 | BTREE | word_object_id |

## 084. 파일 및 내용 저장 객체 (bda_storage_object)

원본, 구조화 내용 및 출력 바이너리와 해시를 보관

- 업무 영역: 파일 저장
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `object_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | object_id | 저장 객체 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 저장 객체 ID |
| 2 | content | 저장 내용 바이너리 | longblob | 불가 |  |  |  | 미지정 |  | 저장 내용 바이너리. 바이너리 내용은 정의서에 포함하지 않음 |
| 3 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 4 | byte_size | 바이트 크기 | bigint(20) | 불가 |  |  |  | 미지정 |  | 바이트 크기 |
| 5 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | object_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | object_id |

## 085. 분석과제 (bda_study)

상위 과제에 연결되는 MV 또는 검체분석 실행 단위와 일정

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `study_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | study_id | 분석과제 ID | varchar(36) | 불가 | 1 | uq_study_kind |  | 미지정 |  | 분석과제 ID |
| 2 | study_no | 분석과제번호 | varchar(80) | 불가 |  | study_no |  | 미지정 |  | 분석과제번호 |
| 3 | title | 분석과제명 | varchar(250) | 불가 |  |  |  | 미지정 |  | 분석과제명 |
| 4 | specimen_test_no | 검체 시험번호 | varchar(100) | 불가 |  |  |  | '' |  | 검체 시험번호 |
| 5 | service_code | 용역 코드 | varchar(80) | 불가 |  |  |  | '' |  | 용역 코드 |
| 6 | analysis_start | 분석 개시일 | date | 허용 |  |  |  | NULL |  | 분석 개시일 |
| 7 | experiment_start | 실험 개시일 | date | 허용 |  |  |  | NULL |  | 실험 개시일 |
| 8 | experiment_end | 실험 종료일 | date | 허용 |  |  |  | NULL |  | 실험 종료일 |
| 9 | analysis_end | 분석 종료일 | date | 허용 |  |  |  | NULL |  | 분석 종료일 |
| 10 | status | 분석과제 상태 코드 | varchar(16) | 불가 |  |  | bda_study_status.code | 'DRAFT' |  | 분석과제 상태 코드 |
| 11 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 13 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 14 | project_id | 상위 과제 ID | varchar(36) | 허용 |  |  | bda_project.project_id | NULL |  | 상위 과제 ID |
| 15 | analysis_kind | 분석 업무 유형 코드 | varchar(24) | 불가 |  | uq_study_kind | bda_analysis_kind.code | 'UNCLASSIFIED' |  | UNCLASSIFIED, METHOD_VALIDATION 또는 SAMPLE_ANALYSIS. MV는 상위 과제 연결 필수 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_ibfk_1 | status | bda_study_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_study_ibfk_2 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_ibfk_3 | project_id | bda_project | project_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_ibfk_4 | analysis_kind | bda_analysis_kind | code | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | study_id |  |  |  |  |
| 유일 키 | study_no | study_no |  |  |  |  |
| 유일 키 | uq_study_kind | study_id, analysis_kind |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| analysis_kind | 아니오 | BTREE | analysis_kind |
| created_by | 아니오 | BTREE | created_by |
| ix_study_project | 아니오 | BTREE | project_id, analysis_kind |
| PRIMARY | 예 | BTREE | study_id |
| status | 아니오 | BTREE | status |
| study_no | 예 | BTREE | study_no |
| uq_study_kind | 예 | BTREE | study_id, analysis_kind |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| ck_mv_workspace_required | `analysis_kind` <> 'METHOD_VALIDATION' or `project_id` is not null |

## 086. 분석과제 임상시험 정보 (bda_study_clinical)

분석과제에 연결되는 임상시험 번호, 제목 및 설계

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `study_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | study_id | 분석과제 ID | varchar(36) | 불가 | 1 |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 2 | clinical_study_no | 임상시험 번호 | varchar(100) | 불가 |  |  |  | '' |  | 임상시험 번호 |
| 3 | clinical_study_title | 임상시험 제목 | varchar(2000) | 불가 |  |  |  | '' |  | 임상시험 제목 |
| 4 | design_summary | 임상시험 설계 요약 | varchar(2000) | 불가 |  |  |  | '' |  | 임상시험 설계 요약 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_clinical_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | study_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | study_id |

## 087. 분석과제 문서 (bda_study_document)

분석과제별 문서 번호, 버전, 입력 내용 및 참조 양식

- 업무 영역: 문서 작성
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `document_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | document_id | 문서 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 문서 ID |
| 2 | study_id | 분석과제 ID | varchar(36) | 불가 |  |  | bda_study.study_id; bda_analysis_assignment_set.study_id | 미지정 |  | 분석과제 ID |
| 3 | document_type | 문서 유형 코드 | varchar(40) | 불가 |  | document_type | bda_document_type.code | 미지정 |  | 문서 유형 코드 |
| 4 | template_id | 문서 양식 ID | varchar(36) | 불가 |  |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 5 | template_sha256 | 양식 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 양식 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | protocol_no | 계획서 번호 | varchar(100) | 불가 |  | document_type |  | 미지정 |  | 계획서 번호 |
| 7 | version_no | 문서 버전 번호 | int(11) | 불가 |  | document_type |  | 미지정 |  | 문서 버전 번호 |
| 8 | draft_revision | 초안 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 초안 개정 번호 |
| 9 | status | 문서 상태 코드 | varchar(16) | 불가 |  |  | bda_document_status.code | 'DRAFT' |  | 문서 상태 코드 |
| 10 | payload_schema_version | 문서 입력 스키마 버전 | int(11) | 불가 |  |  |  | 1 |  | 문서 입력 스키마 버전 |
| 11 | payload_json | 문서 입력 내용 JSON | text | 불가 |  |  |  | 미지정 |  | 문서 입력 내용 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 12 | previous_document_id | 이전 버전 문서 ID | varchar(36) | 허용 |  |  | bda_study_document.document_id | NULL |  | 이전 버전 문서 ID |
| 13 | previous_snapshot_hash | 이전 스냅샷 해시 | varchar(64) | 허용 |  |  |  | NULL |  | 이전 스냅샷 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 14 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 15 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 16 | analysis_assignment_set_id | 분석 조건 적용 묶음 ID | varchar(36) | 허용 |  |  | bda_analysis_assignment_set.assignment_set_id | NULL |  | 분석 조건 적용 묶음 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_document_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_document_ibfk_2 | document_type | bda_document_type | code | RESTRICT | RESTRICT |
| 외래 키 | bda_study_document_ibfk_3 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_document_ibfk_4 | status | bda_document_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_study_document_ibfk_5 | previous_document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_document_ibfk_6 | created_by | users | user_id | RESTRICT | RESTRICT |
| 유일 키 | document_type | document_type, protocol_no, version_no |  |  |  |  |
| 외래 키 | fk_document_analysis_study | study_id, analysis_assignment_set_id | bda_analysis_assignment_set | study_id, assignment_set_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | document_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| document_type | 예 | BTREE | document_type, protocol_no, version_no |
| fk_document_analysis_study | 아니오 | BTREE | study_id, analysis_assignment_set_id |
| previous_document_id | 아니오 | BTREE | previous_document_id |
| PRIMARY | 예 | BTREE | document_id |
| status | 아니오 | BTREE | status |
| template_id | 아니오 | BTREE | template_id |

### CHECK 제약

| 제약명 | 검사식 |
| --- | --- |
| CONSTRAINT_1 | `version_no` > 0 |

## 088. 문서 입력 항목 값 (bda_study_field)

문서별 입력 항목의 문자, 수치, 날짜, 단위 및 값 출처

- 업무 영역: 문서 작성
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `document_id, field_key`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | document_id | 문서 ID | varchar(36) | 불가 | 1 |  | bda_study_document.document_id | 미지정 |  | 문서 ID |
| 2 | field_key | 입력 항목 키 | varchar(100) | 불가 | 2 |  | bda_field_definition.field_key | 미지정 |  | 입력 항목 키 |
| 3 | value_state | 입력 값 상태 코드 | varchar(20) | 불가 |  |  | bda_field_value_state.code | 미지정 |  | 입력 값 상태 코드 |
| 4 | value_text | 문자 입력 값 | varchar(4000) | 허용 |  |  |  | NULL |  | 문자 입력 값 |
| 5 | value_decimal | 수치 입력 값 | decimal(24,8) | 허용 |  |  |  | NULL |  | 수치 입력 값 |
| 6 | value_date | 날짜 입력 값 | date | 허용 |  |  |  | NULL |  | 날짜 입력 값 |
| 7 | unit_code | 단위 코드 | varchar(20) | 허용 |  |  | bda_unit.unit_code | NULL |  | 단위 코드 |
| 8 | na_reason | 해당 없음 사유 | varchar(500) | 불가 |  |  |  | '' |  | 해당 없음 사유 |
| 9 | source_type | 값 또는 자료 원천 유형 | varchar(20) | 불가 |  |  |  | 'MANUAL' |  | 값 또는 자료 원천 유형 |
| 10 | entered_by | 입력자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 입력자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 11 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_field_ibfk_1 | document_id | bda_study_document | document_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_field_ibfk_2 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_study_field_ibfk_3 | value_state | bda_field_value_state | code | RESTRICT | RESTRICT |
| 외래 키 | bda_study_field_ibfk_4 | unit_code | bda_unit | unit_code | RESTRICT | RESTRICT |
| 외래 키 | bda_study_field_ibfk_5 | entered_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | document_id, field_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| entered_by | 아니오 | BTREE | entered_by |
| field_key | 아니오 | BTREE | field_key |
| PRIMARY | 예 | BTREE | document_id, field_key |
| unit_code | 아니오 | BTREE | unit_code |
| value_state | 아니오 | BTREE | value_state |

## 089. 분석과제 접근 구성원 (bda_study_members)

분석과제별 사용자 접근 역할. 문서 담당자 지정과 구분

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `study_id, user_id, role_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | study_id | 분석과제 ID | varchar(36) | 불가 | 1 |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 2 | user_id | 사용자 ID | varchar(50) | 불가 | 2 |  | users.user_id | 미지정 |  | 사용자 ID |
| 3 | role_code | 분석과제 접근 역할 코드 | varchar(30) | 불가 | 3 |  |  | 미지정 |  | 분석과제 접근 역할 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_members_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_members_ibfk_2 | user_id | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | study_id, user_id, role_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | study_id, user_id, role_code |
| user_id | 아니오 | BTREE | user_id |

## 090. 분석과제 참여 기관 (bda_study_organization)

의뢰사 및 분석기관 역할과 해당 시점 기관 정보

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `study_id, role_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | study_id | 분석과제 ID | varchar(36) | 불가 | 1 |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 2 | role_code | 참여 기관 역할 코드 | varchar(30) | 불가 | 2 |  |  | 미지정 |  | 참여 기관 역할 코드 |
| 3 | organization_id | 기관 ID | varchar(36) | 불가 |  |  | bda_organization.organization_id | 미지정 |  | 기관 ID |
| 4 | snapshot_json | 지정 시점 정보 JSON | text | 불가 |  |  |  | 미지정 |  | 지정 시점 정보 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_organization_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_organization_ibfk_2 | organization_id | bda_organization | organization_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | study_id, role_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| organization_id | 아니오 | BTREE | organization_id |
| PRIMARY | 예 | BTREE | study_id, role_code |

## 091. 분석과제 상태 (bda_study_status)

작성 중, 종료 및 철회 구분 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 분석과제 상태 코드 | varchar(16) | 불가 | 1 |  |  | 미지정 |  | 분석과제 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 092. 분석과제 업무 담당자 (bda_study_user)

분석책임자 등 업무 역할별 사용자와 지정 시점 정보

- 업무 영역: 과제 및 기관
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `study_id, role_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | study_id | 분석과제 ID | varchar(36) | 불가 | 1 |  | bda_study.study_id | 미지정 |  | 분석과제 ID |
| 2 | role_code | 업무 담당 역할 코드 | varchar(30) | 불가 | 2 |  |  | 미지정 |  | 업무 담당 역할 코드 |
| 3 | user_id | 사용자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 사용자 ID |
| 4 | snapshot_json | 지정 시점 정보 JSON | text | 불가 |  |  |  | 미지정 |  | 지정 시점 정보 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_study_user_ibfk_1 | study_id | bda_study | study_id | RESTRICT | RESTRICT |
| 외래 키 | bda_study_user_ibfk_2 | user_id | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | study_id, role_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | study_id, role_code |
| user_id | 아니오 | BTREE | user_id |

## 093. 문서 템플릿 부품 (bda_template_asset)

양식 안의 자산 역할, OOXML 부품 경로 및 해시

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `asset_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | asset_id | 양식 부품 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 양식 부품 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | asset_role | 양식 부품 역할 | varchar(40) | 불가 |  |  |  | 미지정 |  | 양식 부품 역할 |
| 4 | part_name | OOXML 부품 경로 | varchar(250) | 불가 |  | template_id |  | 미지정 |  | OOXML 부품 경로 |
| 5 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_asset_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | asset_id |  |  |  |  |
| 유일 키 | template_id | template_id, part_name |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | asset_id |
| template_id | 예 | BTREE | template_id, part_name |

## 094. 문서 출력 위치 연결 (bda_template_binding)

입력 항목과 Word 대상 위치, 서식 및 검토 상태 연결

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `binding_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | binding_id | 출력 위치 연결 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 출력 위치 연결 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | binding_key | 출력 위치 연결 키 | varchar(100) | 불가 |  | template_id |  | 미지정 |  | 출력 위치 연결 키 |
| 4 | target_scope | 출력 대상 문서 영역 | varchar(16) | 불가 |  |  |  | 미지정 |  | 출력 대상 문서 영역 |
| 5 | target_locator_type | 출력 대상 위치 방식 | varchar(20) | 불가 |  |  |  | 미지정 |  | 출력 대상 위치 방식 |
| 6 | target_locator | 출력 대상 위치 | varchar(500) | 불가 |  |  |  | 미지정 |  | 출력 대상 위치 |
| 7 | entity_path | 연결할 값의 속성 경로 | varchar(150) | 불가 |  |  |  | 미지정 |  | 연결할 값의 속성 경로 |
| 8 | binding_type | 출력 연결 유형 | varchar(20) | 불가 |  |  |  | 미지정 |  | 출력 연결 유형 |
| 9 | format_code | 출력 서식 코드 | varchar(40) | 불가 |  |  |  | '' |  | 출력 서식 코드 |
| 10 | validation_rule | 값 검증 규칙 | varchar(300) | 불가 |  |  |  | '' |  | 값 검증 규칙 |
| 11 | required_when | 필수 적용 조건 | varchar(300) | 불가 |  |  |  | '' |  | 필수 적용 조건 |
| 12 | section_key | 표지 및 목차 키 | varchar(80) | 불가 |  |  |  | '' |  | 표지 및 목차 키 |
| 13 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 0 |  | 표시 순서 |
| 14 | status | 처리 상태 | varchar(16) | 불가 |  |  | bda_binding_status.code | 'PROPOSED' |  | 처리 상태 |
| 15 | confirmed_by | 확인자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 확인자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 16 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 17 | section_id | 표지 및 목차 ID | varchar(36) | 허용 |  |  | bda_template_section.section_id | NULL |  | 표지 및 목차 ID |
| 18 | block_id | 문단 및 표 ID | varchar(36) | 허용 |  |  | bda_template_block.block_id | NULL |  | 문단 및 표 ID |
| 19 | field_key | 입력 항목 키 | varchar(100) | 허용 |  |  | bda_field_definition.field_key | NULL |  | 입력 항목 키 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_binding_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_binding_ibfk_2 | status | bda_binding_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_template_binding_ibfk_3 | confirmed_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_binding_ibfk_4 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_binding_ibfk_5 | block_id | bda_template_block | block_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_binding_ibfk_6 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | binding_id |  |  |  |  |
| 유일 키 | template_id | template_id, binding_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| block_id | 아니오 | BTREE | block_id |
| confirmed_by | 아니오 | BTREE | confirmed_by |
| field_key | 아니오 | BTREE | field_key |
| PRIMARY | 예 | BTREE | binding_id |
| section_id | 아니오 | BTREE | section_id |
| status | 아니오 | BTREE | status |
| template_id | 예 | BTREE | template_id, binding_key |

## 095. 문서 템플릿 문단 및 표 (bda_template_block)

목차 아래 문단 및 표의 원문 위치, 미리보기 및 내용 정책

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `block_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | block_id | 문단 및 표 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 문단 및 표 ID |
| 2 | section_id | 표지 및 목차 ID | varchar(36) | 불가 |  | section_id | bda_template_section.section_id | 미지정 |  | 표지 및 목차 ID |
| 3 | block_key | 문단 및 표 키 | varchar(180) | 불가 |  | section_id |  | 미지정 |  | 문단 및 표 키 |
| 4 | block_type | 문단 및 표 유형 | varchar(20) | 불가 |  |  |  | 미지정 |  | 문단 및 표 유형 |
| 5 | parent_block_id | 상위 문단 및 표 ID | varchar(36) | 허용 |  |  | bda_template_block.block_id | NULL |  | 상위 문단 및 표 ID |
| 6 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 미지정 |  | 표시 순서 |
| 7 | label | 문단 및 표 표시명 | varchar(250) | 불가 |  |  |  | 미지정 |  | 문단 및 표 표시명 |
| 8 | source_locator | 원천 위치 | varchar(200) | 불가 |  |  |  | 미지정 |  | 원천 위치 |
| 9 | source_hash | 원천 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 원천 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | preview_json | 원문 미리보기 JSON | text | 불가 |  |  |  | 미지정 |  | 원문 미리보기 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 11 | anchor_kind | Word 위치 지정 방식 | varchar(20) | 불가 |  |  |  | 'SOURCE_CANDIDATE' |  | Word 위치 지정 방식 |
| 12 | anchor_id | Word 위치 고유 이름 | varchar(150) | 불가 |  |  |  | '' |  | Word 위치 고유 이름 |
| 13 | repeat_source | 반복 출력 값 원천 | varchar(150) | 불가 |  |  |  | '' |  | 반복 출력 값 원천 |
| 14 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 15 | content_policy | 내용 처리 정책 코드 | varchar(20) | 불가 |  |  | bda_block_content_policy.code | 'UNCLASSIFIED' |  | 내용 처리 정책 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_block_ibfk_1 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_block_ibfk_2 | parent_block_id | bda_template_block | block_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_block_ibfk_3 | content_policy | bda_block_content_policy | code | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | block_id |  |  |  |  |
| 유일 키 | section_id | section_id, block_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| content_policy | 아니오 | BTREE | content_policy |
| parent_block_id | 아니오 | BTREE | parent_block_id |
| PRIMARY | 예 | BTREE | block_id |
| section_id | 예 | BTREE | section_id, block_key |

## 096. Word 메모 조사 묶음 (bda_template_comment_batch)

양식 메모 추출 원본, 분류 결과 및 증적 해시

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `batch_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | batch_id | Word 메모 조사 묶음 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | Word 메모 조사 묶음 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | source_hash | 원천 내용 해시 | varchar(64) | 불가 |  | template_id |  | 미지정 |  | 원천 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 4 | comment_xml_hash | 메모 XML 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 메모 XML 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 5 | comment_xml_object_id | 메모 XML 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 메모 XML 저장 객체 ID |
| 6 | evidence_object_id | 근거 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | 근거 저장 객체 ID |
| 7 | classification_sha256 | 분류 결과 SHA-256 | varchar(64) | 불가 |  |  |  | 미지정 |  | 분류 결과 SHA-256. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | extractor_version | 추출기 버전 | varchar(40) | 불가 |  | template_id |  | 미지정 |  | 추출기 버전 |
| 9 | summary_json | 처리 요약 JSON | text | 불가 |  |  |  | 미지정 |  | 처리 요약 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 10 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 11 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_comment_batch_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_comment_batch_ibfk_2 | comment_xml_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_comment_batch_ibfk_3 | evidence_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_comment_batch_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | batch_id |  |  |  |  |
| 유일 키 | template_id | template_id, source_hash, extractor_version |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| comment_xml_object_id | 아니오 | BTREE | comment_xml_object_id |
| created_by | 아니오 | BTREE | created_by |
| evidence_object_id | 아니오 | BTREE | evidence_object_id |
| PRIMARY | 예 | BTREE | batch_id |
| template_id | 예 | BTREE | template_id, source_hash, extractor_version |

## 097. Word 메모 조사 후보 (bda_template_comment_candidate)

메모별 분류, 원문 위치, 판단 근거 및 담당자

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `candidate_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | candidate_id | 조사 후보 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 조사 후보 ID |
| 2 | batch_id | 묶음 ID | varchar(36) | 불가 |  | batch_id | bda_template_comment_batch.batch_id | 미지정 |  | 묶음 ID |
| 3 | comment_id | Word 메모 ID | varchar(30) | 불가 |  | batch_id |  | 미지정 |  | Word 메모 ID |
| 4 | category | 분류 코드 | varchar(30) | 불가 |  |  | bda_comment_candidate_category.code | 미지정 |  | 분류 코드 |
| 5 | comment_text | 메모 내용 | text | 불가 |  |  |  | 미지정 |  | 메모 내용 |
| 6 | locations_json | 원문 위치 목록 JSON | text | 불가 |  |  |  | 미지정 |  | 원문 위치 목록 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 7 | basis | 판단 근거 | varchar(1000) | 불가 |  |  |  | 미지정 |  | 판단 근거 |
| 8 | approval_status | 승인 상태 | varchar(20) | 불가 |  |  | bda_analysis_revision_status.code | 'DRAFT' |  | 승인 상태 |
| 9 | assigned_to | 담당자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 담당자 ID. FK 선언 여부는 별도 참조 정보 기준 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | batch_id | batch_id, comment_id |  |  |  |  |
| 외래 키 | bda_template_comment_candidate_ibfk_1 | batch_id | bda_template_comment_batch | batch_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_comment_candidate_ibfk_2 | category | bda_comment_candidate_category | code | RESTRICT | RESTRICT |
| 외래 키 | bda_template_comment_candidate_ibfk_3 | approval_status | bda_analysis_revision_status | code | RESTRICT | RESTRICT |
| 외래 키 | bda_template_comment_candidate_ibfk_4 | assigned_to | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | candidate_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| approval_status | 아니오 | BTREE | approval_status |
| assigned_to | 아니오 | BTREE | assigned_to |
| batch_id | 예 | BTREE | batch_id, comment_id |
| category | 아니오 | BTREE | category |
| PRIMARY | 예 | BTREE | candidate_id |

## 098. 문서 템플릿 출력 검증 (bda_template_release_test)

양식별 시험 사례의 결과와 검증 근거 및 확인자

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `test_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | test_id | 시험 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 시험 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | test_case_id | 시험 사례 ID | varchar(40) | 불가 |  |  |  | 미지정 |  | 시험 사례 ID |
| 4 | result | 처리 결과 | varchar(12) | 불가 |  |  |  | 미지정 |  | 처리 결과 |
| 5 | evidence_object_id | 근거 저장 객체 ID | varchar(36) | 허용 |  |  | bda_storage_object.object_id | NULL |  | 근거 저장 객체 ID |
| 6 | verified_by | 검증 확인자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 검증 확인자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 7 | verified_at | 검증 확인 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 검증 확인 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_release_test_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_release_test_ibfk_2 | evidence_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_release_test_ibfk_3 | verified_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | test_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| evidence_object_id | 아니오 | BTREE | evidence_object_id |
| PRIMARY | 예 | BTREE | test_id |
| template_id | 아니오 | BTREE | template_id |
| verified_by | 아니오 | BTREE | verified_by |

## 099. 문서 템플릿 표지 및 목차 (bda_template_section)

양식별 표지와 목차 계층, 원문 범위 및 검토 상태

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `section_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | section_id | 표지 및 목차 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 표지 및 목차 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | section_key | 표지 및 목차 키 | varchar(80) | 불가 |  | template_id |  | 미지정 |  | 표지 및 목차 키 |
| 4 | anchor_start | 원문 범위 시작 위치 | varchar(500) | 불가 |  |  |  | 미지정 |  | 원문 범위 시작 위치 |
| 5 | anchor_end | 원문 범위 끝 위치 | varchar(500) | 불가 |  |  |  | 미지정 |  | 원문 범위 끝 위치 |
| 6 | condition_expression_id | 조건식 ID | varchar(80) | 허용 |  |  |  | NULL |  | 조건식 ID |
| 7 | approved_content_profile | 승인 내용 프로필 | text | 허용 |  |  |  | NULL |  | 승인 내용 프로필. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 8 | parent_id | 상위 표지 및 목차 ID | varchar(36) | 허용 |  |  | bda_template_section.section_id | NULL |  | 상위 표지 및 목차 ID |
| 9 | scope | 표지 및 본문 영역 | varchar(16) | 불가 |  |  |  | 'BODY' |  | 표지 및 본문 영역 |
| 10 | display_number | 목차 표시 번호 | varchar(40) | 불가 |  |  |  | '' |  | 목차 표시 번호 |
| 11 | title | 목차 제목 | varchar(250) | 불가 |  |  |  | '' |  | 목차 제목 |
| 12 | outline_level | 목차 계층 수준 | int(11) | 불가 |  |  |  | 0 |  | 목차 계층 수준 |
| 13 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 0 |  | 표시 순서 |
| 14 | source_locator | 원천 위치 | varchar(200) | 불가 |  |  |  | '' |  | 원천 위치 |
| 15 | source_hash | 원천 내용 해시 | varchar(64) | 불가 |  |  |  | '' |  | 원천 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 16 | review_state | 검토 상태 | varchar(16) | 불가 |  |  | bda_binding_status.code | 'PROPOSED' |  | 검토 상태 |
| 17 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_section_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_section_ibfk_2 | parent_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_section_ibfk_3 | review_state | bda_binding_status | code | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | section_id |  |  |  |  |
| 유일 키 | template_id | template_id, section_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| parent_id | 아니오 | BTREE | parent_id |
| PRIMARY | 예 | BTREE | section_id |
| review_state | 아니오 | BTREE | review_state |
| template_id | 예 | BTREE | template_id, section_key |

## 100. 목차 및 문단 입력 항목 연결 (bda_template_section_field)

목차 또는 문단에 연결한 공통 입력 항목과 입력 형식

- 업무 영역: 양식 및 매핑
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `link_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V8__outline_block_mapping.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | link_id | 목차 입력 항목 연결 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 목차 입력 항목 연결 ID |
| 2 | section_id | 표지 및 목차 ID | varchar(36) | 불가 |  |  | bda_template_section.section_id | 미지정 |  | 표지 및 목차 ID |
| 3 | block_id | 문단 및 표 ID | varchar(36) | 불가 |  | block_id | bda_template_block.block_id | 미지정 |  | 문단 및 표 ID |
| 4 | field_key | 입력 항목 키 | varchar(100) | 불가 |  | block_id | bda_field_definition.field_key | 미지정 |  | 입력 항목 키 |
| 5 | ui_type | 화면 입력 형식 | varchar(20) | 불가 |  |  |  | 'TEXT' |  | 화면 입력 형식 |
| 6 | required_when | 필수 적용 조건 | varchar(40) | 불가 |  |  |  | 'FIELD_POLICY' |  | 필수 적용 조건 |
| 7 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 0 |  | 표시 순서 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_template_section_field_ibfk_1 | section_id | bda_template_section | section_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_section_field_ibfk_2 | block_id | bda_template_block | block_id | RESTRICT | RESTRICT |
| 외래 키 | bda_template_section_field_ibfk_3 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 유일 키 | block_id | block_id, field_key |  |  |  |  |
| 기본 키 | PRIMARY | link_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| block_id | 예 | BTREE | block_id, field_key |
| field_key | 아니오 | BTREE | field_key |
| PRIMARY | 예 | BTREE | link_id |
| section_id | 아니오 | BTREE | section_id |

## 101. 문서 템플릿 상태 (bda_template_status)

양식 초안, 검토, 승인 및 사용 중지 상태 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code | 문서 템플릿 상태 코드 | varchar(12) | 불가 | 1 |  |  | 미지정 |  | 문서 템플릿 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | code |

## 102. 과제 단위 정의 (bda_unit)

단위 차원, 기호 및 계수와 과제 코드 개정 연결

- 업무 영역: 분석 조건 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `unit_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V7__document_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | unit_code | 단위 코드 | varchar(20) | 불가 | 1 |  |  | 미지정 |  | 단위 코드 |
| 2 | dimension_code | 단위 차원 코드 | varchar(20) | 불가 |  |  |  | 미지정 |  | 단위 차원 코드 |
| 3 | symbol | 단위 기호 | varchar(40) | 불가 |  |  |  | 미지정 |  | 단위 기호 |
| 4 | base_factor | 기준 단위 환산 계수 | decimal(24,12) | 불가 |  |  |  | 미지정 |  | 기준 단위 환산 계수 |
| 5 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 6 | approval_status | 이전 단위 승인 상태 | varchar(12) | 불가 |  |  |  | 'DRAFT' |  | 이전 승인 모델의 보존 컬럼. 현재 코드 등록 즉시 사용 정책을 대신하지 않음 |
| 7 | revision | 개정 번호 | int(11) | 불가 |  |  |  | 1 |  | 개정 번호 |
| 8 | common_code_id | 이전 공통 코드 참조 ID | varchar(36) | 허용 |  | uq_bda_unit_common_code | system_codes.code_id | NULL |  | UNIT 이전 추적용 기존 컬럼. 현재 공통코드 UNIT 운영을 의미하지 않음 |
| 9 | analysis_item_revision_id | 분석 조건 코드 항목 개정 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item_revision.item_revision_id | NULL |  | 분석 조건 코드 항목 개정 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_unit_ibfk_1 | common_code_id | system_codes | code_id | RESTRICT | RESTRICT |
| 외래 키 | bda_unit_ibfk_2 | analysis_item_revision_id | bda_analysis_code_item_revision | item_revision_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | unit_code |  |  |  |  |
| 유일 키 | uq_bda_unit_common_code | common_code_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| analysis_item_revision_id | 아니오 | BTREE | analysis_item_revision_id |
| PRIMARY | 예 | BTREE | unit_code |
| uq_bda_unit_common_code | 예 | BTREE | common_code_id |

## 103. Word 작업본 메모 처리 (bda_word_program_comment)

메모 분류와 시험 작업본의 메모 제외 설정

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `template_id, comment_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V21__word_program_mapping_and_conditions.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | template_id | 문서 양식 ID | varchar(36) | 불가 | 1 |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 2 | comment_id | Word 메모 ID | varchar(30) | 불가 | 2 |  |  | 미지정 |  | Word 메모 ID |
| 3 | category | 분류 코드 | varchar(20) | 불가 |  |  |  | 미지정 |  | 분류 코드 |
| 4 | text_hash | 문구 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 문구 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 5 | remove_from_working | Word 작업본에서 메모 제외 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | Word 작업본에서 메모 제외 여부 |
| 6 | classified_by | 분류자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 분류자 ID |
| 7 | classified_at | 분류 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 분류 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_word_program_comment_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_comment_ibfk_2 | classified_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | template_id, comment_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| classified_by | 아니오 | BTREE | classified_by |
| PRIMARY | 예 | BTREE | template_id, comment_id |

## 104. Word 작업본 구성 이력 (bda_word_program_compile)

출력 프로그램 개정, 규칙 명세 및 구성한 작업본의 해시

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `compile_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V21__word_program_mapping_and_conditions.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | compile_id | Word 작업본 구성 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | Word 작업본 구성 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id, template_id_2 | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | compile_no | Word 작업본 구성 차수 | int(11) | 불가 |  | template_id |  | 미지정 |  | Word 작업본 구성 차수 |
| 4 | program_revision | 출력 프로그램 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 출력 프로그램 개정 번호 |
| 5 | compiler_version | 작업본 구성 엔진 버전 | varchar(40) | 불가 |  | template_id_2 |  | 미지정 |  | 작업본 구성 엔진 버전 |
| 6 | definition_hash | 정의 해시 | varchar(64) | 불가 |  | template_id_2 |  | 미지정 |  | 정의 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 7 | source_hash | 원천 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 원천 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 8 | manifest_json | 출처 및 구성 명세 JSON | mediumtext | 불가 |  |  |  | 미지정 |  | 출처 및 구성 명세 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 9 | manifest_hash | 명세 내용 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | 명세 내용 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 10 | word_object_id | Word 파일 저장 객체 ID | varchar(36) | 불가 |  |  | bda_storage_object.object_id | 미지정 |  | Word 파일 저장 객체 ID |
| 11 | word_hash | Word 파일 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | Word 파일 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 12 | change_id | 변경 감사 ID | varchar(36) | 불가 |  |  | bda_audit_change.change_id | 미지정 |  | 변경 감사 ID |
| 13 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 14 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_word_program_compile_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_compile_ibfk_2 | word_object_id | bda_storage_object | object_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_compile_ibfk_3 | change_id | bda_audit_change | change_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_compile_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | compile_id |  |  |  |  |
| 유일 키 | template_id | template_id, compile_no |  |  |  |  |
| 유일 키 | template_id_2 | template_id, definition_hash, compiler_version |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| change_id | 아니오 | BTREE | change_id |
| created_by | 아니오 | BTREE | created_by |
| PRIMARY | 예 | BTREE | compile_id |
| template_id | 예 | BTREE | template_id, compile_no |
| template_id_2 | 예 | BTREE | template_id, definition_hash, compiler_version |
| word_object_id | 아니오 | BTREE | word_object_id |

## 105. Word 출력 프로그램 설정 (bda_word_program_config)

양식별 현재 출력 프로그램 개정과 구성 결과

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `template_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V21__word_program_mapping_and_conditions.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | template_id | 문서 양식 ID | varchar(36) | 불가 | 1 |  | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 2 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 3 | compiled_id | 현재 Word 작업본 구성 ID | varchar(36) | 허용 |  |  | bda_word_program_compile.compile_id | NULL |  | 현재 Word 작업본 구성 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_word_program_config_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_config_ibfk_2 | compiled_id | bda_word_program_compile | compile_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | template_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| compiled_id | 아니오 | BTREE | compiled_id |
| PRIMARY | 예 | BTREE | template_id |

## 106. Word 출력 프로그램 항목 연결 (bda_word_program_map)

출력 대상 위치와 입력 항목, 조건 및 고정 내용 연결

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `map_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V21__word_program_mapping_and_conditions.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | map_id | 출력 프로그램 항목 연결 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 출력 프로그램 항목 연결 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | target_key | 출력 대상 키 | varchar(64) | 불가 |  | template_id |  | 미지정 |  | 출력 대상 키 |
| 4 | locator_json | 출력 위치 정보 JSON | text | 불가 |  |  |  | 미지정 |  | 출력 위치 정보 JSON. 상세 내부 속성은 해당 서비스의 버전별 구조에 따름 |
| 5 | field_key | 입력 항목 키 | varchar(100) | 허용 |  |  | bda_field_definition.field_key | NULL |  | 입력 항목 키 |
| 6 | rule_id | 출력 조건 규칙 ID | varchar(36) | 허용 |  |  | bda_word_program_rule.rule_id | NULL |  | 출력 조건 규칙 ID |
| 7 | format_code | 출력 서식 코드 | varchar(30) | 불가 |  |  |  | 'TEXT' |  | 출력 서식 코드 |
| 8 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 9 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 10 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 11 | updated_by | 수정자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 수정자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | repeat_source | 반복 출력 값 원천 | varchar(24) | 허용 |  |  |  | NULL |  | 반복 출력 값 원천 |
| 13 | fixed_text | 고정 출력 문구 | varchar(500) | 허용 |  |  |  | NULL |  | 고정 출력 문구 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_word_program_map_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_map_ibfk_2 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_map_ibfk_3 | rule_id | bda_word_program_rule | rule_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_map_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_map_ibfk_5 | updated_by | users | user_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | map_id |  |  |  |  |
| 유일 키 | template_id | template_id, target_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| field_key | 아니오 | BTREE | field_key |
| PRIMARY | 예 | BTREE | map_id |
| rule_id | 아니오 | BTREE | rule_id |
| template_id | 예 | BTREE | template_id, target_key |
| updated_by | 아니오 | BTREE | updated_by |

## 107. Word 출력 프로그램 조건 (bda_word_program_rule)

필드값 또는 코드 선택에 따른 출력 조건 규칙

- 업무 영역: Word 출력
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `rule_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V21__word_program_mapping_and_conditions.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | rule_id | 출력 조건 규칙 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 출력 조건 규칙 ID |
| 2 | template_id | 문서 양식 ID | varchar(36) | 불가 |  | template_id | bda_document_template.template_id | 미지정 |  | 문서 양식 ID |
| 3 | rule_key | 규칙 키 | varchar(50) | 불가 |  | template_id |  | 미지정 |  | 규칙 키 |
| 4 | label | 표시 명칭 | varchar(150) | 불가 |  |  |  | 미지정 |  | 표시 명칭 |
| 5 | rule_kind | 출력 조건 규칙 유형 | varchar(30) | 불가 |  |  |  | 미지정 |  | 출력 조건 규칙 유형 |
| 6 | field_key | 입력 항목 키 | varchar(100) | 불가 |  |  | bda_field_definition.field_key | 미지정 |  | 입력 항목 키 |
| 7 | expected_value | 조건 비교 기준값 | varchar(100) | 불가 |  |  |  | 미지정 |  | 조건 비교 기준값 |
| 8 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 허용 |  |  | bda_analysis_code_group.group_id; bda_analysis_code_item.group_id | NULL |  | 분석 조건 코드 그룹 ID |
| 9 | item_id | 분석 조건 코드 항목 ID | varchar(36) | 허용 |  |  | bda_analysis_code_item.item_id | NULL |  | 분석 조건 코드 항목 ID |
| 10 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 11 | created_by | 등록자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 등록자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 12 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 13 | updated_by | 수정자 ID | varchar(50) | 허용 |  |  | users.user_id | NULL |  | 수정자 ID. FK 선언 여부는 별도 참조 정보 기준 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 외래 키 | bda_word_program_rule_ibfk_1 | template_id | bda_document_template | template_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_rule_ibfk_2 | field_key | bda_field_definition | field_key | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_rule_ibfk_3 | group_id | bda_analysis_code_group | group_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_rule_ibfk_4 | created_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_rule_ibfk_5 | updated_by | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | bda_word_program_rule_ibfk_6 | group_id, item_id | bda_analysis_code_item | group_id, item_id | RESTRICT | RESTRICT |
| 기본 키 | PRIMARY | rule_id |  |  |  |  |
| 유일 키 | template_id | template_id, rule_key |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| created_by | 아니오 | BTREE | created_by |
| field_key | 아니오 | BTREE | field_key |
| group_id | 아니오 | BTREE | group_id, item_id |
| PRIMARY | 예 | BTREE | rule_id |
| template_id | 예 | BTREE | template_id, rule_key |
| updated_by | 아니오 | BTREE | updated_by |

## 108. DB 스키마 변경 이력 (flyway_schema_history)

Flyway가 적용한 마이그레이션 순서와 버전 및 성공 여부

- 업무 영역: 시스템 운영
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `installed_rank`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `Flyway 관리 테이블` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | installed_rank | 마이그레이션 적용 순번 | int(11) | 불가 | 1 |  |  | 미지정 |  | 마이그레이션 적용 순번 |
| 2 | version | 스키마 버전 | varchar(50) | 허용 |  |  |  | NULL |  | 스키마 버전 |
| 3 | description | 설명 | varchar(200) | 불가 |  |  |  | 미지정 |  | 설명 |
| 4 | type | 마이그레이션 유형 | varchar(20) | 불가 |  |  |  | 미지정 |  | 마이그레이션 유형 |
| 5 | script | 마이그레이션 파일명 | varchar(1000) | 불가 |  |  |  | 미지정 |  | 마이그레이션 파일명 |
| 6 | checksum | 검증 합계 | int(11) | 허용 |  |  |  | NULL |  | 검증 합계 |
| 7 | installed_by | 마이그레이션 실행 계정 | varchar(100) | 불가 |  |  |  | 미지정 |  | 마이그레이션 실행 계정 |
| 8 | installed_on | 마이그레이션 적용 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 마이그레이션 적용 일시 |
| 9 | execution_time | 실행 소요 시간 밀리초 | int(11) | 불가 |  |  |  | 미지정 |  | 실행 소요 시간 밀리초 |
| 10 | success | 마이그레이션 성공 여부 | tinyint(1) | 불가 |  |  |  | 미지정 |  | 마이그레이션 성공 여부 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | installed_rank |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| flyway_schema_history_s_idx | 아니오 | BTREE | success |
| PRIMARY | 예 | BTREE | installed_rank |

## 109. 시스템 관리 작업 잠금 (management_lock)

권한 등 관리 변경의 동시 처리를 직렬화하는 잠금 행

- 업무 영역: 시스템 운영
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `lock_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | lock_id | 관리 잠금 ID | int(11) | 불가 | 1 |  |  | 미지정 |  | 관리 잠금 ID |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | lock_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | lock_id |

## 110. 사용자 서명 상태 (signature_state_types)

등록 서명 자산의 상태 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `state`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | state | 서명 상태 코드 | varchar(12) | 불가 | 1 |  |  | 미지정 |  | 서명 상태 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | state |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | state |

## 111. 사용자 접속 이력 (system_access_logs)

로그인 및 메뉴 접근의 요청, 결과와 접속 환경

- 업무 영역: 시스템 운영
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `log_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | log_id | 접속 이력 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 접속 이력 ID |
| 2 | user_id | 사용자 ID | varchar(50) | 불가 |  |  |  | 미지정 |  | 사용자 ID |
| 3 | event_type | 사건 유형 | varchar(30) | 불가 |  |  |  | 미지정 |  | 사건 유형 |
| 4 | path | 요청 경로 | varchar(180) | 불가 |  |  |  | 미지정 |  | 요청 경로 |
| 5 | http_status | HTTP 응답 상태 코드 | int(11) | 불가 |  |  |  | 미지정 |  | HTTP 응답 상태 코드 |
| 6 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 7 | menu_name | 메뉴명 | varchar(80) | 불가 |  |  |  | '' |  | 메뉴명 |
| 8 | request_method | HTTP 요청 방식 | varchar(10) | 불가 |  |  |  | '' |  | HTTP 요청 방식 |
| 9 | result | 처리 결과 | varchar(12) | 불가 |  |  |  | '' |  | 처리 결과 |
| 10 | client_ip | 접속 IP 주소 | varchar(64) | 불가 |  |  |  | '' |  | 접속 IP 주소 |
| 11 | user_agent | 브라우저 식별 정보 | varchar(500) | 불가 |  |  |  | '' |  | 브라우저 식별 정보 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | log_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| ix_access_created_id | 아니오 | BTREE | created_at, log_id |
| ix_access_event_result | 아니오 | BTREE | event_type, result |
| ix_access_user_created | 아니오 | BTREE | user_id, created_at |
| PRIMARY | 예 | BTREE | log_id |

## 112. 메뉴 작업 유형 (system_action_types)

조회, 등록수정, 삭제, 업로드 및 다운로드 권한 구분

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `action_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | action_code | 작업 유형 코드 | varchar(12) | 불가 | 1 |  |  | 미지정 |  | 작업 유형 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | action_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | action_code |

## 113. 공통 코드 (system_codes)

운영 공통 코드의 그룹과 항목. UNIT는 과제 코드로 이전됨

- 업무 영역: 시스템 운영
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `code_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | code_id | 공통 코드 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 공통 코드 ID |
| 2 | group_code | 공통 코드 그룹 코드 | varchar(40) | 불가 |  | group_code |  | 미지정 |  | 공통 코드 그룹 코드 |
| 3 | group_name | 공통 코드 그룹명 | varchar(80) | 불가 |  |  |  | 미지정 |  | 공통 코드 그룹명 |
| 4 | code_value | 코드값 | varchar(40) | 불가 |  | group_code |  | 미지정 |  | 코드값 |
| 5 | code_name | 코드명 | varchar(100) | 불가 |  |  |  | 미지정 |  | 코드명 |
| 6 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 0 |  | 표시 순서 |
| 7 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 8 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | group_code | group_code, code_value |  |  |  |  |
| 기본 키 | PRIMARY | code_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| group_code | 예 | BTREE | group_code, code_value |
| PRIMARY | 예 | BTREE | code_id |

## 114. 시스템 메뉴 (system_menus)

대메뉴 분류, 경로, 요구 역할 및 표시 설정

- 업무 영역: 시스템 운영
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `menu_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | menu_id | 메뉴 ID | varchar(30) | 불가 | 1 |  |  | 미지정 |  | 메뉴 ID |
| 2 | menu_name | 메뉴명 | varchar(80) | 불가 |  |  |  | 미지정 |  | 메뉴명 |
| 3 | menu_url | 메뉴 경로 | varchar(150) | 불가 |  | menu_url |  | 미지정 |  | 메뉴 경로 |
| 4 | required_role | 기본 요구 역할 | varchar(30) | 불가 |  |  |  | 미지정 |  | 기본 요구 역할 |
| 5 | sort_order | 표시 순서 | int(11) | 불가 |  |  |  | 미지정 |  | 표시 순서 |
| 6 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 7 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 8 | menu_group | 대메뉴 분류 | varchar(40) | 불가 |  |  |  | '시스템 관리' |  | 대메뉴 분류 |
| 9 | icon | 메뉴 아이콘 키 | varchar(20) | 불가 |  |  |  | '◫' |  | 메뉴 아이콘 키 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 유일 키 | menu_url | menu_url |  |  |  |  |
| 기본 키 | PRIMARY | menu_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| menu_url | 예 | BTREE | menu_url |
| PRIMARY | 예 | BTREE | menu_id |

## 115. 공지사항 (system_notices)

공지 제목과 본문, 게시 기간, 상단 고정 및 팝업 설정

- 업무 영역: 시스템 운영
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `notice_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | notice_id | 공지사항 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 공지사항 ID |
| 2 | title | 공지 제목 | varchar(200) | 불가 |  |  |  | 미지정 |  | 공지 제목 |
| 3 | content | 공지 본문 | text | 불가 |  |  |  | 미지정 |  | 공지 본문 |
| 4 | author_id | 작성자 ID | varchar(50) | 불가 |  |  | users.user_id | 미지정 |  | 작성자 ID. FK 선언 여부는 별도 참조 정보 기준 |
| 5 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 6 | start_date | 게시 시작일 | date | 불가 |  |  |  | 미지정 |  | 게시 시작일 |
| 7 | end_date | 게시 종료일 | date | 허용 |  |  |  | NULL |  | 게시 종료일 |
| 8 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 9 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 10 | is_pinned | 공지 상단 고정 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 공지 목록에서 상단 우선 정렬. 대시보드 팝업 설정과 별개 |
| 11 | is_popup | 대시보드 팝업 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 대시보드 팝업 표시 설정. 게시 기간 및 활성 조건도 검사 |
| 12 | view_count | 조회 수 | bigint(20) | 불가 |  |  |  | 0 |  | 조회 수 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | notice_id |  |  |  |  |
| 외래 키 | system_notices_ibfk_1 | author_id | users | user_id | RESTRICT | RESTRICT |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| author_id | 아니오 | BTREE | author_id |
| ix_notice_publication | 아니오 | BTREE | is_active, start_date, end_date |
| PRIMARY | 예 | BTREE | notice_id |

## 116. 시스템 역할 (system_role_types)

SYSTEM_ADMIN, ADMIN, AUDITOR 및 USER 등의 역할 코드 사전

- 업무 영역: 기준 코드
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `role_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | role_code | 역할 코드 | varchar(30) | 불가 | 1 |  |  | 미지정 |  | 역할 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | role_code |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | role_code |

## 117. 사용자 (users)

로그인 계정, 성명, 이메일 및 인증과 잠금 상태

- 업무 영역: 사용자 및 권한
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `user_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | user_id | 로그인 아이디 | varchar(50) | 불가 | 1 |  |  | 미지정 |  | 로그인 아이디 |
| 2 | password | 로그인 비밀번호 해시 | varchar(100) | 불가 |  |  |  | 미지정 |  | 비밀번호 원문이 아닌 암호화 해시. 실제 저장 값은 정의서에 포함하지 않음 |
| 3 | user_name | 성명 | varchar(80) | 불가 |  |  |  | 미지정 |  | 성명 |
| 4 | email | 이메일 주소 | varchar(150) | 불가 |  |  |  | 미지정 |  | 이메일 주소 |
| 5 | is_active | 활성 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 활성 여부. MariaDB의 tinyint(1) 물리 표현 사용 |
| 6 | must_change_password | 비밀번호 변경 필요 여부 | tinyint(1) | 불가 |  |  |  | 1 |  | 비밀번호 변경 필요 여부 |
| 7 | row_revision | 행 변경 비교 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 수정 시 비교하는 낙관적 잠금 개정. 업무 문서 버전과 구분 |
| 8 | auth_epoch | 인증 기준 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 인증 기준 개정 번호 |
| 9 | signature_revision | 서명 변경 개정 번호 | bigint(20) | 불가 |  |  |  | 0 |  | 서명 변경 개정 번호 |
| 10 | failed_count | 로그인 실패 횟수 | int(11) | 불가 |  |  |  | 0 |  | 로그인 실패 횟수 |
| 11 | locked_until | 계정 잠금 해제 일시 | timestamp | 허용 |  |  |  | NULL |  | 계정 잠금 해제 일시 |
| 12 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |
| 13 | invitation_pending | 최초 비밀번호 설정 대기 여부 | tinyint(1) | 불가 |  |  |  | 0 |  | 최초 비밀번호 설정 대기 여부 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | user_id |  |  |  |  |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | user_id |

## 118. 사용자 비밀번호 설정 요청 (user_invitations)

가입 또는 초기화 링크의 해시, 용도, 만료 및 발송 상태

- 업무 영역: 사용자 및 권한
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `user_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V3__user_invitations_and_roles.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | user_id | 사용자 ID | varchar(50) | 불가 | 1 |  | users.user_id | 미지정 |  | 사용자 ID |
| 2 | token_hash | 설정 링크 토큰 해시 | varchar(64) | 불가 |  | token_hash |  | 미지정 |  | 메일 링크 토큰의 해시. 원문 토큰을 저장하는 컬럼이 아님 |
| 3 | email | 이메일 주소 | varchar(150) | 불가 |  |  |  | 미지정 |  | 이메일 주소 |
| 4 | auth_epoch | 인증 기준 개정 번호 | bigint(20) | 불가 |  |  |  | 미지정 |  | 인증 기준 개정 번호 |
| 5 | expires_at | 만료 일시 | timestamp | 불가 |  |  |  | 미지정 |  | 만료 일시 |
| 6 | issued_at | 링크 발급 일시 | timestamp | 불가 |  |  |  | 미지정 |  | 링크 발급 일시 |
| 7 | consumed_at | 링크 사용 일시 | timestamp | 허용 |  |  |  | NULL |  | 링크 사용 일시 |
| 8 | delivery_status | 이메일 발송 상태 | varchar(30) | 불가 |  |  |  | 미지정 |  | 이메일 발송 상태 |
| 9 | purpose | 사용 목적 | varchar(20) | 불가 |  |  |  | 'INVITATION' |  | 사용 목적 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | user_id |  |  |  |  |
| 유일 키 | token_hash | token_hash |  |  |  |  |
| 외래 키 | user_invitations_ibfk_1 | user_id | users | user_id | RESTRICT | RESTRICT |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | user_id |
| token_hash | 예 | BTREE | token_hash |

## 119. 사용자별 메뉴 작업 권한 (user_menu_action_permissions)

사용자와 메뉴 및 작업 유형별 명시적 권한

- 업무 영역: 사용자 및 권한
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `user_id, menu_id, action_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | user_id | 사용자 ID | varchar(50) | 불가 | 1 |  | users.user_id | 미지정 |  | 사용자 ID |
| 2 | menu_id | 메뉴 ID | varchar(30) | 불가 | 2 |  | system_menus.menu_id | 미지정 |  | 메뉴 ID |
| 3 | action_code | 작업 유형 코드 | varchar(12) | 불가 | 3 |  | system_action_types.action_code | 미지정 |  | 작업 유형 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | user_id, menu_id, action_code |  |  |  |  |
| 외래 키 | user_menu_action_permissions_ibfk_1 | user_id | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | user_menu_action_permissions_ibfk_2 | menu_id | system_menus | menu_id | RESTRICT | RESTRICT |
| 외래 키 | user_menu_action_permissions_ibfk_3 | action_code | system_action_types | action_code | RESTRICT | RESTRICT |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| action_code | 아니오 | BTREE | action_code |
| menu_id | 아니오 | BTREE | menu_id |
| PRIMARY | 예 | BTREE | user_id, menu_id, action_code |

## 120. 사용자 서명 이미지 버전 (user_signature_versions)

서명 이미지와 크기, 상태 및 등록 사유를 버전별 보존

- 업무 영역: 사용자 및 권한
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `signature_id`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | signature_id | 서명 ID | varchar(36) | 불가 | 1 |  |  | 미지정 |  | 서명 ID |
| 2 | user_id | 사용자 ID | varchar(50) | 불가 |  | user_id | users.user_id | 미지정 |  | 사용자 ID |
| 3 | signature_version | 서명 버전 번호 | bigint(20) | 불가 |  | user_id |  | 미지정 |  | 서명 버전 번호 |
| 4 | image_data | 서명 이미지 바이너리 | blob | 불가 |  |  |  | 미지정 |  | 서명 이미지 바이너리. 바이너리 내용은 정의서에 포함하지 않음 |
| 5 | sha256 | SHA-256 해시 | varchar(64) | 불가 |  |  |  | 미지정 |  | SHA-256 해시. 원천 또는 내용의 무결성 비교에 사용 |
| 6 | width_px | 이미지 너비 픽셀 | int(11) | 불가 |  |  |  | 미지정 |  | 이미지 너비 픽셀 |
| 7 | height_px | 이미지 높이 픽셀 | int(11) | 불가 |  |  |  | 미지정 |  | 이미지 높이 픽셀 |
| 8 | state | 서명 상태 코드 | varchar(12) | 불가 |  |  | signature_state_types.state | 미지정 |  | 서명 상태 코드 |
| 9 | reason | 서명 등록 및 교체 사유 | varchar(300) | 불가 |  |  |  | 미지정 |  | 신규 저장 사유는 서버의 신규저장 정책을 적용하며 수정 사유는 관련 화면에서 입력 |
| 10 | created_at | 등록 일시 | timestamp | 불가 |  |  |  | current_timestamp() |  | 등록 일시 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | signature_id |  |  |  |  |
| 유일 키 | user_id | user_id, signature_version |  |  |  |  |
| 외래 키 | user_signature_versions_ibfk_1 | user_id | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | user_signature_versions_ibfk_2 | state | signature_state_types | state | RESTRICT | RESTRICT |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | signature_id |
| state | 아니오 | BTREE | state |
| user_id | 예 | BTREE | user_id, signature_version |

## 121. 사용자 시스템 역할 연결 (user_system_roles)

사용자에 부여한 시스템 역할

- 업무 영역: 사용자 및 권한
- 개체 구분: 테이블 / 엔진: InnoDB / 정렬 규칙: utf8mb4_unicode_ci
- 기본 키: `user_id, role_code`
- 보호 정책: 일반 테이블
- 최초 생성 근거: `V1__operating_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | user_id | 사용자 ID | varchar(50) | 불가 | 1 |  | users.user_id | 미지정 |  | 사용자 ID |
| 2 | role_code | 역할 코드 | varchar(30) | 불가 | 2 |  | system_role_types.role_code | 미지정 |  | 역할 코드 |

### 키와 참조 관계

| 유형 | 제약명 | 구성 컬럼 순서 | 참조 테이블 | 참조 컬럼 순서 | ON UPDATE | ON DELETE |
| --- | --- | --- | --- | --- | --- | --- |
| 기본 키 | PRIMARY | user_id, role_code |  |  |  |  |
| 외래 키 | user_system_roles_ibfk_1 | user_id | users | user_id | RESTRICT | RESTRICT |
| 외래 키 | user_system_roles_ibfk_2 | role_code | system_role_types | role_code | RESTRICT | RESTRICT |

### 인덱스

| 인덱스명 | 유일 | 방식 | 구성 순서 |
| --- | --- | --- | --- |
| PRIMARY | 예 | BTREE | user_id, role_code |
| role_code | 아니오 | BTREE | role_code |

## 122. 분석 조건 코드 매핑 사용처 조회 (vw_bda_analysis_code_usage)

코드가 필드 및 Word 연결에 사용되는 위치의 조회 뷰

- 업무 영역: 분석 조건 코드
- 개체 구분: 뷰 / 엔진: 해당 없음 / 정렬 규칙: 해당 없음
- 기본 키: `없음`
- 보호 정책: 조회 뷰
- 최초 생성 근거: `V14__analysis_condition_trial_foundation.sql` (후속 변경을 포함한 실제 DB 기준)

| 순번 | 물리 컬럼명 | 한글 컬럼명 | 자료형 | NULL 허용 | PK 순서 | 유일 제약 | FK 참조 | 기본값 | 추가 속성 | 설명 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | group_id | 분석 조건 코드 그룹 ID | varchar(36) | 불가 |  |  |  | '' |  | 분석 조건 코드 그룹 ID |
| 2 | group_key | 분석 조건 코드 그룹 키 | varchar(40) | 불가 |  |  |  | '' |  | 분석 조건 코드 그룹 키 |
| 3 | field_key | 입력 항목 키 | varchar(100) | 허용 |  |  |  | NULL |  | 입력 항목 키 |
| 4 | template_id | 문서 양식 ID | varchar(36) | 불가 |  |  |  | '' |  | 문서 양식 ID |
| 5 | section_id | 표지 및 목차 ID | varchar(36) | 허용 |  |  |  | NULL |  | 표지 및 목차 ID |
| 6 | block_id | 문단 및 표 ID | varchar(36) | 허용 |  |  |  | NULL |  | 문단 및 표 ID |
| 7 | binding_id | 출력 위치 연결 ID | varchar(36) | 허용 |  |  |  | NULL |  | 출력 위치 연결 ID |
| 8 | usage_kind | 매핑 사용처 구분 | varchar(12) | 불가 |  |  |  | '' |  | 매핑 사용처 구분 |


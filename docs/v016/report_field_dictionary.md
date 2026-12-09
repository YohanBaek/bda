# MVR 보고서 필드 사전 · P1 증분

2026-12-01. 물리 테이블은 `bda_report_field`다. 기존 MVP `bda_field_definition`과 별도 이름 공간을 사용하며 원천·실제값·결과값을 구분한다. 숫자/단위·반복 결과·계산은 이번 사전에 임의로 추가하지 않는다.

| Canonical key | 표시 이름 | 형식 | 소유/출처 | 비교할 보고서 실제 항목 |
|---|---|---|---|---|
| planned.study_no | 계획서 MV 과제번호 | TEXT | IMPORT_PLAN | — |
| planned.analyte | 계획서 분석물질명 | TEXT | IMPORT_PLAN | — |
| planned.facility | 계획서 분석기관 | TEXT | IMPORT_PLAN | — |
| planned.sponsor | 계획서 의뢰사 | TEXT | IMPORT_PLAN | — |
| planned.analysis_lead | 계획서 분석책임자 | TEXT | IMPORT_PLAN | — |
| planned.analysis_start | 계획서 분석 개시 예정일 | DATE | IMPORT_PLAN | analysis_start_actual |
| planned.experiment_start | 계획서 실험 개시 예정일 | DATE | IMPORT_PLAN | experiment_start_actual |
| planned.experiment_end | 계획서 실험 종료 예정일 | DATE | IMPORT_PLAN | experiment_end_actual |
| planned.analysis_end | 계획서 분석 종료 예정일 | DATE | IMPORT_PLAN | analysis_end_actual |
| analysis_start_actual | 보고서 분석 개시일 (실제) | DATE | REPORT_INPUT | — |
| experiment_start_actual | 보고서 실험 개시일 (실제) | DATE | REPORT_INPUT | — |
| experiment_end_actual | 보고서 실험 종료일 (실제) | DATE | REPORT_INPUT | — |
| analysis_end_actual | 보고서 분석 종료일 (실제) | DATE | REPORT_INPUT | — |
| conclusion | 보고서 결론 초안 | TEXT | REPORT_INPUT | — |
| deviation | 보고서 계획 대비 변경·일탈 | TEXT | REPORT_INPUT | — |
| notes | 보고서 작성 비고 | TEXT | REPORT_INPUT | — |
| result.qc_summary | QC 요약 연계 준비 | TEXT | RESULT_FILE | — |

계획값은 읽기 전용이고 실제값의 기본값으로 복사하지 않는다. 현재 가져오기는 VALUE/같은 형식/IDENTITY/COPY_AS_PLANNED만 허용한다. UNSET·NOT_APPLICABLE의 정책 불일치, 계산·형식 변환은 검토 필요로 남긴다. 결과 항목은 검증된 데이터셋 기능이 연결되기 전에는 값을 생성하지 않는다.

각 IMPORT_PLAN 값에는 sourceId·snapshotId/hash·sourceHash·sourceFieldKey·sourceValueRevision·mappingId/hash를 보존한다. 원천 스냅샷에 보존된 코드/마스터 개정은 현재 테이블 값과 섞지 않는다. 필드 사전 확장과 공식 mapping set 승인은 후속 단계다.

V29 추가: `result.observations`는 COLLECTION/RESULT_FILE 형식의 검증 결과 행 목록이다. 값 본문을 수동 편집하지 않고 불변 dataset/profile/source/mapping ID·해시를 참조한다. 기존 result.qc_summary는 문자 한 셀을 그대로 연결하는 경로를 유지한다.

# 계획서 원천·보고서 매핑 API 계약

2026-12-01. 모든 쓰기는 인증·CSRF와 서버 권한/과제 소속을 검사한다. 사용자가 전달한 상태·원천 해시·승인자·역할을 승인 근거로 사용하지 않는다.

| 경로 | 기능 | 권한/조건 |
|---|---|---|
| GET /studies/documents/{id}/plan-sources | 입력 기준 선택·확정 가능 항목·원천 이력 | studies VIEW + 같은 과제 접근 + MV/MVP |
| POST /studies/documents/{id}/plan-sources | snapshot·selected[]·reason·acknowledged로 선택 범위 내부 확정 | studies WRITE + SYSTEM_ADMIN; 고정된 목차 확인/값/원본/매핑 검사; TEST_ONLY |
| POST /studies/plan-sources/{id}/invalidate | 원천 무효화 이벤트 | studies WRITE + SYSTEM_ADMIN + 과제 접근 + 사유 |
| GET/POST /admin/document-mappings/report-fields | 3레이어 연결 목록/개정 저장 | 기존 document-mappings VIEW/WRITE; 양식 유형·대상 필드 소유·형식·개정 CAS |
| GET /studies/{study}/mvr/plan-data | 같은 MV의 시험 원천 선택 패널 | studies VIEW + MV 접근 |
| POST /studies/{study}/mvr/plan-data | sourceId·revision으로 미리보기 기록 생성 | studies WRITE + MV 접근 + 작성 준비 저장/양식 고정 + 단일 원천 적격 정책 |
| GET /studies/{study}/mvr/plan-data/{preview} | 선택 항목·차이·건수 | 본인 미리보기 + 같은 MV/준비 초안 |
| POST /studies/{study}/mvr/plan-data/{preview} | selected[]·replaced[]·reason·acknowledged로 적용 | 본인 미리보기 + WRITE + 최신 보고서/원천/매핑/해시·15분 유효기간 + 항목별 변경 확인 |
| GET /studies/{study}/mvr/plan-data-history/{batch} | 불변 배치 JSON | studies VIEW + 같은 MV/준비 초안 |
| POST /studies/{study}/mvr/plan-import | 운영 계획서 승계 | 기존 경로 보존, 현재 409 MVP_APPROVAL_REQUIRED·releaseAllowed=false |

가져오기 미리보기 ID가 멱등 키다. 적용 트랜잭션은 MV 행 잠금과 보고서 row_revision CAS를 사용하고, 성공 배치의 선택/교체 확인/사유 fingerprint가 같은 재시도만 기존 결과를 반환한다. 다른 내용의 재시도·만료·새 보고서 개정·원천 무효화·미확정 값은 409다. 권한 없음은 403, 잘못된 대상은 400/404이며 실패한 쓰기는 부분 반영하지 않는다.

운영 경로는 `ApprovedPlanEligibility.isEligibleApprovedPlanSource(actor, sourceId, reportStudyId, reportDocType, effectiveAt)`로 통합한다. 현재 P1 원천은 evaluate(TEST_ONLY)만 적격일 수 있으며 OPERATIONAL은 항상 거부한다. 전체 내부 승인 증적 어댑터와 QA 검증 레거시 원천은 후속 구현 전까지 fallback하지 않는다.

`bda_report_map_revision`은 layer별 content/hash와 양식/hash를 고정한다. FILE/WORD 후보와 PLAN 연결을 같은 locator에 저장하지 않는다. 이 CSV 카탈로그는 업무 검토를 위한 **미등록 후보**이며 DB 매핑으로 자동 적재하지 않는다. B/C 후보의 실제 결과 검증·SDT 점검과 mapping set 승인은 별도 단계다.

## V29/V30 결과 원천·시험용 Word API

위의 후보 등록 단계에 더해 다음 경로를 구현했다. mapping set의 정식 승인과 운영 발행은 계속 후속 범위다. 모든 조회는 `Cache-Control: no-store`, 모든 쓰기는 CSRF·서버 권한 검사를 적용한다.

| 경로 | 기능 | 권한/조건 |
|---|---|---|
| GET/POST /studies/{study}/mvr/results | 원본 목록/등록 | studies VIEW/WRITE + 같은 MV 접근 + 작성 준비/양식 고정; 2MB XLSX/XLS/UTF-8 CSV |
| GET /studies/{study}/mvr/results/{id} | typed 셀 조회 | VIEW + 같은 보고서 원본; 시트·시작 행 지정 |
| GET /studies/{study}/mvr/results/{id}/original | 원본 다운로드 | VIEW + 같은 보고서 원본 + SHA-256 확인 |
| POST /studies/{study}/mvr/results/{id}/validate | 명시적 셀/열 검사 | WRITE + 현재 MV 과제번호 + 단위 개정; 수식·오류·누락 차단 |
| POST /studies/{study}/mvr/results/{id}/invalidate | 원천 무효화 사건 | WRITE + SYSTEM_ADMIN + 사유; 과거 기록 보존 |
| GET /studies/{study}/mvr/datasets/{id} | 검사·오류·결과 행 | VIEW + 같은 MV/보고서; 50행씩 조회 |
| POST /studies/{study}/mvr/datasets/{id}/verify | 시험용 원본 확인 | WRITE + SYSTEM_ADMIN + 사유/명시적 확인; 공식 결과 승인이 아님 |
| POST /studies/{study}/mvr/datasets/{id}/apply | 결과 항목에 연결 | WRITE + 확인된 유효 원천 + 정확한 SOURCE_FILE_TO_REPORT + 현재 보고서 개정/교체 확인/요청 키 |
| GET/POST /admin/document-mappings/report-word/{id} | 실제 SDT/표 검사 이력/실행 | document-mappings VIEW/WRITE + MVR 양식·REPORT_TO_WORD 개정 |
| GET/POST /studies/{study}/mvr/word-output | 이력/부분 시험 출력 | VIEW/WRITE + 현재 체크포인트·안전한 양식·검사 통과·유효 원천; 최대 200행 |
| GET /studies/{study}/mvr/word-output/{id} | 과거 출력 다운로드 | VIEW + 같은 MV/보고서 + 저장 객체 해시 |
| GET /studies/{study}/mvr/word-output/{id}/manifest | 출처·해시 명세 | VIEW + 같은 MV/보고서 + 명세 해시 |

결과 적용의 UUID 요청 키와 내용 fingerprint가 같을 때만 같은 성공 기록을 반환한다. MV 잠금·보고서 개정 CAS·체크포인트·사용 이력·감사를 한 트랜잭션으로 처리한다. 단위 변경·과제번호 변경·원천 무효화는 확인/적용/새 Word 생성을 차단하며 과거 파일 열람은 유지한다. 생성 manifest는 `PARTIAL_REPORT_PREVIEW_TEST_ONLY`, `businessApproved=false`, `renderVerified=false`, `tocUpdated=false`를 고정한다. 격리 원본을 우회하지 않는다.

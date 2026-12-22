## 17. 실 DB·첨부 파일 검토 부록

이 부록의 실제 DB 정보는 SELECT로 읽은 스키마·설정 메타데이터와 건수 집계다. 원본 사용자·과제·문서 입력 행을 복사하지 않았다. 별도의 SQL DDL·데이터 수정·매핑 확정은 수행하지 않았다.

### 17.1 MariaDB 직접 확인 방식

로컬 설정의 JDBC 대상이 로컬 호스트의 bda 스키마인지 검사한 뒤 연결했고, JDBC read-only와 `START TRANSACTION READ ONLY`를 적용했다. 세션 `transaction_read_only=1`을 확인했다. 모든 조사 SQL은 SELECT로 제한하고 종료 때 rollback했다. 앱이나 Flyway migration을 실행하지 않았다. 초기 조회는 제한시간을 초과했으나 스키마를 리터럴 `bda`로 한정한 재조회가 완료되었다. 연결·권한 관련 오류에는 계정·비밀번호·접속 문자열을 출력하지 않았다.

실 DB 원천 파일은 `live_mariadb_schema_evidence.json`, 격리 migration 근거는 `final_schema_evidence.json`, 첨부 구조·해시는 `uiux_template_evidence.json`, 문서 완전성 검사는 `final_definition_validation.json`이다. 이들 보조 파일 없이도 주요 내용·전체 테이블·필드·규칙·AC는 본 문서에서 읽을 수 있다.

### 17.2 UI/UX 후속 수용 기준

| 시험 | 확인 절차·기대 결과 |
|---|---|
| 목록·등록 | 동일 목록에서 검색·상태 확인→등록 Modal→유형→적격 양식→기본정보→직접 작성. workspace 추가 경유·빈 Draft 자동 생성 없음 |
| 후보와 적격성 | DRAFT·매핑 미완료·비활성·다른 유형·위조 template ID를 운영 적격성 검사에서 거부. 시험용은 명확히 표시 |
| 일반 작성 | 목차+입력 2영역. 다른 항목 선택·저장·실패 후 스크롤·선택 위치·입력값 유지. 강제 Stepper 제거 |
| 담당자·일정 | 같은 화면의 Modal/Drawer에서 scope 검증·저장·취소. 새 브라우저 탭 생성 없이 원화면 개정·영향 갱신 |
| 저장·경합 | 진행 중/저장됨/실패/미저장 상태 구분. 409/422/401/403·네트워크·중복 클릭에서 입력 보존, 성공 오인 없음 |
| 관리자 4탭 | 기본정보→매핑→확정 필요→버전 자유 이동. 검색·필터·후보/기술 의미·원천·카탈로그·95위치 정확한 진행률 |
| 매핑 버전 | 역할이 같은 필드만 전파. 새 양식의 추가·삭제·위치/역할 변경을 구분하고 자동 승인하지 않음 |
| 표·자원 | 선택 0/1/N행·정렬·수정·제외·재선택을 실제 Word 4열 표에 검증. 원본 예시 행 수에 고정하지 않음 |
| 미리보기 | 원본/생성본 명확히 구분. Drawer에서 실제 렌더·페이지 이동·입력 위치 하이라이트. hash·revision 일치와 오래된 미리보기 경고 |
| 문서 전환 | 동일 Project 계획/보고서 탭, 원천 버전/승인 표시·목차 위치 복원, 다른 Project/Study 유출 없음 |
| 접근성 | Tab/Shift+Tab/Escape, dialog focus trap·원버튼 복귀, tablist 방향키·aria, 좁은 화면/200% 확대·가로 스크롤 |
| 보안·감사 | 클라이언트 버튼 숨김과 별개 서버 권한 검증, CSRF·scope·원천 고정·저장/거부/다운로드 감사. 시안의 역할 스위치·메모리 값 미사용 |

### 17.3 재현 가능한 읽기 전용 확인 SQL 예시

다음 SQL은 후속 담당자가 대상 스키마를 확인하고 읽기 전용 세션에서 사용할 예시다. 계정 생성·권한 수정·실 데이터 복구·초기화 SQL이 아니다. 필요한 경우 메타데이터 조회 권한이 있는 별도 읽기 전용 계정으로 실행한다. 실제 개인정보 SELECT는 포함하지 않았다.

```sql
START TRANSACTION READ ONLY;
SELECT VERSION() AS server_version, @@session.tx_read_only AS transaction_read_only;
SELECT version, type, success
FROM bda.flyway_schema_history ORDER BY installed_rank;
SELECT table_name, column_name, ordinal_position, column_type,
       is_nullable, column_default, extra, column_comment
FROM information_schema.columns
WHERE table_schema='bda' ORDER BY table_name, ordinal_position;
SELECT table_name, constraint_name, referenced_table_name, update_rule, delete_rule
FROM information_schema.referential_constraints WHERE constraint_schema='bda';
SELECT trigger_name, event_object_table, action_timing, event_manipulation
FROM information_schema.triggers WHERE trigger_schema='bda';
SELECT privilege_type, is_grantable
FROM information_schema.user_privileges
WHERE grantee=CONCAT(CHAR(39),REPLACE(CURRENT_USER(),'@',
             CONCAT(CHAR(39),'@',CHAR(39))),CHAR(39));
SELECT t.template_revision,t.contract_version,t.status,t.sha256,
       o.status AS mapping_status,COUNT(o.occurrence_id) AS occurrence_count
FROM bda.bda_document_template t
LEFT JOIN bda.bda_template_marker_occurrence o ON o.template_id=t.template_id
GROUP BY t.template_id,t.template_revision,t.contract_version,t.status,t.sha256,o.status;
SELECT value_type,COUNT(*) AS field_count
FROM bda.bda_field_definition GROUP BY value_type;
ROLLBACK;
```

`GRANT SELECT, INSERT` 문구가 H2 전용 코드에 있다는 사실과 실제 MariaDB 유효 권한을 구별해야 한다. 전역 UPDATE/DELETE 권한이 있으면 개별 테이블에서 SELECT/INSERT만 부여해도 그것만으로 상위 권한이 제거되지 않는다. 이번에 확인된 권한은 **직접 접속에 사용한 설정 계정**의 권한이며, 실행 중 BDA 프로세스가 다른 환경변수로 다른 계정을 사용하고 있는지까지 확인한 것은 아니다.

### 17.4 C1~C15 요청 정보의 수록 위치

| 첨부의 보완 항목 | 본 문서 위치 | 결과 |
|---|---|---|
| C1 전체 필드 사전 | §9 | 실제 206개, 초기 118개 및 migration 구분 |
| C2 원천 규칙 | §10 | 현재 40개 전체 속성·관계·별칭 |
| C3 H2 가드 | §4·§11 | 실제 MariaDB 75트리거 SQL + H2 74가드 비교 |
| C4 DB 계정 권한 | §1·§4·§17 | 실제 전역 과도 권한 확인, 변경하지 않음 |
| C5 DB 조회 | §8·§17 | 실 스키마와 readonly 예시. 날짜 업무값 미노출 |
| C6 개념/물리명 차이 | §3·§8 | 현행 물리 정의 전체, v0.7.3 정본 미제공 한계 |
| C7 승인 파일 보관 | §4·§7.2 | 현재 hash only, 4대안과 후속 제안 |
| C8 작성/양식 정리 | §6·§7.6 | canonical·legacy 공존·중복 경로 정리 계획 |
| C9 협의 미결 | §7.5 | 각 항목 현행·결정·충돌 |
| C10 조건부 Word | §5·§7.5 | 병용약·온도 위치와 새 양식 버전 필요 |
| C11 G4-b | §7.3 | 공식 원천 고정·미리보기/확정 분리·원자성 설계안 |
| C12 G4-c | §7.4 | 검색·전후비교·내보내기·권한·감사 설계안 |
| C13 G5 | §7.1·§7.6·§14 | UAT·QA·운영 인계·전체 AC·후속 SAP/SAR |
| C14 시험 준비 | §7.6·§17.2 | 역할별 E2E·거부·경합 시험 계획. 실제 계정/과제 미생성 |
| C15 PDF | §7.6 | 변환 선택지·검수·정책. 변환 엔진 미설치 |


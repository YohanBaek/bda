# MV 작업공간과 작성 준비 계약

`bda_project.project_id`가 작업공간 ID다. 기존 `bda_study.study_id`를 분석 수행단위 ID로 재사용한다. `study_no`는 화면용 수행 번호이며 과제 관리번호·보고서 번호와 다르다. 신규 MV는 프로젝트 안에서 생성하며 `analysis_kind=METHOD_VALIDATION`이면 서비스·DB CHECK가 project_id를 필수로 한다. 기존 행은 UNCLASSIFIED/NULL 상태로 유지한다. MV와 무관한 기존 문서나 SAP/SAR를 자동 편입하지 않는다.

| 화면/기능 | 경로 | 권한·저장 계약 |
|---|---|---|
| 작업공간 목록·등록 | `/studies/workspaces`, `/studies/workspaces/new` | studies VIEW/WRITE, 목록 25건 |
| 과제 상세 | `/studies/workspaces/{project}` | 생성자·해당 MV 접근자·SYSTEM_ADMIN만 조회. MV 목록도 기존 과제 접근 범위로 제한 |
| 신규 MV | `/studies/workspaces/{project}/mv/new`, POST `.../mv` | 작업공간 등록자 또는 SYSTEM_ADMIN + studies WRITE. Study No.는 수동 입력·고유성 검사 |
| 기존 과제 연결 | POST `/studies/workspaces/{project}/link` | 등록자/SYSTEM_ADMIN, 과제 접근권한, 현재 개정, 미분류·진행 상태 검사. 연결 사유 신규저장 |
| 기존 MVP | `/studies/{study}` | 기존 입력·기관/담당자·문서 기능 유지. 연결된 작업공간과 MVR 작성 준비 링크 표시 |
| MVR 작성 준비 | `/studies/{study}/mvr` | 같은 MV 컨텍스트, 단계/목차/검색을 URL에 보존. 비선형 1~5단계 탐색 |
| 명시적 임시저장 | POST `/studies/{study}/mvr/checkpoints` | studies WRITE와 과제 접근, revision CAS, 첫 저장 신규저장·수정 사유 필수. 데이터/감사/체크포인트 원자 저장 |
| 충돌 | 동일 임시저장 API | 409 DOCUMENT_REVISION_CONFLICT와 권한 범위 내 서버 값. 입력한 내 값 유지, 비교 후 명시적 재저장 |
| 계획서 승계 | POST `/studies/{study}/mvr/plan-import` | 현재는 MVP_APPROVAL_REQUIRED 409와 차단 감사. 클라이언트의 승인 상태·source_kind로 활성화 불가 |

MVR의 `bda_mvr_draft`는 **PREPARATION_ONLY**이며 기존 `bda_study_document`에 MVR 운영 문서를 생성하지 않는다. 단일 MV에 작성 준비 1건을 두고 명시적 임시저장마다 draft/checkpoint 개정·변경자·UTC·해시를 남긴다. 향후 공식 보고서 문서/버전 승격은 검토된 별도 마이그레이션과 승인 원천 정책을 통해 구현한다. 체크포인트는 DB UPDATE/DELETE 트리거 및 runtime SELECT/INSERT 권한으로 보호한다.

격리 양식도 파일을 실행하거나 외부 링크를 열지 않는 읽기 전용 구조 인벤토리는 가능하다. UI는 QUARANTINED와 출력 불가를 표시한다. 이 참조를 CLEARED/승인 템플릿으로 취급하거나 운영 생성에 사용할 수 없다.

저장 중 추가 입력은 저장 후에도 변경사항으로 남긴다. 충돌 시 서버에서만 변경된 값은 보존하고 겹친 수정은 비교 후 사용자가 선택한다. 서버 값 사용은 명시적 교체이며 내 값 유지도 자동 저장하지 않는다. 업무 입력값을 웹스토리지에 저장하지 않는다. 자동저장·오프라인 저장·공식 발행은 제공하지 않는다.

# v0.7 보존·대체·정리 판정 초안

기준일 2026-11-24. 이 파일은 삭제·비활성화 승인 기록이 아니다. 실제 행 수와 FK는 같은 폴더의 CSV 및 dependency_matrix.md에 기록한다.

| 실제 경로 / 식별자 | 판정 | 이번 처리 | 최종 정리 조건 |
|---|---|---|---|
| `src/main/java/com/ibc/bda/config/`, foundation 계정·초대·메일·권한·공지·코드 서비스 | KEEP | 기존 경로·보안 유지. 문서 공통 값/UNIT의 감사·영향 연계만 추가 | 정리 대상 아님 |
| `src/main/java/com/ibc/bda/ai/`, `ba_ai_*` | KEEP | 변경·재가져오기·외부 호출 없음 | 정리 대상 아님 |
| `users`, `user_system_roles`, `system_menus`, `user_menu_action_permissions`, `system_codes` | KEEP | 고정 문서 메뉴 그룹 이동, 매핑 메뉴 및 UNIT 논리 그룹 확장 | 기존 행의 일괄 삭제 금지 |
| `ba_audit_events`, `system_access_logs`, `user_signature_versions` | PRESERVE | 기존 이력·서명 보존. 새 변경/영향 테이블은 기존 감사 이벤트를 FK로 참조 | QA/보존 정책과 별도 변경관리 |
| `document/DocumentService.java`, `common/controller/DocumentController.java`, `templates/documents/{study,studies,document}.html` | REUSE / REPLACE 후보 | 권위 입력과 과제 접근 제어는 재사용. 새 목차 입력 화면을 추가하고 기존 입력의 영향 전파를 연결 | 신규 기능 검증 후 별도 cutover 승인 |
| `document/TemplateCatalog.java`, `DocxInspector.java`, `bda_storage_object`, `bda_document_template` | REUSE / PRESERVE | 원본·검사·버전·해시를 재사용. 원본 변경 없음 | 원본 기록을 개발 편의상 제거하지 않음 |
| `bda_template_section`, `bda_template_binding` | EXPAND | V8에서 scope/계층/의미키/블록·필드 관계를 확장. 이전 매핑 행 유지 | 이전 매핑 이관 검증 후 별도 결정 |
| `bda_study`, `bda_study_*`, `bda_document_snapshot` | RECONCILE / PRESERVE | 중복 과제·인증 사용자 테이블을 만들지 않음. 과거 스냅샷 해시 보존 | 행별 업무/개발 데이터 분류 및 보존 승인 |
| `bda_unit` / `system_codes`의 `UNIT` | RECONCILE | system_codes는 단위 코드/표시의 권위 원천, bda_unit은 차원·환산·승인 버전 속성 | UNIT 승인 정책 후 편집/환산 활성 범위 확정 |
| 새 `DocumentAutomationService`, `OutlineCatalog`, `DocxOutlineExtractor`, `/admin/document-mappings` | ADD | 본문·표지·공통 필드·의존성·3상태·원자적 감사 구현 | 후속 앵커/전체 Word 검증 전에는 후보/초안으로 사용 |

현재 삭제 확정된 코드·테이블·데이터는 **0건**이다. 기존 CRUD의 정상 수정 동작과 retirement 목적 데이터 삭제는 구분한다.
기존 업무 라우트는 유지한다. 새 목차 화면은 `bda.document-automation.enabled`로 제어한다.

공유 마스터의 재사용, 추가 DDL, 메뉴 그룹 이동은 이번 개발 범위이며 원본·전자기록 정리를 수반하지 않는다.
Git 태그·V7 시점의 일관된 전체 백업·복구 리허설은 확보/승인 전이다. 현재 소스 매니페스트를 과거 버전 복원 백업으로 주장하지 않는다.

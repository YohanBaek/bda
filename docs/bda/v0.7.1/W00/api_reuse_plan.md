# W00 API·라우트 재사용 계획

기존 controller annotation을 정적으로 대조했다(전체 색인 technical_inventory.json). 아래 URL은 현행 source 또는 **승인 전 목표 계약**이며 새 endpoint를 등록하지 않았다. API를 호출해 실 DB/UI 결과를 확인하지 않았다. §8의 경로는 후보이므로 기존 service를 중복 신설하지 않는 통합안을 제안한다.

| 기능 | 현행 source route / service | canonical·호환 제안 / gate |
|---|---|---|
| 과제 등록·조회 옵션 | POST /api/bda/projects; /check-study-no, /options; ProjectRegistryController/Registry | 기존 /api/bda/projects 재사용. 승인 template를 입력받아 Project+Study+Draft+audit atomic create로 확장(G2). 기존 workspace save도 같은 service로 위임 |
| 담당자·일정 | /api/bda/projects/{id}/personnel, /schedule 및 /users; ProjectOperationsController | existing canonical 유지. 코드/현직자·sameProject·revision 보완; 쓰기 계약은 기존 Project 저장과 중복 서비스 없이 보강(G2) |
| 템플릿 표식 조사 | GET /admin/document-templates/{id}/markers(.json); TemplateMarkerController | UI는 templates 상세 탭 유지. 새 POST /api/bda/templates/{id}/scan 후보가 필요하면 동일 scanner/immutable inventory service에 위임, GET에서 조사 저장/상태 변경하지 않음(G1) |
| 매핑·compile | /admin/document-templates/{id}/word-program/map 및 /compile; WordProgramController | 기존 WordProgramService/StableFieldCatalog 재사용. §8 /api/bda/templates/{id}/bindings/{bindingId}, /findings/{id}, /compile을 typed mutation facade의 canonical 후보로 지정; 기존 POST는 동일 command로 위임. old admin 메뉴는 새 탭으로 이동(G1) |
| Field catalog | /admin/document-mappings/field-catalog21/{resolve,publish,aliases,...}; StableFieldCatalogController | stable catalog/alias 서비스 유지. 템플릿 탭의 source search Drawer로 노출, permission·scope·read-only resolver. 과거 URL 호환; 신규 별도 catalog 엔진 금지(G1) |
| 문서 자재/농도 | /studies/documents/{id}/resources/{save,levels/save,...}; DocumentResourceController | 기존 master/revision 검증 재사용. §8 /api/bda/studies/{id}/analysis-method, /calibration-levels, /qc-levels, /material-usages를 Study 정본 typed aggregate 후보로 통합. 기존 form route는 compatibility facade(G2) |
| 시약·기기 사용 목록 | /studies/documents/{document}/collections/{role}/{save,order,...}; StudyCollectionController | 현재도 document→Study scope로 해석. existing StudyCollections를 canonical command로 유지하고 문서·Drawer가 동일 값을 조회/수정; collection 엔진 중복 금지(G2) |
| 출력/preflight | /studies/documents/{id}/word-output 및 /{output}.docx/.json; SnapshotWordController | SnapshotWordService/Engine 재사용. §8 /api/bda/documents/{id}/preflight와 /render는 side-effect-free 검사/명시 생성으로 구분하고 동일 frozen input에 위임(G3/G4) |
| MVR preparation | /studies/{study}/mvr/checkpoints, /plan-import; MvWorkspaceController | 5단계 state/CAS·checkpoint 재사용. 시험 checkpoint는 공식 승인 plan-source가 아님(G4) |
| 원천/승계·3층 매핑 | /studies/documents/{id}/plan-sources; /studies/{study}/mvr/plan-data; /admin/document-mappings/report-fields | PlanSource/PlanReportImport/ReportMapping 재사용. SOURCE_FILE_TO_REPORT↔SOURCE_TO_REPORT canonical 명칭만 명시 호환; 같은 서비스에서 eligibility·provenance/diff 확장(G4) |

mutation 공통 계약: Project/문서/필드/행위 권한, CSRF, allowlist/prepared statement, row_revision CAS·409, domain code+한글 message+word_location+remediation_action(422/403), audit 실패 rollback, source/template/snapshot revision/hash 검증. 지연 job은 완료 전 성공 표시 금지. 다운로드는 별도 권한·감사이며 조회 URL도 W00에서는 side-effect 여부를 확인하지 않고 호출하지 않는다.

**확정 조건:** G1 승인 범위에서 실제 SecurityConfig·menu URL·클라이언트 호출을 함께 영향 평가하고 canonical facade와 compatibility redirect를 검증한다. 명세 예시 경로를 모두 별도 business service로 생성하는 접근은 제외한다. 이후 API·권한 변경도 각 gate에서 명시 승인·시험 후 STOP한다.

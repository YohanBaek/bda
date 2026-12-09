# G1-2 개발 실행 범위

기준일 2026-12-09 KST. 사용자 요청: “G1-2: 템플릿 관리자 4탭, 실제 매핑 검토·확정, SDT manifest 저장 진행”, 이어서 “다시 시도”. 이는 이전 W00의 다음 개발 승인 대기를 해소하는 기술 개발 요청이다. 실제 업무/QA 승인·서명을 대신하는 요청으로 해석하지 않는다.

적용 기준은 v0.7.2 MD 단일 정본, 공식 v0.7.2 HTML의 정보구조, 동일 Word v0.7 원본이다. 세 입력의 hash는 preservation_before.json에 기록했다. 이전 MD/HTML은 개발 기준으로 사용하지 않는다.

이번 범위는 관리자4탭·웹 업로드/자동스캔·구 조회 route 호환, 발생 위치별 실제 catalog/source/FK/역할/selector 검증·기술적 확정과 optimistic locking/Audit, 후보 분류·근거, source/compiled hash를 분리한 immutable SDT manifest/작업본 저장이다. 실제 페이지 렌더·업무/QA 템플릿 승인·문서 발행·G2 입력모델·코드/UNIT 정책 이관은 포함하지 않는다.

기존 local BDA 변경 허용 환경을 유지한다. 필요한 additive migration만 명시적 local guard/관리자 점검 후 적용하며, Project/Study/템플릿 재초기화·임의 seed/일괄 확정·백업·일반 감사 삭제는 하지 않는다. 원본 파일·설정·Eclipse launch를 보존한다. 사용자 화면 확인 방침에 따라 웹 앱 재기동/실제 UI 조작은 하지 않는다. 격리된 H2/API/OOXML 테스트와 build→Eclipse 출력 동기화는 개발 검증이다.

기능 구현 완료와 현재 실제95개 업무 매핑의 확정/승인은 구분한다. 원천/adaptor가 없거나 모호한 항목은 REVIEW_REQUIRED/FEATURE_MISSING으로 남긴다. 검토 사유·선택한 stable field·source/display/selector·catalog revision·fingerprint를 확인하지 않고 기존 DRAFT를 승인하지 않는다. 시안 role switch/메모리 저장/승인 예시는 운영에 복사하지 않는다.

중단 전 생성됐던 TemplateReviewSetupMain.java와 build.gradle의 명시적 setupTemplateReview task도 이번 변경에 포함한다. reset task를 호출하거나 build/startup에 연결하지 않는다. 마지막에는 구현/테스트/로컬 적용·잔여와 실제 UI 미검증을 구분하여 제출하고 G2로 자동 진행하지 않는다.

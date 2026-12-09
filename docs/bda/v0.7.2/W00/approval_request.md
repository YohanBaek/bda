# v0.7.2 검토 제출 및 다음 G1-2 범위 검토 요청

이 문서는 승인 기록이 아니다. 승인자/서명/UTC/변경관리 번호를 생성하지 않았다. 이번 요청은 G1 1차·local 반영 검토이므로 보고서를 제출하고 정지한다.

검토 대상은 [UI 차이](uiux_gap_analysis.md), [현재 상태](W00_report.md), [DB 제안](db_change_proposal.md), [전체 AC](ac_gate_map_and_verification_plan.md), [다음 계획](next_development_plan.md) 및 제출 manifest의 hash다. 실제 UI/현재 DB/시안 브라우저 미검증을 포함해 REVIEW_READY_LIMITED로 제출한다. 사람 승인으로 미검증을 소급 PASS 처리하지 않는다.

다음 개발로 제안하는 **G1-2 범위**:

1. 기존 목록/scan/구조·후보 검색 재사용, 관리자4탭·웹 업로드 자동 scan, 같은 탭/필터/선택 위치 복귀·구 GET/권한 호환.
2. 실제 stable field/alias·source/display column·FK·역할/일정 selector 대조, 95개 binding과 SDT48/47 manifest 영속 연결.
3. 후보362의 분류/근거·사유·revision·요청/Audit, 원본/컴파일/승인 revision 분리. 실제 업무/QA 판단은 권한자의 근거로 처리.

G1 코드 승인/UNIT·capability는 같은 gate의 후속 묶음으로 구체화한다. G2 작성 UX/typed 모델, G3 렌더, G4 공식 승인/MVR, G5 UAT/운영전환은 이 다음 묶음 실행 범위가 아니다. 정확한 DDL은 승인된 스키마 대조 후 필요한 변경만 제안한다.

기존 Project 재초기화·템플릿 재등록·코드/master/일반 감사 삭제를 포함하지 않는다. DRAFT를 임의 승인하여 시험 입력을 열지 않는다. 기술 관리자 권한과 업무·QA 승인을 구분한다.

정지 근거: [정본 MD §2.4·§12.1](<D:/00. DCT-DTx/0-0. BDA 시스템/BDA_v0.7.2_Standalone_Integrated_Final.md>)의 “보고서와 승인 요청을 제출한 뒤 반드시 정지한다.” 다음 구현은 명시적 담당자 개발 요청/환경·범위 및 필요한 업무·QA 조건을 확인한 뒤 한 게이트씩 진행한다. **다음 개발 승인 NOT_PROVIDED / STOP**.

# v0.7.2 다음 단계 개발 제안

2026-12-08 KST. 이번에는 검토/계획만 작성했다. 실행 승인이 아니다. 이전 MD/HTML을 개발 기준으로 사용하지 않으며 현행 G1-1 기반을 재사용한다. 현재 실제 UI/DB는 UNVERIFIABLE이고 재기동·재초기화·DDL을 실행하지 않았다.

## 1. 현재 위치

G1-1 원본 보존·문법 검사·SDT compiler 기반·95위치/362후보 조사·구조 목록·legacy 방어·멱등성은 유지한다. 전체 G1은 HOLD/미완료다. 실제 binding 확정0, 95개 manifest 영속 연결·후보 분류·관리자4탭·코드 승인 revision/UNIT/capability가 남았다. 기존 로컬 V46/초기화는 과거 증적이며 이번 재조회/초기화는 없다. Word hash가 같으므로 템플릿 등록/삭제를 반복하지 않는다.

## 2. 다음 요청으로 권장하는 범위: G1-2

| 묶음 | 구체적 작업·재사용 | 종료 조건 |
|---|---|---|
| G1-2A 관리자 통합 | 기존 template 목록/원본 검사/구조·후보 검색/페이지를 기본정보·매핑 항목·확정 필요·버전 관리4탭으로 통합. 웹 업로드 후 scanner 호출/요약. 구 GET/권한 호환·같은 탭·도움말 | 4탭·탭/필터/선택 위치 유지·재스캔 멱등·작성자 UI/API 거부. 별도 매핑 메뉴 필수 경유 제거. V072-05 |
| G1-2B 원천/매핑 | StableFieldCatalog/alias/binding group 재사용. 59종/95위치의 실제 source/display column·FK·타입·cardinality·기관/사용자 역할·일정 event·코드 selector 대조 | 없음/모호/미지원은 REVIEW_REQUIRED+원인, 임의 확정 금지. 동일 의미 field ID 공유/다른 역할 분리. 위치별 원천/영향 검토 가능 |
| G1-2C 후보/manifest | 후보362(P1 47/후속315)의 분류·근거·사유·revision·요청/Audit UI. compiler 결과를 실제95개 DB manifest·source/compiled hash·engine version에 연결 | 기존SDT48/생성47의 1:1·tag/id 충돌/중첩0·원본불변·repeat cell8의 collection/row identity. P1 시험 적격성과 FULL 발행 분리 |

G1-2에는 실제 Word 페이지 렌더 완성, 작성자 화면 개편, 공식 승인/MVR 승계를 섞지 않는다. G1의 원문/구조 anchor를 실제 페이지 검증 완료로 표시하지 않는다. 전체 후보를 자동 STATIC_APPROVED/RESOLVED 처리하지 않으며 업무 분류/QA 판단은 담당자의 근거가 필요하다.

## 3. G1 잔여 및 후속 게이트

| 순서 | 개발 범위 | 종료/후속 의존 |
|---|---|---|
| G1 잔여 | 코드 ACTIVE/승인 revision 분리, UNIT 공통코드 단일 정본 참조·기존 bridge/차원 보존, 기술/QA capability·자기 승인 제한, template 승인/사용/삭제 적격성 | 기존 ACTIVE 일괄 승인 금지. 승인된 범위/증거와 G1 미결 AC를 검토한 뒤 다음 gate 결정 |
| G2 | 목록→직접 편집, Template 우선 등록 Modal, Project+Study+Draft+Audit 원자 생성, 같은 Project 문서 탭·2영역, 분석조건9항목/단위/회귀·가중치·검량/QC·표준품 역할·시약/기기 use | 409/422·scope/RBAC·Audit rollback·UNSET/NA·이탈/복귀·공통값 동기화·AUDITED_PERSISTED_DRAFT. 전체 목차/후속 TOC_ONLY. V072-02/03/07/08 |
| G3 | Word Drawer 기본 닫힘, 현재/전체/강조·원본/생성본·시험상태, 실제 SDT 치환·0/1/N행·페이지/TOC·postflight | Word/renderer 환경·출력/좌표/서식·hash 확인, 새 탭 제거/다운로드 컨텍스트 보존, 고정 쪽수 합격 금지. V072-04, V07-05/06/08/12, V071-06 |
| G4 | 정식 검토/승인 snapshot, 같은 Project 승인 MVP→MVR, 필드별 승계/직접입력/재치환·결과자료, 변경이력/버전 비교/내보내기 | TEST_ONLY 부분 내부 확정과 공식 승계 분리. 원천 불변/타 Project 차단·사유/감사/동시성. V072-06, V07-09/11 |
| G5 | 실제 BDA UAT/CSV RTM·QA readiness·승인 목표/시나리오/사람 평가·편차 | HTML 시연을 실제 UAT로 대체 금지. 에이전트 승인/전자서명/운영 전환 금지. 5.3/7~12 FULL·SAP/SAR 범위는 사람 결정. V072-09, V071-07 |

각 묶음은 순서 제안이며 한 요청으로 G1→G5를 연속 실행하지 않는다. 로그인·사용자/서명·코드·메뉴/권한·공지·접속/감사·AI 기능은 유지한다.

## 4. 개발 전 확인과 제출 조건

1. MD/HTML/Word·소스/직전 산출물 hash와 실제 지침·local migration을 대조한다. 현재 DB 조사는 승인된 읽기 전용 설정/마스킹 스키마로, 변경은 별도 승인된 local BDA 범위에서만 한다.
2. 실제 테이블/컬럼/FK/상태/사용 이력을 확인해 필요한 migration만 구체화한다. 빈 표를 DROP하거나 기존 code/master/감사/template를 재삭제하지 않는다. reset task를 build/startup에 연결하지 않는다.
3. §7.5.3 BUSINESS_FIXED에 따라 기술 메뉴와 업무·QA 승인을 구분한다. SYSTEM_ADMIN의 기존 기술 접근을 유지하되 자기 승인까지 자동 허용하지 않는다. 별도 매핑 메뉴 숨김 전에 Field Catalog/preview 권한 bridge를 준비한다.
4. 승인된 gate의 합성 DB/OOXML/API fixture와 실제 UI 증거를 기록한다. 실제 정상 동작은 사용자가 직접 확인하는 방식과 조율한다. 이번에는 시험을 재실행하지 않았고 기존27 PASS는 과거 G1-1 증거다.
5. 변경 파일/DDL, migration/rollback, manifest/분류 근거, uiux_verification.md, AC 결과, handoff/승인 요청을 제출한다. 전체 G1 미결과 실제 UI 미검증을 숨기지 않는다.

## 5. 예비 공수와 위험

1인 개발의 예비 범위 추정이며 일정 약속이 아니다: G1 잔여8~14인일, G2 7~12, G3 6~12, G4 7~14, G5 준비3~5, 합계31~57인일. 실제 원천/FK·승인 SOP·Word 환경 확인 후 재산정한다. 업무 분류·QA 검토·실제 UAT 대기 시간은 별도다.

주요 위험은 95개 의미 검토/362후보, 구 메뉴 권한 호환, UNIT·승인 코드 이관, Draft/Audit 원자 저장 재사용 범위, Word 좌표/반복표 레이아웃, 공식 승인 SOP다. CSS 복제보다 정보구조·상태 보존·서버 검증을 우선한다.

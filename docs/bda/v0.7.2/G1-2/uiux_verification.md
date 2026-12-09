# G1-2 UI/UX 검증

대상 UX-TEMPLATE, 관련 V072-05 및 V072-07의 관리자 범위. 정보구조는 공식 v0.7.2 HTML, 권한/저장은 MD 기준이다. HTML의 시연 데이터/role switch/메모리 저장을 운영에 복사하지 않았다.

| 검증 | 방법/결과 범위 |
|---|---|
| 기본정보/매핑 항목/확정 필요/버전 관리 | MockMvc+Thymeleaf의 실제 view 렌더, 합성 H2 fixture, 관리자/조회자/기존 매핑 조회자 |
| 기존 경로 | structure GET→canonical mapping/findings 탭 redirect, 기존 V071 legacy 쓰기 차단 회귀 |
| 권한/CSRF | mapping-only 읽기 허용/쓰기·다운로드 비확대, 미권한403·다른 template404, CSRF 없는 POST403 |
| 저장/충돌/감사 | source/catalog mismatch·사유/근거·revision 검사, 실패 rollback·immutable compile hash 검사 |
| 검색/위치/복귀 | URL q/kind/page/occurrence 유지, JS 검색·스크롤 복귀·오류/미저장 처리 구현. 실제 브라우저 동작은 미검증 |

브라우저/viewport: **NOT_RUN/사용자 직접 확인**. 앱을 기동/재시작하거나 실제 사용자 화면을 조작하지 않았다. 실제 Word renderer/페이지/좌표는 G3이며 G1 source 구조 위치와 혼동하지 않는다. MockMvc 성공을 실제 브라우저/접근성/UAT 또는 전체 V072-05 PASS로 만들지 않는다. 사용자는 user_guide.md에 따라 확인한다.

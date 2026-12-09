# P1 후속 구현·검증 목록

실제 화면을 측정한 결함 목록이 아니라 W00 소스/DB 조사와 명세 비교에서 확인한 개발 간극이다.

| ID | 간극 | 다음 작업 | 상태 |
|---|---|---|---|
| GAP-01 | MVR 기존 양식 QUARANTINED, 외부 파일 링크 2건 | 원본 보존, 안전한 새 작업 사본/검사·매핑 검증. 기존 상태 자동 해제 금지 | OPEN |
| GAP-02 | 전체 승인 계획서 증적·부분 데이터 내부확정 부재 | 범위·해시·행위자·시각을 고정한 승인 증적과 단일 eligibility 검증자 | OPEN |
| GAP-03 | PLAN→REPORT·SOURCE→REPORT 매핑/승계 미구현 | Word 위치 매핑과 분리된 개정·검증·승인·preview/commit/provenance | OPEN |
| GAP-04 | MVP 선택/등록 패널·확인 요청·담당 큐·알림·재검증 구현 | 그룹/UNIT/검량-QC 전체 작성 UX, 실제 브라우저 복귀·접근성·MVR 정식 매핑 해결 검증 | IMPLEMENTED_PARTIAL |
| GAP-05 | 명시적 체크포인트만 제공 | 사유 정책·원자 Audit·revision을 유지하는 서버 디바운스 자동저장 | OPEN |
| GAP-06 | MV 연결 MVP의 원본 위치 기반 TOC_ONLY 가드와 이전 생체시료 출력 연결 차단 구현 | 실제 양식·업무 데이터 UAT, 기존 미분류 과제의 명시적 정책 전환 | IMPLEMENTED_PARTIAL |
| GAP-07 | 결과 파일/계산/반복 collection·MVR Word 생성 미구현 | 검증된 데이터셋·수식 버전·ND/BLQ/0·0..N 출력·전체 렌더 | OPEN |
| GAP-08 | 실제 UI/UAT/접근성·정량 성능 미측정 | 사용자의 실제 확인과 후속 UAT 증적, 목표 승인 | NOT_RUN |

G-UX-P1과 G-MV-DONE은 통과하지 않았다. SAP/SAR 소속 결정 문서는 아직 만들지 않는다.

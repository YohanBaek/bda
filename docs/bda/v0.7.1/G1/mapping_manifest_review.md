# G1-1 원본·SDT·매핑 준비 상태

원본 BDA_MVP_Template_v0.7.docx SHA-256 `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473`. 원본 파일과 DB Blob의 실제 SHA2가 동일하다. source detector `BDA_V071_INVENTORY_1`.

| 지표 | 실제 원본 / DB 결과 |
|---|---:|
| 표식 위치 / 종류 | 95 / 59 |
| 본문 / header / footer | 91 / 3 / 1 |
| 기존 SDT / 미생성 | 48 / 47 |
| 분할 run / 문법 오류 / 안전 경계 오류 | 70 / 0 / 0 |
| repeat cell / compound | 8 / 0 |
| 목차 / 원문 블록 | 45 / 248 |
| 문구 확인 후보 | 362(P1 47 / 후속315) |
| DB semantic_confirmed | 0 |

표식95개는 기존 occurrence 테이블, 후보362개는 기존 mapping_issue 테이블에 저장했다. 모든 매핑/분류는 REVIEW_REQUIRED이며 자동 업무 승인/정적 승인/해결0이다. 템플릿 버전2, 계약 V071, 매핑 승인 DRAFT, official_release_allowed=false, test_enabled=false로 등록했다. 실제 business binding/field ID를 임의 할당하지 않았다.

정식 표식은 원본 한글 alias를 유지하고 scalar/repeat/compound 정본 문법·NFC exact allowlist lookup을 적용한다. source SQL/JOIN/함수 실행이나 모호한 별칭의 첫 항목 자동 선택을 하지 않는다. valid grammar는 실제 컬럼/FK/역할 검증 완료를 의미하지 않는다. 역할별 실제 field catalog와 resolver 검증은 G1-2에 남아 있다.

SDT compiler는 별도 메모리 작업본과 source/compiled hash·manifest를 반환한다. verified binding이 없으면 컴파일을 거부하며 기존 SDT의 alias/content/tag/id·경계·중첩/충돌을 검사한다. 원래 tag를 조건부 유지하고 신규 tag를 bda.binding.UUID로 만들며 원본은 변경하지 않는다. 두 반복표의 셀마다 독립 occurrence와 같은 row identity를 유지한다. **실제 원본95개를 업무 매핑 확정해 컴파일/등록한 단계는 아니다.** 합성 fixture에서 기존1+신규1 유지·비중첩·서식·재현성과 음성 경로를 검증했다. 전체95개 실제 manifest 저장/기존 엔진 연결은 G1-2, 값 치환·N행/실제 Word 렌더는 G3이다.

후보 유형은 연속 별표197/대괄호64/날짜예시2/날짜리터럴1/기관표기1/or26/slash71이다. 단일 정상 각주 별표 Expected value*는 연속 별표 규칙에 포함하지 않고 원문에 보존한다. 후보를 제외하거나 탐지0이라고 해서 정적 승인으로 간주하지 않는다. 상속 회색 style·bitmap text·페이지 시각 확인은 XML 조사로 검증하지 못한 항목으로 표시했다. 댓글/footnote/endnote·textbox/DrawingML/미지원 story는 검사/지원 필요 목록으로 구분하며 실제 Word 렌더는 수행하지 않았다.

재등록/재조사는 source hash·detector·실제 저장 건수와 JSON 의미를 대조한다. JVM별 Map 키 순서 차이는 새 개정/감사로 보지 않는다. 실제 로컬 재시도에서 동일 template ID·scan_revision1·95/362가 유지됐다. 기존 WordProgram/WordPage/일반 매핑 저장 방식이 V071 템플릿을 변경하는 경로는 서버에서409로 막았다. 기존 LEGACY 양식 동작은 유지한다.

현재 DB의 실제 Java anchor/fingerprint를 담은 검토 목록은 `template_findings_review.csv`(95+362)이다.

원문 대조 참고: [W00 457건 위치별 인벤토리](../W00/template_findings_inventory.csv). 저장 detector는 새 Java 구현이고 수량·유형·P1/후속 분포를 W00와 대조했다. DB에는 실제 새 location/occurrence fingerprint를 저장했으므로 W00 Python anchor와 문자열이 같다고 가정하지 않는다.

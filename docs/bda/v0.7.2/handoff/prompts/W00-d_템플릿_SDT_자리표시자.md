# W00-d. 템플릿 스캔 · SDT 48/47 · 자리표시자 후보 집계

공통 규칙: 이번 세션은 W00(읽기 전용)의 하위 단계 하나만 수행한다. CLAUDE.md의 절대 규칙을 따른다. 코드·설정·DDL·데이터·권한·템플릿을 변경하지 않고, 앱 기동·Gradle·DB 접속을 하지 않는다. 쓰기는 docs/bda/v0.7.2/W00/ 아래 문서뿐이다. 승인·PASS를 만들지 않는다. 접근 불가·미확인은 UNVERIFIABLE/BLOCKED로 기록하고 추정하지 않는다. 실제 데이터·비밀값·개인정보를 문서에 옮기지 않는다. 끝나면 W00/handoff.md에 이 단계 결과와 미완료 항목을 추가하고 정지한다.

읽을 명세: §3.1 (85–93행), §6·§6.1 (124–134행), §5 (121–123행), §11 (1055–1161행). W00/template_occurrences_seed.csv(명세 §11에서 뽑은 95행)를 사용한다.

수행:
1. baseline/BDA_MVP_Template_v0.7.docx를 원본 변경 없이(복사본 또는 읽기 전용 해석) OOXML로 분석한다. 도구가 없으면 PowerShell(.NET ZipFile)이나 Java로 한다. 전역 패키지 설치가 필요하면 사용자에게 먼저 묻는다.
2. 확인값: 95개 발생 위치(본문 91·머리글 3·바닥글 1), 59종, 기존 SDT 48개(고유 tag 48)와 미생성 47개, SDT alias=원문 토큰 여부, tag·w:id 유일성, 댓글 part 0건, 시약·기기 표의 헤더 1행+prototype 1행. seed CSV의 verified_in_docx 열에 일치/불일치를 기록한다(별도 사본 W00/template_occurrences_verified.csv로 저장).
3. 현행 구현의 스캐너/파서가 있으면 정적 코드 읽기로 같은 규칙을 지키는지 대조한다(split-run 병합 경계, field code, 문법 EBNF, NFC, SQL/함수 거부, 동일 tag 중복 처리).
4. 자리표시자·비표식 후보를 규칙 버전과 함께 집계한다: 본문/표/머리글/바닥글/각주/텍스트박스별, 유형(대괄호, 별표 숫자, 날짜 예시, !!!, TBD, or/슬래시 선택지, 샘플 기관명, 회색 예시, 댓글, 미지원 지시어). 정상 SOP 번호·Expected value 별표·References는 후보에서 따로 표시하고 삭제 대상으로 보지 않는다. 지원되지 않는 story는 UNVERIFIABLE로 기록한다.
5. 건수와 분류 예상 공수를 쓰되, '수백 개'를 확정 건수로 쓰지 않는다. 템플릿 본문은 시험번호·개인정보가 아니므로 안전한 원문 발췌를 쓸 수 있다.

산출물:
- W00/template_findings_inventory.csv : revision/hash, finding_id, part, section/block, anchor/fingerprint, 유형, 안전한 원문, 검토 상태, 조치/담당, 근거 + 표식 95건과 별도 후보 집계 행.
- W00/template_occurrences_verified.csv
- W00/W00_report.md 섹션 H(SDT·자리표시자 현황) 추가, change_targets.csv·handoff.md 갱신.

# W00 Template・매핑 검토

2026-12-08. 원본은 읽기만 했으며 업로드·DB 등록·컴파일·Word 실행·렌더·변경은 하지 않았다. 문법·원본 위치·기존 SDT의 구조적 일치는 업무 의미 또는 실제 DB FK의 승인과 다르다.

## 원본과 발생 위치

- 원본: `BDA_MVP_Template_v0.7.docx`; SHA-256 `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473` (명세 §11과 일치).
- 정식 표식 **95위치 / 59종**: 본문91, header3, footer1. scalar87, repeat cell8, compound **0**. §11의 part/paragraph/token 95행 다중집합과 실제 OOXML이 일치한다.
- 기존 SDT48: tag48·w:id48 유일, w:alias=원문 토큰48; 중복 tag/id0. 미생성47. 구조/별칭 일치만 확인했고 원천 역할·카탈로그 연결은 아직 REVIEW_REQUIRED이다.
- 70위치는 여러 w:t/run에 분리되어 있다. 같은 문단/셀 안에서만 연결하고 field code/문단을 넘지 않는 구현·서식 시험은 G1/G3 대상이다.
- 반복표는 0-based table7/8, 각각 header1+prototype1, 4열이다. 원본에 추가 예시행은 없다. 두 표 총8개 cell occurrence가 동일 사용행 identity를 공유해야 한다. 출력 N행 인스턴스 수와 원본95 발생 수를 혼동하지 않는다.
- comments part0, external relationship0, text box0, tracked insert/delete0. document에 TOC1/PAGEREF42, footer에 PAGE1이 있다. 필드 업데이트와 페이지 수는 G3 Word 렌더 전에는 검증하지 않았다.
- 본문/헤더/푸터 외 footnotes/endnotes part도 조사했다. 각3문단은 있으나 text node·정식 표식0이다. 기존 제품 scanner는 이 story를 지원하지 않아 일반 템플릿의 각주/미주가 안전하다는 결론은 낼 수 없다. 도형 내 텍스트 등 미지원 영역은 G1 지원 여부/차단 정책을 명시해야 한다.
- 직접 서식·적용 style 조사에서 활성 회색 예시를 확정하지 못했다. 존재하는 미사용 회색 style은 오류 수로 세지 않았다. 실제 시각·색상·표지/구역 레이아웃 확인은 NOT_RUN_G3이다.

## 원천별 검토와 승인 전 제약

`template_mapping_candidates.csv`는 59종 각각의 수량·원천 후보·역할/관계 selector·adapter·부족 기능을 기록한다. `template_findings_inventory.csv`의 95개 위치별 fingerprint/tag와 연결해 G1에서 안정 field ID·catalog revision을 확정해야 한다. **이번 W00에서 실제 binding ID·새 field ID를 할당하거나 DB 매핑을 확정하지 않았다.** 실제 스키마/카탈로그 조회가 막혀 있으므로 기존 후보도 모두 REVIEW_REQUIRED/UNVERIFIABLE이며, typed method 부재 등은 별도 FEATURE_MISSING 원인으로 기록했다.

| 계열 | 기존 원천/결론 | 보완 |
|---|---|---|
| Project 종·매질·Analyte·Study No. | V31 Project UUID/코드 revision·snapshot 재사용 | 종·매질 저장 FK ID를 출력하지 않고 승인 표시값; 문서번호와 Study No. 구분 |
| 문서 status/protocol/version | 기존 bda_study_document 컬럼 있음 | 내부 status와 표지 표시값 분리, 문서 상태머신/개정 승인 |
| 기관 이름·주소 등 | 기관/Project 역할 snapshot 있음 | 같은 table.column이라도 TEST_FACILITY/SPONSOR 등 역할별 field ID 분리; occurrence 문맥 확인 |
| 분석책임자/운영책임자/분석담당자 | Project assignment→users와 effective/cardinality 로직 재사용 | 분석책임자 2위치는 같은 의미 ID, 다른 위치 tag. OPERATION_DIRECTOR 호환. 성명 표시는 서명 실행 아님 |
| 4일정 | project schedule event+planned/actual+state 재사용 | 이벤트·계획/실제·확인자 구분. 예제 날짜를 기본값으로 저장하지 않음 |
| 4장 9입력·코드표시·UNIT | 문서 농도·generic 필드·코드 revision 일부 존재 | Study typed method/calibration/QC 및 단위 정본·승인 eligibility G2 필요 |
| 5.1 20 alias | resource/master/lot immutable JSON 및 표시 조합 재사용 | STANDARD/INTERNAL_STANDARD 역할 분리, Study 소유 usage·CoA·구조식 이미지 보강; compound 의미를 단일 컬럼으로 단정 금지 |
| 5.2/6 8 repeat cell | Study collection + 2표 renderer 있음 | 95 cell manifest/SDT 연결, spec/manufacturer 확정 원천 및 0/1/N 시험 |

정확한 alias(NFC)/직접컬럼/참조형은 관계 레지스트리 allowlist로 검증한다. 임의 SQL/JOIN/함수나 JSON 경로를 사용자가 입력해 실행하지 않는다. 동일 별칭 다의어는 자동 첫 항목 선택을 금지하고 역할/문서/이벤트를 제시한다.

## 현행 컴파일 코드 차이

`WordProgramCompiler`의 tag는 BDA_ 접두어이고 기존 SDT를 조건부 재사용하는 48/47 계약이 완성되지 않았다. `WordProgramXml.inline`의 기존 sdtContent 내부 중첩 위험도 G1에서 검증·수정한다. 원본은 불변이며 조건을 만족한 기존 tag는 유지하고 나머지는 bda.binding.<uuid>로 생성한다. 95 원본 occurrence와 추가 구조 SDT, N행 출력 instance ID를 각각 집계한다.

현재 RichWordProgram은 특정 `{$bda_document_field_value.value_text$}` 슬롯을 전제한다. **이번 원본에는 compound 슬롯이 0개**이므로 이전 원본의 슬롯 수를 전용하거나 임의로 슬롯을 추가해서는 안 된다. 명세의 복합 문안 기능을 사용할 실제 위치/원본 개정 또는 안전한 binding 방식은 G1 업무 결정 DEC-RICH-01로 둔다. 기존 AST와 서식 엔진은 재사용하고, generic 문법·권한·한 번만 평가·RichText 참조 금지를 보완한다.

## 비표식 후보와 분류 작업량

검출기 `W00_TOKEN_PLACEHOLDER_SCAN_1.0_20261208`이 **362개 검토 후보 위치**를 탐지했다. P1 47, 후속범위315이다. 유형별: 별표197, slash문맥71, 대괄호64, 단어경계 or26, 날짜예시2, 기관 리터럴1, 날짜 리터럴1. 유형 중첩은 같은 part/문단/span으로 합쳐 1행으로 기록했다. 후보 원문은 마스킹하고 위치·문맥 hash·fingerprint로 재확인할 수 있게 했다.

이 수치는 **확정 오류 수/승인 대상 수가 아니다**. SOP·Expected value 별표·References·LC/MS 등 정상 문구와 Full/Partial 선택 문안은 업무 검토가 필요하다. 자동 정적 승인·삭제·치환은 하지 않았다. `REVIEW_REQUIRED → MAPPING_REQUIRED/INPUT_REQUIRED/STATIC_APPROVED/AUTHOR_NOTE → RESOLVED`의 분류와 실제 해결 증거를 구분한다. STATIC_APPROVED는 위치·문맥·revision 승인, AUTHOR_NOTE는 컴파일 제외 및 생성본 잔존 검사가 필요하다. G1은 P1 우선 분류하고 전체 후속 후보도 목록에 남긴다. 미해결 후속 범위가 있으면 P1 TEST_ONLY만 허용하고 정식 승인·발행·MVR 공식 승계를 차단한다.

위치당 최초 검토2~5분 가정 시362개는 약12~30시간의 업무 검토량이다. 반복 후보 일괄 분류는 영향 위치·revision 미리보기와 명시 승인 뒤에만 가능하다. SDT95/59종 원천 검토·기술 작업은 별도이며 G1 개발 공수에 포함한다. 실제 QA 재검토·레이아웃 대조 시간은 사람 일정으로 별도 산정한다.

## G3에서 남은 렌더 검증

원본 font 선언은 Arial/Cambria Math/HY견고딕/Times New Roman/굴림/맑은 고딕/바탕이다. Word 버전/build/bitness, OS/JDK, font 설치·대체, locale/timezone, PDF 변환 경로 및 printer 설정을 승인된 시험 환경에 기록한다. 32쪽/34쪽 같은 과거 숫자를 합격 기준으로 고정하지 않는다. 원본과 같은 승인 환경에서 표지/구역/헤더·푸터/표/각주/TOC/PAGE 업데이트를 비교하고 hash·발생 위치·bounding box 연동을 검증한다. W00 산출물은 렌더 성공 또는 미리보기 정상 동작을 주장하지 않는다.

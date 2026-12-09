# SDT manifest·검토 저장 계약

v0.7.2 기준. Word hash는 preservation_before.json과 동일하다. 입력 grammar/NFC·원본 한글 alias를 보존하고 업무 의미가 같은 위치는 명시적으로 같은 stable field ID를 선택한다. 물리 컬럼 존재만으로 역할을 자동 선택하지 않는다.

새 확인 경로는 원본을 재조사하여 영속 occurrence ID와 source ID/fingerprint를 대조한다. 등록 카탈로그 revision/entry hash와 현재 field metadata, 고정 adapter/실제 column·FK·SQL type 및 role/selector를 검증한다. rich text의 논리 bda_document_field_value.value_text와 실제 bda_study_field를 구분한다. 위치/역할/데이터형이 맞지 않거나 adapter가 없으면 저장을 거부한다.

연결 확정은 binding group/occurrence와 field delta Audit를 같은 transaction으로 저장하고 row revision으로 충돌을 차단한다. compile은 같은 template의 검증된 P1 binding을 재검사한 후 source/compiled hash, catalog entry와 source/display/selector/cardinality, 양쪽 occurrence ID를 포함하는 manifest를 불변 저장한다. manifest/Word/object hash를 다운로드 때 다시 확인한다. 원본은 수정하지 않는다. 같은 정의 hash의 컴파일을 중복 생성하지 않는다.

actual source95에 대한48유지/47생성은 **합성 의미 binding으로 수행한 구조 시험**이다. 실제 DB의 모든95개 의미 매핑을 확인/승인한 상태는 아니다. 일부 adapter/typed 입력 모델은 후속 단계 의존이다. 미확정 후보362와 P1/FULL 발행 제한을 자동 해제하지 않았다. 시험용 컴파일본은 발행 문서·전자서명·업무/QA 승인본이 아니다.

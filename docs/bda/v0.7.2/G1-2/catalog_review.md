# G1-2 원천·카탈로그 사전 검토

검토일: 2026-12-09 KST. v0.7.2 MD만 정본으로 사용했다. 이번 검토는 Word XML·소스·DDL의 읽기 전용 검토이며 실 DB/앱 접속 및 업무/QA 승인을 수행하지 않았다. 원문 문단·개인정보·시험번호를 복사하지 않았다.

## 원본 확인

`BDA_MVP_Template_v0.7.docx` SHA-256은 `a8e50b4596a1a42543e555a9b97c232e19d0ece273c060e7df0734b663a27473`로 기존 인벤토리와 같다. OOXML 본문/머리글/바닥글의 같은 문단 text run을 연결해 표식 문법만 추출한 독립 확인에서 **95개 발생 위치 / 59개 고유 표식**을 재현했다. 실제 Word 페이지·서식·값 치환 검증은 아니다.

## 반드시 구분할 원천

| 원천 | 검토 결과/안전 조건 | 근거 |
|---|---|---|
| 기관 표시 컬럼 | `bda_organization.name_ko` 8위치, `name_en` 2위치 등은 의뢰사/시험기관/제조사 역할에 따라 의미가 달라진다. 컬럼 존재만으로 역할을 자동 선택하지 않는다. | V34 metadata, MD §3/§7.3.5 |
| 종/매질 코드 표시 | `bda_analysis_code_item_revision.output_en` 2위치는 별도 코드 그룹/역할 selector가 필요하다. ID와 표시값을 구분하고 승인 revision 적격성은 후속 코드 정책과 연결한다. | 실제 표식 인벤토리, MD §3/§7.1.7 |
| 담당자 | 실제 Project 역할은 `OPERATION_DIRECTOR`; 일부 기존 snapshot/UI에는 `OPERATIONS_DIRECTOR` 변환이 있다. 분석책임자 동일 의미는 같은 stable field ID, 운영책임자·분석담당자는 다른 field ID. 0/복수 cardinality를 1명으로 임의 축소하지 않는다. | ProjectOperations.resolve/peopleSnapshots, V34 |
| Rich text | `bda_document_field_value.value_text`는 현재 논리 metadata/SLOT이다. 실제 쓰기는 `bda_study_field`, 승인된 `RICH_TEXT_SNAPSHOT` adapter와 field/document scope를 검증해야 한다. 동명 물리 테이블 존재로 오인하지 않는다. | V8:90, V39 metadata, RichDocumentTextService, RichWordProgram |
| 표준품/내부표준품 | 각10개 alias는 ANALYTE_STANDARD/INTERNAL_STANDARD 역할별로 분리한다. 순도·수분, 구조·분자식, 분자량 등의 합성 표시는 단일 물리 컬럼으로 자동 확정하지 않는다. 원천/adapter가 없으면 FEATURE_MISSING/REVIEW_REQUIRED. | MD §4, RESOURCE_SNAPSHOT |
| 시약/기기 반복 | 각각4셀의 occurrence와 같은 collection/행 identity를 유지한다. 전체 master 대신 선택된 Study use 목록을 사용한다. 컬렉션 field를 scalar와 혼용하지 않는다. | MD §3.1/§5, StudyCollections/CollectionTableSpec |
| 날짜/일정 | planned/actual 및 ANALYSIS_START/EXPERIMENT_START/EXPERIMENT_END/ANALYSIS_END selector를 구분한다. 같은 DATE 컬럼이라도 event를 임의 선택하지 않는다. | V34, ProjectOperations.scheduleState/resolve |

## 검토·확정 및 저장 시 확인할 조건

1. DB occurrence ID는 `digest(templateId + ':' + inventoryOccurrence.id)`이고 원본 compiler는 inventory ID를 받는다. 두 ID를 올바르게 대응하고 manifest에 원본/영속 위치 정체성을 남긴다.
2. 기존 StableFieldCatalog.resolve의 lowercase dotted alias 규칙은 새 한글 alias 전체를 지원하지 않는다. 원본 한글은 보존하고 exact registry/명시적 canonical field 선택을 사용한다. 모호·미등록 항목을 유사명 첫 항목으로 자동 확정하지 않는다.
3. catalog revision·entry JSON/hash·field ID·adapter metadata·역할/타입/selector를 고정한다. null/미구현 adapter는 단지 field row가 있다는 이유로 verified가 되지 않는다. 실제 스키마/FK 검증 실패는 UNVERIFIABLE/REVIEW_REQUIRED 원인으로 남긴다.
4. 매핑 저장은 template/occurrence 소유권과 row revision을 잠금 후 확인한다. fresh original source hash·detector·fingerprint를 대조하고 클라이언트의 position_json/field ID만 신뢰하지 않는다.
5. compile definition hash는 원본/매핑·selector·format·catalog revision·검토/후보 상태를 포함한다. 저장된 compiled blob/manifest/hash/engine version은 immutable로 유지하고 감사 실패 시 같은 transaction의 binding/finding/storage/compile 변경을 모두 rollback한다.
6. 기술 매핑 확정은 업무/QA 템플릿 승인·전자서명과 다르다. STATIC_APPROVED/RESOLVED로 자동 승격하거나 test_enabled/official_release_allowed를 조용히 열지 않는다. 미해결 후보와 후속 범위가 남으면 TEST_ONLY/공식 발행 차단을 유지한다.

이 문서는 사전 검토 조건이며 새 backend/UI에 대한 최종 합격 판정은 아니다. 구현 후 검증 결과와 편차는 해당 시험·handoff에 연결한다.

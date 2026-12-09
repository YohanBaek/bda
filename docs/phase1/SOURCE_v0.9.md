# BDA 1차 개발 화면·매핑·분석 조건 코드 승인 후 개정 설계 v0.9

**대상:** 분석방법 검증 계획서(MVP) — 표지, 1. 서명, 2. 개요, 3. 목차, 4. 분석법밸리데이션 분석방법, 5. 분석재료, **6. 기기까지**  
**작성일:** 2026-11-26  
**상위 기준:** BDA 통합 개발 기준선 v0.7, 분석 조건 코드 부록 개정 v0.2, Word 표식/SDT 설계 v0.8  
**성격:** 개발 입력 명세 / 1차 범위. 실제 현행 소스·DB 구조와 승인권한은 W00 조사 및 QA/분석사업실 확인 필요.  
**양식:** `BPF/ANA/D/023_05`, Effective Date `2026/04/30` (이 값은 양식 버전 메타데이터이며 과제 ID가 아님).

## 0. 결정 사항 및 범위 정정

1. 사용자가 언급한 **'5. 기기'는 실제 Word 목차에서 '6. 기기'**이다. 5장은 분석재료(5.1 표준품, 5.2 시약, 5.3 생체시료)이므로 **1차 범위는 6장까지**로 한다. 절 번호를 ID로 사용하지 않고 의미 기반 section key를 사용한다.
2. 작성용 Word `_byh.docx`는 **표식 초안**이고 Tamsulosin `...Final_260728(1).docx`는 **실제 값 비교 참고 문서**이다. 두 문서는 완전히 동일한 결과가 아니며 실제 문서에 `!!!` 미치환 항목이 존재하므로 **완성된 골든 마스터로 간주하지 않는다**.
3. 1차 개발 대상 화면은 **분석 조건 코드 관리 / 문서 매핑 관리 / 문서 템플릿** 세 화면이다. 과제 등록·사용자·기관·공통 코드 등 기존 기본 기능은 재사용한다. 소스/DB 제거는 W00 의존성 조사 후 별도 변경관리한다.
4. **분석 조건 코드의 최초 등록·변경은 '검토 완료'로 확정되지 않는다. 승인된 항목만 사용 가능하다. 승인된 항목의 내용은 직접 UPDATE하지 않고 새로운 개정안(`revision`)을 생성하여 승인 완료 후 새로운 유효 버전으로 전환한다.** 승인 전 변경안은 `DRAFT` 상태로 편집 가능하되 운영에서 사용되지 않는다.
5. 제안된 표식 문법 v0.8의 `$$field.path$$`, `{{group.output}}`, `##field|type|unit##`, `{%if rule%}...{%end%}`, `{%repeat list%}...{%end%}`를 정식으로 사용한다. **기존 `_byh`의 `$$Analyte$$`, `$$[종]$$`, `{%if Full validation=...%}`, `{%repeat= 분석개시일...%}` 등은 정식 문법이 아니므로 변환/승인 전 정규화 대상**이다.
6. 본 단계는 표지와 **6. 기기까지 실제 생성·검증**한다. 7장 이후는 목차/본문 존재 및 후속 범위로 남기고, 전체 35쪽 문서 발행 PASS로 오인하지 않는다. 1차 생성은 `PARTIAL_PREVIEW`/`TEST_ONLY` 표시와 감사기록을 남기고 공식 GCLP 발행은 별도 게이트에서 허용한다.

## 1. 파일 대조에서 확인한 사실

| 항목 | 작성용 Template `_byh` | Tamsulosin 사례 | 설계 조치 |
|---|---|---|---|
| 표지 제목 | `$$[종]$$ $$[생체 매질]$$ ... $$Analyte$$` | 사람 혈장 중 Tamsulosin | 종·매질은 코드, 분석물질은 물질 마스터; 한·영 출력형 별도 |
| 검증 유형 | Full / Partial을 `{%if ...=...%}`로 표시 | Full Validation 문단 | 승인 조건 규칙과 절 단위 선택으로 변환 |
| 과제 번호 | `$$DDS**-***_***_FV$$` | `DDS26-482_TAM_FV` | `study.study_no` |
| 계획서 번호 | `$$DDS**-***_***_FV_P$$` | `DDS26-482_TAM_FV_P` | `document.protocol_no` (생성 규칙은 별도 승인) |
| 문서 버전·Draft | `$$(Ver. 01)$$`, `$$(Draft01)$$` | Ver. 01, 최종본 표지에는 Draft 미표시 | `document.version_label`, 상태별 Draft 표시 규칙 |
| 기관·주소 | 기관 이름/한·영 주소/전화/웹사이트가 `$$실제 문구$$` 형태 | 기관명 및 일부 `!!!` 잔존 | 기관 마스터+과제별 기관 스냅샷; 미치환은 검증 오류 |
| 사용자 | 분석책임자/운영책임자 및 `$$[성명]$$` | 실제 문서에도 `!!!분석책임!!!` 등의 미치환 존재 | 역할별 사용자 참조와 서명 상태 분리 |
| 분석 일정 | ` {%repeat= 분석개시일 ... %}` 등 4행 | `2026/07/28`, `2026/07/28`, `2026/11/13`, `2026/11/20` | 반복이 아닌 명명된 DATE 필드 4개 |
| 분석방법 요약 | 14행×2열 표 | Tamsulosin, Tamsulosin-d4, Human plasma, EDTA-K2 등 | 코드+마스터+숫자/UNIT+검량/QC 파생값 복합 바인딩 |
| 표준품 | 표 5·6, 동일 placeholder가 여러 항목에 반복 | Tamsulosin Hydrochloride / Tamsulosin-d4 HCl, Lot 등 | `material` + `material_lot` + 과제별 선택 스냅샷 |
| 시약 | 표 7의 각 행에 `{%repeat= ... %}` | 4개 시약(Acetic acid 등) | 단일 반복 블록 `reagents[]`로 변환; 정렬/누락 검증 |
| 생체시료 | 혈장·전혈 후보/항응고제 조건 문구 | Human plasma/EDTA-K2 | 선택값/조건부 블록; 다른 시료 문단 제거 |
| 기기 | 표 8의 LC/MS/MS 2행에 `{%repeat= ... %}` | LC `- LC-40`/Japan, MS/MS `TQ5500+(2)`/USA | 기기 마스터 + 과제별 장비 선택; 모델/호기 분리 검토 |

**원본 조사 수치:** `_byh` Word에 총 26개 표와 Word 주석 44개, 실제 Tamsulosin Word에 총 23개 표가 있으며, **1차 범위의 업무 표는 표 0~8(0-based, 총 9개)**이다. 템플릿 페이지 레이아웃 및 번호 목록은 수정하지 않고 비교 시험한다. 본 표의 수치는 첨부 파일 직접 읽기 기준이다.

### 1.1 Tamsulosin 샘플 값 (시험용 시드만, 승인 마스터 아님)

| 구분 | 실제 값 |
|---|---|
| Study No. | `DDS26-482_TAM_FV` |
| Protocol No. | `DDS26-482_TAM_FV_P` / Ver. 01 |
| 분석물질/내부표준물질 | Tamsulosin / Tamsulosin-d4 |
| 종·매질·항응고제 | Human / Plasma / EDTA-K2 |
| 전처리법 | Protein precipitation |
| 검출 | LC/MS/MS (ESI, Positive ion mode, MRM) |
| 혈장 사용량 | 100 μL |
| 회귀/정량 | Linear, weighting 1/x² / Peak area ratio |
| 농도단위 | ng/mL |
| 검량 레벨 | 0.1, 0.2, 0.5, 1, 2, 5, 10, 50 |
| QC 레벨 | LLOQ 0.1, QL 0.3, QM 15, QH 40 |
| 분석 일정 | 2026/07/28, 2026/07/28, 2026/11/13, 2026/11/20 |
| 표준품 Lot | R161A0 / 1708-013A5 |
| 표준품 MW | 444.97 (As Tamsulosin 408.51) / 449.00 (As Tamsulosin-d4 412.54) g/mol |
| 시약 4종 | Acetic acid, Acetonitrile, Deionized water, Formic acid |
| 장비 | LC `- LC-40` (Japan), MS/MS `TQ5500+(2)` (USA) |

**검증 주의:** 실제 Word의 `Manufacturer` 등에 `-`, `N/A`, `Current Lot`이 존재한다. 이를 자동으로 모두 `NOT_APPLICABLE`로 해석하지 말고 업무 승인된 상태/표현 규칙과 연결한다. 실제 문서 안의 `!!!` 미치환은 레퍼런스의 **데이터 공백**으로 취급한다.

## 2. 화면 A — 분석 조건 코드 관리

### 2.1 목적·메뉴
- 메뉴: `기준정보 > 분석 조건 코드 관리` (BDA 내부 공통코드 메뉴와 구분)
- 탭: `코드 그룹`, `코드 항목`, `개정안`, `승인/이력`, `사용처/영향 분석`
- 기본 목록: 그룹 코드, 설명, 최신 승인 개정, 사용 여부, 승인자/승인일, 현재 개정안 상태, 사용처 수.
- 권한: 작성자(CODE_EDITOR), 승인자(CODE_APPROVER), 조회자(CODE_VIEWER) 권한을 분리. 역할 매핑은 기존 권한 모델 사용.

### 2.2 1차 시드 코드(확정 전 분석사업실 확인 필요)

| 그룹 | 후보 코드 | Word 출력/활용 | 비고 |
|---|---|---|---|
| `species` | `human`, `rat`, `beagle` | 사람 / Human 등 | `_byh` 주석 1 근거 |
| `matrix` | `plasma`, `whole_blood`, `serum`, `urine` | 혈장 / Plasma 등 | 주석 2 근거 |
| `validation_type` | `full`, `partial` | 2.2·4장 조건 제어 | Full/Partial 두 문단 |
| `anticoagulant` | `edta_k2`, `sodium_heparin` | EDTA-K2 등 | 미사용 시 상태 `NOT_APPLICABLE` |
| `preparation_method` | `ppt`, `lle`, `spe` | 단백질 침전법 / Protein precipitation 등 | 문장·표에서 일관 사용 |
| `ionization` | `esi`, `apci` | ESI/APCI | 검출 조건의 일부 |
| `polarity` | `positive`, `negative` | Positive/Negative ion mode | 기기/분석 조건 |
| `weighting` | `inv_x2`, `inv_x` | 1/x², 1/x | 회귀식 가중치 |
| `quantification` | `peak_area_ratio` | Peak area ratio | 문안 코드 후보 |
| `storage_condition` | `freezer_protected_light`, `refrigerator` 등 | 저장조건 표시 | 표준품 Lot 고유 조건과 마스터 속성 구분 |

**UNIT (`μL`, `ng/mL`, `g/mol`, `%`)은 BDA 기존 공통 코드 그룹 및 단위 확장 속성으로 관리하고, 분석 조건 코드로 중복 생성하지 않는다.** 기관/사용자/물질/Lot/시약/장비는 단순 코드가 아닌 업무 마스터를 사용한다.

### 2.3 '승인 완료 후 수정 가능'의 정확한 구현

**정책:** 운영에서 유효한 코드 항목은 승인 완료 시점부터 불변이다. '수정' 버튼은 운영 행을 편집하는 것이 아니라 **승인본에서 신규 개정 초안 생성(Create Revision)** 버튼이다. 신규 개정의 저장/제출/승인을 거쳐 활성화한다.

```mermaid
flowchart LR
 A[신규 코드 또는 개정 초안] --> B[DRAFT 편집/저장]
 B --> C[SUBMITTED 승인 요청]
 C --> D{승인자 심사}
 D -->|반려| E[REJECTED 보완 후 신규 제출]
 E --> B
 D -->|승인| F[APPROVED 불변 revision]
 F --> G[ACTIVE 새 과제/작성 중 재확인 대상]
 G -->|수정 요청| H[새 개정 초안 생성]
 H --> B
```

- **최초 등록:** `DRAFT → SUBMITTED → APPROVED → ACTIVE`. 미승인 데이터는 운영 Dropdown에서 제외.
- **기존 승인 항목 수정:** 승인본을 복제해 새 revision을 생성. 변경 내역과 변경 사유 필수. 과거 승인본은 수정·삭제 금지.
- **승인자:** 코드 작성자와 별도 주체로 지정하는 것을 기본으로 하되 QA/분석사업실 승인 책임은 SOP로 확정. 승인·반려 모두 시각/사용자/사유 기록.
- **적용 시점:** 신규 과제는 유효일에 활성인 승인 개정 사용. 작성 중 과제는 자동 덮어쓰기 금지, 변경 영향 안내 후 사용자 재확인. Freeze/승인/서명된 문서는 기존 revision과 출력 스냅샷 불변.
- **승인 후 수정 가능 의미:** 승인된 코드를 삭제·덮어쓰는 권한이 아니라, **승인 코드에 대해 후속 개정을 생성할 수 있는 권한**. 새 개정 자체는 반드시 다시 승인되어야 운영 반영.
- **변경불가 필드:** 업무 식별용 stable key(`group_key`, `item_key`)는 버전 간 변경 금지; 변경해야 하면 별도 항목 등록·이전 관계 연결.
- **동시성:** optimistic revision 검사 및 이중 승인/경합 차단, 상태 전이 transaction+Audit 원자성.
- **중요:** 단순 `REVIEWED` 또는 `SUBMITTED` 상태를 `APPROVED`처럼 취급하지 않는다. `APPROVED`와 `ACTIVE`는 구분하여 발효일에 따라 적용.

### 2.4 저장 및 API(개념)

- `bda_analysis_code_group`: `group_id`, `group_key`, `label_ko/en`, `active_flag`, `approved_by/at`.
- `bda_analysis_code_item`: `item_id`, `group_id`, `item_key`, `current_approved_revision_id`(캐시/투영) 등 안정 식별자.
- `bda_analysis_code_item_revision`: `revision_id`, `item_id`, `revision_no`, `status`, `display_ko/en`, `outputs_json`, `effective_from/to`, `change_reason`, `created_by/at`, `submitted_by/at`, `approved_by/at`, `rejected_by/at`, `row_revision`.
- `bda_analysis_code_assignment`: `study_id`, `scope_key`, `group_id`, `item_id`, `item_revision_id`, `value_state`, `assigned_by/at`; nullable 복합 UNIQUE 대신 **정규화된 NOT NULL scope_key** 사용.
- 코드 사용처는 `bda_template_section_field`, `bda_template_binding`을 JOIN한 **VIEW**로 제공; 별도 코드사용처 복제 테이블 금지.
- API 예시: `GET /api/analysis-codes/groups`, `POST /.../items`, `POST /.../items/{id}/revisions`, `POST /.../revisions/{id}/submit`, `POST /.../revisions/{id}/approve`, `POST /.../revisions/{id}/reject`, `GET /.../revisions/{id}/impact`.
- 승인은 권한/상태/동시성/변경 사유 검사 이후 DB commit과 감사 기록이 함께 성공해야 한다.

## 3. 화면 B — 문서 매핑 관리

### 3.1 화면 레이아웃
- **상단:** 문서 유형 MVP, Template 버전, 표시범위 `COVER / HEADER / FOOTER / BODY`, 분석 구역 `~6. 기기`, 오류·미확정 배지, 컴파일 검증 상태.
- **좌측:** 의미 기반 목차 Tree (표지 별도, 1 서명, 2 개요, 3 목차, 4 분석방법, 5 분석재료, 6 기기). 하위 2.1~2.4/5.1~5.3; 각 절 아래 `BLOCK` 표시.
- **중앙:** 선택 절/블록 Word 미리보기; 사용자 선택시 바인딩 범위 테두리 강조. 실제 대상 위치 breadcrumb (`5 분석재료 > 5.2 시약 > 표 7 > 행 item > CAS No.`).
- **우측:** 선택 앵커의 source type, `field_key`, Word 표식 원문, 정규화된 표식, value state, unit_code, 조건 룰/반복 소스, 매핑 상태, 테스트값, 연결된 전 문서 사용처.
- 검색: Word 표식/필드/목차/테이블/미매핑/승인필요 필터.
- 정식 사용자 입력 화면에서도 section→block→field 탐색 지원, 여기서 관리하는 '문서 위치'는 실제 앵커 ID와 stable binding key 기준.

### 3.2 1차 목차·블록 인벤토리

| 내부 section_key 예시 | 표시 제목 | 문서 블록/원천 |
|---|---|---|
| `MVP.SEC.SIGNATURE` | 1. 서명 | 표 0/1: 기관명, 역할, 사용자, 수기/전자서명 영역 |
| `MVP.SEC.OVERVIEW` | 2. 개요 | 절 그룹 |
| `MVP.SEC.DESCRIPTIVE_TITLE` | 2.1 서술적인 제목 | 종/매질/분석물질 텍스트 합성 |
| `MVP.SEC.VALIDATION_PURPOSE` | 2.2 밸리데이션 목적 | Full/Partial 승인 문안 조건부 블록 |
| `MVP.SEC.PEOPLE` | 2.3 분석 관련자 | 표 2: 분석책임자, 분석담당자 |
| `MVP.SEC.SCHEDULE` | 2.4 분석 일정 | 표 3: 날짜 4개 고정행 |
| `MVP.SEC.TOC` | 3. 목차 | Word TOC 필드 갱신(업무 데이터 직접 입력 X) |
| `MVP.SEC.METHOD_SUMMARY` | 4. 분석법밸리데이션 분석방법 | 두 문안 + 표 4(14행) |
| `MVP.SEC.MATERIALS` | 5. 분석재료 | 5.1/5.2/5.3 그룹 |
| `MVP.SEC.STANDARD_MATERIAL` | 5.1 표준품 | 표 5/6: analyte/ISTD 표준품 Lot, 순도·MW 등 |
| `MVP.SEC.REAGENTS` | 5.2 시약 | 표 7: 시약 0..N개 행 반복 |
| `MVP.SEC.MATRIX` | 5.3 생체시료 | 유형별 포함/제외 문단, 항응고제, 보관조건 |
| `MVP.SEC.EQUIPMENT` | 6. 기기 | 표 8: LC, MS/MS; 기기 속성 및 호기 |

**앵커**: `bda:...` SDT tag는 template_version+binding occurrence 기준 유일. `_Toc` 자동 북마크와 페이지번호로 매핑하지 않는다. `section_key`에는 표시 번호를 넣지 않는다.

### 3.3 주요 매핑 사전 (1차)

| Word 위치 | 표식 원문 예 | 정식 필드/표식 예 | 데이터 출처 | Tamsulosin 비교값 |
|---|---|---|---|---|
| COVER/header | `$$DDS**-***_***_FV_P$$` | `$$document.protocol_no$$` | PROJECT | DDS26-482_TAM_FV_P |
| COVER | `$$DDS**-***_***_FV$$` | `$$study.study_no$$` | PROJECT | DDS26-482_TAM_FV |
| COVER/body | `$$Analyte$$` | `$$study.analyte_display_name$$` | MASTER/PROJECT 표시스냅샷 | Tamsulosin |
| COVER/2.1 | `$$[종]$$` | `{{species.ko}}` | ANALYSIS_CODE | 사람 |
| COVER/2.1 | `$$[생체 매질]$$` | `{{matrix.ko}}` | ANALYSIS_CODE | 혈장 |
| 2.2 | `{%if Full validation= ... %}` | `{%if validation.full%}...{%end%}` | CONDITION/TEXT_REV | Full 문안만 |
| 2.3 table 2 | `$$[성명]$$`(반복) | `$$study.person.analysis_manager.name$$` / `$$study.person.analyst.name$$` | MASTER: 각 역할 | 실제 문서 미치환 — 골든 값 없음 |
| 2.4 table 3 | `{%repeat= 분석개시일 ... %}` | `$$study.analysis_start|date:yyyy/MM/dd$$` 등 4개 | PROJECT/DATE | 2026/07/28 등 |
| 4 table 4 | `$$[ISTD]$$` | `$$study.istd_display_name$$` | MATERIAL/MASTER | Tamsulosin-d4 |
| 4 table 4 | `$$EDTA-K2 / Sodium heparin$$` | `{{anticoagulant}}` | ANALYSIS_CODE | EDTA-K2 |
| 4 table 4 | `$$Protein precipitation / ...$$` | `{{preparation_method.en}}` | ANALYSIS_CODE | Protein precipitation |
| 4 table 4 | `$$***$$ $$μL$$` | `$$study.assay_volume|decimal:0$$` + approved UNIT label | DECIMAL+UNIT | 100 μL |
| 4 table 4 | `$$1/x2 or 1/x$$` | `{{weighting}}` | ANALYSIS_CODE | 1/x² |
| 4 table 4 | `$$[농도단위]$$` | `$$study.concentration_unit_display$$` | UNIT | ng/mL |
| 4 table 4 | 검량·QC placeholder | `$$study.calibration_range_display$$`; `$$study.qc_summary_display$$` | DERIVED: levels | 8개 레벨 / QC 4개 |
| 5.1 table 5/6 | `$$[Lot No. or Batch No.]$$` | `$$item.lot_no$$`(material role context) | MATERIAL_LOT | R161A0 / 1708-013A5 |
| 5.1 table 5/6 | 분자량 placeholder | `$$item.molecular_weight_display$$` | MATERIAL_LOT+UNIT+DERIVED | 444.97 (as 408.51), 449.00 (as 412.54) |
| 5.2 table 7 | `{%repeat= Acetic acid ...%}` | `{%repeat study.reagents%}` + `$$item.name$$`, `$$item.cas_no$$`, `$$item.specification$$`, `$$item.manufacturer$$` + `{%end%}` | REPEAT/REAGENT | 4개 행 |
| 5.3 | `$$human plasma$$` 등 | `{{species.en}} {{matrix.en}}`, 승인된 조건 단락 | CODE/CONDITION | Human plasma |
| 6 table 8 | `{%repeat= LC...%}` | `$$item.name$$`, `$$item.model$$`, `$$item.manufacturer$$`, `$$item.country$$` | EQUIPMENT/REPEAT | LC - LC-40, MS/MS TQ5500+(2) |
| FOOTER | `$$BPF/ANA/D/023_05$$` | `$$template.form_no$$` | TEMPLATE_METADATA | BPF/ANA/D/023_05 |
| FOOTER | `$$2026/04/30$$` | `$$template.effective_date|date:yyyy/MM/dd$$` | TEMPLATE_METADATA | 2026/04/30 |

**매핑 시 주의:** `study.analyte_display_name` 등은 권장 **논리 필드 키**이며 실제 물리 DB에 동일 컬럼이 있다는 뜻은 아니다. v0.7의 필드사전/실제 DB에 연결하는 mapping adapter를 만들고 최종 FS에서 확정한다. 기관/서명자/기기 제조사 `-` 등의 실사용 값은 실제 사례를 근거로 확정값으로 채워 넣지 않는다.

### 3.4 작성본 표식 정규화 규칙 (운영상 필수)

| 발생 패턴 | 예 | 처리 |
|---|---|---|
| placeholder 대신 표시 예시가 들어 있음 | `$$Analyte$$`, `$$인바이츠바이오코아㈜$$` | 필드 사전과 **명시적 승인 매핑** 시 정규 필드로 변경; 문자열 추론만으로 확정하지 않음 |
| 동일 placeholder가 역할마다 다름 | `$$[성명]$$` 두 위치 | Word 위치/역할별 field_key 구별. 자동 분리 실패 시 매핑 REVIEW |
| 잘못된 조건 문법 | `{%if Full validation= 문장 %}` | rule_key 기반 개폐형 지시어로 정규화. 문장 포함/제외 단위는 절·블록 범위 |
| 잘못된 반복 문법 | `{%repeat= 분석개시일 yyyy/mm/dd %}` | 4개 DATE 필드로 전환. 반복 데이터 아님 |
| 행별 repeat 지시어 | `{%repeat= Acetic acid ...%}` | 하나의 반복 영역 + item 필드. Excel/Word 입력 순서가 아니라 승인 정렬 정책 적용 |
| 설명과 옵션 한 덩어리 | `EDTA-K2 / Sodium heparin`, `1/x2 or 1/x` | 코드 한 개 선택 + 코드 revision의 승인 표시명 출력 |
| 인라인 조건문 | `{%if 단일제제가 아닌 경우= 병용약물효과,%}` | 승인 조건 DSL로 문구 포함/제외, 조사/문장부호 시험 |
| Template 메타데이터 | 양식번호/시행일 | 과제 데이터와 분리, 템플릿 버전에서 공급 |
| 기존 실제 문서 `!!!` | 기관명/서명자 | 미치환 오류로 인식; 예상값을 임의 생성하지 않음 |

### 3.5 매핑 저장/검증 규칙
- 신규 등록 시 Template 버전, scope, section_key, block_key, binding_key, SDT tag, source_type, field_key/code_group, approved revision, required_when, 단위, 포맷, Word OOXML 경로를 기록.
- 매핑 수정은 템플릿 `DRAFT`에서만. `APPROVED` 템플릿은 신규 템플릿 개정본으로 복제 후 수정.
- 동일 field_key의 다중 사용처는 허용하되 고유 binding_key 충돌은 차단.
- 선택한 섹션에 `PROJECT`, `MASTER`, `ANALYSIS_CODE`, `UNIT`, `REPEAT`, `DERIVED`, `CONDITION`, `TEMPLATE` 타입을 표기.
- `UNSET/NOT_APPLICABLE/VALUE` 정책은 필드사전과 조건 규칙으로 평가. 활성 필수 필드가 UNSET이면 공식 생성 차단.
- 검사 실패 시 breadcrumb, 원본 표식, 오류 코드, 조치 필요 데이터 표시.

## 4. 화면 C — 문서 템플릿 관리

### 4.1 화면 구성 및 상태
- 목록: 문서 유형, 양식 번호, 발효일, 원본 파일명/해시, 작업본/승인본 해시, 컴파일러 버전, manifest 버전, 목차/블록/바인딩 수, 상태, 승인자/일시, 사용 과제 수.
- 상세 탭: **원본 관리 / 표식 검사 / 목차·블록 추출 / 바인딩 manifest / 비교 미리보기 / 승인·개정 이력 / 시험 생성**.
- 상태: `REGISTERED → DRAFT → LINTED → COMPILED → TESTED → SUBMITTED → APPROVED → ACTIVE` 및 `REJECTED/RETIRED`.
- 승인 후 템플릿 직접 업데이트 금지. 공식 생성은 ACTIVE 버전만 사용.

### 4.2 원본 처리
1. 원본 업로드 후 SHA-256, 양식번호/발효일, ZIP/OOXML/MIME/매크로/외부 링크, 주석/수정기록/헤더·푸터 검사.
2. `_byh` 표식을 **표식 검사 보고서**로 추출하고 1차 범위(표지~6장) 위치와 식별자를 매핑.
3. 기존 `$$...$$` / `{%...%}`가 정식 v0.8 문법에 어긋나면 원본 직접 수정 대신 **정규화 작업본 생성** 및 차이 목록 제시.
4. 워드 주석 44개는 전체 원본을 기준으로 분류 목록 보존. **1차 범위 안의 주석 분류 100%**, 전체 원본 발행 전에는 **전체 주석 100% 분류/미분류 0건**을 승인 요건으로 적용. 후속 범위 주석은 보류 상태로 관리하되 승인된 최종본으로 오인하지 않는다.
5. 정규화한 표식을 Word Content Control(SDT)로 컴파일하고 `tag=binding_key`와 manifest를 생성. 발생하는 `repeat/if`는 생성기가 처리하고 Word가 자동 실행한다고 가정하지 않는다.
6. Test 시드 `DDS26-482_TAM_FV`로 1차 범위를 출력하고 **문서별 값 비교·표 구조 비교·머리글/바닥글 비교** 보고서 생성.
7. 1차 부분검증 성적이 PASS하면 `TESTED/PILOT_APPROVED`(운영 배포와 구분), 전체 발행 템플릿 승인은 모든 절/필드/주석·CSV 승인 후 허용.

### 4.3 Word 내 '목차' 및 범위 처리
- 파서가 `List Paragraph`, `outlineLvl`, `numPr` 및 실제 Word 목록 구조를 해석. **목차 페이지에 인쇄된 번호나 `_Toc` 북마크를 안정 앵커로 사용하지 않는다**.
- 작성용 `_byh`에서 본문 `서명`, `개요`, `목차`의 **문단 원문 텍스트와 인쇄 목차 번호가 다르게 보일 수 있음**. 시스템은 논리 section_key에 연결하고 `display_number`는 승인된 Word 번호 목록/TOC 갱신 결과에 따른다.
- 표지는 별도 `COVER`; 헤더/푸터도 `HEADER/FOOTER` scope. 5.1 표준품은 실제 표 5/6을 별도 블록으로, 5.2 표 7, 6. 기기 표 8을 연결.
- **범위 밖 7장 이후 절을 삭제하지 않는다.** 부분 테스트 생성 시 파일 사본에서 단독 시나리오를 수행하되 전체 원본을 변경하지 않는다.

### 4.4 추천 API
`POST /api/templates/upload`, `POST /api/templates/{versionId}/lint`, `POST /api/templates/{versionId}/normalize`, `POST /api/templates/{versionId}/compile`, `GET /api/templates/{versionId}/manifest`, `POST /api/templates/{versionId}/test-generate`, `POST /api/templates/{versionId}/submit`, `POST /api/templates/{versionId}/approve`, `POST /api/templates/{versionId}/revisions`.

## 5. 논리 DB 변경안 (기존 테이블 조사 후 확정)

| 테이블 / 뷰 | 핵심 필드/용도 |
|---|---|
| `bda_analysis_code_group` | 분석 조건 그룹, 승인 책임/활성 상태 |
| `bda_analysis_code_item` | stable item key, 최신 승인 개정 참조 |
| `bda_analysis_code_item_revision` | 코드별 불변 개정, 승인 workflow, 한영 표시/출력, effective_from/to |
| `bda_analysis_code_assignment` | 과제별 코드 선택과 승인 개정 스냅샷, NOT NULL scope_key |
| `bda_template_section` | 의미 기반 키, 부모, 표시 번호/순서, 템플릿 버전 |
| `bda_template_block` | 문단/표/조건 블록, 앵커, 표시경로 |
| `bda_field_definition` | 필드 논리키, 타입, 3상태, UNIT, 원천 타입 |
| `bda_template_section_field` | 목차/블록-필드 연결 (값 자체 중복 저장 금지) |
| `bda_template_binding` | SDT/binding_key, 문서 scope, 데이터 소스, 포맷/룰 |
| `bda_template_compile_job` | 검사/정규화/컴파일/테스트 작업 이력 |
| `bda_template_manifest` | manifest JSON/schema/hash, 컴파일 버전 |
| `bda_marker_issue` | 표식 오류·미분류 주석·수동 확인 목록 |
| `bda_code_usage_view` | 바인딩으로부터 계산된 코드 사용처 뷰 |
| `bda_audit_log`/`bda_audit_change` | 코드·템플릿·매핑·시험생성 변경 전후/원인·사용자·시각·연계 ID |

중복 DDL 생성을 방지하기 위해 W00에서 기존 구현의 동등 테이블 여부를 확인한 후 `expand → migrate → contract` 방식으로 적용. 기존 기본 기능/공식 기록/감사기록 삭제 금지.

## 6. CSV / 21 CFR Part 11 관련 통제

- 공식 전자기록 또는 Part 11 적용 여부는 ER/ES 영향평가로 별도 확정. **관리 기능 구현만으로 Part 11 준수 선언 금지**.
- 코드 신규 등록/개정안 생성/제출/승인/반려/활성화/폐기, 코드 선택, 매핑 등록·수정, 템플릿 업로드·정규화·컴파일·승인, 시험 생성, 발행 요청/실패 이벤트를 Audit Trail로 기록.
- 감사 필드: actor, UTC event time, entity/study/document/template IDs, section_key, block_key, field_key, binding_key, action, old/new, reason, approval state, revision, correlation_id, result.
- 변경과 감사 저장은 원자적(동일 transaction 또는 검증 가능한 동등 메커니즘)이어야 하며, 감사 기록 실패 시 규제 관련 원본 변경을 commit하지 않음.
- 코드/템플릿/매핑의 **APPROVED revision 불변**, 신규 활성 revision 사용 시 작성 중 문서는 재확인 표시, 확정 문서는 snapshot 유지.
- 공식 전자서명을 적용하는 단계에는 서명과 승인된 기록 해시/버전의 결합, 서명 의미/시각, 재인증/권한 검사, 서명 취소 이력 및 표시를 추가. 표 0/1의 인쇄된 서명칸은 그 자체 전자서명이 아님.
- 테스트용 문서에는 `TEST_ONLY` 메타데이터, 생성자, 기준 템플릿 버전, 시드 자료 식별자, 해시와 감사 참조를 보관하고 운영 문서로 유통 차단.

## 7. 단계별 개발 태스크 및 게이트

| 단계 | 세 화면 개발 범위 | PASS 조건 |
|---|---|---|
| W00 | 현행 소스/DB/문서/권한 read-only 인벤토리 | 기존 기본 기능·보존 기록 식별 |
| G2a-1 | 템플릿 등록/목차·블록 추출, 표식 진단/정규화 최소, 문서 매핑 1차, 시드 코드 읽기, Audit Trail | 표지+2.2 조건 문안+4장 요약표+5.2 시약 반복+6장 기기 범위의 바인딩 시연; 장별 미매핑 보고 |
| G2a-1b | **분석 조건 코드 관리 UI 및 승인 후 개정**, 코드 버전/할당, 조건 룰, Template 정규화/컴파일, 서식 검사 | 비승인 코드 사용 0건, 승인본 수정 불가, 변경안 재승인, 1차 주석 분류 완료 |
| G2a-1c | 표지~6장 실제 데이터 입력 연계, 전체 테이블 0~8, 시각 비교, 위치 점프 및 이력 | MVP 사례 기반 모든 필드/기구문/표/머리글·바닥글 평가, 미치환 0(필수값 실제 입력 제공 시) |
| G2a-2 | SAP 실제 양식으로 엔진 일반화 | 공통 엔진 재사용성 검증 |
| G2b/G2c | 7장 이후 + 전체 생성, 계산, TOC/쪽번호, 공식 ER/ES 및 CSV | OQ/PQ/VSR/QA 승인 이후 운영 발행 |

**게이트 주의:** `G2a-1`의 범위는 구현 검증을 위한 최소 PoC이며, 첫 6장 전체를 업무 승인할 의무는 `G2a-1c`에서 충족시킨다.

## 8. 수용 기준 — 개발 및 CSV RTM 후보

| ID | 수용 기준 |
|---|---|
| `P1-AC-01` | 1차 범위 표지/1~6장 및 업무 표 0~8의 목차·블록 인식/위치 breadcrumb가 승인된 Word 원본과 일치한다. |
| `P1-AC-02` | 원문 `$$Analyte$$`, `$$[종]$$` 등은 명시된 매핑 규칙으로 정규화되고, 미등록 키를 자동 추측해 운영 생성하지 않는다. |
| `P1-AC-03` | 2.3의 동일 `$$[성명]$$` 두 위치는 각각 분석책임자·분석담당자에 연결되고, 권한/역할의 유효성이 검증된다. |
| `P1-AC-04` | 2.4 일정 4개는 반복목록으로 늘어나지 않고 정확한 날짜와 지정 서식으로 생성된다. |
| `P1-AC-05` | 2.2와 4장의 Full/Partial 문단은 승인 조건 규칙에 따라 정확히 하나 또는 승인된 구성만 출력된다. |
| `P1-AC-06` | 4장 요약표의 종/매질/항응고제/전처리법/단위/검량·QC 값이 동일 원천 필드·코드 버전에서 일관되게 출력된다. |
| `P1-AC-07` | 표준품 2종의 Lot, 순도, MW, 보관/유효정보를 별개 Material Lot/Role에서 조회하고 잘못된 상호 참조가 없다. |
| `P1-AC-08` | 시약 목록 0..N행 반복과 기기 LC/MS/MS 블록이 Word 병합셀/표 머리글/서식을 유지한다. |
| `P1-AC-09` | 코드 `DRAFT`/`SUBMITTED`/`REJECTED`는 선택할 수 없고, `APPROVED/ACTIVE`만 운영에 반영한다. |
| `P1-AC-10` | 승인 완료한 코드 revision의 직접 수정·삭제가 불가능하며, 변경 요청은 신규 revision으로 제출·재승인한다. |
| `P1-AC-11` | 코드 변경 시 작성 중 과제는 영향 목차 재확인, Freeze/승인된 전자기록은 당시 revision 유지. |
| `P1-AC-12` | 코드/템플릿/매핑의 승인·반려 및 수정 전후·사유/사용자/시각을 Audit Trail에 남기고 감사 저장 오류 시 작업 실패 처리한다. |
| `P1-AC-13` | Word 원본과 작업본/컴파일본의 해시·버전이 연결되며, 승인 버전은 불변이다. |
| `P1-AC-14` | 작성용 표식, Word 댓글, `!!!` 잔존을 검출하여 공식 발행 차단하고, 테스트 범위의 미완료는 `TEST_ONLY`로 구분한다. |
| `P1-AC-15` | `UNIT`은 BDA 공통코드를 참조하고 분석 조건 코드 마스터에 동일 단위 정의가 중복되지 않는다. |
| `P1-AC-16` | Tamsulosin 사례에서 알려진 값은 비교하고, `!!!` 잔존 등 알려지지 않은 필드는 임의로 채우지 않고 누락으로 보고한다. |
| `P1-AC-17` | 원본에서 5장은 분석재료, 6장은 기기임을 반영하며 목차 표시번호 변경 시 의미 키 바인딩이 유지된다. |
| `P1-AC-18` | 실제 소스/DB 삭제 없이 새 기능을 병행하고 공통 기능 회귀시험 및 전자기록 보호가 확인된다. |

## 9. 개발 시작 시 전달할 작업 지시문

> BDA v0.7 및 Word Template v0.8 설계를 기준으로, 이번 1차 개발은 첨부 `_byh` 분석법밸리데이션 계획서의 표지~**6. 기기**만 다룬다. Tamsulosin 사례 문서는 데이터 비교 시드로 사용하되 `!!!` 잔존을 정확한 값으로 추측하지 않는다. 기존 `$$실제 문구$$`, `{%if ...=...%}`, `{%repeat=...%}`는 정식 marker language로 정규화하고 승인 manifest/SDT 기반 생성에 연결한다. `분석 조건 코드 관리`, `문서 매핑 관리`, `문서 템플릿` 세 화면을 우선 개발한다. 분석 조건 코드의 최초 등록 및 개정은 **승인 완료 후만 운영 적용**하며 승인본은 수정 금지, 후속 수정은 **신규 revision 작성→제출→승인→활성화**로 처리한다. `UNIT`은 BDA 공통코드를 사용하고 기관/사용자/물질/시약/기기는 별도 마스터를 사용한다. Audit Trail, 해시, 스냅샷, 상태 기반 접근제어, CSV 수용시험 후보를 함께 구현한다. G2a-1 결과는 TEST_ONLY이며 전체 공식 계획서 발행 PASS로 간주하지 않는다.

## 10. 확인 및 승인 필요 항목

1. 분석 조건 코드 최종 승인 권한(분석책임자/운영책임자/QA), 작성자-승인자 분리 범위와 발효일 정책.
2. 실제 사례에서 `!!!`로 남은 기관/담당자에 적용할 승인된 실데이터와 사용자 역할 관계.
3. 분석물질명 대소문자·한글 조사 규칙과 Species/Matrix의 국영문 조합 문법.
4. 장비 `- LC-40`, `TQ5500+(2)`의 model/호기 구분 규칙 및 제조사 `-` 의미.
5. 서명/날짜 출력이 전자서명인지 단순 인쇄 후 서명 공간인지 운영 범위.
6. 템플릿 발효일/양식번호 변경 승인과 코드/문안 버전 관리 SOP.
7. 기존 UI/DB 명칭 및 재사용 여부는 W00 소스·스키마 실사 후 최종 결정.

---

**버전 이력:** v0.9 / 2026-11-26 / MVP 표지~6장 실파일 대조, 3개 화면 설계, 승인된 분석 조건 코드 개정 절차, SDT/CSV 수용 기준 추가.

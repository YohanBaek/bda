"""Rebuild reviewed documentation from metadata only; never connects to or writes a DB."""
from pathlib import Path
import json, re, collections, hashlib, datetime

HERE = Path(__file__).resolve().parent
old = (HERE / 'build_final.py').read_text('utf-8')
# Reuse the existing Korean logical-name dictionary and the full schema renderer.
exec(old[:old.index('MIG=[]')])
exec(old[old.index('MIG=[]'):old.index('put((Path(__file__).parent')].replace('assert len(MIG)==51', 'assert len(MIG)==52'))
parts = []
put((HERE / 'narrative_v073.md').read_text('utf-8'))

def block(start, end):
    a = old.index(start)
    return old[a:old.index(end, a)]

exec(block("put('\\n<a id=\"schema\"", "put('\\n<a id=\"fields\""))

base_keys = {f['field_key'] for f in J['fields']}
extra = [f for f in LIVE['fields'] if f['field_key'] not in base_keys]
first = {f['field_key']: f['first_catalog_revision'] for f in LIVE['field_first_catalog']}
unresolved = [f for f in extra if not f['physical_source_path'] or not f['read_adapter_id']]
put('\n<a id="fields"></a>\n\n## 9. 실제 DB 필드 사전 전체 정의 — 206개\n')
put('전체는 실제 MariaDB 정의 메타데이터이며 사용자 입력값은 제외했다. V51 클린 재현 118개와 로컬 추가 88개를 구분한다. V52는 그중 method.detection의 ID를 보존해 정식 코드 원천으로 보완했다. V52 클린 재현은 119개, 로컬은 206개이며 서로 같은 seed라고 주장하지 않는다. 기존 불변 ID/할당 키/카탈로그를 삭제하거나 재할당하지 않았다.\n')
put(f'추가 88개 중 물리 경로 또는 어댑터 미정은 {len(unresolved)}개다. 현재 카탈로그 최초 등장 revision은 추적 가능하나 원래 INSERT 수행자·등록 시각·업무 승인 증거를 대신하지 않는다. 빈 필드는 기술 매핑 후보에서 제외한다. 전체 출처·중복 판정 목록은 이 절과 [추가 필드 검토서](추가필드_88개_출처검토_20261214.md)에 수록한다.\n')
table(['자료형', '실 DB 개수'], collections.Counter(f['value_type'] for f in LIVE['fields']).items())
for i, f in enumerate(LIVE['fields'], 1):
    put(f"### 9.{i}. {f['label']} — `{f['field_key']}`\n")
    origin = 'V'+str(J['field_first_migration'][f['field_key']]) if f['field_key'] in J['field_first_migration'] else ('V52 clean seed / local 기존 ID 보존' if f['field_key']=='method.detection' else 'V51 초기 seed 외; 원 INSERT 출처 미확인')
    rows = [('출처 분류', origin), ('카탈로그 최초 관측 revision', first.get(f['field_key'])), ('기술 후보 사용', '현재 원천 검증 필요' if f['physical_source_path'] and f['read_adapter_id'] else '미검증·후보 제외')]
    rows += [(logical(k), v) for k,v in f.items()]
    table(['속성', '실 DB 현재 정의 값'], rows)
put('V52는 RICH_TEXT_SNAPSHOT 4개 경로를 실재 bda_study_field.resolved_text로 정정했다. 과거 catalog snapshot은 불변 보존하고 새 catalog를 발행했다. legacy 가상 경로 해석은 과거 manifest 호환용이며 가상 테이블을 신규 물리 테이블처럼 정의하지 않는다.\n')
table(['V', '추가', '변경', '클린 누적 필드'], [(x['version'],x['added'],x['changed'],x['field_count']) for x in J['field_migration_counts'] if x['added'] or x['changed']] + [(52,1,'method.detection 및 rich-text metadata',119)])

rules = list(J['rules']) + [{
    'fieldKey':'method.detection','adapter':'ANALYSIS_CODE_OUTPUT',
    'physicalPath':'bda_analysis_code_item_revision.output_en',
    'selector':{'field_key':'method.detection','output':'output_en'},
    'storagePath':'bda_analysis_code_item_revision.output_en','valueType':'TEXT',
    'jdbcKind':'TEXT','link':{'sourceTable':'bda_analysis_code_assignment','sourceColumn':'item_revision_id','targetTable':'bda_analysis_code_item_revision','targetColumn':'item_revision_id'},
    'markerAliases':['분석방법'],'introducedBy':'V52 / TemplateOperationalSourceRules'
}]
put('\n<a id="source-rules"></a>\n\n## 10. 매핑 원천 규칙 전체 정의 — 역사 40개 + 후속 1개\n')
put('V48의 TemplateSourceRules 40개와 현재 런타임 TemplateOperationalSourceRules 41개를 구분한다. 현행 V48 검사는 동적 all().size()이며 37 고정 검사가 아니다. V1~V51과 역사 규칙 파일은 수정하지 않았다. 이전 수치 37 대비 3개가 언제 실 DB에 들어갔는지는 Java migration checksum=NULL·현재 행만으로 소급 확정할 수 없다. V52 1개는 명시적 후속 migration 이력이 있다. 모든 런타임 규칙은 실제 필드 metadata·selector·물리 컬럼·관계·원본 occurrence 검증 대상이다.\n')
for i, r in enumerate(rules, 1):
    put(f"### 10.{i}. `{r['fieldKey']}`\n")
    table(['속성','정의'],r.items())

exec(block("put('\\n## 11.", "put('\\n## 12."))
put('### 11.Parity. H2와 MariaDB의 알려진 보호 차이\n')
put('project17_code_use_delete는 MariaDB의 bda_analysis_code_item에 대한 BEFORE UPDATE로, state가 DELETED로 바뀔 때 bda_project_code_use 참조를 검사한다. 물리 DELETE 트리거가 아니다. 같은 이름의 H2 트리거/Project17SqlGuard 분기는 없지만 기존 AnalysisCodeSqlGuard가 AnalysisCodeUsage.used를 호출하며 이 함수가 bda_project_code_use를 검사하므로 **동작 보호 자체가 누락됐다는 주장은 정정한다**. H2 ProjectRegistryTest.inactiveMastersAreExcludedButRetainedSelectionRemainsReproducible의 사용 중 코드 논리 삭제 거부도 통과했다. H2 CODE_IN_USE와 MariaDB PROJECT_CODE_IN_USE의 오류 계약·잠금·경합 동등성은 격리 MariaDB에서 검증해야 한다. 이번 로컬 업무 DB에서 삭제 거부 시험은 수행하지 않았다.\n')
exec(block("put('\\n## 12.", "put('\\n## 13."))
exec(block("put('\\n## 13.", "put('\\n<a id=\"acceptance\""))

def ac_rows(path):
    result=[]
    for line in path.read_text('utf-8').splitlines():
        if re.match(r'^\|\s*(?:[A-Z0-9]+-)*AC-\d+\s*\|',line):
            cells=[x.strip() for x in line.strip('|').split('|')]
            assert len(cells)==5, line
            result.append(cells)
        elif re.match(r'^\|\s*V0(?:7|71|72|73)-\d+\s*\|',line):
            c=[x.strip() for x in line.strip('|').split('|')]
            assert len(c)==4, line
            result.append([c[0],'버전 추가·유지',c[3],c[1],c[2]])
    return result

baseline=ROOT/'docs/bda/v0.7.3/BDA_v0.7.3_Standalone_Integrated_Final.md'
acs=ac_rows(baseline);prior={r[0]:r for r in ac_rows(ROOT/'docs/bda/v0.7.2/baseline/BDA_v0.7.2_Standalone_Integrated_Final.md')}
assert len(acs)==246 and len({r[0] for r in acs})==246
gates=collections.Counter(r[3] for r in acs if r[1]!='RETIRE')
assert dict(gates)=={'W00':21,'G0':12,'G1':73,'G2':47,'G3':48,'G4':27,'G5':13}, gates
changed=[r[0] for r in acs if r[0] in prior and r!=prior[r[0]]]
put('\n<a id="acceptance"></a>\n\n## 14. 전체 AC 추적·게이트 검증 계획 — 246 ID\n')
put('v0.7.3 §10 전체 AC 원문을 사용한다. 기존 201 ID 판정은 KEEP 159 / REVISE 37 / RETIRE 5, 추가 V07 12 / V071 8 / V072 9 / V073 16이다. 전체 246개, RETIRE 제외 실행 241개다. 이전 정의서의 231이라는 수치도 정정한다(이전 원문 표의 실제 고유 ID는 230). 원문 기준 변경 기존 ID: '+', '.join(changed)+'.\n')
table(['주 게이트','실행 대상 AC'], [(g,gates[g]) for g in ['W00','G0','G1','G2','G3','G4','G5']])
put('아래 T-<AC ID>는 계획 시험 ID다. 각 게이트의 tests/rtm에 역할·scope·입력 전제·정상/거부/경합/Audit 실패 절차·기대/실제·마스킹 증거·commit/template/catalog/DB version·담당자·시각·편차·사람 승인을 기록한다. 단위/H2 테스트 통과를 전체 AC PASS로 대체하지 않는다. RETIRE는 원문 대체 ID를 추적하고 실행하지 않는다. 구현이 미완료인 상태에서 시험 결과를 PASS로 채우지 않는다.\n')
table(['AC ID','원문 판정','v0.7.3 수용 기준','주 게이트','후속·대체','계획 시험·증거 위치','실제 AC 판정'], [r+[('미실행; 대체 추적' if r[1]=='RETIRE' else f'T-{r[0]} / {r[3]}/tests/rtm.json#{r[0]}'), ('RETIRED' if r[1]=='RETIRE' else 'NOT_RUN / 게이트 통합 검증 필요')] for r in acs])

put('\n## 15. migration 전체 이력 및 원천 지문\n')
put('V1~V51은 변경하지 않았다. V52는 필드 원천·alias·새 불변 catalog·문서 유형 설명·metadata Audit만 보정하며 DDL은 없다. 실제 적용의 보호 데이터 checksum 동일 근거는 V52_local_metadata_repair.json이다. 기존 Java migration checksum=NULL은 원문/바이너리 동일성 증거가 아니므로 별도 파일 지문을 함께 기록한다.\n')
table(['V','형식','설명','소스 경로','SHA-256'], [(n,ext,desc,p.relative_to(ROOT).as_posix(),digest(p)) for n,p,desc,ext in MIG])
table(['실 DB rank','V','설명','종류','파일','checksum','성공'],[(x['installed_rank'],x['version'],x['description'],x['type'],x['script'],x['checksum'],x['success']) for x in LIVE['history']])
sources=[baseline,ROOT/'docs/bda/v0.7.2/baseline/BDA_MVP_Template_v0.7.docx',OUT/'live_mariadb_schema_evidence.json',OUT/'uiux_template_evidence.json',ROOT/'docs/bda/v0.7.3/G1/automatic_mapping_first_apply.json',ROOT/'docs/bda/v0.7.3/G1/V52_local_metadata_repair.json']
table(['근거 파일','SHA-256'],[(p.relative_to(ROOT).as_posix(),digest(p)) for p in sources])

put('\n## 16. 검증 결과·변경 범위·실행 한계\n')
put('최초 정의서의 소스 414개 변경 없음은 **개발 전 조사 시점**의 증거다. 이후 UIUX P1 및 이번 사용자 승인 범위의 소스를 수정했으므로 현재의 전체 보존 주장으로 사용하지 않는다. 기존 migration V1~V51 지문 비교, 변경 회귀, 실제 DB SELECT/해시·집계를 별도로 확인했다.\n')
result=json.loads((ROOT/'docs/bda/v0.7.3/G1/automatic_mapping_first_apply.json').read_text('utf-8'))
table(['항목','실제 결과'],[
    ('자동 매핑',result['applied']),('업무 승인·발행',result['stateAfter']),
    ('V52',json.loads((ROOT/'docs/bda/v0.7.3/G1/V52_local_metadata_repair.json').read_text('utf-8'))),
    ('현재 매핑 무결성 집계',LIVE['mapping_integrity']),
    ('변경 회귀','59개 고유 Java 테스트: 기존 관련 58개 및 추가 지연 조회/캐시 무결성 1개; 최종 실행 기록은 개발 결과서 참조'),
    ('실제 화면/재시작','수행하지 않음. 사용자 직접 확인'),
    ('전체 AC·QA/운영 승인','미수행; 기술 확정을 업무 승인으로 사용하지 않음'),
    ('미승인 실행','DROP/초기화/seed/계정 권한 변경/템플릿·문서 업무 승인 없음')])
put('오류가 발생했던 테스트는 fixture의 lifecycle ACTIVE 누락과 무결성 거부의 실제 예외 타입 기대 차이를 수정한 뒤 재검증했다. 실패 사실을 정상 동작 증거로 숨기지 않는다. 기술 매핑 완료 후에도 candidate finding 업무 확인·운영 적격 template 승인·공식 compile/manifest·Word 페이지/값 QA가 남는다.\n')

put('\n## 17. 실제 DB·템플릿·UI 확인 부록\n')
put('### 17.1 실제 DB 확인 시각과 출처\n')
put('마지막 SELECT 전용 조사 UTC: '+LIVE['inspection_at_utc']+' / 엔진 '+LIVE['server'][0]['server_version']+' / 세션 read-only='+str(LIVE['server'][0]['transaction_read_only'])+'. 설정의 비밀값은 메모리에서만 읽고 보고서·명령행에 출력하지 않았다. 실제 업무 입력값 대신 스키마·코드·catalog·집계만 수록했다. 이번 명시적 V52/매핑 쓰기와 조사 트랜잭션은 구분한다.\n')
table(['정합성 항목','집계'],[('예정/legacy 분석개시일',LIVE['analysis_start_consistency']),('원본 저장 해시·크기',LIVE['template_storage_verification']),('매핑 상태',LIVE['template_mapping_counts']),('compile 집계',LIVE['compile_counts']),('문서 상태 건수',LIVE['document_status_counts']),('catalog 이력',LIVE['field_catalog_history'])])
put('분석개시일=계획일 확정 결정에 따라 Word는 schedule.ANALYSIS_START.planned를 연결했다. legacy Study.analysis_start NULL 불일치는 투영 반영 전 편차이며 실제일 선택 정책이 미정이라는 뜻이 아니다. 실제 업무 날짜를 덮어쓰지 않았다.\n')
put('직접 조사에 사용한 계정에서 관측한 전역 권한은 '+str(len(LIVE['global_privileges']))+'종이다. 이 계정을 최소 권한 앱 계정으로 인증하지 않는다. 관측 권한명: '+', '.join(x['privilege_type'] for x in LIVE['global_privileges'])+'. 실행 중 프로세스의 별도 환경변수 계정 여부는 미확인이다.\n')
put('### 17.2 95개 위치의 실제 기술 확정 결과\n')
put('원본 SHA-256: '+result['sourceHash']+'. 동일 문구라도 인물 역할·기관 역할·예정 일정·분석 코드·반복표 셀을 구분했다. 같은 output_en 컬럼의 두 위치는 검증된 **이 원본 해시**의 문단133 항응고제/문단137 검체처리로 명시해 연결하며 다른 Word 버전에는 적용하지 않는다. 실제 페이지 번호를 뜻하지 않는다.\n')
table(['번호','Occurrence ID','원문 표식','확정 Field key','불변 Field ID'],[(i,r['occurrenceId'],r['marker'],r['fieldKey'],r['fieldId']) for i,r in enumerate(result['rows'],1)])
put('### 17.3 원본 Word 구조 및 UI 참조\n')
e=json.loads((OUT/'uiux_template_evidence.json').read_text('utf-8'))
table(['원본 정보','검증 값'], [('Word SHA-256',e['template_sha256']),('HTML SHA-256',e['html_sha256'])]+list(e['docx_structure'].items()))
put('첨부 Word 원본은 변경하지 않았다. OOXML 구조 검사와 페이지 시각 QA는 구분한다. 시안 역할 전환·브라우저 저장·가짜 데이터는 운영에 복사하지 않았다. [UI/UX 검토서](uiux_gap_analysis.md) 및 [이번 개발 결과](V073_검토_매핑_성능_개발결과_20261214.md)에 화면별 변경·검증 범위를 기록한다.\n')

# Separate legacy-field report, using only definitions and first observed catalogs.
main_parts=parts
parts=[]
put('# 추가 필드 88개 출처·중복 검토 — 2026-12-14\n')
put('V51 clean seed 118개와 실 DB 206개의 차집합이다. V52가 method.detection을 canonical 원천으로 보완해 clean 119개가 되더라도 역사 차집합 88개를 87개로 바꾸지 않는다. 미정 어댑터·물리 경로는 87개이며 현재 기술 후보에서 제외한다. ID 삭제/재할당·catalog 과거 버전 변경은 수행하지 않았다.\n')
table(['Field key','표시명','불변 ID','최초 catalog revision','어댑터','물리 경로','판정'],[(f['field_key'],f['label'],f['field_definition_id'],first.get(f['field_key']),f['read_adapter_id'],f['physical_source_path'],'V52 정식 원천 보완' if f['field_key']=='method.detection' else '출처/의미/owner 미확인; 후보 제외') for f in extra])
table(['최초 관측 catalog revision','추가 필드 수'], sorted(collections.Counter(first.get(f['field_key']) for f in extra).items()))
put('## 의미 중복 및 이관 계약\n')
table(['기존 계열','canonical 원천 후보','확인 필요'],[('standard.*','material.analyte.*','CAS/로트/순도/보관/CoA/계산·표시값 의미·단위·스냅샷 구분'),('internal_standard.*','material.istd.*','동일어·혼합 역할·원천 개정 구분'),('기관/인물 같은 표시명','organization 역할 / person 역할','표시명만으로 합치지 않고 selector 역할·유효기간·자료형 확인'),('분석방법','method.detection vs mvp.method.description.*','코드 출력과 서술 문안은 별개 의미')])
duplicates=collections.defaultdict(list)
for f in LIVE['fields']:duplicates[f['label']].append(f['field_key'])
table(['중복 표시명','해당 key'],[(k,v) for k,v in sorted(duplicates.items()) if len(v)>1])
put('후속 G0/G1에서 담당자가 canonical 의미·단위·authority·원천·승인 여부를 확인하고 LEGACY crosswalk를 승인한다. 당시 참조 template/compile/catalog/snapshot과 FK 사용처를 검사한 뒤 새 catalog에서 별칭/비활성 정책을 설계한다. 불변 ID 트리거를 해제하거나 같은 표시명 행을 일괄 삭제하지 않는다. 최초 catalog 관측은 실제 INSERT 시간·주체·승인 증거가 아니며 빈 DB 전체 206개 재현 seed는 아직 없다.\n')
(OUT/'추가필드_88개_출처검토_20261214.md').write_text('\n'.join(parts),'utf-8')
parts=main_parts

text='\n'.join(parts)
text=re.sub(r'(?m)(^\|[^\n]*\|)\n(?:[ \t]*\n)+(?=\|)',r'\1\n',text)
counter=iter(range(1,100))
text=re.sub(r'### 13\.(?:L|S|I)\.',lambda m:f'### 13.{next(counter)}.',text)
out=OUT/'BDA_최종_통합정의서_20261214.md'
out.write_text(text,'utf-8')
validation={'baselineSha256':digest(baseline),'acCount':len(acs),'acUnique':len({r[0] for r in acs}),'retire':5,'executable':241,'gates':dict(gates),'changedPriorAcIds':changed,'liveFieldCount':len(LIVE['fields']),'historicalExtraFields':len(extra),'unresolvedExtraFields':len(unresolved),'ruleCount':len(rules),'tableCount':len(LIVE['tables']),'columns':len(LIVE['columns']),'mappingConfirmed':LIVE['mapping_integrity'],'brokenTableBlankLines':len(re.findall(r'(?m)^\|[^\n]*\|\n\s*\n(?=\|)',text)),'repeated13L':text.count('### 13.L.'),'migrationCount':len(MIG),'outputSha256':digest(out)}
assert validation['brokenTableBlankLines']==0 and validation['repeated13L']==0
(OUT/'v073_definition_validation.json').write_text(json.dumps(validation,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(validation,ensure_ascii=False,indent=2))

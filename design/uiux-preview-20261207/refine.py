from pathlib import Path
import re
p=Path(__file__).with_name('template.html');s=p.read_text(encoding='utf-8')
def replace(old,new):
 global s
 assert old in s,old[:100]
 s=s.replace(old,new)
replace("const fieldById=new Map(D.fields.map(f=>[f.id,f]))", "const fieldById=new Map([...D.fields,...D.collections].map(f=>[f.id,f]))")
replace("const current=()=>projects.find(p=>p.id===state.project)||projects[0], values=()=>state.doc==='report'?current().report.values:current().values;", "const current=()=>projects.find(p=>p.id===state.project)||projects[0], docRecord=()=>state.doc==='report'&&current().report?current().report:current(), values=()=>docRecord().values;")
replace("current().saved", "docRecord().saved")
replace("current()[type]", "docRecord()[type]")
replace("current()[state.collectionType]", "docRecord()[state.collectionType]")
replace("current()[el.dataset.type]", "docRecord()[el.dataset.type]")
replace("p=current(),sel=p[type]", "p=docRecord(),sel=p[type]")
replace("current().reagents", "docRecord().reagents")
replace("current().equipment", "docRecord().equipment")
replace("if(!p.report)p.report={values:JSON.parse(JSON.stringify(p.values)),source:", "if(!p.report)p.report={values:JSON.parse(JSON.stringify(p.values)),reagents:[...p.reagents],equipment:[...p.equipment],saved:false,source:")
replace("state.editorGroup", "state.editorGroup") if 'state.editorGroup' in s else None
replace("${Math.min(Number(s.level||0),3)*10}", "${Math.min(Number(s.depth||0),3)*10}") if '${Math.min(Number(s.level||0),3)*10}' in s else None
replace("Math.min(Number(s.level||0),3)", "Math.min(Number(s.depth||0),3)")
replace("`シ`.replace('シ',`${linked}/${own.length} 处`.replace('处','곳'))", "`${linked}/${own.length}곳 연결`")
replace("function selectedSection(){return D.outline.find(s=>s.key===state.section)||D.outline[0];}", """function documentSections(){if(state.view!=='editor'||current().kind==='MV'&&state.doc==='plan')return D.outline;const isR=state.doc==='report';return (isR?[['BASIC','기본정보'],['IMPORTED','계획서 승계값'],['ACTUAL','실제 일정'],['RESULT','결과자료'],['CONCLUSION','결론·일탈']]:[['BASIC','공통 분석정보'],['ORGANIZATION','기관·담당자'],['SCHEDULE','분석 일정'],['MATERIALS','분석재료'],['EQUIPMENT','기기'],['TEXT','분석방법 문안']]).map(([k,title],i)=>({key:'DESIGN_'+k,title,number:'',scope:'BODY',depth:0,inPhase:false,order:i}));}
function selectedSection(){const list=documentSections();return list.find(s=>s.key===state.section)||list[0];}""")
replace("function sectionOccurrences(s){if(!s)return [];return D.occurrences.filter(o=>o.sectionKey===s.key||s.scope==='HEADER'&&o.scope==='HEADER'||s.scope==='FOOTER'&&o.scope==='FOOTER'||s.scope==='COVER'&&o.scope==='COVER');}", """function sectionOccurrences(s){if(!s)return [];const keys=new Set([s.key]);for(let n=0;n<D.outline.length;n++){let changed=false;for(const child of D.outline)if(child.parentKey&&keys.has(child.parentKey)&&!keys.has(child.key)){keys.add(child.key);changed=true;}if(!changed)break;}return D.occurrences.filter(o=>keys.has(o.sectionKey)||s.scope==='HEADER'&&o.scope==='HEADER'||s.scope==='FOOTER'&&o.scope==='FOOTER'||s.scope==='COVER'&&o.scope==='COVER');}""")
replace("function outlineButtons(action){return D.outline.map", "function outlineButtons(action){return documentSections().map")
replace("const idx=D.outline.findIndex(s=>s.key===selectedSection().key);state.section=D.outline[Math.min(idx+1,D.outline.length-1)].key", "const list=documentSections(),idx=list.findIndex(s=>s.key===selectedSection().key);state.section=list[Math.min(idx+1,list.length-1)].key")
replace("if(state.dirty&&!confirm('저장하지 않은 시안 입력을 메모리에 유지하고 이동하시겠습니까?'))return;state.section=el.dataset.section;", "state.section=el.dataset.section;")
replace("<h3>표지·전체 목차</h3>", "<h3>${p.kind==='MV'&&!isReport?'표지·전체 목차':'입력 단계 · 구성 예시'}</h3>")
replace("function templatesPage(){return templateHeader()+", "function templatesPage(){if(state.docType!=='MVP'&&['mapping','pending','outline'].includes(state.tab))return templateHeader()+`<section class=\"panel\"><h2>선택한 문서 유형의 원본 검토 예정</h2><p class=\"small muted\" style=\"margin:15px 0\">이번 첨부 Word는 MVP입니다. MVP의 목차·발생 위치를 ${state.docType} 양식의 실제 위치로 재사용하지 않습니다. 현재 설계된 전체 항목 사전은 모든 유형에서 계속 탐색할 수 있습니다.</p><div class=\"row wrap\">${button('전체 매핑 항목','tab','primary',`data-tab=\"fields\"`)}${button('MVP 첨부 양식 보기','back-mvp')}</div></section>`;return templateHeader()+")
replace("case 'tab':state.tab=el.dataset.tab;render();return;", "case 'tab':state.tab=el.dataset.tab;render();return;\ncase 'back-mvp':state.docType='MVP';state.tab='mapping';render();return;")
replace("function fieldsForSection(s){const t=", "function fieldsForSection(s){if(state.doc==='report'&&state.view==='editor'){return D.fields.filter(f=>f.mode==='report'&&(s.key.endsWith('IMPORTED')?f.key.startsWith('planned.'):s.key.endsWith('ACTUAL')?f.key.endsWith('_actual'):s.key.endsWith('RESULT')?f.key.startsWith('result.'):s.key.endsWith('CONCLUSION')?['conclusion','deviation','notes'].includes(f.key):f.key.startsWith('planned.')));}const t=")
replace("const rich=D.fields.find(f=>f.mode==='rich'&&(/목적/.test(t)?/purpose/.test(f.key):/method/.test(f.key)));", "const isRichSection=state.doc==='plan'&&current().kind==='MV'&&/목적|밸리데이션 분석방법/.test(t),rich=isRichSection&&state.richVariant?D.fields.find(f=>f.mode==='rich'&&f.key.endsWith('.'+state.richVariant)&&(/목적/.test(t)?/purpose/.test(f.key):/method/.test(f.key))):null;")
replace("return intro+`<div class=\"note\"", "return intro+(isRichSection?`<label class=\"form-field\"><span class=\"label\">사용할 문안 구분을 직접 선택</span><select id=\"rich-variant\"><option value=\"\">전체·부분 구분 선택</option><option value=\"full\" ${state.richVariant==='full'?'selected':''}>전체 밸리데이션 문안</option><option value=\"partial\" ${state.richVariant==='partial'?'selected':''}>부분 밸리데이션 문안</option></select><p class=\"hint\">범용 조건식으로 자동 선택하지 않습니다. 문안 슬롯과 항목 ID를 확인합니다.</p></label>`:'')+`<div class=\"note\"")
replace("if(n.id==='catalog-mode')", "if(n.id==='rich-variant'){state.richVariant=n.value;render();}else if(n.id==='catalog-mode')")
replace("case 'apply-example':notice('디자인 예시 값을 확인했습니다. 실제 원천은 변경하지 않습니다.');closeLayer();return;", "case 'apply-example':if(fieldById.get(state.selected))fieldById.get(state.selected).example=$('#example-value').value;closeLayer();render();notice('이 시안의 예시 값만 바꿨습니다. 실제 원천은 변경하지 않습니다.');return;")
replace("${esc(D.source.catalogId||'')}", "${esc(D.source.catalog.catalog_revision_id||'')}")
# Collection columns use the semantic key, not the unqualified output column key.
replace("fieldByKey.get(col.key||col.field_key)||col", "fieldByKey.get(col.fieldKey||col.key||col.field_key)||col")
p.write_text(s,encoding='utf-8')
print('Prototype provenance, whole TOC aggregation, independent report model and explicit rich-slot selection corrected.')

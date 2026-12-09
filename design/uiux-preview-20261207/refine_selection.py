from pathlib import Path
p=Path(__file__).with_name('template.html');s=p.read_text(encoding='utf8')
def replace(a,b):
 global s
 assert a in s,a[:90]
 s=s.replace(a,b)
replace("projects.filter(p=>p.approved).map", "projects.filter(p=>p.approved&&p.id===state.project&&p.kind===current().kind).map")
replace("if(!p||!p.approved||!$('#report-template').value)", "if(!p||!p.approved||p.id!==state.project||p.kind!==current().kind||!$('#report-template').value)")
replace("MVR 승인 템플릿 · 동선 검토용 예시", "${p.kind==='MV'?'MVR':'SAR'} 승인 템플릿 · 동선 검토용 예시")
replace("'원천 입력 예시','field-input'", "'원천 입력 화면 안내','field-input'")
replace("dialog('원천 입력 예시'", "dialog('원천 입력 화면 안내'")
replace("button('시안 값 적용','apply-example'", "button('표시 예시 값 적용','apply-example'")
# Pure display labels do not alter original dictionary types.
replace("const pill=(text,cls='')", "const typeLabel=t=>({TEXT:'문자',DATE:'날짜',DECIMAL:'숫자',NUMBER:'숫자',BOOLEAN:'선택',RICH_TEXT_BLOCK:'서식 포함 문안',JSON:'구조화 값',COLLECTION:'결과 목록',LIST_REFERENCE:'목록 참조',RESOURCE_LIST:'사용 목록'})[t]||t;\nconst pill=(text,cls='')")
replace("esc(f.type||'문자')", "esc(typeLabel(f.type||'문자'))")
replace("${esc(f.type)}", "${esc(typeLabel(f.type))}")
# Collection binding is a separate contract, never an arbitrary scalar field.
replace("function fieldDrawer(){const rows=searchFields(state.drawerQuery,state.drawerGroup,state.drawerMode),f=fieldById.get(state.drawerSelected);", "function drawerResults(){const o=D.occurrences.find(o=>o.key===state.occKey);if(state.drawerPurpose==='connect'&&o?.kind==='TABLE_REPEAT'){const q=state.drawerQuery.trim().toLowerCase();return D.collections.filter(c=>`${c.label} ${c.parentKey}`.toLowerCase().includes(q));}return searchFields(state.drawerQuery,state.drawerGroup,state.drawerMode);}\nfunction fieldDrawer(){const rows=drawerResults(),f=fieldById.get(state.drawerSelected);")
replace("function updateDrawer(){const rows=searchFields(state.drawerQuery,state.drawerGroup,state.drawerMode);", "function updateDrawer(){const rows=drawerResults();")
replace("function openFields(purpose='insert',target=null){state.drawerPurpose=purpose;", "function openFields(purpose='insert',target=null){state.drawerPurpose=purpose;if(purpose==='connect'){const o=D.occurrences.find(o=>o.key===state.occKey);if(o?.kind==='TABLE_REPEAT')state.drawerSelected=D.collections.find(c=>o.raw.toLowerCase().includes(c.role==='REAGENT'?'acetic':'lc'))?.id||D.collections[0].id;else if(state.drawerSelected.startsWith('LIST:'))state.drawerSelected=D.fields[0].id;}")
replace("if(['derived','repeat-column','result-column'].includes(f.mode)){", "if(['derived','repeat-column','result-column'].includes(f.mode)){")
# Internal catalog modal should show parent's semantic path and no fabricated Field ID.
replace("esc(f.path||", "esc(f.path||") if 'esc(f.path||' in s else None
replace("const sourceLine=f=>f.path||`${f.groupLabel} > ${f.label}`", "const sourceLine=f=>f.path||`${f.groupLabel||'반복 표 연결'} > ${f.label}`") if 'const sourceLine=f=>' in s else None
# Actual definition uses a chained const declaration.
replace("const sourceLine", "const sourceLine") if 'const sourceLine' in s else None
s=s.replace("sourceLine=f=>f.path||`${f.groupLabel} > ${f.label}`", "sourceLine=f=>f.path||`${f.groupLabel||'반복 표 연결'} > ${f.label}`")
s=s.replace("${esc(f.type)}${f.unit", "${esc(typeLabel(f.type))}${f.unit")
s=s.replace("esc(f.groupLabel)","esc(f.groupLabel||'반복 표 연결')")
# Link choices, including 11 rich-text variables, remain visible but explicitly constrained.
sources=['project.study_no','project.analyte_name','project.species','project.matrix','project.test_product_name','project.reference_product_name','organization.test_facility.name_ko','organization.test_facility.name_en','organization.sponsor.name_ko','organization.reference_drug_manufacturer.name_ko','facility.address']
replace("let focusReturn=null", "const richSources=new Set("+repr(sources).replace("'",'"')+");\nfunction canUse(f){if(!f||['derived','repeat-column','result-column'].includes(f.mode))return false;if(state.drawerPurpose==='connect'){const o=D.occurrences.find(o=>o.key===state.occKey);if(o?.kind==='TABLE_REPEAT')return f.id.startsWith('LIST:');if(o?.kind==='RICH_TEXT_BLOCK')return f.mode==='rich';return f.mode!=='rich'&&!f.id.startsWith('LIST:');}if(editorCursor?.key?.startsWith('mvp.'))return richSources.has(f.key);return f.mode!=='rich';}\nlet focusReturn=null")
replace("f&&!['derived','repeat-column','result-column'].includes(f.mode)?'':'disabled'", "canUse(f)?'':'disabled'")
replace("['derived','repeat-column','result-column'].includes(selected.mode)", "!canUse(selected)")
replace("const f=fieldById.get(state.drawerSelected);if(!f)return;if(['derived'", "const f=fieldById.get(state.drawerSelected);if(!canUse(f)){notice('선택 위치의 입력 구분과 맞는 항목을 선택하세요.');return;}if(['derived'")
replace("<span class=\"hint grow\">선택·닫기 후 원래 목차와 커서를 유지합니다.</span>", "<span class=\"hint grow\">${editorCursor?.key?.startsWith('mvp.')?'복합 문안 안에는 허용된 원천 11개만 삽입합니다.':'선택·닫기 후 원래 목차와 커서를 유지합니다.'}</span>")
p.write_text(s,encoding='utf8')
print('Same-project report inheritance and type-specific candidate selection fixed.')

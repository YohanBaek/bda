/* One request at a time: never retry a POST automatically or discard a failed form. */
(() => {
  function createRequestGate({load, apply, error, busy}) {
    let pending = false;
    return async (url, options = {}) => {
      if (pending) return false;
      pending = true; busy(true);
      try { const result = await load(url, options); await apply(result, options); return true; }
      catch (failure) { error(failure, options); return false; }
      finally { pending = false; busy(false); }
    };
  }
  function selectionPolicy(previous, next) {
    const template = previous.template === next.template;
    return {tree: template, content: template && previous.section === next.section && previous.block === next.block};
  }
  function sameSourceValues(initial, current) {
    // Initial mapping registration reveals the required reason input. That is a policy change,
    // not a competing edit of the actual mapping values in another unsaved form.
    const source=values=>JSON.parse(values).filter(field=>field.name!=='reason');
    return JSON.stringify(source(initial))===JSON.stringify(source(current));
  }
  function matchesField(text,query) {const normalize=value=>String(value).normalize('NFKC').toLocaleLowerCase().replace(/\s+/g,' ').trim();return normalize(query).split(' ').every(word=>normalize(text).includes(word));}
  function overviewMatches(row,query,filter){return matchesField(row.text,query)&&(!filter||(filter==='unlinked'?Number(row.linked)===0:filter==='position'?Number(row.missing)>0:row.policy===filter));}
  if (typeof module !== 'undefined') module.exports = {createRequestGate, selectionPolicy, sameSourceValues, matchesField, overviewMatches};
  if (typeof document === 'undefined') return;
  let page = document.querySelector('[data-outline-page]');
  if (!page || !window.fetch || !window.DOMParser) return;
  let pending = false, leaving = false, closed = new Set(), disabledBefore = [], preservedDrafts = [];
  const all = (selector, root = page) => [...root.querySelectorAll(selector)];
  const status = (message, error = false) => {
    const box = page.querySelector('[data-outline-status]');
    if (box) { box.textContent = message; box.classList.toggle('is-error', error); }
    if(error)window.BdaErrors?.report?.(message);
  };
  const formKey = form => form.getAttribute('action') + '|' + (form.elements.namedItem('fieldKey')?.value || '');
  // Deliberately exclude hidden CSRF/revision fields: always use fresh server values after save.
  const values = form => all('input:not([type=hidden]),select,textarea', form).filter(e => e.name).map(e => ({name:e.name,value:e.value,checked:e.checked}));
  const changed = form => form.dataset.initial !== JSON.stringify(values(form));
  const dirtyForms = () => all('form[method=post]').filter(changed);
  function markDirty(form) {
    const dirty = changed(form); form.classList.toggle('has-unsaved', dirty);
    const label = form.querySelector('[data-dirty-label]'); if (label) label.hidden = !dirty;
  }
  function valueControls(form) {
    const state = form.querySelector('[data-value-state]'); if (!state) return;
    for (const label of all('[data-value-control]', form)) {
      label.hidden = state.value !== 'VALUE';
      for (const field of all('input,select,textarea', label)) { field.disabled = label.hidden; field.required = !label.hidden; }
    }
    for (const label of all('[data-na-control]', form)) {
      label.hidden = state.value !== 'NOT_APPLICABLE';
      for (const field of all('input', label)) { field.disabled = label.hidden; field.required = !label.hidden; }
    }
  }
  function capture() {
    return {selection:{...page.dataset}, x:window.scrollX,y:window.scrollY,
      panes:Object.fromEntries(all('[data-outline-pane]').map(e => [e.dataset.outlinePane,e.scrollTop])),
      search:page.querySelector('[data-outline-search]')?.value || '', filter:page.querySelector('[data-outline-filter]')?.value || '',
      closed:new Set(closed),view:page.querySelector('.outline-workbench')?.dataset.view || 'edit',
      details:all('details[data-detail-key][open]').map(e => e.dataset.detailKey),
      fieldSearches:all('[data-field-search]').map(e=>e.value)};
  }
  function treeRender() {
    const tree = page.querySelector('.outline-tree'); if (!tree) return;
    const nodes = all('.outline-node',tree), byId = new Map(nodes.map(n => [n.dataset.id,n]));
    const q = page.querySelector('[data-outline-search]').value.trim().toLocaleLowerCase();
    const filter = page.querySelector('[data-outline-filter]').value, active = q || filter, matches = new Set();
    function parents(node) {
      const chain=[],seen=new Set(); let id=node.dataset.parent;
      while(id && byId.has(id) && !seen.has(id)){seen.add(id);const parent=byId.get(id);chain.push(parent);id=parent.dataset.parent;} return chain;
    }
    for(const node of nodes){
      const match=(!q || node.textContent.toLocaleLowerCase().includes(q)) && (!filter || (filter === 'error' ? Number(node.dataset.errors)>0 : filter==='unlinked'?Number(node.dataset.linked)<Number(node.dataset.total):filter==='unclassified'?Number(node.dataset.unclassified)>0:filter==='position'?Number(node.dataset.missing)>0:node.dataset.state !== 'CONFIRMED'));
      if(match){matches.add(node);if(active)parents(node).forEach(p=>matches.add(p));}
      const button=node.querySelector('.tree-toggle');if(button){const expanded=active || !closed.has(node.dataset.id);button.setAttribute('aria-expanded',String(Boolean(expanded)));button.setAttribute('aria-label',expanded?'하위 목차 접기':'하위 목차 펼치기');}
    }
    nodes.forEach(n=>n.hidden=!matches.has(n)||(!active && parents(n).some(p=>closed.has(p.dataset.id))));
    const empty=page.querySelector('[data-outline-empty]');if(empty)empty.hidden=nodes.some(n=>!n.hidden);
  }
  function sizePanes() {
    const workbench=page.querySelector('.outline-workbench');if(!workbench)return;
    const top=Math.max(80,workbench.getBoundingClientRect().top);
    workbench.style.setProperty('--outline-height', Math.max(360,window.innerHeight-top-18)+'px');
  }
  function setView(view) {
    const bench=page.querySelector('.outline-workbench');if(bench)bench.dataset.view=view;
    all('[data-outline-view]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.outlineView===view)));
  }
  function fieldPicker(picker){
    const select=picker.querySelector('[data-field-select]'),query=picker.querySelector('[data-field-search]').value;
    if(!picker.originalGroups)picker.originalGroups=[...select.querySelectorAll('optgroup')].map(g=>g.cloneNode(true));
    const value=select.value,selected=[...select.options].find(o=>o.value===value)?.cloneNode(true);let count=0;
    select.querySelectorAll('optgroup').forEach(g=>g.remove());
    for(const original of picker.originalGroups){const group=original.cloneNode(true);for(const option of [...group.children])if(!matchesField(option.textContent+' '+option.value,query))option.remove();count+=group.children.length;if(group.children.length)select.append(group);}
    if(value&&![...select.options].some(o=>o.value===value)&&selected){const keep=document.createElement('optgroup');keep.label='현재 선택 (검색과 무관하게 유지)';keep.append(selected);select.append(keep);}
    select.value=value;picker.querySelector('[data-field-results]').textContent=`검색 결과 ${count}개 · 화면 > 구역 > 항목 순서`;
    fieldChoice(picker);
  }
  function fieldChoice(picker){const option=picker.querySelector('[data-field-select]').selectedOptions[0];picker.querySelector('[data-field-choice]').textContent=option?.value?`${option.dataset.displayPath} — ${option.dataset.sourceHelp}`:'항목을 고르면 입력 화면과 정보 출처를 표시합니다.';}
  function overviewRender(){const dialog=page.querySelector('[data-content-overview]');if(!dialog)return;const query=dialog.querySelector('[data-overview-search]').value,filter=dialog.querySelector('[data-overview-filter]').value,rows=all('[data-overview-row]',dialog);for(const row of rows)row.hidden=!overviewMatches({...row.dataset,text:row.textContent},query,filter);dialog.querySelector('[data-overview-result]').textContent=`전체 ${rows.length}곳 중 ${rows.filter(r=>!r.hidden).length}곳 표시`;}
  function positionControls(form){if(!form)return;const original=form.querySelector('[data-position-mode]').value==='ORIGINAL_POSITION';for(const box of all('[data-original-controls],[data-word-anchor-controls]',form)){box.hidden=box.hasAttribute('data-original-controls')?!original:original;for(const field of all('input',box)){field.disabled=box.hidden;field.required=!box.hidden&&field.name!=='targetText';}}positionDraft(form);}
  function markSource(element,token){if(!element)return;if(element.dataset.originalText===undefined)element.dataset.originalText=element.textContent;const text=element.dataset.originalText,index=token?text.indexOf(token):-1;element.textContent='';if(index<0){element.textContent=text;return;}element.append(document.createTextNode(text.slice(0,index)));const mark=document.createElement('mark');mark.textContent=token;element.append(mark,document.createTextNode(text.slice(index+token.length)));}
  function positionDraft(form){
    const preview=page.querySelector('[data-position-preview]'),notice=page.querySelector('[data-position-draft]');if(!preview||!notice)return;
    const active=form.querySelector('[data-position-mode]').value==='ORIGINAL_POSITION',row=form.elements.namedItem('targetRow')?.value||'0',cell=form.elements.namedItem('targetCell')?.value||'0',token=form.elements.namedItem('targetText')?.value||'';
    const target=all('[data-source-cell]',preview).find(c=>c.dataset.row===row&&c.dataset.cell===cell);for(const c of all('[data-source-cell]',preview)){c.classList.toggle('is-target-selected',active&&c===target);markSource(c.querySelector('.source-original'),active&&c===target?token:'');}
    notice.hidden=!active;
    if(active){const field=form.querySelector('[data-position-field]').selectedOptions[0]?.textContent||'';notice.textContent=target?`저장 전 위치 · ${row==='0'?'선택한 문단':row+'행 '+cell+'열'} → [${field}]${token?' · 문구: '+token:' · 영역 전체'}`:'선택한 행·셀이 미리보기 범위에 없습니다. 원문과 번호를 확인하세요.';}
  }
  function init(previous, drafts = []) {
    let conflicts=0;
    const policy=previous?selectionPolicy(previous.selection,page.dataset):{tree:false,content:false};
    closed=policy.tree?previous.closed:new Set();
    if(policy.tree){const search=page.querySelector('[data-outline-search]'),filter=page.querySelector('[data-outline-filter]');if(search)search.value=previous.search;if(filter)filter.value=previous.filter;}
    for(const form of all('form[method=post]')){valueControls(form);if(form.hasAttribute('data-position-form'))positionControls(form);form.dataset.initial=JSON.stringify(values(form));}
    if(policy.content){
      all('details[data-detail-key]').forEach(d=>d.open=previous.details.includes(d.dataset.detailKey));
      for(const draft of drafts){const form=all('form[method=post]').find(f=>formKey(f)===draft.key);if(!form){if(!preservedDrafts.some(d=>d.key===draft.key))preservedDrafts.push(draft);continue;}
        const conflict=!sameSourceValues(form.dataset.initial,draft.initial);
        for(const v of draft.values){const input=form.elements.namedItem(v.name);if(input){input.value=v.value;if(input.type==='checkbox')input.checked=v.checked;}}
        if(conflict){form.dataset.restoreConflict='true';conflicts++;}
        valueControls(form);markDirty(form);
      }
    }
    all('[data-field-picker]').forEach((picker,index)=>{if(policy.content&&previous.fieldSearches?.[index])picker.querySelector('[data-field-search]').value=previous.fieldSearches[index];fieldPicker(picker);});
    page.querySelector('[data-preserved-inputs]')?.remove();
    if(preservedDrafts.length){const box=document.createElement('section');box.dataset.preservedInputs='';box.className='panel';box.setAttribute('role','alert');const title=document.createElement('h3');title.textContent='원천 변경으로 입력 화면이 달라진 미저장 값';const text=document.createElement('p');text.textContent='아래 값은 서버에 덮어쓰지 않고 화면에 보존했습니다. 복사·확인한 뒤 보존 값 지우기를 누르세요.';const value=document.createElement('textarea');value.readOnly=true;value.rows=5;value.value=preservedDrafts.map(d=>d.values.filter(v=>v.name==='value'||v.name==='valueState'||v.name==='unitCode').map(v=>v.value).join(' / ')).join('\n');const clear=document.createElement('button');clear.type='button';clear.className='secondary';clear.textContent='확인한 보존 값 지우기';clear.addEventListener('click',()=>{if(confirm('보존한 미저장 값을 확인·복사했습니까?')){preservedDrafts=[];box.remove();}});box.append(title,text,value,clear);page.querySelector('[data-outline-status]').after(box);}
    for(const form of all('[data-position-form]'))positionControls(form);overviewRender();treeRender();setView(policy.tree?previous.view:'edit');sizePanes();
    for(const pane of all('[data-outline-pane]'))pane.scrollTop=previous && (pane.dataset.outlinePane==='tree'?policy.tree:policy.content)?previous.panes[pane.dataset.outlinePane]||0:0;
    if(previous)window.scrollTo({left:previous.x,top:previous.y,behavior:'instant'});
    return conflicts;
  }
  const request=createRequestGate({
    busy(value){
      pending=value;page.setAttribute('aria-busy',String(value));
      if(value){disabledBefore=all('form input,form select,form textarea,form button,[data-outline-block-select]').map(e=>[e,e.disabled]);disabledBefore.forEach(([e])=>e.disabled=true);}
      else{disabledBefore.forEach(([e,disabled])=>{if(e.isConnected)e.disabled=disabled;});disabledBefore=[];}
    },
    async load(url, options){
      status(options.method==='POST'?'저장 중입니다…':'선택한 영역을 불러오는 중입니다…');
      const response=await fetch(url,{method:options.method||'GET',body:options.body,credentials:'same-origin',headers:{Accept:'text/html'}});
      const html=new DOMParser().parseFromString(await response.text(),'text/html');
      if(new URL(response.url).pathname.endsWith('/login'))throw new Error('로그인이 만료되었습니다. 입력 내용을 별도로 보관한 후 다시 로그인하세요.');
      if(!response.ok)throw new Error(html.querySelector('.form-errors')?.textContent.trim()||'요청을 처리하지 못했습니다. 입력은 유지됩니다.');
      const next=html.querySelector('[data-outline-page]');if(!next)throw new Error('화면을 갱신하지 못했습니다. 입력 내용을 확인한 후 다시 시도하세요.');
      return {next,url:response.url,title:html.title};
    },
    apply({next,url,title},options){
      const previous=capture();page.replaceWith(next);page=next;document.title=title;
      const conflicts=init(previous,options.drafts||[]);
      if(options.history!=='none')history[options.method==='POST'?'replaceState':'pushState']({},'',url);
      status(options.method==='POST'?'저장했습니다.'+(options.drafts?.length?' 다른 항목의 미저장 입력은 유지했습니다.':''):'선택한 영역을 열었습니다.');
      if(conflicts)status('저장했습니다. 다른 미저장 항목의 최신 값이 바뀌었습니다. 입력을 별도로 보관한 후 새로고침하여 비교하세요.',true);
      const focus=options.focus==='block'?page.querySelector('[data-outline-block-select]'):options.focus==='tree'?page.querySelector('.outline-tree a.is-selected'):null;
      focus?.focus({preventScroll:true});
      if(options.focusForm)all('form[method=post]').find(f=>formKey(f)===options.focusForm)?.querySelector('button')?.focus({preventScroll:true});
    },
    error(failure,options){status((failure instanceof TypeError?'연결 상태를 확인하세요. 저장 결과가 불확실하면 다시 저장하기 전에 새로고침하여 확인하세요.':failure.message),true);if(options.history==='none')history.replaceState({},'',options.previousUrl);}
  });
  let currentUrl=location.href;
  async function navigate(url, options={}) {
    if(pending)return false;
    if(dirtyForms().length && !confirm('저장하지 않은 입력이 있습니다. 입력을 버리고 다른 영역으로 이동할까요?'))return false;
    const result=await request(url,{...options,previousUrl:currentUrl});if(result)currentUrl=location.href;return result;
  }
  document.addEventListener('click',event=>{
    if(event.target.closest('[data-inline-open]'))return;
    const control=event.target.closest('[data-content-overview-open],[data-content-overview-close],[data-select-cell],[data-position-focus]');
    if(control&&page.contains(control)){
      if(control.hasAttribute('data-content-overview-open')){page.querySelector('[data-content-overview]').showModal();return;}
      if(control.hasAttribute('data-content-overview-close')){page.querySelector('[data-content-overview]').close();return;}
      if(control.hasAttribute('data-select-cell')){const cell=control.closest('[data-source-cell]'),form=page.querySelector('[data-position-form]');if(!form)return;form.querySelector('[data-position-mode]').value='ORIGINAL_POSITION';form.elements.namedItem('targetRow').value=cell.dataset.row;form.elements.namedItem('targetCell').value=cell.dataset.cell;form.closest('details').open=true;positionControls(form);markDirty(form);return;}
      if(control.hasAttribute('data-position-focus')){const id=control.dataset.positionFocus;for(const cell of all('[data-source-cell]')){const marker=all('[data-marker]',cell).find(m=>m.dataset.marker===id);cell.classList.toggle('is-target-selected',Boolean(marker));markSource(cell.querySelector('.source-original'),marker?.dataset.markerToken||'');}return;}
    }
    const button=event.target.closest('[data-outline-view],.tree-toggle');
    if(button && page.contains(button)){
      if(button.matches('[data-outline-view]')){setView(button.dataset.outlineView);return;}
      const id=button.closest('.outline-node').dataset.id;if(closed.has(id))closed.delete(id);else closed.add(id);treeRender();return;
    }
    const link=event.target.closest('a');if(!link || event.defaultPrevented || event.button!==0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || link.target==='_blank' || link.hasAttribute('download'))return;
    if(link.hasAttribute('data-outline-link')){event.preventDefault();void navigate(link.href,{focus:link.closest('.outline-tree')?'tree':null});}
    else if(pending){event.preventDefault();status('처리가 끝난 후 이동하세요.');}
    else if(dirtyForms().length){if(!confirm('저장하지 않은 입력이 있습니다. 입력을 버리고 이동할까요?'))event.preventDefault();else leaving=true;}
  });
  document.addEventListener('input',event=>{if(!page.contains(event.target))return;const form=event.target.closest('form[method=post]');if(form)markDirty(form);if(event.target.matches('[data-outline-search]'))treeRender();if(event.target.matches('[data-field-search]'))fieldPicker(event.target.closest('[data-field-picker]'));if(event.target.matches('[data-overview-search]'))overviewRender();if(form?.hasAttribute('data-position-form'))positionDraft(form);});
  document.addEventListener('change',event=>{
    if(!page.contains(event.target))return;
    const element=event.target,form=element.closest('form[method=post]');
    if(element.matches('[data-outline-filter]'))treeRender();
    if(element.matches('[data-value-state]'))valueControls(form);
    if(element.matches('[data-field-select]'))fieldChoice(element.closest('[data-field-picker]'));
    if(element.matches('[data-overview-filter]'))overviewRender();
    if(form?.hasAttribute('data-position-form'))positionControls(form);
    if(form)markDirty(form);
    if(element.matches('[data-outline-block-select]')){const url=element.value;const original=[...element.options].find(o=>o.defaultSelected);if(original)element.value=original.value;void navigate(url,{focus:'block'});}
  });
  document.addEventListener('submit',event=>{
    const form=event.target;if(!page.contains(form))return;
    if(form.matches('[data-template-picker]')){event.preventDefault();const url=new URL(form.action);url.search=new URLSearchParams(new FormData(form)).toString();void navigate(url.href);return;}
    if(form.method.toLowerCase()!=='post')return;
    event.preventDefault();if(pending)return;
    if(form.dataset.restoreConflict==='true'){status('이 항목의 최신 값이 바뀌었습니다. 현재 입력을 별도로 보관한 뒤 새로고침하여 비교하세요.',true);return;}
    const others=dirtyForms().filter(f=>f!==form);
    if(form.classList.contains('section-confirm') && others.length){status('먼저 변경한 항목을 각각 저장한 후 목차 입력 확인을 실행하세요.',true);return;}
    const drafts=others.map(f=>({key:formKey(f),values:values(f),initial:f.dataset.initial}));
    // FormData includes the current CSRF token; use the same server validation and redirects as normal POST.
    const body=new URLSearchParams(new FormData(form));
    void request(form.action,{method:'POST',body,drafts,focusForm:formKey(form)}).then(ok=>{if(ok)currentUrl=location.href;});
  });
  window.addEventListener('beforeunload',event=>{if(!leaving && (pending || dirtyForms().length || preservedDrafts.length)){event.preventDefault();event.returnValue='';}});
  window.addEventListener('popstate',()=>{
    if(pending){history.pushState({},'',currentUrl);status('처리가 끝난 후 이전 화면으로 이동하세요.',true);return;}
    const url=location.href;void navigate(url,{history:'none'}).then(ok=>{if(!ok)history.replaceState({},'',currentUrl);});
  });
  document.addEventListener('bda:inline-saved',event=>{
    const drafts=dirtyForms().map(f=>({key:formKey(f),values:values(f),initial:f.dataset.initial}));
    void request(location.href,{history:'none',drafts}).then(ok=>{if(ok){const field=event.detail?.field;const scope=field?page.querySelector('[data-field-key="'+CSS.escape(field)+'"]'):page;const target=[...(scope||page).querySelectorAll('[data-inline-open]')].find(link=>link.href===event.detail?.href)||page.querySelector('[data-outline-block-select]');target?.focus({preventScroll:true});}});
  });
  window.addEventListener('resize',sizePanes);
  // Shell collapse changes the available width without navigating.
  if(window.ResizeObserver)new ResizeObserver(sizePanes).observe(document.querySelector('.main'));
  init();
})();

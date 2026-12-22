(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;if(root?.document)api.install(root);})(typeof window!=='undefined'?window:null,function(){
  'use strict';
  function matches(text, query) {
    const compact = value => String(value || '').normalize('NFKC').toLocaleLowerCase().replace(/[\p{P}\p{Z}\s]/gu, '');
    const target = compact(text);
    return String(query || '').trim().split(/\s+/u).every(word => target.includes(compact(word)));
  }
  const terminal = new Set(['COMPLETED', 'FAILED', 'UNCONFIRMED']);
  const actions = {
    'auto-confirm': '자동 연결·기술 확정 처리 중…',
    compile: 'SDT 작업본·manifest 처리 중…'
  };

  function progressView(view, action = 'auto-confirm') {
    const p = view.progress || {};
    const total = Math.max(0, Number(p.total) || 0);
    const processed = Math.min(total, Math.max(0, Number(p.processed) || 0));
    const message = label => ({ label, total: 0, processed: 0 });
    if (view.state === 'FAILED') return message('처리를 완료하지 못했습니다. 오류 안내를 확인해 주세요.');
    if (view.state === 'UNCONFIRMED') return message('처리 응답을 확인하지 못했습니다. 저장 결과를 확인한 뒤 다시 시도해 주세요.');
    if (action === 'compile') {
      if (view.state === 'COMPLETED') return message('작업본이 준비됐습니다. 다운로드 목록을 표시하고 있습니다.');
      switch (p.phase) {
        case 'CHECKING_MAPPINGS':
          return { label: `확정 매핑 검증 중 · 전체 ${total}곳 중 ${processed}곳 확인`, total, processed };
        case 'COMPILING':
          return message('SDT 작업본과 manifest를 생성하고 있습니다.');
        case 'REUSING_COPY':
          return message('같은 매핑으로 저장한 작업본을 확인하고 있습니다.');
        case 'COMMITTING':
          return message('SDT 작업본과 manifest를 저장하고 있습니다.');
        default:
          return message('템플릿 원본과 개정을 확인하고 있습니다.');
      }
    }
    if (view.state === 'COMPLETED') {
      return message(total ? `저장 완료 · 전체 ${total}곳 · 새로 확정 ${Number(p.confirmed) || 0}곳 · 기존 확정 ${Number(p.unchanged) || 0}곳`
        : '저장을 마쳤습니다. 결과 화면을 표시하고 있습니다.');
    }
    if (p.phase === 'COMMITTING') return message(`전체 ${total}곳의 연결 처리를 마쳤습니다. 변경사항을 저장하고 있습니다.`);
    return { label: total ? `전체 ${total}곳 중 ${processed}곳 검사·연결 처리 중 (저장 전)` : '표식과 연결 가능한 원천을 검증하고 있습니다.', total, processed };
  }

  function requestToken(crypto) {
    if (crypto?.randomUUID) return crypto.randomUUID();
    if (!crypto?.getRandomValues) return '';
    // Local HTTP deployments may have getRandomValues but not randomUUID.
    const bytes = crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = (bytes[6] & 15) | 64;
    bytes[8] = (bytes[8] & 63) | 128;
    const hex = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('');
    return [hex.slice(0, 8), hex.slice(8, 12), hex.slice(12, 16), hex.slice(16, 20), hex.slice(20)].join('-');
  }

  function startProgress(win, form) {
    const {reviewAction: action, progressUrl} = form.dataset;
    if (!Object.hasOwn(actions, action) || !progressUrl) return null;
    const panel = win.document.getElementById(`review-${action}-progress`);
    if (!panel) return null;
    const label = panel.querySelector('[data-progress-phase]');
    const bar = panel.querySelector('progress');
    const elapsed = panel.querySelector('[data-progress-elapsed]');
    const token = requestToken(win.crypto);
    const abort = new win.AbortController();
    const started = Date.now();
    let polling, stopped = false, latest;

    function showMessage(message) {
      if (label.textContent !== message) label.textContent = message;
    }
    function render(view) {
      latest = view;
      const shown = progressView(view, action);
      panel.dataset.state = view.state;
      bar.hidden = terminal.has(view.state);
      if (shown.total) {
        bar.max = shown.total;
        bar.value = shown.processed;
      } else bar.removeAttribute('value');
      showMessage(shown.label);
    }
    function updateElapsed() {
      elapsed.textContent = `경과 ${Math.floor((Date.now() - started) / 1000)}초`;
    }
    async function poll() {
      try {
        const response = await win.fetch(`${progressUrl}/${token}`, {
          headers: {Accept: 'application/json'}, cache: 'no-store', redirect: 'error',
          signal: abort.signal, bdaInlineError: true
        });
        if (!response.ok) throw new Error('Progress request failed');
        const view = await response.json();
        if (stopped) return;
        if (!['WAITING', 'RUNNING', 'COMPLETED', 'FAILED'].includes(view?.state)) throw new Error('Progress response is invalid');
        render(view);
        if (terminal.has(view.state)) {
          win.clearInterval(clock);
          updateElapsed();
          return;
        }
      } catch {
        if (stopped) return;
        showMessage('진행 상태를 조회하지 못했습니다. 저장 응답을 기다리고 있습니다.');
      }
      polling = win.setTimeout(poll, 1000);
    }

    panel.hidden = false;
    elapsed.hidden = false;
    form.setAttribute('aria-busy', 'true');
    render({state: 'RUNNING'});
    updateElapsed();
    panel.scrollIntoView?.({block: 'nearest'});
    const clock = win.setInterval(updateElapsed, 1000);
    if (token) polling = win.setTimeout(poll, 1000);

    return {
      token, busyLabel: actions[action],
      stop(state) {
        stopped = true;
        win.clearTimeout(polling);
        win.clearInterval(clock);
        abort.abort();
        form.removeAttribute('aria-busy');
        if (state === 'UNCONFIRMED' && terminal.has(latest.state)) return;
        updateElapsed();
        render({...latest, state});
      }
    };
  }
  function installSourcePicker(page, fields, mapping, editMapping) {
    if (!fields || !mapping) return;
    const search = page.querySelector('[data-field-search]');
    const table = page.querySelector('[data-source-table]');
    const count = page.querySelector('[data-source-count]');
    const output = page.querySelector('[data-code-output]');
    const outputPicker = page.querySelector('[data-code-output-picker]');
    const [placeholder, ...sources] = Array.from(fields.options);

    function filterSources() {
      if (!placeholder) return;
      const selected = fields.value;
      const visible = sources.filter(option => (!table?.value || option.dataset.table === table.value)
        && matches(option.dataset.search + ' ' + option.dataset.fieldId, search?.value));
      const current = sources.find(option => option.value === selected);
      if (current && !visible.includes(current)) fields.replaceChildren(placeholder, current, ...visible);
      else fields.replaceChildren(placeholder, ...visible);
      fields.value = selected;
      count.hidden = !search?.value.trim() && !table?.value && sources.length > 0;
      count.textContent = visible.length ? `검색 결과 ${visible.length}개` : '일치하는 입력 항목이 없습니다.';
    }

    function showDetails() {
      const selected = fields.selectedOptions[0]?.dataset || {};
      const displayColumn = output?.value || selected.defaultOutput;
      const details = {...selected, output: selected.outputTable && displayColumn ? `${selected.outputTable}.${displayColumn}` : ''};
      for (const target of page.querySelectorAll('[data-detail]')) {
        target.textContent = details[target.dataset.detail] || '미지정';
      }
      for (const target of page.querySelectorAll('[data-code-detail]')) target.hidden = !selected.join;
    }

    function syncOutput() {
      const selected = fields.selectedOptions[0]?.dataset || {};
      if (output && outputPicker) {
        const options = (selected.outputOptions || '').split(' ').filter(Boolean);
        const saved = fields.value === mapping.dataset.savedField && options.includes(mapping.dataset.savedOutput);
        output.disabled = outputPicker.hidden = !options.length;
        output.value = options.length ? (saved ? mapping.dataset.savedOutput : selected.defaultOutput) : '';
      }
      showDetails();
    }

    fields.addEventListener('change', () => {
      if (mapping.dataset.hasConfirmed === 'true' && fields.value !== mapping.dataset.savedField) editMapping(false);
      syncOutput();
    });
    output?.addEventListener('change', () => {
      if (mapping.dataset.hasConfirmed === 'true' && output.value !== mapping.dataset.savedOutput) editMapping(false);
      showDetails();
    });
    search?.addEventListener('input', filterSources);
    search?.addEventListener('keydown', event => { if (event.key === 'Enter') event.preventDefault(); });
    table?.addEventListener('change', filterSources);
    syncOutput();
  }

  function install(win){const page=win.document.querySelector('[data-template-review]');if(!page)return;const doc=win.document;let dirty=false,saving=false;
    function trackInput(e) {
      if(e.target.closest('form[method="post"]')&&!e.target.matches('[data-field-search],[data-source-table]'))dirty=true;
    }
    page.addEventListener('input',trackInput);
    page.addEventListener('change',trackInput);
    page.addEventListener('submit',async e=>{
      const form=e.target;if(!form.matches('form[method="post"]'))return;e.preventDefault();if(saving||!form.reportValidity())return;
      saving=true;const buttons=Array.from(form.querySelectorAll('button'));const enabled=buttons.map(b=>b.disabled);buttons.forEach(b=>b.disabled=true);
      const originalLabels = buttons.map(b => b.textContent);
      const progress = startProgress(win, form);
      if (progress) buttons.forEach(b => { if (b.type === 'submit') b.textContent = progress.busyLabel; });
      let outcome = 'UNCONFIRMED';
      try{
        const headers={Accept:'text/html, application/json;q=0.9','X-BDA-Native-Form':'1'};const csrf=doc.querySelector('meta[name="_csrf"]'),csrfName=doc.querySelector('meta[name="_csrf_header"]');if(csrf?.content&&csrfName?.content)headers[csrfName.content]=csrf.content;
        const values = new win.FormData(form);
        if (progress?.token) values.set('progressToken', progress.token);
        const body = form.enctype === 'multipart/form-data' ? values : new win.URLSearchParams(values);
        const response=await win.fetch(form.action,{method:'POST',body,headers,credentials:'same-origin'});
        if(!response.ok||response.headers.get('X-BDA-Error')==='true'){dirty=true;outcome='FAILED';return;}
        const destination=response.headers.get('X-BDA-Redirect')||(!progress&&response.redirected?response.url:'');
        const next=new URL(destination||win.location.href,win.location.href);
        if(!destination||next.origin!==win.location.origin)throw new Error('저장 결과를 확인하지 못했습니다. 입력을 유지했습니다. 처리 결과 확인 후 다시 시도하세요.');
        try{win.sessionStorage.setItem('bda.review.return.'+page.dataset.templateId+':'+page.dataset.tab,JSON.stringify({x:win.scrollX,y:win.scrollY,list:page.querySelector('.review-occurrences')?.scrollTop||0}));}catch{}
        dirty=false;outcome='COMPLETED';win.location.assign(next.href);
      }catch(error){dirty=true;win.BdaErrors?.report?.(error.message||'저장 응답을 확인하지 못했습니다. 입력 내용은 유지됩니다.');}
      finally{progress?.stop(outcome);saving=false;buttons.forEach((b,i)=>{b.disabled=enabled[i];if(progress)b.textContent=originalLabels[i];});}
    });
    win.addEventListener('beforeunload',e=>{if(dirty&&!saving){e.preventDefault();e.returnValue='';}});
    // Let the common error layer own all POST saves and preserve the form on rejection.
    const fields=page.querySelector('[data-review-fields]');
    const mapping=page.querySelector('[data-mapping-form]');
    function editMapping(focus){if(!mapping)return;mapping.elements.mode.value='UPDATE';mapping.querySelector('[data-mapping-fields]').disabled=false;const reason=mapping.querySelector('[data-mapping-reason]');reason.hidden=false;reason.querySelector('input').disabled=false;reason.querySelector('input').required=true;mapping.querySelector('[data-save-mapping]').hidden=false;const edit=mapping.querySelector('[data-edit-mapping]');if(edit)edit.hidden=true;if(focus)fields?.focus();}
    mapping?.querySelector('[data-edit-mapping]')?.addEventListener('click',()=>editMapping(true));
    installSourcePicker(page, fields, mapping, editMapping);
    const tabs=Array.from(page.querySelectorAll('[role="tab"]'));
    tabs.forEach((tab,i)=>tab.addEventListener('keydown',e=>{let n=i;if(e.key==='ArrowRight')n=(i+1)%tabs.length;else if(e.key==='ArrowLeft')n=(i+tabs.length-1)%tabs.length;else if(e.key==='Home')n=0;else if(e.key==='End')n=tabs.length-1;else return;e.preventDefault();tabs[n].focus();if(!dirty||win.confirm('저장하지 않은 입력이 있습니다. 선택한 탭으로 이동할까요?')){dirty=false;tabs[n].click();}}));
    const help=page.querySelector('[data-review-help]'),dialog=page.querySelector('[data-review-help-dialog]');help?.addEventListener('click',()=>dialog.showModal());dialog?.addEventListener('close',()=>help.focus({preventScroll:true}));
    const locationDialog=page.querySelector('[data-finding-dialog]');let sourceButton;
    page.addEventListener('click',async e=>{const button=e.target.closest('[data-finding-location]');if(!button)return;sourceButton=button;button.disabled=true;try{const response=await win.fetch(button.dataset.findingLocation,{headers:{Accept:'application/json'},cache:'no-store'});if(!response.ok)return;const value=await response.json();page.querySelector('[data-finding-anchor]').textContent=value.part+' · '+value.anchor;const fragment=page.querySelector('[data-finding-fragment]'),mark=doc.createElement('mark');mark.textContent=value.token;fragment.replaceChildren(doc.createTextNode(value.before),mark,doc.createTextNode(value.after));locationDialog.showModal();}catch{win.BdaErrors?.report?.('원본 위치를 확인하지 못했습니다. 분류 입력은 유지했습니다.');}finally{button.disabled=false;}});
    locationDialog?.addEventListener('close',()=>sourceButton?.focus({preventScroll:true}));
    try{const key='bda.review.return.'+page.dataset.templateId+':'+page.dataset.tab,position=JSON.parse(win.sessionStorage.getItem(key)||'null');win.sessionStorage.removeItem(key);if(position)win.requestAnimationFrame(()=>{win.scrollTo(Number(position.x)||0,Number(position.y)||0);const list=page.querySelector('.review-occurrences');if(list)list.scrollTop=Number(position.list)||0;});}catch{}
  }
  return {matches,install,progressView};
});

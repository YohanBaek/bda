(() => {
  'use strict';
  const AUTO_SAVE_DELAY_MS=2500;

  /** Maps a save response to what the screen shows. 409: the draft moved on; 422: the value was refused. */
  function outcome(status, body) {
    const message = body && typeof body.message === 'string' ? body.message : '';
    if (body?.deferred) return {kind:'pending',saved:false,revision:null,editVersion:body.clientEditVersion,message,field:body.field};
    if (status >= 200 && status < 300) {
      const revision = body && Number.isSafeInteger(body.revision) ? body.revision : null;
      return {...body,kind: 'saved', editVersion:body?.clientEditVersion, signature:body?.clientSignature, revision, saved: Boolean(body && body.saved), message: body && body.saved ? '저장했습니다.' : '변경 없음'};
    }
    if (status === 409) return {kind: 'conflict', revision: null, saved: false, message: (message || '다른 변경이 있습니다.') + ' 입력은 유지했습니다. 새로고침 후 다시 저장하세요.'};
    if (status === 422) return {kind: 'invalid', revision: null, saved: false, message: message || '입력값을 확인하세요.'};
    if (status === 401 || status === 403) return {kind: 'denied', revision: null, saved: false, message: '권한 또는 로그인 상태를 확인하세요. 입력은 유지했습니다.'};
    return {kind: 'error', revision: null, saved: false, message: message || '저장하지 못했습니다. 입력은 유지했습니다.'};
  }

  /**
   * One save at a time for the whole page, because every save raises the shared draft revision.
   * A form edited while a save is in flight is saved again afterwards with the new revision.
   */
  function createSaver(send, onResult) {
    let revision = null;
    let running = false;
    let blocked = false;
    const queue = [];
    const waiters=[];
    const settle=()=>{if(!running&&(blocked||queue.length===0))waiters.splice(0).forEach(resolve=>resolve());};
    async function pump() {
      if (running || blocked) return;
      const form = queue.shift();
      if (!form) return;
      running = true;
      try {
        const result = outcome(...await send(form, revision));
        if (result.kind === 'saved' && result.revision !== null) revision = result.revision;
        if (result.kind === 'conflict') blocked = true;
        onResult(form, result);
      } catch (e) {
        onResult(form, outcome(0, {message: '서버에 연결하지 못했습니다. 입력은 유지했습니다.'}));
      } finally {
        running = false;
        pump();
        settle();
      }
    }
    return {
      setRevision(value) { revision = value; },
      revision() { return revision; },
      blocked() { return blocked; },
      whenIdle() { return !running&&(blocked||queue.length===0)?Promise.resolve():new Promise(resolve=>waiters.push(resolve)); },
      request(form) {
        if (!queue.includes(form)) queue.push(form);
        pump();
      }
    };
  }

  function fieldData(form) {
    const read=name=>form.querySelector('[name="'+name+'"]')?.value||'';
    return {state:read('valueState'),value:read('value'),unitCode:read('unitCode'),naReason:read('naReason'),reason:read('reason'),type:form.dataset.valueType,reasonRequired:form.dataset.reasonRequired==='true'};
  }
  function signature(data) {return JSON.stringify([data.state,data.value,data.unitCode,data.naReason]);}
  function readiness(data) {
    if(data.state==='VALUE'&&!data.value.trim())return {field:'value',message:'값을 입력한 뒤 저장하세요.'};
    if(data.state==='VALUE'&&data.type==='DECIMAL'&&!data.unitCode)return {field:'unitCode',message:'단위를 선택한 뒤 저장하세요.'};
    if(data.state==='NOT_APPLICABLE'&&!data.naReason.trim())return {field:'naReason',message:'해당 없음 사유를 입력한 뒤 저장하세요.'};
    if(data.reasonRequired&&!data.reason.trim())return {field:'reason',message:'이미 저장된 값의 변경입니다. 변경 사유를 입력한 뒤 저장하세요.'};
    return null;
  }
  function updateViews(page, result) {
    if(!result.fieldKey||!result.valueState)return;
    page.querySelectorAll('[data-write-source]').forEach(article=>{
      if(article.dataset.writeSource!==result.fieldKey)return;
      const readonly=article.querySelector('[data-write-readonly-current]');
      const state=readonly&&result.valueState!=='VALUE'?'UNSET':result.valueState;
      article.dataset.state=state;
      const chip=article.querySelector('[data-write-state]');if(chip)chip.textContent=state==='VALUE'?'입력됨':state==='NOT_APPLICABLE'?'해당 없음':'미입력';
      if(!readonly)return;
      const part=article.dataset.writeOutputPart;
      const value=part==='UNIT'?result.unitSymbol:part==='NUMBER'?result.value:[result.value,result.unitSymbol].filter(Boolean).join(' ');
      readonly.hidden=state!=='VALUE';
      const span=article.querySelector('[data-write-readonly-value]');if(span)span.textContent=value||'';
      const message=article.querySelector('[data-write-readonly-message]');if(message)message.hidden=state==='VALUE';
    });
  }

  function init(page) {
    const status = page.querySelector('[data-write-status]');
    const revisionLabel = page.querySelector('[data-write-revision]');
    if (page.dataset.canWrite !== 'true') return;
    const forms = [...page.querySelectorAll('[data-write-field]')];
    const savedSignatures=new Map(forms.map(form=>[form,signature(fieldData(form))]));
    const timers=new Map();
    const send = async (form, revision) => {
      const editVersion=form.dataset.editVersion;
      const data=fieldData(form),clientSignature=signature(data);
      if(clientSignature===savedSignatures.get(form))return [200,{saved:false,revision,clientEditVersion:editVersion,clientSignature}];
      const missing=readiness(data);
      if(missing)return [0,{deferred:true,...missing,clientEditVersion:editVersion}];
      const body = new URLSearchParams(new FormData(form));
      body.set('revision', String(revision));
      const response = await fetch(form.action, {method: 'POST', headers: {Accept: 'application/json'}, body});
      const json = await response.json().catch(() => ({}));
      return [response.status, {...json,clientEditVersion:editVersion,clientSignature}];
    };
    const saver = createSaver(send, (form, result) => {
      const latest=result.editVersion===form.dataset.editVersion;
      form.dataset.saveState = result.kind === 'saved' ? (latest?'saved':'pending') : result.kind==='pending'?'pending':'error';
      form.dataset.pendingField=result.field||'';
      form.querySelector('[data-field-status]').textContent = result.kind==='saved'&&!latest?'변경된 입력을 저장하고 있습니다.':result.message;
      status.textContent=result.kind==='saved'&&!latest?'저장 중…':result.message;
      if (result.kind === 'saved' && result.revision !== null) {
        if(result.signature)savedSignatures.set(form,result.signature);
        revisionLabel.textContent = String(result.revision);
        forms.forEach(f => { f.querySelector('[data-write-revision-input]').value = String(result.revision); });
        page.querySelectorAll('[data-review-revision]').forEach(input => { input.value = String(result.revision); });
        const submitted = page.querySelector('[data-submitted-revision]')?.dataset.submittedRevision;
        if (submitted !== undefined && result.revision !== Number(submitted)) {
          page.querySelectorAll('[data-review-stale], [data-review-resubmit]').forEach(item => { item.hidden = false; });
          page.querySelectorAll('[data-review-approve]').forEach(item => { item.hidden = true; });
        }
        if (result.saved&&latest) form.querySelector('[name=reason]').value = '';
        if(typeof result.reasonRequired==='boolean')forms.forEach(peer=>{
          if(peer.querySelector('[name=fieldKey]').value!==result.fieldKey)return;
          peer.dataset.reasonRequired=String(result.reasonRequired);
          peer.querySelector('[name=reason]').setAttribute('aria-required',String(result.reasonRequired));
          peer.querySelector('[data-write-reason-label]').textContent=result.reasonRequired?'변경 사유 (필수)':'변경 사유 (첫 입력 선택)';
        });
        if(latest)updateViews(page,result);
      }
      if (result.kind === 'conflict') status.textContent = result.message;
    });
    saver.setRevision(Number(page.dataset.revision));
    for (const form of forms) {
      const schedule = delay => {
        clearTimeout(timers.get(form));
        if (saver.blocked()) return;
        form.dataset.editVersion=String(Number(form.dataset.editVersion||0)+1);
        const changed=signature(fieldData(form))!==savedSignatures.get(form);
        form.dataset.saveState = changed?'pending':'saved';
        if(!changed){form.querySelector('[data-field-status]').textContent='변경 없음';return;}
        form.querySelector('[data-field-status]').textContent = '입력 중…';
        timers.set(form,setTimeout(() => saver.request(form), delay));
      };
      form.addEventListener('input', event => {if(event.target.name==='value'&&event.target.value.trim())form.querySelector('[name=valueState]').value='VALUE';schedule(AUTO_SAVE_DELAY_MS);});
      form.addEventListener('change', () => schedule(AUTO_SAVE_DELAY_MS));
      form.addEventListener('submit', event => { event.preventDefault(); schedule(0); });
    }
    const focusPending=()=>{const form=forms.find(f=>f.dataset.saveState==='pending'||f.dataset.saveState==='error');if(!form)return;form.scrollIntoView?.({block:'center',behavior:'smooth'});form.querySelector('[name="'+(form.dataset.pendingField||'value')+'"]')?.focus({preventScroll:true});};
    page.querySelector('[data-write-save-all]')?.addEventListener('click',async event=>{
      const button=event.currentTarget;button.disabled=true;
      try{forms.forEach(form=>{clearTimeout(timers.get(form));if(signature(fieldData(form))!==savedSignatures.get(form))saver.request(form);});await saver.whenIdle();if(!canReload(forms.map(f=>f.dataset.saveState))){status.textContent='아직 저장되지 않은 항목이 있습니다. 표시된 값·단위·변경 사유를 확인하세요.';focusPending();}else status.textContent='변경한 항목을 모두 저장했습니다.';}
      finally{button.disabled=false;}
    });
    const remember=()=>{try{sessionStorage.setItem('bda.write.position.'+page.dataset.documentId,JSON.stringify({y:window.scrollY,toc:page.querySelector('.write-toc')?.scrollTop||0}));}catch{}};
    try{const key='bda.write.position.'+page.dataset.documentId,p=JSON.parse(sessionStorage.getItem(key)||'null');sessionStorage.removeItem(key);if(p)requestAnimationFrame(()=>{window.scrollTo(0,Number(p.y)||0);const toc=page.querySelector('.write-toc');if(toc)toc.scrollTop=Number(p.toc)||0;});}catch{}
    const unsaved=()=>!canReload(forms.map(f=>f.dataset.saveState));
    const refuse=event=>{if(!unsaved())return false;event.preventDefault();status.textContent='저장되지 않은 입력이 있습니다. 값·단위·변경 사유를 확인한 뒤 ‘이 항목 저장’ 또는 ‘변경 항목 저장’을 눌러주세요.';focusPending();window.BdaErrors?.report?.(status.textContent);return true;};
    document.addEventListener('bda:before-inline-open',refuse);
    page.addEventListener('click',e=>{if(e.target.closest('a')&&!e.target.closest('[data-inline-open]')&&!refuse(e))remember();});
    page.addEventListener('submit',e=>{if(!e.target.matches('[data-write-field]'))refuse(e);});
    // An inline panel (analysis codes) raised the draft revision: reload to show its values, unless typing is unsaved.
    document.addEventListener('bda:inline-saved', () => {
      if (canReload(forms.map(f => f.dataset.saveState))) {remember();location.reload();}
      else status.textContent = '패널 선택을 반영했습니다. 입력 중인 칸을 저장한 뒤 새로고침하세요.';
    });
    window.addEventListener('beforeunload', event => {
      if (forms.some(f => f.dataset.saveState === 'pending' || f.dataset.saveState === 'error')) event.preventDefault();
    });
  }

  /** Reloading is safe only when no field is waiting to save or failed to save. */
  function canReload(states) {
    return !states.some(state => state === 'pending' || state === 'error');
  }

  if (typeof module !== 'undefined' && module.exports) module.exports = {outcome, createSaver, canReload, fieldData, signature, readiness, updateViews, init, AUTO_SAVE_DELAY_MS};
  if (typeof document !== 'undefined') document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('[data-write-page]').forEach(init);
  });
})();

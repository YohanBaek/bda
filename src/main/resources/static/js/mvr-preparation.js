(function () {
  'use strict';
  const step = value => /^[1-5]$/.test(String(value)) ? String(value) : '1';
  function merge(base, local, server) {
    const values = {}, conflicts = [];
    for (const key of Object.keys(local)) {
      const b = String(base[key] ?? ''), l = String(local[key] ?? ''), s = String(server[key] ?? '');
      values[key] = l === b ? s : l;
      if (l !== b && s !== b && l !== s) conflicts.push(key);
    }
    return {values, conflicts};
  }
  function init(root) {
    const form = root.querySelector('#mvr-preparation-form');
    if (!form) return;
    const status = root.querySelector('[data-save-status]'), error = root.querySelector('[data-save-error]');
    const keys = ['reportNo','reportRevision','reportKind','templateId', ...Array.from(root.querySelectorAll('[data-input-field]'), x => x.dataset.inputField)];
    const read = () => Object.fromEntries(keys.map(key => [key, form.elements.namedItem(key).value]));
    const write = values => keys.forEach(key => { form.elements.namedItem(key).value = values[key] ?? ''; });
    const labels = Object.fromEntries(keys.map(key => {
      const input = form.elements.namedItem(key), label = input.closest('label') || root.querySelector(`label[for="${input.id}"]`);
      return [key, label ? label.childNodes[0].textContent.trim() : key];
    }));
    let base = read(), dirty = false, saving = false, conflict = null;
    function urlState(name, value, push) {
      const url = new URL(location.href); value ? url.searchParams.set(name, value) : url.searchParams.delete(name);
      history[push ? 'pushState' : 'replaceState']({}, '', url);
    }
    function setStep(value, push, focus) {
      value = step(value);
      root.querySelectorAll('[data-step-panel]').forEach(panel => { panel.hidden = panel.dataset.stepPanel !== value; });
      root.querySelectorAll('[data-report-step]').forEach(button => {
        if (button.dataset.reportStep === value) button.setAttribute('aria-current', 'step'); else button.removeAttribute('aria-current');
      });
      if (push) urlState('step', value, true);
      if (focus) { setView('input'); root.querySelector(`[data-step-panel="${value}"] h2`).focus({preventScroll: true}); }
    }
    function selectSection(key, remember) {
      const buttons = Array.from(root.querySelectorAll('[data-section-key]'));
      if (!buttons.some(button => button.dataset.sectionKey === key)) key = buttons[0]?.dataset.sectionKey || '';
      buttons.forEach(button => button.setAttribute('aria-pressed', String(button.dataset.sectionKey === key)));
      root.querySelectorAll('[data-section-preview]').forEach(panel => { panel.hidden = panel.dataset.sectionPreview !== key; });
      if (remember) { urlState('section', key, false); setView('preview'); }
    }
    function bindOutline() {
      root.querySelectorAll('[data-section-key]').forEach(button => button.addEventListener('click', () => selectSection(button.dataset.sectionKey, true)));
      selectSection(new URL(location.href).searchParams.get('section'), false);
    }
    function edited() { dirty = true; status.textContent = '변경사항 있음 · 입력값 임시저장이 필요합니다.'; }
    form.addEventListener('input', edited); form.addEventListener('change', edited);
    document.addEventListener('bda:before-inline-open', event => {
      if (!new URL(event.detail.href, location.origin).pathname.includes('/mvr/plan-data')) return;
      if (dirty || saving) {
        event.preventDefault(); status.textContent = '작성 중인 직접 입력을 먼저 임시저장한 뒤 계획값을 가져오세요. 입력 내용은 유지했습니다.';
      }
    });
    document.addEventListener('bda:inline-saved', async event => {
      if (!new URL(event.detail.href, location.origin).pathname.includes('/mvr/plan-data') || !Number.isSafeInteger(event.detail.revision)) return;
      // Rebase only on the committed checkpoint, never on the revision of a later GET.
      // A later revision could contain another author's manual changes.
      const server = event.detail.current;
      if (!server) { status.textContent = '계획값은 저장됐습니다. 화면을 다시 열어 입력 기준을 확인하세요.'; return; }
      const current = Object.fromEntries(keys.map(key => [key, server.values?.[key]?.value ?? server[key] ?? '']));
      const merged = merge(base, read(), current);
      if (merged.conflicts.length) { compare(server); return; }
      write(merged.values); base = {...current}; dirty = JSON.stringify(read()) !== JSON.stringify(current);
      form.elements.namedItem('revision').value = event.detail.revision;
      status.textContent = '시험용 계획값을 가져왔습니다. 보고서 직접 입력값은 유지했습니다.';
      try {
        const response = await fetch(location.href, {headers:{Accept:'text/html'}});
        if (!response.ok) throw new Error();
        const page = new DOMParser().parseFromString(await response.text(), 'text/html');
        const next = page.querySelector('[data-plan-data]');
        if (!next) throw new Error();
        root.querySelector('[data-plan-data]').replaceWith(next);
      } catch (_) { status.textContent = '계획값은 저장됐습니다. 비교 목록은 화면을 다시 열면 갱신됩니다.'; }
    });
    root.querySelectorAll('[data-report-step]').forEach(button => button.addEventListener('click', () => setStep(button.dataset.reportStep, true, true)));
    window.addEventListener('popstate', () => { setStep(new URL(location.href).searchParams.get('step'), false, false); selectSection(new URL(location.href).searchParams.get('section'), false); });
    window.addEventListener('beforeunload', event => { if (dirty || saving) { event.preventDefault(); event.returnValue = ''; } });
    root.querySelector('[data-outline-search]').addEventListener('input', event => {
      const query = event.target.value.trim().toLocaleLowerCase();
      root.querySelectorAll('[data-section-key]').forEach(button => { button.hidden = !button.textContent.toLocaleLowerCase().includes(query); });
      urlState('outlineQuery', event.target.value, false);
    });
    root.querySelector('[data-load-outline]').addEventListener('click', async event => {
      const button = event.currentTarget, output = root.querySelector('[data-outline-load]'); button.disabled = true;
      output.textContent = '선택한 양식의 목차와 원문을 조사하고 있습니다.';
      try {
        if (!form.elements.namedItem('templateId').value) {
          for (const selector of ['[data-report-outline]','[data-report-previews]','[data-outline-status]']) root.querySelector(selector).replaceChildren();
          output.textContent = '양식이 선택되지 않았습니다. 입력값은 유지했습니다.'; urlState('templateId', '', false); return;
        }
        const url = new URL(location.href); url.searchParams.set('templateId', form.elements.namedItem('templateId').value);
        const response = await fetch(url, {headers: {'Accept':'text/html'}});
        if (!response.ok) throw new Error('양식 구조를 조회하지 못했습니다. 권한·양식 상태를 확인하고 다시 시도하세요.');
        const page = new DOMParser().parseFromString(await response.text(), 'text/html');
        const replacements = ['[data-report-outline]','[data-report-previews]','[data-outline-status]'].map(selector => ({selector, next:page.querySelector(selector)}));
        if (replacements.some(item => !item.next)) throw new Error('구조 조회 응답을 확인하지 못했습니다. 다시 시도하세요.');
        for (const {selector, next} of replacements) root.querySelector(selector).replaceChildren(...next.childNodes);
        bindOutline(); root.querySelector('[data-outline-search]').dispatchEvent(new Event('input'));
        urlState('templateId', form.elements.namedItem('templateId').value, false);
        output.textContent = '선택 양식의 구조를 조회했습니다. 작성 중인 입력값은 유지했습니다.';
      } catch (failure) { output.textContent = failure.message; }
      finally { button.disabled = false; }
    });
    function compare(server) {
      const current = Object.fromEntries(keys.map(key => [key, server.values?.[key]?.value ?? server[key] ?? '']));
      conflict = {server, current, local: read(), merged: merge(base, read(), current)};
      const body = root.querySelector('[data-conflict-rows]'); body.replaceChildren();
      for (const key of keys) {
        const row = document.createElement('tr');
        for (const text of [labels[key] + (conflict.merged.conflicts.includes(key) ? ' (양쪽 수정)' : ''), conflict.local[key], current[key]]) {
          const cell = document.createElement('td'); cell.textContent = text; row.appendChild(cell);
        }
        body.appendChild(row);
      }
      root.querySelector('[data-conflict-author]').textContent = `서버 수정자: ${server.editedBy || ''} / ${server.editedAt || ''}`;
      root.querySelector('[data-conflict-panel]').hidden = false;
    }
    function modifiedReason() {
      root.querySelector('[data-create-reason]').disabled = true;
      const wrapper = root.querySelector('[data-edit-reason]'); wrapper.hidden = false;
      wrapper.querySelector('input').disabled = false; wrapper.querySelector('input').required = true;
    }
    root.querySelector('[data-use-server]').addEventListener('click', () => {
      if (!conflict) return; write(conflict.current); base = {...conflict.current};
      form.elements.namedItem('revision').value = conflict.server.revision;
      root.querySelector('[data-conflict-panel]').hidden = true; conflict = null; dirty = false; modifiedReason();
      status.textContent = '서버 저장값을 불러왔습니다. 다음 수정 시 사유를 입력하세요.';
    });
    root.querySelector('[data-keep-mine]').addEventListener('click', () => {
      if (!conflict) return;
      // Keep local edits only; changes made solely on the server are retained.
      write(conflict.merged.values); base = {...conflict.current};
      form.elements.namedItem('revision').value = conflict.server.revision;
      root.querySelector('[data-conflict-panel]').hidden = true; conflict = null; dirty = true; modifiedReason();
      status.textContent = '비교한 내 수정값을 유지했습니다. 서버에서만 바뀐 항목도 반영했습니다. 사유 확인 후 다시 임시저장하세요.';
    });
    form.addEventListener('submit', async event => {
      event.preventDefault(); if (saving) return;
      if (!form.checkValidity()) { setStep('3', true, false); form.reportValidity(); return; }
      saving = true; const button = root.querySelector('[data-save-checkpoint]'); if (button) button.disabled = true;
      error.hidden = true; status.textContent = '임시저장 중';
      const submitted = read();
      try {
        const response = await fetch(form.action, {method:'POST', headers:{'Accept':'application/json'}, body:new URLSearchParams(new FormData(form))});
        const result = await response.json().catch(() => { throw new Error('저장 응답을 확인하지 못했습니다. 입력 내용은 유지했습니다. 다시 시도하세요.'); });
        if (response.status === 409 && result.code === 'DOCUMENT_REVISION_CONFLICT') {
          compare(result.current); status.textContent = '수정 충돌 · 비교 후 다시 저장하세요.'; return;
        }
        if (!response.ok) throw new Error(result.message || '임시저장하지 못했습니다.');
        form.elements.namedItem('revision').value = result.revision; base = submitted;
        dirty = JSON.stringify(read()) !== JSON.stringify(submitted);
        modifiedReason(); status.textContent = dirty ? '임시저장 후 추가 변경사항이 있습니다.' : `임시저장 완료 · 기록 ${result.checkpointRevision}`;
        root.querySelector('[data-checkpoint-notice]').textContent = `기록 ${result.checkpointRevision}을 저장했습니다. 이력 링크는 화면을 다시 열면 갱신됩니다.`;
      } catch (failure) { dirty = true; status.textContent = '저장 실패 · 입력 내용을 유지했습니다.'; error.textContent = failure.message; error.hidden = false; window.BdaErrors?.report?.(failure.message); }
      finally { saving = false; if (button) button.disabled = false; }
    });
    const params = new URL(location.href).searchParams;
    function setView(view) {
      root.dataset.view = view;
      root.querySelectorAll('[data-report-view]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.reportView === view)));
    }
    root.querySelectorAll('[data-report-view]').forEach(button => button.addEventListener('click', () => setView(button.dataset.reportView)));
    setView('input');
    setStep(params.get('step'), false, false); bindOutline();
    root.querySelector('[data-outline-search]').value = params.get('outlineQuery') || '';
    root.querySelector('[data-outline-search]').dispatchEvent(new Event('input'));
  }
  if (typeof module !== 'undefined' && module.exports) module.exports = {step, merge};
  if (typeof document !== 'undefined') document.addEventListener('DOMContentLoaded', () => document.querySelectorAll('[data-mvr-editor]').forEach(init));
})();

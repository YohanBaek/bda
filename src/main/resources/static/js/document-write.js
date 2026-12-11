(() => {
  'use strict';

  /** Maps a save response to what the screen shows. 409: the draft moved on; 422: the value was refused. */
  function outcome(status, body) {
    const message = body && typeof body.message === 'string' ? body.message : '';
    if (status >= 200 && status < 300) {
      const revision = body && Number.isSafeInteger(body.revision) ? body.revision : null;
      return {kind: 'saved', revision, saved: Boolean(body && body.saved), message: body && body.saved ? '자동 저장했습니다.' : '변경 없음'};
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
      }
    }
    return {
      setRevision(value) { revision = value; },
      revision() { return revision; },
      blocked() { return blocked; },
      request(form) {
        if (!queue.includes(form)) queue.push(form);
        pump();
      }
    };
  }

  function init(page) {
    const status = page.querySelector('[data-write-status]');
    const revisionLabel = page.querySelector('[data-write-revision]');
    if (page.dataset.canWrite !== 'true') return;
    const forms = [...page.querySelectorAll('[data-write-field]')];
    const send = async (form, revision) => {
      const body = new URLSearchParams(new FormData(form));
      body.set('revision', String(revision));
      const response = await fetch(form.action, {method: 'POST', headers: {Accept: 'application/json'}, body});
      const json = await response.json().catch(() => ({}));
      return [response.status, json];
    };
    const saver = createSaver(send, (form, result) => {
      form.dataset.saveState = result.kind === 'saved' ? 'saved' : 'error';
      form.querySelector('[data-field-status]').textContent = result.message;
      if (result.kind === 'saved' && result.revision !== null) {
        revisionLabel.textContent = String(result.revision);
        forms.forEach(f => { f.querySelector('[data-write-revision-input]').value = String(result.revision); });
        if (result.saved) form.querySelector('[name=reason]').value = '';
      }
      if (result.kind === 'conflict') status.textContent = result.message;
    });
    saver.setRevision(Number(page.dataset.revision));
    for (const form of forms) {
      let timer = null;
      const schedule = delay => {
        clearTimeout(timer);
        if (saver.blocked()) return;
        form.dataset.saveState = 'pending';
        form.querySelector('[data-field-status]').textContent = '입력 중…';
        timer = setTimeout(() => saver.request(form), delay);
      };
      form.addEventListener('input', () => schedule(900));
      form.addEventListener('change', () => schedule(200));
      form.addEventListener('submit', event => { event.preventDefault(); schedule(0); });
    }
    // An inline panel (analysis codes) raised the draft revision: reload to show its values, unless typing is unsaved.
    document.addEventListener('bda:inline-saved', () => {
      if (canReload(forms.map(f => f.dataset.saveState))) location.reload();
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

  if (typeof module !== 'undefined' && module.exports) module.exports = {outcome, createSaver, canReload};
  if (typeof document !== 'undefined') document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('[data-write-page]').forEach(init);
  });
})();

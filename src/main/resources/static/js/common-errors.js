(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  if (root && root.document) { root.BdaErrors = api; api.install(root); }
})(typeof window !== 'undefined' ? window : null, function () {
  'use strict';
  const generic = status => status === 401 ? '로그인이 만료되었거나 다시 로그인이 필요합니다. 현재 입력 내용을 확인한 뒤 로그인하세요.'
    : status === 403 ? '이 작업의 권한 또는 로그인 상태를 확인하세요. 입력 내용은 유지됩니다.'
    : status === 413 ? '업로드 크기 한도를 초과했습니다. 선택한 파일의 크기를 확인하세요.'
    : status === 409 ? '이미 등록된 값이 있거나 다른 변경과 저장이 겹쳤습니다. 기존 데이터와 문서번호·버전을 확인하세요.'
    : status === 400 || status === 422 ? '필수 입력값과 입력 형식을 확인하세요.'
    : status >= 500 ? '서버에서 요청을 처리하지 못했습니다. 입력 내용은 유지됩니다. 처리 결과를 확인한 뒤 다시 시도하세요.'
    : '요청을 처리하지 못했습니다. 입력 내용은 유지됩니다.';
  function safeMessage(value, status) {
    if (typeof value !== 'string' || !value.trim() || /SQL statement|SQLSTATE|jdbc:|Duplicate entry|(?:org|com)\.[\w.]+Exception|stacktrace/i.test(value)) return generic(status);
    return value.replace(/^[A-Z][A-Z0-9_]+:\s*/, '').trim().slice(0, 6000);
  }
  function internal(url, base) { try { return new URL(url, base).origin === new URL(base).origin; } catch { return false; } }
  function loginOutcome(responseUrl, requestUrl) {
    try {
      const current = new URL(responseUrl, requestUrl), previous = new URL(requestUrl);
      if (!current.pathname.endsWith('/login')) return null;
      if (current.searchParams.has('error')) return { status: 401, message: '아이디·비밀번호 또는 계정 상태를 확인하세요. 반복 실패 시 계정이 잠길 수 있습니다.' };
      if (!previous.pathname.endsWith('/login') && !previous.pathname.endsWith('/logout') && !current.searchParams.has('changed') && !current.searchParams.has('logout')) return { status: 401, message: generic(401), actionUrl: current.pathname, actionText: '로그인 화면 열기' };
    } catch { /* The normal response status remains authoritative. */ }
    return null;
  }
  async function responseFault(response, requestUrl, parseHtml) {
    const login = response.redirected ? loginOutcome(response.url, requestUrl) : null;
    if (login) return login;
    if (response.ok && response.headers.get('X-BDA-Error') !== 'true') return null;
    const status = response.ok ? 422 : response.status;
    let data = {};
    try {
      if ((response.headers.get('Content-Type') || '').includes('json')) data = await response.clone().json();
      else if (parseHtml) data = parseHtml(await response.clone().text()) || {};
    } catch { /* Broken error bodies must not discard the current form. */ }
    return { status, message: safeMessage(data.message || data.detail, status), actionUrl: typeof data.actionUrl === 'string' ? data.actionUrl : '', actionText: '기존 문서 열기' };
  }
  function validationMessage(input, label) {
    const v = input.validity || {}, prefix = label ? `${label}: ` : '';
    if (v.valueMissing) return prefix + '필수 입력 항목을 입력하거나 선택하세요.';
    if (v.typeMismatch) return prefix + (input.type === 'email' ? '이메일 주소 형식을 확인하세요.' : '입력 형식을 확인하세요.');
    if (v.rangeUnderflow || v.rangeOverflow) return prefix + `입력 범위를 확인하세요.${input.min ? ' 최소 ' + input.min : ''}${input.max ? ' 최대 ' + input.max : ''}`;
    if (v.tooShort) return prefix + `최소 ${input.minLength}자 이상 입력하세요.`;
    if (v.tooLong) return prefix + `최대 ${input.maxLength}자까지 입력하세요.`;
    return prefix + '입력 형식과 값을 확인하세요.';
  }
  function watchBody(response, report) {
    for (const method of ['json', 'text', 'blob', 'arrayBuffer', 'formData']) if (typeof response[method] === 'function') {
      const read = response[method].bind(response);
      try { Object.defineProperty(response, method, { configurable: true, value: async (...args) => {
        try { return await read(...args); }
        catch (error) { if (error?.name !== 'AbortError') report('응답 결과를 확인하지 못했습니다. 입력 내용은 유지됩니다. 처리 결과를 확인한 뒤 다시 시도하세요.'); throw error; }
      } }); } catch { /* A non-extensible response still follows its normal fetch behavior. */ }
    }
    return response;
  }
  // Isolated from DOM rendering so failure, retry and duplicate-request behavior can be tested without a browser.
  function submitHandler(adapter) {
    const pending = new WeakSet();
    return async function (event) {
      const form = event.target;
      if (event.defaultPrevented || !adapter.eligible(form, event.submitter)) return;
      event.preventDefault();
      if (pending.has(form) || !adapter.valid(form)) return;
      pending.add(form);
      let restore = () => {};
      try {
        const request = adapter.request(form, event.submitter); // Capture before disabling submit controls.
        restore = adapter.busy(form, event.submitter);
        const response = await adapter.fetch(request.url, request.options);
        if (await adapter.failed(response, request.url)) return;
        await adapter.success(response, form);
      } catch (error) {
        if (error.name !== 'AbortError') adapter.error('접속 또는 응답 확인에 실패했습니다. 입력 내용은 유지됩니다. 요청이 처리되었는지 확인한 뒤 다시 시도하세요.');
      } finally { restore(); pending.delete(form); }
    };
  }
  function install(win) {
    if (win.__bdaErrorLayer) return win.__bdaErrorLayer;
    const doc = win.document, rawFetch = win.fetch.bind(win), faults = new WeakMap();
    let dialog, text, closeButton, action, opener, position;
    function close() { if (!dialog) return; if (typeof dialog.close === 'function') dialog.close(); else dialog.removeAttribute('open'); }
    function show(fault) {
      if (typeof fault === 'string') fault = { message: fault };
      if (!dialog || !dialog.isConnected) {
        dialog = doc.createElement('dialog'); dialog.id = 'bda-error-dialog'; dialog.className = 'bda-error-dialog'; dialog.setAttribute('role', 'alertdialog'); dialog.setAttribute('aria-modal', 'true'); dialog.setAttribute('aria-labelledby', 'bda-error-title'); dialog.setAttribute('aria-describedby', 'bda-error-message');
        const title = doc.createElement('h2'); title.id = 'bda-error-title'; title.textContent = '요청을 확인해 주세요';
        text = doc.createElement('p'); text.id = 'bda-error-message'; text.className = 'bda-error-message';
        const hint = doc.createElement('p'); hint.className = 'muted'; hint.textContent = '입력 내용은 현재 화면에 유지됩니다. 오류 요청은 자동으로 다시 전송하지 않습니다.';
        const actions = doc.createElement('div'); actions.className = 'form-actions';
        action = doc.createElement('a'); action.className = 'secondary'; action.target = '_blank'; action.rel = 'noopener'; action.hidden = true;
        closeButton = doc.createElement('button'); closeButton.type = 'button'; closeButton.className = 'primary'; closeButton.textContent = '확인'; closeButton.addEventListener('click', close);
        actions.append(action, closeButton); dialog.append(title, text, hint, actions); doc.body.append(dialog);
        dialog.addEventListener('cancel', event => { event.preventDefault(); close(); });
        dialog.addEventListener('keydown', event => { if (event.key === 'Escape') { event.preventDefault(); event.stopPropagation(); close(); } });
        dialog.addEventListener('close', () => { win.requestAnimationFrame(() => { if (position) win.scrollTo(position.x, position.y); if (opener?.isConnected) opener.focus({ preventScroll: true }); }); });
      }
      text.textContent = safeMessage(fault.message, fault.status || 400);
      action.hidden = !fault.actionUrl || !internal(fault.actionUrl, win.location.href);
      if (!action.hidden) { action.href = new URL(fault.actionUrl, win.location.href).href; action.textContent = fault.actionText || '기존 문서 열기'; }
      if (!dialog.open) {
        opener = fault.focus || doc.activeElement; position = { x: win.scrollX, y: win.scrollY };
        if (typeof dialog.showModal === 'function') dialog.showModal(); else dialog.setAttribute('open', '');
        closeButton.focus({ preventScroll: true }); win.scrollTo(position.x, position.y);
      }
    }
    function htmlError(html) {
      const page = new win.DOMParser().parseFromString(html, 'text/html');
      return { message: page.querySelector('[data-bda-error-message],.form-errors[role="alert"],.form-errors')?.textContent.trim(), actionUrl: page.querySelector('[data-bda-error-action]')?.getAttribute('href') || '' };
    }
    win.fetch = async (input, init) => {
      const url = typeof input === 'string' || input instanceof win.URL ? String(input) : input.url;
      // Status polling handles transient failures in its own panel.
      if (init?.bdaInlineError || !internal(url, win.location.href)) return rawFetch(input, init);
      const absolute = new URL(url, win.location.href).href;
      const headers = new win.Headers(init?.headers || (typeof input === 'object' ? input.headers : undefined)); headers.set('X-BDA-Error-Popup', '1');
      try {
        const response = await rawFetch(input, { ...init, headers });
        const fault = await responseFault(response, absolute, htmlError);
        if (fault) { faults.set(response, fault); show(fault); }
        return watchBody(response, message => { if (!dialog?.open) show(message); });
      } catch (error) {
        if (error.name !== 'AbortError') show('접속 또는 응답 확인에 실패했습니다. 입력 내용은 유지됩니다. 요청이 처리되었는지 확인한 뒤 다시 시도하세요.');
        throw error;
      }
    };
    const handler = submitHandler({
      eligible(form, submitter) {
        if (!(form instanceof win.HTMLFormElement)) return false;
        const method = submitter?.getAttribute('formmethod') || form.method;
        const url = submitter?.hasAttribute('formaction') ? submitter.formAction : form.action;
        return method.toLowerCase() === 'post' && internal(url, win.location.href) && (!form.target || form.target === '_self');
      },
      valid: form => form.reportValidity(),
      request(form, submitter) {
        const body = new win.FormData(form); if (submitter?.name) body.append(submitter.name, submitter.value);
        const headers = { Accept: 'text/html, application/json;q=0.9', 'X-BDA-Native-Form': '1' }, csrf = doc.querySelector('meta[name="_csrf"]'), name = doc.querySelector('meta[name="_csrf_header"]');
        if (csrf?.content && name?.content) headers[name.content] = csrf.content;
        const multipart = (submitter?.getAttribute('formenctype') || form.enctype) === 'multipart/form-data';
        return { url: submitter?.hasAttribute('formaction') ? submitter.formAction : form.action, options: { method: 'POST', headers, credentials: 'same-origin', body: multipart ? body : new win.URLSearchParams(Array.from(body, ([key, value]) => [key, typeof value === 'string' ? value : value.name])) } };
      },
      busy(form, submitter) {
        const buttons = Array.from(new Set([...form.querySelectorAll('button[type="submit"],button:not([type]),input[type="submit"]'), ...(submitter ? [submitter] : [])]));
        const previous = buttons.map(b => [b, b.disabled]), busy = form.getAttribute('aria-busy'); buttons.forEach(b => { b.disabled = true; }); form.setAttribute('aria-busy', 'true');
        return () => { previous.forEach(([b, disabled]) => { b.disabled = disabled; }); if (busy == null) form.removeAttribute('aria-busy'); else form.setAttribute('aria-busy', busy); };
      },
      fetch: (url, options) => win.fetch(url, options),
      failed: response => faults.has(response) || !response.ok,
      async success(response, form) {
        const destination = response.headers.get('X-BDA-Redirect');
        if (destination && internal(destination, win.location.href)) { win.location.assign(new URL(destination, win.location.href).href); return; }
        if (response.headers.get('Content-Disposition')?.toLowerCase().includes('attachment')) {
          const blob = await response.blob(), url = win.URL.createObjectURL(blob), link = doc.createElement('a');
          const disposition = response.headers.get('Content-Disposition'); let filename = 'download';
          const encoded = disposition.match(/filename\*=UTF-8''([^;]+)/i), plain = disposition.match(/filename="?([^";]+)"?/i);
          try { filename = encoded ? decodeURIComponent(encoded[1]) : plain ? plain[1] : filename; } catch {}
          link.href = url; link.download = filename.replace(/[\\/]/g, '_'); doc.body.append(link); link.click(); link.remove(); win.setTimeout(() => win.URL.revokeObjectURL(url), 1000); return;
        }
        if (response.redirected) { if (internal(response.url, win.location.href)) win.location.assign(response.url); return; }
        if ((response.headers.get('Content-Type') || '').includes('json')) {
          const data = await response.json();
          if (data.error || data.saved === false && !data.unchanged) { show({ status: 400, message: data.message || data.detail }); return; }
          const url = data.url || data.redirectUrl; doc.dispatchEvent(new win.CustomEvent('bda:form-saved',{detail:{form}})); if (url && internal(url, win.location.href)) win.location.assign(url); else win.location.reload(); return;
        }
        // Successful HTML form handlers normally use POST/redirect/GET. Preserve a rare inline success message.
        const html = new win.DOMParser().parseFromString(await response.text(), 'text/html'), banner = html.querySelector('.success-banner');
        if (banner) { const notification = doc.createElement('div'); notification.className = 'success-banner'; notification.setAttribute('role', 'status'); notification.textContent = banner.textContent; (doc.querySelector('.page-content') || doc.querySelector('main') || doc.body).prepend(notification); }
        else show('처리 응답을 받았습니다. 중복 전송하지 말고 목록에서 처리 결과를 확인하세요.');
      },
      error: show
    });
    // Runs after form and document listeners, so existing asynchronous editors keep owning their saves.
    win.addEventListener('submit', event => { void handler(event); });
    let invalidPending = false;
    doc.addEventListener('invalid', event => {
      event.preventDefault(); if (invalidPending) return; invalidPending = true;
      const input = event.target; let label = input.getAttribute('aria-label') || '';
      if (!label && input.labels?.length) { const clone = input.labels[0].cloneNode(true); clone.querySelectorAll('input,select,textarea,small').forEach(n => n.remove()); label = clone.textContent.replace(/\s+/g, ' ').trim().slice(0, 100); }
      show({ status: 400, message: validationMessage(input, label), focus: input }); win.setTimeout(() => { invalidPending = false; }, 0);
    }, true);
    const ready = () => { const error = doc.querySelector('[data-bda-error-message]'); if (error) show({ message: error.textContent }); };
    if (doc.readyState === 'loading') doc.addEventListener('DOMContentLoaded', ready, { once: true }); else ready();
    const report = message => { if (!dialog?.open) show(message); };
    const layer = { show, report, close, submit: handler }; win.__bdaErrorLayer = layer; win.BdaErrors.show = show; win.BdaErrors.report = report; return layer;
  }
  return { install, submitHandler, responseFault, validationMessage, safeMessage, internal, loginOutcome, watchBody };
});

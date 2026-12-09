(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  if (root?.document) api.install(root);
})(typeof window !== 'undefined' ? window : null, function () {
  'use strict';
  function locations(model, key) { return [...new Set((model.locations || []).filter(b => b.target_key === key).map(b => Number(b.page_index)))].sort((a, b) => a - b); }
  function pageForTarget(model, key, current) { const pages = locations(model, key); return pages.includes(current) ? current : (pages[0] ?? current); }
  function filterTargets(model, query, status) {
    const q = (query || '').trim().toLocaleLowerCase('ko');
    return (model.targets || []).filter(t => `${t.raw} ${t.sectionTitle} ${t.fieldLabel} ${t.fieldKey} ${t.scope}`.toLocaleLowerCase('ko').includes(q)
      && (status === 'mapped' ? t.mapped : status === 'unmapped' ? !t.mapped : status === 'unlocated' ? !locations(model, t.targetKey).length : status === 'deferred' ? !t.inPhase : true));
  }
  function validBox(box) { const v = ['box_x', 'box_y', 'box_width', 'box_height'].map(k => Number(box[k])); return v.every(Number.isFinite) && v[0] >= 0 && v[1] >= 0 && v[2] > 0 && v[3] > 0 && v[0] + v[2] <= 1.000001 && v[1] + v[3] <= 1.000001; }
  function acceptMessage(event, origin, source, templateId, key) { return event.origin === origin && event.source === source && event.data?.templateId === templateId && event.data?.targetKey === key && ['BDA_WORD_MAPPING_SAVED', 'BDA_WORD_MAPPING_DIRTY', 'BDA_WORD_MAPPING_CLOSE'].includes(event.data?.type); }
  function restore(model, saved = {}) { const max = Math.max(0, (model.pages || []).length - 1); return { page: Math.min(max, Math.max(0, Number.isInteger(saved.page) ? saved.page : 0)), key: (model.targets || []).some(t => t.targetKey === saved.key) ? saved.key : '', zoom: [100, 125, 150, 200].includes(Number(saved.zoom)) ? Number(saved.zoom) : 100 }; }
  function install(win) {
    const doc = win.document, root = doc.querySelector('[data-word-preview]'); if (!root) return;
    const get = key => root.querySelector(`[data-wp-${key}]`), make = (tag, text) => { const n = doc.createElement(tag); if (text != null) n.textContent = text; return n; };
    const context = (doc.querySelector('meta[name="bda-context-path"]')?.content || '').replace(/\/$/, '');
    const mode = root.dataset.mode, templateId = root.dataset.templateId, endpoint = mode === 'OUTPUT' ? `${context}/studies/documents/${encodeURIComponent(root.dataset.documentId)}/word-output/${encodeURIComponent(root.dataset.outputId)}/preview` : `${context}/admin/document-mappings/${encodeURIComponent(templateId)}/preview`;
    const url = path => `${endpoint}${path}${path.includes('?') ? '&' : '?'}mode=${encodeURIComponent(mode)}`;
    const storageKey = `bda.word-preview.${templateId}.${mode}.${root.dataset.outputId || ''}`;
    let model, selected = '', page = 0, zoom = 100, pageRequest = 0, modelRequest = 0, poll, modalKey = '', dirty = false, boxes = [], controller;
    const report = error => { get('status').textContent = error.message || String(error); win.BdaErrors?.report?.(get('status').textContent); };
    async function request(path, data, signal) {
      const options = { headers: { Accept: 'application/json' }, signal };
      if (data) { options.method = 'POST'; options.body = new URLSearchParams(data); const token = doc.querySelector('meta[name="_csrf"]')?.content, header = doc.querySelector('meta[name="_csrf_header"]')?.content; if (token && header) options.headers[header] = token; }
      const response = await win.fetch(url(path), options);
      if (!response.ok || !response.headers.get('Content-Type')?.includes('json')) { let error = {}; try { error = await response.json(); } catch {} throw new Error(error.message || error.detail || '미리보기 정보를 확인하지 못했습니다. 권한·로그인 상태를 확인하세요.'); }
      return response.json();
    }
    function remember() { try { win.sessionStorage.setItem(storageKey, JSON.stringify({ key: selected, page, zoom, scroll: get('scroll').scrollTop, targetScroll: get('targets').scrollTop })); } catch {} }
    function renderList() {
      const rows = filterTargets(model, get('search').value, get('filter').value), area = get('targets'), oldScroll = area.scrollTop; area.replaceChildren();
      get('count').textContent = `연결 ${(model.targets || []).filter(t => t.mapped).length}/${model.targets.length} · 표시 ${rows.length}곳`;
      rows.forEach(t => { const b = make('button'); b.type = 'button'; b.className = 'wp-target'; b.dataset.key = t.targetKey; b.setAttribute('aria-pressed', String(t.targetKey === selected)); b.append(make('small', t.sectionTitle || '공통 영역'), make('strong', (t.raw || '').slice(0, 180)), make('small', `${t.mapped ? t.fieldLabel || '고정 문구·규칙 연결' : '미연결'} · ${locations(model, t.targetKey).length ? locations(model, t.targetKey).map(p => `${p + 1}쪽`).join(', ') : '위치 확인 필요'}`)); b.addEventListener('click', () => choose(t.targetKey, true)); area.append(b); });
      if (!rows.length) area.append(make('p', '검색 조건에 맞는 항목이 없습니다.')); area.scrollTop = oldScroll;
    }
    function renderDetail() {
      const t = model.targets.find(t => t.targetKey === selected), area = get('detail'); area.replaceChildren(); get('edit').hidden = !t?.editable; get('position-label').hidden = !t;
      if (!t) { area.append(make('p', '표식 또는 페이지의 강조 영역을 선택하세요.')); get('edit-help').textContent = ''; return; }
      area.append(make('h3', t.sectionTitle || '공통 영역')); const raw = make('p', t.raw); raw.className = 'wp-selected-raw'; area.append(raw);
      const list = make('dl'); for (const [label, value] of [['연결 항목', t.mapped ? t.fieldLabel || '고정 문구·규칙 연결' : '미연결'], ['종류', ({ SCALAR: '일반 값', RICH_TEXT_BLOCK: '서식 포함 문안', TABLE_REPEAT: '목록 반복 표', CONDITION: '조건 문구', DATE_ROW: '일정 날짜' })[t.kind] || '문서 항목'], ['영역', ({ COVER: '표지', BODY: '본문', HEADER: '머리글', FOOTER: '바닥글' })[t.scope] || '본문'], ['페이지 위치', locations(model, selected).length ? `${locations(model, selected).length}개 페이지에 표시` : '실제 표시 위치 확인 필요']]) { list.append(make('dt', label), make('dd', value)); } area.append(list);
      if (t.context) { const details = make('details'); details.append(make('summary', '주변 문단'), make('p', t.context)); area.append(details); }
      const proof = make('details'); proof.append(make('summary', '항목 ID·매핑 기준')); const pre = make('pre', `항목 ID: ${t.fieldId || '미연결'}\n항목 코드: ${t.fieldKey || '해당 없음'}\n필드 사전 개정: ${t.catalogId || '해당 없음'}\n매핑 설정 개정: ${model.programRevision}\n표식 ID: ${t.targetKey}`); proof.append(pre); area.append(proof);
      const positions = get('positions'); positions.replaceChildren(); for (const p of locations(model, selected)) { const o = make('option', `${p + 1}쪽 · ${model.pages[p]?.page_label || ''}`); o.value = String(p); positions.append(o); } positions.value = String(page); positions.disabled = !positions.options.length;
      get('edit-help').textContent = t.editable ? '새 연결은 신규저장으로 기록합니다. 기존 연결 수정·해제에는 사유가 필요합니다. 저장 후에도 현재 페이지를 유지합니다.' : mode === 'OUTPUT' ? '이 출력에 고정된 매핑을 조회합니다. 현재 설정은 원본 양식 화면에서 수정하세요.' : mode === 'WORKING' ? '시험용 작업본은 조회 전용입니다. 원본 양식에서 연결을 수정하고 작업본을 다시 생성하세요.' : !t.inPhase ? '현재 개발 범위 이후의 표식입니다. 위치 조회만 제공합니다.' : !model.configured ? '먼저 표식 연결 설정에서 문안·출력 연결을 준비하세요.' : '연결 수정 권한 또는 양식 상태를 확인하세요.';
    }
    function highlight() { get('canvas').querySelectorAll('[data-target]').forEach(b => { b.classList.toggle('is-selected', b.dataset.target === selected); b.setAttribute('aria-pressed', String(b.dataset.target === selected)); }); get('targets').querySelectorAll('[data-key]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.key === selected))); }
    function focusRegion() { const box = boxes.find(b => b.target_key === selected); if (!box) return; const container = get('scroll'), canvas = get('canvas'); const y = Number(box.box_y) * canvas.clientHeight; if (y < container.scrollTop || y > container.scrollTop + container.clientHeight - 40) container.scrollTop = Math.max(0, y - container.clientHeight / 3); }
    async function showPage(focus = false, keepScroll = false) {
      const ticket = ++pageRequest; controller?.abort(); controller = new AbortController(); const area = get('canvas'); boxes = []; get('pages').value = String(page); get('prev').disabled = page <= 0; get('next').disabled = page >= model.pages.length - 1;
      if (!model.pages.length) { area.replaceChildren(make('p', '실제 Word 페이지를 생성하세요.')); return; }
      const render = model.render.render_snapshot_id, p = model.pages[page], previous = get('scroll').scrollTop;
      const image = make('img'); image.alt = `${page + 1}쪽 · ${p.page_label}`; image.width = p.image_width; image.height = p.image_height; image.src = `${endpoint}/${render}/${page}.png`; image.draggable = false;
      area.style.width = `${zoom}%`; area.style.aspectRatio = `${p.image_width} / ${p.image_height}`; area.replaceChildren(image); if (!keepScroll) get('scroll').scrollTop = 0;
      get('caption').textContent = `${page + 1} / ${model.pages.length}쪽 · 문서 쪽 표시 ${p.page_label} · 보라색 영역을 누르면 연결 항목을 확인합니다.`;
      image.addEventListener('error', () => { if (ticket === pageRequest) report(new Error('페이지 그림을 불러오지 못했습니다. 로그인·파일 무결성을 확인하세요.')); });
      try { const received = await request(`/${render}/${page}/boxes`, null, controller.signal); if (ticket !== pageRequest) return; boxes = received.filter(validBox);
        // Smaller regions are on top of table-wide regions, so cell markers remain selectable.
        boxes.sort((a, b) => Number(b.box_width) * Number(b.box_height) - Number(a.box_width) * Number(a.box_height));
        boxes.forEach((b, index) => { const t = model.targets.find(t => t.targetKey === b.target_key); if (!t) return; const button = make('button'); button.type = 'button'; button.className = 'wp-box'; button.dataset.target = b.target_key; button.style.zIndex = String(index + 1); button.style.left = `${Number(b.box_x) * 100}%`; button.style.top = `${Number(b.box_y) * 100}%`; button.style.width = `${Number(b.box_width) * 100}%`; button.style.height = `${Number(b.box_height) * 100}%`; button.title = `${t.fieldLabel || t.raw} · ${t.sectionTitle}`; button.setAttribute('aria-label', button.title); button.addEventListener('click', () => choose(b.target_key, false)); area.append(button); }); highlight(); if (keepScroll) get('scroll').scrollTop = previous; if (focus) focusRegion();
      } catch (e) { if (ticket === pageRequest && e.name !== 'AbortError') report(e); }
      remember();
    }
    function choose(key, move) { selected = key; const next = move ? pageForTarget(model, key, page) : page; renderDetail(); highlight(); if (next !== page) { page = next; showPage(true); } else if (move) focusRegion(); remember(); }
    async function load(first = false) {
      const ticket = ++modelRequest, next = await request('/model'); if (ticket !== modelRequest) return;
      const previousRender = model?.render?.render_snapshot_id; model = next;
      let saved = { key: selected, page, zoom }; if (first) try { saved = JSON.parse(win.sessionStorage.getItem(storageKey) || '{}'); } catch {}
      const state = restore(model, saved); page = state.page; selected = state.key; zoom = state.zoom; get('zoom').value = String(zoom);
      const stateName = model.job.job_state, active = ['QUEUED', 'RUNNING'].includes(stateName), ready = !!model.render.render_snapshot_id;
      get('status').textContent = model.notice || (active ? `Word 페이지 ${stateName === 'QUEUED' ? '생성 대기 중' : `생성 중 · ${model.job.progress_pages}/${model.job.page_count || '?'}쪽`}${ready ? ' · 기존 생성 페이지를 표시합니다.' : ''}` : stateName === 'FAILED' ? `${model.job.error_message}${ready ? ' 기존 생성 페이지는 조회할 수 있습니다.' : ''}` : ready ? `${({ SOURCE: '원본 양식', WORKING: '시험용 작업본', OUTPUT: '생성된 Word' })[mode]} · ${model.pages.length}쪽 · 실제 Word 페이지 생성 완료` : '페이지 생성 버튼으로 실제 Word 페이지를 준비하세요.');
      if (!model.available && !ready) get('status').textContent = '이 환경에서 Word 미리보기 엔진을 사용할 수 없습니다. Windows·Microsoft Word 설치와 서버 설정을 확인하세요.';
      const generate = get('generate'); generate.hidden = !model.canGenerate || !model.available; generate.disabled = active || !!model.notice; generate.textContent = ready ? '페이지 다시 생성' : '페이지 생성';
      const pdf = get('pdf'); pdf.hidden = !ready; if (ready) pdf.href = `${endpoint}/${model.render.render_snapshot_id}/file.pdf`;
      get('pages').replaceChildren(); model.pages.forEach(p => { const o = make('option', `${p.page_index + 1} / ${model.pages.length}쪽`); o.value = String(p.page_index); get('pages').append(o); }); get('pages').value = String(page); get('pages').disabled = !ready;
      renderList(); renderDetail(); if (first || previousRender !== model.render.render_snapshot_id) await showPage(false, !first); else highlight();
      if (first) { get('scroll').scrollTop = Number(saved.scroll) || 0; get('targets').scrollTop = Number(saved.targetScroll) || 0; }
      win.clearTimeout(poll); if (active) poll = win.setTimeout(() => load().catch(report), 1600);
    }
    get('generate').addEventListener('click', async () => { get('generate').disabled = true; try { await request('/render', { force: !!model?.render?.render_snapshot_id }); await load(); } catch (e) { report(e); get('generate').disabled = false; } });
    get('search').addEventListener('input', () => renderList()); get('filter').addEventListener('change', () => renderList());
    get('pages').addEventListener('change', () => { page = Number(get('pages').value); renderDetail(); showPage(); }); get('positions').addEventListener('change', () => { page = Number(get('positions').value); showPage(true); });
    get('prev').addEventListener('click', () => { if (page > 0) { page--; renderDetail(); showPage(); } }); get('next').addEventListener('click', () => { if (page < model.pages.length - 1) { page++; renderDetail(); showPage(); } });
    get('zoom').addEventListener('change', () => { zoom = Number(get('zoom').value); get('canvas').style.width = `${zoom}%`; remember(); });
    get('mode')?.addEventListener('change', () => { remember(); win.location.assign(`${context}/admin/document-mappings/${templateId}/preview?mode=${get('mode').value}`); });
    const dialog = get('dialog'), frame = get('editor');
    function closeEditor(force = false) { if (!force && dirty && !win.confirm('저장하지 않은 연결 입력을 닫으시겠습니까?')) return; dialog.close(); frame.src = 'about:blank'; modalKey = ''; dirty = false; }
    get('edit').addEventListener('click', () => { const t = model.targets.find(t => t.targetKey === selected); if (!t?.editable) return; modalKey = selected; dirty = false; frame.src = `${context}/admin/document-templates/${templateId}/word-program/map?preview=true&targetKey=${encodeURIComponent(selected)}`; dialog.showModal(); });
    get('close').addEventListener('click', () => closeEditor()); dialog.addEventListener('cancel', e => { e.preventDefault(); closeEditor(); });
    win.addEventListener('message', event => { if (!acceptMessage(event, win.location.origin, frame.contentWindow, templateId, modalKey)) return; if (event.data.type === 'BDA_WORD_MAPPING_DIRTY') dirty = true; else if (event.data.type === 'BDA_WORD_MAPPING_CLOSE') closeEditor(); else { closeEditor(true); load().then(() => { get('status').textContent = '연결을 저장했습니다. 현재 페이지와 선택 위치를 유지합니다. 시험용 작업본은 다시 생성하세요.'; }).catch(report); } });
    get('scroll').addEventListener('scroll', remember, { passive: true }); win.addEventListener('pagehide', () => { remember(); win.clearTimeout(poll); controller?.abort(); }); load(true).catch(report);
  }
  return { locations, pageForTarget, filterTargets, validBox, acceptMessage, restore, install };
});

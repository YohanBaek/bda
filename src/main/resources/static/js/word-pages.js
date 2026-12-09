(() => {
 'use strict'; const root = document.querySelector('[data-word18]'); if (!root) return;
 const get = key => root.querySelector(`[data-word18-${key}]`), message = get('message');
 const base = `${document.querySelector('meta[name="bda-context-path"]')?.content?.replace(/\/$/, '') || ''}/admin/document-mappings`, endpoint = `${base}/${encodeURIComponent(root.dataset.templateId)}/word-pages`;
 let model, selected, fields = [], searchTimer;
 const names = { PENDING_FIELD: '입력 항목 미확정', PENDING_REPEAT: '반복 후속 개발', PENDING_CONDITION: '조건 후속 개발', TOC_ONLY: '목차 전용', FIXED_TEXT: '고정 문구', MAPPED: '연결됨' };
 const make = (tag, text) => { const n = document.createElement(tag); if (text != null) n.textContent = text; return n; };
 async function request(url, data) {
  const options = { headers: { Accept: 'application/json' } };
  if (data) { options.method = 'POST'; const header = document.querySelector('meta[name="_csrf_header"]')?.content, token = document.querySelector('meta[name="_csrf"]')?.content; if (header && token) options.headers[header] = token; options.body = new URLSearchParams(data); }
  const r = await fetch(url, options); if (!r.ok) { let detail; try { detail = await r.json(); } catch {} throw new Error(detail?.detail || detail?.message || `저장 / 조회 실패 (${r.status}). 입력을 유지하고 권한·개정을 확인하세요.`); } return r.json();
 }
 function choose(row) { selected = row; get('selection').textContent = `${row.raw_marker} / ${names[row.status]}`; get('location').textContent = `${row.story_part}\n${row.xml_anchor}\n항목 ID: ${row.field_definition_id || '미연결'}\n필드 사전 개정: ${row.catalog_revision_id || '미연결'}`; get('state').value = row.status === 'MAPPED' ? 'PENDING_FIELD' : row.status; get('fields').value = row.field_key || ''; }
 function drawMarkers() {
  const query = get('search').value.toLowerCase(), container = get('markers'); container.replaceChildren(); const rows = model.markers.filter(r => `${r.raw_marker} ${r.section_key} ${names[r.status]}`.toLowerCase().includes(query));
  get('count').textContent = `연결 ${model.markers.filter(r => r.status === 'MAPPED').length}/${model.markers.length}, 검색 ${rows.length}곳`;
  rows.forEach(r => { const button = make('button', `${r.raw_marker} — ${names[r.status]}`); button.type = 'button'; button.className = 'secondary word18-marker'; button.addEventListener('click', () => choose(r)); container.append(button); });
 }
 async function showPage(page) {
  const area = get('page'); area.replaceChildren(); const image = make('img'); image.alt = `Word 원본 ${page.page_label}`; image.src = `${endpoint}/${model.render.render_snapshot_id}/${page.page_index}.png`; area.append(image);
  const overlays = await request(`${endpoint}/${model.render.render_snapshot_id}/${page.page_index}/overlays`);
  overlays.forEach(o => { const row = model.markers.find(r => r.occurrence_id === o.occurrence_id); if (!row) return; const button = make('button'); button.type = 'button'; button.className = 'word18-overlay'; button.setAttribute('aria-label', row.raw_marker); button.style.left = `${o.box_x * 100}%`; button.style.top = `${o.box_y * 100}%`; button.style.width = `${o.box_width * 100}%`; button.style.height = `${o.box_height * 100}%`; button.addEventListener('click', () => choose(row)); area.append(button); });
 }
 async function refresh() { const id = selected?.occurrence_id; model = await request(`${endpoint}/model`); root.dataset.revision = model.template.row_revision; drawMarkers(); if (id) { const row = model.markers.find(r => r.occurrence_id === id); if (row) choose(row); } const pages = get('pages'); pages.replaceChildren(); model.pages.forEach(p => { const button = make('button', p.page_label); button.type = 'button'; button.className = 'secondary'; button.addEventListener('click', () => showPage(p).catch(report)); pages.append(button); }); }
 async function catalog() { const old = get('fields').value; fields = await request(`${base}/field-catalog18?q=${encodeURIComponent(get('field-search').value)}`); const select = get('fields'); select.replaceChildren(make('option', '연결할 필드 선택')); select.firstChild.value = ''; fields.forEach(f => { const o = make('option', `${f.label} · ${f.physical_source_path} · ${f.selector_json}`); o.value = f.field_key; select.append(o); }); select.value = old; }
 function report(error) { message.textContent = error.message; window.BdaErrors?.report?.(error.message); }
 async function save(action) { if (!selected) { message.textContent = '표식을 먼저 선택하세요.'; window.BdaErrors?.report?.(message.textContent); return; } const button = get(action); button.disabled = true; try { const data = { revision: root.dataset.revision, reason: get('reason').value, occurrenceId: selected.occurrence_id, fieldKey: get('fields').value, onlyThisLocation: get('only').checked ? 'true' : 'false', status: get('state').value }; if (action === 'bind') { const field = fields.find(f => f.field_key === data.fieldKey); if (field) { data.fieldDefinitionId = field.field_definition_id; data.catalogRevisionId = field.catalog_revision_id; } } const r = await request(action === 'bind' ? `${endpoint}/bind` : `${endpoint}/${selected.occurrence_id}/defer`, data); message.textContent = action === 'bind' ? `${r.appliedCount}곳 연결을 저장했습니다.` : '후속 처리 상태를 저장했습니다.'; await refresh(); await catalog(); } catch (e) { report(e); } finally { button.disabled = false; } }
 get('inventory')?.addEventListener('click', async () => { try { const r = await request(`${endpoint}/inventory`, {}); message.textContent = `새 표식 ${r.registered}곳 등록`; await refresh(); } catch (e) { report(e); } });
 get('bind')?.addEventListener('click', () => save('bind')); get('defer')?.addEventListener('click', () => save('defer')); get('search').addEventListener('input', drawMarkers); get('field-search').addEventListener('input', () => { clearTimeout(searchTimer); searchTimer = setTimeout(() => catalog().catch(report), 180); }); get('fields').addEventListener('change', () => { const f = fields.find(x => x.field_key === get('fields').value); get('field-help').textContent = f ? `${f.read_adapter_id} / ${f.field_key}` : ''; });
 Promise.all([refresh(), catalog()]).catch(report);
})();

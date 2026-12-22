(() => {
  'use strict';
  function init(root){
  const editor = root.querySelector('[data-personnel-editor]');
  if (!editor || editor.dataset.operationsReady) return;
  editor.dataset.operationsReady="true";
  const field = editor.querySelector('[name="personnelJson"]');
  const body = editor.querySelector('[data-assignment-rows]');
  const dialog = root.querySelector('[data-personnel-picker]');
  const search = dialog.querySelector('[data-personnel-search]');
  const results = dialog.querySelector('[data-personnel-search-rows]');
  const status = dialog.querySelector('[data-personnel-search-status]');
  const roles = editor.querySelector('[data-role-options]');
  const form = editor.closest('form');
  let rows;
  try { rows = JSON.parse(field.value || '[]'); } catch { rows = []; }
  let opener; let request;
  const el = (tag, text) => { const n = document.createElement(tag); if (text != null) n.textContent = text; return n; };
  const sync = (changed=false) => { field.value = JSON.stringify(rows); if(changed)field.dispatchEvent(new Event('input',{bubbles:true})); };
  function draw(changed=false) {
    body.replaceChildren();
    rows.forEach((r, index) => {
      const tr = el('tr'), who = el('td');
      who.append(el('strong', `${r.user_name || r.user_id} (${r.user_id})`), el('small', [r.department_name, r.team_name, r.position_name, r.grade_name, r.job_duty].filter(Boolean).join(' / ')));
      if (r.is_resigned || r.user_active === false || r.user_active === 0) who.append(el('strong', '재배정 필요 (퇴사 또는 비활성)'));
      tr.append(who);
      const roleCell = el('td'), select = el('select'); select.setAttribute('aria-label', '업무 역할');
      Array.from(roles.options).forEach(o => { const option = o.cloneNode(true); option.disabled = o.dataset.active === 'false' && o.value !== r.role_code_id; select.append(option); });
      if (!r.role_code_id) r.role_code_id = select.value;
      select.value = r.role_code_id; select.addEventListener('change', () => { r.role_code_id = select.value; sync(true); }); roleCell.append(select); tr.append(roleCell);
      ['effective_from', 'effective_to'].forEach(key => { const cell = el('td'), input = el('input'); input.type = 'date'; input.setAttribute('aria-label', key === 'effective_from' ? '담당 시작일' : '담당 종료일'); input.value = r[key] || ''; input.addEventListener('change', () => { r[key] = input.value; sync(true); }); cell.append(input); tr.append(cell); });
      const actions = el('td'), remove = el('button', r.assignment_id ? '배정 해제' : '제거'); remove.type = 'button'; remove.className = 'secondary'; remove.addEventListener('click', () => { rows.splice(index, 1); draw(true); editor.querySelector('[data-add-person]').focus({ preventScroll: true }); }); actions.append(remove); tr.append(actions); body.append(tr);
    });
    editor.querySelector('[data-personnel-message]').textContent = rows.length ? `${rows.length}명 배정. 과제 저장 시 함께 반영됩니다.` : '담당자를 선택하지 않고 과제를 먼저 등록할 수 있습니다.';
    sync(changed);
  }
  async function load() {
    if (request) request.abort(); request = new AbortController(); status.textContent = '조회 중…';
    try {
      const base = document.querySelector('meta[name="bda-context-path"]')?.content?.replace(/\/$/, '') || '';
      const response = await fetch(`${base}/api/bda/projects/users?q=${encodeURIComponent(search.elements.q.value)}`, { signal: request.signal, headers: { Accept: 'application/json' } });
      if (!response.ok) throw new Error('사용자 검색 권한 또는 로그인 상태를 확인하세요.');
      const data = await response.json(); results.replaceChildren();
      data.forEach(u => { const tr = el('tr'); tr.append(el('td', `${u.user_name} (${u.user_id})`), el('td', [u.department_name, u.team_name].filter(Boolean).join(' / ')), el('td', [u.position_name, u.grade_name, u.job_duty].filter(Boolean).join(' / '))); const td = el('td'), button = el('button', '추가'); button.type = 'button'; button.className = 'secondary'; button.addEventListener('click', () => { rows.push({ ...u, assignment_id: '', row_revision: 0, effective_from: '', effective_to: '' }); draw(true); close(); }); td.append(button); tr.append(td); results.append(tr); });
      status.textContent = `${data.length}명 조회 (최대 100명).`;
    } catch (error) { if (error.name !== 'AbortError') status.textContent = error.message; }
  }
  function close() { if (request) request.abort(); dialog.close(); opener?.focus({ preventScroll: true }); }
  editor.querySelector('[data-add-person]').addEventListener('click', e => { opener = e.currentTarget; dialog.showModal(); search.elements.q.focus(); load(); });
  dialog.querySelector('[data-personnel-close]').addEventListener('click', close);
  dialog.addEventListener('cancel', e => { e.preventDefault(); close(); });
  search.addEventListener('submit', e => { e.preventDefault(); load(); });
  form.addEventListener('submit', () => sync());
  root.querySelectorAll('[data-schedule-value]').forEach(cell => { const date = cell.querySelector('[type="date"]'), state = cell.querySelector('select'); date.addEventListener('change', () => { state.value = date.value ? 'VALUE' : 'UNSET'; }); state.addEventListener('change', () => { if (state.value !== 'VALUE') date.value = ''; }); });
  draw();
  }
  window.BdaProjectOperations={init};document.querySelectorAll('[data-project-registry]').forEach(init);
})();

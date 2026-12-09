(function () {
  'use strict';
  const normalize = value => String(value ?? '').normalize('NFKC').toLocaleLowerCase().replace(/\s+/g, '');
  function plan(fields, stage, query, selected) {
    const tokens = String(query ?? '').trim().split(/\s+/).filter(Boolean).map(normalize);
    const visible = fields.filter(field => (!stage || field.stage === stage) &&
      tokens.every(token => normalize([field.label, field.path, field.stageLabel, field.key].join(' ')).includes(token)));
    const current = fields.find(field => field.key === selected) || null;
    return { visible, current, retained: current && !visible.includes(current) ? current : null, value: current ? current.key : '' };
  }
  function init(root) {
    const select = root.querySelector('[data-field-select]');
    const stage = root.querySelector('[data-field-stage-filter]');
    const search = root.querySelector('[data-field-search]');
    const count = root.querySelector('[data-field-count]');
    const path = root.querySelector('[data-current-field-path]');
    const help = root.querySelector('[data-current-field-help]');
    const code = root.querySelector('[data-current-field-code]');
    if (!select || !stage || !search) return;
    const fields = [...select.querySelectorAll('optgroup[data-field-stage] option')].map(option => ({
      key: option.value, label: option.textContent, path: option.dataset.path || option.textContent,
      help: option.dataset.help || '', stage: option.parentElement.dataset.fieldStage,
      stageLabel: option.parentElement.label, option
    }));
    const storageKey = 'bda.word.fields.filter.' + root.dataset.fieldPickerKey;
    try {
      const state = JSON.parse(sessionStorage.getItem(storageKey) || 'null');
      if (state && [...stage.options].some(option => option.value === state.stage)) {
        stage.value = state.stage; search.value = String(state.query || '').slice(0, 150);
      }
    } catch (_) { /* Filtering works when browser storage is unavailable. */ }
    function describe(current) {
      path.textContent = current ? current.path : '선택한 입력 항목이 없습니다.';
      help.textContent = current ? current.help : '단계와 검색어로 항목을 찾은 후 선택하세요.';
      code.textContent = current ? current.key : '';
    }
    function render() {
      const result = plan(fields, stage.value, search.value, select.value);
      const fragment = document.createDocumentFragment();
      const placeholder = document.createElement('option');
      placeholder.value = '';
      placeholder.textContent = result.visible.length ? '출처와 항목을 확인해 선택하세요' : '일치하는 항목이 없습니다';
      fragment.appendChild(placeholder);
      let group = null;
      for (const field of result.visible) {
        if (!group || group.dataset.fieldStage !== field.stage) {
          group = document.createElement('optgroup'); group.label = field.stageLabel;
          group.dataset.fieldStage = field.stage; fragment.appendChild(group);
        }
        const option = field.option.cloneNode(true); option.selected = false;
        group.appendChild(option);
      }
      if (result.retained) {
        const retained = document.createElement('optgroup'); retained.label = '현재 선택 · 필터 범위 밖';
        const option = result.retained.option.cloneNode(true); option.selected = false;
        retained.appendChild(option); fragment.appendChild(retained);
      }
      select.replaceChildren(fragment); select.value = result.value;
      count.textContent = `검색 결과 ${result.visible.length}건 / 전체 ${fields.length}건` +
        (result.retained ? ' · 현재 선택 유지' : '');
      describe(result.current);
      try { sessionStorage.setItem(storageKey, JSON.stringify({stage: stage.value, query: search.value})); } catch (_) {}
    }
    stage.addEventListener('change', render);
    search.addEventListener('input', render);
    search.addEventListener('keydown', event => { if (event.key === 'Enter') event.preventDefault(); });
    select.addEventListener('change', render);
    root.querySelector('[data-clear-field-filter]').addEventListener('click', () => {
      stage.value = ''; search.value = ''; render(); search.focus();
    });
    render();
  }
  if (typeof module !== 'undefined' && module.exports) module.exports = {normalize, plan, init};
  if (typeof document !== 'undefined') document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('[data-word-field-picker]').forEach(init);
  });
})();

(() => {
  'use strict';
  const root = document.querySelector('[data-wp-embedded], [data-wp-saved]');
  if (!root || window.parent === window) return;
  const send = (type, extra = {}) => window.parent.postMessage({ type, templateId: root.dataset.templateId, targetKey: root.dataset.targetKey, ...extra }, window.location.origin);
  if (root.matches('[data-wp-saved]')) { send('BDA_WORD_MAPPING_SAVED'); return; }
  document.addEventListener('input', () => send('BDA_WORD_MAPPING_DIRTY'));
  document.addEventListener('change', () => send('BDA_WORD_MAPPING_DIRTY'));
  document.querySelectorAll('[data-wp-editor-cancel]').forEach(button => button.addEventListener('click', () => send('BDA_WORD_MAPPING_CLOSE')));
})();

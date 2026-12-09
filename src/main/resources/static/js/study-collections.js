(() => {
  'use strict';
  document.querySelectorAll('[data-open-collection]').forEach(button => button.addEventListener('click', () => {
    let dialog = document.querySelector('[data-collection-dialog]');
    if (!dialog) {
      dialog = document.createElement('dialog'); dialog.dataset.collectionDialog = '';
      dialog.className = 'study-collection-dialog';
      const close = document.createElement('button'); close.type = 'button'; close.className = 'secondary'; close.textContent = '닫기·입력 화면 유지';
      close.addEventListener('click', () => dialog.close());
      const frame = document.createElement('iframe'); frame.title = '과제 시약·기기 사용 목록';
      dialog.append(close, frame); document.body.append(dialog);
    }
    dialog.querySelector('iframe').src = button.dataset.openCollection; dialog.showModal();
  }));
  document.querySelector('[data-collection-done]')?.addEventListener('click', () => {
    if (window.parent !== window) window.parent.postMessage({type: 'bda-collection-close'}, location.origin);
    else history.back();
  });
  const editor = document.querySelector('.collection-workspace');
  if (editor && new URL(location.href).searchParams.has('saved') && window.parent !== window) {
    window.parent.postMessage({type: 'bda-collection-saved', documentId: editor.dataset.document}, location.origin);
  }
  window.addEventListener('message', event => {
    const dialog = document.querySelector('[data-collection-dialog]');
    if (event.origin !== location.origin || !dialog || event.source !== dialog.querySelector('iframe')?.contentWindow) return;
    if (event.data?.type === 'bda-collection-close') dialog.close();
    if (event.data?.type === 'bda-collection-saved') {
      const notice = document.querySelector('[data-outline-status]');
      if (notice) notice.textContent = '과제 사용 목록을 저장했습니다. 입력 중인 내용은 유지됩니다. 문서 개정이 변경되었으므로 미저장 내용을 확인한 뒤 새로고침하고 새 입력 기준을 만드세요.';
    }
  });
})();

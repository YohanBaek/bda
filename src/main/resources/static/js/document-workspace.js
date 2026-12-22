(() => {
  'use strict';
  const dialog = document.querySelector('[data-registration-dialog]');
  if (!dialog) return;
  const opener = document.querySelector('[data-open-registration]');
  let dirty = false;
  const open = () => { if (!dialog.open) dialog.showModal(); };
  const close = () => {
    if (dialog.querySelector('form[aria-busy="true"]')) return;
    if (dirty && !confirm('등록하지 않은 입력을 유지한 채 닫을까요? 다시 열면 이어서 입력할 수 있습니다.')) return;
    dialog.close(); opener?.focus({preventScroll:true});
  };
  opener?.addEventListener('click',open);
  dialog.querySelector('[data-close-registration]').addEventListener('click',close);
  dialog.addEventListener('cancel',e=>{e.preventDefault();close();});
  dialog.addEventListener('input',()=>dirty=true);
  dialog.addEventListener('change',()=>dirty=true);
  document.addEventListener('bda:form-saved',e=>{if(dialog.contains(e.detail.form))dirty=false;});
  window.addEventListener('beforeunload',e=>{if(dirty&&!dialog.querySelector('form[aria-busy="true"]'))e.preventDefault();});
  if(new URL(location.href).searchParams.has('register'))open();
})();

/* Read-only section audit dialog; independent of editor navigation and unsaved forms. */
(() => {
  const dialog=document.querySelector('[data-audit-dialog]');if(!dialog)return;
  const content=dialog.querySelector('[data-audit-content]');let controller,trigger;
  async function load(url,button){
    controller?.abort();controller=new AbortController();const active=controller;
    if(button)trigger=button;
    if(!dialog.open)dialog.showModal();
    content.textContent='변경 이력을 불러오는 중입니다…';content.setAttribute('aria-busy','true');
    try{
      const response=await fetch(url,{credentials:'same-origin',headers:{Accept:'text/html'},signal:active.signal});
      const html=new DOMParser().parseFromString(await response.text(),'text/html');
      if(active!==controller)return;
      if(!response.ok)throw Error(html.querySelector('.form-errors')?.textContent.trim()||'변경 이력을 조회할 수 없습니다.');
      const section=html.querySelector('[data-section-audit]');
      if(!section)throw Error('로그인 상태와 조회 권한을 확인한 후 다시 시도하세요.');
      content.replaceChildren(section);content.scrollTop=0;
    }catch(error){if(error.name!=='AbortError' && active===controller)content.textContent=error.message;}
    finally{if(active===controller)content.setAttribute('aria-busy','false');}
  }
  document.addEventListener('click',event=>{
    const open=event.target.closest('[data-section-audit-url]');
    if(open){event.preventDefault();void load(open.dataset.sectionAuditUrl,open);return;}
    const page=event.target.closest('[data-audit-page]');
    if(page && dialog.contains(page)){event.preventDefault();if(!page.disabled)void load(page.dataset.auditPage);return;}
    if(event.target.closest('[data-audit-close]'))dialog.close();
  });
  dialog.addEventListener('close',()=>{controller?.abort();controller=null;trigger?.focus({preventScroll:true});});
})();

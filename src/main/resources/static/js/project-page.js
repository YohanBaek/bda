(function(){'use strict';
  const root=document.querySelector('[data-project-tabs]');if(!root)return;
  root.querySelectorAll('[data-template-input-select]').forEach(select=>{const update=()=>{const option=select.selectedOptions[0];select.form.querySelectorAll('[data-document-payload-field]').forEach(label=>{const needed=option?.dataset[label.dataset.documentPayloadField==='purpose'?'purposeInput':'scopeInput']==='true';label.hidden=!needed;label.querySelectorAll('textarea').forEach(input=>input.disabled=!needed);});};select.addEventListener('change',update);update();});
  const tabs=[...root.querySelectorAll('[data-project-tab]')],panels=[...root.querySelectorAll('[data-project-panel]')];
  function select(tab,writeUrl){
    if(!tabs.some(t=>t.dataset.projectTab===tab))return;
    tabs.forEach(t=>{const active=t.dataset.projectTab===tab;t.setAttribute('aria-selected',String(active));t.tabIndex=active?0:-1;});
    panels.forEach(p=>p.hidden=p.dataset.projectPanel!==tab);
    if(tab==='resources'){const frame=root.querySelector('[data-project-resource-frame]');if(frame&&!frame.getAttribute('src'))frame.src=frame.dataset.resourceSrc;}
    if(writeUrl){const url=new URL(location.href);url.searchParams.set('tab',tab);history.replaceState(null,'',url);}
  }
  tabs.forEach((tab,index)=>{tab.addEventListener('click',()=>select(tab.dataset.projectTab,true));tab.addEventListener('keydown',event=>{let next=index;if(event.key==='ArrowRight')next=(index+1)%tabs.length;else if(event.key==='ArrowLeft')next=(index+tabs.length-1)%tabs.length;else if(event.key==='Home')next=0;else if(event.key==='End')next=tabs.length-1;else return;event.preventDefault();tabs[next].focus({preventScroll:true});select(tabs[next].dataset.projectTab,true);});});
  select(tabs.find(t=>t.getAttribute('aria-selected')==='true')?.dataset.projectTab,false);
  root.querySelectorAll('[data-open-number-dialog]').forEach(button=>button.addEventListener('click',()=>root.querySelector(`[data-number-dialog="${button.dataset.openNumberDialog}"]`)?.showModal()));
  root.querySelectorAll('[data-close-number-dialog]').forEach(button=>button.addEventListener('click',()=>button.closest('dialog').close()));
  const frame=root.querySelector('[data-project-resource-frame]');
  window.addEventListener('message',event=>{if(!frame||event.origin!==location.origin||event.source!==frame.contentWindow)return;if(event.data?.type==='bda-collection-saved'){const notice=root.querySelector('[data-resource-status]');if(notice)notice.textContent='저장했습니다. 다른 탭의 입력값은 유지됩니다. 문서 개정이 변경되었으므로 미저장 내용을 확인한 뒤 새로고침하세요.';}});
})();

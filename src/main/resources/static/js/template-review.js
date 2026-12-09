(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;if(root?.document)api.install(root);})(typeof window!=='undefined'?window:null,function(){
  'use strict';
  function matches(text,query){return String(text||'').normalize('NFC').toLocaleLowerCase().includes(String(query||'').normalize('NFC').trim().toLocaleLowerCase());}
  function install(win){const page=win.document.querySelector('[data-template-review]');if(!page)return;const doc=win.document;let dirty=false,saving=false;
    page.addEventListener('input',e=>{if(e.target.closest('form[method="post"]'))dirty=true;});
    page.addEventListener('change',e=>{if(e.target.closest('form[method="post"]'))dirty=true;});
    page.addEventListener('submit',async e=>{
      const form=e.target;if(!form.matches('form[method="post"]'))return;e.preventDefault();if(saving||!form.reportValidity())return;
      saving=true;const buttons=Array.from(form.querySelectorAll('button'));const enabled=buttons.map(b=>b.disabled);buttons.forEach(b=>b.disabled=true);
      try{
        const headers={Accept:'text/html, application/json;q=0.9','X-BDA-Native-Form':'1'};const csrf=doc.querySelector('meta[name="_csrf"]'),csrfName=doc.querySelector('meta[name="_csrf_header"]');if(csrf?.content&&csrfName?.content)headers[csrfName.content]=csrf.content;
        const values=new win.FormData(form),body=form.enctype==='multipart/form-data'?values:new win.URLSearchParams(values);
        const response=await win.fetch(form.action,{method:'POST',body,headers,credentials:'same-origin'});
        if(!response.ok||response.headers.get('X-BDA-Error')==='true'){dirty=true;return;}
        const destination=response.headers.get('X-BDA-Redirect')||(response.redirected?response.url:'');
        const next=new URL(destination||win.location.href,win.location.href);
        if(!destination||next.origin!==win.location.origin)throw new Error('저장 결과를 확인하지 못했습니다. 입력을 유지했습니다. 처리 결과 확인 후 다시 시도하세요.');
        try{win.sessionStorage.setItem('bda.review.return.'+page.dataset.templateId+':'+page.dataset.tab,JSON.stringify({x:win.scrollX,y:win.scrollY,list:page.querySelector('.review-occurrences')?.scrollTop||0}));}catch{}
        dirty=false;win.location.assign(next.href);
      }catch(error){dirty=true;win.BdaErrors?.report?.(error.message||'저장 응답을 확인하지 못했습니다. 입력 내용은 유지됩니다.');}
      finally{saving=false;buttons.forEach((b,i)=>b.disabled=enabled[i]);}
    });
    win.addEventListener('beforeunload',e=>{if(dirty&&!saving){e.preventDefault();e.returnValue='';}});
    // Let the common error layer own all POST saves and preserve the form on rejection.
    const fields=page.querySelector('[data-review-fields]'),search=page.querySelector('[data-field-search]');
    function detail(){if(!fields)return;const option=fields.selectedOptions[0];for(const target of page.querySelectorAll('[data-detail]'))target.textContent=option?.dataset[target.dataset.detail]||'미지정';}
    fields?.addEventListener('change',detail);detail();
    search?.addEventListener('input',()=>{for(const option of fields.options){if(!option.value)continue;option.hidden=!matches(option.textContent+' '+Object.values(option.dataset).join(' '),search.value)&&!option.selected;}});
    const tabs=Array.from(page.querySelectorAll('[role="tab"]'));
    tabs.forEach((tab,i)=>tab.addEventListener('keydown',e=>{let n=i;if(e.key==='ArrowRight')n=(i+1)%tabs.length;else if(e.key==='ArrowLeft')n=(i+tabs.length-1)%tabs.length;else if(e.key==='Home')n=0;else if(e.key==='End')n=tabs.length-1;else return;e.preventDefault();tabs[n].focus();if(!dirty||win.confirm('저장하지 않은 입력이 있습니다. 선택한 탭으로 이동할까요?')){dirty=false;tabs[n].click();}}));
    const help=page.querySelector('[data-review-help]'),dialog=page.querySelector('[data-review-help-dialog]');help?.addEventListener('click',()=>dialog.showModal());dialog?.addEventListener('close',()=>help.focus({preventScroll:true}));
    const locationDialog=page.querySelector('[data-finding-dialog]');let sourceButton;
    page.addEventListener('click',async e=>{const button=e.target.closest('[data-finding-location]');if(!button)return;sourceButton=button;button.disabled=true;try{const response=await win.fetch(button.dataset.findingLocation,{headers:{Accept:'application/json'},cache:'no-store'});if(!response.ok)return;const value=await response.json();page.querySelector('[data-finding-anchor]').textContent=value.part+' · '+value.anchor;const fragment=page.querySelector('[data-finding-fragment]'),mark=doc.createElement('mark');mark.textContent=value.token;fragment.replaceChildren(doc.createTextNode(value.before),mark,doc.createTextNode(value.after));locationDialog.showModal();}catch{win.BdaErrors?.report?.('원본 위치를 확인하지 못했습니다. 분류 입력은 유지했습니다.');}finally{button.disabled=false;}});
    locationDialog?.addEventListener('close',()=>sourceButton?.focus({preventScroll:true}));
    try{const key='bda.review.return.'+page.dataset.templateId+':'+page.dataset.tab,position=JSON.parse(win.sessionStorage.getItem(key)||'null');win.sessionStorage.removeItem(key);if(position)win.requestAnimationFrame(()=>{win.scrollTo(Number(position.x)||0,Number(position.y)||0);const list=page.querySelector('.review-occurrences');if(list)list.scrollTop=Number(position.list)||0;});}catch{}
  }
  return {matches,install};
});

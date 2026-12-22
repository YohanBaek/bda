(function(){
 'use strict';
 function allowed(url,origin){try{const u=new URL(url,origin);return u.origin===origin&&/^\/studies\/(?:documents\/[^/]+\/(?:inline-panel|requests|project-panel)|[^/]+\/mvr\/(?:requests|plan-data(?:\/[A-Za-z0-9-]+)?))$/.test(u.pathname);}catch(_){return false;}}
 function panelKey(url,origin){const key=new URL(url,origin);key.searchParams.delete('q');key.searchParams.sort();key.hash='';return key.href;}
 function restorationInput(inputs,value){return inputs.find(e=>e.type==='checkbox'&&e.value===value.value)||inputs.find(e=>e.type!=='checkbox');}
 if(typeof module!=='undefined')module.exports={allowed,panelKey,restorationInput};
 if(typeof document==='undefined')return;
 const dialog=document.querySelector('[data-document-inline]');if(!dialog)return;
 const body=dialog.querySelector('[data-inline-body]'),status=dialog.querySelector('[data-inline-status]');
 const draftKey=url=>panelKey(url,location.origin);
 let opener=null,current='',busy=false,dirty=false,updated=false,serverRevision=null,serverCurrent=null;const drafts=new Map();
 const snapshot=()=>[...body.querySelectorAll('input:not([type=hidden]),select,textarea')].filter(e=>e.name).map(e=>({name:e.name,value:e.value,checked:e.checked,label:e.tagName==='SELECT'?e.selectedOptions[0]?.textContent:''}));
 function remember(){if(current&&dirty)drafts.set(draftKey(current),snapshot());}
 async function load(url,restore=true){if(busy)return;const absolute=new URL(url,location.origin);if(!allowed(absolute.href,location.origin))return;
  remember();busy=true;status.textContent='패널 내용을 조회하고 있습니다.';
  try{const response=await fetch(absolute,{headers:{Accept:'text/html'}});const page=new DOMParser().parseFromString(await response.text(),'text/html');if(!response.ok)throw new Error(page.querySelector('.form-errors')?.textContent.trim()||'권한·대상 상태를 확인하고 다시 시도하세요.');const content=page.querySelector('[data-inline-content]');if(!content)throw new Error('조회 응답을 확인하지 못했습니다. 입력 내용은 유지했습니다.');body.replaceChildren(content);const registry=body.querySelector('[data-project-registry]');if(registry){dialog.querySelector('#inline-title').textContent='과제 공통정보·담당자·일정';window.BdaProjectRegistry?.init(registry);window.BdaProjectOperations?.init(registry);}current=absolute.href;dirty=false;
   const prior=restore?drafts.get(draftKey(current)):null;if(prior){for(const value of prior){const matches=[...body.querySelectorAll(`[name="${CSS.escape(value.name)}"]`)];const input=restorationInput(matches,value);if(input){if(input.tagName==='SELECT'&&value.value&&![...input.options].some(o=>o.value===value.value))input.add(new Option((value.label||'현재 선택')+' (검색 범위 밖)',value.value));if(input.type==='checkbox')input.checked=value.checked;else input.value=value.value;}}dirty=true;}
   status.textContent='문서의 다른 입력 내용은 유지됩니다.';body.querySelector('input:not([type=hidden]),select,textarea,button,a')?.focus({preventScroll:true});
  }catch(e){status.textContent=e.message;}finally{busy=false;}
 }
 function close(){if(busy){status.textContent='요청 처리가 끝난 뒤 닫으세요.';return;}if(dirty&&!confirm('패널에서 아직 적용하지 않은 입력이 있습니다. 닫을까요?'))return;dialog.close();opener?.focus({preventScroll:true});if(updated)document.dispatchEvent(new CustomEvent('bda:inline-saved',{detail:{field:opener?.closest('[data-field-key]')?.dataset.fieldKey||'',href:opener?.href||'',revision:serverRevision,current:serverCurrent}}));drafts.clear();}
 document.addEventListener('click',event=>{const link=event.target.closest('[data-inline-open]');if(!link)return;event.preventDefault();const permission=new CustomEvent('bda:before-inline-open',{cancelable:true,detail:{href:link.href}});if(!document.dispatchEvent(permission))return;opener=link;dialog.querySelector('#inline-title').textContent=link.textContent.trim()||'문서 선택·확인';updated=false;serverRevision=null;serverCurrent=null;dirty=false;drafts.clear();current='';body.replaceChildren();dialog.showModal();void load(link.href);});
 dialog.querySelector('[data-inline-close]').addEventListener('click',close);dialog.addEventListener('cancel',event=>{event.preventDefault();close();});
 body.addEventListener('input',()=>dirty=true);body.addEventListener('change',()=>dirty=true);
 body.addEventListener('click',event=>{const link=event.target.closest('[data-inline-link]');if(link){event.preventDefault();void load(link.href);return;}if(event.target.closest('[data-inline-search]')){const url=new URL(current);url.searchParams.set('q',body.querySelector('[data-inline-query]').value);void load(url.href);}});
 body.addEventListener('submit',async event=>{const form=event.target;if(!form.matches('[data-inline-form]'))return;event.preventDefault();if(busy||!form.reportValidity())return;if(!allowed(form.action,location.origin))return;
  busy=true;status.textContent='처리 중입니다. 완료 응답을 기다려 주세요.';const button=form.querySelector('button[type=submit],button.primary');if(button)button.disabled=true;
  try{const response=await fetch(form.action,{method:'POST',headers:{Accept:'application/json'},body:new URLSearchParams(new FormData(form))});const result=await response.json().catch(()=>{throw new Error('응답을 확인하지 못했습니다. 입력은 유지했습니다. 처리 결과를 확인한 뒤 재시도하세요.');});if(!response.ok)throw new Error(result.message||'저장하지 못했습니다.');dirty=false;drafts.delete(draftKey(current));if(result.saved||result.requestId)updated=true;status.textContent=result.message;
   if(Number.isSafeInteger(result.revision)&&result.saved){serverRevision=result.revision;serverCurrent=result.current||null;}
   if(result.nextUrl){const url=new URL(result.nextUrl,location.origin);if(!allowed(url.href,location.origin))throw new Error('다음 패널 경로를 확인하지 못했습니다.');busy=false;await load(url.href,false);status.textContent=result.message;}
   else if(result.next){const url=new URL(form.action);url.searchParams.set('kind',result.next);const role=form.elements.namedItem('role')?.value;if(role)url.searchParams.set('role',role);if(result.resourceId)url.searchParams.set('resourceId',result.resourceId);busy=false;await load(url.href);status.textContent=result.message;}
   else if(result.saved){busy=false;await load(current,false);status.textContent=result.message;}
   else if(result.requestId){form.querySelector('textarea').value='';}
  }catch(e){status.textContent=e.message;dirty=true;}finally{busy=false;if(button?.isConnected)button.disabled=false;}
 });
})();

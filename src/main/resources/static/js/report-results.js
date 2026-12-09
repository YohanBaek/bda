(function(){
 'use strict';
 function pick(state,kind,sheet,address){
  if(!/^[A-Z]{1,3}[1-9][0-9]{0,4}$/.test(address))return {...state,error:'셀 주소를 확인하세요.'};
  if(kind==='studyCell')return {...state,studySheet:sheet,studyCell:address,next:undefined};
  if(kind==='rangeStart')return {...state,dataSheet:sheet,start:address,startSheet:sheet,range:address,next:'rangeEnd'};
  if(state.start&&state.startSheet!==sheet)return {...state,error:'영역 시작과 끝은 같은 시트에서 선택하세요.'};
  return {...state,dataSheet:sheet,range:state.start?state.start+':'+address:address,next:undefined};
 }
 if(typeof module!=='undefined')module.exports={pick};
 const root=typeof document==='undefined'?null:document.querySelector('[data-result-workbench]');if(!root)return;
 const form=root.querySelector('[data-result-profile]'),status=root.querySelector('[data-result-status]');if(!form)return;
 let picking='studyCell',selection={},busy=false;
 root.querySelectorAll('[data-pick]').forEach(button=>button.addEventListener('click',()=>{picking=button.dataset.pick;status.textContent='왼쪽 미리보기에서 지정할 셀을 선택하세요.';}));
 root.addEventListener('click',event=>{const button=event.target.closest('[data-result-cell]');if(!button)return;const sheet=root.querySelector('[data-result-grid]').dataset.sheet,address=button.dataset.address;const next=pick(selection,picking,sheet,address);if(next.error){status.textContent=next.error;window.BdaErrors?.report?.(next.error);return;}selection=next;for(const [name,key]of [['studySheet','studySheet'],['studyCell','studyCell'],['sheet','dataSheet'],['range','range']])if(next[key])form.elements.namedItem(name).value=next[key];if(next.next)picking=next.next;status.textContent=sheet+'!'+address+' 위치를 선택했습니다. 검사 전 항목·영역을 확인하세요.';});
 const kind=form.querySelector('[data-result-kind]'),columns=form.querySelector('[data-result-columns]');const toggle=()=>{columns.disabled=kind.value==='SCALAR_TEXT_V1';columns.hidden=columns.disabled;};kind.addEventListener('change',toggle);toggle();
 root.querySelector('[data-grid-query]').addEventListener('submit',async event=>{event.preventDefault();if(busy)return;busy=true;const url=new URL(location.href);for(const [key,value]of new FormData(event.target))url.searchParams.set(key,value);status.textContent='원본 시트를 조회하고 있습니다.';try{const response=await fetch(url,{headers:{Accept:'text/html'}});if(!response.ok)throw new Error('시트를 조회하지 못했습니다. 입력한 프로필은 유지했습니다.');const page=new DOMParser().parseFromString(await response.text(),'text/html'),grid=page.querySelector('[data-result-grid]');if(!grid)throw new Error('시트 조회 응답을 확인하지 못했습니다.');root.querySelector('[data-result-grid]').replaceWith(grid);history.replaceState({},'',url);status.textContent='시트를 조회했습니다. 오른쪽 선택·입력값은 유지했습니다.';}catch(e){status.textContent=e.message;window.BdaErrors?.report?.(e.message);}finally{busy=false;}});
})();

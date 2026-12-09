(function(){
 'use strict';
 if(typeof document==='undefined')return;
 document.querySelectorAll('[data-map-layer]').forEach(panel=>{
  const form=panel.querySelector('[data-map-form]');if(!form)return;
  panel.querySelectorAll('[data-map-edit]').forEach(button=>button.addEventListener('click',()=>{
   for(const [name,key] of [['targetField','target'],['sourceField','source'],['sheet','sheet'],['range','range'],['tag','tag']]){const input=form.elements.namedItem(name);if(input)input.value=button.dataset[key]||'';}
   const remove=form.elements.namedItem('remove');if(remove)remove.checked=false;
   for(const name of ['sourceField','sheet','range','tag']){const input=form.elements.namedItem(name);if(input)input.required=true;}
   form.querySelector('[data-map-status]').textContent='선택한 연결을 불러왔습니다. 수정 또는 삭제 여부와 사유를 확인하고 저장하세요.';
   form.elements.namedItem('targetField').focus({preventScroll:true});
  }));
  form.querySelector('[data-map-remove]')?.addEventListener('change',event=>{
   for(const name of ['sourceField','sheet','range','tag']){const input=form.elements.namedItem(name);if(input)input.required=!event.target.checked;}
  });
 });
})();

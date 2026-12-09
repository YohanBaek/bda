(() => {
  const page=document.querySelector('[data-analysis-trial]');if(!page)return;
  function update(group){const state=group.querySelector('[data-condition-state]').value;for(const [selector,enabled] of [['[data-condition-value]',state==='VALUE'],['[data-condition-na]',state==='NOT_APPLICABLE']]){const label=group.querySelector(selector);if(!label)continue;label.hidden=!enabled;for(const field of label.querySelectorAll('input,select')){field.disabled=!enabled||Boolean(group.closest('fieldset')?.disabled);field.required=enabled;}}}
  page.querySelectorAll('[data-condition-group]').forEach(update);
  page.addEventListener('change',event=>{const group=event.target.closest('[data-condition-group]');if(group)update(group);});
})();

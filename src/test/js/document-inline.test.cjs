const test=require('node:test'),assert=require('node:assert/strict');
const {allowed,panelKey,restorationInput}=require('../../main/resources/static/js/document-inline.js');
test('only same-origin document panels and request endpoints can be loaded',()=>{
 const origin='http://localhost:8180';
 for(const path of ['/studies/documents/123/inline-panel?kind=CODE','/studies/documents/123/requests','/studies/documents/123/project-panel','/studies/123/mvr/requests'])assert.equal(allowed(path,origin),true);
 for(const path of ['https://example.test/studies/documents/123/requests','/admin/users','/studies/resolution-requests','javascript:alert(1)','/studies/documents/123/inline-panel/extra'])assert.equal(allowed(path,origin),false);
});
test('plan import panels stay on same-origin document routes',()=>{
 const origin='http://localhost:8180';
 for(const path of ['/studies/123/mvr/plan-data','/studies/123/mvr/plan-data/123-abc'])assert.equal(allowed(path,origin),true);
 for(const path of ['/studies/123/mvr/plan-data/a/extra','/studies/123/mvr/plan-data-history/a','https://other.test/studies/123/mvr/plan-data','/admin/document-mappings/report-fields'])assert.equal(allowed(path,origin),false);
});
test('repeated selection checkboxes restore by field identity without changing another field',()=>{
 const first={type:'checkbox',value:'planned.start'},second={type:'checkbox',value:'planned.end'};
 assert.equal(restorationInput([first,second],{value:'planned.end'}),second);
 assert.equal(restorationInput([first],{value:'missing'}),undefined);
 const text={type:'text',value:'draft'};assert.equal(restorationInput([text],{value:'other'}),text);
});
test('search changes preserve the same unsaved panel context without mixing roles',()=>{
 const origin='http://localhost:8180';
 assert.equal(panelKey('/studies/documents/1/inline-panel?kind=MASTER&role=REAGENT&q=acid',origin),panelKey('/studies/documents/1/inline-panel?q=salt&role=REAGENT&kind=MASTER',origin));
 assert.notEqual(panelKey('/studies/documents/1/inline-panel?kind=MASTER&role=REAGENT',origin),panelKey('/studies/documents/1/inline-panel?kind=MASTER&role=EQUIPMENT',origin));
});

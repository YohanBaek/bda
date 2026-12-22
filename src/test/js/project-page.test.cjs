const test=require('node:test'),assert=require('node:assert/strict'),vm=require('node:vm'),fs=require('node:fs'),path=require('node:path');
test('tabs preserve input and only load the resource frame on first selection',()=>{
 const make=name=>({dataset:{projectTab:name},attrs:{'aria-selected':String(name==='common')},listeners:{},setAttribute(k,v){this.attrs[k]=v;},getAttribute(k){return this.attrs[k];},addEventListener(k,f){this.listeners[k]=f;},focus(options){this.focusOptions=options;}});
 const tabs=['common','resources','document','report'].map(make),panels=tabs.map(t=>({dataset:{projectPanel:t.dataset.projectTab},hidden:false}));let loads=0,source='',receive;
 const frame={dataset:{resourceSrc:'/studies/documents/synthetic/resources'},contentWindow:{},getAttribute:()=>source,set src(value){source=value;loads++;}},notice={textContent:''},urls=[];
 const root={querySelectorAll:s=>s==='[data-project-tab]'?tabs:s==='[data-project-panel]'?panels:[],querySelector:s=>s==='[data-project-resource-frame]'?frame:s==='[data-resource-status]'?notice:null};
 const context={document:{querySelector:()=>root},location:{origin:'http://localhost:8180',href:'http://localhost:8180/studies/documents/synthetic'},window:{addEventListener:(type,handler)=>receive=handler},history:{replaceState:(a,b,url)=>urls.push(url.toString())},URL};
 vm.runInNewContext(fs.readFileSync(path.resolve(__dirname,'../../main/resources/static/js/project-page.js'),'utf8'),context);
 assert.equal(loads,0);tabs[1].listeners.click();assert.equal(loads,1);assert.equal(panels[1].hidden,false);tabs[0].listeners.click();tabs[1].listeners.click();assert.equal(loads,1);
 tabs[2].listeners.click();assert.equal(panels[2].hidden,false);assert.match(urls.at(-1),/tab=document/);tabs[2].listeners.keydown({key:'ArrowRight',preventDefault(){}});assert.equal(panels[3].hidden,false);assert.equal(tabs[3].focusOptions.preventScroll,true);
 receive({origin:'https://external.invalid',source:frame.contentWindow,data:{type:'bda-collection-saved'}});assert.equal(notice.textContent,'');receive({origin:context.location.origin,source:{},data:{type:'bda-collection-saved'}});assert.equal(notice.textContent,'');receive({origin:context.location.origin,source:frame.contentWindow,data:{type:'bda-collection-saved'}});assert.match(notice.textContent,/입력값은 유지/);
});
test('template-specific optional inputs keep their values while hidden',()=>{
 const textarea={disabled:false,value:'preserved draft value'},purpose={dataset:{documentPayloadField:'purpose'},hidden:false,querySelectorAll:()=>[textarea]},scope={dataset:{documentPayloadField:'validationScope'},hidden:false,querySelectorAll:()=>[]};
 const select={selectedOptions:[{dataset:{purposeInput:'false',scopeInput:'false'}}],form:{querySelectorAll:()=>[purpose,scope]},listeners:{},addEventListener(k,v){this.listeners[k]=v;}};
 const root={querySelectorAll:s=>s==='[data-template-input-select]'?[select]:[],querySelector:()=>null};
 const context={document:{querySelector:()=>root},window:{addEventListener(){}},location:{href:'http://localhost:8180/studies/documents/synthetic'},URL,history:{replaceState(){}}};
 vm.runInNewContext(fs.readFileSync(path.resolve(__dirname,'../../main/resources/static/js/project-page.js'),'utf8'),context);
 assert.equal(purpose.hidden,true);assert.equal(textarea.disabled,true);assert.equal(textarea.value,'preserved draft value');
 select.selectedOptions=[{dataset:{purposeInput:'true',scopeInput:'false'}}];select.listeners.change();assert.equal(purpose.hidden,false);assert.equal(textarea.disabled,false);assert.equal(scope.hidden,true);assert.equal(textarea.value,'preserved draft value');
});

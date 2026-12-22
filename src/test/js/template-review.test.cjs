const test=require('node:test'),assert=require('node:assert/strict');
const {install,progressView}=require('../../main/resources/static/js/template-review.js');
function element(extra={}){const listeners={};return Object.assign({hidden:false,disabled:false,addEventListener(name,fn){(listeners[name]??=[]).push(fn);},emit(name,event={}){return Promise.all((listeners[name]||[]).map(fn=>fn(event)));},focus(){this.focused=true;}},extra);}
function setup({confirmed=true,locked=true,sources=[],selected='saved',savedOutput=''}={}){
 const input=element({required:false,disabled:true}),reason=element({hidden:true,querySelector:()=>input});
 const fieldset=element({disabled:locked}),save=element({hidden:locked}),edit=element();
 const fields=element({value:selected,options:sources,replaceChildren(...options){this.options=options;}});
 Object.defineProperty(fields,'selectedOptions',{get:()=>[fields.options.find(option=>option.value===fields.value)||{dataset:{}}]});
 const search=element({value:''}),table=element({value:''}),count=element({hidden:true});
 const output=element({value:''}),picker=element({hidden:true});
 const outputColumn=element({dataset:{detail:'output'}});
 const mapping=element({dataset:{hasConfirmed:String(confirmed),savedField:confirmed?selected:'',savedOutput},elements:{mode:{value:'CONFIRM'}},querySelector:s=>({'[data-mapping-fields]':fieldset,'[data-mapping-reason]':reason,'[data-save-mapping]':save,'[data-edit-mapping]':edit}[s])});
 const page=element({dataset:{},querySelector:s=>({'[data-mapping-form]':mapping,'[data-review-fields]':fields,'[data-field-search]':search,'[data-source-table]':table,'[data-source-count]':count,'[data-code-output]':output,'[data-code-output-picker]':picker}[s]),querySelectorAll:s=>s==='[data-detail]'?[outputColumn]:[]});
 const win=element({document:{querySelector:s=>s==='[data-template-review]'?page:null},sessionStorage:{getItem:()=>null,removeItem(){}}});
 install(win);return {input,reason,fieldset,save,edit,fields,mapping,win,search,table,count,output,picker,outputColumn};
}
test('opening a confirmed mapping stays read-only until the reviewer chooses edit',()=>{
 const f=setup();assert.equal(f.fieldset.disabled,true);assert.equal(f.save.hidden,true);assert.equal(f.mapping.elements.mode.value,'CONFIRM');
 let prevented=false;f.win.emit('beforeunload',{preventDefault(){prevented=true;}});assert.equal(prevented,false);
 f.edit.emit('click');assert.equal(f.fieldset.disabled,false);assert.equal(f.save.hidden,false);assert.equal(f.reason.hidden,false);assert.equal(f.input.disabled,false);assert.equal(f.input.required,true);assert.equal(f.mapping.elements.mode.value,'UPDATE');assert.equal(f.fields.focused,true);
});
test('changing an existing partial group requires a reason while an initial connection does not',()=>{
 const partial=setup({locked:false});partial.fields.value='different';partial.fields.emit('change');assert.equal(partial.mapping.elements.mode.value,'UPDATE');assert.equal(partial.input.required,true);
 const initial=setup({confirmed:false,locked:false});initial.fields.value='new';initial.fields.emit('change');assert.equal(initial.mapping.elements.mode.value,'CONFIRM');assert.equal(initial.input.disabled,true);assert.equal(initial.reason.hidden,true);assert.equal(initial.save.hidden,false);
});

test('source search combines logical names, physical columns and a table filter', async () => {
 const choices = [
  { value:'', dataset:{} },
  { value:'analyte', dataset:{table:'bda_project',search:'분석물질 (Analyte) bda_project.analyte_name'} },
  { value:'projectNo', dataset:{table:'bda_project',search:'과제번호 bda_project.study_no'} },
  { value:'studyNo', dataset:{table:'bda_study',search:'과제번호 bda_study.study_no'} }
 ];
 const screen = setup({ sources:choices, selected:'analyte', locked:false });
 screen.search.value = '분석 물질';
 await screen.search.emit('input');
 assert.deepEqual(screen.fields.options.map(option=>option.value), ['', 'analyte']);
 screen.search.value = '과제번호 Study_No';
 screen.table.value = 'bda_study';
 await screen.table.emit('change');
 assert.deepEqual(screen.fields.options.map(option=>option.value), ['', 'analyte', 'studyNo']);
 assert.equal(screen.fields.value,'analyte');
 assert.equal(screen.count.textContent,'검색 결과 1개');
 screen.search.value = 'missing';
 await screen.search.emit('input');
 assert.equal(screen.count.textContent,'일치하는 입력 항목이 없습니다.');
 let submitted = true;
 await screen.search.emit('keydown',{key:'Enter',preventDefault:()=>{submitted=false;}});
 assert.equal(submitted,false);
});

test('changing only the code name column updates the join display and requires a reason', async () => {
 const choices = [
  { value:'', dataset:{} },
  { value:'species', dataset:{defaultOutput:'output_ko',outputTable:'bda_analysis_code_item_revision',outputOptions:'label_ko label_en output_ko output_en'} },
  { value:'analyte', dataset:{} }
 ];
 const screen = setup({ sources:choices, selected:'species', savedOutput:'label_en', locked:false });
 assert.equal(screen.output.value,'label_en');
 assert.equal(screen.outputColumn.textContent,'bda_analysis_code_item_revision.label_en');
 screen.output.value = 'label_ko';
 await screen.output.emit('change');
 assert.equal(screen.outputColumn.textContent,'bda_analysis_code_item_revision.label_ko');
 assert.equal(screen.mapping.elements.mode.value,'UPDATE');
 assert.equal(screen.input.required,true);
 screen.fields.value = 'analyte';
 await screen.fields.emit('change');
 assert.equal(screen.picker.hidden,true);
 assert.equal(screen.output.disabled,true);
});
test('progress reports real counts and never calls an uncommitted transaction saved',()=>{
 assert.match(progressView({state:'WAITING'}).label,/검증/);
 const active=progressView({state:'RUNNING',progress:{phase:'CONNECTING',processed:3,total:10}});assert.match(active.label,/10곳 중 3곳/);assert.match(active.label,/저장 전/);
 const commit=progressView({state:'RUNNING',progress:{phase:'COMMITTING',processed:10,total:10}});assert.match(commit.label,/저장하고/);assert.doesNotMatch(commit.label,/저장 완료/);
 assert.match(progressView({state:'COMPLETED',progress:{total:10,confirmed:7,unchanged:3}}).label,/새로 확정 7곳.*기존 확정 3곳/);
 assert.doesNotMatch(progressView({state:'FAILED',progress:{total:10,confirmed:7}}).label,/확정 7/);
});
function progressFixture(reviewAction) {
 const timers = new Map(), intervals = new Map(), requests = [], attributes = new Map();
 const phase = {textContent: ''}, bar = {removeAttribute(key) { delete this[key]; }}, elapsed = {};
 const panel = {hidden: true, dataset: {}, querySelector: key => ({
   '[data-progress-phase]': phase, '[data-progress-elapsed]': elapsed, progress: bar
 }[key])};
 const button = {type: 'submit', disabled: false, textContent: '저장'};
 const reason = '검증 요청';
 const action = `/admin/document-templates/template/review/${reviewAction}`;
 const form = {
   action, dataset: {reviewAction, progressUrl: action + '/progress'}, values: {revision: '1', reason},
   matches: () => true, reportValidity: () => true, querySelectorAll: () => [button],
   setAttribute: (key, value) => attributes.set(key, value), removeAttribute: key => attributes.delete(key)
 };
 const page = element({dataset: {templateId: 'template', tab: 'versions'}, querySelector: () => null, querySelectorAll: () => []});
 let sequence = 0, tokenSequence = 0, resolvePost, pollResponse, destination;
 const win = element({
   document: {querySelector: key => key === '[data-template-review]' ? page : null, getElementById: id => id === `review-${reviewAction}-progress` ? panel : null},
   crypto: {randomUUID: () => `00000000-0000-4000-8000-${String(++tokenSequence).padStart(12, '0')}`},
   AbortController, FormData: class extends Map {constructor(target) {super(Object.entries(target.values));}}, URLSearchParams,
   location: {href: 'http://localhost:8180/admin/document-templates', origin: 'http://localhost:8180', assign(url) {destination = url;}},
   sessionStorage: {getItem: () => null, removeItem() {}, setItem() {}},
   setTimeout(fn) { const id = ++sequence; timers.set(id, fn); return id; },
   setInterval(fn) { const id = ++sequence; intervals.set(id, fn); return id; },
   clearTimeout: id => timers.delete(id), clearInterval: id => intervals.delete(id),
   fetch(url, options) {
     requests.push({url, options});
     if (options.method === 'POST') return new Promise(resolve => { resolvePost = resolve; });
     return Promise.resolve(pollResponse);
   }
 });
 install(win);
 return {
   form, reason, button, panel, phase, bar, requests, attributes, timers, intervals,
   submit: () => page.emit('submit', {target: form, preventDefault() {}}),
   async poll(response) {
     pollResponse = response;
     const [id, run] = [...timers][0];
     timers.delete(id);
     await run();
   },
   settle: response => resolvePost(response),
   get destination() { return destination; }
 };
}
const pollView = (phase, processed, total) => ({ok: true, json: async () => ({state: 'RUNNING', progress: {phase, processed, total}})});

test('automatic mapping shares the progress panel and shows actual position counts', async () => {
 const screen = progressFixture('auto-confirm');
 const submit = screen.submit();
 await screen.poll(pollView('CONNECTING', 2, 8));
 assert.match(screen.phase.textContent, /8곳 중 2곳/);
 assert.equal(screen.bar.value, 2);
 screen.settle({ok: false});
 await submit;
 assert.equal(screen.timers.size, 0);
 assert.equal(screen.intervals.size, 0);
});

test('compile polls its own request, preserves the reason on failure, and supports a fresh retry', async () => {
 const screen = progressFixture('compile');
 const first = screen.submit();
 const token = screen.requests[0].options.body.get('progressToken');
 assert.equal(screen.panel.hidden, false);
 assert.equal(screen.attributes.get('aria-busy'), 'true');
 assert.equal(screen.button.disabled, true);
 assert.match(screen.phase.textContent, /템플릿 원본/);
 await screen.submit();
 assert.equal(screen.requests.length, 1);

 await screen.poll({ok: false});
 assert.match(screen.phase.textContent, /저장 응답을 기다리고/);
 assert.equal(screen.button.disabled, true);
 await screen.poll(pollView('CHECKING_MAPPINGS', 2, 8));
 const lookup = screen.requests.at(-1);
 assert.equal(lookup.url, `${screen.form.dataset.progressUrl}/${token}`);
 assert.equal(lookup.options.cache, 'no-store');
 assert.equal(lookup.options.bdaInlineError, true);
 assert.equal(screen.bar.max, 8);
 assert.equal(screen.bar.value, 2);
 await screen.poll(pollView('COMPILING', 8, 8));
 assert.match(screen.phase.textContent, /생성하고/);
 assert.equal(screen.bar.value, undefined);
 await screen.poll(pollView('COMMITTING', 8, 8));
 assert.match(screen.phase.textContent, /저장하고/);
 assert.equal(screen.button.disabled, true);

 screen.settle({ok: false});
 await first;
 assert.equal(screen.panel.dataset.state, 'FAILED');
 assert.equal(screen.bar.hidden, true);
 assert.equal(screen.button.disabled, false);
 assert.equal(screen.form.values.reason, screen.reason);
 assert.equal(screen.destination, undefined);
 assert.equal(screen.timers.size, 0);
 assert.equal(screen.intervals.size, 0);
 assert.equal(lookup.options.signal.aborted, true);

 const second = screen.submit();
 assert.notEqual(screen.requests.at(-1).options.body.get('progressToken'), token);
 screen.settle({ok: true, headers: new Headers({'X-BDA-Redirect': '/admin/document-templates?tab=versions&saved'})});
 await second;
 assert.equal(screen.panel.dataset.state, 'COMPLETED');
 assert.match(screen.destination, /tab=versions&saved$/);
 assert.equal(screen.timers.size, 0);
});

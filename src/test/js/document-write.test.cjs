const test = require('node:test');
const assert = require('node:assert/strict');
const {outcome, createSaver} = require('../../main/resources/static/js/document-write.js');

test('save responses map to saved, conflict and refused states', () => {
  assert.deepEqual(outcome(200, {saved: true, revision: 4}).kind, 'saved');
  assert.equal(outcome(200, {saved: true, revision: 4}).revision, 4);
  assert.equal(outcome(200, {saved: false, revision: 3}).message, '변경 없음');
  assert.equal(outcome(409, {message: '다른 변경이 있습니다.'}).kind, 'conflict');
  assert.match(outcome(409, {}).message, /입력은 유지/);
  assert.equal(outcome(422, {message: '날짜 형식을 확인하세요.'}).message, '날짜 형식을 확인하세요.');
  assert.equal(outcome(403, {}).kind, 'denied');
  assert.equal(outcome(500, {}).kind, 'error');
});

test('saves run one at a time and carry the new revision forward', async () => {
  const sent = [];
  const results = [];
  let release;
  const first = new Promise(resolve => { release = resolve; });
  const send = async (form, revision) => {
    sent.push([form, revision]);
    if (form === 'a') await first;
    return [200, {saved: true, revision: revision + 1}];
  };
  const saver = createSaver(send, (form, result) => results.push([form, result.revision]));
  saver.setRevision(7);
  saver.request('a');
  saver.request('b');
  assert.deepEqual(sent, [['a', 7]]);
  release();
  await new Promise(resolve => setTimeout(resolve, 0));
  await new Promise(resolve => setTimeout(resolve, 0));
  assert.deepEqual(sent, [['a', 7], ['b', 8]]);
  assert.deepEqual(results, [['a', 8], ['b', 9]]);
  assert.equal(saver.revision(), 9);
});

test('a conflict stops further autosaves so nothing overwrites newer work', async () => {
  const sent = [];
  const send = async (form, revision) => {
    sent.push(form);
    return form === 'a' ? [409, {message: '다른 변경이 있습니다.'}] : [200, {saved: true, revision: revision + 1}];
  };
  const results = [];
  const saver = createSaver(send, (form, result) => results.push(result.kind));
  saver.setRevision(1);
  saver.request('a');
  saver.request('b');
  await new Promise(resolve => setTimeout(resolve, 0));
  await new Promise(resolve => setTimeout(resolve, 0));
  assert.deepEqual(sent, ['a']);
  assert.deepEqual(results, ['conflict']);
  assert.equal(saver.blocked(), true);
});

test('a saved inline panel reloads only when no typing is waiting or failed', () => {
  const {canReload} = require('../../main/resources/static/js/document-write.js');
  assert.equal(canReload(['saved', undefined]), true);
  assert.equal(canReload(['saved', 'pending']), false);
  assert.equal(canReload(['error']), false);
});

test('unfinished units and subsequent edits wait locally for required input', () => {
  const {readiness,signature,AUTO_SAVE_DELAY_MS}=require('../../main/resources/static/js/document-write.js');
  const data={state:'VALUE',value:'100',type:'DECIMAL',unitCode:'',reasonRequired:false,reason:'',naReason:''};
  assert.equal(readiness(data).field,'unitCode');assert.equal(readiness({...data,unitCode:'uL'}),null);
  assert.equal(readiness({...data,type:'TEXT',reasonRequired:true}).field,'reason');
  assert.equal(readiness({...data,value:''}).field,'value');assert.equal(readiness({...data,state:'NOT_APPLICABLE'}).field,'naReason');
  assert.equal(signature(data),signature({...data,reason:'Only the reason was typed'}));assert.equal(AUTO_SAVE_DELAY_MS,2500);
  assert.equal(outcome(0,{deferred:true,message:'단위를 선택하세요',field:'unitCode'}).kind,'pending');
});

test('manual save waits for the serialized queue to finish',async()=>{
  let release;const gate=new Promise(resolve=>release=resolve);const saver=createSaver(async(form,rev)=>{await gate;return[200,{saved:true,revision:rev+1}];},()=>{});
  saver.setRevision(1);saver.request('a');saver.request('b');let idle=false;const done=saver.whenIdle().then(()=>idle=true);
  await Promise.resolve();assert.equal(idle,false);release();await done;assert.equal(idle,true);assert.equal(saver.revision(),3);
});

function writingUi({value='',state='UNSET',type='TEXT',unitCode='',existing=false,submittedRevision}={}){
  const vm=require('node:vm'),fs=require('node:fs');let focused='',scrolls=0,seq=0;
  const calls=[],pending=new Map(),events={},pageEvents={},messages=[];
  const node=value=>({value,textContent:'',hidden:false,setAttribute(){},focus(){}});
  const controls={fieldKey:node(type==='DECIMAL'?'phase1.assay_volume':'phase1.regression'),valueState:node(state),value:node(value),unitCode:node(unitCode),naReason:node(''),reason:node(''),revision:node('1')};
  Object.entries(controls).forEach(([name,c])=>{c.name=name;c.focus=()=>focused=name;});
  const fieldStatus=node(''),reasonLabel=node(''),chip=node(''),status=node(''),revision=node('');
  const form={dataset:{reasonRequired:String(existing),valueType:type,fieldLabel:'시험 입력'},addEventListener:(name,fn)=>events[name]=fn,scrollIntoView:()=>scrolls++,querySelector(selector){
    const match=selector.match(/\[name=(?:"([^"]+)"|([^\]]+))\]/);if(match)return controls[match[1]||match[2]]||null;
    return selector==='[data-field-status]'?fieldStatus:selector==='[data-write-reason-label]'?reasonLabel:selector==='[data-write-revision-input]'?controls.revision:null;
  }};
  const unitText=node(''),unitCurrent=node(''),unitMessage=node(''),unitChip=node('');unitCurrent.hidden=true;
  const article={dataset:{writeSource:controls.fieldKey.value},querySelector:s=>s==='[data-write-state]'?chip:null};
  const derived={dataset:{writeSource:controls.fieldKey.value,writeOutputPart:'UNIT'},querySelector:s=>s==='[data-write-readonly-current]'?unitCurrent:s==='[data-write-readonly-value]'?unitText:s==='[data-write-readonly-message]'?unitMessage:s==='[data-write-state]'?unitChip:null};
  const saveAll={disabled:false,addEventListener:(name,fn)=>saveAll[name]=fn};
  const review={revision:node('1'),notice:{hidden:true},resubmit:{hidden:true},approve:{hidden:false}};
  const reviewPanel=submittedRevision===undefined?null:{dataset:{submittedRevision:String(submittedRevision)}};
  const collections={
    '[data-write-field]':[form],
    '[data-write-source]':[article,derived],
    '[data-review-revision]':[review.revision],
    '[data-review-stale], [data-review-resubmit]':[review.notice,review.resubmit],
    '[data-review-approve]':[review.approve]
  };
  const single={'[data-write-status]':status,'[data-write-revision]':revision,
    '[data-write-save-all]':saveAll,'[data-submitted-revision]':reviewPanel};
  const page={dataset:{canWrite:'true',revision:'1',documentId:'synthetic'},querySelectorAll:s=>collections[s]||[],querySelector:s=>single[s]||null,addEventListener:(name,fn)=>pageEvents[name]=fn};
  form.action='/studies/documents/synthetic/write/fields';
  const window={scrollY:0,addEventListener(){},scrollTo(){},BdaErrors:{report:message=>messages.push(message)}};
  const document={addEventListener(){},querySelectorAll:()=>[]};
  class FormData{constructor(f){this.rows=Object.entries(controls).map(([key,c])=>[key,c.value]);}[Symbol.iterator](){return this.rows[Symbol.iterator]();}}
  const context={module:{exports:{}},document,window,URLSearchParams,FormData,sessionStorage:{getItem:()=>null,removeItem(){},setItem(){}},location:{reload(){}},requestAnimationFrame:fn=>fn(),setTimeout:(fn,delay)=>{const id=++seq;pending.set(id,{fn,delay});return id;},clearTimeout:id=>pending.delete(id),fetch:async(url,options)=>{
    const body=Object.fromEntries(options.body);calls.push(body);return{status:200,json:async()=>({saved:true,revision:Number(body.revision)+1,reasonRequired:true,fieldKey:body.fieldKey,valueState:body.valueState,value:body.value,unitCode:body.unitCode||'',unitSymbol:body.unitCode==='uL'?'μL':'',naReason:body.naReason})};
  }};
  vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/document-write.js','utf8'),context);context.module.exports.init(page);
  const flush=async()=>{const timers=[...pending.values()];pending.clear();timers.forEach(t=>t.fn());for(let i=0;i<12;i++)await Promise.resolve();};
  return{controls,form,status,chip,unitText,unitCurrent,unitChip,reasonLabel,review,calls,messages,pending,flush,input(name,value){controls[name].value=value;events.input({target:controls[name]});},change:()=>events.change(),save:()=>events.submit({preventDefault(){}}),saveAll:()=>saveAll.click({currentTarget:saveAll}),focused:()=>focused,scrolls:()=>scrolls};
}

test('a saved review edit updates the revision and makes resubmission the available action',async()=>{
  const ui=writingUi({submittedRevision:1});
  ui.input('value','Linear');
  assert.equal(ui.review.approve.hidden,false);
  ui.save();
  await ui.flush();
  assert.equal(ui.review.revision.value,'2');
  assert.equal(ui.review.notice.hidden,false);
  assert.equal(ui.review.resubmit.hidden,false);
  assert.equal(ui.review.approve.hidden,true);
});
test('typing the first value selects VALUE and an explicit save can persist it immediately',async()=>{
  const ui=writingUi();ui.input('value','Linear');assert.equal(ui.controls.valueState.value,'VALUE');assert.equal([...ui.pending.values()][0].delay,2500);ui.save();assert.equal([...ui.pending.values()][0].delay,0);
  await ui.flush();assert.equal(ui.calls.length,1);assert.equal(ui.calls[0].valueState,'VALUE');assert.equal(ui.chip.textContent,'입력됨');assert.equal(ui.form.dataset.reasonRequired,'true');assert.match(ui.reasonLabel.textContent,/필수/);assert.equal(ui.form.dataset.saveState,'saved');
});
test('missing units stay on the screen and can be resolved by the save-all button',async()=>{
  const ui=writingUi({type:'DECIMAL'});ui.input('value','100');await ui.flush();assert.equal(ui.calls.length,0);assert.equal(ui.form.dataset.saveState,'pending');assert.match(ui.status.textContent,/단위/);
  await ui.saveAll();assert.equal(ui.focused(),'unitCode');ui.controls.unitCode.value='uL';ui.change();await ui.flush();assert.equal(ui.calls.length,1);assert.equal(ui.unitText.textContent,'μL');assert.equal(ui.unitCurrent.hidden,false);assert.equal(ui.unitChip.textContent,'입력됨');assert.equal(ui.messages.length,0);
});
test('already saved values wait for a reason and are retryable without a blocking popup',async()=>{
  const ui=writingUi({existing:true,state:'VALUE',value:'Linear'});ui.input('value','Quadratic');await ui.flush();assert.equal(ui.calls.length,0);assert.match(ui.status.textContent,/변경 사유/);
  await ui.saveAll();assert.equal(ui.focused(),'reason');ui.input('reason','모형 변경');ui.save();await ui.flush();assert.equal(ui.calls.length,1);assert.equal(ui.calls[0].reason,'모형 변경');assert.equal(ui.controls.reason.value,'');assert.equal(ui.form.dataset.saveState,'saved');assert.equal(ui.messages.length,0);
});

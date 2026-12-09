const {test} = require('node:test');
const assert = require('node:assert/strict');
const {submitHandler,responseFault,validationMessage,safeMessage,internal,loginOutcome,watchBody} = require('../src/main/resources/static/js/common-errors.js');
function harness(overrides={}) {
 const form={value:'입력 중인 내용',file:{name:'original.png'},disabled:false},events=[],requests=[];
 const adapter={eligible:()=>true,valid:()=>true,request:f=>({url:'/save',options:{method:'POST',body:f.value}}),busy:f=>{f.disabled=true;return()=>{f.disabled=false;}},fetch:async(u,o)=>{requests.push([u,o]);return{ok:false};},failed:async r=>!r.ok,success:()=>events.push('navigate'),error:m=>events.push(m),...overrides};
 const submit=submitHandler(adapter),event=()=>({target:form,defaultPrevented:false,preventDefault(){this.defaultPrevented=true;}});
 return {form,events,requests,submit,event};
}
test('failed native save retains text, selected file identity and enabled buttons without navigating',async()=>{
 const h=harness(),file=h.form.file;await h.submit(h.event());assert.equal(h.form.value,'입력 중인 내용');assert.equal(h.form.file,file);assert.equal(h.form.disabled,false);assert.deepEqual(h.events,[]);assert.equal(h.requests.length,1);
});
test('a form already owned by an asynchronous editor is never sent again',async()=>{
 const h=harness(),e=h.event();e.defaultPrevented=true;await h.submit(e);assert.equal(h.requests.length,0);
});
test('repeated clicks during a pending save issue one request and allow an explicit retry later',async()=>{
 let complete,calls=0;const h=harness({fetch:()=>{calls++;return new Promise(resolve=>{complete=resolve;});}});
 const first=h.submit(h.event());await h.submit(h.event());assert.equal(calls,1);complete({ok:false});await first;
 const retry=h.submit(h.event());assert.equal(calls,2);complete({ok:false});await retry;
});
test('network failure never automatically replays POST and restores the original form',async()=>{
 let calls=0;const h=harness({fetch:async()=>{calls++;throw Error('network');}});await h.submit(h.event());assert.equal(calls,1);assert.equal(h.form.value,'입력 중인 내용');assert.equal(h.form.disabled,false);assert.equal(h.events.length,1);assert.match(h.events[0],/처리되었는지 확인/);
});
test('invalid or ineligible forms do not dispatch a request',async()=>{for(const o of [{valid:()=>false},{eligible:()=>false}]){const h=harness(o);await h.submit(h.event());assert.equal(h.requests.length,0);}});
test('a successful native save dispatches its destination handler once',async()=>{const h=harness({fetch:async()=>({ok:true})});await h.submit(h.event());assert.deepEqual(h.events,['navigate']);});
test('structured conflicts preserve the Korean message and existing-document action',async()=>{
 const response=new Response(JSON.stringify({message:'이미 등록된 계획서입니다.',actionUrl:'/studies/documents/known'}),{status:409,headers:{'Content-Type':'application/json'}});
 const error=await responseFault(response,'http://localhost:8180/save');assert.equal(error.message,'이미 등록된 계획서입니다.');assert.equal(error.actionUrl,'/studies/documents/known');assert.equal((await response.json()).message,error.message);
});
test('legacy HTML error responses and marked validation views are supported',async()=>{
 const r=new Response('<p>입력 오류</p>',{status:200,headers:{'X-BDA-Error':'true','Content-Type':'text/html'}});const fault=await responseFault(r,'http://localhost:8180/save',()=>({message:'변경 사유를 입력하세요.'}));assert.equal(fault.status,422);assert.equal(fault.message,'변경 사유를 입력하세요.');
});
test('unreadable bodies and raw SQL details fall back to safe messages',async()=>{
 const r=new Response('not json',{status:503,headers:{'Content-Type':'application/json'}});assert.match((await responseFault(r,'http://localhost/save')).message,/서버/);assert.doesNotMatch(safeMessage("Duplicate entry 'private' for key 'document_type'",409),/private|document_type/);
});
test('normal success responses do not open a popup',async()=>{assert.equal(await responseFault(new Response('saved'), 'http://localhost/save'),null);});
test('a malformed successful response also reports through the shared popup without replaying the request',async()=>{const messages=[],response=watchBody(new Response('broken json'),m=>messages.push(m));await assert.rejects(()=>response.json());assert.equal(messages.length,1);assert.match(messages[0],/입력 내용은 유지/);});
test('body observation preserves normal response identity and successful JSON content',async()=>{const original=new Response('{"saved":true}');let reports=0;assert.equal(watchBody(original,()=>reports++),original);assert.deepEqual(await original.json(),{saved:true});assert.equal(reports,0);});
test('login failures and expired redirects retain the input page while successful password changes proceed',()=>{
 assert.equal(loginOutcome('http://localhost/login?error','http://localhost/login').status,401);
 assert.equal(loginOutcome('http://localhost/login?expired','http://localhost/admin/users/save').status,401);
 assert.equal(loginOutcome('http://localhost/login?changed','http://localhost/account/password'),null);
 assert.equal(loginOutcome('http://localhost/login?logout','http://localhost/logout'),null);
});
test('actions are same-origin and validation guidance is Korean without echoing entered secrets',()=>{
 assert.equal(internal('/studies/1','http://localhost:8180/a'),true);assert.equal(internal('javascript:alert(1)','http://localhost:8180/a'),false);assert.equal(internal('https://other.test','http://localhost:8180/a'),false);
 assert.equal(validationMessage({validity:{valueMissing:true},value:'secret'},'이메일'),'이메일: 필수 입력 항목을 입력하거나 선택하세요.');
 assert.equal(validationMessage({validity:{typeMismatch:true},type:'email'},'이메일'),'이메일: 이메일 주소 형식을 확인하세요.');
});

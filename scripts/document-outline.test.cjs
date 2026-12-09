const {test} = require('node:test');
const assert = require('node:assert/strict');
const {createRequestGate, selectionPolicy, sameSourceValues, matchesField, overviewMatches} = require('../src/main/resources/static/js/document-outline.js');

test('repeated clicks cannot send a second request while a save is pending', async () => {
  let complete, calls=0;const states=[],commits=[];
  const run=createRequestGate({load:()=>{calls++;return new Promise(resolve=>complete=resolve);},apply:r=>commits.push(r),error:()=>assert.fail('unexpected error'),busy:b=>states.push(b)});
  const first=run('/save',{method:'POST'});
  assert.equal(await run('/save',{method:'POST'}),false);
  assert.equal(await run('/another-section'),false);
  assert.equal(calls,1);complete('saved');assert.equal(await first,true);
  assert.deepEqual(commits,['saved']);assert.deepEqual(states,[true,false]);
});
test('validation/network failures leave the current editor intact and never replay POST', async () => {
  const errors=[],commits=[];let calls=0;
  const run=createRequestGate({load:async()=>{calls++;throw Error('stale revision');},apply:r=>commits.push(r),error:e=>errors.push(e.message),busy:()=>{}});
  assert.equal(await run('/save',{method:'POST'}),false);
  assert.equal(calls,1);assert.deepEqual(commits,[]);assert.deepEqual(errors,['stale revision']);
  // An explicit later action is permitted after the failure.
  assert.equal(await run('/save',{method:'POST'}),false);assert.equal(calls,2);
});
test('scroll preservation follows the selected template, section and block',()=>{
  const original={template:'mvp-v1',section:'purpose',block:'p2'};
  assert.deepEqual(selectionPolicy(original,{...original}),{tree:true,content:true});
  assert.deepEqual(selectionPolicy(original,{...original,block:'p3'}),{tree:true,content:false});
  assert.deepEqual(selectionPolicy(original,{...original,section:'cover'}),{tree:true,content:false});
  assert.deepEqual(selectionPolicy(original,{...original,template:'sap-v1'}),{tree:false,content:false});
});
test('revealing a required reason after initial registration preserves other unsaved mapping values',()=>{
  const before=JSON.stringify([{name:'title',value:'cover'}]);
  const after=JSON.stringify([{name:'title',value:'cover'},{name:'reason',value:''}]);
  assert.equal(sameSourceValues(before,after),true);
  assert.equal(sameSourceValues(before,JSON.stringify([{name:'title',value:'changed elsewhere'},{name:'reason',value:''}])),false);
});

test('field search matches screen, group and label with multiple words and normalized case',()=>{
  assert.equal(matchesField('과제·계획서 > 과제 식별정보 > 과제번호 (Study No.)','식별정보 study'),true);
  assert.equal(matchesField('과제·계획서 > 분석 일정 > 분석 개시일','분석   개시일'),true);
  assert.equal(matchesField('기관 관리 > 기관 기본정보 > 시험기관 국문명','기관 일정'),false);
});
test('whole-document filters distinguish fixed, unlinked and missing output positions',()=>{
  const row={text:'개요 목적 과제 식별정보',policy:'MIXED',linked:2,missing:1};
  assert.equal(overviewMatches(row,'개요 목적','position'),true);
  assert.equal(overviewMatches(row,'개요','unlinked'),false);
  assert.equal(overviewMatches({...row,policy:'FIXED',linked:0,missing:0},'','FIXED'),true);
  assert.equal(overviewMatches({...row,policy:'UNCLASSIFIED'},'없는 문구','UNCLASSIFIED'),false);
});

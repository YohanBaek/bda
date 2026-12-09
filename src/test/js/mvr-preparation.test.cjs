const test=require('node:test');
const assert=require('node:assert/strict');
const {step,merge}=require('../../main/resources/static/js/mvr-preparation.js');
test('all five steps are independently addressable and malformed URL state is rejected',()=>{
 for(const n of [1,2,3,4,5])assert.equal(step(n),String(n));
 for(const n of ['',0,6,'3x','../admin','<script>'])assert.equal(step(n),'1');
});
test('a local edit does not erase changes made only on the server',()=>{
 const result=merge({date:'old',notes:'old'},{date:'mine',notes:'old'},{date:'old',notes:'server'});
 assert.deepEqual(result.values,{date:'mine',notes:'server'});assert.deepEqual(result.conflicts,[]);
});
test('overlapping changes require explicit comparison and keep independent values',()=>{
 const result=merge({date:'old',notes:'old'},{date:'mine',notes:'mine'},{date:'server',notes:'mine'});
 assert.deepEqual(result.conflicts,['date']);assert.deepEqual(result.values,{date:'mine',notes:'mine'});
});
test('conflict planning does not mutate either saved or unsaved input',()=>{
 const base={value:''},local={value:'0'},server={value:'BLQ'};
 const result=merge(base,local,server);assert.equal(result.values.value,'0');assert.deepEqual(result.conflicts,['value']);
 assert.deepEqual(base,{value:''});assert.deepEqual(server,{value:'BLQ'});
});

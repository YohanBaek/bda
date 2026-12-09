const test=require('node:test'),assert=require('node:assert/strict');
const {pick}=require('../../main/resources/static/js/report-results.js');
test('study cell selection preserves the independent result area',()=>{
 const before={range:'A3:I5',dataSheet:'Data'};const after=pick(before,'studyCell','Study Information','B2');
 assert.equal(after.studySheet,'Study Information');assert.equal(after.studyCell,'B2');assert.equal(after.range,'A3:I5');assert.deepEqual(before,{range:'A3:I5',dataSheet:'Data'});
});
test('range selection preserves both endpoints and source sheet',()=>{
 const start=pick({},'rangeStart','Data','A3');const end=pick(start,'rangeEnd','Data','I5');assert.equal(start.next,'rangeEnd');assert.equal(end.range,'A3:I5');assert.equal(end.dataSheet,'Data');
});
test('cross-sheet endpoints do not silently overwrite the prior area',()=>{
 const start=pick({},'rangeStart','Data','A3');const end=pick(start,'rangeEnd','Other','I5');assert.ok(end.error);assert.equal(end.range,'A3');assert.equal(end.dataSheet,'Data');
});
test('malformed cell addresses never become profile input',()=>{
 const result=pick({},'studyCell','Data','<script>');assert.ok(result.error);assert.equal(result.studyCell,undefined);
});

const test = require('node:test');
const assert = require('node:assert/strict');
const {normalize,plan} = require('../../main/resources/static/js/word-field-picker.js');
const fields = [
 {key:'facility.name_ko',stage:'organization',stageLabel:'기관 관리',path:'기관 관리 > 시험기관 국문명',label:'시험기관 국문명'},
 {key:'material.analyte.lot_number',stage:'analyte',stageLabel:'분석물질 표준품',path:'분석물질 표준품 > Lot 번호',label:'Lot 번호'},
 {key:'material.istd.lot_number',stage:'istd',stageLabel:'내부표준물질',path:'내부표준물질 > Lot 번호',label:'Lot 번호'},
 {key:'study.study_no',stage:'study',stageLabel:'과제 식별정보',path:'과제 식별정보 > 과제번호 (Study No.)',label:'과제번호 (Study No.)'}
];
test('Korean path and field key are searchable with AND tokens',()=>{
 assert.deepEqual(plan(fields,'','기관 국문','').visible.map(f=>f.key),['facility.name_ko']);
 assert.deepEqual(plan(fields,'','MATERIAL.ISTD LOT','').visible.map(f=>f.key),['material.istd.lot_number']);
 assert.equal(plan(fields,'','study no','').visible[0].key,'study.study_no');
 assert.equal(normalize(' Ｓｔｕｄｙ　Ｎｏ '),'studyno');
});
test('same labels are separated by stage and search context',()=>{
 assert.equal(plan(fields,'analyte','Lot','').visible.length,1);
 assert.equal(plan(fields,'','내부표준물질 lot','').visible[0].key,'material.istd.lot_number');
 assert.equal(plan(fields,'istd','국문','').visible.length,0);
});
test('a selected field outside the filter stays selected',()=>{
 const result=plan(fields,'organization','없는항목','material.analyte.lot_number');
 assert.equal(result.visible.length,0);
 assert.equal(result.value,'material.analyte.lot_number');
 assert.equal(result.retained.key,'material.analyte.lot_number');
 assert.equal(plan(fields,'','',result.value).retained,null);
});
test('filtering never auto-selects the only result or submits unknown keys',()=>{
 assert.equal(plan(fields,'organization','','').value,'');
 assert.equal(plan(fields,'organization','','not-a-field').value,'');
 assert.deepEqual(fields.map(f=>f.key),['facility.name_ko','material.analyte.lot_number','material.istd.lot_number','study.study_no']);
});

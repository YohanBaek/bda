const {test} = require('node:test');
const assert = require('node:assert/strict');
const {organizationCode} = require('../src/main/resources/static/js/organization.js');
test('code keeps all three digits including leading zeroes', () => {
  assert.equal(organizationCode('S','001'),'S001');
  assert.equal(organizationCode('B','001'),'B001');
  assert.equal(organizationCode('B','000'),'B000');
});
test('preview requires a known type and exactly three ASCII digits', () => {
  for (const [type,number] of [['X','001'],['S','1'],['S','1000'],['B','1A2'],['B','１２３'],['S',' 001']]) assert.equal(organizationCode(type,number),'');
});

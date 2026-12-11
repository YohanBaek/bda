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

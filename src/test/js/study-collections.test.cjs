const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const source = fs.readFileSync('src/main/resources/static/js/study-collections.js', 'utf8');
function workspace() {
  const frameWindow = {}, notice = {textContent: ''}, draft = {value: '저장하지 않은 문안', scrollTop: 143};
  let listener, closes = 0;
  const dialog = {querySelector: () => ({contentWindow: frameWindow}), close: () => closes++};
  const document = {querySelectorAll: () => [], querySelector: key => key === '[data-collection-dialog]' ? dialog : key === '[data-outline-status]' ? notice : null};
  const window = {addEventListener: (_, fn) => listener = fn}; window.parent = window;
  vm.runInNewContext(source, {document, window, location: {origin: 'http://localhost:8180'}, URL});
  return {notice, draft, frameWindow, receive: event => listener(event), closes: () => closes};
}
test('collection save notification retains unsaved text and scroll position', () => {
  const ui = workspace();
  ui.receive({origin: 'http://localhost:8180', source: ui.frameWindow, data: {type: 'bda-collection-saved'}});
  assert.match(ui.notice.textContent, /미저장/); assert.equal(ui.draft.value, '저장하지 않은 문안'); assert.equal(ui.draft.scrollTop, 143);
});
test('other origins and other windows cannot change the document notice or close its drawer', () => {
  const ui = workspace();
  ui.receive({origin: 'https://example.invalid', source: ui.frameWindow, data: {type: 'bda-collection-close'}});
  ui.receive({origin: 'http://localhost:8180', source: {}, data: {type: 'bda-collection-saved'}});
  assert.equal(ui.notice.textContent, ''); assert.equal(ui.closes(), 0);
});
test('closing the trusted drawer preserves the input context', () => {
  const ui = workspace(); ui.receive({origin: 'http://localhost:8180', source: ui.frameWindow, data: {type: 'bda-collection-close'}});
  assert.equal(ui.closes(), 1); assert.equal(ui.draft.value, '저장하지 않은 문안'); assert.equal(ui.draft.scrollTop, 143);
});

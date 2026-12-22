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

function launcher(target) {
  let click, listener, dialog = null, opens = 0, closes = 0;
  const frame = {}, input = {value: '미저장 문안', scrollTop: 143};
  const trigger = {dataset: {openCollection: target}, addEventListener: (_, fn) => click = fn};
  const document = {
    querySelectorAll: key => key === '[data-open-collection]' ? [trigger] : [],
    querySelector: key => key === '[data-collection-dialog]' ? dialog : null,
    body: {append: node => dialog = node},
    createElement: tag => tag === 'dialog'
      ? {dataset: {}, append() {}, querySelector: () => frame, showModal: () => opens++, close: () => closes++}
      : tag === 'iframe' ? frame : {addEventListener() {}}
  };
  const window = {addEventListener: (_, fn) => listener = fn}; window.parent = window;
  vm.runInNewContext(source, {document, window, URL, location: {href: 'http://localhost:8180/bda/studies/documents/doc/outline', origin: 'http://localhost:8180'}});
  return {open: () => click(), frame, input, opens: () => opens, closes: () => closes, receive: event => listener(event)};
}
test('outline dialogs explicitly request compact mode and retain the application path and search', () => {
  const ui = launcher('/bda/studies/documents/doc/collections/REAGENT?q=acid'); ui.open();
  const url = new URL(ui.frame.src);
  assert.equal(url.pathname, '/bda/studies/documents/doc/collections/REAGENT');
  assert.equal(url.searchParams.get('view'), 'dialog'); assert.equal(url.searchParams.get('q'), 'acid'); assert.equal(ui.opens(), 1);
  assert.equal(ui.input.value, '미저장 문안'); assert.equal(ui.input.scrollTop, 143);
});
test('a collection launcher cannot embed another origin', () => {
  const ui = launcher('https://external.invalid/studies/documents/doc/collections/REAGENT'); ui.open();
  assert.equal(ui.opens(), 0); assert.equal(ui.frame.src, undefined);
});
function child({dialog = true, embedded = true, name = ''} = {}) {
  let click; const messages = [], done = {hidden: false, addEventListener: (_, fn) => click = fn};
  const window = {name, addEventListener() {}, parent: {postMessage: (data, origin) => messages.push({data, origin})}};
  if (!embedded) window.parent = window;
  const document = {querySelectorAll: () => [], querySelector: key => key === '[data-collection-done]' ? done : key === '[data-collection-view="dialog"]' && dialog ? {} : null};
  vm.runInNewContext(source, {document, window, URL, history: {back: () => assert.fail('A resource tab must not navigate its parent history')}, location: {href: 'http://localhost:8180/studies/documents/doc/collections/REAGENT?view=dialog', origin: 'http://localhost:8180'}});
  return {done, messages, click: () => click?.(), registered: () => !!click};
}
test('the compact dialog close button notifies its parent without relying on the frame name', () => {
  const ui = child({name: 'bda-project-resources'}); assert.equal(ui.done.hidden, false); assert.equal(ui.registered(), true); ui.click();
  assert.equal(ui.messages.length, 1); assert.equal(ui.messages[0].data.type, 'bda-collection-close'); assert.equal(ui.messages[0].origin, 'http://localhost:8180');
});
test('project workspaces and top-level pages never expose a dialog close action', () => {
  for (const options of [{dialog: false}, {embedded: false}]) {
    const ui = child(options); assert.equal(ui.done.hidden, true); assert.equal(ui.registered(), false); ui.click(); assert.equal(ui.messages.length, 0);
  }
});

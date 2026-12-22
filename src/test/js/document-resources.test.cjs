const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const path = require('node:path');
const source = fs.readFileSync(path.resolve(__dirname, '../../main/resources/static/js/document-resources.js'), 'utf8');
function run(href, embedded = false) {
  const replacements = [], messages = [], url = new URL(href);
  const window = {parent: {postMessage: (data, origin) => messages.push({data, origin})}};
  if (!embedded) window.parent = window;
  vm.runInNewContext(source, {URL, window, location: {href, origin: url.origin, replace: value => replacements.push(value)}, document: {body: {dataset: {embeddedDocument: String(embedded)}}}});
  return {replacements, messages};
}
test('legacy concentration anchors select the dedicated tab and preserve context path and filters', () => {
  const result = run('http://localhost:8180/bda/studies/documents/id/resources?role=ANALYTE_STANDARD&page=3&saved#levels', true);
  const url = new URL(result.replacements[0]);
  assert.equal(url.pathname, '/bda/studies/documents/id/resources');
  assert.equal(url.searchParams.get('role'), 'LEVELS');
  assert.equal(url.searchParams.has('page'), false);
  assert.equal(url.searchParams.has('saved'), true);
  assert.equal(url.hash, '');
  assert.equal(result.messages.length, 0);
});
test('the new concentration tab and normal resource tabs do not redirect', () => {
  for (const suffix of ['?role=LEVELS', '?role=LEVELS#levels', '?role=REAGENT', '?role=ANALYTE_STANDARD#other']) {
    assert.equal(run('http://localhost:8180/studies/documents/id/resources' + suffix).replacements.length, 0);
  }
});
test('saved embedded resources notify only the same-origin parent without navigating or reloading it', () => {
  const result = run('http://localhost:8180/studies/documents/id/resources?role=LEVELS&saved', true);
  assert.equal(result.messages.length, 1);
  assert.equal(result.messages[0].data.type, 'bda-collection-saved');
  assert.equal(result.messages[0].origin, 'http://localhost:8180');
  assert.equal(result.replacements.length, 0);
  assert.equal(run('http://localhost:8180/studies/documents/id/resources?role=LEVELS&saved').messages.length, 0);
  assert.equal(run('http://localhost:8180/studies/documents/id/resources?role=LEVELS', true).messages.length, 0);
});

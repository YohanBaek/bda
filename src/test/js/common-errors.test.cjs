const assert = require('node:assert/strict');
const test = require('node:test');
const {install, responseFault} = require('../../../src/main/resources/static/js/common-errors.js');

test('an HTML error page displays its own message without opening another dialog', () => {
  const document = {
    readyState: 'complete',
    querySelector(selector) {
      return selector === '[data-bda-error-message]' ? {textContent: '문서 이력 구조를 확인하세요.'} : null;
    },
    addEventListener() {},
    createElement() {
      assert.fail('The error page already displays the message');
    }
  };
  const window = {document, BdaErrors: {}, fetch() {}, addEventListener() {}};
  assert.equal(typeof install(window).show, 'function');
});

test('asynchronous failures still use the message from the error response', async () => {
  const response = new Response(JSON.stringify({message: '문서 이력 구조를 확인하세요.'}), {
    status: 500,
    headers: {'Content-Type': 'application/json', 'X-BDA-Error': 'true'}
  });
  const fault = await responseFault(response, 'http://localhost/studies');
  assert.equal(fault.status, 500);
  assert.equal(fault.message, '문서 이력 구조를 확인하세요.');
});

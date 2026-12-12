import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import { setTimeout as wait } from 'node:timers/promises';
import install from '../../Website/api/install.js';
import stats from '../../Website/api/stats.js';
import badge from '../../Website/api/install-badge.js';

const source = name => readFileSync(new URL('../../Website/' + name, import.meta.url), 'utf8');
const request = method => ({ method, json: async () => ({ installation: 'a'.repeat(64) }) });
process.env.KV_REST_API_URL = 'https://mock.invalid';
process.env.KV_REST_API_TOKEN = 'mock';
let calls = [];
globalThis.fetch = async (_, options) => {
  const commands = JSON.parse(options.body);
  calls.push(commands.map(command => command[0]));
  await wait(150);
  return Response.json(commands.map(([name]) => ({ result: name === 'SCARD' ? 10 : 1 })));
};
for (const [method, expected] of Object.entries({
  POST: ['SADD', 'ZADD', 'HSETNX', 'HSET'],
  DELETE: ['SREM', 'ZREM', 'DEL'],
  GET: ['SCARD', 'ZCOUNT']
})) {
  const times = [];
  for (let i = 0; i < 5; i++) {
    calls = [];
    const start = performance.now();
    const response = await (method === 'GET' ? stats() : install(request(method)));
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), method === 'GET'
      ? { totalUniqueInstallations: 10, active30Days: 1 } : { ok: true });
    times.push(Math.round(performance.now() - start));
    assert.deepEqual(calls, [expected]);
  }
  console.log(method, 'mock median ms', times.sort((a, b) => a - b)[2]);
}
assert.match(await (await badge()).text(), /HEVIZ installs: 10/);
assert.equal((await install(request('PUT'))).status, 405);
assert.equal((await install({ method: 'POST', json: async () => ({}) })).status, 400);
for (const payload of [[], [{ result: 1 }, { error: 'failed' }]]) {
  globalThis.fetch = async () => Response.json(payload);
  assert.equal((await stats()).status, 503);
}
globalThis.fetch = (_, { signal }) => new Promise((resolve, reject) =>
  signal.addEventListener('abort', () => reject(signal.reason)));
const timeoutCheck = stats();

const store = new Map();
let requests = 0;
async function visit(failure = false) {
  let ready;
  const link = { addEventListener() {} };
  const version = { textContent: '' };
  const notes = { textContent: 'Loading' };
  const window = { addEventListener() {}, requestIdleCallback(fn) { ready = fn; } };
  const document = {
    documentElement: { dataset: {} }, body: {},
    getElementById: id => id === 'releaseNotes' ? notes : null,
    querySelector: () => null,
    querySelectorAll: name => ({ '[data-download]': [link], '[data-version]': [version] })[name] || []
  };
  runInNewContext(source('script.js'), {
    window, document, location: { pathname: '/download.html' }, localStorage: { getItem() {} },
    sessionStorage: { getItem: k => store.get(k), setItem: (k, v) => store.set(k, v) },
    setTimeout, clearTimeout, AbortController, requestIdleCallback: window.requestIdleCallback,
    fetch: async () => {
      requests++;
      if (failure) throw Error('offline');
      return Response.json({ tag_name: 'v1', body: '- Fixed',
        assets: [{ name: 'arm64.apk', browser_download_url: 'test.apk' }] });
    }
  });
  await ready();
  if (failure) assert.match(link.href, /releases\/latest$/);
  else {
    assert.equal(link.href, 'test.apk');
    assert.equal(version.textContent, 'v1');
    assert.match(notes.innerHTML, /<li>Fixed<\/li>/);
  }
}
await visit();
await visit();
assert.equal(requests, 1);
for (const [key, value] of store) {
  store.set(key, JSON.stringify({ ...JSON.parse(value), expires: 1 }));
}
await visit(true);
await visit();
assert.equal(requests, 3);

const stage = { dataset: {} };
const buttons = ['home', 'search', 'player'].map(screenId => ({
  dataset: { screenId }, addEventListener(event, fn) { this[event] = fn; },
  setAttribute(key, value) { this[key] = value; }
}));
runInNewContext(source('preview.js'), { document: {
  querySelector: () => stage, querySelectorAll: () => buttons, getElementById: () => null
}});
assert.equal(stage.dataset.active, 'search');
buttons[2].click();
assert.equal(stage.dataset.active, 'player');
assert.equal(buttons[1]['aria-pressed'], 'false');
const faq = { addEventListener(name, handler) { this[name] = handler; } };
const items = [{ textContent: 'Music' }, { textContent: 'Lyrics' }];
let filters = 0;
runInNewContext(source('script.js'), {
  window: { addEventListener() {}, requestIdleCallback() {} },
  document: {
    documentElement: { dataset: {} }, body: {},
    getElementById: id => id === 'faqSearch' ? faq : null,
    querySelector: () => null,
    querySelectorAll: selector => {
      if (selector !== '.faq-item') return [];
      filters++;
      return items;
    }
  },
  location: { pathname: '/help.html' }, localStorage: { getItem() {} },
  setTimeout, clearTimeout, requestIdleCallback() {}
});
for (const value of ['m', 'mu', 'lyr']) {
  faq.value = value;
  faq.input();
}
await wait(180);
assert.equal(filters, 1);
assert.deepEqual(items.map(item => item.hidden), [true, false]);
assert.equal((await timeoutCheck).status, 503);
console.log('Website regression checks passed');

import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';

const [dir, revision] = process.argv.slice(2);
const worker = readFileSync(`${dir}/sw.js`, 'utf8');
const handlers = {};
const deleted = [];
const { BUILD, CACHE, PRECACHE } = runInNewContext(worker + '\n({ BUILD, CACHE, PRECACHE })', {
  self: {
    addEventListener: (name, handler) => { handlers[name] = handler; },
    clients: { claim() {} },
  },
  caches: {
    keys: async () => [CACHE, CACHE.replace(revision, 'old'), 'another-app-cache'],
    delete: async key => deleted.push(key),
  },
});
assert.equal(BUILD, revision);
const manifest = JSON.parse(readFileSync(`${dir}/manifest.webmanifest`, 'utf8'));
assert.equal(manifest.scope, './');
assert.equal(manifest.start_url, './');
for (const path of ['index.html', ...PRECACHE, ...manifest.icons.map(icon => icon.src)]) {
  assert.ok(existsSync(`${dir}/${path}`), `Missing ${dir}/${path}`);
}
let activation;
handlers.activate({ waitUntil(promise) { activation = promise; } });
await activation;
assert.deepEqual(deleted, [CACHE.replace(revision, 'old')]);

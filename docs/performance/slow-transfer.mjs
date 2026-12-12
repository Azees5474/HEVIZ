import { createServer } from 'node:http';
import { readFileSync, readdirSync } from 'node:fs';
import { setTimeout as wait } from 'node:timers/promises';
import { once } from 'node:events';
import assert from 'node:assert/strict';

const webps = readdirSync('Website').filter(name => /^vybe-.*\.webp$/.test(name));
const images = ['home', 'search', 'player'].map(key => [
  readFileSync('docs/screenshots/vybe-' + key + '.png'),
  readFileSync('Website/' + webps.find(file => file.startsWith('vybe-' + key + '-')))
]);
const payloads = images.flat();
const server = createServer(async (req, res) => {
  const data = payloads[Number(req.url.slice(1))];
  if (!Buffer.isBuffer(data)) return res.writeHead(404).end();
  const start = performance.now();
  for (let pos = 0; pos < data.length; pos += 8192) {
    const part = data.subarray(pos, pos + 8192);
    // 150 ms per request plus 1,000,000 bits per second.
    await wait(Math.max(0, start + 150 + (pos + part.length) / 125 - performance.now()));
    res.write(part);
  }
  res.end();
});
server.listen(0, '127.0.0.1');
await once(server, 'listening');
try {
  for (const version of [0, 1]) {
    const start = performance.now();
    let bytes = 0;
    for (let index = version; index < payloads.length; index += 2) {
      const response = await fetch('http://127.0.0.1:' + server.address().port + '/' + index);
      const body = Buffer.from(await response.arrayBuffer());
      assert.deepEqual(body, payloads[index]);
      bytes += body.length;
    }
    console.log(version ? 'WebP' : 'Original', bytes, Math.round(performance.now() - start), 'ms');
  }
} finally {
  server.close();
}

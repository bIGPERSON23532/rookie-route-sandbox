// Draws the app icon (the red dot path) as PNGs for the window and an .ico for Windows. Run: node make-icons.mjs
import { deflateSync } from 'node:zlib';
import { writeFileSync } from 'node:fs';

const LIT = ['0 1', '0 2', '1 0', '1 1'], NEXT = '2 0';
function png(size) {
  const S = 4, raw = Buffer.alloc((size * 4 + 1) * size);
  for (let py = 0; py < size; py++) for (let px = 0; px < size; px++) {
    let sum = [0, 0, 0, 0];
    for (let sy = 0; sy < S; sy++) for (let sx = 0; sx < S; sx++) {
      const x = (px + (sx + 0.5) / S) / size, y = (py + (sy + 0.5) / S) / size;
      const c = colour(x, y);
      if (c) { for (let k = 0; k < 3; k++) sum[k] += c[k]; sum[3]++; }
    }
    const at = py * (size * 4 + 1) + 1 + px * 4;
    for (let k = 0; k < 3; k++) raw[at + k] = sum[3] ? Math.round(sum[k] / sum[3]) : 0;
    raw[at + 3] = Math.round((sum[3] / (S * S)) * 255);
  }
  const head = Buffer.alloc(13);
  head.writeUInt32BE(size, 0); head.writeUInt32BE(size, 4); head.set([8, 6, 0, 0, 0], 8);
  return Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'), chunk('IHDR', head), chunk('IDAT', deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}
/** The colour at a point from 0 to 1, or null outside the rounded square. */
function colour(x, y) {
  const r = 0.22, dx = Math.max(r - x, x - 1 + r, 0), dy = Math.max(r - y, y - 1 + r, 0);
  if (Math.hypot(dx, dy) > r) return null;
  for (let gy = 0; gy < 3; gy++) for (let gx = 0; gx < 3; gx++) {
    const key = `${gx} ${gy}`, lit = LIT.includes(key), next = key === NEXT;
    if (Math.hypot(x - 0.24 - gx * 0.26, y - 0.24 - gy * 0.26) < (lit || next ? 0.095 : 0.055)) return lit ? [255, 59, 48] : next ? [242, 243, 245] : [110, 115, 124];
  }
  return [8, 9, 10];
}
const table = Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ (n >>> 1) : n >>> 1; return n >>> 0; });
function chunk(type, data) {
  const body = Buffer.concat([Buffer.from(type), data]), out = Buffer.alloc(body.length + 8);
  let crc = 0xffffffff;
  for (const b of body) crc = table[(crc ^ b) & 255] ^ (crc >>> 8);
  out.writeUInt32BE(data.length, 0); body.copy(out, 4); out.writeUInt32BE((crc ^ 0xffffffff) >>> 0, body.length + 4);
  return out;
}
const sizes = [16, 32, 48, 256], images = sizes.map(png);
sizes.forEach((s, i) => writeFileSync(new URL(`../app/src/main/resources/rookieroute/app/icon-${s}.png`, import.meta.url), images[i]));
const head = Buffer.alloc(6 + 16 * sizes.length);
head.writeUInt16LE(1, 2); head.writeUInt16LE(sizes.length, 4);
let at = head.length;
sizes.forEach((s, i) => { const p = 6 + 16 * i; head[p] = head[p + 1] = s % 256; head.writeUInt16LE(1, p + 4); head.writeUInt16LE(32, p + 6); head.writeUInt32LE(images[i].length, p + 8); head.writeUInt32LE(at, p + 12); at += images[i].length; });
writeFileSync(new URL('./icon.ico', import.meta.url), Buffer.concat([head, ...images]));

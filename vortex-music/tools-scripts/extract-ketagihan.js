#!/usr/bin/env node
// Ekstrak aset Meme Ketagihan dari canvas-ketagihan.js (template WebP + font Roboto Brotli) ke assets Android.
// Pakai: node tools-scripts/extract-ketagihan.js /path/ke/canvas-ketagihan.js
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const src = process.argv[2];
if (!src) { console.error('Usage: node tools-scripts/extract-ketagihan.js <canvas-ketagihan.js>'); process.exit(1); }
const code = fs.readFileSync(src, 'utf8');
const grab = (name) => { const m = code.match(new RegExp("const " + name + " = '([^']+)'")); if (!m) throw new Error(name + ' tidak ditemukan'); return Buffer.from(m[1], 'base64'); };
const out = path.join(__dirname, '..', 'app', 'src', 'main', 'assets', 'ketagihan');
fs.mkdirSync(out, { recursive: true });
fs.writeFileSync(path.join(out, 'template.webp'), grab('TEMPLATE_B64'));
fs.writeFileSync(path.join(out, 'regular.ttf'), zlib.brotliDecompressSync(grab('FONT_REGULAR_B64')));
fs.writeFileSync(path.join(out, 'black.ttf'), zlib.brotliDecompressSync(grab('FONT_BLACK_B64')));
console.log('OK ->', out);

// Read-only helpers over raw/<index>/<group>.bin (decompressed by Unpack.java).
const fs = require('fs'), path = require('path');
const ROOT = path.resolve(__dirname, '..', '..');
const RAW = path.join(__dirname, 'raw');

class R {
  constructor(b, p = 0) { this.b = b; this.p = p; }
  u8() { return this.b[this.p++]; }
  s8() { const v = this.u8(); return v > 127 ? v - 256 : v; }
  u16() { const v = this.b.readUInt16BE(this.p); this.p += 2; return v; }
  s16() { const v = this.b.readInt16BE(this.p); this.p += 2; return v; }
  u24() { const v = (this.b[this.p] << 16) | (this.b[this.p + 1] << 8) | this.b[this.p + 2]; this.p += 3; return v; }
  i32() { const v = this.b.readInt32BE(this.p); this.p += 4; return v; }
  i64() { const v = this.b.readBigInt64BE(this.p); this.p += 8; return v; }
  str() { const e = this.b.indexOf(0, this.p); const s = this.b.toString('latin1', this.p, e); this.p = e + 1; return s; }
  smart32() { return this.b[this.p] & 0x80 ? this.i32() & 0x7fffffff : this.u16(); }
  usmart() { return this.b[this.p] < 128 ? this.u8() : this.u16() - 0x8000; }
  bigsmart() { return this.b[this.p] < 128 ? this.u16() : this.i32() & 0x7fffffff; }
  left() { return this.b.length - this.p; }
}

const refCache = {};
function ref(index) {
  if (refCache[index]) return refCache[index];
  const r = new R(fs.readFileSync(path.join(RAW, '255', index + '.bin')));
  const proto = r.u8(); if (proto >= 6) r.i32();
  const flags = r.u8();
  const n = proto >= 7 ? r.smart32() : r.u16();
  const ids = []; let acc = 0;
  for (let i = 0; i < n; i++) { acc += proto >= 7 ? r.smart32() : r.u16(); ids.push(acc); }
  if (flags & 1) r.p += 4 * n;
  r.p += 4 * n;
  if (flags & 8) r.p += 4 * n;
  if (flags & 2) r.p += 64 * n;
  if (flags & 4) r.p += 8 * n;
  r.p += 4 * n;
  const counts = ids.map(() => proto >= 7 ? r.smart32() : r.u16());
  const files = {};
  ids.forEach((g, i) => { const f = []; let a = 0; for (let k = 0; k < counts[i]; k++) { a += proto >= 7 ? r.smart32() : r.u16(); f.push(a); } files[g] = f; });
  return refCache[index] = { ids, files };
}

const gcache = new Map();
function group(index, g) {
  const key = index + '/' + g;
  if (gcache.has(key)) return gcache.get(key);
  const m = group0(index, g);
  if (index === 2 || index === 57 || gcache.size < 2000) gcache.set(key, m);
  return m;
}
function group0(index, g) {
  const file = path.join(RAW, String(index), g + '.bin');
  if (!fs.existsSync(file)) return null;
  const d = fs.readFileSync(file);
  const fids = ref(index).files[g];
  const out = new Map();
  if (!fids) return out;
  if (fids.length === 1) { out.set(fids[0], d); return out; }
  const stripes = d[d.length - 1];
  let tp = d.length - 1 - stripes * fids.length * 4;
  const sizes = new Array(fids.length).fill(0), chunks = [];
  for (let s = 0; s < stripes; s++) {
    let len = 0; const row = [];
    for (let f = 0; f < fids.length; f++) { len += d.readInt32BE(tp); tp += 4; row.push(len); sizes[f] += len; }
    chunks.push(row);
  }
  const bufs = fids.map(() => []); let p = 0;
  for (let s = 0; s < stripes; s++) for (let f = 0; f < fids.length; f++) { bufs[f].push(d.subarray(p, p + chunks[s][f])); p += chunks[s][f]; }
  fids.forEach((id, f) => out.set(id, Buffer.concat(bufs[f])));
  return out;
}

function file(index, g, f) { const m = group(index, g); return m ? m.get(f) : undefined; }

// ---- configs
function enumDef(id) {
  const b = file(17, id >>> 8, id & 255); if (!b) return null;
  const r = new R(b), d = { id, values: {} };
  for (;;) {
    const op = r.u8();
    if (op === 0) return d;
    if (op === 1) d.keyChar = String.fromCharCode(r.u8());
    else if (op === 2) d.valChar = String.fromCharCode(r.u8());
    else if (op === 101) d.keyType = r.usmart();
    else if (op === 102) d.valType = r.usmart();
    else if (op === 3) d.defStr = r.str();
    else if (op === 4) d.defInt = r.i32();
    else if (op === 5 || op === 6) { const n = r.u16(); for (let i = 0; i < n; i++) { const k = r.i32(); d.values[k] = op === 5 ? r.str() : r.i32(); } }
    else if (op === 7 || op === 8) { d.max = r.u16(); const n = r.u16(); for (let i = 0; i < n; i++) { const k = r.u16(); d.values[k] = op === 7 ? r.str() : r.i32(); } }
    else throw new Error('enum op ' + op);
  }
}
function params249(r, out) {
  const n = r.u8();
  for (let i = 0; i < n; i++) { const s = r.u8() === 1; const k = r.u24(); out[k] = s ? r.str() : r.i32(); }
}
function structDef(id) {
  const b = file(22, id >>> 5, id & 31); if (!b) return null;
  const r = new R(b), p = {};
  for (;;) { const op = r.u8(); if (op === 0) return p; if (op === 249) params249(r, p); else throw new Error('struct op ' + op); }
}
function paramDef(id) {
  const b = file(2, 11, id); if (!b) return null;
  const r = new R(b), d = {};
  for (;;) {
    const op = r.u8(); if (op === 0) return d;
    if (op === 1) d.typeChar = String.fromCharCode(r.u8());
    else if (op === 101) d.type = r.usmart();
    else if (op === 2) d.defInt = r.i32();
    else if (op === 4) d.noAutoDisable = true;
    else if (op === 5) d.defStr = r.str();
    else throw new Error('param op ' + op);
  }
}
function varbitDef(id) {
  const b = file(2, 69, id); if (!b) return null;
  const r = new R(b), d = {};
  for (;;) {
    const op = r.u8(); if (op === 0) return d;
    if (op === 1) { d.domain = r.u8(); d.base = r.bigsmart(); }
    else if (op === 2) { d.lo = r.u8(); d.hi = r.u8(); }
    else if (op === 16) d.op16 = true;
    else throw new Error('varbit op ' + op);
  }
}
// var type -> base
const LONGT = new Set([35, 49, 56, 71]), STRT = new Set([36]);
function svt(r, t) {
  if (LONGT.has(t)) return r.i64().toString() + 'L';
  if (STRT.has(t)) return r.str();
  if (t === 50) return { l: r.u8(), x: r.i32(), y: r.i32(), z: r.i32() };
  return r.i32();
}
function dbCols(r, types) { const n = r.usmart(); const rows = []; for (let i = 0; i < n; i++) rows.push(types.map(t => svt(r, t))); return rows; }
function dbtableDef(id) {
  const b = file(2, 40, id); if (!b) return null;
  const r = new R(b), d = { cols: {} };
  for (;;) {
    const op = r.u8(); if (op === 0) return d;
    if (op === 2) {
      d.op2 = r.i32(); d.colCount = r.u8();
      for (;;) {
        const idx = r.u8(); if (idx === 255) break;
        const c = { flag: r.u8() }; c.types = []; const nt = r.u8(); for (let i = 0; i < nt; i++) c.types.push(r.usmart());
        for (;;) { const pr = r.u8(); if (pr === 0) break; if (pr === 2) c.def = dbCols(r, c.types); else throw new Error('dbt prop ' + pr); }
        d.cols[idx] = c;
      }
    } else throw new Error('dbtable op ' + op);
  }
}
function varint(r) { let v = 0, s = 0; for (;;) { const b = r.u8(); v |= (b & 0x7f) << s; s += 7; if (b < 128) return v; } }
function dbrowDef(id) {
  const b = file(2, 41, id); if (!b) return null;
  const r = new R(b), d = { cols: {} };
  for (;;) {
    const op = r.u8(); if (op === 0) return d;
    if (op === 4) d.table = varint(r);
    else if (op === 3) {
      d.colCount = r.u8();
      for (;;) { const idx = r.u8(); if (idx === 255) break; const nt = r.u8(); const types = []; for (let i = 0; i < nt; i++) types.push(r.usmart()); d.cols[idx] = { types, values: dbCols(r, types) }; }
    } else throw new Error('dbrow op ' + op);
  }
}

// ---- CS2 (raw 950 opcodes, client operand widths)
const EV = JSON.parse(fs.readFileSync(path.join(ROOT, 'protocol-analysis/ui-scripts-950-evidence.json'), 'utf8'));
const TO947 = {};
for (const [k, v] of Object.entries(EV.opcodeMap947to950)) TO947[parseInt(v.opcode950, 16)] = parseInt(k, 16);
for (const [k, v] of Object.entries(EV.opcodeMapPositional947to950 || {})) { const o = parseInt(v.opcode950, 16); if (!(o in TO947)) TO947[o] = parseInt(k, 16); }
const WID = {};
for (const line of fs.readFileSync(path.join(ROOT, 'Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv'), 'utf8').split(/\r?\n/).slice(1)) {
  if (!line) continue; const f = line.split('\t'); WID[parseInt(f[0], 16)] = f[3] === '1' ? 4 : 1;
}
const NAMES947 = { 0x35e: 'iload', 0x592: 'istore', 0x25a: 'sload', 0x717: 'sstore', 0x895: 'gosub', 0x495: 'return', 0x713: 'branch', 0x647: 'branch_eq', 0x412: 'branch_ne', 0x511: 'push', 0x51a: 'switch', 0x1ca: 'getvar', 0x195: 'setvar', 0x30: 'getvarbit', 0xa2: 'setvarbit', 0x1d: 'add', 0x51e: 'multiply', 0x585: 'divide', 0x59d: 'scale', 0x1f9: 'max', 0x4d3: 'min', 0x4d8: 'current_stat' };
for (const [k, v] of Object.entries((EV.clientOperationNames || {})['947'] || {})) { const o = parseInt(k, 16); if (!NAMES947[o]) NAMES947[o] = v; }
for (const line of fs.readFileSync(path.join(ROOT, 'Valthyron952/reports/r3-decoder3-cs2-opnames.tsv'), 'utf8').split(/\r?\n/).slice(1)) {
  if (!line) continue; const f = line.split('\t'); if (f[0] && !NAMES947[parseInt(f[0], 16)]) NAMES947[parseInt(f[0], 16)] = f[2];
}
const NAMES950 = {};
for (const [k, v] of Object.entries((EV.clientOperationNames || {})['950'] || {})) NAMES950[parseInt(k, 16)] = v;
let PUSH950 = null;
for (const [o, old] of Object.entries(TO947)) if (old === 0x511) PUSH950 = +o;

function script(sid) {
  const d = file(12, sid, 0) || (group(12, sid) && [...group(12, sid).values()][0]);
  if (!d) return null;
  const sw = d.readUInt16BE(d.length - 2);
  const end = d.length - sw - 18;
  const f = new R(d, end);
  const count = f.i32();
  const hdr = { intLocals: f.u16(), strLocals: f.u16(), longLocals: f.u16(), intArgs: f.u16(), strArgs: f.u16(), longArgs: f.u16() };
  const switches = [];
  if (sw) { const n = f.u8(); for (let i = 0; i < n; i++) { const t = {}; const m = f.u16(); for (let j = 0; j < m; j++) { const k = f.i32(); t[k] = f.i32(); } switches.push(t); } }
  const r = new R(d); const name = r.str();
  const ins = [];
  while (r.p < end) {
    const op = r.u16(); const o947 = TO947[op];
    const nm = (o947 !== undefined && NAMES947[o947]) || NAMES950[op] || (o947 !== undefined ? 'op947_' + o947.toString(16) : 'op950_' + op.toString(16));
    let arg;
    if (op === PUSH950) {
      const k = r.u8();
      if (k === 0) arg = r.i32(); else if (k === 1) arg = r.i64().toString() + 'L'; else if (k === 2) arg = JSON.stringify(r.str()); else throw new Error('push kind ' + k);
      ins.push({ op, o947: 0x511, nm: 'push', k, arg });
    } else {
      const w = WID[op]; if (w === undefined) throw new Error('unknown op ' + op.toString(16) + ' in ' + sid);
      arg = w === 4 ? r.i32() : r.u8();
      ins.push({ op, o947, nm, arg });
    }
  }
  if (r.p !== end || ins.length !== count) throw new Error('bad decode ' + sid);
  return { id: sid, name, ...hdr, ins, switches };
}

function annotate(i) {
  if (i.nm === 'getvar' || i.nm === 'setvar') return `${i.arg} ; ${varName(i.arg)}`;
  if (i.nm === 'getvarbit' || i.nm === 'setvarbit') return `${i.arg} ; varbit ${(i.arg >>> 0) >>> 8}`;
  return String(i.arg);
}
const DOMAINS = ['varp', 'varn', 'varc', 'varworld', 'varregion', 'varobj', 'varclan', 'varclansetting', 'varcontroller'];
// getvar/setvar operand: domain << 24 | id << 8 | flag
function varName(arg) { const v = arg >>> 0; return (DOMAINS[v >>> 24] || 'dom' + (v >>> 24)) + ' ' + ((v >>> 8) & 0xffff) + ((v & 0xff) ? ' flag' + (v & 0xff) : ''); }
function lines(s) {
  return s.ins.map((i, n) => `${String(n).padStart(4, '0')} ${i.nm.padEnd(28)} ${annotate(i)}`).join('\n') +
    '\nSWITCHES ' + JSON.stringify(s.switches);
}

module.exports = { R, ref, group, file, enumDef, structDef, paramDef, varbitDef, dbtableDef, dbrowDef, script, lines, annotate, TO947, NAMES947, ROOT, RAW };

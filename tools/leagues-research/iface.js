// Interface component decoder (port of tools/cachedump950/dump950_configs.py dec_component) + league interface dump.
const L = require('./lib'), fs = require('fs'), path = require('path');
const HOOKS = ['onLoad', 'onMouseOver', 'onMouseLeave', 'onTargetLeave', 'onTargetEnter', 'onVarpTransmit', 'onInvTransmit', 'onStatTransmit', 'onTimer', 'onOp', 'onUseOnObj', 'onMouseRepeat', 'onClick', 'onClickRepeat', 'onRelease', 'onHold', 'onDrag', 'onDragComplete', 'onScrollWheel', 'onVarcTransmit', 'onVarcstrTransmit', 'hook21', 'hook22', 'hook23', 'hook24'];
const TRIG = ['varpTriggers', 'invTriggers', 'statTriggers', 'varcTriggers', 'varcstrTriggers'];
function comp(b) {
  const r = new L.R(b), c = {};
  let fmt = r.u8(); if (fmt === 255) fmt = -1; c.format = fmt;
  let t = r.u8(); if (t & 0x80) { t &= 0x7f; c.name = r.str(); } c.type = t;
  c.contentType = r.u16(); c.x = r.s16(); c.y = r.s16(); c.w = r.u16(); c.h = r.u16();
  const wm = r.s8(), hm = r.s8(); r.s8(); r.s8();
  if (fmt >= 5 && (wm === 4 || hm === 4)) r.p += 4;
  const parent = r.u16(); c.parent = parent === 65535 ? -1 : parent;
  const flags = r.u8(); c.hidden = !!(flags & 1);
  if (t === 0) { r.u16(); r.u16(); if (fmt < 0) r.u8(); }
  if (t === 5) { c.sprite = r.i32(); r.u16(); r.u8(); r.u8(); r.u8(); r.i32(); r.u8(); r.u8(); r.i32(); if (fmt >= 3) r.u8(); }
  if (t === 6) { c.model = r.bigsmart(); const f = r.u8(); if (f & 1) r.p += 12; else if (f & 2) r.p += 14; r.bigsmart(); if (wm !== 0) r.u16(); if (hm !== 0) r.u16(); }
  if (t === 10) { if (![6, 9, 11].includes(fmt)) throw new Error('t10 fmt'); r.p += 38; }
  if (t === 4 || t === 10) { r.bigsmart(); if (fmt >= 2) r.u8(); c.text = r.str(); r.u8(); r.u8(); r.u8(); r.u8(); r.i32(); r.u8(); if (fmt >= 0) r.u8(); }
  if (t === 3) { r.i32(); r.u8(); r.u8(); }
  if (t === 9) { r.u8(); r.i32(); r.u8(); }
  if ([11, 12, 13, 15, 16].includes(t)) {
    if (t === 11 || t === 15) r.p += t === 11 ? 6 : 10;
    else {
      r.p += t === 12 ? 33 : t === 13 ? 39 : 5;
      if (t === 16) { const n = r.i32(); r.p += n; const k = r.u16(); r.p += 4 * k; r.p += 87; }
      r.bigsmart(); r.u8(); c.nativeLabel = r.str(); r.p += t === 12 ? 10 : 86;
    }
  }
  if (![0, 3, 4, 5, 6, 9, 10, 11, 12, 13, 15, 16].includes(t)) throw new Error('type ' + t);
  const wide = [6, 9, 11].includes(fmt);
  if (wide) r.p += fmt === 6 ? (t === 0 ? 12 : t === 5 ? 8 : 4) : ((t === 0 || t === 5) ? 9 : 5);
  const mask = wide ? r.i32() : r.u24();
  for (;;) { const k = r.u8(); if (k === 0) break; r.p += 3; }
  c.opBase = r.str();
  const menu = r.u8(); const ops = []; for (let i = 0; i < (menu & 15); i++) ops.push(r.str()); if (ops.length) c.ops = ops;
  const cur = menu >> 4; if (cur > 0) r.p += 3; if (cur > 1) r.p += 3;
  c.pauseText = r.str(); r.u8(); r.u8(); r.u8(); c.targetVerb = r.str();
  if ((mask >> 11) & 0x7f) r.p += 6;
  if (fmt >= 0) {
    r.u16(); const params = {};
    for (let n = r.u8(), i = 0; i < n; i++) { const k = r.u24(); params[k] = r.i32(); }
    for (let n = r.u8(), i = 0; i < n; i++) { const k = r.u24(); if (r.u8() !== 0) throw new Error('pstr'); params[k] = r.str(); }
    if (Object.keys(params).length) c.params = params;
  }
  const hooks = {};
  const hook = () => { const n = r.u8(); if (!n) return null; const o = []; for (let i = 0; i < n; i++) { const k = r.u8(); if (k === 0) o.push(r.i32()); else if (k === 1) o.push(JSON.stringify(r.str())); else throw new Error('hook kind'); } return o; };
  for (let i = 0; i < 21; i++) { if (i === 10 && fmt < 0) continue; const h = hook(); if (h) hooks[HOOKS[i]] = h; }
  if (wide) for (let i = 0; i < (fmt === 6 ? 3 : 4); i++) { const h = hook(); if (h) hooks[HOOKS[21 + i]] = h; }
  if (Object.keys(hooks).length) c.hooks = hooks;
  for (const nm of TRIG) { const n = r.u8(); if (n) { c[nm] = []; for (let i = 0; i < n; i++) c[nm].push(r.i32()); } }
  if (r.left()) throw new Error('left ' + r.left());
  return c;
}
function iface(id) {
  const g = L.group(3, id); if (!g) return null;
  const out = [];
  for (const [cid, b] of [...g.entries()].sort((a, b) => a[0] - b[0])) { if (!b.length) continue; try { out.push({ id: cid, ...comp(b) }); } catch (e) { out.push({ id: cid, err: e.message }); } }
  return out;
}
module.exports = { comp, iface };

if (require.main === module) {
  const mode = process.argv[2];
  if (mode === 'search') {
    const rx = new RegExp(process.argv[3], 'i'); const hits = {};
    for (const id of L.ref(3).ids) { const cs = iface(id) || []; for (const c of cs) { const s = [c.name, c.text, ...(c.ops || []), c.opBase, c.nativeLabel, ...Object.values(c.params || {}).filter(x => typeof x === 'string')].filter(Boolean).join(' | '); if (rx.test(s)) (hits[id] = hits[id] || []).push(c.id + ': ' + s.slice(0, 200)); } }
    fs.writeFileSync(path.join(__dirname, 'iface-search.txt'), Object.entries(hits).map(([k, v]) => `IF ${k}\n  ` + v.join('\n  ')).join('\n'));
    for (const [k, v] of Object.entries(hits)) console.log('IF', k, v.length, '|', v.slice(0, 3).join(' || ').slice(0, 300));
  } else {
    const ids = process.argv.slice(3).map(Number);
    const md = [];
    const errs = [];
    for (const id of ids) {
      const cs = iface(id); if (!cs) { md.push(`## Interface ${id}: ABSENT`); continue; }
      md.push(`## Interface ${id} (${cs.length} components)`);
      for (const c of cs) {
        if (c.err) { errs.push(id + ':' + c.id + ' ' + c.err); md.push(`- ${c.id}: DECODE ERROR ${c.err}`); continue; }
        const parts = [];
        if (c.name) parts.push('name=' + JSON.stringify(c.name));
        parts.push('type' + c.type + (c.hidden ? ' hidden' : '') + ' parent=' + c.parent);
        if (c.text) parts.push('text=' + JSON.stringify(c.text.slice(0, 160)));
        if (c.ops) parts.push('ops=' + JSON.stringify(c.ops));
        if (c.opBase) parts.push('opBase=' + JSON.stringify(c.opBase));
        if (c.sprite !== undefined && c.sprite !== -1) parts.push('sprite=' + c.sprite);
        if (c.hooks) parts.push('hooks=' + Object.entries(c.hooks).map(([k, v]) => k + '(' + v.join(',') + ')').join(' '));
        for (const t of TRIG) if (c[t]) parts.push(t + '=' + c[t].join(','));
        if (c.params) parts.push('params=' + JSON.stringify(c.params).slice(0, 200));
        if (c.hooks || c.text || c.ops || c.name || c.parent === -1) md.push(`- ${c.id}: ` + parts.join(' ; '));
      }
      md.push('');
    }
    fs.writeFileSync(path.join(__dirname, mode || 'interfaces.md'), md.join('\n'));
    console.log(md.length, 'lines', errs.length, 'errors', errs.slice(0, 5));
  }
}

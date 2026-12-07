// Find scripts pushing given int constants (component hashes etc.) and enums/structs holding league interface ids.
const L = require('./lib'), fs = require('fs'), path = require('path');
const want = new Map();
for (const [i, c] of [[1465, 9], [1920, 35], [1319, 13], [1431, 11], [910, 90], [1587, 6], [1444, 1070]]) want.set((i << 16) | c, i + ':' + c);
const IFACES = new Set([1361, 1479, 1409, 1442, 1443, 1395, 1396, 1401, 1406, 1512]);
const out = [];
for (const id of L.ref(12).ids) {
  const s = L.script(id);
  s.ins.forEach((ins, n) => {
    if (ins.nm === 'push' && ins.k === 0) {
      if (want.has(ins.arg)) out.push(`script ${id} @${n} pushes ${want.get(ins.arg)} next=${s.ins.slice(n + 1, n + 4).map(x => x.nm + ' ' + x.arg).join(', ')}`);
      if (IFACES.has(ins.arg) && s.ins[n + 1] && /op947|gosub/.test(s.ins[n + 1].nm)) {
        const nxt = s.ins.slice(n + 1, n + 3).map(x => x.nm + ' ' + x.arg).join(', ');
        if (!/^(add|branch)/.test(nxt)) out.push(`script ${id} @${n} pushes iface? ${ins.arg} next=${nxt}`);
      }
    }
  });
}
// enums
for (const g of L.ref(17).ids) {
  const grp = L.group(17, g);
  for (const [f] of grp) {
    let e; try { e = L.enumDef((g << 8) | f); } catch (x) { continue; }
    for (const [k, v] of Object.entries(e.values)) if (typeof v === 'number' && (IFACES.has(v) && e.valType === 97 || IFACES.has(v >>> 16) && v > 65535 && (v & 0xffff) < 400)) { out.push(`enum ${e.id} [${k}] = ${v} (${v > 65535 ? (v >>> 16) + ':' + (v & 0xffff) : 'iface ' + v}) valType=${e.valType}`); }
  }
}
fs.writeFileSync(path.join(__dirname, 'const-refs.txt'), out.join('\n'));
console.log(out.join('\n'));

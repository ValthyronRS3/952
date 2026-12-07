// League script cluster: hits from script-hits.json plus transitive callees in the league id range.
// Lists every var touched (with varbit layout), enum/dbfield constants, and component hashes.
const L = require('./lib'), fs = require('fs'), path = require('path');
const hits = JSON.parse(fs.readFileSync(path.join(__dirname, 'script-hits.json'), 'utf8'));
const NONLEAGUE = new Set([768, 1537, 4747, 5828, 6346, 12096, 14508, 14844, 14847, 14862]);
const seed = hits.map(h => h.id).filter(id => !NONLEAGUE.has(id));
const cluster = new Set(seed), queue = [...seed];
while (queue.length) {
  const s = L.script(queue.pop());
  for (const i of s.ins) if (i.nm === 'gosub' && !cluster.has(i.arg) && ((i.arg >= 20110 && i.arg <= 21130) || process.env.ALLCALLEES)) { cluster.add(i.arg); queue.push(i.arg); }
}
const vars = {}; // key -> {reads:Set, writes:Set}
const dbf = {}, ifs = {};
const LEAGUE_TABLES = new Set([326, 327, 328, 329, 330, 331, 332, 333, 334, 335, 336, 382, 383, 384, 385, 386, 387, 388, 389, 133]);
const touch = (k, sid, w) => { const v = vars[k] = vars[k] || { r: new Set(), w: new Set() }; (w ? v.w : v.r).add(sid); };
for (const sid of [...cluster].sort((a, b) => a - b)) {
  const s = L.script(sid);
  if (!fs.existsSync(path.join(__dirname, 'scripts', sid + '.txt')))
    fs.writeFileSync(path.join(__dirname, 'scripts', sid + '.txt'), `// script ${sid} args int=${s.intArgs} str=${s.strArgs}\n` + L.lines(s), 'utf8');
  s.ins.forEach((i, n) => {
    if (i.nm === 'getvar' || i.nm === 'setvar') { const v = i.arg >>> 0; touch(((v & 0xff) ? 'dom' + (v & 0xff) + ':' : 'varp ') + (v >>> 8), sid, i.nm === 'setvar'); }
    if (i.nm === 'getvarbit' || i.nm === 'setvarbit') touch('varbit ' + ((i.arg >>> 0) >>> 8), sid, i.nm === 'setvarbit');
    if (i.nm === 'push' && i.k === 0) {
      const t = i.arg >>> 12;
      if (LEAGUE_TABLES.has(t) && (i.arg & 15) === 0) { const k = t + ':' + ((i.arg >> 4) & 255); (dbf[k] = dbf[k] || new Set()).add(sid); }
      const iface = i.arg >>> 16;
      if (i.arg > 65536 && iface < 2000 && L.ref(3).files[iface] && L.ref(3).files[iface].includes(i.arg & 0xffff)) { const k = iface; (ifs[k] = ifs[k] || new Set()).add(sid); }
    }
  });
}
const out = ['# League script cluster: ' + cluster.size + ' scripts', '', '## Vars (r=read by, w=written by)'];
const vb = k => { const d = L.varbitDef(+k.split(' ')[1]); return d ? ` = ${['varp', 'varn', 'varc', 'varworld'][d.domain] || 'dom' + d.domain} ${d.base} bits ${d.lo}-${d.hi}` : ''; };
for (const k of Object.keys(vars).sort()) out.push(`${k}${k.startsWith('varbit') ? vb(k) : ''}  r[${[...vars[k].r].join(',')}] w[${[...vars[k].w].join(',')}]`);
out.push('', '## DB fields (table:column) used');
for (const k of Object.keys(dbf).sort((a, b) => { const [x, y] = a.split(':').map(Number), [p, q] = b.split(':').map(Number); return x - p || y - q; })) out.push(`${k}  [${[...dbf[k]].join(',')}]`);
out.push('', '## Interface component hashes pushed (interface: scripts)');
for (const k of Object.keys(ifs).sort((a, b) => a - b)) out.push(`${k}  [${[...ifs[k]].join(',')}]`);
fs.writeFileSync(path.join(__dirname, 'vars-report.txt'), out.join('\n'));
fs.writeFileSync(path.join(__dirname, 'cluster.json'), JSON.stringify([...cluster].sort((a, b) => a - b)));
console.log(out.join('\n'));

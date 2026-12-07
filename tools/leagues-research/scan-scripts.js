// Find league-related CS2 scripts; write disassembly to scripts/<id>.txt and hits to script-hits.json
const L = require('./lib'), fs = require('fs'), path = require('path');
const OUT = path.join(__dirname, 'scripts'); fs.mkdirSync(OUT, { recursive: true });
const VARPS = new Set((process.env.VARPS || '12314').split(',').map(Number));
const VARBITS = new Set((process.env.VARBITS || '58404').split(',').map(Number));
const RX = new RegExp(process.env.RX || 'league|relic|equilibrium', 'i');
const all = {};
for (const id of L.ref(12).ids) all[id] = L.script(id);
const callers = {};
for (const s of Object.values(all)) for (const i of s.ins) if (i.nm === 'gosub') (callers[i.arg] = callers[i.arg] || new Set()).add(s.id);
const hits = [];
for (const s of Object.values(all)) {
  const why = [];
  for (const i of s.ins) {
    if ((i.nm === 'getvar' || i.nm === 'setvar') && (i.arg & 0xff) === 0 && VARPS.has(i.arg >>> 8)) why.push(i.nm + ' varp ' + (i.arg >>> 8));
    if ((i.nm === 'getvarbit' || i.nm === 'setvarbit') && VARBITS.has(i.arg >>> 8)) why.push(i.nm + ' varbit ' + (i.arg >>> 8));
    if (i.nm === 'push' && i.k === 2 && RX.test(i.arg)) why.push('str ' + i.arg);
  }
  if (why.length) {
    hits.push({ id: s.id, name: s.name, why: [...new Set(why)], callers: [...(callers[s.id] || [])] });
    fs.writeFileSync(path.join(OUT, s.id + '.txt'), `// script ${s.id} ${s.name} args int=${s.intArgs} str=${s.strArgs} callers=${[...(callers[s.id] || [])].join(',')}\n` + L.lines(s), 'utf8');
  }
}
fs.writeFileSync(path.join(__dirname, process.env.OUTNAME || 'script-hits.json'), JSON.stringify(hits, null, 1));
console.log(hits.length);
for (const h of hits) console.log(h.id, h.name, '|', h.why.slice(0, 6).join(' ; ').slice(0, 300), '| callers', h.callers.slice(0, 8).join(','));

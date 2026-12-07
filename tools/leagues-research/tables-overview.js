// Summarise dbtables in a range: schema + first rows (strings shown) -> tables-overview.txt
const L = require('./lib'), fs = require('fs'), path = require('path');
const [lo, hi] = (process.argv[2] || '320-390').split('-').map(Number);
const rows = {};
for (const line of fs.readFileSync(path.join(__dirname, 'dbrows-all.jsonl'), 'utf8').split('\n')) { const d = JSON.parse(line); (rows[d.table] = rows[d.table] || []).push(d); }
const out = [];
for (let t = lo; t <= hi; t++) {
  let def; try { def = L.dbtableDef(t); } catch (e) { out.push(`TABLE ${t} ERR ${e.message}`); continue; }
  if (!def) continue;
  const rs = rows[t] || [];
  out.push(`TABLE ${t} rows=${rs.length} cols=` + Object.entries(def.cols).map(([c, v]) => c + ':' + v.types.join('/') + (v.def ? '=' + JSON.stringify(v.def) : '')).join(' '));
  for (const r of rs.slice(0, +(process.argv[3] || 4))) out.push(`  row ${r.id}: ` + Object.entries(r.cols).map(([c, v]) => c + '=' + JSON.stringify(v.values.length === 1 && v.values[0].length === 1 ? v.values[0][0] : v.values)).join(' | ').slice(0, 700));
}
fs.writeFileSync(path.join(__dirname, process.argv[4] || 'tables-overview.txt'), out.join('\n'));
console.log(out.join('\n'));

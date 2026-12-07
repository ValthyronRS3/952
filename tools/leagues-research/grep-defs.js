// String-grep item (19) and object (16) definitions; id = group<<8 | file. Prints matching strings per def.
const L = require('./lib'), fs = require('fs'), path = require('path');
const RX = /equilibrium|league|relic hunter|gateway|havenhythe|guthix greatsword|bria|trophy token|aura token|teleport token|catalyst/i;
const out = [];
for (const [idx, kind] of [[19, 'item'], [16, 'object']]) {
  for (const g of L.ref(idx).ids) {
    const grp = L.group(idx, g); if (!grp) continue;
    for (const [f, b] of grp) {
      const strs = b.toString('latin1').match(/[\x20-\x7e\xa0-\xff]{4,}/g) || [];
      const hit = strs.filter(s => RX.test(s));
      if (hit.length) out.push(`${kind} ${(g << 8) | f}\t${strs.slice(0, 8).join(' | ').slice(0, 300)}`);
    }
  }
  L.R; // keep
}
fs.writeFileSync(path.join(__dirname, 'items-objects-hits.tsv'), out.join('\n'));
console.log(out.length); console.log(out.join('\n').slice(0, 15000));

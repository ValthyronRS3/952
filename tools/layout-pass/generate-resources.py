"""Pin the derived 950 layout schema; cache is read only."""
import sys, json, hashlib, csv
from pathlib import Path
sys.dont_write_bytecode = True
root = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(root / 'tools'))
import cache950 as c
out = root / 'Valthyron952/resources/native950'
evidence = Path(__file__).resolve().parent
rows = json.loads((evidence / 'layout-allowlist-candidate.json').read_text())['entries']
assert len(rows) == 925
definitions = c.archive(2, 62)
# Both exact definitions select integer type 0 and server-permanent lifetime 2.
# Tag7 is a separate flag, not a value codec. Other codecs are deliberately refused.
allowed = {i: raw for i, raw in definitions.items() if raw.hex() in ('030004020700', '0300040200')}
assert len(allowed) == 1082
pins = {}
for i, raw in allowed.items():
    pins[f'2.62.{i}'] = hashlib.sha256(raw).hexdigest()
(out / 'interface-layout-input-950.txt').write_text('# Native950 opcode14 integer VARCs; generated from exact current-cache definitions\n' + '\n'.join(map(str, sorted(allowed))) + '\n')
(out / 'interface-layout-masks-950.tsv').write_text('# VARC\towned layout bits (unsigned hex)\n' + '\n'.join(f"{r['varc']}\t{r['mask']}" for r in rows) + '\n')
visibility = list(csv.DictReader((evidence / 'active-visibility.tsv').open(), delimiter='\t'))
assert len(visibility) == 90
(out / 'interface-layout-visibility-950.tsv').write_text('# layout slot\tactive visibility VARC\n' + '\n'.join(f"{r['layoutSlot']}\t{r['varc']}" for r in visibility) + '\n')
for index, archive, file in [(12, i, 0) for i in (8700,8702,8703,8707,8708,8709,8741,8748,8751,8754,2462,2464,19719,20512)]+[(17,i>>8,i&255) for i in (7717,10781,6629)]+[(3,1475,i) for i in c.archive(3,1475)]:
    pins[f'{index}.{archive}.{file}'] = hashlib.sha256(c.archive(index,archive)[file]).hexdigest()
(out / 'interface-layout-pins-950.properties').write_text(f'count={len(pins)}\n' + '\n'.join(f'{k}={v}' for k,v in sorted(pins.items())) + '\n')
print(f'Generated {len(rows)} layout masks, {len(allowed)} typed input definitions, {len(visibility)} visibility rows, {len(pins)} pins')

"""Insert the farming wiki pass patch varbits and parent varps into ui-bindings-950.json (text insert, no reformat)."""
import json

PATH = 'wt/farming/resources/native950/ui-bindings-950.json'
raw = open(PATH, 'rb').read()
nl = '\r\n' if b'\r\n' in raw else '\n'
text = raw.decode('utf-8')
data = json.loads(text)
rows = [l.split('\t') for l in open('out/pingen.txt') if l.startswith('VARBIT\t')]
note_v = ("Paired 950 object %s opcode 207/208 selects the private crop model through this varbit. Farming wiki pass "
          "2026-09-26; object/varbit/parent records pinned in farming-fourthpass-950.properties and decoded from 2/69 by "
          "temp/farming/probes/PinGen.java.")
note_p = ("Reviewed parent of the Farming wiki pass patch varbits declared above (decoded from the 950 cache's 2/69 "
          "baseVar for each patch object's configFileId). VarsManager combines private crop slices and preserves "
          "unrelated bits before the native varp update. Parent record is pinned in farming-fourthpass-950.properties.")
entries = []
parents = []
for r in rows:
    obj, varbit, varp, lo, hi = r[1], int(r[2]), int(r[3]), int(r[4]), int(r[5])
    key = 'farming_patch_' + obj
    if key in data['vars']:
        continue
    entries.append((key, {'kind': 'varbit', 'id': varbit, 'varp': varp, 'bits': '%d..%d' % (lo, hi),
                          'maxValue': (1 << (hi - lo + 1)) - 1, '_note': note_v % obj}))
    known = any(isinstance(v, dict) and v.get('kind') == 'varp' and v.get('id') == varp for v in data['vars'].values())
    if not known and varp not in [p for p, _ in parents]:
        parents.append((varp, {'kind': 'varp', 'id': varp, 'maxValue': 2147483647, '_note': note_p}))
block = []
for key, v in entries + [('farming_state_%d' % p, v) for p, v in parents]:
    body = json.dumps(v, indent=2).split('\n')
    block.append('    "%s": %s' % (key, (nl + '    ').join(body)))
anchor = '    "farming_patch_7807": {'
i = text.index(anchor)
j = text.index('    },', i) + len('    },')
text = text[:j] + nl + (',' + nl).join(block) + ',' + text[j:]
json.loads(text)
open(PATH, 'wb').write(text.encode('utf-8'))
print('varbits', len(entries), 'parents', [p for p, _ in parents])

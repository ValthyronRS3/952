"""Pin the independently decoded Blightbound and Ranged cape census, including negative forms."""
from pathlib import Path
import sys, hashlib, json
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as cache
rows=Path('protocol-analysis/combat-authenticity-2026-09-30-bolt-support-cache.tsv').read_text(encoding='utf-8-sig').splitlines()
ids=[int(row.split('\t')[0]) for row in rows if '\t' in row and ('blightbound' in row.lower() or 'cape' in row.lower())]
addresses={(19,i>>8,i&255) for i in ids}
addresses.update((22,i>>5,i&31) for i in [24339,35375,52774,14941])
addresses.update((2,11,i) for i in [277,4244,6186,2795,3793,5524,5525,5527,5200,3382,3385])
pins=[]
for index,group,file in sorted(addresses):
 raw=cache.archive(index,group)[file]
 assert raw,(index,group,file)
 pins.append(f'{index}.{group}.{file}={hashlib.sha256(raw).hexdigest()}')
Path('Valthyron952/resources/native950/ranged-ammo-economy-950.properties').write_text('# Blightbound break prevention and Ranged master cape save, verified950 identities.\ncount='+str(len(pins))+'\n'+'\n'.join(pins)+'\n',encoding='utf-8')
Path('protocol-analysis/combat-authenticity-2026-09-30-ranged-economy-cache.json').write_text(json.dumps({'item_ids':ids,'pins':len(pins),'structs':{i:cache.params(i) for i in [24339,35375,52774,53450]}},indent=2),encoding='utf-8')
print('Pinned',len(pins),'cache files,',len(ids),'candidate items')

import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
rows=[]
for path in (Path(c.CACHE)/'19').glob('*.dat'):
 group=int(path.stem)
 for file,raw in c.archive(19,group).items():
  for family in (51673,51674):
   if b'\x00'+(3203).to_bytes(3,'big')+family.to_bytes(4,'big') in raw:
    rows.append({'id':group*256+file,'family':family,'sha256':hashlib.sha256(raw).hexdigest()})
rows.sort(key=lambda r:r['id'])
Path('protocol-analysis/combat-authenticity-2026-09-30-tectonic-census.json').write_text(json.dumps(rows,indent=2)+'\n')
print('CANDIDATES',len(rows));print(' '.join(str(r['id']) for r in rows))

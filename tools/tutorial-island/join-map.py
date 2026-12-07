import json,re
from pathlib import Path
base=Path('tools/tutorial-island');defs={}
for line in (base/'cache-definitions.txt').read_text(encoding='utf-8-sig').splitlines():
 if not line.startswith('OBJ\t'): continue
 p=line.split('\t');defs[int(p[1])]=p[2:]
rows=[]
for oid,x,y,p,t,r in json.loads((base/'locs.json').read_text()):
 d=defs.get(oid)
 if not d: continue
 if not any(k in d[0].lower() for k in ['tree','door','gate','ladder','rock','furnace','forge','anvil','sink','range','altar','bank','fire']):continue
 if (3770<=x<=3860 and 4220<=y<=4295) or (3645<=x<=3710 and 4290<=y<=4345):rows.append([oid,*d,x,y,p,t,r])
(base/'interactive-map.tsv').write_text('id\tname\toptions\tvariables\tx\ty\tplane\tshape\trotation\n'+'\n'.join('\t'.join(map(str,row)) for row in rows),encoding='utf8')
print((base/'interactive-map.tsv').read_text())

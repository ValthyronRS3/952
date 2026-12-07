import sys,json
from pathlib import Path
sys.path.insert(0,str(Path.cwd()/'tools'))
from map950 import load_region
rows=[]
for rx,ry in [(59,66),(59,67),(60,66),(60,67),(57,67),(58,67)]:
 gid,settings,locs=load_region(rx,ry)
 for oid,x,y,p,t,r in locs: rows.append((oid,x+rx*64,y+ry*64,p,t,r))
Path('tools/tutorial-island/locs.json').write_text(json.dumps(rows),encoding='utf8')
Path('tools/tutorial-island/objectids.txt').write_text(','.join(map(str,sorted(set(r[0] for r in rows)))),encoding='ascii')
print('Saved',len(rows),'placements,',len(set(r[0] for r in rows)),'definitions')

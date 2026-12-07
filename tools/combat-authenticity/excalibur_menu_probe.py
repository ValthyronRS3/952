import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c,verify_950_lodestones as d,verify_950_ui_scripts as cs
values={54934<<8,18401,(1462<<16)|31};needles=[x.to_bytes(4,'big') for x in values];result={}
for path in (Path(c.CACHE)/'12').glob('*.dat'):
 sid=int(path.stem);raw=c.archive(12,sid)[0]
 if not any(n in raw for n in needles) and sid not in (18401,9227):continue
 try:ins,tail=cs.decode(raw,d.INVERSE,cs.WIDTHS950_CLIENT)
 except Exception:continue
 hits=[i for i,r in enumerate(ins) if r[2] in (0x30,0x195,0x1ca,0x895) and r[3] in values or r[2]==0x511 and r[3][0]==0 and r[3][1] in values]
 if hits or sid in(18401,9227):result[sid]={'hits':hits,'sha256':hashlib.sha256(raw).hexdigest(),'instructions':cs.lines(ins),'switches':d.switches(tail)}
Path('protocol-analysis/combat-authenticity-2026-09-30-excalibur-menu.json').write_text(json.dumps(result,indent=2)+'\n')
for sid,row in result.items():
 print('SCRIPT',sid,'refs',row['hits'])
 for i in row['hits']:print('\n'.join(row['instructions'][max(0,i-7):i+12]))

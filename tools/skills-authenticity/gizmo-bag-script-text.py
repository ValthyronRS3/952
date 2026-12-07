import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
hits={}
for file in (Path(c.CACHE)/'12').glob('*.dat'):
 sid=int(file.stem)
 try:
  raw=c.archive(12,sid)[0]
  if not any(t in raw.lower() for t in [b'gizmo',b'no perks']):continue
  ins,tail=v.script(sid)
  strings=[arg[1] for _,_,op,arg,_ in ins if op==0x511 and arg[0]==2 and any(t in arg[1].lower() for t in ['gizmo','no perks'])]
  if strings:hits[sid]={'strings':strings,'args':[int.from_bytes(tail[n:n+2],'big') for n in (10,12,14)]}
 except (KeyError,ValueError,IndexError):pass
print(json.dumps(hits,indent=2))

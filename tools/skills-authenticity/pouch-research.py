import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
hits={};targets={24204,24205,5509,5510,5512,5514,58451}
for file in (Path(c.CACHE)/'12').glob('*.dat'):
 sid=int(file.stem)
 try:
  raw=c.archive(12,sid)[0]
  if not any(t.to_bytes(4,'big') in raw for t in targets):continue
  ins,tail=v.script(sid)
  found=[arg[1] for _,_,op,arg,_ in ins if op==0x511 and arg[0]==0 and arg[1] in targets]
  if found:hits[sid]={'items':found,'args':[int.from_bytes(tail[n:n+2],'big') for n in (10,12,14)]}
 except (KeyError,ValueError,IndexError):pass
out=root/'protocol-analysis/skills-authenticity-validation-20260929/pouch-script-hits.json'
out.write_text(json.dumps(hits,indent=2));print(json.dumps(hits,indent=2))

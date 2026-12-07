import sys,json,struct
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
getvar=next(k for k,v in d.INVERSE.items() if v==0x1ca)
needle=getvar.to_bytes(2,'big')
result={}; failures=0; decoded=0
for path in (Path(c.CACHE)/'12').glob('*.dat'):
 try:
  sid=int(path.stem);raw=c.archive(12,sid)[0]
  if needle not in raw:continue
  ins,tail=cs.decode(raw,d.INVERSE,cs.WIDTHS950_CLIENT);decoded+=1
  wanted=[(at,op,arg) for at,(_,_,op,arg,_) in enumerate(ins) if op==0x1ca and (arg>>24) not in (0,2)]
  if wanted:result[sid]={'vars':wanted,'instructions':cs.lines(ins),'switches':d.switches(tail)}
 except Exception as e:
  failures+=1
  if failures<4:print(type(e).__name__,str(e),flush=True)
Path('protocol-analysis/combat-authenticity-2026-09-30-npcvar-script-census.json').write_text(json.dumps(result,indent=2),encoding='utf8')
print('native getvar',hex(getvar),'decoded',decoded,'matching',len(result),'failures',failures)
for sid,x in result.items():print(sid,x['vars'])


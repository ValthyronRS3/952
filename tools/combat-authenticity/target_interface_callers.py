import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
result={};failed=0
for path in (Path(c.CACHE)/'12').glob('*.dat'):
 sid=int(path.stem);raw=c.archive(12,sid)[0]
 if b'\x05\xd0' not in raw and b'\x00\x6d\x94' not in raw:continue
 try:
  ins,tail=cs.decode(raw,d.INVERSE,cs.WIDTHS950_CLIENT)
  hits=[(at,arg) for at,(_,_,op,arg,_) in enumerate(ins) if op==0x511 and isinstance(arg,tuple) and arg[0]==0 and (arg[1]>>16==1488 or arg[1]==28052)]
  if hits:result[sid]={'hits':hits,'instructions':cs.lines(ins),'switches':d.switches(tail)}
 except Exception:failed+=1
Path('protocol-analysis/combat-authenticity-2026-09-30-target-interface-callers.json').write_text(json.dumps(result,indent=2),encoding='utf8')
print('matching',len(result),'failed',failed)
for sid,x in result.items():print(sid,x['hits'])

import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import verify_950_lodestones as s
import verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent/'appearance-evidence'
ids=[7937,7936,7888,7893,7901,15551,15587,15574,15569,15560,15656,16899,9344]
seen=set();todo=ids[:]
while todo:
 sid=todo.pop()
 if sid in seen:continue
 seen.add(sid)
 ins,tail=cs.decode(s.cache.archive(12,sid)[0],s.INVERSE,cs.WIDTHS950_CLIENT)
 (out/f'cs{sid}.txt').write_text('\n'.join(f'{i:04d} {v}' for i,v in enumerate(cs.lines(ins)))+'\nSWITCHES '+str(s.switches(tail)),encoding='utf-8')
 for _,_,op,arg,_ in ins:
  if op==0x895 and arg not in seen:todo.append(arg)
print(len(seen),sorted(seen))


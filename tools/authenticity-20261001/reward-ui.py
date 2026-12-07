import sys,json
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
sys.path.insert(0,str(Path('Valthyron952/tools/retaliate').resolve()));import _cache950 as d
import verify_950_lodestones as l
import verify_950_ui_scripts as s
ids=set()
for face in (168,856):
 rows={str(i):d.decode_component(b) for i,b in c.archive(3,face).items()};Path(f'tools/authenticity-20261001/reward-interface-{face}.json').write_text(json.dumps(rows,indent=2,default=str))
 for k,row in rows.items():
  shown={k:v for k,v in row.items() if v and(k in ('text','options','ops','eventMask','parent') or k.startswith('on'))}
  if shown:print(face,k,shown)
  ids.update(v[0] for k,v in row.items() if k.startswith('on') and isinstance(v,list) and v and isinstance(v[0],int))
for sid in sorted(ids):
 ins,tail=l.script(sid);Path(f'tools/authenticity-20261001/reward-script-{sid}.txt').write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+x for i,x in enumerate(s.lines(ins))))
print('SCRIPTS',ids)

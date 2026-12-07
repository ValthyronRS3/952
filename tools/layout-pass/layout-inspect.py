import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent
w=json.loads((out/'interfaces.json').read_text())
ids=set()
for k,v in w.items():
 if k.startswith('1475:'):
  useful={key:val for key,val in v.items() if key.startswith('on') or key in ('text','ops','optionMask')}
  if useful:print(k,useful)
  ids.update(val[0] for key,val in v.items() if key.startswith('on') and isinstance(val,list) and val and isinstance(val[0],int))
for key in ('1477:693','1477:806'):
 print(key,w.get(key))
for sid in sorted(ids|{20512,8387,8382,8705,8390,8182,8186,8178}):
 ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
 (out/('cs'+str(sid)+'.txt')).write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+line for i,line in enumerate(cs.lines(ins))),encoding='utf-8')
 print('SCRIPT',sid,'gosubs',sorted({x[3] for x in ins if x[2]==0x895}))

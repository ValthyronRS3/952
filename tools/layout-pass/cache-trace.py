import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
import verify_950_components as ui
out=Path(__file__).resolve().parent
widgets={}
for face in (1474,1475,1477):
 for component,b in c.archive(3,face).items():
  try:v=ui.decode(b)
  except Exception as e:v={'error':str(e),'hex':b.hex()}
  widgets[str(face)+':'+str(component)]=v
(out/'interfaces.json').write_text(json.dumps(widgets,indent=2),encoding='utf-8')
slots={str(k):dict(struct=v,params=c.params(v)) for k,v in c.enum(7716).items() if v>=0}
(out/'slots.json').write_text(json.dumps(slots,indent=2),encoding='utf-8')
for k,v in widgets.items():
 if not k.startswith('1477:') and (v.get('text') or v.get('options') or v.get('hooks')):print(k,json.dumps(v))
for k,v in slots.items():
 if any(x in str(v).lower() for x in ('edit','preset','layout')):print('SLOT',k,v)
ids=set(map(int,sys.argv[1:])) if len(sys.argv)>1 else {8179,8181,8182,8146,8186,8190,8191,10068,5588,5589,8411,8491,1362,8682,8178,20343,15532}
for sid in sorted(ids):
 ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
 (out/('cs'+str(sid)+'.txt')).write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+line for i,line in enumerate(cs.lines(ins))),encoding='utf-8')

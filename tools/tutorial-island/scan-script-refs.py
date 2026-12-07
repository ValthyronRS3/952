import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as text
from inspect_native947_interface_slots import reference
out=root/'tools/tutorial-island'
wanted={39917,49044,60098};rows=[];bad=0
for sid in reference(12):
 try:ins,tail=d.cs2.decode(c.archive(12,sid)[0],d.INVERSE,d.cs2.WIDTHS950_CLIENT)
 except Exception:bad+=1;continue
 hits=[(i,op,arg) for i,(_,_,op,arg,_) in enumerate(ins) if op==0x30 and isinstance(arg,int) and (arg>>8) in wanted]
 if hits:
  rows.append(dict(script=sid,hits=hits))
  (out/('script-'+str(sid)+'.txt')).write_text('SCRIPT '+str(sid)+' SWITCHES '+repr(d.switches(tail))+'\n'+'\n'.join(str(i)+' '+l for i,l in enumerate(text.lines(ins))),encoding='utf8')
(out/'onboarding-script-refs.json').write_text(json.dumps(dict(rows=rows,decodeFailures=bad),indent=2),encoding='utf8')
print(json.dumps(dict(rows=rows,decodeFailures=bad)))

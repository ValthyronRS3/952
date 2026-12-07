import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
b=Path(__file__).resolve().parent;sys.path.insert(0,str(b.parent))
import cache950 as c
import verify_950_components as w
import verify_950_lodestones as s
import verify_950_ui_scripts as cs
out=b/'appearance-evidence'
rows=[]
for slot,raw in c.archive(3,798).items():
 d=w.decode(raw);rows.append({'slot':slot,**d})
 if d.get('text') or d.get('ops') or d.get('onLoad') or d.get('onOp'):print(slot,{k:d[k] for k in ['text','ops','onLoad','onOp'] if d.get(k)})
(out/'798.json').write_text(json.dumps(rows,indent=2,default=str))
for v in [15582,15583,15584,15585,15586,15587,15588,19611]:
 ins,tail=cs.decode(c.archive(12,v)[0],s.INVERSE,cs.WIDTHS950_CLIENT)
 (out/f'cs{v}.txt').write_text('\n'.join(f'{i:04d} {l}' for i,l in enumerate(cs.lines(ins)))+'\nSWITCHES '+repr(s.switches(tail)))


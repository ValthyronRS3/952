import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent
targets={8702,19719,19720,19721};hits=[]
for p in (root/'cache/12').glob('*.dat'):
 sid=int(p.stem)
 try:ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
 except Exception:continue
 for pc,i in enumerate(ins):
  if (i[2]==0x895 and i[3] in targets) or (i[2]==0x195 and i[3]==35697664):
   hits.append({'script':sid,'pc':pc,'target':i[3],'context':cs.lines(ins[max(0,pc-7):pc+8])})
   (out/('cs'+str(sid)+'.txt')).write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+line for i,line in enumerate(cs.lines(ins))),encoding='utf-8')
(out/'script-references.json').write_text(json.dumps(hits,indent=2),encoding='utf-8')
print('hits',len(hits),'scripts',sorted({v['script'] for v in hits}))
for v in hits:print(v)

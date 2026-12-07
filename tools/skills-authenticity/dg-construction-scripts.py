import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=root/'protocol-analysis/skills-authenticity-validation-20260929/dg-construction'
hits=[]
for p in (root/'cache/12').glob('*.dat'):
 sid=int(p.stem)
 try:ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
 except Exception:continue
 for pc,i in enumerate(ins):
  if i[2]==0x511 and isinstance(i[3],tuple) and i[3][0]==0 and (i[3][1]>>16)==995:
   hits.append({'script':sid,'pc':pc,'value':i[3][1]})
   (out/('cs'+str(sid)+'.txt')).write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(n)+' '+line for n,line in enumerate(cs.lines(ins))),encoding='utf-8')
(out/'script-references.json').write_text(json.dumps(hits,indent=2),encoding='utf-8')
print('995 script refs:',sorted({v['script'] for v in hits}))

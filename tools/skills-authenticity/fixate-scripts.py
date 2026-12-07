import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=root/'protocol-analysis/skills-authenticity-validation-20260929/fixate-scripts'
out.mkdir(exist_ok=True)
hits=[]
targets={43909,50684}
for file in (root/'cache/12').glob('*.dat'):
    sid=int(file.stem)
    try: ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
    except Exception: continue
    for pc,i in enumerate(ins):
        if i[2]==0x511 and i[3][0]==0 and i[3][1] in targets:
            hits.append({'script':sid,'pc':pc,'target':i[3][1],'context':cs.lines(ins[max(0,pc-8):pc+10])})
            (out/('script-'+str(sid)+'.txt')).write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+line for i,line in enumerate(cs.lines(ins))),encoding='utf8')
(out/'references.json').write_text(json.dumps(hits,indent=2),encoding='utf8')
print(json.dumps(hits,indent=2))

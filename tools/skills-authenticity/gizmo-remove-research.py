from pathlib import Path
import sys,json,struct
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_components as ui
import verify_950_lodestones as scripts
rows={};ids=set()
for f,b in c.archive(3,1714).items():
    d=ui.decode(b);rows[f]=d
    print(f,{k:v for k,v in d.items() if k in ('type','text','sprite','parent','x','y','w','h','ops','optionMask','contentType') or k.startswith('on')})
    for k,v in d.items():
        if k.startswith('on') and isinstance(v,list) and v and isinstance(v[0],int):ids.add(v[0])
print('ARITIES',{n:struct.unpack('>I6H',scripts.script(n)[1][:16]) for n in sorted(ids)})
(root/'protocol-analysis/skills-authenticity-validation-20260929/gizmo-remove-ui.json').write_text(json.dumps(rows,indent=2))

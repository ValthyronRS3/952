import sys,re,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'))
import cache950 as c
hits=[]
for file in (root/'cache/3').glob('*.dat'):
    face=int(file.stem)
    for cid,raw in c.archive(3,face).items():
        strings=[s.decode('cp1252',errors='replace') for s in re.findall(rb'[\x20-\x7e]{5,}',raw)]
        wanted=[s for s in strings if any(w in s.lower() for w in ('bound item','bind pool','bind setup','bound loadout','unbind','drag bound'))]
        if wanted:hits.append({'face':face,'component':cid,'strings':wanted})
out=root/'protocol-analysis/skills-authenticity-validation-20260929/dg-bind-ui-hits.json'
out.write_text(json.dumps(hits,indent=2))
print(json.dumps(hits,indent=2))

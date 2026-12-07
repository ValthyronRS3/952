import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'))
import cache950 as c
targets={58482,58496,58493}
found={str(k):[] for k in targets}
for path in sorted((root/'cache'/'17').glob('*.dat')):
    group=int(path.stem)
    for file,data in c.archive(17,group).items():
        if not any(n.to_bytes(4,'big') in data for n in targets): continue
        id=group*256+file
        try: values=c.enum(id)
        except Exception: continue
        for target in targets:
            if target in values.values():
                found[str(target)].append({'enum':id,'values':values})
out=root/'protocol-analysis/skills-authenticity-validation-20260929/runecrafting-grip-enums.json'
out.write_text(json.dumps(found,indent=2))
for k,rows in found.items(): print(k,[(r['enum'],len(r['values'])) for r in rows])

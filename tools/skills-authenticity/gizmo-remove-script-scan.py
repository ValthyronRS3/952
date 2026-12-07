from pathlib import Path
import sys,json
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as scripts
import verify_950_components as ui
found=[]
for file in (root/'cache/12').glob('*.dat'):
    n=int(file.stem)
    try:ins,_=scripts.script(n)
    except Exception:continue
    hits=[(i,t[3]) for i,t in enumerate(ins) if t[2]==0x511 and isinstance(t[3],tuple) and ((isinstance(t[3][1],int) and t[3][1]>>16==1714) or (isinstance(t[3][1],str) and 'dissolv' in t[3][1].lower()))]
    if hits:found.append((n,hits));print('SCRIPT',n,hits)
for file in (root/'cache/3').glob('*.dat'):
    n=int(file.stem);rows=c.archive(3,n)
    joined=b''.join(rows.values()).lower()
    if (b'cancel' in joined and b'\x00ok\x00' in joined) or b'dissolv' in joined:
        print('CONFIRM_CANDIDATE',n,[(f,ui.decode(b).get('text'),ui.decode(b).get('ops')) for f,b in rows.items() if b'cancel' in b.lower() or b'\x00ok\x00' in b.lower() or b'dissolv' in b.lower()])
(root/'protocol-analysis/skills-authenticity-validation-20260929/gizmo-remove-script-refs.json').write_text(json.dumps(found,indent=2))

import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import cache950 as c
import verify_950_components as w
out=Path(__file__).resolve().parent/'appearance-evidence'
out.mkdir(exist_ok=True)
for face in [1420,900,1311]:
 rows=[]
 for slot,raw in c.archive(3,face).items():
  d=w.decode(raw); rows.append({'slot':slot,'sha256':hashlib.sha256(raw).hexdigest(),**d})
 (out/f'{face}.json').write_text(json.dumps(rows,indent=2,default=str))
 print(face, len(rows))
 for r in rows:
  if r.get('text') or r.get('ops') or r.get('onLoad') or r.get('onOp'): print(r['slot'],{k:r[k] for k in ['text','ops','onLoad','onOp'] if r.get(k)})

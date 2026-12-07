import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
out=root/'tools/tutorial-island'
rows={str(sid):c.params(sid) for sid in range(44109,44162)}
(out/'tutorial-tracker-structs.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
print(json.dumps(dict(list(rows.items())[:3]),indent=2));print(c.enum(15493))

"""Inspect shared boss-count variables against server boss identities (no writes)."""
import json
from pathlib import Path
root=Path(__file__).resolve().parents[1]
rows=json.loads((root/'protocol-analysis/achievements-950/catalogue.json').read_text())
seen=set()
for d in rows:
    if not d.get('name') or d.get('17'): continue
    desc=' '.join(text for variant,text in d.get('descriptions',[]) if variant==0)
    if not desc.startswith('Defeat '):continue
    counts=[c for c in d.get('35',[]) if c['target']>=5]
    if counts and desc not in seen:
        seen.add(desc)
        print(d['id'], desc, [(c['ids'],c['target']) for c in counts])

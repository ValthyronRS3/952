import sys, hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from cache950 import archive
root=Path(__file__).resolve().parents[2]
ids=[52495,52532]+list(range(52580,52587))
lines=['# Current Wiki quiver37098474; details37023378. Paired950 exact item identities.',f'count={len(ids)}']
for i in ids:
    raw=archive(19,i>>8)[i&255]
    assert raw
    lines.append(f'19.{i>>8}.{i&255}={hashlib.sha256(raw).hexdigest()}')
out=root/'Valthyron952/resources/native950/pernix-combat-950.properties'
out.write_text('\n'.join(lines)+'\n',encoding='utf-8')
print(f'PASS {len(ids)} exact quiver pins')

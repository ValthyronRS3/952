import sys, hashlib
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from cache950 import archive
root = Path(__file__).resolve().parents[2]
ids = [36519,36520,36521,36522,36523,36524,36525,36526,36527,36528,36529,36530,
       30008,30011,28611,28614,29857,29860,36725,36390]
keys = [(19, i >> 8, i & 255) for i in ids] + [(2,69,32459),(12,670,0),(12,12199,0)]
lines = ['# T90 internal armour, exact selected revision950 item and Check UI records.',f'count={len(keys)}']
for index, group, file in keys:
    raw=archive(index,group)[file]
    assert raw
    lines.append(f'{index}.{group}.{file}={hashlib.sha256(raw).hexdigest()}')
target=root/'tools/combat-authenticity/internal-armour-combat-950.staged.properties'
target.write_text('\n'.join(lines)+'\n',encoding='utf-8')
print(f'PASS {len(keys)} exact cache pins -> {target}')

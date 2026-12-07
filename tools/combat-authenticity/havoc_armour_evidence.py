"""Verified950 Herald of Chaos membership/passive and Havoc status identities."""
import hashlib
import sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import cache950 as cache
items = (53375,53376,53377,53378,53379,53380,53381,53382,53383,53384,53385,53386,53434,53435,53436,53437)
keys = [(19, n >> 8, n & 255) for n in items]
keys += [(22, n >> 5, n & 31) for n in (46212,46213)]
lines = ['# Herald of Chaos36964588; Vestments37034002; Berserk37076070 (33+10 ticks).', 'count=18']
for index, archive, file in keys:
    lines.append(f'{index}.{archive}.{file}={hashlib.sha256(cache.archive(index, archive)[file]).hexdigest()}')
content = '\n'.join(lines) + '\n'
path = ROOT / 'Valthyron952/resources/native950/havoc-armour-950.properties'
if '--write' in sys.argv:
    path.write_text(content, encoding='ascii')
else:
    assert path.read_text(encoding='ascii') == content
print('PASS Havoc armour: 18 pinned definitions')

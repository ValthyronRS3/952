"""Verify Asylum ring identities and their current950 debuff structure."""
import hashlib
import sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import cache950 as cache
keys = [(19, n >> 8, n & 255) for n in (32525, 44564)]
keys.append((22, 44793 >> 5, 44793 & 31))
assert cache.params(44793)[2794] == "Your Asylum surgeon's ring will not activate for at least 30 seconds."
lines = ['# Current Wiki37168586/37048822; Asylum32525/44564 and status44793.']
for index, archive, file in keys:
    digest = hashlib.sha256(cache.archive(index, archive)[file]).hexdigest()
    lines.append(f'{index}.{archive}.{file}={digest}')
text = '\n'.join(lines) + '\n'
path = ROOT / 'Valthyron952/resources/native950/adrenaline-cost-950.properties'
if '--write' in sys.argv:
    path.write_text(text, encoding='ascii')
else:
    assert path.read_text(encoding='ascii') == text
print('PASS Asylum adrenaline: 3 pinned definitions')

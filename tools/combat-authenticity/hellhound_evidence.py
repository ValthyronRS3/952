"""Reproducible current950 Hellhound identity and model pins; mechanics use cited current Wiki revisions."""
import hashlib
import sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import cache950 as cache
keys = [(19, n >> 8, n & 255) for n in (49411, 49413)]
keys += [(18, 26875 >> 7, 26875 & 127), (47, 125799, 0), (47, 125801, 0)]
lines = ['# Wiki Hellhound37157915, Binding contract37157909, Soul Food36965344; verified950 models.']
for index, archive, file in keys:
    lines.append(f'{index}.{archive}.{file}={hashlib.sha256(cache.archive(index, archive)[file]).hexdigest()}')
text = '\n'.join(lines) + '\n'
path = ROOT / 'Valthyron952/resources/native950/hellhound-950.properties'
if '--write' in sys.argv:
    path.write_text(text, encoding='ascii')
else:
    assert path.read_text(encoding='ascii') == text
print('PASS Hellhound: 5 pinned definitions/models')

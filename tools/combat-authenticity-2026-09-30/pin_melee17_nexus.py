"""Append exact cache950 admission/passive dependencies; preserve previous verified pins."""
from pathlib import Path
import sys, hashlib
sys.dont_write_bytecode = True
sys.path.insert(0, 'tools')
import cache950 as cache

def append(path, addresses):
    path = Path(path)
    content = path.read_text(encoding='utf-8')
    existing = {line.split('=', 1)[0] for line in content.splitlines() if '=' in line}
    added = []
    for index, group, file in addresses:
        key = f'{index}.{group}.{file}'
        if key in existing:
            continue
        raw = cache.archive(index, group)[file]
        assert raw, key
        added.append(f'{key}={hashlib.sha256(raw).hexdigest()}')
        existing.add(key)
    if added:
        path.write_bytes((content.rstrip()+'\n# Iteration17 current special/passive ownership.\n'+'\n'.join(added)+'\n').encode('utf-8'))
    print(path.name, 'added', len(added))

items = [4151,13444,15441,15442,15443,15444,23691,36621,7158,13430,23696,
         4152,7159,4178,14661,36622,54599,54600,54601,54602,25932]
append('Valthyron952/resources/native950/melee-weapon-specials-950.properties', [(19,i>>8,i&255) for i in items])
append('Valthyron952/resources/native950/necromancy-abilities-950.properties',
       [(19,i>>8,i&255) for i in [56143,59358,59360]]+
       [(22,i>>5,i&31) for i in [49089,52075]]+[(2,11,8928),(2,11,7382)])

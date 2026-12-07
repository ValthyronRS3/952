#!/usr/bin/env python3
"""Verify exact native empty-page components; --write only generates server fingerprint resources."""
import sys,hashlib,json
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as u
ROOT=Path(__file__).resolve().parents[2];u.cs.cache.FLAT=ROOT/'cache';cache=u.cs.cache
pins={};components={}
for face in [1029,1784,1802,1343]:
    components[face]={}
    for child,raw in cache.archive(3,face).items():
        pins[f'3.{face}.{child}']=hashlib.sha256(raw).hexdigest();components[face][child]=u.decode(raw)
for script in [9598,12693,12694,14441,18239,18244,18248,18250]:pins[f'12.{script}.0']=hashlib.sha256(cache.archive(12,script)[0]).hexdigest()
assert components[1029][101]['onLoad'][0]==9524
assert components[1029][102]['parent']==99 and components[1029][102]['text']=='Retrieving poll information'
assert components[1784][1]['parent']==6 and components[1784][1]['text']=='There is currently no active seasonal event.'
assert components[1802][0]['parent']==-1
assert components[1343][42]['parent']==80 and components[1343][80]['parent']==40
assert components[1343][39]['onVarpTransmit']==[18248]
output=''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
path=ROOT/'Valthyron952/resources/native950/community-pages-950.properties'
if '--write' in sys.argv:path.write_text(output,encoding='ascii')
else:assert path.read_text()==output,'Community page cache bindings changed'
print('PASS native Community/Challenges empty-state bindings:',len(pins))

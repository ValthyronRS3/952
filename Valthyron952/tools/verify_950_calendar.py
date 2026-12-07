#!/usr/bin/env python3
"""Calendar lifecycle contract from the paired950 cache; --write regenerates fingerprints."""
import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as u
ROOT=Path(__file__).resolve().parents[2]
j=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())
i={int(v['opcode950'],16):int(k,16) for k,v in j['opcodeMap947to950'].items()}
w={int(k,16):v['width'] for k,v in j['opcodeWidths950'].items()}
pins={}
def add(index,group,file):
 raw=u.cs.cache.archive(index,group)[file];pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest();return raw
def script(id):return u.cs.decode(add(12,id,0),i,w)[0]
for child in u.cs.cache.archive(3,1284):add(3,1284,child)
assert u.decode(add(3,1284,0))['onLoad']==[18867,0]
assert u.decode(add(3,1284,29))['parent']==27
assert u.decode(add(3,1284,7))['onOp']==[18959]
for id in [12,12477,15113,18852,18853,18854,18855,18867,18883,18892,18902,18908,18916,18920,18958,18959]:script(id)
def has(id,op,arg):return any(row[2]==op and row[3]==arg for row in script(id))
assert has(12477,0x01ca,3079<<8) and has(12477,0x01ca,6601<<8)
assert has(18958,0x0195,(2<<24)|(7418<<8))
assert has(18892,0x01ca,(2<<24)|(7418<<8))
assert has(18908,0x0511,(0,(1284<<16)|29))
assert has(18867,0x0895,18958) and has(18958,0x0895,18883)
assert has(18959,0x0895,18958)
text='# Calendar runtime contract; actual950 scripts and components.\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
path=ROOT/'Valthyron952/resources/native950/calendar-950.properties'
if '--write' in sys.argv:path.write_text(text,encoding='ascii')
else:assert path.read_text()==text,'Calendar cache bindings changed'
print('PASS Calendar date/lifecycle bindings:',len(pins))

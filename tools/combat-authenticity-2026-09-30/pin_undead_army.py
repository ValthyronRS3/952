"""Pin actual Army UI, selected varps, enum values and native script roles."""
import sys,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as c
pins={}
def pin(index,group,file):
    raw=c.archive(index,group)[file]
    assert raw
    pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest()
for file in c.archive(3,635):pin(3,635,file)
for file in [733,736]:pin(3,1477,file)
for sid in [8420,18287,18289,18290,18291,18292,18293,18294,18295,18296,18297,18298,18299,10903,15938,7858,6995,8426,11145,8389,1364]:pin(12,sid,0)
pin(17,17157>>8,17157&255)
for id in [33965,48302,48304,48306,31820]:pin(22,id>>5,id&31)
for id in [11499,11500,11501,11502]:pin(2,60,id)
for id in [2793,2794,2802,2807,8890]:pin(2,11,id)
lines=['# Undead Army635: exact grouped controls and selection-reader contracts.',f'count={len(pins)}']
lines += [f'{key}={value}' for key,value in sorted(pins.items())]
Path('Valthyron952/resources/native950/undead-army-950.properties').write_text('\n'.join(lines)+'\n',encoding='utf-8')
print('PASS',len(pins),'Army dependencies')

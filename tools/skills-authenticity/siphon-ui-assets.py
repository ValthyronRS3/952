import sys,hashlib,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'));import cache950 as c
pins={}
def pin(idx,group,file):pins[f'{idx}.{group}.{file}']=hashlib.sha256(c.archive(idx,group)[file]).hexdigest()
for cid in c.archive(3,1899):pin(3,1899,cid)
for sid in [13655,13656,13657,13658,13659,15441,15442,15443,15444,10428,10431,3376,10434,10435,10438,11988,10444]:pin(12,sid,0)
for bit in range(37573,37580):pin(2,69,bit)
for enum in [13171,13172]:
    pin(17,enum>>8,enum&255);print(enum,c.enum(enum))
for iid in [41092,36730,38872]:pin(19,iid>>8,iid&255)
dest=root/'Valthyron952/resources/native950/invention-siphon-ui-950.properties'
dest.write_text('# Native mechanised siphon interface1899 and client contracts.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n')
print('Pins:',len(pins))

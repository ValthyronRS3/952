import sys,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
pins={}
def pin(i,g,f):pins[f'{i}.{g}.{f}']=hashlib.sha256(c.archive(i,g)[f]).hexdigest()
for cid in c.archive(3,1900):pin(3,1900,cid)
for sid in [13652,13653,13654,150,151,153,154,11,12086,12189,176,12076,12078,12079,3876]:pin(12,sid,0)
pin(2,60,7255);pin(2,5,841)
for item in [41089,41090,41091]:pin(19,item>>8,item&255)
(root/'Valthyron952/resources/native950/invention-gizmo-bag-ui-950.properties').write_text('# Native1900 gizmo bag and generic native perk rows.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n')
print('Pins:',len(pins))

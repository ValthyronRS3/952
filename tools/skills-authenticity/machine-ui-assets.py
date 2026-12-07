import sys,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
pins={}
def pin(i,g,f):pins[f'{i}.{g}.{f}']=hashlib.sha256(c.archive(i,g)[f]).hexdigest()
for face in [1901,1902,1903]:
 for cid in c.archive(3,face):pin(3,face,cid)
for sid in list(range(13660,13685))+[13641,150,151,153,21030,21123,16632,13268]:pin(12,sid,0)
for bit in range(37589,37618):pin(2,69,bit)
for bit in [48814]:pin(2,69,bit)
for varp in range(7265,7272):pin(2,60,varp)
for cid in range(829,841):pin(2,5,cid)
for eid in range(13175,13180):pin(17,eid>>8,eid&255)
for row in range(989,1009):pin(2,41,row)
for table in [22,23]:pin(2,40,table)
dest=root/'Valthyron952/resources/native950/invention-machine-ui-950.properties'
dest.write_text('# Machine interfaces1901/1902/1903, DB22/23, native scripts and inventory slots.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n')
print('Pins:',len(pins))

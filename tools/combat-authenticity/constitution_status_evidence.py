"""Paired-cache Constitution status proofs. Does not infer timers from flag8112."""
import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(Path(__file__).parent))
import ranged_magic_buff_evidence as e
for sid in (6570,2915,16856,21118,21120,16860):e.scripts[sid]=e.decoder.script(sid)
assert e.ops(e.case(4252,35749)[:2])==[(0x35e,2),(0x195,35081984)]
assert e.ops(e.case(11073,35749)[:2])==[(0x1ca,35081984),(0x495,0)]
reprisal=e.ops(e.case(6570,33650))
assert reprisal[-10:-1]==[(0x195,35546368),(0x389,0),(0x35e,0),(0x511,(0,3740)),(0x540,0),(0x511,(0,30)),(0x51e,0),(0x1d,0),(0x195,34960384)]
assert e.ops(e.case(11073,33650)[:2])==[(0x1ca,34960384),(0x495,0)]
assert e.cache.params(33650)[3740]==10
assert e.ops(e.case(11077,24189)[:7])==[(0x1ca,6500<<8),(0x511,(0,1)),(0x895,2915),(0x1f9,0),(0x511,(0,100)),(0x59d,0),(0x495,0)]
assert e.ops(e.case(4252,24189)[:2])==[(0x35e,2),(0x195,34552320)]
assert e.ops(e.case(11073,24189)[:2])==[(0x1ca,34553600),(0x495,0)]
pins={}
def pin(i,g,f=0):pins[f'{i}.{g}.{f}']=hashlib.sha256(e.cache.archive(i,g)[f]).hexdigest()
for sid in (4252,6570,11073,11077,2915,16856,21118,21120,16860):pin(12,sid)
for id in (24189,33650,35749):
 p=e.cache.params(id)
 assert p[8109]==0 and p[8112]==1 and p[8114]>0 and p[8115]>0
 pin(22,id>>5,id&31);pin(8,p[2802])
pin(2,60,6500)
encoded='# Constitution status routes and pending modern life points; constitution_status_evidence.py\ncount='+str(len(pins))+'\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
resource=ROOT/'Valthyron952/resources/native950/constitution-status-950.properties'
if '--write' in sys.argv:resource.write_text(encoded)
else:assert resource.read_text()==encoded
print('PASS: immunity exact timer, Reprisal accepted-start timer, Transfigure percentage; '+str(len(pins))+' pins')

import sys,hashlib
from pathlib import Path
sys.path.insert(0,'tools/death2');import cs2_decode_950 as c
rows={}
def add(idx,arc,file):
 raw=c.archive(idx,arc)[file];rows[f'{idx}.{arc}.{file}']=hashlib.sha256(raw).hexdigest()
for child in c.archive(3,1006):add(3,1006,child)
for item in [19675,199,201,203,205,207,3049,12174,209,14836,211,213,3051,215,2485,217,219,21626]:add(19,item>>8,item&255)
for enum in [6511,6512]:add(17,enum>>8,enum&255)
for vb in [41612,41614]:add(2,69,vb)
for vp in [1086,8096]:add(2,60,vp)
for sid in [14116,14477,358,10416,6427,14139,8420,8421]:add(12,sid,0)
p=Path('resources/native950/herbicide-950.properties');assert not p.exists();p.write_text('# Native Herbicide1006 individual selections and collector state.\ncount='+str(len(rows))+'\n'+'\n'.join(k+'='+v for k,v in sorted(rows.items()))+'\n')
print('Pinned',len(rows),'native Herbicide bindings')

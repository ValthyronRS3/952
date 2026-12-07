import sys,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
rel=Path('Valthyron952/resources/native950/invention/invention-ui-950.properties')
p=root/rel;backup=root/'backups/skills-authenticity-20260929/root'/rel
if not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(p.read_bytes())
rows={}
for f in c.archive(3,1708):rows[(3,1708,f)]=c.archive(3,1708)[f]
for f in c.archive(3,847):rows[(3,847,f)]=c.archive(3,847)[f]
for sid in set(range(12116,12155))|{1093,20673,12058,12059,12061,14702,14703,12376}:
 rows[(12,sid,0)]=c.archive(12,sid)[0]
for bit in range(30237,30270):rows[(2,69,bit)]=c.archive(2,69)[bit]
for bit in (30919,30893,30881,30907,33876,41043,41064,41687,34064,34062,34063,47350,47351,47352,47353):rows[(2,69,bit)]=c.archive(2,69)[bit]
for enum in (10743,10744):rows[(17,enum>>8,enum&255)]=c.archive(17,enum>>8)[enum&255]
for line in (root/'Valthyron952/temp/authenticity-support/popup-native-847-848.properties').read_text().splitlines():
 if line.startswith('12.'):
  key=tuple(map(int,line.split('=')[0].split('.')));rows[key]=c.archive(key[0],key[1])[key[2]]
text='\n'.join(line for line in p.read_text().splitlines() if not line.startswith('discovery.'))
text+='\n# Native discovery 1708: both puzzle stages, local feedback and authoritative acknowledgement.\n'
text+='\n'.join('discovery.%d.%d.%d=%s'%(*key,hashlib.sha256(raw).hexdigest()) for key,raw in sorted(rows.items()))+'\n'
p.write_text(text,encoding='ascii');print('Pinned',len(rows),'discovery cache assets')

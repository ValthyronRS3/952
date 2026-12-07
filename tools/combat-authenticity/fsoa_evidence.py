import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path.cwd();sys.path.insert(0,str(root/'tools'));import cache950 as c
rows=[];pins={};pattern=b'\x00'+(8928).to_bytes(3,'big')+(51668).to_bytes(4,'big')
def pin(i,g,f=0):
 raw=c.archive(i,g)[f];digest=hashlib.sha256(raw).hexdigest();pins[f'{i}.{g}.{f}']=digest;return digest
for path in (c.FLAT/'19').glob('*.dat'):
 group=int(path.stem)
 for file,raw in c.archive(19,group).items():
  if pattern in raw:rows.append({'id':group*256+file,'sha256':pin(19,group,file)})
rows.sort(key=lambda x:x['id'])
for id in (51773,51775,51857):pin(19,id>>8,id&255)
for id in (51668,51669,45447,49540):pin(22,id>>5,id&31)
pin(8,34997)
for id in (8928,4332,4333,4338,5524,5525,3793):pin(2,11,id)
assert c.params(51668)[2794]=='Surging Storm'
text='# Exact Surging Storm family census plus invalid forms and authored special/status identities.\ncount='+str(len(pins))+'\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
path=root/'Valthyron952/resources/native950/fsoa-combat-950.properties'
if '--write' in sys.argv:
 path.write_text(text)
 (root/'protocol-analysis/combat-authenticity-2026-09-30-fsoa-family-census.json').write_text(json.dumps(rows,indent=2))
else:assert path.read_text()==text
print('PASS FSOA family census',len(rows),'items,',len(pins),'pins; IDs',','.join(str(x['id']) for x in rows))

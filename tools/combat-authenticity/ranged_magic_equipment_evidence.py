import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
root=Path.cwd();tectonic={};equipment={}
def pin(out,index,group,file=0):out[f'{index}.{group}.{file}']=hashlib.sha256(c.archive(index,group)[file]).hexdigest()
for family,name,description in ((51673,'Fracture Point','Per piece worn, grants 1% Critical Strike Chance.'),(51674,'Elite Fracture Point','Per piece worn, grants 2% Critical Strike Chance.')):
 params=c.params(family);assert params[2794]==name and params[2795]==description and params[5818]==1
 pin(tectonic,22,family>>5,family&31)
rows=json.loads((root/'protocol-analysis/combat-authenticity-2026-09-30-tectonic-census.json').read_text())
for row in rows:
 id=row['id'];raw=c.archive(19,id>>8)[id&255]
 assert b'\x00'+(3203).to_bytes(3,'big')+row['family'].to_bytes(4,'big') in raw
 assert hashlib.sha256(raw).hexdigest()==row['sha256'];pin(tectonic,19,id>>8,id&255)
for id in (3203,5524,3793):pin(tectonic,2,11,id)
gloves=list(range(39248,39252))+list(range(52032,52041))+list(range(51767,51772))
boots=list(range(51082,51086))+list(range(51088,51090))+list(range(48085,48089))+list(range(51092,51094))
for id in gloves+boots:pin(equipment,19,id>>8,id&255)
for id in (7382,3793):pin(equipment,2,11,id)
def save(file,pins,comment):
 text='# '+comment+'\ncount='+str(len(pins))+'\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
 path=root/'Valthyron952/resources/native950'/file
 if '--write' in sys.argv:path.write_text(text)
 else:assert path.read_text()==text
save('tectonic-combat-950.properties',tectonic,'Current Fracture Point: full197-family-asset census, exact set descriptions and rejection metadata.')
save('combat-gloves-boots-950.properties',equipment,'Exact functional, noted and broken Nightmare/Kerapac/Fleeting/Blast variants.')
print('PASS Tectonic',len(tectonic),'pins; gloves/boots',len(equipment),'pins')

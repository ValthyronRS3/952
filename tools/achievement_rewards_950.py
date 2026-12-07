"""Derive collection, pet and title links from the paired cache and native pet owners."""
import csv
import json
from pathlib import Path
import cache950 as cache
import verify_950_lodestones as scripts

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'Valthyron952/resources/native950'
CAT = {d['id']: d for d in json.loads((ROOT / 'protocol-analysis/achievements-950/catalogue.json').read_text())}

class Reader:
    def __init__(self, data): self.data, self.pos = data, 0
    def n(self, length=1):
        result = int.from_bytes(self.data[self.pos:self.pos+length], 'big', signed=length==4)
        self.pos += length
        return result
    def smart(self):
        first = self.n()
        return ((first-128)<<8)|self.n() if first >= 128 else first
    def string(self):
        end = self.data.index(0, self.pos)
        result = self.data[self.pos:end].decode('cp1252'); self.pos=end+1
        return result

def db(row):
    r=Reader(cache.archive(2,41)[row]); assert r.n()==4
    r.n(); assert r.n()==3; r.n(); columns={}
    while True:
        col=r.n()
        if col==255: break
        types=[r.smart() for _ in range(r.n())]
        columns[col]=[[r.string() if t==36 else r.n(4) for t in types] for _ in range(r.smart())]
    assert r.n()==0 and r.pos==len(r.data)
    return columns

def write(name, rows):
    (OUT/name).write_text(''.join('\t'.join(map(str,row))+'\n' for row in rows), encoding='utf-8')

logs=[]; titles={}
for row in db(2631)[7]:
    log=row[0]; data=db(log); task=data[9][0][0]; title=data[11][0][0]
    assert data[2]==[[1]] and data[13]
    assert CAT[task]['35'][0]['target']==1
    logs.append((log,task,title,CAT[task]['name']))
    titles[title]=(task,cache.params(title)[2533])
write('achievement-collections-950.tsv',logs)

ins,tail=scripts.script(2476)
base=next(i+1 for i,x in enumerate(ins) if x[2]==0x51a)
switch=scripts.switches(tail)[0]
for struct in cache.enum(5991).values():
    params=cache.params(struct); appearance=params.get(2543)
    if appearance not in switch: continue
    body=ins[base+switch[appearance]:base+switch[appearance]+8]
    if [x[2] for x in body]==[0x511,0x499,0x511,0x412,0x713,0x511,0x495,0x713] and body[2][3]==(0,-2) and body[5][3]==(0,0):
        task=body[0][3][1]
        assert CAT[task].get('name') and not CAT[task].get('17')
        titles[struct]=(task,params[2533])
for task,struct in [(1208,34087),(1209,38910),(1210,34088),(1211,38911),(1212,38912)]:
    assert CAT[task]['name']==cache.params(struct)[2533]
    titles[struct]=(task,CAT[task]['name'])
write('achievement-titles-950.tsv',[(struct,*row) for struct,row in sorted(titles.items())])

pets=[]
for file in (OUT/'bosses').glob('*/pets.*'):
    lines=[x for x in file.read_text().splitlines() if x and not x.startswith('#')]
    rows=list(csv.DictReader(lines,delimiter='\t')) if file.suffix=='.tsv' else [dict(x.split('=',1) for x in lines if '=' in x)]
    for pet in rows:
        if 'name' not in pet: continue
        for task,d in CAT.items():
            if d.get('subcategory')!=4818 or d.get('17') or d.get('name','').lower()!=pet['name'].lower(): continue
            pets.append((task,int(pet['petStruct']),file.parent.name,int(pet.get('bit','0')),d['name']))
        if pet.get('altStruct')=='29953': pets.append((1164,29953,file.parent.name,int(pet.get('bit','0')),CAT[1164]['name']))
pets=sorted(set(pets))
assert len({x[0] for x in pets})==len(pets)
write('achievement-boss-pets-950.tsv',pets)
print(f'{len(logs)} collection links, {len(titles)} title links, {len(pets)} boss pet links')

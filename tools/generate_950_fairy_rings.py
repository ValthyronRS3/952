#!/usr/bin/env python3
"""Pin legacy-code destinations only where the selected950 map proves an ordinary return ring."""
import hashlib,json,re,sys
from pathlib import Path
sys.dont_write_bytecode=True
import map950 as m
ROOT=Path(__file__).resolve().parents[1]
pins={}
def pin(i,g,f):
 raw=m.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
def write(path,text):
 path.write_bytes(text.replace('\r\n','\n').replace('\n','\r\n').encode('utf-8'))
legacy=(ROOT/'Valthyron952/content/com/rs/game/player/content/FairyRing.java').read_text()
candidates=[('AIP',2412,4434,0)]+[(c,int(x),int(y),int(p)) for c,x,y,p in re.findall(r'([A-D][I-L][P-S])\s*\(\s*new WorldTile\(\s*(\d+),\s*(\d+),\s*(\d+)',legacy)]
names={int(v[0]):v[1] for line in (ROOT/'dumps/objects.txt').read_text().splitlines() if len(v:=line.split('\t'))>1 and v[0].isdigit()}
rows=[];excluded=[]
for code,x,y,p in candidates:
 g,settings,locs=m.load_region(x>>6,y>>6)
 for f in [0,3]:pin(5,g,f)
 found=[(i,(x>>6)*64+lx,(y>>6)*64+ly,pp,t,r) for i,lx,ly,pp,t,r in locs if pp==p and abs((x>>6)*64+lx-x)<=8 and abs((y>>6)*64+ly-y)<=8 and names.get(i,'').lower()=='fairy ring']
 if len(found)!=1:
  excluded.append(dict(code=code,legacyTile=[x,y,p],reason='No unique named ring in the candidate region within8'));continue
 i,rx,ry,pp,t,r=found[0]
 assert (rx,ry,pp)==(x,y,p) and t in [10,22],(code,found)
 raw=pin(16,i>>8,i&255);assert b'Fairy ring\0' in raw and (b'\x1eUse\0' in raw or b'\x96Use\0' in raw)
 select=b'Select destination\0' in raw
 # The old centre tile is occupied by the ring. South is clear in all42 real
 # collision-loader probes, and is independently rechecked at runtime/acceptance.
 ax,ay=x,y-1
 assert not(settings[p][ax&63][ay&63]&1),(code,'blocked southern terrain')
 rows.append(dict(code=code,object=i,x=x,y=y,plane=p,shape=t,rotation=r,arrival=[ax,ay,p],select=select,mapGroup=g,terrain=settings[p][ax&63][ay&63]))
assert len(rows)==42 and sorted(x['code'] for x in excluded)==sorted(['AJQ','BJQ','BJP','BJS','BLQ','CJS','DIS','DJS','DLS']),(len(rows),excluded)
resource=ROOT/'Valthyron952/resources/native950'
write(resource/'fairy-rings-950.tsv','#code\tobject\tx\ty\tplane\tshape\trotation\tarrivalX\tarrivalY\tselectDestination\n'+''.join('\t'.join(map(str,[r['code'],r['object'],r['x'],r['y'],r['plane'],r['shape'],r['rotation'],*r['arrival'][:2],int(r['select'])]))+'\n' for r in sorted(rows,key=lambda r:r['code'])))
write(resource/'fairy-rings-950.properties','# Selected950 fairy-ring definitions and candidate region loc/settings SHA256\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items())))
evidence=dict(policy='Ungated local network; legacy codes mapped only to verified current placements. Retail quest/staff/travel-log/wheel fidelity remains pending.',arrivalPolicy='One clear tile south of each ring; runtime checks floor and exact current return object, plus collision route.',supported=rows,excluded=excluded,definitionPolicy='Runtime additionally requires direct Fairy ring definition, no transforms, size1x1 and exact Use/Select destination options. Transformed or unverified nodes are not guessed.',pins=pins)
write(ROOT/'protocol-analysis/fairy-rings-950-evidence.json',json.dumps(evidence,indent=2)+'\n')
print('PASS Fairy rings: %d supported placements including Zanaris; %d refused legacy destinations; %d raw cache pins'%(len(rows),len(excluded),len(pins)))
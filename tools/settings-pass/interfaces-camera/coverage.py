import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import cache950 as c
from inspect_native947_pending_settings import settings_row
catalog={}
for line in (root/'Valthyron952/resources/native950/game-settings-950.tsv').read_text().splitlines():
 if not line or line.startswith('#'):continue
 f=line.split('\t');catalog[int(f[0])]=dict(binding=f[3],variable=int(f[4]),min=int(f[5]),max=int(f[6]),choices=f[8])
rows=[]
for group,parent in [('Interfaces',3513),('Camera',3515)]:
 reached=set()
 def visit(r):
  if r in reached:return
  reached.add(r)
  for ch in settings_row(r).get(3,[]):visit(ch)
 visit(parent)
 for category,dbrow in c.enum(14569).items():
  if dbrow not in reached:continue
  f=settings_row(dbrow)
  for index,sid in enumerate(f.get(2,[])):
   p=c.params(sid);slot=((category+15)<<8)+index if category else index
   r=dict(group=group,category=category,section=f.get(0,[''])[0],dbrow=dbrow,slot=slot,struct=sid,label=p.get(7527,p.get(5390,'')),type=p.get(7513,3),desktop=p.get(7529,0)!=2,params=p)
   r.update(catalog.get(slot,{}))
   if r['type']==11:r['disposition']='heading'
   elif not r['desktop']:r['disposition']='mobile-only; excluded from desktop controls'
   elif sid==41740:r['disposition']='queued task4: interface layout Edit Mode and logout/login restoration; current action explains unavailable service'
   elif sid==4291:r['disposition']='implemented native Legacy Options navigation'
   elif sid in (51059,51060,41510):r['disposition']='sharing service unavailable; action explains limitation and does not save a claim'
   elif sid==41734:r['disposition']='implemented compound Slayer enabled bit, native corner script, live task counters and saved restoration'
   elif sid==41739:r['disposition']='implemented inverted guidance bit20986; tested both values'
   elif r.get('binding')=='none' and 7538 in p:r['disposition']='Doomsayer counter gated by CS12835/CS2523; not a plain boolean'
   elif r.get('binding')=='none':r['disposition']='client-local renderer control; no server preference write'
   else:r['disposition']='verified current native value binding; generic saved preference service'
   rows.append(r)
p=root/'tools/settings-pass/interfaces-camera/coverage-2721.json';p.write_text(json.dumps(rows,indent=2),encoding='utf-8')
print('rows',len(rows),'uniqueStructs',len({r['struct'] for r in rows}),'camera',sum(r['group']=='Camera' for r in rows),'mobileOnly',sum(not r['desktop'] for r in rows),'headings',sum(r['type']==11 for r in rows))
for r in rows:
 if r.get('binding')=='none' and r['type']!=11: print(r['slot'],r['struct'],r['type'],r['label'])

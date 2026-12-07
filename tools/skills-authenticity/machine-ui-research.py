import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
class Reader:
 def __init__(self,b):self.b=b;self.p=0
 def n(self,n=1):
  x=int.from_bytes(self.b[self.p:self.p+n],'big',signed=n==4);self.p+=n;return x
 def smart(self):
  x=self.n();return ((x-128)<<8)|self.n() if x>=128 else x
 def s(self):
  i=self.b.index(0,self.p);x=self.b[self.p:i].decode('cp1252');self.p=i+1;return x
def db(i):
 r=Reader(c.archive(2,41)[i]);assert r.n()==4;table=r.n();assert r.n()==3;r.n();cols={}
 while True:
  col=r.n()
  if col==255:break
  types=[r.smart() for _ in range(r.n())];count=r.smart();cols[col]=[[r.s() if t==36 else r.n(4) for t in types] for _ in range(count)]
 assert r.n()==0 and r.p==len(r.b)
 return {'table':table,'cols':cols}
enums={i:c.enum(i) for i in [13175,13176]}
rows={r:db(r) for e in enums.values() for r in e.values() if isinstance(r,int) and r>=0}
report={'enums':enums,'rows':rows}
if '--scan' in sys.argv:
 hits={};targets={(1902<<16)|i for i in [24,30,51]}|{(1901<<16)|0}
 for file in (Path(c.CACHE)/'12').glob('*.dat'):
  sid=int(file.stem)
  try:
   raw=c.archive(12,sid)[0]
   if not any(t.to_bytes(4,'big') in raw for t in targets):continue
   ins,tail=v.script(sid)
   found=[arg[1] for _,_,op,arg,_ in ins if op==0x511 and arg[0]==0 and arg[1] in targets]
   if found:hits[sid]={'components':[x&65535 for x in found],'args':[int.from_bytes(tail[n:n+2],'big') for n in (10,12,14)]}
  except (KeyError,ValueError,IndexError):pass
 report['scriptHits']=hits
out=root/'protocol-analysis/skills-authenticity-validation-20260929/machine-cache-data.json'
out.write_text(json.dumps(report,indent=2));print(json.dumps(report,indent=2))

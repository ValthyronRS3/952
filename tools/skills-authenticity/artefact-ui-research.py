from pathlib import Path
import sys,json,struct,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
import verify_950_components as ui
class Reader:
 def __init__(self,b):self.b=b;self.p=0
 def n(self,n=1):
  x=int.from_bytes(self.b[self.p:self.p+n],'big',signed=n==4);self.p+=n;return x
 def smart(self):
  x=self.n();return ((x-128)<<8)|self.n() if x>=128 else x
 def s(self):
  i=self.b.index(0,self.p);x=self.b[self.p:i].decode('cp1252');self.p=i+1;return x
def db(raw):
 r=Reader(raw);out={'table':-1,'cols':{}}
 while True:
  op=r.n()
  if op==0:break
  if op==4:out['table']=r.smart()
  elif op==3:
   r.n()
   while True:
    col=r.n()
    if col==255:break
    types=[r.smart() for _ in range(r.n())];count=r.smart()
    out['cols'][col]=[[r.s() if t==36 else r.n(4) for t in types] for _ in range(count)]
  else:raise ValueError(op)
 assert r.p==len(raw)
 return out
rows={}
for rid,raw in c.archive(2,41).items():
 try:
  x=db(raw)
  if x['table'] in (82,83,84,89):rows[rid]=x
 except (ValueError,IndexError,AssertionError):pass
ins,tail=v.script(14503);completed={}
for achievement,delta in v.switches(tail)[0].items():
 start=2+delta
 if ins[start][2]==0x30 and ins[start+1][2:4]==(0x511,(0,1)) and ins[start+2][2]==0x647:
  completed[achievement]=ins[start][3]>>8
collections={rid:{'achievement':x['cols'].get(11,[[-1]])[0][0],'completedBit':completed.get(x['cols'].get(11,[[-1]])[0][0],-1)} for rid,x in rows.items() if x['table']==84}
interfaces={f:ui.decode(raw) for f,raw in c.archive(3,694).items()}
out={'rows':rows,'collections':collections,'components':interfaces,'arity':{sid:struct.unpack('>I6H',v.script(sid)[1][:16]) for sid in (14914,14915,14916,14917,14918,14920,14921,14922,14923)}}
(root/'protocol-analysis/skills-authenticity-validation-20260929/artefact-ui-cache.json').write_text(json.dumps(out,indent=2),encoding='utf8')
print('Tables:',{t:sum(x['table']==t for x in rows.values()) for t in (82,83,84,89)})
print('Collection completion bits:',collections)
print('Script arity:',out['arity'])
print('Sample rows:',{k:x for k,x in rows.items() if x['table']==89 and k<2700})
print('Root:',interfaces[0])

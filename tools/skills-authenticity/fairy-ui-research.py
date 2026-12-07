from pathlib import Path
import sys, json, struct
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as scripts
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
for ident,raw in c.archive(2,41).items():
 try:
  row=db(raw)
  if row['table']==121:rows[ident]=row
 except (ValueError,IndexError,AssertionError):pass
ins,tail=scripts.script(3101)
visited={key:ins[2+delta][3]>>8 for key,delta in scripts.switches(tail)[0].items()}
out={'rows':rows,'visitedBits':visited,'components':{f:ui.decode(b) for f,b in c.archive(3,784).items()},'arities':{n:struct.unpack('>I6H',scripts.script(n)[1][:16]) for n in (15521,15515,15516,15517,15518,15519,15520,15522,15523,962,963,964,965)}}
(root/'protocol-analysis/skills-authenticity-validation-20260929/fairy-ui-evidence.json').write_text(json.dumps(out,indent=2))
print('Rows',len(rows),'visited bits',len(visited),'arities',out['arities'])
for ident,row in rows.items():print(ident,row['cols'])

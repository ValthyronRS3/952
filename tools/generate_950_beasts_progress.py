import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
import ribbon_beasts_research as q
ROOT=Path(__file__).resolve().parents[1]
class Reader:
 def __init__(self,b):self.b=b;self.p=0
 def n(self,n=1):
  if self.p+n>len(self.b):raise ValueError('truncated')
  v=int.from_bytes(self.b[self.p:self.p+n],'big',signed=n==4);self.p+=n;return v
 def smart(self):
  x=self.n();return ((x-128)<<8)|self.n()if x>=128 else x
 def s(self):i=self.b.index(0,self.p);v=self.b[self.p:i].decode('cp1252');self.p=i+1;return v
def db(id):
 r=Reader(q.c.archive(2,41)[id]);assert r.n()==4;table=r.n();assert r.n()==3;r.n();cols={}
 while True:
  col=r.n()
  if col==255:break
  types=[r.smart()for _ in range(r.n())];count=r.smart();cols[col]=[[r.s()if t==36 else r.n(4)for t in types]for _ in range(count)]
 assert r.n()==0 and r.p==len(r.b);return cols
def switches(s):
 a,t=q.v.decode(q.c.archive(12,s)[0],q.inv,q.w);r=Reader(t);r.p=16;tables=[]
 for _ in range(r.n()):
  n=r.n(2);tables.append({r.n(4):r.n(4)for __ in range(n)})
 return a,tables
pins={}
def pin(i,g,f):pins[f'{i}/{g}/{f}']=hashlib.sha256(q.c.archive(i,g)[f]).hexdigest()
rows=db(2631)[7];logs=[v[0]for v in rows];out=['catalog.version=1','logs='+','.join(map(str,logs))]
items=set();bosses=q.c.enum(9031)
for log in logs:
 d=db(log);pin(2,41,log);members=[v[0]for v in d.get(13,[])];items.update(members)
 out+=['log.%d.name=%s'%(log,d[4][0][0]),'log.%d.items=%s'%(log,','.join(map(str,members)))]
a,sw=switches(6732);killbits={}
for boss in bosses.values():
 p=q.c.params(boss);task=p[8227];b=q.c.archive(57,task>>7)[task&127];assert b[0]==3
 cat=int.from_bytes(b[1:3],'big');sub=int.from_bytes(b[4:6],'big')if b[3]==16 else -1
 bits=[]
 if boss in sw[0]:
  pc=47+sw[0][boss]
  while a[pc][2]!=0x713:
   if a[pc][2]==0x30:bits.append(a[pc][3]>>8)
   pc+=1
 kill=bits[0]if bits else -1;killbits[boss]=kill
 out+=['boss.%d=%d,%d,%d,%d,%d,%d'%(boss,p.get(1347,-1),p[7209],task,cat,sub,kill)]
 pin(22,boss>>5,boss&31);pin(57,task>>7,task&127)
 if kill>=0:pin(2,69,kill)
a,sw=switches(14500);mapped=0
for item in sorted(items):
 if item in sw[0]:
  pc=2+sw[0][item]
  if a[pc][2]==0x30 and a[pc+1][2]==0x495:
   bit=a[pc][3]>>8;out+=['item.%d.bit=%d'%(item,bit)];pin(2,69,bit);mapped+=1
for i in [1329,656,1850,1851,1852,1853,1855,1857,1895]:
 for f in q.c.archive(3,i):pin(3,i,f)
for sid in [8949,13316,7944,10370,15361,19853,19854,19855,19856,19857,19858,19859,19860,19861,19862,19850,19851,19852,19830,19831,19832,19834,19828,19846,14769,14772,14773,14774,14775,14776,14777,14766,14767,14768,14762,14763,14764,14771,14500,14501,14502,14505,14506,14496,14497,13328,13329,13330,15344,15362,15347,15353,15359,15338,15340,15363,15365,9291,6732,5511,3869,12274]:pin(12,sid,0)
for enum in [9031,16072,16073,16074,16076,16082,7212,7255]:pin(17,enum>>8,enum&255)
for sid in [38865,21146]:pin(22,sid>>5,sid&31)
for f in [728,729,730,731]:pin(3,1477,f)
pin(2,41,2631)
for bit in [46028,35387,37065,37217,37218,44754,48340,48341,37059]:pin(2,69,bit)
for item in items:pin(19,item>>8,item&255)
for k,v in sorted(pins.items()):out.append('pin.%s=%s'%(k,v))
target=ROOT/'Valthyron952/resources/native950/beasts-progress-950.properties';target.write_bytes(('\r\n'.join(out)+'\r\n').encode('latin1'))
(ROOT/'protocol-analysis/beasts-progress-950-evidence.json').write_text(json.dumps({'bosses':len(bosses),'logs':logs,'collectionItems':len(items),'directItemVarbits':mapped,'killBits':killbits,'source':'Paired 950 cache: enum9031, bossstruct8227/7209/1347, index57 taskcategory headers, DB83/84, CS26732/14500 switches. Native collection656 and achievement1851.'},indent=2)+'\n')
print('Exported',len(bosses),'bosses',len(logs),'logs',len(items),'items',mapped,'directitembits',len(pins),'pins')

import sys,json,hashlib,collections
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent
def bit(n):
 b=c.archive(2,69)[n];p=0;v={'bit':n,'raw':b.hex()}
 while b[p]:
  op=b[p];p+=1
  if op==1:
   v['domain']=b[p];p+=1;size=4 if b[p]&128 else 2;v['base']=int.from_bytes(b[p:p+size],'big')&0x7fffffff;p+=size
  elif op==2:v['start']=b[p];v['end']=b[p+1];p+=2
  else:raise ValueError((n,op))
 return v
scripts=[2257,8699,8700,8703,15999,19718,19719,19720,19721,8748,20510,20511,19689,19690,19691]
records=[]
for sid in scripts:
 ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
 for pc,i in enumerate(ins):
  op,arg=i[2:4]
  if op not in (0x30,0xa2,0x195,0x1ca):continue
  if op in (0x30,0xa2):v=bit(arg>>8)
  else:v={'domain':arg>>24,'base':arg>>8&65535}
  v.update(script=sid,pc=pc,write=op in (0xa2,0x195))
  if v['domain']==2:
   raw=c.archive(2,62)[v['base']];v.update(definitionRaw=raw.hex(),definitionSha256=hashlib.sha256(raw).hexdigest())
  records.append(v)
(out/'layout-metadata.json').write_text(json.dumps(records,indent=2),encoding='utf-8')
for sid in scripts:
 r=[v for v in records if v['script']==sid]
 print('CS',sid,[(v.get('bit'),v['domain'],v['base'],v.get('start'),v.get('end'),v.get('definitionRaw')) for v in r])
for eid in (7717,7709,10780,10781,6629):
 values=c.enum(eid);(out/('enum'+str(eid)+'.json')).write_text(json.dumps(values,indent=2),encoding='utf-8')
 print('ENUM',eid,len(values),values if len(values)<30 else '')

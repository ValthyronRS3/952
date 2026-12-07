import sys,json,collections
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
def bit(n):
 b=c.archive(2,69)[n];p=0;v={'bit':n,'raw':b.hex()}
 while b[p]:
  op=b[p];p+=1
  if op==1:
   v['domain']=b[p];p+=1;size=4 if b[p]&128 else 2;v['base']=int.from_bytes(b[p:p+size],'big')&0x7fffffff;p+=size
  elif op==2:v['start']=b[p];v['end']=b[p+1];p+=2
  else:raise ValueError((n,op))
 return v
ins,tail=cs.decode(c.archive(12,8709)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
bits=sorted({i[3]>>8 for i in ins if i[2]==0xa2});rows=[bit(i) for i in bits]
bases=sorted({r['base'] for r in rows});print('packed bits',len(bits),'domains',collections.Counter(r['domain'] for r in rows),'base words',len(bases))
for b in bases[:15]:print('BASE',b,c.archive(2,62).get(b,b'').hex())
(Path(__file__).resolve().parent/'packed-layout-vars.json').write_text(json.dumps(rows,indent=2),encoding='utf-8')
print('metadata',collections.Counter(c.archive(2,62).get(b,b'').hex() for b in bases))
for id in (28385,19040,19050,3477):
 if id in c.archive(2,69):print('EXAMPLE',bit(id))
d=json.loads((root/'protocol-analysis/950-native.json').read_text())
for h in d['handlers']:
 if h['opcode'] in (119,126):print('HANDLER',h['opcode'],h['parserTarget'])

import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c,verify_950_lodestones as d,verify_950_ui_scripts as cs
ins,tail=cs.decode(c.archive(12,7962)[0],d.INVERSE,cs.WIDTHS950_CLIENT);tables=d.switches(tail)
switches={arg:i for i,(_,_,op,arg,_) in enumerate(ins) if op==0x51a}
rows=[]
for key,off in tables[0].items():
 start=switches[0]+1+off;end=min([switches[0]+1+x for x in tables[0].values() if x>off]+[len(ins)])
 body=ins[start:end];structs=[]
 for i,r in enumerate(body[:-1]):
  if r[2]==0x511 and r[3][0]==0 and body[i+1][2:4]==(0x592,5):structs.append(r[3][1])
 for id in structs:
  try:p=c.params(id)
  except Exception:continue
  if 2794 not in p:continue
  bits=[r[3]>>8 for r in body if r[2]==0x30]
  row={'case':key,'struct':id,'name':p[2794],'variables':[],'instructions':cs.lines(body)}
  for bit in bits:
   raw=c.archive(2,69)[bit];row['variables'].append({'id':bit,'raw':raw.hex(),'sha256':hashlib.sha256(raw).hexdigest()})
  if id in tables[3]:
   s=switches[3]+1+tables[3][id];e=min([switches[3]+1+x for x in tables[3].values() if x>tables[3][id]]+[len(ins)])
   row['count_reader']=cs.lines(ins[s:e]);row['count_variables']=[]
   for r in ins[s:e]:
    if r[2]==0x30:
     bit=r[3]>>8;raw=c.archive(2,69)[bit];row['count_variables'].append({'id':bit,'raw':raw.hex(),'sha256':hashlib.sha256(raw).hexdigest()})
  rows.append(row)
Path('protocol-analysis/combat-authenticity-2026-09-30-target-status-census.json').write_text(json.dumps(rows,indent=2))
for row in rows:print(row['case'],row['struct'],row['name'],[(x['id'],x['raw']) for x in row['variables']],row.get('count_variables',[]))

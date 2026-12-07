"""Read-only exact Tuska row, roles and script-derived unlock/status routes."""
import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
r={'rows':{k:v for k,v in c.enum(6737).items() if v==31649},'struct':c.params(31649),'scripts':{}}
r['named_statuses']={}
for group in (Path(c.CACHE)/'22').glob('*.dat'):
 try:files=c.archive(22,int(group.stem))
 except Exception:continue
 for file in files:
  id=int(group.stem)*32+file
  try:p=c.params(id)
  except Exception:continue
  if 'tuska' in str(p.get(2794,'')).lower():r['named_statuses'][id]=p
targets=[31649]+[x for x in r['named_statuses'] if x!=31649]
for sid in (15411,4252,11073,6570):
 ins,tail=d.script(sid);tables=d.switches(tail);routes=[]
 for pos,row in enumerate(ins):
  if row[2]!=0x51a:continue
  table=tables[row[3]]
  for target in targets:
   if target in table:
    start=pos+1+table[target];routes.append({'struct':target,'switch':pos,'start':start,'instructions':cs.lines(ins[start:start+14])})
 r['scripts'][sid]=routes
enumid=r['struct'].get(2915)
if enumid:r['enum']={'id':enumid,'entries':c.enum(enumid)}
r['additional_enum']={'id':10071,'entries':c.enum(10071)}
Path('protocol-analysis/combat-authenticity-2026-09-30-tuska25-cache.json').write_text(json.dumps(r,indent=2)+'\n')
print(json.dumps(r,indent=2))

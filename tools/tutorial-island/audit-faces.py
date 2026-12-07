import sys,re,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'));sys.path.insert(0,str(root/'Valthyron952/tools'))
import cache950 as c
import verify_950_components as v
from inspect_native947_interface_slots import reference
out=root/'tools/tutorial-island'
for iid in [371,496,1036,860,896,675]:
 rows={str(cid):dict(v.safe_decode(raw)[0],sha256=hashlib.sha256(raw).hexdigest()) for cid,raw in c.archive(3,iid).items()}
 (out/('interface-'+str(iid)+'.json')).write_text(json.dumps(rows,indent=2),encoding='utf8')
 print('INTERFACE',iid)
 for cid,r in rows.items():
  print(cid,{k:z for k,z in r.items() if k in ['type','text','label','contentType','w','h','hidden','parent','ops','varpTransmit','varcTransmit'] or k.startswith('on')})
rows=[]
for sid in reference(12):
 raw=c.archive(12,sid).get(0,b'')
 ss=[s.decode('cp1252',errors='replace') for s in re.findall(rb'[\x20-\x7e\xa0-\xff]{6,}',raw)]
 hits=[s for s in ss if re.search(r'Tutorial Island|Survival Expert|RuneScape Guide|talk to Brynna|tutorial progress|instructor',s,re.I)]
 if hits: rows.append(dict(script=sid,hits=hits,sha256=hashlib.sha256(raw).hexdigest()))
(out/'tutorial-script-strings.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
for r in rows: print('SCRIPT',r['script'],r['hits'])

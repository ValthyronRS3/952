import sys,re,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'));sys.path.insert(0,str(root/'Valthyron952/tools'))
import cache950 as c
import verify_950_components as v
from inspect_native947_interface_slots import reference
pats=re.compile(r'tutorial|survival expert|runescape guide|progress bar|mining instructor|banker.*guide',re.I)
rows=[]
for iid in reference(3):
 for cid,raw in c.archive(3,iid).items():
  ss=[s.decode('cp1252',errors='replace') for s in re.findall(rb'[\x20-\x7e\xa0-\xff]{5,}',raw)]
  hits=[s for s in ss if pats.search(s)]
  if hits:
   dec,err=v.safe_decode(raw)
   rows.append(dict(interface=iid,component=cid,hits=hits,decoded=dec,error=err,sha256=hashlib.sha256(raw).hexdigest()))
(root/'tools/tutorial-island/tutorial-component-scan.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
for r in rows:print(r['interface'],r['component'],r['hits'],{k:z for k,z in r['decoded'].items() if k.startswith('on')})
print('rows',len(rows))

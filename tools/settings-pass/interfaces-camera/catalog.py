import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3]
sys.path.insert(0,str(root/'tools'))
import cache950 as c
import inspect_native947_pending_settings as s
for k,r in c.enum(14569).items():
 f=s.settings_row(r)
 print(k,r,repr(f.get(0)),repr(f.get(1)),repr(f.get(3)))
 for j,st in enumerate(f.get(2,[])):
  p=c.params(st)
  print(' ROW',((k+15)<<8)+j if k else j,st,json.dumps(p,sort_keys=True))

import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).parent))
import ranged_magic_buff_evidence as e
for sid in (6570,9379,10884,10885,10887):e.scripts[sid]=e.decoder.script(sid)
result={}
for struct in (24189,33650,35749):
 row={'params':e.cache.params(struct),'sha256':hashlib.sha256(e.cache.archive(22,struct>>5)[struct&31]).hexdigest(),'scripts':{}}
 for sid in (4252,11073,11077,10884,10885,10886,10887,6570,9379):
  row['scripts'][sid]=list(e.cs.lines(e.case(sid,struct)))
 result[struct]=row
print(json.dumps(result,indent=2))
(Path(__file__).resolve().parents[2]/'protocol-analysis/combat-authenticity-2026-09-30-constitution-status-routes.json').write_text(json.dumps(result,indent=2)+'\n')


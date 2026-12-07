import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).parent))
import ranged_magic_buff_evidence as e
e.scripts[6570]=e.decoder.script(6570)
r={'struct':46213,'params':e.cache.params(46213),'sha256':hashlib.sha256(e.cache.archive(22,46213>>5)[46213&31]).hexdigest(),'scripts':{str(s):list(e.cs.lines(e.case(s,46213))) for s in (4252,11073,11077,6570)}}
Path('protocol-analysis/combat-authenticity-2026-09-30-havoc-buff-proof.json').write_text(json.dumps(r,indent=2)+'\n')
print(json.dumps(r,indent=2))

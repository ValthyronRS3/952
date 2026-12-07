import sys
from pathlib import Path
sys.path.insert(0,'tools/death2')
import cs2_decode_950 as c
out=[]
for sid in c.reference(12):
 raw=c.archive(12,sid).get(0)
 if not raw or not any(word in raw.lower() for word in [b'herbicide',b'herbs not',b'drop cleaner',b'herb collecting']):continue
 ins,tail=c.decode(raw)
 out.append('SCRIPT '+str(sid))
 for ix,(_,_,op,arg) in enumerate(ins):
  if op==0x511 and isinstance(arg,tuple) and isinstance(arg[1],str):out.append(str(ix)+' '+repr(arg))
Path('protocol-analysis/production-wiki-20260929/herbicide-script-search.txt').write_text('\n'.join(out))
print('\n'.join(out))

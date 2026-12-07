import sys
from pathlib import Path
sys.path.insert(0,'tools/death2');import cs2_decode_950 as c
out=[]
for face in c.reference(3):
 for child,raw in c.archive(3,face).items():
  if any(w in raw.lower() for w in [b'herbicide',b'herbs not',b'drop cleaner',b'herb collecting',b'destroy herbs']):out.append(str(face)+':'+str(child)+' '+repr(raw))
Path('protocol-analysis/production-wiki-20260929/herbicide-interface-search.txt').write_text('\n'.join(out))
print('\n'.join(out)[:22000])

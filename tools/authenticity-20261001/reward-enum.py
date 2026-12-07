import sys
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
for k,v in c.enum(752).items():
 if isinstance(v,str) and any(s in v.lower() for s in ['triskel','reward','crystal']):print(k,repr(v))
print('NOTE',47707,c.archive(2,69)[47707].hex())

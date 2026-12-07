import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
for id,raw in c.archive(2,69).items():
 if len(raw)>=5 and raw[0]==1 and int.from_bytes(raw[2:4],'big') in (3903,5492):print(id,raw.hex())

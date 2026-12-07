import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).parent))
import ranged_magic_buff_evidence as e
print('PARAM8114',e.cache.archive(2,11)[8114].hex())
for struct in (14662,44793):
 print('STRUCT',struct,e.cache.params(struct))
 for sid in (4252,11073,11077):
  print('SCRIPT',sid,'\n'+'\n'.join(e.cs.lines(e.case(sid,struct))))

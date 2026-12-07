import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import cache950 as c
for group,ids in ((60,(616,617,623,895,896,9418)),(61,(87,))):
 for id in ids:
  raw=c.archive(2,group).get(id)
  print('VAR',group,id,None if raw is None else raw.hex())
for id in (1936,1937,1938,1939,1940,1941,49448,27170,38842):
 raw=c.archive(2,69)[id]
 print('VARBIT',id,raw.hex())

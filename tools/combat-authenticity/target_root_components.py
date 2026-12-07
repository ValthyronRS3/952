import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_components as ui
for cid in [604,603,605,884]:print(cid,ui.decode(c.archive(3,1477)[cid]))
for vid in [1936,1937,1938,1939,1940,1941,49448,38842,22332]:
 raw=c.archive(2,69)[vid]
 print('VB',vid,raw.hex())

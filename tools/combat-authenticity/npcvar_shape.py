import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
ins,tail=cs.decode(c.archive(12,11095)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
print(ins[:4])
ins,tail=cs.decode(c.archive(12,11097)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
print([v for v in ins if v[2]==0x1ca][:5])

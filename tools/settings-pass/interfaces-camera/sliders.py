import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3]
sys.path.insert(0,str(root/'tools'))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (10445,10446,10447,10448,18935,18941,7909,10602):
 ins,tail=d.decode(c.cache.archive(12,sid)[0],c.INVERSE,d.WIDTHS950_CLIENT)
 print('SCRIPT',sid,'SWITCHES',c.switches(tail))
 for i,line in enumerate(d.lines(ins)):print(i,line)


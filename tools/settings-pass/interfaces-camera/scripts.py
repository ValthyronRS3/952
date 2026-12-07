import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3]
sys.path.insert(0,str(root/'tools'))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (2830,2929,2957,2970,2991,2992,5590,7958,7961,18933,20382,20385,20386):
 ins,tail=c.script(sid)
 print('SCRIPT',sid,'SWITCHES',c.switches(tail))
 for i,line in enumerate(d.lines(ins)):print(i,line)

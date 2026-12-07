import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3]
sys.path.insert(0,str(root/'tools'))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (9395,2789,2684,5178,5181,5591,2912,2913,10643,7889,2973,2524):
 ins,tail=c.script(sid)
 print('SCRIPT',sid,'SWITCHES',c.switches(tail))
 for i,line in enumerate(d.lines(ins)):print(i,line)


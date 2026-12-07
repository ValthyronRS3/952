import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path('tools').resolve()))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (13776,4034):
 ins,tail=c.script(sid)
 print('SCRIPT',sid,'SWITCHES',c.switches(tail))
 for i,line in enumerate(d.lines(ins)):print(i,line)

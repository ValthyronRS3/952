import sys
from pathlib import Path
sys.dont_write_bytecode = True
root = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(root / 'tools'))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (8423,8426,15411,8248,8247):
    ins, tail = c.script(sid)
    print('SCRIPT',sid,'SWITCHES',c.switches(tail))
    for i,line in enumerate(d.lines(ins)):
        print(i,line)

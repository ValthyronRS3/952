import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in [2526,2973,2970,2524,2975,2991,2957,5590,7958,7961,18949]:
    ins,tail=c.script(sid)
    body=['SCRIPT '+str(sid)+' SWITCHES '+repr(c.switches(tail))]
    body += [str(i)+' '+line for i,line in enumerate(d.lines(ins))]
    (Path(__file__).parent/('script-'+str(sid)+'.txt')).write_text('\n'.join(body),encoding='utf-8')
    print(sid,len(ins))

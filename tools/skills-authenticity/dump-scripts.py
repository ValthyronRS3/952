import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
out=root/'protocol-analysis/skills-authenticity-validation-20260929/fixate-scripts'
out.mkdir(exist_ok=True)
for sid in map(int,sys.argv[1:]):
    ins,tail=c.script(sid)
    lines=['SCRIPT '+str(sid)+' SWITCHES '+repr(c.switches(tail))]+[str(i)+' '+line for i,line in enumerate(d.lines(ins))]
    (out/('script-'+str(sid)+'.txt')).write_text('\n'.join(lines),encoding='utf8')
    print('\n'.join(lines) if len(lines)<150 else 'SCRIPT '+str(sid)+': '+str(len(lines))+' lines saved')

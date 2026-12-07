from pathlib import Path
import sys
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (17012,12676):
 ins,tail=c.script(sid)
 lines=['SCRIPT '+str(sid),'SWITCHES '+str(c.switches(tail))]+[str(i)+' '+x for i,x in enumerate(d.lines(ins))]
 Path(f'tools/authenticity-20261001/grace-script-{sid}.txt').write_text('\n'.join(lines),encoding='utf-8')
 print('\n'.join(lines))

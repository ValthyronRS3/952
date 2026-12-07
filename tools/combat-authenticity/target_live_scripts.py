import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_components as ui
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
faces={cid:ui.decode(raw) for cid,raw in c.archive(3,1490).items()}
for cid,x in faces.items():
 hooks={k:v for k,v in x.items() if k.startswith('on') or k=='varpTransmit'}
 if hooks:print(cid,hooks)
print('scripts')
for sid in [7962,12011]:
 ins,tail=cs.decode(c.archive(12,sid)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
 print('\nSCRIPT',sid,'args',tail[10:14].hex(),'switches',d.switches(tail));print('\n'.join(cs.lines(ins)))



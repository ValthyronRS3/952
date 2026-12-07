import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_components as ui
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
print('SLOT',c.params(28052))
for sid in [8409,10884,11095]:
 ins,tail=cs.decode(c.archive(12,sid)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
 print('\nSCRIPT',sid,'footer',tail.hex(),'switches',d.switches(tail))
 print('\n'.join(cs.lines(ins)))
for cid in [593,594,595,596]:print('COMPONENT',cid,ui.decode(c.archive(3,1477)[cid]))
for cid,raw in c.archive(3,1488).items():
 face=ui.decode(raw)
 print('TARGETCOMP',cid,face)
for sid in [11097,734,12585]:
 ins,tail=cs.decode(c.archive(12,sid)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
 print('\nSCRIPT',sid,'footer',tail.hex(),'switches',d.switches(tail))
 print('\n'.join(cs.lines(ins)))
for sid in [44912,14784,14792,14787,14739]:print('HEXSTRUCT',sid,c.params(sid))
for cid,raw in c.archive(3,1477).items():
 face=ui.decode(raw)
 if face.get('contentType',0):print('CONTENT',cid,face['contentType'])
for cid,raw in c.archive(3,1490).items():
 face=ui.decode(raw)
 print('LIVE_TARGETCOMP',cid,face)

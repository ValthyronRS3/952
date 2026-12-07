import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
import verify_950_ui_scripts as d
for file in (Path(c.CACHE)/'12').glob('*.dat'):
 try:
  sid=int(file.stem);raw=c.archive(12,sid)[0]
  if len(raw)>220:continue
  ins,tail=v.script(sid)
  if any(op==0x0005 for _,_,op,_,_ in ins):print(sid,[int.from_bytes(tail[n:n+2],'big')for n in [10,12,14]],'\n'+'\n'.join(d.lines(ins)))
 except (KeyError,ValueError,IndexError):pass


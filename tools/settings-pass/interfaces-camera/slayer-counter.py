import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as d
s=c.enum(7716)[1031]
print('layout1031',s,c.params(s));print('choices10750',c.enum(10750));print('setting41734',c.params(41734))
print('masterenum1553',c.enum(1553))
for master,e in c.enum(1553).items():
 print('MASTER',master,e)
 for key,v in list(c.enum(e).items())[:3]:print('TASK',key,v,c.params(v))
for f,b in c.archive(3,1639).items():
 print('IF1639',f,b.hex())
for sid in (10405,3345,13686,8138,8139,8140,8142,13519,13521,13525,13526,13527,13528,16090,14061,14062,7469,9031):
 ins,tail=d.decode(c.archive(12,sid)[0],l.INVERSE,d.WIDTHS950_CLIENT)
 print('SCRIPT',sid,'SWITCHES',l.switches(tail))
 for i,line in enumerate(d.lines(ins)):print(i,line)

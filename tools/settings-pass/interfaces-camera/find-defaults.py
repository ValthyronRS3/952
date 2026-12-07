import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as d
from inspect_native947_interface_slots import reference
wanted={34278144,34278400,34278656,34278912,35235072}
for sid in reference(12):
 ins,tail=d.decode(c.archive(12,sid)[0],l.INVERSE,d.WIDTHS950_CLIENT)
 for i,x in enumerate(ins):
  if x[2]==0x195 and x[3] in wanted:
   print('SCRIPT',sid,'SET',i,'VARC',(x[3]>>8)&65535)
   for j in range(max(0,i-12),min(len(ins),i+5)):print(j,d.lines(ins[j:j+1])[0])

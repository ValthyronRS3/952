import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import cache950 as c
from inspect_native947_interface_slots import reference
print('CONFIG GROUPS',sorted(reference(2)))
for g in (47,69):
 if g not in reference(2):continue
 a=c.archive(2,g);print('GROUP',g,'COUNT',len(a))
 for i in (2827,2828,2829,2830,6565,19949,19926,34078):
  if i in a:print(i,a[i].hex())
for e in (14576,14577,9822,9818,9820,9823,9616,17154,10750):print('ENUM',e,c.enum(e))

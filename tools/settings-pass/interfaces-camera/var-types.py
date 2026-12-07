import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import cache950 as c
for g in (60,61,62,63,64,65,66,67,68):
 a=c.archive(2,g);print('GROUP',g,len(a))
 for i in (0,2827,2828,2829,2830,6565):
  if i in a:print(i,a[i].hex())

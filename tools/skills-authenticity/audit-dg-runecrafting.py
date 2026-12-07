import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
for p in sorted((root/'cache/17').glob('*.dat')):
 for file in c.archive(17,int(p.stem)):
  n=int(p.stem)*256+file
  try:e=c.enum(n)
  except Exception:continue
  if any(x in (6850,6851,5189) for x in e.values()):print(n,e)
for n in (19438,19439,14980):print('STRUCT',n,c.params(n))

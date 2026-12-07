import sys,re
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as c
from pathlib import Path
for path in Path('cache/3').glob('*.dat'):
 try:
  for k,b in c.archive(3,int(path.stem)).items():
   strings=[s.decode('latin1') for s in re.findall(rb'[ -~]{5,}',b)]
   if any(any(t in s.lower() for t in ('bank all','loot all','claim all','reward chest')) for s in strings): print(path.stem,k,strings)
 except Exception: pass

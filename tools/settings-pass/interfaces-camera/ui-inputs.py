import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import verify_950_components as c
for i in range(365,366):
 for f in range(18,46):
  print(i,f,json.dumps(c.decode(c.archive(3,i)[f])))

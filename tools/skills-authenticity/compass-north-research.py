from pathlib import Path
import sys,json
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_components as ui
for path in (root/'cache/3').glob('*.dat'):
 group=int(path.stem)
 for file,raw in c.archive(3,group).items():
  if b'Face-north' in raw or b'Face north' in raw:
   print(group,file,json.dumps(ui.decode(raw)))

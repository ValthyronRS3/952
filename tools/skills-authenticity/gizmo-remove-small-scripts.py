from pathlib import Path
import sys
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import verify_950_lodestones as s
import verify_950_ui_scripts as d
for f in (root/'cache/12').glob('*.dat'):
    try:a,t=s.script(int(f.stem))
    except Exception:continue
    if len(a)<16 and any(x[2]==0x3c0 for x in a):print(f.stem,list(d.lines(a)))

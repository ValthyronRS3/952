import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path('tools').resolve()))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
ins,tail=c.script(5828)
lines=list(d.lines(ins))
Path('tools/authenticity-20261001/tooltip-5828.txt').write_text('\n'.join(str(i)+' '+x for i,x in enumerate(lines)),encoding='utf-8')
for i,x in enumerate(lines):
 if any(str(v) in x for v in [7596,6833,38451,38453,52217]): print('\n'.join(str(j)+' '+lines[j] for j in range(max(0,i-8),min(len(lines),i+18))))

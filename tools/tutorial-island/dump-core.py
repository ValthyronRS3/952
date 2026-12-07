import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import verify_950_lodestones as s,verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent/'appearance-evidence'
for sid in [13281,13569]:
 ins,tail=cs.decode(s.cache.archive(12,sid)[0],s.INVERSE,cs.WIDTHS950_CLIENT)
 (out/f'cs{sid}.txt').write_text('\n'.join(f'{i:04d} {v}' for i,v in enumerate(cs.lines(ins)))+'\nSWITCHES '+str(s.switches(tail)),encoding='utf-8')










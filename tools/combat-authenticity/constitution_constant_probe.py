import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c,verify_950_lodestones as d,verify_950_ui_scripts as cs
values={3903,6500,24189};needles=[x.to_bytes(4,'big') for x in values];result={}
for path in (Path(c.CACHE)/'12').glob('*.dat'):
 sid=int(path.stem);raw=c.archive(12,sid)[0]
 if not any(n in raw for n in needles):continue
 try:ins,tail=cs.decode(raw,d.INVERSE,cs.WIDTHS950_CLIENT)
 except Exception:continue
 hits=[i for i,r in enumerate(ins) if r[2]==0x511 and r[3][0]==0 and r[3][1] in values]
 if hits:result[sid]={'hits':hits,'instructions':cs.lines(ins)}
Path('protocol-analysis/combat-authenticity-2026-09-30-constitution-constants.json').write_text(json.dumps(result,indent=2))
for sid,row in result.items():
 print('SCRIPT',sid)
 for i in row['hits']:print('\n'.join(row['instructions'][max(0,i-7):i+10]))

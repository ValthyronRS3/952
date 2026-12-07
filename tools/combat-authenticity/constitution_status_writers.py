import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs
values={34553600,34552064,34552320,6500<<8,34960384}
needles=[x.to_bytes(4,'big') for x in values]
result={};failures=[]
for path in (Path(c.CACHE)/'12').glob('*.dat'):
 try:
  sid=int(path.stem);raw=c.archive(12,sid)[0]
  if not any(n in raw for n in needles):continue
  ins,tail=cs.decode(raw,d.INVERSE,cs.WIDTHS950_CLIENT)
  wanted=[i for i,r in enumerate(ins) if r[2] in (0x195,0x1ca) and r[3] in values]
  if wanted:result[sid]={'sha256':hashlib.sha256(raw).hexdigest(),'references':[[i,list(ins[i][2:4])] for i in wanted],'instructions':cs.lines(ins),'switches':d.switches(tail)}
 except Exception as ex:failures.append([str(path),str(ex)])
Path('protocol-analysis/combat-authenticity-2026-09-30-constitution-status-writers.json').write_text(json.dumps({'scripts':result,'failures':failures},indent=2))
for sid,row in result.items():print(sid,row['references'])
print('FAILURES',len(failures))

import sys
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c;import verify_950_lodestones as l;import verify_950_ui_scripts as s
for path in Path('cache/12').glob('*.dat'):
 sid=int(path.stem);b=c.archive(12,sid)[0]
 if not any(x.to_bytes(4,'big') in b for x in [11010083,11010084]):continue
 try:ins,tail=l.script(sid)
 except:continue
 Path(f'tools/authenticity-20261001/reward-script-{sid}.txt').write_text('SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+x for i,x in enumerate(s.lines(ins))))
 print(sid,len(ins),[x[3] for x in ins if x[2]==0x895])

import sys,json
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c;import verify_950_lodestones as l;import verify_950_ui_scripts as s
for sid in list(range(6540,6557))+[15106]:
 try:ins,tail=l.script(sid)
 except:continue
 text='SWITCHES '+str(l.switches(tail))+'\n'+'\n'.join(str(i)+' '+x for i,x in enumerate(s.lines(ins)))
 Path(f'tools/authenticity-20261001/reward-script-{sid}.txt').write_text(text)
 print(sid,len(ins),[x[3] for x in ins if x[2]==0x895])
rows=json.loads(Path('tools/authenticity-20261001/reward-interface-168.json').read_text())
for k in ['2','35','36','37','70']:print('COMP',k,rows[k])

from pathlib import Path
import sys,json,struct
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_components as ui
import verify_950_lodestones as scripts
matches=[]
for path in (root/'cache/3').glob('*.dat'):
 g=int(path.stem)
 for f,raw in c.archive(3,g).items():
  if any(s in raw.lower() for s in (b'spirit tree',b'gnome stronghold',b'khazard')):
   d=ui.decode(raw);matches.append((g,f,d));print('UI',g,f,json.dumps(d))
ins,tail=scripts.script(5828);switches=scripts.switches(tail)
for key in (41076,41078,24205):
 for i,t in enumerate(ins):
  if t[2]==0x51a and key in switches[t[3]]:
   at=i+1+switches[t[3]][key];print('TOOLTIP',key,at,ins[at:at+22])
(root/'protocol-analysis/skills-authenticity-validation-20260929/rooter-ui-evidence.json').write_text(json.dumps(matches,indent=2))

from pathlib import Path
import sys,json
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
import verify_950_ui_scripts as d
import verify_950_components as ui
out=root/'protocol-analysis/skills-authenticity-validation-20260929/calorie-bomb'
matches=[]
for f in sorted((root/'cache/12').glob('*.dat')):
 sid=int(f.stem)
 try:ins,tail=v.script(sid)
 except (ValueError,IndexError,KeyError):continue
 vals=[op[3][1] if op[2]==0x511 else op[3] for op in ins]
 hits=[(i,str(val)) for i,val in enumerate(vals) if isinstance(val,int) and val in (37401,37402,37403,37404,37405,37406,42341) or isinstance(val,str) and 'calorie' in val.lower()]
 if hits:
  matches.append({'script':sid,'hits':hits})
  (out/f'script-{sid}.txt').write_text('SWITCHES '+repr(v.switches(tail))+'\n'+'\n'.join(str(i)+' '+line for i,line in enumerate(d.lines(ins))),encoding='utf8')
widgets=[]
for f in sorted((root/'cache/3').glob('*.dat')):
 interface=int(f.stem)
 try:parts=c.archive(3,interface)
 except (ValueError,IndexError,KeyError):continue
 for component,raw in parts.items():
  if b'calorie' in raw.lower():
   try:value=ui.decode(raw)
   except Exception:value=raw.hex()
   widgets.append({'interface':interface,'component':component,'data':value})
(out/'ui-research.json').write_text(json.dumps({'scripts':matches,'widgets':widgets},indent=2),encoding='utf8')
print('Scripts',matches);print('Widgets',widgets)

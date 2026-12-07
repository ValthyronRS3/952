from pathlib import Path
import sys,json,struct
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_components as ui
import verify_950_lodestones as scripts
out={};sids=set()
for f,b in c.archive(3,1145).items():
 d=ui.decode(b);out[f]=d
 print(f,{k:v for k,v in d.items() if k in ('type','contentType','text','sprite','parent','x','y','w','h','ops','optionMask') or k.startswith('on')})
 for k,v in d.items():
  if k.startswith('on') and isinstance(v,list) and v and isinstance(v[0],int):sids.add(v[0])
print('ARITIES',{n:struct.unpack('>I6H',scripts.script(n)[1][:16]) for n in sorted(sids)})
for bit in (37518,37519,16523):print('VARBIT',bit,c.archive(2,69)[bit].hex())
(root/'protocol-analysis/skills-authenticity-validation-20260929/rooter-ui-1145.json').write_text(json.dumps(out,indent=2))

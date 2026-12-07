import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'Valthyron952/tools/retaliate'))
import _cache950 as c
pins={};slots=[];decoded=[]
for cid,raw in c.archive(3,116).items():
    pins[f'3.116.{cid}']=hashlib.sha256(raw).hexdigest()
    d=c.decode_component(raw);decoded.append({'component':cid,**d})
    hook=d.get('onInvTransmit',[])
    if hook and hook[0]==689:slots.append((hook[2],cid))
for sid in [5872,5768,689,5570,1092,6712,3497,6431]:
    pins[f'12.{sid}.0']=hashlib.sha256(c.archive(12,sid)[0]).hexdigest()
for bit in [2472,20532,20534,20478]:
    pins[f'2.69.{bit}']=hashlib.sha256(c.archive(2,69)[bit]).hexdigest()
pins['18.87.90']=hashlib.sha256(c.archive(18,11226>>7)[11226&127]).hexdigest()
dest=root/'Valthyron952/resources/native950/dg-bind-ui-950.properties'
dest.write_text('# Native Bound Setup116: components, item573 scripts and variables.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n')
out=root/'protocol-analysis/skills-authenticity-validation-20260929/dg-bind-ui'
out.mkdir(exist_ok=True)
(out/'interface116.json').write_text(json.dumps(decoded,indent=2))
(out/'slots.json').write_text(json.dumps(sorted(slots),indent=2))
print('Pins:',len(pins),'Container slots:',len(slots))
print('Components in container slot order:',[cid for slot,cid in sorted(slots)])

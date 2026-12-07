from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
base=Path(__file__).resolve().parent
sys.path.insert(0,str(base.parent))
import cache950 as c
out=base/'tracker-stage';(out/'resources/native950').mkdir(parents=True,exist_ok=True)
pins={}
def pin(i,g,f):pins[f'{i}.{g}.{f}']=hashlib.sha256(c.archive(i,g)[f]).hexdigest()
for v in range(44109,44163):pin(22,v>>5,v&31)
for v in [12251,15492,15493,15501]:pin(17,v>>8,v&255)
for v in [39917,44768,44769,44770,60098,44834,44835]:pin(2,69,v)
for v in [9057,9058,8221,9406,9407,9533,13281,13285]:pin(12,v,0)
(out/'resources/native950/tutorial-tracker-950.properties').write_text('# Original Tutorial Island path header, all53 authored steps and exact progress readers.\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n',encoding='ascii')
print('pins',len(pins))

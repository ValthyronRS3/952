import sys,hashlib,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as d
bindings=set()
structs=(4195,41766,41767,41768,41769,41773,41772,1449,41740,4291,51059,51060,41510,41734,31711)
for sid in structs:bindings.add((22,sid>>5,sid&31))
for s in (2830,2526,2973,2990,2991,2975,5590,5591,5181,7909,8764,10424,10445,10446,10447,10448,10450,10451,10939,10603,2987,10405,3345,13686,8138,8139,8140,8141,8142,13519,13525,13526,13527,16090,14061,7469,9031,11608):bindings.add((12,s,0))
for row in (3515,3522,3523,3518,5634,1320,14528):bindings.add((2,41,row))
for bit in (19949,19926,34078,42101,42102,28385,9071,9072,9068):bindings.add((2,69,bit))
for varp in (183,185,10077):bindings.add((2,60,varp))
for varc in (2827,2828,2829,2830,6565):bindings.add((2,62,varc))
for e in (14576,14568,14569,7716,10750,1563):bindings.add((17,e>>8,e&255))
for f in c.archive(3,1639):bindings.add((3,1639,f))
for f in (673,674,675,676):bindings.add((3,1477,f))
for f in (18,19,20):bindings.add((3,365,f))
for p in (7513,7514,7519,7520,7524):bindings.add((2,11,p))
pins={'.'.join(map(str,k)):hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest() for k in sorted(bindings)}
p=root/'Valthyron952/resources/native950/interface-camera-settings-950-pins.properties'
p.write_text('# Read-only cache2721/native950 Camera and value-notification evidence.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in pins.items())+'\n',encoding='ascii')
ins,tail=d.decode(c.archive(12,8764)[0],l.INVERSE,d.WIDTHS950_CLIENT)
(root/'tools/settings-pass/interfaces-camera/camera-initializer-8764.txt').write_text('\n'.join(d.lines(ins)),encoding='utf-8')
print('PASS',len(pins),'cache pins generated')


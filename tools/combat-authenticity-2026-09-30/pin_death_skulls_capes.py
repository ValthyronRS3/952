from pathlib import Path
import hashlib, sys
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as c
addresses={(19,i>>8,i&255) for i in [52504,55189,55194,55262]}
addresses.update((22,i>>5,i&31) for i in [45806,48355])
addresses.add((2,11,6186))
pins=[]
for i,g,f in sorted(addresses):
    raw=c.archive(i,g)[f]
    assert raw,(i,g,f)
    pins.append(f'{i}.{g}.{f}={hashlib.sha256(raw).hexdigest()}')
Path('Valthyron952/resources/native950/death-skulls-capes-950.properties').write_text(
    '# Exact physical Igneous capes and typed two-extra-bounce passives; TokHaar negatives.\ncount='
    +str(len(pins))+'\n'+'\n'.join(pins)+'\n',encoding='utf-8')
print('PASS',len(pins),'Death Skulls cape pins')

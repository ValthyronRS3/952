from pathlib import Path
import hashlib, sys
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as c
addresses={(19,i>>8,i&255) for i in [55211,55212,55213,55332,55333,55334,55335]}
addresses.update((2,11,i) for i in [8571,5524,5525,5527,1326,5551])
pins=[]
for i,g,f in sorted(addresses):
 raw=c.archive(i,g)[f]
 assert raw,(i,g,f)
 pins.append(f'{i}.{g}.{f}={hashlib.sha256(raw).hexdigest()}')
Path('Valthyron952/resources/native950/conjure-connection-950.properties').write_text('# Dragonfire shroud typed Underworld Connection; ordinary ammo charge is independent of divine charge.\ncount='+str(len(pins))+'\n'+'\n'.join(pins)+'\n',encoding='utf-8')
print('PASS',len(pins),'conjure connection pins')

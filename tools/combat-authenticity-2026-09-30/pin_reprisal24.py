"""Reproduce only exact Reprisal24 dependencies; cache is read-only."""
from pathlib import Path
import hashlib,sys
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as c
assert c.enum(6737)[33]==33650
p=c.params(33650)
assert all(p[k]==v for k,v in {2793:33,2794:'Reprisal',2807:85,2796:100,2799:3,2798:150,3740:10}.items())
assert c.archive(2,69)[32628].hex()=='010018d702181800'
addresses={(22,33650>>5,33650&31),(17,6737>>8,6737&255),(19,37630>>8,37630&255),(2,69,32628),(8,799,0)}
addresses.update((12,s,0) for s in [6570,11073,15411])
pins={f'{i}.{g}.{f}':hashlib.sha256(c.archive(i,g)[f]).hexdigest() for i,g,f in addresses}
root=Path('Valthyron952/resources/native950')
(root/'reprisal-950.properties').write_text('# Exact Reprisal identity, codex, unlock and authored countdown; no invented AV/counter.\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items())),encoding='utf-8')
path=root/'ability-unlock-bindings-950.properties'
s=path.read_text()
for key,address in [('varbit.32628',(2,69,32628)),('item.37630',(19,37630>>8,37630&255))]:
 value=hashlib.sha256(c.archive(address[0],address[1])[address[2]]).hexdigest()
 if key+'=' not in s:s+=key+'='+value+'\n'
path.write_text(s,encoding='utf-8')
path=root/'utility-abilities-950.properties';s=path.read_text()
key='22.1051.18'
if key+'=' not in s:s+=key+'='+pins[key]+'\n'
path.write_text(s,encoding='utf-8')
print('PASS',len(pins),'Reprisal pins plus explicit codex/unlock bindings')

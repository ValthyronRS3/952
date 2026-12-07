"""Independent cache identities and current Wiki-hosted explicit timing tables."""
import sys,json,hashlib,re
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2];sys.path.insert(0,str(ROOT/'tools'))
import cache950 as c
pins={}
def pin(index,group,file=0):
 raw=c.archive(index,group)[file];pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest();return raw
for id in [11235,11236,13405,15701,15702,15703,15704,21777,21778,36605,36606,36609,36610]:pin(19,id>>8,id&255)
for id in [28430,47055,49566,14937,14939]:pin(22,id>>5,id&31)
for id in [4332,4333,4338,5524,5525,3793]:pin(2,11,id)
assert c.params(47055)[2794]=='Tempest of Armadyl' and c.params(47055)[3740]==5
assert c.params(49566)[8884]==1 and c.params(49566)[8885]==4
source=ROOT/'protocol-analysis/combat-authenticity-2026-09-30-wiki-rot-BnzL-RVP.js'
text=source.read_text(encoding='utf-8-sig')
proof={}
for name,timings in [('descent of darkness','[0,0]'),('tempest of armadyl','[0,1,2,3,4]')]:
 start=text.index('"'+name+'":{');end=text.index('},"',start)+1;row=text[start:end]
 assert 'hitTimings:'+timings in row
 if name=='tempest of armadyl':assert 'duration:5' in row
 proof[name]=row
evidence={'source':'https://tools.runescape.wiki/rs-rot/rotation_builder',
 'import':'https://tools.runescape.wiki/rs-rot/_app/immutable/chunks/BnzL-RVP.js',
 'sha256':hashlib.sha256(source.read_bytes()).hexdigest(),'timings':proof,
 'qualification':'The live Wiki-hosted calculator independently distinguishes Rapid Fire1..8 from Tempest0..4. Special cast animations/projectiles are not guessed from old PlayerCombat.',
 'tempest_status':'Current Wiki Tempest of Armadyl (status) revision36323350 explicitly records its removal on4March2024. The obsolete47055 self-buff is not published; the current native channel bar explicitly receives5ticks.'}
path=ROOT/'Valthyron952/resources/native950/ranged-magic-specials-950.properties'
encoded='# Verified ranged/magic special identities; ranged_magic_specials_evidence.py\ncount='+str(len(pins))+'\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
if '--write' in sys.argv:
 path.write_text(encoded)
 (ROOT/'protocol-analysis/combat-authenticity-2026-09-30-ranged-magic-specials-evidence.json').write_text(json.dumps(evidence,indent=2))
else:assert path.read_text()==encoded
print('PASS two exact special identities and current timing tables;',len(pins),'pins')

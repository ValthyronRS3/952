"""Exact paired950 Tumeken equipment identities and activation/set contract."""
import sys,hashlib,json
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import cache950 as c
p=c.params(52071)
assert p[2794]=="Tumeken's Resplendence" and p[7382]==9
assert (p[5818],p[5819],p[5820])==(3,4,5)
assert p[2795]=='Per piece worn, grants 1.5% Critical Strike Chance while inside your Sunshine ability.'
assert p[5814]=='Asphyxiate deals 40% less damage, but hits once every 0.6s for a total of 8 hits.'
assert p[5815]=='Channelled Might instead lasts 9 seconds and increases your Critical Strike Damage by 35%.'
assert [p[k] for k in (3205,3210,3211,3212,3215,3216,3217,3220,3225)]==[59344,59336,59338,59339,59346,59348,59349,59342,59340]
pins={f'22.{52071>>5}.{52071&31}':hashlib.sha256(c.archive(22,52071>>5)[52071&31]).hexdigest()}
for id in range(59336,59350):pins[f'19.{id>>8}.{id&255}']=hashlib.sha256(c.archive(19,id>>8)[id&255]).hexdigest()
encoded='# Tumeken set52071 and all14 exact equipment/noted/uncharged forms; tumeken_evidence.py\ncount='+str(len(pins))+'\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
resource=ROOT/'Valthyron952/resources/native950/tumeken-combat-950.properties'
if '--write' in sys.argv:
 resource.write_text(encoded)
 (ROOT/'protocol-analysis/combat-authenticity-2026-09-30-tumeken-set-evidence.json').write_text(json.dumps({'struct':52071,'params':p,'pins':pins,'item_decoder_evidence':'combat-authenticity-2026-09-30-tumeken-cache.log','wiki_template_revision':37034388,'wiki_asphyxiate_revision':37076065,'wear_semantics':'Each piece has a nine-tick continuous-wear timer. A removed/replaced/invalid/unpowered piece loses its own contribution; remaining pieces retain their timers.'},indent=2)+'\n')
else:assert resource.read_text()==encoded
print('PASS: set thresholds3/4/5, delay9, reduced8-hit variant and '+str(len(pins))+' pins')

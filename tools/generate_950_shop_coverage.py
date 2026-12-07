#!/usr/bin/env python3
"""Pin ordinary merchant identities and each stock item, retaining the shipped local economy."""
import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1]
rows=json.loads((ROOT/'Valthyron952/resources/native950/shops-950.json').read_text())
old={r['shopId']:r for r in json.loads((ROOT/'Valthyron952/data/items/shops.json').read_text())}
pins={};summary=[]
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
for row in rows:
 for id in row['npcIds']:
  raw=pin(18,id>>7,id&127)
  assert (row['npcName']+'\0').encode() in raw and b'Trade\0' in raw,(id,row['npcName'])
 items=old[row['shopId']]['items'] if row['shopId'] else row['items']
 for item in items:pin(19,item['id']>>8,item['id']&255)
 summary.append(dict(npcIds=row['npcIds'],name=row['npcName'],sourceShop=row['shopId'],items=len(items)))
for item in (995,1785,1786,221,222):pin(19,item>>8,item&255)
for script in (2720,6077,6083,6087,6089,6093):pin(12,script,0)
for enum in (733,1441):pin(17,enum>>8,enum&255)
text='# Current950 ordinary merchant and coin stock pins.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))
(ROOT/'Valthyron952/resources/native950/shop-coverage-950.properties').write_bytes(text.encode())
report={'rows':summary,'pins':pins,'sources':['https://runescape.wiki/w/Rune_shop','https://runescape.wiki/w/Nurmof%27s_Pickaxe_Shop','https://runescape.wiki/w/Gerrant%27s_Fishy_Business','https://runescape.wiki/w/Harry%27s_Fishing_Shop'],
 'scope':'Existing six local merchant stocks/general store retained; five useful ordinary stock subsets added. Prices from current cache/client scripts; stock quantities local configuration. No claim of full retail stock, daily freebies or individual timers.',
 'drift':['553 is now Banker, not Aubury; use5913 Trade4','558 is a morph base, not directly traded; verified Gerrant forms12261/11699','594 Nurmof previously routed to donor shop159','NPC map duplicate+100 shops must not replace canonical first definition','Ironman+1000 offset must apply exactly once; stock records must not alias']}
(ROOT/'protocol-analysis/shop-coverage-950-evidence.json').write_bytes((json.dumps(report,indent=2)+'\n').replace('\n','\r\n').encode())
print('PASS',sum(len(r['npcIds'])for r in rows),'merchant identities',len(pins),'cache pins')

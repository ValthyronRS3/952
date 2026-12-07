#!/usr/bin/env python3
"""Read-only current950 life-item/cache and retained Wiki evidence oracle; --write regenerates reviewed evidence."""
import sys,hashlib,json
from pathlib import Path
sys.dont_write_bytecode=True
import cache950
ROOT=Path(__file__).resolve().parents[1]
PINS=ROOT/'Valthyron952/resources/native950/life-signs-950.properties'
OUT=ROOT/'protocol-analysis/life-signs-950-evidence.json'
def derive():
 rows=[];pins={};sources=[]
 for id,name,slot in [(29290,'Sign of life',17),(29292,'Portent of life',-1)]:
  raw=cache950.archive(19,id>>8)[id&255]
  assert name.encode()+b'\0' in raw and b'Check cooldown\0' in raw
  digest=hashlib.sha256(raw).hexdigest();pins[str(id)]=digest
  wiki=ROOT/'protocol-analysis/wiki-life-signs'/(name.replace(' ','_')+'.txt');text=wiki.read_text(encoding='utf-8')
  assert '|id = '+str(id) in text and '25%' in text and ('1 hour cooldown' in text or '1-hour cooldown' in text)
  assert 'continues even while lobbied or logged out' in text
  rows.append(dict(id=id,name=name,equipSlot=slot,stackable=False,inventoryCooldownOption=3,sha256=digest,cache='19/%d/%d'%(id>>8,id&255)))
  sources.append(dict(url='https://runescape.wiki/w/'+name.replace(' ','_'),snapshot=str(wiki.relative_to(ROOT)).replace('\\','/'),sha256=hashlib.sha256(wiki.read_bytes()).hexdigest()))
 report=dict(items=rows,sources=sources,mechanics=dict(heal='25% of current maximum life points, integer floor and minimum1',cooldownMillis=3600000,offlineCountdown=True,featureTag=16,scope='Ordinary equipped sign or backpack portent at native PvM lethal-hit boundary. Equipped sign before backpack portent is explicit local precedence, not a claimed retail priority.',limits='No guessed animation/buff packet. No Death variants, Defence cape, Death Support, Immortality, PvP/controller/dungeon exceptions or all-death-source claim.'),definitionValidation='Runtime strict decoder independently validates name, slot, unnoted/unbound/unlent/unsharded shape, nonstackable and option3. Existing Divination catalogue already creates both items.')
 return json.dumps(report,indent=2)+'\n','# Current950 ordinary life-item records; verify_950_life_signs.py\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items()))
if __name__=='__main__':
 report,pins=derive()
 if '--write' in sys.argv:OUT.write_text(report,encoding='utf-8');PINS.write_text(pins,encoding='utf-8')
 else:assert OUT.read_text(encoding='utf-8')==report and PINS.read_text(encoding='utf-8')==pins,'Life-item evidence changed'
 print('PASS current950 life signs/portents:2 item pins,2 retained Wiki sources,shared offline cooldown')

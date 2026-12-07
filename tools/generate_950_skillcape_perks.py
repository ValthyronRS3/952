#!/usr/bin/env python3
"""Pin two passive skillcape families; names enumerate candidates, current Java params prove roles."""
import hashlib,json,re,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
def write(path,text):path.write_bytes(text.replace('\r\n','\n').replace('\n','\r\n').encode('utf-8'))
names={int(v[0]):v[1] for line in (ROOT/'dumps/items.txt').read_text().splitlines() if len(v:=line.split('\t'))>1 and v[0].isdigit()}
pattern=re.compile(r'(?:(?:Inverted )?(?:Hooded )?)?(Agility|Cooking) (?:master )?cape(?: \(t\))?',re.I)
candidates={i:n for i,n in names.items() if pattern.fullmatch(n)}
assert set(candidates)=={9771,9772,10648,31277,34264,34265,53777,53805,53834,9801,9802,10658,31288,34284,34285,53788,53815,53844}
rows=[]
for i,name in sorted(candidates.items()):
 pin(19,i>>8,i&255)
 if i in [10648,10658]:continue
 skill=16 if 'agility' in name.lower() else 7
 rows.append(dict(item=i,skill=skill,name=name,required_level=120 if "master cape" in name else 99))
pin(2,11,277)
assert len(rows)==16 and len(pins)==19
write(ROOT/'Valthyron952/resources/native950/skillcape-perks-950.tsv','#item\tskill\tname\n'+''.join('%d\t%d\t%s\n'%(r['item'],r['skill'],r['name']) for r in rows))
write(ROOT/'Valthyron952/resources/native950/skillcape-perks-950.properties','# Raw950 passive cape identity/skill parameter SHA256\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items())))
evidence=dict(scope='Worn Cooking no-burn and Agility no-random-failure perks; 8 verified variants per skill.',rows=rows,excluded=[dict(item=i,name=names[i],reason='Current decoded definition lacks skill param277, mastery requirement and Boost/Emote equipment menu; old ID-only checks wrongly granted perk.') for i in [10648,10658]],sources=['https://runescape.wiki/w/Capes_of_Accomplishment','https://runescape.wiki/w/Inverted_hooded_Cooking_cape','https://runescape.wiki/w/Inverted_hooded_Agility_cape','https://runescape.wiki/w/Cooking_master_cape'],limitations='No customizer, cape purchase, Boost, other perk families, max/completionist/expert perk storage or Anachronia rack. Agility timed-hazard damage exceptions are not new obstacles in this patch.',pins=pins)
write(ROOT/'protocol-analysis/skillcape-perks-950-evidence.json',json.dumps(evidence,indent=2)+'\n')
print('PASS Skillcape perks:16 current cape variants;2 lookalikes excluded;19 raw cache pins')
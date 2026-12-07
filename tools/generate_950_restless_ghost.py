#!/usr/bin/env python3
"""Pin current950 The Restless Ghost quest, NPCs, items and actual map placements."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import map950 as m
ROOT=Path(__file__).resolve().parents[1]
pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
assert c.cs.cache.enum(2252)[11]==27
pin(17,2252>>8,2252&255)
q=pin(2,35,27)
assert b'The Restless Ghost\0' in q and b'125 Prayer XP lamp<br>Five ancient bones that each give 200 Prayer XP\0' in q
for npc in (456,457,458,459):pin(18,npc>>7,npc&127)
for item in (552,553,15410,41379):pin(19,item>>8,item&255)
for obj in (89480,89481,89482,47713,47714,47715):pin(16,obj>>8,obj&255)
for bit in (10790,10791):pin(2,69,bit)
placements=[]
for oid,x,y,typ,rot in [(89480,3250,3192,10,1),(47713,3235,3146,10,2)]:
 g=m.map_group(x>>6,y>>6);loc=pin(5,g,0);pin(5,g,3)
 assert (oid,x&63,y&63,0,typ,rot) in m.decode_locs(loc)
 placements.append(dict(id=oid,x=x,y=y,plane=0,type=typ,rotation=rot,mapGroup=g))
for x,y in ((3244,3205),(3147,3175)):
 g=m.map_group(x>>6,y>>6);pin(5,g,0);pin(5,g,3)
report=dict(quest=dict(key=11,definition=27,name='The Restless Ghost',varp=2324,stages={'accepted':1,'amulet':2,'missingSkull':3,'foundSkull':4,'complete':5},questPoints=1),items={'amulet':552,'skull':553,'lamp':41379,'bones':15410},npcs={'Aereck':456,'Urhney':458,'ghost':457,'warlock':459},rewards={'prayerLamp':125,'ancientBones':5,'prayerPerBone':200},placements=placements,pins=pins,sources=['https://runescape.wiki/w/Transcript:The_Restless_Ghost','https://runescape.wiki/w/Rocks_(The_Restless_Ghost)','https://runescape.wiki/w/Ancient_bones_(The_Restless_Ghost)','https://pt.runescape.wiki/w/Esqueleto_bruxo'],limitations='No guessed cinematic, warlock animation or projectile. The wiki leaves warlock attack/Defence levels unknown; quest-only profile retains authored0 and existing RS2 hit chance approximation, with current magic accuracy150, maxhit20LP, armour150, speed4 and wiki500LP. Lifetime120ticks is a bounded server cleanup policy, not a retail timing claim. Reward lamp grants its fixed125PrayerXP directly. No full gravestone cosmetics UI.')
(ROOT/'Valthyron952/resources/native950/restless-ghost-950.properties').write_bytes(('# The Restless Ghost paired950cache pins.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(ROOT/'protocol-analysis/restless-ghost-950-evidence.json').write_bytes((json.dumps(report,indent=2)+'\n').replace('\n','\r\n').encode())
print('PASS Restless Ghost: %d pins, current quest/rewards and actual coffin/mound placements'%len(pins))

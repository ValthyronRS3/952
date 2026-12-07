#!/usr/bin/env python3
"""Pin the paired 950 Witch's Potion miniquest and ordinary gathering assets."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import map950 as m
ROOT=Path(__file__).resolve().parents[1]
pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
assert c.cs.cache.enum(2252)[264]==178
pin(17,2252>>8,2252&255)
q=pin(2,35,178)
assert b"Witch's Potion (miniquest)\0" in q and bytes.fromhex('030109a90000000100000003') in q and b'325 Magic XP\0' in q
assert pin(16,2024>>8,2024&255).hex()=='1b130112d0ffffff09a938020238023802380300'
for oid in (14338,14339,3366,71899):pin(16,oid>>8,oid&255)
for npc in (307,583,47):pin(18,npc>>7,npc&127)
for item in (300,2146,2142,2143,221,222,1957,1958,995):pin(19,item>>8,item&255)
placements=[]
for oid,x,y,typ,rot in [(2024,2967,3205,11,1),(3366,2946,3251,10,0),(71899,2970,3213,10,1)]:
 g=m.map_group(x>>6,y>>6);loc=pin(5,g,0);pin(5,g,3)
 assert (oid,x&63,y&63,0,typ,rot) in m.decode_locs(loc)
 placements.append(dict(id=oid,x=x,y=y,plane=0,type=typ,rotation=rot,mapGroup=g))
report=dict(quest=dict(key=264,definition=178,name="Witch's Potion (miniquest)",varp=2473,started=1,prepared=2,completed=3,questPoints=0,magicXp=325),cauldron=dict(base=2024,transforms=[14338,14338,14339,14338],drink=14339),ingredients=[300,2146,221,1957],placements=placements,pins=pins,sources=['https://runescape.wiki/w/Whitches_potion','https://runescape.wiki/w/Hetty','https://runescape.wiki/w/Witch%27s_Potion_%28miniquest%29/Quick_guide'],limitations='Hetty/Betty retain the shipped roster anchors, checked for clear paired-cache floor. Rat47 is authored in the Rimmington archery-shop area if none nearby. No guessed animation or cinematic. Betty offers one ordinary eye for3coins through a bounded dialogue, not her full retail shop.')
(ROOT/'Valthyron952/resources/native950/witchs-potion-950.properties').write_bytes(('# Witch\'s Potion paired950cache pins.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(ROOT/'protocol-analysis/witchs-potion-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PASS Witch Potion: %d pins, stages0/1/2/3, actual personal cauldron and gathering map assets'%len(pins))

#!/usr/bin/env python3
"""Current Druidic Ritual quest identity, personal fishing morph and reachable map assets.
The quest's published thresholds are proven; finer server progress uses saved flags.
This generator does not invent intermediate retail stage numbers or cinematic opcodes.
"""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import map950 as m
ROOT=Path(__file__).resolve().parents[1]
pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
assert c.cs.cache.enum(2252)[33]==111
pin(17,2252>>8,2252&255)
raw=pin(2,35,111)
assert b'Druidic Ritual\0' in raw and bytes.fromhex('16010034360000000200000008') in raw
assert b'250 Herblore XP\0' in raw and b'15 noted guam<br>15 noted eye of newt\0' in raw
assert b"In 2012 this quest replaced 2002's 'Druidic Ritual'.\0" in raw
assert pin(2,69,13366).hex()=='01000a8602000300'
assert pin(2,69,13372).hex()=='01000a8602090900'
pin(2,60,2694)
assert pin(16,67686>>8,67686&255).hex()=='1301151d1427191bcf00343cffff017fff8001086700'
for oid in (67043,67044,67045,67687):pin(16,oid>>8,oid&255)
for npc in (454,455,15107,15108,15109,15110,15111):pin(18,npc>>7,npc&127)
for item in (199,200,221,222,229,995,307,1755,23096,23097,23098,23099,23100):pin(19,item>>8,item&255)
placements=[]
for oid,x,y,rot in [(67043,2915,3465,3),(67044,2220,4531,1),(67045,2206,4489,1),(67686,2906,3398,0)]:
 g=m.map_group(x>>6,y>>6);loc=pin(5,g,0);pin(5,g,3)
 assert (oid,x&63,y&63,0,10,rot) in m.decode_locs(loc)
 placements.append(dict(id=oid,x=x,y=y,plane=0,type=10,rotation=rot,mapGroup=g))
report=dict(quest=dict(key=33,definition=111,name='Druidic Ritual',varbit=13366,varp=2694,bits=[0,3],started=2,completed=8,questPoints=4,herbloreXp=250,rewards=[[200,15],[222,15]]),fishing=dict(base=67686,visible=67687,varbit=13372,varp=2694,bit=9,transforms=[-1,67687,-1]),placements=placements,pins=pins,
 sources=['https://runescape.wiki/w/Druidic_Ritual/Quick_guide','https://runescape.wiki/w/Cave_entrance_%28Burthorpe_Slayer_Cave%29'],
 limitations='Only quest thresholds2/8 and fishing morph gate are client-cache-proven. Briefing, ingredient handover and narrated ritual are saved server flags. The current guide completes with Sanfew. No historic meat quest, server cutscene packet, copied legacy cave coordinates or intermediate stage value is assumed. Exact map endpoints are paired from their role and unique cave layout; safe entry tiles are checked by DruidicRitualProbe950. The ritual presentation is narrated, not the retail cinematic.')
(ROOT/'Valthyron952/resources/native950/druidic-ritual-950.properties').write_bytes(('# Current Druidic Ritual identity and authoritative world assets.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(ROOT/'protocol-analysis/druidic-ritual-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PASS current Druidic Ritual: %d pins, 4 exact map objects, varbit13366 thresholds2/8, fishing morph13372'%len(pins))

#!/usr/bin/env python3
"""Read-only authored base-emote identity and current UI binding proof."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import generate_950_npc_combat_animations as animations
ROOT=Path(__file__).resolve().parents[1]
PINS={}
def pin(index,group,file):
 raw=c.archive(index,group)[file];PINS['%d.%d.%d'%(index,group,file)]=hashlib.sha256(raw).hexdigest();return raw
sequences=[855,856,858,859,857,14001,2113,862,864,861,2109,2111,866,2106,2107,2108,860,1374,2105,2110,865,2112]
names=['Yes','No','Bow','Angry','Think','Wave','Shrug','Cheer','Beckon','Laugh','Jump For Joy','Yawn','Dance','Jig','Twirl','Headbang','Cry','Blow Kiss','Panic','Raspberry','Clap','Salute']
old=animations.v.Packed(ROOT.parent/'Valthyron-PS/data/cache')
rows=[];enum=c.cs.cache.enum(3874);assert len(enum)==230
pin(17,3874>>8,3874&255);pin(17,7716>>8,7716&255);pin(22,21284>>5,21284&31)
assert c.cs.cache.enum(7716)[9]==21284
assert c.cs.cache.params(21284)[3505]==((1477<<16)|409)
for slot,sid in sorted(enum.items()):
 raw=pin(22,sid>>5,sid&31);params=c.cs.cache.params(sid)
 row=dict(slot=slot,struct=sid,name=params[1419],supported=slot<22,params=params)
 if slot<22:
  assert row['name']==names[slot]
  seq=sequences[slot];a=old.archive(20,seq>>7)[seq&127];b=pin(20,seq>>7,seq&127)
  assert a==b,(slot,seq,'animation changed')
  row.update(sequence=seq,identical910Definition=True,durationCycles=animations.sequence(b)['durationCycles'])
 rows.append(row)
for face in (590,):
 for file in c.archive(3,face):pin(3,face,file)
pin(3,1477,409)
for idx,grp,fid in [(21,1702>>8,1702&255),(20,9720>>7,9720&127)]:
 assert old.archive(idx,grp)[fid]==pin(idx,grp,fid)
pin(47,40519,0)
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
scripts={}
for sid in (7990,4717,4718,349,79,4716,6253,6254,13020,13021,6461,13153,13154,13175):
 raw=pin(12,sid,0);ins,tail=c.cs.decode(raw,inv);scripts[str(sid)]=c.cs.lines(ins)
assert c.decode(c.archive(3,590)[11])['onLoad']==[7990,-2147483645,38666250]
(ROOT/'Valthyron952/resources/native950/emotes-950.properties').write_bytes(('# Current590 menu, enum3874, base22 authored sequences and Blow Kiss effect.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(PINS.items()))).encode())
report=dict(rows=rows,scripts=scripts,pins=PINS,mount='enum7716[9]=struct21284,param3505=>1477:409',buttons='script7990 installs4717 on590:11. enum3874 row index is the dynamic slot; ordinary IF_BUTTON op,item=-1. Bow is male op1/female op2. Curtsy is not implemented.',limitations='Only22 base rows admitted. Remaining208 seasonal/paid/skill unlocks stay unsupported. Exact sequence definitions prove inherited authored role, not visual rendering. Blow Kiss1702/sequence9720 identical; referenced model40519 changed, current bytes pinned.')
(ROOT/'protocol-analysis/emotes-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n')
print('PASS230 menu rows;22 byte-identical authored sequences; mount1477:409/grid590:11; %d pins'%len(PINS))

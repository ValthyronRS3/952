#!/usr/bin/env python3
"""Derive the current 100-entry music playlist and independent native jingle channel."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import dis950
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text(encoding='utf-8'))['opcodeMap947to950']
inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()};scripts={};decoded={}
for sid in (3078,3079,2871,2872,2878,2879,3681,1480,1460,1461,1462,7743,7744,7745,7634,7635,7645,7646,7647,7648,8808):
 ins,tail=c.cs.decode(pin(12,sid,0),inv);decoded[sid]=(ins,tail);scripts[sid]=c.cs.lines(ins)
ins,tail=decoded[3079];r=c.Reader(tail);r.pos=16;assert r.integer(1)==1
switches={r.integer(4,signed=True):r.integer(4,signed=True) for _ in range(r.integer(2))}
assert sorted(switches)==list(range(100)) and ins[1][2]==0x51a
slots=[]
def bit(vid):
 raw=pin(2,69,vid);assert len(raw)==8 and raw[0]==1 and raw[4]==2 and raw[-1]==0
 return dict(varbit=vid,varp=int.from_bytes(raw[1:4],'big'),low=raw[5],high=raw[6])
for slot,offset in sorted(switches.items()):
 op,arg=ins[2+offset][2:4];assert op==0x30 and arg&255==0 and ins[3+offset][2]==0x495
 row=bit(arg>>8);assert row['high']-row['low']==14 and row['low'] in (0,15);row['slot']=slot;slots.append(row)
controls={name:bit(vid) for name,vid in [('enabled',187),('shuffle',188),('playing',202),('loop',38905),('loopTrack',38906)]}
assert controls['enabled']==dict(varbit=187,varp=76,low=30,high=30)
assert controls['shuffle']==dict(varbit=188,varp=76,low=31,high=31)
assert controls['playing']==dict(varbit=202,varp=82,low=0,high=14)
assert controls['loop']==dict(varbit=38905,varp=33,low=0,high=0)
assert controls['loopTrack']==dict(varbit=38906,varp=33,low=1,high=15)
ui={}
for child,raw in c.archive(3,187).items():
 ui[child]=c.decode(pin(3,187,child));assert ui[child]['_consumed']==len(raw)
assert ui[14]['ops']==['Playlist on/off'] and ui[15]['ops']==['Clear Playlist']
sha=hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest();assert sha=='fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36'
im=dis950.Image(dis950.EXE_950);spans={hex(va):im.read(va,n).hex() for va,n in [(0x14000d704,32),(0x1400f04c4,32),(0x14010a410,0x76),(0x1403e9c10,0x250),(0x1403e8243,0x2f),(0x1403e9b60,0x9d)]}
report=dict(slots=slots,controls=controls,scripts=scripts,components=ui,pins=pins,jingle=dict(opcode=105,size=5,descriptor='0x140e96fc0',registration='0x14000d704',binding='0x1400f04c4',vtable='0x140b5d708',reader='0x14010a410',wire='archive bytes [id>>8,id,id>>24,id>>16]; u8(volume-128)',audio='3e9c10 stores separate2990 object/297c id, pauses2988 object; type10 completion3e8243 calls3e9b60 to resume the same object without a server roundtrip',binarySha256=sha,spans=spans))
resources=ROOT/'Valthyron952/resources/native950'
(resources/'music-playlist-950.properties').write_bytes(('# Current 100-entry playlist UI and packed varbits.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(resources/'music-playlist-950.tsv').write_bytes(('# slot\tvarbit\tvarp\tlow\thigh\r\n'+''.join('%d\t%d\t%d\t%d\t%d\r\n'%(x['slot'],x['varbit'],x['varp'],x['low'],x['high']) for x in slots)).encode())
(ROOT/'protocol-analysis/music-playlist-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PASS %d playlist slots; %d pins; jingle105 separate native audio object'% (len(slots),len(pins)))

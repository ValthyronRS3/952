#!/usr/bin/env python3
"""Derive native music grid, switch-based unlock bitmaps and supported track rows."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
scripts={};decoded={}
for sid in (828,832,837,2871,2872,2877,2878,3680,3681,3683,5258,7791,520,349,8410,13024,13025,13026,7749,3685,8808):
 ins,tail=c.cs.decode(pin(12,sid,0),inv);decoded[sid]=(ins,tail);scripts[str(sid)]=c.cs.lines(ins)
ins,tail=decoded[837];r=c.Reader(tail);r.pos=16;assert r.integer(1)==1
switches={r.integer(4,signed=True):r.integer(4,signed=True) for _ in range(r.integer(2))}
assert sorted(switches)==list(range(51));assert ins[2][2:4]==(0x585,0) and ins[1][3]==(0,32)
blocks=[]
for block in range(51):
 target=4+switches[block];op,arg=ins[target][2:4]
 if block==27:assert op==0x511 and arg==(0,1);varp=-1
 else:
  assert op==0x1ca and arg>>24==0 and arg&255==0
  assert [row[2] for row in ins[target+1:target+6]]==[0x35e,0x511,0x62,0x222,0x495]
  assert ins[target+2][3]==(0,31);varp=arg>>8
  pin(2,60,varp)
 blocks.append(varp)
for e in (1345,1347,1350,1351,7716):pin(17,e>>8,e&255)
assert c.cs.cache.enum(7716)[10]==21294
pin(22,21294>>5,21294&31);assert c.cs.cache.params(21294)[3505]==(1477<<16)|311
pin(3,1477,311)
components={}
for f,raw in c.archive(3,187).items():
 d=c.decode(pin(3,187,f));assert d['_consumed']==len(raw);components[str(f)]=d
names=c.cs.cache.enum(1345);archives=c.cs.cache.enum(1351);hidden=c.cs.cache.enum(1350)
rows=[]
for tid,name in sorted(names.items()):
 aid=archives.get(tid,2167)
 if tid<0 or tid>1624 or aid==2167 or hidden.get(tid,0)!=0 or not name.strip():continue
 assert tid//32<len(blocks)
 rows.append(dict(id=tid,name=name,archive=aid,varp=blocks[tid//32],bit=tid&31,slot=tid*2,alwaysUnlocked=tid//32==27))
assert next(x for x in rows if x['id']==31)['varp']==37
assert next(x for x in rows if x['id']==63)['varp']==38
resources=ROOT/'Valthyron952/resources/native950'
(resources/'music-ui-950.properties').write_bytes(('# Current music UI187, authored scripts, enum catalog and unlock varps.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(resources/'music-ui-950.tsv').write_bytes(('# id\tarchive\tunlockVarp\tbit\tname\r\n'+''.join('%d\t%d\t%d\t%d\t%s\r\n'%(x['id'],x['archive'],x['varp'],x['bit'],x['name']) for x in rows)).encode('utf-8'))
report=dict(mount='enum7716[10]=struct21294 param3505=>1477:311',dynamic='script828:187:4 child2*trackId text, +1 playlist;3681 assignsPlay op1',blocks=blocks,rows=rows,components=components,scripts=scripts,pins=pins,scope='Manual Play only. Search/filter are authored client-local controls. Playlists and loop unavailable. Block27 is always unlocked by script837. Both bitmap group and bit positions come from837 switch targets, not legacy CONFIG_IDS.')
(ROOT/'protocol-analysis/music-ui-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n')
print('PASS %d playable menu rows;51 bitmap groups;31=>37 bit31,63=>38 bit31; %d cache pins'%(len(rows),len(pins)))

#!/usr/bin/env python3
"""Paired-cache contract for native local chat filters versus legacy server controls."""
import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as u
ROOT=Path(__file__).resolve().parents[2];pins={}
def add(index,group,file):
 raw=u.cs.cache.archive(index,group)[file];pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest();return raw
for c in [62,208,218,223,228,233,238,243,248]:add(3,137,c)
for c in [218,223,228,233,238,243,248]:
 d=u.decode(add(3,137,c));assert d['parent']==208 and not d.get('onOp')
 assert d['optionMask']==(62 if c in [218,243] else 30)
assert u.decode(add(3,137,208))['hidden']
add(17,12874>>8,12874&255);assert u.cs.cache.enum(12874)[6]==37635
for st in [37635]:
 add(22,st>>5,st&31);p=u.cs.cache.params(st);assert p[6647]=='Clan Chat' and p[6653]==30 and p[6652]==8
for sid in [13534,13543,8494,15892,373,11599,8532,20502]:add(12,sid,0)
for bit in [18803,18811,3617]:add(2,69,bit)
assert add(2,69,18803).hex()=='010006ec02060600'
assert add(2,69,18811).hex()=='010006ec020e0e00'
j=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text());i={int(v['opcode950'],16):int(k,16) for k,v in j['opcodeMap947to950'].items()};w={int(k,16):v['width'] for k,v in j['opcodeWidths950'].items()}
def has(sid,op,arg):return any(v[2]==op and v[3]==arg for v in u.cs.decode(add(12,sid,0),i,w)[0])
assert has(13543,0x0511,(0,(137<<16)|62))
assert has(13534,0x0511,(0,8494)) and has(8494,0x0895,15892)
assert has(15892,0x0895,373) and has(373,0x0895,8532)
assert has(8532,0x00a2,18803<<8) and has(8532,0x00a2,18811<<8)
path=ROOT/'Valthyron952/resources/native950/ribbon-hud-950.properties'
old={}
for line in path.read_text().splitlines():
 if line and not line.startswith('#'):k,v=line.split('=',1);old[k]=v
if '--write' in sys.argv:
 old.update(pins);path.write_text('# Paired950 HUD assets\n'+''.join(f'{k}={v}\n' for k,v in sorted(old.items())),encoding='ascii')
else:
 for k,v in pins.items():assert old.get(k)==v,k
print('PASS native chat filter contracts:',len(pins))

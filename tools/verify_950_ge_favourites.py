#!/usr/bin/env python3
"""Derive native GE favourites actors, container, search and typed guide-price update."""
from pathlib import Path
import hashlib,json,struct
import ribbon_beasts_research as q
import dis950
ROOT=Path(__file__).resolve().parents[1]
assert q.c.params(36724)[3456]==707
assert q.c.archive(2,5)[890]==bytes.fromhex('02001200')
def ops(s):return [(o,a) for _,_,o,a,_ in q.ins(s)]
def has(s,part):
 rows=ops(s)
 assert any(rows[i:i+len(part)]==part for i in range(len(rows)-len(part)+1)),(s,part)
has(15011,[(0x35e,0),(0x895,15012)])
assert struct.unpack('>6H',q.v.decode(q.c.archive(12,15013)[0],q.inv,q.w)[1][4:16])==(12,0,7,8,0,6)
has(15012,[(0x511,(0,46333964)),(0x35e,7),(0x511,(0,1)),(0x730,0),(0x109,0)])
# The background and each remove/edit icon append exactly one actor under707:12.
has(10899,[(0x35e,7),(0x511,(0,1)),(0x1d,0),(0x592,7),(0x35e,7),(0x495,0)])
has(11606,[(0x35e,5),(0x511,(0,1)),(0x1d,0),(0x495,0)])
has(15012,[(0x511,(0,1)),(0x511,(2,'Buy favourite')),(0x83c,0)])
has(15012,[(0x511,(0,1)),(0x511,(2,'Remove favourite')),(0x83c,0)])
has(15012,[(0x511,(0,1)),(0x511,(2,'Edit favourite')),(0x83c,0)])
has(15012,[(0x511,(0,1)),(0x511,(2,'Add favourite')),(0x83c,0)])
has(15023,[(0x511,(0,6881424)),(0x511,(0,0)),(0x109,0)])
has(20905,[(0x25a,0),(0x511,(0,1)),(0x83e,0)])
has(1190,[(0x511,(0,890)),(0x615,0),(0x511,(0,6))])
im=dis950.Image(dis950.EXE_950)
assert im.read(0x1400f760d,18).hex()=='803c036c7564498bcfe80575000048894424'
assert im.read(0x1400feb2e,18).hex()=='488d420848894118488b4110488b0c02488b'
assert im.read(0x1400feb43,12).hex()=='48c1e008488bd148c1e10848'
pins=ROOT/'Valthyron952/resources/native950/ge-favourites-950.properties'
count=0
for line in pins.read_text().splitlines():
 if not line or line.startswith('#'):continue
 key,digest=line.split('=');i,g,f=map(int,key.split('.'))
 assert hashlib.sha256(q.c.archive(i,g)[f]).hexdigest()==digest,key
 count+=1
report=dict(verified='2026-09-23',face=707,container=890,capacity=18,freeCapacity=6,init='15011(890)',priceUpdate='15013(890,0,item0..item5,longprice0..longprice5), chunks of6',
 actors='707:12 dynamicchild3n Buy,3n+1 Remove,3n+2 Edit;3*size Add ifnotfull',star='105:144 dynamicchild0 operation1, statefromcontainer890',search='15018 opens native text input707:15;20905 native market-only search; selected item arrives as GrandExchangeItemAction',
 serverPolicy='All local accounts currently members. Prefix edits require current published favourites; add/edit captures list snapshot and revalidates before durable update. No monetary order is created by favouriting.',pins=count,pinsSha256=hashlib.sha256(pins.read_bytes()).hexdigest())
(ROOT/'protocol-analysis/ge-favourites-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
print('PASS native Favourites707 actors/container890/price long signature/search/star and%d cache pins'%count)

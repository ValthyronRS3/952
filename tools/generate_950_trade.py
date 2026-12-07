#!/usr/bin/env python3
"""Pin the current trade UI and native player-option reader; no cache writes."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import dis950
ROOT=Path(__file__).resolve().parents[1]
pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
ui={}
for face in (334,335,336):
 rows=c.archive(3,face);ui[face]={}
 for child in rows:
  d=c.decode(pin(3,face,child));assert d['_consumed']==d['_len'];ui[face][child]=d
assert ui[335][48]['ops']==['Select'] and ui[335][50]['ops']==['Select']
assert ui[334][44]['ops']==['Accept'] and ui[334][49]['ops']==['Decline']
assert ui[335][16]['onLoad'][0]==937 and ui[334][11]['onLoad'][0]==142
assert ui[335][2]['varcstrTransmit']==[2519]
assert c.cs.cache.enum(7716)[1007]==21304 and c.cs.cache.enum(7716)[1008]==21300
assert c.cs.cache.params(21304)[3505]==1477<<16|735
assert c.cs.cache.params(21300)[3505]==1477<<16|740
for sid in (21304,21300):pin(22,sid>>5,sid&31)
pin(17,7716>>8,7716&255)
for comp in (732,735,737,740):pin(3,1477,comp)
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text(encoding='utf-8'))['opcodeMap947to950']
inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
scripts={}
for sid in (150,151,153,154,695,159,160,161,1571,937,938,13968,142,17402,17403,11145,8389,1364):
 raw=pin(12,sid,0);end=len(raw)-int.from_bytes(raw[-2:],'big')-18
 args=[int.from_bytes(raw[end+n:end+n+2],'big') for n in (10,12,14)]
 scripts[sid]={'args':args}
 try:
  ins,tail=c.cs.decode(raw,inv);scripts[sid]['instructions']=c.cs.lines(ins)
 except ValueError as e:scripts[sid]['opaque']=str(e)
assert scripts[150]['args']==[7,9,0] and scripts[695]['args']==[6,9,0]
items=[(995,'Coins'),(1511,'Logs'),(1521,'Oak logs'),(1519,'Willow logs'),(317,'Raw shrimps'),(315,'Shrimps'),(436,'Copper ore'),(438,'Tin ore'),(440,'Iron ore'),(453,'Coal'),(2349,'Bronze bar'),(2351,'Iron bar'),(2353,'Steel bar'),(946,'Knife'),(2347,'Hammer')]
for id,name in items:
 raw=pin(19,id>>8,id&255);assert (name+'\0').encode() in raw
 if id!=995:pin(19,(id+1)>>8,(id+1)&255)
# Raw PE sections independently anchor opcode99's reader and registration.
assert hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()=="fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36"
im=dis950.Image(dis950.EXE_950)
spans=[(0x14000d5e0,32),(0x140143620,16),(0x14010f730,0x342),(0x140b60a08,5)]
native={hex(va):im.read(va,n).hex() for va,n in spans}
assert native['0x140b60a08']=='6e756c6c00'
report={'items':[{'id':id,'name':name,'source':'https://runescape.wiki/w/'+name.replace(' ','_')} for id,name in items], 'ui':ui,'scripts':scripts,'pins':pins,'mechanicsSource':'https://runescape.wiki/w/Trading','additionalEligibilitySources':['https://runescape.wiki/w/Calculator:Disassembly_by_category/logs','https://runescape.wiki/w/Module:GEIDs/data.json'],
'playerOption':{'opcode':99,'size':-1,'descriptor':'0x140e96de0','registration':'0x14000d5e0','reader':'0x14010f730','wire':'u8(128-top),CP1252-NUL,u8(-slot),u8(cursor>>8),u8(cursor+128)','slots':[1,8],'hiddenLabel':'null','cursorAbsent':65535,'example':'63 0f 80 54 72 61 64 65 20 77 69 74 68 00 fc ff 7f','binarySha256':hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest(),'spans':native},
'limits':'Ordinary listed items and their verified reciprocal certificates only. No lending, pouch coins, value estimates, special-transfer or metadata-bearing items. Script142 is pinned and executed by its authored onLoad; its new long local operations are not promoted into the common decoder. Real-client rendering remains to be checked.'}
(ROOT/'Valthyron952/resources/native950/trade-950.properties').write_bytes(('# Current trade UI and bounded ordinary-item identities.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(ROOT/'Valthyron952/resources/native950/trade-items-950.tsv').write_bytes(('# id\tname\r\n'+''.join(str(id)+'\t'+name+'\r\n' for id,name in items)).encode())
(ROOT/'protocol-analysis/trade-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PASS current trade: %d cache pins; %d ordinary bases; exact player-option99 native reader'%(len(pins),len(items)))

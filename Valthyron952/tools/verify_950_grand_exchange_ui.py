#!/usr/bin/env python3
"""Pin paired950 GE native components, long-offer packet and selected-item sender."""
import sys,json,hashlib,struct
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as u
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/"tools"));import cache950 as cachetypes
ROOT=Path(__file__).resolve().parents[2]
j=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())
inv={int(v['opcode950'],16):int(k,16) for k,v in j['opcodeMap947to950'].items()}
widths={int(k,16):v['width'] for k,v in j['opcodeWidths950'].items()}
pins={}
def add(index,group,file):
 raw=u.cs.cache.archive(index,group)[file];pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest();return raw
def script(id):return u.cs.decode(add(12,id,0),inv,widths)[0]
def has(id,op,arg):return any(x[2]==op and x[3]==arg for x in script(id))
for face in [105,107,109,651,1638,1666]:
 for child in u.cs.cache.archive(3,face):add(3,face,child)
assert u.decode(add(3,105,3))['onLoad']==[585]
for slot in range(8):
 assert u.decode(add(3,105,16+14*slot))['onOp']==[15027,slot]
 assert u.decode(add(3,105,19+14*slot))['onOp']==[15035,slot]
 assert u.decode(add(3,105,12+14*slot))['onOp']==[20889,-2147483644,slot]
 abort=u.decode(add(3,105,25+14*slot))
 assert abort['ops']==['Abort Offer'] and abort['optionMask']==2 and abort['parent']==24+14*slot
assert u.decode(add(3,105,212))['ops']==['Confirm']
assert u.decode(add(3,105,213))['ops']==['Confirm']
assert u.decode(add(3,105,189))['ops']==['Select','Customise']
assert u.decode(add(3,105,193))['ops']==['Select','Customise']
assert u.decode(add(3,105,225))['unknown22']==[20894,'event_text',-2147483647]
assert u.decode(add(3,651,0))['text']=='To Backpack'
assert u.decode(add(3,651,1))['text']=='To Bank'
assert u.decode(add(3,1638,0))['onVarpTransmit']==[11602,(1638<<16)|10,(1638<<16)|11]
for id in [585,586,588,589,591,593,594,596,597,598,599,600,601,602,603,604,605,606,607,608,609,610,621,622,628,651,652,654,660,661,8297,8299,9261,9262,9263,9264,9265,9267,9269,9270,11047,11602,11603,11700,11701,11703,15020,15021,15027,15028,15029,15030,15031,15033,15034,15035,15036,15037,15038,15042,15045,15046,15047,15048,15049,15052,15060,15061,17378,17386,17388,17389,17402,20874,20880,20881,20882,20883,20884,20885,20886,20887,20888,20889,20890,20891,20892,20893,20894,20895,20898,20899,20900,20901,20904,20905]:script(id)
assert has(11703,0x05b9,0) and has(15061,0x05b9,0)
assert has(20890,0x085b,0) and has(20890,0x0720,0)
assert has(17402,0x0511,(1,1000000000)) and has(17378,0x0511,(0,54830))
assert has(8297,0x0030,16219<<8) and has(8299,0x0030,16220<<8)
for id in [662,676,865,2754,4113,4114,7208,20876,20877,20878,20879,15050,15051,15056,16795,20458,11145,8389,1364]:script(id)
assert has(20878,0x01ca,13484<<8) and has(20879,0x0511,(0,50))
assert has(676,0x0511,(2,"Buy set"))
assert has(7208,0x080c,0) and has(7208,0x05ec,0)
assert has(15034,0x0195,(2<<24)|(2236<<8))
assert cachetypes.enum(1079)==dict(enumerate([523,524,525,526,527,528,783,784]))
assert cachetypes.enum(1080)==dict(enumerate([(109<<16)|x for x in [14,12,10,7,4,1,62,67]]))
assert cachetypes.enum(7716)[1007]==21304
assert cachetypes.params(21304)[3505]==(1477<<16)|735
for child in [732,733,735,736]:add(3,1477,child)
for npc in [24853,24854,19911,19912,19913,19914,19915,24539,24540,24541,24542,1419,2240,2241,2593]:add(18,npc>>7,npc&127)
for enum in [1073,1076,1079,1080,1082,7699,7706,7716]:add(17,enum>>8,enum&255)
for sid in [21172,21173,30822,21304]:add(22,sid>>5,sid&31)
for var in [135,136,137,138,139,140,9457,9458,9464,9465,13483,13484]:add(2,60,var)
for bit in [19000,16219,16220,32445]:add(2,69,bit)
# Current offer version activates native net-proceeds text and sale-tariff tooltip.
for id in [12802,17080,17081]:script(id)
assert has(593,0x0895,12802) and has(594,0x0895,12802)
assert has(12802,0x0895,17081)
assert has(12802,0x0511,(1,100)) and has(12802,0x0511,(1,2))
assert has(594,0x0511,(2,'% applies to any items sold for 50 coins or more and is automatically applied.'))
add(2,60,10749);add(2,11,8740)
for slot in range(8):
 bit=52396+slot
 assert has(17081,0x0030,bit<<8) and has(17080,0x00a2,bit<<8)
 assert add(2,69,bit)==bytes([1,0,0x29,0xfd,2,slot*4,slot*4+3,0])
# Price histories are long varps; retrieve every native row, including20extra slots vs910.
a=script(11603);history=[]
for n,x in enumerate(a):
 if x[2]==0x01ca and n+3<len(a) and a[n+1][2]==0x0030 and a[n+2][2]==0x01ca and a[n+3][2]==0x01ca:
  row=[a[n+k][3]>>8 for k in range(4)];history.append(row)
  for k,v in enumerate(row):add(2,69 if k==1 else 60,v)
assert len(history)==40
props='# GE950 verified native UI bindings.\n'+''.join(f'{k}={v}\n' for k,v in sorted(pins.items()))
path=ROOT/'Valthyron952/resources/native950/grand-exchange-ui-950.properties'
rows='# row itemVarp buySellVarbit quantityVarp totalPriceLongVarp\n'+''.join(str(n)+'\t'+'\t'.join(map(str,row))+'\n' for n,row in enumerate(history))
hpath=ROOT/'Valthyron952/resources/native950/grand-exchange-history-950.tsv'
if '--write' in sys.argv:path.write_text(props,encoding='ascii');hpath.write_text(rows,encoding='ascii')
else:assert path.read_text()==props and hpath.read_text()==rows
import pefile,capstone
exe=ROOT/'OpenNXT/data/clients/950/win64/original/rs2client.exe'
assert hashlib.sha256(exe.read_bytes()).hexdigest()=='fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36'
p=pefile.PE(str(exe));base=p.OPTIONAL_HEADER.ImageBase;md=capstone.Cs(capstone.CS_ARCH_X86,capstone.CS_MODE_64)
native=json.loads((ROOT/'protocol-analysis/950-native.json').read_text())
assert next(x for x in native['tables']['server']['packets'] if x['opcode']==84)['size']==36
assert next(x for x in native['handlers'] if x['opcode']==84)['parserTarget']=='0x140105b60'
assert next(x for x in native['tables']['client']['packets'] if x['opcode']==32)['size']==2
assert next(x for x in native['tables']['client']['packets'] if x['opcode']==114)['descriptorVA']=='0x140e94a00'
assert next(x for x in native['tables']['client']['packets'] if x['opcode']==114)['size']==4
assert next(x for x in native['tables']['client']['packets'] if x['opcode']==120)['descriptorVA']=='0x140e94a60'
blocks={}
for name,lo,hi in [('offer84',0x140105b60,0x140105c49),('offerVersions',0x1401536b0,0x140153919),('longBEReader',0x1400feb20,0x1400feb90),('select32',0x140205ba0,0x140205da2),('geGetter',0x14017dd20,0x14017ddcf),('varpLong165',0x1401422b0,0x1401423ac),('inlineCount114',0x140205220,0x14020545c),('longCount120',0x140205460,0x140205737),('longMin',0x1401fff90,0x1401fffd4),('longMax',0x1401fffe0,0x140200024),('longScale',0x140200030,0x140200091)]:
 raw=p.get_data(lo-base,hi-lo);blocks[name]={'start':hex(lo),'end':hex(hi),'sha256':hashlib.sha256(raw).hexdigest(),'instructions':[f'{x.address:x} {x.mnemonic} {x.op_str}' for x in md.disasm(raw,lo)]}
report={'clientSHA256':hashlib.sha256(exe.read_bytes()).hexdigest(),'offerPacket':{'opcode':84,'size':36,'layout':['book:u8','slot:u8','versionMarker:u8=7','version:u8=3','state:u8','item:u24BE','unitPrice:i64BE','quantity:i32BE','filled:i32BE','gross:i64BE','extraBytes:i32BE=0']},'selection':{'opcode':32,'size':2,'layout':'item:u16BE','cacheRoute':'105 search ->11703 ->normalized05b9/9500493 ->140205ba0'},'inlineCount':{'opcode':114,'size':4,'layout':'signed i32BE','cacheRoute':'15033/15034 ->VARC2236=7 ->7208/080c ->140205220'},'longPriceInput':{'opcode':120,'size':8,'layout':'signed i64BE','cacheRoute':'server changes only active price VARC2236=11 ->7208/05ec ->140205460'},'blocks':blocks}
rpath=ROOT/'protocol-analysis/grand-exchange-950-wire.json'
if '--write' in sys.argv:rpath.write_text(json.dumps(report,indent=2)+'\n',encoding='ascii')
else:assert json.loads(rpath.read_text())==report
print('PASS GE950:',len(pins),'cache bindings,40history rows; offer84/36 v3, select32/2, inline114/4 and long120/8 native proof')

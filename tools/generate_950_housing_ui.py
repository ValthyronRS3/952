"""Independent current POH UI and placement-wire audit; no cache/client writes."""
import sys,json,hashlib,argparse
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import dis950
ROOT=Path(__file__).resolve().parents[1]
def derive():
 pins={};ui={};scripts={}
 def pin(i,g,f):
  raw=c.archive(i,g)[f];pins[f"{i}.{g}.{f}"]=hashlib.sha256(raw).hexdigest();return raw
 m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
 for face in [1511,1512,1514,1516,1518,1665]:
  ui[str(face)]={str(child):c.decode(pin(3,face,child)) for child in c.archive(3,face)}
 for sid in range(20713,20839):
  raw=pin(12,sid,0);ins,tail=c.cs.decode(raw,inv,c.cs.WIDTHS950_CLIENT);scripts[str(sid)]={'instructions':c.cs.lines(ins),'footer':tail.hex()}
 for sid in [11638,11651,12957,14328,13773,13406,16260,7852,8420,20787,8186,8182,14087,14088,7105,7108,10085,10087,9236,16257,16258,8862,8863,8310,3379,1486,1487,8866,110,1548,1022,1035,2526,2923,2929,2957,2991,2992,5590,20385,20386,2510,2513,5591,18935,18941,5181,2830,7909]:pin(12,sid,0)
 for row in range(61194,61241):pin(2,69,row)
 for row in [61434,61873,61875,61876,42101,42102,61095,61096,61097,1552]:
  if row in c.archive(2,69):pin(2,69,row)
 pin(2,5,1004)
 for row in [1296,1311]:pin(2,41,row)
 for row in [14568,14569,14572]:pin(17,row>>8,row&255)
 for row in [53239,41743,53236,53237,53238]:pin(22,row>>5,row&31)
 for sid in [21299,21280,21304,21218,53299]:
  try:pin(22,sid>>5,sid&31)
  except KeyError:pass
 for child in [288,289,290,291,292,638,639,640,641,724,725,726,727,732,735]:pin(3,1477,child)
 assert ui['1665']['0']['onLoad']==[20719]
 assert ui['1512']['4']['invTransmit']==[1004]
 assert ui['1518']['30']['ops']==['Deposit All Furniture']
 assert ui['1516']['23']['ops']==['Construct']
 assert scripts['20805']['footer'].startswith('0000004e000c0000000000090000000002000300000028000000010000002d000000010000001e00000001')
 assert '0030 getvarbit    15670016' in scripts['20744']['instructions'] and '00a2 setvarbit    15673856' in scripts['20744']['instructions']
 assert ui['1512']['5']['onVarpTransmit']==[20744] and ui['1512']['5']['varpTransmit']==[12904]
 assert c.archive(2,5)[1004]==bytes.fromhex('0202ee00')
 im=dis950.Image(dis950.EXE_950)
 assert hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()=='fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36'
 # Registration roots independently fix all four packet IDs/sizes.
 j=json.loads((ROOT/'protocol-analysis/950-native.json').read_text())
 for opcode,parser in [(131,'0x140142ee0'),(135,'0x140110290'),(216,'0x140110030')]:
  assert next(v for v in j['handlers'] if v['opcode']==opcode)['parserTarget']==parser
 assert {v['opcode']:v['size'] for v in j['tables']['server']['packets']}[216]==14
 assert {v['opcode']:v['size'] for v in j['tables']['client']['packets']}[128]==5
 assert {v['opcode']:v['size'] for v in j['tables']['client']['packets']}[124]==11
 assert im.read(0x1401a9eb7,7)==bytes.fromhex('488d05e2abce00')
 assert im.read(0x1401a91ea,9)==bytes.fromhex('440fb670034180e601')
 assert 0x140e942e0+128*16==0x140e94ae0
 assert im.read(0x1401c3dd1,7)==bytes.fromhex('488d05080dcd00')
 native={hex(va):im.read(va,n).hex() for va,n in [(0x1401c3bC0,0x475),(0x140110030,0x25d),(0x140110290,0x1c2),(0x140142ee0,0x67),(0x140e94ae0,16),(0x1401a9e80,0x166),(0x1401a91c0,0x21b)]}
 facts={'faces':{'controls':1665,'catalog':1512,'construction':1516,'storage':1518,'homesteads':1511},'container':1004,'capacity':750,'catalogRows':'1512:16 slot = DB370.col0 furniture key, or DB369.col0 room kind when category62','storageRows':'1518:12 slot = DB370.col0','constructionRows':'1516:25 slot = DB370.col0','selectedFurniture':61213,'selectedRoom':61215,'category':61211,'subcategory':61212,'owner':61203,'nativeTutorial':61434,'placement':{'opcode':128,'size':5,'wire':'rotation+128,packedCoord bytes16/24/0/8','sender':'0x1401c3bc0'},'preview':{'216':'LE32 callback, enabled-128, LE32 minimum, negated rotation, BE32 maximum','135':'offsetX+127,offsetY+127+128,id bytes8/0/24/16,128-(shape*4+rotation)','131':'empty clears locs'},'tutorialCategory':{'blockedNativeStages':[30,40,45],'serverVarp':12904,'serverCategoryVarbit':61211,'clientCategoryVarbit':61226,'redrawScript':20744,'roomCategory':62,'allFurniture':63,'roomLessonInternalStages':[9,10]},'arrivalSetting':{'face':365,'component':19,'slot':12545,'enum':14572,'varbit':1552,'values':{'0':'House','1':'Portal'},'eventMask':16777216,'opcode':124,'size':11,'wire':'value bytes8/0/24/16,slot BE16,hash LE32,128-selected','sender':'0x1401a9e80','listRouter':'0x1401a91c0','ackScript':5181,'ackArgs':['componentHash','dynamicSlot',41743,0,'committedValue'],'ackReason':'2929 same-batch rebuild reads stale varbit;5181/7909 selects explicit committed value with notify=false'},'limits':'Native scripts and new mouse-placement protocol are supported; service remains authoritative over ownership, shape collision, resources, caps, floor support and saved custody.'}
 return pins,{'facts':facts,'ui':ui,'scripts':scripts,'native':native,'pins':pins}
if __name__=='__main__':
 a=argparse.ArgumentParser();a.add_argument('--write',action='store_true');args=a.parse_args();pins,report=derive();asset='# Current native POH UI/placement bindings. Generated by tools/generate_950_housing_ui.py\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items()));ap=ROOT/'Valthyron952/resources/native950/housing-ui-950.properties';rp=ROOT/'protocol-analysis/housing-ui-950-evidence.json'
 if args.write:ap.write_text(asset);rp.write_text(json.dumps(report,indent=2)+'\n')
 else:assert ap.read_text()==asset and json.loads(rp.read_text())==report
 print('PASS modern housing UI/native placement:',len(pins),'cache pins')

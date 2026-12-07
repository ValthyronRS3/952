"""Read-only native950 target HUD proof. --write updates only derived evidence/pins."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import cache950 as cache
import verify_950_components as component
import verify_950_lodestones as decoder
import verify_950_ui_scripts as cs
sys.path.insert(0,str(ROOT/'temp/bosses/reverse-libs'))
import dis950
native=dis950.Image(dis950.EXE_950)
native_hash=hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()
assert native_hash=='fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36'
registration=json.loads((ROOT/'protocol-analysis/950-native.json').read_text())
assert registration['sha256']==native_hash
assert registration['tables']['server']['packets'][42]['size']==25
assert next(x for x in registration['handlers'] if x['opcode']==42)['parserTarget']=='0x1400fbb50'
assert native.read(0x140b60410,3)==b'\x01\x01\x02'
native_proof={}
for name,va,size in (('active_npc_reader',0x1400fbb50,0x1d2),('active_npc_context',0x1400b7750,0x82),
 ('npc_info_same_table',0x140104fa0,0x150),('metric_reader',0x140120e82,0x1d3),
 ('metric_script_sink',0x140204390,0x165),('event_script_lookup',0x14003abe0,0x1c1)):
 raw=native.read(va,size)
 native_proof[name]={'va':hex(va),'size':size,'sha256':hashlib.sha256(raw).hexdigest(),
  'bytes':raw.hex(),'disassembly':[dis950.fmt(x) for x in native.dis(va,size)]}
pins={}
def pin(index,group,file=0):
 raw=cache.archive(index,group)[file]
 pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest()
 return raw
def struct(id):
 pin(22,id>>5,id&31)
 return cache.params(id)
slot=struct(28052)
assert cache.enum(7716)[2008]==28052
pin(17,7716>>8,7716&255)
assert slot[3493]=='Combat Target' and slot[3503]==1477<<16|593 and slot[3505]==1477<<16|595
wrapper=component.decode(pin(3,1477,593));attach=component.decode(pin(3,1477,595))
assert wrapper['onLoad']==[8409,2008] and attach['parent']==593
# Over-head mode (varbit22332=0) host: the root layer the real 919 login used for 1488 (919 1477:760 under root23,
# aligned structurally to 950 1477:811 under root28) - fill-parent, visible, childless, owned by no layout slot.
overlay=component.decode(pin(3,1477,811))
assert overlay['type']==0 and overlay['parent']==28 and overlay['xMode']==1 and overlay['yMode']==1 and not overlay['hidden']
assert all(v>>16!=1477 or v&0xffff!=811 for k in cache.enum(7716).values() for v in cache.params(k).values() if isinstance(v,int))
faces={face:{id:component.decode(pin(3,face,id)) for id in cache.archive(3,face)} for face in (1488,1490)}
assert len(faces[1488])==5 and len(faces[1490])==76
assert faces[1490][14]['onVarpTransmit']==[85] and faces[1490][14]['varpTransmit']==[895]
scripts={}
for id in (5,7,38,82,85,90,91,693,3536,7962,10218,12010,12011,14243,14177,14191,8411,8409,7454,7455):
 scripts[id]=cs.decode(pin(12,id),decoder.INVERSE,cs.WIDTHS950_CLIENT)
ops=lambda id:[(r[2],r[3]) for r in scripts[id][0]]
assert ops(85)==[(0x895,90),(0x495,0)]
assert (0x895,7962) in ops(90)
assert (0x1ca,623<<8) in ops(7) and (0x1ca,616<<8) in ops(7)
assert (0x511,(0,3)) in ops(10218) and (0x73e,0) in ops(10218)
assert ops(10218).count((0x585,0))>=2
assert scripts[82][1][10:14]==bytes.fromhex('00050001')
assert (0x511,(0,(1490<<16)|21)) in ops(82) and (0x511,(0,(1490<<16)|17)) in ops(82)
assert native.read(0x140c713e0,4)==bytes.fromhex('18000000')
from inspect_native947_interface_slots import Reader,decode_container
reference_bytes=(cache.FLAT/'255'/'12.dat').read_bytes()
reference=Reader(decode_container(reference_bytes).payload_bytes)
fmt=reference.integer(1);revision=reference.integer();flags=reference.integer(1);count=reference.smart(fmt)
ids=[];total=0
for _ in range(count):total+=reference.smart(fmt);ids.append(total)
assert flags&1
names={id:reference.integer() for id in ids}
assert names[10218]==(1490<<10)|24
pin(17,6745>>8,6745&255)
weakness_sprites=cache.enum(6745)
assert weakness_sprites[0]==9286 and weakness_sprites[37]==30934
for id in set(weakness_sprites.values()):pin(8,id)
assert pin(2,60,616)==bytes.fromhex('03226e000000') # ScriptVarType34 PLAYER_UID default-1.
assert pin(2,60,623)==bytes.fromhex('03266e000000') # ScriptVarType38 NPC_UID default-1.
for id in (895,896,9418,3680,10266,11303,6957,5791):pin(2,60,id)
bindings=[]
for bit,base,shift,ability in ((1936,896,26,14739),(1937,896,27,14745),(1938,896,28,14749),
 (1939,896,29,14784),(1940,896,30,14787),(1941,896,31,14792),(49448,9418,7,44912),
 (53245,11303,5,48338),(53246,11303,6,48344),(53247,11303,7,48345),(51063,10266,11,3694),(44123,6957,28,6860),(28639,5791,1,31982),(58068,11303,20,51672)):
 raw=pin(2,69,bit)
 assert raw==b'\x01\x00'+base.to_bytes(2,'big')+bytes((2,shift,shift,0))
 operations=ops(7962);at=operations.index((0x30,bit<<8))
 assert (0x511,(0,ability)) in operations[at:at+5]
 data=struct(ability)
 for key in (2802,):
  if key in data and data[key]>=0:pin(8,data[key])
 bindings.append({'varbit':bit,'base':base,'bit':shift,'struct':ability,'case':cs.lines(scripts[7962][0][at:at+8])})
assert pin(2,69,51064)==bytes.fromhex('0100281a020c1300')
assert (0x895,7454) in ops(7962) and (0x895,7455) in ops(7454)
assert (0x511,(0,5524)) in ops(7455) and (0x511,(0,65)) in ops(7455)
for id in (30215,30217,30219,30221):assert (0x511,(0,id)) in ops(7455)
tables=decoder.switches(scripts[7962][1]);switches={row[3]:i for i,row in enumerate(scripts[7962][0]) if row[2]==0x51a}
count_at=switches[3]+1+tables[3][3694]
count_body=scripts[7962][0][count_at:count_at+4]
assert count_body[0][2:4]==(0x30,51064<<8)
bindings.append({'varbit':51064,'base':10266,'low':12,'high':19,'struct':3694,'role':'Parasite visible count','case':cs.lines(count_body)})
assert pin(2,69,28640)==bytes.fromhex('0100169f02020600')
count_at=switches[3]+1+tables[3][31982]
count_body=scripts[7962][0][count_at:count_at+4]
assert count_body[0][2:4]==(0x30,28640<<8)
bindings.append({'varbit':28640,'base':5791,'low':2,'high':6,'struct':31982,'role':'Storm Shards target count','case':cs.lines(count_body)})
for id in (27168,27170,38842):pin(2,69,id)
sprites=set()
for entries in faces.values():
 for face in entries.values():
  if face.get('graphic',-1)>=0:sprites.add(face['graphic'])
for id in sorted(sprites):pin(8,id)
evidence={'revision':950,'native_client_sha256':native_hash,'native_proof':native_proof,
 'root_slot':slot,'components':faces,'bindings':bindings,
 'selection':{'player_varp':616,'npc_varp':623,'unset':-1},
 'header':{'script':82,'arguments':['name','combat level','weakness sprite','unused nonnegative0','unused nonnegative0','unused0'],
  'weakness_enum':6745,'weakness_sprites':weakness_sprites},
 'active_event':{'trigger':24,'interface':1490,'key':names[10218],'script':10218,
  'script_reference_container_sha256':hashlib.sha256(reference_bytes).hexdigest()},
 'refresh':{'varp':895,'interface_listener':'1490:14','scripts':[85,90,7962]},
 'health':{'npc_mask_bit':19,'index':3,'current':'intLE','maximum':'medium high,low,middle',
   'index_encoding':'byteAdd128','count_encoding':'plain byte','sink_offsets':['0x1140','0x115c'],
   'reader_script':10218,'reader_native_opcode':'0x4d8','legacy_number_mode':'divides BOTH values by10'},
 'active_npc_packet':{'opcode':42,'size':25,'descriptor':'0x140e95c10','parser':'0x1400fbb50',
  'context_vtable':'0x140b5e720','context_resolver':'0x1400b7750',
  'npc_table':'global+0x19930, same table as NPC_INFO80 parser0x140104fa0',
  'body':{'0..3':'unused','4..5':'NPC index ushortBEAdd128','6..7':'interface ushortLE','8..11':'unused',
          '12..15':'parent hash byte order16,24,0,8','16..23':'unused','24':'negated type'}},
 'qualification':'Cache950 Smoke Cloud hover text still mentions an old 12% critical cap increase; server mechanics use the current sourced 15% Magic/6% other critical damage bonus. No custom tooltip invented.',
 'script_proof':{id:{'instructions':cs.lines(ins),'switches':decoder.switches(tail)} for id,(ins,tail) in scripts.items()},
 'pin_count':len(pins)}
path=ROOT/'Valthyron952/resources/native950/target-hud-950.properties'
if '--write' in sys.argv:
 (ROOT/'protocol-analysis/combat-authenticity-2026-09-30-target-hud-evidence.json').write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf8')
 path.write_text('# Independently derived native950 target HUD: target_hud_evidence.py\ncount='+str(len(pins))+'\n'+'\n'.join(f'{k}={v}' for k,v in sorted(pins.items()))+'\n',encoding='utf8')
elif '--probe' not in sys.argv:
 existing=dict(line.split('=',1) for line in path.read_text(encoding='utf8').splitlines() if line and not line.startswith('#'))
 assert int(existing.pop('count'))==len(pins) and existing==pins
print('PASS target HUD: exact active NPC context, metrics, typed selection and13 statuses plus Parasite/Storm Shards counts;',len(pins),'cache pins')

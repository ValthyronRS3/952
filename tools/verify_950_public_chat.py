#!/usr/bin/env python3
"""Read-only executable/cache oracle for950 public chat; --write refreshes reviewed evidence only."""
import argparse,hashlib,json,struct,sys
from pathlib import Path
sys.dont_write_bytecode=True
import dis950,reg950,cache950
import verify_950_social as social
import verify_950_components as components
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'protocol-analysis/public-chat-950-evidence.json'
PINS=ROOT/'Valthyron952/resources/native950/public-chat-950.properties'
SPANS=[('public_sender',0x14009b360,0xa4),('public_parser_header',0x1400f135c,0xee),
       ('ordinary_huffman',0x1400f158f,0x2e),('ignore_lookup',0x1400f16c3,0x7a),
       ('overhead_style',0x1400f1862,0x1f),('normal_chat_type',0x1400f1881,0x31),
       ('normal_chatbox_sink',0x1400f1d4e,0x58),('escape_before_render',0x140100920,0x161),('chat_channel_sender',0x14009ae4e,0x56),('clan_channel_sender',0x14009b060,0x51),('tutorial_less_than',0x1400a80d0,0x52)]
def derive():
 assert hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()==social.SHA
 im=dis950.Image(dis950.EXE_950)
 client,cc=reg950.stubs(im,reg950.CLIENT_TAIL);server,sc=reg950.stubs(im,reg950.SERVER_TAIL)
 assert not cc and not sc
 input_size,input_descriptor,input_registration=client[87]
 channel_size,channel_descriptor,channel_registration=client[99]
 assert channel_size==2
 assert social.rip_target(im,0x14009ae55)[1]==channel_descriptor
 assert social.rip_target(im,0x14009b067)[1]==channel_descriptor
 social.assert_instruction(im,0x14009ae87,'mov','byte ptr [rcx + rax], dil')
 social.assert_instruction(im,0x14009ae9c,'mov','byte ptr [rcx + rax], 0')
 social.assert_instruction(im,0x14009b099,'mov','byte ptr [rcx + rax], 2')
 social.assert_instruction(im,0x14009b0a9,'mov','byte ptr [rcx + rax], dil')
 social.assert_instruction(im,0x14003c3ca,'mov','r8w, 0x379')
 assert social.rip_target(im,0x14003c3cf)[1]==0x1400a80d0
 social.assert_instruction(im,0x1400a80ea,'cmp','dword ptr [rcx + 0x100], eax')
 social.assert_instruction(im,0x1400a80f0,'jge','0x1400a811a')
 size,descriptor,registration=server[89]
 assert input_size==-1 and input_descriptor==0x140e94850
 assert size==-1 and descriptor==0x140e96ac0
 assert social.rip_target(im,0x14009b360)[1]==input_descriptor
 assert social.rip_target(im,0x1400f0e66)[1]==descriptor+16
 assert social.rip_target(im,0x1400f0e4a)[1]==0x140b5d4c8
 assert struct.unpack('<Q',im.read(0x140b5d4d8,8))[0]==0x140109b70
 social.assert_instruction(im,0x140109b74,'jmp','0x1400f1320')
 for va,mnemonic,operand in [
  (0x1400f136c,'movzx','edx, word ptr [r8 + rax]'),(0x1400f137e,'rol','dx, 8'),
  (0x1400f1394,'mov','r10, qword ptr [rcx + rdx*8]'),
  (0x1400f13d2,'movzx','ecx, word ptr [r8 + r9]'),(0x1400f13e6,'rol','cx, 8'),
  (0x1400f13f9,'movzx','ecx, byte ptr [r8 + rdx]'),(0x1400f1405,'shr','r12d, 0xf'),
  (0x1400f15a8,'call','0x1403edc60'),(0x1400f1870,'movzx','r9d, r8b'),
  (0x1400f1874,'shr','r8d, 8'),(0x1400f187b,'call','qword ptr [rax + 0x150]'),
  (0x1400f18a5,'mov','edi, 2'),(0x1400f1d96,'call','0x14014c130'),(0x1400f1da1,'call','0x14014c530')]:
  social.assert_instruction(im,va,mnemonic,operand)
 for call in [0x1400f15fc,0x1400f26d1,0x1400f2b43]:social.assert_instruction(im,call,'call','0x140100920')
 assert im.read(0x140c6dfc0,4)==b'<\0\0\0' and im.read(0x140b5ea88,5)==b'<lt>\0' and im.read(0x140b5ea90,5)==b'<gt>\0'
 social.assert_instruction(im,0x140100a2f,'cmp','eax, 0x3e')
 raw=components.archive(3,137)[218];button=components.decode(raw)
 assert button['optionMask']==62 and button['opBase']=='Public'
 assert button['ops']==['View','On','Friends','Off','Hide'] and not button.get('onOp')
 huffman=cache950.archive(10,1)[0]
 assert cache950.enum(7716)[18]==21279 and cache950.params(21279)[3505]==(1477<<16|420)
 pins={'3.137.218':hashlib.sha256(raw).hexdigest(),'10.1.0':hashlib.sha256(huffman).hexdigest(),
       '17.30.36':hashlib.sha256(cache950.archive(17,30)[36]).hexdigest(),'22.664.31':hashlib.sha256(cache950.archive(22,664)[31]).hexdigest()}
 # The private/request controls use the same native options but have no client-side onOp.
 for child,base in [(223,'Private'),(243,'Requests')]:
  data=components.archive(3,137)[child];decoded=components.decode(data)
  assert decoded['ops'][:4]==['View','On','Friends','Off'] and not decoded.get('onOp')
  pins[f'3.137.{child}']=hashlib.sha256(data).hexdigest()
 opcode_map=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text(encoding='utf-8'))['opcodeMap947to950']
 inverse={int(v['opcode950'],16):int(k,16) for k,v in opcode_map.items()}
 scripts={}
 for sid in [15892,9915,8515]:
  data=components.archive(12,sid)[0];instructions,_=components.cs.decode(data,inverse)
  scripts[str(sid)]=components.cs.lines(instructions)
  pins['12.%d.0'%sid]=hashlib.sha256(data).hexdigest()
  if sid in [15892,9915]:
   normalized=components.cs.normalize(instructions)
   assert normalized[:3]==[(0x1ca,1295<<8),(0x511,(0,1000)),(0x3f2,1)]
   assert normalized[7:10]==[(0x30,3617<<8),(0x511,(0,1)),(0x647,1)]
 assert components.archive(2,69)[3617].hex()=='0100050d02080800'
 assert components.archive(2,60)[1295].hex()=='030004016e000000'
 for group,file in [(60,1295),(69,3617)]:pins['2.%d.%d'%(group,file)]=hashlib.sha256(components.archive(2,group)[file]).hexdigest()
 channel_proof={}
 for sid in [4539,257,8551,8550,8509]:
  data=components.archive(12,sid)[0];instructions,tail=components.cs.decode(data,inverse);normalized=components.cs.normalize(instructions)
  channel_proof[str(sid)]=dict(sha256=hashlib.sha256(data).hexdigest(),instructions=components.cs.lines(instructions),metadata=tail.hex())
  if sid==257:
   keys=[int.from_bytes(tail[p:p+4],'big') for p in range(19,19+int.from_bytes(tail[17:19],'big')*8,8)]
   assert 18 not in keys and normalized[2:4]==[(0x511,(0,0)),(0x495,0)]
  elif sid==4539:assert normalized==[(0x35e,0),(0x35e,0),(0x895,257),(0x895,8551),(0x495,0)]
  elif sid==8551:assert int.from_bytes(tail[19:23],'big')==18 and normalized[3:5]==[(0x35e,1),(0x195,33977088)]
  elif sid==8550:assert int.from_bytes(tail[19:23],'big')==18 and normalized[3:5]==[(0x1ca,33977088),(0x495,0)]
 label_data=components.archive(12,1558)[0];label_ins,label_tail=components.cs.decode(label_data,inverse)
 label_program=components.cs.normalize(label_ins);cursor=17;switches=[]
 for _ in range(label_tail[16]):
  count=int.from_bytes(label_tail[cursor:cursor+2],'big');cursor+=2;cases={}
  for _ in range(count):
   key=int.from_bytes(label_tail[cursor:cursor+4],'big',signed=True);offset=int.from_bytes(label_tail[cursor+4:cursor+8],'big',signed=True);cursor+=8;cases[key]=offset
  switches.append(cases)
 assert label_program[260]==(0x51a,1)
 for key,label in [(1,'Friends Chat'),(2,'Clan Chat'),(3,'Guest Clan Chat'),(102,'Group Ironman')]:
  assert label_program[261+switches[1][key]]==(0x511,(2,label))
 assert label_program[306]==(0x511,(2,'Public Chat'))
 label_proof=dict(script=1558,sha256=hashlib.sha256(label_data).hexdigest(),labels={'0':'Public Chat','1':'Friends Chat','2':'Clan Chat','3':'Guest Clan Chat','102':'Group Ironman'},instructions=components.cs.lines(label_ins),metadata=label_tail.hex())
 report=dict(binarySha256=social.SHA,input=dict(opcode=87,size=-1,descriptor=hex(input_descriptor),registration=hex(input_registration)),
  output=dict(opcode=89,size=-1,descriptor=hex(descriptor),registration=hex(registration),binding='0x1400f0e66',vtable='0x140b5d4c8',dispatch='0x140109b70',parser='0x1400f1320',
  wire='playerIndex:BEu16,colourAndEffect:BEu16,rights:u8,characterCount:unsigned-smart,text:Huffman',
  semantics='Style colour=high byte,effect=low byte. Bit15 is quickchat and stays clear. Rights0 is ordinary chat type2. Actor lookup precedes decoding; actor virtual+0x150 sets overhead and0x14014c130/530 append chatbox.'),
  channelSelector=dict(opcode=99,size=channel_size,descriptor=hex(channel_descriptor),registration=hex(channel_registration),wire='channel:u8,variant:u8',initializationProof=channel_proof,labelProof=label_proof,policy='Only channel0/variant0 permits local public speech. Current script1558 labels channel3 Guest Clan Chat and102 Group Ironman. The second byte is a mode/variant, not generally a guest flag; the frozen Java field name guest is historical. Other selections are consumed but not broadcast; session-local default0.'),
  chatTutorialGate=dict(varp=1295,readyValue=1000,filterLockVarbit=3617,parentVarp=1293,bit=8,scripts=scripts,policy='Initialize presentation state on ready; preserve sibling bits and optional server tutorial feature12.'),
  cachePins=pins,publicFilterButton=button,nativeTextSafety=dict(helper='0x140100920',publicCall='0x1400f15fc',privateReceiveCall='0x1400f26d1',privateEchoCall='0x1400f2b43',lessThanLiteral='0x140b5ea88:<lt>',greaterThanLiteral='0x140b5ea90:<gt>',policy='Send validated original text. Native ordinary readers escape angle brackets before rendering; server preescaping would display literal escape tags.'),
  spans={name:dict(va=hex(va),length=size,bytes=im.read(va,size).hex(),sha256=hashlib.sha256(im.read(va,size)).hexdigest(),disassembly=[dis950.fmt(i) for i in im.dis(va,size)]) for name,va,size in SPANS},
  limits='Ordinary public text only. Rights0; no quickchat/crowns/channels/clans. Server local viewport radius24 is existing server visibility policy, not an inferred global client rule.')
 return json.dumps(report,indent=2)+'\n','# Current950 public filter control and shared Huffman, tools/verify_950_public_chat.py.\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items()))
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--write',action='store_true');args=p.parse_args();report,pins=derive()
 if args.write:OUT.write_text(report,encoding='utf-8');PINS.write_text(pins,encoding='utf-8')
 else:assert OUT.read_text(encoding='utf-8')==report and PINS.read_text(encoding='utf-8')==pins,'Current public chat evidence changed'
 print('PASS current950 public87/-1 ->89/-1; descriptor/vtable/native readers; overhead+chatbox; current cache filter control/Huffman')

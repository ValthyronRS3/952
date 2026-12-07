#!/usr/bin/env python3
"""Independent original-WIN64 sender/reader oracle for local Friends Chat. No client writes."""
import argparse,hashlib,json,struct,sys
from pathlib import Path
sys.dont_write_bytecode=True
import dis950,reg950
from verify_950_social import SHA,assert_instruction as ins,rip_target
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'protocol-analysis/friends-chat-950-evidence.json'
def derive():
 assert hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()==SHA
 im=dis950.Image(dis950.EXE_950);client,cc=reg950.stubs(im,reg950.CLIENT_TAIL);server,sc=reg950.stubs(im,reg950.SERVER_TAIL);assert not cc and not sc
 size,descriptor,registration=client[74];assert size==-1 and descriptor==0x140e94780
 assert rip_target(im,0x140151f63)[1]==descriptor
 ins(im,0x140151f8c,'call','0x1400af710');ins(im,0x140151fd7,'call','0x1400ae0c0')
 # Current script111 mode10 ->112 ->950CSopcode4f6 -> string-stack adapter ->native join sender.
 ins(im,0x14005000d,'mov','r8w, 0x4f6');assert rip_target(im,0x140050012)[1]==0x1401c5460
 ins(im,0x1401c54d2,'call','0x140151dd0')
 size,descriptor,registration=client[55];assert size==-1 and descriptor==0x140e94650
 assert rip_target(im,0x14015234d)[1]==descriptor
 ins(im,0x14015236d,'call','0x1400af710');ins(im,0x1401523b7,'call','0x1400ae0c0')
 ins(im,0x14004ff67,'mov','r8w, 0x8c');assert rip_target(im,0x14004ff6c)[1]==0x1401c5510
 ins(im,0x1401c5582,'call','0x140152100')
 size,descriptor,registration=client[105];assert size==-1 and descriptor==0x140e94970
 assert rip_target(im,0x1401c5bb5)[1]==descriptor
 ins(im,0x1401c5bd5,'call','0x1400af710');ins(im,0x1401c5c25,'call','0x1400ae0c0');ins(im,0x1401c5c32,'mov','byte ptr [rcx + rax], r14b')
 ins(im,0x14004fadd,'mov','r8w, 0x487');assert rip_target(im,0x14004fae2)[1]==0x1401c5af0
 rows=[]
 for opcode,size,binding,vtable,dispatch,parser,wire in [
  (29,-2,0x1400e931e,0x140b5cd48,0x140108410,0x1400f88f0,'empty=leave; owner:NUL,hasPrevious:u8,[previous:NUL],channel:NUL,minKick:s8,count:unsigned-smart-minus-one; rows{name:NUL,hasPrevious:u8,[previous:NUL],world:BEu16,rank:s8,worldLabel:NUL}'),
  (60,-1,0x1400f0f5e,0x140b5d498,0x1401099e0,0x1400f2c80,'hasPrevious:u8,sender:NUL,[previous:NUL],channel:NUL,id:BEu16+BEu24,rights:u8,characterCount:smart,message:Huffman')]:
  actual,descriptor,registration=server[opcode];assert actual==size
  assert struct.unpack('<Q',im.read(vtable+16,8))[0]==dispatch
  found=[i for i in im.dis(dispatch,32) if i.mnemonic=='jmp' and i.op_str==hex(parser)]
  assert found,(opcode,dispatch)
  rows.append(dict(opcode=opcode,size=size,descriptor=hex(descriptor),registration=hex(registration),vtable=hex(vtable),dispatch=hex(dispatch),parser=hex(parser),wire=wire))
 # Packet29 native offsets: conditionally consume previous names, minus-one smart count, plain world/rank.
 for va,m,o in [
 (0x1400f8936,'test','r8d, r8d'),(0x1400f893e,'call','0x1400f8870'),
 (0x1400f8965,'call','0x1400af1f0'),(0x1400f89b3,'cmp','byte ptr [rcx + rax], 1'),
 (0x1400f8a67,'movsx','ecx, byte ptr [rax + rcx]'),(0x1400f8a7f,'cmp','byte ptr [rdx], 0x80'),
 (0x1400f8a8e,'dec','cx'),(0x1400f8aa9,'mov','edx, 0x7fff'),(0x1400f8aae,'add','cx, dx'),
 (0x1400f8b53,'cmp','byte ptr [rdx + rcx + 1], 1'),(0x1400f8bf2,'movzx','edx, word ptr [r8 + rcx]'),
 (0x1400f8bfe,'rol','dx, 8'),(0x1400f8c11,'movsx','r15d, byte ptr [r8 + r9]'),
 # Self rank is set only after an exact appearance-name match, not canonical/capitalized comparison.
 (0x1400f8e41,'cmp','rax, r8'),(0x1400f8e54,'call','0x1407ae560'),(0x1400f8e61,'mov','dword ptr [rax + 0x38], r15d'),
 # Packet60: hasPrevious then names/channel, BE message identity, ordinary Huffman + escaping + native type9.
 (0x1400f2cf2,'movzx','esi, byte ptr [r8 + rax]'),(0x1400f2d3a,'cmp','sil, 1'),
 (0x1400f2e06,'movzx','r8d, word ptr [rdx + r9 + 1]'),(0x1400f2e0e,'rol','r8w, 8'),
 (0x1400f2e4f,'movzx','eax, byte ptr [rcx + r9]'),(0x1400f2f5d,'call','0x1403edc60'),
 (0x1400f2fb1,'call','0x140100920'),(0x1400f31ec,'lea','edx, [r9 + 9]'),(0x1400f3203,'call','0x14014c130')]:ins(im,va,m,o)
 spans=[('self_rank_exact_name',0x1400f8d7d,0xe8),('rank_sender',0x1401c5bb5,0x81),('kick_sender',0x14015233a,0x82),('join_sender',0x140151f4e,0x8e),('roster_prefix',0x1400f8936,0x181),('roster_row',0x1400f8b00,0x154),('message_header',0x1400f2cc3,0x191),('message_huffman_escape',0x1400f2f35,0x82),('ordinary_chat_type9',0x1400f31ba,0x53)]
 return json.dumps(dict(clientSHA256=SHA,clientRank=dict(opcode=105,size=-1,wire='name:CP1252-NUL,rank:u8',sender='0x1401c5bb5..0x1401c5c32'),clientKick=dict(opcode=55,size=-1,wire='target:CP1252-NUL',sender='0x14015234d..0x1401523b7'),clientJoin=dict(opcode=74,size=-1,wire='owner:CP1252-NUL',sender='0x140151f63..0x140151fd7'),server=rows,spans=[dict(name=n,address=hex(a),bytes=im.read(a,l).hex()) for n,a,l in spans]),indent=2)+'\n'
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--write',action='store_true');a=p.parse_args();result=derive()
 if a.write:OUT.write_text(result,newline='\n')
 else:assert OUT.read_text()==result,'Evidence changed'
 print('PASS: original950 Friends Chat join74, roster29, message60 and native type9')

#!/usr/bin/env python3
"""Derive local Clan wire format from the original950 executable and current cache. Read-only client."""
import sys,argparse,hashlib,json,struct
from pathlib import Path
sys.dont_write_bytecode=True
import dis950,reg950,verify_950_components as c
from verify_950_social import SHA,assert_instruction as ins,rip_target
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'protocol-analysis/clans-950-evidence.json'
def derive():
 assert hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()==SHA
 im=dis950.Image(dis950.EXE_950);server,conflicts=reg950.stubs(im,reg950.SERVER_TAIL);assert not conflicts
 rows=[]
 for op,size,vt,dispatch,reader in [(64,-2,0x140b5d1c8,0x1401095f0,0x1400f5e70),(66,-2,0x140b5d2e8,0x1401097a0,0x1400f5c00),(22,-1,0x140b5d468,0x1401099a0,0x1400f32d0)]:
  actual,desc,reg=server[op];assert actual==size;assert struct.unpack('<Q',im.read(vt+16,8))[0]==dispatch
  assert any(i.mnemonic=='jmp' and i.op_str==hex(reader) for i in im.dis(dispatch,32))
  binding,vbinding={64:(0x1400e919f,0x1400e9190),66:(0x1400e9115,0x1400e9104),22:(0x1400f106a,0x1400f1055)}[op]
  assert rip_target(im,binding)[1]==desc+16;assert rip_target(im,vbinding)[1]==vt
  rows.append(dict(binding=hex(binding),opcode=op,size=size,descriptor=hex(desc),registration=hex(reg),vtable=hex(vt),dispatch=hex(dispatch),reader=hex(reader)))
 checks=[
  (0x14014cfd0,'mov','qword ptr [rsp + 0xa0], 2'),(0x14014cfeb,'test','byte ptr [r9 + rax], 4'),
  (0x14014d00e,'lea','rax, [r8 + 0x10]'),(0x14014d016,'mov','rdx, qword ptr [r9 + r8 + 8]'),
  (0x14014d101,'cmp','byte ptr [rcx + rax], 1'),(0x14014d11c,'movsx','ecx, byte ptr [rax + rcx]'),
  (0x14014d134,'movsx','ecx, byte ptr [rax + rcx]'),(0x14014d14c,'movzx','ebp, word ptr [rcx + rax]'),(0x14014d159,'rol','bp, 8'),
  (0x14014f0e7,'lea','eax, [r13 - 1]'),(0x14014f0eb,'cmp','eax, 5'),(0x14014f101,'and','al, 3'),(0x14014f103,'cmp','al, 2'),
  (0x14014f1c2,'movzx','r14d, word ptr [rcx + rax]'),(0x14014f1d0,'rol','r14w, 8'),(0x14014f1e8,'movzx','r12d, byte ptr [rcx + rdx]'),
  (0x14014f25a,'cmp','r13d, 4'),(0x14014f25e,'jb','0x14014f298'),(0x14014f2bd,'cmp','byte ptr [rcx + rax], 1'),
  (0x14014f2d8,'movsx','ecx, byte ptr [rcx + rax]'),(0x14014f2f0,'movsx','ecx, byte ptr [rcx + rax]'),(0x14014f308,'movsx','ecx, byte ptr [rcx + rax]'),(0x14014f320,'cmp','byte ptr [rcx + rax], 1'),
  (0x14014f54c,'movsx','r15d, byte ptr [rcx + r10]'),(0x14014f551,'cmp','r11, 2'),(0x14014f58f,'cmp','r11, 5'),(0x14014f5b7,'cmp','dword ptr [rbp + 0x77], 6'),
  (0x14014f73e,'cmp','r13d, 3'),(0x14014f758,'movzx','eax, word ptr [rdx + rcx]'),(0x14014f765,'rol','ax, 8'),
  (0x14014f7f9,'and','esi, 0x3fffffff'),(0x14014f7ff,'shr','r8d, 0x1e'),(0x14014f8b7,'cmp','r8d, 2'),(0x14014f8d3,'call','0x1400af1f0'),
  (0x1400f334a,'movzx','r14d, byte ptr [rcx + rax]'),(0x1400f339b,'movzx','r8d, word ptr [r9 + rdx + 1]'),(0x1400f33a3,'rol','r8w, 8'),
  (0x1400f33bb,'shl','ebx, 0x18'),(0x1400f33e4,'movzx','eax, byte ptr [rcx + r9]'),(0x1400f340e,'call','0x14014e610'),(0x1400f341f,'add','rsi, 0x70'),
  (0x1400f3521,'call','0x1403edc60'),(0x1400f3575,'call','0x140100920'),(0x1400f3581,'mov','eax, 0x29'),(0x1400f358a,'mov','edi, 0x2c'),
  # Clan render4436 strips tags from the appearance name, then performs exact member lookup.
  (0x14009def8,'call','0x14014d7f0'),(0x14014d892,'cmp','rax, r8'),(0x14014d8a1,'call','0x1407ae560'),
  (0x14009e3f8,'call','0x14014fdf0'),(0x14014fe8b,'cmp','rax, r8'),(0x14014fe9a,'call','0x1407ae560'),
  # CS2 own0 and inspected/guest settings pointers are distinct. Info1107 reads inspected slot-1.
  (0x14009e046,'call','0x14014e590'),(0x14009e100,'add','rdx, 0x60')]
 for va,m,o in checks:ins(im,va,m,o)
 spans=[('roster_selector',0x1400f5e70,0x280),('settings_selector',0x1400f5c00,0x200),('roster_header',0x14014cfb0,0x1ad),('roster_rows',0x14014d2a1,0x145),('settings_header',0x14014f0b0,0x280),('settings_member',0x14014f4e2,0x150),('settings_ban_parameters',0x14014f670,0x240),('message',0x1400f3313,0x28b),('roster_exact_member_lookup',0x14014d7f0,0xe5),('settings_exact_member_lookup',0x14014fdf0,0xe5)]
 opcode_map=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in opcode_map.items()}
 widgets={};scripts={}
 for face,ids in [(1440,[22,29,72,79,100,108,124,132,140,157,165]),(1096,[26,55,58,61,80,83,121,608]),(1107,[0,32,33,46,47,48,49,55,65,71])]:
  for child in ids:
   raw=c.archive(3,face)[child];widgets[f'{face}:{child}']={'sha256':hashlib.sha256(raw).hexdigest(),'widget':c.decode(raw)}
 for sid in [4436,4462,4289,4291,4295,4301,4303,4305,4307,4311,4413,4415,6434,8515,9914,1558]:
  raw=c.archive(12,sid)[0];prog,tail=c.cs.decode(raw,inv);scripts[str(sid)]={'sha256':hashlib.sha256(raw).hexdigest(),'instructions':c.cs.lines(prog),'metadata':tail.hex()}
 return json.dumps(dict(binarySHA256=SHA,serverPackets=rows,nativeAssertions=len(checks),wire=dict(roster='selector:s8; flags2(default version2); id:BEu64; revision:BEu64; title:NUL; unusedBool:u8; minKick:s8; minTalk:s8; count:BEu16; rows{name:NUL,rank:s8,world:BEu16}',settings='selector:s8; version3; flags2; revision:BEu32; creation:BEu32; memberCount:BEu16; banCount:u8; title:NUL; guests:bool; minTalk:s8; minKick:s8; minLoot:s8; coinShare:bool; members{name:NUL,rank:s8,bits:BEu32}; bans{name:NUL}; paramCount:BEu16; typedParams(key30bits,type2bits)',message='selector:s8; sender:NUL; id:BEu16+BEu24; rights0:u8; Huffman smart/text; native types41 own,44 guest; ordinary native escaping'),widgets=widgets,scripts=scripts,spans=[dict(name=n,address=hex(a),bytes=im.read(a,l).hex()) for n,a,l in spans]),indent=2)+'\n'
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--write',action='store_true');a=p.parse_args();text=derive()
 if a.write:OUT.write_text(text,encoding='utf-8')
 else:assert OUT.read_text(encoding='utf-8')==text,'Clan evidence changed'
 print('PASS original950 Clan packets64/66/22, exact native readers, selectors, cache1440/1096/1107 controls')

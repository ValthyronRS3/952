#!/usr/bin/env python3
"""Verify current 950 social senders/parsers against the original binary and cache.

--check is read-only. Default writes deterministic evidence, never changes a client/cache.
The code spans and descriptor/vtable links are independent of the Java implementation.
"""
import argparse, hashlib, json, struct
from pathlib import Path
import dis950
import reg950
import cache950

ROOT = Path(__file__).resolve().parents[1]
SHA = "fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36"
OUT = ROOT / "protocol-analysis/social-950-evidence.json"

CLIENT = [
    (1, -1, "REMOVE_IGNORE", 0x1401ccc3e, 0x1401ccc52, 0x1401ccc9d, "name:CP1252-NUL"),
    (4, -1, "ADD_FRIEND", 0x1401c66cc, 0x1401c66df, 0x1401c6729, "name:CP1252-NUL"),
    (50, -1, "REMOVE_FRIEND", 0x1401c6bdd, 0x1401c6bf0, 0x1401c6c3a, "name:CP1252-NUL"),
    (111, -1, "ADD_IGNORE", 0x1401cc69c, 0x1401cc6af, 0x1401cc6fb, "name:CP1252-NUL, temporary:u8"),
    (116, 3, "CHAT_SETFILTER", 0x14009a2ce, 0x14009a2e9, 0x14009a31b, "public:u8, private:u8, trade:u8"),
]
SERVER = [
    (3, -2, "UPDATE_FRIENDLIST", 0x1400e93c8, 0x140b5cda8, 0x140108390, 0x1400f9480,
     "repeated-to-end: rename:u8,current:NUL,previous:NUL,world:BEu16,rank:u8,flags:u8; if world>0 worldLabel:NUL,platform:u8,worldFlags:BEu32; note:NUL"),
    (10, -2, "UPDATE_IGNORELIST", 0x1400e9571, 0x140b5cbf8, 0x140108100, 0x1400fa460,
     "repeated-to-end: flags:u8(bit0 rename,bit1 temporary),current:NUL,previous:NUL,note:NUL"),
    (15, -2, "MESSAGE_PRIVATE_ECHO", 0x1400f0fde, 0x140b5d408, 0x140109a20, 0x1400f2a50,
     "recipient:NUL,characterCount:unsigned-smart,message:Huffman"),
    (40, 1, "CHAT_FILTER_SETTINGS_PRIVATECHAT", 0x1400e9472, 0x140b5cc88, 0x1401082c0, 0x1401082c0,
     "private:u8"),
    (62, 2, "CHAT_FILTER_SETTINGS", 0x1400f0eeb, 0x140b5d528, 0x140109aa0, 0x140109aa0,
     "trade:u8,public:u8(128-value)"),
    (78, -2, "MESSAGE_PRIVATE", 0x1400f0f9e, 0x140b5d438, 0x140109a60, 0x1400f23e0,
     "hasPrevious:u8,sender:NUL,if hasPrevious==1 previous:NUL,messageId:BEu16+BEu24,rights:u8,characterCount:unsigned-smart,message:Huffman"),
]
SPANS = [
    ("friend_row_prefix",0x1400f94f0,0x733-0x4f0),
    ("friend_list_capacity",0x1400f9cdb,0x30),
    ("empty_friend_list_ready",0x1400f9f04,0x33),
    ("ignore_row_prefix",0x1400fa4c0,0x161),
    ("ignore_list_capacity",0x1400fa799,0x30),
    ("private_receive_prefix",0x1400f2421,0x157),
    ("private_receive_huffman",0x1400f2646,0x3c),
    ("private_receive_chat_type",0x1400f26d6,0x20),
    ("private_echo_prefix_huffman",0x1400f2a91,0x65),
    ("private_filter",0x1401082c0,0x2b),
    ("public_trade_filters",0x140109aa0,0x59),
    ("input_filter_store_and_sender",0x14009a1f0,0x134),
    ("friend_remove_local_vector",0x1401c6947,0x163),
    ("ignore_remove_local_vector",0x1401cc8e8,0x221),
    ("ignore_add_temporary_byte",0x1401cc6f1,0x1f),
    ("friends_vector_lookup",0x1401532a0,0x90),
    ("ignores_vector_lookup",0x1401533e5,0x28),
]

def rip_target(im, va):
    ins = im.dis(va, 16)[0]
    assert ins.mnemonic == "lea" and "rip" in ins.op_str, (hex(va),ins.op_str)
    return ins, ins.address + ins.size + ins.operands[1].mem.disp

def assert_instruction(im, va, mnemonic, operands):
    ins=im.dis(va,16)[0]
    assert (ins.mnemonic,ins.op_str)==(mnemonic,operands),(hex(va),ins.mnemonic,ins.op_str)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args()
    assert hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()==SHA
    im=dis950.Image(dis950.EXE_950)
    client,cc=reg950.stubs(im,reg950.CLIENT_TAIL)
    server,sc=reg950.stubs(im,reg950.SERVER_TAIL)
    assert not cc and not sc
    incoming=[];outgoing=[]
    for opcode,size,name,select,allocate,writer,wire in CLIENT:
        actual_size,descriptor,registration=client[opcode]
        assert actual_size==size and descriptor==0x140e942e0+opcode*16
        ins,target=rip_target(im,select);assert target==descriptor
        assert_instruction(im,allocate,'call','0x1400af710')
        if opcode!=116:assert_instruction(im,writer,'call','0x1400ae0c0')
        incoming.append(dict(opcode=opcode,size=size,name=name,descriptor=hex(descriptor),registration=hex(registration),
                             selection=hex(select),allocatorCall=hex(allocate),stringWriterCall=hex(writer),wire=wire,
                             senderBytes=im.read(select,writer-select+5).hex()))
    for opcode,size,name,binding,vtable,dispatch,target,wire in SERVER:
        actual_size,descriptor,registration=server[opcode]
        assert actual_size==size and descriptor==0x140e94ef0+opcode*80
        ins,field=rip_target(im,binding);assert field==descriptor+16
        assert struct.unpack('<Q',im.read(vtable+16,8))[0]==dispatch
        if dispatch!=target:
            jumps=[i for i in im.dis(dispatch,16) if i.mnemonic=='jmp']
            assert jumps and jumps[0].operands[0].imm==target
        # The binding's preceding vtable load associates the parser with this exact descriptor.
        loads=[]
        for delta in range(7,65):
            candidates=im.dis(binding-delta,7)
            if not candidates:continue
            i=candidates[0]
            if i.mnemonic=='lea' and i.op_str.startswith('rax, [rip') and i.size==7:
                address=i.address+i.size+i.operands[1].mem.disp
                if address==vtable:loads.append(i.address)
        assert loads,(name,'missing preceding exact vtable load')
        outgoing.append(dict(opcode=opcode,size=size,name=name,descriptor=hex(descriptor),registration=hex(registration),
                             binding=hex(binding),vtable=hex(vtable),dispatch=hex(dispatch),parser=hex(target),wire=wire,
                             vtableBytes=im.read(vtable,24).hex(),bindingBytes=im.read(min(loads),binding-min(loads)+7).hex()))
    assert_instruction(im,0x1400f9f04,'mov','dword ptr [r14 + 0x10], 2')
    assert_instruction(im,0x1400f9cfc,'cmp','edx, 0x190')
    assert_instruction(im,0x1400fa7b9,'cmp','edx, 0x190')
    assert_instruction(im,0x1401082e6,'mov','dword ptr [r8 + 0x60], ecx')
    assert_instruction(im,0x140109ae7,'sub','cl, byte ptr [rax + rdx]')
    assert_instruction(im,0x1401cc708,'mov','byte ptr [rcx + rax], r12b')
    table=cache950.archive(10,1)[0]
    assert len(table)==256
    report=dict(binarySha256=SHA,cacheRoot='cache',huffman=dict(index=10,group=1,file=0,sha256=hashlib.sha256(table).hexdigest(),bitLengths=table.hex()),
                incoming=incoming,outgoing=outgoing,
                capacity=400,emptyFriendListSetsReady=True,deletion='Client-local vector erase before sending REMOVE; no guessed server delete packet.',
                spans={name:dict(va=hex(va),length=n,sha256=hashlib.sha256(im.read(va,n)).hexdigest(),bytes=im.read(va,n).hex(),
                                 disassembly=[dis950.fmt(i) for i in im.dis(va,n)]) for name,va,n in SPANS},
                limits='Ordinary PM rights0 and stable names only; friend channels, clans, ranks/notes, rename operations and quickchat remain outside this helper.')
    encoded=json.dumps(report,indent=2)+'\n'
    if args.check: assert OUT.read_text(encoding='utf-8')==encoded,'Evidence changed; review before regenerating'
    else: OUT.write_text(encoded,encoding='utf-8')
    print('PASS native 950 social: 5 incoming senders, 6 server parsers, 400-name bounds, 17 exact code spans, current-cache Huffman')

if __name__=='__main__':main()

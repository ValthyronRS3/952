import random, sys, json
import probe, emu, maskblock
from emu import Machine, Stop, BUFOBJ, STACK
CFG={950:dict(fn=0x1401205e0,hdr=0x140120540,ctor=0x14010d7d0),952:dict(fn=0x1403f6170,hdr=0x1403f60d0,ctor=0x1403ea220)}
def run(b,mask,data):
    c=CFG[b]
    m=Machine(dict(probe.code_for(b,c['fn'])),data,loader=lambda a: probe.chunk(b,a),image=(probe.img(b).secs,probe.img(b).data))
    m.is_func_start=lambda a,st=probe._starts(b): a in st
    m.follow_buffer=True; m.follow_stack_obj=True
    m.r['rcx']=emu.CTX; m.r['rdx']=emu.CTX+0x1000; m.r['r8']=5; m.r['r9']=0
    m.wr(STACK+0x28,BUFOBJ,64)
    m.hooks[c['hdr']]=lambda mm: mm.r.__setitem__('rax',mask)
    m.hooks[c['ctor']]=maskblock.ctor
    m.script_log=[]; err=None
    try: m.run(c['fn'])
    except Stop as e: err=str(e)
    return getattr(m,'maxread',-1)+1, [v for _,_,v in m.script_log], err, m
def sig(b,mask,payloads):
    out=[]
    for p in payloads:
        used,scr,err,_=run(b,mask,p); out.append((used,tuple(scr)))
    return out
PAY=[bytes([0x41,0x42,0x00,0x05,0x06,0x07,0x08,0x09,0x0a,0x0b,0x0c,0x0d,0x0e,0x0f,0x10,0x11]+[0]*24),
     bytes([0x01,0x00,0x00,0x00,0x00,0x00,0x00,0x00]+[0]*32),
     bytes([0x7f,0x3c,0x20,0x11,0x52,0x63,0x04,0x05,0x06,0x07,0x08,0x09,0x0a,0x0b,0x0c,0x0d]+[0]*24)]
if __name__=='__main__':
    b=int(sys.argv[1]); bits=[int(x,16) for x in sys.argv[2:]]
    for bit in bits: print(b,hex(bit),sig(b,bit,PAY))

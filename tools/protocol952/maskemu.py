import random, json, sys
import probe, emu
from emu import Machine, Stop, BUFOBJ
CFG={950:dict(fn=0x14012c900,hdr=0x14012c880),952:dict(fn=0x14040eec0,hdr=0x14040ee40)}
def run_mask(b,mask,data,follow=True):
    fn=CFG[b]['fn']
    m=Machine(dict(probe.code_for(b,fn)),data,loader=lambda a: probe.chunk(b,a),image=(probe.img(b).secs,probe.img(b).data))
    m.is_func_start=lambda a,st=probe._starts(b): a in st
    m.follow_buffer=follow
    m.r['rdx']=5; m.r['r8']=BUFOBJ; m.r['rcx']=emu.CTX
    def hdr(mm): mm.r['rax']=mask
    m.hooks[CFG[b]['hdr']]=hdr
    err=None
    try: m.run(fn)
    except Stop as e: err=str(e)
    pos=m.rd(BUFOBJ+0x18,64)
    return pos,err,m
def sig(b,mask,n=96,seed=3):
    rnd=random.Random(seed); best=None
    for t in range(6):
        data=bytes(rnd.randrange(1,255) for _ in range(n))
        pos,err,m=run_mask(b,mask,data)
        if best is None or (err is None and best[1] is not None): best=(pos,err)
    return best
if __name__=='__main__':
    b=int(sys.argv[1])
    for bit in range(32):
        pos,err=sig(b,1<<bit)
        print(f'{b} bit {1<<bit:#10x}: consumed {pos} err {err}')

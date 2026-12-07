import random, sys, json
import probe, emu
from emu import Machine, Stop, BUFOBJ
from probe import KINDS, resolve, classify, describe
CFG={950:dict(fn=0x14012c900,hdr=0x14012c880,ctor=0x14010d7d0),952:dict(fn=0x14040eec0,hdr=0x14040ee40,ctor=0x1403ea220)}
def ctor(mm):
    st=mm.r['rcx']
    if not hasattr(mm,'streams'): mm.streams=[]
    mm.streams.append(st)
    mm.wr(st+0x8,len(mm.data),64); mm.wr(st+0x10,emu.DATA,64); mm.wr(st+0x18,0,64); mm.wr(st+0x20,BUFOBJ,64); mm.wr(st+0x28,0,64)
    mm.r['rax']=st
LAST={}
def run(b,mask,data):
    fn=CFG[b]['fn']
    m=Machine(dict(probe.code_for(b,fn)),data,loader=lambda a: probe.chunk(b,a),image=(probe.img(b).secs,probe.img(b).data))
    m.is_func_start=lambda a,st=probe._starts(b): a in st
    m.follow_buffer=True; m.follow_stack_obj=True
    m.r['rdx']=5; m.r['r8']=BUFOBJ; m.r['rcx']=emu.CTX
    m.hooks[CFG[b]['hdr']]=lambda mm: mm.r.__setitem__('rax',mask)
    m.hooks[CFG[b]['ctor']]=ctor
    m.script_log=[]
    err=None
    try: m.run(fn)
    except Stop as e: err=str(e)
    LAST['script']=m.script_log
    flat=[]
    for s in m.sinks:
        if s[0]=='call':
            for i,v in enumerate(s[2]): flat.append((f'call{s[1]}.a{i}',v))
        elif s[0]=='store': flat.append((f'store[{s[1]}]',s[2]))
        elif s[0]=='cmp': flat.append((f'cmp{s[1]}',s[2]))
    return flat,getattr(m,'maxread',-1)+1,err
def block_layout(b,mask,n=40,seed=5):
    rnd=random.Random(seed); base=bytes(rnd.randrange(1,255) for _ in range(n))
    f0,used,err=run(b,mask,base); keys=[k for k,_ in f0]
    deps={}
    for k in range(min(used+2,n)):
        d=bytearray(base); d[k]^=0x5A
        f1,_,_=run(b,mask,bytes(d))
        if [x for x,_ in f1]!=keys: deps.setdefault('cf',[]).append(k); continue
        for i,((nm,v0),(_,v1)) in enumerate(zip(f0,f1)):
            if v0!=v1: deps.setdefault(i,[]).append(k)
    fields=[];seen=set()
    for i,ks in sorted((x for x in deps.items() if x[0]!='cf'),key=lambda x:x[0]):
        if tuple(ks) in seen: continue
        seen.add(tuple(ks))
        raw=[]
        for k in ks:
            def gk(data,i=i,k=k):
                d=bytearray(base); d[k]=data[k]; f,_,_=run(b,mask,bytes(d)); return f[i][1] if i<len(f) else 0
            um,kind=classify(gk,k,n); raw.append((k,um,kind))
        def gz(data,i=i,ks=ks):
            d=bytearray(base)
            for k in ks: d[k]=data[k]
            f,_,_=run(b,mask,bytes(d)); return f[i][1] if i<len(f) else 0
        fields.append(dict(sink=keys[i],bytes=resolve(gz,n,raw)))
    return dict(used=used,err=err,cf=deps.get('cf',[]),fields=fields)
if __name__=='__main__':
    b=int(sys.argv[1]); mask=int(sys.argv[2],16)
    r=block_layout(b,mask)
    print(b,hex(mask),'bytes used',r['used'],'err',r['err'],'cf',r['cf'])
    for f in r['fields']: print('   ',f['sink'],'=',describe(f))

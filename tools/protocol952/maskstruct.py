import itertools, sys
import maskblock
from maskblock import run
from probe import classify, resolve, describe
def layout(b,mask,base,free):
    n=len(base)
    f0,used,err=run(b,mask,base); keys=[k for k,_ in f0]
    deps={}
    for k in free:
        d=bytearray(base); d[k]^=0x15
        f1,_,_=run(b,mask,bytes(d))
        if [x for x,_ in f1]!=keys: deps.setdefault('cf',[]).append(k); continue
        for i,((nm,v0),(_,v1)) in enumerate(zip(f0,f1)):
            if v0!=v1: deps.setdefault(i,[]).append(k)
    fields=[];seen=set()
    for i,ks in sorted((x for x in deps.items() if x[0]!='cf'),key=lambda x:x[0]):
        if tuple(ks) in seen: continue
        seen.add(tuple(ks)); raw=[]
        for k in ks:
            def gk(data,i=i,k=k):
                d=bytearray(base); d[k]=data[k]; f,_,_=run(b,mask,bytes(d)); return f[i][1] if i<len(f) else 0
            um,kind=classify(gk,k,n); raw.append((k,um,kind))
        def gz(data,i=i,ks=ks):
            d=bytearray(base)
            for k in ks: d[k]=data[k]
            f,_,_=run(b,mask,bytes(d)); return f[i][1] if i<len(f) else 0
        fields.append(dict(sink=keys[i],bytes=resolve(gz,n,raw)))
    return used,err,deps.get('cf',[]),fields
def show(b,mask,base,free):
    used,err,cf,fields=layout(b,mask,base,free)
    print(f'  {b} mask {mask:#x} base {base.hex()} used {used} err {err} cf {cf}')
    for f in fields: print('     ',f['sink'],'=',describe(f))

import random, sys
import npcblock
from probe import classify, resolve, describe
def flat(m):
    out=[]
    for s in m.sinks:
        if s[0]=='call':
            for i,v in enumerate(s[2]): out.append((f'call{s[1]}.a{i}',v))
        elif s[0]=='store': out.append((f'store[{s[1]}]',s[2]))
        elif s[0]=='cmp': out.append((f'cmp{s[1]}',s[2]))
    return out
def R(b,bit,data):
    u,scr,err,m=npcblock.run(b,bit,data); return flat(m),u,scr
def layout(b,bit,base,free):
    n=len(base); f0,used,scr=R(b,bit,base); keys=[k for k,_ in f0]; deps={}
    for k in free:
        d=bytearray(base); d[k]^=0x15
        f1,_,_=R(b,bit,bytes(d))
        if [x for x,_ in f1]!=keys: deps.setdefault('cf',[]).append(k); continue
        for i,((nm,v0),(_,v1)) in enumerate(zip(f0,f1)):
            if v0!=v1: deps.setdefault(i,[]).append(k)
    fields=[];seen=set()
    for i,ks in sorted((x for x in deps.items() if x[0]!='cf'),key=lambda x:x[0]):
        if tuple(ks) in seen: continue
        seen.add(tuple(ks)); raw=[]
        for k in ks:
            def gk(data,i=i,k=k):
                d=bytearray(base); d[k]=data[k]; f,_,_=R(b,bit,bytes(d)); return f[i][1] if i<len(f) else 0
            um,kind=classify(gk,k,n); raw.append((k,um,kind))
        def gz(data,i=i,ks=ks):
            d=bytearray(base)
            for k in ks: d[k]=data[k]
            f,_,_=R(b,bit,bytes(d)); return f[i][1] if i<len(f) else 0
        fields.append(dict(sink=keys[i],bytes=resolve(gz,n,raw)))
    return used,scr,deps.get('cf',[]),fields
def show(b,bit,base,free):
    used,scr,cf,fields=layout(b,bit,base,free)
    print(f'  {b} {bit:#x} used {used} script {scr} cf {cf}')
    for f in fields: print('     ',f['sink'],'=',describe(f))

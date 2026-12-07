import re, json, difflib, collections
import strict, vdiff, masks3
from maskorder import order
strict.strict_limit[0]=300
CFG={950:(0x1401205e0,r'-0x60','r12'),952:(0x1403f6170,r'-0x50','r13')}
def segs(b):
    a,slot,init=CFG[b]
    rows=sorted(strict.func_body(b,a)); seq=order(b,a,slot,init)
    pos={r[0]:i for i,r in enumerate(rows)}; addrs=[int(x[0],16) for x in seq]; out=[]
    for k,(ad,bit) in enumerate(seq):
        i=pos[int(ad,16)]; j=pos[addrs[k+1]] if k+1<len(addrs) else min(len(rows),i+300)
        body=rows[i+1:j]; calls=[int(o,16) for _,m,o,_ in body if m=='call' and o.startswith('0x')]
        out.append(dict(bit=bit,n=len(body),fps=[masks3.fp(b,c) for c in calls],toks=[vdiff.norm(m,o) for _,m,o,_ in body]))
    return out
S0,S1=segs(950),segs(952)
def score(a,c):
    fa=collections.Counter(x for x in a['fps'] if x); fc=collections.Counter(x for x in c['fps'] if x)
    inter=sum((fa&fc).values()); uni=sum((fa|fc).values())
    fj=inter/uni if uni else (1.0 if not a['fps'] and not c['fps'] else 0.0)
    tj=difflib.SequenceMatcher(None,a['toks'][:300],c['toks'][:300],autojunk=False).ratio()
    return 0.5*fj+0.5*tj,fj,tj
cand=sorted(((*score(a,c),i,j) for i,a in enumerate(S0) for j,c in enumerate(S1)),reverse=True)
u0,u1,m=set(),set(),{}
for s,fj,tj,i,j in cand:
    if i in u0 or j in u1: continue
    m[i]=(j,s,fj,tj); u0.add(i); u1.add(j)
res=[]
for i,a in enumerate(S0):
    j,s,fj,tj=m.get(i,(None,0,0,0))
    alt=max([c[0] for c in cand if c[3]==i and c[4]!=j] or [0])
    res.append(dict(bit950=a['bit'],bit952=S1[j]['bit'] if j is not None else None,score=round(s,3),helpers=round(fj,2),code=round(tj,2),n950=a['n'],n952=S1[j]['n'] if j is not None else 0,runnerUp=round(alt,3)))
    print(res[-1])
json.dump(res,open('npc_mask_pairs.json','w'),indent=1)

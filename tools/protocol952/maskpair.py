import re, json, difflib, collections
import strict, vdiff, masks3
from maskorder import order
strict.strict_limit[0]=200
def segs(b,a,slot):
    rows=sorted(strict.func_body(b,a)); seq=order(b,a,slot)
    addrs=[int(x[0],16) for x in seq]; pos={r[0]:i for i,r in enumerate(rows)}
    out=[]
    for k,(ad,bit) in enumerate(seq):
        i=pos[int(ad,16)]; j=pos[addrs[k+1]] if k+1<len(addrs) else min(len(rows),i+300)
        body=rows[i+1:j]
        calls=[int(o,16) for _,m,o,_ in body if m=='call' and o.startswith('0x')]
        out.append(dict(bit=bit,n=len(body),fps=[masks3.fp(b,c) for c in calls],toks=[vdiff.norm(m,o) for _,m,o,_ in body]))
    return out
S0=segs(950,0x14012c900,r'\+0x0'); S1=segs(952,0x14040eec0,r'-0x50')
def score(a,c):
    fa=collections.Counter(x for x in a['fps'] if x); fc=collections.Counter(x for x in c['fps'] if x)
    inter=sum((fa&fc).values()); uni=sum((fa|fc).values())
    fj=inter/uni if uni else (1.0 if not a['fps'] and not c['fps'] else 0.0)
    tj=difflib.SequenceMatcher(None,a['toks'][:300],c['toks'][:300],autojunk=False).ratio()
    return 0.5*fj+0.5*tj, fj, tj
cand=[]
for i,a in enumerate(S0):
    for j,c in enumerate(S1):
        s,fj,tj=score(a,c); cand.append((s,i,j,fj,tj))
cand.sort(reverse=True); u0,u1,m=set(),set(),{}
for s,i,j,fj,tj in cand:
    if i in u0 or j in u1: continue
    m[i]=(j,s,fj,tj); u0.add(i); u1.add(j)
res=[]
for i,a in enumerate(S0):
    j,s,fj,tj=m.get(i,(None,0,0,0))
    alts=sorted([(c[0],S1[c[2]]['bit']) for c in cand if c[1]==i and c[2]!=j],reverse=True)[:1]
    res.append(dict(bit950=a['bit'],bit952=S1[j]['bit'] if j is not None else None,score=round(s,3),helpers=round(fj,2),code=round(tj,2),n950=a['n'],n952=S1[j]['n'] if j is not None else 0,runnerUp=(round(alts[0][0],3),alts[0][1]) if alts else None))
    print(res[-1])
print('952 unpaired:',[S1[j]['bit'] for j in range(len(S1)) if j not in u1])
json.dump(res,open('player_mask_pairs.json','w'),indent=1)

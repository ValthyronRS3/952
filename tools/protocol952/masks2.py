import re, json, difflib
import strict, vdiff, fmatch
from probe import img
def segments(b,a,regpat):
    rows=sorted(strict.func_body(b,a))
    idx=[i for i,(ad,mn,ops,t) in enumerate(rows) if mn in('test','bt') and re.match(regpat,ops)]
    segs=[]
    for k,i in enumerate(idx):
        j=idx[k+1] if k+1<len(idx) else min(len(rows),i+400)
        ad,mn,ops,t=rows[i]; r,imm=ops.split(','); v=int(imm,16)
        bit=(1<<v) if mn=='bt' else v
        calls=[int(o,16) for _,m,o,_ in rows[i+1:j] if m=='call' and o.startswith('0x')]
        toks=[vdiff.norm(m,o) for _,m,o,_ in rows[i+1:j]]
        segs.append(dict(at=hex(ad),bit=bit,calls=calls,toks=toks))
    return segs
S0=segments(950,0x14012c900,r'(r15b?|r15d),0x')
S1=segments(952,0x14040eec0,r'(r12b?|r12d),0x')
cmap={}
for s in S0:
    for c in s['calls']:
        if c in cmap: continue
        best=fmatch.best(c,3)
        cmap[c]=best[0][1] if best and best[0][0]>=0.5 and (len(best)<2 or best[0][0]-best[1][0]>=0.1) else None
def score(a,c):
    A=[cmap.get(x) for x in a['calls']]; C=set(c['calls'])
    hit=sum(1 for x in A if x in C)
    tok=difflib.SequenceMatcher(None,a['toks'],c['toks'],autojunk=False).ratio()
    return hit, tok
rows=[]
cand=[]
for i,a in enumerate(S0):
    for j,c in enumerate(S1):
        h,t=score(a,c); cand.append((h,t,i,j))
cand.sort(reverse=True)
ua,ub,m={},{},{}
used0,used1=set(),set()
for h,t,i,j in cand:
    if i in used0 or j in used1: continue
    if h==0 and t<0.6: continue
    m[i]=(j,h,t); used0.add(i); used1.add(j)
for i,a in enumerate(S0):
    j,h,t=m.get(i,(None,0,0))
    print(f"950 bit {a['bit']:#9x} ({len(a['toks'])} ins, {len(a['calls'])} calls) -> " + (f"952 bit {S1[j]['bit']:#9x} ({len(S1[j]['toks'])} ins) helpers-shared {h} code {t:.2f}" if j is not None else 'UNMATCHED'))
print('952 unmatched:',[hex(S1[j]['bit']) for j in range(len(S1)) if j not in used1])
json.dump({hex(S0[i]['bit']):(hex(S1[j]['bit']),h,round(t,3)) for i,(j,h,t) in m.items()},open('player_masks_map.json','w'),indent=1)

import re, difflib, json
import strict, vdiff
def bitof(ops):
    r,imm=ops.split(','); v=int(imm,16)
    return v if r.endswith('b') or r.endswith('d') and False else (1<<v if not r.endswith('b') else v)
def segments(b,a,regpat):
    rows=sorted(strict.func_body(b,a))
    idx=[i for i,(ad,mn,ops,t) in enumerate(rows) if mn in('test','bt') and re.match(regpat,ops)]
    segs=[]
    for k,i in enumerate(idx):
        j=idx[k+1] if k+1<len(idx) else min(len(rows),i+400)
        ad,mn,ops,t=rows[i]
        r,imm=ops.split(','); v=int(imm,16)
        bit = (1<<v) if mn=='bt' else v
        toks=[vdiff.norm(m,o) for _,m,o,_ in rows[i+1:j]]
        segs.append(dict(at=hex(ad),bit=bit,toks=toks))
    return segs
S0=segments(950,0x14012c900,r'(r15b?|r15d),0x')
S1=segments(952,0x14040eec0,r'(r12b?|r12d),0x')
pairs=[]
for i,a in enumerate(S0):
    for j,c in enumerate(S1):
        r=difflib.SequenceMatcher(None,a['toks'],c['toks'],autojunk=False).ratio()
        pairs.append((r,i,j))
pairs.sort(reverse=True); ua,ub,match=set(),set(),{}
for r,i,j in pairs:
    if i in ua or j in ub or r<0.3: continue
    match[i]=(j,r); ua.add(i); ub.add(j)
out=[]
for i,a in enumerate(S0):
    j,r=match.get(i,(None,0))
    second=max([p[0] for p in pairs if p[1]==i and p[2]!=j] or [0])
    out.append(dict(bit950=hex(a['bit']),bit952=hex(S1[j]['bit']) if j is not None else None,score=round(r,3),runnerUp=round(second,3),len950=len(a['toks']),len952=len(S1[j]['toks']) if j is not None else 0))
    print(out[-1])
print('unmatched 952:',[hex(S1[j]['bit']) for j in range(len(S1)) if j not in ub])
json.dump(out,open('player_masks_map.json','w'),indent=1)

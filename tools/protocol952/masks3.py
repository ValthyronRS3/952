import re, json, difflib, hashlib, collections
import strict, vdiff
from probe import img
def fp(b,a,n=60):
    f=img(b).func(a)
    if not f: return None
    rows=img(b).dis(f[0],min(f[1],f[0]+0x400))[:n]
    s='|'.join(vdiff.norm(m,o) for _,m,o,_ in rows)
    return hashlib.md5(s.encode()).hexdigest()[:10]
def segments(b,a,regpat):
    rows=sorted(strict.func_body(b,a))
    idx=[i for i,(ad,mn,ops,t) in enumerate(rows) if mn in('test','bt') and re.match(regpat,ops)]
    segs=[]
    for k,i in enumerate(idx):
        j=idx[k+1] if k+1<len(idx) else min(len(rows),i+400)
        ad,mn,ops,t=rows[i]; r,imm=ops.split(','); v=int(imm,16)
        bit=(1<<v) if mn=='bt' else v
        calls=[int(o,16) for _,m,o,_ in rows[i+1:j] if m=='call' and o.startswith('0x')]
        segs.append(dict(at=hex(ad),bit=bit,calls=calls,fps=[fp(b,c) for c in calls],n=j-i))
    return segs
S={950:segments(950,0x14012c900,r'(r15b?|r15d),0x'),952:segments(952,0x14040eec0,r'(r12b?|r12d),0x')}
for b in S:
    print('=====',b)
    for s in S[b]: print(f"  bit {s['bit']:#10x} n={s['n']:4} fps={s['fps']}")
json.dump({b:[dict(bit=s['bit'],fps=s['fps'],n=s['n'],at=s['at']) for s in S[b]] for b in S},open('mask_segs.json','w'),indent=0)

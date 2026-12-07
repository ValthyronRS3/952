"""Find the 952 function most similar to a given 950 function (mnemonic 4-gram Jaccard, then exact diff)."""
import collections, pickle, os, re, bisect, difflib, sys
from probe import img
import strict, vdiff

def mn_grams(mns, n=4):
    return {hash(tuple(mns[i:i+n])) for i in range(max(0, len(mns)-n+1))}

def build_index(b):
    path=f'fidx{b}.pkl'
    if os.path.exists(path): return pickle.load(open(path,'rb'))
    I=img(b); dc=I._dc if hasattr(I,'_dc') else None
    I.dis(0x140001000,0x140001001); dc=I._dc
    funcs=[f for f in I.funcs if f[0] not in I.chained]
    inv=collections.defaultdict(list); sizes={}
    for f in funcs:
        rows=dc.range(f[0],f[1])
        mns=[r[1] for r in rows]
        g=mn_grams(mns)
        sizes[f[0]]=(len(mns),len(g))
        for h in g: inv[h].append(f[0])
    idx=(dict(inv),sizes); pickle.dump(idx,open(path,'wb')); return idx

def best(addr950, k=5):
    inv,sizes=build_index(952)
    I=img(950); f=I.func(addr950)
    rows=I._dc.range(f[0],f[1]) if hasattr(I,'_dc') else I.dis(f[0],f[1])
    g=mn_grams([r[1] for r in rows])
    cnt=collections.Counter()
    for h in g:
        lst=inv.get(h,())
        if len(lst)<2000:
            for a in lst: cnt[a]+=1
    scored=[]
    for a,c in cnt.most_common(50):
        j=c/(len(g)+sizes[a][1]-c)
        scored.append((j,a))
    scored.sort(reverse=True)
    return scored[:k]

if __name__=='__main__':
    for a in sys.argv[1:]:
        print(a,[(round(j,3),hex(x)) for j,x in best(int(a,16))])

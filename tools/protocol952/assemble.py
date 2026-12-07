import json, pickle, difflib, collections
import prot_server as ps
C='/mnt/user-data/uploads/ValthyronRS3/OpenNXT/data/clients'
out={}
# ---------- client -> server packets
r=pickle.load(open('client_refs.pkl','rb'))
def seq(b):
    d=r[b]; ops=sorted(d['refs'],key=lambda o:max(x[0] for x in d['refs'][o]))
    return ops,[(d['sizes'][o],len(d['refs'][o]),tuple(x[1] for x in sorted(d['refs'][o]))) for o in ops]
o1,s1=seq(950); o2,s2=seq(952)
sm=difflib.SequenceMatcher(None,s1,s2,autojunk=False)
order={}
for blk in sm.get_matching_blocks():
    for i in range(blk.size): order[o1[blk.a+i]]=(o2[blk.b+i],blk.size)
sim={x['op950']:x for x in json.load(open('align.json'))['client']['rows']}
rows=[]
for o in sorted(r[950]['sizes']):
    a=order.get(o); s=sim.get(o)
    n_ord=a[0] if a else None; blk=a[1] if a else 0
    n_sim=s['op952'] if s and s['confidence'] in ('high','medium') else None
    if n_ord is not None and (blk>=5 or n_sim==n_ord): n,conf,ev=n_ord,'high',f'layout order (run {blk})'+(' + identical code' if n_sim==n_ord else '')
    elif n_ord is not None and n_sim is not None and n_ord!=n_sim: n,conf,ev=None,'conflict',f'order->{n_ord} code->{n_sim}'
    elif n_sim is not None and s['confidence']=='high': n,conf,ev=n_sim,'high','handler code match'
    elif n_ord is not None or n_sim is not None: n=n_ord if n_ord is not None else n_sim; conf='medium'; ev='single weak signal'
    else: n,conf,ev=None,'unresolved',''
    rows.append(dict(op950=o,size=r[950]['sizes'][o],op952=n,confidence=conf,evidence=ev))
used={x['op952'] for x in rows if x['op952'] is not None}
dups=[k for k,v in collections.Counter(x['op952'] for x in rows if x['op952'] is not None).items() if v>1]
out['client']=dict(rows=rows,new952=[dict(op952=n,size=r[952]['sizes'][n]) for n in sorted(set(r[952]['sizes'])-used)],duplicates=dups)
# ---------- server -> client packets
def server(p):
    t=json.load(open(p)); t.sort(key=lambda x:x['count']); return t[1]
T={950:server('t950.json'),952:server('t952.json')}
I={b:ps.Image(f'{C}/{b}/win64/original/rs2client.exe') for b in (950,952)}
B={b:ps.bindings(I[b],T[b]) for b in (950,952)}
SZ={b:{p['opcode']:p['size'] for p in T[b]['packets']} for b in (950,952)}
ordr={b:sorted(B[b],key=lambda op:B[b][op]['site']) for b in (950,952)}
sm=difflib.SequenceMatcher(None,[SZ[950][o] for o in ordr[950]],[SZ[952][o] for o in ordr[952]],autojunk=False)
bo={}
for blk in sm.get_matching_blocks():
    for i in range(blk.size): bo[ordr[950][blk.a+i]]=(ordr[952][blk.b+i],blk.size)
ssim={x['op950']:x for x in json.load(open('salign.json'))['rows']}
rows=[]
for o in sorted(SZ[950]):
    a=bo.get(o); s=ssim.get(o)
    n_ord,blk=(a if a else (None,0))
    n_sim=s['op952'] if s and s['confidence']=='high' else None
    if n_ord is not None and blk>=3: n,conf,ev=n_ord,'high',f'handler binding order (run {blk})'+(' + identical parser' if n_sim==n_ord else '')
    elif n_sim is not None: n,conf,ev=n_sim,'high','identical parser'
    elif n_ord is not None: n,conf,ev=n_ord,'medium',f'binding order (short run {blk})'
    else: n,conf,ev=None,'unresolved','not bound through a handler vtable'
    rows.append(dict(op950=o,size=SZ[950][o],op952=n,confidence=conf,evidence=ev))
used={x['op952'] for x in rows if x['op952'] is not None}
dups=[k for k,v in collections.Counter(x['op952'] for x in rows if x['op952'] is not None).items() if v>1]
out['server']=dict(rows=rows,new952=[dict(op952=n,size=SZ[952][n]) for n in sorted(set(SZ[952])-used)],duplicates=dups)
json.dump(out,open('mapping_950_to_952.json','w'),indent=1)
for side in out:
    print(side, collections.Counter(x['confidence'] for x in out[side]['rows']), 'new/unmatched 952:',len(out[side]['new952']),'dups',out[side]['duplicates'])
    for x in out[side]['rows']:
        if x['confidence'] in ('conflict','unresolved','medium'): print('   ',x)

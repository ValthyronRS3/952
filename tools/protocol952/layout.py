import json, re, pickle, difflib, collections
import prot_server as ps
C='/mnt/user-data/uploads/ValthyronRS3/OpenNXT/data/clients'
m=json.load(open('mapping_950_to_952.json'))
I={b:ps.Image(f'{C}/{b}/win64/original/rs2client.exe') for b in (950,952)}
def server(p):
    t=json.load(open(p)); t.sort(key=lambda x:x['count']); return t[1]
B={b:ps.bindings(I[b],server(f't{b}.json')) for b in (950,952)}
tokcache={}
def tok(b,f):
    k=(b,f)
    if k not in tokcache: tokcache[k]=ps.tokens(I[b],f)
    return tokcache[k]
def sim(x,y):
    if not x or not y: return None
    return difflib.SequenceMatcher(None,x,y,autojunk=False).ratio()
# server packets: compare parsers
srv={}
for r in m['server']['rows']:
    o,n=r['op950'],r['op952']
    if n is None or o not in B[950] or n not in B[952]: srv[o]=None; continue
    srv[o]=sim(tok(950,I[950].func(B[950][o]['parser'])),tok(952,I[952].func(B[952][n]['parser'])))
# client packets: compare sender functions (functions referencing only few descriptors)
cr=pickle.load(open('client_refs.pkl','rb'))
def senders(b,o):
    fs=set()
    for a,mn,ops,fo in cr[b]['refs'][o]:
        f=I[b].func(a)
        if f and f[1]-f[0]<0x3000: fs.add(f)
    return fs
cli={}
for r in m['client']['rows']:
    o,n=r['op950'],r['op952']
    if n is None: cli[o]=None; continue
    best=None
    for f in senders(950,o):
        for g in senders(952,n):
            s=sim(tok(950,f),tok(952,g))
            if s is not None and (best is None or s>best): best=s
    cli[o]=best
json.dump({'server':srv,'client':cli},open('layout.json','w'))
print('server identical',sum(1 for v in srv.values() if v==1.0),'of',len(srv))
print('client identical',sum(1 for v in cli.values() if v==1.0),'of',len(cli))

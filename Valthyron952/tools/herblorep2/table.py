import json,collections,re
rows=json.load(open('recipe-0.json'))['bucket']+json.load(open('recipe-500.json'))['bucket']
names={}
for l in open('list2.txt',encoding='latin-1'):
    p=l.rstrip('\n').split('\t')
    if p[0]=='REC': names[int(p[1])]=(p[2],int(p[3].split('=')[1]))
itemname={}
for l in open('C:/Users/developer/Desktop/950RevTest/dumps/items.txt',encoding='utf-8',errors='replace'):
    if l.startswith('#'):continue
    p=l.rstrip('\n').split('\t')
    if len(p)>=2 and p[0].isdigit(): itemname[int(p[0])]=p[1]
tsv={}
for l in open('C:/Users/developer/Desktop/950RevTest/temp/skills11p2/wt/herblore/resources/native950/herblore-recipes-950.tsv',encoding='latin-1'):
    if l.startswith('#') or not l.strip():continue
    p=l.rstrip('\r\n').split('\t')
    tsv.setdefault(int(p[0]),[]).append((int(p[3]),int(p[4]),int(p[7]),float(p[8])))
over={7662:50.0,51048:1243.0,51049:1243.0,51050:1243.0}
batch={48967:120,49016:120,49041:120}
adm=collections.defaultdict(list)
for rec,rs in tsv.items():
    out=names.get(rec,(None,rec))[1]
    for pick,oc,lvl,xp in rs:
        n=itemname.get(out,'?').lower()
        adm[n].append((rec,batch.get(rec,lvl),over.get(rec,xp)))
out=[]
for r in rows:
    j=json.loads(r['production_json'])
    sk=[s for s in j.get('skills',[]) if s['name']=='Herblore']
    if not sk: continue
    name=j['outputs'][0]['name'] if j.get('outputs') else r['page_name']
    lvl=sk[0]['level']; xp=sk[0]['experience']
    mats='; '.join(m['name']+' x'+str(m.get('quantity','')) for m in j.get('materials',[]))
    status=''
    cands=adm.get(name.lower(),[])
    for rec,l,x in cands:
        try:
            if str(l)==str(lvl) and abs(x-float(xp))<0.01: status='ADMITTED %d'%rec;break
        except: pass
    out.append([r['page_name_sub'],name,str(lvl),str(xp),mats,j.get('quest',''),status])
for o in out:
    if not o[6]: print('\t'.join(o))
print(sum(1 for o in out if o[6]),'admitted of',len(out))
json.dump(out,open('table.json','w'))

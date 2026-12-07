import json,collections
rows=json.load(open('recipe-0.json'))['bucket']+json.load(open('recipe-500.json'))['bucket']
adm=collections.defaultdict(list)
for l in open('list.txt',encoding='latin-1'):
    p=l.rstrip('\n').split('\t')
    if p[0]=='ADM': adm[p[2].lower()].append((int(p[3]),float(p[4]),p[5]))
wiki=[]
for r in rows:
    j=json.loads(r['production_json'])
    sk=[s for s in j.get('skills',[]) if s['name']=='Herblore']
    if not sk: continue
    outs=j['outputs']
    name=outs[0]['name'] if outs else r['page_name']
    try: lvl=int(sk[0]['level'])
    except: lvl=sk[0]['level']
    try: xp=float(sk[0]['experience'])
    except: xp=sk[0]['experience']
    mats='; '.join(m['name']+' x'+str(m.get('quantity','')) for m in j.get('materials',[]))
    wiki.append((name,lvl,xp,mats,j.get('quest',''),r['page_name_sub']))
miss=[];ok=0;diff=[]
for w in wiki:
    a=adm.get(w[0].lower())
    if not a: miss.append(w);continue
    if any(x[0]==w[1] and abs(x[1]-(w[2] if isinstance(w[2],float) else -1))<0.01 for x in a): ok+=1
    else: diff.append((w,a))
print('wiki',len(wiki),'matched',ok,'diff',len(diff),'missing',len(miss))
for w,a in diff: print('DIFF',w[:4],'| ADM',[(x[0],x[1]) for x in a])
for w in sorted(miss,key=lambda w:str(w[1])): print('MISS',w)
wn=set(w[0].lower() for w in wiki)
print('--- admitted not on wiki')
for n,a in adm.items():
    if n not in wn: print('EXTRA',n,a[:2])

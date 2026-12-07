import json,collections,sys
names=collections.defaultdict(list); idname={}
for line in open('../../dumps/items.txt',encoding='utf-8'):
    if line.startswith('#'):continue
    p=line.rstrip('\n').split('\t')
    if len(p)<2 or not p[0].isdigit():continue
    i=int(p[0]);names[p[1].lower()].append(i);idname[i]=p[1]
crops={}
for line in open('repo/resources/native950/farming-crops-950.tsv'):
    if line.startswith('#'):continue
    r=line.rstrip('\n').split('\t');crops[int(r[0])]=r
b=json.load(open('data/seedbucket.json'))['bucket']
seen=set()
def num(x):
    try:return float(x)
    except:return None
out=[]
for r in sorted(b,key=lambda r:(r.get('level') or 0)):
    ids=names.get(r['seed'].lower(),[])
    sid=next((i for i in ids if i in crops),None)
    tag=' '.join(r.get('patch',[]))
    if sid is None:
        out.append(f"MISSING  lvl{r.get('level')} {r['seed']} ids={ids[:3]} patch={tag} plant={r.get('plant_experience')} harv={r.get('harvest_experience')} check={r.get('check_experience')}")
        continue
    seen.add(sid);c=crops[sid];diffs=[]
    def cmp(label,ours,theirs):
        if theirs is None:return
        if isinstance(theirs,str):
            t=num(theirs)
            if t is None: diffs.append(f"{label}: ours={ours} wiki={theirs!r}");return
            theirs=t
        if abs(float(ours)-float(theirs))>1e-6:diffs.append(f"{label}: ours={ours} wiki={theirs}")
    cmp('level',c[2],r.get('level'));cmp('plantXp',c[4],r.get('plant_experience'));cmp('harvestXp',c[5],r.get('harvest_experience'))
    cmp('checkXp',c[11],r.get('check_experience'));cmp('seeds',c[7],r.get('seed_amount'));cmp('cycles',c[9],r.get('cycle'));cmp('cycleMin',c[10],r.get('cycle_length'))
    if r.get('regrow') not in (None,-1):cmp('regrow',c[16],r.get('regrow'))
    if r.get('max_harvest_action'):cmp('maxPicks',c[14],r.get('max_harvest_action'))
    if r.get('yield_per_harvest'):cmp('yieldPer',c[15],r.get('yield_per_harvest'))
    if r.get('harvest_life') and c[12]=='0':diffs.append(f"harvest_life={r['harvest_life']} but ours no lives")
    crop=json.loads(r.get('crop_json') or '[]');cn=[x.get('name') for x in crop]
    prod=idname.get(int(c[3]),'-') if c[3]!='0' else 'XP'
    if cn and prod.lower()!=cn[0].lower():diffs.append(f"produce ours={prod} wiki={cn}")
    pj=json.loads(r.get('protections_json') or '[]');pays=[(x.get('name'),x.get('amount')) for x in pj if x.get('type')=='payment']
    ourpay=c[20]
    if ourpay!='-':i,a=ourpay.split(':');ourpay=f"{idname.get(int(i))} x{a}"
    if pays and (ourpay=='-' or pays[0][0].lower()!=ourpay.split(' x')[0].lower() or str(pays[0][1])!=ourpay.split(' x')[1]):diffs.append(f"pay ours={ourpay} wiki={pays}")
    if not pays and ourpay!='-':diffs.append(f"pay ours={ourpay} wiki=none")
    if r.get('regrow_notes'):diffs.append('regrow_notes='+r['regrow_notes'])
    out.append(("DIFF " if diffs else "OK   ")+f"{sid} {r['seed']} ({tag})"+("\n      "+"\n      ".join(diffs) if diffs else ""))
for sid in crops:
    if sid not in seen:out.append(f"NOTINBUCKET {sid} {idname.get(sid)}")
print("\n".join(out))

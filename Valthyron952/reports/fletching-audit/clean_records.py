import re,sys
rows=[]
for line in open(sys.argv[1],encoding='utf-8',errors='replace'):
    if not line.startswith('REC '): continue
    m=re.match(r"REC (\d+) '(.*?)' -> (\d+) '(.*?)' lvl=(\d+) qty=(\d+) xp=([-\d.]+) rewardType=(\d+) sec2641=(\d+) sec2698=(\d+) in=\[(.*?)\] alt=\[(.*?)\] tools=\[(.*?)\] other=\[(.*?)\] opts=(\[.*?\]) stack=(\w+)",line)
    if not m: print('UNPARSED',line[:80]); continue
    id,name,out,oname,lvl,qty,xp,rt,s41,s98,ins,alt,tools,other,opts,stack=m.groups()
    rows.append(dict(id=int(id),name=name,out=int(out),oname=oname,lvl=int(lvl),qty=int(qty),xp=float(xp),s41=int(s41),ins=ins.strip(),alt=alt.strip(),tools=tools.strip(),other=other.strip(),opts=opts))
# dedupe noted variants: same name+out+lvl+qty+ins and id>first -> drop
seen={};clean=[]
for r in rows:
    k=(r['name'],r['out'],r['lvl'],r['qty'],r['ins'],r['other'])
    if k in seen: continue
    seen[k]=r['id'];clean.append(r)
dung=set()
for line in open(sys.argv[2],encoding='utf-8',errors='replace'):
    m=re.match(r'REC (\d+) ',line)
    if m: dung.add(int(m.group(1)))
main=[r for r in clean if r['id'] not in dung]
cur=set()
for line in open(sys.argv[3],encoding='utf-8',errors='replace'):
    for m in re.finditer(r"out=\[(\d+)x(\d+)'",line): cur.add(int(m.group(2)))
print('raw',len(rows),'clean',len(clean),'main',len(main),'dung',len(dung))
gate=lambda o:(re.search(r'2646=(\d+)',o).group(1) if '2646=' in o else '')
for r in main:
    peritem='2686=' in r['other']
    g=re.search(r'2641=(\d+)',r['other']); g=g.group(1)+'/'+gate(r['other']) if g else ''
    batch=r['xp']*(r['qty'] if peritem else 1)
    status='HAVE' if r['out'] in cur else 'MISSING'
    print(f"{status}\t{r['id']}\t{r['name']}\t->{r['out']} {r['oname']}\tlvl={r['lvl']}\tqty={r['qty']}\txp={r['xp']}{'/item' if peritem else '/batch'}\tbatch={batch:g}\tgate={g}\tin=[{r['ins']}]\talt=[{r['alt'][:60]}]\ttools=[{r['tools']}]")

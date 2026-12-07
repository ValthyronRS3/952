import re,csv
wt=r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\cooking"
src=open(wt+r"\content\com\rs\game\player\actions\Cooking.java",encoding="latin-1").read()
rows=re.findall(r'(\w+)\(new Item\((\d+)(?:, 1)?\), (\d+), (\d+), (\d+), new Item\((-?\d+), 1\), new Item\((\d+), 1\), (\w+), (\w+), (\w+)\)',src)
names={}
for line in open(r"C:\Users\developer\Desktop\950RevTest\dumps\items.txt",encoding="utf-8",errors="replace"):
    p=line.rstrip("\n").split("\t")
    if len(p)>1 and p[0].isdigit(): names[int(p[0])]=p[1]
cache={}
for line in open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\out\cooking-probe-src\items-cat16.txt",encoding="utf-8",errors="replace"):
    p=line.rstrip("\n").split("\t")
    if len(p)<5 or not p[0].isdigit(): continue
    kv=dict(x.split("=") for x in p[4].split() if "=" in x)
    cache[int(p[0])]=kv
wiki={}
for r in csv.DictReader(open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\out\cooking-probe-src\infobox.tsv",encoding="utf-8"),delimiter="\t"):
    if r["skill"]!="Cooking" or not r["lvl"]: continue
    key=r["page"].replace("_"," ")
    if key not in wiki: wiki[key]=r
alias={"Cooked slimy eel":"Slimy eel","Cooked oomlie wrap":"Cooked oomlie wrap","Roast rabbit":"Roast rabbit","Roast bird meat":"Roast bird meat","Roast beast meat":"Roast beast meat","Cooked karambwan":"Cooked karambwan","Thin snail meat":"Thin snail","Lean snail meat":"Lean snail","Fat snail meat":"Fat snail","Rocktail soup":"Rocktail soup","Ugthanki meat":"Ugthanki meat","Baron shark":"Baron shark"}
print("| Cookables row | raw id | product id (name) | current lvl / burn-stop / XP | wiki lvl / XP / no-burn range / gauntlets / fire | cache 2645 lvl / 2697 XP | flags |")
print("|---|---|---|---|---|---|---|")
for name,raw,lvl,burn,xp,burnt,prod,spit,fire,station in rows:
    prod=int(prod); pn=names.get(prod,"?")
    w=wiki.get(alias.get(pn,pn))
    wcol="(no infobox cached)" if not w else f"{w['lvl']} / {w['xp']} / {w['noburn(range)'] or '-'} / {w['gauntlets'] or '-'} / {w['fireburn'] or '-'}"
    c=cache.get(prod)
    ccol="(none)" if not c else f"{c.get('2645','?')} / {int(c.get('2697','0'))/10 if c.get('2697') else '?'}"
    flags=[]
    if c and c.get('2641'): flags.append("cache secondary req 2641="+c['2641']+"/2646="+c.get('2646','?'))
    if spit=="true": flags.append("spit")
    if fire=="true": flags.append("fireOnly")
    if station=="true": flags.append("cookingStation")
    print(f"| {name} | {raw} {names.get(int(raw),'?')} | {prod} {pn} (burnt {burnt} {names.get(int(burnt),'-') if int(burnt)>0 else '-'}) | {lvl} / {burn} / {xp} | {wcol} | {ccol} | {', '.join(flags)} |")

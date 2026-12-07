import re,os,glob
d=r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\cooking"
rows=[]
for f in sorted(glob.glob(os.path.join(d,"*.wikitext"))):
    s=open(f,encoding="utf-8",errors="replace").read()
    title=os.path.basename(f)[:-9]
    for m in re.finditer(r'\{\{Infobox Recipe(.*?)\n\}\}',s,re.S):
        body=m.group(1)
        kv={}
        for line in body.split("\n|"):
            line=line.strip().lstrip("|")
            if "=" in line:
                k,v=line.split("=",1); kv[k.strip()]=v.strip()
        def g(k): return kv.get(k,"")
        mats=[]
        for i in range(1,13):
            if g("mat%d"%i): mats.append(("%s"%g("mat%dquantity"%i) or "1")+"x "+g("mat%d"%i))
        outs=[g("output%d"%i)+("("+g("output%dquantity"%i)+")" if g("output%dquantity"%i) else "") for i in range(1,4) if g("output%d"%i)]
        rows.append([title,g("skill1"),g("skill1lvl"),g("skill1exp"),g("noburnlevel"),g("gauntlets"),g("fireburn"),g("firegaunt"),g("ticks"),g("facility"),g("members"),"; ".join(mats),"; ".join(outs),g("output1alt"),g("skill2"),g("skill2lvl"),g("quest"),g("tool1")])
print("\t".join(["page","skill","lvl","xp","noburn(range)","gauntlets","fireburn","firegaunt","ticks","facility","members","materials","outputs","alt","skill2","skill2lvl","quest","tool1"]))
for r in rows: print("\t".join(r))

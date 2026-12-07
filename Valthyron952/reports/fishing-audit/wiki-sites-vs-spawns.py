import re,os,json,glob,collections
W=r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\fishing"
pages={"NetBait":"Fishing_spot_(small_fishing_net,_bait)","LureBait":"Fishing_spot_(lure,_bait)","CageHarpoon":"Fishing_spot_(cage,_harpoon)","NetHarpoon":"Fishing_spot_(big_fishing_net,_harpoon)","Crayfish":"Fishing_spot_(crayfish)","Barbarian":"Fishing_spot_(Otto_s_Grotto)","Piscatoris":"Fishing_spot_(Piscatoris_Fishing_Colony)","HolyLake":"Fishing_spot_(Holy_Lake)","Menaphos":"Fishing_spot_(Menaphos)","Karambwan":"Fishing_spot_(Karambwan)","FrogEel":"Fishing_spot_(frog_spawn,_eels)","Cavefish":"Cavefish_shoal","Rocktail":"Rocktail_shoal","Meiyerditch":"Fishing_spot_(Meiyerditch_Dungeon)","LavaEel":"Fishing_spot_(lava_eels)","SlimyEel":"Fishing_spot_(slimy_eels)","Minnow":"Minnow_(fishing_spot)","Sailfish":"Sailfish_(fishing_spot)","GreenJelly":"Green_blubber_jellyfish_(fishing_spot)","BlueJelly":"Blue_blubber_jellyfish_(fishing_spot)","MinnowShoal":"Minnow_shoal","Hemenster":"Fishing_spot_(Hemenster)"}
wiki=[]
for typ,p in pages.items():
    f=os.path.join(W,p+".wikitext")
    if not os.path.exists(f): print("missing",p); continue
    txt=open(f,encoding='utf-8').read()
    for m in re.finditer(r"\{\{FishingSpotLocLine(.*?)\n\}\}",txt,re.S):
        b=m.group(1)
        loc=re.search(r"\|loc\s*=\s*(.*)",b); loc=re.sub(r"\[\[([^|\]]*\|)?([^\]]*)\]\]",r"\2",loc.group(1).strip()) if loc else "?"
        req=re.search(r"\|requirements\s*=\s*(.*)",b); req=req.group(1).strip() if req else ""
        pts=[(int(x),int(y)) for x,y in re.findall(r"x:(\d+),y:(\d+)",b)]
        wiki.append((typ,loc,req,pts))
sp=json.load(open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\fishing\data\npcs\spawns.json"))
opts={}
for line in open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\out\fishing-probe-src\probe-out.tsv",encoding='utf-8',errors='replace'):
    if line.startswith("NPC\t"):
        c=line.rstrip("\n").split("\t"); opts[int(c[1])]=(c[2],c[5],c[6])
spawns=[(e['npcId'],e['location']['x'],e['location']['y'],e['location']['z']) for e in sp if e['npcId'] in opts]
def near(pts,s,r=12):
    return any(abs(s[1]-x)<=r and abs(s[2]-y)<=r for x,y in pts)
print("== WIKI SITES vs spawns.json (spot NPC rows within 12 tiles)")
for typ,loc,req,pts in wiki:
    hits=sorted(set((s[0],opts[s[0]][1],opts[s[0]][2]) for s in spawns if pts and near(pts,s)))
    print(f"{typ}\t{loc}\t{req[:40]}\tpts={pts[:4]}{'...' if len(pts)>4 else ''}\tspawned={hits}")
print("== spawn rows of spot NPCs not near any wiki site")
allpts=[p for w in wiki for p in w[3]]
for s in spawns:
    if not near(allpts,s,20): print(s,opts[s[0]])

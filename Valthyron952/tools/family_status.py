import re, collections, json

DUMP = r"C:\Users\developer\Desktop\950RevTest\dumps\npcs.txt"
SPAWNS = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\slayer\data\npcs\spawns.json"
CATS = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\out\slayer-probe\slayer-categories.tsv"
SRC = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\slayer\content\com\rs\game\player\actions\slayer\SlayerTaskData.java"
NAT = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\slayer\game\com\rs\game\player\client\Native950Slayer.java"

names = collections.defaultdict(list)
for l in open(DUMP, encoding="utf-8", errors="replace"):
    if l.startswith("#"):
        continue
    p = l.rstrip("\n").split("\t")
    if len(p) < 2:
        continue
    try:
        i = int(p[0])
    except ValueError:
        continue
    names[p[1].strip().lower()].append(i)

spawn = collections.Counter()
for e in json.load(open(SPAWNS, encoding="utf-8")):
    spawn[e["npcId"]] += 1

prof, hp = {}, {}
for l in open(CATS, encoding="utf-8"):
    p = l.rstrip("\n").split("\t")
    if p[0] == "npcId":
        continue
    prof[int(p[0])] = (p[6] == "true")
    hp[int(p[0])] = p[8]

nat = open(NAT, encoding="utf-8", errors="replace").read()
blk = nat[nat.index("static boolean baselineTask"):]
blk = blk[:blk.index("return false;")]
excluded = set(re.findall(r"case ([A-Z_]+):", blk))


def quoted(line):
    out, cur, inq, esc = [], [], False, False
    for ch in line:
        if esc:
            cur.append(ch)
            esc = False
            continue
        if ch == "\\":
            if inq:
                esc = True
            continue
        if ch == '"':
            if inq:
                out.append("".join(cur))
                cur = []
                inq = False
            else:
                inq = True
            continue
        if inq:
            cur.append(ch)
    return out


src = open(SRC, encoding="utf-8", errors="replace").read()
lines = [l for l in src.split("\n") if re.match(r"^    [A-Z_]+\(new TaskSet", l)]
assignable, blocked_by_filter, unpopulated = [], [], []
for l in lines:
    nm = re.match(r"^    ([A-Z_]+)\(", l).group(1)
    req = re.search(r"\}, (\d+), ", l)
    req = req.group(1) if req else "?"
    live = []
    for m in quoted(l)[1:]:
        for i in names.get(m.lower(), []):
            if spawn[i] > 0 and prof.get(i):
                live.append((m, i, hp.get(i)))
    if not live:
        unpopulated.append((nm, req))
    elif nm in excluded:
        blocked_by_filter.append((nm, req, live[0]))
    else:
        assignable.append((nm, req, live[0]))

print("baselineTask() explicitly excludes %d families: %s" % (len(excluded), ", ".join(sorted(excluded))))
print()
print("A) ASSIGNABLE TODAY (%d families) - name, slayerReq, first live npc, engineHp, currentBaseXp=hp/10" % len(assignable))
for nm, req, (m, i, h) in sorted(assignable):
    print("   %-24s req=%-3s %-28s id=%-6d hp=%-6s xp=%s" % (nm, req, m, i, h, int(h) // 10 if h else "?"))
print()
print("B) PLAYABLE BUT SUPPRESSED by baselineTask() (%d families)" % len(blocked_by_filter))
for nm, req, (m, i, h) in sorted(blocked_by_filter):
    print("   %-24s req=%-3s %-28s id=%-6d hp=%-6s xp=%s" % (nm, req, m, i, h, int(h) // 10 if h else "?"))
print()
print("C) NO LIVE SPAWNED+MELEE-ELIGIBLE NPC (%d families)" % len(unpopulated))
print("   " + ", ".join("%s(%s)" % (n, r) for n, r in sorted(unpopulated)))

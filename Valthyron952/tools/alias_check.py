import re, collections, json, io

DUMP = r"C:\Users\developer\Desktop\950RevTest\dumps\npcs.txt"
SPAWNS = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\slayer\data\npcs\spawns.json"
CATS = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\out\slayer-probe\slayer-categories.tsv"
SRC = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\slayer\content\com\rs\game\player\actions\slayer\SlayerTaskData.java"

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

prof = {}
for l in open(CATS, encoding="utf-8"):
    p = l.rstrip("\n").split("\t")
    if p[0] == "npcId":
        continue
    prof[int(p[0])] = (p[6] == "true")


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
miss = []
ok = 0
tot = 0
playable = 0
fam = {}
for l in lines:
    nm = re.match(r"^    ([A-Z_]+)\(", l).group(1)
    strs = quoted(l)
    mons = strs[1:] if len(strs) > 1 else []
    fam[nm] = mons
    for m in mons:
        tot += 1
        key = m.lower()
        if key in names:
            ok += 1
            if any(spawn[i] > 0 and prof.get(i) for i in names[key]):
                playable += 1
        else:
            miss.append((nm, m))

print("SlayerTaskData families parsed: %d" % len(fam))
print("monster aliases: %d total; %d resolve to a 950 cache NPC name; %d of those have a spawned+melee-eligible id; %d DO NOT resolve" % (tot, ok, playable, len(miss)))
for n, m in miss:
    print("  %-26s alias '%s' -- no 950 cache NPC has that exact name" % (n, m))

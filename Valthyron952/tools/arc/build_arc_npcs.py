"""Build resources/native950/arc/arc-npcs-950.tsv from the RS3 wiki map pins of the Arc (bucket 'coordinates',
mapid 28, x 3600..4600 / y 1300..2500, saved in wiki-arc-pins-mapid28.json on 27 Sep 2026).

The wiki draws the Arc in its world map 28 section 0 frame: game tile = pin + (-1984, +9664) (verified against the
950 cache: bamboo 104007, bank chest 104002, grill 104003 and mushroom cluster pins land on the exact cache objects).

Identity: the pin's NPC id when it names a displayable definition; a multi-NPC parent (varbit-driven, no name) is
replaced by the child the client draws for varbit value 0 or by the named child the wiki page is about (listed in
CHILD below, each checked by name in dumps/npcs.txt). Quest/miniquest-instance NPCs are left out (QUEST below).
Wander radius: 5 for monsters (Attack option), 3 for islanders/villagers/tortles, 0 for everything else."""
import json, re, os, collections
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
DUMPS = r"C:\Users\developer\Desktop\950RevTest\dumps\npcs.txt"
names = {}
for line in open(DUMPS, encoding='utf-8'):
    if line.startswith('#'): continue
    c = line.rstrip('\n').split('\t')
    if len(c) >= 2 and c[0].isdigit(): names[int(c[0])] = c[1]
DX, DY = -1984, 9664
# parent -> child drawn (verified names below)
CHILD = {22966: 22942, 22967: 22946, 22968: 22946, 23457: 23465, 23458: 23466, 23459: 23467, 23460: 23468,
         23461: 23469, 23462: 23470, 23463: 23471, 23464: 23472, 23486: 23549}
# pages whose NPC is a miniquest/quest-instance actor or scenery-only, not a standing Arc resident
QUEST = {"Yuehanxun the Dealer", "Cap'n Ekahi", "Cyclops labourer", "Captain Cora", "Jiangshi", "The Architect",
         "Sea Witch Kaula", "Madame Shih", "Name", "Tortle (Curse of the Black Stone)",
         "Skulls pirate", "Skulls mercenary (Ghosts from the Past)", "Port staff"}
# pages without an NPC id in the pin: (page) -> id, checked by name
NOID = {"Zhuka (bamboo merchant)": 22981, "Titchy Tinamou": 23545}
rows = json.load(open(os.path.join(HERE, 'wiki-arc-pins-mapid28.json')))
extra = []
for r in rows:
    if r['type'] == 'generic' and r['page_name'] in ('Sotapanna', 'Sakadagami', 'Anagami', 'Pekin', 'Undead pekin', 'Salty crabletine'):
        m = re.search(r"NPC ID&#58; *(\d+)", r['title'])
        if m: extra.append((int(m.group(1)), r))
out = []
def island(x, y):
    if y < 5000: return 'portsarim'
    if x < 1900 and y > 11880: return 'tuaileit'
    if x < 1930: return 'waiko'
    if y > 11740: return 'whalesmaw'
    if x < 2160 and y < 11380: return 'aminishi'
    if x > 2400: return 'goshima'
    if y < 11260 and x > 2230: return 'cyclosis'
    return 'turtles'
def add(npc, r):
    for x, y in zip(r['x'], r['y']):
        gx, gy = int(x) + DX, int(y) + DY
        out.append((npc, gx, gy, r['plane'], r['page_name']))
for r in rows:
    if r['type'] != 'npc' or r['page_name'] in QUEST: continue
    m = re.search(r"NPC ID'*: *([\d, ]+)", r['title'])
    if m: npc = int(m.group(1).split(',')[0])
    elif r['page_name'] in NOID: npc = NOID[r['page_name']]
    else: continue
    npc = CHILD.get(npc, npc)
    add(npc, r)
for npc, r in extra: add(npc, r)
# PASS 2 (big8p2 arc): Odd Billy is the Arc's bird fancier (Birds of the Arc, Iago), not a quest actor, and two birds are
# pinned as generic markers without an NPC id - the Cyclosis Cockatiel and the Waiko Warbler (checked by name).
GENERIC_BIRDS = {"Cyclosis Cockatiel": 23540, "Waiko Warbler": 23550}
for r in rows:
    if r['type'] == 'generic' and r['page_name'] in GENERIC_BIRDS: add(GENERIC_BIRDS[r['page_name']], r)

# Fishing spots: the wiki pins them as generic markers on "Fishing spot (Waiko)" (npcid 23132, Bait) and
# "Fishing spot (Whale's Maw)" (npcid 23133,23134, Net). The page does not say which Whale's Maw id stands where:
# the western group gets 23133 and the eastern (deposit box) group 23134 - both carry the same [Net] menu.
for r in rows:
    if r['type'] == 'generic' and r['page_name'] == 'Fishing spot (Waiko)': add(23132, r)
    if r['type'] == 'generic' and r['page_name'] == "Fishing spot (Whale's Maw)":
        add(23133 if r['x'][0] < 4020 else 23134, r)
# Port Sarim: Quartermaster Gully (22942, "Travel") stands at the Mister Gully / Quartermaster Gully pin 3054,3247
# (surface frame, the same page's own mapid 28 pin); retail draws him through the multi-NPC 22940 (varbit 33059 = 3).
out.append((22942, 3054, 3247, 0, 'Quartermaster Gully'))
seen = set(); final = []
for npc, x, y, p, page in out:
    key = (npc, x, y, p)
    if key in seen: continue
    seen.add(key)
    name = names.get(npc)
    if npc == 8954: continue  # Curse of the Black Stone quest tortle (multi-NPC 8954 -> 22520/8959)
    if not name or name == 'null' or name.startswith('<'): raise SystemExit('unnamed id %d (%s)' % (npc, page))
    final.append((npc, x, y, p, name, page))
def wander(name, npc):
    if name in ('Sotapanna', 'Sakadagami', 'Anagami', 'Pekin', 'Undead pekin'): return 5
    if name in ('Waiko islander', "Whale's Maw islander", 'Villager', 'Tortle', 'Gnome colonist', 'Cyclops'): return 3
    return 0
final.sort(key=lambda t: (island(t[1], t[2]), t[4], t[1], t[2]))
with open(os.path.join(ROOT, 'resources', 'native950', 'arc', 'arc-npcs-950.tsv'), 'w', encoding='utf-8', newline='\n') as f:
    f.write('# The Arc NPC population for revision 950 (big8 arc pass, 27 Sep 2026).\n')
    f.write('# GENERATED by tools/arc/build_arc_npcs.py from the RS3 wiki map pins (mapid 28, game = pin + (-1984,+9664)).\n')
    f.write('# Every id is SHA-256 pinned in arc-npcs-950.properties (tools/arc/ArcPinGenerator.java) and name-checked at load.\n')
    f.write('# npcId\tx\ty\tplane\twander\tcacheName\tisland\twikiPage\n')
    for npc, x, y, p, name, page in final:
        f.write('%d\t%d\t%d\t%d\t%d\t%s\t%s\t%s\n' % (npc, x, y, p, wander(name, npc), name, island(x, y), page))
print(len(final), 'rows', collections.Counter(island(t[1], t[2]) for t in final))
print(collections.Counter(t[4] for t in final).most_common())

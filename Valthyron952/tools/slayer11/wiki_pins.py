"""SKILLS11 slayer: map pins (LocLine / NPC map 'npcid:N,x:X,y:Y[,plane:P]') for creature ids, read from the
RS3 wiki page(s) whose {{Infobox Monster}} lists the id. Prints: id, x, y, plane, mapID, page, loc.
Usage: python tools/slayer11/wiki_pins.py <bucket.json> id[,id...]"""
import json, re, subprocess, sys, urllib.parse
rows = json.load(open(sys.argv[1], encoding="utf-8"))
want = set(int(x) for x in sys.argv[2].split(","))
pages = {}
for r in rows:
    for i in r.get("id") or []:
        if i in want: pages.setdefault(r["page_name"], set()).add(i)
PIN = re.compile(r"npcid:(\d+),x:(\d+),y:(\d+)(?:,plane:(\d))?")
for page, ids in sorted(pages.items()):
    text = subprocess.run(["curl", "-sL", "https://runescape.wiki/w/" + urllib.parse.quote(page.replace(" ", "_")) + "?action=raw"],
                          capture_output=True, text=True, encoding="utf-8").stdout
    for block in re.split(r"\{\{(?=LocLine|NPC map|Map)", text):
        loc = re.search(r"\|\s*loc\s*=\s*([^\n|]*)", block)
        mapid = re.search(r"\|\s*mapID\s*=\s*(-?\d+)", block)
        plane_default = re.search(r"\|\s*plane\s*=\s*(\d)", block)
        for m in PIN.finditer(block):
            nid = int(m.group(1))
            print("PIN\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s" % (nid, m.group(2), m.group(3),
                  m.group(4) or (plane_default.group(1) if plane_default else "0"),
                  mapid.group(1) if mapid else "", page, loc.group(1).strip() if loc else "",
                  "listed" if nid in ids else "other-id"))

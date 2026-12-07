"""SKILLS11P2 magic pass-1 bug sweep: re-fetch spell pages (fresh, 29 Sep 2026) and compare level / XP / runes (incl. time
runes) with magic-spells-950.tsv + magic-books-950.tsv (+ the WIKI_XP overrides). Usage: python tools/magic_p2_sweep.py <names...>"""
import json, os, re, subprocess, sys, urllib.parse, urllib.request
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RUNES = ["Air", "Water", "Earth", "Fire", "Mind", "Body", "Chaos", "Death", "Blood", "Soul", "Astral", "Nature", "Cosmic", "Law", "Armadyl"]
WIKI_XP = {14825: 60, 14826: 60, 14828: 63, 14830: 65, 14834: 69, 14839: 74, 14840: 75, 14845: 78, 14851: 83, 39785: 83, 14853: 86,
           44703: 86, 14854: 87, 14855: 87, 44701: 89, 14859: 90, 14861: 90, 44704: 93, 51279: 97, 44702: 132, 14832: 67,
           14742: 17.5, 14754: 37, 14765: 59, 14772: 67, 14785: 78, 14797: 97, 14751: 31, 14770: 65, 14762: 53}

def rows():
    out = {}
    for f in ("magic-spells-950.tsv", "magic-books-950.tsv"):
        for line in open(os.path.join(ROOT, "resources", "native950", f), encoding="latin-1"):
            if not line or line[0] == "#" or not line[0].isdigit(): continue
            c = line.rstrip("\n").split("\t")
            runes = dict((RUNES[i], int(c[13 + i])) for i in range(15) if int(c[13 + i]) > 0)
            time = int(c[-2]) if f == "magic-books-950.tsv" else 0
            out[c[1].lower()] = dict(struct=int(c[0]), name=c[1], level=int(c[5]), xp=int(c[12]) / 10.0, runes=runes, time=time)
    return out

def fetch(title):
    url = "https://runescape.wiki/w/" + urllib.parse.quote(title.replace(" ", "_")) + "?action=raw"
    req = urllib.request.Request(url, headers={"User-Agent": "950RevTest-skills11p2/1.0 (local research)"})
    return urllib.request.urlopen(req, timeout=30).read().decode("utf-8")

def infobox(text):
    m = re.search(r"\{\{Infobox Spell(.*?)\n\}\}", text, re.S)
    body = m.group(1) if m else ""
    kv = {}
    for line in body.split("\n"):
        m2 = re.match(r"\|\s*([a-z0-9]+)\s*=\s*(.*)", line.strip())
        if m2: kv[m2.group(1)] = m2.group(2).strip()
    return kv

def main(names):
    table = rows(); bad = 0
    for name in names:
        r = table.get(name.lower())
        if not r: print("NOROW", name); continue
        kv = infobox(fetch(name))
        wiki_runes = {}
        for i in range(1, 7):
            rn = kv.get("rune%d" % i)
            if not rn: continue
            rn = rn.replace(" rune", "").strip()
            wiki_runes[rn] = int(kv.get("rune%dqty" % i, "1") or 1)
        time = wiki_runes.pop("Time", 0)
        mine = dict(r["runes"])
        xp = WIKI_XP.get(r["struct"], r["xp"])
        try: wxp = float(kv.get("exp", "nan"))
        except ValueError: wxp = kv.get("exp")
        ok = str(r["level"]) == kv.get("level") and mine == wiki_runes and time == r["time"] and (xp == wxp)
        bad += 0 if ok else 1
        print(("OK  " if ok else "DIFF"), name, "| ours L%s xp%s %s time%s | wiki L%s xp%s %s time%s" % (
            r["level"], xp, mine, r["time"], kv.get("level"), kv.get("exp"), wiki_runes, time))
    print("differences:", bad)

if __name__ == "__main__":
    main(sys.argv[1:])

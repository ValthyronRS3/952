"""big8 PASS 2 (arc): the Uncharted Isles inhabitants' drop tables, from the RS3 wiki pages' DropsLine rows.

Usage: python tools/arc/build_arc_inhabitant_drops.py <wiki-dir> <dumps/items.txt> <revids.tsv> > rows.tsv
Prints drops-950.tsv T/N/R lines (keys arc20..): ALWAYS rows for "Always", MAIN rows at the wiki's rarity, noted
quantities as the note id. Section templates (gem/rare drop table) carry no DropsLine rows and are not expanded.
Every item name resolves to the one un-noted 950 id of that name, or to the id in PREFER when the name is shared.
"""
import re
import sys
from fractions import Fraction

PAGES = [
    ("Crassian warrior (Uncharted Isles)", [23036]),
    ("Crassian scout (Uncharted Isles)", [23037]),
    ("Skulls mercenary (Uncharted Isles)", [23038, 23039, 23040]),
    ("Flying jellyfish", [23041]),
    ("Armoured zombie (Uncharted Isles)", [23042, 23043, 23044, 23045]),
    ("Zombie (Uncharted Isles)", [23046, 23047, 23048, 23049, 23050, 23051, 23052, 23053]),
    ("Skeleton (Uncharted Isles)", [23054, 23055, 23056]),
    ("Eastern soldier", [23057, 23058]),
    ("Tormented soul (Uncharted Isles)", [23059]),
    ("Scorpion (Uncharted Isles)", [23060]),
    ("Seasinger priestess", [23063, 23064]),
    ("Death Lotus rogue", [23065, 23066]),
    ("Gu ronin", [23067, 23068]),
]
# Shared names: the ordinary item (the Arc resources are the 37xxx/38xxx forms).
PREFER = {"bones": 526, "chimes": 37753, "bass": 365, "raw bass": 363, "vodka": 2015, "brandy": 2021, "whisky": 2017,
          "gin": 2019, "steel arrow": 886, "iron arrow": 884, "rune arrow": 892, "mithril arrow": 888, "adamant arrow": 890,
          "keg of beer": 3801, "fishing rod": 307, "amulet of defence": 1729, "amulet of magic": 1727, "amulet of power": 1731,
          "amulet of strength": 1725, "magic logs": 1513, "yew logs": 1515, "coins": 995, "driftwood": 37759,
          "sea shell": 38602, "seaweed": 401, "coconut": 5974, "big bones": 532, "grimy ranarr": 207, "raw shark": 383,
          "shark": 385, "swordfish": 373, "raw swordfish": 371, "lobster": 379, "raw lobster": 377, "tuna": 361,
          "raw tuna": 359, "monkfish": 7946, "raw monkfish": 7944, "barb-tail harpoon": 10129,
          "super attack (2)": 147, "super strength (2)": 159}


def load_items(path):
    by_name, noted = {}, {}
    for line in open(path, encoding="utf-8", errors="replace"):
        p = line.rstrip("\n").split("\t")
        if len(p) < 2 or not p[0].strip().isdigit():
            continue
        iid, name, extra = int(p[0]), p[1], p[2] if len(p) > 2 else ""
        m = re.search(r"noted; base=(\d+)", extra)
        if m:
            noted.setdefault(int(m.group(1)), iid)
            continue
        if "bound" in extra or "placeholder" in extra or "lent" in extra:
            continue
        by_name.setdefault(name.lower(), []).append(iid)
    return by_name, noted


def main():
    wiki, items_path, revs_path = sys.argv[1], sys.argv[2], sys.argv[3]
    by_name, noted = load_items(items_path)
    revs = {}
    for line in open(revs_path, encoding="utf-8"):
        t, r, ts = line.rstrip("\n").split("\t")
        revs[t] = (r, ts)
    out = ["# big8 PASS 2 (arc): the Uncharted Isles inhabitants, from the wiki pages' DropsLine tables (revids in the T rows;",
           "# tools/arc/build_arc_inhabitant_drops.py). Gem/rare drop table templates are not expanded."]
    problems = []
    for k, (page, npcs) in enumerate(PAGES):
        key = "arc%d" % (20 + k)
        text = open("%s/%s.wikitext" % (wiki, page.replace(" ", "_")), encoding="utf-8").read()
        drops = text[text.index("==Drops=="):]
        nxt = re.search(r"\n==[^=]", drops[10:])
        if nxt:
            drops = drops[:10 + nxt.start()]
        rev, ts = revs[page]
        out.append("T\t%s\t%s\t%s\t%s\t-\t1\t1\t0\t0.000000" % (key, page, rev, ts))
        for n in npcs:
            out.append("N\t%d\t%s\t0\t%s\t%s" % (n, key, page, page.split(" (")[0]))
        section = "other"
        for line in drops.split("\n"):
            h = re.match(r"^===(.*)===\s*$", line)
            if h:
                section = h.group(1).strip().lower()
                continue
            m = re.search(r"\{\{DropsLine\|([^}]*)\}\}", line)
            if not m:
                continue
            d = {}
            for part in m.group(1).split("|"):
                if "=" in part:
                    a, b = part.split("=", 1)
                    d[a.strip()] = b.strip()
            name, qty, rarity = d["name"], d.get("quantity", "1"), d.get("rarity", "")
            ids = by_name.get(name.lower(), [])
            iid = PREFER.get(name.lower(), ids[0] if len(ids) == 1 else None)
            if iid is None:
                problems.append("%s: %s -> %s" % (page, name, ids))
                continue
            is_noted = "noted" in qty
            q = qty.replace("(noted)", "").strip()
            lo, hi = (q.split("-") + [q])[:2] if "-" in q else (q, q)
            if is_noted:
                if iid not in noted:
                    problems.append("%s: %s has no note" % (page, name))
                    continue
                iid = noted[iid]
            if rarity.lower() == "always":
                out.append("R\t%s\tALWAYS\talways\t%d\t%s\t%s\t-\t1/1\t%s\t100%%\tAlways" % (key, iid, lo, hi, name))
            else:
                try:
                    f = Fraction(rarity)
                except (ValueError, ZeroDivisionError):
                    problems.append("%s: %s rarity %s" % (page, name, rarity))
                    continue
                out.append("R\t%s\tMAIN\tmain\t%d\t%s\t%s\t-\t%d/%d\t%s\t%s\t%s" % (key, iid, lo, hi, f.numerator, f.denominator, name, section, rarity))
    print("\n".join(out))
    for p in problems:
        print("PROBLEM " + p, file=sys.stderr)


if __name__ == "__main__":
    main()

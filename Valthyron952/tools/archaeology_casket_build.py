#!/usr/bin/env python3
"""BIG8 archaeology: tetracompass dig locations and the ancient casket loot table from the RS3 wiki.

Reads the cached raw wikitext of "Tetracompass (powered)/Locations" and "Ancient casket" (temp/big8/wiki) and
writes, with every item name resolved to a 950 cache id through dumps/items.txt:
  resources/native950/archaeology-tetracompass-950.tsv   x y title
  resources/native950/archaeology-casket-950.tsv         section itemId qtyMin qtyMax weight denominator
Sections: artefact (3-5 rolls), material (4-6 rolls), supply (2-4 rolls), tome (always), clue (one of),
key (independent), misc (one of; rows sharing a group id are given together).
Usage: python archaeology_casket_build.py <worktree>
"""
import os, re, sys

ROOT = r"C:\Users\developer\Desktop\950RevTest"
WIKI = os.path.join(ROOT, "temp", "big8", "wiki")

def items():
    by = {}
    for line in open(os.path.join(ROOT, "dumps", "items.txt"), encoding="utf-8"):
        c = line.rstrip('\n').split('\t')
        if len(c) < 2 or not c[0].isdigit(): continue
        if len(c) > 2 and ('noted' in c[2] or 'lent' in c[2]): continue
        by.setdefault(c[1].lower(), []).append(int(c[0]))
    return by

def main():
    wt = sys.argv[1]
    by = items()
    def iid(name):
        name = name.strip()
        ids = by.get(name.lower()) or by.get(name.lower().replace(')(', ') ('))
        return ids[0] if ids else None
    loc = open(os.path.join(WIKI, "Tetracompass_(powered)_Locations.wikitext"), encoding="utf-8").read()
    out = ["# Tetracompass (powered) dig locations - RS3 wiki 'Tetracompass (powered)/Locations' (fetched 27 Sep 2026).", "# x\ty\ttitle"]
    seen = set()
    for m in re.finditer(r'\{\{Compass clue\|([^\n]*)', loc):
        body = m.group(1)
        c = re.search(r'coords=\s*(\d+)\s*,\s*(\d+)', body); t = re.search(r'clue=([^|]*)', body)
        if not c: continue
        key = (int(c.group(1)), int(c.group(2)))
        if key in seen: continue
        seen.add(key)
        out.append("%d\t%d\t%s" % (key[0], key[1], t.group(1).strip() if t else ''))
    open(os.path.join(wt, "resources", "native950", "archaeology-tetracompass-950.tsv"), "w", encoding="utf-8", newline="\n").write("\n".join(out) + "\n")
    print("tetracompass locations:", len(out) - 2)

    cas = open(os.path.join(WIKI, "Ancient_casket.wikitext"), encoding="utf-8").read()
    sections = {"Artefacts": "artefact", "Archaeology materials": "material", "Archaeology supplies": "supply", "100%": "tome",
                "Clues": "clue", "Keys": "key", "Miscellaneous": "misc"}
    rows = ["# Ancient casket loot - RS3 wiki 'Ancient casket' (fetched 27 Sep 2026).",
            "# section\titemId\tqtyMin\tqtyMax\tweight\tdenominator\tgroup\tname"]
    problems = []
    parts = re.split(r'^===([^=]+)===\s*$', cas, flags=re.M)
    for i in range(1, len(parts), 2):
        sec = sections.get(parts[i].strip())
        if not sec: continue
        group = 0
        for line in re.findall(r'\{\{DropsLineReward\|[^\n]*', parts[i + 1]):
            name = re.search(r'name=([^|}]*)', line).group(1).strip()
            q = re.search(r'quantity=([^|}]*)', line).group(1).strip()
            r = re.search(r'rarity=([^|}]*)', line); r = r.group(1).strip() if r else ''
            if not r:
                problems.append((sec, name, 'no rarity - skipped')); continue
            if '-' in q: lo, hi = [int(x) for x in q.split('-')]
            else: lo = hi = int(re.sub(r'[^0-9]', '', q) or '1')
            if r.lower() == 'always': num, den = 1, 1
            else: num, den = [int(x.replace(',', '')) for x in r.split('/')]
            item = iid(name)
            if item is None:
                problems.append((sec, name, 'unresolved')); continue
            # misc rows that are "given together" share one roll (wiki drop notes)
            g = 0
            if sec == 'misc':
                if name in ('Carambola seed', 'Golden dragonfruit seed'): g = 1
                elif name.startswith('Huge ') and 'rune salvage' in name: g = 2
                elif name in ('Binding contract', 'Blue charm'): g = 3
                elif name.startswith('Crystal triskelion fragment'): g = 4
                elif re.match(r'(Armadyl|Bandos|Saradomin|Zamorak|Ancient) page \d', name): g = 5
                elif name == 'Coins': g = 6
                elif name == 'Onyx dust': g = 7
            rows.append("\t".join(str(x) for x in (sec, item, lo, hi, num, den, g, name)))
    open(os.path.join(wt, "resources", "native950", "archaeology-casket-950.tsv"), "w", encoding="utf-8", newline="\n").write("\n".join(rows) + "\n")
    print("casket rows:", len(rows) - 2)
    for p in problems: print("SKIP", *p)

main()

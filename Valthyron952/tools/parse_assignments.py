"""Parse Module:Slayer assignments/<Master> Lua tables into a flat TSV.

Usage: python tools/parse_assignments.py <wikiDir> <enum1563Tsv> <outTsv>
Columns: master, categoryName, categoryId, weight, min, max, combatReq, slayerReq, otherReq
"""
import os, re, sys

MASTERS = ["Turael", "Jacquelyn", "Vannaka", "The Raptor", "Mazchna", "Chaeldar",
           "Sumona", "Duradel", "Kuradal", "Morvran", "Laniakea", "Mandrith"]


def entries(body):
    """Yield (name, fieldsText) for each top-level ["Name"] = { ... } entry."""
    for m in re.finditer(r'\[\s*"([^"]+)"\s*\]\s*=\s*\{', body):
        name = m.group(1)
        i = m.end() - 1
        depth = 0; j = i
        while j < len(body):
            if body[j] == "{":
                depth += 1
            elif body[j] == "}":
                depth -= 1
                if depth == 0:
                    j += 1
                    break
            j += 1
        yield name, body[i:j]


def field(txt, key):
    m = re.search(r"\b%s\s*=\s*'?\"?([^,\n}']*)" % key, txt)
    return m.group(1).strip() if m else ""


def intf(txt, key, default=""):
    v = field(txt, key)
    m = re.match(r"^-?\d+", v)
    return m.group(0) if m else default


def main():
    wiki, enumf, outp = sys.argv[1], sys.argv[2], sys.argv[3]
    cat = {}
    for line in open(enumf, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if len(p) >= 2:
            cat[p[1].strip().lower()] = int(p[0])
    rows = []
    unknown = set()
    for master in MASTERS:
        fn = os.path.join(wiki, "Module_Slayer_assignments_%s.wikitext" % master.replace(" ", "_"))
        if not os.path.exists(fn):
            print("MISSING MODULE", master); continue
        body = open(fn, encoding="utf-8").read()
        for name, txt in entries(body):
            if re.match(r"^\s*(min|max|weight|reqs|combat|slayer|other)\s*$", name):
                continue
            reqs = ""
            rm = re.search(r"reqs\s*=\s*\{", txt)
            if rm:
                i = rm.end() - 1; depth = 0; j = i
                while j < len(txt):
                    if txt[j] == "{":
                        depth += 1
                    elif txt[j] == "}":
                        depth -= 1
                        if depth == 0:
                            j += 1; break
                    j += 1
                reqs = txt[i:j]
            head = txt[:rm.start()] if rm else txt
            cid = cat.get(name.strip().lower(), None)
            if cid is None:
                unknown.add(name)
            other = field(reqs, "other")
            rows.append([master, name, str(cid if cid is not None else -1),
                         intf(head, "weight", "0"), intf(head, "min", "0"), intf(head, "max", "0"),
                         intf(reqs, "combat", "0"), intf(reqs, "slayer", "0"),
                         re.sub(r"\s+", " ", other)[:120]])
    with open(outp, "w", encoding="utf-8") as f:
        f.write("master\tcategoryName\tcategoryId\tweight\tmin\tmax\tcombatReq\tslayerReq\totherReq\n")
        for r in rows:
            f.write("\t".join(r) + "\n")
    print("rows:", len(rows))
    import collections
    c = collections.Counter(r[0] for r in rows)
    for m in MASTERS:
        print("  %-12s %d" % (m, c[m]))
    print("unmatched category names (%d):" % len(unknown))
    for u in sorted(unknown):
        print("   ", u)


main()

"""Stream npccombat (round 6): expand every {{Infobox Monster}} on cached RS3 wiki pages into one
record per NPC id, resolving the wiki's versioned fields (field1, field2 ... with the plain field
as the default for every version).

Usage:
    python tools/npccombat/wiki_infobox.py <wiki-dir> <Page_file.wikitext>... [--ids 1,2,3]

Prints one tab-separated line per (page, infobox, version, id) with the combat fields the native
row table needs. Pure text processing: nothing is fetched here (t5_wiki caches the pages).
"""
import re
import sys

FIELDS = ["name", "level", "lifepoints", "max_melee", "max_ranged", "max_magic", "speed",
          "attack", "defence", "ranged", "magic", "acc_melee", "acc_ranged", "acc_magic",
          "armour", "aggressive", "style", "primarystyle", "experience", "slaylvl", "slayxp",
          "slayercat", "aff_weakness", "aff_melee", "aff_ranged", "aff_magic", "members"]


def templates(text, name):
    """Yield the body of every {{name ...}} template, with nested templates balanced."""
    start = 0
    key = "{{" + name
    while True:
        i = text.find(key, start)
        if i < 0:
            return
        depth, j = 0, i
        while j < len(text):
            if text.startswith("{{", j):
                depth += 1
                j += 2
                continue
            if text.startswith("}}", j):
                depth -= 1
                j += 2
                if depth == 0:
                    break
                continue
            j += 1
        yield text[i + len(key):j - 2]
        start = j


def params(body):
    out = {}
    depth = 0
    cur = []
    parts = []
    k = 0
    while k < len(body):
        if body.startswith("{{", k) or body.startswith("[[", k):
            depth += 1
            cur.append(body[k:k + 2])
            k += 2
            continue
        if body.startswith("}}", k) or body.startswith("]]", k):
            depth -= 1
            cur.append(body[k:k + 2])
            k += 2
            continue
        ch = body[k]
        if ch == "|" and depth == 0:
            parts.append("".join(cur))
            cur = []
        else:
            cur.append(ch)
        k += 1
    parts.append("".join(cur))
    for p in parts:
        if "=" in p:
            a, b = p.split("=", 1)
            out[a.strip()] = b.strip()
    return out


def versions(p):
    vs = []
    for key in p:
        m = re.fullmatch(r"version(\d+)", key)
        if m:
            vs.append(int(m.group(1)))
    return sorted(vs) or [0]


def value(p, field, v):
    if v and (field + str(v)) in p:
        return p[field + str(v)]
    return p.get(field, "")


def clean(s):
    s = re.sub(r"<!--.*?-->", "", s, flags=re.S)
    s = re.sub(r"<ref.*?</ref>", "", s, flags=re.S)
    s = re.sub(r"<ref[^>]*/>", "", s)
    return s.replace("\n", " ").strip()


def main():
    wiki_dir = sys.argv[1]
    files = [a for a in sys.argv[2:] if not a.startswith("--")]
    want = None
    if "--ids" in sys.argv:
        want = set(int(x) for x in sys.argv[sys.argv.index("--ids") + 1].split(","))
        files = [f for f in files if f != sys.argv[sys.argv.index("--ids") + 1]]
    print("page\tbox\tversion\tversionName\tid\t" + "\t".join(FIELDS))
    for f in files:
        text = open(wiki_dir + "/" + f, encoding="utf-8").read()
        for box, body in enumerate(templates(text, "Infobox Monster"), 1):
            p = params(body)
            for v in versions(p):
                ids = clean(value(p, "id", v))
                for tok in re.split(r"[,\s]+", ids):
                    if not tok.isdigit():
                        continue
                    npc = int(tok)
                    if want is not None and npc not in want:
                        continue
                    row = [f, str(box), str(v), clean(p.get("version" + str(v), "")), str(npc)]
                    row += [clean(value(p, fld, v)) for fld in FIELDS]
                    print("\t".join(row))


main()

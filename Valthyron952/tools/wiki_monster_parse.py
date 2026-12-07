"""Parse cached RS3 Infobox Monster wikitext into a per-npc-id table.

Usage: python tools/wiki_monster_parse.py <rawCacheDir> <outTsv>
Columns: npcId, wikiName, wikiLevel, wikiLifepoints, slayerLevel, slayXp, slayerCat, sourceFile
Also emits a second file <outTsv>.byname listing (name, level) -> slayXp for fallback joins.
"""
import os, re, sys

NUM = re.compile(r"^\s*([0-9]+(?:\.[0-9]+)?)\s*$")
MARKUP = re.compile(r"<!--.*?-->|<ref[^>]*>.*?</ref>|<ref[^>]*/>", re.S)


def infoboxes(body):
    res = []
    for m in re.finditer(r"\{\{\s*Infobox Monster\s*\n", body):
        i = m.start(); depth = 0; j = i
        while j < len(body):
            if body.startswith("{{", j):
                depth += 1; j += 2
            elif body.startswith("}}", j):
                depth -= 1; j += 2
                if depth == 0:
                    break
            else:
                j += 1
        res.append(body[i:j])
    return res


def parse_params(box):
    body = box[2:-2]
    parts = []; depth = 0; bracket = 0; cur = ""
    for k in range(len(body)):
        c = body[k]
        if body.startswith("{{", k):
            depth += 1
        elif body.startswith("}}", k):
            depth -= 1
        elif body.startswith("[[", k):
            bracket += 1
        elif body.startswith("]]", k):
            bracket -= 1
        if c == "|" and depth <= 0 and bracket <= 0:
            parts.append(cur); cur = ""
        else:
            cur += c
    parts.append(cur)
    params = {}
    for p in parts[1:]:
        if "=" not in p:
            continue
        k, v = p.split("=", 1)
        params[k.strip().lower()] = v.strip()
    return params


def num(v):
    # Infobox numbers often carry an HTML comment or a <ref>; without stripping them the value
    # looks non-numeric and is silently dropped (that lost the real slayxp of Duke 1442, Oipuis
    # 1443, Uyoro 1444, Ouhai 1445, Uodai 1446, Padulah 1447 and Monkey Guard 1460).
    m = NUM.match(MARKUP.sub("", v or ""))
    return m.group(1) if m else ""


def clean(v):
    v = re.sub(r"\[\[([^\]|]*\|)?([^\]]*)\]\]", r"\2", v or "")
    return v.replace("\t", " ").replace("\n", " ").strip()


def main():
    raw, outp = sys.argv[1], sys.argv[2]
    rows = {}
    byname = {}
    for fn in sorted(os.listdir(raw)):
        body = open(os.path.join(raw, fn), encoding="utf-8").read()
        if not body:
            continue
        for box in infoboxes(body):
            p = parse_params(box)
            sufs = sorted({m.group(1) for k in p for m in [re.match(r"^id([0-9]*)$", k)] if m})
            for s in sufs:
                ids = p.get("id" + s, "")
                lvl = p.get("slaylvl" + s, p.get("slaylvl", ""))
                xp = p.get("slayxp" + s, p.get("slayxp", ""))
                cat = p.get("slayercat" + s, p.get("slayercat", ""))
                nm = p.get("name" + s, "") or p.get("name", "")
                clvl = p.get("level" + s, p.get("level", ""))
                lp = p.get("lifepoints" + s, p.get("lifepoints", ""))
                nm, cat = clean(nm), clean(cat)
                lvl, xp, clvl, lp = num(lvl), num(xp), num(clvl), num(lp.replace(",", ""))
                if xp and nm and clvl:
                    byname.setdefault((nm.lower(), clvl), xp)
                for tok in re.split(r"[,;]", ids):
                    tok = tok.strip()
                    if not tok.isdigit():
                        continue
                    npc = int(tok)
                    prev = rows.get(npc)
                    if prev and prev[5] and not xp:
                        continue
                    rows[npc] = (npc, nm, clvl, lp, lvl, xp, cat, fn)
    with open(outp, "w", encoding="utf-8") as f:
        f.write("npcId\twikiName\twikiLevel\twikiLifepoints\tslayerLevel\tslayXp\tslayerCat\tsourceFile\n")
        for k in sorted(rows):
            f.write("\t".join(str(x) for x in rows[k]) + "\n")
    with open(outp + ".byname", "w", encoding="utf-8") as f:
        f.write("wikiNameLower\twikiLevel\tslayXp\n")
        for (n, l), xp in sorted(byname.items()):
            f.write("%s\t%s\t%s\n" % (n, l, xp))
    print("ids:", len(rows), "name+level pairs:", len(byname))


main()

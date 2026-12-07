"""Bulk-fetch RS3 wiki monster pages and extract every Infobox Monster id -> (slaylvl, slayxp, slayercat).

Usage: python tools/wiki_monster_fetch.py <namesFile> <rawCacheDir> <outTsv>
Only fetches titles not already present in <rawCacheDir>.
"""
import json, os, re, sys, time, urllib.parse, urllib.request

API = "https://runescape.wiki/api.php"
UA = "950RevTest-skill-audit/1.0 (local research)"


def fetch(titles):
    q = {"action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main",
         "redirects": "1", "format": "json", "formatversion": "2", "titles": "|".join(titles)}
    req = urllib.request.Request(API + "?" + urllib.parse.urlencode(q), headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=90) as r:
        return json.load(r)


def main():
    names = [l.strip() for l in open(sys.argv[1], encoding="utf-8") if l.strip()]
    raw = sys.argv[2]
    os.makedirs(raw, exist_ok=True)
    todo = []
    for n in names:
        f = os.path.join(raw, re.sub(r"[^A-Za-z0-9_.-]", "_", n.replace(" ", "_")) + ".wikitext")
        if not os.path.exists(f):
            todo.append(n)
    print("to fetch:", len(todo), "of", len(names))
    for i in range(0, len(todo), 40):
        batch = todo[i:i + 40]
        data = fetch(batch)
        got = {}
        for p in data.get("query", {}).get("pages", []):
            if "revisions" in p:
                got[p["title"]] = p["revisions"][0]["slots"]["main"]["content"]
        norm = {}
        for r in data.get("query", {}).get("normalized", []):
            norm[r["from"]] = r["to"]
        red = {}
        for r in data.get("query", {}).get("redirects", []):
            red[r["from"]] = r["to"]
        for n in batch:
            t = norm.get(n, n)
            t = red.get(t, t)
            body = got.get(t, "")
            f = os.path.join(raw, re.sub(r"[^A-Za-z0-9_.-]", "_", n.replace(" ", "_")) + ".wikitext")
            open(f, "w", encoding="utf-8").write(body)
        print("batch", i, "->", sum(1 for n in batch if got.get(red.get(norm.get(n, n), norm.get(n, n)), "")), "/", len(batch))
        time.sleep(0.6)

    # parse
    out = {}
    for fn in sorted(os.listdir(raw)):
        body = open(os.path.join(raw, fn), encoding="utf-8").read()
        if not body:
            continue
        for box in infoboxes(body):
            params = parse_params(box)
            merge(out, params, fn)
    with open(sys.argv[3], "w", encoding="utf-8") as f:
        f.write("npcId\twikiName\tslayerLevel\tslayXp\tslayerCat\tsourceFile\n")
        for npc in sorted(out):
            n, lvl, xp, cat, src = out[npc]
            f.write("%d\t%s\t%s\t%s\t%s\t%s\n" % (npc, n, lvl, xp, cat, src))
    print("ids with data:", len(out), "->", sys.argv[3])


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
    """Split top-level |key = value pairs, ignoring nested templates/links."""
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


NUM = re.compile(r"^\s*([0-9]+(?:\.[0-9]+)?)\s*$")


def merge(out, params, src):
    # versioned: name1/id1/slaylvl1/slayxp1 ; unversioned: name/id/slaylvl/slayxp
    suffixes = set()
    for k in params:
        m = re.match(r"^id([0-9]*)$", k)
        if m:
            suffixes.add(m.group(1))
    base_lvl = params.get("slaylvl", "")
    base_xp = params.get("slayxp", "")
    base_cat = params.get("slayercat", "")
    base_name = params.get("name", "")
    for s in suffixes:
        ids = params.get("id" + s, "")
        lvl = params.get("slaylvl" + s, base_lvl if s else base_lvl)
        xp = params.get("slayxp" + s, base_xp if s else base_xp)
        cat = params.get("slayercat" + s, base_cat)
        nm = params.get("name" + s, base_name) or base_name
        for tok in re.split(r"[,;]", ids):
            tok = tok.strip()
            if not tok.isdigit():
                continue
            npc = int(tok)
            lv = NUM.match(lvl).group(1) if NUM.match(lvl or "") else ""
            x = NUM.match(xp).group(1) if NUM.match(xp or "") else ""
            prev = out.get(npc)
            if prev and prev[2] and not x:
                continue
            out[npc] = (nm.replace("\t", " "), lv, x, cat.replace("\t", " "), src)


main()

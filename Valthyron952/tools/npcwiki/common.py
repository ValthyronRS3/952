"""Shared loaders for the npcwiki harvest."""
import collections
import glob
import html
import json
import os
import re

WT = r"C:\Users\developer\Desktop\950RevTest\temp\top50\wt\npcwiki"
ROOT = r"C:\Users\developer\Desktop\950RevTest"
HERE = os.path.dirname(os.path.abspath(__file__))

SKIP_TSV = {"npc-transcripts-950.tsv", "necromancy-npc-combat-950.tsv",
            "melee-training-npcs-950.tsv"}


def existing_tables(include_world=True):
    """(npcId,x,y,plane) -> area, for every shipped *-npcs-950.tsv overlay row.

    `include_world=False` leaves out this stream's own generated world-* blocks, so a
    regeneration does not mistake its previous output for pre-existing coverage.
    """
    rows = {}
    per_area = collections.Counter()
    for path in glob.glob(os.path.join(WT, "resources", "native950", "*-npcs-950.tsv")):
        if os.path.basename(path) in SKIP_TSV:
            continue
        if not include_world and os.path.basename(path).startswith("world-"):
            continue
        for line in open(path, encoding="utf-8"):
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            c = line.split("\t")
            if len(c) < 7 or not all(c[i].lstrip("-").isdigit() for i in range(4)):
                continue
            key = (int(c[0]), int(c[1]), int(c[2]), int(c[3]))
            area = c[6]
            rows[key] = area
            per_area[area] += 1
    return rows, per_area


PIN_ID = re.compile(r"(?:'''NPC ID'''|NPC ID)\s*:\s*(\d+)")
PIN_NAME = re.compile(r"'''NPC'''\s*:\s*(.*?)(?:<br\s*/?>|$)", re.I | re.S)
# A title carrying more than the NPC's own name and id (a note, a second pin, a link) is not
# a plain single-NPC pin and is left alone.
PIN_PLAIN = re.compile(
    r"^(?:'''NPC'''\s*:\s*[^<>\[\]{}|]{1,60}<br\s*/?>\s*)?(?:'''NPC ID'''|NPC ID)\s*:\s*\d+\s*$",
    re.I)


def npc_pins():
    """Every coordinates-bucket row whose title names exactly one NPC ID and one tile."""
    out = []
    for r in json.load(open(os.path.join(HERE, "buckets", "coordinates.json"), encoding="utf-8")):
        title = html.unescape(r.get("title") or "").strip()
        if not PIN_PLAIN.match(title):
            continue
        m = PIN_ID.search(title)
        if not m:
            continue
        xs = r.get("x") or []
        ys = r.get("y") or []
        if len(xs) != 1 or len(ys) != 1:
            continue
        nm = PIN_NAME.search(title)
        out.append({
            "pinId": int(m.group(1)),
            "pinName": (nm.group(1).strip() if nm else None),
            "x": int(xs[0]),
            "y": int(ys[0]),
            "plane": int(r.get("plane") or 0),
            "mapid": r.get("mapid"),
            "page": r.get("page_name"),
            "type": r.get("type"),
        })
    return out


def page_infobox_ids():
    """page -> set of NPC ids the page's infobox publishes (npc_id bucket)."""
    ids = collections.defaultdict(set)
    for r in json.load(open(os.path.join(HERE, "buckets", "npc_id.json"), encoding="utf-8")):
        v = r.get("id")
        if v is None:
            continue
        for one in (v if isinstance(v, list) else [v]):
            try:
                ids[r["page_name"]].add(int(one))
            except (TypeError, ValueError):
                pass
    return ids


def removed_pages():
    """page -> removal date text, for pages the wiki says are gone from the game."""
    out = {}
    for r in json.load(open(os.path.join(HERE, "buckets", "removal_date.json"), encoding="utf-8")):
        out[r["page_name"]] = r.get("date_text") or str(r.get("date"))
    return out


def dumps_npcs():
    """950 cache dump: id -> name, and name(lower) -> [ids]."""
    byid = {}
    byname = collections.defaultdict(list)
    path = os.path.join(ROOT, "dumps", "npcs.txt")
    for line in open(path, encoding="latin-1"):
        line = line.rstrip("\n").rstrip("\r")
        if not line:
            continue
        c = line.split("\t")
        if len(c) < 2 or not c[0].strip().isdigit():
            continue
        i = int(c[0])
        n = c[1]
        byid[i] = n
        byname[n.lower()].append(i)
    return byid, byname


def legacy910():
    """910 dump: id -> {n,sz,mv,lv,op}."""
    d = json.load(open(os.path.join(ROOT, "protocol-analysis", "id-validity", "legacy-910-dump.json"), encoding="utf-8"))
    return {int(k): v for k, v in d["kinds"]["npc"]["entries"].items()}


def modern950():
    d = json.load(open(os.path.join(ROOT, "protocol-analysis", "id-validity", "modern-950-dump.json"), encoding="utf-8"))
    return {int(k): v for k, v in d["kinds"]["npc"]["entries"].items()}


def validity():
    d = json.load(open(os.path.join(WT, "resources", "native950", "id-validity-950.json"), encoding="utf-8"))
    return d["kinds"]["npc"]


def _ranges(text):
    out = []
    for part in (text or "").split(","):
        part = part.strip()
        if not part:
            continue
        i = part.find("-", 1)
        if i < 0:
            out.append((int(part), int(part)))
        else:
            out.append((int(part[:i]), int(part[i + 1:])))
    return out


def verdict_fn():
    npc = validity()
    same = _ranges(npc.get("same"))
    missing = _ranges(npc.get("missing"))
    unver = _ranges(npc.get("unverifiable"))
    restyled = {int(k): v for k, v in (npc.get("restyled") or {}).items()}
    renamed = {int(k): v for k, v in (npc.get("renamed") or {}).items()}
    repurposed = {int(k): v for k, v in (npc.get("repurposed") or {}).items()}

    def inranges(rs, i):
        lo, hi = 0, len(rs) - 1
        while lo <= hi:
            mid = (lo + hi) // 2
            a, b = rs[mid]
            if i < a:
                hi = mid - 1
            elif i > b:
                lo = mid + 1
            else:
                return True
        return False

    def f(i):
        if i < 0:
            return "unclassified", ""
        if inranges(same, i):
            return "same", ""
        if i in repurposed:
            return "repurposed", repurposed[i]
        if i in renamed:
            return "renamed", renamed[i]
        if i in restyled:
            return "restyled", restyled[i]
        if inranges(missing, i):
            return "missing", ""
        if inranges(unver, i):
            return "unverifiable", ""
        return "unclassified", ""

    return f


def spawns_json():
    path = os.path.join(WT, "data", "npcs", "spawns.json")
    return json.load(open(path, encoding="utf-8"))

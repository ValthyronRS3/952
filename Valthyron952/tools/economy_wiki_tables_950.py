#!/usr/bin/env python3
"""Round 6 stream `economy`: the two wiki-derived item tables.

1. resources/native950/item-examines-950.tsv - the RS3 wiki's item examine, keyed by 950 item id.
   Source: Bucket `infobox_item` (item_id, item_name, examine), exported to
   temp/top50/wiki/r6-economy/bucket_infobox_item_examine_*.json (33,861 rows, 22 Sep 2026).
   A row is kept only when the 950 cache name of the id (dumps/items.txt) equals the infobox's
   item name: an infobox id can be stale, and a name check is what makes the id trustworthy.
   Text cleaning: the wiki's "[sic]" footnote (<sup class="noprint fact">...</sup>) is dropped,
   ''italics'' lose their quotes and HTML entities are decoded. A text that still carries markup
   (a <br> list of per-state examines, '''labels''', {{templates}}, [[links]], "[number]"
   placeholders) or a character outside ISO-8859-1 is not a single chat line and is left out. An id
   whose rows disagree is left out. Source column "id".
   Then, for every other unnoted 950 id, the examine of the wiki rows with exactly its 950 name,
   when they all agree (a deprecated duplicate such as 1127 "Rune platebody" shares the name of the
   real item). Source column "name".
2. resources/native950/ge-guide-prices-950.tsv - Module:GEPrices, Module:GELimits and Module:GEIDs
   (data.json, cached by the r6 survey; %LAST_UPDATE_F% 22 September 2026 12:41:51 UTC), joined on
   the GE name: id, guide price, 4-hour buy limit, GE name, and the 950 cache name of the id.

Usage: python tools/economy_wiki_tables_950.py
"""
import glob, html, io, json, os, re, sys, collections

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
ROOT = "C:/Users/developer/Desktop/950RevTest"
WT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ITEMS = os.path.join(ROOT, "dumps/items.txt")
BUCKET = os.path.join(ROOT, "temp/top50/wiki/r6-economy/bucket_infobox_item_examine_*.json")
MODULES = os.path.join(ROOT, "temp/top50/wiki/r6-survey/Module_%s_data.json")
EXAMINES_OUT = os.path.join(WT, "resources/native950/item-examines-950.tsv")
PRICES_OUT = os.path.join(WT, "resources/native950/ge-guide-prices-950.tsv")

SIC = re.compile(r'<sup class="noprint fact">.*?</sup>', re.S)
MARKUP = re.compile(r"<|>|\[\[|\]\]|\{\{|\}\}|'''|\[num|\[amount|\n|\t|&lt;|&gt;")


def load_items():
    names, noted = {}, set()
    for line in open(ITEMS, encoding="utf-8", errors="replace"):
        p = line.rstrip("\n").split("\t")
        if len(p) < 2 or not p[0].isdigit(): continue
        i = int(p[0]); names[i] = p[1]
        if len(p) > 2 and "noted" in p[2]: noted.add(i)
    return names, noted


def clean(text):
    if not text: return None
    t = SIC.sub("", text)
    if MARKUP.search(t): return None
    t = re.sub(r"''(.+?)''", r"\1", t)
    if "''" in t: return None
    t = html.unescape(t).strip()
    t = re.sub(r"\s+", " ", t)
    if not t or any(ord(ch) > 255 for ch in t) or MARKUP.search(t): return None
    return t


def examines(names, noted):
    rows = []
    for f in sorted(glob.glob(BUCKET)): rows += json.load(open(f, encoding="utf-8"))["bucket"]
    by_id = collections.defaultdict(set)
    by_name = collections.defaultdict(set)
    stats = collections.Counter()
    for r in rows:
        raw = r.get("examine")
        name = (r.get("item_name") or r.get("page_name") or "").strip()
        if not raw: stats["no examine"] += 1; continue
        text = clean(raw)
        if text is None: stats["markup or charset"] += 1; continue
        by_name[name.lower()].add(text)
        for i in r.get("item_id") or []:
            if i not in names: stats["id absent from the 950 cache"] += 1; continue
            if names[i].lower() != name.lower(): stats["950 name differs (stale id)"] += 1; continue
            by_id[i].add(text)
    out = {}
    for i, texts in by_id.items():
        if len(texts) == 1: out[i] = ("id", next(iter(texts)))
        else: stats["ids with disagreeing rows"] += 1
    named = 0
    for i, n in names.items():
        if i in out or i in noted or not n or n in ("null", "<unnamed>"): continue
        texts = by_name.get(n.lower())
        if texts and len(texts) == 1:
            out[i] = ("name", next(iter(texts))); named += 1
    stats["by id"] = len(out) - named
    stats["by 950 name"] = named
    return rows, out, stats


def main():
    names, noted = load_items()
    rows, out, stats = examines(names, noted)
    with open(EXAMINES_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# RS3 wiki item examines keyed by 950 item id (tools/economy_wiki_tables_950.py).\n")
        f.write("# Source: Bucket infobox_item (%d rows, fetched 22 Sep 2026); 'id' rows are name-verified against the\n" % len(rows))
        f.write("# 950 cache, 'name' rows take the single examine the wiki gives that exact 950 name. %d ids by id, %d by name.\n" % (stats["by id"], stats["by 950 name"]))
        f.write("# id\tsource\texamine\n")
        for i in sorted(out):
            src, text = out[i]
            f.write("%d\t%s\t%s\n" % (i, src, text))
    print("examines:", dict(stats))
    prices = json.load(open(MODULES % "GEPrices", encoding="utf-8"))
    limits = json.load(open(MODULES % "GELimits", encoding="utf-8"))
    ids = json.load(open(MODULES % "GEIDs", encoding="utf-8"))
    stamp = prices["%LAST_UPDATE_F%"]
    if limits["%LAST_UPDATE_F%"] != stamp or ids["%LAST_UPDATE_F%"] != stamp: raise SystemExit("the three modules are from different updates")
    table = []
    for name, item in ids.items():
        if name.startswith("%"): continue
        if item not in names: raise SystemExit("GE id %d (%s) is absent from the 950 cache" % (item, name))
        price, limit = prices.get(name), limits.get(name)
        if not isinstance(price, int) or not isinstance(limit, int): raise SystemExit("incomplete GE row %r" % name)
        table.append((item, price, limit, name, names[item]))
    table.sort()
    if len(set(t[0] for t in table)) != len(table): raise SystemExit("duplicate GE id")
    exact = sum(1 for t in table if t[3] == t[4])
    with open(PRICES_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# RS3 wiki Grand Exchange guide prices and 4-hour buy limits (Module:GEPrices, Module:GELimits,\n")
        f.write("# Module:GEIDs data.json; %%LAST_UPDATE_F%% %s). tools/economy_wiki_tables_950.py.\n" % stamp)
        f.write("# %d items, every id present in the 950 cache, %d with the GE name equal to the 950 name.\n" % (len(table), exact))
        f.write("# Prices are the wiki's current values, newer than this 2024-era cache. Data only (no Grand Exchange).\n")
        f.write("# id\tguidePrice\tbuyLimit\tgeName\tcacheName\n")
        for t in table: f.write("%d\t%d\t%d\t%s\t%s\n" % t)
    print("guide prices: %d rows, %d exact names, stamp %s" % (len(table), exact, stamp))


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Round 6 stream `economy`: repair the routed shop rows of data/items/shops.json.

Four corrections, each measured, never guessed (reports/r6-economy-audit-2026-09-22.md):

1. Convert-only ids -> the wiki GE id. 210 routed rows (25 stores) stock a deprecated pre-rework id
   whose only inventory option in the 950 cache is "Convert" (value 1, not wearable). Each row's wiki
   name is looked up in Module:GEIDs; the replacement must carry the same 950 name and must not itself
   be Convert-only. The overflow manifest's hidden ids get the same treatment.
2. Free samples. Wiki rows sold for 0 ("Free") move out of the paid list into
   resources/native950/shop-free-samples-950.tsv, bound to the store's retail free-sample container:
   the one items container whose default stock list (cache opcode 21, tools/economy_inv_stock_950.py)
   equals the wiki's free rows item for item and quantity for quantity. A store with free rows and no
   such container stops the tool. The harvester de-duplicated rows by name and kept the free row, so
   the paid row of the same item was dropped; it is restored from the storeline bucket at its wiki
   position. "Fork handle" is not a sample (wiki "Fork handle": it is what "Buy 4" on the white candle
   gives) and is removed from the stock; the mechanic lives in Native950FreeSamples.
3. Withheld rows. A row whose 950 cache value is 0 or 1 and whose wiki price is at least ten times what
   the client prints (script 2720, Native950ShopPrices) has no retail price source in this cache; it is
   removed and recorded in resources/native950/shop-withheld-950.tsv with a named reason.
4. Grid refill. A store the overflow manifest declares full that drops below the grid gets its hidden
   rows back in wiki order, and its manifest line is rewritten.

Inputs are the cached wiki exports and the probe outputs committed under reports/. The JSON is written
exactly as the harvester writes it (json.dump indent=2 plus a newline, LF), which round-trips the shipped
file byte for byte, so the diff shows only the rows that changed.

Usage: python tools/economy_shop_rows_950.py [--write]
"""
import collections, io, json, os, re, sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
ROOT = "C:/Users/developer/Desktop/950RevTest"
WT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOPS = os.path.join(WT, "data/items/shops.json")
ROUTES = os.path.join(WT, "resources/native950/shops-950.json")
OVERFLOW = os.path.join(WT, "resources/native950/shop-stock-overflow-950.properties")
FREE_OUT = os.path.join(WT, "resources/native950/shop-free-samples-950.tsv")
WITHHELD_OUT = os.path.join(WT, "resources/native950/shop-withheld-950.tsv")
CHANGES_OUT = os.path.join(WT, "reports/r6-economy-shop-changes.tsv")
OVERFLOW_R3 = os.path.join(WT, "reports/r3-shops3-stock-overflow.tsv")
OVERFLOW_R6_OUT = os.path.join(WT, "reports/r6-economy-stock-overflow.tsv")
CONVERT = os.path.join(WT, "reports/r6-economy-convert-ids-950.tsv")
FACTS = os.path.join(WT, "reports/r6-economy-item-facts-950.tsv")
INV_STOCK = os.path.join(WT, "reports/r6-economy-inv-stock-950.tsv")
GEIDS = os.path.join(ROOT, "temp/top50/wiki/r6-survey/Module_GEIDs_data.json")
BUCKET = os.path.join(ROOT, "temp/top50/wiki/shops/bucket-storeline.json")
ITEMS = os.path.join(ROOT, "dumps/items.txt")
GRID = 40
FORK_HANDLE, WHITE_CANDLE = 24170, 36
INFINITE_STOCK = 1000
CURRENCY_COLUMN = {"GP": "buy", "TOKKUL": "tokkul", "TRADING_STICKS": "sticks", "ZEMOMARK": "zemo"}


def parse_int(text):
    t = (text or "").strip().replace(",", "")
    return int(t) if re.fullmatch(r"-?\d+", t) else None


def load_names():
    names = {}
    for line in open(ITEMS, encoding="utf-8", errors="replace"):
        p = line.rstrip("\n").split("\t")
        if len(p) >= 2 and p[0].isdigit(): names[int(p[0])] = p[1]
    return names


def load_convert():
    out = {}
    for line in open(CONVERT, encoding="utf-8"):
        if line.startswith("#") or not line.strip(): continue
        p = line.rstrip("\n").split("\t")
        if not p[4].startswith("Convert|"): raise SystemExit("not a Convert row: " + line)
        out[int(p[0])] = p[1]
    return out


def load_facts():
    out = {}
    for line in open(FACTS, encoding="utf-8"):
        if line.startswith("#") or not line.strip(): continue
        p = line.rstrip("\n").split("\t")
        out[int(p[0])] = dict(name=p[1], value=int(p[2]), buy=int(p[7]), sticks=int(p[10]), tokkul=int(p[11]), zemo=int(p[12]))
    return out


def load_inv():
    out = {}
    for line in open(INV_STOCK, encoding="utf-8"):
        if line.startswith("#") or not line.strip(): continue
        cid, size, stock = line.rstrip("\n").split("\t")
        out[int(cid)] = (int(size), [tuple(map(int, s.split(":"))) for s in stock.split()])
    return out


def load_overflow():
    lines = open(OVERFLOW, encoding="utf-8").read().split("\n")
    rows = collections.OrderedDict()
    for line in lines:
        if line.startswith("store."):
            key, value = line.split("=", 1)
            parts = value.split(",")
            hidden = [int(x) for x in parts[2].split()] if len(parts) > 2 and parts[2].strip() else []
            rows[int(key[len("store."):])] = dict(shown=int(parts[0]), wiki=int(parts[1]), hidden=hidden)
    return lines, rows


def bucket_rows():
    by_page = collections.defaultdict(list)
    for r in json.load(open(BUCKET, encoding="utf-8")):
        if r.get("is_historical"): continue
        by_page[r["page_name"]].append(r)
    return by_page


def paid_entry(r, item_id):
    """A shop row exactly as tools/harvest_shops_wiki_950.py writes one."""
    name = r["sold_item"].strip()
    amount = parse_int(r.get("store_stock"))
    if amount is None:
        if r.get("store_stock_infinite"): amount = INFINITE_STOCK
        else: raise SystemExit("unusable stock for %s: %r" % (name, r.get("store_stock")))
    sell, buy = parse_int(r.get("store_sell_price")), parse_int(r.get("store_buy_price"))
    entry = collections.OrderedDict([("id", item_id), ("amount", max(0, amount)), ("price", max(0, sell))])
    if buy is None or buy <= 0: entry["noBuyback"] = True
    entry["wikiSell"] = sell
    entry["wikiBuy"] = buy if buy is not None else -1
    entry["wikiName"] = name
    return entry


def is_free(r):
    v = str(r.get("store_sell_price")).strip()
    return v == "0" or v.lower() == "free"


def main(write):
    names, convert, facts, inv = load_names(), load_convert(), load_facts(), load_inv()
    geids = json.load(open(GEIDS, encoding="utf-8"))
    raw = open(SHOPS, "rb").read()
    shops = json.loads(raw.decode("utf-8"))
    buf = io.StringIO(); json.dump(shops, buf, indent=2); buf.write("\n")
    if buf.getvalue().encode("utf-8") != raw: raise SystemExit("shops.json does not round-trip; refusing to rewrite it")
    routed = set(r["shopId"] for r in json.load(open(ROUTES, encoding="utf-8")))
    overflow_lines, overflow = load_overflow()
    pages = bucket_rows()
    changes, free_rows, withheld = [], [], []

    def modern(legacy, wiki_name, where):
        target = geids.get(wiki_name)
        if not isinstance(target, int): raise SystemExit("%s: no GE id for %r" % (where, wiki_name))
        if target in convert: raise SystemExit("%s: GE id %d for %r is Convert-only too" % (where, target, wiki_name))
        if names.get(target) != names.get(legacy): raise SystemExit("%s: %d %r -> %d %r changes the 950 name" % (where, legacy, names.get(legacy), target, names.get(target)))
        return target

    for s in shops:
        sid = s["shopId"]
        if sid not in routed: continue
        items = s["items"]
        # 1. Convert-only ids.
        for it in items:
            if it["id"] in convert:
                new = modern(it["id"], it["wikiName"], "store %d" % sid)
                changes.append((sid, s["name"], "remap", it["id"], new, it["wikiName"], "Convert-only 950 id -> wiki GE id (Module:GEIDs)"))
                it["id"] = new
        if sid in overflow:
            for i, legacy in enumerate(overflow[sid]["hidden"]):
                if legacy in convert:
                    new = modern(legacy, names[legacy], "manifest store %d" % sid)
                    changes.append((sid, s["name"], "remap-hidden", legacy, new, names[legacy], "overflow manifest hidden id: Convert-only -> wiki GE id"))
                    overflow[sid]["hidden"][i] = new
        # 2. Free rows out, fork handles out, paid duplicates back.
        free = [it for it in items if it.get("wikiSell", -1) == 0]
        if free:
            forks = [it for it in free if it["id"] == FORK_HANDLE]
            samples = [it for it in free if it["id"] != FORK_HANDLE]
            for it in forks:
                if not any(x["id"] == WHITE_CANDLE for x in items): raise SystemExit("store %d lists a fork handle but no white candle" % sid)
                changes.append((sid, s["name"], "fork-handle-removed", it["id"], -1, it["wikiName"], "wiki Fork handle: given by Buy 4 on the white candle, not stock"))
            container = None
            if samples:
                want = sorted((it["id"], it["amount"]) for it in samples)
                matches = [cid for cid, (size, st) in inv.items() if sorted(st) == want]
                if len(matches) < 1: raise SystemExit("store %d %s: no retail container stocks exactly %s" % (sid, s["name"], want))
                container = min(matches)
                size = inv[container][0]
                # The section shows the rows in the container's own stock order, as retail fills it.
                stock_order = [o for o, _ in inv[container][1]]
                for it in sorted(samples, key=lambda it: stock_order.index(it["id"])):
                    free_rows.append((sid, container, size, it["id"], it["amount"], it["wikiName"], s["name"], "|".join(map(str, matches))))
                    changes.append((sid, s["name"], "free-sample", it["id"], container, it["wikiName"], "wiki sell 0 -> Free! section, retail container %d%s" % (container, "" if len(matches) == 1 else " (identical: %s)" % matches)))
            removed_names = set(it["wikiName"] for it in free)
            kept = [it for it in items if it.get("wikiSell", -1) != 0]
            # Restore the paid row of each sample name, at its wiki position.
            wiki = pages.get(s["name"], [])
            order = [r["sold_item"].strip() for r in wiki if not is_free(r)]
            for it in samples:
                paid = [r for r in wiki if r["sold_item"].strip() == it["wikiName"] and not is_free(r)]
                if not paid: continue
                if any(k["wikiName"] == it["wikiName"] for k in kept): continue
                entry = paid_entry(paid[0], it["id"])
                if entry["wikiSell"] is None or entry["wikiSell"] <= 0: continue
                pos = 0
                me = order.index(it["wikiName"])
                for i, k in enumerate(kept):
                    if k["wikiName"] in order and order.index(k["wikiName"]) < me: pos = i + 1
                kept.insert(pos, entry)
                changes.append((sid, s["name"], "paid-restored", it["id"], entry["amount"], it["wikiName"], "paid row the harvester dropped as a name duplicate of the free row (wiki sell %s, stock %s)" % (entry["wikiSell"], entry["amount"])))
            s["items"] = items = kept
        # 3. Withhold value-1 rows the client cannot price.
        column = CURRENCY_COLUMN[s.get("currency", "GP")]
        keep = []
        for it in items:
            f = facts.get(it["id"])
            if f is None: raise SystemExit("no cache facts for %d (re-run tools/EconomyItemFacts.java ids)" % it["id"])
            client, wiki_sell = f[column], it.get("wikiSell", -1)
            if f["value"] <= 1 and wiki_sell is not None and wiki_sell > 0 and client > 0 and wiki_sell >= 10 * client:
                reason = ("950 cache value %d: the client (script 2720) prints %d where the wiki sells for %d; "
                          "no retail price source for this row exists in the 950 cache" % (f["value"], client, wiki_sell))
                withheld.append((sid, it["id"], f["name"], it["wikiName"], f["value"], client, wiki_sell, s["name"], reason))
                changes.append((sid, s["name"], "withheld", it["id"], -1, it["wikiName"], reason))
                continue
            keep.append(it)
        s["items"] = items = keep
        # 4. Refill a declared-full store from its hidden rows.
        if sid in overflow:
            general = bool(s.get("isGeneralStore"))
            cap = GRID - 1 if general else GRID
            m = overflow[sid]
            wiki = pages.get(s["name"], [])
            while len(items) < cap and m["hidden"]:
                hid = m["hidden"].pop(0)
                rows = [r for r in wiki if r["sold_item"].strip().lower() == names[hid].lower() and not is_free(r)]
                if not rows: raise SystemExit("store %d: hidden row %d %r has no paid wiki row" % (sid, hid, names[hid]))
                entry = paid_entry(rows[0], hid)
                items.append(entry)
                changes.append((sid, s["name"], "unhidden", hid, entry["amount"], entry["wikiName"], "grid slot freed; hidden row returns in wiki order"))
            m["shown"] = len(items)
            m["wiki"] = len(items) + len(m["hidden"])
            if len(items) < cap:
                m["drop"] = True

    # Every routed row must now be a non-Convert id.
    for s in shops:
        if s["shopId"] in routed:
            for it in s["items"]:
                if it["id"] in convert: raise SystemExit("still Convert-only: store %d item %d" % (s["shopId"], it["id"]))
            ids = [it["id"] for it in s["items"]]
            if len(ids) != len(set(ids)): raise SystemExit("store %d repeats an item id" % s["shopId"])

    counts = collections.Counter(c[2] for c in changes)
    print("changes:", dict(counts))
    print("free-sample rows %d in %d stores; withheld %d rows" % (len(free_rows), len(set(r[0] for r in free_rows)), len(withheld)))
    for sid, m in overflow.items():
        print("manifest store.%d=%d,%d hidden=%d%s" % (sid, m["shown"], m["wiki"], len(m["hidden"]), " (no longer full: dropped)" if m.get("drop") else ""))
    if not write: return
    out = io.StringIO(); json.dump(shops, out, indent=2); out.write("\n")
    with open(SHOPS, "w", encoding="utf-8", newline="\n") as f: f.write(out.getvalue())
    new_lines = []
    for line in overflow_lines:
        if line.startswith("store."):
            sid = int(line.split("=", 1)[0][len("store."):])
            m = overflow[sid]
            if m.get("drop"): continue
            line = "store.%d=%d,%d%s" % (sid, m["shown"], m["wiki"], ("," + " ".join(map(str, m["hidden"]))) if m["hidden"] else "")
        new_lines.append(line)
    with open(OVERFLOW, "w", encoding="utf-8", newline="\n") as f: f.write("\n".join(new_lines))
    with open(FREE_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Round 6 (economy): wiki free samples (\"Sample item\"; storeline sell = 0/Free), shown in the shop's\n")
        f.write("# varp-305 section (client scripts 6087/6089: price text \"Free!\", options Take 1..All).\n")
        f.write("# container = the retail items container whose default stock list (cache opcode 21) equals this\n")
        f.write("# store's free rows item for item and quantity for quantity (reports/r6-economy-inv-stock-950.tsv).\n")
        f.write("# Stock is per player (wiki Update:Personalised Shops) and saved on feature tag 24.\n")
        f.write("# storeId\tcontainer\tcontainerSize\titemId\tstock\twikiName\tstore\tidenticalContainers\n")
        for r in free_rows: f.write("\t".join(map(str, r)) + "\n")
    with open(WITHHELD_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Round 6 (economy): wiki store rows NOT stocked. The 950 cache values these items at 0 or 1, the\n")
        f.write("# client's price script 2720 therefore prints 1, and the wiki price is at least ten times that; the\n")
        f.write("# 950 cache carries no retail price for them. Boot-verified by Native950ShopEconomy.\n")
        f.write("# storeId\titemId\tcacheName\twikiName\tcacheValue\tclientPrice\twikiPrice\tstore\treason\n")
        for r in withheld: f.write("\t".join(map(str, r)) + "\n")
    # The hidden-row report in round 3's format, with this round's remaps and returned rows applied.
    remapped = dict(((c[0], c[3]), c[4]) for c in changes if c[2] == "remap-hidden")
    unhidden = set((c[0], c[3]) for c in changes if c[2] == "unhidden")
    src = open(OVERFLOW_R3, encoding="utf-8").read().split("\n")
    out_lines, slot_of = [], collections.Counter()
    for line in src:
        if not line or line.startswith("#") or line.startswith("shopId"):
            if line.startswith("#"): line = "# Wiki store rows past slot 40 of the 1265 stock grid (container 139 holds 40); round 6 (economy): Convert-only ids remapped, rows a freed slot took back removed."
            out_lines.append(line); continue
        c = line.split("\t"); sid, hid = int(c[0]), int(c[5])
        if (sid, hid) in unhidden: continue
        hid = remapped.get((sid, hid), hid)
        m = overflow[sid]
        c[2], c[3], c[4], c[5] = str(m["wiki"]), str(m["shown"]), str(m["shown"] + slot_of[sid]), str(hid)
        slot_of[sid] += 1
        out_lines.append("\t".join(c))
    with open(OVERFLOW_R6_OUT, "w", encoding="utf-8", newline="\n") as f: f.write("\n".join(out_lines))
    with open(CHANGES_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Round 6 (economy) changes to data/items/shops.json (tools/economy_shop_rows_950.py)\n")
        f.write("# storeId\tstore\tchange\titem\tnewValue\twikiName\tevidence\n")
        for c in changes: f.write("\t".join(map(str, c)) + "\n")
    print("written")


if __name__ == "__main__":
    main("--write" in sys.argv)

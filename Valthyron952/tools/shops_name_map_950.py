#!/usr/bin/env python3
"""Resolve the wiki store rows batch 2 dropped, and record what the 40-slot grid truncates.

Batch 2 resolved a wiki `storeline` row by its item NAME in `dumps/items.txt`. 133 rows carry a
wiki PAGE title rather than an item name - the colour and variant pages ("Boots (grey)", "Cape
(red)", "Toy horsey (brown)", "Fremennik cloak (green)") whose cache name is the base name shared
by every colour - so they resolved to nothing and were dropped, and Barker's Haberdashery, whose
every row is such a page, was skipped entirely.

The disambiguator is the wiki's own `infobox_item` id for that page: one request per distinct page
title (cached in temp/top50/wiki/shopsfix/wiki-item-ids.json), accepted only when the id really
exists in `dumps/items.txt` and its 950 name equals the wiki's `item_name`. Nothing is guessed: a
page with no id, or an id whose 950 name disagrees, stays dropped and is reported.

The same pass records what the 40-slot stock container (`ItemsContainerDefinitions` 139) truncates:
for every store the full ordered row list is rebuilt and the rows past slot 40 are written out, so
the rows the grid cannot show are named instead of silently disappearing.

    python tools/shops_name_map_950.py            # report only
    python tools/shops_name_map_950.py --write    # update shops.json, the routes and the manifests
"""

import collections
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import harvest_shops_wiki_950 as H

WT = H.WT
CACHE = os.path.join(H.ROOT, "temp/top50/wiki/shopsfix")
IDS = os.path.join(CACHE, "wiki-item-ids.json")
OVERFLOW_TSV = os.path.join(WT, "reports/r2-shopsfix-stock-overflow.tsv")
NAMEMAP_TSV = os.path.join(WT, "reports/r2-shopsfix-name-map.tsv")
OVERFLOW_PINS = os.path.join(WT, "resources/native950/shop-stock-overflow-950.properties")
USER_AGENT = "950RevTest-top50-pass/1.0 (local research)"


def load_id_cache():
    if os.path.exists(IDS):
        with open(IDS, encoding="utf-8") as f:
            return json.load(f)
    return {}


def save_id_cache(cache):
    os.makedirs(CACHE, exist_ok=True)
    with open(IDS, "w", encoding="utf-8", newline="\n") as f:
        json.dump(cache, f, indent=1, sort_keys=True)
        f.write("\n")


def fetch_item_id(page, cache):
    """The wiki's infobox_item id and name for one page title; cached on disk."""
    if page in cache:
        return cache[page]
    query = ("bucket('infobox_item').select('page_name','item_id','item_name')"
             ".where('page_name','%s').limit(5).run()" % page.replace("'", "\\'"))
    url = ("https://runescape.wiki/api.php?action=bucket&format=json&query="
           + urllib.parse.quote(query, safe=""))
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        body = json.load(response)
    rows = body.get("bucket") or []
    result = None
    for row in rows:
        ids = row.get("item_id") or []
        if ids:
            result = {"id": int(ids[0]), "name": row.get("item_name") or "", "ids": [int(i) for i in ids]}
            break
    cache[page] = result
    time.sleep(0.2)
    return result


def describe_non_item(page, cache):
    """Why a wiki store row names no item: the page's own infobox says what it is instead."""
    key = "!kind:" + page
    if key in cache:
        return cache[key]
    url = "https://runescape.wiki/w/" + urllib.parse.quote(page.replace(" ", "_"), safe="/():'")
    request = urllib.request.Request(url + "?action=raw", headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            text = response.read().decode("utf-8", "replace")
    except Exception as failure:                                    # noqa: BLE001 - reported, not raised
        text = ""
        answer = "wiki page unreadable (%s)" % failure
    else:
        answer = "wiki page has no infobox_item"
    box = re.search(r"\{\{\s*Infobox\s+([A-Za-z ]+)", text)
    if box:
        identifier = re.search(r"\|\s*id\s*=\s*(\d+)", text)
        answer = "wiki page is an Infobox %s%s, not an item" % (
            box.group(1).strip(), (" (id %s)" % identifier.group(1)) if identifier else "")
    cache[key] = answer
    time.sleep(0.2)
    return answer


def newline_of(path):
    """The line ending a pre-existing file already uses; a rewrite must not change it."""
    if not os.path.exists(path):
        return "\n"
    with open(path, "rb") as f:
        head = f.read(4096)
    return "\r\n" if b"\r\n" in head else "\n"


def cache_names():
    """950 id -> name, from dumps/items.txt, excluding noted/lent/bound/shard rows."""
    names = {}
    with open(H.ITEMS, encoding="utf-8", errors="replace") as f:
        for line in f:
            if line.startswith("#"):
                continue
            p = line.rstrip("\n").split("\t")
            if len(p) < 2 or not p[0].isdigit():
                continue
            details = p[2] if len(p) > 2 else ""
            if any(flag in details for flag in ("noted", "lent", "bound", "shard")):
                continue
            names[int(p[0])] = p[1]
    return names


def full_rows(page, rows, by_name, id_cache, names, resolved, unresolved):
    """Every usable row of one wiki store page, in wiki order, with no 40-slot truncation."""
    votes = collections.Counter((r.get("store_currency") or ["?"])[0].strip().lower() for r in rows)
    currency_name = votes.most_common(1)[0][0]
    currency = H.CURRENCIES.get(currency_name)
    if currency is None:
        return None, None
    items, seen, taken = [], set(), set()
    for r in rows:
        name = (r.get("sold_item") or "").strip()
        if not name or name in seen:
            continue
        if (r.get("store_currency") or ["?"])[0].strip().lower() != currency_name:
            continue
        item_id, _ = H.resolve_item(name, by_name)
        source = "name"
        if item_id is None:
            # A wiki PAGE title, not an item name: take the page's own infobox id and accept it
            # only when the 950 cache agrees about the name behind it.
            info = fetch_item_id(name, id_cache)
            if not info:
                unresolved.append((page, name, "not an item: " + describe_non_item(name, id_cache)))
                continue
            cached = names.get(info["id"])
            if cached is None:
                unresolved.append((page, name, "wiki id %d is not an unnoted 950 item" % info["id"]))
                continue
            if info["name"] and cached != info["name"]:
                unresolved.append((page, name, "wiki id %d is '%s' in 950, wiki calls it '%s'"
                                   % (info["id"], cached, info["name"])))
                continue
            # The page title must be the 950 name plus a qualifier - that is what makes this a
            # colour/variant page of the item the cache names without it. ShopsFixPinProbe has
            # always required it of the shipped data; checking it here too means a page that fails
            # it (the Farmers' Market's "Common brown rabbit (tutorial)", whose infobox id 43959 is
            # "Common brown rabbit (unchecked buck)" in 950) is reported rather than shipped and
            # then rejected at the pin probe. Round 3; a no-op for round 2's 121 resolved rows.
            if not (name.startswith(cached + " (") and name.endswith(")")):
                unresolved.append((page, name, "wiki id %d is '%s' in 950; the page title does not qualify that name"
                                   % (info["id"], cached)))
                continue
            item_id = info["id"]
            source = "wiki-id"
            resolved.append((page, name, item_id, cached))
        # Two differently titled wiki rows can resolve to the SAME 950 item (the Farmers' Market
        # lists "Small animal pen kit" and "Small animal pen kit (tutorial)", both item 43961). A
        # store may only carry an id once: the grid draws one container, ShopViewer.nativeSaleSlot
        # finds the first row and the restock would then never reach the second. Round 3; a no-op
        # for every store harvested before it, none of which repeats an id.
        if item_id in taken:
            unresolved.append((page, name, "duplicate of an earlier row: 950 item %d" % item_id))
            seen.add(name)
            continue
        amount = H.parse_int(r.get("store_stock"))
        if amount is None:
            if r.get("store_stock_infinite"):
                amount = H.INFINITE_STOCK
            else:
                continue
        # Reserve the id only once the row is actually going to be shipped. Reserving it above, before
        # the stock amount was parsed, meant a row dropped for a missing amount still burned its id and
        # made a LATER row carrying the same id look like a duplicate of a row that was never shipped.
        # No shipped store is affected today; this keeps the reservation and the row in step.
        taken.add(item_id)
        sell = H.parse_int(r.get("store_sell_price"))
        buy = H.parse_int(r.get("store_buy_price"))
        if sell is None:
            sell = 0
        entry = collections.OrderedDict()
        entry["id"] = item_id
        entry["amount"] = max(0, amount)
        entry["price"] = max(0, sell)
        if buy is None or buy <= 0:
            entry["noBuyback"] = True
        entry["wikiSell"] = sell
        entry["wikiBuy"] = buy if buy is not None else -1
        entry["wikiName"] = name
        if source != "name":
            entry["wikiIdSource"] = True
        items.append(entry)
        seen.add(name)
    return currency, items


def main():
    write = "--write" in sys.argv
    merchants, matched, ambiguous, unmatched, excluded, pages, stock, by_name = H.load_join()
    shipped = H.read_json_lenient(H.SHOPS)
    for s in shipped:
        if s.get("shopId", 0) < H.FIRST_SHOP_ID:
            for i in s.get("items") or []:
                H.KNOWN_IDS.add(int(i["id"]))
    names = cache_names()
    id_cache = load_id_cache()
    resolved, unresolved = [], []

    by_page = collections.OrderedDict()
    for m in sorted(matched, key=lambda r: (r["page"], r["npcId"])):
        by_page.setdefault(m["page"], []).append(m)

    existing = {s.get("name"): s for s in shipped if s.get("shopId", 0) >= H.FIRST_SHOP_ID}
    next_id = max([H.FIRST_SHOP_ID - 1] + [s["shopId"] for s in existing.values()]) + 1

    overflow, added, new_stores, mismatches = [], [], [], []
    try:
        for page, page_merchants in by_page.items():
            rows = stock.get(page, [])
            if not rows:
                continue
            currency, items = full_rows(page, rows, by_name, id_cache, names, resolved, unresolved)
            if not items:
                continue
            store = existing.get(page)
            info = pages.get(page) or {}
            general = "general store" in (info.get("type") or "").lower()
            # A general store must keep at least one free slot: that is where an item a player
            # sells it lands, and the grid holds the stock and the sold items in the same 40 rows.
            cap = H.GRID_SLOTS - 1 if general else H.GRID_SLOTS
            kept = items[:cap]
            if len(kept) == cap:
                overflow.append((page, store["shopId"] if store else -1, len(items), len(kept), items[cap:]))
            if store is None:
                new_stores.append((page, currency, kept, page_merchants))
                continue
            before = [int(i["id"]) for i in store.get("items") or []]
            after = [int(i["id"]) for i in kept]
            if before != after:
                gained = [i for i in kept if int(i["id"]) not in set(before)]
                lost = [i for i in before if i not in set(after)]
                if lost:
                    mismatches.append((page, store["shopId"], lost))
                if gained:
                    added.append((page, store["shopId"], gained))
                store["items"] = kept
    finally:
        save_id_cache(id_cache)

    print("resolved by wiki id: %d rows over %d pages" % (len(resolved), len(set(p for p, _, _, _ in resolved))))
    print("still unresolved:    %d rows" % len(unresolved))
    print("stores gaining rows: %d" % len(added))
    print("stores losing rows:  %d %s" % (len(mismatches), [m[0] for m in mismatches]))
    print("new stores:          %d %s" % (len(new_stores), [n[0] for n in new_stores]))
    print("stores over %d slots: %d" % (H.GRID_SLOTS, len(overflow)))
    for page, shop_id, total, kept, dropped in overflow:
        print("  OVERFLOW %-45s shop %4d %3d wiki rows, %d shown, %d off the grid" % (page, shop_id, total, kept, len(dropped)))
    for page, name, why in unresolved:
        print("  UNRESOLVED %-40s %-35s %s" % (page, name, why))

    if not write:
        return

    for page, currency, kept, page_merchants in new_stores:
        store = collections.OrderedDict()
        store["shopId"] = next_id
        next_id += 1
        store["name"] = page
        store["npcIds"] = sorted(set(m["npcId"] for m in page_merchants))
        if currency != "GP":
            store["currency"] = currency
        store["items"] = kept
        info = pages.get(page) or {}
        if "general store" in (info.get("type") or "").lower():
            store["isGeneralStore"] = True
        store["wikiPage"] = "https://runescape.wiki/w/" + page.replace(" ", "_")
        store["wikiType"] = info.get("type") or ""
        store["merchants"] = [dict(npcId=m["npcId"], name=m["name"], slot=m["optionSlot"], option=m["option"])
                              for m in page_merchants]
        shipped.append(store)
        existing[page] = store
    # A store created in this run had no id while the overflow rows were collected.
    overflow = [(page, existing[page]["shopId"] if shop_id < 0 else shop_id, total, kept, dropped)
                for page, shop_id, total, kept, dropped in overflow]

    with open(H.SHOPS, "w", encoding="utf-8", newline=newline_of(H.SHOPS)) as f:
        json.dump(shipped, f, indent=2)
        f.write("\n")

    # Routes: rebuilt for every harvested store, exactly as the batch-2 harvester writes them.
    routes = []
    for page, page_merchants in by_page.items():
        store = existing.get(page)
        if store is None:
            continue
        groups = collections.OrderedDict()
        for m in page_merchants:
            groups.setdefault((m["name"], m["option"]), []).append(m["npcId"])
        for (name, option), ids in groups.items():
            row = collections.OrderedDict([("npcIds", sorted(ids)), ("npcName", name), ("shopId", store["shopId"])])
            if option != "Trade":
                row["option"] = option
            routes.append(row)
    with open(H.ROUTES, "w", encoding="utf-8", newline=newline_of(H.ROUTES)) as f:
        json.dump(routes, f, indent=2)
        f.write("\n")

    with open(NAMEMAP_TSV, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Wiki store rows resolved by the page's own infobox_item id, confirmed against dumps/items.txt\n")
        f.write("page\twikiRow\t950Id\t950Name\n")
        for page, name, item_id, cached in resolved:
            f.write("%s\t%s\t%d\t%s\n" % (page, name, item_id, cached))
        f.write("\n# still unresolved\n")
        for page, name, why in unresolved:
            f.write("%s\t%s\t%s\n" % (page, name, why))

    with open(OVERFLOW_TSV, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Wiki store rows past slot %d of the 1265 stock grid (container 139 holds %d).\n"
                % (H.GRID_SLOTS, H.GRID_SLOTS))
        f.write("shopId\tpage\twikiRows\tshown\tdroppedSlot\t950Id\twikiName\twikiSell\twikiBuy\tstock\n")
        for page, shop_id, total, kept, dropped in overflow:
            for offset, row in enumerate(dropped):
                f.write("%d\t%s\t%d\t%d\t%d\t%d\t%s\t%d\t%d\t%d\n"
                        % (shop_id, page, total, kept, kept + offset, row["id"], row["wikiName"],
                           row["wikiSell"], row["wikiBuy"], row["amount"]))

    with open(OVERFLOW_PINS, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Stores filling the 1265 stock grid (container 139, %d slots; a general store keeps one\n" % H.GRID_SLOTS)
        f.write("# slot free for what a player sells it).\n")
        f.write("#   store.<shopId>=<rows shown>,<wiki rows>[,<950 id of each hidden row, in wiki order>]\n")
        f.write("# Verified at boot by Native950ShopStockLimits: a store that reaches its cap without a row\n")
        f.write("# here, or ships more rows than the grid holds, stops the server instead of losing an item.\n")
        f.write("# The hidden ids are what the store's own counter cannot show; round 3 names them to the\n")
        f.write("# player when the shop opens, so the truncation is visible in game and not only in a report.\n")
        f.write("grid.slots=%d\n" % H.GRID_SLOTS)
        for page, shop_id, total, kept, dropped in sorted(overflow, key=lambda o: o[1]):
            hidden = " ".join(str(row["id"]) for row in dropped)
            f.write("store.%d=%d,%d%s\n" % (shop_id, kept, total, ("," + hidden) if hidden else ""))
    print("wrote", H.SHOPS, H.ROUTES, NAMEMAP_TSV, OVERFLOW_TSV, OVERFLOW_PINS)


if __name__ == "__main__":
    main()

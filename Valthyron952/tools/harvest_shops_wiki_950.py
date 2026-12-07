#!/usr/bin/env python3
"""Harvest retail shop stocks for the merchants placed in the 950 world (TOP50 #3, batch 2).

Sources (all read-only; nothing is crawled):
  * the placed-merchant table written by MerchantInventoryProbe (npcId, 950 name, option slot, tile);
  * the RS3 wiki Bucket exports `infobox_shop` (page -> owner/type/location) and `storeline`
    (page -> item, stock, prices, currency, flags), cached under temp/top50/wiki/shops/;
  * dumps/items.txt for exact-name item id resolution (unnoted, lowest id; ambiguities reported).

Modes:
  analyze  (default) print the join: matched / ambiguous / unmatched merchants and the shops
  --write  write data/items/shops.json (keeping a .bak-batch2-<stamp>), regenerate the routing rows
           in resources/native950/shops-950.json, and write reports/top50-shops-batch2-harvest.tsv

Retail prices are NOT copied into the engine for coin and Tokkul shops: the 950 client prints the
price it computes itself (scripts 2720/6077; see Native950ShopPrices), so the wiki price is only
recorded next to the client price (ShopBatch2Pins compares them). Trading-stick rows also follow the
client's default formula; the wiki price is kept in the row for the comparison.

Stock grid limit: shop stock container 139 holds 40 slots (ItemsContainerDefinitions), so a store
with more than 40 distinct rows is truncated to its first 40 and reported as such.
"""
import io, json, os, re, sys, time, collections
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
ROOT = "C:/Users/developer/Desktop/950RevTest"
WT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MERCHANTS = os.path.join(ROOT, "temp/top50/out/shops-merchants.tsv")
BUCKETS = os.path.join(ROOT, "temp/top50/wiki/shops")
ITEMS = os.path.join(ROOT, "dumps/items.txt")
SHOPS = os.path.join(WT, "data/items/shops.json")
ROUTES = os.path.join(WT, "resources/native950/shops-950.json")
REPORT = os.path.join(WT, "reports/top50-shops-batch2-harvest.tsv")
FIRST_SHOP_ID = 2000
GRID_SLOTS = 40          # container 139 capacity
INFINITE_STOCK = 1000    # wiki "infinite" rows on a 1265 shop: bounded local stand-in, reported

# Towns, for merchants whose wiki owner name is shared by several shops ("Shopkeeper").
TOWNS = [
    ("Lumbridge", 3195, 3190, 3250, 3265), ("Varrock", 3160, 3370, 3330, 3520), ("Falador", 2930, 3320, 3010, 3400),
    ("Al Kharid", 3260, 3130, 3335, 3210), ("Draynor Village", 3070, 3240, 3125, 3285), ("Port Sarim", 2995, 3190, 3060, 3265),
    ("Rimmington", 2925, 3190, 2975, 3245), ("Edgeville", 3070, 3480, 3115, 3525), ("Taverley", 2870, 3400, 2945, 3520),
    ("Burthorpe", 2880, 3520, 2940, 3570), ("Catherby", 2790, 3415, 2835, 3465), ("Seers' Village", 2680, 3460, 2745, 3505),
    ("East Ardougne", 2630, 3270, 2700, 3345), ("West Ardougne", 2440, 3270, 2560, 3345), ("Yanille", 2530, 3070, 2625, 3110),
    ("Canifis", 3470, 3465, 3525, 3515), ("Shilo Village", 2820, 2935, 2885, 2995), ("Nardah", 3390, 2870, 3455, 2935),
    ("Pollnivneach", 3325, 2945, 3385, 3015), ("Rellekka", 2595, 3640, 2700, 3715), ("Brimhaven", 2740, 3130, 2815, 3205),
    ("Musa Point", 2880, 3125, 2935, 3175), ("Tai Bwo Wannai", 2760, 3040, 2830, 3130), ("Etceteria", 2590, 3855, 2635, 3905),
    ("Zanaris", 2360, 4400, 2480, 4500), ("Menaphos", 3170, 2640, 3325, 2840), ("Anachronia", 5390, 2280, 5500, 2400),
    ("Fort Forinthry", 3400, 1500, 3520, 1600), ("Prifddinas", 2100, 3200, 2300, 3400), ("Lletya", 2300, 3140, 2360, 3200),
    ("Keldagrim", 2800, 10100, 2900, 10250), ("Tree Gnome Stronghold", 2380, 3400, 2500, 3520), ("Tree Gnome Village", 2500, 3140, 2560, 3180),
    ("Barbarian Village", 3070, 3410, 3100, 3450), ("Lunar Isle", 2080, 3900, 2140, 3940), ("Mos Le'Harmless", 3660, 2950, 3720, 3010),
    ("Miscellania", 2500, 3840, 2560, 3900), ("Port Phasmatys", 3660, 3460, 3700, 3510), ("Jatizso", 2380, 3790, 2430, 3830),
    ("Neitiznot", 2300, 3780, 2360, 3830), ("Ape Atoll", 2690, 2690, 2820, 2810), ("Wizards' Tower", 3095, 3150, 3120, 3175),
    ("Dorgesh-Kaan", 2690, 5250, 2760, 5380), ("Oo'glog", 2520, 2820, 2600, 2880), ("Piscatoris", 2320, 3630, 2360, 3700),
    ("Daemonheim", 3420, 3700, 3480, 3760), ("Gu'Tanoth", 2500, 3020, 2560, 3070), ("Witchaven", 2700, 3270, 2740, 3300),
    ("TzHaar City", 4580, 5040, 4700, 5180), ("Karamja", 2700, 3100, 2960, 3300), ("Lumbridge Swamp", 3170, 3150, 3260, 3200),
    ("Wilderness", 2940, 3525, 3390, 3970), ("Sophanem", 3270, 2740, 3330, 2810), ("City of Um", 1000, 1600, 1200, 1800),
    ("Varrock Sewers", 3150, 9850, 3290, 9920), ("Ashdale", 2600, 3400, 2660, 3450), ("Feldip Hills", 2480, 2880, 2640, 2960),
]

# Ambiguous owners resolved by hand from the merchant's tile (see the audit report): twins named
# "(New Varrock)" lose to the surface shop; every slayer master's Trade is the coin "Slayer
# Equipment" store (Slayer Rewards is a points store on another interface).
OVERRIDES = {
    520: "Lumbridge General Store", 521: "Lumbridge General Store", 522: "Varrock General Store", 523: "Varrock General Store",
    524: "Al Kharid General Store", 525: "Al Kharid General Store", 526: "Falador General Store", 527: "Falador General Store",
    528: "Edgeville General Store", 529: "Edgeville General Store", 530: "Rimmington General Store", 531: "Rimmington General Store",
    551: "Varrock Sword Shop", 552: "Varrock Sword Shop", 535: "Zanaris General Store", 11678: "Karamja General Store",
    24551: "Goods of Menaphos", 546: "Zaff's Superior Spellcasting", 548: "Thessalia's Fine Clothes", 549: "Horvik's Armour Shop",
    550: "Lowe's Archery Emporium", 5913: "Aubury's Rune Shop", 920: "Urist's Crafting Supplies",
    1597: "Slayer Equipment", 1598: "Slayer Equipment", 6537: "Slayer Equipment", 7780: "Slayer Equipment", 8275: "Slayer Equipment",
    8464: "Slayer Equipment", 8465: "Slayer Equipment", 8466: "Slayer Equipment", 8467: "Slayer Equipment", 9085: "Slayer Equipment",
    20112: "Slayer Equipment", 26558: "Slayer Equipment", 27734: "Slayer Equipment",
    1780: "Larry's Wilderness Cape Shop", 5113: "Hunting Supplies (Feldip Hunter area)", 6893: "Pet Shop (Taverley)",
    14866: "Magestix's Summoning Shop", 19785: "The Max Cape Marketplace", 26397: "Irwinsson's Hunter Supplies",
    32589: "Fishing Shop (Wendlewick)", 32717: "Summoning Supplies (Pikkenflix)", 2520: "Gabooty's Tai Bwo Wannai Cooperative",
}
# Verified alternate identities that are not in a placement table (kept from batch 1).
EXTRA_MERCHANTS = {12261: ("Gerrant", 3, "Trade", "Gerrant's Fishy Business")}
# Not 1265 coin/Tokkul/trading-stick shops, or owned by another native handler (see the audit).
EXCLUDE_IDS = {
    2240, 2241, 19911, 19912, 19913, 19914, 19915, 24539, 24540, 24541, 24542, 24853, 24854,   # Grand Exchange clerks
    3373, 3705, 6815, 6873, 1191, 2861, 20109, 20110, 20111,                                    # Max, familiars, Vic, farmers' Exchange
    3021, 7557, 7558, 7559, 7561, 7563, 7564, 24796,                                            # tool leprechauns (Exchange, Native950Leprechaun)
    4247, 20105, 4250, 20309, 8029, 2548,                                                       # estate agents, sawmill (PlankSeller), Korvak, blackjack seller
    26937, 30350, 13106, 21056, 5956, 6070, 11226, 8032, 15417, 21781, 1055, 19785,             # chronotes / other-interface stores
    6988, 4472, 20229,                                                                          # Pikkupstix, Bogrog, Lord Amlodd: Native950SummoningShop owns their Trade
}
EXCLUDE_TYPES = {"minigames"}
CURRENCIES = {"coins": "GP", "tokkul": "TOKKUL", "trading sticks": "TRADING_STICKS"}

def town_of(x, y):
    for name, x1, y1, x2, y2 in TOWNS:
        if x1 <= x <= x2 and y1 <= y <= y2: return name
    return None

def strip_links(text):
    return re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]", r"\1", text or "")

def owners_of(text):
    out = []
    for target, display in re.findall(r"\[\[([^\]|]+)(?:\|([^\]]*))?\]\]", text or ""):
        out.append((target.split("#")[0].strip(), (display or target).strip()))
    return out

def load_merchants():
    rows = []
    with open(MERCHANTS, encoding="utf-8") as f:
        header = f.readline().rstrip("\n").split("\t")
        for line in f:
            p = line.rstrip("\n").split("\t")
            r = dict(zip(header, p))
            r["npcId"] = int(r["npcId"]); r["optionSlot"] = int(r["optionSlot"]); r["x"] = int(r["x"]); r["y"] = int(r["y"])
            rows.append(r)
    for npc_id, (name, slot, option, page) in EXTRA_MERCHANTS.items():
        rows.append(dict(npcId=npc_id, name=name, optionSlot=slot, option=option, x=0, y=0, sources="extra", page=page))
    return rows

def load_items():
    by_name = collections.defaultdict(list)
    with open(ITEMS, encoding="utf-8", errors="replace") as f:
        for line in f:
            if line.startswith("#"): continue
            p = line.rstrip("\n").split("\t")
            if len(p) < 2 or not p[0].isdigit(): continue
            details = p[2] if len(p) > 2 else ""
            if any(flag in details for flag in ("noted", "lent", "bound", "shard")): continue
            by_name[p[1]].append(int(p[0]))
    return by_name

_lower_index = None
KNOWN_IDS = set()   # ids the shipped shops.json already used: preferred among same-name candidates
def resolve_item(name, by_name):
    """Exact name, then case-insensitive; an id the shipped data already used, else the lowest
    unnoted id; returns (id, candidates)."""
    global _lower_index
    ids = by_name.get(name)
    if not ids:
        if _lower_index is None: _lower_index = {k.lower(): k for k in by_name}
        key = _lower_index.get(name.lower())
        ids = by_name.get(key) if key else None
    if not ids: return None, []
    known = [i for i in ids if i in KNOWN_IDS]
    return (min(known) if known else min(ids)), sorted(ids)

def parse_int(text):
    t = (text or "").strip().replace(",", "")
    return int(t) if re.fullmatch(r"-?\d+", t) else None

def load_join():
    merchants = load_merchants()
    by_name = load_items()
    shops = json.load(open(os.path.join(BUCKETS, "bucket-infobox_shop.json"), encoding="utf-8"))
    lines = json.load(open(os.path.join(BUCKETS, "bucket-storeline.json"), encoding="utf-8"))
    stock = collections.defaultdict(list)
    for row in lines:
        if row.get("is_historical"): continue
        stock[row["page_name"]].append(row)
    pages = {}
    owner_index = collections.defaultdict(list)   # display name (lower) -> [page]
    for s in shops:
        page = s["page_name"]; owners = owners_of(s.get("owner"))
        pages[page] = dict(page=page, owners=owners, type=(s.get("type") or "").strip(), location=strip_links(s.get("location")), members=s.get("is_members_only"))
        for target, display in owners:
            owner_index[display.lower()].append(page)
            base = re.sub(r"\s*\(.*\)$", "", target)
            if base.lower() != display.lower(): owner_index[base.lower()].append(page)
    for k in owner_index: owner_index[k] = sorted(set(owner_index[k]))

    matched, ambiguous, unmatched, excluded = [], [], [], []
    for m in merchants:
        if m["npcId"] in EXCLUDE_IDS: excluded.append(m); continue
        town = town_of(m["x"], m["y"]); m["town"] = town
        if m.get("page"):
            matched.append(m); continue
        if m["npcId"] in OVERRIDES:
            m["page"] = OVERRIDES[m["npcId"]]; matched.append(m); continue
        cands = owner_index.get(m["name"].lower(), [])
        cands = [c for c in cands if stock.get(c)]
        if len(cands) > 1 and town:
            narrowed = [c for c in cands if town.lower() in pages[c]["location"].lower()
                        or any(("(%s)" % town).lower() in t.lower() for t, d in pages[c]["owners"])]
            if len(narrowed) >= 1: cands = narrowed
        if len(cands) == 1: m["page"] = cands[0]; matched.append(m)
        elif len(cands) > 1: m["cands"] = cands; ambiguous.append(m)
        else: unmatched.append(m)
    kept = []
    for m in matched:
        page = pages.get(m["page"])
        if page is not None and page["type"].lower() in EXCLUDE_TYPES: excluded.append(m)
        else: kept.append(m)
    return merchants, kept, ambiguous, unmatched, excluded, pages, stock, by_name

def build_shops(matched, pages, stock, by_name):
    """One shop per wiki page; returns (shops, skipped_pages, notes)."""
    by_page = collections.OrderedDict()
    for m in sorted(matched, key=lambda r: (r["page"], r["npcId"])):
        by_page.setdefault(m["page"], []).append(m)
    shops, skipped, notes = [], [], []
    # Store ids are stable across harvests: a page keeps the id the shipped file gave it, a new
    # page takes the next id above every existing one.
    existing_ids = {s.get("name"): s["shopId"] for s in read_json_lenient(SHOPS) if s.get("shopId", 0) >= FIRST_SHOP_ID}
    next_id = max([FIRST_SHOP_ID - 1] + list(existing_ids.values())) + 1
    for page, merchants in by_page.items():
        rows = stock.get(page, [])
        if not rows: skipped.append((page, "no store rows")); continue
        currency_votes = collections.Counter((r.get("store_currency") or ["?"])[0].strip().lower() for r in rows)
        currency_name = currency_votes.most_common(1)[0][0]
        currency = CURRENCIES.get(currency_name)
        if currency is None: skipped.append((page, "currency %s not a 1265 client code" % currency_name)); continue
        items, seen = [], set()
        for r in rows:
            name = (r.get("sold_item") or "").strip()
            row_currency = (r.get("store_currency") or ["?"])[0].strip().lower()
            if not name or name in seen: continue
            if row_currency != currency_name: notes.append((page, name, "row currency %s differs from the shop's %s; skipped" % (row_currency, currency_name))); continue
            item_id, cands = resolve_item(name, by_name)
            if item_id is None: notes.append((page, name, "no 950 item with that exact name; skipped")); continue
            if len(cands) > 1: notes.append((page, name, "ambiguous 950 name, lowest id %d chosen of %s" % (item_id, cands)))
            amount = parse_int(r.get("store_stock"))
            if amount is None:
                if r.get("store_stock_infinite"): amount = INFINITE_STOCK; notes.append((page, name, "wiki infinite stock; local stand-in %d" % INFINITE_STOCK))
                else: notes.append((page, name, "stock %r unusable; skipped" % r.get("store_stock"))); continue
            sell = parse_int(r.get("store_sell_price")); buy = parse_int(r.get("store_buy_price"))
            if sell is None: sell = 0; notes.append((page, name, "wiki sell price %r; client price applies" % r.get("store_sell_price")))
            elif sell == 0: notes.append((page, name, "free sample on the wiki; the client prints its own price (see prices report)"))
            entry = {"id": item_id, "amount": max(0, amount), "price": max(0, sell)}
            if buy is None or buy <= 0: entry["noBuyback"] = True
            entry["wikiSell"] = sell; entry["wikiBuy"] = buy if buy is not None else -1; entry["wikiName"] = name
            items.append(entry); seen.add(name)
        if not items: skipped.append((page, "no usable rows")); continue
        if len(items) > GRID_SLOTS:
            notes.append((page, "*", "%d rows exceed the 40-slot stock container; first 40 kept" % len(items)))
            items = items[:GRID_SLOTS]
        info = pages.get(page) or {}
        general = "general store" in (info.get("type") or "").lower()
        if general and len(items) >= GRID_SLOTS:
            notes.append((page, "*", "general store has no free slots for sold items"))
        shop = collections.OrderedDict()
        if page in existing_ids: shop["shopId"] = existing_ids[page]
        else: shop["shopId"] = next_id; next_id += 1
        shop["name"] = page
        shop["npcIds"] = sorted(set(m["npcId"] for m in merchants))
        if currency != "GP": shop["currency"] = currency
        shop["items"] = items
        if general: shop["isGeneralStore"] = True
        shop["wikiPage"] = "https://runescape.wiki/w/" + page.replace(" ", "_")
        shop["wikiType"] = info.get("type") or ""
        shop["merchants"] = [dict(npcId=m["npcId"], name=m["name"], slot=m["optionSlot"], option=m["option"]) for m in merchants]
        shops.append(shop)
    return shops, skipped, notes

def read_json_lenient(path):
    with open(path, encoding="utf-8-sig", errors="replace") as f:
        return json.loads(re.sub(r",\s*([\]}])", r"\1", f.read()))

def write_outputs(shops, matched, skipped, notes):
    stamp = time.strftime("%Y%m%d-%H%M%S")
    existing = [s for s in read_json_lenient(SHOPS) if s.get("shopId", 0) < FIRST_SHOP_ID]
    covered = set(i for s in shops for i in s["npcIds"])
    retargeted = []
    for s in existing:
        ids = [i for i in s.get("npcIds") or [] if i in covered]
        if ids:
            s["npcIds"] = [i for i in s["npcIds"] if i not in covered]
            retargeted.append((s["shopId"], s["name"], ids))
            if not s["npcIds"]: del s["npcIds"]
    backup = SHOPS + ".bak-batch2-" + stamp
    os.replace(SHOPS, backup)
    with open(SHOPS, "w", encoding="utf-8", newline="\n") as f:
        json.dump(existing + shops, f, indent=2); f.write("\n")
    # Routing rows: one per (shop, 950 name, option label); regenerated from scratch.
    routes = []
    for s in shops:
        groups = collections.OrderedDict()
        for m in s["merchants"]:
            groups.setdefault((m["name"], m["option"]), []).append(m["npcId"])
        for (name, option), ids in groups.items():
            row = collections.OrderedDict([("npcIds", sorted(ids)), ("npcName", name), ("shopId", s["shopId"])])
            if option != "Trade": row["option"] = option
            routes.append(row)
    with open(ROUTES, "w", encoding="utf-8", newline="\n") as f:
        json.dump(routes, f, indent=2); f.write("\n")
    with open(REPORT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# TOP50 #3 batch 2 harvest (%s). shops=%d routes=%d merchants=%d\n" % (stamp, len(shops), len(routes), len(covered)))
        f.write("shopId\tpage\tcurrency\tgeneral\tnpcIds\trows\twikiPage\n")
        for s in shops:
            f.write("%d\t%s\t%s\t%s\t%s\t%d\t%s\n" % (s["shopId"], s["name"], s.get("currency", "GP"), s.get("isGeneralStore", False), ",".join(map(str, s["npcIds"])), len(s["items"]), s["wikiPage"]))
        f.write("\n# legacy rows whose merchants now route to retail shops (npcIds removed so dialogue and Trade agree)\n")
        for shop_id, name, ids in retargeted: f.write("%d\t%s\t%s\n" % (shop_id, name, ",".join(map(str, ids))))
        f.write("\n# skipped pages\n")
        for page, why in skipped: f.write("%s\t%s\n" % (page, why))
        f.write("\n# row notes\n")
        for page, name, why in notes: f.write("%s\t%s\t%s\n" % (page, name, why))
    print("wrote", SHOPS, "backup", backup)
    print("wrote", ROUTES, "routes", len(routes))
    print("wrote", REPORT)

def main():
    write = "--write" in sys.argv
    merchants, matched, ambiguous, unmatched, excluded, pages, stock, by_name = load_join()
    for s in read_json_lenient(SHOPS):
        if s.get("shopId", 0) < FIRST_SHOP_ID:
            for i in s.get("items") or []: KNOWN_IDS.add(int(i["id"]))
    shops, skipped, notes = build_shops(matched, pages, stock, by_name)
    print("merchants %d: matched %d, ambiguous %d, unmatched %d, excluded %d -> shops %d (%d rows), skipped pages %d, notes %d"
          % (len(merchants), len(matched), len(ambiguous), len(unmatched), len(excluded), len(shops), sum(len(s["items"]) for s in shops), len(skipped), len(notes)))
    if not write:
        for s in shops: print("  SHOP %4d %-45s %-15s %2d rows npc=%s" % (s["shopId"], s["name"], s.get("currency", "GP"), len(s["items"]), s["npcIds"]))
        for page, why in skipped: print("  SKIP %s: %s" % (page, why))
        for m in ambiguous: print("  AMBIG %5d %-28s %-18s -> %s" % (m["npcId"], m["name"], m["town"] or "-", m["cands"]))
        for m in unmatched: print("  NONE  %5d %-28s %-18s (%s,%s)" % (m["npcId"], m["name"], m["town"] or "-", m["x"], m["y"]))
        for page, name, why in notes: print("  NOTE %s | %s | %s" % (page, name, why))
        return
    write_outputs(shops, matched, skipped, notes)

if __name__ == "__main__":
    main()

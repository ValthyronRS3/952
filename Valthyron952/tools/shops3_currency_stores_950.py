#!/usr/bin/env python3
"""Route the zemomark store (1265 currency code 5), and record why code 4 has none.

Round 2 left codes 4 and 5 unbound. Client script 12750, re-decoded from this cache with the opcode
map in `protocol-analysis/ui-scripts-950-evidence.json`, settles what the client prints for them:

    case 4 -> inv_getnum(93, 31337)     item 31337 "Magic beans"
    case 5 -> inv_getnum(93, 34338)     item 34338 "Zemomark"

both straight out of the backpack, exactly as trading sticks are.

**Code 5 is routable.** Item 34338 is the wiki's own Zemomark, and NPC 20858 "Xuan", who carries a
Trade option in the cache and is placed in this world, owns `Xuan's Fresh Produce` on the wiki - a
five-row zemomark store whose every wiki price equals the price the 950 client computes for code 5
(see reports/r3-shops3-prices.tsv).

**Code 4 is NOT the player-owned farm.** The obvious candidates were the two Farmers' Markets, whose
wiki currency is "beans" and whose owners (25839 Granny Potterington, 26725 Prehistoric
Potterington) are placed and carry a "Farmers' Market" menu option. They are the wrong shop:

* the farm's beans are item **43968** ("Beans" in `dumps/items.txt`); the client's code-4 item is
  **31337**, which the wiki calls `Magic beans (Treasure Hunter)` - a different currency;
* enum 3295, the fixed price list script 2720 reads for code 4, holds 24 rows - a hoe at 750 and 23
  farming seeds - which match, item for item and price for price, the "Reward shop (Martin the
  Master Gardener)" table on the wiki's `Magic beans (Treasure Hunter)` page, and contain not one
  Farmers' Market row;
* routed as a code-4 shop the Farmers' Market would print the player's Treasure Hunter magic beans
  in the header and charge the client's value-derived price (1 bean for a chicken egg the wiki
  prices at 25).

Code 4's real store is Martin the Master Gardener's promotional reward shop, and Martin (NPC 3299)
has no shop option at all in the 950 cache (`[Talk to, null, Pickpocket, null, null]`), so there is
no merchant to route. The currency stays priced and supported; no store claims it.

This script is the round-2 harvester (`shops_name_map_950.py`) run with the zemomark currency added,
so every other store is rebuilt from the same sources and must come out unchanged. It writes the
round-3 report files rather than overwriting round 2's.

    python tools/shops3_currency_stores_950.py            # report only
    python tools/shops3_currency_stores_950.py --write    # update shops.json, the routes, the manifests
"""

import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import harvest_shops_wiki_950 as H          # noqa: E402
import shops_name_map_950 as N              # noqa: E402

WT = H.WT
WIKI = os.path.join(H.ROOT, "temp/top50/wiki/shops3")
ROUND2_IDS = os.path.join(H.ROOT, "temp/top50/wiki/shopsfix/wiki-item-ids.json")

# The 1265 currency code round 3 binds to a store. The key is the wiki's own `store_currency`
# value, lower-cased by the harvester. "beans" is deliberately absent: see the module docstring.
CURRENCIES = {"zemomark": "ZEMOMARK"}

# No extra merchants: Xuan (20858) is already in the placed-merchant TSV with his Trade option.
EXTRA = {}


def main():
    os.makedirs(WIKI, exist_ok=True)
    ids = os.path.join(WIKI, "wiki-item-ids.json")
    if not os.path.exists(ids) and os.path.exists(ROUND2_IDS):
        # Start from round 2's cache of wiki infobox_item ids so the new pages are the only fetches.
        shutil.copyfile(ROUND2_IDS, ids)

    H.CURRENCIES.update(CURRENCIES)
    H.EXTRA_MERCHANTS.update(EXTRA)
    N.CACHE = WIKI
    N.IDS = ids
    N.NAMEMAP_TSV = os.path.join(WT, "reports/r3-shops3-name-map.tsv")
    N.OVERFLOW_TSV = os.path.join(WT, "reports/r3-shops3-stock-overflow.tsv")
    N.main()

    if "--write" in sys.argv:
        stores = json.load(open(H.SHOPS, encoding="utf-8"))
        for store in stores:
            if store.get("currency") in CURRENCIES.values():
                print("  %s store %d %-45s %2d rows, merchants %s"
                      % (store["currency"], store["shopId"], store["name"], len(store["items"]),
                         store.get("npcIds")))


if __name__ == "__main__":
    main()

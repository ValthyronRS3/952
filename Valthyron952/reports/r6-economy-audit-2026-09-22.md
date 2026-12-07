# Round 6 stream `economy` - audit (2026-09-22)

Worktree `temp/top50/wt/r6-economy`, branch `r6/economy`, baseline **029136b**. Scope: survey synthesis
section 6, stream 6 (goals #3, #41 and #32 data only). Every figure below was re-measured in this
worktree against the read-only 950 cache and the RS3 wiki; survey numbers were not copied.

Evidence produced for this audit (probe sources are committed under `tools/`, outputs under
`reports/`):

- `tools/EconomyItemFacts.java` - cache facts per item (name, value, equip slot, inventory options,
  client buy price per currency code from `Native950ShopPrices`). Mode `convert` lists every item whose
  inventory option 1 is `Convert`: **710** ids (`reports/r6-economy-convert-ids-950.tsv`).
- `tools/EconomyInvRawDump.java` - raw bytes of all **951** items containers (index 2 group 5), decoded by
  `tools/economy_inv_stock_950.py` into `reports/r6-economy-inv-stock-950.tsv`.
- `tools/EconomyFreeSectionProbe.java` - component 1265:14..20 hashes and the free-section container
  candidates.
- Client scripts decoded with the complete round-3 map (`temp/top50/r6/survey/tools/cs2show.py`, 21,098 /
  21,098 scripts): 2720, 6083-6089, 6092, 6093, 6095, 6105, 6108, 1212.
- Wiki: `Sample item`, `Template:Sample item`, `Update:Personalised Shops`, `Lumbridge General Store`,
  `Varrock Sword Shop`, `Slayer Equipment (Burthorpe)`, `Fork handle`, `Examine`, `Ore boxes`, the
  `storeline` bucket (cached in `temp/top50/wiki/shops/`), `Module:GEPrices/GELimits/GEIDs` (cached by the
  survey, 22 Sep 2026 12:41:51 UTC), and a fresh Bucket export of `infobox_item`
  (`item_id`, `examine`, `item_name`; 33,861 rows, `temp/top50/wiki/r6-economy/`).

---

## A new cache fact that changes the free-sample design

The 950 items-container definitions carry **retail default stock lists**, which nothing in the engine
reads. `ItemsContainerDefinitions` only knows opcodes 2 (size) and 4 (a count-prefixed list); the 950
cache stores the list under **opcode 21**: `21, count(u8), count x (obj(u24), num(u16))`, then 0. The
engine's reader skips opcode 21 without consuming it and stops at the first zero byte, so it reports
"no stock" for every container. Decoded properly (`tools/economy_inv_stock_950.py`, 951 containers,
0 decode failures): **539** containers carry a stock list. The quantities agree with the wiki where the
wiki lists them (Aubury's paid runes: wiki stock 2,100 air/2,100 fire/700 mind; container 5: the same).

Two consequences for this stream:

1. **The free-sample ("Free!") containers are identified, not guessed.** For every routed store with
   wiki free-sample rows, exactly one container's stock list equals the wiki's free list, item for item and
   quantity for quantity, e.g. Lumbridge General Store -> **553** (tinderbox 1, hammer 1, bronze dagger 1,
   off-hand bronze dagger 1), Bob's Brilliant Axes -> **554** (the six bronze axes), Varrock Sword Shop ->
   **555**, Lowe's Archery Emporium -> **556** (30 bronze arrows, shortbow, longbow, 20 bronze javelins,
   300 bronze bolts), Aubury's Rune Shop -> **557** (30 air, 30 mind). 553-557 are consecutive. Full
   table in the implementation report.
2. **Retail uses one container per shop for the paid stock too**, and many are longer than 40 slots
   (Horvik's container 2 = 60 slots, Lowe's container 7 = 47). 151 of the 193 routed stores match a
   container's stock list exactly once the Convert-only ids below are remapped (20 more at >= 80%), and
   **no container stock list contains any of the 710 Convert-only ids**. This is independent cache
   evidence for the remap (Oziach's Armour = container 35 exactly, after 1127 -> 45543). Switching the
   paid grid (varp 304) from the shared container 139 to each store's own container would lift the
   40-row truncation; it is recorded under (c) as out of this stream's scope.

---

## (a) Defects

| # | Defect | Evidence | Player hits it |
|---|---|---|---|
| D1 | **210 routed shop rows in 25 stores are Convert-only legacy ids** sold for 1 coin and not wearable. | `EconomyItemFacts convert` x `data/items/shops.json`: 210 rows, 25 stores (Scavvo's Rune Store 25, Armour Shop (Anachronia) 24, ...). 1127 "Rune platebody": value 1, equip slot -1, options `[Convert,,,,drop]`, client price 1. 45543: value 4,168, slot 4, `[,Wear,,,drop]`, client price 41,680 = wiki (Oziach's Armour sells for 41,680, buys for 1,250). The wiki `Module:GEIDs` id for each row's wiki name is a non-Convert item with the same 950 name in all 210 rows. Also 20 hidden-row ids in the overflow manifest (`store.2076`, `store.2177`) are Convert-only. | Any armour/weapon shop (Oziach, Horvik, Varrock Sword Shop, Warriors' Guild). |
| D2 | **No boot check refuses a Convert-only id** in a shop table. | `Native950Shops.verifyCacheBindings` pins definitions but never reads option 1. | (enabler for D1) |
| D3 | **53 wiki free-sample rows in 17 stores are charged** as ordinary stock; the client's own "Free!" section is never used. | `ShopViewer.addPlayer` sends `varp 305 = -1`; prices come from `family.buyPrice` for every row. Lumbridge General Store charges 1,680 for its free bronze dagger. Script 6087 draws the container in varp 305 into 1265:14 cells (6089 instructions 12-27: family switch; 189-246: options `Take 1/5/10/50/500/All`; 484-489: price text `Free!`); 6108 labels the info panel `Take` / `Free!` when varp 299 = varp 305; 6087 registers the section's inv transmit on 1265:6 (instruction 131-137, script 6092). | First shop a new player opens. |
| D4 | **The harvester dropped the paid duplicate of every free row** (it de-duplicates by name and kept the free row first). | 29 paid rows missing in 12 of those stores, e.g. Lumbridge General Store's paid tinderbox (10 at 1 coin) and hammer (10 at 13), Aubury's paid air/mind runes (2,100/700 at 17). The retail paid containers confirm them (container 3 lists Tinderbox x10 and Hammer x10). | Lumbridge General Store has no buyable tinderbox or hammer once the free ones are gone. |
| D5 | **Seven "Fork handle" rows (125 stock, "free") are not free samples.** | Wiki `Fork handle`: "obtained by attempting to buy 4 candles from any candle seller ... will give the player a fork handle rather than any candles. The player will not be charged any coins ... The shop's stock of candles will still be reduced by 4. If there are fewer than 4 candles in stock, or ... fewer than 4 backpack spaces, they will not receive a fork handle". No retail container lists 24170. The client already labels the white candle's option 3 "Buy 4" (6089 instructions 212-218). The engine sells fork handles as a 125-stock row and "Buy 4" buys four candles. | Candle Shop and six general stores. |
| D6 | **27 rows whose cache value is 1 (or 0) sell for 1 coin where the wiki price is 10x-1,000,000x higher.** | Client price (script 2720 via `Native950ShopPrices`) vs wiki `store_sell_price`: Thalmund's Wares 8 rows (Greater ensouled cloth wiki 1,000,000), the three toy stores 3 rows each (K'ril Psssutsaroth 5,000, Ring of cabbage 3,000, Terrorbird mount 2,000), Matty Ock's Bronze mattock 1,500, both Slayer Equipment stores (Slayer gloves 200, Fishing explosive 60), Keg of beer 325, Pickled brain 50, Flies 10 (x2), Cup of tea 10. | City of Um, toy stores, Slayer masters. |
| D7 | **Item examine is not the RS3 examine.** Native backpack/equipment/bank Examine prints `<col=00ff00>GE: <cache value> gp</col> | <910 name-keyed text>`. The shop Sell tab and the bank/trade examine (`Inventory.sendExamine`) print a blue **`Item ID: n`** debug line, the text, and a green legacy "GE guide price" line. The shop grid's Examine is name-keyed. | `InventoryOptionsHandler.handleItemOption8` (7422-7487), `Inventory.java:663-671`, `ShopViewer.sendExamine`. `data/items/itemExamines.json` is keyed by **name**; Rune platebody reads "Provides excellent protection." where the wiki infobox (id 45543) says "A rune platebody.". The wiki `infobox_item` bucket gives a name-verified examine for **32,502** ids of this cache (rows kept only when the 950 name equals the infobox name). | Every examine. |
| D8 | **Ore-box capacity reads the boosted Mining level.** | `Native950OreBox.capacity` passes `getSkills().getLevel(MINING)`; a Mining potion opens the +20 milestone early. Wiki `Ore boxes`: capacity "is increased by 20 for most ores as the player **reaches** certain level milestones" (a level reached, not a temporary boost). | Miners using potions. |
| D9 | **Selling a taken sample back pays coins.** (Arises once D3 is fixed.) | Wiki `Sample item`: samples "are always separate from the actual stock of the shop, so if a player would like to sell their sample items back, they will return to the sample stock, unless the samples have respawned"; `Lumbridge General Store`: "trying to sell a sample back to the shop will result in the sample being replaced and no money gained." | Take-and-sell loop at a general store. |

## (b) Missing content the framework supports

- **Per-player free-sample stock (feature tag 24).** Wiki `Update:Personalised Shops` (2 Sep 2009): "The
  amount of stock you see in each shop is now unique to your account"; `Sample item`: samples are "always
  separate from the actual stock of the shop". So the sample stock is per player and separate from the
  shelf. No separate respawn rate is published ("once in a period of time, before the free samples
  restock"); the only published shop restock rule is `General stores`' "converges towards the default
  stock by 1% of the number of items (with a minimum of 1 item) each minute, based on the in-game
  clock", which this engine already applies to shelves and which the samples will share, stated as such.
- **`Native950GuidePrices`**: `Module:GEPrices`, `Module:GELimits`, `Module:GEIDs` (7,323 items, all ids
  present in the 950 cache; 7,016 exact name matches) as a pinned resource with a loader and unit test.
  Data only this round.
- **Examine by id** from the wiki infobox table (D7), with the wiki's stated rules for notes and stacks
  over 100,000 (`Examine`, "Value and stacking").

## (c) Out of reach this round, and why

- **The examine popup and the chatbox price line.** Wiki `Examine`: "an item's Grand Exchange price and
  High Level Alchemy value will be displayed in its examine popup. However, in the chatbox, only one would
  be displayed: the GE price for regular players and High Level Alchemy value for Ironman". The popup is
  client script 1212 ("GE guide price", "High level alchemy value"); the server trigger that feeds it is
  not derived, and the exact retail chat wording of the price line is not established. The stream brief
  asks for the text with no price; the price line is recorded as a conflict with the wiki for the user,
  and `Native950GuidePrices` now holds the data it would need.
- **Per-store paid containers (varp 304).** See the new cache fact above: a real, evidenced route to lift
  the 40-row truncation, but it touches the whole shop stack (the 139 pin, the stock-grid manifest, script
  2720's `varp 304 == 41` branch, ~190 container declarations). Deferred with the evidence file.
- **Oresome tiers (140/150)**: need the achievement system (#17).
- **Value-1 rows' retail price**: the 950 cache stores 1 and no enum or script supplies the wiki price;
  the rows are withheld with a named reason rather than sold at 1 or at an invented price.
- **Rows with a real cache value that still differ from the wiki by 10x or more** (15 rows: Thalmund's
  Necromancy runes/necroplasm at exactly 1/10 of the wiki, skillcape-shop hoods 5,000 vs 99,000, Jas
  hands 10 vs 1,000). The cache stores these values and the client prints them; per the brief the cache
  value is retail for this revision. Recorded, not withheld.
- **The Grand Exchange itself** (#32): blocked on the offer packet; not this round.

## Plan (priority order)

1. D1 + D2: remap the 210 rows (and the 20 manifest ids) to the wiki GE ids, pin the new ids, boot check
   refusing any Convert-only id in a routed store, the free table, the withheld manifest or the overflow
   manifest.
2. D3 + D4 + D5 + D9: move the free rows into a free-sample table bound to each store's retail container
   through varp 305; restore the dropped paid duplicates; route 1265:14 Info / Take 1-All / Examine; per-player
   free stock on tag 24; sell-back returns to the sample; fork handle on "Buy 4".
3. D6: withhold the 27 rows with a named reason each, boot-verified.
4. D7: examine by id, no `GE:` prefix, no `Item ID` line.
5. `Native950GuidePrices` import.
6. D8: base Mining level.
7. Acceptance through encrypted inputs, run against 029136b as well; JUnit; report with LIVE TEST STEPS.

---

## Corrections made during implementation

- D1: the overflow manifest held **61** Convert-only hidden ids (stores 2076 and 2177), not 20 as written
  above; `tools/economy_shop_rows_950.py` counted them when it remapped them.
- D3/D5: of the 60 wiki "free" rows, 53 are free samples in 17 stores and 7 are the Fork handle rows,
  as the table above already splits them.

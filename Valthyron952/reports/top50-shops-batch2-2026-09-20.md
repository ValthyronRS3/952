# Roadmap #3 Shops - batch 2: retail merchants, item currencies, stock policies (2026-09-20)

Stream `shops`, worktree `temp/top50/wt/shops`, branch `top50/shops`, baseline e92f813. Audit row #3
remaining work: "remaining merchants, non-coin currencies and retail stock policies". Original goal:
you cannot buy a hatchet, a pickaxe, runes or food from anyone. Audit for this batch:
`reports/top50-shops-audit-2026-09-20.md`.

## Outcome in one paragraph

Every NPC placed in this world whose 950 definition carries a shop option and whose wiki store trades
in a currency the 1265 shop screen can print is now routed: **251 merchant identities into 191 wiki
stores (2,356 stock rows)**, up from 24 identities into 7 stores. The stores are harvested from the
RS3 wiki's `storeline` rows, item ids are resolved by exact 950 name, every routed NPC, stocked item,
price enum and shop script is SHA-256 pinned and verified before the first shop opens. Prices are
what the client's own scripts print for the store's currency code; coin stores are unchanged, and
**Tokkul** (TzHaar-Hur-Tel, TzHaar-Hur-Lek, TzHaar-Hur-Roh) and **trading sticks** (Gabooty's
Cooperative) trade end to end. Stock is **personalised per player** (wiki "Shop", 2 September 2009)
on in-memory shelves that restock by 1% per minute (at least 1) over the real world-task scheduler,
decay items sold into them, honour the wiki's "buy=not" rows, specialty lists and general-store free
slots, and never touch the shared 910 stock a legacy player sees. Talk-to dialogues open the same
store as the Trade slot. Nothing is persisted: a restart restocks every shelf.

## 1. Merchant inventory (counts)

`tools/MerchantInventoryProbe.java` (run against the read-only cache; output
`temp/top50/out/shops-merchants.tsv`) lists every NPC placed in this world - `data/npcs/spawns.json`
rows with a SAME/RESTYLED verdict plus the 46 `resources/native950/*-npcs-950.tsv` overlay tables -
whose 950 definition carries a shop-like option (Trade, Shop, Buy, Browse, Trade-with, Sell,
Exchange, Store, Trade-Co-op, Trade-Drinks): **317 identities** (271 Trade, 31 Exchange, 8 Shop, 3
Buy, 2 Store, 2 Trade-Co-op/Drinks).

`tools/harvest_shops_wiki_950.py` (analyze mode) joins them with the wiki Bucket exports
`infobox_shop` (668 shops, owner links) and `storeline` (13,946 rows) cached under
`temp/top50/wiki/shops/`, disambiguating same-named owners by town (57 town boxes) and 45 hand
overrides taken from the merchant's tile (documented in the script; 44 of them reach a routed
merchant, because the Max Cape Marketplace override is also in the excluded list):

| | count |
|---|---|
| placed shop-option identities | 317 (+1 verified alternate Gerrant 12261 kept from batch 1) |
| matched to a wiki store with rows | 253 |
| excluded on purpose | 51: Grand Exchange clerks (13), Max/familiars/Vic/farmers' `Exchange` (9), tool leprechauns (8, Native950Leprechaun), estate agents/sawmill/Korvak/blackjack (6), chronote and other-interface stores (12), the three summoning merchants Pikkupstix 6988, Bogrog 4472, Lord Amlodd 20229 whose Trade `Native950SummoningShop` already owns |
| no wiki store found | 13: Carpenter 1981, Simon Templeton 3123, Leon 5111, Stiles 11267, Alfred Stonemason 14862, The Trader 18891, Lady Ithell 20282, Emlyn 20311, Ric the trader 24607, Nic the trader 25651, The Spirit of Accomplishment 30310, The Spirit of Mastery 30312, Hemlock 30406 (their stores are dialogue/other-interface or unlisted) |
| wiki pages skipped | 2: Barker's Haberdashery (all 30 rows are names the 950 cache does not carry), Xuan's Fresh Produce (zemomark, see 3) |
| **routed now** | **251 identities, 242 routing rows, 191 stores** (`resources/native950/shops-950.json`, `reports/top50-shops-batch2-harvest.tsv`) |
| routed before this batch | 24 identities, 7 stores (18 into private-server rows, 5 inline subsets) |

Native route today: all 251 open through `Native950Shops` from their real 950 menu slot (179 in slot
3, 33 in slot 5, 31 in slot 4, 8 in slot 1). The slot label is per row: `Trade` (247), `Shop`
(Coeden 20467, Haf 19828, Ezekial Lovecraft 4856), `Trade-Co-op` (Gabooty 2520). Slot 5 had no
controller policy at all in the 910 API (`Native950ActionRouter.legacyNpcOption` refuses native option
5; the first run of the acceptance failed on Aleck 5110, log `temp/top50/out/shops-acc-safety1.log`), so
`Controller.processNPCClick5` / `ControlerManager.processNPCClick5` (default true) were added and the
shop route gates slot 5 through them; a controller veto is proven in the acceptance.

Priority coverage from the prompt. Stores routed, by the town box the merchant's tile falls in (`tools/harvest_shops_wiki_950.py` TOWNS; every general store, 33 in all, is among them):

- Lumbridge: Lumbridge General Store; Slayer Equipment; Slayer Equipment (Burthorpe)
- Varrock: Dealga's Scimitar Emporium; Farmer's Supplies; Matty Ock's Mattock Shop; Thessalia's Fine Clothes; Varrock General Store; Varrock Sword Shop; Ye Olde Tea Shoppe; Zaff's Superior Spellcasting
- Falador: Cassie's Shield Shop; Falador General Store; Farmer's Supplies; Flynn's Mace Market; Herquin's Gems; Slayer Equipment; Slayer Equipment (Burthorpe); White Knight Master Armoury
- Al Kharid: Al Kharid General Store; Dommik's Crafting Store; Farmer's Supplies; Faruq's Tools for Games; Gem Trader (stall, Al Kharid); Louie's Armoured Legs Bazaar; Ranael's Super Skirt Store; Zeke's Superior Scimitars
- Draynor Village: Diango's Toy Store; Draynor Seed Market; Fortunato's Fine Wine; Urist's Crafting Supplies
- Port Sarim: Betty's Magic Emporium; Brian's Battleaxe Bazaar; Gerrant's Fishy Business; Grum's Gold Exchange; Trader Stan's Trading Post
- Rimmington: Brian's Archery Supplies; Farmer's Supplies; Rimmington General Store; Rommik's Crafty Supplies
- Edgeville: Edgeville General Store; Richard's Wilderness Cape Shop; Slayer Equipment
- Taverley: Ayleth Beaststalker's Hunting Supplies Shop; Farmer's Supplies; Head Farmer Jones's Farming Shop; Jack Oval's Shop; Jatix's Herblore Shop; Magestix's Summoning Shop; Mess Sergeant Ramsey's Cooking Supplies Shop; Nicholas Angle's Shop; The Pick and Lute
- Burthorpe: Carwen Essencebinder Magical Runes Shop; Gaius's Two-Handed Shop; Slayer Equipment (Burthorpe)
- Catherby: Arhein's Store; Candle Shop; Farmer's Supplies; Hickton's Archery Emporium; Trader Stan's Trading Post; Vanessa's Farming Shop
- East Ardougne: Ardougne Baker's Stall; Ardougne Fur Stall; Ardougne Gem Stall; Ardougne Silver Stall; Ardougne Spice Stall; Farmer's Supplies; Sandwich Lady Bakery; Zenesha's Platebody Shop
- West Ardougne: West Ardougne General Store
- Yanille: Aleck's Hunter Emporium; Farmer's Supplies; Frenita's Cookery Shop; Magic Guild Store - Mystic Robes; Magic Guild Store - Runes and Staves; Pet Shop (Yanille)
- Menaphos: Azibo's Toy Store; Farmer's Supplies; Fish stall (Menaphos); Gem Trader (stall, Menaphos); Goods of Menaphos; Meena's Fishing Shop; Sophanem Slayer Supplies; The Spice is Right
- Anachronia: Armour Shop (Anachronia); Gem Shop (Anachronia); Irwinsson's Hunter Supplies; Rune Shop (Anachronia); Slayer Equipment; Survival Shop; Weapon Shop (Anachronia)
- City of Um: Thalmund's Wares; The Last Call
- TzHaar City: TzHaar-Hur-Lek's Ore and Gem Store; TzHaar-Mej-Roh's Rune Store
- Tai Bwo Wannai: Farmer's Supplies; Gabooty's Tai Bwo Wannai Cooperative; Jiminua's Jungle Store
- other places (26): Ape Atoll, Barbarian Village, Brimhaven, Canifis, Etceteria, Feldip Hills, Fort Forinthry, Gu'Tanoth, Jatizso, Karamja, Lletya, Lunar Isle, Musa Point, Nardah, Neitiznot, Pollnivneach, Prifddinas, Rellekka, Shilo Village, Tree Gnome Stronghold, Tree Gnome Village, Wilderness, Witchaven, Wizards' Tower, Zanaris, elsewhere

The full store/merchant table is appendix A.

## 2. Retail stocks at scale

`tools/harvest_shops_wiki_950.py --write` (extended from the fourth-pass `harvest_shops_wiki.py`)
writes `data/items/shops.json` (previous file kept as
`data/items/shops.json.bak-batch2-20260920-135502`), regenerates the routing rows and the harvest
TSV. Store ids are stable across harvests (a page keeps its id; new pages take the next id above
2000). Row format is the shipped one (`id`, `amount`, `price`) plus `noBuyback` (wiki `buy=not`)
and the wiki evidence fields `wikiSell`, `wikiBuy`, `wikiName`; the store carries `wikiPage`,
`wikiType`, `merchants` (npc id, name, slot, option), `isGeneralStore`, `currency`.

| | |
|---|---|
| stores / rows | 191 / 2,356 (33 general stores, 3 Tokkul, 1 trading sticks, 187 coins) |
| item ids | exact 950 name in `dumps/items.txt` (unnoted, not lent/bound); 1,077 rows had several same-name ids - the id the shipped file already used, else the lowest, is taken and each is listed in the harvest TSV notes |
| rows dropped | 133 rows whose wiki name is not a 950 item name: Barker's Haberdashery 30, Gabooty's coloured villager clothing 20 (the cache names them "Tribal top"/"Villager robe" without the colour), Yrsa's 17, the three toy stores 14 each, Ali's Discount Wares 9, Magestix 5, Garden Centre 4, Thessalia 3, Lighthouse 1, Scavvo 1, Rellekka Long Hall Bar 1 |
| stock | the wiki `stock`; 18 rows the wiki marks infinite (Hair of the Dog, Hickton's, Magic Guild robes, the two skillcape shops) get a local 1,000 stand-in, noted in the TSV |
| truncation | stock container 139 holds 40 slots (`ItemsContainerDefinitions`), so four stores keep their first 40 rows: Betty's Magic Emporium (47), Horvik's Armour Shop (60), Lowe's Archery Emporium (52), Warriors' Guild Armoury (120) |
| free samples | 60 rows the wiki sells for 0 are sold at the price the client prints (script 2720 has no "free" input) |

**Prices.** The client prints the price, so the engine charges what the client prints
(`Native950ShopPrices`, scripts 2720/6077 for the store's currency code; see 3). The wiki price is
kept beside it: `reports/top50-shops-batch2-prices.tsv` (2,356 rows, generated by
`tools/ShopBatch2PinProbe.java`). Results: Tokkul 24/24 buy prices equal the wiki (enum 731 rows and
the value x 3/2 rule: obsidian cape 90,000 = 60,000 x 3/2); trading sticks 10/10 buy and sell prices
equal the wiki (default formula: opal machete 500 / 150, uncut opal 20 / 6); skill capes 99,000 and
master capes 120,000 equal the wiki. **278 coin buy rows and 233 sell rows differ from the wiki**:
almost all are smithable armour and weapons whose 950 cache value is 1 (mithril chainbody: client
1, wiki 12,510; Bob's steel-to-adamant pickaxes and battleaxes: client 1, wiki 3,340-6,680), plus the
skillcape hoods (client 5,000 = value, wiki 99,000) and a few gauntlet/boot ids whose value differs.
Per the brief the cache value is retail for this revision and the client is what the player sees, so
those rows charge the client price; the TSV is the record. Enum 11498 (the container-41 price list
script 2720 consults) was checked and explains none of them (16 entries: spade 3, needle 1, chisel 14,
cake tin 10, bucket 1, empty pot 1, hammer 13, gold leaf, marble block, broad arrowheads 50, the two
vial packs, stone of binding, algarum thread, reinforcing plate, bloodweed seed).

**Dialogue and Trade agree.** `ShopsDataParser.openShopForNpc(player, npcId, fallbackKey)` opens the
NPC's mapped store when one exists; the `GeneralStore`, `Bob`, `Aubury` and `DrogoDwarf` dialogues
use it, and the shipped private-server rows lost the `npcIds` of merchants that now have a retail
store (14 legacy stores keep theirs). Proven by real inputs: Talk-to on shopkeeper 520 -> 1184 ->
Continue -> 1188 option 1 -> the same `ShopViewer` the Trade slot opened.

**Pins.** `resources/native950/shops-batch2-950.properties` (1,333 pins, generated by
`tools/ShopBatch2PinProbe.java`): 251 NPC definitions (index 18, id>>>7, id&127), 1,073 item
definitions (index 19, id>>>8, id&255: every stocked item plus coins 995, Tokkul 6529, trading sticks
6306), enums 731/732/733/1441 (index 17), scripts 2720/6077/12750/12649/1425 (index 12).
`Native950Shops.verifyCacheBindings()` verifies both this file and batch 1's 184 pins, requires a pin
for every routed NPC, the scripts, the enums and the currency items, and checks each NPC's 950 name
and option label (identity drift). The probe also refuses to write pins if any routed NPC's name or
option label, or any row's wiki name, differs from the cache.

## 3. Non-coin currencies

**Evidence, from the client's own scripts** (decoded with `tools/verify_950_ui_scripts.py` and the
saved 947->950 opcode map; scratch decoder in this session, raw bytes pinned):

- Scripts 6074/6089/6093 call `6077(varp 306, item, varp 304)`; 2720 reads varp 306 itself. Varp 306 is
  the shop's **currency code**, not an item.
- Script 12750 (the held amount printed on 1265) switches on the code; switch table read from the
  script footer: 0 -> script 17401 (coins), 1 -> `inv_getnum(93, 6306)` trading sticks, 2 -> varp 6526
  (Tokkul), 3 -> varp 6527, 4 -> item 31337 magic beans, 5 -> item 34338 zemomark, 6 -> varp 6528,
  7 -> varp 6529; anything else prints 0.
- 2720 (Buy): code 2 takes enum 731's positive price, else falls to enum 733, the skill-cape params
  258/259 (99,000 / 120,000 with param 4244), then value x 3/2 for code 2, x10 for param 7801, min 1.
  Enum 731 (14 rune entries) carries every one of the wiki's eight TzHaar-Mej-Roh rows at the
  wiki's price (fire rune 26, body rune 24, chaos 210, death 465), which fixes code 2 as Tokkul
  independently of 12750.
- 6077 (Sell): code 2 returns enum 732's entry when the item has one, else enum 1441, else 30% of the
  value; the percent changes only for code 6 (script 12649's switch has the single key 6) and code 5
  zeroes it for param-2195=35 tools. Script 1425 special-cases only container 786.

**Implementation** (`Native950ShopCurrencies`, `Native950ShopPrices.buy/sell(item, code)`,
`Native950ShopTransactions`):

- Families: coins (code 0, sent as the live-tested -1, backpack + pouch), Tokkul (code 2, item 6529,
  balance published in varp 6526 - declared as `shop_tokkul_balance` in `ui-bindings-950.json`, read
  by 12750), trading sticks (code 1, item 6306, the client counts the backpack). `ShopCurrency.TOKKUL`
  and `TRADING_STICKS` were added to the engine enum.
- On open of a non-coin store the server sends varp 306 = code after the screen's last -1 write, and the
  balance varp. The balance varp is republished after every trade; varp 306 is not rewritten by a trade
  (nothing on the trade path touches it), and a native player's Info click writes the currency there
  again (the 910 code wrote the item id there).
- Buying debits the currency item from the backpack only (no pouch), at the client's price; the
  quantity is bounded by stock, funds, int ceiling and 28 for non-stackables; refusal when short moves
  nothing. Selling credits the currency item into the backpack. Every other `ShopCurrency` is refused
  before anything is planned (`begin()`), as before.
- Sell-back per the wiki: TzHaar rows are `buy=not` (the stores never buy); Gabooty buys only what he
  stocks (uncut/cut semi-precious gems, gout tuber at 30% of value = the wiki's 6/9/12...).
- Proven end to end in `Native950ShopSafetyAcceptance`: TzHaar-Mej-Roh's Rune Store (2170, NPC
  2623) - open publishes 306=2 and 6526=1000 (frames decoded), fire rune costs 26 Tokkul from the
  backpack with the pouch untouched, Buy 500 buys the 37 that 974 Tokkul afford, a chaos rune is
  refused with 12 Tokkul, runes cannot be sold back, Tokkul cannot be sold; Gabooty's Cooperative
  (2054, NPC 2520, real `Trade-Co-op` slot 3) - opal machete for 500 sticks, uncut opal sold for 6
  into the store's 0-stock row, Sell All, a hatchet refused, the sold-in row decays after a restock
  minute. The three Tokkul merchants and Gabooty are also part of the 251-merchant loop.

Out of scope, stated: magic beans (code 4, item 31337) and zemomark (code 5, item 34338: Xuan's
Fresh Produce) have the same shape as trading sticks but were not bound this batch (one store, and
code 5's tool rule needs its own proof); codes 3/6/7 read saved balances this server does not keep;
Chronotes, Dungeoneering tokens, Slayer points, Warriors' Guild tokens (the Warriors' Guild Armoury,
Anton 4295, is a coin store and is routed), reputation and commendations are not 1265 codes and their
stores use other interfaces (excluded ids in the harvest).

## 4. Stock policies (`Native950ShopStock`)

- **Per-player shelves** (wiki "Shop": "Nearly every store's stock is unique to each player" since
  2 September 2009). A native player's first look at a store copies its base stock into a shelf keyed
  by account and store (ironman stores are separate `ShopViewer` instances already, so ironman
  separation is retained). Every native read/write goes through `ShopViewer.nativeStock(Player,
  slot)`; the shared 910 arrays remain for legacy players and are never touched by a native trade
  (asserted in both acceptances).
- **Restock**: wiki "General stores": stock "converges towards the default stock by 1% of the number
  of items (with a minimum of 1 item) each minute, based on the in-game clock". One world task
  (`WorldTasksManager`, period 100 ticks = 60 s, registered once when the first shelf exists,
  allocates nothing per tick) moves every slot by max(1, distance/100) towards its base, and decays
  items sold into free slots by max(1, count/100) until they are gone; a live viewer's stock container
  is re-sent. No store page read for this batch states a different per-shop rate, so the general-store
  rule serves every store; the daily/seven-day rune resets (wiki "Shop") are not modelled.
- **Selling into a shop**: a listed item goes into its row; a general store takes an unlisted tradeable
  item into a free slot (40 minus its rows: Lumbridge 25) and refuses when none is free - that is the
  cap on sold items; per-slot quantity is int-bounded (the wiki states no number). The price does
  **not** fall with stock: script 6077 has no stock input and the wiki records prices standardised on
  11 April 2012.
- **Never buys**: wiki `buy=not` rows (302 of the 2,356 shipped rows: all TzHaar rows, vial packs, tokens...) are
  refused on the Sell tab with a message; `isSellingBlocked` stores refuse everything; specialty stores
  refuse unlisted items; currency items (coins, Tokkul, trading sticks, pieces of eight, magic beans,
  zemomark, chimes) are never stock. Wiki "Shop": specialist shops keep 0-stock placeholder rows they
  still buy - the eight such stores (gem stalls, Davon, Grum, fish stall, greengrocer) are proven by a
  sale in the merchant loop.
- **Bounds**: 48 shelves per player, 8,192 in total; the least recently used unviewed shelf is dropped
  first (idle ones before others); a shelf back at base with nobody viewing is dropped by the next
  cycle. Nothing is saved: a restart restocks every shelf (no feature tag).
- Skill capes: script 2720's flat prices are charged, and a plain skill cape now needs its level like
  the trimmed one did (`Native950ShopPrices.isSkillCape`), so a level-1 player cannot buy a 99 cape.

## 5. Tests

- `Native950ShopSafetyAcceptance` (rewritten; result line below): every routed merchant published
  through NPC_INFO and clicked at its real slot (option 1/3/4/5) through the encrypted router, store
  identity equal to the dialogue mapping, the currency family, the first affordable row bought at the
  client's price with the shelf moving and the shared stock not, 0-stock specialist rows bought from
  the player; bounded shelves and the registered task; drift/summoning-shop exclusions; the Talk-to
  dialogue route (production dialogue registry `Scanner.scan()`); Tokkul and trading-stick trades and
  refusals with the varp frames decoded; restock over real `WorldTasksManager` ticks with the grid
  re-sent, back-to-base, shelf dropped when unobserved; stale grid click after close; the general-store
  free-slot cap (25 sales, the 26th refused, freed by decay); `buy=not`, specialty, listed-row and
  currency-item sell rules; skill-cape price and level gate; a slot-5 controller veto; and every
  batch-1 conservation check (refused add, pouch split, full bag, partial non-stack, ceilings, forged
  claim, re-entry, same-id replacement, lock, pouch replacement, replacement shop, typed items, notes,
  movement, iron separation, controller veto/movement/removal/mode, stock identity and same-reference
  mutation, two viewers on separate shelves, pouch veto, sale veto, mode change, unsupported currency,
  master cape, save codec round trip).
- `Native950ShopAcceptance` (38 checks; the Buy-All check now reads the player's shelf and asserts the
  shared stock is untouched): PASS.
- JUnit `tests/modern947/Native950ShopBatch2DataTest` (5 tests: store/route/pin/legacy-row/known-row
  consistency of the harvested files) and `Native950ShopCurrencyPolicyTest` (4 tests: families,
  codes, currency items, restock step): OK (9 tests).
- Regressions: `Native950MoneyPouchAcceptance` PASS, `Native950WarriorsGuildAcceptance` PASS.
- RED before the fix, both in `temp/top50/out/`: `shops-acc-safety1.log` (Aleck 5110's slot-5 Trade
  could not open: no controller gate for option 5) and `shops-acc-shop1.log` (the old Buy-All check
  read the shared stock, which a personalised purchase no longer moves - the assertion the wiki
  contradicts). The old "buyers share actual same stock" assertion was inverted on purpose.

Commands (Git Bash, `source temp/top50/tools.sh`):

```
t5_compile shops                                                        # exit 0
t5_probe shops tools/ShopBatch2PinProbe.java ShopBatch2PinProbe C:/.../wt/shops   # pins=1333 merchants=251 rows=2356 buyDiffers=278 sellDiffers=233 freeSamples=60
t5_test shops Native950ShopBatch2DataTest Native950ShopCurrencyPolicyTest   # OK (9 tests)
t5_run shops com.rs.game.player.client.Native950ShopAcceptance          # PASS: 38 shop checks, 404 parsed encrypted 950 frames
t5_run shops com.rs.game.player.client.Native950ShopSafetyAcceptance    # PASS native shops: 2190 checks, 603 real ISAAC inputs, 8616 decoded frames
t5_run shops com.rs.game.player.client.Native950MoneyPouchAcceptance    # PASS
t5_run shops com.rs.game.player.client.Native950WarriorsGuildAcceptance # PASS
t5_check_eol shops                                                      # 0 rewritten file(s)
```

Safety acceptance result line: `PASS native shops: 2190 checks, 603 real ISAAC inputs, 8616 decoded frames; 251 merchant identities opened from their real menu slots, coin/Tokkul/trading-stick trades at the client's prices, personalised shelves with real-tick restock, wiki sell-back rules, isolated iron stock, atomic transfers and stale callback refusals.` (log `temp/top50/out/shops-acc-safety9.log`; the merchant loop alone is 251 opens, 235 first-row purchases and 8 sales to 0-stock specialist stores, the eight cape shops open without a purchase).

## 6. Files

New: `game/com/rs/game/player/client/Native950ShopCurrencies.java`, `Native950ShopStock.java`,
`resources/native950/shops-batch2-950.properties`, `tools/harvest_shops_wiki_950.py`,
`tools/ShopBatch2PinProbe.java`, `tools/MerchantInventoryProbe.java`,
`tests/modern947/Native950ShopBatch2DataTest.java`, `Native950ShopCurrencyPolicyTest.java`,
`reports/top50-shops-batch2-harvest.tsv`, `reports/top50-shops-batch2-prices.tsv`,
`data/items/shops.json.bak-batch2-20260920-135502`.

Changed (stream-owned): `Native950Shops.java` (option labels, slot 5, batch-2 pins, `shopId`),
`Native950ShopPrices.java` (currency codes, skill capes), `Native950ShopTransactions.java`,
`Native950ShopUi.java` (per-player stock ids), `Native950ShopSafetyAcceptance.java`,
`Native950ShopAcceptance.java`, `data/items/shops.json`, `resources/native950/shops-950.json`.

Shared files, minimal edits: `game/com/rs/game/player/controllers/Controller.java` and
`game/com/rs/game/player/ControlerManager.java` (`processNPCClick5`, default true);
`resources/native950/ui-bindings-950.json` (one var: `shop_tokkul_balance` varp 6526);
`content/com/rs/game/player/content/shops/ShopViewer.java` (family prices, per-player accessors,
shelf open/close hooks, native varp 306, no-buyback message); `ShopsDataParser.java`
(`openShopForNpc`, `shopForNpc`), `ShopCurrency.java` (two constants), `ShopItem.java` (`noBuyback`),
`ShopPojo.java` (clone keeps `noBuyback`); dialogues `GeneralStore`, `Bob`, `Aubury`, `DrogoDwarf`
(one call each). `Native950Interactions.java` was not edited.

Persistence: unchanged (no feature tag). Line endings: four stream files and the safety acceptance were restored to their baseline CRLF convention before the final commit (`t5_check_eol shops` 0 rewritten). Commits: 769a953 (audit, harvest join), 20c96a8 (harvest data, currencies, shelves, pins), 4fdc4e0 (EOL restore; also carried the acceptance/test/report drafts), final commit in the summary.

## 7. Remaining, and why

- Seers' Village / Camelot, named in the stream prompt's priority list, has **no** store here: the
  merchant probe finds no placed NPC with a shop option anywhere in that town box (2680,3460 -
  2745,3505, nor the wider 2650,3430 - 2780,3540), so there was nothing to route. Its shops need the
  spawns, not the shop layer.
- 13 placed shop-option NPCs have no wiki store row to harvest (list in 1); Barker's Haberdashery and
  the 133 dropped rows need the 950 names of colour/variant items (villager clothing, toy-store and
  haberdashery variants) - a name map, not a mechanism.
- Four stores exceed the 40-slot stock container and keep their first 40 rows; retail pages the rest
  (no second container is bound).
- 278/233 coin rows charge the cache value where the wiki lists a higher fixed price (mostly value-1
  smithables; skillcape hoods): the client prints the value, so a different price would mislead the
  player; recorded in the prices TSV.
- Magic beans and zemomark stores (codes 4/5) are unbound; one zemomark store (Xuan's Fresh Produce)
  is placed. Codes 3/6/7, Chronotes, Dungeoneering tokens, Slayer points and every other points store
  are not 1265 currencies.
- Restock uses the general-store rate for every store; daily/seven-day rune refreshes are not
  modelled; shelves are not persisted; legacy (910) players still trade on the shared stock with the
  50-tick restock.
- The shop header stays unnamed (STRICT varc policy, batch 1) and no live signed-in check was made in
  this batch: the varp-306/6526 frames and prices are proven at the wire level only.
- Wilderness cape shops and the two skillcape shops route and price correctly but their rows are all
  capes (the loop proves the open, the cape level gate is proven on the Runecrafting shop).

## Appendix A - stores and merchants routed (id | store | currency | merchants | rows)

| id | store | currency | merchants (name id) | rows |
|---|---|---|---|---|
| 2000 | Aemad's Adventuring Supplies | GP | Aemad 590, Kortan 591 | 12 (general) |
| 2001 | Al Kharid General Store | GP | Shopkeeper 524, Shop assistant 525 | 11 (general) |
| 2002 | Aleck's Hunter Emporium | GP | Aleck 5110 | 10 |
| 2003 | Ali's Discount Wares | GP | Ali Morrisane 1862 | 38 (general) |
| 2004 | Ardougne Baker's Stall | GP | Baker 571 | 4 |
| 2005 | Ardougne Fur Stall | GP | Fur trader 573 | 12 |
| 2006 | Ardougne Gem Stall | GP | Gem merchant 570 | 4 |
| 2007 | Ardougne Silver Stall | GP | Silver merchant 569 | 3 |
| 2008 | Ardougne Spice Stall | GP | Spice seller 572 | 3 |
| 2009 | Arhein's Store | GP | Arhein 563 | 12 (general) |
| 2010 | Armour Shop | GP | Raum Urda-Stein 5485 | 8 |
| 2011 | Armour Shop (Anachronia) | GP | Armour store assistant 26412 | 40 |
| 2012 | Aubury's Rune Shop | GP | Aubury 5913 | 8 |
| 2013 | Ava's Odds and Ends | GP | Ava 5198 | 6 |
| 2014 | Ayleth Beaststalker's Hunting Supplies Shop | GP | Ayleth Beaststalker 14864 | 3 |
| 2015 | Azibo's Toy Store | GP | Azibo 24762 | 15 |
| 2016 | Baba Yaga's Magic Shop | GP | Baba Yaga 4513 | 19 |
| 2017 | Betty's Magic Emporium | GP | Betty 583 | 40 |
| 2018 | Blurberry's Bar | GP | Barman 849 | 7 |
| 2019 | Bob's Brilliant Axes | GP | Bob 519 | 30 |
| 2020 | Bolkoy's Village Shop | GP | Bolkoy 471 | 10 (general) |
| 2021 | Brian's Archery Supplies | GP | Brian 1860 | 19 |
| 2022 | Brian's Battleaxe Bazaar | GP | Brian 559 | 12 |
| 2023 | Burnt Lobster Tavern | GP | Bartender Gefen 32524 | 3 |
| 2024 | Candle Shop | GP | Candle-maker 562 | 3 |
| 2025 | Carwen Essencebinder Magical Runes Shop | GP | Apprentice Clara 14906 | 10 |
| 2026 | Cassie's Shield Shop | GP | Cassie 577 | 13 |
| 2027 | Coeden's Seed Store | GP | Coeden 20467 | 28 |
| 2028 | Crafting Supplies | GP | Tanner 20281 | 15 |
| 2029 | Crossbow Shop (Dwarven Mine) | GP | Hura 4563 | 34 |
| 2030 | Daga's Scimitar Smithy | GP | Daga 1434 | 14 |
| 2031 | Dal's General Ogre Supplies | GP | Ogre trader 873 | 7 (general) |
| 2032 | Darren's Wilderness Cape Shop | GP | Darren 1781 | 5 |
| 2033 | Davon's Amulet Store | GP | Davon 588 | 5 |
| 2034 | Dealga's Scimitar Emporium | GP | Dealga 11475 | 2 |
| 2035 | Diango's Toy Store | GP | Diango 970 | 15 |
| 2036 | Dommik's Crafting Store | GP | Dommik 545 | 11 |
| 2037 | Draynor Seed Market | GP | Olivia 2233 | 17 |
| 2038 | Drogo's Mining Emporium | GP | Drogo dwarf 579 | 9 |
| 2039 | Dwarven Shopping Store | GP | Dwarf 582 | 7 (general) |
| 2040 | Edgeville General Store | GP | Shopkeeper 528, Shop assistant 529 | 11 (general) |
| 2041 | Etceteria Fish | GP | Fishmonger 1315 | 23 |
| 2042 | Falador General Store | GP | Shopkeeper 526, Shop assistant 527 | 11 (general) |
| 2043 | Farmer's Supplies | GP | Horacio 845, Elstan 2323, Dantaera 2324, Garth 2330, Ellena 2331, Selena 2332, Taria 2336, Rhazien 2337, Alain 2339, Heskel 2340, Treznor 2341, Fayeth 2342, Amaethwr 2860, Frizzy Skernip 4560, Yulf Squecks 4561, Praistan Ebola 4562, Imiago 8041, Ayesha 15748, Briallen 20106, Sior 20107, Eifion 20108, Alfon 20310, Zahra 24795, Dalia 32532, Demetrius 32720 | 6 |
| 2044 | Faruq's Tools for Games | GP | Faruq 9159 | 12 |
| 2045 | Fernahei's Fishing Hut | GP | Fernahei 517 | 8 |
| 2046 | Fish stall (Menaphos) | GP | Fish trader 24548 | 9 |
| 2047 | Fishing Shop (Wendlewick) | GP | Fishmonger's assistant 32577, Fisherwoman 32588, Fisherman 32589 | 17 |
| 2048 | Flosi's Fishmongers | GP | Flosi Dalksson 5484 | 6 |
| 2049 | Flynn's Mace Market | GP | Flynn 580 | 12 |
| 2050 | Fortunato's Fine Wine | GP | Fortunato 3671 | 4 |
| 2051 | Fremennik Fur Trader | GP | Fur trader 1316 | 12 |
| 2052 | Frenita's Cookery Shop | GP | Frenita 593 | 11 |
| 2053 | Funch's Fine Groceries | GP | Heckel Funch 603 | 18 |
| 2054 | Gabooty's Tai Bwo Wannai Cooperative | TRADING_STICKS | Gabooty 2520 | 10 |
| 2055 | Gaius's Two-Handed Shop | GP | Gaius 586 | 6 |
| 2056 | Garden Centre | GP | Garden supplier 4251 | 17 |
| 2057 | Gem Shop (Anachronia) | GP | Gem store assistant 26417 | 9 |
| 2058 | Gem Trader (stall, Al Kharid) | GP | Gem trader 540 | 8 |
| 2059 | Gem Trader (stall, Menaphos) | GP | Gem trader 24547 | 8 |
| 2060 | General Store (Canifis) | GP | Fidelio 1040 | 10 (general) |
| 2061 | Gerrant's Fishy Business | GP | Gerrant 11699, Gerrant 12261 | 19 |
| 2062 | Gianne's Restaurant | GP | Gnome Waiter 851 | 13 |
| 2063 | Goods of Menaphos | GP | Shopkeeper 24550, Shop assistant 24551 | 10 (general) |
| 2064 | Grand Tree Groceries | GP | Hudo 600 | 26 |
| 2065 | Grud's Herblore Stall | GP | Ogre merchant 874 | 5 |
| 2066 | Grum's Gold Exchange | GP | Grum 556 | 20 |
| 2067 | Gulluck and Sons | GP | Gulluck 602 | 34 |
| 2068 | Haf's Battlestaves | GP | Haf 19828 | 1 |
| 2069 | Hair of the Dog | GP | Roavar 1042 | 2 |
| 2070 | Hamab's Crafting Emporium | GP | Hamab 1437 | 8 |
| 2071 | Harry's Fishing Shop | GP | Harry 576 | 15 |
| 2072 | Head Farmer Jones's Farming Shop | GP | Head Farmer Jones 14860 | 19 |
| 2073 | Heather's Crafting Supplies | GP | Heather 21813 | 8 |
| 2074 | Herquin's Gems | GP | Herquin 584 | 8 |
| 2075 | Hickton's Archery Emporium | GP | Hickton 575 | 30 |
| 2076 | Horvik's Armour Shop | GP | Horvik 549 | 40 |
| 2077 | Hunting Supplies (Feldip Hunter area) | GP | Hunting expert 5113 | 4 |
| 2078 | Ian's Wilderness Cape Shop | GP | Ian 1779 | 5 |
| 2079 | Ianto's Toy Store | GP | Ianto 19921 | 15 |
| 2080 | Ifaba's General Store | GP | Ifaba 1436 | 6 (general) |
| 2081 | Invention skillcape (shop) | GP | Doc 22153 | 4 |
| 2082 | Irwinsson's Hunter Supplies | GP | Irwinsson 26397 | 10 |
| 2083 | Island Greengrocer | GP | Greengrocer 1370 | 5 |
| 2084 | Jack Oval's Shop | GP | Jack Oval 14877 | 11 (general) |
| 2085 | Jatix's Herblore Shop | GP | Jatix 14854 | 18 |
| 2086 | Jiminua's Jungle Store | GP | Jiminua 560 | 34 (general) |
| 2087 | Karamja General Store | GP | Shopkeeper Kofi 11674, Shop assistant 11678 | 9 (general) |
| 2088 | Keepa Kettilon's Store | GP | Keepa Kettilon 5487 | 6 |
| 2089 | Larry's Wilderness Cape Shop | GP | Larry 1780 | 5 |
| 2090 | Legends' Guild General Store | GP | Fionella 932 | 4 (general) |
| 2091 | Legends' Guild Shop of Useful Items | GP | Siegfried Erkle 933 | 5 |
| 2092 | Lev's Baked Delights | GP | Baker Lev 32545, Baker's assistant 32576 | 9 |
| 2093 | Lletya Archery Shop | GP | Dalldav 2356 | 11 |
| 2094 | Lletya Food Store | GP | Gethin 2357 | 5 |
| 2095 | Lletya General Store | GP | Eudav 2352 | 10 (general) |
| 2096 | Lletya Seamstress | GP | Oronwen 2353 | 9 |
| 2097 | Louie's Armoured Legs Bazaar | GP | Louie Legs 542 | 6 |
| 2098 | Lovecraft's Tackle | GP | Ezekial Lovecraft 4856 | 19 |
| 2099 | Lowe's Archery Emporium | GP | Lowe 550 | 40 |
| 2100 | Lumbridge General Store | GP | Shopkeeper 520, Shop assistant 521 | 15 (general) |
| 2101 | Magestix's Summoning Shop | GP | Magestix 14866 | 7 |
| 2102 | Magic Guild Store - Mystic Robes | GP | Robe Store owner 1658 | 13 |
| 2103 | Magic Guild Store - Runes and Staves | GP | Magic Store owner 461 | 16 |
| 2104 | Mami Rimba's Shop | GP | Mami Rimba 15234 | 2 |
| 2105 | Matty Ock's Mattock Shop | GP | Matty Ock 26932 | 6 |
| 2106 | Meena's Fishing Shop | GP | Meena 24552 | 10 |
| 2107 | Mess Sergeant Ramsey's Cooking Supplies Shop | GP | Mess Sergeant Ramsey 14881 | 11 |
| 2108 | Mizgog's Amulets of Accuracy | GP | Wizard Mizgog 706 | 1 |
| 2109 | Moon Clan Fine Clothes | GP | Rimae Sirsalis 4518 | 9 |
| 2110 | Moon Clan General Store | GP | Melana Moonlander 4516 | 12 (general) |
| 2111 | Nardah General Store | GP | Kazemde 3039 | 9 (general) |
| 2112 | Nardah Hunter Shop | GP | Artimeus 5109 | 10 |
| 2113 | Neil's Wilderness Cape Shop | GP | Neil 1784 | 5 |
| 2114 | Neitiznot Supplies | GP | Jofridr Mordstatter 5509 | 7 |
| 2115 | Nicholas Angle's Shop | GP | Nicholas Angle 14879 | 12 (general) |
| 2116 | Nurmof's Pickaxe Shop | GP | Nurmof 594 | 6 |
| 2117 | Obli's General Store | GP | Obli 516 | 29 (general) |
| 2118 | Ore Store | GP | Hring Hring 5483 | 8 |
| 2119 | Oziach's Armour | GP | Oziach 747 | 3 |
| 2120 | Party Pete's Emporium | GP | Party Pete 659 | 27 |
| 2121 | Peksa's Helmet Shop | GP | Peksa 538 | 12 |
| 2122 | Pet Shop (Taverley) | GP | Pet shop owner 6893 | 5 |
| 2123 | Pet Shop (Yanille) | GP | Pet shop owner 6892 | 5 |
| 2124 | Pie Shop | GP | Romily Weaklax 3205 | 12 |
| 2126 | Pollnivneach General Store | GP | Market seller 1866 | 14 (general) |
| 2127 | Polypore Dungeon Supplies | GP | Merchant 14620 | 11 (general) |
| 2128 | Ranael's Super Skirt Store | GP | Ranael 544 | 6 |
| 2129 | Rellekka Long Hall Bar | GP | Thora the Barkeep 1300 | 2 |
| 2130 | Richard's Wilderness Cape Shop | GP | Richard 1783 | 5 |
| 2131 | Rimmington General Store | GP | Shopkeeper 530, Shop assistant 531 | 11 (general) |
| 2132 | Rok's Chocs Box | GP | Rokuh 3045 | 3 |
| 2133 | Rometti's Fine Fashions | GP | Rometti 601 | 20 |
| 2134 | Rommik's Crafty Supplies | GP | Rommik 585 | 11 |
| 2135 | Rufus's Meat Emporium | GP | Rufus 1038 | 8 |
| 2136 | Rune Shop (Anachronia) | GP | Rune store assistant 26414 | 8 |
| 2137 | Runecrafting skillcape (shop) | GP | Larriar 13632 | 4 |
| 2138 | Sandwich Lady Bakery | GP | Sandwich lady 16880 | 10 |
| 2139 | Sarah's Farming Shop | GP | Sarah 2304 | 32 |
| 2140 | Scavvo's Rune Store | GP | Scavvo 537 | 31 |
| 2141 | Seddu's Adventurers' Store | GP | Seddu 3038 | 8 |
| 2142 | Sigmund the Merchant (shop) | GP | Sigmund The Merchant 1282 | 20 (general) |
| 2143 | Skulgrimen's Battle Gear | GP | Skulgrimen 1303 | 18 |
| 2144 | Slayer Equipment | GP | Vannaka 1597, Chaeldar 1598, Mandrith 6537, Sumona 7780, Duradel 8275, Mazchna 8464, Achtryn 8465, Duradel 8466, Lapalok 8467, Kuradal 9085, Morvran 20112, Laniakea 26558, Jacquelyn 27734 | 30 |
| 2145 | Slayer Equipment (Burthorpe) | GP | Turael 8273, Turael 8461, Spria 8462 | 30 |
| 2146 | Solihib's Food Stall | GP | Solihib 1433 | 4 |
| 2147 | Sophanem Slayer Supplies | GP | Menaphite guard 24591 | 1 |
| 2150 | Summoning Supplies (Pikkenflix) | GP | Pikkenflix 32717 | 4 |
| 2151 | Survival Shop | GP | General store assistant 26408 | 18 (general) |
| 2152 | Tamayu's Spear Stall | GP | Tamayu 15784 | 7 |
| 2153 | Thalmund's Wares | GP | Thalmund 30799 | 23 |
| 2154 | The Birds and the Bees | GP | Groundskeeper 32542 | 11 |
| 2155 | The Butcher of Amberfell | GP | Basil the Butcher 10198 | 6 |
| 2156 | The Last Call | GP | Bart 30386 | 7 |
| 2157 | The Lighthouse Store | GP | Jossik 1334 | 27 (general) |
| 2158 | The Milk Shop | GP | Milk seller 11547 | 1 |
| 2159 | The Pick and Lute | GP | Tostig 1079 | 3 |
| 2160 | The Shrimp and Parrot | GP | Alfonse the waiter 793 | 6 |
| 2161 | The Spice is Right | GP | Embalmer 1980 | 4 |
| 2162 | The Village Grocery | GP | Grocer Hannah 32535 | 13 |
| 2163 | Thessalia's Fine Clothes | GP | Thessalia 548 | 15 |
| 2164 | Tom's Trove | GP | Shopkeeper Tom 32534 | 12 (general) |
| 2165 | Tony's Pizza Bases | GP | Fat Tony 596 | 1 |
| 2166 | Trader Stan's Trading Post | GP | Trader Stan 4650, Trader Crewmember 4651, Trader Crewmember 4653, Trader Crewmember 4654, Trader Crewmember 4655, Trader Crewmember 4656, Trader Crewmember 24730, Trader Crewmember 24731 | 27 (general) |
| 2167 | Tutab's Magical Market | GP | Tutab 1435 | 8 |
| 2168 | TzHaar-Hur-Lek's Ore and Gem Store | TOKKUL | TzHaar-Hur-Lek 2622 | 8 |
| 2169 | TzHaar-Hur-Tel's Equipment Store | TOKKUL | TzHaar-Hur-Tel 2620 | 8 |
| 2170 | TzHaar-Mej-Roh's Rune Store | TOKKUL | TzHaar-Hur-Roh 2623 | 8 |
| 2171 | Uglug's Stuffsies | GP | Uglug Nar 2039 | 15 |
| 2172 | Urist's Crafting Supplies | GP | Urist Loric 920 | 10 |
| 2173 | Valaine's Shop of Champions | GP | Valaine 536 | 19 |
| 2174 | Vanessa's Farming Shop | GP | Vanessa 2305 | 32 |
| 2175 | Varrock General Store | GP | Shopkeeper 522, Shop assistant 523 | 11 (general) |
| 2176 | Varrock Sword Shop | GP | Shopkeeper 551, Shop assistant 552 | 36 |
| 2177 | Warriors' Guild Armoury | GP | Anton 4295 | 40 |
| 2178 | Warriors' Guild Food Shop | GP | Lidio 4293 | 5 |
| 2179 | Warriors' Guild Potion Shop | GP | Lilly 4294 | 4 |
| 2180 | Wayne's Chains - Chainmail Specialist | GP | Wayne 581 | 6 |
| 2181 | Weapon Shop (Anachronia) | GP | Weapon store assistant 26410 | 24 |
| 2182 | Weapons Galore | GP | Skuli Myrka 5486 | 9 |
| 2183 | Wendle's Wicks | GP | Candle-maker Zeeva 32547 | 3 |
| 2184 | West Ardougne General Store | GP | Chadwell 971 | 13 (general) |
| 2185 | White Knight Master Armoury | GP | Sir Vyvin 605 | 22 |
| 2186 | William's Wilderness Cape Shop | GP | William 1778 | 5 |
| 2187 | Wydin's Food Store | GP | Wydin 557 | 12 |
| 2188 | Ye Olde Tea Shoppe | GP | Tea seller 595 | 1 |
| 2189 | Yrsa's Accoutrements | GP | Yrsa 1301 | 4 |
| 2190 | Zaff's Superior Spellcasting | GP | Zaff 546 | 40 |
| 2191 | Zanaris General Store | GP | Fairy shopkeeper 534, Fairy shop assistant 535 | 11 (general) |
| 2192 | Zeke's Superior Scimitars | GP | Zeke 541 | 12 |
| 2193 | Zenesha's Platebody Shop | GP | Zenesha 589 | 6 |

## Verification (adversarial)

A separate VERIFY agent re-derived every number in this report from the cache, the client's own
scripts, the wiki cache and the shipped data, and re-ran every program. 63 claims were checked; 9
were refuted (one code defect, eight wrong or overstated statements in this report and in three
javadocs). All nine are fixed in commits `fd56dcb`, `ba0dd3a` and the one carrying this section;
nothing is left unresolved that would block a merge.

### Method

The client scripts were decoded independently of the implementation with the `decode()` in
`tools/verify_950_ui_scripts.py` and the saved `opcodeMap947to950`
(`protocol-analysis/ui-scripts-950-evidence.json`), reading the raw bytes of scripts 2720, 6077,
12750, 12649 and 1425 out of the read-only 950 cache. Cache values (enums 731/732/733/1441/11498,
item params and values, container 139, every routed merchant's menu slot) came from a fresh probe,
`temp/top50/out/shops-probe-src/VerifyShopClaims.java`. `tools/harvest_shops_wiki_950.py` was re-run
in analyze mode and `tools/ShopBatch2PinProbe.java` re-run over the worktree: the pin file and the
prices TSV were regenerated **byte for byte identically** (`git status` empty afterwards), which also
re-verified every routed NPC's 950 name and option label and every row's wiki name against the cache.

### Spot checks

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | 2720 returns 0 for item -1, then unnotes | CONFIRMED | decoded 2720 instr 0-8 |
| 2 | 2720: code 2 takes enum 731 when positive | CONFIRMED | instr 9-28 (`getvar 78336` = varp 306) |
| 3 | 2720: code 4 takes enum 3295 when positive | CONFIRMED | instr 29-48 |
| 4 | 2720: enum 733 for any code unless container 41 | CONFIRMED | instr 49-64 (`getvar 77824` = varp 304) |
| 5 | 2720: param 258/259 == 1 gives 99,000, with param 4244 gives 120,000 | CONFIRMED | instr 65-86 |
| 6 | 2720: script 1425(varp304) == 1 defers to script 1426 | CONFIRMED | instr 87-94 |
| 7 | 2720: container 41 reads enum 11498 | CONFIRMED | instr 96-105 |
| 8 | 2720: value, x3/2 for code 2, x10 for param 7801, min 1 | CONFIRMED | instr 106-131 |
| 9 | Script 1425 special-cases only container 786 | CONFIRMED | its switch table holds the single key 0x312 |
| 10 | Script 12649's switch has the single key 6 | CONFIRMED | its switch table holds the single key 6 |
| 11 | 6077 takes (currency code, item, third arg); code 2 returns enum 732 when the item has an entry | CONFIRMED | instr 0-24: the test is `!= -1`, not `> 0`, and the implementation matches |
| 12 | 6077: enum 1441 when positive, else 30% of value, min 1 | CONFIRMED | instr 25-44 and 100-111 |
| 13 | 6077: only code 5 with param 2195 == 35 zeroes the percent | CONFIRMED | instr 88-99 |
| 14 | 12750 switch: 0 coins, 1 item 6306 in container 93, 2 varp 6526, 3 varp 6527, 4 item 31337, 5 item 34338, 6 varp 6528, 7 varp 6529, else 0 | CONFIRMED | decoded switch table, every branch |
| 15 | This server always sends varp 304 = 139, so the 41/786 branches are dead | CONFIRMED | `ShopViewer.MAIN_STOCK_ITEMS_KEY = 139` and all four `sendConfig(304/299)` sites |
| 16 | Enum 731 is the TzHaar-Mej-Roh store "row for row" | **REFUTED** | the enum holds 14 rune entries and carries all eight store rows at the wiki price; wording corrected in section 3, `Native950ShopCurrencies` and the audit |
| 17 | Enum 732 holds death rune 18 and chaos rune 9 | CONFIRMED | probe; matches the Tokkul sell column of the prices TSV |
| 18 | Enum 11498 has 16 entries and explains none of the price differences | CONFIRMED (count), **REFUTED** (example) | 16 entries, but no nails row; the exemplars are corrected |
| 19 | Container 139 holds 40 slots | CONFIRMED | `ItemsContainerDefinitions(139).length == 40` |
| 20 | Steel nails 52; iron hatchet 1,260 buy / 37 sell on a value of 126 | CONFIRMED | probe |
| 21 | Obsidian cape (value 60,000) costs 90,000 Tokkul | CONFIRMED | probe |
| 22 | A fire rune costs 26 Tokkul from enum 731, not 17 x 3/2 | CONFIRMED | probe: value 17, coin price 17, Tokkul price 26 |
| 23 | Skill capes 99,000, master capes 120,000, hood priced at its value | CONFIRMED | acceptance checks on 9765/9766/31274/9767 |
| 24 | 191 stores, 2,356 rows, 33 general, 3 Tokkul, 1 trading-stick, 187 coin | CONFIRMED | recount of `data/items/shops.json` |
| 25 | 1,073 distinct pinned items (1,070 stocked plus the 3 currencies) | CONFIRMED | recount |
| 26 | 251 routed identities in 242 routing rows | CONFIRMED | recount of `resources/native950/shops-950.json` |
| 27 | Batch 2 "routes 254 identities" (`Native950Shops` javadoc) | **REFUTED** | 251; javadoc corrected |
| 28 | 1,333 pins, and the pin file and prices TSV are generated rather than hand-edited | CONFIRMED | re-ran the probe: identical bytes, `git status` empty |
| 29 | 278 buy rows and 233 sell rows differ from the wiki; 60 free samples | CONFIRMED | recomputed from the regenerated TSV |
| 30 | Tokkul 24 of 24 buy prices equal the wiki | CONFIRMED | TSV plus `TzHaar-Mej-Roh's_Rune_Store.wikitext` (26 / 24 / 210 / 465, all `buy=Not sold`) |
| 31 | Trading sticks 10 of 10 buy and sell prices equal the wiki | CONFIRMED | TSV plus `Gabooty's_Tai_Bwo_Wannai_Cooperative.wikitext` (machete 500/150, uncut opal 20/6 at stock 0) |
| 32 | 317 placed shop-option identities; 253 matched, 51 excluded, 13 unmatched, 2 pages skipped | CONFIRMED | re-ran the harvest in analyze mode; the exclusion tally 13+9+8+6+12+3 sums to 51 |
| 33 | 1,077 rows have several same-name ids | CONFIRMED | 1,077 ambiguity notes |
| 34 | 133 rows dropped, itemised per store | CONFIRMED (total), **REFUTED** (list) | the itemisation summed to 132; Rellekka Long Hall Bar 1 was missing and has been added |
| 35 | 18 wiki-infinite rows take the 1,000 stand-in | CONFIRMED | 18 notes: Hair of the Dog 2, Hickton's 4, Magic Guild 4, the two skillcape shops 4 + 4 |
| 36 | Exactly four stores are truncated to 40 rows (47 / 60 / 52 / 120) | CONFIRMED | four truncation notes; Zaff's and Armour Shop (Anachronia) have exactly 40 rows without truncation |
| 37 | Menu slots: 181 in slot 3, 33 in slot 5, 31 in slot 4, 8 in slot 1 | **REFUTED** | 179 / 33 / 31 / 8 = 251; the old figures summed to 253. Corrected |
| 38 | Option labels Trade 247, Shop 3, Trade-Co-op 1 | CONFIRMED | probe over `Native950Shops.option()` for every routed id |
| 39 | 309 wiki `buy=not` rows are refused | **REFUTED** | 302 of the 2,356 shipped rows carry `noBuyback`. Corrected |
| 40 | 14 legacy stores keep their `npcIds`, and no legacy store still claims a routed merchant | CONFIRMED | recount plus `Native950ShopBatch2DataTest.legacyStoresNoLongerClaimRetailMerchants` |
| 41 | A currency item is never stock | CONFIRMED | no row in the 191 stores carries 995, 6529, 6306, 8951, 31337, 34338 or 37753 |
| 42 | Wiki: stock is unique to each player since 2 September 2009 | CONFIRMED | `Shop.wikitext` line 9 and the 2 September 2009 update entry |
| 43 | Wiki: 1% of the number of items, minimum 1, each minute of the in-game clock | CONFIRMED | `General_stores.wikitext` line 12 |
| 44 | varp 306 and the balance varp are both republished after every trade | **REFUTED** | only `publishBalance` runs on the trade path; varp 306 is written on open (after `sendExtraConfigs`' -1) and on an Info click. The behaviour is right, the sentence was not. Corrected |
| 45 | `Native950ActionRouter.legacyNpcOption` refuses native option 5 | CONFIRMED | `legacyNpcOption(int)` maps only 1-4 |
| 46 | `Native950Interactions.java` was not edited; persistence unchanged, no feature tag | CONFIRMED | the diff against e92f813 touches neither it nor any `Native950Save*` |
| 47 | The two new `ShopCurrency` constants cannot disturb stored data | CONFIRMED | the enum is read by name from JSON and appears in no save path |
| 48 | `openShopForNpc` cannot fail on an unmapped NPC | CONFIRMED | `openShopByNpc` guards with `containsKey` before unboxing |
| 49 | RED logs: `shops-acc-safety1.log` failed on Aleck 5110; `shops-acc-shop1.log` failed "Buy All bought 1 of a stock of 1" | CONFIRMED | both logs carry exactly those failures |
| 50 | Shelves are bounded (48 per player, 8,192 in total) and nothing is retained | **REFUTED** | a shelf whose viewer stopped viewing without the close event running was never idle and was skipped by both eviction passes. See the fix below |
| 51 | The safety acceptance's own result line | CONFIRMED | re-ran unchanged: `PASS native shops: 2190 checks, 603 real ISAAC inputs, 8616 decoded frames` (2,195 checks after the new regression) |
| 52 | The harvest joins on 56 town boxes and 44 hand overrides | **REFUTED** | `TOWNS` has 57 entries and `OVERRIDES` 45; 44 overrides reach a routed merchant because 19785 is also excluded. Corrected in section 1 |
| 53 | `EXCLUDE_IDS` holds the 51 excluded identities in the stated six groups | CONFIRMED | 51 distinct ids: 13 + 9 + 8 + 6 + 12 + 3 |
| 54-61 | `Native950ShopAcceptance` 38 checks, JUnit 9 tests, `Native950MoneyPouchAcceptance`, `Native950WarriorsGuildAcceptance`, `t5_compile`, `t5_check_eol`, a clean tree | CONFIRMED | all re-run by the verifier; commands and results below |

Priority coverage was re-checked against the stream prompt's town list as well: every named town is
routed except Seers' Village / Camelot, where the merchant probe finds no placed shop-option NPC at
all. That gap is now stated in section 7.

### Fixes made

1. **`fd56dcb` - a shelf whose viewer vanished without its close event is released.**
   `Native950ShopStock` recorded `Shelf.viewer` when the screen was built and cleared it only from
   `ShopViewer`'s close event. A logout with `closeInterfaceLocked` set, or a close event another
   feature replaced with its own, left `viewer` pointing at a player who was no longer viewing: the
   shelf was never `idle()`, both eviction passes skipped it (they tested `shelf.viewer == null`),
   the restock cycle never dropped it, and the finished `Player` object stayed reachable. The
   documented 48-per-player / 8,192-total bounds could therefore be exceeded, contradicting section
   4 and the class javadoc. `Shelf.observed()` now also requires the viewer to be unfinished and
   still in the store's `viewingPlayers`; `evictIdle` uses it, and `cycle()` clears the stale
   reference. Regression, 4 new checks in `Native950ShopSafetyAcceptance`: a viewer marked finished
   without closing its screen loses its untouched shelf on the next restock cycle, and no shelf is
   left pinned. Reverting the three lines makes it fail with `AssertionError: a finished viewer's
   untouched shelf is forgotten by the next cycle`, which is how it was proven RED. `step()`'s
   javadoc, which described its argument as the distance from base although the refill case passes
   the base quantity, was corrected in the same commit.
2. **`ba0dd3a` - six wrong or overstated counts** in this report and in the `Native950Shops`,
   `Native950ShopCurrencies` and audit javadocs: rows 16, 18, 27, 34, 37, 39 and 44 of the table
   above. No behaviour changed.

### Unresolved

High: none.

Low, recorded rather than fixed, because each would widen the change:

- `Native950ShopCurrencies.held()` returns -1 for a modified stack and `publishBalance` then sends 0,
  so a player holding a typed or charged Tokkul stack would read 0 on the shop header, although the
  purchase path (which uses its own `count`) refuses that trade with a message. Display only.
- The restock step uses the base quantity while a row refills and the excess while it drains; the
  wiki's "1% of the number of items" does not say which quantity it means. Below 100 items, which is
  almost every row, both readings give the same 1 per minute.
- `ShopViewer`'s constructor now prices TOKKUL and TRADING_STICKS stores from the client scripts for
  legacy (910) players too, not only native ones. That is the same correction batch 1 made for coin
  stores, but it does change what a legacy player is charged in the shipped Tokkul stores.
- Two stores (Zaff's Superior Spellcasting and Armour Shop (Anachronia)) sit at exactly the 40-row
  container limit without being truncated; a later wiki edit adding a row would silently truncate
  them.

### Gate

```
t5_compile shops                                                        # exit 0
t5_run shops com.rs.game.player.client.Native950ShopSafetyAcceptance    # PASS native shops: 2195 checks, 603 real ISAAC inputs, 8618 decoded frames
t5_run shops com.rs.game.player.client.Native950ShopAcceptance          # PASS: 38 shop checks, 404 parsed encrypted 950 frames
t5_test shops Native950ShopBatch2DataTest Native950ShopCurrencyPolicyTest   # OK (9 tests)
t5_run shops com.rs.game.player.client.Native950MoneyPouchAcceptance    # PASS
t5_run shops com.rs.game.player.client.Native950WarriorsGuildAcceptance # PASS
t5_probe shops tools/ShopBatch2PinProbe.java ShopBatch2PinProbe <worktree>   # pins=1333 merchants=251 rows=2356 buyDiffers=278 sellDiffers=233 freeSamples=60, files byte-identical
t5_check_eol shops                                                      # --- 0 rewritten file(s) found
```

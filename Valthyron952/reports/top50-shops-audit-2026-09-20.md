# Roadmap #3 Shops - batch 2 audit (2026-09-20)

Stream `shops`, worktree `temp/top50/wt/shops`, baseline e92f813. Audit row #3: implemented "24
cache-pinned merchant identities, actual native trade/approach, coin/pouch transactions,
controller/stale guards and separate ironman stock"; remaining "remaining merchants, non-coin
currencies and retail stock policies". Original goal: you cannot buy a hatchet, a pickaxe, runes or
food from anyone.

## What exists today (verified by reading the sources in this worktree)

- `Native950Shops` routes 24 NPC identities (`resources/native950/shops-950.json`) whose 950 menu
  carries a literal `Trade` option: 18 of them into private-server `data/items/shops.json` rows
  (shop 1 "General Store" for all twelve shopkeeper/assistant ids 520-531, 16 "Bob's Skilling
  Supplies", 7 "Magic Emporium", 6 "Wydin's Consumables", 8, 2, 3) and five inline stock subsets
  (Aubury 5913, Betty 583, Nurmof 594, Gerrant 11699/12261, Harry 576). 184 SHA-256 pins.
- `Native950ShopTransactions` stages coin purchases/sales (backpack + money pouch) and commits after
  every controller callback; every non-coin currency is refused (`begin()`), as are clue scrolls.
- `Native950ShopPrices` reproduces client scripts 2720 (Buy) and 6077 (Sell) for the default
  currency code only; the 258/259 (99,000 / 120,000) branch and every non-coin branch are left out.
- `ShopViewer` (910) holds ONE shared stock per shop (+1 ironman clone); `restoreItems()` moves each
  slot one unit towards its base every 50 ticks from `World.addRestoreShopItemsTask` and wipes the
  general (sold-item) stock entirely on every restock tick.
- Acceptance: `Native950ShopSafetyAcceptance` (156 checks) and `Native950ShopAcceptance` (38).

## (a) Defects found

1. **Shared stock contradicts the retail era.** Wiki "Shop": "Nearly every store's stock is unique to
   each player" since 2 September 2009 (personalised shops). The engine shares one stock; a second
   buyer depletes the first buyer's shelf and the acceptance even asserts that ("buyers share actual
   same stock").
2. **Restock policy.** Wiki "General stores": stock converges towards the default by 1% of the item
   count (min 1) each minute of the in-game clock. The engine steps 1 unit per 50 ticks (30 s) and
   deletes every sold item on each tick instead of decaying it.
3. **Skill-cape price branch missing.** Script 2720 returns 99,000 (120,000 with param 4244) for any
   item with param 258 or 259 set, regardless of stock. `Native950ShopPrices.buy` skips it, so a
   retail skillcape shop would charge the value while the Buy tab prints 99,000 - the same class of
   mismatch live test 4 found for the Sell tab.
4. **Non-coin currencies refused wholesale**, although the client's own scripts carry a currency code
   in varp 306 (2720 reads it; 6077 takes it as its first argument; 12750 prints the held amount;
   enum 200 picks the icon): code 0 coins, 1 trading sticks (backpack item 6306), 2 tokkul (varp
   6526 balance; fixed prices enum 731/732, else 1.5x value), 4 magic beans (item 31337; enum 3295),
   5 zemomark (item 34338), 3/6/7 varp-backed balances. Enum 731 equals the wiki's TzHaar-Mej-Roh
   rune store rows, all eight of them, among its 14 rune entries (fire rune 26, body 24, chaos 210,
   death 465), which fixes code 2 = Tokkul.
5. **Sell-back rules.** Retail specialty shops buy only the items they list, and rows the wiki marks
   `buy=not` are never bought; the engine buys anything in the stock list, and general stores accept
   everything with no decay.
6. **Trade label.** `handles()` accepts only the literal `Trade`; Gabooty's 950 menu is
   `Trade-Co-op` / `Trade-Drinks`, the Anachronia store assistants carry `Trade` in slot 1.
7. **Dialogue and Trade disagree.** `NPCHandler` still opens private shop 1 for every "shopkeeper"
   Talk-to, and `Bob.java` opens private shop 16, so a Talk-to and a Trade on the same NPC would
   show different stocks once retail rows exist.

## (b) Missing content the framework can support

`MerchantInventoryProbe` (tools/, run against the read-only cache) finds **315 NPC identities placed
in this world** (spawns.json rows with a SAME/RESTYLED verdict, the 46 city/modern overlay tables)
whose 950 definition carries a shop-like option (271 Trade, 31 Exchange, 8 Shop, 3 Buy, 2 Store).
Joining their 950 names with the wiki's `infobox_shop` owners (668 shops) and `storeline` rows
(13,946 rows, 5,773 coin, 2 Tokkul shops, 1 Trading-stick shop placed) gives 242 unique matches, 37
ambiguous (town disambiguation or "(New Varrock)" twins) and 36 with no wiki shop (GE clerks, Max,
familiars, leprechaun `Exchange`, Prifddinas farmers). Only 24 have a native route today.

Supportable now, in priority order: every general store; the skill shops of Lumbridge, Varrock,
Falador, Al Kharid, Draynor, Port Sarim, Rimmington, Edgeville, Taverley/Burthorpe, Catherby,
Seers'/Camelot, Ardougne, Yanille; the Menaphos, Anachronia and Um merchants with wiki stores; the
Tokkul shops (2620/2622/2623) and Gabooty's Co-op (trading sticks); slayer masters' "Slayer
Equipment" (coins); team-cape, pub and market-stall coin shops.

## (c) Out of reach, and why

- **Chronotes, Dungeoneering tokens, Slayer points, reputation, Thaler, commendations, Runecrafting
  guild tokens**: not one of the 1265 shop's client currency codes (script 12750 switch 0..7), and the
  wiki shows those stores on other interfaces; no verified binding exists for them.
- **Shops opened only through dialogue with no 950 Trade-type option** (e.g. Gabooty's Drinky store
  via Talk-to only) stay with the dialogue stream (#6) except where a Trade-type slot exists.
- **Daily/7-day rune stock resets** (wiki "Shop": runes and broad arrowheads refresh on daily reset;
  2026 DailyScape cap): no in-game clock owner exists; runes restock on the general rule instead.
- **Free samples** (wiki `sell=Free`): the client prints script 2720's price for the item id, and no
  script or varp tells it a slot is free, so a sample row is sold at the client's printed price.
- **Sell-price decline with stock**: script 6077 has no stock term (fixed prices; the wiki says the
  same), so "price falls as stock rises" is not a 950 mechanic and is not built.
- **Persistence**: per-player shelves live in memory only; a restart restocks everything.

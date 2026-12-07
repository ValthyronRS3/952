# Roadmap #3 Shops, round 3 - audit (2026-09-21)

Stream `shops3`, worktree `temp/top50/wt/shops3`, branch `r3/shops3`, baseline **6761b31**.

Read first: `reports/r2-shopsfix-2026-09-21.md` (its "Remaining, and why" section is this round's
specification), `reports/top50-shops-batch2-2026-09-20.md`, `reports/top50-shops-2026-09-20.md`,
`AGENT-BRIEF.md`. Quest content is out of scope this round at the user's instruction.

## What round 2 left, and what this round can reach

| # | round-2 remainder | audit verdict |
|---|---|---|
| 1 | no second stock container or paging; 127 wiki rows across five stores cannot be shown | **cache evidence gathered; cannot be bound.** See "Grid" below. What is reachable: the boot check that stops a silent truncation covers only stores >= 2000, so the 131 shipped legacy stores are unchecked. Fix that. |
| 2 | 13 placed shop-option NPCs have no wiki store row | **re-audit with the cache's own menu options.** Five of the thirteen carry no shop option at all (Exchange / Trade XP / Buy), so they are not shop-option NPCs; recording the mechanism per NPC is the honest answer, not stock invented from nothing. |
| 3 | magic bean (code 4) and zemomark (code 5) stores unbound | **reachable and implemented this round.** Script 12750 fixes both codes; three merchants are placed. |
| 4 | restock fidelity - per-store rates | **reachable.** The wiki states two per-store rules this round can implement: the 26 June 2017 ninja list of shops whose whole stock resets at 00:00 game time, and the Milk Shop's shared (non-personalised) stock. |
| 5 | `Native950ShopCurrencies.held()` returns -1 for a modified stack | **already fixed in round 2** (`displayed()` + varp 6526). Re-verified here rather than re-done. |
| 6 | the shop header stays unnamed | **re-audited over every script in the cache, not just 1265's components.** Still unbindable; stronger evidence recorded. |
| - | round-2 low: a mid-session `Native950FeatureState` checkpoint rebuilds the shop shelves | **reachable; fix it.** |
| - | round-2 low: the Warriors' Guild Armoury is four chat-option shops modelled as one | **out of reach this round**: it needs an Anton chat-option route and four store keys, which is new content, not a verification fix. |

## Grid: can the 950 client show more than 40 rows? (work item 1)

Round 2 established that the stock grid draws items container 139 (40 slots) chosen by the server
through varp 304. Round 3 asked the cache three further questions.

1. **The grid's row count is the container's own size, not a constant.** Script 6087, the layout
   script, loops `for (slot = 0; slot < inv_size(container); slot++)` and calls 6089 per slot
   (`tools/shops3_shop_scripts.py --dump 6087`). Nothing in it caps the count at 40.
2. **No component of interface 1265 draws a container statically.** All 218 components decode, and
   not one carries an `invTransmitList` or an `onInvTransmitHook`: the whole grid is built at run
   time by 6087, which registers the inv trigger on whatever container varp 304 holds
   (`tools/Shops3GridProbe.java`).
3. **No client script anywhere writes varp 304.** Twelve scripts read it (2720, 6074, 6081, 6083,
   6084, 6085, 6087, 6089, 6091, 6093, 6102, 6108); zero write it. The only shop varp the client
   sets at all is 303, the Buy/Sell tab. So the client has no page button, no second grid and no way
   to switch the container by itself.

Conclusion: the 40 rows are container 139's declared length and nothing else. Showing more would
mean sending a different container id in varp 304, and the cache names no second shop container -
the 59 containers it declares longer than 40 slots are unrelated, and containers 41 and 786, the
only two the price script 2720 has its own branches for, hold 40 and 9. Binding one would be
inventing a binding. **The truncation stays, and stays explicit.**

## Currencies (work item 3)

Client script 12750's switch, decoded from the cache with the saved opcode map, maps the currency
code in varp 306 to what the header prints:

| code | source | currency |
|---|---|---|
| 0 | script 17401 | coins |
| 1 | `inv_getnum(93, 6306)` | Trading sticks |
| 2 | varp 6526 | Tokkul |
| 3 | varp 6527 | (no server balance) |
| **4** | `inv_getnum(93, 31337)` | **Magic beans** |
| **5** | `inv_getnum(93, 34338)` | **Zemomark** |
| 6 | varp 6528 | (no server balance) |
| 7 | varp 6529 | (no server balance) |

Codes 4 and 5 read the backpack directly, exactly as trading sticks do, so they need no balance varp
and no publish: the header is right as soon as the backpack frame is right. Items 31337 "Magic
beans" and 34338 "Zemomark" exist in the 950 cache. Price branches: 2720 gives code 4 its own fixed
price enum 3295; code 5 has no buy branch (default rules); 6077 zeroes the sell percent for code 5
when item param 2195 equals 35.

Three merchants are placed and carry a shop menu option in the cache:

| npc | 950 name | option | wiki store | currency | wiki rows |
|---|---|---|---|---|---|
| 25839 | Granny Potterington | `Farmers' Market` (slot 3) | Farmers' Market | beans | 64 |
| 26725 | Prehistoric Potterington | `Farmers' Market` (slot 3) | Farmers' Market (Anachronia Dinosaur Farm) | beans | 43 |
| 20858 | Xuan | `Trade` (slot 3) | Xuan's Fresh Produce | zemomark | 5 |

Note honestly: NPC 20858 is the **zombie** Xuan, whom the wiki places in New Varrock (a Dimension of
Disaster instance). This world's pre-existing spawn table puts him in Burthorpe. That placement is
not this stream's and is not changed here; the store binding follows the wiki page his infobox
names.

## Restock (work item 4)

Two per-store rules the wiki states, neither of them modelled today:

- Wiki "Shop", update history, **26 June 2017** ninja patch: "The stock of the following shops now
  reset at 00:00 game time", listing 19 shops. Ten are routed here: Ali's Discount Wares (2003),
  Ava's Odds and Ends (2013), Baba Yaga's Magic Shop (2016), Etceteria Fish (2041), Fernahei's
  Fishing Hut (2045), Gerrant's Fishy Business (2061), Magic Guild Store - Runes and Staves (2103),
  Slayer Equipment (2144), Slayer Equipment (Burthorpe) (2145), Tutab's Magical Market (2167).
- Wiki "Shop", *Personalised shops*: "Inexplicably, this does not apply to the Milk Shop as the
  shop's stock is still shared amongst all players on a given world." The Milk Shop is routed here
  as store 2158 and currently gets a personalised shelf like every other store.

## Out of reach, and why

- A second stock container or paging (above).
- The Warriors' Guild Armoury's four-shop split: new content (an Anton chat-option route).
- The 16 March 2026 seven-day stock cap: later than this revision's cache and no published
  multiplier.
- The shop header's name: no varcstr and no script writes it (see the report).
- The 12 toy-store rows that are RS3 titles, not items.

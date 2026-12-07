# Round 6 follow-up stream `deathrules` - audit (22 September 2026)

Scope (`temp/top50/prompts/r6/deathrules.md`, R6-BRIEF USER DECISIONS item 3, `r6/FOLLOWUPS.md` items 1
and 2): death follows the current RS3 wiki, including what happens when a death exceeds what Death can
hold; this replaces the deliberate refusal and the "never destroy an item" escrow policy wherever the wiki
says items are destroyed, dropped or lost. Baseline `5ae7688` (scratch master with every round-6 stream
merged), worktree `temp/top50/wt/r6-deathrules`, branch `r6/deathrules`.

Evidence gathered for this audit (read-only):

- Code read at 5ae7688: `Native950DeathLedger.java` (whole file), `Native950Death.java`,
  `Native950DeathPolicy.java`, `Native950DeathProtection.java`, `Native950Gravestones.java`,
  `Native950DeathDialogue.java`, `Native950KeptOnDeath.java`, `Native950Wilderness.java`,
  `Native950GuidePrices.java`, `Native950MeleeCombat.java:284-330, 786-822`, `Player.java:6025-6100`,
  `Native950InventoryDrop.java`, `Native950Loot.java`, `World.java:1743-1880` (floor items),
  `ItemConstants.java:532-1010`, the JUnit tests `Native950DeathLedgerTest`, `Native950DeathExtrasTest`
  and the acceptances `Native950DeathLedgerAcceptance`, `Native950VitalsAcceptance`.
- Wiki, fetched fresh today into `temp/top50/wiki/r6-deathrules/` (raw wikitext): Death (mechanic),
  Death's office, Death's Hourglass, Death's deal, Gravestone, Items Kept on Death, Death, Wilderness,
  Skull (status), Spawning, Protect Item, Fury shark, Portent of item protection, Sign of item protection,
  Powder of item protection (+ status), Hoarding, Free death events, Seasinger kiba, Template:Infobox Item.
  "Reclaim" is a disambiguation page that points back to Death (mechanic); there is no separate fee page.
- Data: `resources/native950/kept-on-death-950.tsv` (vitals, 29,622 rows), `ge-guide-prices-950.tsv`
  (economy, 7,323 rows, stamped 22 September 2026 12:41:51 UTC).
- Probe `tools/deathrules/DeathRulesAuditProbe.java` (run with `t5_probe`, output
  `temp/top50/out/r6-deathrules-audit-probe.log`), quoted below.

## The wiki rules this stream implements (short excerpts; the raw pages are cached)

| # | Rule (paraphrase, with the key words quoted) | Source |
|---|---|---|
| R1 | A death while Death still holds items moves them to overflow storage, where reclaiming costs "1% of their value"; overflow "can hold up to 50 items"; when full, "cheaper items will be permanently destroyed" to make room for dearer ones. | Death (mechanic) #From Death |
| R1b | Overflow reclaim "costs 10 times the normal reclaim cost" and the items are sent to the bank; at most 50 items; extra items make "the cheapest items" permanently deleted. | Items Kept on Death #Overflow Storage |
| R1c | A second death, when the player carried more than the protected items: "The first gravestone disappears" and Death's items are replaced by the new death's. | Gravestone #Multiple deaths |
| R2 | Reclaim costs 0.1% of the value, "a minimum cost of 100 coins per stack"; the "three most valuable items are free to retrieve". | Death (mechanic) #From Death; Items Kept on Death #Reclaim costs |
| R3 | Value priority: the Grand Exchange price if available; degraded items use their non-degraded counterparts; untradeable items use "the item's value or a custom death value". Death sorts by reclaim cost (patch 8 May 2017). | Death (mechanic) #From Death, update history |
| R4 | Never-kept items "will immediately be lost" and cannot be protected, even as the only item carried. | Items Kept on Death #Death behaviour |
| R5 | Drop-on-death items (minigame or boss items) are dropped and "immediately visible to other players". | Items Kept on Death #Death behaviour |
| R6 | Skulled deaths in the dangerous Wilderness: no grave, no reclaim from Death, unprotected items "dropped on the ground"; 0 protected by default, +1 each for Protect Item, a fury shark, the powder (up to three); respawn "in Edgeville instead of Death's office". | Skull (status); Wilderness #Death while skulled |
| R6b | Untradeables there: potions stay on the floor for the killed player; some convert to coins for the killer; others "simply disappear". Tradeable degradables "fully break upon being dropped"; tradeable drops are public at once. | Skull (status); Death (mechanic) |
| R6c | A standing gravestone survives a later skulled Wilderness death ("will remain active regardless"). | Gravestone #Multiple deaths |
| R6d | The skull is an opted-in, dangerous-area status; the skulled-anywhere keep rule is under Historical gameplay. | Skull (status) |
| R7 | Opting out of PvP sends a Wilderness death to Death's office; gravestones do not appear in the Wilderness, but a death in the two-tile safe strip gets one "as normal"; Spawning's Edgeville row (3103,3490) is "the default spawn point when dying in the Wilderness". | Items Kept on Death #Respawning; Gravestone; Spawning |
| R7b | In the Wilderness the sign of item protection does not work even in PvM; portents match it (30 March 2015 patch); the powder works in PvP; the fury shark counts (Skull (status) lists it); Protect Item works. | Sign / Portent / Powder of item protection; Fury shark; Protect Item |
| R8 | Office routing (unchanged): wealth risked -> Death's office; items that must be paid for -> office. | Death (mechanic) #Respawning; Spawning |

## (a) Defects (as found at 5ae7688)

| ID | Defect | Where | Wiki |
|---|---|---|---|
| O1 | **Overflow refusal.** When the earlier rows promoted to overflow exceed 50, or the ledger would exceed 188 rows, the death is refused and every carried item is kept ("Your items have been kept because Death's overflow storage already holds 50 stacks ..."). The class javadoc calls this "a deliberate, stated deviation". The user decision replaces it. | `Native950DeathLedger.java:20-29, 275-287` | R1, R1b |
| O2 | The 188-row check runs before the overflow rule and refuses too; with the wiki rule overflow never holds more than 50 and a single death adds at most one backpack plus one worn set, so the refusal can only be an engine capacity failure, not a player-facing rule. | `Native950DeathLedger.java:275-276` | R1 |
| V1 | **Valuation by cache value.** Every candidate is valued `definition.getValue()` (the cache "value"), not the Grand Exchange guide price. Probe: of the 7,121 kept-on-death rows that have a guide price, 7,100 have a guide price different from the cache value (e.g. Abyssal whip cache 120,001 / guide 67,578; Verac's helm 103,000 / 663,753; Sirenic mask 500,000 / 1,136,737; Death rune 310 / 101; Red partyhat 1 / 57,601,833,184). So both the fee and WHICH three items are free are wrong for most items. | `Native950DeathLedger.java:176-202` | R2, R3 |
| V2 | Reclaim values are an `int` (`Row.unitValue`, codec v3 `writeInt`): 24 guide prices exceed 2^31 (Christmas cracker 214,000,000,000; partyhats 36-87 billion; Pumpkin 2,198,643,400), so they cannot be stored at all. | `Native950DeathLedger.java:51-60, 96-107` | R3 |
| V3 | Player-visible text still says "Reclaiming from me costs a fee (this world uses cache item values)" and titles the list "Reclaim items (local cache valuation)". | `Native950DeathDialogue.java:44, 92` | R3 |
| K1 | **`never` items are kept.** 1,750 table rows (e.g. essence pouches, antique lamps, Khazard armour, quest keys) are "never kept ... immediately lost ... cannot be protected in any way" but the policy keeps them (vitals deferred it against the never-destroy rule). | `Native950KeptOnDeath.java:40-45`, `Native950DeathLedger.java:191` | R4 |
| K2 | **`dropped` items are kept.** 142 rows (Castle Wars flags, the Stealing Creation class tools/armour, gatestones, Plank 35146, Goebie supplies ...) should drop on the ground, visible to others. | same | R5 |
| K3 | **Wiki-reclaimable items kept free by local exclusions.** The local 910-era filters run for items the wiki has a rule for. Probe, rows whose wiki rule is `reclaimable`: 9,426 are candidates, but 2,164 are kept because the cache item has a Destroy option, 1,615 by the legacy `ItemConstants.keptOnDeath` name/tradeability list, 1,097 by cache param 31, 176 because the cache value is 0, 89 shards, 1 noted - 5,142 items the wiki says Death holds are kept for free (examples: Silverlight, Wolfbane, Slayer's staff, Pumpkin, the three god books' unholy pages). | `Native950DeathLedger.java:192-200` | R3, Items Kept on Death #Reclaimable |
| K4 | **Noted items are always kept.** `certTemplateId != -1` excludes every banknote; 8,137 of the 8,944 noted ids in the cache note an item that has a wiki rule. A note is the same item for every other rule on the wiki; carrying 1,000 noted rune bars is a free keep here. | `Native950DeathLedger.java:193` | R3 (value via the GE price of the item) |
| W1 | **Skull outside the Wilderness keeps nothing.** `keepCount(player.hasSkull(), ...)` applies the historical "skulled anywhere keeps 0" rule wherever the character is (a native skull comes from the admin `;;skull` command, 3,000 ticks). | `Native950DeathLedger.java:262-263`, `Native950DeathProtection.java:291`, `Native950DeathDialogue.java:104` | R6, R6d |
| W2 | **A skulled death in the dangerous Wilderness is escrowed to Death** (reclaimable, office opens), instead of dropping the unprotected items on the ground with no grave, no reclaim and an Edgeville respawn. The keep count there ignores the fury shark and the powder. | `Native950DeathLedger.java:233-334`, `Native950DeathProtection.java:288-289` | R6, R6b, R6c |
| W3 | **Unskulled Wilderness deaths get no protection extras at all** (`plan` returns NOTHING in the Wilderness): the fury shark and the powder (with Protect Item) are wiki-valid there; only the sign and portents are not. | `Native950DeathProtection.java:288-289` | R7b |
| W4 | **Wilderness deaths respawn in Lumbridge.** Both lethal paths use 3221,3219. | `Native950MeleeCombat.java:297-300, 822`, `Native950Death.java:104-115` | R6, R7 (Spawning, Edgeville row) |
| W5 | The two-tile safe strip north of the wall gets no gravestone (`eligible` uses the whole Wilderness box). | `Native950Gravestones.java:145-147` | R7 (Gravestone trivia) |

## (b) Missing, supportable

- Overflow destruction ordering: "cheaper items ... destroyed in priority" needs a deterministic tie rule the
  wiki does not give (equal value). Plan: rank by stack value, then keep the earlier stored row.
- Logging every removal (destroyed overflow row, destroyed `never` item, dropped item, escrowed stack)
  with id, amount and value in the server log, and a player message naming what was destroyed.
- The guide-price fallback: an item not on the Grand Exchange is valued at its cache value (R3's
  "item's value"); custom death values (the kiba) are not published as data by the wiki (the Infobox
  Item template has no death-value field, checked), so none are applied - stated.
- The Items Kept on Death preview (Death's menu "What would I keep if I died?") must use the same rules.

## (c) Out of reach or deliberately not changed

- **Overflow reclaims "are sent to the players bank"** (R1b). The native bank delivery
  (`Native950Containers.receiveBankItem`) accepts ordinary resources only; typed rows (charges, Invention
  data, UUIDs) have no bank path that keeps their `Native950ItemState`, and one row type going to the bank
  and another to the backpack would be worse than the current single rule. Deferred, stated.
- **PvP**: there is no native opt-in (no Vala route, `Native950Crossings`: "this port has no PvP"), so a
  native character is skulled only through the admin `;;skull` command. The skulled PvM death is
  implemented because the engine has the state; killer credit, the 10-second grace period, coin
  conversion for a killer, the Ironman 25,000-coin rule and fury sharks turning into sharks "for both
  players" all need a player killer and are not built.
- **Custom death values** (seasinger kiba) and the 27 April 2026 fixed fees for rune pouches, quivers
  and nexuses: the wiki publishes no values, and this engine does not model pouch contents in escrow.
- **Hoarding perk**: nothing reads a rolled perk back as an active effect (death2's finding still holds).
- Choosing which items to protect in the Death Preview ("players can also select what they want to
  protect") needs the unbound interface 1626.
- Gravestone page says collapsed-grave items are recovered "from the 'overflow' inventory"; Death
  (mechanic) says "they can return to Death's office and reclaim their items for the usual fee". The main
  mechanics page is followed (a collapse moves nothing to overflow); the conflict is recorded.
- Overflow fee floor (survey D13 "suspected"): Death (mechanic) says overflow costs "1% of their value";
  Items Kept on Death says "10 times the normal reclaim cost", and the normal cost has the 100-coin
  minimum, so the floor is 1,000. The two agree above 100,000 coins; the more specific page is followed
  and the current `OVERFLOW_MULTIPLIER = 10` stays.
- The 72-hour new-character free-death window and the first-death tutorial are local rules the user
  approved earlier (no wiki citation); not in this stream's scope, unchanged.

## Probe output (excerpt, `temp/top50/out/r6-deathrules-audit-probe.log`)

```
never/candidate 84        never/destroyOption 1305   never/param31 349   never/cacheValue0 11   never/legacyKept 1
dropped/candidate 137     dropped/destroyOption 1    dropped/legacyKept 4
reclaimable/candidate 9426  reclaimable/destroyOption 2164  reclaimable/legacyKept 1615
reclaimable/param31 1097    reclaimable/cacheValue0 176     reclaimable/shard 89   reclaimable/noted 1
tableRowsWithGuidePrice=7121 guideDiffersFromCacheValue=7100 guideOverInt=24 guideRows=7323
sample 4151 Abyssal whip   rule=RECLAIMABLE cacheValue=120001 guide=67578
sample 4753 Verac's helm   rule=RECLAIMABLE cacheValue=103000 guide=663753
sample 1038 Red partyhat   rule=RECLAIMABLE cacheValue=1      guide=57601833184
sample 1127 Rune platebody rule=null        cacheValue=1      guide=-1
notedIds=8944 notedWhoseUnnotedHasWikiRule=8137
```

## Plan, in the prompt's priority order

1. Overflow per R1/R1b/R1c: promote held rows to overflow on a death that escrows, destroy the cheapest
   overflow rows beyond 50 (logged, messaged), no player-facing refusal; engine capacity failures (field
   bytes) still keep the loadout and say so.
2. Fees and valuation per R2/R3: guide price of the item's base form (noted -> unnoted, degraded /
   augmented -> original), else cache value; reclaim value stored as a `long` (escrow codec v4, feature
   tag 2 unchanged, v1-v3 still decode); the dialogue text follows.
3. Kept-on-death classes per R4/R5 and K3/K4: a wiki rule decides before any local filter; `never`
   destroyed, `dropped` put on the ground at the death tile, `reclaimable` a candidate; the local 910
   filters only for items the wiki has no rule for. `Native950ItemState` is untouched for surviving items.
4. Wilderness per R6-R7b: skull counts only in the dangerous Wilderness; skulled deaths there drop to
   the ground (tradeables public, degradables broken, untradeable potions for the owner, other
   untradeables gone), no grave, no reclaim, Death's existing rows and grave untouched, Edgeville
   respawn; unskulled Wilderness deaths keep Protect Item + fury shark + powder, no sign/portent, no
   grave (except the safe strip), respawn at Edgeville, office when something was escrowed.
5. Office routing unchanged (R8).

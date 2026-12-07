# Round 6 follow-up stream `deathrules` - report (22 September 2026)

Branch `r6/deathrules` off scratch master `5ae7688` (every round-6 stream merged, including vitals' death
policy and kept-on-death table and economy's `Native950GuidePrices`), worktree `temp/top50/wt/r6-deathrules`.
Audit: `reports/r6-deathrules-audit-2026-09-22.md` (committed first, `39119bb`). Scope: `r6/FOLLOWUPS.md` items
1 and 2 and the user decision of 22 September: death follows the current RS3 wiki, including what happens when a
death exceeds what Death can hold; this replaces the earlier refusal and the "never destroy an item" escrow policy
wherever the wiki says items are destroyed, dropped or lost.

Wiki pages were fetched fresh today into `temp/top50/wiki/r6-deathrules/` (raw wikitext): Death (mechanic),
Items Kept on Death, Gravestone, Death's office, Death's Hourglass, Death's deal, Death, Wilderness,
Skull (status), Spawning, Protect Item, Fury shark, Sign / Portent / Powder of item protection, Hoarding,
Seasinger kiba, Template:Infobox Item. "Reclaim" is a disambiguation page pointing back to Death (mechanic);
there is no separate fee page. Quotes below are short excerpts; the audit has the rule table.

## What changed, in the prompt's priority order

### 1. Overflow and repeated deaths (the refusal is gone)

- **Rule.** Death (mechanic), From Death: a second death while Death still holds items moves them into overflow
  storage, which "can hold up to 50 items"; once full, "cheaper items will be permanently destroyed in priority
  to make room for the more expensive ones". Items Kept on Death, Overflow Storage: the cheapest are
  "permanently deleted and cannot be reclaimed". Gravestone, Multiple deaths: when the new death carried more
  than the protected items, "The first gravestone disappears" and Death's items are replaced by the new death's.
- **Code.** `Native950DeathRules.overflow` (new): every held row gets the overflow flag; above 50 rows the rows
  are ranked by stack value (unit value x amount, which orders stacks exactly as their fees do) and the cheapest
  are dropped from the ledger write. `Native950DeathLedger.death` (`Native950DeathLedger.java:268`) calls it only
  when this death gives Death at least one stack (the Gravestone page's condition); the 188-row and the
  50-overflow refusals are deleted. The destroyed rows vanish in the SAME durable write that stores the new rows,
  before any carried item moves, so an aborted death changes nothing. Each destroyed row is logged
  (`[Valthyron952] Death rules ... overflowDestroyed=[562x1@1000 overflow]`) and named to the player
  ("Overflow storage holds 50 items; the cheapest 1 were destroyed: Chaos rune."). An escrowing death now also
  removes the earlier gravestone even where no new grave can stand (`Native950Gravestones.superseded`,
  `Native950DeathLedger.java:339`): its rows have just moved to overflow, so the old grave would otherwise
  list rows that no longer exist.
- **Still refused (engine capacity, not a rule):** the 16,384-byte feature field. 50 overflow rows plus one
  backpack and one worn set is at most ~97 rows; ordinary rows are 18 bytes, but a death whose rows were nearly
  all maximum-size typed rows (192-byte Invention state) could exceed the field and keeps the loadout with the
  message "reclaim storage is unavailable" (`featureCapacityFailureRetainsEveryItemBeforeAnyMutation`).
- **Interpretations stated:** "items" = stacks (one interface slot each, as round 2 already modelled); equal
  values keep the earlier stored row (the wiki gives no tie rule). A death that loses only never-kept or
  drop-on-death items gives Death nothing, so it moves nothing to overflow and leaves the old grave standing.

### 2. Reclaim fees and item valuation (survey D13)

- **Fee.** Unchanged and confirmed: 0.1% of the stack's value, minimum 100 coins per stack (Death (mechanic);
  Items Kept on Death, Reclaim costs). Overflow: Items Kept on Death says "10 times the normal reclaim cost"
  (Death (mechanic) says "1% of their value"; they agree above 100,000 coins), so the overflow floor is 1,000
  and `OVERFLOW_MULTIPLIER = 10` stays. D13's "suspected" floor is therefore wiki-correct. Gravestone claim
  reductions (1-5%) and Death's deal (50%) apply as before.
- **Valuation.** Death (mechanic): value is the Grand Exchange price "if it is available on the Grand
  Exchange", degraded items use their "non-degraded counterparts", and untradeable items use "the item's value
  or a custom death value". `Native950DeathRules.unitValue`: the guide price (`Native950GuidePrices`, economy's
  pinned Module:GEPrices table stamped 22 Sep 2026 12:41:51 UTC) of the item's base form - an augmented item's
  original, a degraded item's original (`ChargesData`), a banknote's item - and **only when that form has no
  guide price, its cache value** (the wiki's "item's value"). Custom death values are not applied: the wiki
  publishes none as data (Infobox Item has no such field; the kiba page states its value only in prose). The same
  value ranks the protected three ("three most valuable items"; the 2017 patch "sort ... based on their reclaim
  cost" - the fee is monotone in the value, so both orders agree).
- **Why it matters (audit probe):** 7,100 of the 7,121 kept-on-death rows that have a guide price have a
  different cache value (whip 120,001 cache / 67,578 guide; Verac's helm 103,000 / 663,753; Death rune 310 /
  101; Red partyhat 1 / 57,601,833,184).
- **Storage.** 24 guide prices exceed 2^31, so `Row.unitValue` is now a `long` and the escrow codec is
  version 4 (`writeLong`); versions 1-3 still decode. Rows stored before this build keep the value they were
  stored with (the live save copy's two herb rows stay at 1 coin each - `tools/deathrules/DeathRulesSaveProbe`).
  A stack whose fee would exceed 2,147,483,647 coins still cannot be stored and stays carried (for example 38+
  red partyhats); that is the coin-stack limit, stated.
- **Text.** The first-death explanation now says "0.1% of each stack's Grand Exchange value, at least 100 coins
  a stack"; the reclaim list title lost "(local cache valuation)".

### 3. Kept-on-death classes (vitals' deferral)

- **Rule.** Items Kept on Death, Death behaviour: never-kept items "will immediately be lost" and "cannot be
  protected in any way"; drop-on-death items "will be dropped on death and immediately visible to other
  players"; reclaimable items are ranked; always-kept items stay free (always kept outside the Wilderness /
  everywhere / safe-area items).
- **Code.** The production policy (`Native950DeathLedger.WIKI`, `:205`) asks the wiki rule FIRST
  (`Native950DeathRules.rule`: the item's id, then its base form, then the item a banknote notes) and maps it
  through `Native950DeathRules.disposition`: `never` -> destroyed, not ranked, not held; `dropped` -> put on the
  ground at the death tile through the World floor-item lifecycle native loot uses, public at once
  (`publicTransferAllowed`, not invisible); `reclaimable` -> ranked; `always`/`alwaysinclwild`/`safe` -> kept
  free as vitals did. The 910-era local filters (Destroy option, cache param 31, value 0, legacy
  `ItemConstants.keptOnDeath`, notes, lent, bound, shards) now apply ONLY to items the wiki table has no row
  for. Probe: 5,142 wiki-reclaimable items (Silverlight, Wolfbane, the god books, Slayer's staff ...) had been
  kept free by those filters; 1,750 never-kept and 142 drop-on-death rows had been kept.
- **Banknotes** follow the item they note (8,137 of the cache's 8,944 noted ids note an item with a wiki rule):
  two noted dragon plateskirts are held at the plateskirt's guide price; noted logs are kept free like logs.
- **Safety.** Every slot a death empties is re-checked for the exact item instance first; a ground placement
  that fails restores that item to its slot ("Kept because the ground there is unavailable"); every removal is
  logged (`neverDestroyed=[5509x1] dropped=[4037x1]`). `Native950ItemState` is untouched for every item that
  survives (kept, held by Death, reclaimed, retrieved from a grave); a typed item that goes to the ground keeps
  only id/amount/charges (the engine's `FloorItem` carries nothing else) - stated.
- **Safe deaths** (first-death tutorial, the local 72-hour window, safe controllers, Daemonheim) still keep
  everything, never-kept items included (wiki: safe minigames "retain all items").

### 4. Wilderness deaths

- **Skull only counts in the dangerous Wilderness** (`Native950DeathRules.skulledDeath`). Skull (status):
  a skull is an opted-in, dangerous-area status; the skulled-anywhere keep count is in its Historical gameplay
  section. The two-tile strip north of the wall is not dangerous (Wilderness: players and monsters "must be
  outside the safe zone before any skull status ... can take effect").
- **Skulled death in the dangerous area** (`Native950DeathLedger.skulledWildernessDeath`, `:393`): no grave, no
  reclaim, nothing escrowed, so no office; Death's existing rows and any standing grave are untouched (Gravestone:
  the grave "will remain active regardless"); protected count 0, +1 each for Protect Item, a fury shark, the
  powder (max 3); unprotected items go to the ground where the character fell: tradeables public at once,
  tradeable degradables as their broken form ("will fully break upon being dropped"), untradeable potions for the
  owner only ("remain on the floor as-is for the killed player"), every other untradeable disappears (the coin
  conversion is paid to a player killer, and a PvM death has none) except the fury shark, which drops as an
  ordinary shark, public (wiki "Fury shark": "dropped as regular shark instead, for both players"; verify-fix). Tradeable = on the Grand Exchange: the guide
  price table, else the cache's own Exchange flag (item opcode 65, decoded here as `ItemDefinitions.unnoted`); the
  legacy `ItemConstants.isTradeable` is NOT used because it calls overloads and fury sharks tradeable (probe),
  and the wiki says both are untradeable. Potion = the item's cache menu offers "Drink".
- **Opted-out death in the Wilderness:** Death's office as usual when something was held (Items Kept on Death:
  opting out "will instead send a player to Death's Office"); `always` items are at risk there; no gravestone in
  the dangerous area (Gravestone), a grave "as normal" in the safe strip (Gravestone trivia); protection there =
  Protect Item + fury shark + powder (with Protect Item); the sign "does not work ... in the wilderness, even if
  killed in player-versus-monster combat", portents match it (30 March 2015 patch) - `Native950DeathProtection.plan`.
- **Respawn in Edgeville** after any Wilderness death (Spawning, Edgeville row: "the default spawn point when
  dying in the Wilderness"; Skull (status): "respawn in Edgeville instead of Death's office"). The wiki square is
  3103,3490 r=2.5; its centre is a flower bed on this cache (floor-decoration collision,
  `tools/deathrules/DeathRulesPins` map dump), so the respawn tile is 3104,3490, one tile east, inside the
  square and "east of the Edgeville lodestone". `Native950Death.hub` records the death tile at the lethal hit and
  loads the hub's region on demand (the melee respawn waits for its collision; Edgeville's region may not be
  loaded after a death deep in the Wilderness). The recovery message names the hub.
- **PvP is not native** (no Vala route; `Native950Crossings`: "this port has no PvP"), so a native character is
  skulled only by the admin `;;skull` command. Only the PvM part is built: killer credit, the grace period, coin
  conversion for a killer and the Ironman 25,000-coin rule need a player killer. (The fury shark's shark drop
  does not: "for both players" includes the victim, so the verifier built it.)

### 5. Office routing (kept)

Office only when this death escrowed something or the first-death tutorial is owed (vitals' rule, wiki
Death (mechanic) / Spawning). A death that only destroys or drops items, and every skulled Wilderness death,
escrows nothing and opens no office. A Wilderness death that escrowed opens the office from Edgeville, and the
office exit returns there.

## Cache ids and pins

- New `resources/native950/deathrules-950.properties` (generated by `tools/deathrules/DeathRulesPins.java`):
  `item.5509` Small pouch (sample `never`: wiki page "kept = never", "not kept on death") and `item.4037`
  Saradomin flag (sample `dropped`), raw definition SHA-256 (index 19, file id>>>8 / id&255, the reader
  `Native950CacheItems` uses). `Native950DeathRules.verifyCacheBindings` (registered in
  `Native950CachePreflight`, one line) checks both pins and names, that both still carry their wiki class, that
  the Edgeville tile is clear floor with a clear footprint and outside the Wilderness bounds, and that the guide
  price table is loaded. Production code hard-codes no item id. The kept-on-death table (vitals' pin) and the
  guide-price table (economy's pin) are read through their own verified loaders.
- Preflight run: `t5_run r6-deathrules com.rs.tools.modern.Native950CachePreflight` -> `PASS 950 cache preflight`.

## Persistence

- **No new feature tag.** Feature tag 2 (death escrow) now writes **codec version 4** (unit value as a long);
  versions 1, 2 and 3 still decode (JUnit `codecFourStoresLongValuesAndVersionThreeStillDecodes`,
  `typedRowCodecRoundTripsAndLegacyVersionOneStillDecodes`). Rollback note for the integrator: a build from
  before this branch cannot decode a v4 field and would report "reclaim record needs repair" (the bytes stay in
  the save untouched until a newer build reads them).
- Round trips: JUnit `aCheckpointRoundTripKeepsOverflowRowsAndGuidePriceValues` (50 overflow rows + a 3,000,000,000
  value through `Native950SaveStore.encode/decode` and a restored `Player`); acceptance scenario 7 (the session's
  own checkpoint after the overflow death, read back from a disposable store: the same 51 rows); the live
  character's save copy (`temp/top50/r6/player-save-copy-2026-09-22-1147.950`, copied to a temp directory)
  decodes its codec-3 escrow (2 rows), re-encodes as codec 4 and reloads equal
  (`tools/deathrules/DeathRulesSaveProbe`).

## Proof

### Regression acceptance: `Native950DeathRulesAcceptance` (new, 8 scenarios, 46 checks)

A real `Native950Session` with a disposable save store, real native-melee deaths to a Lumbridge Man (7873),
encrypted client inputs where the player acts (office Death option 4 "Reclaim items", the reclaim chatbox
responses, the fury shark's backpack option 1 "Eat" on interface 1473:5), the real world task queue. It uses only
APIs that existed at 5ae7688, so the same source compiles against the baseline.

- **Branch:** `PASS: Native950DeathRulesAcceptance 46 checks passed, 0 failed.`
  (`reports/r6-deathrules-acceptance-branch.log`)
- **Baseline 5ae7688** (compiled against a snapshot of the 5ae7688 full compile with the 5ae7688 resources,
  `temp/top50/out/r6-deathrules-baseline-run.sh`): `FAIL: ... 16 checks passed, 30 failed.`
  (`reports/r6-deathrules-acceptance-baseline-5ae7688.log`). What the baseline printed, per defect:

| Scenario | Baseline 5ae7688 | Branch |
|---|---|---|
| 1 overflow full | "Your items have been kept because Death's overflow storage already holds 50 stacks", carried 4, no office | 3 kept, 1 held, cheapest overflow row destroyed and named, office |
| 2 valuation | Ranger boots held at their cache value 200, 100 coins paid | plateskirt held at guide 156,380, 156 coins paid through encrypted Reclaim items |
| 3 never / dropped | pouch kept; flag escrowed (`4037x1@1`); pouch-only death kept the pouch | pouch destroyed, flag on the ground and publicly visible, no office when nothing held |
| 4 skull at Lumbridge | carried 0, held 4 | carried 3, held 1 |
| 6 skulled Wilderness | carried 1, whip/shield/fury shark escrowed, Lumbridge respawn, office | nothing kept, whip + shield public on the ground, overload owner-only, fury shark dropped as a shark (verify-fix), Death's rows and grave untouched, Edgeville, no office |
| 8 banknotes | noted plateskirts kept free (nothing held) | held at the plateskirt's guide price |
| 5 opted-out Wilderness | carried 3 (no fury shark credit), chaos runes + shark + pickaxe held, old Lumbridge grave still standing, Lumbridge respawn | 4 kept (fury shark), pickaxe + shark held, old grave gone, no new grave, Edgeville, office |
| 7 save round trip | passes (it is a round trip, not a regression) | passes |

### Existing acceptances (all PASS on the branch, final full compile)

Native950DeathRulesAcceptance (46), Native950DeathLedgerAcceptance (258), Native950DeathAcceptance (8),
Native950DeathsOfficeAcceptance (25), Native950DeathPathAcceptance (12), Native950VitalsAcceptance (33),
Native950LifeSignsAcceptance, Native950InventionItemsAcceptance, Native950RestlessGhostAcceptance,
Native950MeleeAcceptance, Native950DungeoneeringAcceptance, Native950DungeoneeringRoutingAcceptance,
Native950FamiliarCombatAcceptance, Native950SkillingfixAcceptance, Native950WorldNpcTablesAcceptance,
Native950InstanceAcceptance; Native950CachePreflight PASS.

**Expectations changed, each to a wiki-cited value** (R6-BRIEF proof rule 3):

- `Native950DeathLedgerAcceptance` Death 2: `require(usedSlots==0,"Skulled death retained items")` -> three
  dearer stacks (Ranger boots, Armadyl godsword, Guthan's platebody; guide prices above the Sirenic mask's) take
  the protected places and the typed four are still seized (Skull (status): skulled-anywhere is historical);
  the same decoys in Death 3 and in the Death's deal section. `whipRow.unitValue == cache value` ->
  `== Native950GuidePrices.price(WHIP)` (and the helm) (Death (mechanic) valuation). "Full overflow did not refuse
  the death and keep every item" -> the death is admitted, 3 kept, overflow holds exactly 50 (Death (mechanic)
  overflow). God book: "no longer a retained destroy item" -> "carries the wiki's reclaimable rule" (the table's
  rule decides). Its check count went 260 -> 258 only because the god-book death now holds two rows instead of
  four and a per-row loop runs twice fewer; no check was removed.
- `Native950DeathLedgerTest`: `skulledDeathKeepsZeroOrOneWithProtectItem` -> `aSkullOutsideTheDangerousWildernessKeepsTheOrdinaryThreeOrFour`;
  `repeatedDeathsPreserveEarlierEscrowAndOverflowKeepsAllNewItems` -> `repeatedDeathsMoveEarlierEscrowToOverflowAndDestroyTheCheapestBeyondFifty`;
  `typedItemsRankLikeOrdinaryItems...` second death uses three dearer stacks instead of a skull;
  `escrowCapacityIsBounded...` second half expects the cheapest destroyed instead of the refusal;
  `typedRowCodecRoundTrips...` expects codec byte 4 (format change); `codecRejects...` uses 5 as the unknown
  version (4 is now valid) and adds three malformed v4 rows.
- `Native950DeathExtrasTest.overflowIsCappedAtFiftyStacksAndTheDeathIsRefusedRatherThanDestroyingItems` ->
  `aFullOverflowStorageDestroysTheCheapestToMakeRoomForTheDearer` (which row goes, the stored order of the rest,
  and no destruction exactly at the cap).

### Unit tests

New `Native950DeathRulesTest` (12 tests, OK): fee table incl. long values, guide-price valuation of base forms,
every wiki rule's disposition, never-kept items destroyed and unprotected, overflow ranking/tie/stack value,
dangerous-area and skull predicates, the skulled keep count, skulled losses by tradeability, codec 4 / 3, the
checkpoint round trip. Area run (16 classes, 230 tests): Native950CombatDataTest, CombatExperienceTest,
CombatStylesTest, DeathExtrasTest, DeathLedgerTest, DeathPathTest, DeathRulesTest, InstanceTemplateTest,
LifeSignsTest, MeleeCombatTest, MeleeFootprintIntegrationTest, MeleeSafetyTest, NpcCombatProfileTest,
OffensiveAbilitiesTest, OfficeExitTest, VitalsTest -> `OK (230 tests)`. (The new JUnit class cannot compile
against 5ae7688 - it tests the new API - so the baseline regression is the acceptance above.)

### Commands

```
source <project>/temp/top50/tools.sh
t5_compile r6-deathrules                                            # exit 0
t5_run r6-deathrules com.rs.game.player.client.Native950DeathRulesAcceptance
bash temp/top50/out/r6-deathrules-baseline-run.sh com.rs.game.player.client.Native950DeathRulesAcceptance <wt>/game/com/rs/game/player/client/Native950DeathRulesAcceptance.java
bash temp/top50/out/r6-deathrules-run-acc.sh final <Acceptance>...  # the batch above
t5_test r6-deathrules Native950DeathRulesTest Native950DeathLedgerTest Native950DeathExtrasTest ...
t5_probe r6-deathrules <wt>/tools/deathrules/DeathRulesAuditProbe.java com.rs.game.player.client.DeathRulesAuditProbe
t5_probe r6-deathrules <wt>/tools/deathrules/DeathRulesPins.java com.rs.game.player.client.DeathRulesPins
t5_probe r6-deathrules <wt>/tools/deathrules/DeathRulesSaveProbe.java com.rs.game.player.client.DeathRulesSaveProbe
t5_run r6-deathrules com.rs.tools.modern.Native950CachePreflight
T5_BASE=5ae7688 T5_PREFIX=r6 bash temp/top50/check-eol.sh deathrules  # --- 0 rewritten file(s) found
```

## Files

New: `game/com/rs/game/player/client/Native950DeathRules.java`, `Native950DeathRulesAcceptance.java`,
`resources/native950/deathrules-950.properties`, `tests/modern947/Native950DeathRulesTest.java`,
`tools/deathrules/DeathRulesAuditProbe.java`, `DeathRulesPins.java`, `DeathRulesSaveProbe.java`, the two reports
and the two acceptance logs. Changed: `Native950DeathLedger.java` (row value, codec 4, wiki policy, death flow,
skulled path, preview), `Native950DeathProtection.java` (Wilderness protections), `Native950Gravestones.java`
(`eligible`, `superseded`), `Native950Death.java` (Wilderness hub), `Native950DeathDialogue.java` (text,
preview), `Native950KeptOnDeath.java` and `Native950DeathPolicy.java` (javadoc only),
`Native950DeathLedgerAcceptance.java`, `Native950DeathLedgerTest.java`, `Native950DeathExtrasTest.java`.
Shared: `Native950MeleeCombat.java:297` and `:301` (vitals' respawn region: the hub tile and its name),
`Native950CachePreflight.java:39` (one registration line after vitals').

## Residual limits (stated, not built)

- Overflow reclaims go to the backpack; the wiki sends them "to the players bank". The native bank delivery
  (`receiveBankItem`) takes ordinary resources only, and typed rows would lose their `Native950ItemState`.
- Custom death values (seasinger kiba) and the 27 April 2026 fixed fees for rune pouches / quivers / nexuses: no
  published values; this engine does not model pouch contents in escrow, so it already charges the container's
  own value.
- While skulled in the dangerous area, signs/portents of life and death "will not work" (Skull (status)); the
  life-sign gate still reads only the legacy `isCanPvp` flag (not a keep-count or item-destination rule; another
  stream's file).
- Hoarding perk; choosing which items to protect (interface 1626 is still unbound); Wilderness dungeons outside
  vitals' surface bounds; the Gravestone page's "collapsed items ... from the 'overflow' inventory" conflicts with
  Death (mechanic)'s "the usual fee" - the main mechanics page is followed.
- Ground drops live 120 s (the engine's standard 60 private + 60 public; the wiki's two-minute rule for death
  drops is historical trivia). A dropped typed item keeps id, amount and charges only.

## LIVE TEST STEPS

Rebuilt server; keep `logs/server.out.log` open and search for `Death rules player=` (every death that removes
anything prints one line) and `Player death player=`. Each step is independent: `;;item` refills what a step
needs. A Constitution-10 character (1,000 LP) dies quickly to the Lesser demon: `;;npc 16207` spawns one on your
tile (npccombat: 200 LP magic max hit); any monster that can kill you works as well. Before each step bank
anything you want to keep, take off every worn item (worn items are ranked with the backpack and would change
which stacks are protected), and `;;skull` only where a step asks for it. Precondition (verifier): if a death
says your items were kept because of the new-character free-death period or Death's first-death talk, that
death tested nothing; finish Death's talk once and use a character older than 72 hours, then start again.

1. **Guide-price reclaim fee.** At Lumbridge, carry only `;;item 2577`, `;;item 2581`, `;;item 1187`,
   `;;item 4585` and `;;item 995 1000`; `;;npc 16207`, attack it, let it kill you. In Death's office right-click
   Death -> Reclaim items, pick the stack, "Pay and reclaim."
   - Fixed: "Death holds 1 item stacks ..."; the held stack is the Dragon plateskirt at "156 coins"; paying takes
     156 coins.
   - Broken: the held stack is the Ranger boots at 100 coins.
2. **Never kept and drop on death.** Carry `;;item 5509` (Small pouch), `;;item 4037` (Saradomin flag) and four
   rune stacks (`;;item 563 100`, `;;item 561 100`, `;;item 562 100`, `;;item 560 100`); die as in step 1.
   - Fixed: "Never kept on death, now gone: Small pouch." and "Dropped where you fell: Saradomin flag."; leave
     the office at once and walk back: the flag lies where you died for two minutes; Death holds only the death
     runes.
   - Broken: the pouch is still in your backpack and the flag is kept or held by Death.
3. **No office when only a never-kept item is lost.** Carry only `;;item 5509`, a bronze pickaxe (`;;item 1265`)
   and a tinderbox (`;;item 590`); die.
   - Fixed: the pouch is gone, both tools kept, you stand up at Lumbridge (3221,3219) with no Death's office.
   - Broken: the pouch is still carried.
4. **Overflow full.** This needs Death to already hold 51 stacks, which a live character cannot build quickly;
   it is proven by the acceptance (scenario 1). Live, the visible part is: after any two escrowing deaths without
   reclaiming, the second says "Your N earlier stack(s) moved to overflow storage at 10 times the fee." and
   Death's Talk-to menu "Reclaim from overflow storage." lists them at ten times the fee.
   - Broken: the second death says "Your items have been kept because ..." (refusal) - only possible once 51
     stacks are held.
5. **Opted-out Wilderness death.** Die once at Lumbridge carrying four rune stacks so a gravestone stands, and
   leave Death's office at once: the grave's timer (1 minute 45 seconds for the basic plaque) must still be
   running when you die again. Then `;;tele 3100 3560`, carry `;;item 20429` (fury shark), four rune stacks,
   `;;item 1265` and `;;item 385`; Eat the fury shark, `;;npc 16207`, attack, die within the minute.
   - Fixed: "Your earlier gravestone disappears; Death still holds those items." and "Protected by: fury shark
     (+1)."; four rune stacks kept, Death holds the pickaxe and the shark; the
     Lumbridge gravestone is gone and no new one stands; "You recover in Edgeville." - you stand at 3104,3490 in
     Edgeville (east of the lodestone), then Death's office opens; leaving it returns you to Edgeville.
   - Broken: "You recover in Lumbridge."; only three stacks kept; the old Lumbridge grave timer still shows.
6. **Skulled Wilderness death** (only if your account has admin rights for `;;skull`). `;;tele 3100 3560`,
   carry `;;item 4151`, `;;item 1187`, `;;item 15332` (Overload (4)), `;;item 20429`; type `;;skull`;
   `;;npc 16207`, attack, die.
   - Fixed: "Dropped where you fell: Dragon sq shield, Abyssal whip, Shark, Overload (4)." (the fury shark drops
     as an ordinary shark, verify-fix); you stand up in Edgeville; no Death's office; Death holds nothing new.
     `;;tele 3100 3560` and look beside the demon's spot within two minutes: the whip, shield, shark and overload
     lie where you fell and you can pick them up.
   - Broken: Death's office opens and Death holds the whip and shield; you stand up in Lumbridge; or (the
     pre-verify build) "Lost for good: Fury shark." and no shark on the ground.
7. **A skull at Lumbridge changes nothing** (admin rights). `;;skull`, carry four rune stacks at Lumbridge, die.
   - Fixed: three stacks kept, Death holds one.
   - Broken: nothing kept, Death holds four.

## Verification (adversarial)

Verifier, 22 September 2026. Branch `r6/deathrules`, baseline `5ae7688`. Every changed file's diff was read
(`git diff 5ae7688..784eb49`). The current RS3 wiki pages were fetched again through the API
(`action=parse&prop=wikitext`): Death (mechanic), Items Kept on Death, Gravestone, Skull (status), Wilderness,
Spawning, Death's office, Fury shark, Sign / Portent / Powder of item protection, Protect Item. The verifier
ran the programs itself. The baseline regression was re-run in a scratch worktree at 5ae7688
(`temp/top50/wt/r6v-deathrules-base`, removed afterwards) with the new acceptance copied in: `FAIL: ... 16 checks
passed, 30 failed.`, the same failures the report lists. A verifier probe
(`tools/deathrules/VerifyDeathProbe.java`) read values, rules, tradeability, the
Edgeville tiles and the safe strip from the 950 cache.

### Spot checks (46)

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | Fee 0.1% of value, minimum 100 coins per stack | CONFIRMED | Death (mechanic) #From Death; `fee()` |
| 2 | The three most valuable items are free | CONFIRMED | Death (mechanic); `keepCount` |
| 3 | Overflow holds 50 items, and the cheapest are destroyed when it is full | CONFIRMED | Death (mechanic); IKOD #Overflow Storage; `Native950DeathRules.overflow` |
| 4 | Overflow reclaims cost 10 times the normal fee | CONFIRMED | IKOD "10 times the normal reclaim cost" |
| 5 | The wiki sends overflow reclaims to the bank (deferred) | CONFIRMED | IKOD "sent to the players bank"; the deferral is stated |
| 6 | The 188-row and 50-overflow refusals are removed | CONFIRMED | diff; acceptance scenario 1; baseline printed the refusal |
| 7 | At most 97 rows, so MAX_ROWS=188 still bounds decode | CONFIRMED | 50 overflow + one backpack (28) + one worn set |
| 8 | Destroyed rows are written in the same durable write, before any item moves | CONFIRMED | `death()`: `write(...)` comes before `clear` |
| 9 | Destroyed rows are logged and named to the player | CONFIRMED | scenario 1 message "the cheapest 1 were destroyed" |
| 10 | The overflow move happens only when this death gives Death a stack | CONFIRMED | Gravestone #Multiple deaths ("assuming one was carrying more than the protected amount"); `if(!seized.isEmpty())` |
| 11 | An escrowing death removes the earlier grave | CONFIRMED | Gravestone "The first gravestone disappears"; scenario 5 |
| 12 | Valuation is the GE price, degraded items use the base form, and other items use their value | CONFIRMED | Death (mechanic) value priority; `unitValue` |
| 13 | Whip cache 120,001 / guide 67,578; plateskirt cache 270,000 / guide 156,380; Ranger boots cache 200 | CONFIRMED | verifier probe |
| 14 | 24 guide prices exceed 2^31 | CONFIRMED | `awk` over `ge-guide-prices-950.tsv`: 24 |
| 15 | Codec v4 writes a long, and v1-v3 still decode | CONFIRMED | diff; JUnit codec tests |
| 16 | The live save copy round-trips (codec 3 -> 4) | CONFIRMED | `DeathRulesSaveProbe` rerun: 2 rows, re-encoded as codec 4, "escrow rows equal: true" |
| 17 | Banknotes follow the item they note | CONFIRMED | `valueId`; 4586 unitValue 156,380 (probe); scenario 8 |
| 18 | never = destroyed and never protected | CONFIRMED | IKOD #Items that are never kept; scenario 3 |
| 19 | dropped = ground, public at once | CONFIRMED | IKOD #Items that drop on death; scenario 3 `visibleTo("someone else")` |
| 20 | Table class counts: 1,750 never and 142 dropped | CONFIRMED | `cut -f2` over the TSV |
| 21 | Local 910 filters now apply only to items with no wiki row | CONFIRMED | `WIKI.disposition` diff |
| 22 | 5,142 wiki-reclaimable items were kept free | NOT RE-RUN | probe count from the audit; the method was read |
| 23 | "always" is at risk in the Wilderness | CONFIRMED | IKOD "always kept when death happens outside the Wilderness"; scenario 5 |
| 24 | A skull matters only in the dangerous Wilderness | CONFIRMED | Skull (status) Historical gameplay; opt-in section |
| 25 | Skulled deaths get no grave, no reclaim and unprotected items on the ground | CONFIRMED | Skull (status); Wilderness #Death while skulled |
| 26 | Skulled: 0 protected, +1 each for Protect Item, fury shark and powder | CONFIRMED | Skull (status); JUnit `aSkulledWildernessDeathProtectsAtMostThree` |
| 27 | Tradeable drops are public at once | CONFIRMED | Skull (status) "Tradeable dropped items are instantly available to be picked up by anyone" |
| 28 | Untradeable potions stay for the owner only | CONFIRMED | Skull (status); scenario 6 |
| 29 | Other untradeables disappear (no killer) | CONFIRMED with one exception | Skull (status); see 30 |
| 30 | A fury shark disappears; fury-shark-to-shark "needs a player killer" | **REFUTED** | Fury shark: "any carried fury sharks upon death in PvP are dropped as regular shark instead, for both players". The victim gets the shark too, so no killer is needed. Fixed |
| 31 | Tradeable degradables drop in their broken form | CONFIRMED | Death (mechanic) "will fully break upon being dropped"; JUnit |
| 32 | Legacy `isTradeable` calls overloads and fury sharks tradeable; the cache flag does not | CONFIRMED | probe: 15332/20429 legacyTradeable=true, unnotedFlag=false |
| 33 | A standing grave survives a skulled death | CONFIRMED | Gravestone "will remain active regardless"; scenario 6 |
| 34 | Sign of item protection does not work in the Wilderness, even in PvM | CONFIRMED | Sign page; Death (mechanic) |
| 35 | Portents do not work in the Wilderness | CONFIRMED (inferred) | Portent page: "matching their functionality in the Wilderness"; examine "Does not work in PvP areas" |
| 36 | The powder works in PvP, together with Protect Item | CONFIRMED | Powder page |
| 37 | No gravestone in the dangerous Wilderness; the safe strip gets one | CONFIRMED | Gravestone (line 12 and trivia); `inSafeStrip` y=3524 true, y=3525 false (probe) |
| 38 | The safe strip is two tiles and skulls take effect only outside it | CONFIRMED | Wilderness #wall and safe zone |
| 39 | Edgeville is the Wilderness spawn, wiki square 3103,3490 | CONFIRMED | Spawning Edgeville row |
| 40 | 3103,3490 is blocked; 3104,3490 is clear and outside the Wilderness | CONFIRMED | probe floorFree false / true, wild=false |
| 41 | An opted-out Wilderness death goes to the office when something is held | CONFIRMED with a wiki conflict | IKOD "Opting out of PvP will instead send a player to Death's Office". Death's office page: "When players die outside of the Wilderness, they will be transported here". The more specific IKOD sentence is followed |
| 42 | Office routing unchanged | CONFIRMED | scenario 3 second half: no office; DeathPathAcceptance 12 |
| 43 | Acceptance counts: DeathRules 46, Ledger 258, Death 8, Office 25, Path 12, Vitals 33 | CONFIRMED | verifier runs |
| 44 | Baseline 5ae7688: 16 passed, 30 failed | CONFIRMED | verifier scratch-worktree run |
| 45 | Ledger acceptance PASS text describes what passed | **REFUTED** | it still said "the 50-stack cap refused rather than destroyed". The text is fixed |
| 46 | Shared-file edits are minimal and in the owned region | CONFIRMED | MeleeCombat 297/301 (vitals respawn), Preflight 1 line |

### Symptom check

- Guide-price fee (step 1): LIKELY GONE. The server sends the fee in the reclaim chatbox options. The encrypted
  "Reclaim items" route, the option page and the 156-coin payment are proven. The client only draws the
  option text.
- Never-kept and dropped items (steps 2-3): LIKELY GONE. The backpack refresh and the floor item go through
  the same inventory and `Native950GroundItemsView` paths that native loot uses. Visibility to another player
  is asserted at the server.
- Overflow refusal (step 4): GONE at the server (scenario 1). Live, only the "moved to overflow storage" line
  is quickly visible.
- Wilderness respawn in Lumbridge (steps 5-6): LIKELY GONE. The teleport lands at 3104,3490 through the
  existing `setNextWorldTile` path, and the hub region is loaded before the collision check.
- Skulled death escrowing (step 6): LIKELY GONE. This needs the admin `;;skull` command; there is no native
  PvP opt-in.
- Skull at Lumbridge keeping 0 (step 7): GONE (acceptance scenario 4, JUnit).

### Fixes made (commit `deathrules: verify-fix: ...`)

1. A fury shark lost in a skulled Wilderness death now drops as an ordinary, public shark (385)
   (`Native950DeathRules.skulledLoss`). Shark 385 is pinned in `deathrules-950.properties` (`drop.furyshark`,
   `item.385` raw-definition SHA-256) and name-checked by `verifyCacheBindings`. The fury shark's own identity
   is checked by `Native950DeathProtection.verify`. Regression: JUnit
   `aFurySharkLostInASkulledDeathDropsAsAnOrdinaryShark` failed on the pre-fix classes (`Tests run: 13,
   Failures: 1`) and passes now. Acceptance scenario 6 now asserts the shark on the ground (still 46 checks).
   The report's LIVE TEST STEPS step 6 is updated.
2. `Native950DeathLedgerAcceptance`'s PASS text no longer claims the 50-stack cap is "refused rather than
   destroyed".
3. LIVE TEST STEPS: added the precondition about unworn items and the free-death window, the grave-timer timing
   for step 5 with its distinguishing message, and the new step 6 outcome. The LIVE TEST STEPS above are the
   final ones.

### Unresolved

- HIGH: none.
- LOW:
  - `Native950DeathAcceptance` still prints "none when skulled". It exercises the legacy 910
    `DeathItemsManager` (not the native ledger), which keeps the historical rule. Native characters reach it
    only through legacy boss controllers that the native layer does not route.
  - A raw degraded id with no `ChargesData` (for example `;;item 4976`, "Verac's helm 100") is valued at its
    cache value (103,000), not the base item's guide price. It has no wiki row, and the local filters decide.
  - A fresh tradeable degradable with no `ChargesData` drops unbroken in a skulled death.
  - Coins in the backpack are never at risk (995 is skipped before any rule). The engine treats backpack
    coins as the money pouch, which the wiki keeps everywhere.
  - The "safe" class keeps only the item itself, not "any other items the player is holding" (IKOD). This is
    unreachable in practice, because safe items exist only in safe areas.
  - The Spawning page ("respawn immediately in Edgeville") and the Death's office page conflict with IKOD's
    opted-out office rule. IKOD is followed.

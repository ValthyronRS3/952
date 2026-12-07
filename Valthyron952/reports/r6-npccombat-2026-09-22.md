# Round 6 stream `npccombat` - report (22 September 2026)

Goals #11 (combat data for modern monsters), #8 (placements that can be interacted with) and #29 (Slayer);
live defects D5 (early-game creatures refused) and the data half of D3 (a Lumbridge Man landing 100 LP).
Branch `r6/npccombat`, baseline `029136b`. Audit: `reports/r6-npccombat-audit-2026-09-22.md`.

## Result in one table (measured, not estimated)

Attackable placements per town and how many the combat catalogue refuses, computed by the SAME source
(`tools/npccombat/TownRefusalProbe.java`, only baseline APIs) against the 029136b classes and against this
branch, with the live overlay flags of `Start-950Server.ps1`. Raw output:
`reports/r6-npccombat-town-refusals-029136b.txt` and `reports/r6-npccombat-town-refusals-branch.txt`.

| Town (map regions) | Attackable placements | Refused at 029136b | Refused now |
|---|---|---|---|
| Lumbridge (12593-12595, 12849-12851) | 243 | **114** | **3** |
| Draynor (12337-12339) | 36 | 11 | 0 |
| Varrock (12596-12598, 12852-12854, 13108, 13109) | 125 | 18 | 3 (verify-fix: +1, removed barbarian 5909) |
| Al Kharid (13105-13107) | 29 | 4 | 0 |
| Falador (11827, 11828, 12083, 12084) | 118 | 55 | 1 |
| Port Sarim incl. Rimmington (11570, 11571, 11826, 12081, 12082) | 87 | 30 | 5 |
| Barbarian Village / Edgeville (12341, 12342) | 59 | 19 | 1 |
| **Total** | **697** | **251** | **13** |

The survey measured 239/112 (live log) and 242/114 (its spawn probe) for Lumbridge; this probe measures 243/114
at the baseline (a static enumeration counts a few rows the survey's live region load had not reached).

The server prints the same table at first admission (when the content tables load), e.g.:

```
[Valthyron952] npccombat attackable placements / refused by town: Lumbridge 243/3, Draynor 36/0, Varrock 125/3, Al Kharid 29/0, Falador 118/1, Port Sarim 87/5, Barbarian Village/Edgeville 59/1; total 697/13
[Valthyron952] npccombat refused in Lumbridge: 30877 Ram (level 2): placed 950 identity has no native combat row x3
...
[Valthyron952] npccombat placement index: 17838 placements, 98 Slayer families placed and admitted, 104 native combat rows verified, in N ms
```

The 13 that remain (12 as implemented, plus 5909 after the verify-fix), each with its reason:

| Town | id / name | Placements | Reason (catalogue) | Why not authored |
|---|---|---|---|---|
| Lumbridge, Port Sarim | 30877 Ram | 3 + 2 | placed 950 identity has no native combat row | Its wiki page "Ram (Blooming Burrow)" is an `{{Infobox NPC}}` for an unreleased NPC ("options = Examine"); no combat line exists |
| Varrock | 189 Monk of Zamorak | 1 | invalid authored combat stats | Quest-area NPC; not in the Lumbridge/Draynor scope; wiki line not re-read this round |
| Varrock | 645 Jonny the beard | 1 | invalid authored combat stats | Shield of Arrav quest NPC (drops a quest item the native layer does not model) |
| Varrock | 5909 Barbarian | 1 | missing authored combat row | Verify-fix: the only wiki line is "Barbarian#Blue Moon Inn (historical)", and the wiki says this barbarian was removed from the game; R6-BRIEF (user decision) forbids offering historical content as live. The legacy `spawns.json` row at 3224,3402 still places her (world population, not this stream) |
| Falador | 2312 Rooster | 1 | placed 950 identity has no native combat row | "Rooster (Falador farm)" has no `{{Infobox Monster}}` |
| Port Sarim | 23131 Mugger | 1 | missing authored combat row | The 950 definition is level 1 with NO combat parameters; the wiki line (Mugger#4) is level 15 - the cache cannot corroborate it |
| Port Sarim | 2684 Anja, 745 Wormbrain | 1 + 1 | missing authored combat row | Quest NPCs (Wormbrain carries a Dragon Slayer map piece) |
| Barbarian Village | 272 Lucien | 1 | missing authored combat row | Temple of Ikov quest NPC |

## What changed

### 1. The identity gate (D5)

`Native950NpcCombatCatalog.inspectRunningCache` refused every id the 910-vs-950 comparison
(`Native950IdValidity`) does not call same/restyled, before any native row was consulted
(`Native950NpcCombatCatalog.java:28-29` at 029136b). New `Native950PlacedIdentities` admits an id that a
**pinned wiki overlay table places**: the eleven `Native950CityPopulations` areas plus `Native950ModernAreas`,
read through each table's own `spawns()`, which refuses the whole table when a definition no longer hashes to
its `npc.<id>=` pin or a row's cache name drifted. The gate is independent of the `-D` overlay flags.

Admitting the identity does NOT admit the 910 JSON rows keyed by that id (combatDefs.json 2310 describes a
different 910 creature): an admitted-but-unsafe id resolves only through a native row; without one it is refused
as "placed 950 identity has no native combat row". `Native950Slayer.verifyCacheBindings`/`liveMaster` use the same
rule, which is what enables Jacquelyn.

### 2. Native wiki combat rows and `maxHitLifePoints()` (D5, D3 data half)

New table `resources/native950/npccombat-rows-950.tsv` (105 rows as implemented; 104 after the verify-fix removed 5909), loader `Native950NativeCombatRows`, pins
`resources/native950/npccombat-950.properties` (SHA-256 of each raw index-18 definition, generated by
`tools/npccombat/NpcCombatRowPinGenerator.java`). Every row is the RS3 `{{Infobox Monster}}` line (page#version in
the row), expanded per version by `tools/npccombat/wiki_infobox.py` from pages cached in
`temp/top50/wiki/r6-npccombat/`. `verifyCacheBindings()` re-checks, once per cache: the pin, the cache name, the
combat level, param 14 (speed), 26 (combat class), 2865 (armour), the accuracy param of the damage type
(29/4/3) and the max-hit store (641/643/965, `store/10 == maxHitLp`). It is wired into `Native950CachePreflight`
(which throws on drift); at run time a drifted table refuses those creatures ("native combat row no longer matches
the 950 cache", logged once) instead of throwing out of a region's population.

A row is authoritative for LP, max hit, the four levels, damage type and aggression. With a SAFE 910 identity it
keeps the inherited attack/block/death animation ids and delays (so the Lumbridge Man still punches with 422);
otherwise the animations stay -1.

Key values (wiki / cache agree unless noted):

| Creature (ids) | Wiki page#version | Level | LP | Max LP | Att/Def | Acc (cache) | Armour | Speed |
|---|---|---|---|---|---|---|---|---|
| Goblin 11232-11240 (even) | Goblin (Lumbridge)#1-5 | 2 | 550 | 40 | 2/2 | 20 | 120 | 4 |
| Goblin 8638, 11233-11241 (odd), 12354, 12356 | Goblin#Level 2 (1-8) | 2 | 550 | 40 | 2/2 | 20 | 120 | 4 |
| Goblin 12353/12355/12357 | Goblin (Lumbridge)#6-8 | 2 | 550 | 40 | 2/2 (was 8/2) | 20 | 120 | 4 |
| Goblin 13247-13250 | Goblin#Level 5 (9-12) | 5 | 1,300 | 80 | 4/4 | 40 | 140 | 4 |
| Giant rat 20500/20501 | Giant rat#Level 4 (grey/brown) | 4 | 1,100 | 40 | 4/2 | **40** (wiki 50) | 110 | 4 |
| Giant spider 20499 | Giant spider#Level 4 | 4 | 1,000 | 40 (ranged) | 3/3, Ranged 3 | 30 (param 4) | 120 | 4 |
| Swamp frog 27733 | Swamp frog | 4 | 650 | 40 | 5/2 | 50 | 120 | 4 |
| Spider 61 | Spider#Common | 1 | 50 | 4 (ranged) | 0/1, Ranged 1 | 110 (param 4) | 110 | 4 |
| Imp 708 | Imp | 5 | 200 | 16 | 4/4 | 140 | 140 | 4 |
| Cow 14999 / 14998 | Cow#Standard (3) / (2) | 2 | 1,000 | 20 | 2/1 | 20 | 110 | 4 |
| Guard 9234 | Guard (Varrock)#Female | 25 | 900 | 72 | 18/18 | 292 | 292 | 4 |
| Lumbridge guardsman 9213 | Lumbridge guardsman (Lumbridge Market) | 9 | 350 | 28 | 7/7 | 171 | 171 | 4 |
| Calf 2310, Duckling 2694/6112, Drake 6114, Squiggles 27566 | Calf#1, Duckling#Yellow(/Brown), Drake, Squiggles | 1 | 500 / 50 / 250 / 250 | 20 | 1/1 | 10 | 110 | 4 |
| Spellwisp 16208 | Spellwisp | 18 | 650 | 104 (magic) | Magic 13, Def 13 | 234 (param 3) | 234 | 4 |
| Shady stranger 8339 | Shady stranger#1 | 56 | 2,000 | 160 | 40/40 | 628 | 628 | 4 |
| Lesser demon 16207 | Lesser demon (Wizards' Tower) | 70 | 5,000 | 200 (magic) | Magic 50, Def 50 | 850 (param 3) | 850 | 4 |
| Man 7873-7879 | Man#Lumbridge (1-7) | 2 | 100 | **8** | 2/2 (was 3/3) | 120 | 120 | 4 |
| Woman 7880-7884 | Woman#Lumbridge (1-5) | 2 | 100 | **8** | 2/2 | 120 | 120 | 4 |
| Chicken 41, 1017, 2313-2315 | Chicken | 1 | 250 | **15** | 1/1 | 10 | 110 | 3 |
| Rat 47 / 2682 | Rat#Common / #Stronghold of Security | 1 | 50 | **4** | 1/1 | 110 | 110 | 4 |
| Zombie rat 6088-6090 | Zombie rat 1-3 | 2 | 100 | 8 | 2/2 | 120 | 120 | 4 |
| Thief 2674 | Thief#Port Sarim | 14 | 850 | 40 | 9/8 | **202** (wiki 191) | **202** (wiki 181) | 4 |
| Thief 5926 | Thief#Varrock (1) | 12 | 850 | **43** (cache 432; wiki 40) | 9/8 | 191 | **191** (wiki 181) | 4 |
| Goblin 3264-3267 | Goblin#1-4 | 11 | 1,750 | 160 | 8/8 | 81 | 181 | 4 |
| Man 12345-12347 | ~Man#Blue (level-4 line; no infobox lists these ids) | 4 | 150 | 12 | 3/3 | 130 | 130 | 4 |
| Pirate 182 | ~Pirate#Level 26 (Brimhaven), id 3189's line | 26 | 950 | 76 | 19/19 | 304 | 304 | 4 |
| White Knight 21982, 23800, 23802-23806 | White Knight#Initiate/Proselyte/Acolyte/Partisan | 35 | 1,250 | 175 | 25/25 | 381 | 381 | 7 |
| Barbarian 3246/3248/3249/3253/3260 | Barbarian#Alberich ... | 23 | 2,900 | 425 | 17/17 (was 22/22) | 180 | 280 | 5 |
| Barbarian 3247/3250-3252/3255-3258/3261/3262 | Barbarian#Fafner ... | 14 | 2,000 | 250 | 10/10 | 102 | 202 | 5 |
| Barbarian 3263 | Barbarian#Sieglinde | 12 | 1,900 | 225 | 9/9 | 91 | 191 | 5 | (5909, "#Blue Moon Inn (historical)", was removed by the verify-fix: the wiki says that NPC was removed from the game) |
| Hobgoblin 2685-2687 / 2688 | Hobgoblin#Level 15 / 18 | 15 / 18 | 2,000 / 2,250 | 240 / 280 | 12/10, 14/12 | 123 / 145 | 202 / 223 | 4 |
| Dwarf 3219/3221, 3220 | Dwarf#Mining Guild (1)(3), (2) | 39, 44 | 1,400, 1,600 | 140, 160 | 28/28, 32/32 | **424 / 486** (wiki 202) | 424 / 486 | 5 |
| Skeleton 6091/6093 | Skeleton (Melzar's Maze) | 12 | 450 | 36 | 9/9 | 191 | 191 | 4 |
| Rabbit 26662 / Suit of armour 453 | Rabbit (Burthorpe) / Suit of armour (Taverley Dungeon) | 1 / 7 | 250 / 250 | 20 / 20 | 1/1, 5/5 | 10 / 150 | 110 / 150 | 4 |

Bold = where the cache and the wiki disagree; the cache value is retail for this revision and is what ships (brief
rule: record both). Combat XP (LP/20, existing `Native950CombatExperience`) now equals the wiki `experience` field
for these rows (goblin 27.5, Man 5, Barbarian 145...).

**`Native950NpcCombatProfile.maxHitLifePoints()`** (wiki LP, -1 when unknown) is new. Native rows publish their
wiki figure; rows whose max already came from a cache store (declared rows, npcanim rows, cache-store rows,
combat2 corrected rows) publish store/10; legacy rows on the old-HP roll publish -1. `combatmath` reads it after the
merge; the roll site in `Native950MeleeCombat` is untouched.

**Engine max hit (local approximation, stated):** until combatmath's LP-resolution roll lands, a native row's
engine max is `max(1, maxHitLp/10)` - the same floor every cache-store row already uses (Guard 72 LP -> 7), lifted
to one engine unit so a creature the wiki says can hit is not disarmed. A Lumbridge Man therefore lands 0 or 10 LP
(wiki 0-8) instead of 0 or 100; a Chicken 0 or 10 (wiki 0-15); an Imp 0 or 10 (wiki 0-16).

Ranged-typed biters (Giant spider 20499, Spider 61) keep a one-tile reach and deal ranged-typed damage from their
ranged store, the contract `Native950CombatRowCorrections` already uses; nothing on this revision publishes a
per-creature reach.

### 3. Slayer

- `resources/native950/slayer-monsters-950.tsv` regenerated by `tools/build_slayer_tables.py` **without the
  `profile == true` filter** (the fourth pass kept only its melee-only catalogue's admissions). The identity filter
  stays, extended to table-placed ids. The sweep behind it was re-run against today's catalogue
  (`tools/npccombat/SlayerSweepProbe.java` -> `reports/slayer-audit-evidence/slayer-categories-r6.tsv`), and the
  round-6 infobox re-reads (`reports/slayer-audit-evidence/wiki-monster-infoboxes-r6.tsv`) fill Slayer XP for ids the
  fourth-pass file lacked (Goblin (Lumbridge) 19, Swamp frog 19.8, Calf 19.4...). 905 -> 2,931 monster rows;
  assignable families with no creature id: 61 -> 12.
- `Native950Slayer.populatedCategories` now reads `Native950PlacedCreatureIndex.populatedCategories` - a static
  index of what the shipped tables place (overlay rows + the legacy rows `spawnRegion` would admit) and the catalogue
  admits - instead of `World.getNPCs()` (the regions loaded since boot). 94 of 156 assignable families have a placed,
  admitted member; the rest (dragons, strykewyrms, bosses, Daemonheim...) need encounter scripts or are unplaced.
- **Abyssal demons settled from the cache:** enum 1563 names both 42 "Abyssal Demons" and 180 "Abyssal demons"; NPC
  param 50 is 42 on every abyssal demon (1615, 21502, 22496, 29342) and 180 only on the Abyss variants (beast
  28781/29351, savage 28782/29352, lord 28783/29353); a scan of every enum 0-39999 finds no relation between the two
  ids; every master's Module row is 180; the wiki says the Abyss variants may be fought "instead" on an abyssal demons
  task. So 180 is the assignment and 42 the family: `resources/native950/npccombat-slayer-credit-950.tsv` makes a
  family-42 kill credit a 180 task (`Native950SlayerAssets.credits`/`creditingCategories`), for kill credit and for
  the pool.
- **Jacquelyn 27734 enabled** (`slayer-masters-950.tsv`, from the generator's MASTERS row). The Lumbridge wiki table
  places her at 3221,3221; her `Module:Slayer assignments/Jacquelyn` rows were already present (12 families); 1 point
  per task (RS3 wiki Jacquelyn, with Smoking Kills).
- **Development Turael suppressed**: `resources/native950/npccombat-spawn-suppressions-950.tsv` + `Native950SpawnSuppressions`
  stand down the legacy `spawns.json` row 8461 at 3219,3258 (retail Turael is only in Burthorpe, which the Burthorpe
  wiki table places at 2890,3548). The loader requires `spawns.json` to hold exactly that row and no other 8461 row in
  region 12850; the identity is pinned in `npccombat-950.properties`. Hooked by one line at the top of
  `Native950CityPopulations.suppresses`, which `spawnRegion` asks for every legacy row (it counts the stand-down under
  that method's "wikiOverlay" verdict).
- `;;nxt slayertask <categoryId> [amount]` (development connections only): a task of that family from the first
  enabled master who assigns it (Jacquelyn first), for the live Slayer-credit check.

### 4. Startup report

`Native950PlacedCreatureIndex.logStartupReport()` runs once, from `Native950World.ensureBootstrap` when data spawns
are on (the moment the content tables load, first admission), verifies the native rows and the stand-down, prints the
per-town table and every refusal with its reason, and warms the Slayer pool. Measured cost: about 2.2 s loading the
overlay tables (which the first region drain loads anyway) plus about 2 s of catalogue work, once per JVM. A failure
is logged and never refuses admission.

## What the client must send or draw for this to be true

- Attack on a creature: the client sends the NPC option packet for the Attack slot (option 2 for these creatures;
  opcode 92) with the NPC's index from the NPC_INFO it was shown. The fix is server-side: the catalogue now admits
  the creature, so the combat owner starts the encounter instead of replying "Combat is not available...". The
  client then draws the ordinary hitsplats (PLAYER_INFO / NPC_INFO hit blocks, unchanged encoders).
- Jacquelyn "Get task": option 3 (opcode 27). The server opens the native Slayer dialogue (chatbox interfaces already
  used by every other master).
- Turael: the client simply receives no NPC at 3219,3258.
- New creatures swing **silently** (no attack animation): none of them carries NPC param 2816, so the verified
  struct chain gives them nothing, and nothing is guessed. Guard 9234 animates through its round-5 drawn-weapon row.

## Tests

### Regressions that fail on 029136b and pass on this branch

`game/com/rs/game/player/client/Native950StarterCombatAcceptance.java` (new). A real `Native950Session` decodes
ISAAC-encrypted NPC clicks into `Native950Interactions` (the session's single `Native950NpcView` attached as
production wires it), world ticks run in production order, PLAYER_INFO / NPC_INFO / MESSAGE_GAME frames are decoded;
rolls pinned to their maximum. The source uses only baseline APIs (the accessor and the report by reflection), so it
compiled against the 029136b classes and was run phase by phase there
(`reports/r6-npccombat-baseline-regressions.txt`):

| Phase | 029136b | Branch |
|---|---|---|
| goblin: encrypted Attack on east-field goblin 11234 at its Lumbridge-table tile 3244,3246 | FAIL "refused on the wire: Combat is not available for that creature yet.." | PASS, goblin's max hit decoded from PLAYER_INFO = 40 LP |
| man: unarmed player vs Man 7873, 7 pinned-max landings | FAIL "got engine 10 = 100 LP on the wire" | PASS, hardest 10 LP |
| creatures: giant rat 20500, swamp frog 27733, giant spider 20499 | FAIL "Combat is not available..." | PASS, 40 LP each; spider's hit is RANGE_DAMAGE |
| jacquelyn: encrypted Get task on 27734 at 3221,3221 | FAIL master=0, messages "This diagnostic NPC's interaction has not been ported yet." | PASS "Your Slayer task is to kill 30 Cows." |
| slayer: ranged-typed giant spider on a Spiders task; magic-typed Lesser demon 16207 on a Lesser demons task | FAIL "did not start a fight" | PASS, both credited once with Slayer XP |
| maxhit: `maxHitLifePoints()` for 11 creatures | FAIL "maxHitLifePoints() is missing" | PASS (11234=40, 7873=8, 41=15, 47=4, 7880=8, 20499=40, 16207=200, 9234=72, 9213=28, 61=4, 708=16) |
| turael: overlays then `spawnRegion` for 12850 and 11575 | FAIL "The development Turael still stands at 3219,3258" | PASS, none at 3219,3258; Burthorpe's at 2890,3548 |
| report: startup report | FAIL "Native950PlacedCreatureIndex ... is missing" | PASS "Lumbridge 243/3 ... total 697/12" (697/13 after the verify-fix; the phase only asserts Lumbridge) |

Branch run: `PASS npccombat: 12810 checks, 8 encrypted client inputs, 4198 decoded encrypted frames, 98 world ticks.`

Unit tests (new) `tests/modern947/Native950NpcCombatNativeRowsTest.java`: table contract, native-row resolution
(including refusal when the cache store drifts), inherited animations kept for a safe identity, ranged-typed store
and level, -1 default, the 180<-42 credit, the regenerated table, the Turael stand-down and the dev task route.
9 tests OK.

### Existing expectations deliberately changed (named)

- `Native950CombatDataAcceptance` "Legacy melee row 7873 must keep its authored engine max hit": the control moved to
  Cave goblin 1824 (same situation, not authored this round); a new check asserts Man 7873 resolves to exact max 1
  with `maxHitLifePoints() == 8`, LP 10 engine, Attack/Defence 2/2.
- `Native950SlayerAcceptance` "Expected the 13 usable retail Slayer masters" -> 14 (Jacquelyn), identity via
  `Native950PlacedIdentities.admitted`; the Birds assignment and Turael's replacement pin the weighted draw onto
  Birds after proving Birds is in the static pool (new `Native950Slayer.rollSource` seam).
- `Native950NpcDrawnWeaponsAcceptance` "Varrock guard 9234 now resolves; the report's 'data only' note must be
  corrected" -> asserts 9234 now fights and swings 37378.
- `Native950CityPopulationAcceptance` hybrid takeover: the suppressed development row must be ABSENT (it was counted
  as a "kept" creature).
- `Native950WorldAcceptance` expectation: the Turael row counts under "wikiOverlay".
- `Native950NpcSkillsAcceptance` "Missing verified master/impling population": the novice master in that legacy
  population was the development Turael; it now asserts he is absent there and that the Burthorpe wiki table places
  Turael at 2890,3548 (the legacy Burthorpe row sits on a blocked tile, as at 029136b).
- `Native950SlayerTest` Jacquelyn `assertNull` -> enabled with 1 point per task; `Native950SkillNpcPopulationTest`
  13 -> 14 enabled masters.

### Runs on the final branch

Acceptances (all `t5_run r6-npccombat`), logs in `temp/top50/out/r6-npccombat-final-logs/`: StarterCombat,
CombatData, CombatRows, Melee, MeleeFourthPass, Slayer, NpcAttackAnimations, NpcDrawnWeapons, CityPopulation,
WorldNpcTables, World, NpcSkills, CombatStyles, FamiliarCombat, OffensiveAbilities, Abilities, Adrenaline, Ranged,
Clues, GoblinDiplomacy, VampyreSlayer, RestlessGhost, WarriorsGuild, AutoRetaliate, LifeSigns,
NpcAnimationPreview, DeathPath, DeathLedger, Prayer, CursePrayer, EclipsedSoul, Dungeoneering, Projectiles,
DiagnosticSpawns, ModernArea, Transcripts, ThievingFourthPass, CooksAssistant: **PASS**.
MagicFourthPass ("A tampered autocast spell id was accepted") and WitchsPotion ("expected owned options"): FAIL,
**identical failure on the 029136b classes** (`temp/top50/out/r6-npccombat-baseline-logs/`), unrelated.

JUnit: all of `tests/modern947` compiled together and run (2,318 tests): 2 failures, both harness artefacts
unrelated to this stream - `Native950ClassScanTest` sees each combat-script class twice because the t5 classpath holds
both the worktree output and `Valthyron952/build/classes` (it fails identically against the 029136b classes), and
`Native950ProtocolTest` is a helper with no `@Test` method. Three test files (`ClientSessionBoundaryTest`, `Native950DiagnosticNpcTest`, `Native950NpcMenuTest`) do not
compile in the scratch repo at 029136b either (they need `ClientSessionSelfTest`/`FlatStoreTest`, absent from the
worktree subset) and were excluded.

`Native950CachePreflight` PASS on the branch. Full `t5_compile r6-npccombat`: ok. `t5_check_eol`: 0 rewritten.

## Files

New: `Native950PlacedIdentities`, `Native950NativeCombatRows`, `Native950PlacedCreatureIndex`,
`Native950SpawnSuppressions`, `Native950StarterCombatAcceptance` (all `game/com/rs/game/player/client/`);
`resources/native950/npccombat-rows-950.tsv`, `npccombat-950.properties`, `npccombat-slayer-credit-950.tsv`,
`npccombat-spawn-suppressions-950.tsv`; `tests/modern947/Native950NpcCombatNativeRowsTest.java`;
`tools/npccombat/*`; `reports/slayer-audit-evidence/slayer-categories-r6.tsv`, `wiki-monster-infoboxes-r6.tsv`;
the reports.
Changed: `Native950NpcCombatCatalog` (owned), `Native950NpcCombatProfile`, `Native950Slayer`,
`Native950SlayerAssets`, `slayer-monsters-950.tsv`, `slayer-masters-950.tsv`, `tools/build_slayer_tables.py`, and the
acceptances/tests named above.
Shared files, one local edit each: `Native950World.java` (`ensureBootstrap`, one line: the startup report),
`Native950CityPopulations.java` (`suppresses`, one line: the Turael stand-down), `Native950CachePreflight.java` (two
verify lines), `Native950DevelopmentCommands.java` (one dispatch line: `;;nxt slayertask`).
Persistence: none (no save changes, no feature tag).

## DEFERRED (with reasons)

- **The NPC hit roll in LP** - `combatmath` owns it; it reads `maxHitLifePoints()` after the merge. Until then the
  engine max is `max(1, LP/10)` as above.
- **Attack animations for the new rows** - no priority creature carries param 2816. White Knights do (struct 14930)
  but a row needs the wiki to name the weapon and the npcanim chain's table (round-4 `npcanim-attacks-950.tsv`); not
  added here.
- **Drops for creatures admitted through the table identity** (20500, 20499, 27733, 14999, 9234, 9213, 2310...) -
  `Native950NpcDrops`/`Native950SummoningCharms` refuse unsafe identities because `drops.json` is keyed by 910 ids.
  Stream `drops` (wiki `dropsline`).
- **Dark wizard 8874** - the 950 definition is Necromancy-typed (class 17, params 8879/8881); the wiki publishes no
  Necromancy max hit for it and the engine has no Necromancy damage type for creatures. Left on its legacy row.
- **Quest NPCs** (Wormbrain, Anja, Lucien, Jonny the beard, Monk of Zamorak), **Mugger 23131** (cache level 1 with
  no combat params vs wiki level 15), **Rooster 2312** and **Ram 30877** (no monster infobox) - listed above.
- **Slayer** - kill-count multipliers for abyssal beasts (x2) and lords (x5) (those creatures are unplaced and
  unadmitted); `questGated` rows and master quest requirements are still not enforced (pre-existing, #29); 62
  assignable families have no placed, admitted member (dragons need encounter scripts); monster rows whose wiki page
  publishes no Slayer XP still pay 0 (1,466 rows, "none" in the generator).
- **Jacquelyn's Trade (Slayer Equipment) and the other options of table-admitted NPCs** - `Native950Interactions`'
  diagnostic-NPC gate (`:1571`) still refuses non-Attack, non-claimed options of unsafe ids; owned by `dialogue`.
- **The 32424-32436 Woman/Warrior/Archer/Monk/Wizard** named in the survey plan: not attackable in the 950 cache
  (no Attack option), so nothing to author.

## LIVE TEST STEPS

Start the rebuilt server, log in with a low-level character, keep `logs/server.out.log` open. Each step is
independent of the others.

1. **Startup report.** After the first login, search the server log for `npccombat attackable placements`.
   Fixed: `Lumbridge 243/3, Draynor 36/0, Varrock 125/3, ... total 697/13` followed by `npccombat refused in ...`
   lines (numbers for the live `Start-950Server.ps1` overlay flags; verify-fix: 13, not 12). Broken: no such line.
2. **East-field goblin.** `;;tele 3246 3244`, then right-click a level-2 Goblin (e.g. at 3244,3246) and Attack.
   Fixed: you walk up and trade hits; goblin hitsplats never exceed 40. Broken: the chat line "Combat is not
   available for that creature yet.." and nothing happens.
3. **Giant spider / giant rat / swamp frog.** Attack the level-4 Giant spider at 3244,3240 or 3246,3236 (same field).
   Fixed: it fights back (its hits count as ranged). Broken: "Combat is not available for that creature yet..".
4. **Lumbridge Man.** Unequip your weapon, `;;tele 3219 3245`, attack the Man (level 2, id 7873 at 3219,3247) and
   let him hit you 10+ times. Fixed: no Man hitsplat is above 10 (0 or 10 on this branch alone; 0-8 once combatmath's
   LP roll reads `maxHitLifePoints()` after the merge). Broken: some hitsplats read 100.
5. **Development Turael gone.** `;;nxt slayer` (puts you at 3218,3258). Fixed: no Turael beside you at 3219,3258.
   Broken: Turael stands there.
6. **Jacquelyn gives a task.** `;;nxt slayer jacquelyn` (3221,3221), right-click Jacquelyn -> Get task. Fixed: the
   chatbox says "Your Slayer task is to kill N ..." (Birds, Cows, Frogs, Goblins, Rats, Spiders...). Broken:
   "This diagnostic NPC's interaction has not been ported yet."
7. **Ranged-typed family credited.** `;;nxt slayertask 4 2` (Spiders, 2 kills, from Jacquelyn), then kill the Giant
   spider from step 3. Fixed: a Slayer XP drop and the chat line "Your Slayer task is to kill 1 Spiders.". Broken:
   the dev command answers "Use ;;nxt for the available commands." and the spider cannot be attacked.
8. (Optional, level 70 creature) **Magic-typed family.** `;;nxt slayertask 28 2` (Lesser demons), `;;tele 3113 3155 1`
   (Wizards' Tower), kill the Lesser demon. Fixed: Slayer XP and "Your Slayer task is to kill 1 Lesser demons.".
   Broken: "Combat is not available for that creature yet..".
9. **Varrock guard 9234.** `;;tele 3203 3485`, attack a female Guard. Fixed: she fights and swings her sword.
   Broken: "Combat is not available for that creature yet..".

## Verification (adversarial)

Verifier pass, 22 September 2026. I re-ran the claims against the code, the read-only 950 cache, RS3 wiki pages
fetched fresh for this pass (33 pages via `api.php?action=parse`, compared field by field with
`tools/npccombat/wiki_infobox.py`), and a scratch worktree checked out at 029136b
(`wt/r6v-npccombat-base`, removed afterwards). Probe sources: `temp/top50/out/r6v-npccombat-probe-src/`.
Logs: `temp/top50/out/r6v-npccombat-logs/`.

### Spot checks

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | goblin phase fails on 029136b | CONFIRMED | Re-run on my scratch 029136b build: "Attacking goblin 11234 was refused on the wire: Combat is not available..." |
| 2 | man phase fails on 029136b | CONFIRMED | Same build: "got engine 10 = 100 LP on the wire" |
| 3 | jacquelyn phase fails on 029136b | CONFIRMED | "master=0 ... This diagnostic NPC's interaction has not been ported yet." |
| 4 | turael phase fails on 029136b | CONFIRMED | "The development Turael still stands at 3219,3258" |
| 5 | slayer phase fails on 029136b | CONFIRMED | "Attacking 20499 for its Slayer task did not start a fight" |
| 6 | StarterCombat PASS, 12810 checks / 8 inputs / 4198 frames | CONFIRMED | Re-run on the branch, before and after the verify-fix; the clicks are ISAAC-encrypted opcode-92/27 frames decoded by a real `Native950Session` |
| 7 | Baseline 243/114 ... total 697/251 | CONFIRMED | `TownRefusalProbe` compiled against my 029136b build: output identical to `r6-npccombat-town-refusals-029136b.txt` |
| 8 | Branch total 697/12 with the live flags | CONFIRMED | My probe with the `Start-950Server.ps1` flags printed exactly the report's line (697/13 after the verify-fix) |
| 9 | The startup report runs in production | CONFIRMED | Hooked inside the `report == null` branch of `ensureBootstrap`; the live log shows "Bootstrap ran during first admission"; `npcSpawns=true` in the start script |
| 10 | Report costs about 2 s once | CONFIRMED | 1,674-2,282 ms measured |
| 11 | Goblin (Lumbridge) 11232-11240 and 12353-12357 rows | CONFIRMED | Fresh wiki: level 2, 550 LP, max_melee 40, 2/2, acc 20, armour 120, speed 4 |
| 12 | Goblin#Level 2 rows 8638, odd 11233-11241, 12354/12356 | CONFIRMED | Fresh wiki, all fields equal |
| 13 | Goblin#Level 5 rows 13247-13250 | CONFIRMED | 1,300 LP, max 80, 4/4, 40/140 |
| 14 | Giant rat 20500/20501, cache acc 40 vs wiki 50 recorded | CONFIRMED | Only difference is acc (cache param 29 = 40), stated in the report |
| 15 | Giant spider 20499 ranged-typed 40 LP | CONFIRMED | Wiki equal; probe: damage type 1, store 643 = 400 |
| 16 | Swamp frog 27733 | CONFIRMED | Wiki equal |
| 17 | Spider 61 (ranged, max 4) | CONFIRMED | Wiki equal; probe: engine max 1, 4 LP |
| 18 | Imp 708 max 16 | CONFIRMED | Wiki equal |
| 19 | Cow 14999/14998 | CONFIRMED | Wiki Cow#Standard (3)/(2) equal |
| 20 | Guard 9234 = Guard (Varrock)#Female | CONFIRMED | Wiki equal (25, 900 LP, 72, 18/18, 292/292) |
| 21 | Lumbridge guardsman 9213 | CONFIRMED | Wiki (Lumbridge Market) equal |
| 22 | Man 7873-7879: 100 LP, max 8, 2/2 | CONFIRMED | Wiki Man#Lumbridge (1-7) equal; the live log's Man is 7873 |
| 23 | Woman 7880-7884 | CONFIRMED | Wiki equal |
| 24 | Chicken max 15, Rat 4, Zombie rat 8 | CONFIRMED | Wiki equal |
| 25 | Thief 2674/5926 cache-vs-wiki differences recorded | CONFIRMED | Only acc/armour/max differ, as the report's bold cells say |
| 26 | Dwarf 3219-3221 accuracy cache 424/486 vs wiki 202 | CONFIRMED | As stated |
| 27 | White Knight, Barbarian (current versions), Hobgoblin, Skeleton, Rabbit, Suit of armour, Calf, Duckling, Drake, Squiggles, Spellwisp, Shady stranger, Lesser demon rows | CONFIRMED | All fields equal to the fresh infoboxes (the Lesser demon's blank attack/ranged fields are placeholders) |
| 28 | Barbarian 5909 row "Barbarian#Blue Moon Inn (historical)"; TSV note "the Varrock table carries it" | **REFUTED** | The wiki says this barbarian was "removed in an unknown update"; the R6-BRIEF user decision says historical content is not offered as live. No overlay table places 5909 (`Native950PlacedIdentities.table(5909)` is null); only the legacy `spawns.json` row at 3224,3402 does. Fixed (below) |
| 29 | Man 12345-12347 / Pirate 182 matched by level and cache | CONFIRMED (approximation, stated) | No infobox lists these ids; the borrowed lines (Man#Blue, Pirate#Level 26 (Brimhaven)) match the cache level and store; LP cannot be checked against the cache |
| 30 | Every native row re-checked against the cache at preflight | CONFIRMED | `verifyCacheBindings` code (pin, name, level, 14/26/2865/accuracy, store/10); `Native950CachePreflight` PASS |
| 31 | `maxHitLifePoints()` -1 for rows with no source | CONFIRMED | Cave goblin 1824 and Dark wizard 8874 give -1 |
| 32 | Engine max = max(1, LP/10) | CONFIRMED | Man and Imp resolve to engine 1, goblin 4, guard 7 |
| 33 | Roll site untouched | CONFIRMED | `Native950MeleeCombat.java` is not in the diff |
| 34 | A table-admitted unsafe id never uses 910 JSON rows | CONFIRMED | Inherited rows are null unless `legacySafe`; probe: 0 unsafe placed ids admitted without a native row |
| 35 | 32424-32436 have no Attack option | CONFIRMED | Cache menus: Talk to/Pickpocket or empty |
| 36 | Abyssal demons carry 42, the Abyss variants 180, masters assign 180 | CONFIRMED | Param 50 on 1615/21502/22496/29342 = 42, on 28781/28782/28783/29351 = 180; every master's "Abyssal demons" row is 180 |
| 37 | Jacquelyn 27734 enabled, 1 point per task | CONFIRMED | Wiki points table (1 with or without Smoking Kills); id 27734 in her infobox |
| 38 | Dev Turael suppressed, Burthorpe Turael kept | CONFIRMED | Acceptance phase and probe (8461 placed only by the Burthorpe table) |
| 39 | slayer-monsters 905 -> 2,931 rows; families with no creature 61 -> 12 | CONFIRMED | 2,931 and 61 -> 12 exact (the 029136b file has 900 data rows; 905 includes header lines) |
| 40 | Slayer tables regenerated by the script | CONFIRMED | Re-ran `tools/build_slayer_tables.py` in a scratch copy: all five tables byte-identical |
| 41 | Mugger 23131 is level 1 with no combat params | CONFIRMED | Probe: level 1, param 26 absent |
| 42 | Ram 30877 has no monster infobox | CONFIRMED | Bucket maps it to "Ram (Blooming Burrow)", an unreleased `{{Infobox NPC}}`; the "Ram" monster page lists no ids |
| 43 | Rooster 2312 has no Infobox Monster | CONFIRMED | Fresh fetch: `{{Infobox NPC}}`, options Examine |
| 44 | Dark wizard 8874 is Necromancy-typed and the only legacy-unit creature left | CONFIRMED | Param 26 = 17; probe: the only old-HP-roll placement left in the seven towns (x2, Varrock) |
| 45 | Shared files: one local line each | CONFIRMED | Diffs of World, CityPopulations, DevelopmentCommands, CachePreflight |
| 46 | Guard 9234 swings 37378 | CONFIRMED | NpcDrawnWeapons PASS asserts `attackAnimation() == 37378` |
| 47 | MagicFourthPass fails the same way on 029136b | CONFIRMED | Both builds: "A tampered autocast spell id was accepted" |
| 48 | Changed expectations are not loosened | CONFIRMED | Each replaced check is equal or stronger (CombatData adds a native-Man check; Slayer proves Birds is in the static pool before pinning the draw) |
| 49 | Live step 4 "every Man hitsplat is 0 or 10" | **REFUTED** (wording) | True on this branch alone; the user tests the merged build, where combatmath's LP roll gives 0-8. Rewritten |
| 50 | EOL clean | CONFIRMED | `--- 0 rewritten file(s) found` |

Checked 50, refuted 2.

### Symptom check

- **D5, "Combat is not available" on the east-field goblins, giant rats, spider and frogs**: LIKELY GONE. The client
  sends the NPC Attack option (opcode 92) with the index it was shown; the acceptance drives exactly that through a
  real session, and the catalogue now admits the creature. Hitsplats use the unchanged PLAYER_INFO/NPC_INFO
  encoders. The new creatures swing without an animation and drop nothing (stated, deferred).
- **D3 data half, Man hits 100**: LIKELY GONE. Live Man 7873 (the id in the live log) and every other Man, Woman,
  Chicken and Rat in the seven towns now uses an exact roll; the hardest hit is 10 LP here and 8 after combatmath.
  Dark wizard 8874 (2 placements in Varrock) still rolls in 100-LP steps.
- **Jacquelyn gives a task**: LIKELY GONE (an encrypted Get task, opcode 27, assigns her task). Her Trade and Rewards
  options stay refused (deferred to dialogue).
- **Turael at 3219,3258**: GONE. The server never spawns him there, so no NPC_INFO entry reaches the client.
- **Ranged/magic Slayer credit**: LIKELY GONE (spider and Lesser demon kills credited in the acceptance).

### Fixes made

- Removed native row 5909 (Barbarian#Blue Moon Inn (historical)) and its pin. Regression:
  `Native950NpcCombatNativeRowsTest` now asserts there is no row for 5909; it FAILED with the implemented table and
  passes after the fix. 5909 is refused again, as at 029136b ("missing authored combat row"). Live counts: Varrock
  125/3, total 697/13; 104 native rows.
- Report: counts, the remaining-refusal table and LIVE TEST STEPS 1 and 4 corrected.

### Unresolved

- High: none.
- Low: the removed Blue Moon Inn barbarian is still placed by the legacy `spawns.json` row (world population, not
  this stream); Man 12345-12347 and Pirate 182 borrow another version's wiki line (stated); the engine max is
  max(1, LP/10) until combatmath lands (Man 10 vs 8, Chicken 10 vs 15, Imp 10 vs 16); the 9234 note in
  `npcanim2-drawn-950.tsv` (another stream's table) still says the catalogue refuses 9234; the startup report adds
  about 2 s to the first admission on the world thread; `;;nxt slayertask` ignores the Slayer level (development only).

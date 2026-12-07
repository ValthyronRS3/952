# TOP50 stream `combatdata` - 20 September 2026

Goals **#11 Combat data for modern monsters (the max-hit unit defect)** and **#10 Ranged and magic
NPC attackers**. Branch `top50/combatdata`, baseline e92f813. Paths are worktree-relative. The audit
that preceded this work is `reports/top50-combatdata-audit-2026-09-20.md`; this report supersedes its
plan where the two differ (the declared-row class is `Native950CombatDataRows`, not the draft's
`Native950ModernCombatData`, and the ranged/magic rows take the cache max hit, see Part B.3).

## Summary

| item | result |
|---|---|
| #11 defect reproduced on the wire | yes: at e92f813 the Feral dinosaur's pinned-maximum hit requested **12,200 LP** (1,220 engine HP) and one-shot a 99-Constitution player (9,900 LP shown, capped at the player's whole life); wiki max hit 1,224 |
| #11 fix | one normalisation point in `Native950NpcCombatCatalog.resolve`, unit declared on the profile (`exactMaxHit`), 28 rows declared in `resources/native950/combatdata-rows-950.tsv`; after: **1,220 LP** on the wire |
| legacy rows / warlock | unchanged (goblin 12353: 100 LP before and after; warlock `questDamage` adapter untouched; 1,561 authored-unit rows keep the classic roll) |
| #10 ranged/magic units | audit of all 372 admitted rows against the wiki: cache params 643/965 equal the wiki max hit for 299 of 309 published values (97 %), the authored figures for 40 (13 %); the catalogue now takes the style param for undeclared RANGE/MAGE rows where it is usable (337 rows), e.g. Wizard 400 -> 100 LP (wiki 104), Tower Archer 1,600 -> 40 LP (wiki 40) |
| #10 aggression | native players verified as targets; wiki level rule fixed (docile above 2x, was at 2x); residence tolerance (1000 ticks per map region) added; proven on the live loop with a real session and an encrypted walk |
| #10 missing rows | 20 placed ranged/magic NPCs without a `combatDefs.json` row now have wiki-cited rows (Gnome, Gnome troop, TokHaar-Mej, Dagannoth x4, Barbarian, Skeleton, Scabaras x3, grotworms x2, Cadarn x4); Sunfreet deliberately not (boss encounter) |
| projectiles | still out of reach: no verified `MAP_PROJANIM` opcode/layout anywhere in the read-only sources; hits land without a projectile (documented in Part B.2) |
| persistence | none; no feature tag taken |

## Part A - #11 max-hit units

### A.1 Reproduction (before)

`tools/combatdata/MaxHitWireProbe.java` compiles against both the e92f813 build and this branch. It
places the creature on a clear Lumbridge footprint, pins the loop's rolls to their maximum, lets a
Constitution-99 (990 engine HP), Defence-1, unarmoured native player take one hit, encodes that tick's
PLAYER_INFO through the production encoder and scans the encrypted frame for the transcribed hit
block `[hits+128][smart type][smart damage][smart delay][-1 bars]`. Baseline
(`out/combatdata-baseline`, compiled from `git archive e92f813`):

| NPC | `profile.maxHit` as the loop read it | classic roll requested | landed / shown | wiki max hit |
|---|---|---|---|---|
| 26559 Feral Dinosaur | 1224 (engine units!) | 1,220 engine = **12,200 LP** | capped at 990 engine = 9,900 LP, player dead | 1,224 |
| 26560/26561 Brutish, Venomous | 1296 | 12,900 LP | 9,900 LP, dead | 1,296 |
| 26562 Ripper | 1368 | 13,600 LP | 9,900 LP, dead | 1,368 |
| 26565 Devil's snare | 1152 | 11,500 LP | 9,900 LP, dead | 1,152 |
| 26563 Lampenflora (magic) | 1296 | 12,900 LP | 9,900 LP, dead | 1,296 |
| 26566 Luminous snaggler | 2300 | 23,000 LP | 9,900 LP, dead | 2,300 (cache 1,296) |
| 26567 Liverworts (ranged) | 1368 | 13,600 LP | 9,900 LP, dead | 1,368 |
| 13 Wizard (magic, legacy row) | 40 | 400 LP | **400 LP** | 104 |
| 688 Tower Archer (ranged, legacy row) | 160 | 1,600 LP | **1,600 LP** | 40 |
| 12353 Goblin (melee, legacy row) | 16 | 100 LP | 100 LP | 160 (classic-roll approximation, unchanged by this stream) |

The chain was `Native950MeleeCombat` line 445: `scaleDamageForValthyron(rolls.damage(maxHit/10))`
(old-HP roll, x10) applied to a row authored in displayed life points, then `Native950Hits` x10
again for the hit mark. The static risk in the audit row is a live defect: a full-health level-99
player dies to one Feral dinosaur hit.

### A.2 Fix

* **`Native950NpcCombatProfile.exactMaxHit`** (new field, one new constructor overload; every
  existing constructor passes `false`). True: `maxHit` is an exact engine-HP maximum rolled
  `0..maxHit` directly (shown x10). False: legacy authored old-HP figure, classic roll unchanged.
* **`Native950NpcCombatCatalog.resolve`** is the single normalisation point. Three sources, decided
  by source never by magnitude:
  1. a row declared in `Native950CombatDataRows` (28 rows, `resources/native950/combatdata-rows-950.tsv`)
     was authored in life points; its engine max hit is the cache's own max-hit param
     (**641 melee, 643 ranged, 965 magic, each the wiki max hit x10**, established by
     `tools/combatdata/NpcParamDumpProbe.java` over 36 definitions) divided by 100; the authored
     figure, the row's style and the live param must still agree or the row is refused
     ("declared life-point row disagrees with the authored row or cache");
  2. an undeclared RANGE/MAGE row takes its style param / 100 when the definition carries a usable
     one - at least 100, i.e. one engine HP (Part B.3);
  3. everything else keeps `combat.getMaxHit()` in engine units with the classic roll: all legacy
     melee rows, the Warriors' Guild cyclops wrapper and the Restless Ghost warlock adapter.
* **`Native950MeleeCombat`**: `damage = questDamage ?: exactMaxHit ? rolls.damage(maxHit) : classic`.
  Integer division floors, so the engine never exceeds the retail figure: 1,224 lands as 1,220.
* Cache/wiki disagreements recorded in the TSV header (the pass rule: the cache value is retail):
  Luminous snaggler wiki 2,300 vs cache 1,296 (engine uses 1,296); Gnome troop 479 has ranged
  param 643 = 20 (2 LP, below the engine unit) while its twin 480 has 1,280 -> 479 is `source=wiki`
  (128); TokHaar-Mej 3,825 LP is not a multiple of ten (3,820 engine).
* Pins: `resources/native950/combatdata-950.properties`, SHA-256 of each raw index-18 definition;
  `verifyCacheBindings()` re-hashes and re-reads params 14/26 and the source param at first use.

### A.3 Proof (after)

`game/com/rs/game/player/client/Native950CombatDataAcceptance.java`,
`t5_run combatdata com.rs.game.player.client.Native950CombatDataAcceptance` ->
**PASS combat data: 4693 checks, 1 encrypted input, 17 independently decoded frames.** The
decoder is transcribed from the client-derived layouts in `Native950PlayerMasks`/`Native950NpcMasks`
(player: `u8(hits+128)`, smarts type/damage/delay, `u8(-bars)`, bar smarts id/cycle/delay,
`u8(-percent)`, `u8(size+1)`; NPC: `u8(-hits)`, smarts, `u8(bars)`, bar smarts, `u8(percent+128)`,
`u8(size+1)`; a smart is one byte below 0x80 else a big-endian u16 with bit 15) and never calls
`Native950Hits` or the encoders. Decoded from the encrypted frames (log
`reports/top50-combatdata-logs/combatdata-acceptance.log`):

```
DECODED 26559 Feral Dinosaur:    hit 1220 LP on the wire (wiki 1224; old chain requested 12200); NPC bar 254/255 after a 10-LP hit = wiki (45000-10)x255/45000
DECODED 26560 Brutish dinosaur:  hit 1290 LP (wiki 1296; old 12900); NPC bar = wiki 70000 LP
DECODED 26561 Venomous dinosaur: hit 1290 LP (wiki 1296; old 12900); NPC bar = wiki 35000 LP
DECODED 26562 Ripper dinosaur:   hit 1360 LP (wiki 1368; old 13600); NPC bar = wiki 65000 LP
DECODED 26565 Devil's snare:     hit 1150 LP (wiki 1152; old 11500); NPC bar = wiki 42000 LP
DECODED 26563 Lampenflora:       hit 1290 LP (wiki 1296; old 12900); NPC bar = wiki 25000 LP
DECODED 26566 Luminous snaggler: hit 1290 LP (wiki 2300, cache 1296; old 23000); NPC bar = wiki 58000 LP
DECODED 26567 Liverworts:        hit 1360 LP (wiki 1368; old 13600); NPC bar = wiki 60000 LP
```

Each hit is asserted `<= wiki max hit` and `> wiki - 10`, the NPC's hit bar byte equals
`(wikiLP - shownDamage) x 255 / wikiLP` computed from the wiki life points alone, and the hit
look follows the row's style (melee/magic/ranged). The same probe on this branch (`t5_probe`)
gives 1,220 / 1,290 / 1,290 / 1,360 / 1,150 / 1,290 / 1,290 / 1,360 and Wizard 100, Tower Archer
40, Goblin 100 (unchanged). Controls in the acceptance: goblin 12353 `!exactMaxHit`, maxHit == its
authored 16; warlock `maxHit 2`, `npcDamage(1.0)==2`, `npcDamage(0)==0`; all 28 declared rows
resolve with the declared engine value, wiki level, wiki life points / 10 and cache speed.

Displayed hits are multiples of 10 LP (engine HP x10), so the exact 1,224 cannot be represented;
1,220 is the largest representable hit not above it.

## Part B - #10 ranged and magic attackers

### B.1 Aggression

Verified: native NPCs never run `NPC.checkAgressivity` (`processNPC` is refused for a native NPC);
the native loop's `acquireTarget` runs every world tick (`Native950World.worldTick` ->
`combat.beforeMovement()`) over `World.getPlayers()` and admits only `ClientProfile.NATIVE_950`
players through `available()`, so native players are eligible targets. Two rule defects fixed in
`Native950MeleeCombat`:

* **Combat level** ("Aggressiveness", "With level": docile toward "double that monster's combat
  level plus one"): the loop excluded at `>= 2x`; now `> 2x`. Level 14 Tower Archer: docile at 29,
  aggressive at 28 (cache script 1432 combat level, `Skills.clientCombatLevel`).
* **Tolerance** ("Over time", 5-10 minutes): a per-player residence `{firstTick, regionId}` is
  recorded every tick from arrival in a 64x64 map region; after 1000 ticks (ten minutes) the player
  is no longer newly acquired; leaving the region restarts the stay; a live encounter is never
  affected; `detach` forgets it. Session-only, bounded (2048 entries), never saved. The wiki does not
  publish the tolerance range; the map region stands in for it (stated in the acceptance LIMIT).
* The one-tile acquisition radius is the legacy `NPC.getPossibleTargets` `agroRatio = 1` and is
  unchanged.

Proof (`Native950CombatDataAcceptance`, Part B, real `Native950Session` on a temporary save store):
Tower Archer 688 (wiki: aggressive, ranged, level 14, max ranged 40) attacks an idle level-3 player
unprovoked, the hit is `RANGE_DAMAGE`, decodes as **40 LP** on the wire; an **encrypted ground-click
walk** (opcode 88, routed by `Native950Session.route`) moves the player to range 5 and the creature
keeps hitting through `npcRangedReach` (projectile collision) without following; relocating 20 tiles
past the leash releases both owners and the creature is home. Wizard 13 (wiki `aggressive = No`)
stays inert for 12 ticks beside an idle player. Level rule 29/28 as above. Tolerance: 1000 ticks in
the region, then adjacency is ignored for 10 ticks; one tick in another region and back ->
attacked within 4 ticks. JUnit `tests/modern947/Native950CombatDataTest.java` covers the same rules
with fakes (8 tests, including the 997-vs-1000-tick boundary; it also pins the old chain's
arithmetic - an undeclared 1224 still rolls 1,220 engine HP - so the unit flag cannot be dropped
silently). The fails-before evidence for #11 is the wire probe of A.1, run against the e92f813 build.

### B.2 Projectiles and graphics - out of reach, with evidence

Searched: `OpenNXT/src/main/kotlin` (only `ScriptVarType.SPOTANIM`; no projectile or map-animation
encoder), `protocol-analysis/*.md|json` (only the statements that `MAP_PROJANIM` is unverified and
`Native950PacketDispatcher.sendProjectile*` are STRICT), the verified `Native950Protocol.ServerPacket`
table (no projectile, spot-animation-at-tile or map-animation opcode among the 50 derived packets),
and `tools/`. No opcode candidate with a client-decoded field order exists, so no projectile is
emitted; ranged/magic hits land without one, exactly as the melee port lands hits without invented
sequences. The 119 `attackProjectile`/`attackGfx` ids in `combatDefs.json` stay unemitted and are
not cache-verified here.

### B.3 Per-creature audit of the admitted ranged/magic profiles

`tools/combatdata/bucket_fetch.py` pulled the RS3 wiki `infobox_monster` Bucket rows for all 372
admitted RANGE/MAGE ids plus 21 candidates (376 of 398 ids have an infobox row, cached under
`temp/top50/wiki/combatdata/bucket-rangedmagic.json`); `RangedMagicParamProbe.java` dumped the cache
params; `audit_compare.py` joined them ->
`reports/top50-combatdata-rangedmagic-audit-2026-09-20.tsv` (one line per row, wiki page cited).
Over the 352 rows with a wiki row (population, not a sample):

| field | agreement |
|---|---|
| combat level (cache definition) | 352 / 352 |
| attack speed (cache param 14) | 325 / 352 (11 disagreements listed in the TSV, e.g. Waterfiend 4 vs 6) |
| **max hit: cache style param / 10** | **299 / 309** published values (the 10 others are boss/version rows: Dagannoth Prime, Gregorovic, Wingman Skree, ...; cache kept) |
| **max hit: authored figure through the classic roll** | **40 / 309** within 50 LP; 192 over (up to 40x), 77 under |
| life points (authored) | 81 / 352 |
| style (wiki primary) | 296 / 352 (56 rows the wiki calls melee/other, e.g. Gnome woman, Ogre shaman, Waterfiend; unchanged, listed) |
| aggressive flag | 272 / 352 |

The systematic unit defect is therefore the max hit, and the retail value is in the cache. Fix in the
catalogue: an undeclared RANGE/MAGE row takes param 643/965 / 100 with the exact roll when that param
is **usable** (337 rows in the regenerated coverage). Two kinds of row keep their authored figure and
the classic roll, 32 in all:

* 16 rows whose definition carries no style param (listed in the TSV: Gnome woman 168/169, Blamish
  snails, Mega Duck, Spiritual warrior 6277, Dark wizard 8874, Waterfiend 9077, Soulgazer 10705,
  Black demon 10722, Monkey Archer 14211, Fallen champion 22484, Vinecrawler 24830, Masuta 25591);
* 16 rows whose param is below 100, i.e. less than one engine HP, so dividing by a hundred would
  floor to a max hit of zero and silently disarm the creature. Seven carry a literal 0 (Black demon
  677 and the six Ogre shamans 5176..5193, all of which the wiki calls melee) and nine carry 5..8
  life points (Glophren 8724, Caitlin 9626, Luminescent icefiend 9912, Plane-freezer Lakhrahnaz 9929,
  To'Kash the Bloodchiller 10024, Forgotten ranger 10320, Forgotten mage 10560, Animated book 10744,
  Ghost 10821). An unusable param is treated exactly like an absent one. The first usable value is
  100 (ten life points): Mysterious shade 10831 and Mysterious mage 11887 keep the cache figure at
  1 and 2 engine HP. (This guard is the verify pass's fix; see the verification section.)

Speed already came from param 14. Life points, style and
aggression disagreements are recorded, not changed: they need per-creature review and, for life
points, a wiki table like `Native950MeleeTrainingNpcs` (remaining work).

### B.4 Rows added for placed ranged/magic NPCs that had none

From the audit probe's placed-attackable join (spawns.json + modern areas, Attack option, combat
class 2/3, no `combatDefs.json` row; the join itself is an intermediate and is not committed - its
result is the id list below, and every id is reproducible from `data/npcs/spawns.json`):
`data/npcs/combatDefs.json` gains 20 rows and `data/npcs/npcstats.json` 6 new plus 14 wiki-corrected
rows (appended/edited byte-for-byte with CRLF preserved by `tools/combatdata/add_rows.py`), all
declared in `combatdata-rows-950.tsv` with the wiki page and pinned:

| id | creature (wiki page#version) | LP | style / max hit | speed | aggressive | cache param |
|---|---|---|---|---|---|---|
| 67, 68 | Gnome#Level 42 (ranged, brown/green) | 1,500 | ranged 120 | 4 | no | 643=1200 |
| 479, 480 | Gnome troop#Tree Gnome Stronghold | 1,600 | ranged 128 | 4 | no | 480: 643=1280; 479: 643=20 (wiki used) |
| 1263 | TokHaar-Mej (The Brink of Extinction) | 3,825 | magic 510 | 5 | yes | 965=5100 |
| 1338-1340 | Dagannoth (Lighthouse)#Level 77 | 2,750 | ranged 220 | 4 | yes | 643=2200 |
| 2456 | Dagannoth#Ranged (78) | 2,800 | ranged 224 | 4 | yes | 643=2240 |
| 3259 | Barbarian#Aitan | 2,000 | ranged 300 | 4 | no | 643=3000 |
| 5385 | Skeleton (Tarn's Lair)#Level 79 | 2,850 | magic 228 | 4 | yes | 965=2280 |
| 6773 / 6776 / 6778 | Scabaras ranger / Scabaras locust / Locust ranger | 5,500 / 2,750 / 2,750 | ranged 220 | 6 / 4 / 6 | yes | 643=2200 |
| 15461 / 15462 | Young grotworm / Grotworm | 1,650 / 7,450 | magic 400 / 900 | 4 | no | 965=4000 / 9000 |
| 19814, 19816 | Cadarn ranger | 10,000 | ranged 1,083 | 6 | no | 643=10838 |
| 19818, 19820 | Cadarn magus | 10,000 | magic 1,083 | 6 | no | 965=10838 |

Levels/affinities are the infobox `attack/ranged/magic/defence_level` and `*_affinity` fields;
`deathDelay 4`, `respawnDelay 50` follow the sibling Anachronia rows; animations/gfx are -1. 19816
and 19820 are not named by the infobox; they carry the same cache name, level and every combat param
as 19814/19818 and cite the same page. Sunfreet 15222 (Dominion Tower boss, hard-mode infobox) is
not added: a boss encounter needs a script. All 20 resolve and arm (coverage below).

### B.5 Coverage regenerated

`t5_run combatdata com.rs.game.player.client.Native950NpcCombatCoverage <out>` ->
`reports/top50-npc-combat-coverage.json`: **1926 / 2701 authored rows accepted** (was 1906 / 2681),
641 multi-tile, 775 refusals (unchanged breakdown). New provenance per row `maxHit` and counts:
`maxHitDeclaredLifePointRows 28`, `maxHitCacheStyleParam 337`, `maxHitAuthoredEngineUnits 1561`.
`combatDefs.json` carried two duplicate ids (19468, 1927) and `npcstats.json` 136 duplicates before
this stream; none were added.

## Regressions

| run | result |
|---|---|
| `Native950CombatDataAcceptance` (new) | PASS, 4693 checks, 1 encrypted input, 17 decoded frames |
| `Native950ModernAreaAcceptance` | PASS, 11812 checks (reconciled: the three ranged/magic creatures are armed; `blockedTiles` is now measured with every table region preloaded = 51, armed 84 = 57 + 27, clipped attackers 3; it failed at baseline on the stale `INERT_SLAYER` assertion) |
| `Native950RestlessGhostAcceptance` | PASS, 201 checks, 99 encrypted inputs, 3097 frames |
| `Native950MeleeAcceptance` | PASS (432 ticks, 1434 frames) |
| `Native950MeleeFourthPassAcceptance` | PASS, 144 checks |
| `Native950LifeSignsAcceptance` | PASS, 4035 checks |
| JUnit `Native950MeleeCombatTest`, `Native950NpcCombatProfileTest`, `Native950HitbarsTest` | OK (63 tests) |
| JUnit `Native950CombatDataTest` (new) | OK (8 tests) |

Logs: `reports/top50-combatdata-logs/*.log` (trimmed of per-hit chatter). Full compile
`t5_compile combatdata`: ok. `t5_check_eol combatdata`: 0 rewritten.

## Files

New: `game/com/rs/game/player/client/Native950CombatDataRows.java`,
`Native950CombatDataAcceptance.java`, `tests/modern947/Native950CombatDataTest.java`,
`resources/native950/combatdata-rows-950.tsv`, `combatdata-950.properties`,
`tools/combatdata/*` (probes and scripts), `reports/top50-combatdata-*`.
Edited: `Native950NpcCombatProfile.java` (flag + overload), `Native950NpcCombatCatalog.java`
(normalisation), `Native950MeleeCombat.java` (roll, level rule, tolerance, one constructor),
`Native950NpcCombatCoverage.java` (provenance), `Native950ModernAreaAcceptance.java` (reconciled),
`data/npcs/combatDefs.json` (+20 rows), `data/npcs/npcstats.json` (+6, 14 edited),
`reports/top50-npc-combat-coverage.json` (regenerated). None of the brief's shared files were
touched; the two `data/npcs` JSON files may be edited by other streams (appends only).

## Remaining work and limits

* Projectiles / spot animations for ranged and magic attacks (no verified `MAP_PROJANIM`).
* Life points, style and aggression flags of the legacy ranged/magic rows where the wiki disagrees
  (271 / 56 / 80 rows in the audit TSV) - review individually; the melee rows' max hits (1,561
  authored-unit rows) would take the same param-641 route but were deliberately left to the melee
  owners (HANDOFF: "do not globally divide unrelated legacy data").
* Special/encounter-script attackers stay refused; Sunfreet not authored.
* The 32 ranged/magic rows whose style param is absent or below one engine HP keep the authored
  figure and the classic roll (Part B.3).
* Aggression models only the authored PASSIVE/AGGRESSIVE flag, the wiki's combat-level rule and a
  residence tolerance. The wiki's "never become tolerant" list (Wilderness monsters, Ape Atoll
  without a greegree, vyres, revenants, the item- and quest-gated exceptions) is NOT modelled: every
  aggressive creature here becomes tolerant after the residence threshold.
* The tolerance "range" is the 64x64 map region; retail's radius is unpublished.
* No client rendering claimed; hit marks are engine HP x10, so 1,224 shows as 1,220.

## Verification (adversarial)

A second agent re-checked this branch against the cache, the RS3 wiki and the running engine,
assuming the report was wrong. 46 claims were spot-checked; 44 held, 2 were refuted and both are
fixed on this branch (commit `combatdata: verify-fix: an unusable cache max-hit param must not
disarm a creature`). Every number below was re-derived by the verifier, not copied from above.

### Spot-check table

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | Feral Dinosaur wiki max hit 1,224, life points 45,000, level 160, speed 4 | CONFIRMED | `Feral Dinosaur` infobox: `max_melee = 1224`, `lifepoints = 45,000`, `level = 160`, `speed = 4` |
| 2 | Brutish 1,296/70,000; Venomous 1,296/35,000; Ripper 1,368/65,000; Devil's snare 1,152/42,000 | CONFIRMED | the four infoboxes (`max_melee1 = 1,296`, `lifepoints1 = 70,000`, ...) |
| 3 | Lampenflora 25,000 lp / magic 1,296 / speed 6 | CONFIRMED | `Lampenflora`: `lifepoints = 25000`, `max_magic = 1296`, `speed = 6`, `aggressive = No` |
| 4 | Luminous snaggler wiki 2,300 but cache 965 = 12,960 (1,296) | CONFIRMED | `Luminous snaggler`: `max_magic = 2300`; the acceptance re-reads param 965 = 12960 |
| 5 | Liverworts 60,000 lp / ranged 1,368 / speed 4 | CONFIRMED | `Liverworts` infobox |
| 6 | the eight declared Anachronia rows are authored in life points; the defect is per source | CONFIRMED | `combatDefs.json` `maxHit` equals the wiki max hit for all eight; `Native950CombatDataRows` keys on the id, never on magnitude |
| 7 | the old chain requested 12,200 LP for the Feral dinosaur | CONFIRMED | JUnit `exactMaxHitRollsEngineHpDirectlyWhileLegacyKeepsTheClassicRoll` pins an undeclared 1224 at 1,220 engine HP; re-run OK |
| 8 | after the fix the wire carries 1,220 / 1,290 / 1,290 / 1,360 / 1,150 / 1,290 / 1,290 / 1,360 LP | CONFIRMED | verifier re-ran `Native950CombatDataAcceptance`: the eight `DECODED` lines reproduce exactly |
| 9 | "4693 checks, 1 encrypted input, 17 independently decoded frames" | CONFIRMED | the re-run prints the identical line |
| 10 | the acceptance decodes the hit block without calling `Native950Hits` or the encoders | CONFIRMED | `playerHitsTail`/`npcHitsTail`/`readSmart` build and read the bytes by hand; the layout matches `Native950PlayerMasks.writeHits` (`u8(hits+128)`, hit smarts, `u8(-bars)`, bar smarts) and `Native950NpcMasks` bit 5 |
| 11 | the NPC hit-bar byte is computed from the wiki life points, not the authored row | CONFIRMED | the acceptance computes `(wikiLp - shown) * 255 / wikiLp` from the TSV's wiki figure |
| 12 | legacy goblin 12353 unchanged (16 engine units, classic roll, 100 LP) | CONFIRMED | acceptance control plus the regenerated coverage row (`maxHitEngine 16`, `maxHitExact false`) |
| 13 | the Restless Ghost warlock adapter is untouched | CONFIRMED | `Native950RestlessGhost.java` is not in the diff; `questDamage` is taken before the unit branch; `Native950RestlessGhostAcceptance` PASS (201 checks, 99 encrypted inputs, 3097 frames) |
| 14 | the Warriors' Guild cyclops wrapper is unaffected | CONFIRMED | `Native950WarriorsGuild.combatProfile` rebuilds through the old constructor (`exactMaxHit` false) and only for melee cyclops ids; `Native950WarriorsGuildAcceptance` PASS |
| 15 | no other consumer of `profile.maxHit` assumes the old unit | CONFIRMED | grep over `game/ content/ npc/ network/`: only `Native950MeleeCombat` rolls it; `Native950AbilitiesAcceptance` reproduces the classic chain but only for goblin 12353 (`exactMaxHit` false); `Native950Necromancy`/`Native950FamiliarCombat` build their own profiles. All four adjacent acceptances re-run PASS |
| 16 | 28 declared rows, one pin each, all resolving | CONFIRMED | the TSV has 28 data lines, `combatdata-950.properties` 28 `npc.` pins, and `verifyCacheBindings()` requires the counts to match |
| 17 | `verifyCacheBindings()` re-hashes the definition and re-reads params 14/26 and the source param | CONFIRMED | code read; the acceptance calls it before any row is used. It is first-use rather than boot-time, which the report already says |
| 18 | a declared row whose JSON or cache drifted is refused, not guessed | CONFIRMED | `resolve` returns "declared life-point row disagrees with the authored row or cache"; JUnit covers drift in the authored figure, in the param and in the style |
| 19 | Gnome troop 479 carries ranged param 20 and is therefore `source=wiki` | CONFIRMED | the TSV row and a cache probe: 479's 643 is 20, its twin 480's is 1,280 |
| 20 | TokHaar-Mej cited as level 119, 3,825 lp, speed 5, aggressive | CONFIRMED | `TokHaar-Mej (The Brink of Extinction)`: `level = 119`, `lifepoints = 3825`, `speed = 5`, `aggressive = Yes`. The undisambiguated `TokHaar-Mej` page is a different version at level 160, so the cited page is the right one |
| 21 | Cadarn ranger/magus 10,000 lp, 1,083 max, speed 6, level 122 | CONFIRMED | both infoboxes |
| 22 | Barbarian (Aitan) 2,000 lp, ranged 300, speed 4, level 21, not aggressive | CONFIRMED | `Barbarian` version 13: `level13 = 21`, `lifepoints13 = 2000`, `max_ranged13 = 300`, `speed13 = 4`, `aggressive = No` |
| 23 | Dagannoth (Lighthouse) level 77, 2,750 lp, ranged 220, speed 4, aggressive | CONFIRMED | `Dagannoth (Lighthouse)`: `level1 = 77`, `lifepoints1 = 2750`, `max_ranged1 = 220`, `speed = 4`, `aggressive = Yes` |
| 24 | Scabaras ranger 5,500 lp / 220 / speed 6; Grotworm 7,450 / magic 900; Young grotworm 1,650 / 400; Gnome troop 1,600 / ranged 128 | CONFIRMED | the four infoboxes |
| 25 | all 20 added rows are for NPCs actually placed | CONFIRMED | every id appears in `data/npcs/spawns.json` (67 x22, 68 x15, 479 x3, 480 x2, 1263 x1, 1338 x4, 1339 x7, 1340 x3, 2456 x21, 3259 x1, 5385 x2, 6773 x11, 6776 x4, 6778 x2, 15461 x35, 15462 x30, 19814 x6, 19816 x6, 19818 x5, 19820 x4) |
| 26 | Sunfreet 15222 deliberately not authored | CONFIRMED | placed once, no row added, stated as a boss encounter |
| 27 | `npcstats.json` gained 6 rows and edited 14, with no collateral edits | CONFIRMED | id-level diff against e92f813: added {67, 68, 1338, 1339, 1340, 2456}, changed {479, 480, 1263, 3259, 5385, 6773, 6776, 6778, 15461, 15462, 19814, 19816, 19818, 19820} - exactly the 20 new combat rows and nothing else |
| 28 | `combatDefs.json` gained 20 rows and added no duplicate id | CONFIRMED | 2,703 rows, 2,701 distinct; the only duplicates are the pre-existing 1927 and 19468 |
| 29 | coverage "1926 / 2701 accepted (was 1906 / 2681)", 775 refusals unchanged | CONFIRMED | e92f813's coverage file says 2681/1906/775; the regenerated one says 2701/1926/775 with an identical refusal-reason breakdown |
| 30 | the B.3 population table (level 352/352, speed 325/352, cache max hit 299/309, authored 40/309, life points 81/352, style 296/352, aggressive 272/352) | CONFIRMED | every figure recomputed from the committed `top50-combatdata-rangedmagic-audit-2026-09-20.tsv` |
| 31 | "372 admitted RANGE/MAGE rows"; "376 of 398 ids have an infobox row" | CONFIRMED | 372 rows carry `accepted=true` in the TSV; the cached Bucket JSON holds 398 ids of which 376 have a row |
| 32 | **"the catalogue takes the style param for 353 undeclared rows; 16 rows without the param keep their authored figure"** | **REFUTED** | the guard was `styleParam != null`, so 16 further rows whose param is below 100 took a max hit of **0** and could never deal damage again. Eight of them had a non-zero authored figure before this stream: Black demon 677 and the six Ogre shamans 5176..5193 (param 0; authored 3,000 LP for the shamans, 1,600 for the demon) and Glophren 8724 (param 50, authored 1,200 LP). Cache probe over every undeclared accepted ranged/magic row: paramAbsent 16, param==0 7, param 1..99 9, param>=100 337. **FIXED**: the catalogue now requires `styleParam >= 100` (one engine HP) and otherwise keeps the authored figure and the classic roll, exactly as for an absent param. `Native950CombatDataTest` gains the zero / sub-unit / first-usable cases; the zero case fails before the fix with `expected:<300> but was:<0>`. Coverage regenerated: `maxHitCacheStyleParam` 353 -> 337, `maxHitAuthoredEngineUnits` 1545 -> 1561; accepted and refused unchanged |
| 33 | the wiki level rule is "docile toward double the monster's level plus one" | CONFIRMED | `Aggressiveness`, "With level": "a level 51 moss giant will not be aggressive towards players who are combat level 103 and higher", so exactly 2x is still a target and `acquireTarget` must exclude only above 2x, which it now does. Consistent with the same page's "monsters level 76 or greater will always be aggressive" at the 152 player cap |
| 34 | the wiki tolerance is 5-10 minutes, resets on leaving the tolerance range, and never affects an engaged monster | CONFIRMED | `Aggressiveness`, "Over time"; `TOLERANCE_TICKS = 1000` is the ten-minute end, `tolerant()` is consulted only in `acquireTarget`, and a region change rewrites the residence |
| 35 | tolerance state is bounded and never saved | CONFIRMED | an `IdentityHashMap` capped at 2,048 entries, cleared in `clear()` and removed in `detach()`; `Native950World.closeOnWorld` calls `combat.detach` on session close, so a logout drops it. No save-layer file is in the diff and no feature tag was taken |
| 36 | native players are eligible aggression targets and only they are | CONFIRMED | `available()` requires `ClientProfile.NATIVE_950`; `beforeMovement`/`acquireTarget` run from `Native950World.worldTick`; `NPC.processEntity` (which calls `processNPC`/`checkAgressivity`) is gated by `requireLegacyNpc` |
| 37 | the one-tile acquisition radius is the legacy engine's | CONFIRMED | `NPC.getPossibleTargets`: `final int agroRatio = 1` |
| 38 | Tower Archer 688 is level 14, ranged, aggressive, wiki max ranged 40, and lands 40 LP unprovoked | CONFIRMED | `Tower Archer` infobox version 1 (`level1 = 14`, `max_ranged1 = 40`, `aggressive = Yes`, `primarystyle = ranged`); the acceptance decodes 40 LP off the encrypted frame |
| 39 | Wizard 13 is `aggressive = No`, wiki max magic 104, and stays inert | CONFIRMED | `Wizard` infobox; acceptance Part B |
| 40 | the acceptance drives a real encrypted ground-click walk and the creature keeps hitting at range | CONFIRMED | `f.walk` routes opcode 88 through `Native950Session.route`; the PASS line reports one encrypted input, which is exactly what it claims |
| 41 | `MAP_PROJANIM` has no verified opcode, so no projectile is emitted | CONFIRMED | `Native950PacketDispatcher` refuses `sendProjectile`, `sendStillProjectile`, `sendTestProjectile`, `sendStillProjectileNew` and `sendProjectileProperNew` with "MAP_PROJANIM unverified"; no projectile or graphic id is emitted anywhere in the diff |
| 42 | `Native950ModernAreaAcceptance` PASS, 11812 checks | CONFIRMED | re-run: PASS with 11812 checks, 51 clipped rows, 84 armed, 3 clipped attackers |
| 43 | `Native950MeleeAcceptance` PASS (432 ticks, 1434 frames) | CONFIRMED | the re-run prints exactly those figures |
| 44 | `Native950MeleeFourthPassAcceptance` PASS 144 checks; `Native950LifeSignsAcceptance` PASS 4035 checks | CONFIRMED | both re-run |
| 45 | **"JUnit `Native950MeleeCombatTest`, `Native950NpcCombatProfileTest`, `Native950HitbarsTest` OK (63 tests)" and "`Native950CombatDataTest` OK (8 tests)"** | **REFUTED** | each class passes alone, but running the stream's own regression set in one JVM fails: `toleranceOnlyGatesAcquisitionAndDetachForgetsTheStay` asserted that one specific creature won the acquisition, while `Native950MeleeCombat.fighters` is an `IdentityHashMap` whose iteration order follows identity hash codes, so the other registered creature won whenever the heap layout changed. **FIXED**: the assertion now accepts either fighter, the form the neighbouring tolerance test already uses. `t5_test combatdata Native950MeleeCombatTest Native950NpcCombatProfileTest Native950HitbarsTest Native950CombatDataTest` -> OK (71 tests) |
| 46 | the report cites `placed-attackable.tsv` as the source of the added rows | CONFIRMED with the wording corrected | that file is not in the worktree; the id list is reproducible from `data/npcs/spawns.json`, and Part B.4 now says so |

### Fixes made by the verifier

1. `Native950NpcCombatCatalog.resolve`: an undeclared ranged/magic row takes its cache style param
   only when the param is at least 100 (one engine HP). Below that the authored figure and the
   classic roll stay, so a creature is never silently disarmed. One condition plus a comment.
2. `tests/modern947/Native950CombatDataTest.java`: three assertions for the zero / sub-unit /
   first-usable param (the zero case fails before fix 1), and the order-independent form of the
   detach assertion.
3. `reports/top50-npc-combat-coverage.json` regenerated for fix 1.
4. This report: the 353 / 1,545 counts, the "16 rows without the param" statement, the
   `placed-attackable.tsv` citation, and a new limit for the wiki's never-tolerant exceptions.

### Unresolved

* **High: none.**
* Low: the tolerance applies to every aggressive creature, so the wiki's "never become tolerant"
  list (Wilderness, Ape Atoll, vyres, revenants and the item- or quest-gated exceptions) is not
  honoured. Now stated as a limit; a per-creature flag is a content pass of its own.
* Low: the pre-existing `MELEE_DINOSAURS` table in `Native950ModernAreaAcceptance` gives the
  Venomous dinosaur attack speed 4 while the wiki infobox says 5. The acceptance checks it against
  cache param 14, which is what the row is verified on, and this stream did not touch it.
* Low: `Native950AbilitiesAcceptance` re-implements the classic old-HP roll inline instead of
  reading `profile.exactMaxHit`. It is correct today because it only fights goblin 12353, but it
  will silently mis-predict if it is ever pointed at an exact-max-hit creature.
* Low: `Native950CombatDataRows.verifyCacheBindings()` runs at first use rather than from a boot
  preflight. That keeps the shared preflight file untouched, at the cost of a later failure point.

### Verifier's gate

```
t5_compile combatdata                                              -> ok
Native950CombatDataAcceptance                                      -> PASS 4693 checks
Native950ModernAreaAcceptance                                      -> PASS 11812 checks
Native950RestlessGhostAcceptance                                   -> PASS 201 checks
Native950MeleeAcceptance                                           -> PASS 432 ticks / 1434 frames
Native950MeleeFourthPassAcceptance                                 -> PASS 144 checks
Native950LifeSignsAcceptance                                       -> PASS 4035 checks
Native950AbilitiesAcceptance, Native950NecromancyAcceptance,
  Native950WarriorsGuildAcceptance, Native950CombatStylesAcceptance -> PASS (extra regressions)
t5_test combatdata Native950MeleeCombatTest Native950NpcCombatProfileTest
  Native950HitbarsTest Native950CombatDataTest                     -> OK (71 tests)
t5_check_eol combatdata                                            -> 0 rewritten
```

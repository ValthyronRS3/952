# Firemaking (skill 11) — fourth-pass implementation, revision 950

Worktree `temp/skills4/wt/firemaking`, branch `skill/firemaking`, baseline `c1c2df5`.
Specification: `reports/firemaking-audit.md` (same worktree). Every path below is project-relative.

`s4_compile firemaking` → exit 0.
`s4_run firemaking com.rs.tools.modern.Native950CachePreflight` → PASS.
`s4_run firemaking com.rs.game.player.client.Native950FiremakingAcceptance` → PASS (7 sections, 3165 engine ticks, 6804 decoded frames).
`s4_test firemaking Native950BonfireTest Native950FiremakingTest` → OK (33 tests).
`modern947.Native950SkillProgressTest` → OK (11 tests).

---

## 1. Sources

**Wiki (RS3, `https://runescape.wiki`), fetched with `s4_wiki firemaking "<title>"`, cached under `temp/skills4/wiki/firemaking/`:**
Firemaking; Firemaking/Level up table; Free-to-play Firemaking training; Pay-to-play Firemaking training; Bonfire;
Bonfire Boost Active; Fire; Logs; Tinderbox; Ashes; Achey tree logs; Oak logs; Willow logs; Teak logs; Arctic pine logs;
Maple logs; Acadia logs; Mahogany logs; Eucalyptus logs; Yew logs; Magic logs; Corrupted magic logs; Blisterwood logs;
Cursed magic logs; Cursed willow logs; Elder logs; Driftwood; Eternal magic logs; Red logs; Gnomish firelighters;
Fire spirit; Firelighter buff; Portable brazier; Pitch can; Ring of fire; Flame gloves; Fired up set; Brawling gloves
(Firemaking); Dwarven army axe; Pyrelord; Forge regent; Phoenix (familiar); Lava titan; Reborn phoenix; Crystal
tinderbox; Augmented crystal tinderbox; Pyromaniac; Superheat Form; Always Adze; Firemaking cape; Incense sticks;
Wooden incense sticks; Impious incense sticks; Guam incense sticks; Magic incense sticks; Bonfire (Yeti Town);
Fire pit (Menaphos); Bonfire (Tower of Voices); Bonfire (Max Guild); Bonfire (Hollow Hill); Fire (Mazcab); Curly root;
Protean logs; Unstable protean logs; Bamboo; Golden bamboo; Bloodwood logs; Fir logs; Torch (Haunted Woods); Bernie;
Calculator:Firemaking; Module:Skill calc/Firemaking/data; Module:Skill info.

**Cache (read-only 950), by probe.** Sources and raw outputs are committed under `tools/firemaking/`:

| Probe | Output | What it decoded |
|---|---|---|
| `FiremakingAuditProbe.java` | `probe1-output.txt` | every candidate log item: inventory/ground options, stackability, params, SHA-256 |
| `FiremakingAuditProbe2.java` | `probe2-output.txt` | fire and bonfire objects: name, options, type, size, animation, SHA-256 |
| `FiremakingIncenseProbe.java` | `probe3-output.txt` | the 32 incense-stick production records 47685–47716 (category 17) with level/XP/inputs; the probe also prints 47717 ("Incense sticks", category 0), which is **not** a record and is not used |
| `FiremakingAuditProbe4.java` | `probe4-output.txt` | permanent bonfires, equipment, familiars, driftwood variants |
| `FiremakingPinProbe.java` | `pin-probe-output.txt` | SHA-256 pins for the new items, objects and NPCs |
| `FiremakingIncensePinProbe.java` | `incense-pin-output.txt` | SHA-256 pins for the incense records, ashes and clean herbs |
| `FiremakingBonfirePlacementProbe.java` | `bonfire-placement-output.txt` | whether the permanent bonfires are placed on the 950 map (they are not — §6) |
| `FiremakingBonfirePlacementVerify.java` | `bonfire-placement-verify-output.txt` | verify stage: per-site region object counts plus a 222-region sweep confirming the same (§6) |

Run any of them with `s4_probe firemaking tools/firemaking/<Probe>.java <Probe>`.

---

## 2. Data: `resources/native950/firemaking-logs-950.tsv` (25 rows)

One row per burnable log. Columns: `itemId name level lightXp bonfireXp bonfireXp99 bonfireTicks fireObjectId
burnSeconds boostMinutes bonfireGfx lightOption members notes`. Loaded by
`game/com/rs/game/player/client/Native950FiremakingCatalog.java`, whose `verifyCacheBindings()` (hooked into
`game/com/rs/tools/modern/Native950CachePreflight.java`) fails startup if any row disagrees with the cache or with the
`Log` enum.

| Log | Item | Level | Light XP | Bonfire XP | Cadence | Fire object | Burn | Boost | Wiki page / evidence |
|---|---|---|---|---|---|---|---|---|---|
| Logs | 1511 | 1 | 40 | 50 | 11 | 70755 | 120 s | 6 min | `Logs`, `Fire` id1 |
| Achey tree logs | 2862 | 1 | 40 | 50 | 11 | 70756 | 120 s* | 6 min | `Achey tree logs` |
| Oak logs | 1521 | 15 | 60 | 85 | 7 | 70757 | 140 s | 12 min | `Oak logs` |
| Willow logs | 1519 | 30 | 90 | 105 | 7 | 70758 | 170 s | 18 min | `Willow logs` |
| Teak logs | 6333 | 35 | 105 | 120 | 6 | 70759 | 190 s | 24 min | `Teak logs`, `Bonfire` |
| Arctic pine logs | 10810 | 42 | 125 | 130 | 6* | 70760 | 200 s | 30 min | `Arctic pine logs` |
| Maple logs | 1517 | 45 | 135 | 141 → 175 @99 | 6 | 70761 | 210 s | 36 min | `Maple logs`, `Bonfire` |
| **Acadia logs** | **40285** | 47 | 140 | 167.6 → 180 @99 | 6 | **114143** | 230 s | 38 min | `Acadia logs` (new row) |
| Mahogany logs | 6332 | 50 | 157.5 | 180 | 6 | 70762 | 240 s | 42 min | `Mahogany logs` |
| Eucalyptus logs | 12581 | 58 | 193.5 | 195 | 6* | 70763 | 270 s | 48 min | `Eucalyptus logs` |
| Yew logs | 1515 | 60 | 202.5 | 220 → 259.8 @99 | 6 | 70764 | 300 s | 54 min | `Yew logs`, `Bonfire` |
| Magic logs | 1513 | 75 | 303.8 | 309.5 | 6 | 70765 | 330 s | 60 min | `Magic logs` |
| Corrupted magic logs | 40338 | 75 | 319 | 335.2 | 6* | 70765 | 330 s* | 30 min | `Corrupted magic logs` |
| **Blisterwood logs** | **21600** | 76 | 303.8 | 309.5 | 6* | 70766 | 330 s | 60 min | `Blisterwood logs` (new row) |
| Cursed magic logs | 13567 | 82 | 303.8 | 309.5 | 6* | **70771** | 330 s* | 60 min | `Cursed magic logs` ("white flame") |
| Elder logs | 29556 | 90 | **434.3** | 449 | 6 | **87548** | 360 s | 66 min | `Elder logs`, `Fire` id18 |
| **Driftwood** | **37759** | 92 | 454 | 563.5 | 6* | 70755 | 120 s* | 66 min | `Driftwood` (new row) |
| **Driftwood (damaged)** | **37902** | 92 | 454 | 563.5 | 6* | 70755 | 120 s* | 66 min | `Driftwood` version 2 (new row) |
| **Eternal magic logs** | **58250** | 100 | 552 | 553 | 6 | **131890** | 390 s | 72 min | `Eternal magic logs` (new row, the 100–110 method) |
| **Red/Green/Blue/Purple/White logs** | **7404/7405/7406/10329/10328** | 1 | 50 | 50* | 11* | **70769/70768/70767/70770/70771** | 120 s | 6 min | `Red logs`, `Gnomish firelighters` (5 new rows) |
| **Cursed willow logs** | **13756** | 47 | 90 | 105* | 7* | 70771 | 170 s | 18 min | `Cursed willow logs` Firemaking info box (new row) |

`*` = the wiki does not publish that value; the local choice is stated in the TSV `notes` column and in §7 below.

Excluded and asserted absent by both `verifyCacheBindings()` and the acceptance program: **3239** (modern "Bark", not Evil
bark), **42297** (untradeable "Logs" variant, param 689=1), **2511** (ground-option-only "Logs"), **53457** ("Protean logs
(Firemaking)" — the cache gives it only a Destroy option, so it cannot be lit).

**Fourth-pass corrections to `content/com/rs/game/player/actions/firemaking/defs/Log.java`** (audit A1, A2, A9, A10, A11):
elder XP 403.5 → 434.3 and fire 70765 → 87548; achey boost −1 → 6; teak 25 → 24; mahogany 40 → 42; eucalyptus 49 → 48;
cursed magic boost 62 → 60 and fire 70766 → 70771; elder boost 75 → 66; and every `life` value replaced by the wiki burn
time (`ticks = seconds / 0.6`), e.g. Logs 300 → 200 ticks, yew 800 → 500, elder 1100 → 600. The file keeps its original
CRLF line endings and layout so the diff stays 31 added / 15 removed lines.

## 3. Pins: `resources/native950/firemaking-fourthpass-950.properties` (100 entries)

SHA-256 of the raw 950 definition bytes (item index 19 shift 8, object 16/8, npc 18/7), additive to the third-pass
`firemaking-assets-950.properties`, which is untouched. Contents:

* logs and firelighter products: 40285, 21600, 58250, 37759, 37902, 7404, 7405, 7406, 10328, 10329, 13756;
* gnomish firelighters 7329, 7330, 7331, 10326, 10327;
* equipment: 13659, 13660, 13851, 21340, 32637, 32638;
* fire objects 87548, 114143, 131890, 70767, 70768, 70770, 70771;
* permanent bonfires 43897, 43898, 110269–110274, 110279, 110280, 136974, 136975;
* NPCs 15451 (Fire spirit), 7377 (Pyrelord), 7335 (Forge regent);
* the whole incense chain: 47685–47716, ashes 20264/20266/20268, the eighteen clean herbs (249, 253, 251, 255, 257, 2998,
  12172, 259, 14854, 261, 263, 37953, 3000, 265, 2481, 267, 269, 21624);
* fire-spirit reward items 554, 995, 592.

`Native950FiremakingCatalog.verifyCacheBindings()` re-hashes every one of them at startup and additionally asserts, per
row: the `Log` enum agrees on level/XP/fire/burn-time/boost/graphic, the item's cached "Light" option really sits at the
recorded index, the fire object passes `Native950Firemaking.isFireObject`, the bonfire graphic is in
`player-effect-identities-950.properties`, and every permanent bonfire still carries "Add logs to".

## 4. Mechanics implemented

### 4.1 Bonfires — `game/com/rs/game/player/client/Native950Bonfire.java` (new)

| Audit item | Before | Now | Evidence |
|---|---|---|---|
| A3 / B5 / B16 | bonfire paid the lighting XP | its own per-log table (Logs 50, oak 85, elder 449, eternal 553 …) | `Bonfire#Experience`, item pages |
| A6 / B8 | 6 ticks for every log | 11 (Logs, achey, coloured), 7 (oak, willow, cursed willow), 6 (teak and above) | `Logs`/`Oak logs`/`Willow logs`/`Teak logs` Firemaking info, `Bonfire` |
| A4 / B6 | no group bonus | +1/2/3/4 % for 2/3/4/5+ players stoking the same fire; a permanent bonfire always pays the 5-player +4 % | `Bonfire#Firemaking boost`, `Pay-to-play Firemaking training#Special bonfires` |
| A5 / B7 | no level scaling | linear interpolation between the only published endpoints (maple 141@45→175@99, yew 220@60→259.8@99, acadia 167.6@47→180@99); every other log is flat | `Bonfire`, `Acadia logs` — **approximation, see §7** |
| A7 / A8 / B9 | native players never got the life-point boost; the 910 tiers were the pre-EoC 1 %…10 % decades | five same-type logs in a row grant `ceil((level+1)/2) × 0.1 %` of maximum life points, capped at 5.6 % and at 750 LP, for the log's published minutes; buff timer 31989; mixing log types or fires restarts the run; a bonfire never refreshes its own boost and never shortens a longer one | `Bonfire#Life point boosts`, `Bonfire Boost Active` |
| A15 / B11 | "Use" on a fire silently took the first usable log | "Add to bonfire" lists every usable log type with its bonfire XP through `Native950ProductionMenu.openChoices` | `Bonfire` |
| B15 | permanent bonfires unreachable | `Native950FiremakingCatalog.isPermanentBonfire` + the router accepts their cached "Add logs to"; reach scales with the cached footprint so a 7×7 bonfire is usable from more than its south-west corner | probe 2/4 — **but they are not placed on this map, see §6** |
| B17 | none | fire spirits (§4.3) | `Fire spirit` |

`Bonfire.getBonfireBoostMultiplier` in `content/…/firemaking/Bonfire.java` now delegates to
`Native950Bonfire.boostFraction`, so the 910 path gets the same current formula; `game/com/rs/game/player/Equipment.java`
gained a single `Math.min(Native950Bonfire.MAX_BOOST_LIFE_POINTS, …)` so the 750-LP cap applies. The applied percentage is
frozen when the boost is granted, so a later level change cannot alter a running boost.

### 4.2 Lighting — `Native950Firemaking.java`

* **Ground "Light"** (B12): the cache gives every log a ground option 4 `[null,null,take,Light,null]`.
  `beginOnGround(Player, FloorItem)` lights the pile that is already on the floor — nothing leaves the backpack and
  nothing is dropped — and the router walks the player to the tile first (`Native950Interactions.groundItem`,
  `processGroundPickup`). `Firemaking(Log, FloorItem)` is the matching action constructor.
* **Damaged driftwood** (B4): "attempting to light driftwood but cancelling the action before it can be lit yields
  driftwood (damaged)" (`Driftwood`). A cancelled attempt swaps the owned 37759 pile for a 37902 one. Implemented as a
  `default` method on the package-private `Access` seam, so the existing unit-test fake needed no change.
* **Pyrelord / Forge regent** (B19): a summoned Pyrelord (NPC 7377) or Forge regent (NPC 7335) satisfies the tinderbox
  requirement and adds **+10 base XP** to a log lit on the ground (never to a bonfire). The active familiar is read
  through `Native950Familiars.snapshot`/`profile`; both NPC ids are pinned here.
* **Dwarven army axe** (B29): a wielded 21340 adds +3 base XP to normal and oak logs only (`Dwarven army axe`).
* **Experience bonuses** (A12, A21, B20) in `Firemaking.increasedExperience`: the Fired up set's percentages are
  **additive**, not compounded — ring of fire 13659 +2 %, flame gloves 13660 +2 %, the two together +5 % exactly
  (`Fired up set`: "Each piece … provides a 2 % experience boost … When both pieces are worn, a 1 % set bonus is added;
  thus, the full set provides a 5 % boost"). Brawling gloves (Firemaking) 13851 give +50 % **wherever they are worn**,
  replacing the old wilderness-only ×1.01, and stack **multiplicatively** with the ring (`Brawling gloves (Firemaking)`:
  the glove buff is calculated first and other boosts act on the resulting value).

### 4.3 Fire spirits — `game/com/rs/game/player/client/Native950FireSpirit.java` (new)

1/100 per log added to a bonfire (×5 with a wielded crystal tinderbox 32637/32638/39657), NPC 15451 beside the fire for
one minute, "Collect reward" (owner only) pays a reward and raises the base XP of the next 1–5 sets of logs by 50 %; a
second spirit extends the boost instead of replacing it (`Fire spirit`, `Bonfire#Fire spirit`). Routed through
`npcSkill`/`processNpcSkillApproach`; the session's `close()` retires any spirit the player still owns.

### 4.4 Gnomish firelighters — `Native950FiremakingCatalog.applyFirelighter`

Firelighter on Logs → coloured logs, consuming both, in one atomic `Native950Skilling.exchange`; the coloured logs then
light for 50 XP with their own coloured fire (`Gnomish firelighters`, `Red logs`). This also fixes audit A13: the 910
`Firelighter` enum mapped the colours to 11404–11406/20000/20001, which the cache shows are eternal "Cook at" fires, not
player fires; the correct ids are 70769/70768/70767/70770/70771.

### 4.5 Incense sticks — `game/com/rs/game/player/client/Native950FiremakingProduction.java` (new, audit B23)

The 950 cache stores the whole chain under production category 17. Nothing is transcribed by hand: level (2645), base XP
(2697 ÷ 10), inputs (2655+n / 2665+n), output count (2653) and the secondary Prayer category and XP (2698 = 7, 2699 ÷ 10)
are read from the record item at runtime, and every identity is pinned. Three stages, matching
`Incense sticks#Creation`:

The chain is 32 records (7 + 7 + 18), 47685–47716; 47717 shares the name "Incense sticks" but carries no
production category and is deliberately not read.

1. two logs → one wooden incense stick, appended to the log's existing "Craft" menu (47685–47691, levels 1/20/30/40/48/65/75, 16–121.5 XP);
2. one stick + two demonic ashes → a coated stick, via the cache's "Coat" backpack option (47692–47698, the same Firemaking XP **plus** 8/10/12/20/22.5/100/125 Prayer XP);
3. one coated stick + one clean herb → the finished stick, via the cache's "Add herb" option (47699–47716, levels 1…91, 24–182.2 XP).

Verified against the wiki: `Impious incense sticks` lists 16.0 Firemaking and 8 Prayer, which is exactly `2697=160` and
`2699=80`. The acceptance program runs all three stages end to end and checks the Prayer credit lands only on stage 2.

### 4.6 Test route

`;;nxt firemaking` (`Native950DevelopmentCommands`) supplies a tinderbox and one of every burnable log and moves the
player to the open bank-side ground at 3217,3258 (audit B24). The `;;nxt` help line lists it.

---

## 5. Persistence

`game/com/rs/game/player/client/Native950SkillProgress.java` now writes **version 5**. Versions 1–4 still decode
unchanged; the new block is 12 bytes appended **after** the version-4 toolbelt block, between the
`--- version 5, Firemaking ---` comment markers in both `encode()` and `decode()`:

| Bytes | Field | Range |
|---|---|---|
| 8 | `long` bonfire boost expiry, epoch milliseconds | 0 = none |
| 2 | `unsigned short` percentage in tenths | 1…56 |
| 2 | `unsigned short` granted duration in minutes | 1…90 |

`capture()` reads `Native950Bonfire.snapshot(player)` (expiry derived from the live `Player.lastBonfire` tick counter);
`restore()` calls `Native950Bonfire.restore`, which is deliberately **packet-free** — `Native950PlayerBinder.restore`
runs before the transport joins the pipeline — and sets only the tick counter and the frozen percentage. The buff timer
and the life-point refresh are pushed one line later from `Native950Session.ready()` via
`Native950Bonfire.pushRestoredBoost(player)`.

Validation is bounded and lenient by design: anything outside the published ranges, or an expiry more than the longest
log plus an hour into the future (a clock change), decodes as "no boost" rather than refusing to load the character.
`Native950BonfireTest.savedProgressCarriesTheBoostThroughVersionFive` and
`anImpossibleSavedExpiryDecodesAsNoBoostRatherThanRefusingTheCharacter` cover both paths, and the acceptance program does
a full capture → encode → decode → restore round trip. No real player file is written or migrated.

Because the byte offsets moved, two assertions in `tests/modern947/Native950SkillProgressTest.java` that index backwards
from the end of the encoding were repaired with a named `VERSION_5_TAIL = 12` constant; they still test exactly the same
fields (unknown boon bits, oversized toolbelt).

---

## 6. Shared files touched, and how little

| File | Edit |
|---|---|
| `game/com/rs/game/player/client/Native950Interactions.java` | `skillOption` gains one `Native950FiremakingCatalog.addsLogs(object,option)` clause; `processSkillApproach` gains one permanent-bonfire branch and routes the three existing `Bonfire.addLogs` calls through `Native950Bonfire.addLogs` (choice menu); `itemOnItem` gains one firelighter clause; `groundItem`/`processGroundPickup` gain the option-4 "Light" branch and one `pendingGroundLight` field; `npcSkill`/`processNpcSkillApproach` gain the fire-spirit clause; `backpack` gains the incense Coat/Add-herb branch and wraps the existing `inventoryRecipes` call in `Native950FiremakingProduction.appendCraft`; `close()` gains `Native950FireSpirit.forget`. |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | one extra constructor overload, one field, one accessor, the version-5 block, version bound 4 → 5. |
| `game/com/rs/game/player/client/Native950Session.java` | one line in `ready()`. |
| `game/com/rs/game/player/Equipment.java` | one `Math.min(750, …)` around the existing bonfire term. |
| `game/com/rs/tools/modern/Native950CachePreflight.java` | one `verifyCacheBindings()` line. |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | one `case "firemaking"` and the help string. |
| `content/…/firemaking/Bonfire.java`, `Firemaking.java`, `defs/Log.java` | Firemaking-owned. |

No reformatting, no reordering, no change to `Skills.java` or the XP pipeline: base XP still reaches `Skills.addXp` and
the account rate is applied inside `Skills`.

**Permanent bonfires are not on this map.** `FiremakingBonfirePlacementProbe` loads the regions at every tile the wiki
publishes — Menaphos 3152,2788; Tower of Voices 2197,3370; Max Guild 2267,3301; Mazcab 4311,824 — scans ±8 tiles on all
four planes and then the whole region object map, and finds none of 43897/43898/110269–110274/110279/110280/136973–136975.
A control read of the Lumbridge region returns 3308 objects, so the loader itself is working. An independent
verification sweep (verify stage) went further: it printed the object count of each *site* region — Menaphos 12587 has
2969 objects, Tower of Voices 8756 has 1185, Max Guild 9011 has 542, Mazcab 17164 has 1214, Yeti Town 20118 has 540,
Havenhythe 8501 has 117 — so no site region is silently empty, and then scanned all 222 regions within ±3 region tiles of
the six sites (145 of them non-empty). The only matches were the two unnamed, **option-less** base objects **92885** at
2197,3370 plane 1 and **98296** at 4311,824 plane 0; neither carries "Add logs to", and none of
43897/43898/110269–110274/110279/110280/136973–136975 appears anywhere in that band. The definitions exist and
are pinned, and the routing, reach and +4 % rule are implemented and verified, but in this cache build the objects are
reachable only through `;;obj <id>`. That is why the acceptance program spawns its bonfires rather than walking to one,
and why no `;;nxt bonfire` teleport was added.

---

## 7. Local approximations (every one, stated plainly)

1. **Bonfire XP per level.** The wiki says only that "for every Firemaking level, the experience granted is boosted by a
   small, constant percentage" and never publishes the constant. `Native950Bonfire.baseExperience` interpolates linearly
   between endpoint pairs and is flat for every other log. Real values at intermediate levels will differ. Only **maple**
   (141@45 → 175@99) and **yew** (220@60 → 259.8@99) are published as endpoint pairs: the `Bonfire#Experience` table
   marks exactly those two rows with `*` ("#1 to #2, #1 being the experience gained at the minimum Firemaking level and
   #2 the exp gained at level 99"). **Acadia** carries no such asterisk; its 167.6@47 → 180@99 pair is this pass's
   reconciliation of the `Bonfire` table's 167.6 with the 180 on the `Acadia logs` page and in
   `Module:Skill calc/Firemaking/data`. That reading is corroborated — the same module lists yew's bonfire XP as 260,
   i.e. the level-99 value, not the 220 minimum-level one — but it is an inference, not a published pair.
2. **Unpublished burn times.** Achey tree logs and the coloured logs use the Logs value (120 s); corrupted magic and
   cursed magic use the magic value (330 s); driftwood and damaged driftwood use the Logs value. Each is recorded in the
   TSV `notes`.
3. **Unpublished bonfire XP and cadence.** The coloured logs reuse the Logs bonfire row (50 XP, 11 ticks) and cursed
   willow reuses willow (105 XP, 7 ticks); arctic pine, eucalyptus, corrupted magic, blisterwood, cursed magic and
   driftwood use the 6-tick cadence the `Bonfire` page states for "maple logs and higher".
4. **Lighting never fails.** The wiki says only that "with each Firemaking level, it becomes slightly easier to light a
   set of logs" and publishes no formula, so the third-pass behaviour (fixed 2-tick delay, 1 tick within 1.8 s of the
   last fire, always succeeds) is kept. The same applies to the bonfire "burn your hand" failure and to every invisible
   level boost (Pyrelord +3, Forge regent +4, Phoenix +6, Lava titan +10, Reborn phoenix +12), which therefore do nothing
   beyond the tinderbox and flat-XP effects that are implemented.
5. **Fire spirits are world NPCs.** Retail spirits are visible only to their owner; the native layer has no per-player
   NPC visibility, so the spirit is a normal NPC that everyone can see but only its owner can collect.
6. **Fire-spirit rewards are reduced.** Retail pays stone spirits, five firelighters, eight rune kinds, eight gems, four
   charm kinds, coins, noted ashes and rare sealed clue scrolls. This pays only the three entries whose identities this
   skill pins: fire runes 2–120, coins 50–2200 and ashes 1–6, into the backpack (retail sends them to the bank first,
   then the backpack, then the floor). Per-log-type clue-scroll rates and the Brooch of the Gods / firelighter-buff
   reward multipliers are not implemented.
7. **Incense stage timing — not an approximation after all** (corrected at verification). Every incense-stick
   `Infobox Recipe` publishes `ticks = 5` (`Wooden incense sticks`, `Impious incense sticks`, `Magic incense sticks`, …),
   so `Native950FiremakingProduction.STAGE_TICKS = 5` is the wiki's own value, consistent with the end-to-end "maximum
   of 375 sticks an hour from scratch". Only the "Quick-cense" upgrade (`ticks2 = 2`/`3`) is not implemented.
8. **Pyrelord/Forge regent +10 is base XP.** The `Pyrelord` page says the familiar "increases the base experience", so
   the ring and gloves multiply it; the `Firemaking#Experience boosts` table instead adds it after the percentages
   (Logs: 40 × 1.02 + 10 = 50.8). The wiki contradicts itself; the item page was followed.
9. **Brawling gloves have no charge counter.** +50 % applies for as long as they are worn; retail spends one of 1,277
   charges per XP drop and crumbles the gloves at zero. Adding the counter needs another persisted field and was left out.
   The +50 % itself now stacks **multiplicatively** with the Fired up pieces (corrected at verification): the
   `Brawling gloves (Firemaking)` page states the glove buff is calculated first and other boosts act on the result, so a
   ring of fire worn alongside them gives ×1.5 × 1.02 = 1.53, not the 1.52 the first additive implementation produced.
10. **Life-point boost base.** `Equipment.refreshConfigs` applies the percentage to `Constitution level × 10`, as the
    engine already did; the wiki's "maximum life points" includes equipment life bonuses. The 750-LP cap is applied.
11. **Wiki-internal conflicts, resolved and recorded.** Cursed magic logs: level **82** kept (`Firemaking` table,
    calculator) over 75 (`Level up table`, item page, `Fire` recipe). Maple bonfire XP: **141** kept (`Maple logs`,
    `Bonfire` 1-player column) over the 165 in `Module:Skill calc/Firemaking/data`. Blisterwood: **303.8** kept
    (`Firemaking` table, calculator, `Fire` recipe) over 303.5 on the item page. Elder: **434.3** (item page, `Bonfire`,
    calculator) over the 450 in the `Firemaking` table. Maple lighting XP stays **135** (item page, calculator) rather
    than the 135.5 in the `Firemaking` table.
12. **The bonfire buff bar is unbound.** Timer 31989 is applied and `BuffDebuffTimersManager` is driven correctly, but
    `resources/native950/ui-bindings-950.json` declares neither script 4252 nor 10624, so the on-screen status timer is a
    counted drop (visible in the acceptance log as `Dropped sendExecuteScript(4252, [31989, …])`). The life-point boost
    itself works; only its icon and countdown are missing. Binding those scripts needs cache evidence this pass did not
    gather.

---

## 8. Deferred (audit items not built, and why)

| Audit item | Why |
|---|---|
| B13 log "Craft" → "Tinderbox"/"Add to bonfire" entries | the log Craft menu is Fletching's surface; the incense entry was appended non-destructively, but adding Light/Add-to-bonfire entries would restructure it and conflict at merge. |
| B18 protean logs (34528) | Treasure Hunter item, not ordinary training; the wiki's own level-band XP table is marked incomplete, and the 910 `level × 7.7` formula does not match it. 53457 is asserted non-lightable. |
| B21 portable brazier, B22 pitch can, B25* , B26 Haunted Woods torches, B27 remaining familiar effects, B28 glove charges, B30 crystal-tinderbox spirit chance beyond the ×5, B31 skillcape operate | all low priority; B30's ×5 is implemented, the rest need item-charge state, object placement scans or a skillcape-operate surface that does not exist. |
| A16 lighting success roll, A22 protean XP table | not published / incomplete on the wiki (§7.4, §7 above). |
| C1–C16 | out of reach exactly as the audit describes: Barbarian training, pyre ships and Shades of Mort'ton, the Jadinko Lair fire pit, Anachronia 'Accidental' Fletching, Evil Tree kindling, All Fired Up beacons, Char's training cave, Dungeoneering branches, the Death's-store bonfire booster, Superheat Form and the Always Adze, Invention perks on the augmented tinderbox, the Book of Char, Barbarian Assault horns, per-player NPC visibility and the unpublished constants. |

`*` B25 (cursed willow logs) was in fact **implemented** as a data row; only its bonfire values are approximated (§7.3).

---

## 9. Commands and results

```
s4_compile firemaking                                                   exit 0, no errors
s4_run firemaking com.rs.tools.modern.Native950CachePreflight           PASS
s4_run firemaking com.rs.game.player.client.Native950FiremakingAcceptance
    PASS: 25 verified log rows, per-row level/XP/fire/burn-time/cadence, bonfire XP scaling and the group bonus table
    PASS: level gate without consumption, then six log rows lit for their exact base XP, fire object, burn time and ashes
    PASS: per-log bonfire XP and cadence on five rows, the add-to-bonfire choice list, its level gate and stale-fire refusal
    PASS: five-in-a-row rule, log-type reset, 5.0 %/5.6 % boost sizes, applied life points, save round-trip and stale-expiry rejection
    PASS: gnomish firelighter conversion and its coloured fire, ground Light on an owned pile, damaged driftwood on cancel
    PASS: fire spirit spawn beside a bonfire, owner-only Collect reward, its reward items and the 50 % base-XP boost countdown
    PASS: incense sticks cut, coated (with Prayer experience) and finished with a herb, every value read from the cache
    PASS: 3165 original engine ticks, 6804 parsed encrypted 950 frames; no account save, listener or authentication
s4_test firemaking Native950BonfireTest Native950FiremakingTest         OK (33 tests)
modern947.Native950SkillProgressTest                                    OK (11 tests)
s4_run firemaking com.rs.game.player.client.Native950ProductionUiAcceptance   PASS
```

**Pre-existing baseline failures, unchanged by this branch** (the seven stale tool-less assertions the shared brief
lists; each still fails at exactly the same assertion as on the untouched baseline, and each belongs to another skill):

| Program | Assertion | Owner |
|---|---|---|
| `Native950SkillingAcceptance` | "No-tool tree yielded a log" | Woodcutting |
| `Native950CraftingRoutingAcceptance` | "Needle/leather menu and first thread reel" | Crafting |
| `Native950ProductionAcceptance` | "Make5 must stop after three logs and retain knife" | Fletching/production |
| `Native950ProductionSecondPassAcceptance` | "Make-all stringing failed full-backpack replacement" | Fletching/production |

They were left alone on purpose: repairing another skill's assertion would collide at merge with that skill's branch.
`Native950SkillingAcceptance` does still assert `Native950Firemaking.isSupportedLog` for every `Log` enum row, so all the
new rows are covered there too — that assertion passes before the woodcutting failure aborts the program.

The one stale assertion this skill **does** own was repaired rather than deleted:
`Native950FiremakingTest.bonfireConsumesOneLogAndUsesTheOriginalXpAndSixTickDelay` asserted 6 ticks and the 40-XP
lighting value; it is now `…UsesTheWikiBonfireXpAndCadence`, asserting 11 ticks and the 50-XP bonfire value, with every
other assertion in the program intact.

---

## 10. Remaining gaps

* The permanent bonfire objects are routed but not placed on this map build (§6).
* The bonfire status buff's on-screen timer is unbound (§7.12).
* Bonfire XP between the published level endpoints is interpolated, not retail (§7.1).
* Fire-spirit rewards are a three-entry subset of the retail table, paid to the backpack (§7.6).
* No lighting-failure roll, so every invisible level boost is inert (§7.4).
* Brawling gloves never crumble (§7.9); protean logs remain excluded from the native path (§8).

---

## 11. Verification pass (adversarial review of this branch)

Independent re-fetch of the wiki (fresh `?action=raw` pulls, byte-identical to the cached copies under
`temp/skills4/wiki/firemaking/`) and independent cache probes. Every log row was re-checked against the
`{{Firemaking info}}` box on its own item page plus `Bonfire#Experience`, `Bonfire#Life point boosts` and
`Bonfire#Burning time and speed`; all 25 rows' level, light XP, bonfire XP, cadence, burn time and boost minutes
matched, including the six corrections to `Log.java` (achey boost 6, teak 24, mahogany 42, eucalyptus 48, cursed
magic 60, elder 66 and 434.3/87548) and every `life` tick value (`seconds / 0.6`).

Spot checks that changed something:

| # | Finding | Fix |
|---|---|---|
| V1 | `Brawling gloves (Firemaking)` states the glove buff is applied first and other boosts act on the result, i.e. **multiplicative**; the branch added +50 % into the additive Fired-up sum, giving ×1.52 instead of ×1.53 with a ring of fire. | `Firemaking.increasedExperience` now multiplies (§4.2, §7.9). |
| V2 | The chain is **32** cache records (47685–47716), not 33: 47717 is a same-named item with no production category, which `Native950FiremakingProduction.verifyCacheBindings` already excludes (it asserts `7+7+18`). | Report/audit corrected. |
| V3 | `firemaking-logs-950.tsv` holds **25** rows, not 26 (the acceptance program's own `rows.size()` prints 25). | Report heading corrected. |
| V4 | §7.7 called the incense per-stage tick cost unpublished; every incense `Infobox Recipe` publishes `ticks = 5`, which is exactly `STAGE_TICKS`. | Reclassified from approximation to wiki value. |
| V5 | `Native950Bonfire.MAX_BOOST_MINUTES` comment credited the 72-minute maximum to elder logs (elder is 66; eternal magic is 72). | Comment corrected. |
| V6 | §7.1 called maple, yew **and acadia** "published endpoint pairs". The `Bonfire#Experience` asterisk covers only maple and yew; acadia's pair reconciles two conflicting pages. | §7.1 now says so explicitly, with the corroborating `Module:Skill calc` evidence. |

Confirmed without change: the `ceil((level+1)/2) x 0.1 %` formula and its 5.6 %/750 LP cap (level 99 -> 5.0 %,
level 110 -> 5.6 %, both asserted by the acceptance program); the +1/2/3/4 % group table; the 11/7/6 cadence
(`bonfireinterval` on the Logs/Oak/Willow/Teak pages, `Bonfire`: "6 ticks per log for maple logs and higher");
the repaired unit assertion (`Logs` page publishes `bonfirexp = 50` and `bonfireinterval = {{ticks|11}}`, so the new
11-tick/50-XP values are the wiki's, not merely self-consistent); the Pyrelord model (the page's own worked example —
willow logs give 105 XP with a pyrelord, ring and gloves — is exactly `(90 + 10) x 1.05`); the fire-spirit 1/100 rate,
one-minute lifetime, next-1-to-5-sets +50 % and crystal-tinderbox x5; the coloured-log 50 XP; all 32 incense levels,
XP and ingredients (including Impious 16 Firemaking / 8 Prayer); and every new cache id, name and option by probe.

`Equipment.refreshConfigs`: the added `Math.min(750, …)` sits **inside** the existing `if (player.getLastBonfire() > 0)`
block and wraps only the bonfire addend. The separate `getHpBoostMultiplier()` term below it and the base
`CombatDefinitions.LIFE_B` bonus are untouched, and the wrapped expression is never negative
(`getBonfireBoostMultiplier >= 1`), so no non-Firemaking life-point path can be affected.

Version 5 block: 12 bytes, `long` expiry + two unsigned shorts, appended after the version-4 toolbelt block between
matching comment markers; `decode` guards it with `version >= 5` and versions 1–4 still decode (covered by
`modern947.Native950SkillProgressTest`, 11 tests OK). Out-of-range tenths/minutes, a non-positive expiry and an expiry
further ahead than the longest boost plus an hour all decode as "no boost" rather than refusing the character. The two
`Native950SkillProgressTest` assertions that index backwards from the encoding tail were re-derived by hand and are
correct (`length-25` is the research byte; `length-14/-13` is the toolbelt length short). Thirteen sibling branches also
claim version 5; the shared brief mandates exactly this delimited-block shape for the merge step to consolidate.

Commands re-run after the verification fixes:

```
bash temp/skills4/check-eol.sh firemaking                                 0 rewritten file(s) found
s4_compile firemaking                                                     exit 0
s4_run firemaking com.rs.tools.modern.Native950CachePreflight             PASS
s4_run firemaking ...Native950FiremakingAcceptance                        PASS (7 sections, 3165 ticks, 6804 frames)
s4_test firemaking Native950BonfireTest Native950FiremakingTest           OK (33 tests)
modern947.Native950SkillProgressTest                                      OK (11 tests)
```

Regression sweep against `temp/skills4/baseline-acceptance-batch.json`: `Native950ProductionUiAcceptance`,
`Native950ProductionThirdPassAcceptance` and `Native950CraftingSummoningAcceptance` pass (exit 0, as at the baseline);
`Native950SkillingAcceptance`, `Native950CraftingRoutingAcceptance`, `Native950ProductionAcceptance`,
`Native950ProductionSecondPassAcceptance` and `Native950FishingCookingAcceptance` fail at exactly their documented
baseline assertions (the stale tool-less checks owned by other skills). No regression.

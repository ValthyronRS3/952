# Slayer — fourth-pass implementation (revision 950)

Worktree `temp/skills4/wt/slayer`, branch `skill/slayer`, baseline `c1c2df5`.
Specification: `reports/slayer-audit.md` (24 inaccuracies, 18 missing items, 11 out of reach).
Wiki source of truth: RS3 `https://runescape.wiki`. Cache source of truth: the read-only 950 cache at `cache/`.

---

## 1. What changed, in one paragraph

Slayer tasks are no longer English monster-name lists from the 910 `SlayerTaskData` enum. A task is now a
**950 cache Slayer category** — NPC definition client-script param `50`, named by cache `enum 1563` — so every
creature id the cache puts in a family credits the task. The per-master assignment weights, amounts and
combat/Slayer gates are the retail `Module:Slayer assignments/*` tables; Slayer XP per kill and the Slayer level
gate are each monster's `{{Infobox Monster}}` `slayxp`/`slaylvl`, per NPC id. Thirteen masters are reachable
instead of six, the reward shop's cancel/block/prefer/extend and the level-scaled XP purchase run on the bound
chatbox, and protective and finishing Slayer equipment is enforced. Every cache id the feature reads is
SHA-256 pinned and re-verified by `Native950Slayer.verifyCacheBindings()`.

---

## 2. Sources

### Wiki pages (cached under `temp/skills4/wiki/slayer/`)

`Slayer` · `Slayer Masters` · `Slayer Master` · `Slayer assignment` · `Slayer monsters` · `Slayer points` ·
`Slayer Rewards` · `Template:Slayer Rewards stock` · `Template:Slayer masters table` · `Slayer equipment` ·
`Slayer helmet` · `Enchanted gem` · `Turael` · `Spria` · `Mazchna` · `Vannaka` · `Chaeldar` · `Sumona` ·
`Duradel` · `Lapalok` · `Kuradal` · `Morvran` · `Laniakea` · `Jacquelyn` ·
`Module:Slayer assignments/{Turael, Jacquelyn, Vannaka, The Raptor, Mazchna, Chaeldar, Sumona, Duradel, Kuradal, Morvran, Laniakea, Mandrith}` ·
**303 individual monster pages** fetched in this stage (`{{Infobox Monster}}` only, 8 batched API requests) —
the raw wikitext is under the session scratchpad and the parsed result is committed as
`reports/slayer-audit-evidence/wiki-monster-infoboxes.tsv` (856 npc ids) and `wiki-monster-byname.tsv`.

### Cache evidence (committed under `reports/slayer-audit-evidence/`)

| File | Contents |
| --- | --- |
| `slayer-categories-enum1563.tsv` | cache enum 1563, 181 `categoryId → name` rows |
| `slayer-categories.tsv` | 3265 NPC ids carrying param 50: name, combat level, category, id-validity, native combat admission |
| `masters.tsv` | 25 master candidates with menu options, id-validity and SHA-256 |
| `items.tsv` | 42 Slayer items with their real cache skill requirements and SHA-256 |
| `wiki-monster-infoboxes.tsv` | npcId → wiki name, combat level, life points, `slaylvl`, `slayxp`, `slayercat` |
| `wiki-master-assignments.tsv` | the 12 `Module:Slayer assignments/*` tables, 421 rows |

---

## 3. New files

| Path | Role |
| --- | --- |
| `resources/native950/slayer-assets-950.properties` | 955 SHA-256 cache pins: 915 npc, 38 item, 2 enum (1537, 1563) |
| `resources/native950/slayer-categories-950.tsv` | cache enum 1563, `categoryId → name` (181 rows) |
| `resources/native950/slayer-monsters-950.tsv` | `npcId, cacheName, categoryId, slayerLevel, baseXpTimes10, xpSource` (900 rows; `baseXpTimes10/10.0` is the base XP, kept fractional) |
| `resources/native950/slayer-assignments-950.tsv` | `masterNpcId, categoryId, categoryName, weight, min, max, combatReq, slayerReq, questGated` (505 rows) |
| `resources/native950/slayer-masters-950.tsv` | 15 masters: requirements, points, retail map pin, spawn and enabled flags |
| `resources/native950/slayer-gear-950.tsv` | 20 rows: protective and finishing items per category, with the refusal message |
| `game/com/rs/game/player/client/Native950SlayerAssets.java` | pin loader (`verified`/`verifyAll`/`firstUnverified`) and the bounds-validated table reader |
| `game/com/rs/game/player/client/Native950SlayerProgress.java` | the Slayer half of the version-5 save block (bounded validation) |
| `tools/build_slayer_tables.py` | regenerates the four data TSVs from the committed evidence |
| `tools/SlayerPinGenerator.java` | regenerates the pin properties file from those TSVs |
| `tools/wiki_monster_fetch.py`, `tools/wiki_monster_parse.py`, `tools/parse_assignments.py` | the wiki fetch/parse used to build the evidence |

---

## 4. Inaccuracies fixed (audit table A)

| # | Fix | Evidence per value |
| --- | --- | --- |
| A1 | **Slayer XP per kill** is now `slayer-monsters-950.tsv` `baseXpTimes10/10.0`, passed unchanged (and unrounded — the wiki values are tenths) to `Skills.addXp`, instead of `engineHp/10`. Banshee 1612 = 29.2 (was 13), Turoth 1623 = 70.8, Gargoyle 1610 = 197.4 (was 67), Jelly 1637 = 93.2, Abyssal demon 1615 = 277.2, Dark beast 2783 = 295.6, Chicken 41 = 19.4 (was 3) | RS3 `{{Infobox Monster}}` `slayxp` per NPC id. NB the audit quoted Turoth as 52 — that is the level-60 variant (ids 1627/1628); id 1623 is the level-68 male at 70.8, so the per-id table is finer than the audit's family value |
| A2–A5 | `SlayerMasterData` Mazchna combat 20→**50**, points 2→**4**; Vannaka combat 40→**30**, points 4→**2** | `Template:Slayer masters table`, `Slayer points` |
| A6 | `SlayerMasterData.get50thTaskPoints()` `pointsPerTask×25` → **×15** | `Slayer points` |
| A7–A10 | Every master's task list is the retail module verbatim: Turael **7**, Vannaka **26**, Mazchna **37**, Chaeldar **35**, Sumona **46**, Duradel **41**, Kuradal **61**, Morvran **51**, Laniakea **55**, Mandrith **19** rows (Spria/Achtryn/Lapalok share their master's module) | `Module:Slayer assignments/*`; row counts match the audit exactly (Kuradal is 61 not 62 because the module's `Volcanic creatures` row has `weight = 0`) |
| A11, A12 | Slayer level requirement is now per NPC id from the wiki, with the original `Combat.getSlayerLevelForNPC` switch kept only as a **floor** so no earlier gate can loosen. Banshee 1612 = 15, Basilisk 1616 = 40, Cockatrice 1620 = 25, Desert lizard 2804 = 22, Dust devil 1624 = 65, Kurask 1608 = 70, Gargoyle 1610 = 75, Spiritual ranger 6276 = 63, Nechryael 1613 = 80 — all previously **0** | `{{Infobox Monster}}` `slaylvl`. `content/.../content/Combat.java` was **not** edited (shared file) |
| A13 | All 11 dead aliases are gone with the name matcher. `Swarming turoth` 1611, `Turoth` 1623/1626/1627/1628/1629/1630 and `Mightiest turoth` 7800 all carry cache category 36 and credit a Turoth task | NPC param 50 sweep, `slayer-categories.tsv` |
| A14 | Slayer XP purchase: the level-35 gate is **removed** and the reward is the published level table — 250 at 1–6, 290 at 7, 357 at 8, 1,076 at 15, 5,964 at 30, 9,026 at 34, 10,000 from 35 | `Slayer Rewards` § Slayer XP reward breakdown |
| A15 | Points cap **64,000**, applied at award time so a task completed at 63,999 still pays in full | `Slayer points` |
| A16 | Accepting a Turael/Spria replacement resets the streak to 0 | `Slayer Masters` Turael/Spria, `Slayer points` |
| A17, A23 | New spawn rows: Turael 8461 @ `2890,3548,0` (Burthorpe), Mazchna 8464 @ `3512,3509,0` (Canifis), Chaeldar 1598 @ `2444,4431,0` (Zanaris), Laniakea 26558 @ `3924,4274,0` (Anachronia). The dev Turael row at `3219,3258,0` is kept so `;;nxt slayer` and the acceptance program still work | `Template:Slayer masters table` map pins; `data/npcs/spawns.json` **appended only** |
| A18 | Morvran: a ground-level row at `2194,3327,0` is appended. The pre-existing plane-1 row is left untouched (shared data, other branches read it) | `Morvran` |
| A20 | Task text is the cache family name from enum 1563 (`Kal'gerion demons`, `TzHaar`, `Rockslugs`, `Abyssal Demons`), not a lower-cased enum constant | enum 1563 |
| A21 | `baselineTask()` is **deleted**. Banshees, Basilisks, Cockatrice, Desert lizards, Dust devils, Gargoyles, Harpie bug swarms, Kurask, Turoth, Rockslugs, Gelatinous abominations and the rest are ordinary assignments again; what a family needs is now expressed as data (`slayer-gear-950.tsv`), not a hard-coded exclusion switch | `Slayer assignment` |
| A22 | Master roster is **13 enabled**: Turael 8461, Spria 8462, Vannaka 1597, Mazchna 8464, Achtryn 8465, Chaeldar 1598, Sumona 7780, Duradel 8466, Lapalok 8467, Kuradal 9085, Morvran 20112, Laniakea 26558, Mandrith 6537. All 13 re-decode and verify against the cache in the acceptance run | `masters.tsv`, `Template:Slayer masters table` |
| A24 | 955 SHA-256 pins, all re-hashed by `Native950Slayer.verifyCacheBindings()` (called from `Native950CachePreflight`) and by the acceptance program | `slayer-assets-950.properties`; Turael 8461 `d0410b02…` and Earmuffs 4166 `5ea18272…` match the audit's `masters.tsv`/`items.tsv` byte for byte |

**Not fixed: A19** (kill credit). Retail gives ordinary-monster credit to the player who tagged first; the native
melee death path hands over the damage-credit winner and changing that is combat's owner, not Slayer's.

---

## 5. Missing content implemented (audit table B)

| # | Implemented |
| --- | --- |
| B1 | 505 retail assignment rows across 13 enabled masters (+2 disabled), each with weight, min/max, combat and Slayer requirements and a quest-gate flag |
| B2 | 900-row per-NPC-id Slayer XP table (`baseXpTimes10`) |
| B3 | Per-NPC-id Slayer level table, replacing the 22-id switch and the one-level-per-family approximation |
| B4 | Cache-authoritative grouping: `Native950SlayerAssets.categoryOf(npcId, definition)` prefers the live definition's param 50 and falls back to the table |
| B5 | Spria 8462, Achtryn 8465, Lapalok 8467, Laniakea 26558 and Mandrith 6537 are live masters |
| B6 | Four new master spawn rows plus the Morvran ground-level row (see A17/A18/A23) |
| B7 | The 12 wrongly suppressed families are assignable again (A21) |
| B8 | Reward shop on the bound chatbox: **Block 100**, **Prefer 100**, **Extend 30 (+20 % of the initial amount, once)**, Cancel 30, each behind its own confirm page. 8 slots each |
| B9 | Turael/Spria free replacement, refused when the novice master assigns that family himself, and resetting the streak |
| B10 | Level-scaled XP purchase (A14) |
| B11 | Enchanted gem 4155 `Kills-left`/`Activate` and Ring of slaying 13281 `Kills-left` report the task through the existing `Native950Interactions.backpack` route |
| B12 | Protective gear enforced in `attackRefusal`: Earmuffs 4166 (Banshees), Nose peg 4168 (Aberrant spectres), Face mask 4164 (Dust devils), Spiny helmet 4551 (Wall beasts), Witchwood icon 8923 (Cave horrors) — each with Slayer helmet 13263 / Masked earmuffs 13277 as the retail substitute — plus Mirror shield 4156 (Basilisks, Cockatrice, **no** helmet substitute), Slayer gloves 6720 (Fever spiders), Insulated boots 7159 (Killerwatts), Lit bug lantern 7053 (Harpie bug swarms), Spiked gauntlets 23035 (Gelatinous abominations), Slayer bell 10952 (Molanisks), Crystal chime 11749/32644 (Warped tortoises/terrorbirds), and leaf-bladed spear 4158 / sword 13290 / broad arrows 4160 / broad-tipped bolts 13280 for Turoth and Kurask |
| B13 | Finishing items required at the killing blow: Rock hammer 4162 (Gargoyles), Ice cooler 6696 / Ice shaker 34961 (Desert lizards), Bag of salt 4161 / Salt shaker 34960 (Rockslugs), Fungicide spray 7421–7431 / Fungicide shaker 34962 (Mutated zygomites). Worn, carried or on the tool belt all count |
| B14 | `;;nxt slayer <master>` teleports to any master's retail map pin, listing the known names on a miss; plain `;;nxt slayer` keeps the old dev tile |
| B16 | Slayer substitutes now carry their own reduced XP for free, because XP is per NPC id (e.g. Baby blue dragon 52 and Blue dragon differ in the table) |

**Deferred: B15** (Edimmu is the only task-only creature; it has no melee combat profile in this world, so the
flag would be unreachable). **B17** (boss substitutions) and **B18** (overlay) remain as the audit filed them.

---

## 6. Approximations and local deviations, stated plainly

1. **106 of the 900 monster rows have no documented Slayer XP** and award **0** (`xpSource` `none` 59,
   `category-min` 42, plus 5 rows whose infobox names the id and states `slayxp = 0` outright, e.g. TzHaar-Hur
   7767–7769). The wiki simply leaves `slayxp`
   blank for the rest (goblins are the largest group, 26 spawned ids). Of those, only **4 spawned ids sit in a
   category an *enabled* master can assign** — TzHaar-Hur ×2 (cat 101), Gorad (20), Cerberus (22);
   other ids in those same families do have XP. Goblins (category 2) is only on Jacquelyn's list, and Jacquelyn is
   disabled, so no enabled master can assign a family whose whole roster lacks XP. The kill still counts toward the
   task; only the XP is zero.
2. **XP provenance is recorded per row** in the `xpSource` column: `wiki-id` 579 (exact NPC-id match),
   `wiki-name-level` 50 (same wiki name and combat level), `wiki-variant-clN` 170 (**approximation** — the nearest
   documented variant on the same wiki page, its combat level named in the column), `none`/`category-min` the rest.
   Of the 170 approximated rows only 57 belong to a creature that is both spawned and assignable, and none of those
   57 takes its value from a variant more than **two** combat levels stronger than the cache creature, so the
   fallback never inflates the XP of anything a player can reach; the large gaps are all under-awards
   (Ice warrior 10235 cache cl138 takes the cl40 variant's 25.8, Zombie 26162–26166 cache cl108 take 8.0).
3. **91 rows take their Slayer level from the minimum documented level in their own category** (marked
   `category-min`) because the wiki documents no `slaylvl` for that particular id. The minimum is deliberate: it
   can never over-gate a creature relative to what the wiki actually states.
4. **Block/prefer slots are fixed at 8.** Retail grants one per 50 quest points to 400; there is no quest-point
   source in the native layer (audit C6).
5. **Extend's "you cannot extend a task identical to an extended previous task" rule is not modelled** — only the
   once-per-task limit is.
6. **Finishing items are enforced as a refusal at the moment of death**, not as retail's "crippled at low HP until
   you use item X". The kill is not credited and the player is told which item is missing. Implementing the crippled
   state needs a hold-at-1-HP hook in `Native950MeleeCombat`'s damage path, which is combat's file.
7. **Protective gear is checked as worn, carried or belted.** Retail requires several of these worn; accepting a
   carried copy is more permissive, and is called out here rather than silently.
8. **Turoth and Kurask are refused outright without a leaf-bladed weapon or broad ammunition.** Retail lets the
   attack start and deals no damage; refusing the attack with the reason is the bounded equivalent on this engine.
9. **Jacquelyn 27734 and The Raptor 13955 ship disabled.** Jacquelyn is refused by `Native950IdValidity`
   ("unverified legacy NPC identity", audit C3) and The Raptor's cache definition has only a `Talk to` option, so no
   master interaction can be routed to him. Both rows are carried in the TSV, validated, and never offer a task.
10. **Kuradal has no retail map pin** in the masters TSV (`0,0`) because the wiki gives her position in Ancient
    Cavern map-square coordinates (`mapID 36, 138, 64`), not world coordinates. Her four existing `spawns.json`
    rows are untouched; `;;nxt slayer kuradal` reports that no pin is known.
11. **The Slayer Rewards interface is still unbound** (audit C1/C2). Everything in the shop runs through the
    chatbox option pages on interfaces 1186/1188. No overlay, no block/prefer list widget.
12. **The enchanted gem's equipment-slot `Operate`/`Kills-left` options are not routed** — only the inventory
    options are, through the already bound backpack path.
13. **Morvran's plane-1 spawn row is left in place** alongside the new plane-0 row rather than edited, because
    `data/npcs/spawns.json` is shared with 25 other branches.
14. `content/.../content/SlayerTask.java`, `actions/slayer/Slayer.java`, `SlayerHelmet*.java`, the 16 legacy
    special-mechanic NPC classes and `CooperativeSlayer` remain unreachable from the native layer, exactly as the
    audit found them. `SlayerTaskData`/`TaskSet` still compile for the legacy 910 manager but the native path no
    longer reads them.

### Reachability today

159 categories are assignable by at least one master; **76** of them have a spawned, melee-admitted creature in
this world. Playable rows per master right now: Turael 5/7 · Spria 5/7 · Vannaka 17/26 · Mazchna 24/37 ·
Achtryn 24/37 · Chaeldar 22/35 · Sumona 28/46 · Duradel 19/41 · Lapalok 19/41 · Kuradal 25/61 · Morvran 19/51 ·
Laniakea 18/55 · Mandrith 4/19. The population gate (`Native950Slayer.populatedCategories`) is what makes
importing the complete retail tables safe: a master only rolls what the world can actually supply at the player's
Slayer level.

---

## 7. Persistence

**Settings section (schema 3, unchanged key set, six keys).** `slayerTask` now holds the **cache category id**
(1..65535) instead of a `String.hashCode` of an enum name; `slayerRemaining`, `slayerMaster` (master NPC id),
`slayerCompleted`, `slayerStreak`, `slayerPoints` are unchanged. An old save carrying a hash code is not a valid
category id, so the active tuple clears together and the counters survive — covered by a unit test.
Validation on restore: the master must be a known **enabled** master, the category must be a row in *that*
master's table, and the count must be `1 ≤ n ≤ min(10000, maxAmount + 20 %)`. Points are clamped to 64,000 and
`streak ≤ completed`.

**Skill-progress section: version 4 → 5.** `Native950SkillProgress.encode()` now writes `5` and appends one block
at the very end; `decode()` accepts versions 1–5 and reads the block only when `version >= 5`, so every older
payload still loads with empty lists. Exact bytes appended, in order:

| Bytes | Field | Bounds |
| --- | --- | --- |
| 1 | blocked count | `≤ 8`, else `IOException` |
| 2 × count | blocked category ids (unsigned short) | must exist in enum 1563, else dropped |
| 1 | preferred count | `≤ 8` |
| 2 × count | preferred category ids (unsigned short) | must exist in enum 1563, else dropped |
| 2 | initial assignment amount (unsigned short) | `≤ 10000`, else `IllegalArgumentException` |
| 1 | extended flag | `0` or `1`, else `IOException` |

Maximum added size: 1 + 16 + 1 + 16 + 2 + 1 = **37 bytes**, well inside `MAX_BYTES` 12288. `capture`/`restore`
route through `Native950SlayerProgress`, which drops unknown or duplicate ids rather than accepting them. The
settings section is restored before the skill-progress section (`Native950PlayerBinder` lines 73–74), so the
initial-amount and extend flags are applied to an already-restored task. No player file was written or migrated.

---

## 8. Commands run and results

```
source <project>/temp/skills4/tools.sh

python tools/wiki_monster_fetch.py <names> <raw> <out>   # 303 monster pages, 8 API batches
python tools/wiki_monster_parse.py <raw> <out>           # ids: 856, name+level pairs: 314
python tools/parse_assignments.py <wiki> <enum> <out>    # rows: 421, 1 unmatched name ("Rock slugs" -> Rockslugs 51)
python tools/build_slayer_tables.py
    -> slayer-monsters-950.tsv 900 rows {wiki-id 572, wiki-variant 171, wiki-name-level 50, none 65, category-min 42}
    -> slayer-categories-950.tsv 181 · slayer-assignments-950.tsv 505 · slayer-masters-950.tsv 15 · slayer-gear-950.tsv 20
s4_probe slayer tools/SlayerPinGenerator.java SlayerPinGenerator <worktree>
    -> 955 pins (915 npc, 38 item, 2 enum); unavailable=0

s4_compile slayer                                   # exit 0, no errors
s4_test slayer Native950SlayerTest                  # OK (18 tests)
s4_run slayer com.rs.game.player.client.Native950SlayerAcceptance
    -> PASS: actual950 Slayer pins, retail master/assignment tables, category-credited kills with wiki XP,
       level and protective-gear gates, reward-shop cancel/block/prefer/extend, level-scaled XP purchase and
       isolated save restore; 68 combat ticks, 203 encrypted native frames, 3 Slayer stat updates
s4_run slayer com.rs.tools.modern.Native950CachePreflight        # PASS
```

Regression runs (all exit 0, all `PASS`), chosen for the shared files this branch touched
(`Native950SkillProgress`, `Native950Interactions`, `Native950DevelopmentCommands`, `data/npcs/spawns.json`):

```
Native950FarmingConstructionAcceptance   PASS   36 crops, 45 flatpacks, 4287 ticks, 5265 checks
Native950ToolbeltAcceptance              PASS   58 cache transaction/UI checks
Native950DungeoneeringAcceptance         PASS   16 frozen room chunks
Native950InventionArchaeologyAcceptance  PASS   three cache restoration recipes
Native950MeleeAcceptance                 PASS   six cache NPC profiles, hitmarks/bars
Native950NpcSkillsAcceptance             PASS   194 source rows, 180 clear spawns
Native950BankAcceptance                  PASS
Native950DiagnosticSpawnsAcceptance      PASS
```

Slayer owns none of the seven known-stale toolbelt-related acceptance programs listed in the brief, so no stale
assertion needed repair here.

### What the acceptance program asserts

Pins (`verifyAll`, `firstUnverified`, and that an unpinned id never verifies) · enum 1563 = 181 entries with
`38 = Banshees` · NPC param 50 read live from the cache for Banshee 1612 → 38, Chicken 41 → 5, and Man 1 → none ·
the wiki XP/level for Banshee (29/15), Gargoyle (197/75), Chicken (19) · all 13 enabled masters re-decode and
verify · Turael assigns Birds with a retail 10–20 count and records the initial amount · a credited chicken kill
decrements exactly once, awards at least the wiki base XP, is **not** engine HP/10, and emits exactly one
decrypted `UPDATE_STAT` Slayer frame · respawn does not repeat the reward · the task survives a save/restore ·
the last kill completes once and Turael pays no points and no streak · Banshee refused below Slayer 15, then
refused for missing earmuffs, then allowed with earmuffs and allowed again with a Slayer helmet · Gargoyle
refused below 75, then refused at the killing blow without a rock hammer and allowed with one · a gear-refused
Banshee kill credits nothing · Cancel/Block/Prefer/Extend/XP each charge **only** on the confirming option and
never on the decline · Extend adds exactly 20 % once · a level-1 XP purchase pays 250, not 10,000 · a Turael
replacement changes the family and resets the streak · the block and prefer lists survive a full save round-trip ·
the enchanted gem and ring of slaying item options are routed.

**A real bug was found and fixed by this program:** the confirm pages evaluated the reward-shop action before
inspecting the chosen option, so declining a purchase still spent the points
(`Native950SlayerDialogue.run` — commit `9ec05f0`).

---

## 9. Wiring (shared files touched, minimally)

| File | Edit |
| --- | --- |
| `Native950Interactions.java` | one new branch in `backpack(...)`: `Native950Slayer.handlesItem(id, option)` → `Native950Slayer.item(...)`. The existing NPC-option routes are unchanged |
| `Native950SkillProgress.java` | four fields, one delegating constructor, the version-5 append/read block and a bounded `categories(...)` reader |
| `Native950DevelopmentCommands.java` | one dispatch line plus the `slayerMaster(...)` helper for `;;nxt slayer <master>` |
| `data/npcs/spawns.json` | five appended rows (Turael Burthorpe, Mazchna, Chaeldar, Laniakea, Morvran ground level). No existing row changed |
| `content/.../actions/slayer/SlayerMasterData.java` | Mazchna and Vannaka requirement/point corrections and the 50th-task formula (Slayer-owned file) |
| `Native950MeleeCombat.java`, `Native950SkillNpcPopulation.java`, `Native950CachePreflight.java` | **unchanged** — the existing `onDeath`, `attackRefusal`, `masterCandidate`/`verifiedMaster` and `verifyCacheBindings()` hooks kept their signatures |

---

## 10. Remaining gaps

Everything in audit table **C** stands unchanged: no Slayer Rewards interface binding (C1), no overlay or
block/prefer widget (C2), Jacquelyn's identity is not in `Native950IdValidity` (C3), `Native950NpcCombatCatalog`
still admits melee only so roughly 60 % of high-level families cannot be fought (C4), ~40 wiki families have no
world spawn (C5), no quest system and therefore no Smoking Kills half-points rule or quest gates (C6 — the
`questGated` column is carried in the data and ignored at runtime), no Sunken Pyramid/Codex/Ushabti (C7), no
co-op or D&D Slayer (C8), no helmet crafting or reward-shop "Learn" tab (C9), no Slayer cape teleports (C10), and
the 99–120 band is still C4/C5 material (C11). Plus A19 (first-tag credit) and B15/B17/B18 from §5–6 above.

---

## 11. Adversarial verification pass (independent re-derivation and fixes)

Everything below was re-derived from freshly fetched wiki pages and from the read-only cache, not from the
evidence this branch had already committed.

### What was re-checked and held

| Check | Method | Result |
| --- | --- | --- |
| enum 1563 | decoded live from cache index 17/1563 by an independent probe and compared entry by entry with `slayer-categories-950.tsv` | 181/181 identical |
| every monster row's family | NPC definition param 50 read live for all 900 ids | 900/900 match the table; 0 missing param 50; 0 cache-name mismatches |
| all 955 pins | re-hashed against the running cache | 955/955 match |
| all 505 assignment rows | `Module:Slayer assignments/*` re-fetched for all 12 modules and re-parsed independently (weight, min, max, combat, Slayer) | 0 mismatches, 0 missing, 0 extra; the only dropped wiki row is Kuradal's `Volcanic creatures` (`weight = 0`) |
| every monster XP/level | all 301 monster pages re-fetched and re-parsed with a comment/ref-tolerant parser; 651 of the 900 ids are named directly by an infobox | 0 Slayer-level disagreements; 7 XP disagreements, all fixed below |
| master requirements and point rates | `Slayer Masters` bullets per master | 13/13 correct (Vannaka 2/10/30, Mazchna 4/20/60, Chaeldar 10/50/150, Sumona 12/60/180, Duradel 15/75/225, Kuradal 18/90/270, Morvran 20/100/300, Laniakea and Mandrith 22/110/330, Turael/Spria 0). The `#expr` average line on the Vannaka section (`2*45 + 5*4 + 15`) contradicts that section's own bullets; the bullets were taken as authoritative |
| Slayer XP purchase table | `Slayer Rewards` § Slayer XP reward breakdown, all 35 rows | 35/35 identical |
| shop prices and rules | `Template:Slayer Rewards stock` | Cancel 30, Block 100, Prefer 100, Extend 30 (+20 % of the initial amount), 8 slots, 64,000 point cap with the "63,999 still pays in full" rule — all correct. The prefer implementation matches the cited Mod Rowley rule (a silent second roll, biased to the first) exactly |
| old-save migration | every `SlayerTaskData` name's `hashCode() & MAX_VALUE` computed; the smallest is 2,031,358 | no legacy task code can collide with a category id (1..65535), so an old save always clears the task and keeps master, completed, streak and points |
| `data/npcs/spawns.json` | parsed and diffed | append-only: 5 new rows, no existing row edited, no duplicate row for the same id and tile. Mazchna's new tile `3512,3509,0` also carries legacy row `npc 8482` (the 910-era Mazchna id, unnamed in the 950 cache and therefore not spawned by the skill-population path); the engine stacks NPCs on a tile by design |
| version-5 block | bounds re-read; versions 1–4 still decode (covered by `Native950SkillProgressTest`) | out-of-range values raise `IllegalArgumentException`, which `Native950SaveStore.decode` already converts to `IOException`, so a corrupt payload is rejected, not loaded |
| point spending | every call path traced | `State.spend` is reachable only from cancel/block/prefer/extend/XP, each only from its own confirm page, and each checks affordability before debiting |

### Defects found and fixed in this pass

1. **`tools/wiki_monster_parse.py` silently dropped infobox numbers that carry an HTML comment**
   (`|slayxp = 52<!--Slayer XP based on 1 kill; can be +/- 0.9 -->`). Seven table rows were wrong:
   Duke 1442, Oipuis 1443, Ouhai 1445, Uodai 1446 and Padulah 1447 awarded **0** instead of 52, Uyoro 1444
   awarded 0 instead of 53, and Monkey Guard 1460 took the level-89 variant's 85 instead of its own 81.
   The parser now strips comments and `<ref>`s, the evidence tables carry the real values and
   `tools/build_slayer_tables.py` regenerates exactly those seven rows and nothing else.
2. **Slayer XP was truncated to whole numbers.** `baseXp()` returned `baseXpTimes10 / 10`, so every kill lost up
   to 0.9 base XP (Crawling hand 7.6 paid 7, −7.9 %). `Skills.addXp` takes a `double` and every other native
   skill passes fractional base XP, so `Monster.baseXp()`, `Native950SlayerAssets.baseXp`, `State.killed` and
   `Kill.baseXp` are now `double` and the wiki value reaches `addXp` unrounded.
3. **`tests/modern947/Native950CombatSecondPassTest` no longer compiled** — it called the removed
   `Native950Slayer.code(SlayerTaskData)` and `taskPoints(SlayerMasterData, int)`. Rebuilt against the category
   id and the `slayer-masters-950.tsv` row; every original assertion is kept.
4. **`tests/modern947/Native950SkillNpcPopulationTest` failed** (`expected:<37> but was:<42>`): it counted
   admitted master ids as `SlayerMasterData.values().length`, but the roster is now the 13 enabled TSV rows.
   The expectation is derived from the enabled master count instead of a constant.
5. **`tests/modern947/Native950SkillProgressTest` failed twice** because it poked the encoded payload at
   `bytes.length - 13` / `bytes.length - 2`, which the appended version-5 block moved. Both now index from a
   computed version-3 tail offset, so a later version appending another block cannot break them again.
6. `;;nxt slayer <master>` teleported without the `World.canMoveNPC` blocked-destination check the neighbouring
   `move(...)` helper performs; it now refuses a blocked tile with the same message.

### Known deviations left in place (not defects, but not retail either)

- Mandrith ignores the block and prefer lists in retail (`Slayer Masters`); here the blocked set filters his
  table too.
- The `questGated` column is set for any `reqs.other` entry, which on a few rows is the members icon rather than
  a quest (Turael's Cave bugs). The column is carried in the data and ignored at runtime, so nothing reads it.
- Vannaka's row in `slayer-masters-950.tsv` carries his existing `spawns.json` tile (`3146,9913`), not the wiki
  map pin; `addSpawn` is 0 for him so no row is added either way.

### Commands re-run in this pass

```
bash temp/skills4/check-eol.sh slayer                      -> 0 rewritten file(s) found
s4_compile slayer                                          -> exit 0, no output
s4_test slayer Native950SlayerTest Native950CombatSecondPassTest Native950SkillNpcPopulationTest -> OK (28 tests)
full tests/ sweep (138 JUnit classes)                      -> OK (1279 tests)
s4_run slayer com.rs.game.player.client.Native950SlayerAcceptance   -> PASS
s4_run slayer com.rs.tools.modern.Native950CachePreflight           -> PASS
Native950FarmingConstructionAcceptance / ToolbeltAcceptance / DungeoneeringAcceptance /
InventionArchaeologyAcceptance / MeleeAcceptance / NpcSkillsAcceptance / BankAcceptance /
DiagnosticSpawnsAcceptance                                          -> all PASS
```

`modern947.Native950ClassScanTest` fails in the sweep (`duplicate class from the directory and jar passes:
com.rs.game.npc.combat.impl.AbbysalTitanCombat`) on the baseline classes too: it is an artefact of the
`s4_*` classpath carrying both the compiled tree and the runtime jars, not of this branch.

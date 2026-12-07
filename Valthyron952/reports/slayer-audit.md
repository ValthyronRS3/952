# Slayer — fourth-pass gap audit (revision 950)

Audit stage only: no gameplay changes. Worktree `temp/skills4/wt/slayer`, branch `skill/slayer`, baseline `c1c2df5`.
Wiki source of truth: RS3 `https://runescape.wiki`. Cache source of truth: the read-only 950 cache at `cache/`.

Commands used (Git Bash, after `source temp/skills4/tools.sh`):

```
s4_compile slayer                                   # exit 0, no errors
s4_probe slayer tools/SlayerParamProbe.java   SlayerParamProbe   <ids>
s4_probe slayer tools/SlayerCatalogProbe.java SlayerCatalogProbe 32800 <out.tsv>   # 3265 rows
s4_probe slayer tools/SlayerStringScanProbe.java SlayerStringScanProbe 17 "Aberrant spectres" 8
s4_probe slayer tools/SlayerAuditProbe.java   SlayerAuditProbe   <master-ids.txt> <out.tsv>
s4_probe slayer tools/SlayerItemProbe.java    SlayerItemProbe    <out.tsv>
python tools/alias_check.py ; python tools/family_status.py
python tools/cache950.py enum 1563
```

Derived evidence committed under `reports/slayer-audit-evidence/`:

| File | Contents |
| --- | --- |
| `slayer-categories-enum1563.tsv` | The 181-entry 950 cache Slayer-category table (enum 1563), `categoryId → name` |
| `slayer-categories.tsv` | Every NPC id in the cache that carries a Slayer category (3265 rows): name, combat level, category (param 50), style (param 26), id-validity, native combat admission + refusal reason, engine HP |
| `masters.tsv` | 25 Slayer-master candidate NPC ids: name, menu options, id-validity, SHA-256 of the raw definition (ready to paste as pins) |
| `items.tsv` | 42 Slayer items: equip slot, real cache skill/level requirements, inventory + equipment options, SHA-256 |
| `wiki-slayer-monsters.tsv` | The RS3 `Slayer monsters` table parsed: monster, Slayer level, required item, combat level, life points, **Slayer XP**, weakness, location |
| `master-family-status.txt` | Every wiki master × every wiki task family, with weight/min/max/requirements and whether the family is playable in this world today (and why not) |
| `family-status.txt` | Every `SlayerTaskData` family classified: assignable today / suppressed by `baselineTask()` / no live NPC |
| `name-mismatches.txt` | `SlayerTaskData` monster aliases that match no 950 cache NPC name |

---

## 1. What is implemented today (exhaustive)

### 1.1 Owned classes

| File | Role |
| --- | --- |
| `game/com/rs/game/player/client/Native950Slayer.java` (320 lines) | The whole native Slayer feature: master verification, eligibility, weighted assignment, kill credit, XP award, points, paid cancel, paid XP purchase, attack gate, `State` persistence |
| `game/com/rs/game/player/client/Native950SlayerDialogue.java` (41) | Master conversation on the already-bound chatbox interfaces 1186 (message) / 1188 (options) |
| `game/com/rs/game/player/client/Native950SlayerAcceptance.java` (205) | Real-cache acceptance program (Turael identity, assignment, credited kill, respawn, completion, paid cancel, paid XP, save round-trip, decrypted `UPDATE_STAT` frames) |
| `tests/modern947/Native950SlayerTest.java` (182, 12 `@Test`) | Weighted selection, count bounds, requirement gates, population gates, reroll refusal, alias matching, XP units, point milestones, overflow, invalid save tuples, stable task codes, binder/store round-trip |
| `content/com/rs/game/player/actions/slayer/SlayerMasterData.java` | 8 masters (byte-identical to the 910 file) |
| `content/com/rs/game/player/actions/slayer/SlayerTaskData.java` | 135 task families, 335 monster-name aliases, per-master `TaskSet` weight/min/max, one `slayerRequirement` per family, one tip string |
| `content/com/rs/game/player/actions/slayer/TaskSet.java` | `(master, weight, minAmount, maxAmount)` |

### 1.2 Wiring

- `Native950Interactions.java:883` — the NPC menu-option router admits `Native950Slayer.handles(npc,option)`.
- `Native950Interactions.java:934–936` — after route arrival/controller checks, `Native950Slayer.interact(player,npc,option)`.
- `Native950MeleeCombat.java:45` — `death(npc,player)` calls `Native950Slayer.onDeath(player,npc)` once per committed death, after loot.
- `Native950MeleeCombat.java:102` and `:230` — `Native950Slayer.attackRefusal(player,npc)` gates attack start and re-target.
- `Native950SkillNpcPopulation.java:10,17` — `masterCandidate(id)` / `verifiedMaster(id,def)` let master rows spawn even outside a whole-region scope.
- `com/rs/tools/modern/Native950CachePreflight.java:51` — `Native950Slayer.verifyCacheBindings()` (masters only).
- `Native950DevelopmentCommands.java:85` — `;;nxt slayer` teleports to `3218,3258,0` (beside the dev Turael).
- `data/npcs/spawns.json` line 2 — one hand-added row: `npc 8461 (Turael) @ 3219,3258,0, canMove=false`.

### 1.3 Exact supported mechanics

| Mechanic | Current implementation |
| --- | --- |
| Master identity | `verifiedMaster`: id-safe, decodable, no `transformTo`, has models, size 1..255, cache name equals the enum name, **no** `Attack` option, and has a `Talk to`/`Talk-to`/`Get task`/`Get-task`/`Assignment` option |
| Master interaction | Options `Talk to`, `Get task`, `Assignment`, `Rewards`; requires same plane and `withinDistance(npc,3)` |
| Dialogue | Root: *I need an assignment* / *How is my task progressing?* / *Rewards and task management* / *Nothing, thanks*. Rewards page: *Cancel current task (30 points)* → confirm; *Buy 10,000 Slayer XP (400 points; level 35)* → confirm |
| Assignment eligibility | `baselineTask(task)` must be true (37 families hard-excluded), master `TaskSet` weight > 0, `1 ≤ min ≤ max ≤ 10000`, player Slayer ≥ family `slayerRequirement`, player Slayer ≥ master `slayerReq`, combat (with summoning) ≥ master `combatReq`, Morvran additionally needs Prifddinas access, **and** at least one alias name must match a currently spawned NPC that holds a native melee combat profile whose `requiredLevel` ≤ the player's Slayer level |
| Weighted roll | Sum of eligible `TaskSet.weight`, uniform roll, linear scan; amount = `min + rand(max-min+1)` |
| Reroll | Refused while a task is active (any master) |
| Kill credit | Damage-credit winner of the native melee death; requires live registered NPC, matching combat profile, `attackRefusal == null`, player Slayer ≥ family requirement, and an **exact case-insensitive** alias match on the cache name |
| Slayer XP per kill | `profile.hp / 10` (integer engine HP from `data/npcs/combatDefs.json`), passed to `Skills.addXp(Skills.SLAYER, …)` |
| Progress messages | On remaining == 1, == 5, or a multiple of 10 |
| Completion | `completed++`; for non-Turael masters `streak++` then `taskPoints(master,streak)` = `pointsPerTask × (streak%50==0 ? 15 : streak%10==0 ? 5 : 1)`, and **0 while `streak < 5`** |
| Paid cancel | 30 points, clears the task, preserves streak and completed count |
| Paid XP | 400 points, requires Slayer level 35, always awards a flat 10,000 base XP, blocked at `Native950Save.MAX_XP` |
| Attack gate | `requiredLevel(npcId,name)` = `max(1, Combat.getSlayerLevelForNPC(npcId), max family slayerRequirement over every family listing that exact name)` |
| `Combat.getSlayerLevelForNPC` | A 22-id hardcoded switch (`content/.../content/Combat.java:81–124`): 1610→75, 14700→82, 17144..17150→81, 1615→85, 14688→88, 2783/19109→90, 18621/18622→92, 9463→93, 24170/14696/14698→95, 24171→98, 24172→101, 6221/6231/6257/6278→83; everything else → 0 |
| Persistence | Six settings keys in the existing schema-3 settings section: `slayerTask` (positive `String.hashCode` of the enum name), `slayerRemaining`, `slayerMaster` (master NPC id), `slayerCompleted`, `slayerStreak`, `slayerPoints`. Invalid tuples clear together; counters are clamped non-negative and `streak ≤ completed` |
| Cache pins | **None.** `verifyCacheBindings()` only re-decodes the 8 master NPC definitions and checks `Native950IdValidity`. There is no `resources/native950/slayer-*.properties`, no SHA-256 pin, no TSV |

### 1.4 Present but NOT reachable from the native layer

`content/.../content/SlayerTask.java` (802 lines, the 910 "modern" task system), `content/.../actions/slayer/Slayer.java` (303, the 910 task manager with co-op, unlock flags and `checkTask` = `maxHitpoints/10`), `SlayerHelmet.java`/`SlayerHelmetUpgradeD.java`/`Dye.java` (helmet tiers 13263/15492/22528…/30656…), `EliteMonster.java`, `sophanemdungeon/*`, `content/.../content/slayer/CooperativeSlayer.java`, `game/.../dialogue/impl/SlayerRewards.java`, `SlayerTeleports.java`, `slayer/SlayerMasterD.java`, `game/.../dialogue/impl/Kuradal.java`, and the 16 legacy special-mechanic NPC classes in `npc/com/rs/game/npc/slayer/` (`Rockslug`, `Cockatrice`, `Turoth`, `Kurask`, `Gargoyle`, `DesertLizard`, `Killerwatt`, `Molanisk`, `HarpieBugSwarm`, `Mogre`, `Strykewyrm`, `Fungi`, `GelatinousAbomination`, `Lizard`, `Airut`, `RipperDemon`). None of these are instantiated by `NPC.createNative950`, so **no Slayer finishing item or protective item does anything in the native world today**.

### 1.5 Measured reality of the current task pool

From `tools/family_status.py` (evidence `family-status.txt`), over the 135 `SlayerTaskData` families:

- **57 families** can actually be assigned today (a listed alias resolves to a cache NPC that is both present in `spawns.json` and admitted by `Native950NpcCombatCatalog`).
- **12 families** are playable but hard-suppressed by `baselineTask()`: Aviansie, Banshees, Basilisks, Cockatrices, Corrupted creatures, Desert lizards, Dust devils, Gargoyles, Harpie bug swarms, Kurasks, Soul devourers, Turoth.
- **66 families** have no live melee-eligible NPC at all.
- Of the 335 monster aliases, 324 resolve to a 950 cache name and only **128** have a spawned, melee-eligible id.

---

## 2. Cache findings (new, all reproducible with the committed probes)

1. **The 950 cache owns the Slayer task-family table.** `enum 1563` (index 17, archive 6, file 27) maps Slayer category id → name, 181 entries, `1 = Monkeys` … `195 = Sanguine crawlers`. Located by raw ASCII scan (`SlayerStringScanProbe 17 "Aberrant spectres" 8`) and decoded with `python tools/cache950.py enum 1563`.
2. **NPC definition param `50` is that category id.** 3265 NPC ids carry it. Spot checks: Banshee 1612 → 38 (`Banshees`), Turoth 1623 → 36 and Swarming turoth 1611 → 36 (same family), Goblin 12353 → 2 (`Goblins`), Cave bug 1832 → 63, Desert lizard 2804 → 68, Jelly 1637 → 50, Dark beast 2783 → 66. A non-assignable NPC (Man, id 1) has **no** param 50. This replaces the fragile English-name matching in `SlayerTaskData` with a cache-authoritative grouping.
3. **`enum 1537`** (104 lowercase names, `aberrant spectres`…) is the alphabetical block/prefer list used by the reward interface.
4. **The cache does NOT store Slayer level or Slayer XP on the NPC definition.** Full param dumps for Banshee, Cave crawler, Aberrant spectre, Gargoyle, Cockatrice, Rock slug, Turoth, Kurask, Abyssal demon, Nechryael, Bloodveld, Dust devil, Basilisk, Dark beast, Crawling hand show only: `14` attack speed, `26` attack style (1 melee / 2 ranged / 3 magic), `29`/`4`/`3` per-style accuracy, `641`/`643`/`965` per-style damage, `2836` weakness, `2848` a creature group, `2849..2852` affinities, `2865` armour, `50` Slayer category. Neither the wiki `slaylvl` nor `slayxp` appears. **Slayer levels and Slayer XP must therefore come from a new wiki-sourced, pinned TSV.**
5. **Item requirements are in the cache and are authoritative** (skill 18 = Slayer, 1 = Defence, 0 = Attack, 4 = Ranged, 2 = Strength, 6 = Magic) — from `items.tsv`:
   Face mask 4164 = Slayer 10 · Earmuffs 4166 = Slayer 15 · Mirror shield 4156 = Slayer 25 + Defence 20 · Witchwood icon 8923 = Slayer 35 · Bug lantern 7051 (unlit) / 7053 (lit) = Slayer 33 · Insulated boots 7159 = Slayer 37 · Slayer gloves 6720 = Slayer 42 · Leaf-bladed spear 4158 / sword 13290 = Slayer 55 + Attack 50 · Broad arrows 4160 / Broad-tipped bolts 13280 = Ranged 50 + Slayer 55 · Crystal chime 32644 = Slayer 56 · Nose peg 4168 = Slayer 60 · Spiny helmet 4551 = Defence 5 · Slayer helmet 13263 = Defence 10 · Black mask 8921 = Strength 20 + Defence 10.
   Non-equipped: Bag of salt 4161, Rock hammer 4162 (`Add to tool belt`), Ice cooler 6696, Fungicide spray 7421..7431, Slayer bell 10952 (`Ring`, `Add to tool belt`), Spiked gauntlets 23035, and the modern tool-belt shakers Salt 34960 / Ice 34961 / Fungicide 34962 / Explosive 34963.
   **Enchanted gem 4155** has inventory options `Activate | Wear | Kills-left | Co-op options` and equipment options `Remove | Operate | Kills-left` — an already-bound surface for task progress with no new interface. **Ring of slaying (8) 13281** has `Kills-left`, `Rub` and per-master teleport equipment options.
6. **Master identities** (`masters.tsv`, all with `Talk to | - | Get task | Trade | Rewards` unless noted): Turael 8461, **Spria 8462**, Mazchna 8464, **Achtryn 8465**, Duradel 8466, **Lapalok 8467**, Kuradal 9085, Morvran 20112, Vannaka 1597, Chaeldar 1598, Sumona 7780 (`Get-task`), **Mandrith 6537** (`Get-task`), **Laniakea 26558** — all id-safe and decodable. **Jacquelyn 27734** decodes and has the right menu but is **refused by `Native950IdValidity` ("unverified legacy NPC identity")**. The Raptor 13955/15474 exists but only has `Talk to`.
7. **Master world presence** (`data/npcs/spawns.json`): Turael 8461 @ 3219,3258,0 (the hand-added dev row, *not* the retail Burthorpe 2890,3548), Vannaka 1597 @ 3146,9913,0, Sumona 7780 @ 3358,2993,0, Duradel 8466 @ 2869,2982,1, Kuradal 9085 @ 4 rows, Morvran 20112 @ 2194,3327,**plane 1**. **Mazchna 8464 and Chaeldar 1598 have no spawn row at all**, so two of the eight configured masters are unreachable in game.

---

## A. Inaccuracies (current value vs wiki/cache)

Severity: **high** = wrong reward/requirement a player meets on a normal 1–99 run; **medium** = wrong but rarely load-bearing; **low** = cosmetic or dead code.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Sev |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | Slayer XP per kill | `engineHp / 10` (e.g. Banshee 13, Turoth 21, Jelly 45, Kurask 56, Gargoyle 67, Nechryael 80, Abyssal demon 85, Dark beast 85, Crawling hand 2) | Per-monster `slayxp`: Banshee 29.2, Turoth 52, Jelly 93.2, Kurask 115, Gargoyle 197.4, Nechryael 251.6, Abyssal demon 277.2, Dark beast 295.6, Crawling hand 7.6/9.2, Cave crawler 24.5, Bloodveld 151, Fire giant 161.2, Dust devil 192.8, Hill giant 37.6, Ankou 77.4, Hellhound 93.8, Chicken/Cow 19.4, Zombie 8.0, Skeleton 8.8 | Not stored on the NPC definition (proved in §2.4) | `Slayer monsters`, per-monster `Infobox Monster` | high |
| A2 | `SlayerMasterData.MAZCHNA` combat requirement | 20 | **50** | — | `Mazchna`, `Template:Slayer masters table` | high |
| A3 | `SlayerMasterData.MAZCHNA` points per task | 2 | **4** (10th 20, 50th 60) | — | `Slayer points` | high |
| A4 | `SlayerMasterData.VANNAKA` combat requirement | 40 | **30** | — | `Vannaka` | high |
| A5 | `SlayerMasterData.VANNAKA` points per task | 4 | **2** (10th 10, 50th 30) | — | `Slayer points` | high |
| A6 | `SlayerMasterData.get50thTaskPoints()` | `pointsPerTask × 25` | `pointsPerTask × 15` | — | `Slayer points` | low (native path computes ×15 itself; the 910 `Slayer.java` uses the wrong one) |
| A7 | Turael task list | 25 families, amounts 15–50 | **7 families only**: Birds 10–20 w10, Cave bugs 10–20 w10 (cb 8, Slayer 7), Cows 10–25 w10, Crawling hands 10–20 w30 (cb 10, Slayer 5), Gelatinous abominations 10–20 w15, Trolls 10–20 w10, Wolves 10–20 w15 (cb 8) | — | `Module:Slayer assignments/Turael` | high |
| A8 | Vannaka task list | 36 families, amounts 60–120 | **26 families**, amounts 40–60 (Bears 20–40, Wall beasts 10–20), all weights 10 or 15; families are the *low-level* set (Bats, Bears, Catablepon, Cave slimes, Cockroaches, Fleshcrawlers, Frogs, Ghosts, Grotworms, Hill/Ice/Moss giants, Hobgoblins, Ice warriors, Icefiends, Kalphite, Minotaurs, Mogres, Sanguine crawlers, Scorpions, Skeletons, Spiders, Wall beasts, Wolves, Zombies, Beastmaster's hounds) | — | `Module:Slayer assignments/Vannaka` | high |
| A9 | Mazchna task list | 27 families, amounts 40–70 | **37 families**, amounts 35–60 / 50–90 / 60–100, weights 10/15; includes the mid-tier set the code gives Vannaka (Aberrant spectres, Bloodveld, Turoth, Jellies, Infernal mages, Basilisks, Killerwatts, Molanisks, Brine rats, Rock slugs, Desert lizards, Cave crawlers, Cockatrice, Pyrefiends, Banshees…) | — | `Module:Slayer assignments/Mazchna` | high |
| A10 | Chaeldar / Sumona / Duradel / Kuradal / Morvran task lists | 34 / 39 / 40 / 58 / 48 families with 910 weights and ranges | 35 / 46 / 41 / 62 / 51 families; per-family weights, min/max and combat/Slayer/quest requirements differ throughout | — | `Module:Slayer assignments/<Master>` | high |
| A11 | Per-family `slayerRequirement` | One number per family, and `1` for 60 of the 135 families | Per-monster requirement (`Slayer monsters`): e.g. Spiritual ranger 63, Spiritual warrior 68, Spiritual mage 83, Salawa akh 105, Corrupted scorpion 88, Crystal shapeshifter 80, Living rock protector n/a, Airut 92, Ripper demon 96 — the code gives `AVIANSIE`, `SOUL_DEVOURERS`, `CORRUPTED_CREATURES`, `LIVING_ROCK_CREATURES`, `SCABARITES` all requirement 1 | Not in the NPC definition | `Slayer monsters` | high |
| A12 | `Combat.getSlayerLevelForNPC` | 22 hardcoded NPC ids | ~110 distinct level-gated monsters in `Slayer monsters` (and many more variant ids); the majority of gated NPC ids return 0 here, so e.g. Banshee 1612, Basilisk 1616, Turoth 1623, Cockatrice 1620, Desert lizard 2804, Dust devil 1624, Kurask 1608, Jelly 1637, Nechryael 1613, Abyssal demon 1615, Spiritual ranger 6276 have **no** attack-level gate of their own | Not in the cache | `Slayer monsters` | high |
| A13 | Dead monster aliases (family can never be credited) | `ROCK_SLUGS` alias `"Rockslug"`, `OTHERWORDLY_BEINGS` alias `"Otherwordly being"`, `SEA_SNAKES` alias `"Sea snake"`, `TUROTH` alias `"Mighty turoth"`, `BIRDS` `"Firebird"`, `GHOSTS` `"Recenant hobgoblin"`, `SCABARITES` `"Small scarabs"`/`"Insectiod assassin"`, `ASCENSION_MEMBERS` `"Legion sextus"`, `EDIMMUS` `"Powerful edimmu"`, `LIVING_WYVERNS` `"Elite wyvern"` | Cache names are `Rock slug`, `Otherworldly being`, `Sea Snake Hatchling`/`Sea Snake Young`, `Mightiest turoth`, `Legio Sextus`, `Elite Wyvern`… | `dumps/npcs.txt`; `reports/slayer-audit-evidence/name-mismatches.txt` | high |
| A14 | Slayer XP purchase | Requires Slayer 35; always 10,000 XP for 400 points | 400 points at **any** level; XP scales with Slayer level: 250 at 1–6, 290 at 7, 357 at 8 … 9,026 at 34, 10,000 at 35+ (full table on the page) | — | `Slayer Rewards` § Slayer XP reward breakdown | medium |
| A15 | Points cap | `Integer.MAX_VALUE` | 64,000 soft cap (a task completed at 63,999 still pays out in full) | — | `Slayer points` | low |
| A16 | Streak reset | Never reset | Accepting a replacement task from Turael/Spria resets the completion streak to 0 | — | `Slayer points`, `Spria` | medium |
| A17 | Turael location | Spawned at `3219,3258,0` (Lumbridge dev bank) | Burthorpe, `2890,3548` | NPC 8461 is id-safe and spawnable | `Template:Slayer masters table` | medium |
| A18 | Morvran spawn plane | `2194,3327,` **plane 1** | Prifddinas `2194,3327` ground level | — | `Morvran` | low |
| A19 | Kill credit rule | Damage-credit winner | "the player to tag the target first will receive full Slayer and combat experience regardless of how much damage they dealt" for ordinary monsters; damage-majority only for bosses/uniques | — | `Slayer` | low |
| A20 | Task description text | `"kill <n> <FAMILY_NAME lowercased>"` (`"kal'gerion demons"`, `"tzhaar"`) | Retail names come from `enum 1563` (`Kal'gerion demons`, `TzHaar`, `Rockslugs`, `Abyssal Demons`, `Fleshcrawlers`, `Cyclopes`) | enum 1563 | `Slayer assignment` | low |
| A21 | `baselineTask()` suppression | 37 families hard-excluded, 12 of them fully playable (Banshees, Basilisks, Cockatrices, Desert lizards, Dust devils, Gargoyles, Harpie bug swarms, Kurasks, Turoth, Aviansie, Corrupted creatures, Soul devourers) | All are ordinary assignable families | Every one has a spawned, melee-admitted NPC — see `family-status.txt` § B | `Slayer assignment` | high |
| A22 | Master roster | 8 masters | **12** masters/variants: Turael, **Spria**, **Jacquelyn**, Vannaka, **The Raptor**, Mazchna (**Achtryn**), Chaeldar, Sumona, Duradel (**Lapalok**), Kuradal, Morvran, **Laniakea**, **Mandrith** | Spria 8462, Achtryn 8465, Lapalok 8467, Laniakea 26558, Mandrith 6537 all id-safe with full master menus; Jacquelyn 27734 is **not** id-safe | `Template:Slayer masters table` | high |
| A23 | Master reachability | Mazchna 8464 and Chaeldar 1598 are configured masters with **zero** spawn rows | Canifis 3512,3509 and Zanaris 2444,4431 | ids are safe and verified | `Template:Slayer masters table` | high |
| A24 | Cache pinning | No SHA-256 pins at all for Slayer (contrary to the pass rule) | — | `masters.tsv` and `items.tsv` already carry the hashes | — | high |

---

## B. Missing content

Feasibility: **data** = new rows on an existing code path · **code** = moderate new logic on existing surfaces · **system** = needs an unbound interface, instancing or a large subsystem.
Priority: **high** = needed for a normal 1–99 progression · medium · low.

| # | Missing content | Feasibility | Priority | Notes / evidence |
| --- | --- | --- | --- | --- |
| B1 | Retail per-master assignment tables (weights, min/max, combat + Slayer + quest gates) for all 12 masters | data | high | 12 `Module:Slayer assignments/*` pages parsed into `master-family-status.txt`; 7–62 families each |
| B2 | Retail per-monster Slayer XP table (npcId → base XP ×10) | data | high | `Slayer monsters` + per-monster `slayxp`; the cache has no such param (§2.4) |
| B3 | Retail per-monster Slayer level table (npcId → required level) | data | high | Same source; replaces the 22-id `Combat.getSlayerLevelForNPC` switch and the one-level-per-family approximation |
| B4 | Cache-authoritative family grouping by `enum 1563` + NPC param 50 | data + code | high | Removes 11 dead aliases and the whole English-name matcher; 3265 ids already mapped in `slayer-categories.tsv` |
| B5 | Masters Spria 8462, Achtryn 8465, Lapalok 8467, Laniakea 26558, Mandrith 6537 (+ The Raptor as a stretch) | data + code | medium | All id-safe with `Talk to`/`Get task`/`Rewards` menus (`masters.tsv`) |
| B6 | Spawn rows for Mazchna 8464 (Canifis 3512,3509) and Chaeldar 1598 (Zanaris 2444,4431), plus a retail Turael row at Burthorpe 2890,3548 | data | high | Two of the eight current masters are unreachable; `Native950SkillNpcPopulation` already lets master rows spawn outside a region scope |
| B7 | Un-suppress the 12 playable families currently blocked by `baselineTask()` | code | high | `family-status.txt` § B |
| B8 | Block task (100 pts), Prefer task (100 pts), Extend task (30 pts, +20 % of the initial amount), 8 slots (1 per 50 quest points to 400) | code | medium | `Slayer Rewards` stock table; `enum 1537` gives the 104 blockable names for a dialogue-driven list |
| B9 | Turael/Spria "replace my task with an easier one" (free, resets streak to 0, only when Turael would not normally assign it) | code | medium | `Turael`, `Spria`, `Slayer points` |
| B10 | Level-scaled Slayer XP purchase (250 → 10,000 for 400 points) | data | medium | `Slayer Rewards` § Slayer XP reward breakdown |
| B11 | Enchanted gem 4155 `Kills-left` / `Activate` and Ring of slaying 13281 `Kills-left` → report the active task through the already-bound inventory-option path | code | medium | Options confirmed in `items.tsv`; no new interface needed |
| B12 | Protective Slayer gear enforcement: Earmuffs 4166 (Banshee/Mighty banshee), Nose peg 4168 (Aberrant spectre), Face mask 4164 (Dust devil), Mirror shield 4156 (Cockatrice, Basilisk), Spiny helmet 4551 (Wall beast), Slayer gloves 6720 (Fever spider), Insulated boots 7159 (Killerwatt), Witchwood icon 8923 (Cave horror), Lit bug lantern 7053 (Harpie bug swarm), Spiked gauntlets 23035 (Gelatinous abomination), Slayer bell 10952 (Molanisk), Crystal chime 11749/32644 (Warped terrorbird/tortoise), Slayer helmet 13263 as a universal substitute | code | medium | All item ids + real cache Slayer-level requirements in `items.tsv`; requires a per-category required-item column in the new TSV. Only a subset of the wearers are currently playable (Banshee, Cockatrice, Basilisk, Dust devil, Harpie bug swarm, Gargoyle) |
| B13 | Finishing-item mechanics: Bag of salt 4161 / Salt shaker 34960 (Rock slug), Ice cooler 6696 / Ice shaker 34961 (Desert lizard), Rock hammer 4162 (Gargoyle), Fungicide spray 7421–7431 / Fungicide shaker 34962 (Mutated zygomite), Leaf-bladed spear 4158 / sword 13290 / broad ammo 4160, 13280 (Turoth, Kurask) | code | medium | Requires a "crippled at low HP, needs item X" hook in `Native950MeleeCombat`'s death path. Of these only Gargoyle and Desert lizard have live melee-admitted spawns today |
| B14 | `;;nxt slayer <master>` / `;;nxt slayer tower` teleports for the new master locations and the Slayer Tower / Fremennik Slayer Dungeon / Burthorpe Slayer Cave | code | medium | `Native950DevelopmentCommands.java:85` currently has one hardcoded tile |
| B15 | Task-only monsters flagged (Edimmu is the only creature that cannot be killed off-task) | data | low | `Slayer monsters` intro |
| B16 | Slayer substitutes (baby blue dragon counts for blue dragons, etc., with reduced XP) | data | low | `Slayer substitutes`; already partly emergent because families list both ids, but the reduced-XP rule is not modelled |
| B17 | Boss substitutions for assignments (Arch-Glacor 4,810 XP on Glacors, Kalphite King, K'ril, Dagannoth kings 1,068, Ivar 610 …) | data | low | `Slayer` § Slayer Assignments |
| B18 | Slayer points overlay / task-streak display | system | low | No client binding (see C) |

### B-supporting fact: how much of retail is reachable *right now*

Wiki families that already have a spawned, melee-admitted NPC (`master-family-status.txt`):
Turael 5/7 · Jacquelyn 10/12 · Vannaka 17/26 · Mazchna 24/37 · Chaeldar 22/35 · Sumona 29/46 · Duradel 20/41 · Kuradal 26/62 · Morvran 20/51 · Laniakea 19/55 · Mandrith 5/19 · The Raptor 17/30.
So the retail tables can be imported wholesale and filtered at runtime by the existing population gate — a full low-to-mid-level progression (Turael → Jacquelyn → Vannaka → Mazchna → Chaeldar → Sumona) is buildable today with data only.

---

## C. Out of reach (flag, do not build)

| # | Retail feature | Concrete blocker |
| --- | --- | --- |
| C1 | Slayer Rewards interface (Buy / Learn / Assignment / Co-op tabs) | No component binding exists: `resources/native950/ui-bindings-950.json` contains no Slayer entry and `protocol-analysis/*` has no Slayer interface evidence. Everything in B8/B10 must go through the bound chatbox 1186/1188 dialogues instead |
| C2 | Slayer overlay / task counter / block-prefer list widget | Same missing binding; `enum 1537`/`1563` give the strings but not the interface |
| C3 | Jacquelyn (the free-to-play master and the point-farming route) | NPC 27734 is refused by `Native950IdValidity` as an "unverified legacy NPC identity" (probe row in `masters.tsv`). Needs an identity-table entry, which is outside this skill's ownership |
| C4 | 60 % of high-level task families | `Native950NpcCombatCatalog.resolve` admits **melee only** (`"non-melee attack style is not ported"`), so Aberrant spectres, Infernal mages, Black demons, Aquanites, Ascension members, Celestial dragons, Fungal magi, Spiritual mages, Edimmu, Vyrewatch, Waterfiends, Warped terrorbirds, Skeletal wyverns, Nihil, Muspah, Glacors, Tormented demons, the dragon families (bronze/iron/steel/mithril/adamant/rune/gemstone) and the strykewyrms (which additionally have **no `Attack` option** until unburrowed) cannot be fought at all. Others are refused for "missing authored combat row" (Grotworms) |
| C5 | Task families with no world spawn | 66 `SlayerTaskData` families and ~40 wiki families have no `spawns.json` row at all (Cave bugs, Cave slimes, Wall beasts, Rock slugs, Mogres, Molanisks, Fever spiders, Killerwatts, Brine rats, Mutated zygomites, Cave horrors, Warped tortoises, Terror dogs, Minotaurs, Catablepon, Fleshcrawlers, Sea snakes, Suqah, Gelatinous abominations, Beastmaster's hounds, Sanguine crawlers…). Populating them means authoring new spawn data for regions that are not this skill's to own |
| C6 | Quest gates (Smoking Kills, Lost City, Plague's End, Desert Treasure, Olaf's Quest, Rum Deal, Cabin Fever, Death to the Dorgeshuun, Legends' Quest, Royal Trouble, Horror from the Deep, Regicide, Barbarian Training, Shilo Village, Unwelcome Guests) and the Smoking Kills half-points rule | No quest system in the native layer; `hasAccessToPrifddinas()` is the only such predicate available |
| C7 | Sunken Pyramid / personal Slayer dungeon, Slayer Codex, Ushabti, soul capture | Instancing plus a large subsystem |
| C8 | Social/co-op Slayer, Slayer VIP ticket, Slayer masks/helms from Shattered Worlds, Slayer Introspection relic, Trophy-taker's/Headhunter's length modifiers, Slayer challenges, Wilderness slayer chest, Raptor trophies/point scaling | Each needs an unbound interface and/or a D&D subsystem |
| C9 | Slayer helmet crafting and its 4 upgrade tiers, Ring of slaying crafting, broad ammo fletching, bonecrusher/herbicide/seedicide/charming imp tool-belt unlocks | Reward-shop "Learn" tab (C1) plus Crafting/Fletching recipe ownership that belongs to those skills' branches |
| C10 | Slayer cape 9786 / cape (t) 9787 teleports and the master cape 20 % task choice | Skillcape/teleport surface outside this skill's ownership |
| C11 | Full 1–120 progression | `Skills.MAX_LEVEL` / elite-tier content aside, the 99–120 band is entirely C4/C5 material (Nihil, Muspah, Edimmu, gemstone dragons, Lost Grove creatures, Zarosian creatures) |

---

## D. Prioritised implementation plan

### D0. New files to create (all named after this skill)

| Path | Contents |
| --- | --- |
| `resources/native950/slayer-assets-950.properties` | `format=1`, `revision=950`, SHA-256 pins: `npc.<id>` for every master and every assignable NPC id used by the tables (index 18, shift 7); `item.<id>` for the Slayer gear in §2.5 (index 19, shift 8); `enum.1563` and `enum.1537` (index 17, shift 8). The hashes for the masters and the 42 items are already in `reports/slayer-audit-evidence/masters.tsv` and `items.tsv` |
| `resources/native950/slayer-monsters-950.tsv` | `npcId, cacheName, categoryId, slayerLevel, baseXpTimes10, requiredItemIds, taskOnly` — one row per assignable NPC id. Seed from `slayer-categories.tsv` (npcId → category, name, admission) joined to `wiki-slayer-monsters.tsv` (level, XP, required item) and the per-monster `slayxp` infobox for families the Slayer-monsters table does not cover (goblins, cows, zombies, skeletons, ghosts, giants, demons, dragons) |
| `resources/native950/slayer-assignments-950.tsv` | `masterNpcId, categoryId, weight, minAmount, maxAmount, combatRequirement, slayerRequirement, questFlag` — the 12 `Module:Slayer assignments/*` tables verbatim |
| `resources/native950/slayer-masters-950.tsv` | `npcId, name, combatRequirement, slayerRequirement, pointsPerTask, spawnX, spawnY, spawnPlane, questFlag` for Turael 8461, Spria 8462, Jacquelyn 27734 (disabled until C3 is fixed), Vannaka 1597, Mazchna 8464, Achtryn 8465, Chaeldar 1598, Sumona 7780, Duradel 8466, Lapalok 8467, Kuradal 9085, Morvran 20112, Laniakea 26558, Mandrith 6537 |
| `game/com/rs/game/player/client/Native950SlayerAssets.java` | Pin loader + `verified(kind,id)` in the style of `Native950ThievingHunterAssets` (index/shift table extended with `enum` → index 17, shift 8); TSV parsers with bounded validation; `categoryOf(npcId)` reading NPC param 50 and cross-checking the TSV; `categoryName(id)` from enum 1563 |
| `game/com/rs/game/player/client/Native950SlayerTables.java` (optional split) | Immutable master/assignment/monster tables built once and validated at startup |
| `tools/SlayerPinGenerator.java` | Probe that regenerates `slayer-assets-950.properties` from the id lists |

### D1. Correctness first (fixes table A) — highest priority

1. **`Native950Slayer.java`** — replace `profile.hp/10` in `State.killed` with `Native950SlayerAssets.baseXp(npcId)` (TSV `baseXpTimes10 / 10`, integer; pass the wiki base XP to `Skills.addXp` unchanged). Fixes A1.
2. **`Native950Slayer.java`** — `requiredLevel(npcId,name)` becomes `Native950SlayerAssets.slayerLevel(npcId)` with the old `Combat.getSlayerLevelForNPC` kept only as a floor. Fixes A11, A12. Do **not** edit `content/.../content/Combat.java` (shared, other branches touch it).
3. **`SlayerMasterData.java`** — Mazchna `combatReq 20→50`, `pts 2→4`; Vannaka `combatReq 40→30`, `pts 4→2`; `get50thTaskPoints()` `×25→×15`. Fixes A2–A6. (Minimal, local edits — this file is Slayer-owned.)
4. **`Native950Slayer.java`** — match kills by **category id** (`param 50` + TSV) instead of the alias string list; keep the exact-name path only as a fallback for ids without a category. Fixes A13 and B4 at once.
5. **`Native950Slayer.java`** — delete `baselineTask()`'s 12 wrongly-suppressed families (A21); keep exclusions only for families whose *mechanic* is genuinely unported, and derive that list from the TSV's `requiredItemIds`/`taskOnly` columns rather than a hard-coded switch.
6. **`Native950Slayer.java`** — description text from `enum 1563` (A20); cap points at 64,000 with the "complete at 63,999 still pays in full" rule (A15).
7. **`Native950SlayerDialogue.java`** — XP purchase: drop the level-35 gate, award the level-scaled amount (A14).
8. **`data/npcs/spawns.json`** — add Mazchna 8464 @ 3512,3509,0 and Chaeldar 1598 @ 2444,4431,0; move/duplicate Turael 8461 to Burthorpe 2890,3548,0 (keep the dev row so `;;nxt slayer` and the acceptance program still work); correct Morvran to plane 0. Fixes A17, A18, A23, B6. **Append only** — this file is shared.
9. **`Native950Slayer.verifyCacheBindings()`** — verify every pin in `slayer-assets-950.properties` (A24), so `Native950CachePreflight` fails loudly on a cache change.

### D2. Retail tables (B1–B3, B5, B7)

10. Load `slayer-assignments-950.tsv` in `Native950Slayer.eligible(...)` in place of `SlayerTaskData.getCertainTaskSet(master.ordinal())`; keep `SlayerTaskData`/`TaskSet` compiling (the 910 `Slayer.java` still references them) but stop reading them from the native path.
11. Extend `SlayerMasterData` with Spria 8462, Achtryn 8465, Lapalok 8467, Laniakea 26558, Mandrith 6537 (B5) — or better, drive masters entirely from `slayer-masters-950.tsv` and leave the enum as a legacy shim so `Native950SkillNpcPopulation.masterCandidate` keeps working for both.
12. Keep the existing population gate (`populatedNames` → make it `populatedCategories`, built from the live NPC list's param-50 category) so a master only offers what the world can actually supply. This is what makes importing the full retail tables safe.

### D3. Reward-shop and task management on bound surfaces (B8–B11)

13. `Native950SlayerDialogue` gains a paged *Assignment* branch: Cancel 30 (exists), **Block 100**, **Prefer 100**, **Extend 30 (+20 % of the initial amount)**, with an 8-slot cap (1 per 50 quest points to 400 — use a fixed 8 until a quest-point source exists, and say so).
14. Turael/Spria free "easier task" replacement that resets the streak to 0 (A16, B9).
15. Route the enchanted gem 4155 `Kills-left`/`Activate` and Ring of slaying 13281 `Kills-left` inventory options through `Native950Interactions.backpack` to `State.description()` (B11).

### D4. Slayer gear (B12, B13)

16. A `requiredItemIds` column per category; `Native950Slayer.attackRefusal` additionally refuses when the wearer lacks the protective item (equipped, or the Slayer helmet 13263 substitute), with the retail message.
17. Finishing items: a `Native950SlayerFinish` helper called from `Native950MeleeCombat`'s damage path when a creature with a `finishItem` reaches 0 HP — hold it at 1 HP / crippled until the item is used, then release the death. Start with Gargoyle (rock hammer 4162) and Desert lizard (ice cooler 6696 / ice shaker 34961) since those are the only two with live melee-admitted spawns.

### D5. Persistence

18. Keep the six existing settings keys. Add, at the **end** of `Native950SkillProgress.encode()/decode()` guarded by `version>=5`: `blockedCategories` (byte count + up to 8 unsigned shorts), `preferredCategories` (same), `initialAmount` (unsigned short, needed for Extend's +20 %), `extendedFlag` (1 byte). Bounded validation: counts ≤ 8, category ids must exist in enum 1563, `initialAmount ≤ 10000`. Document the exact bytes under a "Persistence" heading in `reports/slayer.md`.

### D6. Tests and acceptance checks to add

Extend `Native950SlayerAcceptance` (keep every existing assertion) and `Native950SlayerTest`:

- **Pins**: `Native950SlayerAssets.verifyAll()` passes against the real cache; a deliberately corrupted pin fails.
- **Cache tables**: enum 1563 decodes to 181 entries with `38 = Banshees`, `51 = Rockslugs`, `101 = TzHaar`; NPC 1612 param 50 == 38; NPC 1 (Man) has no param 50.
- **XP**: killing Banshee 1612 awards base 29 (not 13); Turoth 1623 awards 52; Gargoyle 1610 awards 197 — asserted both through `State.killed` and through the decrypted `UPDATE_STAT` Slayer frame.
- **Levels**: attacking Banshee 1612 below Slayer 15, Basilisk 1616 below 40, Gargoyle 1610 below 75, Spiritual ranger 6276 below 63 is refused; at the exact level it is allowed.
- **Masters**: all 13 usable master ids verify; Mazchna requires combat 50 and pays 4/20/60; Vannaka requires combat 30 and pays 2/10/30; Turael pays 0 and does not advance the streak.
- **Assignment tables**: Turael offers exactly the 7 retail families with amounts inside 10–20/10–25; a Turael roll never produces an amount > 25; Mazchna's Rock slugs roll produces 50–90.
- **Category matching**: killing `Rock slug` (1631) credits the Rockslugs task (regression for A13); killing `Swarming turoth` (1611) credits Turoth.
- **Reward shop**: Block/Prefer consume 100 points only on confirmation, respect the 8-slot cap, and survive a save round-trip; Extend adds exactly 20 % of the initial amount once; the XP purchase awards 250 at Slayer 1 and 10,000 at Slayer 35.
- **Regression**: run `Native950SlayerAcceptance`, `Native950SlayerTest`, plus `Native950CachePreflight`, and a full `s4_compile slayer` before the final commit. Slayer owns none of the seven known-stale acceptance programs listed in the brief.

---

## Wiki pages consulted (cached under `temp/skills4/wiki/slayer/`)

`Slayer` · `Slayer/Level up table` · `Slayer training` · `Slayer Masters` · `Slayer assignment` · `Slayer assignment/Length modifiers` · `Slayer monsters` · `Slayer points` · `Slayer Rewards` · `Template:Slayer Rewards stock` · `Template:Slayer masters table` · `Slayer helmet` · `Slayer/Challenges` · `Turael` · `Spria` · `Mazchna` · `Vannaka` · `Chaeldar` · `Sumona` · `Duradel` · `Lapalok` · `Kuradal` · `Morvran` · `Laniakea` · `Jacquelyn` · `Black mask` · `Enchanted gem` ·
`Module:Slayer assignments/{Turael, Jacquelyn, Vannaka, The Raptor, Mazchna, Chaeldar, Sumona, Duradel, Kuradal, Morvran, Laniakea, Mandrith}` ·
Monster pages: `Aberrant spectre`, `Banshee`, `Mighty banshee`, `Basilisk`, `Cave crawler`, `Cave horror`, `Cockatrice`, `Crawling hand`, `Desert lizard`, `Dust devil`, `Fever spider`, `Gargoyle`, `Harpie Bug Swarm`, `Jelly`, `Killerwatt`, `Kurask`, `Mutated zygomite`, `Rock slug`, `Turoth`, `Wall beast`, `Goblin`, `Cow`, `Chicken`, `Zombie`, `Skeleton`, `Bloodveld`, `Hill giant`, `Hellhound`, `Ankou`, `Fire giant`.

## Honest limits of this audit

- `wiki-slayer-monsters.tsv` was machine-parsed from a `rowspan`-heavy wikitable; the **primary** row per monster (name, Slayer level, required item, Slayer XP) is reliable, but continuation rows for level variants are column-shifted and must be re-read from the monster page before being written into the TSV.
- Slayer XP for families with no Slayer level requirement (goblins, cows, zombies, skeletons, giants, demons, dragons) is not on the `Slayer monsters` page and must be taken from each monster's `Infobox Monster` `slayxp` field; ten representative values were fetched and are quoted in A1, the rest still need fetching during implementation.
- The engine life-point values in `data/npcs/combatDefs.json` disagree with the wiki (Banshee 135 vs 2,500 LP). That is combat's domain, not Slayer's; it is called out here only because the current Slayer XP formula is derived from it.
- No live client was run: routing of the new dialogue pages and the enchanted-gem option is asserted only through the embedded-channel acceptance harness.

## Counts

- Inaccuracies (table A): **24**
- Missing content items (table B): **18**
- Out-of-reach items (table C): **11**

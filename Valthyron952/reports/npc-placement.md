# Modern-area NPC placement — phase 2 result

Branch `feature/npc-placement`, worktree `temp/skills4/wt/npcplace`, cut from merged master `d62ff35`.
Nothing under `Valthyron952`, `OpenNXT`, `players`, `cache` or `patches` was edited, built or run.

Phase 1 harvested **679 rows** across four TSVs. Phase 2 places **669** of them through
`Native950World.addAuthoredNpc`, the authored-population channel Necromancy added, plus the five
missing melee-dinosaur combat rows, and reconciles three of Necromancy's own City of Um tiles with
the wiki.

---

## 1. Headline

| | |
|---|---|
| Harvested rows | 679 |
| **Rows placed** | **669** over **362** distinct 950 ids, in **97** map regions |
| um / anachronia / menaphos / digsites | 57 / 285 / 247 / 80 |
| Rows dropped | 10 (2 duplicates, 4 mutually-exclusive heroes, 4 second pins of a once-per-world character) |
| Rows re-pointed from a varbit shell to its transform child | 87 rows over 20 shells |
| Tiles shifted | **0** |
| Rows whose published tile is clipped (kept anyway) | 85 (um 17, anachronia 8, menaphos 45, digsites 15) |
| `MAX_AUTHORED_NPCS` | 256 → **2048**; the shipped authored population is 689 |
| New `combatDefs.json` rows | 5 (Feral, Brutish, Venomous, Ripper dinosaur, Devil's snare) |
| Acceptance | `Native950ModernAreaAcceptance` — **11,782 real-cache checks** |
| Unit tests | `Native950ModernAreasTest` — **12** |

Files this branch adds or changes:

| path | |
|---|---|
| `resources/native950/modern-area-npcs-950.tsv` | the 669-row placement table (generated) |
| `resources/native950/modern-area-npcs-950.properties` | SHA-256 pin per placed identity (362) |
| `game/com/rs/game/player/client/Native950ModernAreas.java` | loader, pins, region hook, placement |
| `game/com/rs/game/player/client/Native950ModernAreaAcceptance.java` | the acceptance program |
| `tests/modern947/Native950ModernAreasTest.java` | 12 unit tests over the shipped tables |
| `tools/npcplace/*.java` | eight probes, all re-runnable (§10) |
| `game/com/rs/game/player/client/Native950World.java` | the cap, and one line in `drainSpawnRegions` |
| `game/com/rs/game/player/client/Native950WorldAcceptance.java` | authored source + a pre-existing red fixture (§8) |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | four `;;nxt` routes |
| `game/com/rs/tools/modern/Native950CachePreflight.java` | one `verifyCacheBindings()` call |
| `data/npcs/combatDefs.json` | +5 rows |
| `data/npcs/spawns.json` | −1 row (§8) |
| `resources/native950/necromancy-spawns-950.tsv` | 3 tiles reconciled with the wiki (§5.2) |

---

## 2. `MAX_AUTHORED_NPCS`: what the bound was protecting, and the new number

**It was protecting nothing structural.** Its own javadoc says "so a bad table cannot flood the
roster", and it entered the tree in necromancy `926ba9f` sized for that branch's nineteen City of
Um rows. The three limits that are real all sit far above it:

| limit | value | kind |
|---|---|---|
| `EntityList<NPC>` capacity, `Settings.SV_NPCS_LIMIT` | 32,767 | hard, world-wide |
| `World.NATIVE_947_MAX_NPC_INDEX` — NPC_INFO's 16-bit index, 65535 is the addition terminator | 65,534 | hard, protocol |
| `Native950NpcInfo.MAX_LOCAL_NPCS` — the retained count is an unsigned byte | 255 | **per viewer**, over a 15-tile view distance |

Only the third is reachable by a populated world, and it is per-viewer rather than world-wide. The
densest 15-tile box in this population holds **21** authored NPCs (measured; the acceptance's
viewport stage publishes exactly that many to a player standing at 3221,2780 in the Menaphos
Merchant district). The ordinary `spawns.json` channel already puts thousands of NPCs into the same
`EntityList` without consulting this number at all, and per-viewer cost is proportional to the
NPCs in the viewer's own loaded regions (`Native950NpcViewport.nearbyNpcs` walks region index
lists, not the world roster). The world tick is O(N) over the roster three times, which at 689 is
not a different order of magnitude from what data spawns already produce.

**Raised to 2,048**, justified as: about three times today's authored population (689), so a further
area does not need another engine edit; one sixteenth of the `EntityList` capacity and one
thirty-second of the NPC_INFO index ceiling, so it is still a ceiling a bad table hits long before
anything structural does; and eight times the only bound a populated world can actually reach.

The acceptance proves the ceiling has teeth by filling the channel until `addAuthoredNpc` refuses,
and asserting it refuses at exactly 2,048 — then that the shipped 689 leaves 1,359 spare.

Note for whoever changes it again: `MAX_AUTHORED_NPCS` is a compile-time constant, so javac inlines
it into every consumer. Changing it needs a full rebuild, not an incremental one.

---

## 3. Dedupe

Deduped on `(npcId, x, y, plane)` across all four files. **Exactly two rows are duplicates, and they
are the two `PHASE2-NOTES` named** — Giles 26406 at 5464,2335,0 and Sharrigan 27287 at 5456,2349,0,
byte-identical between `anachronia-npcs.tsv` and `digsites-npcs.tsv`. There are no others: a full
cross product over the 679 rows finds no other repeated key, no other id appearing in two areas, and
no other tile carrying two rows of the same id.

Four further tiles carry two rows of *different* ids, and all four are correct or already settled:

* `1161,1845,1` — the five City of Um fallen heroes (§5.1).
* `1125,1772,1` — Bart 30386 and the Phantom cocktail 30387 he is holding.
* `3171,2613,0` — Riddler crab 24435 and Gullible tourist 24432; two genuinely different NPCs whose
  pages publish the same tile. NPCs do not clip each other, so both stand there (menaphos-report §6.6).
* `5201,2372,0` — Irwinsson 26548 and the Farmers' Market trader; the harvest already collapsed the
  market's fourteen buyers to the one rotating shell (anachronia-report §4.4).

Nothing collides with Necromancy's nineteen City of Um rows, with Agility's Hefin light creature, or
with any row of `data/npcs/spawns.json` (checked id-exact and id+region). Both the loader and the
acceptance re-assert the dedupe, so a regenerated table cannot quietly reintroduce it.

---

## 4. The twenty Anachronia varbit shells

**The shells cannot be placed at all, so the table names the transform child.** This is not a
preference between "set the varbit" and "spawn the child" — only one of the two exists in this
engine, and the probe says so:

* `NPC.createNative950Diagnostic` refuses a definition with `transformTo != null` outright
  (*"That NPC has variable forms; use a concrete form's NPC ID."*), and again refuses a nameless or
  model-less one — all twenty shells are `name=null`, `models=0`, `transformTo` present.
* `Native950World.addAuthoredNpc` requires `isNative950DiagnosticDefinition()`, which only that
  constructor sets, so there is no second route onto the channel.
* `Native950NpcViewport.describe` publishes `npc.getId()` as the definition id, so even if an entity
  existed the client would only resolve the transform from its own varbit — and the server has no
  entity to publish.

Setting varbit 44292 / 44262 / the jadinko vine varbits therefore changes nothing on its own. It is
also per-character save state, which would make a world NPC appear for one player and not another.

The children are all concrete: named, non-transforming, model-bearing, and accepted by
`createNative950Diagnostic` (probed individually). The mapping used, with the varbit index at which
each child appears — read out of the shell's own transform array, not assumed:

| shell | varbit | index | child placed |
|---|---|---|---|
| 26426 | 44292 | 30 | 26427 Alpheus |
| 26428 | 44292 | 30 | 26429 Eliza |
| 26398 | 44292 | 30 | 26399 Spa owner |
| 26400 | 44292 | 30 | 26402 Mr Mordaut (index 0 is 26401 *Leafy bush*) |
| 26418 / 26420 / 26422 / 26424 | 44292 | 30 | 26419 / 26421 / 26423 / 26425 Guard |
| 26407 | 44262 | 1–4 | 26408 General store assistant |
| 26411 | 44262 | 2–4 | 26412 Armour store assistant |
| 26413 | 44262 | 3 | 26414 Rune store assistant |
| 26416 | 44262 | 3–4 | 26417 Gem store assistant |
| 26728 | 45487 | 24 | 26743 Steven (salamander commander) |
| 13109 | 16141 | 1 | 13119 Common jadinko |
| 13121 / 13122 | 16152 / 16153 | 1 / 2 | 13130 Amphibious / 13131 Draconic jadinko |
| 13133 / 13134 | 16162 / 16163 | 1 / 2 | 13142 Aquatic / 13143 Igneous jadinko |
| 13145 / 13146 | 16172 / 16173 | 1 / 2 | 13154 Carrion / 13155 Cannibal jadinko |

Each child is the one the shell row's own wiki name identifies. Nineteen of the twenty shells render
as −1 (nothing at all) at varbit 0; 26400 renders as a Leafy bush. The Farmers' Market shell 26728
rotates through fourteen livestock buyers, so **one** is placed: 26743 Steven, the buyer the wiki pin
that supplied the tile actually names.

**Consequence a player sees:** the Anachronia base camp staff, the four shop assistants and the
jadinko vines are present from the start, rather than appearing as the camp is built. The camp's
build state is not modelled at all on this port.

---

## 5. The decisions `PHASE2-NOTES` left open

### 5.1 The five mutually exclusive Um Slayer masters on 1161,1845,1

**Placed one: Turael 30318. Dropped Duradel 30319, Ghommal 30320, Sloane 30321 and Cyrisus 30322.**
Rule: the lowest cache id, stated so it is reproducible rather than aesthetic. Retail shows one of
the five per world and world-hopping rotates them; this port is one world, so one hero is the
faithful rendering. All five are `Salute`-only flavour NPCs with no dialogue, trade or task
function, so the choice costs nothing but a model.

**Unimplemented and recorded:** the rotation. There is no per-world identity in this port to rotate
against, and a per-boot random choice would make the roster non-deterministic for the acceptance
without giving a player anything a world hop gives them.

### 5.2 The three disagreements with Necromancy's existing Um rows — all three moved to the wiki's tiles

Necromancy's own report says why they were where they were: *"Spawn tiles for Kili, Lupe, Sostratus
and the bankers are local placements beside their landmarks; retail tile data is not in the cache"*
(`reports/necromancy.md` limitation 8). The wiki does publish that data, and its own audit already
knew the right buildings (`reports/necromancy-audit.md` names "Sostratus (Buried Bargains)"). So
these are corrections the branch would endorse, not a difference of opinion. `necromancy-spawns-950.tsv`
is edited in place, with the reasoning in the file.

* **Both zombie bankers → the Zom-Bank.** 30303 to 1105,1737,1 and 30304 to 1108,1737,1, flanking
  Zanker 30299 at 1107,1737,1, which this pass places. Evidence: both wiki tiles test clear, and the
  scenery within three tiles is `Bank counter` 126506, `Deposit box` 126512, `Strongbox` 126509 ×2,
  `Vault` 126507 and `Jewellery box` 126511 — the bank. Their old tiles (1149,1803/1805,1) sit beside
  `Anvil` 127313 ×2, `Weapon rack` 126527 and `Bank chest` 127271 — the smithy. **Nothing is lost:**
  their `Bank` option is not routed on this port either way (`Native950ActionRouter.whitelistedNpc`
  admits only the single 910 banker id), and the smithy keeps its own bank chest object.
* **Sostratus → Buried Bargains,** 1065,1726,1. The wiki pin, the article prose and the City of Um
  residents table all agree; he was 30 tiles away at Lupe's Soul Supplies stall. His published tile
  is clipped (mask `0x40040100`; the scenery within three tiles is `Barrel` 126868/126870 and six
  `Sack`s — he stands among his own stock), and it is kept unshifted like the other 85 clipped rows.
  1064,1725,1 next door is clear, so he is reachable and his starter-kit dialogue still works.
* **Kili and Lupe** differ from their wiki pins by one tile each. Left alone, as the harvest advised.

### 5.3 Deano and Sammy on open lake water — both kept

Kept at 1103,1678,1 and 1010,1698,1. The wiki says plainly that Deano "can be found **boating** by
the southern, eastern, or western side of Lake Mnemosyne" and that "the player can only navigate the
lake after renting a boat from Ed"; Sammy is his pair. They are meant to be on the water, their cache
definitions carry three models each (figure plus boat), and the near-absence of clipping there
(91 and 9 non-zero masks per 1024, independently reproduced by this pass's probe against the
harvest's numbers) is the lake, not a missing plane — a missing plane reads 0, and nothing else in
the whole 669-row table reads under 91.

**Limitation a player sees:** nobody can reach them. Ed's `Rent boat` option is not bound on this
port, so the two of them are scenery on the lake until boat travel exists.

### 5.4 Menaphos quest and reputation gating — everything is placed, ungated

All 247 Menaphos rows are placed with no gate, including the 15 the harvest flagged.

The port now has quest *state* (`Native950QuestProgress`, merged from `quest/cooks-assistant`) and
the 950 cache's own quest catalogue resolves every gate by name — The Jack of Spades is key **227**,
Crocodile Tears **228**, Our Man in the North **229**, 'Phite Club **230**, Call of the Ancestors
**217**, Eclipse of the Heart **359** (probed: `tools/npcplace/QuestGateProbe.java`, catalogue size
362). But **none of them is implemented**: Cook's Assistant (key 1) is the only quest with any
content, so every one of those stages would read 0 forever. Gating on them would delete 15 NPCs from
the city permanently and call it fidelity.

It would also be the wrong shape even if the quests existed. Most of these gates are *access* gates
on doors and on the city gate — objects, not NPC existence — and the NPCs are in the world
regardless of the player's progress. Placing them ungated reproduces "the city is open", which is
what this port is. Where the gate really is about which *form* of a character is present, the
harvest already chose the no-quest-state default (Tunks is placed as 21822, his "Quest start" form,
and 21879 was dropped).

**Recorded for a future quest pass:** the 15 rows are Ambassador Jabari 24659, Portmaster Kags 24570
(×2), Urluk 24528, Tunks 21822, Shebit 24414 and the nine Menaphite marketeers 24476–24485, and the
whole city sits behind partial completion of The Jack of Spades. Three more (Anukat, Oedipuss,
Catsanova) live behind reputation-locked doors that this pass does not touch, because the lock is on
the door object.

### 5.5 Four more "one character, two published pins" (this pass's own finding)

Not a dedupe on the schema key — these differ by tile — but shipping them would put one named
character in two places:

| dropped | kept | why |
|---|---|---|
| Giles 26404 @ 5426,2339,0 | Giles 26406 @ 5464,2335,0 | the tutorial form; the persistent base-camp Giles is 38 tiles east and is also Orthen's collector (harvest flagged it `ambiguous`) |
| Laniakea 26558 @ 5668,2138,0 | 26558 @ 5460,2354,0 | her Swamp Fortress location; her primary is the base camp, and retail moves her with camp progress (harvest flagged it `ambiguous`) |
| Meena 24552 @ 3214,2668,0 | 24552 @ 3214,2664,0 | the second pin is on `[[Money making guide/Buying feathers]]`; her own page publishes exactly one pin, four tiles away |
| Imperial district musician 24609 @ 3086,2696,0 | 24609 @ 3088,2694,0 | the second pin is on `[[On Carpet's Wings]]`; his own page publishes exactly one pin |

Checked and **kept** as genuinely multiple: Portmaster Kags (his page publishes three pins and the
article says he works the Port district *and* the Sunken Pyramid — two are in scope), the Ferryman's
five Um stations, and every crowd id (Menaphite guard, citizen, worker, beggar, the jadinkos, the
dinosaurs, the ghost rats).

### 5.6 No tile is shifted

85 rows stand on a tile the 950 clip map reports blocked, and every one keeps the wiki's tile.

* **45 of the 85 are Menaphos, and 33 of those are the `Region.clip()` transform bug** the harvest
  diagnosed — a 1×1 marker object (109371–109404) with `clipType=1` whose only transform target,
  object 109011, has `clipType=0`. Those tiles are not blocked in play. Moving a correct NPC because
  of a port defect is the failure this instruction warned against, so they stay; when transforms are
  resolved at clip time these 33 flip to clear untouched.
* The rest are the ordinary case of an NPC the wiki draws standing *on* something — a bandstand, a
  cart, a shop counter, a stall footprint, an urn. `addAuthoredNpc` imposes no collision rule, so a
  stationary NPC on a clipped tile stands exactly where retail draws it.
* **It costs exactly three creatures.** `Native950MeleeCombat.register` refuses a creature whose own
  footprint is clipped, because its eventual respawn would land inside scenery. Measured by the
  acceptance: of the 60 placed attackers, 57 are registered with the live combat loop and **three are
  not** — Feral Dinosaur at 5537,2514 and 5573,2502, and Venomous dinosaur at 5392,2542. Those three
  are visible and clickable but will not fight. Both species have other spawns that do.

### 5.7 `wander` is the harvest's own authoring choice, unchanged

525 rows fixed, 135 at radius 2 (creature spawn points the wiki publishes individually), 9 at radius
8 (the Big Game Hunter arena centres, whose own wiki radius is 20 and whose engine maximum is 8).
The Menaphos report names marketeers, citizens, beggars and The Postcat as roaming candidates; they
are left at 0, because the wiki publishes pins and never radii and a radius would be invented. Named
here so the choice is arguable rather than silent.

---

## 6. The five dinosaur combat rows

Added to `data/npcs/combatDefs.json`; `data/npcs/npcstats.json` already carried correct rows for all
eight Anachronia Slayer creatures, so the attack/defence levels and affinities were already the
wiki's. Every number is from the RuneScape Wiki page and every number the cache also stores is
cross-checked against it by the acceptance:

| id | name | wiki life points | `hitpoints` (LP/10) | wiki max hit = `maxHit` | cache param 641 | wiki speed = `attackDelay` | cache param 14 |
|---|---|---|---|---|---|---|---|
| 26559 | Feral Dinosaur | 45,000 | 4500 | 1224 | 12240 | 4 | 4 |
| 26560 | Brutish dinosaur | 70,000 | 7000 | 1296 | 12960 | 4 | 4 |
| 26561 | Venomous dinosaur | 35,000 | 3500 | 1296 | 12960 | 5 | 5 |
| 26562 | Ripper dinosaur | 65,000 | 6500 | 1368 | 13680 | 4 | 4 |
| 26565 | Devil's snare | 42,000 | 4200 | 1152 | 11520 | 4 | 4 |

Sources: `[[Feral Dinosaur]]`, `[[Brutish dinosaur]]`, `[[Venomous dinosaur]]`, `[[Ripper dinosaur]]`,
`[[Devil's snare]]` (`{{Infobox Monster}}`, fetched 2026-09-14). Accuracy (param 29) and armour
(param 2865) come straight from the cache and agree with the pages' `acc_melee` and `armour`.

Unit conventions, established rather than assumed. Engine health is life points ÷ 10 — confirmed by
`Native950MeleeTrainingNpcs.engineHitpoints()` and by melee's own Chicken fix (250 LP → 25).
`profile.maxHit` is the wiki's own max hit — confirmed two independent ways: Chicken's inherited row
carries 15 and its cache param 641 is 150, and Necromancy's wiki-sourced Ghostly troll bruiser row
carries 100 against a published `max_melee = 100` and a param 641 of 1000. The engine divides
`maxHit` by ten for its roll and multiplies by ten again on the wire.

Three values are **not** wiki data and are stated as engine pacing, following Necromancy's
precedent for wiki-sourced 950 creatures: `attackAnim`/`defenceAnim`/`deathAnim` are −1 (no cache
evidence binds a sequence to these ids, and the catalogue accepts −1 — the same choice the
inherited Jackal and Vulture rows make), `deathDelay` 4 and `respawnDelay` 50. `aggressivenessType`
is `PASSIVE`, which is the wiki's `aggressive = no`.

**Left alone, as instructed and for the reason the harvest gave:** Lampenflora 26563 (magic),
Luminous snaggler 26566 (magic) and Liverworts 26567 (Ranged). The cache agrees — their combat class
param 26 reads 3, 3 and 2 against 1 for the five melee ones — and the engine's generic profile
expresses melee only. The acceptance asserts they still resolve to nothing, with the reason
*"missing authored combat row"* rather than silently.

**The identity gate was NOT waived.** It would have been easy to justify (this is the authored
channel, and Necromancy does supply its own profiles), and it turns out to be unnecessary: of the
362 identities this table places the validity verdicts measure 248 `SAME`, 99 `UNVERIFIABLE`, 11
`REPURPOSED` and 4 `RENAMED`, and **every one of the ten that carries an `Attack` option is
`SAME`** — the eight Anachronia Slayer creatures and the Menaphos Jackal 1994 and Vulture 3675. So
the five dinosaurs became fightable purely by gaining a data row, and `Native950ModernAreas` hands
`addAuthoredNpc` a null profile so the world's own `combat.register(npc)` answers with the gate
intact. A creature a future cache repurposes cannot be armed by a placement table.

---

## 7. What is NOT placed, and why

Everything the four harvests recorded as unplaceable stays unplaceable; the reasons are theirs and
are summarised here so the count reads honestly.

**Refused by phase 2 itself (10 rows):** the 2 cross-area duplicates, 4 of the 5 fallen heroes (§5.1)
and 4 second pins of a once-per-world character (§5.5).

**Refused by phase 1, carried forward:**

| area | not placed | why |
|---|---|---|
| um | 17 owls and a parrot | `id = No` + an `objectid`: scenery, not NPCs. They need an object pass. |
| um | 13 named NPCs | the wiki publishes prose ("wanders", "on the docks") and no coordinate |
| anachronia | 13 pages (Rex Matriarchs, Raksha, The Keeper, the Iaia dream cast) | instanced; `mapID=-1` in instance coordinate space with no world anchor |
| anachronia | 2 Orthen observation-outpost pins | `mapID=731` has no landmark shared with the 950 map, so no origin could be derived honestly |
| anachronia | the 60 Ancient zygomite sites | the coordinates are published, the *identity* is not — eight ids share the name and the page never says which stands where |
| anachronia | Bograda Rex, 25 further pages | an activity spawn marked by a barn square; or no published coordinate |
| menaphos | **the whole Sophanem Slayer Dungeon, 109 pins** | five of its seven map squares are absent from the 950 cache (`terrain=false locs=false`), a world-wide index-5 sweep finds nothing there, and the 11 pins that "pass" collision land in Pyramid Plunder |
| menaphos | the Sophanem surface, 115 pins | already populated by 93 inherited rows across 40 ids; re-placing would double the city |
| menaphos | 20 rows | already spawned in the same region by `spawns.json` (Crimson skillchompa, Crocodile) |
| menaphos | 27 pages | scenery pins, `location = N/A` pets, cutscene-only actors, the six rotating Cats of Menaphos (six shared spawn points, one cat per day — the pairing is not published), and Wafa, whose wiki id 24554 does not exist in this cache |
| digsites | 20 entries / 58 identities | no published coordinate; includes the 19 Order of Dis and Dagon, pinned only on local maps 726 and 724 for which no origin could be *verified* |
| digsites | 44 quest and world-event forms | Battle of the Monolith, Desperate Times, Twilight of the Gods and the rest: content that exists only inside a quest |
| digsites | 3 collectors | Art Critic Jacques, General Bentnoze and General Wartface are already in `spawns.json` |

---

## 8. Two pre-existing defects found in my area, and fixed

Both were reproduced on the **unchanged** branch point: `git worktree add --detach wt/npcplace-base
d62ff35`, full compile, run. They are not regressions from this branch.

### 8.1 `Native950WorldAcceptance` has been RED since merge round 2

Baseline failure, identical on `d62ff35` and on this branch before the fix:
`AssertionError: Spawn whitelist differs from independent species fixture: 26558`.

Cause: the Slayer branch's `73de93c` added nine Slayer-master rows to `data/npcs/spawns.json` and the
acceptance's own `SKILL_SPECIES` fixture was never updated to match. Re-measured with
`tools/npcplace/SpawnWhitelistProbe.java`, which computes the fixture's three columns exactly the way
the acceptance does:

| id | fixture had | measured | change |
|---|---|---|---|
| 1598 Chaeldar | `{1598,0,0,0}` | `{1598,1,0,1}` | gained its first row |
| 8464 Mazchna | `{8464,0,0,0}` | `{8464,1,0,1}` | gained its first row |
| 8461 Turael | `{8461,1,1,0}` | `{8461,2,1,0}` | gained a second row |
| 20112 Morvran | `{20112,1,0,0}` | `{20112,2,0,0}` | gained a second row |
| 26558 Laniakea | absent | see below | row removed instead |

`result.extraSafe` moved 710 → 712 accordingly, and the PASS line's "+7 Slayer masters" is now "+9".
`Native950WorldAcceptance` passes end to end after the fix, including its authored-population stage
with all 669 of this pass's rows live (its `loadAuthoredRegions` now loads the 97 modern-area regions
and expects 19 + 669; the live count matches exactly in both passes).

### 8.2 Laniakea was spawned 1,900 tiles from Anachronia, at the wiki's display coordinate

`spawns.json` carried `{"npcId":26558, "location":{"x":3924,"y":4274,"z":0}}`. That is **the
RuneScape Wiki's Anachronia display-frame coordinate**, not a game tile — the exact trap
`anachronia-report.md` §2 documents. Proof, not inference: this pass's own Laniakea row cites
`{{NPC map}} 1 @ wiki 3924,4274` and places her at `5460,2354` — the identical pin with
`real = wiki + (1536,−1920)` applied. And the scenery confirms it: 3924,4274 is surrounded by four
`Potted Plant` objects (id 60035) in region 15682, while 5460,2354 is base-camp ground with 646
non-zero clip masks per 1024.

**The `spawns.json` row is removed.** Her placement now has one owner, the modern-area table, at the
right tile. (Removing it is also what makes §8.1's whitelist audit consistent, since 26558 leaves
`native947SpawnIds()` entirely.)

### 8.3 Two other pre-existing acceptance failures, NOT fixed here

Both reproduce identically on `d62ff35`, both are unrelated to NPC placement, and both are left for
their owners:

* `Native950InventionFourthPassAcceptance` — *"Version-5 Invention block is not u16(20) + 20 bits +
  u8 progress"*. A save-schema offset, almost certainly moved by the quest block
  `quest/cooks-assistant` appended to the consolidated version-5 layout.
* `Native950MagicFourthPassAcceptance` — *"A tampered autocast spell id was accepted"*.

---

## 9. Verification

### 9.1 What was run

| | result |
|---|---|
| `s4_compile npcplace` | clean, exit 0 |
| `Native950ModernAreaAcceptance` | PASS, 11,782 real-cache checks |
| `Native950ModernAreasTest` | PASS, 12 tests |
| All 71 `Native950*Acceptance` programs | 69 pass; the 2 failures are pre-existing (§8.3, §9.3) |
| The whole JUnit suite (all four `tests/` roots, 167 classes) | **1,691 run, 0 real failures** |
| `check-eol` method over the whole branch diff | 0 rewritten files |

The unit suite is 1,691 tests on this branch against 1,679 on the baseline — exactly the 12 this
pass adds — and both runs report the same three non-failures: `ClientSessionSelfTest` and
`Native950ProtocolTest` are helper classes with no `@Test` methods that a `*Test.class` glob picks
up, and `Native950ClassScanTest.getClassesLoadsEveryScannedNameOnce` is the classpath artefact
`STATUS.md` already documents ("duplicate class from the directory and jar passes"; it does not
reproduce under gradle). `s4_test` can only compile `tests/modern947`, so the suite was run with a
script that compiles all four test source roots the way gradle does
(`temp/skills4/out/npcplace-alltests`).

The acceptance boots the read-only cache, runs on the world thread with
`-Dvalthyron.native.verifyCache=true`, and covers: the table's shape and pin coverage; the dedupe and
every dropped-row decision; all twenty shells refused and all twenty children renderable; the five
melee profiles against both the wiki and the cache params, with the three ranged/magic ones still
refused; the whole 669-row population spawned and checked row by row (right tile, right size, right
id, diagnostic definition, authored channel, live region registration, wander preserved); the live
`populateRegion` hook and its idempotence; a temporary player on an embedded channel actually being
told about the authored NPCs; and the cap refusing the 2,049th NPC.

Because the branch's `data/` is not synced to `Valthyron952/data` until deploy, the acceptance takes
an optional second argument naming the data root. After `sync-to-project.sh` it needs no argument and
`run-acceptances.sh` drives it unchanged.

### 9.2 The new assertions were shown to have teeth

Each mutation was applied, run, and reverted. Every one produced a failure naming the right thing.

| mutation | result |
|---|---|
| duplicate one table row | 3 unit tests fail, first `noRowIsPlacedTwice` |
| put a varbit shell (13109) back in place of its child | 2 unit tests fail; acceptance `shells()` fails |
| apply the Anachronia frame transform a second time to one row | `anachroniaRowsAreInTheIslandsRealCoordinateBox` fails |
| set one wander radius to 9 | 2 unit tests fail |
| give one id a second name | `everyIdentityHasOneName` fails |
| corrupt one SHA-256 pin | `IllegalStateException: Unpinned modern-area NPC: 613 …` |
| change one `cacheName` | `IllegalStateException: Modern-area spawn name drifted: 30186 … Zamorak …` |
| delete the 26559 combat row | `No melee profile for 26559: missing authored combat row` |
| change 26560's `maxHit` to 1200 | `Wrong max hit for 26560: 1200` |
| spawn one tile east of the table | `No entity for row 30186:1111:1777:1` |
| remove the idempotence guard in `place()` | `A second announcement of region 12843 duplicated its NPCs` |
| put `MAX_AUTHORED_NPCS` back to 256 | `Only 256 of 673 rows reached the world`; the ceiling unit test fails |

A control run after each restore passed.

### 9.3 Acceptance batch

71 programs run against this branch, each with the branch's own `data/` root. **69 pass. The two
failures are the pre-existing ones in §8.3**, each reproduced on the unchanged `d62ff35` baseline
worktree (`temp/skills4/wt/npcplace-base`, created detached, compiled and run, then removed).
`Native950WorldAcceptance`,
`Native950NecromancyAcceptance`, `Native950NpcSkillsAcceptance`, `Native950DiagnosticSpawnsAcceptance`,
`Native950AgilityFourthPassAcceptance`, `Native950MeleeFourthPassAcceptance` and
`Native950SlayerAcceptance` — the ones that touch the NPC roster, the authored channel or combat
data — all pass.

---

## 10. Probes (all re-runnable)

Under `tools/npcplace/` in the worktree, run with
`s4_probe npcplace <file> <MainClass> <cache> [args]`:

| probe | what it establishes |
|---|---|
| `ModernAreaNpcProbe` | per-id identity, transforms, varbits, options, `createNative950Diagnostic` verdict and SHA-256; per-row footprint collision, nearest legal tile and plane mask density. Reproduced the harvest's 86 collision failures and its Um lake/cave densities exactly. |
| `ModernAreaChildProbe` | the twenty transform children: concreteness, varbit index, size, options, collision on the shell's tile |
| `ModernAreaDinoProbe` | every client-script parameter of the eight Anachronia Slayer creatures (14, 26, 29, 641, 2848, 2865 …) |
| `ModernAreaTileProbe` | tile collision, mask, plane density and named scenery in a box — the evidence behind §5.2 and §8.2 |
| `ModernAreaValidityProbe` | the `Native950IdValidity` verdict for every placed identity, and the reason for each non-`SAME` one |
| `ModernAreaTableGenerator` | regenerates the shipped table and pin file from the four harvest TSVs; every name and hash is read from the cache, not copied |
| `SpawnWhitelistProbe` | the Slayer-master rows in `spawns.json` and the three `SKILL_SPECIES` columns each needs — the evidence behind §8.1 |
| `QuestGateProbe` | whether the cache's quest catalogue names the Menaphos gate quests, and their keys |

---

## 11. What a player will actually see, and what will not work

**City of Um** — 57 more residents around Necromancy's nineteen: Austin's taxidermy, Bart's pub with
Aya and Grant and the Dead Beats on the bandstand, Dominique's bakery, Thalmund's cart, Doctor
Gehirn's clinic, Zanker in the Zom-Bank now flanked by both zombie bankers, Death, the Former Master
Crafter, the two skillcape spirits, Ed's boat hire, the Ferryman's five stations, Selene's graveyard,
the eight recruitable ghost rats roaming on radius 2, Hazelmere inside the owlery with Turael on the tile outside it, and
Malignius Mortifer and Ted at the ritual site. Sostratus has moved from Lupe's stall to Buried
Bargains where the wiki puts him. *Won't work:* nobody can reach Deano and Sammy on Lake Mnemosyne
(boat hire is unbound); Seradoomin, Spicy Flower and Wall stand in the troll cave interior that
nothing can walk into (the `Enter` transition on object 126997 is still unwired, as are the fourteen
trolls outside it); only one of the five fallen heroes is there.

**Anachronia** — 285 rows. The base camp is populated for the first time: Giles, Laniakea the Slayer
master, Alpheus, Eliza, the Spa owner, Mr Mordaut, four guards and the four shop assistants, all as
their built forms. The island's wildlife is there — jadinkos on their vines, salamanders, poison
frogs, grenwalls, pawyas, hermit crabs, warblers and butterflies — along with the nine Big Game
Hunter arena dinosaurs, the Ranch Out of Time with its rotating market trader, and the two north
excavation archaeologists. **And the Slayer band is now fightable:** feral, brutish, venomous and
ripper dinosaurs and devil's snares have real combat profiles with the wiki's life points and max
hits. *Won't work:* lampenflora, luminous snagglers and liverworts are visible but will not fight —
they attack with magic and Ranged, which the generic combat loop does not support; three individual
dinosaurs (two feral at 5537,2514 and 5573,2502, one venomous at 5392,2542) are inert because their
published tile is clipped; the base camp appears fully staffed rather than being built up.

**Menaphos** — 247 rows and the city stops being empty: Menaphite guards, citizens, workers and
beggars filling all four districts, 99 of its 113 distinct names being one-off characters, the marketeers, the bankers and
Grand Exchange clerks, the Jack of Spades, Osman, Ambassador Jabari, Grand Vizier Hassan, the fixed
cats, Raja the elephant, the Desert goebie camp, and the Golden Palace throne room interior (Acenath,
Bes, Eshe, Selma, Sergeant Wadjmos and the royal guards) far to the north-west where the cache really
puts it. Jackals and vultures north of the gates fight properly. *Won't work:* nothing is gated — the
whole city is open with no Jack of Spades and no reputation; 31 of these rows resolve to definitions
with no menu options at all, which is faithful to the cache but will look broken; and the Sophanem
Slayer Dungeon is simply not in this cache, so none of its 109 creatures exists.

**Archaeology dig sites** — 80 rows across Kharid-et, the Infernal Source, Everlight, Stormguard,
Warforge, Orthen and the Archaeology Campus: site managers, Dr Nabanik, Viko and Liam underground in
the Kharid-et fort, the six Ghost legionaries and two praetorians, the five Keshik ghosts on
Stormguard plane 1, the Campus tutors and students, and eleven of the fifteen Archaeology collectors.
*Won't work:* **the collectors will not trade and will not show a collection log** — the 79-collection
log and its reward screens are unbound, so clicking `Archaeology collection` does nothing. Placing
them buys the map icons and the fixed points the feature will attach to. The five Keshik ghosts stand
on the urns the wiki pins them to, which is where they appear, not a walkable tile.

**Across all four areas:** most of these NPCs have a `Talk to` option and no bound dialogue, so
talking to them will do nothing unless another branch already bound that character. That is the
single most visible gap and it is a dialogue-pass problem, not a placement one.

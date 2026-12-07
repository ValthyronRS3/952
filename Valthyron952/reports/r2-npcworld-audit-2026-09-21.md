# r2/npcworld audit - the world's missing NPC population (21 September 2026)

Baseline commit `bf168e8`. Worktree `temp/top50/wt/npcworld`, branch `r2/npcworld`.
Every claim below was re-derived in this worktree; nothing is taken from the brief on trust.

> **Round 2 note (21 September 2026).** The "full takeover" this audit describes was measured
> afterwards to delete 985 creature placements outright (430 identities across 96 regions). The
> shipped rule is now the **hybrid** takeover: a legacy row stands down only when a table
> re-places that identity in that region. See section 10 of `r2-npcworld-2026-09-21.md`.

## 1. The defect, verified

Eleven wiki-derived NPC overlay classes exist under `game/com/rs/game/player/client/`, each with a
`populateRegion(int)` that places its rows and a `suppresses(int,int,String)` that declares the
region a full takeover of the legacy `spawns.json` channel.

**Neither method had a single production caller.** Verified with
`grep -rn "Native950<Area>\." --include=*.java .` over the whole worktree, per class:

| class | references outside its own file |
|---|---|
| `Native950Cities` | `tools/npcplace/CitiesProbe.java` only |
| `Native950Lumbridge` | `tools/npcplace/LumbridgeOverlayProbe.java` only |
| `Native950Ardougne` | none |
| `Native950Falador` | none |
| `Native950Varrock` | none |
| `Native950Havenhythe` | none |
| `Native950Rellekka` | none |
| `Native950Yanille` | none |
| `Native950Taverley` | none |
| `Native950AlKharid` | none |
| `Native950Edgeville` | none |

`Native950World.drainSpawnRegions()` calls `Native950ModernAreas.populateRegion` (which is why
Menaphos, Anachronia, the dig sites and the City of Um do have NPCs) and thirteen other
populators, and none of the eleven.

The `-D` flags are not the problem: `Start-950Server.ps1` line 39 already passes
`-Dvalthyron952.lumbridgeOverlay=true -Dvalthyron952.havenhythe=true -Dvalthyron952.varrock=true
-Dvalthyron952.falador=true -Dvalthyron952.edgeville=true -Dvalthyron952.alkharid=true
-Dvalthyron952.ardougne=true -Dvalthyron952.yanille=true -Dvalthyron952.rellekka=true
-Dvalthyron952.taverley=true -Dvalthyron952.cities=true`. The population has been switched on and
unreachable at the same time.

## 2. How many rows are stranded - measured, not estimated

`tools/npcplace/CityCorpusProbe.java` loads every table against the installed read-only 950 cache
(so each row has already passed its SHA-256 pin check and its `NPCDefinitions.name` comparison)
and counts what survives:

| table | rows | regions |
|---|---|---|
| `Native950Cities` (34 areas) | 2,739 | 120 |
| `Native950Ardougne` | 454 | 12 |
| `Native950Falador` | 277 | 11 |
| `Native950Lumbridge` | 260 | 6 |
| `Native950Varrock` | 214 | 13 |
| `Native950Havenhythe` | 160 | 26 |
| `Native950Rellekka` | 122 | 8 |
| `Native950Yanille` | 84 | 4 |
| `Native950Taverley` | 79 | 5 |
| `Native950AlKharid` | 72 | 2 |
| `Native950Edgeville` | 62 | 3 |
| **eleven overlays** | **4,523** | 197 distinct |
| `Native950ModernAreas` (wired already) | 669 | 97 |
| **all twelve tables** | **5,192** | 286 distinct |

(The brief's 5,241 counts raw table lines; 4,523 + 669 is what actually loads and verifies -
`Native950Cities` drops boundary rows two of its 34 areas both pin.)

Per area inside the bulk loader: apeatoll 185, gwd1 404, prifddinas 257, draynor 150,
edgevilledungeon 171, taverleydungeon 171, gwd2 135, burthorpe 110, portsarim 110,
lumbridgeswampcaves 80, canifis 75, mosleharmless 73, mosleharmlesscaves 71, brimhaven 70,
taibwowannai 67, pollnivneach 65, lunarisle 59, gutanoth 55, musapoint 52, kalphitehive 38,
rimmington 36, jatizso 35, catherby 30, barbarian 30, nardah 30, neitiznot 31, seers 27,
lletya 26, witchaven 24, senntisten 24, etceteria 18, shilo 16, camelot 7, brimhavendungeon 7.

## 3. The cap is the hard part - what actually happens to an authored NPC

`Native950World.MAX_AUTHORED_NPCS` was **2,048** and `addAuthoredNpc` **throws**
`IllegalStateException` at the ceiling.

Are authored NPCs ever freed as a player travels? **No.**

* `Region.unloadMap()` exists (`game/com/rs/game/Region.java:832`) and **has no caller anywhere in
  the tree** (`grep -rn "unloadMap"` finds the definition and one comment in
  `Native950WorldSpawns.java`). Regions are never unloaded.
* `Native950World.clearNativeNpcs()` is the only thing that empties `authoredNpcs`, and its own
  comment says it runs when the last character leaves the world.
* Each overlay's `forget()` only drops NPCs the world has *already* finished; nothing calls it
  region-by-region.

So the working set is not "the regions the player currently has loaded". It is every region anyone
has visited since the world started, and a world tour reaches the whole authored corpus. The cap
must therefore cover the corpus, or per-region release must be invented - and inventing region
unload means touching `Region`/`World` lifetime, which eleven merging branches share.

Two more facts bound the choice:

* `Native950ModernAreaAcceptance.cap()` already asserts
  `MAX_AUTHORED_NPCS <= Settings.SV_NPCS_LIMIT / 4`, i.e. **8,191**.
* The real structural limits are far above: `EntityList` is 32,767,
  `World.addNative950Npc` refuses at 65,534, and the only limit a populated world can reach is
  `Native950NpcInfo.MAX_LOCAL_NPCS = 255`, which is **per viewer over a 15-tile box**, not
  world-wide. The densest 3x3 block of authored regions holds 454 rows across 9 regions
  (`CityCorpusProbe`), so a single viewer's 15-tile box stays far under 255.

**Decision: raise the ceiling to 8,191 and prove the tour stays under it, rather than invent region
unload.** Recorded with its measurement in the report.

## 4. Everything else the wiring exposes

**(a) Half the populators throw out of the tick.** `Native950Canoes`, `Native950CharterShips`,
`Native950Clues`, `Native950IngredientGuides`, `Native950KaramjaFerry`, `Native950MagicCarpets`,
`Native950SheepShearer`, `Native950Transports`, `Native950Tutorial`, `Native950AgilityCourses`
call `addAuthoredNpc` with no `try`, and several also `throw new IllegalStateException` on a
blocked anchor. In `drainSpawnRegions` one of those aborts every later populator for that region
*and* the legacy `spawnRegion` call, and the exception escapes into `worldTick`. A cap refusal
would have done exactly that. This must be isolated per populator.

**(b) Cross-table double placement.** Each table dedupes only against itself
(`find(row)` over its own `population` list). `CityCorpusProbe` finds **15 `(id,tile)` pairs two
tables both claim**: 8 Falador/Taverley, 5 Cities/Yanille, 1 Cities/ModernAreas,
1 Falador/ModernAreas. Wiring the eleven without a cross-table rule stacks two identical NPCs on
each of those tiles. 18 regions are claimed by more than one table.

**(c) Double placement against the legacy channel.** This is what `suppresses` is for and it was
never called, so every covered region would get both the wiki rows and the surviving 910 rows.

**(d) No boot-time verification.** None of the eleven `verifyCacheBindings()` methods is called by
`com/rs/tools/modern/Native950CachePreflight`. A drifted pin would surface as a silent region-time
exception, not a build failure. Measured: all eleven verify clean against the installed cache in
11.7 s (`tools/npcplace/CityPinProbe.java`).

## 5. Out of scope / out of reach

* The 63% legacy `spawns.json` refusal rate (rows refused by `Native950IdValidity` as repurposed,
  renamed or undecodable) is the **npcwiki** stream's, not this one's.
* Region unload / per-region NPC release is deliberately not built here: it changes shared world
  lifetime during an eleven-branch merge, and the cap measurement shows it is not needed.
* No live signed-in client verification is possible from this worktree; everything is proven from
  decoded NPC_INFO frames on an embedded channel.

## 6. Plan

1. New stream-owned `Native950CityPopulations`: the single production caller, with placement
   order, cross-table dedupe, per-area failure isolation, counters and pin verification.
2. `Native950World.drainSpawnRegions` - wire it after `Native950ModernAreas` and before
   `spawnRegion`; isolate every populator's failure.
3. `Native950World.spawnRegion` - consult `suppresses` per row, count refusals as `wikiOverlay`.
4. `Native950World.MAX_AUTHORED_NPCS` 2,048 -> 8,191 with the tour measurement.
5. `Native950CachePreflight` - verify all eleven tables at build time.
6. `Native950CityPopulationAcceptance` - decoded NPC_INFO proof in Lumbridge and Varrock, takeover
   proof, re-entry and leave/return stability, a scripted tour for the cap.

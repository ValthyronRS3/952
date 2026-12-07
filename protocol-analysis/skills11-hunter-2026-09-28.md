# SKILLS11 - Hunter report (28 Sep 2026)

Branch `q/hunter` (worktree `temp/skills11/wt/hunter`), base `9158f99`, head `8ad4efa` (5 commits).
The current RS3 wiki is the source for every value below; the pages were fetched on 28 Sep 2026 into `temp/skills11/wiki`.
XP is exact 1x wiki XP. No FeatureState tags were used (125-129 left free): nothing here needs saving, because retail
trails, pits, traps and chases do not survive a logout either.

## 1. What was implemented

| Technique | Wiki pages | Values (level / XP / loot) | Code |
|---|---|---|---|
| **Tracking** (noose wand) | Tracking, Hunter#Tracking, Polar kebbit, Common kebbit, Feldip weasel, Desert devil, Razor-backed kebbit, Noose wand | polar kebbit 1 / 17.5, common kebbit 3 / 41, feldip weasel 7 / 54.5, desert devil 13 / 93, razor-backed kebbit 49 / 470; loot bones 526 + raw beast meat 9986 + polar 10117 / common 10121 / feldip 10119 / desert devil 10123 fur, or long kebbit spike 10107 | `Native950HunterTracking`, `resources/native950/hunter-tracking-950.tsv` |
| **Pitfall trapping** | Pitfall trapping, Spined larupia, Horned graahk, Sabre-toothed kyatt, Teasing stick | larupia 31 / 165, graahk 41 / 231, kyatt 55 / 315; big bones 532 + either the tatty (10093/10097/10101) or the perfect fur (10095/10099/10103), perfect "approximately one-fourth of the time"; logs + knife (tool belt counts); teasing stick in the backpack; "will not jump the same pit twice" | `Native950HunterPitfall` |
| **Magic box** | Magic box | imp 71 / 450; the magic box 10025 becomes an Imp-in-a-box (2) 10027 (the box is not returned); black/red/white/yellow beads bait it; no catch while the owner stands on the box; Hunter trap-count table | rows in `hunter-creatures-950.tsv` / `hunter-traps-950.tsv`, `Native950HunterTraps` |
| **Rabbit snaring** | Rabbit snaring, White rabbit, Skilling success chance | white rabbit 27 / 144; raw rabbit 3226 + bones 526 + rabbit foot 10134 (+ the existing POF 1/50 cottontail); teasing stick flushes one rabbit from another burrow of the ring, a ferret flushes one from every other burrow; success = wiki skilling-success function with the page's low/high: catch 56/368, ferret retrieval 192/256 (a failed retrieval loses the ferret) | `Native950HunterRabbits`, `Native950HunterChance`, rows in the trap tables |
| **Rare implings** | Implings, Pirate/Divine/Zombie/Crystal/Ghost impling, each "... impling jar" page | pirate 76 / 497, divine 79 / 520, zombie 87 / 585, crystal 95 / 820, ghost 68 / 442; full jar tables (pirate "after Pieces of Hate" table which the page says is always used, + 1/1000 pirate hook; zombie /30 incl. the 33/100 ogre-bone split and 1/3000 monkey skull; crystal /500; ghost /256; divine: guaranteed energy 19/20 80-120 or 1/20 800-1200 of the top harvestable tier + /101 main table with Divination-tiered porter/restoration/energy rows) | `Native950HunterRareImplings`, `resources/native950/hunter-rare-implings-950.tsv` |
| **Impling jar return** | every impling jar page ("Impling jar ... 9/10") | the empty jar now comes back 9/10 of the time for every impling (was 3/4) | `Native950Implings.loot` |
| **Charming moths** | Charming moth, Hunter#Charming moths | barehanded, 88 Hunter + 83 Agility, 570 Hunter + 90 Agility XP per catch, gold 4/10 / green 3/10 / crimson 2/10 / blue 1/10 charm; the moth can be caught repeatedly before it flees; the twelve wiki LocLine pins spawned | `Native950HunterCharmingMoths` |

### How each technique binds the real 950 scene (retail interfaces/objects)
- Tracking uses the real placed scenery and the cache's own track visuals. `tools/Native950HunterTrackGraphProbe.java`
  decoded, for the five hunter areas, every Burrow/Hole [Inspect], hiding place (Plant / Jungle plant / Cactus / Rockslide /
  Tunnel / Hollow log [Inspect]; Bush / Snow drift / Disturbed sand [Search, Attack]) and every varbit-driven track multiloc
  (8-entry transforms, values 3..6 show the track models, e.g. 19484-19491, polar 19723-19749). Each varbit is one trail
  segment; its two end spots are inferred from the segment's extreme tiles (77 segments, 12 burrows). A player's trail is
  a private path of 3-4 segments ("4-5 successful searches") ending in an Attack-able hiding place; each revealed segment's
  varbit is set for that player only (retail-style private tracks) and cleared when the trail ends.
- Pitfalls use the real pit multilocs 19253-19268 (varbits 3128-3143, Rellekka 19253-19258 kyatt, Feldip 19259-19263
  larupia, Karamja 19264-19268 graahk). Value 0 = Pit [Trap] 19227, 1 = Spiked pit [Jump, Dismantle] 19228,
  2 = Collapsed trap 19229, 3 = the area's Collapsed trap [Dismantle] with the creature (19232 larupia, 19231 graahk,
  19233 kyatt). The varbit is published to the pit's owner only.
- Magic box: laid 19223 [Deactivate, Investigate], failed 19224 [Deactivate], caught 19226 [Retrieve]; inventory option
  "Activate". Rabbit snare: 19333 [Dismantle, Investigate], broken 19334 [Dismantle], caught 19335 [Check]; burrows 19337
  [Flush] (the three six-burrow rings of Piscatoris are found by clustering the placed burrows).
- Every new identity is SHA-256 pinned in `hunter-fourthpass-950.properties` (tools/Native950HunterSkills11Probe.java);
  loot items of the rare implings are checked by cache name (`Native950HunterRareImplings.drifted()`).

## 2. Shared-file insertions (all marked `// SKILLS11 hunter`)
- `Native950Interactions.java` - 1 line: the backpack item route accepts `"Activate"` as well as `"Lay"` for Hunter trap
  items (magic box). No other router change: objects/NPCs/ticks enter through the existing Hunter hooks
  (`Native950HunterTraps.handles/interact/tick`, `Native950Hunter.isCatchable/start`, `Native950Implings.isJar/loot`), each
  of which now calls `Native950HunterSkills11` with one marked line.
- `Native950SkillNpcPopulation.java` - 2 lines: spawn admission for the new catchable NPCs
  (`Native950HunterSkills11.populationCandidate/populationVerified`).
- `data/npcs/spawns.json` - append-only: 45 overworld imp 708 pins (wiki Imp NPC map), 6 sabre-toothed kyatt 5103 pins
  (wiki Sabre-toothed kyatt map; none existed), 12 charming moth 23139 pins (wiki LocLine). The previous last row only
  gained its trailing comma.
- `tests/modern947/Native950SkillNpcPopulationTest.java` - outside-scope admitted count 462 -> 476 (+3 imp ids, +10 rare
  impling ids, +1 charming moth).
- Hunter-owned files extended: `Native950Hunter`, `Native950HunterTraps` (MAGIC_BOX/RABBIT_SNARE kinds, bead bait,
  Deactivate/Retrieve, no box returned on an imp catch, rabbit-snare API), `Native950HunterCreatures` (enum + "-" npc list +
  Retrieve/Deactivate morph options), `Native950Implings` (rare jar delegation, 9/10 jar), `hunter-creatures-950.tsv`
  (+2 rows), `hunter-traps-950.tsv` (+2 rows), `Native950HunterTablesTest` (item-trap count 4 -> 6, rabbit row has no NPC).
- No shared acceptance counters changed.

## 3. Tests (exact results)
- JUnit gate against the full build: **OK (3194 tests)**, 345 suites (baseline 3187; +7 in the new
  `Native950HunterSkills11Test`: tracking areas, trails from every burrow, pitfall table, magic box + rabbit rows, rare
  implings incl. table denominators and Divination tiers, charming moth table, skilling success function).
- New `Native950HunterSkills11Acceptance` **PASS** (real 2721 scene, pinned RNG): common kebbit burrow -> 3 real track
  segments (varbits shown/cleared) -> bush, level gates 3/49, 41 XP + loot; Feldip pit 19261 (varbit 3136) build/tease/
  jump-over rule/fall/dismantle, 165 XP + big bones + fur, kyatt gate 55; magic box gate 71, bead, imp caught, Retrieve
  for 450 XP + Imp-in-a-box (2); rabbit ring of six, gate 27, teasing-stick escape (broken snare), ferret flush + catch,
  144 XP + loot, lost ferret; zombie impling gate 87, 585 XP, jar loot; divine tiers; charming moth 88/83 gates,
  570 + 90 XP, charm table. Fails on master (the classes do not exist there).
- Related acceptances (gate, full build): Native950HunterTrapsAcceptance, Native950ImplingsAcceptance,
  Native950ThievingHunterAcceptance, Native950DndAcceptance, Native950DndPass2Acceptance (jadinkos), Native950ArcAcceptance,
  Native950ArcPass2Acceptance (tortles), Native950NpcSkillsAcceptance, Native950FishingCookingAcceptance -
  **10 passed, 0 failed of 10**.
- `q_check_eol hunter`: 0 rewritten files.

## 4. Approximations (wiki silent) - declared in code as `APPROX`
- Track look: the four track models per segment (varbit values 3..6) are undocumented; value 3 is used for all.
- The final noose at the end of a trail always succeeds (no published failure chance for kebbits).
- Pitfall: fall chance uses the port's declared box-trap curve (35% floor, +2/level over the requirement, worn boosts);
  pit lifetime 500 ticks, collapse 5 ticks, chase 100 ticks, jump range 8 tiles; the jump is a teleport across the 2x2 pit
  (no jump animation bound).
- Magic box bead bait uses the box-trap +30% bait bonus (the page only says beads "increase the catch rate").
- Rabbit snaring: an escaping rabbit leaves the Broken snare morph; the rabbit's run (spotanims 943-946) is not drawn;
  trap smoking (57/379) is not offered because the port has no trap smoking.
- Rare implings: catch chance = the existing impling curve; crystal triskelion row gives a random fragment and the thinker
  row gloves-or-boots at random (the wiki's "one that isn't owned" needs ownership tracking).
- Charming moths: catch chance = the port's barehanded curve; flee 1 in 4 after a catch; the "rare" triskelion row is not
  rolled (no rate published).
- Ghost impling XP: the Implings table prints 422, the Ghost impling page's Hunter info says 442 - 442 is used.

## 5. Still missing vs the wiki (and why)
- **Big Game Hunter** (Anachronia, 75-110 Hunter / 55-91 Slayer, boss-like quarry mechanics): not built - a full activity
  with its own tracking, lures and combat-like phases; too large for this pass.
- **Kami** (Arc bakami/orokami), **charm sprites** (yaktwee stick + sprite lure + shaking neverberry bushes), **scarab
  catching** (Het's Oasis), **birdhouses** (Havenhythe; plots exist in the cache but the wiki's Havenhythe rework data was
  not ported), **jackalope** rabbit row (32/202, Havenhythe burrows not placed), **jadinko tracking** (D&D-owned).
- **Penguins**: the wiki penguin is NPC 8688-8692 in the Penguin Hunter area (plane 1, ~2720,4012, after Hunt for Red
  Raktuber) with tracking 45/250 (success 236/984), net 50/250, deadfall 51/210, box 56/150. The existing NET row uses NPC
  5428 (which has no spawns). The area's Boulder [Set-trap] 43462 anchors, burrows 43244-43246 and snowdrifts 43247-43267
  exist in the cache. Needs multi-technique creature rows (one NPC, four trap kinds) and the quest travel; not done.
- **Taverley Hunter area** polar kebbit tracking (only the Rellekka polar area is in the tracking table).
- **Pitfall creature attacks** (teased creatures hitting the player): NPC combat AI is engine work - not done (engine).
- **Imp-in-a-box banking** ("Bank"/"Talk to" on 10027/10028) and Puro-Puro's magic-box refusal: not built.
- **Rare impling world spawns**: the wiki gives no pins (they roam "throughout Gielinor"); the port has no dynamic impling
  spawner, so pirate/divine/zombie/crystal/ghost implings are catchable and lootable but not placed. Pirate impling's
  Rocking Out gate is coded (`rockingOutDone`) and open because the quest is not native.
- The existing 12 implings still use the 910 loot buckets (only their jar return was corrected).

## 6. Live checks for the user (dev commands)
- Tracking: `;;tele 2322 3574` (common kebbit burrow 19493), `;;nxt` level Hunter >= 3, Inspect the burrow, follow the
  drawn tracks, Attack the bush. Razor-backed: `;;tele 2353 3593` (49 Hunter). Polar: `;;tele 2716 3818`.
  Desert devil: `;;tele 3396 3104`. Feldip weasel: `;;tele 2525 2887`.
- Pitfall: `;;tele 2536 2899` (Feldip pit 19261), bring logs + teasing stick, Trap the pit, Tease a spined larupia, stand on
  the far side and Jump. Graahk pits `;;tele 2771 3002`, kyatt pits `;;tele 2730 3786`.
- Magic box: get a magic box (10025) + a bead; `;;tele 2610 3126` (Yanille-north imps), Activate, step off the box.
- Rabbits: `;;tele 2330 3535` (south Piscatoris ring), lay rabbit snares next to burrows, Flush another burrow with a
  teasing stick or ferret in the backpack.
- Charming moths: `;;tele 3372 3740` (Wilderness, 88 Hunter / 83 Agility, no net wielded).
- Rare implings: spawn one with the dev NPC command if available (no world spawns) and catch with a wielded net + impling jar.

## Coordinator note (merge, 28 Sep)
The imp magic-box row (708/709/6211), the rare implings and the charming moths made 708, 709, 6211, 7845 (pre-existing pirate impling row) and 23139 (charming moth) skill population candidates. `Native950WorldAcceptance` (known failing) has an independent species fixture; it gained rows for those ids (extraSafe 712 -> 784) so it fails again on its baseline assertion (NPC 20112) and not on the new candidates.

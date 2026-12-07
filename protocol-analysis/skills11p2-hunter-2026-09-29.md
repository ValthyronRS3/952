<!-- skills11p2 hunter report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Hunter (29 Sep 2026)

Branch q2/hunter, head 06efc80, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED (partial scope, reported honestly). I checked these against the wiki, and both match:
  - Charm sprite XP is 145.5 / 222 / 400, and 1,000 sprites unlock the enhanced yaktwee stick (Charm sprite).
  - The arcane apoterrasaur's secondary XP is 800 (Arcane apoterrasaur infobox).
- Merge:
  - Two Interactions hunks were unioned: imp-in-a-box item-on-item, and the worn Hunter cape Activate.
  - The spawns.json row (Yaktwee 12337) was unioned and its commas fixed.
- The agent reported DndPass2 as a clock flake. The merged gate result is in the pass overview.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Hunter report (29 Sep 2026)

Branch `q2/hunter` (worktree `temp/skills11p2/wt/hunter`), base `f15ca7d`. Every value below comes from the current RS3 wiki,
fetched on 29 Sep 2026 into `temp/skills11p2/wiki`. XP is exactly 1x wiki XP. Ids were checked by name in `dumps/*.txt`, and
the new identities are SHA-256 pinned in `hunter-fourthpass-950.properties`.

## 1. What was implemented

| # | Item | Wiki pages | Code / data |
|---|---|---|---|
| P1 | **The 12 ordinary implings are off the 910 FlyingEntities data.** Levels and XP (Gielinor / Puro-Puro): baby 17/25/20, young 22/65/48, gourmet 28/113/82, earth 36/177/126, essence 42/225/160, eclectic 50/289/205, spirit 54/321/227, nature 58/353/250, magpie 65/409/289, ninja 74/481/339, dragon 83/553/390, kingly 91/617/434. The 910 levels and XP were already equal to these. What changed is the loot: every jar now rolls its own jar page's ==Loot== table (277 rows in total, noted quantities use the noted id, kingly has a 1/28 rare sub-table, a royal outfit and a 1/100 triskelion pre-roll). Catch rules follow "Impling netting": in Gielinor you can catch barehanded or with any weapon, with or without a jar; with no jar the loot goes straight to the backpack. The Puro-Puro NPC ids (each infobox's second id: 6055-6064, 7904, 7906) need a net and a jar and pay the Puro-Puro XP. Spirit implings give charms on 2/3 of catches (gold x6, green x2, crimson x2 or blue x1), those charms are looted automatically, and the jar still has a 1/10 chance to break. | Implings, Impling netting, each "<X> impling jar" page, Spirit impling | `resources/native950/hunter-implings-950.tsv` (made by `tools/p2/implingtsv.py` + `tools/p2/wikiids.py`, using Bucket infobox_item ids), `Native950HunterRareImplings` (now loads both tables and has a new CatchAction), `Native950Implings` (910 buckets and the jar-break damage removed) |
| P1 | **Pass-1 sweep.** Tracking XP (17.5/41/54.5/93/470), pitfall (165/231/315), magic box imp 71/450, white rabbit 27/144, charming moth 88/83 with 570+90 XP, and the rare implings were all re-fetched and all still match the wiki. Rare implings gained their Puro-Puro XP: pirate 350, divine 375, zombie 412. | Implings, each creature page | `hunter-rare-implings-950.tsv` |
| P1 SHARED | **Provoked creatures fight back.** A teased larupia, graahk or kyatt attacks its teaser through the ordinary native NPC swing (hit chance, prayers, damage pipeline, death) but "cannot be attacked": the player gets no target, so there is no auto-retaliate and no ability target. The profile uses the wiki combat level plus cache params: max hit is param 641 / 10 (larupia 384, graahk 336, kyatt 403), accuracy 29, armour 2865, speed 14. The creature is calmed while the player jumps. If it jumps over the pit it attacks again 2 ticks later and the chase continues. If it falls in, it stops. The pattern is the Strykewyrm one (register + provoke). | Pitfall trapping, Spined larupia, Horned graahk, Sabre-toothed kyatt | `Native950HunterProvoked` + `resources/native950/hunter-provoked-950.tsv`; wired in `Native950HunterPitfall` |
| P1 | **Anachronia Big Game Hunter.** The arcane apoterrasaur arena (bait pad 113804 at 5333,2315) works end to end in the real 2721 overworld scene. Its tree, vine, rubble and pressure-plate multilocs (varbits 44297-44300, 44310/44311/44313, 44314) are published to the hunter only, which acts as the private instance. The loop: 75 Hunter / 55 Slayer gate plus raw shark bait → 1-3 dinosaurs (double 10/160, triple 1/160, a single one after a failed hunt) → cut jungle logs and vines → fletch wooden spears (10 Fletching XP) → tip spears at golden, phantasmal and sky-blue frogs (private NPCs that turn into the depleted Frog 26442 for 200 ticks) → build the plate (15 ticks, 250 XP) and scorpions (10 ticks, 250 XP) → arm (250 XP) → bait (250 XP). The weak poison deals 30,000, the average one 15,000 and the resisted one 7,500, rerolled per session; each dinosaur has 90,000 life points. Detection: 10 ticks in the circle makes it flee and destroys the traps. Skinning gives 6,000 Hunter / 800 Slayer XP, the wiki primary and secondary drops plus tertiaries (mattock 1/101 and others), and 1 Hunter mark (the k-th dinosaur pays k times). 5-6 hunts, then a 1-hour cooldown. Leaving the arena removes the hunt items. All 9 dinosaurs are in the table with wiki levels, XP, bait and meat. | Anachronia Big Game Hunter (+/Strategies), Template:Big Game Hunter dinosaurs, Arcane apoterrasaur, Bait pad, Scorpion (Big Game Hunter), Pressure plate, Wooden spear, Jungle vines, Tree (Big Game Hunter), Golden poison frog, Frog (Big Game Hunter), Hunter mark | `Native950HunterBigGame`, `resources/native950/hunter-biggame-950.tsv` |
| P1 | **Charm sprites.** Yaktwee Swinmari Cianta (12337, spawned at the wiki tile 2403,3374) sells the yaktwee stick and the sprite lure for 2,000 coins each, and only to players with 72 Hunter. Targeting a neverberry bush (26808, the 30 placed bushes) with the stick wielded throws the lure; it explodes and is recovered. Sprite count: 1, then +1 on stat_random(-143,107), then +1 more on stat_random(-156,94), +1 at 5% with a trapper outfit, +1 at 20% with the enhanced stick, capped at 3. You always get a gleaelg, then a tranart, then a slithtils (private NPCs). Catches give 145.5 / 222 / 400 XP, one charm slice, and a 7% mystical slice. Catch counts are saved; at 1,000 sprites Yaktwee upgrades the wielded stick to the enhanced yaktwee stick. | Charm sprite, Yaktwee stick, Sprite lure, Yaktwee Swinmari Cianta | `Native950HunterCharmSprites` |
| P2 | **Hunter cape perk.** Activate (worn or in the backpack, needs 99 Hunter) arms one instant lay: the next box trap, marasamaw plant or tortle trap becomes active after 2 ticks instead of 3. | Hunter cape (Skill cape perks) | `Native950HunterCape`, one line in `Native950HunterTraps.LayAction` |
| P2 | **Imp-in-a-box banking.** Using an item on the box sends one item or one whole stack to the bank per charge: (2) 10027 → (1) 10028 → magic box 10025. It does not work while under attack, and divine energy is refused except elder energy. | Imp-in-a-box | `Native950HunterImpBox` |
| P2 | **Taverley Hunter area polar kebbit tracking.** Uses the real holes 66473/66474, the boulder/rocks, the snow piles 66496 and track varbits 3249-3254 (decoded with `tools/Native950HunterTrackGraphProbe`). 1 Hunter, 17.5 XP. | Polar kebbit, Taverley Hunter area | rows in `hunter-tracking-950.tsv` |

### Pass-1 / pre-existing bugs fixed
- The ordinary implings looted the 910 60/30/9.8/0.2 buckets, needed a net and a jar even in Gielinor, gave a spirit charm when a jar was opened, and dealt a 910 "cut" of 5-14 damage when a jar broke. All four are replaced by the wiki behaviour above.
- Teased pitfall creatures never attacked. Pass 1 had listed this as "engine"; it now works through the shared capability.
- Rare implings gave Gielinor XP on their Puro-Puro ids.

## 2. Shared-file insertions (all marked `// SKILLS11P2 hunter`)
- `Native950Interactions.java`, 4 insertions:
  - backpack item route: jungle logs Fletch / Fletch-3 → `Native950HunterBigGame.fletch` (5 lines)
  - backpack item route: imp-in-a-box Bank / Talk to → `Native950HunterImpBox.item` (1 line)
  - backpack item route: Hunter cape Activate → `Native950HunterCape.activate` (1 line)
  - item-on-item route: item on imp-in-a-box → `Native950HunterImpBox.use` (1 line)
  - worn-equipment route: Hunter cape Activate (1 line)
- `Native950FeatureState.java`: 2 decode validation lines (tags 125, 126).
- `data/npcs/spawns.json`: append-only, 1 row (Yaktwee 12337 at 2403,3374). The previous last row gained its comma.
- `tests/modern947/Native950SkillNpcPopulationTest.java`: outside-scope admitted count 477 → 478 (+1 Yaktwee).
- `Native950WorldAcceptance.java` (known failing): species fixture gains `{12337,1,0,1}`, extraSafe 784 → 785.
- Hunter-owned files extended: `Native950HunterSkills11` (dispatch to BGH, charm sprites and Yaktwee; population term), `Native950HunterPitfall`, `Native950HunterTraps` (cape line), `Native950HunterRareImplings`, `Native950Implings`, `Native950ImplingsAcceptance` (rewritten to wiki behaviour), `Native950ImplingsTest` (rewritten; the 910 bucket tests went with the buckets), `Native950HunterSkills11Test` (tracking areas 5 → 6, burrows 12 → 14), `hunter-tracking-950.tsv`, `hunter-rare-implings-950.tsv`, `hunter-fourthpass-950.properties` (pins for the Puro-Puro impling ids and charm sprite identities).
- No npccombat rows were appended, although the brief asked for them. The catalogue refuses every NPC definition without an Attack option, and these creatures only have "Tease". The shared capability therefore builds its profile from its own verified table (`hunter-provoked-950.tsv`), using the same max-hit-store rule as the npccombat verifier (param 641 / 10). This avoids a catalogue hook that could make other Tease-only NPCs attackable.

## 3. Save tags
- 125 = Big Game Hunter: version byte, Hunter marks (int), dinosaurs skinned (int).
- 126 = charm sprites: version byte, catch count per sprite type (3 ints).

Both are validated in `Native950FeatureState.decode`; a corrupt field is dropped on its own. Module id: none.

## 4. Tests (exact results)
- New `Native950HunterSkills11P2Acceptance` **PASS**. Sections: implings, provoked creatures, Big Game Hunter, charm sprites, Hunter cape, imp-in-a-box, Taverley. It fails on master because none of these classes or tables exist there.
- New JUnit `Native950HunterSkills11P2Test`: 5 tests OK (BGH table and rules, arcane loot and multiplier, charm sprite table and stat_random, provoked rows).
- `Native950ImplingsTest`: 5 tests OK.
- Existing acceptances, all **PASS** on the branch: `Native950HunterSkills11Acceptance`, `Native950ImplingsAcceptance` (36 captures, 277 wiki loot rows), `Native950HunterTrapsAcceptance`, `Native950ThievingHunterAcceptance`.
- JUnit gate against the full build: **OK (3267 tests)** in 356 suites (baseline 3260/355; +7).
- `q_compile_full hunter`: OK. `q_check_eol hunter`: 0 rewritten files.

## 5. Approximations (wiki silent), each marked `APPROX` in code
- Impling catch chance is the port's net curve. Barehanded drops the net bonus and adds Agility/10. The four spirit charm rows are equal ("Common"). A jarless Gielinor catch needs room for the loot before the swing. The kingly pre-roll triskelion is additional loot.
- Pirate impling's Puro-Puro id is taken to be 7846, the one pirate definition that differs from the other two.
- Provoked creatures: attack = defence = combat level; life points are never reachable. No attack animation is bound (-1).
- Big Game Hunter:
  - detection radius 6 tiles
  - patrol is an 8-point circle of radius 12 round the plate; no roars, jadinkos, tall grass or bind
  - two frogs of each colour at fixed offsets; one spear per extraction; 10 Herblore XP per extraction
  - tree/vine success chance is 50% + WC/4 (max 90%); WC XP = the Woodcutting level ("1-99, varies by level"); no depletion
  - the bait cutscene resolves at once, and the first scorpion to fire is destroyed
  - secondary drop weights 4/2/1/2
  - the carcass is ordinary scenery, which other players can see
  - hunt counters and cooldowns are not saved across logout
  - Quick start behaves like Start encounter
- Charm sprites: slice weights come from the hourly midpoints (crimson 220, blue 145, green 92, gold 42). Every bush counts as shaking. The lure's ground-item "Target" click is folded into the bush Target. Sprites live 30 ticks. Catches never fail. Yaktwee's shop and storage are a direct purchase with no interface. "Any elite trapper outfit" is read as any trapper set.
- Hunter cape: an armed activation never expires. Reset keeps its existing 2-tick delay.
- Imp-in-a-box: the "Bank" selection interface is not bound; the option explains the use-on route.

## 6. Still missing vs the wiki (and why)
- **Big Game Hunter**: the other 8 arenas are table rows only (their scenes were not decoded or pinned). Also missing: the Hunter Mark Shop, base-camp bait box, Skeka's hypnowand (needs the aged journal), dinosaur roar/jadinko/tall-grass mechanics, and a real instance.
- **Scarab catching** (Het's Oasis): the NPCs (whirligigs 28727-28732 [Catch], Chito/Frito [Handle]), crocodile objects, flower baskets and shells all exist in the cache. Not built: there are no whirligig spawns, and the crocodile-handling, stacking, flower-basket and Dundee-upgrade mechanics are a separate activity.
- **Birdhouses**: blocked. Havenhythe birdhouse plots (136849) were not found in the map around the wiki's Havenhythe coordinates (4250,3345).
- **Puro-Puro**: the area is in the map (magical wheat, portals), and the Puro-Puro impling ids, net+jar rule and XP are ready. Not built: crop-circle entry, wheat push-through, Elnock Inquisitor trades, and the Puro-Puro impling spawn tables.
- **Penguins**: need the Hunt for Red Raktuber plane-1 area and one NPC with four trap kinds.
- Havenhythe Big Game Hunter, trap smoking, kami re-check (P3): not started.
- Daffyd's impling enhancement (triple XP / double loot): not built.

## 7. Live checks for the user (dev commands)
- **Implings:** spawn baby impling 1028 near you (dev NPC command) and click Catch barehanded with no jar: you get the loot and 25 XP. With a jar you get the baby impling jar; Loot it for a jar-page item.
- **Provoked creatures:** `;;tele 2536 2899` (Feldip pit 19261), build the pit, then Tease a spined larupia. It should hit you (up to 384). Jump the pit.
- **Big Game Hunter:** `;;tele 5333 2317` with 75 Hunter / 55 Slayer, raw sharks and a hatchet. Start encounter at the bait pad, cut logs/vines, Fletch logs, Extract poison at the frogs, Build the plate and scorpions, Arm, Bait, Skin.
- **Charm sprites:** `;;tele 2402 3372` with 72 Hunter and 4,000 coins. Open-shop Yaktwee twice, wield the stick, Target a neverberry bush, then Target the sprites.
- **Hunter cape:** at 99 Hunter, Activate the cape, then Lay a box trap.
- **Imp-in-a-box:** use any item on an Imp-in-a-box (2).
- **Taverley polar kebbits:** `;;tele 2873 3487`, Inspect the hole.

## 8. Gate results (full build `out/hunter-full`, head 06efc80)
- JUnit gate: **OK (3267 tests)**, 356 suites. No new failures.
- Acceptance gate, 11 run:

  | acceptance | result |
  |---|---|
  | Native950HunterSkills11P2Acceptance | PASS |
  | Native950HunterSkills11Acceptance | PASS |
  | Native950ImplingsAcceptance | PASS |
  | Native950HunterTrapsAcceptance | PASS |
  | Native950ThievingHunterAcceptance | PASS |
  | Native950DndAcceptance | PASS |
  | Native950ArcPass2Acceptance | PASS |
  | Native950SlayerSkills11Acceptance | PASS |
  | Native950NpcSkillsAcceptance | PASS after fix 06efc80 (see below) |
  | Native950WorldAcceptance | FAIL, known failing, same baseline first error (NPC 20112) |
  | Native950DndPass2Acceptance | FAIL, not caused by this branch (see below) |

- **Native950NpcSkillsAcceptance** first failed at the gate. Its generic route assertion expected impling 1028's action to be `Native950Hunter.CatchAction`; implings now use the wiki `Native950HunterRareImplings.CatchAction`. The assertion was widened with a marked line (commit 06efc80) and the acceptance was rerun to PASS by hand on the branch.
- **Native950DndPass2Acceptance** fails at "the run is on: 250 supplies, pair Farming/Herblore". It passed in the 05:08 baseline gate and in the herblore gate at 06:59. At 07:18+ it fails the same way on the **pristine master tree** (`repo` + `out/base`), so the failure is time-dependent (Goebie supply-run clock) and not caused by hunter. The coordinator should rerun it or treat it as a clock flake.
- `q_check_eol hunter`: 0 rewritten files. `q_compile_full hunter`: OK.

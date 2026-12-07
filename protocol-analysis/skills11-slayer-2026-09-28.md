# SKILLS11 - Slayer report (28 Sep 2026)

Branch `q/slayer` (worktree `temp/skills11/wt/slayer`), 13 commits on top of 9158f99, head `83711e2`.
Gold standard: the current RS3 wiki (fetched 28 Sep 2026). Nothing touched outside the worktree.

## Headline

Assignable Slayer families that a player can actually complete (placed in the world AND admitted by the native
combat catalogue, `tools/slayer11/SlayerKillabilityProbe.java`): **94 of 156 before -> 147 of 156 now**
(tables: `status/slayer-killability-after-rows.txt`, `status/slayer-killability-latest.txt`).
The Slayer XP/level table was also badly wrong against the wiki (e.g. aberrant spectres level 1 / 0 XP, every
dragon 0 XP, strykewyrms/edimmu/wyverns/gemstone dragons level 1 / 0 XP): 785 rows corrected, 295 cache-2721 ids added.

## Implemented (each with its wiki source)

1. **Slayer monster table refresh** - `resources/native950/slayer-monsters-950.tsv` (CRLF kept) from the whole
   RS3 wiki `Bucket:Infobox_monster` (6,360 infobox versions, `slaylvl`/`slayxp` by NPC id; a version whose combat
   level equals the cache's wins) joined with a 2721 cache sweep of NPC param 50 (`SlayerFamilySweepProbe`).
   785 rows changed, 295 added, 39 cache ids with a non-enum-1563 family (16384 / 2147483647 sentinels) dropped.
   Rows the wiki is silent on are kept unchanged. Tool: `tools/slayer11/refresh_monsters.py`; evidence
   (bucket dump + sweep) under `tools/slayer11/evidence/`.
2. **92 native combat rows** appended to `npccombat-rows-950.tsv` (+92 pins appended to `npccombat-950.properties`),
   values = wiki `{{Infobox Monster}}` via Bucket (`tools/slayer11/draft_rows.py`), every cache-stored figure
   (level, params 14/26/2865, accuracy 29/4/3, max-hit store 641/643/965) re-checked by the existing verifier:
   green/brutal green/bronze/iron/steel/mithril/adamant/rune/celestial/frost/dragonstone/onyx/hydrix dragons,
   rock slugs, wall beast, crocodiles, cave + unspeakable horrors, suqahs, kal'gerion demons, glacor + glacytes,
   tormented demon, edimmu, shadow creatures, wyvern, camel warrior, chaos giant, nightmare, seeker, soulgazer,
   revenants (imp..knight), nodon guard/hunter/artificer/engineer/enforcer + siege engine, risen ghost, armoured
   phantom, profane scabarite, sanguine crawler, abyssal savage/beast/lord, greater demon ash lord/berserker,
   jungle/desert/ice/lava strykewyrms, beastmaster's hound, skeletal wyverns 3069-3071, Cres's creations.
   Elvarg (742) deliberately excluded (quest encounter). Ids that already carry combat2 wiki corrections
   (3068, 3202, 3707, 6286/88/89/92, 6296) keep them.
3. **Wiki task credit by id** - `Native950SlayerTaskCredit` + `slayer-task-credit-950.tsv` (1,401 pairs from the
   infobox `|slayercat=` field, which is what every `[[<Task> (Slayer assignment)]]` "Monsters in Slayer category"
   list shows): Mandrith's onyx/hydrix dragons, abyssal savages/beasts/lords, soulgazers, Laniakea's
   Dragons/Undead/Strykewyrms/Creatures of Daemonheim etc. now credit and populate. The Slayer helmet's on-task
   check uses it too.
4. **Authored Slayer placements** - `Native950SlayerSpawns` + `slayer-spawns-950.tsv/.properties` (82 rows,
   SHA-256 pinned, name-checked): wiki `{{LocLine}}` pins of the creature's own page, kept only where the 950
   collision map reports the footprint free (`SlayerTileProbe`): Beastmaster's hounds (Mazcab, 15 - weight 70
   across 5 masters), skeletal wyverns (Asgarnian Ice Dungeon), brine rats, killerwatts, warped tortoise and
   terrorbirds (Poison Waste dungeon), Cres's creations (Guthix's Cave), lava strykewyrm mounds (14).
5. **Strykewyrm mounds / zygomite fungi** - `Native950SlayerStrykewyrms`: "Investigate" a mound (9462/9464/9466/
   2417) or "Pick" a fungus (3344/3345) and the creature (9463/9465/9467/20630, zygomite 3346/3347) emerges and is
   provoked onto the player; one per player, busy mound, level gate (73/77/93/94, 57), despawns at 16 tiles /
   logout ([[Strykewyrm]]: "can only be fought alone", no task needed since 28 Nov 2022; [[Mutated zygomite]]).
   Mound placements count as their wyrm in the master pool.
6. **Slayer Rewards Buy/Learn** - `Native950SlayerRewards` (FeatureState **tag 120**, version byte + long bitset,
   validated in `Native950FeatureState.decode`) and `Native950SlayerRewardsDialogue` (from the master's
   "More rewards" page, 5th option). Prices = `Template:Slayer Rewards stock`:
   - Learn: aquanites/muspah/nihil/glacors/tormented demons/nightmare creatures 50 each (levels 78/76/76 base
     Slayer; free toggle-off, re-payment to switch back on), ring of slaying crafting 300, quicker killing blows 400,
     Slayer helmet crafting 400, ring fusing 500, ice strykewyrm technique 2,000 (93 Slayer), ferocious ring
     upgrade 100 (90 Slayer).
   - Buy: broad arrows 4160 / broad-tipped bolts 13280 / Slayer Dart runes (death 560 + 3x air 556), 35 points,
     50/100/150/200/250 at Slayer 1/5/15/25/35; ring of slaying (8) 13281 75; ushabti (empty) 40407 20.
   - Full Slayer Helmet upgrades 100/400/600/1000 (worn helmet; tier 4 consumes corrupted gem 40334), re-upgrade 10%.
7. **Assignment requirements** - `Native950SlayerRequirements` + `slayer-assignment-reqs-950.tsv` (254 rows,
   `Module:Slayer assignments/<Master>` `reqs.other`, generator `tools/slayer11/build_assignment_reqs.py`):
   the Learn toggles and the ice-strykewyrm "fire cape / TokHaar-Kal / Igneous Kal owned (worn, backpack, bank)
   or the 2,000-point technique" rule are always enforced; quest requirements (incl. "or" rows) and the masters'
   own quests (Chaeldar Lost City, Duradel/Lapalok Shilo Village, Kuradal Barbarian Training, Morvran Plague's End)
   are one predicate each, enforced only when `Native950QuestRegistry.implemented(quest)` (standing rule).
8. **Helmet line** - `Native950SlayerHelmet`: tiers by cache name (all "Full slayer helmet" variants incl. (f)),
   wiki passives 12.5%/7.5% (basic melee only, full), 13%/8% reinforced 30656, 13.5%/8.5% strong 30686,
   14%/9% mighty 30716, 14.5%/9.5% corrupted 40377. `Native950SlayerHelmetCrafting`: spiny helmet 4551 + face
   mask 4164 + earmuffs 4166 + nose peg 4168 + uncharged black mask 8921 -> Slayer helmet 13263; + hexcrest 15488
   + focus sight 15490 -> full slayer helmet 15492; 55 Crafting (boostable), 0 XP, helm-crafting unlock,
   Smoking Kills predicate ([[Slayer helmet]], [[Full slayer helmet]] `{{Infobox Recipe}}`).
9. **Ring of slaying / Slayer cape teleports** - `Native950SlayerTeleports`: ring "Rub" or the worn options the
   950 cache publishes (params 529-531: Sumona in Pollnivneach 3360,2993 / Morytania Slayer Tower 3420,3525 /
   Fremennik Slayer Dungeon 2792,3615 - wiki `{{Teleport map}}`), one charge each, (1) -> enchanted gem;
   Slayer cape 9786 / (t) 9787 teleports to the enabled masters' tiles ({{Skill cape perks}} Slayer).

## Shared-file insertions (all marked `// SKILLS11 slayer`)
- `Native950World.drainSpawnRegions`: +1 `populate("slayerSpawns", ...)`.
- `Native950AuthoredSources.isForeignAuthoredRow`: +1 `Native950SlayerSpawns.isAuthoredRow`.
- `Native950PlacedIdentities.load`: +3 `read("slayerSpawns", ...)` (table tag `modern:slayer`).
- `Native950PlacedCreatureIndex.categoryLevels`: loop variable renamed `placedRow` + 1 line mapping a mound to its
  wyrm, +1 line adding the wiki task-credit categories.
- `Native950FeatureState.decode`: +1 tag-120 validation.
- `Native950Interactions`: +1 item-on-item (helmet assembly), +1 worn-option (ring/cape teleports).
- Append-only: `npccombat-rows-950.tsv` (+92 rows under a SKILLS11 header), `npccombat-950.properties` (+92 pins).
- Own files changed: `Native950Slayer` (pool/requirements, task credit, mound/teleport routing),
  `Native950SlayerDialogue` (5th purchases option), `Native950SlayerHelmet` (rewritten, CRLF kept).
- No shared acceptance counters changed. Save tags used: **120** only (121-124 unused).

## Tests (exact results)
- New `Native950SlayerSkills11Acceptance`: **PASS**, 78 checks, 373 combat ticks - Mazchna assigns green dragons
  through the dialogue; green dragon, rock slug (refused without bag of salt, credited with it) and an emerged
  jungle strykewyrm are killed through the real native combat path paying exactly 68.6 / 34.6 / 249.8 Slayer XP
  and one task credit each; Learn/Buy debits (50, 400, 400, 2000 with the 93 gate, 75, 35) and items; toggle-off
  free; Kuradal aquanite / ice strykewyrm locks (fire cape, technique); helmet assembly -> full -> reinforced
  (100, then 10) with 13%/8%; tag-120 + points save round-trip; ring Rub teleport uses a charge. Fails on master
  (classes/rows absent).
- New JUnit `Native950SlayerSkills11Test`: 6 tests (combat rows vs wiki, monster XP/levels, reward prices, helmet
  tiers/upgrade map, requirements/credit, ring options).
- JUnit gate against `out/slayer-full`: **OK (3193 tests)** (baseline 3187 + 6).
- Acceptances PASS on the branch: SlayerSkills11, Slayer, DropCleaners, FourFeatures, BossSeam, BossWorld, Dnd,
  DndPass2, WorldSpawns, NpcSkills, CombatMath, QDemonSlayer, VampyreSlayer, Drops, CraftingWikiPass,
  CraftingRouting, Equipment, HousingTeleport, FletchingFourthPass, Worldnav, NpcAttackAnimations,
  CombatPresentation (22/22).
- Known-failing (on the list) re-run and failing with the **same first error as baseline**: World (20112 source
  rows), WorldNpcTables (world-3-6 120/122), CityPopulation (fresh JVM), CombatRows ("Corrected hit did not reach
  the wire"), QDragonSlayer (key pickup), StarterCombat (PLAYER_INFO tail).
- `q_check_eol slayer`: 0 rewritten files. `q_compile_full slayer`: OK.

## Approximations (APPROX, listed)
- Adamant dragon 32,812 LP -> 32,810 and Camel Warrior 20,125 -> 20,120 (the engine stores life points in tens).
- Camel Warrior max hit uses the cache ranged store 931 (wiki infobox 912); a few armour/speed wiki-vs-cache
  differences keep the cache value (notes column).
- Generic rows: no dragonfire, tormented demon style switching/shield, glacor split, strykewyrm burrow, gem
  mechanics - encounter scripts are engine work.
- Green/brutal green/frost dragons use melee reach with their cache damage class; other ranged/magic rows use
  7-tile reach.
- Mound/fungus chat lines ("The strykewyrm bursts out...", "The fungus awakens!") and the 16-tile despawn leash.
- Kuradal's master quest predicate uses "partial:Barbarian Training" (wiki: pyre-ship firemaking to reach her).

## Still missing vs the wiki (not built, and why)
- 9 assignable families still unkillable: Shades (Mort'ton shade mechanics), Mogres (fishing-explosive summon),
  Stronghold of Security minotaurs/fleshcrawlers/catablepon and Gelatinous abominations (wiki pins are in local
  mapID frames 24/719 - no verified real coordinates), Terror dogs (no accuracy/max-hit store in the cache, the
  native row verifier cannot admit them), Muspah and Nihil (no wiki map pins for the ids).
- Quicker killing blows is purchasable but has no effect: this engine already lets a carried finishing item
  complete the kill (the pre-unlock "use item on the creature below ~350 LP" path is not implemented - engine).
- Ring of slaying crafting (furnace recipe, Crafting-owned production), ring fusing into helmets, ferocious ring
  Morvran-dungeon behaviour, Tarn's Lair ring destination (local mapID 30 pin), Slayer masks, Slayer codex /
  Sunken Pyramid / ushabti soul capture / Ouija board, co-op Slayer, Slayer master cape 20% task choice,
  charming imp / gold accumulator tool-belt lessons, retail Slayer Rewards interface binding (chatbox pages used).
- Mandrith still honours the block list (wiki: he ignores block/prefer) - pre-existing deviation, untouched.

## Live checks for the user (after merge + deploy)
- `;;nxt level` Slayer 99 / combat 99, then `;;nxt slayertask 24` (green dragons) and fight any placed green dragon: task counter drops, +68.6 Slayer XP per kill.
- A jungle strykewyrm mound (NPC 9466, spawns.json): Investigate -> wyrm emerges; kill = 249.8 Slayer XP.
- Talk to any master -> Rewards and task management -> More rewards -> "Buy, Learn and helmet upgrades."
- Wear a full slayer helmet and buy the tier-1 upgrade (100 points) -> reinforced slayer helmet.
- Use two Slayer helmet parts on each other after learning helm crafting (55 Crafting).
- Buy a ring of slaying, Rub -> Morytania Slayer Tower; ring becomes (7).
- Mazcab (4189,888) shows Beastmaster's hounds; Laniakea/Mandrith can now roll onyx/hydrix/abyssal sub-tasks.

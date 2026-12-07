<!-- skills11p2 slayer report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Slayer (29 Sep 2026)

Branch q2/slayer, head 8180d35, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked these against the wiki, and all match:
  - Mandrith ignores block and prefer lists, and his abyssal beast and abyssal lord tasks count 1 per kill (Mandrith).
  - A rock slug can be finished at 1-607 LP, which is 15% (Rock slug).
  - A gargoyle can be finished with the rock hammer below 1,050 LP (Gargoyle).
- Merge:
  - FeatureState tags 121 and 122 were unioned.
  - The `||` terms in itemOnNpc merged cleanly next to magic's SpellTargets line and the smithing and summoning item-on-NPC
    hooks.
  - Native950Slayer.java had 8 unchanged lines with a flipped EOL and 43 inserted lines in the other EOL style. The merge
    repaired them, with no content change.
- Open: the new Stronghold of Security families can be assigned, but players can only reach them with ;;tele. This needs a
  world-nav follow-up.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Slayer report (29 Sep 2026)

Branch `q2/slayer` (worktree `temp/skills11p2/wt/slayer`), off master f15ca7d. Gold standard: the current RS3 wiki,
pages re-fetched 29 Sep 2026 (shared cache `temp/skills11p2/wiki`, Bucket `infobox_monster` re-dumped). Nothing touched
outside the worktree. Save tags used: **121** (Slayer masks), **122** (fused-helm ring charges). Module id: none.

## Headline
- **Finishing blows (the shared capability) are real now**: rock slugs, desert lizards/lizards, gargoyles and mutated
  zygomites no longer die from ordinary damage; they stop at their last engine unit until the finishing item is used on them
  (item-on-NPC or the cache's own NPC option Salt / Cool off / Smash / Spray fungicide) at or below the wiki threshold.
  "Learn how to deliver killing blows quicker" (400 points) now works: with the item in the backpack or on the tool belt the
  creature dies at 0 like a normal monster (any combat style).
- **Mandrith ignores the block and prefer lists** (was honouring them).
- Killable assignable families **147 -> 153 of 156** (SoS minotaurs, flesh crawlers, catablepon, SoS shades, gelatinous
  abominations, mogres). Still unkillable: terror dogs, muspah, nihil (reasons below).
- New: Slayer master cape 20% task choice, Kuradal's Slayer cape / master cape sale, Slayer masks & helms (23), ferocious
  ring teleports, ring fusing into full slayer helmets, ring of slaying crafting gated on its unlock, abyssal beast/lord task
  counts.

## Implemented (wiki source per item)
1. **Mandrith** ([[Mandrith]]: "assigns tasks irrespective of whether the player has blocked or preferred them"):
   `Native950Slayer.ignoresLists/blockedFor` - his roll uses neither list (also the VIP-ticket offers and cape choice).
   Same page + [[Abyssal beast]]/[[Abyssal lord]]: `Native950Slayer.taskCount` - a beast removes 2 and a lord 5 from an
   abyssal demon (180) or demons (174) task, 1 on their own tasks (182/183; Mandrith's individual assignments).
2. **Finishing blows** - new `Native950SlayerFinishingBlows` (owner: slayer). READY published in status.
   - Thresholds from the creature pages: [[Rock slug]] "1-607 (15% of their maximum life points)"; [[Desert lizard]]
     "1-30 life points"; [[Gargoyle]] "below 1,050"; [[Mutated zygomite]] "below about 350". Items: bag of salt 4161 /
     salt shaker 34960, ice cooler 6696 / ice shaker 34961, rock hammer 4162, fungicide spray 7421-7430 (a charge per use,
     10 -> 9 ...; 7431 empty refuses - patch note "can no longer be killed when a player has an empty fungicide spray") /
     fungicide shaker 34962. Creatures: rock slugs 1631/1632, lizard 2803, desert lizards 2804-2806, small lizards
     2807/2808, gargoyles 1610/1827/24721/24722, mutated zygomites 3346/3347 (names checked in dumps/npcs.txt; the NPC options
     are read from the cache: op3 Salt / Cool off / Smash, op4 Spray fungicide).
   - Used too early: bag of salt / ice cooler "will still be used up but have no effect"; rock hammer and spray keep.
   - Quicker killing blows ({{Slayer Rewards stock}}): dies at 0 when the item is carried (backpack or tool belt), all
     styles; APPROX (wiki silent) the carried consumable's share (bag / cooler / spray charge) is spent by the quick kill.
   - Task credit: a covered creature can only die through this class, so its credit no longer re-checks a carried item
     (the last bag of salt may just have been used).
3. **Pass-1 sweep (values re-checked 29 Sep)**: all 2,552 monster rows with a Bucket id vs `slaylvl`/`slayxp` -> 2 fixes
   (Seeker 10701 Slayer 1 -> 71, Seething Pyrefiend 29274 1 -> 30); every Slayer Rewards price (Learn/Buy/helmet upgrades
   100/400/600/1000 + 10% re-upgrade, ferocious 100, ushabti 20, cancel/block/prefer/extend 30/100/100/30) = template;
   Slayer XP purchase table = [[Slayer Rewards]] breakdown; helmet passives 12.5/7.5, 13/8, 13.5/8.5, 14/9, 14.5/9.5 =
   pages; ring of slaying 8 charges and three 950 destinations = page. Bugs fixed: ring last-charge text is now the wiki's
   "The ring collapses into a Slayer gem, which you stow in your pack." (pass 1 invented one); the empty spray 7431 was a
   finishing item; ring of slaying crafting ignored its 300-point unlock (see 7).
4. **Six families made killable** (killability probe before 147 -> after 153, `tools/slayer11p2/evidence/killability-after.txt`):
   - Stronghold of Security and Burthorpe Slayer Cave pins are in local wiki map frames. New `SlayerFrameFitProbe` fits a
     frame onto the 950 collision map: SoS level 1 +1856,5080 (minotaur pins 40/40 walkable, next best 39), level 2
     +1896,5096 (flesh crawlers 26/26, next 24), level 3 +2104,5232 (catablepon 25/26), level 4 +2208,5184 (Ankou + Skeleton +
     Shade pins 64/64, next 61); Burthorpe Slayer Cave +1984,4480, anchored by the Subterranean spring (wiki mapID 719
     x=222,y=9 = cache object 67045 at 2206,4489, the tile the Druidic Ritual code also uses). 104 FREE placements appended to
     `slayer-spawns-950.tsv` (+pins): minotaurs 4404/4406, flesh crawlers 4389-4391, catablepon 4397-4399, shade 8645,
     gelatinous abomination 14849.
   - 11 native combat rows appended (`npccombat-rows-950.tsv` + pins), wiki infobox via Bucket, `draft_rows.py` reported no
     disagreement with any cache store: 114, 4404, 4406, 4389-4391, 4397-4399, 8645, 14849.
   - **Mogres** (`Native950SlayerMogres`): fishing explosive 6664 / super 12633 (item-on-object) or the explosive shaker
     34963 / super shaker 34964 on the tool belt (object option) on the three [[Ominous Fishing Spot]]s at Mudskipper Point
     (cache multilocs 10087 2982,3113 / 10088 2996,3106 / 10089 3005,3117; drawn children 96895 Lure/Bait and 97175
     Explode! = the wiki infobox ids and pins). 32 Slayer (boostable) else "Something seems to have scared all the fishes
     away..." (wiki text); the mogre comes out beside the player and is provoked onto them (one per player, 16-tile leash);
     super explosives deal the wiki's 150 LP. The Mogre lore activity gate is one predicate, open (not native).
5. **Slayer master cape** ({{Skill cape perks|Slayer master}} "20% chance to choose what a new task will be"; patch
   25 Mar 2024 "alphabetical order"): `Native950SlayerCape` + dialogue page listing the master's eligible tasks. Closing
   the list takes an ordinary task (APPROX). **Cape sale** ([[Slayer cape]]): Kuradal "Can I buy a Slayer cape?" - Slayer
   cape (t if more than one 99) + hood 99,000 coins, 92,000 with ring of charos (a)/(a)(i) worn; Slayer master cape 120,000
   at 120 Slayer ([[Slayer master cape]]). Before this no Slayer cape was purchasable natively (only the Accomplishment
   Store shop rows, bound to no NPC).
6. **Slayer masks/helms** (`Native950SlayerMasks`, `slayer-masks-950.tsv`, tag 121; [[Slayer mask]] list + mechanics
   template): 23 masks, ids by name (27616-27625, 28686-28695, 31089-31100, 35277-35290); kill count while worn;
   "additional Slayer XP equivalent to the Slayer level required" per kill until the helm unlocks; the mask becomes its helm
   at the wiki kill count; 12.5% accuracy and damage on task (through the existing helmet hooks); counts as spiny helmet,
   earmuffs, face mask, nose peg; "Check kills"; forced task once per day / every three days (wyrm masks share one cooldown),
   a master who does not assign them names one who does, the master cape goes first. Shattered Worlds is not native, so
   masks come only from `;;item <id>`.
7. **Ring of slaying crafting** needs "Learn how to craft rings of slaying" (300): the Crafting row 13281 (cache unlock 62/46,
   75 Crafting, 15 XP - [[Ring of slaying]] Infobox Recipe) is gated through `Native950SlayerRewards.craftingGate`.
8. **Ferocious ring** ([[Ferocious ring]]): Rub / worn options Kuradal and Morvran (cache params 528/529), a charge each,
   (1) crumbles; Morvran only with the 100-point upgrade. Kuradal = wiki Teleport map mapID 36 (138,64) = 950 Kuradal
   placement 1689,5287 plane 1 (frame fitted with Kuradal's Dungeon creature pins: 29/32 walkable at +1551,5223).
9. **Ring fusing** (`Native950SlayerHelmetFusing`, tag 122; [[Full slayer helmet]] "upgrade the helmet to fuse rings of
   slaying and ferocious rings ... only own one fused helm at a time"): with the 500-point unlock, a ring of slaying or a
   ferocious ring (60 Crafting, Smoking Kills) used on a full/reinforced/strong/mighty/corrupted slayer helmet turns it into
   its (f) id (all colours) and adds the ring's teleports (caps 5 rings of slaying = 40, 6 ferocious = 30); "Teleport options"
   on the (f) helm spends them.

## Shared-file insertions (marked `// SKILLS11P2 slayer`)
- `Native950MeleeCombat.damage`: +1 line `requested=Native950SlayerFinishingBlows.damage(source,(NPC)target,requested)`.
- `Native950Interactions`: item-on-NPC walked claim (+`||Native950SlayerFinishingBlows.acceptsItem(...)` on the existing
  QUESTS100 condition and on the arrival re-check), +1 dispatch line in `completeItemOnNpc`; ominous fishing spot:
  +1 `findObject` matcher, +1 `skillOption` accept, +1 skill-approach dispatch, +1 `itemOnObjectMode` (mode 122), +1
  item-on-object dispatch.
- `Native950PlacedCreatureIndex.categoryLevels`: +1 `Native950SlayerMogres.categoryLevel(lowest)`.
- `Native950FeatureState.decode`: +2 validation lines (tags 121, 122).
- `Native950CraftingWikiPass`: +1 line (param 2641=62 unlock gate -> `Native950SlayerRewards.craftingGate`).
- Append-only: `npccombat-rows-950.tsv` (+11 rows under a SKILLS11P2 header), `npccombat-950.properties` (+11 pins).
- Own files changed: Native950Slayer, SlayerDialogue, SlayerHelmet, SlayerHelmetCrafting, SlayerRewards, SlayerTeleports,
  slayer-gear/monsters/spawns tsv(+properties). No shared acceptance counters changed.
- Pass-1 acceptance updated (wiki proves it wrong): `Native950SlayerSkills11Acceptance` step 1b expected a rock slug to die
  without salt (uncredited); now it must stay alive at 1 unit and die when the bag of salt is used (34.6 XP).

## Tests
- New `Native950SlayerSkills11P2Acceptance`: **PASS, 165 checks, 559 combat ticks** (Mandrith block/prefer; rock slug held at
  1 unit, Salt option, early bag wasted, salted kill 34.6 XP, Quicker killing blows kill at 0 with the bag spent; gargoyle
  Smash 197.4 XP hammer kept; spray (10) -> (9) kills zygomite 31 XP, empty spray refused; early ice cooler lost; minotaur
  16.6 XP; mogre lured with a fishing explosive (Slayer 31 refused) and killed for 27 XP; masks: 5 XP per crawling hand,
  helm at 100 kills, no XP after, earmuffs substitute, 12.5% on task, forced gargoyle task once per day, redirect at the
  wrong master; master cape choice (alphabetical, only inside 20%, only with the cape); cape sale 99,000 / 92,000;
  ferocious ring teleports; ring fusing incl. one-fused-helm rule; ring crafting gate; sweep values). Fails on master
  (classes, rows and placements absent; Mandrith honours the lists; a slug dies without salt).
- New JUnit `Native950SlayerSkills11P2Test`: 9 tests. JUnit gate against `out/slayer-full`: **OK (3269 tests), 356 suites**
  (baseline 3260/355 + 9 tests / 1 suite).
- Acceptance gate (`gate.sh accept`, label slayer): **22 PASS**: SlayerSkills11P2, SlayerSkills11 (step 1b updated per wiki),
  Slayer, DropCleaners, CraftingWikiPass, CraftingRouting, CombatPresentation, CombatMath, CombatStyles, CombatImpacts,
  DruidicRitual, NpcSkills, BossWorld, BossSeam, FourFeatures, QDemonSlayer, VampyreSlayer, WorldSpawns, Toolbelt, Drops,
  Worldnav, Equipment.
- 9 FAIL, all on `out/known-failing-acceptances.txt` with the **same first error as the baseline**: World, WorldNpcTables,
  QDragonSlayer, DialogueRoutes, CityPopulation, StarterCombat, Reach, MeleeFourthPass, CombatRows. (CombatRows first failed
  with a new error - my flesh crawler rows moved the reach the combat2 correction sets; fixed in 8180d35 by keeping melee
  reach with the ranged damage class, re-run: baseline first error "Corrected hit did not reach the wire".)
- `q_compile_full slayer`: OK. `q_check_eol slayer`: 0 rewritten files. Killability probe: 147 -> 153 of 156.

## Approximations (APPROX)
- Chat lines the wiki does not give: finishing-blow hints ("... is weak enough to finish off.", "... is not weak enough
  yet."), empty spray, mogre emergence, mask check-kills / helm unlock / redirect texts, ferocious ring messages, fusing.
- Quick kills spend the carried consumable's share; the creature is held at 1 engine unit (10 LP; wiki "0 LP"/"1").
- The rock slug "frozen in place, unable to move or retaliate" at 1 LP is not modelled (needs an NPC-AI hook).
- Where item pages disagree with creature pages the creature page is used: bag of salt page 240 vs rock slug 607 (15%);
  ice cooler page 10-20 vs desert lizard 30; rock hammer page 1,005 vs gargoyle "below 1,050".
- Mogre spawns on a free tile beside the player; one per player; 16-tile leash. Master cape list closed -> ordinary task.
- Fused helm caps: every tier holds the maximum (wiki: count depends on tier, numbers unpublished); one fused-helm charge
  pool per player (wiki: one fused helm at a time); the 50-point re-fuse price is not modelled.
- Flesh crawlers keep melee reach (combat2 correction) with the wiki's ranged damage class.
- Mask forcing ignores the block-list confirmation (it refuses with a message instead of asking).

## Still missing vs the wiki (not built, and why)
- **Terror dogs**: Tarn's Lair pins are in local mapID 30 and cannot be fitted (the candidate regions carry no map data;
  fits are ambiguous), the cache has no accuracy/max-hit store for them (class ranged, stores melee), and they need the
  Haunted Mine quest + Lair of Tarn Razorlor miniquest.
- **Muspah / nihil**: only on Freneskae (World Gate, after Fate of the Gods) - no native access route to place them on.
- Stronghold of Security has no native entrance navigation (world-nav owner): the new SoS families are placed and
  assignable (Vannaka) but reached by `;;tele` until the SoS ladders are ported. Burthorpe Slayer Cave is reachable (Druidic
  Ritual entrance handler).
- Ferocious ring 4% damage and ring-of-life effects in Kuradal's/Morvran's dungeon (need a dungeon area definition and
  every-hit/player-damage hooks) - engine.
- Slayer masks: Shattered Worlds Reward Shop, 10th-kill double drops, daily teleports, Change look, helm emote.
- Retail Slayer Rewards interface: no 2721 CS2 string/interface evidence found (searched the pickle for Slayer
  point/reward strings) - the chat pages stay.
- Tarn's Lair ring of slaying teleport (local frame), Slayer Codex / Sunken Pyramid / ushabti souls / 4th room (3,000),
  co-op Slayer, charming imp / gold accumulator tool-belt lessons (the items' own functions are not native), Chaeldar's
  experimental-fungicide challenge, Darklight as a gargoyle finisher, legendary pet Slayer Finisher.

## Live checks (after merge + deploy)
- `;;nxt level` Slayer 99; `;;nxt slayertask 51` (rock slugs); fight a rock slug with no salt: it stays at 10 LP; right-click
  Salt with a bag of salt (Slayer Equipment shop) -> dies, +34.6 Slayer XP. Buy "Quicker killing blows" (400) and fight
  another with a bag in the pack: it dies at 0.
- Gargoyle (Slayer Tower): hammer in pack or on belt, fight to the floor, right-click Smash.
- Talk to Mandrith with a blocked task: he may still assign it.
- Mudskipper Point (fairy ring AIQ): use a fishing explosive on an ominous fishing spot -> a mogre (27 Slayer XP).
- `;;tele 1880 5230 0` (SoS level 1) - minotaurs; Burthorpe Slayer Cave (entrance 2915,3465) - gelatinous abominations.
- `;;item 31282` (Slayer master cape), wear it, ask for tasks until the choice list appears (20%).
- `;;item 28692` (Mask of Granite): Check kills; ask Kuradal for a task -> gargoyles forced.
- Kuradal: "Can I buy a Slayer cape?" with 99,000 coins at 99 Slayer.

# w1fix - four post-merge regressions on master 6726b6e (quests100 wave 1)

Branch `q/w1fix` off master `6726b6e` (the foundation plus the 12 wave-1 quest modules). Before this branch, the merged
master failed 4 acceptance programs that passed on the previous master (`out/gate-master-w1` against `out/gate-master-f`).
Line numbers below are master's unless marked "now".

| # | Program (master log) | Root cause | Kind |
|---|---|---|---|
| 1 | `Native950QShieldOfArravAcceptance:315` | exact-menu check on a shared NPC; Priest in Peril legitimately adds "Greet the king." | test |
| 2 | `Native950QTheKnightsSwordAcceptance:101` (and `:129`) | same; Shield of Arrav legitimately adds "I'm in search of a quest." | test |
| 3 | `Native950ShopSafetyAcceptance` "merchant shop opens 706 ... published=false" | `Native950QImpCatcher.java:245` hid NPC id 706 world-wide | module bug |
| 4 | `Native950WorldAcceptance:511` "Regional NPCs must enter the actual native viewport" | witness = Imp Catcher's viewer-restricted choleric imp row | fixture assumption |

## 1. Shield of Arrav - King Roald's chooser

**Root cause.** `Native950QShieldOfArravAcceptance.java:315` asserted King Roald's chooser was exactly
`[Talk about the Shield of Arrav., Talk about something else.]`. Priest in Peril also claims him while it is not complete
(`Native950QPriestInPeril.java:310` `if (roald(n)) return s < COMPLETE;`, topic `:316` "Greet the king." at stage 0), so the
foundation's combined chooser (intended when several quests claim one NPC) listed three rows.

**Is the extra topic legitimate?** Yes. Transcript:King Roald "Before Priest in Peril": "Greetings, your majesty." leads into
Priest in Peril's start, and Transcript:Shield of Arrav's own "Talking to King Roald after having reclaimed the Shield of
Arrav" chooser lists "Greet the king." beside "Talk about the Shield of Arrav.". The player in step 11 has not started
Priest in Peril, so Priest in Peril's claim is correct; no module change.

**Fix.** New kit helper `Native950QuestAcceptanceKit.expectMenuIncludes(String...)` (now next to `expectMenu`): an option menu
is open and offers each label exactly once, in the given order, other rows possibly between. Step 11 now:
1. `k.open(roald).expectMenuIncludes("Talk about the Shield of Arrav.", "Talk about something else.")`, walk away, stage unchanged;
2. `k.setPrerequisitesComplete(Native950QPriestInPeril.KEY)` (the kit's "finished and collected" row: Priest in Peril no
   longer claims him), then the original exact `expectMenu(...)` and the conversation chosen by label;
3. Priest in Peril restored to not started (`questRow(KEY, 0, 0)`, status 0 checked) before step 12, so quest points and the
   rest of the run are unchanged.

The exact check survives where only this quest claims the NPC; the inclusion check keeps the program robust to other
quests' topics without accepting a missing or duplicated own row.

## 2. The Knight's Sword - Reldo's chooser

**Root cause.** `Native950QTheKnightsSwordAcceptance.java:101` (and the same exact check at `:129`, not yet reached) asserted
Reldo's chooser was exactly `[What do you know about the Imcando dwarves?, Talk about something else.]`. Shield of Arrav claims
Reldo from stage 0 to 6 (`Native950QShieldOfArrav.java:200` `if (reldo(n)) return s <= PHOENIX;`, topic `:212`
"I'm in search of a quest." at 0).

**Is the extra topic legitimate?** Yes. Transcript:The Knight's Sword, Reldo's chooser: "I'm in search of a quest.",
"About the Task System...", "What do you know about the Imcando dwarves?" (the first is Shield of Arrav's start, which the
test player has not begun). No module change.

**Fix.** Step 2: `expectMenuIncludes` (walk away, stage still STARTED), then Shield of Arrav marked finished
(`setPrerequisitesComplete(Native950QShieldOfArrav.KEY)`, its Reldo claim ends at stage 6), the exact `expectMenu` and the
dialogue by label, then Shield of Arrav restored to not started after the relog. Step 5 (`:129`, portrait named): inclusion
check; the conversation is chosen by label as before.

## 3. Shop safety - merchant 706 never published

**Root cause.** `Native950QImpCatcher.java:245`:
`if (n != null && n.getId() == OLD_MIZGOG) return false;` hid every NPC with id 706 for every viewer, world-wide. 706 is
Wizard Mizgog's pre-2017 id and a merchant identity (`resources/native950/shops-950.json` npcIds [706] -> shop 2108);
`Native950ShopSafetyAcceptance` places every merchant at 3218,3258 and clicks its shop option, so 706 was never published
(`view.canInteract == false`) and its shop never opened. The quest only meant the stale spawns.json row at 3103,3163,2
(the Wizards' Tower top floor), which the RS3 wiki does not have.

**Fix.** `staleMizgog(NPC)` (now `Native950QImpCatcher.java:223`): id 706 on plane 2 inside 3100..3106 x 3160..3166 (the row
is wander 0); `visible` hides that row only. Nothing else in the module keys on 706 (`handlesNpc` uses `mizgog()`, id 16187
inside its tower box).

**Regression check** (Imp Catcher acceptance, after the existing "legacy 706 never drawn / forged clicks refused" block): a 706
placed through the production channel (`k.spawn`) at Lumbridge 3218,3258 and one on the tower floor below the stale row
(3103,3161,1) are both published and clickable; the stale row itself stays hidden; `staleMizgog` is true only for the stale row.

## 4. World - regional viewport witness

**Root cause.** `Native950WorldAcceptance.java:499` picked as witness the first size-1 NPC in `World.getNPCs()` whose home
is in the scoped regions `{12594, 12850, 12851, 13106}` (`:42`), stood a fresh player on it and required the NPC viewport to
publish something (`:511`). Probe `tools/quests100/w1fix/W1WorldWitnessProbe.java` (an instrumented copy) showed the witness
on merged master is **Imp Catcher's choleric imp 24157 at 3309,3257,0** (region 13106), index 787, with the calm imp 24159
on the same tile; both are Imp Catcher `spawns()` rows (`Native950QImpCatcher.java:113-114`) placed by the region drain's
questModules populator. Their `shownTo` rules follow the cache's multi-NPC 24160 (varbit 35226: value 0 -> hidden), so a fresh
viewer is correctly shown neither, and nothing else stands within view. Region 13106 carries no spawns.json rows in this
fixture, so the imps take the lowest scoped indices. The other 154 of the 156 scoped NPCs are shown to a fresh viewer; the
next candidate is the Man (id 1) at 3236,3220, a spawns.json row.

No module rule is too broad here: the imps stand at their wiki pin inside Imp Catcher's own area and are hidden exactly as
the client would hide the multi-NPC. The fixture's assumption "every scoped NPC is drawn for every viewer" stopped holding
once per-viewer quest rows exist (foundation §19) and one lands in the fixture's regions.

**Fix (not a weakening).** The Bridge now builds the probe player, walks the scoped NPCs and:
- requires every scoped NPC this fresh viewer is **not** shown (by the same `Native950QuestNpcs.visible` and
  `Native950RestlessGhost.visible` that NPC_INFO's `describe` applies) to be a quest module's own authored row
  (`Native950QuestHooks.isAuthoredRow(id, home)`) - new: any module that hides a regional NPC now fails this program;
- takes as witness the first scoped size-1 NPC the viewer is shown, stands the player there, and keeps the original
  `"Regional NPCs must enter the actual native viewport"` requirement and everything after it unchanged.

## Scan of the 12 wave-1 modules for the same bug class

Method: `tools/quests100/w1fix/W1ModuleIdsProbe.java` printed every registered module's `npcIds`/`objectIds`/`spawns()`;
NPC ids were matched against `understand/npc-spawn-index.tsv`; object ids against a full map scan
(`tools/quests100/w1fix/W1ObjectWhereProbe.java`, every index-5 map square decoded like `Region.loadMapObjects`;
x >= 6400 are instance template copies). Then every `visible`, `handlesNpc`, `acceptsObject`, `acceptsItemOnNpc`,
`acceptsItemOnObject`, `attackRefusal`, `examineNpc/Object`, `onNpcDeath` and `matches` predicate was read.

**Fixed: Death Plateau** (`Native950QDeathPlateau.java:308-309`). `case SABBOT: return caveSabbot(n) && ...` hid every
15096 except the cave row; 15096 also stands at 2858,3577,0 and 2892,10086,0 (spawns.json, wander 5), which the module
meant to hide (RS3 wiki "Sabbot": 15096 only in Sabbot's cave, 15098 at 3403,4284,2). `case SABBOT_POST` gated every 15098
by the post-quest table wherever it stood. Now: `staleSabbot(n)` (the two rows by respawn tile) is hidden, the cave row keeps
its table, any other 15096 is drawn; 15098's table applies to `postSabbot(n)` (plane 2 within 6 of 3403,4284) only.
Regression check in the Death Plateau acceptance: a 15096 and a 15098 placed in Lumbridge are drawn, clickable and not
claimed (`handlesNpc` false); the stale and post rows are still identified.

**Reviewed, no change** (bounded, or id-only on an id that stands nowhere else, or generic by design):
- Dragon Slayer: all objects via tile rows (`ours()`); NPCs via tile/box predicates; `staleSurfaceMazeCreature` is a
  2915-2945 x 3235-3265 box. `visible`/`attackRefusal` for Elvarg 742 are id-only, but 742 has one world row (the lair,
  2851,9634) and the private copy is summoned on the same tile. Maze key drops (`KEY_DROPS`, `onNpcDeath`) are id-only on
  maze-only ids (6088-6101, 753).
- Priest in Peril: all NPC/object predicates bounded; `examineNpc` for 15256/15257 is id-only, both ids exist only as its own rows.
- Demon Slayer: Gideon/Delrith/cultists/skeleton bounded or instance-owned; `acceptsObject` for 82060/82062/82066/82189 is
  id-only, but these exist only in the crypt/temple template squares and the player's own instance.
- Pirates' Treasure: NPCs and crates/door/chest bounded. Banana trees 2073-2078 are claimed by id (2073 x24, all Musa Point;
  2078 also stands in 19 other squares) - quest-independent picking/"There are no bananas left on the tree.", the same for
  every banana tree, and no other owner routes these ids.
- Jungle Potion: Trufitus/Imiago/villagers boxed. Herb objects (2575 x20, 2577 x5, 2579 x4, 2581 x3, 32106 x21) are
  claimed by id but every placement is in Tai Bwo Wannai's jungle or the quest cave.
- Imp Catcher (other than 706): imps and wizards boxed; water sources and heat stations are generic bowl rules that yield to
  the skilling layer. Let Them Eat Pie: NPCs boxed, ranges generic for the quest's own pie items. Plague City, Shield of
  Arrav, The Knight's Sword, Wolf Whistle: every claim is tile/box bound.

## Evidence

- Targeted runs after the fixes (`out/w1fix-logs/`): Shield of Arrav, The Knight's Sword, Shop safety, World, Imp Catcher and
  Death Plateau acceptances all PASS.
- Mutants (`tools/quests100/w1fix/mutant.sh`, each killed):
  - m1 Imp Catcher `visible` back to id-only 706 -> Imp Catcher acceptance FAIL "NPC 706 at 3218,3258 sent to ... = true, got false";
  - m2 Death Plateau Sabbot rules back to master -> Death Plateau acceptance FAIL "NPC 15096 at 3218,3258 ... = true, got false";
  - m3 Imp Catcher also hiding the Man (id 1) -> World acceptance FAIL "Only a quest module's own row may be withheld from a
    fresh viewer: 1 at [3236, 3220, 0]";
  - the original witness selection is master itself: `out/gate-master-w1/Native950WorldAcceptance.log`.
- Full gates on `out/w1fix-full`: see "Gate results" below.

## Gate results

`q_compile_full w1fix` OK, then on `out/w1fix-full`:
- `gate.sh accept --all --parallel 5 --label w1fix`: **194 passed, 22 failed of 216** (`out/gate-w1fix/`,
  summary `out/w1fix-accept-gate.txt`). The 22 are exactly the baseline failures of `out/gate-master-f`
  (`diff out/w1fix-baseline-fails.txt out/w1fix-fails.txt` is empty), and each fails with the same first assertion as
  there: AbilityBar, ActivityTracker, Adrenaline, Beasts, DeathLedger, DialogueRoutes, FamiliarCombat, FarmingRouting,
  GrandExchange Backend/Banker/Catalog/EconomicUi/Favourites/Ui, Grouping, LifeSigns, Navigation, OffensiveAbilities,
  ProductionThirdPass, Reach, SessionAdmission, SystemsUi. All 13 quest acceptance programs, Shop safety and World pass.
- `gate.sh junit --label w1fix-junit`: **OK (2759 tests)**, 290 suites (`out/gate-w1fix-junit/junit.log`); merged master
  also had 2759 (`out/gate-master-w1`), the previous master 2703.

## Files changed

- `game/com/rs/game/player/client/Native950QImpCatcher.java` - `staleMizgog`, `visible`.
- `game/com/rs/game/player/client/Native950QImpCatcherAcceptance.java` - 706-elsewhere regression check.
- `game/com/rs/game/player/client/Native950QDeathPlateau.java` - `staleSabbot`, `visible`.
- `game/com/rs/game/player/client/Native950QDeathPlateauAcceptance.java` - 15096/15098-elsewhere regression check.
- `game/com/rs/game/player/client/Native950QuestAcceptanceKit.java` - `expectMenuIncludes`.
- `game/com/rs/game/player/client/Native950QShieldOfArravAcceptance.java`, `Native950QTheKnightsSwordAcceptance.java` - shared chooser checks.
- `game/com/rs/game/player/client/Native950WorldAcceptance.java` - witness selection plus the withheld-row requirement.
- `tools/quests100/w1fix/` - probes and the mutation runner (tooling only).

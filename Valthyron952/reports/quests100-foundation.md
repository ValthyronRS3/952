# QUESTS100 foundation (branch `q/foundation`, base master 262b5cc)

After this branch merges, a quest agent implements a quest by ONLY ADDING files: its module class (named in the
pre-assigned `Native950QuestModuleTable`), helpers, a pin file, an acceptance and an optional JUnit test. Every
router, world, combat, session, save, preflight, pipeline and tooling site reaches the module through one dispatcher.
The guide for quest agents is `notes/QUEST-AUTHORING-950.md` (accurate to the code below).

Specification covered: FRAMEWORK.md section 19 (19.1-19.8) and ROUTERS.md "Hook gaps" P0 1-5, P1 6-14, P2 15-19 and 21.

## 1. API summary

### Registration (`Native950QuestRegistry`, `Native950QuestModuleTable`)

* `Native950QuestModuleTable` is the coordinator's file copied verbatim (102 rows, key -> class simple name;
  `cmp` identical to `temp/quests100/prompts/Native950QuestModuleTable.java`).
* The registry's static block registers the ten pre-foundation quests as modules, then `loadModule(key, name)` for every
  table row: `Class.forName` -> absent = "not landed yet" (`absentModules()`); a class that fails to link, is not a
  module, throws in its constructor or reports another key is recorded in `moduleFailures()` and never escapes the
  class initialiser. `registerModule`, `modules()`, package-private `registerTestModule` / `unregisterTestModule`.
* `verifyModules()` (public, called by `Native950CachePreflight`): load failures, catalogue keys, every module's
  `verifyCacheBindings`, the standard quest lamps' pins, and the hook index's own problems; throws once with the list.
* `status(p, key)` for a key with no implementation now reads its saved row (`rowStatus`: stage >= the cache's
  completed value -> 2, stage > 0 -> 1) and `questPoints` counts it, so an acceptance can mark prerequisites complete
  with `Native950QuestProgress.set` before their classes exist. Production has no such rows.
* Registry-level calls into a quest are isolated: `status` (fails closed to 0), `start` (false), `publish` (the login
  publish and the quest list, `publishOne`), `journal` (the quest list, `journal(p, key)`), `rewards` (completion).

### The module (`Native950QuestModule`, 156 lines)

`extends Native950QuestRegistry.Native950Quest`; everything but `key/status/start` has a no-op default. Ids:
`npcIds()`, `objectIds()`, `itemIds()` (the index). NPCs: `handlesNpc(p,n,opt)`, `topic(p,n)`, `interactNpc`,
`acceptsItemOnNpc/useItemOnNpc`, `visible`, `examineNpc`, `attackRefusal`, `damage(p,n,requested,look)`, `onNpcDeath`,
`shopRefusal`. Objects: `acceptsObject/useObject`, `approach`, `matches`, `examineObject`,
`acceptsItemOnObject/useItemOnObject`. Items: `handlesPair/combine`, `handlesItem/useInventory(p,slot,id,option)`,
`handlesWorn/useWorn`, `equipRefusal`, `groundVisible`, `canTake/taken`. Player: `afterMovement(p,fromX,fromY,fromPlane)`,
`onLogin`, `onLogout` (before the checkpoint), `onPlayerDeath`, `handleButton`. World: `spawns()`, `populateRegion`,
`isAuthoredRow`, `worldTick`, `playerTick`. Tooling: `completedState`, `devComplete`, `devTile`, `describe`,
`verifyCacheBindings`.

### The dispatcher (`Native950QuestHooks`, 611 lines, rewritten)

* Index: primitive open-addressing tables by NPC id (including every `spawns()` NPC id), map object id and item id,
  built lazily and rebuilt when a module registers; an index built at an older registration generation (a concurrent
  build on the world thread) is rebuilt, never served; player-scoped hooks run only on modules that override them
  (reflection at index build). The hot paths (NPC visibility per viewer per tick, damage per hit, multiloc match per
  object slot) cost one table probe when no module lists the id.
* Isolation: every module call is wrapped (RuntimeException, LinkageError, AssertionError, StackOverflowError), the
  index build's `npcIds/objectIds/itemIds/spawns` reads included; the first failure of each (module, hook) is logged with
  its stack, all are counted (`failures()`, `failureCount()`), and the call reads as "not claimed" / "no change".
* Shared NPCs: `npcClaim` collects every claimant; one claimant with no topic runs directly; otherwise ONE chooser
  ("Select an option."): claimant topics (default the cache quest name), pre-foundation owners by quest name, then
  "Talk about something else." (the wiki transcripts' own wording) which runs the router's own owner of that NPC option
  when one claims it now (an active clue step, Kili's Necromancy talk: re-dispatched past the quest modules through the
  same approach and controller gate; the transcript owners are not counted) and otherwise the NPC's ordinary transcript through
  `Native950Transcripts.talk`; paged with "More..." past five. When such an owner exists the chooser is always shown.
* Pre-foundation owners (`Native950QuestLegacyModules`: Cook's Assistant, Druidic Ritual, Sheep Shearer, Witch's Potion,
  The Restless Ghost, Goblin Diplomacy, Vampyre Slayer, the housing tutorial, the dye makers) are consulted for
  arbitration only: an object/item/item-on-X they claim stays with their own router line even if a module claims it; an
  NPC they share with a module opens the chooser, whose entry runs their own conversation. Their behaviour and router
  lines are unchanged.
* Ernest the Chicken and Gertrude's Cat are full modules (`registryEntry()` returns a `Native950QuestModule` over the
  unchanged statics); `Native950QuestHooks` no longer names any quest.

### Helpers (19.6)

| Class | Purpose |
|---|---|
| `Native950QuestBase` | abstract state base: cache var row (`started/completed/variable/varbit`), `legal/legalRow/valid/at/set/word`, `status`, `start` (requirements re-checked, fresh start), `publish` (VarsManager + wire; a varbit quest sends only a VARBIT packet, never the shared base varp; `writeBit` refuses a value wider than the varbit), `extraVars`, journal frame with the malformed branch, `rewards` = params 7818-7822 then 7823 + `owedLine`, `verifyCacheBindings` = pin file + identity + `verifyMore`, `visible` from `spawns()` rows, `completedState`, `describe` |
| `Native950QuestSpawns` | declarative placement: `at(...)`, `Spawn.shownTo`, same-id dedupe radius, blocked tile logged + counted (`blocked()`), never thrown, roster ceiling absorbed; audit rows |
| `Native950QuestReach` | `ready`, `nearNpc` (the router's counter-aware reach, `Native950NpcReach.canInteract`), `touchingNpc`, `beside`, `current`, `onWallTile`, `permitted`, `inside`, `npcIn` |
| `Native950QuestRewards` | `DELIVERED` (flag bit 30: a delivered completion makes the save layout 7, section 3), `Reward.of(...).xp(...)`, `Reward.none()`, `complete` (give-or-pend in one exchange, then the pipeline once), `claim` (exactly once), `owed`, `delivered`; XP-only and empty rewards through the exchange's no-item path; XP kept owed while XP-locked |
| `Native950QuestLamps` | all 43 lamps 41350-41396 routed for "Rub" after the modules and the pre-foundation lamp hooks; any other reward lamp (`isRewardLamp`) that a registered module lists in `itemIds()`; fixed and choice lamps; a missing 4242 is -1, never Attack; mapping proven from client script 6035 (section 5) and pinned |
| `Native950QuestKills` | `creditOnce` (per corpse per quest), `tag(m, 0..15)` = 1000 + key*16 + local, `summonBoss` (summon + provoke), `summon`, `find`, `retire`, `ownedKill`, `bossProfile` (Count Draynor's cache-param recipe), `catalogProfile`, `bump`/`count` (kill counters in flags) |
| `Native950QuestPinFile` + `tools/quest/QuestPinGen.java` | one pin loop (`count=` line, `index.archive.file` or `jingle.n` keys); the generator writes `resources/native950/quest-<key>-950.properties` (quest definition + state var + enum 2252 always) |
| `Native950QuestScript.accept(p, key, title, accepted, declined)` | the Accept Quest / Not Right Now menu through `Native950QuestRegistry.start` |
| `Native950QuestDoors` | `approach`, `other`, `pass`: only the entitled player is moved through; the shared door never swings |
| `Native950QuestScene` | `begin/end/active`: blocks walking (`Native950Session.route`), world clicks, interface buttons (teleports, abilities, the ribbon's Exit/Logout for the scene's bound) and player options (`Native950Interactions.handle`; the module's own interface and the completion scroll still answer), backpack and worn options; drops every walk-then-interact clicked before it began (object, NPC, item-on-X, ground Take, banker/booth: the router's next tick discards it, never dispatches it); `begin` also stops walking, the skilling action and a fire being lit and retires the player's combat like a teleport; no auto-retaliate during a scene; dialogue stays alive; bounded (100 ticks), ended on logout and on death (both lethal paths) |
| `Native950QuestInstances` | `enter(owner, template, callbacks)`, `spawn(instance, npcId, source, profile)` (new `Native950Instances.Instance.spawn` overload), `leave`; callbacks `tick`, `npcDied`, `released` |
| `Native950QuestGroundItems` | `spawnPrivate`, `lying`, `ensurePrivate` (never a second copy, nothing while owned) |
| `Native950QuestAux` | per-quest sub-state beyond 31 bits in ONE feature tag (section 3): `get`, `prepare` -> `Prepared`, `commit` (re-applies only this quest's row when the envelope changed since `prepare`), `set`, `clear`, `validSaved` (a field of another version is kept opaque) |
| `Native950QuestDevCommand` | `;;nxt quest <key|name> [status|reset|set <stage> <flags>|complete|tp]`; `;;nxt quest` lists |

## 2. Every shared edit (file:line in the branch)

Regenerated after the round-2 fixes from `git diff -U0 <merge-base> HEAD` and a grep of the final tree (new-side line numbers).

| File | Lines | Change |
|---|---|---|
| `Native950Interactions.java` | 138-143 | fields: pending item-on-NPC, the last tile the movement hook observed, the one-dispatch quest bypass |
| | 457 | a quest scene refuses world clicks |
| | 460-464 | a quest scene refuses interface buttons and player options (the module's own interface and the completion scroll excepted) |
| | 986-998, 1074 | `questMovement()` -> `Native950QuestHooks.afterMovement` once per tile change (called from `afterMovement` before the pending approaches) |
| | 1001, 1096, 1223, 1415 | a quest scene drops a pending ground Take, banker/booth/chest approach, object approach (and item-on-object), NPC approach (and item-on-NPC) clicked before it began |
| | 1168 | `cancelSkill` clears the pending item-on-NPC and the bypass |
| | 1183 | object claim (comment only; already player-aware) |
| | 1259-1261, deletion near 1271 | quest modules dispatch FIRST in `processSkillApproach` (one object order, P1-11) |
| | 1374-1377 | NPC claim `handlesNpc(player,npc,option)`; the quest, DialogueClaims and transcript terms are skipped for the bypassed NPC |
| | 1380-1391 | `questShadowed`: the router owner a quest claim shadows, as a one-time re-dispatch past the quest modules |
| | 1418-1419, 1423-1425, 1437 | the walked item-on-NPC keeps its own claim, counter-aware route (`Native950NpcReach.strategy`), completes on arrival |
| | 1436, 1447 | the bypass is consumed by one dispatch; quest NPC branch behind the controller gate `permittedNpcOption` (options 1-5), handing the shadowed owner to the chooser |
| | 1471 | controller gate `case 5` below the quest lines (option 5 reached nothing) |
| | 1607 | object examine (option 6) |
| | 1627-1628 | quest approach tile first |
| | 1687-1688 | NPC examine (option 6) |
| | 1701 | a new NPC click clears the bypass |
| | 1781 | `handleButton` after the completion scroll |
| | 2136 | item-on-item claim with the player |
| | 2189, 2287 | item-on-object claim with the player; `completeItemOnObject` dispatch |
| | 2305-2313, 2336-2349 | item-on-NPC walked like item-on-object (counter-aware route); `completeItemOnNpc` with the controller `processItemOnNPC` gate |
| | 2371, 2612 | a quest scene refuses backpack and worn options |
| | 2456 | backpack option with the player and the clicked label; lamps fallback |
| | 2613 | worn options before the Remove-only restriction |
| | 2918 | multiloc match (comment only) |
| `Native950MeleeCombat.java` | 54 | `Native950QuestHooks.onNpcDeath` in the default `Rewards.death` |
| | 144-145, 169, 218-219, 238-239, 593-594 | `attackRefusal` in `familiarReady`, `provoke`, `offensiveReady`, `attack`, `acquireTarget` |
| | 561 | auto-retaliate does not engage during a quest scene |
| | 153 | `damage` hook for the familiar's hits (`familiarStrike`) |
| | 684 | `damage` hook for player-to-NPC hits |
| | 887-888 | `available()` requires `Native950QuestNpcs.visible` (a private NPC is neither target nor attacker for others) |
| `Native950Death.java` | 95-97 | `onPlayerDeath` in `commit`, the policy point both native lethal paths reach (was `MeleeCombat.playerDied` only) |
| `Native950Session.java` | 173 | `onLogin` in `ready` |
| | 375 | a quest scene refuses walking |
| | 422 | `onLogout` BEFORE the logout checkpoint |
| `Native950World.java` | 766 | `populate("questModules", ...)` (label and comment) |
| `Native950QuestNpcs.java` | - | unchanged: its `worldTick` already calls `Native950QuestHooks.worldTick` (module + per-player ticks) and its `visible` calls `Native950QuestHooks.visible` |
| `Native950AuthoredSources.java` | 62 | comment only (the hook now answers every module) |
| `Native950GroundItemsView.java` | 61, 119 | per-viewer quest filter in publication and `visibleTo` |
| `Native950GroundPickup.java` | 36, 45 | `canTake` refusal, `taken` after the commit |
| `Native950EquipmentActions.java` | 29-30 | `equipRefusal` after skill requirements |
| `Native950BankPresets.java` | 100 | `equipRefusal` for preset loads |
| `Native950Shops.java` | 51-53 | `shopRefusal` |
| `Native950TranscriptActions.java` | 42-43 | `shopRefusal` said once for transcript shop actions |
| `Native950Instances.java` | 272-278, 281 | `Instance.spawn(npcId, source, profile)` overload |
| `Native950Quests.java` | 140, 176 | journal and publish through the registry's isolated calls |
| `Native950DevelopmentCommands.java` | 109 | `;;nxt quest ...` |
| `Native950QuestRegistry.java` | 79-82, 91-181, 196, 199, 205, 210, 239, 256, 294-302, 307-344 | modules (`modules()` under the registry lock), table loader, `verifyModules`, isolated `start`/`status`/`publish`/`rewards` (StackOverflowError included), quest points over `rowStatus`, a saved row answering before a 910 QuestManager mapping, `publishOne`, `journal` |
| `Native950QuestHooks.java` | whole file | the dispatcher (the old file was a two-quest OR) |
| `Native950QuestProgress.java` | 38-46, 55-59, 143-179 | caps, `needsWideRows`, reset carry, clamping `validateSnapshot` |
| `Native950SkillProgress.java` | 359-361, 384-399, 460-468, 565-568, 601-603, 627, 633, 709 | layout 7 |
| `Native950QuestExchange.java` | 9, 48-50, 53-57, 63, 66-67, 73, 76, 83-87, 94, 104 | `LongSupplier` state-word overloads; the no-item path (nothing consumed or produced: guards and re-checks only) |
| `Native950FeatureState.java` | 126 | a corrupt quest sub-state field is dropped alone on load |
| `Native950PotionEffects.java` | 391-392, 405-408 | quest rows and Cook's Assistant's hopper/flour-bin state carried across `Entity.reset(true)` |
| `Native950QuestIngredients.java` | 86-96 | `snapshotAcrossReset` / `restoreAfterReset` for that state |
| `Native950QuestScript.java` | 61-71 | `accept(...)` |
| `Native950ErnestTheChicken.java` | 96-136 | `registryEntry()` returns the module |
| `Native950GertrudesCat.java` | 90-120 | `registryEntry()` returns the module |
| `Native950QuestTestFixture.java` | 146-149, 157-170, 191, 196 | `approachAcross` (stand across a counter; `approachNpc` falls back to it when no free tile touches the NPC); NPC/object option 6 (examine) encoders (the two lines are byte-identical to q/kit's, so the branches merge cleanly) |
| `Native950QuestPipelineAcceptance.java` | rewritten body | every registered quest, modules through `devComplete`; the worst-case profile through the real save codec |
| `Native950SessionAdmissionAcceptance.java` | 215-217, 227-229 | modules covered through `devComplete` (no per-quest edit) |
| `Native950CooksAssistantAcceptance.java` | 339-341 | the flags bound is 31 bits now |
| `tests/modern947/Native950CooksAssistantTest.java` | 91-93, 115-129 | the same bound; over-cap rows clamp instead of wiping |
| `tools/modern/Native950CachePreflight.java` | 134 | `Native950QuestRegistry.verifyModules()` |

## 3. Save capacity and the feature tag

* `MAX_QUESTS` 512 (above the 362 catalogue keys), flags 31 bits (`MAX_FLAGS = Integer.MAX_VALUE`; negative = corrupt).
* Skill-progress **layout 7**, written ONLY when a save needs it (more than 64 rows or a flag word above 255): u16 row
  count, rows `{u16 key, s32 stage, s32 flags}`; it implies layout 6's int ore amounts. **One delivered completion is
  enough**: `Native950QuestRewards.DELIVERED` is flag bit 30 (FRAMEWORK 19.6), so a character's first delivered
  completion of a module quest makes layout 7 that character's normal format from then on (JUnit
  `Native950QuestSeamTest.aDeliveredCompletionIsSavedInLayoutSeven`). The bit position was kept: it is the framework's
  mandate the quest agents build on, and moving it into the low byte would take a flag bit from every quest while
  delaying layout 7 only until the 65th row. Decode accepts 1-7, reads the
  wide block for 7, and CLAMPS an over-long block (keeps the first 512 valid rows, reads the music and feature tail);
  it never returns "unreadable" for a long quest block (that used to drop every feature tag).
* **Byte-identity proof** (`tests/modern947/Native950QuestSaveCapacityTest.aNarrowSaveStaysByteIdenticalToMaster`): the
  fixture profile of `tools/quests100/QuestSaveGolden.java` (64 rows, 8-bit flags, money pouch, music, two feature tags)
  was encoded by master's own classes (`out/base`, 262b5cc) BEFORE any change; its Base64 (SHA-256
  1cf6e03efeaddf53e5f9c028e11118ff4ad2438ccc127d852e776ae14d665a26) is embedded in the test, and the foundation encoder
  reproduces it byte for byte (layout 5). The same test class proves: v7 round trip (300 rows, flags up to 2^20+299, and
  one wide flag alone), v5 -> v7 upgrade (the master save grows a 65th row, which used to throw; clearing it returns to the
  exact master bytes), the 512 cap with no wipe, over-cap clamp with the tail intact, aux round trip, aux bounds, and a
  corrupt aux field dropped alone.
* **Feature tag 34** (`Native950QuestAux.TAG`): tags allocated by constant scan of the whole tree (and the live
  Valthyron952 tree, read-only) are 1-22 and 24-33 (10 = Environment, 11 = MusicPlaylist, found by name). 23 is a gap
  that an older build may have written (unknown tags survive load/save, so reusing a gap could misread legacy bytes); 34
  is the next free tag. Layout: u8 version 1, u16 rows, `{u16 key, u8 length 1..64, bytes}` ascending; prepare before any
  mutation (throws when the envelope is full), commit inside the transaction; a commit re-applies only its own row when any
  feature write happened since the prepare (never reverting it). A field of another version (a later build's) is kept on
  load and saved back byte for byte, like an unknown tag; this build never reads or rewrites it. Only a structurally
  corrupt version-1 field is dropped.
* **Deploy note (one-way)**: a save that needs layout 7 cannot be read by a pre-foundation build: it answers
  "Unsupported skill progress format." and `Native950SaveStore` refuses the whole character (it does not overwrite the
  file, so nothing is lost). Because one delivered module-quest completion is enough, **rolling a server back past the
  foundation locks out every character that has finished one new quest** until the server rolls forward again. The deployed
  `950OpenSource` package must be refreshed together with this change (memory note "950 deployment split"), and its deploy
  notes must carry this sentence.

## 4. Production caller of every hook (grep of the branch)

| Dispatcher | Production call site |
|---|---|
| `handlesNpc` / `interactNpc` | `Native950Interactions.npcSkill` 1374; `processNpcSkillApproach` 1447 (with `questShadowed` 1387) |
| `acceptsItemOnNpc` / `useItemOnNpc` | `Native950Interactions.itemOnNpc` 2305; `processNpcSkillApproach` 1418; `completeItemOnNpc` 2347 |
| `visible` | `Native950QuestNpcs.visible` 58 <- `Native950NpcView` 65, `Native950NpcViewport` 155, `Native950MeleeCombat.available` 888 |
| `examineNpc` / `examineObject` | `Native950Interactions` 1687 / 1607 |
| `attackRefusal` | `Native950MeleeCombat` 145, 169, 219, 238, 594 |
| `damage` | `Native950MeleeCombat.damage` 684 (player hits); `familiarStrike` 153 (familiar hits, credited to the owner) |
| `onNpcDeath` | `Native950MeleeCombat` 54 (default `Rewards.death`, reached from `npcDied` for every style) |
| `shopRefusal` | `Native950Shops.interact` 52; `Native950TranscriptActions.shop` 42 |
| `acceptsObject` / `useObject` | `Native950Interactions.skillOption` 1183; `processSkillApproach` 1261 |
| `approach` | `Native950Interactions.object` 1627 |
| `matches` | `Native950Interactions.findObject` 2918 |
| `acceptsItemOnObject` / `useItemOnObject` | `itemOnObjectMode` 2189; `completeItemOnObject` 2287 |
| `handlesPair` / `combine` | `Native950Interactions.itemOnItem` 2136 |
| `handlesItem` / `useInventory` (+ quest lamps, standard and declared) | `Native950Interactions.backpack` 2456 |
| `handlesWorn` / `useWorn` | `Native950Interactions.equipment` 2613 |
| `equipRefusal` | `Native950EquipmentActions.equip` 29; `Native950BankPresets` 100 |
| `groundVisible` | `Native950GroundItemsView.refresh` 61, `visibleTo` 119 |
| `canTake` / `taken` | `Native950GroundPickup.take` 36 / 45 |
| `afterMovement` | `Native950Interactions.questMovement` 996 <- `afterMovement` 1074 <- `Native950Session.tickMove` |
| `onLogin` / `onLogout` | `Native950Session.ready` 173 / `close` 422 (before the checkpoint) |
| `onPlayerDeath` | `Native950Death.commit` 97 <- `Native950MeleeCombat.playerDied` 852 and `Player.sendDeath` 6044 (applyHit: poison, implings, scripted damage) |
| `handleButton` | `Native950Interactions.button` 1781; during a scene `Native950Interactions.handle` 462 |
| `populateRegion` (+ `spawns`) | `Native950World.drainSpawnRegions` 766 |
| `isAuthoredRow` (+ `spawns`) | `Native950AuthoredSources.isForeignAuthoredRow` 62 |
| `worldTick` / `playerTick` (+ kills, instances) | `Native950QuestNpcs.worldTick` 64 <- `Native950World.worldTick` |
| `verifyCacheBindings` | `Native950QuestRegistry.verifyModules` <- `Native950CachePreflight` 134 |
| `completedState` / `devComplete` / `devTile` / `describe` | `Native950QuestDevCommand` <- `Native950DevelopmentCommands` 109; `Native950QuestPipelineAcceptance`; `Native950SessionAdmissionAcceptance` |
| scene | `Native950Session.route` 375; `Native950Interactions` 457, 460 (buttons, player options), 1001, 1096, 1223, 1415 (pending approaches), 2371, 2612 (backpack, worn); `Native950MeleeCombat` 561 (auto-retaliate); ended by `Native950Death.commit` and `Native950Session.close` |
| quest rows (and the flour bin) across reset | `Native950PotionEffects` 391-392, 405-408 <- `Player.reset` |

## 5. The quest-lamp skill mapping (probe)

`tools/quests100/LampProbe.java` and `LampChoiceProbe.java` (all 28 items carrying a choice param) showed only one
choice lamp in 41350-41396 (41374 "Combat XP lamp", all seven flags) and two items that omit one flag. The mapping is
taken from the client itself: script 6035 (the lamp validator) decoded with `Valthyron952/tools/death2/cs2_decode_950.py`
and `cs2_switch_950.py` (read-only) switches on the skill (engine numbering) and reads one param per case:
0 Attack -> 4018, 2 Strength -> 4019, 1 Defence -> 4020, 3 Constitution -> 4021, 4 Ranged -> 4022, 6 Magic -> 4023,
5 Prayer -> 4024, 23 Summoning -> 4025, 15 Herblore -> 4026, 18 Slayer -> 4027, 28 Necromancy -> 7946. It matches
Vampyre Slayer's hand-written list for 41374. `resources/native950/quest-lamps-950.properties` pins the 43 lamps and
script 6035; `Native950QuestLamps.verifyCacheBindings` re-checks the count, 41374's skills/XP/level and 41352.

## 6. Tests and gates

New programs and tests:

* `Native950QuestModulesAcceptance` (135 checks, 59 encrypted inputs): test-only modules through the package-private
  `registerTestModule`, every hook through its production call site with real encrypted inputs and ticks - NPC claim,
  the controller gate, option 5, the shared chooser (two quests + the ordinary transcript), item-on-NPC walked from four
  tiles with the `processItemOnNPC` veto, NPC/object examine, an object with an approach tile, a multiloc form (and a
  stale form refused), item-on-object, item-on-item, a backpack option label, the standard quest lamp, the equip gate,
  a worn option, the ground filter / take refusal / taken, attack refusal, the damage hook, kill credit, player death,
  afterMovement, a button, the shop gate, per-viewer NPCs, spawns + audit + blocked tile, world/player ticks, the scene,
  the dev command, QuestBase (accept menu, varbit-only publish, a mid stage, give-or-pend completion with a full
  backpack, relog, claim exactly once, malformed row), pre-foundation arbitration (Witch's Potion keeps its onion and
  offers its own conversation in the chooser), a real `Native950Session` login and logout-before-checkpoint (the saved
  tile is the one the quest moved the player to), and isolation: a module registered FIRST that throws from 28 hooks
  (including `publish` in the relog's login publish and `journal` in the quest UI path) never breaks routing,
  population, ticks, the session or the other modules.
* `Native950QuestHelpersAcceptance` (23 checks): a private boss from `bossProfile` summoned, provoked, killed by an
  encrypted Attack, credited as an owned kill and counted; a quest door moving only the entitled player; a quest
  instance with a profiled NPC, tick/death/release callbacks; `Player.reset` keeping quest rows and sub-state;
  private ground items never duplicated.
* `Native950QuestPipelineAcceptance` now covers every registered quest (the 9 pre-foundation rows keep their exact
  screen text; the housing tutorial and every landed module are staged by `devComplete`; a failed table module fails
  it): 123 checks over 10 quests before the fixes, 473 with the worst-case profile phase (section 9, finding 11). **Baseline failure fixed**: it failed at master because 10 quests were registered
  and the table had 9 rows.
* JUnit `Native950QuestSaveCapacityTest` (9 tests) and `Native950QuestFoundationTest` (9 tests: the 102-row table,
  the loader with an absent/broken/wrong-key/non-module class, the pre-foundation modules, hook isolation including a
  LinkageError and the id index, the IdTable, tag ranges, scene bound, the 31-bit word, the dev command).
* Verification fixes (section 9): `Native950QuestSeamAcceptance` (encrypted inputs and real ticks: a familiar against
  quest immunity, the applyHit death path with a scene, a Doric clue step and Kili next to a module, Aubury's transcript
  owner, the Blue Moon Inn bartender across his counter - conversation, item-on-NPC and `approachAcross` - XP-only,
  XP-locked, claimed and empty rewards with a completion inside a scene, a declared and an undeclared out-of-range reward
  lamp, the scene's refusal of the home-teleport button and a player option); JUnit `Native950QuestSeamTest` (6 tests:
  layout 7 after a delivered completion, a newer tag-34 version kept opaque, a prepared sub-state that reverts nothing,
  the flour bin across the real death reset, index-build Errors isolated, per-viewer rows read once per index);
  `Native950QuestPipelineAcceptance.worstCase` (every registered quest plus every table quest's completed DELIVERED row,
  112 rows in layout 7, through the real save codec and the login publish).
* Verification fixes, round 2 (section 9): `Native950QuestSeamAcceptance` parts 9-10 (the program now makes 84 checks
  with 56 encrypted inputs). A walked Talk-to, with the scene begun between ticks and from the module's own
  `afterMovement`, is dropped, and so is a walked item-on-NPC. So are a ladder's Climb up, a ground Take and a bank
  booth's Bank clicked in the tick the scene begins. In every case the player stays put, no owner runs, and the same
  click works after the scene. A running woodcutting action stops. An attack approach is retired, and a provoked goblin's
  swings are not answered by auto-retaliate until the scene ends. Each fix line was removed in turn
  (`tools/quests100/recheck/scene-mutants.sh`, output `out/foundation-fix2-mutants.txt`), and each of the seven mutants
  fails on its own check. JUnit `Native950QuestSeamTest` gains `aStaleIndexBuiltConcurrentlyIsNeverServed` (now 7 tests),
  which fails when the pre-fix `index()` is compiled back in.

Gate numbers (full compile `out/foundation-full`; `gate.sh junit` and `gate.sh accept --all` with
`--tree wt/foundation --classes out/foundation-full --label foundation-fix`, on the final round-2 commit), compared with
`out/gate-baseline`. The round-1 run was moved to `out/gate-foundation-fix-round1`, and the pre-fix run is still in
`out/gate-foundation`:

| Gate | Baseline (master 262b5cc, `out/gate-baseline`) | Foundation before the fixes (`gate-foundation`) | After round-1 fixes (`gate-foundation-fix-round1`) | After round-2 fixes (final, `gate-foundation-fix`) |
|---|---|---|---|---|
| JUnit (`gate.sh junit`) | OK, 2,678 tests in 275 suites | OK, 2,696 tests in 277 suites | OK, 2,702 tests in 278 suites | **OK, 2,703 tests in 278 suites** |
| Acceptance (`gate.sh accept --all`) | 174 passed, 23 failed of 197 | 177 passed, 22 failed of 199 | 178 passed, 22 failed of 200 | **178 passed, 22 failed of 200** |

* **Zero new failures** (`out/foundation-fix-vs-baseline.txt`, digits masked). The 22 remaining failures are exactly baseline failures, and each one fails with the SAME
  first failure line as in the baseline log (compared line by line after masking numbers): AbilityBar, ActivityTracker,
  Adrenaline, Beasts, DeathLedger, DialogueRoutes, FamiliarCombat, FarmingRouting, LifeSigns, Navigation,
  OffensiveAbilities, ProductionThirdPass, Reach, SessionAdmission, SystemsUi (non-zero exit), and GrandExchange
  Backend/Banker/Catalog/EconomicUi/Favourites/Ui and Grouping, which exit 0 but print their PASS line with a prefix
  ("GE backend PASS: ...") that the gate's `^PASS` rule does not accept - unchanged from the baseline.
* **Fixed:** `Native950QuestPipelineAcceptance` (see above).
* **Added and passing:** `Native950QuestModulesAcceptance`, `Native950QuestHelpersAcceptance`, `Native950QuestSeamAcceptance`.
* Every pre-foundation quest acceptance passes: Cook's Assistant (one bound updated for 31-bit flags), Druidic Ritual,
  Sheep Shearer, Witch's Potion, The Restless Ghost, Goblin Diplomacy, Vampyre Slayer, Ernest the Chicken, Gertrude's
  Cat, `Native950QuestR6Regressions`, `Native950QuestsAcceptance`, `Native950QuestCompletionAcceptance`,
  `Native950QuestIngredientsAcceptance`, `Native950HousingUiAcceptance`, `Native950DyesAcceptance`.
* Logs: `temp/quests100/out/gate-foundation-fix/` (`junit.log`, one log per acceptance), summaries
  `out/foundation-fix-junit-gate.txt` and `out/foundation-fix-accept-gate.txt`. The round-1 run is in
  `out/gate-foundation-fix-round1/` (summaries `out/foundation-fix-round1-*-gate.txt`), and the pre-fix run is in
  `out/gate-foundation/`. (`out/gate-foundation-fix-run1/` is an intermediate run on an earlier round-1 commit.)
* The first round-2 JUnit run failed `Native950QuestSeamTest.perViewerRowsAreReadOncePerIndex` with an NPE, which
  round 1 had passed. The cause was a race in the foundation's lazily built hook index. The world thread, started by an
  earlier suite, published an index it had built from the module list as it stood before the test registered its module.
  Section 9, item R2-5, has the fix and its deterministic test.

## 7. Approximations and things the engine cannot do faithfully

* The shared chooser: retail folds quest topics into each NPC's own first menu; here one menu lists the quest topics
  first, then "Talk about something else." (the transcripts' own label), which runs the router's own owner of that NPC
  (a clue step, Kili's forge talk) or the NPC's transcript - APPROXIMATED, documented in the guide. That owner runs one
  tick after the choice (the click is re-dispatched through the router's approach).
* A narrated scene refuses every interface button and player option except the quest's own interface and the
  completion scroll. Retail hides the HUD during a cutscene, and here that is APPROXIMATED as a refusal message. The
  ribbon's Exit/Logout is refused too, for the scene's bound (at most 100 ticks). Closing the client still logs out and
  ends the scene.
* A click made just before a scene begins is dropped, not deferred: it does not run when the scene ends.
* A scene does not make the player unattackable. `begin` retires the player's own encounter the way a teleport does,
  but an aggressive or provoked creature can still hit them during the scene. The player does not answer (auto-retaliate
  is held) and cannot act. Retail cutscenes take the player out of the fight entirely, so this is APPROXIMATED. The guide
  (pitfall 22) tells modules to run scenes where nothing is fighting the player.
* The quest start menu stays the APPROXIMATED Accept Quest / Not Right Now (the overview's Accept stays disarmed).
* Quest choice lamps are offered as a dialogue menu, not the lamp skill screen (as Vampyre Slayer already did).
* Scenes are narrated: no camera, hint-arrow or sound packet is verified on this revision (ROUTERS 17-20).
* Quest doors move the entitled player with `useStairs`; the door does not visibly swing for them.

## 8. Open issues

* `q_check_eol` is vacuous in this environment: its `grep -c $'\r$'` counts every line (for LF and CRLF files alike),
  so it never detects a real rewrite and flags new, not-yet-staged files as "LF->CRLF". This branch was verified with a
  byte-level check instead (`tr -cd '\015'` on the merge-base blob and the working file): every pre-existing file keeps
  its exact EOL style (CRLF files fully CRLF, LF files LF). Run `q_check_eol` after `git add -A`.
* Legacy 910 paths that empty a player's temporary attributes WITHOUT the reset carry, so they would drop the quest rows,
  the feature envelope (tag 34 included) and the native containers binding if a native player ever reached them:
  `Player.resetForDungeoneering` (calls `super.reset(true)`; `Dungeoneering.java:461`),
  `SpiderBossInstance.java:235`, `VoragoInstanceController.java:513` and `Araxxor.java:1004`
  (`player.getTemporaryAttributtes().clear()`). Native players do not reach these 910 paths (the brief: legacy handlers
  are not a fallback for a native player). Not changed.
* `Native950SessionAdmissionAcceptance` still fails for its baseline reason at its line 102 (the admission burst of a fresh
  profile carries two VARP_LARGE frames), so its edited quest coverage (`requireEveryRegisteredQuestIsCovered`,
  `completeEveryQuest`) **never executes: the worst-case admission LOAD (packets/bytes in the admission window) is
  unverified** until that baseline failure is fixed. The worst-case profile's persistence and login publish are proven
  separately: `Native950QuestPipelineAcceptance.worstCase` completes every registered quest at once plus every table
  quest's completed row with DELIVERED (102+ rows, layout 7), relogs through the real save codec and checks every row, every
  status, every quest variable and the quest points.
* The acceptance kit prototype (`understand/testing/kit`) is not landed; the fixture gained option-6 encoders only.
* `ObjectDestinations` OPEN/CLOSE rows still cannot carry quest requirements; quest doors are claimed by the module
  (it dispatches before `Native950ObjectNavigation`) and passed with `Native950QuestDoors`.
* Walking during a scene is refused in `Native950Session.route`. The quest test fixture does not route walks, so that
  one refusal is proven by code reading, not by an acceptance.
* The legacy single-banker approach (`pendingNpcOption`, `npcView.banker()`) is dropped by the same line as the bank
  booth and chest approach (`Native950Interactions` 1096). The seam acceptance drives that line through the booth, but
  it does not drive the banker option itself, because the quest fixture has no configured legacy banker. `begin` also
  cancels a fire being lit (`Native950Firemaking.cancelPending`), which is proven by code reading only; the running
  skilling action and the combat approach are proven.
* After merge: rebuild `out/base` (`q_base`) so quest agents compile against the new signatures, and refresh the
  deployed `950OpenSource` package (layout 7).

## 9. Verification fixes

Three adversarial verifiers (`foundation-v-save`, `foundation-v-routing`, `foundation-v-author`) returned 19 findings.
Their reproduction probes are copied under `tools/quests100/verify/` (`SaveAdversarialProbe`, `VerifyRoutingProbe`,
`VerifyDoricClueProbe`, `AllLampsProbe`, plus `LampParamProbe` and `CounterNpcProbe`) and were re-run on the fixed branch. New proof:
`Native950QuestSeamAcceptance` (encrypted inputs and real ticks, one pinned test module,
`resources/native950/quest-seam-acceptance-950.properties`), JUnit `Native950QuestSeamTest` (6 tests), and a worst-case
phase in `Native950QuestPipelineAcceptance`.

| # | Finding (severity) | Outcome | Proof |
|---|---|---|---|
| 1 | DELIVERED (bit 30) moves a save to layout 7 after one delivered completion; a pre-foundation build cannot load it (minor) | **Kept and documented.** The bit is FRAMEWORK 19.6's mandate, which the quest agents build on; moving it to bit 7 would take a flag bit from every quest and only delay layout 7 until a player's 65th row. Section 3 now says plainly that one delivered completion is enough and that rolling back past the foundation locks such characters out (one-way, nothing lost); the 950OpenSource deploy notes must carry that sentence; guide section 5 and pitfall 12; `Native950QuestRewards` class doc | JUnit `aDeliveredCompletionIsSavedInLayoutSeven`; `SaveAdversarialProbe` still prints "one completed QuestBase row (flags=DELIVERED) -> skill-progress layout 7" (expected) |
| 2 | A tag-34 field of another sub-state version is dropped at load (minor) | **Fixed.** `Native950QuestAux.validSaved` keeps a field whose version byte is not 1 (bounded like any field) opaque; `get` answers null, `prepare` refuses, `set` returns false, and the next save carries it byte for byte. Only a corrupt version-1 field is dropped | JUnit `aSubStateFieldOfAnotherVersionIsKeptOpaque`; `SaveAdversarialProbe`: "tag 34 version 2 after load: [2, 0, 1, 0, 5, 1, 7]" (was null) |
| 3 | `Native950QuestAux.commit` installs the whole envelope captured at prepare time (minor) | **Fixed.** `prepare` returns `Native950QuestAux.Prepared` (base envelope, key, row, result); `commit` installs the result only while the player still holds the base envelope, otherwise re-applies only this quest's row onto the current envelope (false and a log line only if that no longer fits); it never throws | JUnit `aPreparedSubStateNeverRevertsAnotherWrite` (another stream's tag and another quest's row written in between both survive) |
| 4 | Cook's Assistant's flour bin and hopper are lost across `Player.reset(true)` (minor, pre-existing) | **Fixed.** `Native950QuestIngredients.snapshotAcrossReset/restoreAfterReset`, carried as slot 7 of `Native950PotionEffects.snapshotAcrossReset` | JUnit `theFlourBinSurvivesTheRealDeathReset` (the real `player.reset()`, then a capture: MILL = [1, 12]) |
| 5 | Open issues omit other legacy paths that clear the temporary attributes (minor) | **Fixed (documented).** Section 8 lists `SpiderBossInstance.java:235`, `VoragoInstanceController.java:513` and `Araxxor.java:1004` next to `resetForDungeoneering`; guide section 5 too. Not routed through the carry: native players never reach these 910 paths | grep of the tree (the two other `clear()` calls, `Araxxor.java:1034` and `Telos.java:481`, clear the NPC's own map) |
| 6 | Familiar hits bypass `Native950QuestHooks.damage` (major) | **Fixed.** `Native950MeleeCombat.familiarStrike` applies the hook for the owner right after `Native950WarriorsGuild.allowsDamage` | Seam acceptance part 1: encrypted Summon (spirit wolf) and Attack on a goblin a quest makes immune: the wolf's positive hits reach the hook (instrumented through `familiarStrike`) and land as 0; once allowed, the same hits damage it. `VerifyRoutingProbe` A: "goblin hp 55 -> 55, module damage() calls 9" (was 55 -> 48, 0 calls) |
| 7 | `onPlayerDeath` and the scene end are wired to one of the two lethal paths (major) | **Fixed.** The hook moved into `Native950Death.commit`, which both paths reach; the call in `playerDied` was removed, so it runs once per death. Guide hook row and section 4 corrected | Seam acceptance part 2: a lethal `applyHit` during a scene gives onPlayerDeath once and ends the scene, still once after 10 more ticks; modules acceptance part 12 still sees exactly one call on the melee path. `VerifyRoutingProbe` B: "onPlayerDeath calls 1; scene active before=true after death=false" |
| 8 | The quest branch shadows non-quest owners dispatched after it: clue steps, Necromancy's Kili (major) | **Fixed for every such owner.** At the quest line the router asks whether any owner besides the quest modules claims the option now (`Native950Interactions.questShadowed`: `npcSkill` with a one-dispatch bypass) and hands it to `Native950QuestHooks.npcClaim`. On a Talk-to option the chooser is then always shown (even for a module with no topic) and "Talk about something else." re-dispatches the click past the quest modules through the same approach and controller gate. A pre-foundation quest keeps its own chooser entry (the ordinary entry keeps the transcript). The transcript owners (`Native950DialogueClaims`' Talk-to, the unported-id transcripts) are not counted: the ordinary entry already plays the transcript and a module with no topic keeps owning such an NPC's whole conversation. Non-Talk options stay shadowed: the guide lists every owner after the quest line and says not to claim them | Seam acceptance part 3: Doric with an active easy-clue step and a module claiming him: chooser [A Soul's Bane, Talk about something else.]; the ordinary entry completes the clue step (done 0 -> 1, clue 2698 consumed, module not called); without a clue step the module runs directly. Part 4: Kili: the ordinary entry runs Necromancy's forge explanation, the quest entry runs the module. Part 5: Aubury (DialogueClaims' Talk-to): a module with no topic still runs directly |
| 9 | The index build lets AssertionError/StackOverflowError escape every hook (minor) | **Fixed.** `put` and the `spawns()` read catch every throwable `isolated()` covers, log it through `failed()` and report it in `audit()`; `Native950QuestInstances.isolated`, every registry isolation filter and the reflective loader include StackOverflowError (the loader AssertionError too) | JUnit `anIndexBuildErrorIsIsolated` (npcIds AssertionError, spawns StackOverflowError, real recursion in itemIds: worldTick, afterMovement and onLogout run, another module still combines, the audit names it). `VerifyRoutingProbe` C: "visible() returned true (isolated)", "worldTick isolated" |
| 10 | Scene mode does not hold interface-driven teleports or player actions (minor) | **Fixed.** `Native950Interactions.handle` refuses every InterfaceAction and PlayerAction during a scene ("You cannot do that during this scene"), except the completion scroll and the modules' own `handleButton`. Guide scene row and pitfall 22 | Seam acceptance part 8: the home-teleport button 1465:34 refused (no lodestone network, the player stays put), a player option refused, the module's own interface answered, the same button not refused after the scene |
| 11 | SessionAdmission's new quest coverage never executes (minor) | **Stated, and the profile proven separately.** Section 8: the admission-load measurement stays unverified until the baseline failure at its line 102 is fixed. `Native950QuestPipelineAcceptance.worstCase` completes every registered quest at once plus every table quest's completed row with DELIVERED (112 rows, layout 7), relogs through the real save codec and checks every row, status, quest variable and the quest points. Building it exposed a real defect, now fixed: `Native950QuestRegistry.status` answered a key with a 910 QuestManager mapping (Perils of Ice Mountain, key 136) from the 910 manager even when a native row existed, against the guide's prerequisite rule; a saved row now answers first | Pipeline acceptance PASS line (worst-case clause) |
| 12 | `QuestBase.visible` costs O(rows) per viewer per tick (minor) | **Fixed.** The index reads each module's `spawns()` once and keeps its viewer-restricted rows by NPC id (`Native950QuestSpawns.RowTable`); `Native950QuestSpawns.visible` probes that table (an unregistered module still scans) | JUnit `perViewerRowsAreReadOncePerIndex` (3,000 lookups, `spawns()` not read again); modules acceptance part 3 (per-viewer publication) unchanged |
| 13 | XP-only or empty rewards are never delivered and stay owed (critical) | **Fixed at the root.** `Native950QuestExchange.exchange` has a no-item path: with nothing consumed and nothing produced it touches no container but runs the same guards, busy token and re-checks before the commit. Messages no longer ask for "0 free backpack spaces". The same empty exchange is what `Native950GertrudesCat.payBoys` uses for a money-pouch payment, which therefore could never succeed before (code reading; its acceptance does not cover the pouch branch) | Seam acceptance part 6 at the bartender: `Reward.none().xp(MAGIC, 875)` delivered in the completing exchange (DELIVERED set, Magic +875); XP locked: stage committed, reward owed with the lock message, no XP; unlocked: the claim pays once and a second talk pays nothing; `Reward.none()` completes delivered, never owed |
| 14 | Reward lamps outside 41350-41396 are not routed (major) | **Fixed for declared lamps.** Rub on any reward lamp (`Native950QuestLamps.isRewardLamp`: Rub at option 1, param 58 > 0, 4242 present or a choice flag, not in the generic table) that a registered module lists in `itemIds()` is routed to `Native950QuestLamps`; `skill()` reads a missing 4242 as -1, never Attack. Not routed globally: the cache holds over a hundred other Rub lamps whose behaviour nobody has verified, and a quest verifies its own lamp against the wiki reward. Guide section 7 | `LampParamProbe` (every lamp the verifier named carries 4242; all 43 standard lamps carry 4242 or choice flags). Seam acceptance part 7: Imp Catcher's 39841, listed: "The lamp grants you 875 Magic XP." and consumed; 42924, listed by no module: untouched |
| 15 | The guide's `nearNpc` guard closes conversations across a counter (major) | **Fixed.** `nearNpc` uses `Native950NpcReach.canInteract`, the router's own reach; `touchingNpc` added for contact steps; guide section 3 and pitfall 2 | Seam acceptance part 5: the Blue Moon Inn bartender (733): the router serves him across the counter, the nearNpc-guarded conversation opens there (nearNpc true, touching false) and its second page shows |
| 16 | The walked item-on-NPC refuses NPCs served across a counter (major) | **Fixed.** Both item-on-NPC routes use `Native950NpcReach.strategy` | Seam acceptance part 5: Beer used on the bartender from 3221,3399 reaches `useItemOnNpc` from a tile across the counter, with no "You cannot reach that NPC" |
| 17 | No documented way to place standing NPCs with spawns off (minor) | **Documented.** Guide section 6 step 5: the overlay properties (the full live list), `Native950CityPopulations.populateRegion`, the other owners' populators, the kit's `liveWorld` | The seam acceptance places the Varrock bartender, Doric and Kili exactly that way |
| 18 | Combat and NPC publication in an acceptance undocumented; `talk()` cannot approach a counter NPC (minor) | **Documented, fixture extended.** Guide section 10: `attach`, `sync`, the tick loop, `detach` (and the kit's `kill`). New `Native950QuestTestFixture.approachAcross(n)` stands across the NPC's counter where a player is served (`approachNpc`, and so `talk`, teleports beside the NPC, which for the Varrock NPCs is behind the counter - `CounterNpcProbe` found no Varrock NPC without a free touching tile - and now falls back to `approachAcross` when there is none). No combat helper was added to the fixture: the kit branch adds `worldTick` to the same file and a second copy would conflict at merge | Seam acceptance part 5: `approachAcross(bartender)` stands across the counter (canInteract true, touching false) and an encrypted Talk-to there opens the conversation without a walk |
| 19 | A claim declined by stage shows "not ported yet" (minor) | **Documented.** Guide section 2 and pitfall 8: claim your own quest items and objects whenever they are used and answer a wrong stage in-game ("Nothing interesting happens."); claim by stage only on shared NPCs | - |

### Round 2 (`foundation-v-recheck`)

The recheck verifier returned four findings. Its probe `ScenePendingApproachProbe` is copied to
`tools/quests100/recheck/`. The table also covers a fifth item (R2-5), a defect that the round-2 JUnit gate itself exposed.

| # | Finding (severity) | Outcome | Proof |
|---|---|---|---|
| R2-1 | A quest scene does not stop a walk-then-interact already in progress: the player keeps walking and the interaction runs mid-scene (major) | **Fixed for every pending approach the router holds, and for the player's own actions.** `Native950Interactions` drops a pending approach that meets an active scene instead of dispatching it: `processNpcSkillApproach` (NPC and item-on-NPC, 1415), `processSkillApproach` (object and item-on-object, 1223), `processGroundPickup` (1001) and the banker/booth/chest approach (1096). The check sits inside each dispatcher, so it holds whether the scene began between ticks, from a module's `afterMovement` (which runs just before them), or from another dispatch in the same tick. `Native950QuestScene.begin` also stops the skilling action (`ActionManager.forceStop`) and a fire being lit, and retires the player's combat (`Native950MeleeCombat.stop`, as teleports do). `Native950MeleeCombat` (561) holds auto-retaliate during a scene. The class comment, guide row and pitfall 22 describe all of this | The verifier's probe on the fixed build reads "at 2954,3439 moved=false module talks=0" (it read "at 2958,3439 moved=true module talks=1"; `out/foundation-fix2-scene-probe.txt`). Seam acceptance parts 9a-9g and 10 cover this (section 6). Seven mutants each remove one fix and each fails on its own check: npc, object, ground, bank, combat, action, retaliate (`out/foundation-fix2-mutants.txt`) |
| R2-2 | The report tables cite stale `Native950Interactions` line numbers and the wrong QuestHooks size (minor) | **Fixed.** Sections 2 and 4 were regenerated from `git diff -U0 <merge-base> HEAD` and a grep of the final tree. The same pass corrected the older `Native950MeleeCombat`, fixture and `Native950QuestExchange` references. `Native950QuestHooks` is 611 lines: 603 when the finding was written, plus 8 for R2-5 | `grep -n "QuestHooks\.\|QuestScene\." Native950Interactions.java` against sections 2 and 4 |
| R2-3 | Trivial merge conflict with q/kit in `Native950QuestTestFixture.java` (minor) | **Fixed.** The trailing `// QUESTS100: option 6 = examine` comments were dropped, so both option-6 lines are byte-identical to q/kit's | `git merge-tree --write-tree q/foundation q/kit` and `... q/foundation q/protocol` both merge cleanly (at 2ff0336 and after) |
| R2-4 | The `Native950QuestScene` class comment omits the interface-button and player-option refusals that fix 10 added (minor) | **Fixed.** The class comment now lists every refusal: walking, world clicks, every interface button and player option (lodestones, teleports, abilities, and the ribbon including Exit/Logout, so no UI logout for at most 100 ticks), and backpack/worn options. It also lists the only exceptions (the completion scroll and the modules' `handleButton`), the dropped pending approaches and what `begin` stops. The guide row and pitfall 22 match | code reading |
| R2-5 | (found by the round-2 JUnit gate) `perViewerRowsAreReadOncePerIndex` failed with an NPE: a stale hook index was served (minor; it affects tests and any registration while the world ticks) | **Fixed.** `Native950QuestHooks` stamps each index with the registration generation it was built at (`invalidate` bumps the generation), and `index()` rebuilds instead of serving an index from an older generation. `Native950QuestRegistry.modules()` now takes the registry lock, so the world thread's copy cannot race a registration | JUnit `aStaleIndexBuiltConcurrentlyIsNeverServed` parks a build on a second thread after it has copied the module list, registers a module, and releases the build. With the fix the module is always found. With the pre-fix `index()` compiled back in, the test fails with "the stale index (built before m registered) is never served" |

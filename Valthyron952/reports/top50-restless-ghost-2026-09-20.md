# Roadmap #13: The Restless Ghost (950)

Implemented the ordinary current RuneScape quest loop in the main 950 project. Start by talking to Father Aereck in Lumbridge church. No command or fabricated quest item is needed to complete it.

## Player flow

1. Accept Father Aereck's request, then visit Father Urhney in the hut on the west side of Lumbridge Swamp.
2. Receive a ghostspeak amulet, wear it using the ordinary inventory Wear option, and open the cemetery coffin. The resulting ghost is visible only to its owner.
3. Speak to the ghost while wearing the amulet. Search the rocks at the southeast swamp mine to recover the muddy skull. A skeleton warlock attacks; fleeing is sufficient and killing it is not required.
4. Use the skull on the coffin, or open the coffin while carrying the skull. Completion consumes precisely that ordinary skull and awards one quest point.
5. Receive a Prayer XP lamp and five ancient bones. If six backpack spaces are unavailable, completion is saved with an unpaid entitlement; Father Aereck delivers the whole reward later, exactly once.
6. Rub the lamp for a fixed 125 Prayer XP. Bury the bones through the existing Prayer system. Each bone has 200 base XP; the existing server Prayer rate is 7x, so this build awards 1400 XP per bone. This patch does not alter global skill rates.

Lost skulls can be recovered from the same mound. Father Urhney replaces lost amulets, including after completion. An amulet or skull in the bank prevents duplicate replacement. Merely carrying the amulet does not translate the ghost.

The current [quest transcript](https://runescape.wiki/w/Transcript:The_Restless_Ghost) supports the ordinary route, worn-amulet requirement, recoverable skull and deferred rewards. The reward items and their values are independently recorded in the cache and on the [ancient bones page](https://runescape.wiki/w/Ancient_bones_(The_Restless_Ghost)). The 2021 interaction update permits returning the skull by interacting with the coffin; the port supports both that and item-on-object.

## Cache and world evidence

`tools/generate_950_restless_ghost.py` independently reads the paired cache. It verifies the map placements and emits 24 SHA-256 pins in `resources/native950/restless-ghost-950.properties`, with detailed evidence in `protocol-analysis/restless-ghost-950-evidence.json`. `tools/RestlessGhostProbe950.java` records the decoded metadata and collision checks in `temp/restless-probe.txt`.

| Role | Current950 identity |
| --- | --- |
| Quest | Catalogue key 11, definition 27, varp 2324, started 1/completed 5, 1 QP |
| Father Aereck |456, existing roster anchor3244,3205,0 |
| Father Urhney |458, clear hut anchor3147,3175,0 |
| Personal restless ghost |457, clear tile3249,3192,0 |
| Skeleton warlock |459, clear tile3235,3145,0 |
| Ghostspeak amulet / muddy skull |552 /553 |
| Prayer XP lamp / ancient bones |41379 /15410 |
| Cemetery coffin |Map base 89480 at3250,3192,0, type 10, rotation 1; forms 89481/89482, varbit 10790 |
| Burial mound |Map base 47713 at3235,3146,0, type 10, rotation 2; forms 47714/47715, varbit 10791 |

All NPC menus, item operations, quest rewards, object variants and relevant varbit definitions are pinned. The map anchors use actual index 5 location/settings files. The mound is the current [Restless Ghost rocks](https://runescape.wiki/w/Rocks_(The_Restless_Ghost)); old coffin IDs 2145/15052/15053 do not identify the right current scenery.

The ordinary server stages are 0 not started,1 accepted,2 amulet obtained,3 missing skull explained,4 skull recovered,5 complete. The cache directly establishes the quest key, varp, start/end boundaries and reward text; the intermediate server mapping follows the implemented sequence. Completion flag 0 means the reward is pending, and flag 1 means delivered. These use the existing generic saved quest-progress structure, with no new save-file format.

## Safety and ownership

- Item transactions prepare the entire exchange before permission callbacks and revalidate the active channel, controller, dialogue, player location, quest stage/flags and exact container ownership afterward.
- Source items require the exact ordinary, unmodified item; container plans reject same-ID replacement or changed inventory/equipment state. The coffin reference must remain the exact current world object.
- Dialogue replies retain the NPC, its position, the channel and controller. Replaced dialogues remain intact; stale replies cannot overwrite them.
- Reentrant claims cannot issue extra items. Full backpacks do not remove the skull early, partly deliver rewards, or discard pending rewards.
- Ghosts disappear on logout, completion or departure. Warlocks expire and do not permanently respawn. Personal ghosts are filtered in both NPC viewport paths.
- Authored population saturation is checked before ghost creation and before/after skull permission callbacks. It refuses cleanly, preserving inventory/progress and the connection. Regional quest NPC admission skips a full population and can retry later.
- Unknown saved stages/flags do not grant completion, items or unlocked object state.

## Combat scope

The [RS3 skeleton warlock evidence](https://pt.runescape.wiki/w/Esqueleto_bruxo) specifies level 7, 500 life points, magic damage up to 20, accuracy 150 and armour 150. The cache independently supplies magic accuracy param 3 = 150, magic damage param 965 = 200, armour 2865 = 150 and attack period 14 = 4. Its melee accuracy 29 = 37 and melee damage 641 = 150 are deliberately not used as magic values.

A quest-only immutable profile uses 50 engine HP and 2 maximum engine damage. The common combat loop accepts a narrowly scoped damage hook for this exact profile identity because its usual rounding to multiples of 10 would otherwise turn attacks dealing 20 displayed life points into zero. All other NPC profiles retain their established damage path.

The current wiki leaves Attack/Magic and Defence levels unknown and the shipped 910 authored rows have zero levels. The quest-only profile retains those zero values under the existing approximate RS2 accuracy calculation; generic catalogue validation is unchanged. This is not a claim of retail-exact hit chance. No unverified animation, projectile or cinematic is emitted. The 120 tick encounter expiry is a bounded cleanup policy, not a claim about retail timing. The existing gravestone cosmetics UI and upgraded ghostspeak amulet variants are outside this bounded quest milestone.

## Verification

`Native950RestlessGhostAcceptance` passed **201 checks, 99 encrypted inputs, 3097 independently decoded output frames and 13 complete save/relogin round trips**, using the installed cache and actual map objects. Log: `logs/top50-restless-ghost-2026-09-20.log`.

Coverage includes encrypted NPC dialogue, Wear, current object morph clicks, skull-on-coffin, Rub and Bury; full ordinary completion with immediate and deferred rewards; all saved stage boundaries; banked/lost items; modified items; same-ID source replacement; replaced coffin; controller veto/lock/state mutation; reentrancy; stale controller/walking replies; replacement dialogue retention; automatic warlock aggression and fleeing without a kill; expiry after disconnect; and population capacity exhausted before or during a transaction.

The isolated acceptance accelerates server ticks. Between individual Bury checks it explicitly clears the existing wall-clock one-tick lock, rather than waiting in real time; live Prayer code is unchanged. Warlock movement is processed through `processNative950Movement` during combat verification. The test creates only in-memory accounts, saves through the real codec, and never writes x/z or any player account file.

Production files: `Native950RestlessGhost.java`, `Native950RestlessGhostDialogue.java`, the quest registry registration and the new pin resource. Shared root hooks route NPC/object/item actions, both NPC visibility paths, population/ticks/logout and preflight. The combat agent supplied guarded `provoke` and the narrow damage adapter. Root supplied the authored-population capacity query.

Existing registry backup: `implementation-backup/restless-ghost-2026-09-20/Native950QuestRegistry.java`. No shared Gradle build or runtime restart was performed by this subtask.

## Shared deployment

Integrated, regression-tested and deployed with jar SHA-256 `458230C69429E53A9116E86B264958780C8D71760CD4C4DD276AC0FB0FCFF168`. See HANDOFF-TOP50-QUEST-MATERIALS-2026-09-20.md for the final shared acceptance results, live-check limits, backup and runtime details.

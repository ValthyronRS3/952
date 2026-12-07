# Dungeoneering - big8 report (branch q/dungeoneering)

Feature: finish Dungeoneering with real procedural floor generation, per the current RS3 wiki (Dungeoneering Remastered,
11 May 2026, and its June 2026 patches). Everything below is on branch `q/dungeoneering` in
`temp/big8/wt/dungeoneering`; nothing was merged, deployed or run against the live tree.

## What was built

### 1. Procedural floors (new)
- **Generator** `Native950DgLayout` (pure, seeded, JUnit-tested): grid 4x4 / 4x8 / 8x8 for Small / Medium / Large with the
  wiki's room counts 10-16 / 23-32 / 50-64 ([Dungeoneering#Dungeon size](https://runescape.wiki/w/Dungeoneering#Dungeon_size));
  random spanning tree, dead-end pruning, critical path from the boss leaf plus 3-4 random rooms, re-rooting on a
  non-corridor critical room (the original 910 `DungeonStructure` algorithm), key/lock pairs that can never deadlock
  (one door per key, 63 key types - the gold shield key was removed, [Dungeoneering keys](https://runescape.wiki/w/Dungeoneering_keys)),
  guardian doors (never in the start room), skill doors and challenge rooms only on high complexity
  ([Complexity](https://runescape.wiki/w/Complexity)). A validator simulates key collection; 6,000+ seeds per acceptance run
  and 1,200 in JUnit are all solvable.
- **Room catalogue** `Native950DgRooms` + `resources/native950/dungeoneering/rooms.tsv`: the 117 normal and 4 starting room
  templates of the 950 cache (normal chunk y = 240 + 48*theme, start = 624 + 16*theme, low-complexity start rooms six
  chunks west without furnace/obelisk/rift). Door sets are **re-derived from the cache's themed door objects**
  (50342/50343/50344/53948/55762) for all five map themes at load; all 605 room/theme combinations match. Rooms are
  placed with a rotation so their doors equal the generated room's doors.
- **Runtime** `Native950DgFloor`: builds the floor as one multi-square timed instance (`Native950Instances`, per-chunk
  rotated copies, planes 0-1), dresses the doors, and runs the rules:
  - "the first attempt to open [a door] will reveal the room on the other side ... the second attempt ... enters"
    ([Dungeoneering#Doors](https://runescape.wiki/w/Dungeoneering#Doors));
  - guardian doors stay locked until the room's monsters are dead ([Guardian door](https://runescape.wiki/w/Guardian_door));
  - key doors: themed key door + lock overlay (50208+k, "Unlock"); keys lie on the floor at the template key spot, the
    native Take puts them straight into the party **key bag** ("Your party found a key: ...") and a key opens its one door;
  - skill doors (16 types x 5 themes from the original table, cache names verified): level check with boosts, wiki failure
    messages, success gives (level x 5) + 10 skill XP and 10% of that as Dungeoneering XP
    ([Dungeoneering/Doors](https://runescape.wiki/w/Dungeoneering/Doors));
  - boss room: the generated floor's boss door leads into the existing real boss chamber (`Native950BDungeoneeringFloorBosses`,
    30 bosses); leaving through the chamber's door returns to the floor in front of the boss door; the boss and its HP
    survive re-entry; the ladder after the kill pays the floor;
  - death respawns in the starting room and counts toward the -6% penalty ([Dungeoneering#Death](https://runescape.wiki/w/Dungeoneering#Death));
    the floor is a safe-death domain (items kept);
  - the starting room's Dungeon exit leaves without reward; the ring's teleport or any teleport out abandons the run;
    teleport spells are refused inside a floor.
- **Room monsters** `Native950DgMonsters`: the all-floor and theme families of [Dungeoneering/Monsters](https://runescape.wiki/w/Dungeoneering/Monsters)
  (`floor-monsters.tsv`, 40 families, 737 cache ids). 96 versions use existing catalogue combat rows; **531 more fight with
  their wiki infobox row** (`monster-stats.tsv`, 614 rows: life points, max hit, style, levels, aggression) plus the cache's
  own speed/accuracy/armour/affinity params, animations borrowed from an admitted sibling version. 627 versions total, every
  theme reaches level 141. Up to 3 monsters per room (+1 per extra party member), ~4/5 of rooms occupied, level from the
  party's combat level, complexity, floor depth and monster count.
- **Drops** `Native950DgLoot`: Daemonheim monsters always drop Daemonheim bones; food (second-best tier the player can
  fish/cook), daggers, runes, and on high complexity rusty coins, ores, branches, textiles
  ([Template:Dungeoneering droptable](https://runescape.wiki/w/Template:Dungeoneering_droptable)); the surface drop table the
  shared death path rolls is removed. All of these are purged when the player leaves.
- **High-complexity resources**: trees, ore rocks and fishing spots in revealed rooms (tiers up to the party's best) and the
  starting room's furnace/anvils, reusing `Native950DaemonheimResources` skilling (now shared by the party).
- **Challenge rooms** `Native950DgPuzzles`: **Levers** and **Flip tiles** on all five themes from their real cache templates
  (door order chosen to fit the room, exits are the puzzle's own locked doors, verified in the cache). Levers: 5 pulls in the
  window (6 - d) + 23|20 / d ticks, reset + 30% gas outside the centre. Flip tiles: Imbue (Runecrafting requirement) flips
  the plus shape, Force flips one tile and hurts. ([Dungeoneering/Puzzles](https://runescape.wiki/w/Dungeoneering/Puzzles)).
- **Smuggler** in the start room: Talk-to reports rooms opened/keys held and names the boss once its room is found.

### 2. Parties (new) `Native950DgParty`
Form, invite by name (the 1418/1469 text prompt), accept, leave through the ring/tutor dialogue ("Party and progress");
up to 5; the leader starts; every member must meet the floor ([Dungeoneering#Making a party](https://runescape.wiki/w/Dungeoneering#Making_a_party)).
Members share the floor, key bag and **one boss chamber** (the second member joins the first's session); the boss's death
completes every member's floor; each member claims on the ladder; the floor ends when its last member leaves.

### 3. Floor XP (extended)
`Native950DungeoneeringRewards` already had the Winterface formula. Added the party **difficulty** term (solo +75/+150/+300%,
matched +20%, -25/-50/-100% per missing player, [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface)),
and generated floors now feed **bonus rooms opened / total** and **mobs killed / spawned**. The WINterface breakdown is
printed to chat at the ladder.

### 4. Daemonheim Rewards (new) `Native950DgRewardsShop`
Marmaros the rewards trader (9711) opens the shop: 111 rewards from
[Template:Dungeoneering rewards stock](https://runescape.wiki/w/Template:Dungeoneering_rewards_stock) that are real items in the
950 cache (names verified), 5 categories, level requirements, token cost, unique stock held once, ruinous weapons need a
warped stone (61427) and give the off-hand pair.

## Ids used (all verified against the 950 cache at load)
Doors 50342-50344/53948/55762, guardian 50346-50348/53949/55763, boss 50350-50352/53950/55764, key doors
50353/50417/50481/53884/55675 + k and locks 50208 + k, keys 18202 + 2k, skill doors (table in `Native950DgFloor`), exit 51156,
Smuggler 11226, Marmaros 9711, warped stone 61427, lever switches 49381-49383/54333/33675 (down 49384-49386/54334/33696),
flip tiles green 49638-49640/54065/39859 yellow 49641-49643/54066/39860, puzzle exit doors 49387-49389/54335/33712 and
49644-49646/54067/39863, bones 17670-17676, rusty coins 18201, daggers 16757/16765/16773/16781/16789.

## Save tags
None used (85-89 reserved, untouched). Parties, floors and key bags are session state in the game too; progress, tokens and
binds keep using the existing saves. Old saves load unchanged.

## Tests (all on the final branch state)
- `q_compile_full dungeoneering`: OK.
- JUnit gate (`gate.sh junit`): 2,965 run, 1 failure `Native950QuestSaveCapacityTest.questSubStateIsBoundedAndPreparedBeforeMutation`,
  which fails identically on master (`out/gate-master/junit.log`, 2,958 run, same failure; caused by the coordinator's
  128-field envelope). New `Native950DgLayoutTest`: 7/7 pass.
- New `Native950DgFloorAcceptance`: PASS (235 checks, default seed) in the accept gate, and PASS for seeds 1-12
  (213-242 checks each; the check count varies with the generated layout). Covers: 4,500 layouts, cache room/puzzle door
  verification for all 5 themes, monster pool coverage, party XP table, real entrance + dialogue start, reveal-then-enter,
  guardian door + production-combat kills + drops, native key Take into the key bag + unlock, boss door into the real
  chamber, leave/re-enter keeping boss HP, ladder reward (bonus rooms / mobs / WINterface line), high-complexity medium floor,
  skill door fail/success XP, levers and flip-tiles puzzles through native clicks, room tree chopping, death respawn in the
  start room, exit without reward, party invite/accept/shared floor/shared boss/per-member claims, Smuggler talk,
  rewards shop purchases/refusals.
- Related acceptances (accept gate, out/dungeoneering-full): Native950DungeoneeringAcceptance, DungeoneeringRouting,
  DaemonheimResources, DgLifecycle, DgCosts, DgOccult, DgWarped all PASS. DgBossAcceptance (check 129, Stomp crystal
  pickup), DgRewardsAcceptance (check 58, journal pickup) and InstanceAcceptance ("Private encounter click") FAIL
  identically on master classes (re-run with `Q_OUT` pointing at master only) - pre-existing, not caused by this branch.
- `q_check_eol dungeoneering`: 0 rewritten files.

## Differences from the wiki / not built (honest list)
- **Puzzles**: only Levers and Flip tiles of ~30 challenge rooms. No puzzle XP.
- **Ring of kinship passive effects**, gatestones / group gatestone portal, Dungeoneering spellbook (Dungeon Home Teleport),
  the Smuggler's shop and storage, Daemonheim achievements, hard mode, boss selection: not built.
- **Surface items are not hidden** inside dungeons (the pre-existing native design keeps the player's own gear); low
  complexity's allocated armour/weapons are therefore not issued.
- **Keys** need one free backpack slot to be taken (they pass through the backpack into the key bag).
- **Monster levels**: the wiki publishes no formula; `targetLevel` is a documented approximation. Wiki-row monsters without
  a catalogued sibling have no attack/death animation. Slayer-only Daemonheim creatures and puzzle monsters (ramokee,
  mercenary leader) are not spawned; Forgotten necromancer has no cache row.
- **Drop rates** are the original 910 rates (the wiki says "random"); herbs/seeds/charms/torn bags are not dropped.
- **Boss loot** in a party goes to the member who opened the chamber only.
- **Rooms render up front**: the whole floor is one scene; unopened rooms are not darkened client-side.
- Rewards shop: no warped gorajan 7% discount; unlock/cosmetic rows (skill-door boost, blueprints, overrides, pets without
  items) are not sold; "Dungeoneering experience" stays in the tutor dialogue (1:1).
- The four reserved chambers remain as a test fixture (`-Dnative950.dungeoneering.chambers=true`, set by the older
  acceptances); ordinary play always generates a floor.

## Needs a LIVE client check
- The multi-square dynamic scene of a Large floor (16x16 chunks, rotated room chunks) and map-area/lighting of copied rooms.
- Door and lock overlays spawned on rotated edges; the flip-tile colours; switch down-state objects.
- Walking/reach to wall-mounted switches, doors from far inside a room, the start-room exit ladder.
- The party invite text prompt (1418/1469) and dialogue flow.
- Wiki-row monster visuals (borrowed animations) and ranged/magic attack presentation.

# Stream `npcanim` - audit (round 4, 21 September 2026)

Baseline `5700e96`. The user reported, from live play: *"ranged npcs can attack from range now but i
do not see a physical projectile in the air. also they do not seem to have an animation, at least
the dark wizards that I tested."* The projectile half belongs to `projectiles2`. This audit covers
the animation half plus the placed creatures that have no combat row at all.

## A. Defects

### A1 - a creature's swing plays nothing unless the *inherited 910 row* names a sequence

`game/com/rs/game/player/client/Native950MeleeCombat.java:481` is the whole of the creature attack
animation today:

```java
if(fighter.profile.attackAnim>=0)npc.setNextAnimation(new Animation(fighter.profile.attackAnim));
```

`profile.attackAnim` comes from `Native950NpcCombatCatalog.resolve`, which copies
`combat.getAttackAnim()` out of `data/npcs/combatDefs.json` - the inherited 910-era table. There is
no other source wired in. Measured over the 4,349 placed creature ids (the union of every authored
`resources/native950/*-npcs-950.tsv` population table):

| | count |
|---|---|
| placed ids with an authored combat row | 842 |
| of those, `attackAnim >= 0` | 306 |
| of those, **`attackAnim == -1`** | **536** |
| all authored rows / with `attackAnim >= 0` | 2,701 / 1,151 |

So roughly two out of three placed creatures with a fight cannot animate at all, by construction.
The dark wizards the user tested are five of them: ids **172, 174, 3242, 3243, 3244** all carry
`attackAnim -1, defenceAnim -1, deathAnim -1, attackStyle MAGE` in `combatDefs.json`.

**The acceptance programs pass while this is broken** because `Native950MeleeAcceptance:182` accepts
*either* the player's animation *or* the creature's, and every other combat acceptance asserts
damage, tick cadence and frames, never that a creature emitted a sequence. A creature with `-1` is
simply silent and nothing objects.

The transport itself is fine and is not the bug: `Native950EntityMasks.npcMasks` reads
`npc.getNextAnimation()` and encodes 950 NPC mask bit 3 through
`Native950NpcMasks.Update.animation(...)`, which is a derived block, and `Native950NpcViewport`
sends it every tick. `;;npcanim <sequence> [name]` already drives that path by hand.

### A2 - 455 placed attackable creatures have no combat row, so they stand inert

`tools/npcanim/PlacedCreatureSweep.java` runs `Native950NpcCombatCatalog.inspectRunningCache` over
every placed id. 1,203 of them are attackable (their 950 definition carries an `Attack` menu
option); **455 are refused**:

| refusal | count |
|---|---|
| missing authored combat row | 317 |
| unverified legacy NPC identity | 68 |
| invalid authored combat stats | 32 |
| special attack style requires an encounter script | 29 |
| missing authored stat row | 7 |
| no Attack option (id reused by a non-combat definition) | 1 |

Full list: `reports/r4-npcanim-placed-refusals.tsv`. The three **Desert wolf** ids the live log named
- 839, 6050, 6051 - are all "missing authored combat row". The most common ordinary names behind the
317 are Goblin (18 ids), Undead troll (16), Barbarian (16), Skeleton (15), Vyrewatch (14),
Guard (12), Thug (10), Dwarf (10).

### A3 - Wolfgang (27515) is not a missing fight

The live log's `id=27515: unverified legacy NPC identity` is **correct and harmless**: the 950
definition for 27515 has combat level 0 and **no `Attack` option**. It is not a creature that should
ever enter combat; the message is noise from the combat entry point, not an inert monster. No
combat row is authored for it and none should be.

## B. Where this revision *does* publish a creature's attack animation

The standing rule is that a guessed sequence is worse than none, so this was attacked as a sourcing
problem, the way `MAP_PROJANIM` and the head-icon mask were
(`reports/r2-combat2-projanim-evidence.md`, `reports/r2-prayers2-head-icon-derivation.md`).

**The 950 cache publishes the type of every parameter id.** Cache index 2, group 11 is the
`ParamType` table; its opcode 101 carries a smart whose value is the `ScriptVarType` **id** -
0 `INT`, 6 `SEQ` (ANIMATION), 23 `GRAPHIC`, 26 `ENUM`, 31 `MODEL`, 33 `OBJ`, 36 `STRING`,
73 `STRUCT`. `tools/npcanim/ParamTypeSweep.java` asks that table about every parameter carried by
each of the **7,822** attackable NPC definitions and about every parameter of every struct those
definitions point at. Output: `reports/r4-npcanim-param-types.tsv`.

Cross-checks that the type reading is right, not a coincidence: params 1139/1140 come back `STRING`
and their values really are strings; 1949/1950 come back `MODEL` and their values (140272..140281)
are model ids in the same range as the NPC definitions' own `models`; 75 comes back `OBJ` with item
ids; 2817 comes back `ENUM`; 2816 comes back `STRUCT`.

### The route: NPC parameter 2816 -> weapon struct -> 2914 attack, 2917 block

* **NPC parameter 2816 is typed `STRUCT`** and is carried by 463 attackable definitions.
* The struct ids it names are exactly the **weapon-family structs this project already ships**:
  14921 dagger, 14923 sword, 14925 mace, 14929 battleaxe, 14930 two-handed sword, 14931 spear,
  14932 halberd, 14933 maul/scythe, 14935 whip, 14937 staff, 14939/14940 bow, 14941 crossbow. Those
  same ids are column `struct` of `resources/native950/melee-weapons-950.tsv` (Excalibur, Bronze
  longsword and Machete are all struct 14923), reached from an item's own parameter 686.
* **Struct parameter 2914 is typed `ANIMATION`, and this project already reads it as the attack
  sequence** - `Native950MeleeWeapons.java:69` (`attack = fields.get(2914)`), `:70`
  (`block = fields.get(2917)`), and the same pair for ranged, magic and necromancy weapons and for
  spell structs (`reports/melee-audit.md:116`, `reports/ranged-audit.md:36`,
  `reports/magic-audit.md:14`, `reports/necromancy-audit.md:15`).

So a creature that carries 2816 is telling the client which weapon family it fights with, and that
family's struct publishes the attack sequence - the very number a *player* holding that weapon
swings with today. Two independent sources, neither of them a guess:

1. the cache's own parameter type table says 2816 is a struct reference and 2914 is an animation;
2. the same struct id and the same 2914 field are already live in this server for player weapons,
   verified against named items (`dumps/items.txt`), and the RS3 wiki describes the creature as
   carrying that weapon class.

Measured: **46 placed attackable creatures** publish an attack sequence this way
(`reports/r4-npcanim-placed-animations.tsv`) - Guard, Port Sarim guard, Skeleton, White Knight,
Black Knight, Black Knight champion, New Varrock guard, Bandit Brawler, Black Heather, Donny the
Lad, Speedy Keith, Cadarn ranger, Cadarn magus, Iorwerth scout, Iorwerth guard, Seren mage,
Necromancer, Armoured phantom. 432 attackable definitions carry it in total.

## C. What is out of reach, and why

* **Dark wizards publish nothing.** Ids 172, 174, 3242, 3243, 3244 carry exactly ten parameters -
  3, 14, 26, 965, 2848, 2849, 2850, 2851, 2852, 2865 - and **none of them is typed `ANIMATION` or
  `STRUCT`**. Their `renderEmote` is BAS 2699, which publishes only movement
  (`loopAnimations [18019,196]`, `walkAnimation 18020`, `runAnimation 18021`); the 950 BAS type has
  no attack slot - across all 4,916 BAS definitions every populated int field is a stand/walk/run/
  turn slot. The RS3 wiki page `Dark wizard` publishes no animation id (it publishes ids 172, 174,
  3242-3245, 8871-8874 and combat statistics only), and no wiki `Module:` carries animation data.
  So there is **no source at all** for a dark wizard attack animation on this revision, and it stays
  at `-1`. A documented refusal, not a guess.
* **The frame index does not group a creature's sequences.** 38,084 sequences use 28,966 distinct
  frame archives - very nearly one archive per sequence - so "sequences sharing the dark wizard's
  rig" is not a set that can be formed this way (`tools/npcanim/SkeletonGroupProbe.java`).
* **Sequence ids cannot be validated by resolution.** Index 20 returns a non-null file for every id
  below 38,084, exactly as the graphic index does, so "the id resolves" carries no evidence - the
  same trap `reports/r2-combat2-projanim-evidence.md` section 5a recorded for projectiles.
* **The 536 placed `-1` rows with no 2816** keep `-1`. That includes most beasts: an animal has no
  weapon struct because it has no weapon.

## D. Work this round, in priority order

1. Ship the attack (and block) animation as an **optional per-row field on the combat profile**,
   like the projectile, backed by a pinned resource table, and play it on the creature's swing.
2. Author rows for the placed creatures the route covers, wiki-corroborated per creature.
3. Author wiki-cited combat rows for the **Desert wolf** (839, 6050, 6051) so it stops standing
   inert, through a table this stream owns rather than by rewriting `combatDefs.json`.
4. Record every refusal with its count.

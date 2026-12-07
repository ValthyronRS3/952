# Stream `npcanim2` - audit before implementing (round 5, 22 September 2026)

Branch `r5/npcanim2`, baseline `0e1d522`. The user, playing the deployed build after round 4:

> "falador guards attack animation is working, however other npcs like varrock guard and the
> elemental wizards do not have attack animations."

Round 4's mechanism is confirmed working in a real client for the sixteen rows it shipped. This is a
coverage round. Everything below was measured against the read-only 950 cache from this worktree;
the probes are under `tools/npcanim2/` and the raw measurements under `reports/r5-npcanim2-*.tsv`.

## 1. What a player actually sees today, counted

`tools/npcanim2/WeaponModelSweep.java` (part 2) walks every placement in all 87
`resources/native950/*-npcs-950.tsv` tables plus `data/npcs/spawns.json`, asks
`Native950NpcCombatCatalog.inspectRunningCache` for each id, and reads
`Native950NpcCombatProfile.attackAnimation()` - the number the engine would really play.

| | ids | placements |
|---|---:|---:|
| placed ids of every kind | 5,527 | - |
| placed **attackable** ids | 1,513 | - |
| ...that the catalogue gives a combat profile (they really fight) | 965 | - |
| ...**animating today** | **352** | 3,764 |
| ...**silent today** | **613** | **5,125** |

(The placement column is an upper bound for the same reason `projectiles2` recorded: in the 120
regions a city table takes over, a creature listed in both that table and `spawns.json` is counted
twice. It is used to rank, and the double count does not change the ranking.)

So 613 placed creatures that fight still swing silently, and the user met three families of them.

## 2. The lead round 4 left, decoded - and closed

Round 4's verification pass found that NPC parameters **2918** (478 attackable definitions, 65
placed), **2098** (211) and **2831** (20) are typed ANIMATION by the cache's own ParamType table,
and said the next agent should identify them first. `tools/npcanim2/NpcAnimParamDecode.java` does,
by cross-tabulating 2918 against the creatures whose attack sequence is already known from the
2816 -> struct -> 2914 chain:

```
carry both 2816 and 2918 : 389
npc2918 == struct 2914 (attack) : 0
npc2918 == struct 2917 (block)  : 0
npc2918 == struct 2918          : 357
npc2918 == struct 2919          : 0
npc2918 == something else       :  32
```

**Parameter 2918 is not an attack animation.** It never equals the attack sequence of the very
weapon family the same creature declares, on any of 389 definitions; on 357 of them it is exactly
the weapon struct's own 2918, and its whole value range over every attackable definition is a
handful of ids - a weapon-drawn stance set, roughly one per weapon class. (Verify-pass correction:
this line first said "the six ids 18025, 18026, 18031, 18032, 18033, 18034". Re-measured over all
478 attackable definitions carrying 2918 the set is seven ids and does NOT include 18034: 18025 x286,
18026 x93, 18032 x62, 18033 x26, 18031 x6, plus 21931 x2 and 26011 x3 outside the stance band.
18025-18034 is the range of 2918 on weapon STRUCTS, not on NPC definitions. The conclusion stands.)
Falador guard 9, whose attack is 37385 and whose live animation the user has confirmed, carries
`2918 = 18025` like 54 other sword creatures. The lead is closed: nothing can be shipped from it.

The Varrock guards are exactly the creatures this had to be checked on. **5919, 5920 and 9234 carry
no parameter 2816 at all** - their whole parameter map is `{14=4, 26=1, 29=292, 641=720, 2848=1,
2865=292, 2918=18025, 2955=2687}` - and the four elemental wizards 2709-2712 carry only stats
(`{3, 14, 26, 965, 2848, 2865}`). Neither creature publishes a weapon family. Round 4's route cannot
reach either of them, which is why they are still silent.

## 3. Where else this revision says what a creature fights with

A creature that wields a weapon is **drawn holding it**. Its definition's `models` array contains
the very worn model an item definition publishes in `maleEquip1/femaleEquip1/maleEquip2/
femaleEquip2`, so mapping that model back to the items that wear it and taking their own parameter
686 reaches the same weapon struct - and therefore the same 2914 attack sequence - without 2816.

```
npc 5919 "Guard"  models: 141305 141306 121569 121565 121552 74312 246 176
  model 121552 -> Varrock Guard shield#51379          (no 2914: not a weapon)
  model  74312 -> Bronze sword#1277, Bronze sword#45409   struct 14922  2914=37378  2917=18292
npc 2709 "Fire wizard"  models: 9456 181 246 142083 170 176 265 534 323
  model    534 -> Magic staff#1389, Lunar staff pt1-3      struct 14937  2914=18321  2917=18294
```

Bronze sword #1277 is already a verified row of this server's own `melee-weapons-950.tsv`
(`1277 Bronze sword main 14922 speed 4 ... attackAnim 37378 blockAnim 18292`), so the number the
guard would swing is the number a *player* holding the weapon the guard is drawn holding swings
today.

### The route is calibrated before it is used

`tools/npcanim2/WeaponModelSweep.java` (part 1) asks the obvious question: on the definitions that
carry **both** routes, do they agree? `reports/r5-npcanim2-model-calibration.tsv`:

| attackable definitions carrying both 2816 and a worn weapon model | 250 |
|---|---:|
| the drawn model reaches more than one weapon family (ambiguous, refused) | 39 |
| **AGREE** - the drawn weapon's 2914 is exactly the declared family's 2914 | **183** |
| **DISAGREE** | **28** |

183 of 211 unambiguous, 86.7%. The 28 disagreements are all of one shape: the creature is drawn
holding a *specific named* weapon whose own family differs from the family it declares - Elite
Sotapanna 25574 declares the two-handed-sword struct 14930 and is drawn with a Tetsu katana
(struct 14923); Human akh 32137 declares the sword struct 14922 and is drawn with a scimitar
(14924). Never a nonsense sequence, always a swing of a neighbouring melee family.

That number is the measured risk of the new route and it is stated on every row that uses it. Where
both routes exist and disagree, **the declared family wins and nothing is shipped from the model**.

## 4. A gate the round-4 table bypasses

`Native950NpcCombatAnimations.compatibleWithRender` refuses a **legacy** combat sequence (one with
per-frame durations) on a creature whose BAS stand animation is a **modern/animaya** one - the known
legacy-frame-on-animaya mismatch. `Native950NpcCombatCatalog.resolve` applies it to the inherited
authored animation. `Native950NpcCombatProfile.attackAnimation()` reads the round-4 published table
*after* that, so a published row is never checked against it.

Measured (`tools/npcanim2/RenderCompatProbe.java`): all sixteen round-4 rows pass, so nothing
shipped is wrong today. But two of this round's strongest candidates fail it -
**Seren mage 22472** and **Necromancer 22478**, both of which declare staff struct 14937 (legacy
18321) while standing on animaya stand 37633 - and several more fail on the *block* sequence only
(Seren archer 22470, Seren warrior 22471, Ancient warrior 22498, Black Knight 22488/22489). Any new
table has to apply the gate itself.

Sequence bands, for the record: the 37xxx weapon sequences (37385, 37378, 37462, ...) are modern -
zero frame entries, `modernInt25` set, duration 60 in `modernInt26b`. The 18xxx ones (18321, 18292,
18254) are legacy - real frame archives and per-frame durations. 37385 is the one the user has
confirmed rendering live on a Falador guard, so the modern band is known to work in the real client.

## 5. Defects and gaps this round should close, in priority order

1. **(a) The creatures the user named.** Varrock guards 5919 (24 placements), 5920 (6) and 9234 (2);
   elemental wizards 2709-2712 (2 each). All five ids fight and are silent; 9234 is refused a combat
   row for an unrelated reason (`unverified legacy NPC identity`) so a row for it is data only.
2. **(b) Outward by placement count.** 39 placed ids that fight, are silent, whose drawn models
   reach exactly one weapon family and whose attack sequence clears the render gate - 289 placements
   (`reports/r5-npcanim2-candidates.tsv`). The biggest are Elite Black Knight 8324 (40), Seren archer
   22470 (30), Seren warrior 22471 (24), Ancient warrior 22498 (20), Khazard trooper 2246 (16).
3. **(c) The round-4 table must not bypass the render gate.** Any row this round adds carries the
   check at startup, and the block sequence is dropped per creature when only it fails.
4. **(d) Out of reach, and why.**
   * **Beasts.** The largest silent family by far is animals - Rat 47 (240 placements), Jungle
     spider 62 (126+126), Duck 46 (107), Jackal 1994 (102), Scorpion 107 (76), Jungle horror 4352
     (75), Cow 81 (48)... An animal has no weapon, so no weapon struct, no drawn weapon model, and
     the wiki publishes no animation id for it. Round 4 already eliminated the two other candidate
     routes (frame-archive grouping: 38,084 sequences over 28,966 archives; sequence-id resolution
     proves nothing because index 20 answers for every id below 38,084). **Nothing is shipped for a
     beast and nothing can be, from any source this revision publishes.**
   * **Creatures refused a combat row.** 27 further candidates have a clean weapon chain but are
     refused a profile (`missing authored combat row`, `unverified legacy NPC identity`,
     `missing authored stat row`) - White Knights, New Varrock guards, Skeletons 5337-5340, Elf
     warriors 2359-2362, Black Knights 18014-18017. They cannot animate whatever this stream does.
   * **Seren mage 22472 / Necromancer 22478** - the render gate refuses their only candidate.
   * **Creatures whose drawn model reaches two families** (Cloaked zealot 26175: 14938 and 19415).

## 6. Persistence

Nothing persistent. This stream adds read-only cache-derived tables and a lookup; no feature tag.

# Necromancy (skill 28) - fourth-pass implementation

Branch `skill/necromancy`, baseline `c1c2df5`, audit `reports/necromancy-audit.md`. This branch
first merges `skill/melee` at `2edf425` (the rewritten shared combat loop) and then builds on it.
Every path below is project-relative to the worktree
`<project>\temp\skills4\wt\necromancy`.

## 1. Correction: how the 950 cache marks Necromancy equipment

The third-pass reading that item param **2824 is necromancy armour is wrong**. Melee's verifier is
right that 2824 is the **hybrid (all-class)** flag, and right that Deathwarden robes carry none of
2821/2822/2823/2824. It is not right that necromancy armour is therefore class-less: the cache has
two Necromancy class params of its own.

Evidence, from `tools/necromancy/NecromancyArmourProbe.java` and
`tools/necromancy/NecromancyClassProbe.java` (raw output in
`temp/skills4/out/necromancy-armour-probe.log` and `necromancy-class-probe.log`), a cross-tabulation
over all **19,886 wearable rows** of the 950 cache:

| Param | Meaning | Wearable rows | Examples |
|---|---|---|---|
| 2821 | melee armour | 1,684 | Khazard armour 75, Bronze platelegs 1075 |
| 2822 | ranged armour | 1,198 | Blue dragonhide body 2499 |
| 2823 | magic armour | 965 | Infinity top 6916 |
| 2824 | **hybrid (all-class) armour** | 1,018 | Anti-dragon shield 1540, Cape of legends 1052, team capes |
| **8897** | **necromancy armour** | **296** | Deathwarden 55341-55432, Deathdealer 55438-55474, Igneous Kal-Mor 55189, TokHaar-Kal-Mor 55194, Deathstorm drape 55209, Dragonfire shroud 55211, Spectral spirit shield 13744 |
| 2825 / 2826 / 2827 | melee / ranged / magic weapon | 2,869 / 976 / 932 | Excalibur 35, Phoenix crossbow 767, Staff of air 1381 |
| **8898** | **necromancy weapon** | **140** | Death guard 55502.., Skull lantern 55503.., Omni guard 55480, Soulbound lantern 55482 |
| 2828 | *absent from the cache* | 0 | - |

The six flags are **mutually exclusive**: the cross-tab produced exactly six single-flag buckets
and no combination bucket at all; 8897 co-occurs with 2821/2822/2823 on 0 rows and with 2824 on 0
rows. The partition is also complete for this skill: of the 79 wearable rows whose name begins
`Deathwarden`, `Deathdealer`, `Death guard` or `Skull lantern`, exactly 61 carry 8897 and exactly
18 carry 8898, 61 + 18 = 79, with no overlap.

Three further Necromancy-only params fall out of the same dump:

* **8899 = 1** marks the *conduit*, the off-hand skull lantern (55503, 55506, ... 55542, Soulbound
  lantern 55482) and nothing else. It is Conjuration's requirement.
* **8879 / 8881** are Necromancy weapon **accuracy** and **damage x10 life points**. They replace
  the 3267/641 pair every other class uses: 109 of the 140 rows with 8898 carry 8879 and only 4
  carry 3267, while 2,696 melee weapons carry 3267 and **none** carries 8879. Death guard tier 10
  reads `8879 = 202`, `8881 = 1490`; tier 90 reads `2458` and `13410` - the wiki's 202/149.0 and
  2458/1341.0 exactly (the cache stores the same 8881 on the off-hand lantern; the client halves it
  for display, which is why the wiki lists 74.5 for the tier 10 lantern).
* **8901 = 60** is the armour's **Necromancy affinity**, the fourth member of the 2866 melee /
  2867 ranged / 2868 magic trio. All 174 rows that carry 8901 also carry the trio, every value is
  60, and 4,226 pre-Necromancy rows carry the trio without it. Necromancy armour reads
  60/60/60/60 - it sits outside the combat triangle, as the wiki says.

Two consequences were applied to the shared code, both minimal and local:

* `Native950MeleeFormulas`' class javadoc no longer claims necromancy armour is class-less.
* `Native950MeleeGear.lifePoints` now counts 8897 as an armour class, so **Deathwarden tank robes
  grant their retail life-point bonus** (the slot formula reproduces the wiki per-piece figures
  exactly: tier 10 torso 15x10 = +150, tier 90 torso 15x90 = +1,350). Deathdealer power robes are
  excluded by a second guard, because they state their damage in 8881 rather than 641 and would
  otherwise have been mistaken for tank armour.

## 2. Merge of `skill/melee`

```
git -C <worktree> merge --no-ff -m "merge skill/melee into skill/necromancy (shared combat loop)" skill/melee
```

Merged cleanly with the `ort` strategy, **no conflicts** (commit `4bb061e`, 31 files, +16,629/-66).
`s4_compile necromancy` exits 0 on the merge commit. Everything below is written against the merged
classes: `Native950MeleeFormulas` (retail hit chance H = Aff x a / d, the on-kill experience model),
`Native950MeleeWeapons` / `Native950MeleeGear` / `Native950MeleeLoadout`, the version-5 save byte and
the 2,608-row cache-driven weapon tables.

## 3. Inaccuracies fixed

### A-1 Necromancy was not a combat skill
`game/com/rs/game/player/Skills.java` - one `case NECROMANCY:` added to `isCombatSkill`. Necromancy
now takes the combat account rate and the combat level curve like Ranged and Magic, and the
bonus-experience guards treat it as combat. Base experience is unchanged (wiki: *Necromancy*,
"combat experience is awarded during combat the same way as other combat styles").

### A-2 Auto-attack experience paid the wrong rate, per hit
The baseline paid `damage/2.5` Necromancy and `damage/7.5` Constitution on every landed hit - 0.4
and 0.133 per engine HP. Retail pays **on the kill**: 50 combat experience per 1,000 life points by
damage share, with Constitution on `floor(experience x 3.3)/10` (*Experience#Combat experience*;
*Constitution#Training*). Every monster row of *Necromancy training* agrees: 1,800 life points pay
90 Necromancy and 29.7 Constitution; 6,500 pay 325 and 107.2; 12,000 pay 600 and 198.

Necromancy now uses the same on-kill model the melee branch built, on its own ledger:

* `Native950CombatExperience.awardNecromancyKill(player, npc, maxEngineHp, damage)` - new method,
  reusing `Native950MeleeFormulas.killExperience` and `constitutionExperience`.
* `Native950CombatExperience.award` - the NECROMANCY branch now returns without paying, exactly as
  the MELEE branch does.
* `Native950MeleeCombat` - eight added lines: a `necromancyDamage` ledger on `Fighter`, a
  `creditNecromancy` method, one extra branch in the swing, one extra loop in `npcDied`, and a
  `necromancyKill` default method on `Rewards`. No existing line was reordered or reformatted.

The **whole pool goes to Necromancy**: the Necromancy/Defence experience selection needs the combat
settings interface, which is not bound (audit C-6/B-15), so this server trains Necromancy only.

`Native950CombatStylesAcceptance` carried an assertion written for the per-hit model ("Necromancy
damage trained melee"). It was repaired to the on-kill model rather than deleted: a landed hit must
now pay nothing, and the kill must pay Necromancy and Constitution but not Attack.

### A-4 (partly) Necromancy armour life points
See section 1. The armour **rating** used by the auto-attack roll still comes from the classic
Defence-requirement fallback in `Native950CombatStyles.loadout`, shared with Ranged and Magic; the
audit rated that "low / shared armour model; recorded only" and it is left to a future combat pass.
The accuracy (8879) and damage (8881) figures are now pinned and documented so that pass can use
them without re-probing.

### A-3, A-5, A-6 unchanged
A-3 (the "must have crafted this tier once" wield rule) and A-6 (the level-up jingle) are not
modelled; a `craftedTiers` bitmask is reserved in the saved block for A-3. A-5 is satisfied for
conjuring - the conduit check reads param 8899 - but the off-hand is still ignored by the damage
roll.

## 4. What was implemented

Every identity below is SHA-256 pinned in `resources/native950/necromancy-fourthpass-950.properties`
(**405 pins**, index shifts item 19/8, npc 18/7, object 16/8, sequence 20/7, struct 22/5) and
re-verified by `Native950Necromancy.verifyCacheBindings()`, which is called from
`com/rs/tools/modern/Native950CachePreflight`. Regenerate with
`tools/necromancy/NecromancyPinProbe.java`.

### 4.1 Soul-forge upgrades - 71 records (audit B-1, B-2)
`Native950NecromancyAssets.forgeUpgrades()` decodes every cache record with production category
`2640 in {11, 14}`, family `2641 = 62` and unlock `2646 in 300..313`, filtering out the certificate
duplicates (`certTemplateId = 799`, the odd ids 55347, 55505, 55603, ...). 2646 is an unlock
identifier, not a level: 300-304 are the Death Skull and Deathwarden tiers 20-60, 305-307 the Death
Skull tiers 70-90, 308/310/312 Deathwarden 70/80/90 and 309/311/313 Deathdealer 70/80/90.

71 = 16 weapons (8 tiers x guard + lantern) + 40 Deathwarden (8 tiers x 5 pieces) + 15 Deathdealer
(3 tiers x 5 pieces). Level (`2645`), experience (`2697/10`), inputs (`2655..`/`2665..`) and the
previous-tier alternatives (`2675..` structs 48426-48437) all come from the cache; the alternative
structs resolve to their canonical `2655` member, which is the plain previous tier, so the augmented
(Invention) copies are never admitted. Skill is Smithing for category 14 and Crafting for 11.

Spot checks against the wiki, all matched by probe: death guard tier 20 = Smithing 15 / 40 xp /
1 lesser ensouled bar; tier 90 = Smithing 85 / 350 xp / 5 greater ensouled bars + 50 of each of the
four necrotic runes + the tier 80 guard; Deathwarden hood tier 20 = Crafting 15 / 25 xp / 1 lesser
ensouled cloth; Deathdealer hood tier 70 = Crafting 65 / 200 xp / hermodic plate 55191 + ensouled
cloth + thread + bone runes.

Route: object **127311 "Soul forge"** (1144,1812,1) option 1 -> the production Make-X menu
(`Native950ProductionMenu.openChoices("Upgrade equipment", ...)`). Experience goes to Smithing or
Crafting through `Skills.addXp` on completion only; the exchange is atomic
(`Native950Skilling.exchange`).

### 4.2 Unensouled bar smelting - 3 records (audit B-3)
Category 14 with family `2641 = 29`. For this family `2646` **is** a Necromancy level, which is why
the shared smelting reader (which demands `2641 == 0`) refuses them. Decoded rows:

| Bar | Smithing | XP | Necromancy | Materials |
|---|---|---|---|---|
| Lesser unensouled bar 55602 | 1 | 1 | 20 | bronze 2349 + iron 2351 + steel 2353 |
| Unensouled bar 55604 | 1 | 2 | 60 | adamant 2361 + rune 2363 + orikalkum 44838 |
| Greater unensouled bar 55606 | 1 | 3 | 80 | necronium 44840 + bane 44842 |

Materials come from structs 43261/43262/43263/43265/43266/43267/43268/43269, read the same way
`Native950Smelting` reads them (ingredient `2656`, amount `2666`, cross-checked against `7763`).
Route: the existing furnace forge screen - `Native950Interactions` adds one line,
`choices.addAll(Native950Necromancy.barChoices(player, object))`, so the bars appear at **any**
furnace, including the Um furnace 127312 at (1149,1809,1). The Necromancy level is checked before
anything is consumed.

### 4.3 Ghostly ink and ritual candles - 5 records (audit B-4)
Category 29 records that carry a `5446` tick count. Levels, experience and inputs are the cache's:
regular ink 55595 (level 20, 21 xp, 20 lesser necroplasm + ashes 592 + vial of water 227 **or**
magic vial of water 30363 via struct 25676), greater 55596 (60, 44), powerful 55597 (90, 60),
regular ritual candle 55635 (20, 10.5), greater 55636 (60, 22). The vial alternative is registered
through `Native950Production.Recipe.withAlternatives`.

Route: the **"Craft"** inventory option the cache already puts on lesser/greater/powerful
necroplasm (55599/55600/55601, options `[Craft, null, null, null, drop]`) opens the Make-X menu.
Experience is Necromancy's.

### 4.4 The Um ritual site (audit B-6, part of B-7, B-10)
`game/com/rs/game/player/client/Native950Rituals.java`, driven by two data files:

* `resources/native950/necromancy-glyphs-950.tsv` - 24 glyphs + 5 light sources. The name, creature
  pair and durability are wiki/cache data; **the level, experience and ink cost are read back out of
  the cache record** (`2645`, `2697`, `2655../2665..`) and the file's copies are cross-checked
  against them at load, so the two can never drift apart. The creature pairs are the cache's own
  `<name>` / `<name> (depleted)` rows 30434-30491.
* `resources/native950/necromancy-rituals-950.tsv` - **50** (ritual, focus) rows covering all 13
  rituals: lesser/greater/powerful necroplasm, lesser/greater/powerful communion (6 + 8 + 5
  focuses), lesser/regular/greater ensoul material (bar, cloth pieces, thread), lesser/greater/
  powerful essence and manifest ectoplasm. Pedestal object ids are the transforms of multi-object
  127375 at (1038,1776,1), and the number of transforms per ritual is exactly the number of
  focuses the wiki lists: 6 lesser communion (127326-127331), 8 greater (127332-**127339**),
  5 powerful (127340-127344), 7 lesser ensoul (127345-127351), **10** ensoul material
  (127352-**127361**), 7 greater ensoul (127362-127368), plus the seven single-focus rituals -
  50 rows in all. (The implementation stage wrote 47: it dropped the second greater-communion
  ourg bones and used plain wool for ensoul material. Corrected at the verify stage; see 10.)

Mechanics, all from *Rituals*:

* Site tier from the player's level: 1 below 60 (5 glyph + 4 light spots), 2 at 60 (7 + 6), 3 at 90
  (11 + 10). A ritual is refused unless the site tier, the level, the exact glyph counts and the
  light count are all satisfied.
* Starting the ritual degrades by one **exactly the components the ritual uses**, never the spares.
* Experience: 10 % divided evenly over the progress ticks, each instalment floored to 0.1, the
  remaining 90 % on completion. One progress tick = 2 game ticks. Lesser communion (200 xp, 33
  progress ticks) therefore pays 0.6 x 32 = 19.2 while channelling and 180.8 at the end.
* Multiply glyphs raise the output and ectoplasm by 20/40/60 % each; Speed glyphs shorten the ritual
  by 5/10/15 % each, capped at 50 %. Both totals are read **before** the start-of-ritual
  degradation, so a glyph spent down to zero durability still alters the ritual it was spent on,
  and the shortened length is `floor(progressTicks x (1 - reduction))` - the wiki's own table
  turns 33/39/58/70/83 progress ticks into 29/35/52/63/74 under a 10 % boost.
* Quitting, clearing the site or walking more than 12 tiles from the platform keeps the degradation
  and loses the focus.
* Souls go to the Well of Souls counter (18-bit cap, 262,143).

Surface: the pedestal's own four cache options - `127319 [Place focus, -, Repair all, Check
durability all, Clear site]`, and `[Replace focus, Remove focus, Repair all, ...]` once a focus is
on it - plus the platform (`127315 "Start ritual"`, `127316 "Continue ritual / Quit ritual"`), the
Well of Souls `127273 [Manage, Inspect]` and the ritual chest `127317 [Open]`. Option 1 on the
pedestal opens a three-entry menu: draw a glyph, place a light source, place a focus.

### 4.5 Conjures (audit B-9)
`Native950Conjures`: Skeleton Warrior (30265, level 2, 5-tick interval, 22-28 %), Putrid Zombie
(30266, level 40, 6 ticks, 18-22 %) and Vengeful Ghost (30267, level 40, 7 ticks, 18-22 %, heals the
owner for 140 % of its damage). One ectoplasm per cast, a worn conduit (param 8899) required,
70 game ticks (42 s) of life, capacity 1 / 2 at 52 / 3 at 84 / 4 at 106, never two of the same kind.
The spirit is an owner-bound diagnostic NPC on the familiar framework's spawn/follow/remove paths;
it attacks the owner's current target through a new `Native950MeleeCombat.conjureStrike`, which
credits the owner's Necromancy ledger like any other Necromancy damage, so a kill still pays the
wiki's 50 experience per 1,000 life points however much of it the spirit did. *Necromancy
training* (#Miscellaneous) names exactly what does **not** contribute - weapon poison, the dwarf
multicannon, the Oldak coil and the kinetic cyclone - and conjures are not among them. (The
implementation stage paid nothing for conjure damage and cited *Necromancy training* for it; that
page says no such thing. Corrected at the verify stage; see 10.) Unequipping the conduit, logging
out or the timer expiring dismisses every spirit; nothing is saved, matching retail.

### 4.6 City of Um population and the trolls (audit B-11, B-12, B-13)
`resources/native950/necromancy-spawns-950.tsv` - 19 rows: Kili 30308, Lupe 30306, Sostratus 30314,
two zombie bankers 30303/30304, and seven Ghostly troll bruisers 30426 plus seven throwers 30425.
Every tile is a footprint the 950 collision map reports clear for that creature's size, chosen with
`tools/necromancy/NecromancyFootprintProbe.java`.

All these ids are `UNVERIFIABLE` in the shared id-validity table (they are 950-only content), so
each is created through `NPC.createNative950Diagnostic` - the route the familiar framework already
uses - and SHA-pinned. The shared combat catalogue refuses them twice over (unverified identity, no
authored `combatDefs.json`/`npcstats.json` row), so the trolls get a **Necromancy-owned profile**
from `resources/native950/necromancy-npc-combat-950.tsv`, registered with the live loop through a
one-line accessor added to `Native950World` (`nativeCombat()`).

Every number in that file is the wiki's and every one the cache also stores is verified against it
at load, so a changed definition silently loses its profile instead of fighting with wrong numbers:

| | wiki | cache param | value |
|---|---|---|---|
| life points | 1,800 | - (the cache stores none) | engine HP 180 |
| attack rate | 4 | 14 | 4 |
| armour | 150 | 2865 | 150 |
| max hit | 100.0 | 641 (bruiser) / 643 (thrower) | 1000 = 100.0 LP |
| accuracy | 50 | 29 (melee) / 4 (ranged) | 50 |
| combat class | melee / ranged | 26 | 1 / 2 |
| weakness | water / stabbing | 2848 | 2 / 5 |
| affinities | 90/70/60/50 | 2849-2852 | 90/70/60/50 |

A troll kill therefore pays exactly the wiki's 90 Necromancy and 29.7 Constitution.

Soul Supplies (Lupe, option `Trade`) sells basic ritual candle 3, basic ghostly ink 3, weak
necroplasm 3, ectoplasm 10, spirit rune 10, bone 20, flesh 40 and miasma 80 coins (*Soul Supplies*).
Sostratus hands over the tier 10 Death Skull set and Deathwarden robes once per character, standing
in for the quest *Necromancy!* (audit C-4). Kili explains the forge.

Dev commands (`Native950DevelopmentCommands`): `;;nxt necromancy` (ritual site 1038,1773,1),
`;;nxt um` (smithy 1146,1808,1), `;;nxt conjure` and `;;nxt dismiss`.

## 5. Persistence

A version-5 block is appended **after** melee's combat-settings byte at the end of
`Native950SkillProgress.encode()` / `decode()`, read only when `version >= 5` **and** bytes remain,
so a version-5 save written before this block still loads (with an empty ritual site). Versions 1-4
are unaffected. Layout, 59 bytes:

| Field | Bytes | Range |
|---|---|---|
| `souls` | int 4 | 0..262143 |
| `craftedTierBits` | int 4 | 0..0x3ffff (reserved for audit A-3/B-5) |
| `starterKitClaimed` | byte 1 | 0/1 |
| `focusItem` | int 4 | 0..65534, zero together with the amount |
| `focusAmount` | int 4 | 0..100000 |
| 11 glyph slot indices | 11 signed bytes | -1 empty, else 0..63 |
| 11 glyph durabilities | 11 signed bytes | 0..63 |
| 10 light slot indices | 10 signed bytes | -1 empty, else 0..63 |
| 10 light durabilities | 10 signed bytes | 0..63 |

`Native950Rituals.validateSnapshot` rejects every out-of-range value and `decode` turns that into an
`IOException`. `capture`/`restore` call `Native950Rituals.snapshot`/`restore` next to the existing
familiar and combat-settings calls. No real player file was written or migrated.

**Merge notes for this block.** (a) The block is read when `version >= 5` **and** bytes remain, not
on `version >= 5` alone. That is safe on its own: `Native950SaveStore.decode` hands
`Native950SkillProgress.decode` a `ByteArrayInputStream` over exactly the section's own bytes and
then rejects any unread trailing byte, so `in.available()` is exact and can never reach into a
neighbouring section. It is nonetheless more lenient than the sibling branches' fixed guards, and
it is only correct while this block is the **last** one in the merged layout - which is where
`temp/skills4/SCHEMA-V5.md` says an unmerged branch must append ("after V4 Woodcutting"). If the
consolidation puts another block after it, give this one a fixed guard. (b) `SCHEMA-V5.md` also
sets a **field-granular defaulting** failure policy for the merged tree ("no exception ever escapes
the version-5 region"), because `Native950SaveStore` has no per-section fallback and a thrown
`IOException` fails the whole character. This branch still throws, like the melee base it was
written on; the consolidation must convert it to defaulting
(`necromancy = Native950Rituals.emptySnapshot()` on an invalid field) rather than keep the throw.

## 6. Files changed

New, Necromancy-owned:
* `game/com/rs/game/player/client/Native950NecromancyAssets.java`
* `game/com/rs/game/player/client/Native950Necromancy.java`
* `game/com/rs/game/player/client/Native950Rituals.java`
* `game/com/rs/game/player/client/Native950Conjures.java`
* `game/com/rs/game/player/client/Native950NecromancyAcceptance.java`
* `tests/modern947/Native950NecromancyTest.java`
* `resources/native950/necromancy-fourthpass-950.properties`, `necromancy-glyphs-950.tsv`,
  `necromancy-rituals-950.tsv`, `necromancy-spawns-950.tsv`, `necromancy-npc-combat-950.tsv`
* `tools/necromancy/NecromancyArmourProbe.java`, `NecromancyClassProbe.java`,
  `NecromancyRecordProbe.java`, `NecromancyStructProbe.java`, `NecromancyPinProbe.java`,
  `NecromancyTableProbe.java`, `NecromancyCaveScan.java`, `NecromancyTileProbe.java`,
  `NecromancyFootprintProbe.java`

Shared files, minimal and local edits only:
* `game/com/rs/game/player/Skills.java` - one `case NECROMANCY:` in `isCombatSkill`.
* `game/com/rs/game/player/client/Native950CombatExperience.java` - new `awardNecromancyKill`; the
  NECROMANCY branch of `award` now returns without paying.
* `game/com/rs/game/player/client/Native950MeleeCombat.java` - a Necromancy ledger on `Fighter`,
  `creditNecromancy`, one swing branch, one `npcDied` loop, `Rewards.necromancyKill`,
  `engagedTarget` and `conjureStrike` (which credits the same ledger).
* `game/com/rs/game/player/client/Native950MeleeGear.java` - param 8897 counted as an armour class
  for the life-point bonus, with an 8881 guard for power armour.
* `game/com/rs/game/player/client/Native950MeleeFormulas.java` - class javadoc corrected.
* `game/com/rs/game/player/client/Native950Interactions.java` - six added lines: the object
  predicate, the object dispatch, the furnace menu, the necroplasm Craft route, the NPC dispatch,
  and `Native950Necromancy.onLogout(player)` beside the familiar call in `close()`.
* `game/com/rs/game/player/client/Native950World.java` - `nativeCombat()` accessor and one tick
  phase.
* `game/com/rs/game/player/client/Native950SkillProgress.java` - the version-5 Necromancy block.
* `game/com/rs/game/player/client/Native950DevelopmentCommands.java` - four `;;nxt` cases.
* `com/rs/tools/modern/Native950CachePreflight.java` - two `verifyCacheBindings()` calls.
* `game/com/rs/game/player/client/Native950CombatStylesAcceptance.java` - the stale per-hit
  Necromancy experience assertion repaired to the on-kill model.
* `tests/modern947/Native950SkillProgressTest.java` - two assertions that indexed the saved buffer
  from its **end** now locate the field they mean by encoding. They were already failing on
  `skill/melee` at `2edf425` (melee's own appended byte moved the same offsets); the repair fixes
  that regression too.

## 7. Commands run and results

```
git -C <wt> merge --no-ff -m "merge skill/melee into skill/necromancy (shared combat loop)" skill/melee   # clean, no conflicts
source <project>/temp/skills4/tools.sh
s4_compile necromancy                                                            # exit 0 (every stage)
s4_probe necromancy tools/necromancy/NecromancyArmourProbe.java  NecromancyArmourProbe    # class-flag evidence
s4_probe necromancy tools/necromancy/NecromancyClassProbe.java   NecromancyClassProbe     # 19,886-row cross-tab
s4_probe necromancy tools/necromancy/NecromancyRecordProbe.java  NecromancyRecordProbe    # every cat 29/14/11 record
s4_probe necromancy tools/necromancy/NecromancyStructProbe.java  NecromancyStructProbe    # alternative structs, certificates
s4_probe necromancy tools/necromancy/NecromancyPinProbe.java     NecromancyPinProbe       # 405 pins, 0 missing
s4_probe necromancy tools/necromancy/NecromancyCaveScan.java     NecromancyCaveScan       # whole-map scan for 126997-126999
s4_probe necromancy tools/necromancy/NecromancyFootprintProbe.java com.rs.game.player.client.NecromancyFootprintProbe
s4_probe necromancy tools/necromancy/NecromancyTableProbe.java   NecromancyTableProbe     # VERIFY OK
s4_run  necromancy com.rs.game.player.client.Native950NecromancyAcceptance       # PASS, 164 cache checks
s4_test necromancy Native950NecromancyTest Native950CombatExperienceTest Native950MeleeFormulasTest Native950CombatStylesTest   # OK (52 tests after the verify stage)
# modern947-package tests (s4_test assumes the client package, so these are run directly):
#   Native950SkillModelTest, Native950SaveStoreTest, Native950BindingsTest,
#   Native950SkillProgressTest, Native950DevelopmentCommandsTest                 # OK (73 tests)
```

Regression acceptance run on this branch - **41 of the 47 baseline programs pass**, the same set as
the baseline. `Native950MeleeAcceptance`, `Native950MeleeFourthPassAcceptance`,
`Native950CombatStylesAcceptance`, `Native950FamiliarAcceptance`, `Native950WorldAcceptance`,
`Native950SmeltingAcceptance`, `Native950ForgeUiAcceptance`, `Native950EquipmentAcceptance`,
`Native950FarmingConstructionAcceptance`, `Native950InventionArchaeologyAcceptance`,
`Native950InventionRoutingAcceptance`, `Native950DungeoneeringAcceptance`,
`Native950SlayerAcceptance`, `Native950RewardsAcceptance`, `Native950CosmeticEquipmentAcceptance`,
`Native950NpcSkillsAcceptance`, `Native950CraftingSummoningAcceptance`,
`Native950ProductionThirdPassAcceptance`, `Native950DiagnosticSpawnsAcceptance`,
`Native950ToolbeltAcceptance`, `Native950BankAcceptance`, `Native950AgilityAcceptance`,
`Native950BankCatalogAcceptance`, `Native950BeastsAcceptance`,
`Native950DungeoneeringRoutingAcceptance`, `Native950EquipmentAppearanceAcceptance`,
`Native950ExitUiAcceptance`, `Native950FarmingRoutingAcceptance`, `Native950ImplingsAcceptance`,
`Native950InventionPlacementAcceptance`, `Native950LodestonesAcceptance`,
`Native950MapAreasAcceptance`, `Native950MinigamesAcceptance`, `Native950NavigationAcceptance`,
`Native950PrayerAcceptance`, `Native950ProductionUiAcceptance`, `Native950QuestsAcceptance`,
`Native950RunecraftingDivinationAcceptance`, `Native950SkillGuideAcceptance`,
`Native950ThievingHunterAcceptance` and `Native950UiAcceptance` all exit 0. The seven programs the
brief lists as stale at the baseline (`Native950CraftingRoutingAcceptance`,
`Native950FishingCookingAcceptance`, `Native950MiningAcceptance`, `Native950ProductionAcceptance`,
`Native950ProductionSecondPassAcceptance`, `Native950SkillingAcceptance`,
`Native950SmithingAcceptance`) are none of Necromancy's and were not touched.

`Native950InventionRoutingAcceptance` failed once and then passed three consecutive re-runs; its
Archaeology material assertion depends on randomised excavation yields. It is flaky, not a
regression: nothing in this branch touches Archaeology.

`modern947.Native950ClassScanTest` fails on this branch **and identically on `skill/melee` at
`2edf425`** ("duplicate class from the directory and jar passes:
com.rs.game.npc.combat.impl.AbbysalTitanCombat"). It is an artifact of the `s4_test` classpath
holding both the compiled output directory and the runtime jars, not a code change.

Verify-stage re-run of everything, after the fixes in section 10:

```
s4_compile necromancy                                                             # exit 0
s4_run  necromancy com.rs.game.player.client.Native950NecromancyAcceptance        # PASS, 164 checks
all 49 Native950*Acceptance programs in this worktree                             # 42 PASS, 7 FAIL
s4_test necromancy Native950NecromancyTest Native950CombatExperienceTest \
        Native950MeleeFormulasTest Native950CombatStylesTest                      # OK (52 tests)
modern947 Native950SkillProgressTest Native950SaveStoreTest Native950SkillModelTest \
        Native950BindingsTest Native950DevelopmentCommandsTest                    # OK (73 tests)
```

The seven failing programs are exactly the seven the brief lists as stale at the baseline
(`Native950CraftingRoutingAcceptance`, `Native950FishingCookingAcceptance`,
`Native950MiningAcceptance`, `Native950ProductionAcceptance`,
`Native950ProductionSecondPassAcceptance`, `Native950SkillingAcceptance`,
`Native950SmithingAcceptance`); none is Necromancy's and none was touched.

**Inherited from `skill/melee`, still red.** `Native950NpcCombatProfileTest` fails four assertions
here - chicken 30 vs 25 and goblin 50 vs 55 engine HP, twice over - and the verify stage checked out
`skill/melee` at `2edf425` into a scratch tree, compiled it and got **the same four failures**, so
they are melee's own commit `abc364c` (wiki life points for the training creatures) leaving its own
test expectations behind. They are not touched here: the data is melee's and correcting another
branch's test on this branch is the merge hazard the brief warns about. The same scratch checkout
proved `Native950SkillProgressTest` was already failing at `2edf425`
("rejectsUnknownBoonBitsAndResearchWithoutDroppingOldFields") and that this branch's offset repair
makes it green (11 tests, no failures).

## 8. Remaining gaps and local approximations, stated plainly

**Approximations made here**

1. **The ritual interface is replaced by dialogues.** Retail drives rituals from a dedicated
   interface and spawns per-player glyph and light-source *spot creatures* (30430-30433) whose tile
   layout is not in the cache. Neither is bound (audit C-2). Glyph and light slots are saved
   server-side state reached through the pedestal's own cache options; the scene shows the
   pedestal's base form because the varbit transforms (53898 pedestal, 53856 platform) are not
   written.
2. **Repairing a component pays the drawing experience.** The wiki states the material cost ("the
   same amount of materials used to draw them", *Glyphs*) but not the experience. Repair performs
   the same cache production record with the same level requirement and the same inks, so it pays
   the same experience. If retail pays nothing, this is an over-award.
3. **Conjure damage** is a uniform roll over the wiki's percentage band (22-28 %, 18-22 %) applied
   to the owner's **auto-attack maximum**, because retail applies it to *ability* damage and this
   server has no abilities. The band is the wiki's; the base it multiplies is not.
4. **The spirit NPCs 30265-30267 have no name in the cache** (`name = "null"`). They are displayed
   as the cache leaves them; the class names them internally from the wiki.
5. **The trolls stand outside the cave, and the cave interior does exist.** The whole-map scan is
   right about the placements - 126997 `Large cave opening` (option `Enter`) at (1135,1707,1) in
   region 4378, 126998 at (1155,2024,0) and 126999 at (1207,2014,0) in region 4639 - but the
   conclusion drawn from them at the implementation stage ("the troll cave interior is not in this
   cache's static map") is **wrong**, and the verify stage refuted it. Region 4639 *is* the
   interior: the wiki's *City of Um troll cave* page carries `{{Map|mapID=-1|x=1185|y=2021}}`,
   which is that region, and its *Large cave opening* infobox places 126998 at (1160,2026) with the
   examine "An opening out to the City of Um" and 126999 at (1204,2016) with "Strictly trolls only"
   (the Trollgrav door). The region holds 961 static objects - brackens, bushes, reeds, lily pads -
   and plane 0 there has real collision data (22 of 126 sampled tiles clear for a size-2 creature),
   exactly as a built dungeon does. Dungeon interiors always sit far from their surface entrance in
   the RS map grid, so "far from Um" proves nothing.
   The trolls nevertheless still stand outside, because the **`Enter` transition on 126997 is not
   wired** - nothing on this server moves a player between the surface and region 4639 - so trolls
   placed inside would be unreachable. That is the honest reason, and wiring the two openings
   (126997 in, 126998 out) plus moving the fourteen spawns inside is the remaining work.
6. **Ritual output goes to the backpack and overflows to the ground.** The ritual chest 127317 and
   focus storage 127318 are container interfaces this server does not bind; the overflow order is
   retail's own, only without the chest step. The chest's "Open" option explains this.
7. **Sostratus' starter kit and Kili's tier tasks replace the quests.** No quest engine is ported
   (audit C-4), so the tier 10 set is handed over once per character and the upgrade tiers are gated
   on the cache's Smithing/Crafting levels only, not on *Kili Row* or the soul-urn tasks.
8. **Spawn tiles for Kili, Lupe, Sostratus and the bankers** are local placements beside their
   landmarks; retail tile data is not in the cache.
9. **Soul-forge and ritual animations are not emitted** (`animation = -1`). No cache evidence
   identifies them; smelting reuses the pinned furnace sequence 32626.

**Not implemented (audit items deferred)**

* **B-5 / A-3** the per-tier "must have crafted this tier once" wield unlock. The saved
  `craftedTierBits` field is reserved for it; nothing writes or reads it yet.
* **B-7** the ritual chest as a real 24-slot saved container, and the focus storage.
* **B-8** ritual disturbances (wandering soul, sparkling glyph, shambling horror, corrupt glyphs,
  soul storm, defile). All six creature ids 30492-30500 are pinned and the attraction totals from
  the Multiply/Speed/Protection/Attraction glyphs are already summed by `Native950Rituals`, so the
  remaining work is the event roll and the small-prismatic-lamp experience table. At level 90+ this
  is a meaningful share of retail ritual experience.
* **B-10** talent tiers and the Well of Souls spend. The soul counter exists and is saved; the tier
  unlocks, talent points and Spirit Pact durations are not modelled.
* **B-14** the Deathwarden nexus 56141/56142 (pinned, not craftable here).
* **B-15 / C-6** the Necromancy/Defence experience split - the combat settings interface is unbound.
* **C-1** every ability, incantation, prayer/curse, necrosis and soul stack, adrenaline and the
  tier 70+ special attacks. The action bar is not bound.
* **C-5** the 2023 monster rebalance for creatures other than the Um trolls; those life points
  belong to the shared combat catalogue and melee's `melee-training-npcs-950.tsv`.
* **C-7** necrotic rune crafting at altars 127380-127383 - Runecrafting's content.
* **C-8** item experience, augmentation and the Death Mark / dodge set effects.
* **A-4 (rating)** Necromancy auto-attack accuracy and damage still use the classic
  `4 + tier` fallback shared with Ranged and Magic, rather than the cache's 8879/8881. Both params
  are pinned and documented for the combat pass that takes this on.

## 9. Wiki pages relied on

Necromancy; Necromancy training; Necromancy/Level up table; Death guard; Skull lantern; Death guard
(tier 10-90); Skull lantern (tier 10-90); Deathwarden robe armour; Deathdealer robe armour; Rituals;
Glyphs; Elemental/Reagent/Commune/Change/Multiply/Speed/Protection/Attraction I-III; Basic/Regular/
Greater/Powerful ghostly ink; Basic/Regular/Greater ritual candle; Greater flaming skull; Weak/
Lesser/Greater/Powerful necroplasm; Lesser necroplasm (ritual); Lesser communion; Greater communion;
Powerful communion; Lesser ensoul material; Ensoul material; Greater ensoul material; Lesser/Greater/
Powerful essence; Manifest ectoplasm; Ectoplasm; Impure essence; Lesser unensouled bar; Lesser
ensouled bar; Pedestal (rituals); Platform (rituals); Ritual chest; Focus storage; Um ritual site;
Well of Souls; Talents; Soul Supplies; Soul forge; Kili; Conjuration; Conjure Skeleton Warrior;
Conjure Putrid Zombie; Conjure Vengeful Ghost; Ghostly troll bruiser; Ghostly troll thrower;
Experience (#Combat experience); Constitution (#Training); Hit chance; Equipment tier; Necromancy!;
Kili Row; Rune Mythos; City of Um troll cave; Large cave opening (City of Um).

Raw wikitext is cached under `temp/skills4/wiki/necromancy/`. Also relied on at the verify stage:
Spectral spirit shield; Template:Communion Ritual; Template:Ensoul Ritual; Template:Essence Ritual;
Template:Ectoplasm Ritual; Template:Necroplasm Ritual; Template:Ritual light sources; Experience.

## 10. Verify stage - what was refuted and repaired

The adversarial verify pass re-derived the cache-flag correction independently and re-checked every
table against freshly fetched wikitext (the cached copies were re-fetched and are byte-identical).
Six claims were refuted and five of them fixed on this branch.

**Confirmed.** The equipment-class correction holds. An independent cross-tabulation over the same
19,886 wearable, non-template rows reproduces every figure: `(none)` 14,585, 2821 1,684, 2822 1,198,
2823 965, 2824 1,018, **8897 296**, **8898 140**, with **no combination bucket at all** - the six
flags are mutually exclusive - and param 2828 on zero rows. Over the 79 rows named `Deathwarden`,
`Deathdealer`, `Death guard` or `Skull lantern`, 61 carry 8897, 18 carry 8898 and none carries
neither. The decisive outside evidence is 13744 **Spectral spirit shield**, which carries 8897 and
none of 2821-2824: the wiki calls it "a necromancy shield" with `class = necromancy`, an item from
2008 that no naive reading of the 55xxx range would have predicted. 8899 sits on 62 rows, every one
of them a lantern (off-hand conduit); 8898 sits on 140 rows in slots 3 and 5 only.

**The life-point change is safe.** Recomputing `Native950MeleeGear.lifePoints` for every wearable
row before and after the 8897 clause, exactly 166 rows change, and every one of them is Necromancy
armour: the three Spectral spirit shields (0 -> 210 at tier 75), the 45 Deathwarden tank pieces
(tier 10 torso 150 ... tier 90 torso 1,350, the wiki's per-piece figures), their augmented copies,
the two Spectral lenses and the 110 `Deathsalve`..`Entropic` Necromancy robe rows. Nothing outside
the Necromancy class gains a life point. The 8881 guard does its job: every Deathdealer power piece
and both Kal-Mor capes stay at zero, and the Dragonfire shrouds keep their explicit param 1326.

**Refuted and fixed.**

1. **Three ritual focuses were missing, and two were invented.** *Template:Communion Ritual* lists
   **eight** greater-communion focuses, not seven: both ourg bones count, 14793 (General Graardor)
   and **4834** (Zogre Flesh Eaters), each worth 16 souls. The audit's note that "4834 ... is not a
   communion focus" is wrong. *Template:Ensoul Ritual* lists **four** ensouled-thread focuses - the
   seasonal wools **43977** Springsheared, **43975** Summerdown, **43981** Fallfaced and **43979**
   Winterwold - where the TSV had plain Wool 1737 and Ball of wool 1759, which are not focuses at
   all. The cache corroborates the wiki exactly: the pedestal multi-object 127375 holds 8 greater
   communion transforms and 10 ensoul material transforms, and 127339, 127360 and 127361 were
   pinned but unused. The table is now 50 rows; `verifyCacheBindings` and the acceptance count were
   raised from 47, and the five new item identities are SHA-pinned.
2. **Speed glyphs shortened rituals by a rounded rather than a floored amount.** *Rituals*, "Ritual
   ticks that can have disturbances", tabulates a 10 % boost as -4, -4, -6, -7 and -9 progress
   ticks on the 33/39/58/70/83 lengths. `Math.round` gives 30 and 75 for the first and last rows
   instead of 29 and 74; `Math.floor` reproduces all five. Fixed, with a new unit test asserting
   the whole wiki row.
3. **Alteration glyphs lost their effect on their last use.** `speedReduction` and `outputBonus`
   skip components at zero durability, and both were read *after* the start-of-ritual degradation,
   so a Multiply or Speed glyph spent down to zero did not alter the ritual it was spent on. Both
   totals are now captured before `degrade`, and the Multiply total is carried on the ritual state
   to completion.
4. **A refused ritual still charged the player.** `start` degraded the components and dropped the
   focus before `ActionManager.setAction`, and abandoned the focus when the action was refused.
   Nothing is spent now until the channel is running.
5. **Conjure damage paid no experience, on a citation the wiki does not support.** *Necromancy
   training* #Miscellaneous enumerates the damage that does not contribute - weapon poison, dwarf
   multicannon, Oldak coil, kinetic cyclone - and conjures are not in that list; nor does any other
   page say so. Since experience is pro rata by damage share, the old behaviour silently cost a
   conjuring player the spirit's whole share of every kill, while the wiki's monster tables quote
   the full 50 per 1,000 life points. `conjureStrike` now credits the owner's Necromancy ledger.
6. **Conjured spirits leaked on logout.** `Native950Conjures.onLogout` (via
   `Native950Necromancy.onLogout`) existed but nothing called it: `Native950Interactions.close()`
   calls `Native950Familiars.onLogout` only, so a spirit outlived its owner's session as a
   permanent world NPC. One call added next to the familiar one.

**Resolved after the verify stage (see also 8.5).**

7. **The City of Um population never spawned on a live server. Now fixed.**
   `Native950Necromancy.spawnPopulation()` was called only by `Native950NecromancyAcceptance`, so
   Kili, Lupe, Sostratus, the two zombie bankers and the fourteen Ghostly trolls were absent from a
   running world. The hook first attempted - inside `Native950World.setDataSpawnsEnabled(true)` -
   was reverted because `Native950WorldAcceptance` asserts "Unsafe NPC reached roster" over the
   whole native roster and every City of Um id is `UNVERIFIABLE` by design. That hook was also
   wrong for a second reason: `clearNativeNpcs()` empties the roster whenever the last session
   leaves, and `setDataSpawnsEnabled` never runs again, so Um would have been empty from the second
   login onwards.

   Both are now resolved:

   - **The world grew an authored-population channel.** `Native950World.addAuthoredNpc` places an
     NPC that was authored directly against the installed 950 cache and records it in a world-owned
     identity set (`isAuthoredNpc`, `authoredNpcCount`, bounded by `MAX_AUTHORED_NPCS`, cleared by
     `clearNativeNpcs`). This is not a hole in the validity gate: `Native950IdValidity` answers only
     *"does this id still mean what the 910 data meant?"*, and 950-only content has no 910 meaning
     to compare against, which is exactly why it lands on `UNVERIFIABLE`. Routing the population
     through the data-spawn gate would have meant loosening that gate for genuinely repurposed ids
     too - the one failure mode it exists to catch.
   - **The roster check was taught the difference, not weakened.**
     `Native950WorldAcceptance.checkSpawns` still requires `Native950IdValidity.isSafe` for every
     NPC that is not on the authored channel; an authored one is held to `checkAuthored` instead,
     which is stricter and unreachable for a data spawn: the entity must be decoded from the exact
     installed 950 file (`isNative950DiagnosticDefinition`, which `spawnDataNpc`'s
     `NPC.createNative950` entities can never satisfy), its home tile must be one the authored
     table names exactly, its 950 definition must still be usable, and it must hold its live region
     registration. The live count must equal the authored table and the world's own recorded count,
     in both the first and the post-teardown pass. The acceptance now loads the Um regions so the
     branch is genuinely exercised rather than skipped. Both halves were shown to have teeth by
     reverting them: shifting one authored tile by one square fails with "Authored population NPC
     has no authored source row: 30426 at 1128,1707,1", and making `isAuthoredNpc` return false
     fails with the original "Unsafe NPC reached roster".
   - **The live hook is per region, not per startup.** `Native950Necromancy.populateRegion(int)` is
     called from `Native950World.drainSpawnRegions`, beside the existing `Native950Archaeology` and
     `Native950Invention` starter placements, so the City of Um fills in when a character reaches
     it and fills in again after a teardown re-announces the regions. It sits inside the data-spawn
     drain, so it obeys the same `valthyron952.npcSpawns` switch as every other world population.
     `spawnPopulation()` is unchanged in behaviour and still places all 19 rows for the harness.

**Smaller gaps recorded, not changed.** *Conjuration* requires **both** a siphon (a main-hand
Necromancy weapon, param 8898) and a conduit; `Native950Conjures.refusal` checks only the conduit,
so a spirit can be conjured with an empty main hand. Repairing a component still pays the drawing
experience (approximation 2 above). `Native950SkillProgress.decode` guards the Necromancy block
with `version >= 5 && in.available() > 0` rather than a fixed `version >= 5`; that is safe here
because `Native950SaveStore` decodes the section from its own bounded `ByteArrayInputStream` and
then rejects trailing bytes, but it is more lenient than the sibling branches' fixed guards, and
the merge step that consolidates the twenty version-5 blocks must give this block a fixed position
and may then want the fixed guard back.

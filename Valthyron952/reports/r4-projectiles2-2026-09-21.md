# TOP50 round 4, stream `projectiles2` - 21 September 2026

Goal **#10**, second pass: the user played the deployed build and reported

> "ranged npcs can attack from range now but i do not see a physical projectile in the air."

Branch `r4/projectiles2`, baseline `5700e96`. Paths are worktree-relative. The round-3 pass this
builds on is `reports/r3-projectiles-2026-09-21.md`; the packet derivation under both is
`reports/r2-combat2-projanim-evidence.md`. The missing attack **animation** half of the same
sentence belongs to the sibling stream `npcanim` and is untouched here.

**PERSISTENCE_CHANGED: no.** No feature tag taken, nothing under the save layer touched.

---

## 1. Why the live game showed nothing, measured

Round 3 shipped a working mechanism and six creature ids. The defect is not in the mechanism: it
is that **five of those six ids are not placed anywhere in this world**, and the sixth stands in an
underground battlefield most players never reach.

`tools/projectiles2/PlacedProjectileCoverage.java` measures it in the terms a player experiences.
It counts every placement in all 87 `resources/native950/*-npcs-950.tsv` tables plus
`data/npcs/spawns.json`, then asks `Native950NpcCombatCatalog.inspectRunningCache` - not
`combatDefs.json` - which of those ids the engine actually gives a RANGED or MAGIC profile to, i.e.
which really do attack from seven tiles in the live game.

```
t5_probe projectiles2 tools/projectiles2/PlacedProjectileCoverage.java \
    com.rs.game.player.client.PlacedProjectileCoverage <out.txt>
```

| | before this round | after |
|---|---:|---:|
| placed ids of every kind / placements | 5,527 / 22,724 | unchanged |
| placed creatures the catalogue gives a **ranged or magic** profile | **135 ids / 1,366 placements** | unchanged |
| ...**with** a verified projectile | **1 id / 7 placements** | **5 ids / 15 placements** |
| ...**without** one | 134 ids / 1,359 placements | 130 ids / 1,351 placements |

Before: `reports/r4-projectiles2-placed-coverage-before.txt`. After:
`reports/r4-projectiles2-placed-coverage.txt`.

**Correction from the verification pass: those placement counts are an UPPER BOUND, and the "after"
number is 11, not 15.** The census adds up every `*-npcs-950.tsv` row and every `spawns.json` row,
but in a region a city or dungeon table takes over the two are alternatives, not additions:
`Native950Cities.suppresses` refuses every legacy row in a takeover region. The four elemental
wizards stand in region 11827, which `portsarim-npcs-950.tsv` owns and whose pin file lists
2709-2712 among its `suppressedIds`, and they appear in **both** sources - so the world holds
**four** of them, not eight. The cannoneer's seven are `spawns.json` rows in region 5961, which no
table takes over, so that 7 is exact. The true live figure after this round is therefore
**5 ids / 11 placements**. The same double count runs through the denominator: 254 of the 1,366
counted placements are legacy rows standing inside one of the 120 regions a city or dungeon table
takes over, and with the overlay on - which is how the live server runs, per the session log's
"authored city NPCs placed" lines - none of those 254 ever place. The denominator's order of
magnitude, and every conclusion drawn from it, is unaffected.

So before this round the **only** creature in the whole world that could draw a projectile was the
Chaos dwarf hand cannoneer 8777, seven of them, on the Chaos Dwarf Battlefield at
1494..1508, 4696..4711. Karil (2028), the other cannoneer id (8776) and all three Skeletal archers
(12044-12046) have **zero placements**. The user could not have seen a projectile from anything
they were likely to meet, and the dark wizards they did fight had no row at all.

That is the defect, and it is exactly the shape this round warned about: `Native950ProjectilesAcceptance`
passed on the old tree while the feature was invisible in play, because it spawns its own fixture
creature instead of asking which creatures the world contains.

## 2. Where a caster's projectile lives on this revision

Round 3 found the graphic id on RS3 parameter **2940**, carried by 752 named items and 26 named
spell structs and by zero NPC definitions. This round re-measured the NPC half directly on the
creatures the user fought rather than believing the summary
(`t5_probe projectiles2 tools/projectiles2/NpcParamDump.java ... 8871 8872 8873 8874 3242 3243 8777 12044 ...`):

```
npc 8871 "Dark wizard" {3=71, 14=4, 26=3, 965=1400, 2848=10, 2849=90, 2850=70, 2851=60, 2852=50, 2865=171}
npc 8777 "Chaos dwarf hand cannoneer" {3=0, 4=850, 14=7, 26=2, 29=375, 50=57, 641=2625, 643=3500, ...}
```

Those are stats only - accuracy (3), attack speed (14), combat class (26), max hit (965), armour
(2865), affinities (2849..2852). **No creature definition publishes a projectile, a cast graphic or
a spell.** Round 3's negative reproduces.

The new measurement this round is the other side of it.
`tools/projectiles2/StructNameScan.java` dumps every struct whose own name parameter 2794 matches a
substring, with its whole parameter map (`reports/r4-projectiles2-spell-structs.txt`, 1,499 named
structs scanned, 53 matched):

```
struct 14738 "Air Strike"    {... 2914=37251, 2919=37250, 2975=5 ...}      <- no 2940, no 2933
struct 14741 "Water Strike"  {... 2914=37261, 2919=37260 ...}              <- no 2940, no 2933
struct 14743 "Earth Strike"  {... 2914=37271, 2919=37270 ...}              <- no 2940, no 2933
struct 14746 "Fire Strike"   {... 2914=37281, 2919=37280 ...}              <- no 2940, no 2933
struct 14745 "Weaken"        {... 2914=18254, 2919=18306, 2933=107, 2940=106 ...}
struct 14749 "Curse"         {... 2914=18257, 2919=18309, 2933=110, 2940=109 ...}
struct 14739 "Confuse"       {... 2914=18251, 2919=18303, 2933=104, 2940=103 ...}
```

**The elemental combat spells publish no projectile graphic on this revision at all.** Every
Strike, Bolt, Blast, Wave and Surge carries only 2914/2919, which the inherited engine reads as the
one-handed and two-handed *cast animations* (`PlayerCombat.java:1369`), never a graphic. The 26
structs that do carry 2940 are the pre-EoC utility spells and a handful of modern weapon-bound
abilities. That single fact decides which casters can be given a projectile and which cannot, and
it is why a dark wizard's Water Strike can never be drawn from cache data.

Only the **Polypore staff** family publishes 2940 among staves and wands (2035, its bound Polypore
Strike). No other magic weapon does, so "take the creature's staff's projectile" is not a route
either.

## 3. The rule a row cleared this round

Two independent sources, **and a determinate assignment**. The second half is new and is what
refuses the creature the user actually fought:

> A creature qualifies only when **exactly one** of the attacks its sources name is an attack this
> revision publishes a graphic for. Where the wiki names two or more candidates and does not say
> which id uses which, the row is refused - picking one would be a coin flip dressed as evidence.

### Shipped: nine new creature ids

| creature | ids | projectile | impact | carrier (cache) | wiki sentence (prose, on the creature's own page) |
|---|---|---:|---:|---|---|
| Fire wizard | 2709 | **106** | **107** | struct 14745 `Weaken`, 2940/2933 | "When engaged in combat, the fire wizard can cast [[Fire Strike]] and a pre-[[Evolution of Combat\|EoC]] version of [[Weaken]]." |
| Water wizard | 2710 | 106 | 107 | struct 14745 `Weaken` | "...the water wizard can cast [[Water Strike]] and a pre-EoC version of [[Weaken]]." |
| Earth wizard | 2711 | 106 | 107 | struct 14745 `Weaken` | "...the earth wizard can cast [[Earth Strike]] and a pre-EoC version of [[Weaken]]." |
| Air wizard | 2712 | 106 | 107 | struct 14745 `Weaken` | "...the air wizard can cast [[Air Strike]] and a pre-EoC version of [[Weaken]]." |
| Dark wizard (Dark Wizards' Tower) | 3242, 3243, 3244, 3245 | **109** | **110** | struct 14749 `Curse`, 2940/2933 | "The wizards in the [[Dark Wizards' Tower]] can cast Water Strike, [[Fire Strike]], and a pre-EoC version of [[Curse]]." |
| Gnome Archer | 3814 | **10** | - | item 882 `Bronze arrow`, 2940 | "They appear to wield a [[shortbow]] which fires [[bronze arrow]]s using [[ranged]]." |

Each of the four elemental wizards names exactly two spells, and exactly one of them - Weaken -
publishes a projectile, so the assignment is forced. The four tower dark wizards name three spells
between them and only Curse publishes one; all four ids cast the same three, so the row applies to
all four without choosing. The Gnome Archer names its ammunition outright.

The wiki pages are cached under `temp/top50/wiki/projectiles2/` (`Fire_wizard.wikitext`,
`Water_wizard.wikitext`, `Earth_wizard.wikitext`, `Air_wizard.wikitext`, `Dark_wizard.wikitext`,
`Gnome_Archer.wikitext`). Each id is confirmed by the page's own infobox (`|id = 2709`,
`id3..id6 = 3242,3243,3244,3245`), not by a map pin.

### Refused, with the reason

* **Dark wizard 8871, 8872, 8873** - the Varrock stone-circle wizards, the ones the user fought
  (2, 3 and 1 placements at 3223..3232, 3363..3374). The wiki says: "At the stone circle south of
  Varrock, they cast **either** Water Strike and a pre-EoC version of **Confuse**, **[or]** Earth
  Strike and the pre-EoC version of **Weaken**, and one variant uses basic Necromancy attacks."
  Confuse publishes 103 and Weaken 106 - two different, equally-sourced candidates - and nothing
  in the wiki, the infobox (which only splits them by weakness: Thrown / Bolt / Arrow) or the cache
  (their parameter maps differ only in accuracy, life points and armour) says which id casts which.
  Their damaging spells, Water Strike and Earth Strike, publish nothing. **Refused: one of the two
  would be right and the other wrong, and there is no way to tell which.**
* **Dark wizard 8874** - the infobox types it Necromancy (`style10 = Necromancy`,
  `max_magic10 = 0`) and the cache agrees (param 26 = 17, necromancy, against 3 for the other
  three). "Basic Necromancy attacks" name no spell struct. Refused.
* **Dark wizard 172, 174** - the Wilderness pair, removed from retail on 13 March 2023. The
  Strategy section describes the stone circle and the tower, not them. Not placed. Refused.
* **Elite Dark Mage 8320** (17 placements) - "uses pre-EoC versions of **Weaken**, **Confuse**, and
  **Curse**", three published candidates (106/103/109), plus Earth Wave which publishes none.
  Ambiguous in exactly the same way. Refused.
* **Skeleton Mage 3851, 94** (12 placements) - "Level 19 skeleton mages cast earth spells and will
  sometimes cast the Weaken spell". The level qualifier does not map onto the two ids the page
  publishes, and the main attack is an earth spell that publishes nothing. Refused.
* **Icefiend 10217** (18 placements) - "Despite being ice demons, they attack with **Fire Strike**."
  One spell, unambiguous - and Fire Strike publishes no projectile graphic on this revision. A
  clean refusal for want of a number, not for want of a source.
* **Infernal Mage 1643-1647** (14 placements) - "use a weaker version of the spell **Fire Blast**".
  Same: struct 14774 carries no 2940.
* **Saradomin priest 6254** (24), **Spiritual mage 6221/6231/6257/6278** (93), **Battle mage
  912-914** (17) - the spells their pages name (Saradomin Strike, Flames of Zamorak, Claws of
  Guthix) have **no spell struct** on this revision; the struct scan over 1,499 named structs finds
  no Saradomin Strike and no Claws of Guthix at all, and the one name match for Flames of Zamorak,
  struct 41806, is the modern Zamorak encounter's stacking buff ("causes a delayed eruption of
  chaos fire"), which publishes no 2940, 2933 or 2920. Refused.
  *(Verification pass: corrected from "no struct at all", which was true of the numbers and not
  quite true of the names.)*
* **Seren archer 22470** (30) and **Wight ranger 22479** (10) - the two legacy sources contradict
  each other. `combatDefs.json` says 249 and 15; the hand-written scripts
  `npc/.../gwd2/faction/SerenRangerCombat.java` and `WightRangerCombat.java` say 1066 and 805. A
  conflict is not corroboration. Refused.
* **Ancient ranger 22499** (14) - here the two legacy sources agree on 1066 and the cache publishes
  1066 on the named Zaryte bow, but `SerenRangerCombat` is a line-for-line copy of
  `AncientRangerCombat` (same animation 18237, same 1066), so the agreement is one author, not two,
  and no wiki prose names a bow. Refused as single-sourced.
* **Airut 18622** (13) - authored 2143, the hand-cannon shot; the script passes the authored value
  straight through. Airuts are not hand cannoneers. Refused, as in round 3.
* **Rorarius 17144 / Gladius 17145 / Capsarius 17146 / Scutarius 17147** (144 placements, the
  largest single group left) - authored 3995, which **no item and no struct on this revision
  publishes**, and the pages say only "Gladii fight with moderately weak magic attacks". Refused.
* **Waterfiend 5361** (45), **Spiritual ranger 6220/6230/6256** (42), **Monkey Archer 1456-1458**
  (37), **Thrower Troll 1101-1105** (18), **Black Guard crossbowdwarf 8781** (7) and the rest: the
  pages describe the style but never name the weapon or ammunition, and their authored ids (25, -1,
  -1, -1, -1) have no cache carrier. A reverse search of the wiki for monster pages that name
  ammunition in prose (`insource:/(fires|shoots|throws) ...\[\[...arrow|bolt|dart|javelin/`,
  `insource:/attacks? with ...\[\[...arrows\]\]/`) returned the Gnome Archer and nothing else
  attackable.
* **Myre Blamish Snail 1227** (55 placements, RANGE in `combatDefs.json` but refused by the
  catalogue, so it is not in the 135) - "Their attacks deal Ranged damage despite having a similar
  animation to Curse. Also, **it can only be used in melee range**." Correctly draws nothing: there
  is no projectile in the air to draw.
* **Imperial ranger akh 24606** (4) - "will always start combat with [[Fragmentation Shot]]...
  will always attack the player with [[Corruption Shot]] a few attacks after initial combat", and
  Corruption Shot (struct 31986) does publish 2940 = 5716. Refused anyway, and the reason is worth
  recording because it is what separates a determinate row from a plausible one: the same page says
  "there is always a gap of one **auto-attack** before using abilities", so this creature has an
  ordinary unnamed auto-attack that Corruption Shot is explicitly *not*. Giving the profile
  Corruption Shot's graphic would draw it on the very swings the wiki says are something else. The
  elemental wizards have no such unnamed attack: every attack they make is one of the two spells the
  page names.
* **Camel Warrior 22001** (20) and **Iorwerth scout/guard 19875/19877/19879** (30) turned up in the
  spell search but the catalogue never builds them a profile at all (`SPECIAL` attack style, and no
  authored combat row), so they do not fight and are not part of the denominator.

The full search trail is `insource:"version of [[Weaken]]"` and the same for Confuse, Curse, Snare
and Entangle over the whole wiki (five monster pages total: Dark wizard and the four elemental
wizards), plus `insource:/cast[s]? \[\[<spell>/` for all 21 distinct spell names the 26 structs
carry.

## 4. Cast graphic and impact graphic

The prompt asked whether a spell-cast creature needs more than the travelling projectile. It does,
the cache supports one of the two, and this round ships it.

* **Impact graphic (parameter 2933): shipped.** Weaken publishes 107, Curse 110 - the burst the
  client draws **on the target**. It is applied to the player through
  `Native950Projectiles.impact`, which sets an ordinary spot-animation on the player's own update
  mask, the route `Native950PlayerEffects` already verifies definition by definition. Both 107 and
  110 are in `resources/native950/player-effect-identities-950.properties`, i.e. their raw index-21
  definitions are byte-identical between the 910 and 950 caches, so that writer accepts them rather
  than refusing an unproven identity. Height 96 and delay 0 are the inherited engine's own values
  for a spell hit graphic (`PlayerCombat.java:1738`: `2878 <= 1 ? 96 : 2878`, and neither struct
  carries 2878).
* **Cast graphic (parameter 2920): not shipped, because neither spell publishes one.** Weaken and
  Curse carry no 2920 at all (only 3 of the 26 structs do: Telekinetic Grab 142, Soul Strike 7871,
  Death Skulls 7881). The table has the column, the loader reads it, the pin generator and the
  startup check both assert "the row claims none" as strictly as they assert a value, and the day a
  shipped caster publishes one it is a number in a column.

## 5. What changed in the code

The projectile is still **data, not code**: adding a creature is a row plus its pins.

* `resources/native950/projectiles-950.tsv` - schema widened from 7 to 10 columns:
  `npcId, npcName, projectile, carrierKind, carrierId, carrierName, impact, cast, wikiPage,
  wikiSentence`. `carrierKind` is `item` or `struct`; the two graphic columns are `-` when this
  revision publishes none. 6 rows -> 15.
* `resources/native950/projectiles-950.properties` - regenerated by
  `tools/projectiles2/ProjectilePinGenerator2.java`: 29 pins over `npc.` (index 18), `item.`
  (index 19), **`struct.`** (index 22, archive `id/32` file `id&31`) and **`graphic.`** (index 21),
  the last of which is new - the projectile and impact graphics are now pinned in their own right,
  so a moved graphic definition loses the row instead of flying as whatever now sits at that id.
  The generator name-checks every id and refuses to write a pin whose carrier does not publish
  exactly the numbers the row claims.
* `game/com/rs/game/player/client/Native950Projectiles.java` (owned by this stream) - the row type
  carries the carrier kind, the impact and the cast; `verifyCacheBindings()` re-reads a struct
  carrier through `RS3GeneralRequirementMap` and checks 2794/2940/2933/2920, re-reads an item
  carrier as before, and hashes every graphic; `impact(NPC, Entity)` applies the row's impact to a
  player target and is called from `emit`, so **no shared file changed for it**.
* `game/com/rs/game/player/client/Native950ProjectilesAcceptance.java` (owned) - Part A now audits
  both carrier kinds and both styles; new **Part E** drives a caster on the encrypted wire.
* `tests/modern947/Native950ProjectileTest.java` (owned) - two table-integrity tests extended/added.
* New probes under `tools/projectiles2/`: `PlacedProjectileCoverage`, `StructNameScan`,
  `NpcParamDump`, `ProjectilePinGenerator2`, `ShippedGraphicCheck`.

**Shared files touched: none.** The four one-line hooks round 3 put in `Native950Packets`,
`Native950NpcCombatProfile`, `Native950MeleeCombat` and `Native950NpcCombatCatalog` are unchanged
and were enough.

## 6. Proof

### The caster, decoded off the encrypted wire

`t5_run projectiles2 com.rs.game.player.client.Native950ProjectilesAcceptance`

```
PASS projectiles: 4407 checks, 3 independently decoded projectile frames
DECODED 8776 Chaos dwarf hand cannoneer: projectile graphic 2143 (item 15243 "Hand cannon shot"
  parameter 2940) flew from 3252,3235 to 3253,3235 over 1 tile(s), heights 41->16, cycles 35->42,
  on the same swing that landed a RANGE_DAMAGE hit of 350 life points.
DECODED 8776 Chaos dwarf hand cannoneer: the same creature shooting 3 tiles takes cycles 35->57
  against 35->42 for one tile, so the flight follows the distance.
DECODED 2709 Fire wizard: projectile graphic 106 (spell struct 14745 "Weaken" parameter 2940) flew
  from 3252,3235 to 3253,3235, cycles 35->42, and the same spell's parameter 2933 impact 107 was
  applied to the target and accepted by the 950 spot-animation writer.
PASS control: 12353 fought for twelve ticks and emitted no projectile frame.
PASS guards: a cross-plane shot, a start tile outside the scene and an out-of-range tile delta are
  all refused.
```

Part E is the new one. It boots a real session on an `EmbeddedChannel`, lets Fire wizard 2709 swing,
un-ISAACs each opcode off the wire and re-reads the twenty-byte body with a reader transcribed from
the client's parser walk - never by calling the writer - then checks the start tile against the
creature's own face coordinate reconstructed from the viewer's scene origin, the destination against
the target's tile, the graphic against the struct's parameter 2940, and the launch delay and
duration. It then checks that the swing set the target's impact graphic to the struct's 2933 and
that `Native950PlayerEffects` accepts it (`graphicsCount()==1`, `refusedCount()==0`) rather than
refusing an unverified definition.

Every row is re-audited against the running cache in Part A, and the two rows the engine cannot
reach say so instead of hiding it:

```
ROW 2028 Karil the Tainted: projectile 27 verified, but the combat catalogue refuses the creature
  (invalid authored combat stats), so it never fires today.
ROW 3245 Dark wizard: projectile 109 verified, but the combat catalogue refuses the creature
  (unverified legacy NPC identity), so it never fires today.
```

### Every shipped graphic is something the client can actually draw

`t5_probe projectiles2 tools/projectiles2/ShippedGraphicCheck.java ...` decodes each id's index-21
definition on this cache:

```
2709 Fire wizard projectile graphic 106: model=3096 animation=672 identicalTo910=true
2709 Fire wizard impact     graphic 107: model=3097 animation=673 identicalTo910=true
3242 Dark wizard projectile graphic 109: model=3100 animation=675 identicalTo910=true
3242 Dark wizard impact     graphic 110: model=3102 animation=676 identicalTo910=true
3814 Gnome Archer projectile graphic 10: model=79486 animation=-1  identicalTo910=false
8777 Chaos dwarf hand cannoneer   2143: model=48589 animation=12182 identicalTo910=true
12044 Skeletal archer             2487: model=56883 animation=-1    identicalTo910=true
modelled=23 modelless=0
```

A projectile id that resolved to a definition with no model would be parsed and then drawn as
nothing - the exact symptom the user reported - and would be indistinguishable from a coverage gap
without this check. None of the shipped ids is like that. Graphic 10 (the bronze arrow's flight) is
the one whose definition is not byte-identical to 910; that only matters for the spot-animation
mask, which a projectile never uses.

### The framing, confirmed from a second place

The projectile packet's opcode and size were derived in round 2 by walking the client's parser. This
round checked them against the client's **own descriptor table**, dumped separately in
`protocol-analysis/950-server-sizes.toml`:

```
114 = 20
```

which is the size the writer emits. So `MAP_PROJANIM` cannot desync a live client's stream, whatever
else is or is not right about the field meanings.

### Regressions

| program / suite | result |
|---|---|
| `Native950ModernAreaAcceptance` | PASS (11,812 checks, 689 NPCs placed) |
| `Native950MeleeAcceptance` | PASS |
| `Native950RangedAcceptance` | PASS |
| `Native950LifeSignsAcceptance` | PASS (5,067 checks, 1,664 decoded frames) |
| `Native950CombatRowsAcceptance` | PASS (19,002 checks) |
| `Native950CombatDataAcceptance` | PASS (5,714 checks) |
| JUnit `Native950ProjectileTest Native950GroundPacketsTest Native950CombatDataTest Native950CombatRowCorrectionsTest Native950MeleeCombatTest Native950NpcCombatProfileTest Native950CombatStylesTest` | `OK (92 tests)` (91 before) |
| `t5_compile projectiles2` | ok |

## 7. What must be true in the live client for this to show

Stated plainly, because a green acceptance is not a live projectile:

1. The server sends, **as a pair and in this order**, `UPDATE_ZONE_PARTIAL_FOLLOWS` (opcode 64,
   three bytes: zoneY, -zoneX, plane+128) and then `MAP_PROJANIM` (**opcode 114, exactly 20 bytes**,
   confirmed against the client's own descriptor table). The zone the first packet selects is
   derived from the viewer's loaded scene origin with the same `(chunkX - 16) << 3` arithmetic that
   `Native950GroundItemsView` uses - and the user has confirmed ground spawns draw in the right
   place, so that arithmetic is live-proven.
2. The client must read bytes 6..7 as the **spot-animation index**. This remains an inference (see
   limit 3 below): three datapoints support it, no single instruction names it. If it is wrong, the
   packet still frames correctly and the client simply draws nothing - which is what the user would
   see, and is why the shipped ids were all checked to be real, modelled spot-animations.
3. The client must resolve that index in **index 21** of the paired cache. Each shipped id does, with
   a model, on the cache the server boots against.
4. For the impact, the client must apply the **player update spot-animation mask**. That path is
   already live (player graphics work), and both impact ids are in the identity table that gates it.
5. The creature must actually be **in the world and fighting**: it needs a placement, an authored
   combat row the catalogue admits, and a RANGED or MAGIC authored style. Two shipped rows fail that
   last test today and say so (Karil, and dark wizard 3245 whose id the validity allow-list refuses).

## 8. Limits, stated plainly

1. **One projectile per creature, not per spell.** The engine resolves one swing per attack and the
   profile carries one graphic. The four elemental wizards alternate an elemental Strike (which this
   revision publishes no graphic for) with Weaken (106); the tower dark wizards alternate Water
   Strike and Fire Strike with Curse (109). So a shipped caster will show its **Weaken/Curse**
   projectile on **every** swing, including the swings that in retail would be the elemental spell
   drawn some other way. That is a verified graphic on a swing that is sometimes a different spell -
   not an invented graphic - and it is the honest cost of a one-projectile profile.
2. **The hitsplat is drawn as the projectile leaves, not as it lands** (unchanged from round 3).
   `Native950Hits` pins the hit mask's delay field to 0 because no clock unit has been assigned to
   it, so the damage and now the impact graphic both land on the launch tick while the projectile is
   in the air for 35..102 client cycles.
3. **Which of the packet's two id fields is the graphic is still an inference** (round 2's limit 3,
   unchanged): the `0xFFFF` sentinel shared with opcode 14, the one-for-one match with the legacy
   encoder's field order, and the u16 being the unnamed head of the effect's own record at
   `[effect+0x70]`. No single instruction names the spot-animation index.
4. **The angle and slope bytes are still 255 and 0**, not the legacy 16 and 64, so the shot flies
   flat and starts exactly on the shooter's face tile.
5. **The projectile does not follow a moving target**; the lock-on field is 0 and the destination
   tile is written explicitly.
6. **Coverage is still thin where the placements are.** 130 of the 135 placed ranged/magic ids, and
   1,351 of 1,366 placements, still draw nothing - placement counts being the upper bound corrected
   in section 1, which does not change the ranking. The biggest remaining groups, all refused for
   cause in section 3: the four Heart-of-Gielinor Zamorakian soldiers Rorarius/Gladius/Capsarius/
   Scutarius (144 placements, authored id 3995 that nothing publishes), Spiritual mage (93 across
   four ids), the Tree Gnome Stronghold gnomes 67 and 68 (90 placements, authored RANGE with no
   projectile and no prose), Waterfiend (45), Spiritual ranger (42 across three ids), Seren archer
   (30) and Ancient ranger (26+14).
7. **Nine of the fifteen shipped ids are not placed** (Karil, 8776, the three Skeletal archers, the
   four tower dark wizards, the Gnome Archer). They are correct data waiting for a placement, and
   they work today through `;;npc`.

## 9. Reproducing this

```
source <project>/temp/top50/tools.sh
t5_compile projectiles2
t5_probe projectiles2 tools/projectiles2/PlacedProjectileCoverage.java \
    com.rs.game.player.client.PlacedProjectileCoverage <out.txt>     # the coverage census
t5_probe projectiles2 tools/projectiles2/StructNameScan.java \
    com.rs.game.player.client.StructNameScan <out.txt> strike bolt blast wave surge confuse weaken curse
t5_probe projectiles2 tools/projectiles2/NpcParamDump.java \
    com.rs.game.player.client.NpcParamDump 8871 8872 8873 8874 3242 8777 12044
t5_probe projectiles2 tools/projectiles2/ProjectilePinGenerator2.java \
    com.rs.game.player.client.ProjectilePinGenerator2 <out.properties>
t5_probe projectiles2 tools/projectiles2/ShippedGraphicCheck.java \
    com.rs.game.player.client.ShippedGraphicCheck
t5_run  projectiles2 com.rs.game.player.client.Native950ProjectilesAcceptance
t5_test projectiles2 Native950ProjectileTest
grep -n '^114 = ' protocol-analysis/950-server-sizes.toml
```

---

## Verification (adversarial)

An independent pass over branch `r4/projectiles2` at `b2174a9`, baseline `5700e96`. Every cache
number was re-measured with my own probe runs rather than read out of the committed probe output;
every wiki sentence and id was re-fetched live from `runescape.wiki` rather than read out of
`temp/top50/wiki/projectiles2/`; every acceptance and JUnit program was re-run. 57 claims checked,
**2 refuted**, both in the report's prose rather than in the shipped data or code, both fixed here.

### The session log, re-read

`temp/top50/live-session-2026-09-21.log` names exactly one ranged or magic creature the user
fought: `Melee target player=1 npc=604 id=8872`, a **Varrock stone-circle dark wizard**, followed by
a long exchange of `Melee hit 604 -> 32769` lines while the player oscillates between 3219..3222,
3375..3377 - the creature attacking from several tiles away, through `Native950MeleeCombat`, which
is the same class that calls `Native950Projectiles.emit`. So the implementation's reading of the
report is right on the mechanism and right on the cause, and the coverage census is measuring the
right thing. It also means the creature the user actually reported is the one this round
deliberately refuses; see the live test below.

### Spot checks

| # | claim | verdict | evidence |
|---|---|---|---|
| 1-4 | struct 14745 `Weaken` publishes 2940=106, 2933=107, no 2920; struct 14749 `Curse` 109/110, no 2920 | CONFIRMED | own `StructNameScan` re-run against the cache |
| 5 | struct 14739 `Confuse` publishes 103/104 (the rival candidate behind the 8871-8873 refusal) | CONFIRMED | same run |
| 6 | Air/Water/Earth/Fire Strike publish no 2940, no 2933, no 2920 | CONFIRMED | same run; they carry only 2914/2919 plus 2877/2878/2879 |
| 7 | 2914/2919/2878 are read as cast animations and hit-graphic height, not as a projectile | CONFIRMED | `PlayerCombat.java:1369`, `:1730-1738` |
| 8 | exactly **26** named structs carry 2940 | CONFIRMED | own index-22 sweep: `namedStructs=1499 with2940=26 with2933=46 with2920=30` |
| 9 | only 3 of those 26 carry 2920 - Telekinetic Grab 142, Soul Strike 7871, Death Skulls 7881 | CONFIRMED | same sweep, exact match |
| 10 | item 882 `Bronze arrow` 2940=10; item 4740 `Bolt rack` 2940=27 | CONFIRMED | own index-19 sweep |
| 11 | **no** item publishes 3995 (the Rorarius/Gladius/Capsarius/Scutarius refusal) | CONFIRMED | same sweep; nothing returned |
| 12 | no item publishes 25 (the Waterfiend refusal) | CONFIRMED | same sweep |
| 13 | the Seren archer / Ancient ranger conflict is real: 249 is the crystal bow and chargebow family, 1066 the Zaryte bow and Seren godbow | CONFIRMED | same sweep |
| 14 | the Wight ranger conflict is real: 805 is `Training arrows`, 15 is `Rune arrow` | CONFIRMED | same sweep |
| 15 | every shipped graphic decodes to an index-21 definition **with a model** | CONFIRMED | own `ShippedGraphicCheck` re-run, `modelled=23 modelless=0` |
| 16 | the impact ids are the same bytes the player-effect route already verified | CONFIRMED | `graphic.107`/`graphic.110` equal `id.107`/`id.110` in `player-effect-identities-950.properties` |
| 17 | index 22 read as `id/32, id&31`; index 21 as `id>>>8, id&255` | CONFIRMED | matches `Native950BuffBar`, `Native950CombatStyles`, `GraphicDefinitions` |
| 18 | Fire/Water/Earth/Air wizard ids 2709/2710/2711/2712 and the quoted sentences | CONFIRMED | re-fetched live; each page's id field and sentence match the row verbatim |
| 19 | the elemental wizards are passive (the live steps say "attack one first") | CONFIRMED | wiki `aggressive = No`; `combatDefs.json` `PASSIVE` |
| 20 | wizard levels 16/19/22/25, free-to-play | CONFIRMED | wiki `level`, `members = No` |
| 21 | Dark wizard infobox: versions 3-6 (ids 3242-3245) are the Tower, 7-10 (8871-8874) the Varrock stone circle | CONFIRMED | re-fetched live |
| 22 | the Tower sentence is verbatim what the row quotes | CONFIRMED | re-fetched live |
| 23 | the stone-circle ambiguity is real and the refusal is right | CONFIRMED | "either Water Strike and a pre-EoC Confuse, Earth Strike and the pre-EoC Weaken, and one variant uses basic Necromancy"; the infobox separates 8871/8872/8873 only by level (9/11/12), max magic (140/160/180) and weakness (Thrown/Bolt/Arrow) - nothing that picks a spell |
| 24 | 8874 is Necromancy | CONFIRMED | `style10 = Necromancy`, `max_magic10 = 0` |
| 25 | Gnome Archer id 3814 and its sentence | CONFIRMED | re-fetched live |
| 26 | 2709-2712 are placed northwest of Port Sarim | CONFIRMED | `portsarim-npcs-950.tsv` at 2999..3003, 3264..3268 **and** `spawns.json` at 3000..3003, 3267..3269 |
| 27 | nine shipped ids have **zero** placements | CONFIRMED | 2028, 8776, 12044-12046, 3242-3245, 3814 absent from every table and from `spawns.json` |
| 28 | 8777 has 7 placements at 1494..1508, 4696..4711 | CONFIRMED | `spawns.json` only; region 5961, which no table takes over, so the 7 is exact |
| 29 | the Rorarius group is 144 placements, the largest refused group | CONFIRMED | 49+39+17+39 in the census |
| 30 | Myre Blamish Snail, Camel Warrior and the Iorwerth pair are outside the 135 | CONFIRMED | absent from the census |
| 31 | **"after: 5 ids / 15 placements"** | **REFUTED** | the census adds the city table and `spawns.json` where only one of them ever places. Region 11827 is a `portsarim` takeover region and `portsarim-npcs-950.properties` lists 2709-2712 in `suppressedIds`, so the world holds **four** wizards, not eight. True figure **5 ids / 11 placements**; 254 of the 1,366 denominator are legacy rows inside one of the 120 takeover regions. Fixed in section 1 and in the census tool's javadoc |
| 32 | **"Saradomin Strike, Flames of Zamorak, Claws of Guthix have no struct at all"** | **REFUTED (wording)** | struct 41806 is named "Flames of Zamorak..." - the modern Zamorak encounter's stacking buff - and publishes no 2940/2933/2920. The numbers are right, the sentence was not. Fixed in section 3 |
| 33 | `Native950MeleeCombat:485` emits on the creature's swing and is the live path | CONFIRMED | the session log's `Melee hit 604 -> 32769` lines are NPC 8872 hitting the player through this class |
| 34 | a MAGIC profile gets reach 7, so a wizard fires from up to seven tiles | CONFIRMED | `Native950NpcCombatCatalog:186` `style==MELEE?1:7`; `npcReach` routes it to `npcRangedReach` |
| 35 | 3245 is refused by the id-validity allow-list and Karil by invalid authored stats, and the acceptance says so rather than hiding it | CONFIRMED | both `ROW` lines printed in my own run |
| 36 | the hitsplat is on the launch tick | CONFIRMED | `Native950Hits:71` drops any hit whose `getDelay()!=0` |
| 37 | the impact cannot be clobbered by the player's own graphic that tick | CONFIRMED (not claimed either way in the report) | `Entity.setNextGraphics` fills the first free of four slots; `Native950PlayerEffects` reads all four |
| 38 | `;;tele <x> <y> [plane]` and `;;npc <id>` are the real syntaxes the live steps use | CONFIRMED | `Native950DevelopmentCommands.teleport`, `.spawn` |
| 39 | "in the air for 35..102 client cycles" | CONFIRMED | `LAUNCH_DELAY` 35 and a floored **Euclidean** distance, so seven tiles diagonally is 9: 35 + 9*30/4 = 102 |
| 40 | `114 = 20` in the client's own descriptor table | CONFIRMED | `protocol-analysis/950-server-sizes.toml:117` |
| 41 | `emit` applies the impact **before** the flight guards, so a refused shot still bursts | CONFIRMED as behaviour, unclaimed | noted in `Native950Projectiles.impact`'s javadoc because it bounds the live diagnostic |
| 42-49 | every acceptance, the JUnit batch, the compile, the EOL check and the clean tree | CONFIRMED | re-run below; every printed count equals the report's |

### Re-run results

| program | result |
|---|---|
| `t5_compile projectiles2` | ok |
| `Native950ProjectilesAcceptance` | PASS - 4407 checks, 3 decoded frames, all 15 rows re-verified |
| `Native950ModernAreaAcceptance` | PASS - 11812 checks, 689 NPCs placed |
| `Native950MeleeAcceptance` | PASS |
| `Native950RangedAcceptance` | PASS |
| `Native950LifeSignsAcceptance` | PASS - 5067 checks, 1664 decoded frames |
| `Native950CombatRowsAcceptance` | PASS - 19002 checks |
| `Native950CombatDataAcceptance` | PASS - 5714 checks |
| JUnit batch (7 classes) | `OK (92 tests)` |
| EOL | `--- 0 rewritten file(s) found` with `BASE=5700e96` and branch `r4/projectiles2` (the shipped `check-eol.sh` hardcodes `e92f813` and `top50/<stream>` and silently matches nothing this round); per-file CR counts confirm it |

### On the evidence bar, recorded rather than refuted

The "determinate assignment" rule is applied consistently, but it buys less than it looks like it
does, and the report already says so in limit 1: the wiki names **two** attacks for each elemental
wizard, Fire/Water/Earth/Air Strike **and** Weaken, and the profile carries one graphic - so the
Weaken bolt will be drawn on **every** swing, including the majority that would be the elemental
spell. That is a verified graphic from a spell the creature demonstrably casts, drawn on the wrong
swings. It is an approximation, it is stated, and it is the right trade for a one-projectile
profile - but it is not the same thing as "correct", and it sits slightly awkwardly beside the
Imperial ranger akh refusal, which turns on the same distinction. Recorded, not refuted.

### The live test, rewritten

The implementation's steps point at the right creature and are honest about what they cannot prove.
Four things would have blunted them; this is the version to follow.

**Target: the four elemental wizards northwest of Port Sarim.** `;;tele 3001 3267 0`. They stand
at 2999..3003, 3264..3269 and are named "Fire wizard", "Water wizard", "Earth wizard" and "Air
wizard" - levels 25, 19, 22 and 16, free-to-play, one of each.

1. **Attack one, then stop attacking.** They are passive, so the first hit has to be yours - but
   their engine row has only 250 life points and you will kill one in a few swings before it casts
   much. Hit it once, then stand still and let it work. Each one respawns 60 ticks after it dies,
   and there are four of them.
2. **Distance is not a precondition, only a magnifier.** The creature fires at any reach from one
   to seven tiles; standing further away just keeps the bolt in the air longer (about 35 client
   cycles at launch plus roughly seven per tile). Do not conclude anything from being close.
3. **What to look for, per swing:** a small spinning bolt leaving the wizard's tile and flying to
   yours (graphic 106, model 3096 / animation 672), then a burst on your own character (graphic
   107, model 3097 / animation 673), then the damage. **The hitsplat lands as the bolt leaves, not
   as it arrives** - unchanged from round 3, expected, not a new bug.
4. **Negative control, worth thirty seconds.** Fight a Man or a Goblin first. Neither has a row, so
   neither should show a bolt or a burst. If one does, something other than this table is drawing
   it and the wizard result means nothing.
5. **If you see the burst but no bolt**, that is a weaker signal than the implementation's steps
   suggest. The burst travels on the player spot-animation mask, which is already live, and the
   server applies it *before* it tries to encode the flight - so a burst proves the row was found
   and the swing happened, **not** that the client parsed the projectile packet's graphic field.
   The useful report is: burst yes/no, bolt yes/no, and whether the bolt appeared at any distance.
6. **Do not re-test the Varrock stone-circle dark wizards.** 8871-8874, the ones in the session
   log, are deliberately unchanged this round: the wiki says those cast either Water Strike with a
   pre-EoC Confuse or Earth Strike with the pre-EoC Weaken and never says which id casts which, so
   shipping one of 103 or 106 would be a coin flip. Testing them again would only reproduce the
   original report.
7. **`;;npc 3242` and `;;npc 3814` are weak checks**, because `;;npc` spawns the creature on your
   own tile: the flight is then zero or one tile and easy to miss entirely. Walk several tiles away
   before letting them attack, or skip them. `;;npc 3245` will not fire at all - the id-validity
   allow-list refuses that id, which the acceptance reports rather than hides.
8. **Second confirmed target, if you get there:** the seven Chaos dwarf hand cannoneers on the
   Chaos Dwarf Battlefield, 1494..1508, 4696..4711, graphic 2143. This id worked before this round
   and nothing about it changed, so it tests the mechanism rather than the new rows.

### Verdict

**ACCEPT_WITH_FIXES.** The shipped data is sound: every id, parameter, graphic and wiki sentence
re-measured independently and matched; every refusal I re-derived came out the same way; no invented
number, no OSRS value, no shared file touched, no persistence. The two refutations were both
overstatements in the prose - a placement count that double-counts a suppressed source, and a "no
struct at all" that should have been "no struct that publishes one" - and both are corrected in
place. The residual risk is the one the report already names: whether the live client reads bytes
6..7 of opcode 114 as the spot-animation index is still an inference, and the single id that could
have tested it before this round stands somewhere the user never went.

### Unresolved

* **The creature the user reported is still blank by design.** 8871-8874 need a source that says
  which stone-circle variant casts which spell. Not a defect; the biggest remaining gap in the
  user's own terms.
* **Placement, not evidence, is the lever.** Nine of the fifteen shipped rows are correct data with
  no spawns. The Dark Wizards' Tower alone would give four more casters a bolt; that file belongs
  to the spawns stream.
* **The census still reports the upper bound**, now labelled. Applying `Native950Cities.suppresses`
  per region would make it exact; deliberately not done, because the figure is used to rank the
  remaining groups and the double count does not change the ranking.
* **The hit mask's delay field still has no clock unit**, so damage and the impact burst both
  precede the bolt's arrival. Unchanged from round 3 and stated there.

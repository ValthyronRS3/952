# Hunter — fourth-pass implementation report (950)

Branch `skill/hunter`, worktree `temp/skills4/wt/hunter`, baseline `c1c2df5`.
Specification: `reports/hunter-audit.md` (the audit stage of this same pass).

Sources of truth: the modern RS3 wiki (`https://runescape.wiki`, raw wikitext cached under
`temp/skills4/wiki/hunter/`) for every level, experience, requirement and mechanic; the paired
read-only 950 cache for every identity. No id below was guessed; each one was decoded by probe and
is SHA-256 pinned in `resources/native950/hunter-fourthpass-950.properties` (467 lines, 226 pins)
and re-hashed at startup by `Native950HunterAssets.verifyAll()`.

## 1. What this pass added

Before this pass exactly **one** Hunter method was reachable from the native client: net-and-jar
catching of butterflies and implings. The 910 `TrapAction` / `HunterTrapNPC` pair was dead code —
object clicks arrive through `Native950Interactions`, and native NPCs are plain `NPC`s ticked by
`processNative950Movement()`, never by `processNPC()`, so no native creature could ever trip a trap.

Reachable now, all through the existing router and the real 950 menus:

| Method | Levels | Route |
|---|---|---|
| Bird snaring | 1–39 | backpack `Lay` on item `10006` |
| Box trapping | 27–97 | backpack `Lay` on item `10008` |
| Deadfall trapping | 23–51 | `Set-trap` on `Boulder` `19205` / `28935` |
| Net trapping | 29–67 | `Set-trap` on `Young tree` `19652/19663/19671/19679/28564/114091` |
| Falconry | 43–69 | the NPC's own `Catch` option on `5098/5099/5100` |
| Barehanded butterflies | 80–95 | the butterfly's `Catch` option with no net wielded |

Together with the existing netting (15–45) and implings this gives a continuous native Hunter
route from level 1 to 97.

### New files (owned by this skill)

* `game/com/rs/game/player/client/Native950HunterTraps.java` — the trap system: `Lay`/`Set-trap`,
  the level gates, the trap-count cap, materials and bait, the per-tick creature/trap interaction
  called from `Native950World.worldTick()`, the `Check`/`Dismantle`/`Investigate`/`Reset`/`Rebuild`
  routing, trap lifetime and `verifyCacheBindings()`.
* `game/com/rs/game/player/client/Native950HunterCreatures.java` — the table loader and the
  identity gate (`supported`, `checkable`, `clearable`, `maximumTraps`).
* `game/com/rs/game/player/client/Native950HunterAssets.java` — the pin loader/verifier
  (`item` 19/8, `npc` 18/7, `object` 16/8, `sequence` 20/7), mirroring `Native950ThievingHunterAssets`.
* `game/com/rs/game/player/client/Native950Falconry.java` — falconry.
* `game/com/rs/game/player/client/Native950Barehanded.java` — barehanded butterfly catching.
* `game/com/rs/game/player/client/Native950HunterTrapsAcceptance.java` — the new acceptance program.
* `resources/native950/hunter-creatures-950.tsv` — 33 creature rows.
* `resources/native950/hunter-traps-950.tsv` — 10 trap definitions.
* `resources/native950/hunter-fourthpass-950.properties` — the new pins (never touches
  `thieving-hunter-assets-950.properties` or `impling-assets-950.properties`).
* `tests/modern947/Native950HunterTablesTest.java` — the pure-table regression.
* `tools/Native950HunterMorphProbe.java`, `tools/Native950HunterIdentityProbe.java`,
  `tools/Native950Hunter{AuditProbe2,WorldScan,OptionScan,RegionDump,TileBox}.java` — probes.

### Shared files touched (one line or one branch each, no reformatting)

| File | Edit |
|---|---|
| `Native950Interactions.java` | `|| Native950HunterTraps.handles(object,option)` in `skillOption`; one `else if` in the skill dispatch; one `"Lay"` branch in `backpack` beside the existing `"Loot"`/`"Release"` branches |
| `Native950World.java` | one `Native950HunterTraps.tick(npcs);` line in `worldTick()`; `respawnCapturedButterfly` also accepts a Hunter creature; a two-line `respawnCapturedCreature` alias |
| `Native950SkillNpcPopulation.java` | trap creatures added to `candidate`; the Hunter branch of `verified` moved **above** the `id>=18150` wisp rule (see §4) |
| `Native950Hunter.java` | falconry and barehanded chained into `start`/`isCatchable`; the new verifiers chained into `verifyCacheBindings` |
| `Native950DevelopmentCommands.java` | `;;nxt hunter` and `;;nxt falconry` cases plus the help line |
| `Native950WorldAcceptance.java` | 52 rows added to the independent `SKILL_SPECIES` fixture and its two totals (see §6) |
| `content/.../hunter/TrapAction.java` | the wiki/identity corrections of §3 |

**Persistence: unchanged.** No `Native950SkillProgress` bytes were added and no save format changed.
Laid traps are world-thread state only; retail traps do not survive a logout either, so the register
drops a trap when its owner leaves.

## 2. Values, with the wiki page and the cache evidence for each

All 33 creature rows live in `resources/native950/hunter-creatures-950.tsv` with the wiki page named
per block; the trap morphs live in `resources/native950/hunter-traps-950.tsv`. Highlights:

### Bird snaring — `Bird snare`, `Template:Bird Snare Table`

| Creature | Level | XP | 950 NPC | caught morph |
|---|---|---|---|---|
| Crimson swift | 1 | 22 | 5073 | `19180 Bird snare [Check]` |
| Golden warbler | 5 | 41 | 5075 | `19184` |
| Copper longtail | 9 | 55 | 5076 | `19186` |
| Cerulean twitch | 11 | 61 | 5074 | `19182` |
| Tropical wagtail | 19 | 100 | 5072 | `19178` |
| Wimpy bird | 39 | 167 | 7031 | `28930` |

**XP-era decision.** The five bird values changed on 16 February 2026 (the "Early-Game Rebalance":
crimson swift 20→22, golden warbler 39→41, copper longtail 34→55, cerulean twitch 56→61, tropical
wagtail 170→100). The 2024-era values that shipped with revision 950 were **20/39/34/56/170**. This
pass uses the **current wiki values**, because the brief makes the modern RS3 wiki the source of
truth for mechanics, Hunter XP is not stored anywhere in the cache (so the cache cannot settle it),
and every other creature row in the table is a current wiki value — mixing the two eras would make
the table internally inconsistent. The decision and the older numbers are recorded in the header of
`hunter-creatures-950.tsv` so a later pass can flip the five values in one place.

### Box trapping — `Box trap`, `Template:Box Trap Table`, each creature's own page

Ferret 27/115.2, gecko 27/100 (Summoning 10), raccoon 27/100 (Summoning 80), monkey 27/100
(Summoning 95, banana `1964` required), cobalt skillchompa 27/121, viridian 46/176, chinchompa
53/198.4, carnivorous chinchompa 63/230.5, pawya 66/400 (papaya `5972` required), azure 68/199,
grenwall 77/726 (raw pawya meat `12535` required), crimson 89/309, crystal 97/410.
Laid `19187`, failed `19192 [Rebuild, ·, Dismantle]`, one `Shaking box [Check]` morph per creature
(`19189/19190/19191/28925/91230-91233/28557/28558/28928/28929/97413`).

**Summoning-pet creature ids (verify-stage correction).** The gecko, monkey and squirrel rows
originally carried the 910 `TrapAction` id lists, which are not the id lists the wiki publishes.
They now carry each creature's own wiki id list, every one of which decodes under the expected
name in `dumps/npcs.txt` and whose spawn rows sit on the coordinates of that page's own NPC map:

| Row | Was | Now | Wiki page |
|---|---|---|---|
| Gecko | `7289,7290,7292` (three adult `Gecko`) | `6917,7285,7286,7287,7288` (five `Baby gecko`, 21 spawn rows) **plus** the three adults | `Baby gecko (Hunter)` — "Adult geckos can also be found and caught" |
| Monkey | `6944,7228` (10 spawn rows) | `6944,7228,7229,7230,7231,7232,7233,7234,7235,7236` (50 spawn rows) | `Baby monkey (Hunter)` |
| Baby squirrel | `3283` `Squirrel` — **zero spawn rows anywhere**, so the row was dead | `6921,7309,7310,7311,7312` (10 spawn rows near Gunnarsgrunn) | `Baby squirrel (Hunter)` |

`Baby raccoon` `6997/7275/7276` was already the wiki's own list and is unchanged. The 18 new ids
are SHA-256 pinned in `hunter-fourthpass-950.properties` alongside the rest.

**Multi-catch** is per creature, from each creature's own "Guaranteed minimum 2 at level N Agility"
note: chinchompa 70, carnivorous chinchompa 77, cobalt skillchompa 42, viridian 64, azure 81,
crimson 94, crystal 99. The earlier draft used 42 for every skillchompa; that was wrong and is fixed.
"No additional experience is given for capturing multiple skillchompas" (`Azure skillchompa (Hunter)`)
— the XP is paid once.

### Deadfall trapping — `Deadfall trapping`

Wild kebbit 23/128, barb-tailed 33/93, prickly 37/155, diseased 48/200, sabre-toothed 51/200.
"You will need a knife such as the one in the tool belt, and any log (lower level logs will be used
first) in your inventory… You can only set one deadfall trap at a time." All four rules are
implemented: the tool belt satisfies the knife, the lowest-level held log is spent, and
`Trap.DEADFALL.single()` caps the player at one.

### Net trapping — `Net trapping`

Green salamander 29/76, squirrel 29/29 (Summoning 60, nuts `12130` required), orange salamander
47/204, penguin 50/250, red salamander 59/224, black salamander 67/517.
"With level 29 Hunter, a rope and small fishing net in the inventory (**the tool belt doesn't
count**)" — implemented literally: `Native950Toolbelt.has` is deliberately **not** consulted for
`954`/`303`, and the acceptance proves a belt-only small net is refused. On a check the rope and net
come back, per "your small fishing net and rope will appear on the ground, which you must pick up".

### Falconry — `Falconry`

Spotted kebbit 43/42, dark kebbit 57/99, dashing kebbit 69/156, on `5098/5099/5100`, which already
spawn and already publish a literal `Catch` in menu slot 1. The falconer's glove `10024` decodes with
`equipSlot=3` (weapon) in 950, so "you need both hands free" is enforced as "the glove is in the
weapon slot and the shield slot is empty".

### Barehanded butterflies — `Butterfly netting#Barehanded`

Ruby harvest 80 Hunter / 75 Agility → 276 + 50, sapphire glacialis 85/80 → 318 + 70, snowy knight
90/85 → 355 + 100, black warlock 95/90 → 475 + 125. The 2013 patch note "You will now try and catch
a butterfly with your hands if you have your butterfly net sheathed" settles the selection rule: a
qualified player with no net in the weapon slot takes this path, a netted one keeps the existing
`Native950Hunter.CatchAction`. No jar is used and no item is produced.

### Bait

The full `Template:Box Trap Table` / per-creature bait set is in column 8 of the TSV
(`2132` raw meat, `1964` banana, `9994` spicy tomato, `9996` spicy minced meat, `5972` papaya,
`12535` raw pawya meat, `10138` raw rainbow fish, `6006` barley, `12574` fever grass, `12580`
smouldering tansymum, `341` raw cod, `12130` nuts, `10142`–`10145` herb tars). Column 9 marks the
four creatures the wiki calls impossible without bait (monkey, pawya, grenwall, squirrel).

Bait timing follows `Box trap`: **"The bait disappears after each successful trap."** The trap
records what it was baited with when it was laid and spends exactly one bait out of the owner's
backpack only when the catch succeeds — so a trap that catches nothing costs no bait. The earlier
draft consumed the bait at lay time; that contradicted the wiki and was changed.

## 3. Inaccuracies fixed in the 910 tables (`content/.../hunter/TrapAction.java`)

Audit §2.1/§2.2. These rows are only reachable through the legacy path, but they were carrying Old
School numbers and three wrong 950 identities, so they were corrected in place (values only; no
surrounding code was reformatted).

| Row | Was | Now | Wiki page |
|---|---|---|---|
| Crimson swift | 1, 34 | 1, **22** | `Crimson swift` |
| Golden warbler | 5, 48 | 5, **41** | `Golden warbler` |
| Copper longtail | 9, 61 | 9, **55** | `Copper longtail` |
| Cerulean twitch | 11, 64.5 | 11, **61** | `Cerulean twitch` |
| Tropical wagtail | 19, 95.8 | 19, **100** | `Tropical wagtail` |
| Barb-tailed kebbit | 33, 168 | 33, **93** | `Barb-tailed kebbit` |
| Prickly kebbit | 37, 204 | 37, **155** | `Prickly kebbit` |
| Diseased kebbit | **44**, 200 | **48**, 200 | `Diseased kebbit` |
| Ferret | 27, 115 | 27, **115.2** | `Ferret (Hunter)` |
| Red chinchompa | 63, 265 | 63, **230.5** | `Carnivorous chinchompa` |
| Grenwall | 77, 1100 | 77, **726** | `Grenwall` |
| Cobalt / viridian / azure / crimson / crystal skillchompa | 80.7 / 119 / 178 / 382 / 476 | **121 / 176 / 199 / 309 / 410** | each `… skillchompa (Hunter)` |
| Common/igneous/cannibal/aquatic/amphibious/carrion/draconic jadinko | 350/465/475/475/485/505/525 | **200/500/510/570/450/635/554** | each jadinko page |
| Saradomin / Guthix / Zamorak jadinko | 600 | **453** | each page |

Identity corrections, each verified in `dumps/npcs.txt` and by probe:

* `DRACONIC_JADINKO` npc `13796` → **`13131`** (`13796` is the **Carrion jadinko** in 950); the
  `Traps.MARASAMAW_FAILS` key was rekeyed to match.
* `GECKO` ids `{7289,7290,7291,7292}` → **`{7289,7290,7292}`** (`7291` is a **Wolf**, combat level 35).
* `MONKEY` box object `28557` → **`28925`** — `28557` is the grey chinchompa's shaking box, and
  sharing it made `TrapAction.isTrap` resolve monkeys to chinchompas first.
* `CARRION_JADINKO` and `GUTHIX_JADINKO` ids arrays padded from length 3 to 4, so
  `sendTrapAction`'s `ids[3]` read no longer skips the reward path.
* `getTrapsCount(player,is_item) == maxAmount` → `>=`, so a player who drops below the cap (an
  expired perk) cannot keep laying.

## 4. A real bug found while wiring the population

`Native950SkillNpcPopulation.verified` tested `if (id >= 18150) return definition.hasOption("Harvest")
&& …` **before** the Hunter branch. The five skillchompas are `19440`–`19443` and `24807`, all above
that threshold, so every one of their 90 spawn rows was refused as a failed divination wisp and the
whole 27→97 skillchompa route was silent. Moving the Hunter branch above that line (two lines moved,
nothing else changed) makes 89 of those 90 rows live; the remaining one is a blocked floor tile.

## 5. Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile hunter                                   # exit 0, zero errors
bash temp/skills4/check-eol.sh hunter               # "0 normalised file(s) found" before every commit

s4_run hunter com.rs.game.player.client.Native950HunterTrapsAcceptance
  PASS: 33 creature rows and 10 trap definitions verified against the 950 cache; wiki trap-count and lay-level tables
  PASS: bird snaring - Lay routing, level-1 cap of two, catch morph, exact 22 XP, rewards, reset, dismantle, full-backpack refusal and cancellation
  PASS: box trapping - Hunter 27 gate, Summoning gates, bait recorded on lay and spent only on a catch, rebuild, exact 115.2 XP, catch-chance curve and Agility multi-catch
  PASS: deadfall trapping - Set-trap routing, knife and lowest-log rule, single trap, exact 128 XP, claws and bones, and boulder recovery after a menu-less collapse
  PASS: net trapping - young-tree Set-trap, backpack-only rope and net, exact 204 XP, salamander reward and returned materials
  PASS: world tick - only qualified adjacent creatures spring a trap, the level gate holds inside the tick, out-of-range creatures are ignored and traps collapse on their lifetime
  PASS: falconry - glove in the weapon slot, both-hands-free rule, 43/57/69 gates, exact 42 XP, fur and bones, respawn and controller veto
  PASS: barehanded butterfly catching - net-sheathed selection, 80 Hunter and 75 Agility gates, 276 Hunter and 50 Agility XP, no jar and no item
  (run three times back to back; 9 PASS lines every time)

s4_run hunter com.rs.game.player.client.Native950ThievingHunterAcceptance   # PASS (2 lines)
s4_run hunter com.rs.game.player.client.Native950ImplingsAcceptance         # PASS
s4_run hunter com.rs.game.player.client.Native950NpcSkillsAcceptance        # PASS (16 lines)
s4_run hunter com.rs.game.player.client.Native950WorldAcceptance            # PASS (11 lines)
s4_run hunter com.rs.game.player.client.Native950DiagnosticSpawnsAcceptance # PASS

s4_test hunter Native950HunterTablesTest Native950ImplingsTest Native950ThievingHunterTest
  OK (19 tests)
```

Re-run at the verify stage after the creature-id correction of §2, with the same results:
`s4_compile hunter` exit 0; HunterTraps 9 PASS, ThievingHunter 2, Implings 1, NpcSkills 16
(now 741 source rows in 66 regions, 711 clear spawns, 78 species), World 11, DiagnosticSpawns 6;
`OK (19 tests)`; `check-eol.sh hunter` "0 rewritten file(s) found".

Every XP assertion in the acceptance compares the committed experience to
`wiki base value × the account's own rate`, measured once from `Skills.addXp`: the skill only ever
hands `addXp` the wiki base value and `Skills` remains the sole owner of the rate.

The acceptance never opens a listener, authenticates or writes an account file. It lays its traps on
tiles of the real Feldip map that carry no scenery in the trap's floor slot, and spawns its anchors
and creatures as diagnostic objects/NPCs that it removes again in `close()`.

## 6. Change to a shared acceptance fixture

`Native950WorldAcceptance` holds an independent per-species census of `data/npcs/spawns.json` that
must equal the live outside-scope roster exactly. Admitting the Hunter creatures changes that roster,
so 52 rows were appended to `SKILL_SPECIES` (`{npc id, all source rows, rows inside the scope,
admitted rows outside it}`), `extraSafe` went `179 → 710` and the two summary lines were renumbered
`37 → 89` species. Every "all source rows" number matches the independent per-creature spawn census
in `reports/hunter-audit.md` §5, which was counted from the same file during the audit stage by a
different probe — e.g. crimson swift 48, barb-tailed kebbit 42, carnivorous chinchompa 42, grenwall
23, cobalt skillchompa 18. 531 Hunter creatures are now live outside the scope.

The fixture is an exact census, not a relaxed bound: `auditSkillSource()` still requires that the
set of `candidate` ids appearing in `data/npcs/spawns.json` equals the fixture's id set exactly and
that each species' total and in-scope row counts match, and `checkSpawns()` still requires the live
outside-scope roster to equal the fixture species-for-species. Only the expected numbers moved.

## 7. Approximations, stated plainly

Nothing below is a wiki value. Each is a deliberate local choice.

1. **Catch success formula.** The wiki publishes no catch formula for any Hunter method — only the
   modifiers (hunter's outfit +5 %/+7 %, camouflage, bait, torch smoking, Hunter potion). The 910
   curve's shape is kept: `clamp(5, 90, 35 + max(0, level − required) × 2)`, and the one published
   modifier rides on top of it — preferred bait raises the capture rate by 30 % (`Cobalt skillchompa
   (Hunter)`), clamped to 95. Falconry uses the same curve with no bait term; barehanded uses it with
   the 910 bare-hands term (+5, against a net's +10 and a magic net's +15). Pinned by
   `Native950HunterTablesTest.declaredCatchChanceCurve` so it cannot drift silently.
2. **Trap spring rate — invented, and deliberately simplified.** The wiki gives no rate. The 910
   `HunterTrapNPC` rolled 1-in-25 per tick within 4 tiles. This pass does **not** carry that over:
   a creature the owner is qualified for springs the trap when it is on the trap's tile or one of its
   eight neighbours (`SPRING_RADIUS = 1`), which needs no invented probability and no invented range.
   Retail's "just because the animal walks under the trap doesn't mean it has been caught. It must go
   through the animation of entering the trap first" (`Box trap`) is represented by the success roll
   above, not by a separate entry animation.
3. **Trap lifetime — invented number, real mechanic.** `Box trap`: "After a certain amount of time, a
   box trap will collapse… The captured creature will be lost if this happens." The wiki never says
   how long, so `LIFETIME_TICKS = 500` (five minutes) is carried over from the 910
   `OwnedObjectManager` lifetime. A collapsed trap sends the wiki's own message ("The … that you laid
   has collapsed.") and, unlike retail, leaves nothing to pick up — the trap item is lost with it.
4. **Failed anchored traps revert to their anchor.** Objects `19219` and `28938` — the two collapsed
   deadfall morphs — carry **no menu at all** in 950 (probe `tools/Native950HunterIdentityProbe.java`),
   so morphing to them would strand the player's single deadfall for five minutes. A failed trap
   morphs to its failed object only when that object still publishes `Reset`/`Rebuild`/`Dismantle`
   (`Native950HunterCreatures.clearable`); otherwise the anchor comes straight back. Bird snares
   (`19174 [Reset, ·, Dismantle]`), box traps (`19192 [Rebuild, ·, Dismantle]`) and net traps
   (`19656/19669/19677/28562/114089 [Dismantle]`) are unaffected.
5. **Multi-catch below the guarantee level.** "There is a chance of catching multiple in a single
   trap, up to a maximum of six, with higher levels of Agility giving a better chance", guaranteed at
   the creature's own level. No curve is published, so the chance is scaled linearly to the guarantee
   level (`roll(guarantee) < agility`), and the size is a flat 2–6 as the drop tables say.
6. **Impling jar break chance 25 %** and **butterfly respawn 30 ticks** are unchanged from the
   earlier passes and remain invented: the wiki publishes neither (checked on `Impling`,
   `Impling jar`, `Impling netting` and `Butterfly netting`). Trap creatures reuse the impling
   figure of 100 ticks for their respawn, also invented. One correction to that statement: for
   falconry the wiki *does* publish a figure — "The kebbits respawn about 5 seconds after the
   falcon is retrieved" (`Falconry`), roughly 8 ticks. This port still uses 100 ticks for them, so
   that one number is a deliberate deviation from a published value rather than an invention.
7. **Two net-trap anchors borrow a Check morph.** `19679` and `28564` have no `Net trap [Check]`
   morph of their own in 950 (`19682`–`19685` are nameless and `28560` is a Water Trough), so they
   reuse the `19652` set's `19654`. Every id used is still a real, pinned 950 `Net trap` definition.
8. **Deadfall kebbit morphs are not per creature.** `19215`–`19218` are all `Boulder [Check]`; the
   cache does not say which belongs to which kebbit, so one morph per anchor set is used.
9. **Falconry resolves in one step.** Retail swaps the glove to `10023` while the bird is out and
   collects the kill from a `Gyr Falcon [Retrieve]` (`5094`–`5096`, all present and pinned). The
   native NPC layer does not bind `setNextNPCTransformation`, so a caught kebbit cannot become a Gyr
   Falcon; the catch resolves in one step with the same gates, rewards and XP. Matthias's 500 gp
   falcon rental is not implemented — the glove is granted by `;;nxt falconry` instead.
10. **Barehanded extras not reproduced:** the small crystal triskelion part, and the ring of
    metamorphosis double-experience chance.
11. **Trap ownership is per `Player` object and is not saved.** Another player may `Investigate` a
    trap and is told it belongs to somebody else; only the owner can check, reset or dismantle it.
    Retail lets a passer-by steal an abandoned trap; this port does not.
12. **Bait is charged at lay time from what the player is carrying** — the highest-level creature of
    that trap kind the player qualifies for decides which bait the trap is set with. Retail lets the
    player use a bait item on an already-laid trap; that interaction is not bound.
13. **Smouldering scents are treated as ordinary backpack bait.** `12580` (wimpy bird) is optional
    bait here; retail burns the scent from the equipment slot.
14. **One per-creature bait exception is not reproduced.** `Grenwall` says "The bait will be
    consumed on a failed catch; however, there is a chance that you may receive it back on a
    successful catch", the opposite of the general `Box trap` rule this port implements for every
    creature ("The bait disappears after each successful trap"). Grenwalls therefore keep their
    bait on a failure here.
15. **No quest gate on the wimpy bird.** `Wimpy bird` requires the quest *As a First Resort* (itself
    48 Hunter) as well as 39 Hunter; only the 39 is enforced, because the quest is not ported.

## 8. Remaining gaps

Audit items deliberately not built, with the blocker restated:

| Audit item | Status |
|---|---|
| C1 **Pitfall trapping** (larupia 31, graahk 41, kyatt 55) | Still unreachable. A full scan of 10,332 regions finds zero placements of `19227 Pit`/`19228 Spiked pit`/any `Collapsed trap`, and the Feldip hotspots exist only as unnamed, option-less type-22 decor pairs (`19292/19293`, `19308/19309`, `19324/19325`). Building one needs a hand-authored hotspot tile list and an invented interaction. This is the single biggest genuinely unreachable ordinary method. |
| C2 **Whirligigs** (16–90, the modern main route) | NPCs `28727`–`28732`, shells `52795`–`52800` and all five flower baits decode, but no whirligig has a spawn row and the Het's Oasis pages carry no `LocLine` coordinates, so positions would have to be invented. Reachable only through `;;npc`. |
| B10 **Rabbit snaring** (white rabbit 27, jackalope 32) | Not built. Item `10031`, objects `19333/19334/19335`, `Rabbit burrow 19337 [Flush]` ×30 and `Jackalope burrow 136978 [Flush]` ×16 all decode; it needs the teasing stick `10029` flush loop and its own trap-count table. Medium priority, deferred for time. |
| B11 **Tracking** (polar kebbit 1 … razor-backed 49) | Not built. An object-only method (burrow `Inspect` → 4–5 scenery `Search` steps → noose wand `10150`); all objects decode and no NPC spawns are needed. Medium priority, deferred for time. |
| B13 **Five missing implings** (pirate 76, ghost 68, divine 79, zombie 87, crystal 95) | Not built: adding rows to the 910 `FlyingEntities` enum also needs their jars and loot pinned, and the impling pin file belongs to an earlier pass. |
| B15 marasamaw/jadinkos, B16 magic boxes, B19 clockwork box, B20 tortles, B21 charm sprites, B22 plover birds, B24 potions, B25 outfits, B26 torch smoking | Not built (all low priority in the audit). Ids are decoded and listed in `reports/hunter-audit.md`. |
| C3–C11 Big Game Hunter, birdhouses, Puro-Puro, Daemonheim, Big Chinchompa, scarabs, kami, protean traps, skilling contracts, Anachronia, fungal spores, snow impling | Flagged as out of reach, not built, exactly as the audit specifies. |
| **Three `Template:Box Trap Table` creatures have no row at all** | Baby platypus 48 / 205 xp (Summoning 10, equipped `smouldering lavender` required), polar kebbit 70 / 300 xp and volatile chinchompa 73 / 270 xp. All three decode in 950 (`Baby platypus` `7024`–`7026`, `Polar kebbit` `15749`, `Volatile chinchompa` `32722`/`32765`) but none of them has a single spawn row in `data/npcs/spawns.json`, and retail reaches the last two only through a private hunter-area portal and Havenhythe. The platypus additionally needs the equipped-scent bait mechanic of §7.13. Not built; stated here so the box-trap table's incompleteness is not silent. |
| Penguin's other two routes | `Penguin (Hunter)` gives four routes — tracking 45 / 250 xp, net trap 50 / 250, deadfall 51 / 210, box trap 56 / 150. Only the net-trap row is implemented; the deadfall and box-trap rows are not. Moot in practice: no penguin NPC id has a spawn row (see below). |
| Missing spawns | Red salamander `5115`, green salamander `5117`, yellow salamander `26576` and penguins `5428`–`5430` have table rows but **no spawn row anywhere in `data/npcs/spawns.json`**, so their creatures are reachable only through `;;npc`. Their wiki pages carry no `LocLine` block, so no tiles were invented. Yellow salamander (86) has no row at all for the same reason. (The squirrel and platypus previously listed here were a mis-identification: the squirrel's real ids do have spawn rows — see §2 — and the platypus never had a table row.) |

## 9. Test routes

* `;;nxt hunter` — supplies a bird snare and a box trap and moves to the Piscatoris Hunter area
  (`2318,3561,0`): boulders for deadfalls, ferrets, chinchompas, copper longtails.
* `;;nxt falconry` — supplies a falconer's glove and moves to `2375,3607,0` beside Matthias and the
  spotted/dark/dashing kebbits.
* `;;npc <id>` still reaches every creature in the tables, including the ones with no world spawn.
* `;;item 10006` / `;;item 10008` put a trap in the backpack anywhere.

Other verified anchors from the world scan, for manual testing: Feldip boulder `2576,2925,0`,
Rellekka boulder `2715,3765,0`, Uzer young tree `3407,3088,0`, Canifis young tree `2463,3251,0`.

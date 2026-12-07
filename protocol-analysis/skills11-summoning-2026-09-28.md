# SKILLS11 - Summoning wiki pass (28 Sep 2026)

Branch `q/summoning` (worktree `temp/skills11/wt/summoning`), base `9158f99`. Everything is committed. The RS3 wiki was
the reference throughout. Every value in the code cites its wiki page.

## Summary
- **Special moves.** Before this pass 12 of the 75 surface scrolls did something (10 non-combat moves plus the
  iron/steel titan strikes). Now 38 do: 26 non-combat moves and 12 combat strikes. The other 37 still refuse without
  using the scroll, and each one has a written reason in `resources/native950/summoning-specials-wiki-950.tsv`.
- **Costs and XP.** Every scroll's point cost and "using" XP were checked against the scroll's own wiki page
  ("Casting the special move gives X experience and costs Y special move points"). The cache agrees on 73 of 75.
  The other 2 now use the wiki value:
  - Muspah scroll (Siphon Self): 6 (cache param 396 = 20).
  - Reborn phoenix's "Rise from the ashes scroll" 34834: 12. The cache has no param 396, and the wiki redirects this
    scroll to Phoenix scroll (Rise From the Ashes).
  - Note: the wiki's own list pages (Special moves, Summoning scrolls) disagree with the scroll pages in places (for
    example terrorbird 0.8 vs 0.5, lurker 1.9 vs 1.2). I followed the scroll pages, which also match the cache.
- **Passives.** One central table, `Native950FamiliarPassives`, now covers invisible Hunter levels, Mining damage,
  holy scarab prayer drain, the void spinner heal and the void shifter emergency teleport.
- **Foragers.** 15 familiars (21 pouches, counting the 7 cockatrice variants) now gather into their 30 carrying slots,
  and you take the items out with Withdraw.
- **Storage rules** now follow the wiki:
  - Foragers take nothing from the player.
  - Abyssal familiars carry essence only.
  - The jackalope carries soils only.
  - The nightmare muspah carries divination memories and energy only.
- **Summoning cape.** Pikkupstix sells it with the hood for 99,000, and the master cape for 120,000. The perk (2% chance
  to save a charm) works while the cape is worn.
- **Brief items already done on master (nothing to do):**
  - All 91 surface familiars summon, including jackalope, holy scarab, reborn phoenix and the three demons. Audit M-5 was
    fixed earlier.
  - The bank familiar tab and withdraw-to-familiar already exist (`Native950BankUiPass2Acceptance`).

## Implemented (with wiki source)
### Non-combat special moves (`Native950FamiliarSpecialMoves`, registered in `Native950FamiliarSpecials.moves()`)
| scroll | move | wiki effect implemented | cost / XP (wiki) |
|---|---|---|---|
| 12426 | Thieving Fingers (magpie) | +2 visible Thieving | 12 / 0.9 |
| 12431 | Unburden (bull ant) | restores run energy by half the Agility level | 12 / 0.6 |
| 12433 | Insane Ferocity (honey badger) | +25% Attack and Strength, -50% Defence; "Your honey badger is already enraged!" for about 7 min | 12 / 1.6 |
| 12430 | Cheese Feast (albino rat) | 4 cheese into the rat's inventory | 6 / 2.3 |
| 12423 | Fruitfall (fruit bat) | 0-8 fruit on the tiles around you (average 2); papaya first, then lemon, lime, banana, pineapple, orange | 6 / 1.4 |
| 12424 | Fish Rain (ibis) | the wiki's exact procedure: 8 tiles, random(100)<19, bass first, then stat_random mackerel/mackerel/cod(23+)/shrimp; refused in a house | 12 / 1.1 |
| 12422 | Herbcall (macaw) | a grimy herb at the macaw (guam, marrentill, tarromin, harralander, avantoe, ranarr); about 1 minute between casts, kept between pouches | 12 / 0.8 |
| 52827 | Bone Conjure (holy scarab) | wiki Bucket drop table (20 bones x/33,611, monkey skull 1/3,000) into the backpack, or dropped if it is full | 15 / 6.4 |
| 12444 | Blood Drain (bloated leech) | restores reduced stats by 5%, cures poison, 100 LP damage | 6 / 2.4 |
| 12824 | Titan's Constitution (fire/moss/ice titan) | Defence +4+10%, heals 6% and can overheal by 6% | 20 / 7.9 |
| 12443 | Call to Arms (4 void familiars) | teleport to the Void Knights' Outpost | 3 / 0.7 |
| 31332 | Siphon Self (nightmare muspah) | elder energy 1-10 always; the highest energy for your Divination level 5-25; the next two 1-10 | 6 (wiki; cache 20) / 1.6 |
| 36063 | Mammoth Feast (pack mammoth) | eats one food the mammoth carries and heals you by it; the wiki's chat message | 20 / 5 |
| 12438 | Swallow Whole (bunyip) | eat a raw fish for its cooked heal if your base Cooking level could cook it | 3 / 1.4 |
| 12436 | Ophidian Incubation (spirit cobra) | the wiki's 7-row egg to cockatrice-variant table | 3 / 3.1 |
| 12435 | Winter Storage (pack yak) | banks one backpack item (one per scroll for stacks); cannot bank its own scroll | 12 / 4.8 |

The last three can also be cast by using the scroll on a backpack item, in either order. This is a new item-on-item
hook. Used on the familiar, Swallow Whole and Ophidian Incubation pick the first eligible item, and Winter Storage asks
you to pick an item.

### Combat special moves (`Native950FamiliarCombat.STRIKES`, only for familiars that already have a verified combat profile)
Each is one hit capped at the wiki maximum, using the familiar's accuracy roll. It goes through
`Native950MeleeCombat.familiarStrike`, and a landed Bull Rush or Electric Lash stuns.

| Move | Scroll | Max hit | Style |
|---|---|---|---|
| Dreadfowl Strike | 12445 | 51 LP | magic |
| Electric Lash | 12460 | cache damage | magic, stuns |
| Pester | 12838 | cache damage | melee |
| Bronze Bull Rush | 12461 | 800 LP (wiki; the cache would give 475) | ranged |
| Iron Bull Rush | 12462 | cache damage (the wiki page prints no number) | ranged |
| Steel Bull Rush | 12463 | 734 LP | ranged |
| Mithril Bull Rush | 12464 | 864 LP | ranged |
| Adamant Bull Rush | 12465 | 993 LP | ranged |
| Rune Bull Rush | 12466 | 1,123 LP | ranged |
| Ring of Fire | 34146 | cache damage | magic, primary target only |

For steel, mithril, adamant and rune the wiki maximum equals the familiar's cache damage.

### Passives (`Native950FamiliarPassives`, source: Summoning familiars "Boost"/"Other ability" + familiar pages)
- Invisible Hunter levels add to the catch chance only, never to level requirements:
  - spirit graahk, kyatt and larupia +5
  - arctic bear +7
  - wolpertinger +5
- Mining damage per swing (the formula is `Mining + floor(Str/10) + roll + ...`):
  - desert wyrm +1
  - void ravager +3 damage and +1 level
  - obsidian golem +7
  - lava titan +10
- Holy scarab: "Slows Prayer drain by 50%" (the drain interval is doubled).
- Void spinner: heals 10 LP every 15 seconds.
- Void shifter: teleports you to the outpost when your LP drops below 10%.
- Already handled by the owning skill classes and left unchanged (listed in the table for the audit):
  - beaver Woodcutting +2
  - crab, ibis and lobster Fishing
  - magpie Thieving +3%
  - giant ent and wolpertinger harvest
  - pyrelord and forge regent tinderbox and +10 XP per log
  - reborn phoenix 7% double burn
  - bunyip heal
- Firemaking invisible levels (pyrelord 3, forge regent 4, phoenix 6, lava titan 10, reborn phoenix 12) are recorded,
  but nothing applies them: Firemaking here has no success roll.

### Foragers (`Native950FamiliarForaging`, source: [[Forager]] table + each familiar page)
| Familiar | Gathers | Wiki detail used |
|---|---|---|
| spirit spider | red spiders' eggs | |
| granite crab | cod, pike, seaweed, oyster | only while fishing; 5.5 Fishing XP per cod or pike |
| beaver | logs up to yew; plank and oak plank | |
| void ravager | clay, iron, silver, coal, gold, mithril ore | |
| macaw | 6 grimy herbs | "rarely more than 1 herb per pouch" |
| evil turnip | 2/3 evil turnip | "infrequent" |
| 7 spirit cockatrice variants | cockatrice eggs | |
| magpie | sapphire to diamond uncut gems and rings; recoil, forging and life rings | |
| ibis | raw tuna, raw swordfish | only while fishing; 10 XP per swordfish |
| stranger plant | strange fruit | |
| fruit bat | strawberry, watermelon, pineapple, papaya, coconut, and strawberry and watermelon seeds | |
| granite lobster | raw swordfish, raw shark | only while fishing; 10 / 11 XP |
| giant ent | oak logs | |
| compost mound | compost 90%, supercompost 10% | |

### Summoning cape (`Native950SummoningCape`)
- Pikkupstix (NPC 6970/6988) Trade list:
  - "Buy Summoning cape and hood (99,000 coins)" at 99. You get cape 12169, or trimmed 12170 if you have more than one
    level 99, plus hood 12171.
  - "Buy Summoning master cape (120,000 coins)" (31292) when its cache wear requirement (120) is met from XP.
- Perk: while a family cape is worn (12169, 12170, 12524, 31292, 34296, 34297), there is a 2% chance per pouch infusion
  to get the charm back. Binding contracts are excluded.

## Ids used (all checked by name in `dumps/items.txt`)
- Cheese 1985.
- Fruit: papaya 5972, lemon 2102, lime 2120, banana 1963, pineapple 2114, orange 2108.
- Fish: raw shrimps 317, bass 363, cod 341, mackerel 353, pike 349, tuna 359, swordfish 371, shark 383.
- Grimy herbs: guam 199, marrentill 201, tarromin 203, harralander 205, ranarr 207, avantoe 211.
- Energy: elder 31312, pale..incandescent 29313..29324.
- Eggs:
  - inputs: egg 1944, bird's egg red 5076 / blue 5077 / green 5078 (infobox ids), raven 11964, penguin 12483, vulture 11965
  - cockatrice variants: 12109, 12111, 12113, 12115, 12117, 12119, 12121
- Bones: 526, 3125, 4812, 530, 2859, 532, 534, 536, 35010, 6812, 51858, 35008, 6729, 30209, 18830, 48075, 11338, 11337,
  10976, 10977; monkey skull 4034.
- Soils: 49517, 49519, 49521, 49523, 49525, 50696.
- Capes: 12169, 12170, 12524, 31292, 34296, 34297; hood 12171. Each cape's param 277 = 23 and its 99/120 requirement are
  checked in the acceptance.

## Retail interfaces
None newly bound. Scrolls are cast by using them on the familiar, or (targeted moves) on a backpack item. The
Follower-details panel is still unbound, as before.

## Shared-file insertions (all marked `// SKILLS11 summoning`)
| File | Change |
|---|---|
| `Native950Interactions.itemOnItem` | 1 line: targeted scroll on an item → `Native950FamiliarSpecials.useOnItem` |
| `Native950MiningBoosts.swingDamage` | adds `Native950FamiliarPassives.miningDamage(p)` |
| `Native950HunterTraps.spring` | 1 new line: `level += invisibleLevels(owner, HUNTER)` |
| `Native950Hunter` | netting catch chance: `+invisibleLevels(p, HUNTER)` inside the `catchChance(...)` level argument (same line) |
| `game/com/rs/game/player/Prayer.java` | 2 new lines after `drainInterval(...)` in `processPrayerDrain` and `resetDrainPrayer`: holy scarab interval |
| `Native950SummoningShop.choices` | 1 line: Pikkupstix cape rows |
| `Native950Summoning.start` | ProductionAction `complete` override for the cape perk |

Summoning-owned files changed: `Native950Familiars` (tick and clear hooks), `Native950FamiliarSpecials`,
`Native950FamiliarStorage` (forage/carries/takeOne, storeRefusal hook), `Native950FamiliarCombat` (STRIKES).

- **Tests changed:** `tests/modern947/Native950FamiliarCombatTest`. It asserted that Dreadfowl Strike is not offensive;
  the wiki says it is an attack, so it now asserts true, and Howl false.
- **New files:**
  - `Native950FamiliarSpecialMoves`, `Native950FamiliarPassives`, `Native950FamiliarForaging`, `Native950SummoningCape`
  - `Native950SummoningSkills11Acceptance`
  - `tests/modern947/Native950SummoningSkills11Test`
  - `resources/native950/summoning-specials-wiki-950.tsv`
- **Save tags:** none used. The 115-119 range is untouched. The move cooldowns, forage clocks and passive clocks are
  session state; carried foraged items use the existing version-5 familiar storage block.
- **Shared counters:** none changed.

## Tests
- **JUnit gate** (full build `out/summoning-full`): **OK (3196 tests)**, 345 suites. That is the baseline 3187 plus 9
  new tests.
  - `Native950SummoningSkills11Test` covers:
    - the 75-scroll wiki table: cost, XP and handling (26 moves, 12 strikes, 37 refused)
    - the 2 wiki cost overrides
    - Bull Rush and Dreadfowl maxima
    - the passives against the wiki
    - forager item lists
    - stat_random against the wiki's worked percentages
    - Bone Conjure rarity boundaries
    - the incubation table
    - cape constants
- **New acceptance** `Native950SummoningSkills11Acceptance`: **PASS**, 1040 actual-cache checks. It runs on the
  encrypted transport fixture and asserts exact wiki cost and XP per scroll.
  - It fails on master because every new move there refuses "has not been ported yet".
- **Related acceptances:** see the Gate section at the end.

## Still missing vs the wiki (not built, and why)
- **Combat scrolls of familiars with no combat profile (25 scrolls).** These familiars have no verified combat rows in
  `familiar-combat-950.tsv`:
  - Slime Spray, Fireball Assault, Sandstorm, Explode, Vampyre Touch, Evil Flames, Petrifying Gaze
  - Abyssal Drain, Dissolve, Ambush, Rending, Goad, Doomsphere, Dust Cloud, Poisonous Blast
  - Toad Bark, Arctic Blast, Rise From the Ashes (both scrolls), Crushing Claw, Mantis Strike, Inferno, Deadly Claw
  - Acorn Missile, Spike Shot, Ebon Thunder, Swamp Plague, Annihilate, Boil
  Adding the profiles is familiar-combat data work (LP, levels, animations pinned per NPC).
- **Needs engine work:**
  - Howl (NPC flee AI)
  - Venom Shot (weapon poison on player hits)
  - Famine (PvP)
  - Ring of Fire's 6 extra targets
- **Needs a cast-on-object route:** Multichop (tree), Regrowth (farming stump), Generate Compost (compost bin).
- **Other skills' systems:**
  - Dig for Soil (Archaeology soil chance)
  - Enlightenment (Hefin, memory conversion, Tears of Guthix)
  - Siphon Self's portent/sign rolls
  - Fetch Casket (the meerkat has no pouch record)
- **Passives not built:**
  - "when interacted with" visible boosts: compost mound and stranger plant Farming, geyser titan Ranged
  - wolpertinger "+5% Defence"
  - nihil and Kal'gerion accuracy/crit (combat engine)
  - hellhound damage absorb, blood reaver, ripper (Ancient Summoning familiars are not in the port)
  - waterfiend duplication
  - ghast Mort Myre effects
  - macaw herb-drop improvement
  - Firemaking invisible levels (no consumer)
- **Other gaps:**
  - Forager right-click extras: the fruit bat's Fly on Karamja, and the bunyip turning raw fish into water runes.
  - Spirit cape 20% special-cost reduction, secondary charm sources (charm sprites, spirit moths, Soul Wars), and the
    Summoning point part of summoning potion / super restore. None of these were reached in this pass.
  - Ring of charos (a) cape discount (92,000).

## Approximations (APPROX, the wiki is silent)
- Forage rates: one roll per minute with a 1-in-N chance per familiar, derived from the wiki's qualitative wording.
  Item weights are also mine; the wiki lists the items only.
- Fruitfall: 25% per free tile, which gives the wiki's average of 2 fruit over 8 tiles.
- Herbcall weights: guam 30, marrentill 25, tarromin 20, harralander 15, avantoe 5, ranarr 5.
- Timings:
  - Herbcall wait: 100 ticks ("about 1 minute").
  - Insane Ferocity lockout: 700 ticks ("about 7 minutes").
  - Stun: 3 ticks.
- Rounding:
  - Unburden rounds down.
  - Blood Drain raises each drained stat (not Constitution, Prayer or Summoning) by ceil(5% of base), and its 100 LP
    never kills.
- Siphon Self's next two energies: 50% each.
- Call to Arms arrival tile: (2652, 2655, 0), the tile the minigame teleports use at the outpost.
- Mammoth Feast refuses at full LP (the unicorn's Healing Aura already did the same).

## Things to check in-game
Use `;;summoning` (obelisk), `;;level summoning 99`, `;;item <id> <n>`.
1. Pouch then scroll on familiar:
   - magpie 12041 + 12426: Thieving goes up by 2
   - honey badger 12065 + 12433: Attack/Strength +25%, Defence halved; a second cast says "already enraged"
   - ibis 12531 + 12424 in the open: fish appear around the ibis
   - holy scarab 52825 + 52827: a bone in your backpack
2. Scroll on an item:
   - pack yak 12093 + scroll 12435 used on a log: the log goes to your bank
   - spirit cobra 12015 + scroll 12436 on an egg 1944: you get a cockatrice egg 12109
3. Beaver 12021: leave it out for a few minutes, then Withdraw from it. Using Store on it should be refused.
4. Void spinner 12780 + scroll 12443: you teleport to the Void Knights' Outpost.
5. Summon a spirit graahk, then check Hunter catch rates at box traps. Mining damage with an obsidian golem: about +7 per
   swing.
6. At 99 Summoning with 99k coins, Trade Pikkupstix: the cape-and-hood row appears.

## Gate results (28 Sep, full build out/summoning-full at 61920a2)
- JUnit: OK (3196 tests), 345 suites (baseline 3187 + 9 new).
- Acceptance (18 run): 17 PASS - Native950SummoningSkills11Acceptance, Native950SummoningAcceptance, Native950FamiliarAcceptance,
  Native950CraftingSummoningAcceptance, Native950BankUiPass2Acceptance, Native950BankUiReviewAcceptance,
  Native950BossFamiliarDevourAcceptance, Native950HunterTrapsAcceptance, Native950MiningAcceptance,
  Native950MiningFourthPassAcceptance, Native950PrayerAcceptance, Native950PrayerBookAcceptance,
  Native950PrayerFourthPassAcceptance, Native950QWolfWhistleAcceptance, Native950FiremakingAcceptance,
  Native950InventionRoutingAcceptance, Native950CanoesAcceptance.
  1 FAIL = Native950FamiliarCombatAcceptance, on the known-failing list; same assertion as the baseline
  ("eighth tick allows second familiar hit").
- q_check_eol: 0 rewritten files.

<!-- skills11p2 magic report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Magic (29 Sep 2026)

Branch q2/magic, head 1363a65, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked these against freshly fetched wiki pages, and all match the code:
  - Confuse: -5% chance to hit for 1 minute, XP only on a hit.
  - Vulnerability: +10% damage taken from all sources for 60 s. It does not stack with Curse; the stronger one applies.
  - Telekinetic Grab: level 33, 43 XP.
  - Dark Form: level 80.
- The opcode derivations (112 = ground item, 102 = player) cite 950 client addresses in Native950Actions and in
  reports/spell-targets-950-derivation.md. The JUnit framing tests pass in the merged gate.
- Cross-skill: the Dark Form 20% chance reads Prayer.usingPrayer(1, 21). That is the same curse id that Prayer's new
  Native950PrayerForms activates, so the two branches agree after the merge.
- Merge: one union hunk in Native950Interactions, in the worn-item options next to the prayer and hunter lines. Magic was
  merged last, as planned.
- Not done at merge: Summoning is not yet wired into Native950SpellTargets / Native950TargetModifiers, although both are now on
  master. This covers the summoning orb and the combat-scroll stat drains. It is a follow-up.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 pass 2 - Magic report (branch q2/magic, off master f15ca7d)

Pass 2 changes how spells are cast. A spell selected on the Magic HUD now lands on its real target: an NPC, an object,
a backpack item, a floor item or another player. Both client frames this needed were derived from the 950 binary.
Hexes now change the creature's stats through one shared per-target modifier API. On top of that, the pass adds the
spells those targets unlock (Telekinetic Grab, the Lunar "Other" spells, the patch spells and others), the Magic
cape perk and four pass-1 bug fixes, and it casts from the Powers menu Magic page. The current RS3 wiki was the
reference for every value (pages re-fetched on 29 Sep 2026). Cache ids were checked by name in `dumps/`.

## 1. Shared capability: spell targeting from the Magic HUD (READY 791ab62)

### Client evidence
The full note is `reports/spell-targets-950-derivation.md`. It uses the original 950 client, SHA-256 `fc749254...`.

**How selection works in the client**
- Component op index 10 (`0x1401a5ebc` / `0x1401a5f35`) calls the selection setter `0x14019f3e0`. The client selects
  the spell itself; no packet is sent.
- The setter stores `(events >>> 11) & 0x7f` as the target mask (`0x14019f4e8`).
- The server's only part is the row's IF_SETEVENTS target bits:

| event bit | target |
|---|---|
| 11 | ground item |
| 12 | NPC |
| 13 | object |
| 14 | player |
| 15 | self |
| 16 | component (backpack item) |

- The player and self bits are proven directly from the binary. The by-name caller `0x14020117e..0x14020122b` tests
  mask `0x08` for another player and `0x10` for the local player.
- The other bit positions match the 910 mask on 1461 (8617038). There is no cache evidence for which row gets which
  bit: the rows are dynamic children. So each spell gets the bit of its own target, read from its struct description
  and its 2875/2876 flags.

**Opcode 102 (size 12) is the player target, derived and not guessed.** Five points show it:
- Sender `0x1400e6a60`.
- Thunk `0x14010b560` passes the player entity's index, the same field the player-option writer sends.
- Thunk `0x14010b510` passes the local player's index.
- The sender skips its walk for the local player.
- The sender looks the index up in the player list `[client+0x19950]`, the same list the player options use.

Frame layout:

| bytes | field |
|---|---|
| b0 | -modifier |
| b1..b2 | index, big-endian with the low byte +128 |
| b3..b4 | slot, big-endian with the low byte +128 |
| b5..b7 | item, big-endian 24-bit |
| b8..b11 | hash, as [h>>8, h, h>>24, h>>16] |

**Opcode 112 (size 17) is the ground-item target.** The sender is `0x1400e5d80`, and its entity fields are the same as
the ground-item option writer's.

| bytes | field |
|---|---|
| b0..b1 | x, little-endian |
| b2 | -(modifier \| flag2) |
| b3..b4 | slot, big-endian with the low byte +128 |
| b5..b7 | item, little-endian 24-bit |
| b8..b9 | y, big-endian |
| b10..b13 | hash, big-endian |
| b14..b16 | ground item, as [i>>8, i>>16, i] |

Opcode 112 has left the UNDERIVED list.

### Server side
**Decoders.** `Native950Actions.ItemOnGroundItemAction` and `ItemOnPlayerAction`. The JUnit fixtures are in
`Native950SpellTargetFramesTest`.

**`Native950SpellTargets` is the one dispatcher.**
- It arms the rows (`arm`). On the HUD faces 1461 and 1884-1887 this runs from `Native950PowersUi.initialize`. On the
  Powers menu Magic page 1459 it runs from `Native950PowersUi.opened`.
- It routes 19, 90, 69, 112 and 102 frames whose source is a Magic row. It checks the book, the unlock and the level,
  and requires the HUD or page to be mounted.

| target | spells |
|---|---|
| NPC | the curses and binds, Monster Examine |
| object | Charge Air/Water/Earth/Fire Orb on their obelisks; Fertile Soil and Cure Plant on farming patches (multiloc patches resolved like `findObject`) |
| backpack item | Low and High Level Alchemy, Superheat Item (ore, or an unfinished smithing item), Lvl-1 to Lvl-6 Enchant, Plank Make, Make Leather, Repair Rune Pouch |
| floor item | Telekinetic Grab |
| player | Heal Other, Cure Other, Vengeance Other, Stat Spy, Tele-other Lumbridge/Falador/Camelot, Teleport Block |

The rune-on-target stand-ins are unchanged, and the pass-1 acceptances that use them still pass.

## 2. Shared capability: per-target modifier API and hexes (READY cac52e8)

**`Native950TargetModifiers`** holds three statistics per creature: HIT_CHANCE, DAMAGE_DEALT and DAMAGE_TAKEN.
- **Families.** Within a family only the strongest active member applies. Recasting refreshes that member's timer.
  Different families multiply.
- **Hooks.** The pass-1 lines `AncientMagicks.npcHitChance` and `npcDamage` now read this API. One new marked line in
  `Native950MeleeCombat.damage` applies damage taken from every source.
- **Pass-1 smoke and shadow** moved onto the API (`ancient-smoke` and `ancient-shadow`).

**`Native950Hexes`**

| spell | effect | family |
|---|---|---|
| Confuse | hit chance ×0.95 | Confuse / Stagger |
| Stagger | hit chance ×0.90 | Confuse / Stagger |
| Weaken | damage dealt ×0.95 | Weaken / Enfeeble |
| Enfeeble | damage dealt ×0.90 | Weaken / Enfeeble |
| Curse | damage taken ×1.05 | Curse / Vulnerability |
| Vulnerability | damage taken ×1.10 | Curse / Vulnerability |

- Every hex lasts 60 s: cache 8115, which matches the wiki's "1 minute" and the infobox duration of 100 ticks.
- The pairs follow the wiki pages: the Stagger and Vulnerability pages, and the Weaken patch of 31 Oct 2022.
- "Experience is gained only if it hits": a hex now rolls to hit, and a miss pays the runes but no XP.
- The Magic master cape (31273, which needs 120 Magic) doubles hex duration and the PvE bind hold. Sources:
  Template:Skill cape perks and *Hex spells*.

**Dark Form.** It doubles the Ancient ability effect chance from 10% to 20% (*Ancient Magicks*). It is read through
the prayer-active API `usingPrayer(1, 21)`. Making Dark Form activatable is the Prayer agent's job.

## 3. Spells and features added

**Telekinetic Grab** (*Telekinetic Grab*)
- Level 33, 1 air 1 law, 43 XP.
- It takes the whole stack through the ordinary Take transaction (owner, ironman, quest and capacity rules) within
  reach 8.
- It refuses bloodwood logs (24121). Runes and XP are paid only when the item actually moved.

**Heal Other and Heal Group**
- Heal Other: 92, 3 astral 3 law 1 blood, 101 XP. It moves up to 75% of the caster's life points (not below 11%).
- Heal Group: 95, 124 XP. It splits the heal among injured players in the 3×3.
- Both need Accept Aid and share a 17-tick cooldown.

**Cure Other and Vengeance Other**
- Cure Other: 68, 10 earth 1 astral, 65 XP, needs Accept Aid.
- Vengeance Other: 93, 10 earth 3 astral 3 death, 108 XP. The target gets "You have the power of vengeance!". It uses
  the caster's 30 s vengeance cooldown.

**Stat Spy** (75, 5 body 2 cosmic 2 astral, 76 XP)
- The target's levels go to chat.
- The target is told who is spying on them.

**Tele-other Lumbridge/Falador/Camelot** (74/82/90; 84/92/100 XP)
- Needs Accept Aid on the target.
- Runes and XP are paid even if the target declines (wiki).
- The target gets an Accept/Decline prompt and then travels to the struct tile.

**Teleport Block** is refused on players with "PvP area" as the reason, because PvP is not native.

**Tele-group spells** now take the players in the 3×3 who have Accept Aid on (*Tele-group Moonclan*). Pass 1
teleported only the caster.

**NPC Contact** (67, 2 air 1 cosmic 1 astral, 63 XP)
- The wiki's 29 contacts are shown in a paged chooser.
- Runes and XP are paid when a contact is chosen.
- The Dark mage repairs pouches remotely (`Native950RunecraftingPouches.repair`).
- Slayer masters report the current task.
- The other contacts say they cannot be reached remotely.

**Farming patch spells**
- Fertile Soil: 83, 15 earth 2 nature 3 astral. It applies supercompost for 87 Magic and 18 Farming XP. A grown crop
  refuses with "Composting it isn't going to make it get any bigger."
- Cure Plant: 66, 8 earth 1 astral, 60 Magic and 91.5 Farming XP.
- The patch change goes through a new marked Farming method, `Native950Farming.magicPatch`, which makes the same
  transition as the item paths.

**Superheat Item on an unfinished smithing item** re-heats it by 33% of max heat (*Superheat Item*). It uses
Smithing's `Native950SmithingProject` and sets the Smithing cape's "+5 progress" flag as the forge does.

**Hunter Kit** (71, 2 earth 2 astral, 70 XP) gives item 11159.

**Fire Urn** (82, 5 water 5 earth 10 fire 1 astral)
- 86 Magic XP per urn, plus the urn's own Crafting row: level and XP.
- It fires Decorated, Exquisite and Infernal unfired urns, one per tick.

**Repair Rune Pouch** (75, 1 cosmic 1 astral 1 law, 75 XP)
- Medium, large and giant pouches only.
- A pouch that is not degraded gives "This pouch isn't degraded".

**Emerald Aurora** (Seren)
- 1% damage reduction per stack, up to 5 stacks, 80 ticks each.
- The chance is 100% on the basic attack, 10% on abilities and 20% with Light Form.

**Magic cape perk** (Template:Skill cape perks; *Magic cape*, "options_equipped")
- The worn options Normal / Ancient / Lunar spellbook switch the book, but only in a bank area
  (`Native950BankHealing.inBank`).
- They are cache params 529/530/531 on 9762, 9763 and 31273. Script 3290 maps them to worn ops 3, 4 and 5, which are
  armed in `Native950SkillcapeBoost.wornEvents`.
- The cape seller is not re-checked here: 9762, 9763 and 31273 are already in `data/items/shops.json` (shops
  65/67/69/111/113/115/233).

**Powers menu Magic page (1459)**
- Before this pass, option 1 on a spell row there was silently ignored (`Native950OffensiveAbilities.handle`).
- It now casts or selects the spell as the HUD does: autocast or special selection, teleports, and Ancient/Lunar book
  rows.
- Targeted rows carry their target bits.

## 4. Pass-1 bug sweep
`tools/magic_p2_sweep.py` re-fetched 31 spell infoboxes on 29 Sep 2026: the four Ancient families, six teleports, the
Lunar skilling spells, Vengeance, Disruption Shield, the "Other" spells, NPC Contact, Monster Examine, Paradox and the
time runes. It compared level, XP, runes and time runes with our tables.
- All 31 agree. The two "DIFF" lines are script artefacts: the Crumble Undead time rune lives in the standard time
  map, and Spellbook Swap's 130 XP is in `WIKI_XP`. Both are asserted by the pass-1 acceptance.
- Mechanics re-read and confirmed:
  - Vengeance: once every 30 s.
  - Disruption Shield: 1-minute cooldown.
  - Plank Make: 70% of the sawmill fee.
  - Superglass Make: averages 1.3 glass per pair.
  - Spin Flax: 5 flax per cast.
  - Magic Imbue: 12 s, recast every 12.6 s.

Bugs fixed:
1. **Vengeance Group** reached only 1 square. The wiki says "up to 50 players within a 4 square radius (7x7 square
   centred on the caster), caster first, already-avenged players last". It now uses the 7×7 square (the explicit
   number) and caps at 50.
2. **Cure Group and Heal Group ignored Accept Aid** (wiki: "Players need to have Accept Aid ... enabled"). They now
   require it.
3. **Tele-group spells teleported only the caster.** They now take the 3×3 players who have Accept Aid on.
4. **Curses changed nothing and always paid XP.** They now apply their effect and pay XP only on a hit.

Wiki disagreements noted:
- The *Hex spells* list gives Confuse level 3 and Weaken 20.5 XP. The spell pages, the infoboxes and the cache say
  level 1 and 21 XP; those values are kept.
- Vengeance Group gives both "4 square radius" and "7x7"; the explicit 7×7 is used.

## 5. Shared-file insertions (all marked `// SKILLS11P2 magic:`)

| file | change |
|---|---|
| `network/.../Native950Actions.java` | 2 opcode constants, 2 decode lines, 2 isImplemented terms, the count 23 → 25 and 2 singles, UNDERIVED row 112 removed (its reason string became a placeholder), 2 decoders and 2 action classes |
| `Native950Interactions.java` | 5 lines: the 112 and 102 dispatch; the first line of `itemOnItem`, `itemOnObject` and `itemOnNpc`; the Magic cape worn option |
| `Native950PowersUi.java` | 2 lines: `SpellTargets.arm` in `initialize` and in `opened` |
| `Native950MeleeCombat.java` | 1 line: damage taken in `damage()` |
| `Native950OffensiveAbilities.java` | 1 line changed: a non-ability 1459 row goes to `SpellTargets.powersPageClick` |
| `Native950SkillcapeBoost.java` | 1 line: Magic cape ops 3-5 in `wornEvents` |
| `Native950Farming.java` | 1 marked block: `magicPatch` and `compostRank` |

Magic-owned files edited: Native950AncientMagicks, Native950LunarSpells, Native950LunarCombat, Native950MagicTargetSpells,
Native950MagicTeleports (3 lines, the Tele-group passengers) and Native950MagicUtility (`spellOnItem`).

New classes: SpellTargets, TargetModifiers, Hexes, TelekineticGrab, LunarOthers, LunarPatchSpells, LunarExtras,
NpcContact, MagicCape, MagicSuperheat, SerenSpells, MagicSkills11P2Acceptance. Tools: MagicStructDump, MagicCapeProbe,
magic_p2_sweep.py. Report: `reports/spell-targets-950-derivation.md`.

- Save tags: **none**. Module id: none.
- Shared acceptance counters: none changed.

Test assertions changed (old → new, each because the wiki or the binary proves the new behaviour):

| test | change |
|---|---|
| `Native950ActionsTest` | implemented-opcode count 70 → 72; 112 is no longer an underived row |
| `Native950TransportTest` | the 112 frame is now a queued action rather than an unhandled count (method renamed) |
| `Native950SkillingfixAcceptance` | Magic cape worn events `1026|64` → `1026|64|8|16|32` |
| `Native950MagicFourthPassAcceptance` | the hex hit roll is pinned to land |

## 6. Tests
**New JUnit** (10 tests):
- `Native950SpellTargetFramesTest`: 7 tests, framing of 112 and 102, including an asymmetric fixture and a real HUD
  fixture for each.
- `Native950MagicSkills11P2Test`: 3 tests, the hex table against the wiki, the spell target masks, and the constants.

**JUnit gate on the full build**
- First run: 3270 tests with 1 failure, `Native950TransportTest`'s 112 expectation, since updated.
- Re-run after that fix: **OK, 3270 tests in 357 suites** (baseline 3260 in 355; +10 new tests, no failures).

**New acceptance `Native950MagicSkills11P2Acceptance`: PASS, 100 checks.**
- It runs on the encrypted router with real ticks.
- It covers: armed masks; HUD casts on NPC, object, item, ground item and player; hexes with the master cape; the
  Powers page; patches; the "Other" spells and group spells; Tele-group; NPC Contact; Magic cape; Hunter Kit, Fire Urn
  and Repair Rune Pouch; Dark Form and Emerald Aurora.
- It fails on master, where none of these classes exist.

**Acceptance gate (label magic, 37 programs): 30 PASS, 7 FAIL.** All 7 failures are on the known-failing list with
the same first error: MeleeFourthPass, Abilities, OffensiveAbilities, AbilityBar, FarmingRouting, StarterCombat and
FamiliarCombat.

The 30 that pass are: MagicSkills11P2, MagicSkills11, MagicFourthPass, HouseSpellBindings, RangedMagicAbility,
DgCosts, Melee, MeleeExpansion, MagicCarpets, CombatImpacts, CombatMath, CombatStyles, CombatPresentation,
AutoRetaliate, HousingTeleport, HousingUi, FarmingWikiPass, FarmingFourthPass, FarmingExtras, FarmingConstruction,
Skillingfix, SkillcapePerks, RunecraftingDivination, RunecraftingMasterwork, AreaLoot, Trade, Vitals, PrayerBook,
SmithingSkills11 and CraftingWikiPass.

`q_check_eol magic`: 0 rewritten files. `q_compile_full`: OK.

## 7. Still missing vs the wiki
- **Dream** (life point regeneration while asleep) needs a hook in the shared Vitals tick. Not built.
- **Remaining Lunar spells, not built:** Spiritual Healing, Potion Share, Borrowed Power, Paradox, Remote Farm, Sift
  Soil, Trap Telekinesis, Telekinetic Grind (needs Herblore's grind rows), Tune Bane (bane ammunition tables).
  Clicking them still says "not available yet".
- **Repair Rune Pouch's 400% durability.** The Runecrafting saved pouch state rejects uses above the pouch's own
  count, so a repaired pouch returns to normal durability only.
- **NPC Contact.** Remote new Slayer assignments need the Slayer module's proximity rule (`nearMaster`) relaxed; the
  other contacts' services are not remote.
- **Seren and Senntisten spells:**
  - Opal and Sapphire Aurora need prisms, which are not built.
  - Ruby Aurora buffs other players' damage.
  - Exsanguinate (Blood Tithe) and Incite Fear (Glacial Embrace, Frost Surge) change magic ability damage and
    Tsunami's cost inside the ability engine. **Not done - engine.**
  - The Seren/Senntisten non-combat spells (Prisms, Crystallise, Crystal Mask, Rapid Growth, Intercept, Shield Dome,
    Smoke Cloud, Animate Dead, Vampyrism, Penance) are not built.
- **Crumble Undead +30% against undead.** The wiki Bucket `infobox_monster.susceptible_to = "undead slayer"` can list
  the undead ids. The basic-attack spell damage is computed inside the combat engine with no per-spell outgoing hook.
  Not done - engine.
- **Muspah double damage from Ancients**, **Polypore Strike** (staff charges), **Divine Storm** and the **Mage Training
  Arena**: not built (P3).
- **Teleport Block** on players and PvP in general are not native.
- **Retail panels** for Stat Spy, NPC Contact, Monster Examine and the Tele-other request are chat or options
  dialogues instead.
- **The Tele-other prompt** needs the target's native dialogue session. A headless player keeps a pending offer.

## 8. Approximations (APPROX, wiki silent)
- Casting reach for non-combat spells on creatures, objects, floor items and players is 8 tiles, the Magic attack
  range.
- A hex lands on the caster's current loadout hit chance.
- Damage taken is rounded half-up to the engine unit.
- Different debuff families multiply.
- Emerald Aurora: at 5 stacks the oldest stack gives way to the new one.
- Refusal and confirmation texts:
  - Accept Aid off
  - not poisoned
  - heal cooldown
  - bloodwood logs
  - Magic cape "must be in a bank"
  - Vengeance Group count message
  - NPC Contact replies
  - Stat Spy lines
- The Tele-other target uses the standard teleport's rise and land animations.
- Fire Urn uses one rune set per urn, per the wiki; the stacking order is the backpack order.

## 9. Live checks for the user
1. Open the Magic HUD on the standard book with `;;item 561 10` and `;;item 554 30`. Right-click High Level Alchemy →
   "Cast", then click a backpack item. The item should turn into coins at 65 XP.
2. Cast Confuse from the HUD on a goblin. Its hits should land less often for 60 s. Wear the Magic master cape and the
   effect should last 120 s.
3. `;;item 556 5` and `;;item 563 5`. Drop coins, step away up to 8 tiles, and cast Telekinetic Grab on them.
4. Two accounts, the second with Accept Aid on. `;;nxt spellbook lunar` on the first, then cast Heal Other or Cure
   Other from the HUD on the second.
5. `;;nxt spellbook lunar`. Cast Tele-group Moonclan with a friend (Accept Aid on) standing next to you; both should
   arrive.
6. Wear a Magic cape at a bank. Right-click it in the equipment tab and choose "Ancient spellbook"; the book should
   switch.
7. Open Powers → Magic in the main menu and click Varrock Teleport. The spell should cast.

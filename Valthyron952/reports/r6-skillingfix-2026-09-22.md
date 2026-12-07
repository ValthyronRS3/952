# Round 6 `skillingfix` report (2026-09-22)

Stream `skillingfix` (priority 9), branch `r6/skillingfix`, baseline `029136b`. Goals #27, #48, #38, #40 and
#28, plus the long-failing `Native950InventionFourthPassAcceptance`. The audit is
`reports/r6-skillingfix-audit-2026-09-22.md`.

**Engine unit.** `Player.getMaxHitpoints()` is Constitution x 10, so one engine hit point is 10 wiki
life points (LP). Every conversion below is done by a private helper named
`engineHitpointsFromWikiLifePoints`, with a comment citing that unit. None uses `combatmath`'s helper. When
the LP figure is not a multiple of 10, the helper rounds up with probability (remainder)/10, so the expected
value equals the wiki figure.

All wiki pages were fetched on 2026-09-22 into `temp/top50/wiki/r6-skillingfix/`. Cache identities come from
`tools/SkillingfixCacheProbe.java` and `tools/SkillingfixPinProbe.java`.

---

## 1. What changed

### 1.1 Portents of restoration (#27): wired, heal / 10, level-gated

- **Hook.** `Native950MeleeCombat.damage()` now calls the new
  `Native950DefensiveEffects.beforePlayerDamage(source, player, damage)`. That is ONE line, placed between
  the clamp and `setHitpoints`, and it runs for player targets only. Native combat never reaches
  `Player.applyHit`, which is why the portent had no caller before.
- **When it fires.** The hook heals *after* the hit. It adds the heal before the caller subtracts the hit, so
  the result is exactly min(max, hp - hit + heal). It fires only when the hit leaves the player alive and
  strictly below 50%, and (verify fix) only when the player was at 50% or more before the hit: wiki `Portent`,
  "If the first one doesn't heal you above the 50% mark, the second one won't take effect until the player
  first exceeds 50% health and then falls below it again.".
- **Heal amounts.** `Native950Portents` keeps the wiki LP table and converts it to engine HP:
  - ordinary portents: 150, 280, 465, 560, 900, 1,050, 1,200, 1,500, 1,650, 1,725 LP;
  - attuned portents: 200, 375, 625, 750, 1,200, 1,400, 1,600, 2,000, 2,200, 2,300 LP.

  Round 5 applied these as engine HP, which is 10x too much.
- **Constitution gate.** Each ordinary portent's examine says "Requires level N Constitution" (pages
  `Portent of restoration I`..`X`): 10/15/25/30/40/50/62/80/88/93. The disambiguation table prints 95 for
  X; the item's own page and examine say 93, and 93 is used.
- **Attuned gate.** The attuned pages give the same Constitution levels (skill2lvl) and Divination
  5/18/27/37/47/57/67/77/87/98 (skill1lvl) as *creation* requirements, and the wiki `Portent` page states
  the use rule: "The player requires both the appropriate Divination and Constitution levels to consume an
  attuned portent of restoration" (corrected by verification; the first draft called this a local policy).
  Both levels are checked at use. A legitimately made attuned portent always passes this check.
- **Order.** Highest tier first. Within a tier, the attuned portent goes before the ordinary one.
- **Consumption.** The item is removed through `Native950Skilling.exchangeSlot`, and only a plain
  instance is taken. The heal goes into life points directly with no heal splat, the same as
  `Native950LifeSigns`.
- **Cooldown and message.** An activation starts a 12-second cooldown (wiki `Portent`: "Once a portent
  activates there is a 12 second cooldown before an additional portent may activate"; the first draft kept
  the legacy Dungeoneering block's one second, fixed by verification). The message ("Your Portent of
  restoration I heals you for 150 life points.") is local wording and quotes the life points actually applied.

### 1.2 Defence cape (#40, #27)

Wiki `Template:Skill cape perks`: it "provides the effects of a sign of life/portent of life once an hour,
and unlike them, it is not destroyed upon activation", sharing the 1-hour cooldown.

- **Where it lives.** `Native950LifeSigns.choose` now offers a worn, earned Defence cape as the first,
  non-consumed candidate at the existing death boundary. `revive` is called from `Native950MeleeCombat`
  :798, which this stream did not edit. The cape restores 25% of maximum life points, drains adrenaline
  and commits the tag-16 deadline with the same capacity-checked checkpoint the sign uses. The survey's
  skilling band describes this as "the same death-boundary hook"; the resurrection belongs after death,
  not before damage.
- **Variants.** 8 verified variants: 9753, 9754, 31270, 34250, 34251, 53770, 53798, 53827. Retro capes
  carry no worn ops in the cache and are excluded, as the round-5 Cooking/Agility perk catalogue does.
- **Check cooldown.** The cape's own "Check cooldown" is routed from the backpack (cache option 3, or 4
  on hooded variants) and from the worn menu (op 3).
- **Priority (local).** When a sign of life and a Defence cape are both available, the cape wins. The
  cooldown is shared, so only one of them fires per hour, and choosing the cape avoids destroying an item.
  The wiki does not state an order.
- **Message.** "Your Defence cape returns you to life!" is local wording; the wiki publishes none.

### 1.3 Skillcape "Boost" (#40)

Wiki `Capes of Accomplishment`: "Wearing the cape and selecting the "Boost" option in the equipment menu
temporarily boosts the player's effective level in the cape's skill by one ... The Constitution, Prayer,
and Summoning capes have a one-minute cool-down period ... last from 2 seconds to 60 seconds, as with other
temporary skill boosts ... cannot be reactivated until the skill has dropped back to 99."

- **Where the client draws Boost.** Client script 8471 builds the worn-equipment actors under 1462:31. It
  calls `cc_setop(i+1, label)` for i = 1..7, with each label taken from script 3290. The decoded switch
  of 3290 maps i = 1..5 to params 528, 529, 530, 531 and 1211. The cache places "Boost" as follows:
  - param 530 (**worn op 4**) on 26 skills' capes;
  - param 1211 (**op 6**) on the 8 Magic capes;
  - param 528 (**op 2**) on Divination cape 29188.

  The Defence capes carry "Check cooldown" at param 529 (**op 3**). Scripts 3290 and 8471 and params
  277, 528-531 and 1211 are all SHA-256 pinned.
- **Why Boost could not work before.** The survey placed Boost at `Native950Interactions.java:2204`, but
  that is the backpack dispatcher, and Boost is a worn-equipment op. The equipment bootstrap arms 1462:31
  slots 0..18 with events 1026, which enables ops 1 and 10 only. The client therefore could never send
  Boost.
- **What the server now sends.** `Native950SkillcapeBoost.wornEvents` re-arms slot 1 alone (the cape
  actor) with `1026 | 1<<boostOp`, plus `1<<3` for a Defence cape, whenever a catalogued cape is worn. It
  resets the slot to 1026 when the cape is removed. It is sent after every equipment refresh and once
  after the login bootstrap, which would otherwise reset it.
- **Routing.** `Native950Interactions.equipment()` routes the op to `Native950SkillcapeBoost.worn`.
- **Catalogue.** `resources/native950/skillingfix-capes-950.tsv` has 217 rows: every cape-slot item with a
  param-277 skill and a worn "Boost", excluding Retro variants and the Summoning/Invention capes. Row
  identities are re-verified at startup.
- **The boost itself.** Boost sets the level to base + 1 when the skill is not already boosted. It is an
  ordinary temporary boost that the world restore-skills task decays one level per minute ("2 to 60
  seconds"), the same path the stamina-potion Agility boost uses.
  - Constitution and Prayer keep a one-minute cooldown in session attributes. The Constitution refusal line
    is the wiki's quoted one; the Prayer line is local.
  - A Constitution Boost raises maximum life points and does not heal, as the `Constitution cape` page
    describes.
  - The synthesis said "through the timed boost owner". `Native950PotionBuffs`' timed boost is the
    6-minute extreme-potion ladder, so it would make a cape boost last 6 minutes against the wiki's
    2-60 seconds. The restore-task boost is used instead.

### 1.4 Mining and Fishing cape perks (#40)

- **Mining** (`Mining.grantNativeYield`): "+5% double core ore chance. Whenever double ore is received,
  bonus XP equal to the level requirement to mine that rock is awarded" (wiki `Mining` boosts table). The
  5% is additive to the rock's own 0/5/10% and applies to core rocks only. While the cape is worn, every
  double ore that is actually delivered pays the rock's level in XP.
- **Fishing** (`Native950Fishing.catchFish`): "provides a 5% chance to gain an additional catch. No
  experience is given for the additional catch." The extra fish is given only when there is room, and bait
  is not spent again.
- Both rolls go through `Native950SkillcapeBoost.perkRoll`, which the acceptance pins.

### 1.5 Daemonheim food (#48)

`Native950DaemonheimResources.eat` heals the wiki life points of each fish's own page, divided by 10:
Heim crab 200, Red-eye 250, Dusk eel 500, Giant flatfish 750, Short-finned eel 1,000, Web snipper 1,250,
Bouldabass 1,500, Salve eel 1,750, Blue crab 2,000 and Cave moray 2,250 LP. The Heim crab page's own side
remark ("blue crab, healing 1600 ... web snipper, which heals 1000") contradicts those fishes' pages; the
per-item pages are used. Round 5 applied the legacy pre-EoC value x 10, so a heim crab healed 2,000 LP.

### 1.6 Skilling pets (#38)

- **Modifiers.** The wiki `Skilling pets` "Experience-based" table publishes all 21 XP-formula modifiers.
  The eleven left at -1 are now set: Archaeology 40, Attack 48, Strength 48, Defence 48, Ranged 48, Magic 48,
  Necromancy 48, Constitution 16, Prayer 40, Slayer 42, Summoning 23.
- **Archaeology hooks.** Archie now rolls on base XP at all four Archaeology XP sites: excavation, material
  cache, restoration and screening.
- **XP lock.** The inverted refusal is removed. Wiki: "If experience gain is blocked via Nastroth, players
  are still eligible to receive skilling pets on experience drops."
- **Ground fires.** Bernie now rolls when a fire is lit on the ground. T = 4, or 5 with a Pyrelord (wiki
  `Game tick/Ticks per action`).

### 1.7 Small data fixes (#28, Mining)

- **Dragon manure 43965** is an ultracompost input costing 1 unit (wiki `Ultracompost`). It is pinned in
  this stream's file, and `compost-inputs-950.tsv` and `farming-extras-950.properties` are left unedited.
  The bucket is consumed, like pyroclasts, because the wiki does not say whether it is returned.
- **Dwarven army axe:** +3 Mining XP per strike on copper and tin only. Wiki: "+3 experience per strike
  when mining copper or tin".

### 1.8 Unit audit of the Native950 layer (grep of heal/damage constants)

| Site | Before (engine HP) | After (engine HP) | Wiki |
|---|---|---|---|
| Portent heal | 150..2,300 | 15..230 | Portent pages (LP) |
| Dungeon fish heal | legacy x10 (heim crab 200) | 20..225 | Fish pages (LP) |
| Pickpocket stun (`Native950Thieving`) | flat part 10x (Man: 10 + 3% of engine max = 13 = 130 LP) | evaluated on LP: 10 + 3% of max LP = 40 LP = 4 | `Man`: "10 + 3% of base life points" |
| Wall-safe spikes (`Native950ThievingSafes`) | 20-60 | 2-6 | `Wall safe`: "20-60 life points" |
| Knock-out failure (`Native950ThievingBlackjack`) | 100 | 10 | `Menaphite Thug`: damage1 "100 life points" |
| Agility pit/stones (`Native950AgilityCourses.hurt`) | floor(hp/7.75)+8 engine (+80 LP) | formula on LP, converted | `Native950AgilityFailure` formulas are LP |

Checked and left unchanged, because they are consistent: Fury shark (already LP/10), `Native950Food`'s
legacy fallback (lobster 12 x 10 = 1,200 LP is correct), and the percentage-based abilities, conjures,
familiars, prayers and trap doors.

### 1.9 `Native950InventionFourthPassAcceptance`

The test was wrong; the save layout was right. The acceptance counted the bytes after the Invention block
backwards and omitted two blocks that `V5.encode` writes after Quests:

- the Music block (u16 track count plus 4 bytes per track);
- the optional feature-state extension.

`HANDOFF-950.md` ("Trailing bytes in saved section 6") documents Music as the last V5 block, and deployed
saves carry it. The test now counts every block, taking quest rows, music tracks and feature bytes from the
fixture itself. It also proves the offset independently: re-encoding with refiner progress 3 instead of 7
changes exactly one byte, and that byte is the one the tail places. **No save format change.** The rest of
the acceptance (the round trip, version 1-4 compatibility and bounded validation) now runs and passes.

---

## 2. Client contract (what the client must do for these fixes to be true)

- **Boost and worn Check cooldown.**
  - After Wear, and at login, the server sends `IF_SETEVENTS` for 1462:31 slot 1 with 1042 (Boost op 4),
    1090 (Magic, op 6), 1030 (Divination 29188, op 2) or 1050 (Defence: ops 3 and 4).
  - The client must then show the cache label from script 3290 in the worn cape's right-click menu and send
    `IF_BUTTON` op 4/6/2/3 with slot 1 and the cape's item id.
  - The server answers with `UPDATE_STAT` (Boost) or a chat line (Check cooldown).
  - Emote (op 5) is **not** armed. Retail shows it; this build leaves it hidden rather than exposing a
    dead click.
- **Portent heal and Defence cape resurrection.** These publish life points (the `refreshHitPoints` varp)
  and the hit bar, not a heal splat, because Native950 has not proven the heal splat. The consumed portent
  reaches the backpack through the normal `UPDATE_INV_PARTIAL` observation.
- **Daemonheim food and thieving/agility damage.** Hit splats and the life point orb show 10x the engine
  value. A heim crab raises the orb by 200. A pickpocket stun at 1,000 LP shows a 40 splat, where round 5
  showed 130.

## 3. Persistence

**No new save state and no feature tag.** Tag 23 stays unused. The Defence cape uses the existing tag-16
life-item cooldown. Boost cooldowns for Constitution and Prayer are session-only: a relog clears them, but
the "until the skill has dropped back" rule still applies.

## 4. Shared files touched

- `game/com/rs/game/player/client/Native950MeleeCombat.java`: ONE line in `damage()`, between the damage
  clamp and `setHitpoints` (about :666).
- `game/com/rs/game/player/client/Native950Interactions.java`: three one-line hooks. None is in another
  stream's region.
  - `bootstrap()`, after `equipmentUiReady = true` (about :326): re-arm the cape actor's events.
  - `equipment()`, the worn-equipment handler (about :2421): route Boost and the Defence cape's Check
    cooldown.
  - `sendEquipment()` (about :2553): re-arm or disarm on every equipment change.
- `game/com/rs/tools/modern/Native950CachePreflight.java`: one line after `Native950LifeSigns.verify()`,
  calling `Native950SkillingfixPins.verifyCacheBindings()`.
- `content/com/rs/game/player/actions/mining/Mining.java`: the army axe condition and the Mining cape perk
  in `grantNativeYield`.

## 5. Evidence

Full compile: `t5_compile r6-skillingfix` exit 0. EOL: `t5_check_eol r6-skillingfix` prints
`--- 0 rewritten file(s) found`.

### 5.1 Regressions that fail on 029136b and pass on this branch

The baseline was extracted with `git archive 029136b` into `temp/top50/out/r6-skillingfix-base-src` and
compiled into `.../r6-skillingfix-base`. The branch's regression sources were then compiled against it and
run (`tools/r6-skillingfix-baserun.sh`). Logs: `temp/top50/out/r6-skillingfix-logs/base-*.log`.

| Regression | 029136b printed | Branch |
|---|---|---|
| `Native950SkillingfixAcceptance portent` | "portent of restoration I must heal 150 LP (15 engine) after the hit: hp=48 expected 63" | PASS |
| `... defence-life` | "the Defence cape did not return the player to life at 25% (hp=0, dead=true)" | PASS |
| `... defence` | "worn Defence cape did not arm ops 3 (Check cooldown) and 4 (Boost) on 1462:31 slot 1" | PASS |
| `... boost` | "worn op 4 (Boost) did not raise Mining 99 -> 100: 99" | PASS |
| `... pets` | "an Archaeology XP drop with a certain roll gave no Archie" | PASS |
| `... pets-fire` | "lighting a ground fire with a certain roll gave no Bernie" | PASS |
| `... mining` / `... fishing` | "no skillcape perk owner on this build (Native950SkillcapeBoost.perkRolls absent)" | PASS |
| `... compost` | "dragon manure did not fill the ultracompost queue by one unit per bucket" | PASS |
| `Native950DaemonheimResourcesAcceptance` (exact heim crab heal) | "Heim crab must heal 200 life points (20 engine), healed 200 engine" | PASS |
| `Native950MiningFourthPassAcceptance` (army axe on a non-copper rock) | "Dwarven army axe added experience on mithril: gained 215.96, expected 184.46" | PASS |
| `Native950ThievingFourthPassAcceptance` (spikes, knock-out) | "The floor spikes dealt 20 engine HP, outside the wiki 20-60 life points" | PASS |
| `Native950ThievingHunterAcceptance` (pickpocket stun) | "Pickpocket stun dealt 13 engine HP; the wiki gives 10 + 3% of 1000 life points" | PASS |
| `Native950AgilityFourthPassAcceptance` (ropeswing pit) | "Failed ropeswing dealt 20 engine HP; the wiki formula gives 130 life points" | PASS |
| JUnit `Native950SkillingPetStateTest` | 2 failures: `xpLockedPlayersStillRoll`, `everyPublishedXpModifierMatchesTheWikiFormula` ("ARCHAEOLOGY expected:<40> but was:<-1>") | OK |
| `Native950InventionFourthPassAcceptance` | old test: FAIL "Version-5 Invention block is not u16(20) + 20 bits + u8 progress"; corrected test: PASS on 029136b too | PASS |

The last row is a test-only fix. That the corrected test also passes on the baseline is the proof that the
save layout was never broken.

The mining and fishing modes fail on the baseline only because the perk owner is absent: the cape perks are
new features, not repaired defects. On the branch, their behaviour is pinned at the exact 15% and 5%
boundaries.

### 5.2 Acceptance on this branch (`t5_run r6-skillingfix <Main>`)

`Native950SkillingfixAcceptance` (all modes): PASS, 6,086 checks (6,078 before the verification fix), 23 encrypted inputs, 1,986 independently
decoded frames. It covers:

- **Portents.** The Constitution gate, a 150 LP heal after a real goblin swing through `damage()`, attuned
  priority and the Divination gate, the 12-second cooldown, no activation from a hit that starts below 50%,
  and the backpack `UPDATE_INV` frame.
- **Defence cape.**
  - encrypted Wear;
  - `IF_SETEVENTS` 1050 decoded for slot 1;
  - worn op 3 and backpack Check cooldown;
  - a non-consumed 25% resurrection, with the tag-16 deadline written to the full save and restored on
    relogin;
  - login re-arm of the cape ops;
  - normal death inside the cooldown.
- **Boost.** Encrypted worn op 4 (Mining 100), no stacking, and Magic op 6 (while op 4 on the Magic cape
  stays Ancient spellbook). Also the Divination 29188 op 2, the Prayer one-minute cooldown, and the disarm
  back to 1026 on Remove.
- **Pets.** Archie from screening while XP-locked, and Bernie from an encrypted ground-fire Light.
- **Mining cape.** Double ore at a roll of 12 (15% boundary) plus +1 XP, and single ore at 15, through an
  encrypted object click.
- **Fishing cape.** An additional catch at a roll of 4 with no extra XP, and none at 5.
- **Dragon manure.** Encrypted item-on-bin fills 2 ultracompost units.

Existing acceptances re-run on the branch, all PASS:

- Invention and Archaeology: `Native950InventionFourthPassAcceptance`, `Native950InventionArchaeologyAcceptance`.
- Skilling: `Native950DaemonheimResourcesAcceptance`, `Native950MiningFourthPassAcceptance`,
  `Native950MiningAcceptance`, `Native950FishingCookingAcceptance`, `Native950FiremakingAcceptance`,
  `Native950FarmingExtrasAcceptance`, `Native950SkillingPetAcceptance`.
- Thieving and Agility: `Native950ThievingFourthPassAcceptance`, `Native950ThievingHunterAcceptance`,
  `Native950AgilityFourthPassAcceptance`, `Native950AgilityAcceptance`.
- Capes and life items: `Native950LifeSignsAcceptance`, `Native950SkillcapePerksAcceptance`,
  `Native950HoodedCapesAcceptance`, `Native950CapeEmotesAcceptance`.
- Combat, death and equipment: `Native950MeleeAcceptance`, `Native950MeleeFourthPassAcceptance`,
  `Native950EquipmentAcceptance`, `Native950CosmeticEquipmentAcceptance`, `Native950DeathAcceptance`,
  `Native950DeathPathAcceptance`, `Native950DeathLedgerAcceptance`, `Native950DeathsOfficeAcceptance`,
  `Native950DungeoneeringAcceptance`, `Native950FamiliarCombatAcceptance`,
  `Native950CursePrayerAcceptance`, `Native950EclipsedSoulAcceptance`, `Native950AbilitiesAcceptance`,
  `Native950UiDropsAcceptance`.

JUnit (`t5_test`): `Native950SkillingfixTest` (new), `Native950SkillingPetStateTest`, `Native950PortentsTest`,
`Native950SkillingPetsTest`, `Native950LifeSignsTest`, `Native950MeleeCombatTest`, `Native950MeleeSafetyTest`,
`Native950SkillProgressTest`, `Native950ThievingFourthPassTest`, `Native950AgilityFailureTest`,
`Native950MiningTest`, `Native950MiningDataTest`, `Native950FishingTablesTest`, `Native950FishingCookingTest`,
`Native950FiremakingTest`, `Native950DungeoneeringTest`, `Native950DungeoneeringFourthPassTest`,
`Native950FarmingStateTest`, `Native950ArchaeologyTest`, `Native950BonfireTest`: all OK.

### 5.3 Existing expectations changed deliberately (each now cites the wiki value)

- `Native950SkillingPetStateTest.unsupportedAndInvalidInputsNeverBecomeGuaranteed`: the check that Attack
  always has chance 0 (because it was "unpublished") now asserts a different invalid shape instead: a tick
  count passed to an XP-formula pet is never a roll.
- `Native950SkillingPetStateTest.nondurableLockedDeadAndXpLockedNeverRoll` is split. The XP-locked half is
  replaced by `xpLockedPlayersStillRoll` (wiki Nastroth rule).
- `Native950ThievingFourthPassAcceptance`:
  - The spike bound was "hp >= before - spikeMax" in engine HP. It is now 2-6 engine HP (20-60 LP).
  - The knock-out assertion was 100 engine HP. It is now `failDamage / 10` = 10 engine HP (100 LP). Its own
    comment called the 100-engine fixture "100-life-point", which is where the unit mix showed.
- `Native950DaemonheimResourcesAcceptance`: "hp > before" is tightened to exactly +20 engine HP (200 LP).
- `Native950MiningFourthPassAcceptance.armyAxe`: a check was added that the non-copper/tin rock pays no +3.
- `Native950InventionFourthPassAcceptance.persistence`: the tail count now includes Music and the feature
  extension, plus a structural offset proof.

## 6. Local approximations and policies (stated plainly)

- The attuned-portent Divination/Constitution use gate is the wiki `Portent` page's rule (see 1.1); it is
  listed here only because the attuned item pages themselves state creation levels.
- Bernie's ground-fire T is 5 with either assisting familiar the firemaking catalogue recognises (Pyrelord
  7377 or Forge regent 7335); the wiki publishes 5 only for the Pyrelord.
- A compost deposit pays 1 Farming XP per deposit action (round-5 owner), while the `Dragon manure` page says
  1 XP "for each bucket added"; not changed this round.
- When both a Defence cape and a sign of life are available, the Defence cape is used first. This avoids
  destroying an item; the wiki gives no order.
- These messages are local wording: the portent heal line, "returns you to life" for the Defence cape, the
  Fishing cape extra-catch line, "already boosted", and the Prayer-cape cooldown line.
- Boost on a drained skill sets base + 1, following the wiki's "boost the corresponding skill level to
  100/99".
- Dragon manure's bucket is consumed; the wiki does not say it is returned.
- The fractional life-point rounding is probabilistic in all four owners, with an expected value equal to
  the wiki figure: the portent (465/625/1,725 LP), the thieving stun and spikes, and the agility pits.

## 7. DEFERRED (with reason)

- **Combat-skill pets.** The Attack...Necromancy, Constitution, Prayer, Slayer and Summoning modifiers are
  set, but no native XP site calls `Native950SkillingPets.experience` for them. The per-hit combat XP site
  is in `combatmath`'s region of `Native950MeleeCombat`, and this stream's one edit there is the defensive
  hook. Prayer, Summoning and Slayer need their own base-XP call sites.
- **Pet follower, Call pet and titles.** Unbound Customisations/Pets UI and no verified follower NPC
  lifecycle.
- **Auto-activation of Boost on equip** (wiki: "When the player equips the cape, the boost automatically
  activates"). It would change skill levels inside several existing cape acceptances. It belongs in the
  equip owner and was not done this round.
- **Summoning and Invention cape Boost.** Their levels never decay in this engine (the restore task skips
  them), so a +1 would be permanent. Retro capes carry no ops.
- **The worn "Emote" op (param 531, op 5)** is not armed. The cape emote exists through the Emotes tab.
- **Other cape perks** (Woodcutting nests, Constitution regen, Crafting, Herblore, Thieving, Farming,
  Construction, Summoning, Divination, activated perks) are outside this round's scope. Woodcutting has no
  published number.
- Portents of death/degradation, sign of the porter, divine locations; Daemonheim tools, crush rule,
  per-chance fishing and smuggler; compost potion; leprechaun auto-compost. None of these is in this
  stream's scope. Divine locations are also historical on the current wiki (user decision of 22 Sep).

## 8. LIVE TEST STEPS

Each step is independent: do them in any order, and a failure in one does not block the next. The
commands are the existing developer commands. Skill IDs: 1 Defence, 3 Constitution, 6 Magic, 10 Fishing,
14 Mining.

1. **Skillcape Boost.**
   - Type `;;nxt level 14 99`, then `;;item 9792`, and Wear the Mining cape.
   - Open Worn Equipment and right-click the cape.
   - **Fixed:** the menu shows Remove, **Boost** and Examine. Clicking Boost makes the Skills tab show
     Mining 100/99. Clicking Boost again says "Your Mining level is already boosted."
   - **Broken:** there is no Boost entry, or clicking it prints "That equipment action is not available
     here" and Mining stays 99.
2. **Magic cape Boost.**
   - Type `;;nxt level 6 99` and `;;item 9762`, and Wear the cape.
   - **Fixed:** the right-click menu shows Remove, Boost and Examine (Boost is worn op 6 on this cape), and Boost gives Magic 100.
   - **Broken:** no Boost entry.
3. **Portent of restoration** (rewritten by verification: the portent now needs a hit that crosses 50% and has
   a 12-second cooldown).
   - Stand in Lumbridge (not in a dungeon or PvP area). Type `;;nxt level 3 10` (1,000 LP), `;;item 29239`
     and `;;item 29239` again (two portents). Before fighting, make sure the LP orb shows 500 or more (eat if
     it does not). Spawn a goblin with `;;npc 12353` and fight it.
   - **Fixed:** on the first hit that takes the orb below 500, chat shows "Your Portent of restoration I heals
     you for 150 life points.", ONE portent leaves the backpack, and the orb reads (orb before the hit) minus
     (the hit splat) plus 150. While you stay below 500, later hits do not use the second portent.
   - **Broken:** the portent never activates and both stay in the backpack; or the orb jumps to full
     (a 1,500 LP heal); or the second portent is used by the very next hit.
4. **Defence cape.**
   - Type `;;nxt level 1 99`, `;;nxt level 3 10` and `;;item 9753`, and Wear the cape. Right-click it in Worn
     Equipment and choose **Check cooldown**.
   - **Fixed (menu):** the menu includes Check cooldown and Boost, and Check cooldown says
     "Your signs and portents of life are ready." (If it reports a wait instead, a life item or the cape was
     used within the last hour; the revival part must wait for that timer.)
   - Then, in Lumbridge (not a dungeon, PvP area or minigame), spawn goblins with `;;npc 12353` and let them
     kill you.
   - **Fixed (revival):** "Your Defence cape returns you to life!", you stay where you are at 250 LP (25% of
     1,000), and the cape is still worn. Check cooldown now reports about 3,600 seconds.
   - **Broken:** there is no Check cooldown entry, or you die normally and go to Lumbridge/Death's office.
5. **Heim crab in a dungeon.**
   - Type `;;tele daemonheim`, start a floor, get hit once so you are below maximum life points, then
     `;;item 18159` and Eat it.
   - **Fixed:** the LP orb rises by exactly 200 (e.g. 640 -> 840).
   - **Broken:** it rises by 2,000, or fills to maximum.
6. **Pickpocket stun.**
   - With Constitution 10 (`;;nxt level 3 10`) and Thieving 1, pickpocket a Man in Lumbridge until you are
     caught.
   - **Fixed:** the stun hit splat is 40.
   - **Broken:** it is 130.
7. **Dragon manure.**
   - Type `;;item 43965 2`, walk to the Falador farm compost bin (3056,3312), use the manure on the bin and
     choose All.
   - **Fixed:** "You add material for 2 ultracompost to the shared mound."
   - **Broken:** the bin refuses the item.
8. **Mining cape (statistical, optional).**
   - Wearing the Mining cape at 99, `;;tele mining`, and mine copper for a few minutes.
   - **Fixed:** about 15% of ores arrive as "You mine 2 copper ore" (10% without the cape), and each of those
     pays extra Mining XP equal to copper's level (1, times your account XP rate) on top of the strike XP.
   - **Broken:** no double ore ever pays the extra XP.

## Verification (adversarial)

Verifier pass on 2026-09-22 against `4fa3701`, baseline `029136b`. The wiki pages were fetched again, not
taken from the implementer's cache. Client scripts 3290 and 8471 were decoded independently with
`Valthyron952/tools/verify_950_ui_scripts.py`. Three claimed regressions and the Invention claim were re-run
against a scratch `029136b` worktree (`wt/r6v-skillingfix-base`, since removed). Logs are in
`temp/top50/out/r6v-skillingfix-logs/`.

### Spot checks (46 claims, 4 refuted)

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | Portent heals: ordinary 150..1,725 LP, attuned 200..2,300 LP | CONFIRMED | Wiki `Portent of restoration` table and item pages |
| 2 | Constitution 10/15/25/30/40/50/62/80/88/93; X is 93 per its page and examine, 95 per the table | CONFIRMED | `Portent of restoration X` examine "Requires level 93 Constitution"; the table shows 95 |
| 3 | Attuned Divination levels 5/18/27/.../98 | CONFIRMED | Disambiguation table, `Attuned portent of restoration X` skill1lvl 98 |
| 4 | The attuned use gate is "a policy, not a wiki rule" | **REFUTED** (wording) | Wiki `Portent`: "requires both the appropriate Divination and Constitution levels to consume an attuned portent". Report corrected |
| 5 | "The one-second portent delay is kept" | **REFUTED** (defect) | Wiki `Portent` and `Attuned portent of restoration X`: "12 second cooldown". Fixed |
| 6 | The portent fires on any hit that leaves the player below 50% | **REFUTED** (defect) | Wiki `Portent`: the second one does not fire "until the player first exceeds 50% health and then falls below it again". Fixed |
| 7 | Acceptance "portent fired twice inside its one-second delay" proves the delay | **REFUTED** (vacuous) | After the first heal the fixture sits at 63/100. The goblin hits 4 (baseline log: hp 52 -> 48), so the second hit could never go below 50%. Replaced |
| 8 | `Native950MeleeCombat.damage` is the only native writer of combat damage to players | CONFIRMED | grep of `setHitpoints(` in `Native950*.java` |
| 9 | The hook gives min(max, hp - hit + heal) and refreshes the orb | CONFIRMED | Code; `damage()` calls `refreshHitPoints` for player targets |
| 10 | The portent is consumed only after its gates pass, and only a plain instance | CONFIRMED | `Native950Portents.consume` / `exchangeSlot` |
| 11 | Baseline `portent` mode fails with "hp=48 expected 63" | CONFIRMED | `base-portent.log` |
| 12 | Defence cape: sign-of-life effect once an hour, not destroyed, shared cooldown | CONFIRMED | `Template:Skill cape perks` |
| 13 | Defence cape: 8 variants 9753/9754/31270/34250/34251/53770/53798/53827 | CONFIRMED | `dumps/items.txt` names |
| 14 | Defence cape: not consumed, 25%, tag 16, persisted across relogin | CONFIRMED | Acceptance `defence` (encrypted Wear, worn op 3, save reload) |
| 15 | No new feature tag; tag 23 unused | CONFIRMED | The diff does not touch `Native950FeatureState` or `Native950Save*` |
| 16 | Script 3290 maps i = 1..5 to params 528, 529, 530, 531, 1211 | CONFIRMED | Decoded switch table: cases 1..5 load `oc_param` 528..1211 (cases 6-8 are 6712-6714) |
| 17 | Script 8471 does `cc_setop(1,"Remove")`, then `cc_setop(i+1, gosub 3290(item,i))` for i < 8, then `cc_setop(10,"Examine")` | CONFIRMED | Decoded 8471 around the `gosub 3290` call |
| 18 | Script pins 3290 and 8471 | CONFIRMED | Independent SHA-256 5f40f2b4... and a6b1f837... match the properties |
| 19 | The bootstrap arms 1462:31 slots 0..18 with 1026 (ops 1 and 10 only) | CONFIRMED | `ui-bindings-950.json` `equipment.bootstrap` |
| 20 | `equipment.refresh` does not reset the events, so deduplicating `wornEvents` is safe | CONFIRMED | `equipment.refresh` is only the 8471 layout script; the client keys server events by component and sub-id |
| 21 | Boost is op 4 via param 530 (`getEquipmentOptions()[3]`) | CONFIRMED | `ItemDefinitions.getEquipmentOptions`; `verifyIdentities` checks the label |
| 22 | The IF_BUTTON opcode table used by the fixture is the established one | CONFIRMED | The same table appears in 10+ existing acceptances |
| 23 | Baseline `boost` fails "did not raise Mining 99 -> 100" | CONFIRMED | `base-boost.log` |
| 24 | 217 capes; Summoning/Invention excluded; Retro 34620 has no entry | CONFIRMED | `load()` size check; JUnit; `dumps`: 34620 "Retro mining cape" |
| 25 | The restore task removes the boost within 60 s; Summoning/Invention never decay | CONFIRMED | `World.addRestoreSkillsTask` (period 99 = 100 ticks, skips both) |
| 26 | Constitution/Prayer/Summoning one-minute cooldown; the Constitution line is a wiki quote | CONFIRMED | `Capes of Accomplishment`; `Constitution cape` trivia |
| 27 | Boost on equip is not automatic (deferred) | CONFIRMED as deferred | Wiki: "When the player equips the cape, the boost automatically activates" |
| 28 | Mining cape: 5% double on core rocks, XP equal to the rock level | CONFIRMED | `Template:Skill cape perks` |
| 29 | Fishing cape: 5% additional catch, no XP | CONFIRMED | `Template:Skill cape perks` |
| 30 | Dungeon fish 200/250/.../2,250 LP | CONFIRMED | `Heim crab` 200, `Blue crab` 2,000, `Cave moray` 2,250 (fresh fetch) |
| 31 | Baseline Daemonheim fails "healed 200 engine" | CONFIRMED | `base-daem.log` |
| 32 | Eleven pet modifiers: Arch 40, Att/Str/Def/Rng/Mag/Necro 48, Con 16, Pray 40, Slay 42, Summ 23 | CONFIRMED | `Skilling pets` "Experience-based" table |
| 33 | XP-locked players still roll | CONFIRMED | `Skilling pets`: "players are still eligible" |
| 34 | Archie rolls at four Archaeology XP sites | CONFIRMED | Diff of `Native950Archaeology` |
| 35 | Ground fire T = 4, or 5 with a Pyrelord | CONFIRMED (LOW note) | `Game tick/Ticks per action`. The code also gives 5 for the Forge regent (7335), which the wiki does not publish; now stated in section 6 |
| 36 | Army axe +3 on copper and tin only | CONFIRMED | `Dwarven army axe` table: "Copper and tin ore" |
| 37 | Dragon manure is one ultracompost unit | CONFIRMED | `Ultracompost`. The 1 Farming XP per bucket is not matched (round-5 owner pays 1 per deposit); LOW, now stated |
| 38 | Man stun is 10 + 3% of base LP | CONFIRMED | `Man` infobox |
| 39 | Wall safe spikes 20-60 LP | CONFIRMED | `Wall safe` |
| 40 | Menaphite Thug knock-out failure 100 LP | CONFIRMED | `Menaphite Thug` damage1 |
| 41 | Invention: the corrected test passes on 029136b, so the layout was never broken | CONFIRMED | `base-invention-new.log` PASS persistence |
| 42 | `Native950SkillingfixAcceptance` 6,078 checks | CONFIRMED | Pre-fix run printed 6078; now 6086 |
| 43 | Branch-modified acceptances pass (Invention, Daemonheim, Mining4, Thieving4, ThievingHunter, Agility4) | CONFIRMED | `br-*.log` |
| 44 | JUnit 249 tests / 20 classes OK | CONFIRMED | `t5_test` of the 20 named classes: OK (249 tests) |
| 45 | Shared-file edits are one line each and not reformatted | CONFIRMED | `git diff 029136b` of MeleeCombat (1), Interactions (3), CachePreflight (1) |
| 46 | IDs 9792/9762/29188/9759/9798/29239/29259/43965/18159/12353/12229/50150/38120 | CONFIRMED | `dumps` names |

### Symptom check

- **Boost (steps 1-2): LIKELY GONE.** The client must receive `IF_SETEVENTS` 1462:31 slot 1 with bit 4 (bit 6 on
  Magic), draw the param-530/1211 label, and send `IF_BUTTON4`/`IF_BUTTON6`. Decoding 8471/3290 shows the client
  builds exactly those ops. The server now arms the bit after Wear and at login, and the acceptance decodes the
  frame and routes an encrypted op 4. No live client has shown the entry yet.
- **Portent (step 3): LIKELY GONE.** A heal and a hit applied in the same tick publish one `refreshHitPoints`
  and a hit bar. No heal splat is drawn, so the player sees only the orb change and the chat line.
- **Defence cape (step 4): LIKELY GONE.** Same client contract as the round-5 sign of life, which was
  live-tested. The worn Check cooldown needs the op-3 bit, and it is armed.
- **Heim crab (step 5): GONE** in engine terms (exact +20 engine = 200 LP, proved through the native backpack).
- **Pickpocket stun / spikes / knock-out / agility pits (step 6): GONE.** A server-side value change on
  existing hit frames.
- **Dragon manure (step 7): GONE.** An encrypted item-on-object through the router.
- **XP-locked pets, Archie, Bernie: GONE** for the routed sites. Combat-skill pets remain deferred.

### Fixes made

- `Native950Portents`: `DELAY_MS` changed from 1,000 to 12,000 (wiki 12-second cooldown). An activation now
  also requires the hit to cross from at least 50% to below 50% (wiki `Portent`).
- `Native950SkillingfixAcceptance` `portent`: the vacuous one-second check is replaced by three checks.
  1. The activation starts a cooldown of at least 12 s. Before the fix this failed: "delay ends 1001 ms
     after the hit".
  2. A crossing hit inside the cooldown consumes nothing.
  3. With the cooldown cleared, a hit that starts below 50% consumes nothing. Before the fix, with only the
     cooldown fixed, this failed: "activated a portent ... hp=56".
- Report: the attuned-gate wording, the cooldown wording, the check counts, section 6 additions, and
  LIVE TEST STEPS 3, 4 and 8 rewritten.
  - Step 3 now needs the player to start at 500 LP or more, because only a crossing hit fires.
  - Step 4 sets Constitution 10 so that a goblin can kill the player.
  - Step 8 no longer promises a literal "+1" XP drop, because the account XP rate scales it.

### Unresolved

- HIGH: none.
- LOW:
  - Boost does not switch on automatically when the cape is equipped (deferred, stated).
  - The Forge regent gets T = 5 for Bernie (not on the wiki).
  - A compost deposit pays 1 Farming XP per action, not per bucket (round-5 owner).
  - The worn Emote op 5 is left disabled.
  - Combat-skill pet roll sites are deferred to the combat owner.

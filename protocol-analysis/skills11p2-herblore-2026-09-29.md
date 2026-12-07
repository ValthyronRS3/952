<!-- skills11p2 herblore report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Herblore (29 Sep 2026)

Branch q2/herblore, head f6a88a6, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED WITH ONE CORRECTION, made on q2/herblore before the merge (commit f6a88a6).
  - The agent paid 50 XP for finishing Guthix balance (3), from the page's Creation infobox. The same page's body text says
    "adding silver dust gives another 25", and the cache record also says 25. So the branch paid 75 XP for the two steps,
    where the page describes 50.
  - The agent's own rule for wiki-internal conflicts (used for Harralander potion (unf) and Super cooking potion) keeps the
    value that both the page text and the cache support. I therefore removed the override, and Guthix balance (3) pays 25 XP
    again. The 3-dose-only rule stays.
  - The row in the completeness TSV now carries the conflict note. JUnit and Native950HerbloreSkills11P2Acceptance were updated
    and pass; the acceptance now has 130 checks.
  - Wherever the agent's report below says Guthix balance pays 50 XP, read 25.
- The other values I checked (Guthix balance is 3-dose only, the batch-overload records) match.
- Merge: clean. FeatureState tag 151 was later unioned with smithing's tags. The shared counters (herblore 304 -> 308,
  ordinary 364 -> 369) were kept.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Herblore report (29 Sep 2026)

Branch `q2/herblore` (worktree `temp/skills11p2/wt/herblore`), baseline f15ca7d, head **f6cdbca** (9 commits).
Every value cites the current RS3 wiki (pages fetched 29 Sep 2026 into `temp/skills11p2/wiki`; the Bucket `recipe` rows
with `uses_skill = Herblore` fetched the same day).

## Brief vs wiki/code (disagreements)
- **Herby Werby and the jadinko (Herblore Habitat) D&D already exist** (BIG8P2 `Native950DndHerbyWerby`,
  `Native950DndJadinko`). The one Herblore D&D that was entirely missing is the **Flash Powder Factory** (the botanist's
  outfit source), so that is the one built this pass.
- "Throw vials away" toggle: not on the current Decanting page - not built.
- Harralander potion (unfinished): the wiki infobox says level 20, the wiki "Unfinished potions" table says 18 (= cache).
  Kept 18 (wiki internal conflict; noted in the completeness table).
- Super cooking potion: infobox 177 XP, page prose 177.5 (= cache). Kept 177.5.
- Master cape batches: the wiki gives the overload batch level 120 but the supreme/elder batches their base levels; all
  three need the worn 120 cape, so all are gated on 120 Herblore + the cape.

## Implemented (with wiki sources)
1. **Recipe completeness** (P1). All 565 wiki Herblore recipe rows diffed against the admitted cache records; the table
   `resources/native950/herblore-wiki-completeness-950.tsv` lists each one as `ADMITTED <record>` (332) or with its reason
   (Daemonheim 55, quest-only 43, minigame 44, Lunar spell variants 22, served elsewhere 15, not built / not Herblore 54).
   Newly admitted (quest gates coded as one predicate each, ungated because the quests are not native):
   - Antisanguine (3) 60689: level 15, 55 XP (wiki Antisanguine; Hearts of Sanguine).
   - Super antisanguine (3) 64021: 55, 125 XP (Heralds of Crimson, partial). Extreme antisanguine (3) 64029: 85, 210 XP.
   - Relicym's balm (3) 4844: 8, 40 XP (Zogre Flesh Eaters). Its mix was already admitted but the balm was not.
   - Sanfew chain: Mixture - step 1 (3) 10911 65/47.5, step 2 (3) 10919 65/52.5, Sanfew serum (3) 10927 65/60. The struct
     inputs are pinned to the 3-dose base potion, so a 1-dose mixture cannot be upgraded to 3 doses.
   - Guthix balance: "Only a 3 dose restore potion may be used" (Guthix balance (unfinished)). The six 1/2/4-dose cache
     records were removed, and the finished potion now pays **50 XP** (wiki Creation: skill1exp = 50; the cache says 25).
   - Adrenaline renewal from enhanced replenishment (51048-51050): **1,243 XP** (Template:Adrenaline renewal potion/creation;
     the cache says 1,243.7).
   - Loader: `Native950HerbloreAssets.build` calls `Native950HerbloreSkills11P2.adjust` (wiki XP, gates, batch timing).
2. **Herblore master cape batches** (P1; Template:Skill cape perks, Herblore master cape, Overload). Records 48967 / 49016 /
   49041 give 5 overloads from 4 sets (4,000 XP), 4 supreme overloads from 3 sets (1,800 XP) and 5 elder overloads from
   4 sets (3,400 XP). Output counts come from cache param 3860. Time is x4/x3 ("time required is multiplied"). They need
   the Herblore master cape 31278 worn and 120 Herblore. They appear in the make-X list only while the perk is active.
   The native "Batch of ..." make-X displays map only to batch rows (one marked hook in `Native950ProductionMenu.match`).
   Empty vials return as 24 in - 5 out = 19.
3. **Weapon poison lifecycle** (P1).
   - The timer survives logout (Buffs and debuffs, 13 April 2015: "The buff timer for weapon poison will now persist through
     logouts"). It is stored in FeatureState **tag 151**.
   - Death clears it (hook in `Native950PotionEffects.restoreAfterReset`).
   - Cinderbane gloves 41106/41108: tier 2 on their own, +1 tier with weapon poison, tier 5 = 40% (Poison). Each poison hit
     has a 1/8 chance to refresh the poison and deal an extra hit, which can chain.
   - Ability hits on boss-framework creatures now proc poison (hook in `Native950BossCombat.abilityHit`).
4. **Wasteless Herblore speed-up** (Scroll of cleansing): with a 1-in-8 roll the next queued potion is made one tick
   faster, with the wiki message. Tar is excluded, and **pass-1 bug fixed**: tar no longer saves swamp tar ("not affected by
   the scroll: ... tar"). The Sanfew/Mixture base potion that the cache lists last is never "saved".
5. **Decanting extras** (Decanting table).
   - Barbarian mixes (cap 2), powerbursts (powerburst vials returned or supplied), and calquat kegs (normal and mature, 4-dose
     option only, empty kegs handed back, never supplied).
   - Ogre flasks combine to 6 and the emptied flask is taken.
   - Fee = max(2 coins, GE guide price) per supplied container. It is still 2 today for vials, juju vials and powerburst vials.
   - Bob Barter (herbs) spawn added at the Grand Exchange pin (3148, 3498, 0; Bucket coordinates).
6. **Juju extras.**
   - **Pass-1 bug fixed**: the perfect juju fishing potion also gives the 1/3 raw baron shark.
   - Perfect juju mining: a consumed stone spirit refills mining stamina (one marked line in legacy `Mining.java`).
   - Juju cooking potion on a baked potato makes a strange potato (Cooking 1, 1 XP, one dose, the last dose leaves a juju
     vial). Strange potato + tuna and corn makes juju gumbo (Cooking 68, 50 XP). Both values are wiki values and the cache
     records 19950/19949 agree.
7. **Portable well**: the extra-potion chance doubles with a Brooch of the Gods (Portable well). This was missing in pass 1.
8. **Flash Powder Factory** (the Herblore D&D; `Native950HerbloreFlashFactory`, an activity of sys:distractions).
   - Brian O'Richard 14706 stands in the Rogues' Den (3038, 4968): Talk to / Quick start / Claim rewards.
   - Entry needs 75 Thieving, 75 Agility and 50 Herblore (base levels), no familiar, not skulled.
   - The arena is the real cache template (region 12110, plane 1).
   - Starting kit: 6 catalytic powder (+3 with factory trousers), 3 refining apparatus, both pressure flasks and the sealed
     funnel.
   - Reagent machines A and B are driven per player through their multiloc varbits 5549-5556. Charge machines use varbits
     5558-5565: +10% for 100 s, 2 active, 20% at most.
   - Mixer score = floor(100 x (1 + charge + 2.5% per apparatus (max 6) + 1% residue per batch + 10% full factory outfit
     at 120+)).
   - Catalyst machine: 2 powder per Unlock, 1.5-minute cooldown, success from the wiki Thieving chart.
   - Obstacles and pressure doors cross to the far side. Fallen rubble gives powder 1-3, apparatus, or a rogue piece
     (1/1000, or 1/100 with a factory or rogue mask).
   - A game lasts 15 minutes (+2 with the factory top) or until the catalytic powder runs out. Abandon/Drop of any factory
     item leaves the game.
   - Brian points = floor(score x 0.1428), at most 180 per game, 50,000 held (persisted in the D&D key store).
   - Reward shop at wiki prices: factory outfit, rogue kit, botanist's outfit, mask add-on, and Thieving/Agility XP.
     Botanist's mask add-on + botanist's mask makes the modified botanist's mask.

## Pass-1 values re-checked against fresh pages (29 Sep)
Poisonous durations 2.5/5/10/12 min; 1/8 proc; 9.6 s x 18 hits; tier % 20/25/30/35 (+40); 65-130% factor; mix heals 300/600;
botanist 1%/6%; modified mask 5%; portable well +10%/5%; Wasteless 10% save; juju mining 10%; juju fishing 1/3; perfect juju
fishing +10%; Herblore cape clean-all; decanting 2 coins; barbarian mix levels/XP (26 rows). All matched except the fixes above
(perfect juju fishing baron shark, tar Wasteless, Guthix balance, renewal 1243, brooch doubling).

## Ids (verified by name in dumps / cache at startup)
60689, 64021, 64029, 4844, 10911/10919/10927 (+ doses 10909-10923), 60327 Sanguine matter, 63938 Exalted essence, 63992
Mourning lily, 10937 Nail beast nails; batches 48967/49016/49041, master cape 31278; cinderbane gloves 41106/41108;
powerbursts 49055-49101/50880-50886, powerburst vial 48960; kegs 5771-5849 and mature 5851-5929, calquat keg 5769; ogre flasks
38399-38404, 47604-47656; juju cooking 20007-20010, juju vial 19996, baked potato 6701, strange potato 19950, tuna and corn
7068, juju gumbo 19949; Brooch of the Gods 50462/50464; FPF: Brian 14706, objects 64637-64694, items 22950-22962, 5553-5558,
34919.

## Shared-file insertions (all marked `// SKILLS11P2 herblore:`)
- `Native950ProductionAction.delay` (Wasteless speed-up, 1 line).
- `Native950ProductionMenu.match` (batch display mapping, 1 line).
- `Native950FeatureState.decode` (tag 151 validation, 1 line).
- `Native950PotionEffects.restoreAfterReset` (death clears the weapon poison timer; wrapper + 1 call).
- `Native950BossCombat.abilityHit` (weapon poison proc on boss ability hits; the existing line split to add 1 call).
- `Native950BSysDistractions.defaults` (Flash Powder Factory activity, 1 line).
- `content/.../mining/Mining.java` (perfect juju mining stamina, 1 line).
- `data/npcs/spawns.json`: 1 appended row (Bob Barter (herbs) 6524 at 3148,3498,0). JSON has no comments, so it carries no
  marker.
- Own files: Native950Herblore(+Assets, Boosts, Decanting, Juju, WeaponPoison, HerbloreAcceptance), herblore-recipes-950.tsv
  (-6 +10 rows), herblore-fourthpass-950.properties (+30 pins), new herblore-wiki-completeness-950.tsv.
- **Shared counters**: `Native950ProductionThirdPassAcceptance` herblore 304 -> **308** (+10 -6 +0), ordinary 364 -> **369** (+5
  juju cooking rows). That program still fails first on the known "Expected443 crafting recipes, got 725" line.
- Tests: `Native950HerbloreTablesTest` contract updated for batch rows (returns <= 30; batch records may override the output
  count).

## Save tags / modules
FeatureState tag **151** (weapon poison: version, tier, ticks left), validated in decode. Brian points are stored under the
D&D key store ("flash.points", tag 90, owned by sys:distractions). No module row added (the existing sys:distractions row
190 carries the factory).

## Tests
- `Native950HerbloreSkills11P2Acceptance` (new): **PASS, 128 checks**. Would fail on master (no such rows, routes, tag or
  activity there).
- JUnit `Native950HerbloreSkills11P2Test` (5 tests: completeness table 565 rows / 332 admitted with wiki level+XP, pass-2
  rows, poison tier 5 + tag 151, speed-up constants, decanting ladders). Herblore JUnit trio: OK (32 tests).
- JUnit gate (full build): **OK (3265 tests, 356 suites)** = baseline 3260/355 + the 5 new tests.
- Acceptance gate (full build, 24 programs): PASS - HerbloreSkills11, HerbloreSkills11P2, Potions, Powerbursts,
  Production, ProductionUi, ProductionSecondPass, Dnd, DndPass2, Mining, MiningFourthPass, Melee, MeleeExpansion,
  NecromancyAbility, BRasial, BKalphiteQueen, BGwd1, QJunglePotion, WitchsPotion, FishingCooking.
  Herblore: it failed in the first gate run because its row sweep started the batch rows without the cape. The sweep was
  fixed (f6cdbca), and it PASSES in the gate on the rebuilt full tree (HerbloreSkills11P2 was rerun there too: PASS).
  Known failing with the same first error as baseline: ProductionThirdPass (crafting 443/725), World (NPC 20112 source
  rows), CityPopulation (needs a fresh JVM).
- `q_compile_full herblore` OK; `q_check_eol herblore` 0 rewritten files.

## Approximations (wiki silent)
- Weapon poison timer paused while logged out. Death clears it: the wiki is silent for weapon poison, but Incite needed a
  patch to persist through death. The cinderbane "guaranteed activation within 16 ticks" is marked Clarify on the wiki and
  is not built.
- Juju cooking cadence is 1 tick.
- FPF:
  - One shared arena, not shard instances.
  - Pressure doors are always open (the call-button / clockwise lock cycle is not built) and obstacles always succeed
    (4-tick lock; no fail rates are published).
  - No player pickpocketing.
  - Herblore XP per batch = 1 x Herblore level (the wiki only says "scaled based on your Herblore level").
  - The active reagent machines move after every batch.
  - Rubble spawns 1/8 per obstacle; the nothing/powder/apparatus split is 40/30/30 (25/37.5/37.5 with the mask); up to 7
    searches.
  - Bought XP is added directly rather than as a lamp.
  - An outfit piece that is already owned is refused.
  - Arrival is a random corner.

## Still missing vs the wiki
- Quest-only potions whose quests are not native (Serum 207/208, Goblin potion, Lunar Diplomacy vials, Dig Site chemicals,
  Super/Extreme Guthix balance, Empowered antisanguine, ...). All are listed in the completeness table.
- Granny Rowan's unfinished overloads and their batch finishing (Botanist's Workbench, Fort).
- Imp repellent, neem oil, troll potion (no cache production record). Blessed flask.
- Herblore master cape via max cape or skillcape rack. Duel clearing of Poisonous (duels not native).
- Clan representative decanting (the cache gives it only Talk to).
- FPF call buttons/door cycle, pickpocketing, rogue kit use.
- Herblore Habitat farming/building side (the jadinko D&D exists).

## LIVE checks (dev commands)
- `;;nxt level 15 120`, wear `;;item 31278`, `;;item 15309 4` ... (all six extremes x4) + `;;item 269 4`, then use one on
  the torstol: the make-X lists "Batch of overload (3)"; 5 overloads for 4,000 XP.
- `;;item 49121` Apply, relog: the Poisonous buff comes back; die: it is gone. Wear `;;item 41106` and attack a goblin: tier
  2 poison.
- `;;npc 6524` or visit the GE (3148,3498): decant `;;item 11431 2` (Two doses), `;;item 5781 2` (Four doses), ogre
  flasks.
- Rogues' Den (3038,4968,0): Brian O'Richard, Quick start with 75 Thieving/Agility and 50 Herblore. Mix at the mixers,
  then Abandon, then Claim rewards for botanist's outfit pieces.
- `;;item 6701` + `;;item 20007` -> strange potato; `;;item 7068` -> juju gumbo (68 Cooking).

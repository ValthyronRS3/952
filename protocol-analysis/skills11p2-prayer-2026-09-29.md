<!-- skills11p2 prayer report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Prayer (29 Sep 2026)

Branch q2/prayer, head 8a224f6, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked these against the wiki, and all match:
  - The Fort chapel altar gives 200 / 250 / 300% by tier.
  - The burners last 15 / 18 / 21 s and save 3 / 6 / 10% (Template:Chapel tiers).
  - At tier 3 the altar options add Swap Prayers (Altar (Fort Forinthry)).
- The Deflect decision (the individual curse pages win) is accepted. Native950CursePrayerAcceptance comes off the
  known-failing list.
- Merge: the Interactions hunks (Hefin monk claim, chapel dispatch) were unioned. The Prayer.java hooks merged cleanly.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Prayer report (29 Sep 2026)

Branch `q2/prayer` (worktree `temp/skills11p2/wt/prayer`), base f15ca7d, head **8a224f6**, 7 commits, 24 files
(+1504/-42). Wiki pages fetched 29 Sep 2026 into `temp/skills11p2/wiki/` (raw wikitext; sweep copies `*.p2sweep`).

## 1. Pass-1 sweep (P1)
- **Levels and drains of all 73 catalogue rows** (28 normal incl. tiers, 45 curses) re-fetched and compared with the
  cache structs (param 2807 level, 2945 drain) - `tools/prayer/PrayerCatalogueProbe.java` + a python sweep. Every level
  matches. Every flat drain matches. The seven tier-2 prayers read `drain = 40` per minute, `drain2 = 1.5` seconds on the
  wiki, and pass 1 implements that. Super Charge (`drain = 50`, `drain2 = 1.5`) and Hand of Fate (`drain = 10`,
  `drain2 = 1.5`) have infoboxes that disagree with themselves. Pass 1 followed the per-minute field (50 a minute and
  10 a minute), and I left that as it is. The cache gives 50 a minute for every tier 2. **No value changed.** The owner
  should look at this if the wiki fixes those two infoboxes.
- Cleansing crystal (2,100 + 19 x 275 + 2,475), Dragon Rider amulet list, the three necklace tables, Rapid Restore
  ("2x restore rate for all stats except Summoning and Prayer") and the Ectoplasmator (4.5 / 15) all still match the
  wiki. **New from the Cleansing crystal page:** "The experience received can also be increased by wearing the first age
  outfit". This is now applied (see 3.4).
- **Deflect decision (written):** the four individual pages (Deflect Melee, Magic, Ranged and Necromancy, the last one
  edited in May 2026) all say "a 67% chance to reflect ... 10% of the damage the attack would have done if not blocked".
  The family page "Deflection curses" says "approximately 60%" and "10% of the **blocked** damage". **Decision: the
  individual pages win.** They give an exact rate where the family page estimates, and four pages agree against one.
  `Native950CombatPrayer.reflected` already implemented this (its doc comment now cites the decision).
  `Native950CursePrayerAcceptance` asserted the family-page model and was on the known-failing list. I updated its two
  assertions (Deflect Necromancy: 100 -> 10 at roll 0.66 and 0 at 0.67; Deflect Melee: returned == blow / 10), and it
  now **PASSES** (it no longer belongs on `known-failing-acceptances.txt`).

## 2. Shared capability (owner): multi-child multiloc altars + Fort Forinthry chapel
- `prayer-altars-950.tsv` has a new `multi` row type, `multi id varbit children(by value, '-' = none) fort-site name`,
  and an optional 13th altar column `ashes=<opt>;swap=<opt>;chapel=<tier>`. `Native950PrayerAltars` resolves
  `transforms[value]`. A fort-linked parent takes its value from **`Native950ConstructionFort.state(p).tier("chapel")`**
  (read-only): 0 = unbuilt, which draws planks, so there is no altar. Tiers 1 and 2 are used as they are. At tier 3 the
  decor value 3-9 comes from varbit 52503 (Saradomin 3 when unset). `verifyCacheBindings` checks every child against the
  cache transforms. Construction does not need to do anything.
- Cache facts (probe `tools/prayer/FortChapelProbe.java`):
  - Altar parent 124893 at 3332,3560,0 (3x1, varbit 52503 = the chapel site varbit that Construction publishes).
    Transforms: [112123 Planks, 124844 T1, 114831 T2, 112124 Saradomin, 112125 Zamorak, 112126 Guthix, 112127 Zaros,
    112128 Armadyl, 125889 Icthlarin, 131053 Amascut]. These match the wiki "Altar (Fort Forinthry)" ids.
  - Children options: Pray-at / Offer Bones / Offer Ashes, plus Swap Prayers at tier 3.
  - Burner parent 124894 at (3331,3563) and (3331,3559): [124874 Rock, 112129, 112130, 112131-112135, 127731, 131054],
    options Burn Herbs / Inspect.
  - All ids were checked by name in dumps/objects.txt and SHA-256 pinned in `prayer-fourthpass-950.properties`.
- **Offering** ("Template:Chapel tiers"): 200% at tier 1, 250% at tier 2, 300% at tier 3, carried as the child rows'
  percentages. "Offer Bones" offers bones only and "Offer Ashes" offers ashes only ("only automatically offer items of
  the same type"). Transcript lines: "The gods accept your offering.", "Divine intervention saves your offering.",
  "You do not have any bones/ashes to offer."
- **Chapel Burners** (`Native950PrayerChapel`):
  - Burn Herbs takes every carried clean herb, noted ones included (19 herb ids checked by name). Each herb adds 15, 18
    or 21 s depending on the **adding** player's tier. It is one timer shared by the world and both burners, capped at
    168 h.
  - While the burners are lit, an offering is saved with a 3/6/10% chance by the **offering** player's tier. A saved
    offering still gives its XP.
  - Burn Herbs and Inspect use the transcript messages.
- **Swap Prayers** (tier 3): recharges first ("You boost your Prayer points." / "You already have full Prayer points."),
  then asks "Change from prayers to curses?" with the transcript answers and lines. Curses have The Temple at Senntisten
  gate coded (open while that quest is not native).

## 3. Implemented (P1-P2)
1. **Light Form / Dark Form** (wiki "Light Form", "Dark Form").
   - Both curses now activate at 80 (catalogue requirement) and drain 0.2 s a point (300 a minute).
   - They exclude each other through the engine's forms group.
   - The Light Within gate is coded through `Native950HousingPortals.questRefusal`, so it is open while that quest is
     not native.
   - Light Form drains 150 a minute with a grace of the elves (44548 / 44550) worn.
   - API: `Native950PrayerForms.darkForm(p)` / `lightForm(p)`. **Magic reads Dark Form** for the Ancient 10% -> 20%
     chance. That hook is Magic's file (`Native950AncientMagicks.ABILITY_CHANCE`) and I did not wire it here.
   - Legacy (non-native) players still refuse both curses.
2. **Attuned ectoplasmator** 32339 / degraded 32340 / ghostly essence 32341 (wiki "Attuned ectoplasmator", "Ghostly
   essence", "Transcript:Attuned ectoplasmator"):
   - 100 essence on an ectoplasmator gives 1,000 charges. Recharging gives 10 charges per essence, only while at 4,999
     or less (maximum 5,009).
   - A kill gives 15 XP for the ghost group and 72 XP for the spectre group. Demonic ashes are auto-scattered at their
     scatter XP (4 / 12.5 / 62.5 / 90 / 200).
   - Necklace restores use the table's equivalents (100 / 150; ashes 50 / 100 / 150 / 150 / 150), capped at 50 / 100 /
     150 per necklace, with the holy wrench's +10%.
   - Each ghost or ash uses one charge. There is a warning at 50 charges, and at 0 the item turns into the degraded
     form. "Check charges" is supported from the inventory and when worn.
   - Charges are saved in FeatureState **tag 160**.
3. **Hefin monks' cleansing crystals** (wiki "Cleansing crystal"): 110,000 each, stock 30, +1 every 10 s, sold by
   "Trade with" on Hefin monk 20270/20271. It uses a chat menu, **not the retail shop interface**, because the native
   shop roster is a shared, pinned system. A cleansing crystal can now also be used on the Corrupted Seren Stone
   (item-on-object mode 160).
4. **First age outfit** (wiki "First age outfit"; "Template:Skill cape perks" Prayer):
   - +1% per piece and +1% for the full set (6%) on burying, scattering, altar offerings and cleansing crystals. It
     does not apply at the Ectofuntus or to ectoplasmator XP (wiki).
   - A worn Prayer cape counts as the cape piece when a first age cape (27588) is owned (inventory, bank or worn).
   - Modified first age tiara 34925: 2% chance to save a bone or ash on burials, scatters and altar offerings.
5. **Prayer cape POH perk:** already native (`Native950HousingBurners.prayerCape` gives +100 = two lit burners). I
   asserted it, and it is correct against the wiki.
6. Remains: **chewed bones, damaged dinosaur bones and big doggy bones are DROPPED.** The wiki says chewed bones "cannot
   be buried" (they are for pyre ships), damaged dinosaur bones "cannot be buried or offered at altars", and big doggy
   bones are a Halloween hand-in. The remains table was already right to leave them out.
7. **Bonecrusher audit:** all 20 rows of the wiki's bone table (normal / animal / dragon) match
   `drop-cleaners-950.tsv` exactly.

## 4. Shared-file insertions (all marked `// SKILLS11P2 prayer:`)
- `Native950Interactions.java` (7 lines):
  - chapel object-option dispatch before the ordinary altar branch
  - Hefin monk NPC accept and dispatch
  - essence-on-ectoplasmator item-on-item line
  - "Check charges" (inventory and worn)
  - crystal-on-stone item-on-object mode 160 (accept and dispatch)
- `Prayer.java`:
  - the Seren-form refusal line now keeps 20/21 refused only for legacy players
  - one `formAllowed` gate line
  - two `drainInterval` lines (Light Form + grace of the elves)
- `Native950DropCleaners.java` (1 line): attuned ectoplasmator ash scatter.
- `Native950FeatureState.java` (1 line): tag 160 validation.
- Prayer-owned files edited:
  - Native950Prayer, Native950PrayerAltars, Native950PrayerForms, Native950PrayerEquipment, Native950PrayerCleansing,
    Native950PrayerIcons and Native950CombatPrayer (doc only)
  - Native950CursePrayerAcceptance
  - `prayer-altars-950.tsv` (+9 altar rows, +1 multi row) and `prayer-fourthpass-950.properties` (+21 pins)
  - Native950PrayerTablesTest (row count 25 -> 34, the 150% rule now excludes the chapel rows, parent set +124893)
- New files: Native950PrayerChapel, Native950PrayerOutfit, Native950PrayerAttuned, Native950PrayerHefinShop,
  Native950PrayerSkills11P2Acceptance, tests/modern947/Native950PrayerSkills11P2Test, and the probes FortChapelProbe,
  PrayerP2PinProbe and HefinMonkProbe (all in tools/prayer).
- No module id, no spawns/map rows, no shared acceptance counters changed.
- Save tag 160: version 1 + int charges, validated so that a corrupt field is dropped on its own.

## 5. Tests
- JUnit gate (full build out/prayer-full): **OK 3266 tests, 356 suites** (baseline 3260/355 plus the 6 new
  `Native950PrayerSkills11P2Test` tests).
- New `Native950PrayerSkills11P2Acceptance`: **PASS, 22 checks**, and it fails on master for every section. It covers:
  - unbuilt chapel refused
  - tier 1/2/3 offering (2 x 9 / 2 x 37.5 / 2 x 216 XP)
  - encrypted Pray-at, Offer Bones and Offer Ashes clicks on the drawn child 124844
  - Swap Prayers at tier 3
  - burners: 5 herbs at tier 2 = 90 s, a tier-3 herb adds 21 s, pinned roll 0.05 saves at tiers 2 and 3 but not 1, and
    no save when unlit
  - Dark Form refused at 79 and active at 80; Light Form and Dark Form exclusive; Light Form 300 a minute, 150 with
    grace
  - deflect 67% / 10% of unblocked
  - attuned: creation, 15 XP + 100 points and 72 XP + 150 points, infernal ashes 62.5 XP capped at 50 points by the
    twisted bird skull, recharge limit, degrade
  - outfit: 4% without an owned first age cape, 6% with one, big bones 15.9
  - Prayer cape POH +100
  - Hefin shop: 2 crystals for 220,000, stock 28
- Related acceptances (gate accept, full build): **18/18 PASS**. PrayerSkills11P2, PrayerSkills11, Prayer,
  PrayerFourthPass, PrayerBook, PrayerIcon, PrayerIconCrowd, PrayerCodex, **CursePrayer (known-failing on baseline ->
  PASS)**, DropCleaners, ConstructionSkills11, Shop, Potions, Skillingfix, InventionSpringCleaner,
  InventionSupportDevices, HousingPoh, FourFeatures.
- `q_check_eol prayer`: 0 rewritten files.

## 6. Still missing vs the wiki
- **Protect / Deflect Necromancy overhead icons: NOT DONE, because the cache has no evidence for them.** Every group-440
  file 0-28 that a creature uses belongs to a pre-2023 NPC. No NPC in 2721 uses any head-icon group other than 439/440,
  and the two catalogue structs carry no head-icon param. This is documented in `Native950PrayerIcons`.
- The Dark Form effect itself lives in Magic's `Native950AncientMagicks`, and Light Form's skilling-spell doubling needs
  Crystallise / Crystal Mask / Prism of Dowsing / Rapid Growth. Both are Magic's. The Dark Facet of Grace (Light Form
  drain negated) is not built because there is no enchantment system.
- Hefin shop: no retail shop interface (chat menu). Chapel decor customisation (Father Flint "Customise") is
  Construction's; the altar already follows decor varbit values 4-9 if they are ever set.
- First age outfit bonus on POH altar offerings and on the bonecrusher is not applied. Those award sites are single
  Construction and shared lines. Burying, scattering, public altars, the fort chapel and cleansing all get it.
- The "switch back at all altars" preference from the Pray-at transcript and the per-type herb confirmation prompt are
  not built. Ectoplasmator essence uses the most that fits (no amount prompt).
- Voice of Seren +20% cleansing: there is no Voice of Seren system. Teamwork Protection and Soul Link need a second
  player. Leech Run Energy, Sap/Leech Adrenaline and Smite are PvP-only per their pages. All of these stay refused or
  unchanged.
- Bonecrusher "death spawn" accursed-ash exception and the chewed-bones pyre-ship bonus: not built (no pyre ship
  system).

## 7. Approximations (all marked APPROX in code)
- The chapel burner timer is held in memory and a restart clears it. "[time]" in the burner messages is written as
  hours/minutes/seconds. The Burn Herbs animation reuses the pinned 827.
- First age outfit stacking: the outfit percentage multiplies the act's XP (base x altar percentage). The wiki does not
  say how it stacks.
- Attuned ectoplasmator: one charge store per player (tag 160), not item state, because the native containers refuse
  charged items. The creation, full-charge and no-coins/stock texts are APPROX. Death wing (only in the standard table)
  is treated as the ghost group.
- Hefin shop: the menu wording and refusal texts; the stock timer is in memory.

## 8. Live checks (after sync/deploy; `;;nxt` commands)
- Build the Fort chapel (Construction fort blueprints), go to the chapel altar at 3332,3560. At tier 1, offering bones
  gives 9 XP each (Offer Bones). Offer Ashes offers only ashes. At tier 3 the altar shows Swap Prayers.
- Burn clean herbs at a Chapel Burner, then use Inspect to see the remaining time. While it is lit, offerings sometimes
  show "Divine intervention saves your offering." (3/6/10%).
- `;;nxt level` Prayer 80, switch to curses: Light Form and Dark Form both activate and replace each other.
- Use 100 ghostly essence (32341) on an ectoplasmator (25354), then kill a Ghost: 15 XP. Kill a demon with infernal
  ashes: they are scattered automatically for 62.5 XP.
- Wear the full First age outfit and bury big bones: 15.9 XP.
- Talk-to option "Trade with" on a Hefin monk in the cathedral: buy cleansing crystals for 110,000 coins each, then use
  one on the Corrupted Seren Stone.

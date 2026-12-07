# SKILLS11 - Prayer report (28 Sep 2026)

Branch `q/prayer` (worktree `temp/skills11/wt/prayer`), base 9158f99, head see `status/prayer.md`. 6 commits.
Wiki source: runescape.wiki raw pages + Bucket `infobox_prayer` (fetched 28 Sep 2026, cached in `temp/skills11/wiki/`).

## 1. Audit (every prayer and curse vs the wiki)
Source: `bucket('infobox_prayer')` (the data behind the wiki's Prayers / Ancient Curses tables: level, drain, drain2,
effect) and the individual prayer pages; code: `Prayer.java`, `Native950CombatPrayer`, `Native950Fortitude`,
`Native950EclipsedSoul`, `Native950Vitals`, `Native950PrayerForms`. Cache: enum 6759/6760 structs probed by
`tools/prayer/PrayerCatalogueProbe.java`.

| area | wiki | code before | result |
|---|---|---|---|
| Drain formula | interval x 100/max(100-bonus,0), max 6 s (Prayer points#Prayer drain) | same | OK (asserted at bonus 0 and 5 in acceptance, 0/20/100 in JUnit) |
| Flat drain, 21 normal + 45 curses | drain2 per row | same | OK |
| Tier levels of the 9 tiered prayers | per prayer: Thick Skin 1/10/28, Burst of Strength 4/13/31, Clarity 7/16/34, Sharp Eye & Unstoppable Force 8/26/44, Mystic Will & Charge 9/27/45, Decay & Hand of Judgement 10/28/46 (cache params 2963/2965/2967 agree) | 910 thresholds 10/28 for the seven old ones | **FIXED** |
| Tier boost | +2/+4/+6 (levels or %) | same values, wrong levels | FIXED with the tiers |
| Tier drain | tier1 6 s, tier3 0.6 s, tier2 1.5 s except Super Charge 1.2 s and Hand of Fate 6 s | 1.5 s for every tier 2, by 10/28 | **FIXED** |
| Rapid Restore | 2x restore for all skills except Constitution/Prayer/Summoning, "restores boosted stats at a 2x rate as well" | only drained stats 2x, Prayer/Constitution doubled | **FIXED** (native players) |
| Rapid Heal / Rapid Renewal | 3 s / 1.2 s out of combat | Native950Vitals: 5 / 2 ticks | OK |
| Protect Item | +1 kept item | Native950DeathProtection/Ledger | OK |
| Redemption / Retribution / Wrath | 25x / 15x (3x3) / 25x (5x5) Prayer level | Native950CombatPrayer | OK |
| Smite, Soul Split | 10% heal, 2k/4k diminishing, 25% cap; Smite PvP | Native950CombatPrayer | OK (Smite PvP-only) |
| Saps/leeches/Turmoil/Malevolence/Necromancy curses | wiki ranges | DRAINS/LEECH_BOOSTS tables | OK |
| Deflect curses | Deflect Melee page: 67%, 10% of unblocked; Deflection curses page: ~60%, 10% of blocked | 67%, 10% of unblocked | the two wiki pages disagree; code follows the individual pages. `Native950CursePrayerAcceptance` (known-failing on master) still asserts the family-page model - left as is (not a regression, same failure as baseline) |
| Berserker | boosted stats last 15% longer | 3/23 skip chance | OK |
| Fortitude, Eclipsed Soul, Divine Rage, Superheat Form, Chronicle Attraction | wiki | Native950Fortitude / EclipsedSoul / PrayerForms | OK as documented there |
| Light/Dark Form, Soul Link, Teamwork Protection, Leech Run Energy, Sap/Leech Adrenaline, Smite | need spell-effect chances or a second player (PvP) | refused | kept refused (wiki: no PvM effect / missing system) |

## 2. Implemented (with wiki citations)
1. **Per-prayer tiers + drain** - `Native950PrayerTiers` (new): tier levels, +2/+4/+6 boosts and the wiki drain2 per
   tier. `Prayer.getBuffByTier` and new `Prayer.getDrainRateByTier` use it for native players (legacy players keep
   `getBuffByLevel`). Wiki: "Prayers" (infobox_prayer), each tier page. Note: the wiki gives Hand of Fate 10/min
   (6 s) while the cache param 2945 says 50/min for every tier two; the wiki wins, recorded here.
2. **Rapid Restore** - `Native950PrayerEffects.restoreSteps/decaySteps`, hooked into `World.addRestoreSkillsTask`.
   Wiki "Rapid Restore".
3. **Cleansing crystals** - `Native950PrayerCleansing` (new): object 94048 "Corrupted Seren Stone" option Cleanse
   (probed in this cache at 2189,3447 plane 1 by `tools/prayer/SerenStoneProbe.java`), item 32615, 75 Prayer,
   2,100 at the start, 19 x 275 every 10 ticks from tick 5, 2,475 at tick 190 = 9,800; crystal consumed at the
   start, an interruption loses the rest; Tirannwn quiver 3/4 (33721/33722) auto-continues. Wiki "Cleansing
   crystal", "Corrupted Seren Stone".
4. **Dungeoneering bone necklaces** - `Native950PrayerEquipment` (new): twisted bird skull 19886 / split dragontooth
   19887 / demon horn 19888 restore 50/100/150 per wiki list on a Bury and through the bonecrusher; holy wrench 6714
   +10% (Pieces of Hate gate coded, open: quest not native). Wiki: the three necklace pages.
5. **Dragon Rider amulet** 30929 - 2x burial XP for dragon, baby dragon, frost, hardened, reinforced dragon and
   dragonkin bones by hand or bonecrusher; takes priority over powder of burials and the auto-sanctifier.
   Wiki "Dragon Rider amulet".
6. **Ectoplasmator** 25354 (backpack or pocket) - 4.5 XP per ghost/ghast/banshee/tortured soul/shade/death wing,
   15 XP per aberrant spectre/spiritual mage-ranger-warrior/Barrows brother/tormented wraith/revenant/risen ghost,
   matched by NPC name on a native kill. Wiki "Ectoplasmator" (Prayer experience table).
7. **Prayer cape Boost** - with full prayer points, raises them 990 -> 1,000. Wiki "Prayer points", "Prayer cape".

Ids verified by name in dumps/items.txt, npcs.txt, objects.txt (2721): 526/528/530/532/534/536/3125/4834/14793/
6729/6812/18832/30209/35008/35010/48075/51858 bones, 19886-19888, 30929, 6714, 25354, 32615, 33721/33722, object
94048, NPCs Ghost 103, Aberrant spectre 1604.

## 3. Shared-file insertions (all marked `// SKILLS11 prayer`)
- `game/com/rs/game/player/Prayer.java`: 7 `getBuffByLevel()` -> `getBuffByTier(n)` on the one buff line (+ marker
  comment), 3 lines in `getBuffByTier`, new `getDrainRateByTier` method, 2 drain-rate lines call it.
- `game/com/rs/game/World.java` (`addRestoreSkillsTask`): 3 inserted lines + 3 changed conditions (loop bound,
  `time == 0` -> `time < decayTimes`, restore guarded by `time < restoreTimes`); legacy arithmetic unchanged.
- `Native950Interactions.java`: 1 line in the object-option accept list, 1 `else if` dispatch line.
- `Native950DropCleaners.java` (`consume`): 3 lines (Dragon Rider x2, necklaces) + `!rider` on the sanctifier call.
- `Native950Loot.java` (`createDeathDrops`): 1 line (ectoplasmator).
- `Native950SkillcapeBoost.java` (`boost`): 1 line (cape points).
- `Native950Prayer.java` (own file): Dragon Rider / necklace in `offer`.
No FeatureState tags used (160-164 untouched), no module id, no spawns/map rows, no shared acceptance counters.

## 4. Tests
- JUnit new `tests/modern947/Native950PrayerSkills11Test` (12 tests). Gate: **OK 3199 tests** (baseline 3187 + 12).
- New acceptance `Native950PrayerSkills11Acceptance`: **PASS** (15 checks: Burst of Strength +2% and 10/min at 12,
  Superhuman Strength +4% and 40/min at 13, Super Charge 50/min, Protect from Melee at bonus 0 (150/min) and 5
  (142/min), Rapid Restore, cleansing refusal/full 9,800/interrupted 2,650, demon horn 150, holy wrench 110, Dragon
  Rider 144 over powder, bonecrusher + split dragontooth 100 and Dragon Rider 380, ectoplasmator 4.5/15). Fails on
  master for every section.
- Related acceptances (gate accept, full build): PASS Native950PrayerAcceptance, PrayerFourthPass, PrayerBook,
  PrayerCodex, PrayerIcon, PrayerIconCrowd, DropCleaners, InventionSpringCleaner, Potions, Skillingfix,
  InventionSupportDevices. FAIL Native950CursePrayerAcceptance - known-failing on master, identical message
  ("Deflect Necromancy's return is not 10% of the blocked half"), see the Deflect row above.
- `q_check_eol prayer`: 0 rewritten files.

## 5. Still missing vs the wiki (and why)
- Attuned ectoplasmator (32339): charges (ghostly essence), ash auto-scatter and necklace restore from ghosts/ashes
  need a persisted charge store - not built.
- Hefin monks' cleansing crystal shop (110,000 each): native shops need a cache-pinned roster row - not built;
  Voice of Seren +20% (no Voice of Seren system).
- Overhead icons for Protect from / Deflect Necromancy: no cache evidence which head-icon file is Necromancy
  (Native950PrayerIcons documents this); still not sent.
- Cleansing: no animation/graphic (wiki names none), use-crystal-on-stone (only the "Cleanse" option is routed).
- Chewed bones / damaged dinosaur bones / big doggy bones not in the remains table (unchanged from the fourth pass).
- First age outfit bonus XP, Prayer brawling gloves: not built (generic XP-boost equipment, not Prayer-owned here).
- Deflect model disagreement between the two wiki pages (see audit) - left to the coordinator/user.

## 6. Approximations
- Cleansing refusal texts ("You need a Prayer level of 75 to cleanse the Seren Stone.", "You need a cleansing
  crystal ...") are APPROX (wiki silent). The ectoplasmator sends no chat line (wiki gives none).
- A tiered prayer below its tier-one level reads as tier one (the book refuses such an activation anyway).

## 7. Live checks (after sync/deploy; ;;nxt commands)
- `;;nxt level` Prayer 12, switch on Burst of Strength: the Stats panel melee damage shows +2%; at 13 it becomes +4%.
  Watch prayer points: 10 a minute at 12, 40 a minute at 13.
- Rapid Restore with a boosted stat: it falls 2 levels a minute.
- `;;nxt hefin`, walk to the cathedral stone (2189,3447, first floor), carry cleansing crystals (item 32615) at 75
  Prayer, click Cleanse: +2,100 immediately, +275 every 6 s, +2,475 at the end (9,800 total).
- Wear a demon horn necklace (19888) and bury dragon bones: +150 prayer points; with a bonecrusher kill dragons.
- Wear the Dragon Rider amulet (30929) and bury dragon bones: 144 XP.
- Carry an ectoplasmator (25354) and kill a Ghost: +4.5 Prayer XP.

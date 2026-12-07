# SKILLS15 Runecrafting - final report (5 Oct 2026)

Branch `b/runecrafting` in `temp/skills15/wt/runecrafting` (base master 58a416f). Audit: `status/runecrafting-audit.md`
(every wiki item vs the code, graded). Log: `status/runecrafting.md`. Authority: the current RS3 wiki (fetched into
`temp/skills15/wiki`); every cache id verified by name in `dumps/{items,npcs,objects}.txt` and pinned by SHA-256 in
`resources/native950/runecrafting-skills15-950.properties` (`Native950RunecraftingSkills15Assets`).

Commits (oldest first): 19ac4a6 audit probes; bfe70d7 altar crafting (sounds, bonuses, exalted essence, attuner, hood, tablets,
Locate, soul text); d500820 pins + varbit frames + acceptance; fab99ce Abyss outer ring + binding-rod Savvy; 495ff34
`--each-stage` negative-control mode; ee1390a Wizard Elriss rewards 779 + omni-talisman; 4886869 ethereal body WIP; 053ee97 rune
ethereal body finished + acceptance stage; (final) pouch essence pin test. Save tags used: 380 attuner, 381 wicked hood charges,
382 Elriss shown talismans, 383 ethereal body essence (384 free). Module id 212 unused (no `sys:` module needed).

## 1. What changed (item -> before -> after -> evidence -> test)

| # | item | before (master 58a416f) | after (b/runecrafting) | evidence (wiki page/section/quote; cache ids + grade) | test |
|---|---|---|---|---|---|
| 1 | Per-altar crafting sound | none (seq 791 has no frame sounds) | server sound per rune: air 45001, mind 45005, water 45003, earth 44992, fire 45000, body 44999, cosmic 44997, chaos 44995, astral 45004, nature 45002, law 44998, death 44993, blood 44994, soul 44996; Ourania plays the air sound | `File:Crafting <rune> runes.ogg` x14, each `{{Sound effect license|Runecrafting|id=N}}`; Ourania page uses "Crafting air runes.ogg". `RcSeqScan`: none of the 14 is a frame sound of any 950 sequence (so nothing doubles). Sound archives verified by `SkillFx`. CACHE-PROVEN (index 14) | Skills15Acceptance stage `sounds` (VORBIS_SOUND frames carry the id), `soul`, `exalted` |
| 2 | Soul altar binding text | "You attempt to bind the temple's power into Soul runes; you make N." | "You attempt to bind the temple's power into Soul runes." | `Template:Soul rune crafting` (exact line) | stage `soul` |
| 3 | Explorer's ring 2/3/4 worn (13561/13562/19760) | no effect | 10% chance of an extra rune per essence at air/water/earth/fire | `Runecrafting -> Achievement diary rewards`; `Air altar`: "a further 10% more runes when wearing the ring of imbuing or explorer's ring 2 (or higher)" | stage `bonuses` (pinned RNG: 20 essence -> 220 air) |
| 4 | Morytania legs 2/3/4 worn (24135-24137) / ethereal legs with the legs owned | no effect | 10% chance of an extra blood rune per essence | `Runecrafting -> Achievement diary rewards`; `-> Ethereal outfits` ("act as Morytania legs 2 if owned, at the blood altar") | stage `bonuses` (10 essence -> 20 blood) |
| 5 | Ardougne cloak 2/3/4 owned (15347/15349/19748) at Ourania | no effect | ~15% extra Ourania runes, no XP, cloak anywhere (bank counts) | `Ourania Runecrafting Altar -> Mechanics`: "rune output is increased by roughly 15%, though no extra experience is gained. The cloak does not need to be equipped or in the backpack" | stage `bonuses` (XP unchanged, runes 10 -> 20 with every chance hitting) |
| 6 | Hero's Welcome +5% runes | none | +5% runes, granted only when the quest is native AND complete (one predicate `heroesWelcome`) | `Runecrafting -> Other`: "a passive increase to crafted runes by 5% across the board" | JUnit-free predicate; exercised by every craft in the acceptance (quest not native -> no bonus) |
| 7 | Exalted essence 63938 | item unknown to the skill | 65 Runecrafting; x4 runes, x3 XP; one essence per 3 ticks after the ordinary essence; pouches and the ethereal body hold it; not at soul/necromancy altars; anima stones yes, powerburst no; refusal text APPROX | `Exalted essence`: "quadrupling the runes crafted and providing three times as much experience ... one at a time (3 tick per essence) ... requires level 65 Runecrafting ... can be put into runecrafting pouches"; `Runecrafting pouches` lead: "rune essence, pure essence, exalted essence, or impure essence". Item 63938 "Exalted essence" (dumps), pinned | stage `exalted` (level gate, 3 x 40 runes, XP = 3 x base x Savvy, 3-tick cadence, sound each); JUnit `Native950RunecraftingDivinationTest.pouchCapacities...` (ESSENCE pin updated) |
| 8 | Runic attuner 57519 + Runic Attunement | absent | worn off-hand (80 RC): +50% XP at the attuned altar (additive with Savvy), energy +1 per attuned craft, weighted reroll, +50% runes every 5, all altars every 7, teleport charge every 10 (one stored; worn/backpack "Teleport"), 1-4 magical thread every 25, +2,200% XP at 50 then reset; varbits 55991/55992/55993 drive the item tooltip and buff tooltip; buff struct 50212 on the bar; soul altar and Armadyl included | `Runic attuner` (Effects + trip table), `Transcript:Runic attuner` (tooltip + 8 messages, used verbatim), `Runic Attunement (status)` ("stacking additively"), update 29 Sep 2025. Cache: varbits 55991-55993 (varp 11831), dbtable 293 keys, scripts 19131/19132/11088, struct 50212 "Runic attuner - Attunement" - CACHE-PROVEN (`RcDbScan`, `cs2scan`) | stage `attuner` (25 trips: XP, runes, energy varbit, all-altars text at 7/14/21, teleport at 10, thread at 25, Teleport lands in the air temple, refusal text, 50th energy overload, non-attuned altar no bonus, buff entry add/remove) |
| 9 | Wicked hood feed texts | "The hood absorbs the ..." / "already attuned" chat lines | item boxes "...DELICIOUS..." / "The [x] disappears into the hood."; "...REDUNDANT..." / "... falls back out of the hood." | `Transcript:Wicked hood` | stage `hood` (dialogue 1189 twice) |
| 10 | Wicked hood interface + teleports | no Activate screen, no teleports | Activate mounts interface 1153 (unlock varbits 15013-15026, mode varbit 15029, charges text 1153:125); altar teleports with level warning; Runecrafting guild teleport (unlimited, roof portal arrival); "Teleport latest"; tokens 34199 Consume 1 / Consume all (+3 charges each, max 250); Wicked debuff struct 52318 for 100 ticks blocks Savvy; daily runes/essence NOT built (removed content) | `Wicked hood` (Interface, teleports, "three teleport charges ... maximum of 250"), `Wicked hood teleport token`, `Savvy runecrafting` ("prevents the extra experience ... for one minute, tracked by a Wicked debuff"), update history Dailyscape Overhaul 16 Mar 2026. Cache 1153 + scripts 5384/5385/5386 - CACHE-PROVEN (`comp.py`, `cs2scan`) | stage `hood` (1153 mounted, varbits, charge text, mode varbit, no-charge refusal, tokens -> 6 charges, fire teleport lands at the fire ruins, charge spent + latest, debuff shown 100 ticks, Savvy x1.0, guild teleport 3102,3152,3) |
| 11 | Runecrafting teleport tablets 13598-13611 "Break" | not routed natively | Break -> outside the altar's ruins / guild portal; tablet consumed; teleport rise/land 8939/1576 -> 8941/1577 | `Runecrafting teleport tablets`: "transports the user outside the corresponding Runecrafting altar, or to the Runecrafting Guild"; ids by name, pinned; sequences CACHE-PROVEN (already used by the house tablet) | stage `travel` |
| 12 | Talisman "Locate" | not routed natively | chat direction line | `Runecrafting -> Talismans`: "an indication of the direction of the mysterious ruins ... generated in the chatbox" (text APPROX, see section 2) | stage `travel` |
| 13 | Binding-rod item XP | base XP | follows Savvy runecrafting (`Native950Runecrafting.rodXp`), suppressed by Wicked | `Savvy runecrafting`: "increases ... item experience earned on the binding rod and crystal binding rod" | stage `bonuses` + `hood` (reflective call) |
| 14 | Abyss entry | Mage of Zamorak landed the player in the inner ring (APPROX "obstacles not placed") | outer ring: twelve placed multilocs 7142-7153 draw Blockage/Rock/Tendrils/Boil/Eyes/Gap/Passage from 12 layout varbits (34316-34322, 34500, 34501, 39915, 43245, 43246); level 30 skill obstacles, 25 XP, no failure; Passage free, Blockage impassable; prayer drained to 0; attuner lands by the Passage nearest its rift once per attunement; mage teleother | `Abyss -> Navigation` and the seven obstacle pages ("require level 30 in a corresponding skill, and grant 25 experience"; "Players can no longer fail obstacles in the Abyss" 4 Oct 2021; "prayer points drained to 0"); `Runic attuner` ("placed near the closest shortcut to the attuned altar's rift ... first visit per attunement"). Cache multilocs/forms pinned - CACHE-PROVEN (`RcAbyssProbe`, `RcAbyssRegions`) | stage `abyss`; `Native950RunecraftingDivinationAcceptance.checkAbyssMage` updated to the outer-ring landing |
| 15 | Wizard Elriss 8032: Runecrafting Guild Rewards | absent | Exchange opens interface 779 (cache stock enums 379/380/10014/10015, prices enum 1680, category varp 5428, tokens varp 6534 / item 13650); Buy 1 / Buy X (tablets capped at 50, essence noted pure 7937, 1 token each) | `Runecrafting Guild Rewards` (prices equal enum 1680: talismans 50/125, robes 1,000, master robes 15,000, tablets 15-45, staff 10,000, essence 1; "max ... Teleport Tablets ... is 50"; essence "automatically noted"). Cache 779 + scripts 11441/11443/10899 - CACHE-PROVEN; npc 8032 pinned | stage `rewards` |
| 16 | Omni-talisman 13649 | absent | show one of each of the 13 talismans/tiaras (or a hood that consumed them): 13,605 XP total, talismans kept; lost omni 50,000 coins | `Runecrafting Guild -> The omni-talisman` ("a total of 13,605 experience ... She does not keep the talismans"), `Transcript:Wizard Elriss` ("another one for 50,000 coins") | stage `rewards` |
| 17 | Rune ethereal body essence store (32343/32348/32353/32358) | absent | full outfit worn: law/blood/death body stores 6, infinity 12; worn Fill / Empty / Check with the transcript texts; one essence type at a time (pure/rune/impure/exalted); a craft draws backpack -> pouches -> body in the same tick; stored essence does not count while the outfit is incomplete | `Runecrafting -> Ethereal outfits` ("can store 6 essence" / "The body stores 12 essence"), `Runecrafting pouches` ("They only store essence if the full outfit is worn"), `Infinity ethereal outfit` ("all essence are now used up in the same tick"), `Transcript:Infinity ethereal outfit -> Infinity ethereal body` (Fill/Empty/Check lines verbatim). Items 32342-32361 by name | stage `ethereal` (24 checks: texts, 14 -> 140 runes in one action, type refusal, Empty into 2 slots, incomplete outfit, 6-capacity law body, exalted from the body) |
| 18 | Pouches hold exalted essence | ESSENCE = pure/rune/impure | + 63938 (Configure cycles through it) | `Runecrafting pouches` lead sentence | JUnit pin updated; stage `exalted` |

Unchanged and verified AUTHENTIC (audit sections 1, 4-6): altar levels/XP/multiples, Savvy table, pouch capacities/decay,
soul/time/necrotic altars, combination runes, tiara XP, Ourania distribution, synapse/Ilme thresholds, guild portal/Korvak,
urns, pet Rue, ethereal pouch protection.

## 2. APPROX rows (wiki silent), each marked `// APPROX` in code

| where | approximation |
|---|---|
| `Native950Runecrafting` (pre-existing) | extra-rune chance below the next multiplier rises linearly to "about 60%"; cape perk anima-stone chance 10% ("unknown" on the wiki) |
| `Native950RunecraftingSkills15.ardougneCloak` | "roughly 15%" read as a 15% chance per essence of one extra rune from the same Ourania table |
| `Native950RunecraftingSkills15Attuner` | reroll weight of altar i (by level) = 50 + energy x i ("linearly boosts the chance to attune to higher-level altars"); one energy per altar click (exalted included) |
| `Native950RunecraftingSkills15Hood` | no "Consume X" (no count prompt routed for the token); guild teleport lands on the verified roof arrival 3102,3152,3 (wiki map 3109,3156,3) |
| `Native950RunecraftingSkills15Rewards` | master robes "stock 1" = one of each owned; 13,605 XP split evenly 13 ways per altar shown |
| `Native950RunecraftingSkills15Travel` | Locate text is the 910 port's "The talisman pulls towards <dir>." (no RS3 transcript); attuner/hood teleports reuse the tablet rise/land pair (INFERRED; preview `;;item 57519` -> Teleport) |
| `Native950RunecraftingSkills15Abyss` | landing beside a random obstacle with the layout rotated so it is the Blockage; attuner variant lands by the Passage nearest the rift; crossing 2 ticks; pre-2021 obstacle lines minus the failure line; animations INFERRED: player pickaxe/hatchet sequence, tinderbox 733, gap 1331, distract emote 855-866; mage teleother 1979 + spot 4 |
| `Native950Runecrafting` exalted | refusal "You need a Runecrafting level of 65 to use exalted essence." (level from cache param 23 = 65); Armadyl runes use the air crafting sound (INFERRED) |
| `Native950RunecraftingSkills15Ethereal` | Fill with an incomplete outfit / empty backpack: warning lines (transcript has none); "rune"/"exalted" in place of the transcript's [pure/impure]; "(n/6)" for the 6-capacity bodies |

## 3. LIMIT rows (not built faithfully, recorded instead)

| item | why |
|---|---|
| Modern per-altar crafting animation and overhead spot | wiki: "The overhead animation is different at every altar" (7 Apr 2014) but no cache link found (`RcSeqScan`, `RcValScan`, model renders): UNBOUND, 791/186 kept |
| Time altar crafting sound | the wiki publishes no sound file for it; silent |
| Great Orb Project | 4+ real players per game; only the reward shop and omni-talisman built |
| Ourania master robes 700-XP cap | the robe multiplier lives in shared `Skills.addXp` (not edited) |
| Abyssal leech/walker/guardian in the outer ring | no verified native combat definitions for 2263-2265 |
| Wilderness sword 3/4 inner-ring arrival, Nexus Mod relic | no native diary/relic state |
| Rune ethereal fragments (1,200/h after 70) and manufacture | not built (listed for a follow-up) |
| Runespan HUD / yellow wizard / runesphere | existing approximations carried, not reworked |
| Wicked hood daily runes/essence/free teleports | removed content (Dailyscape Overhaul 16 Mar 2026) - deliberately absent |
| Amulet of the expert (smithing REQUEST 59233/59235) | not done: needs `Native950SmithingSkills15Core.amulet/charges` from b/smithing (not on this branch); hook point after the merge = `Native950RunecraftingEternal` ascension progress |

## 4. Shared-file insertions (all additive, one line each, marker `// SKILLS15 runecrafting`)

| file | lines | what |
|---|---|---|
| `Native950BuffBar.java` | 2 DRIVEN rows at the end of the table | 50212 Runic attuner - Attunement (side buff, stacks = varbit 55992); 52318 Wicked (side debuff, timed) |
| `Native950Interactions.java` | 4 | CountDialogueAction -> `Native950RunecraftingSkills15Rewards.count` (Buy X); backpack item options -> `Native950RunecraftingSkills15Items.item`; worn item options -> `Native950RunecraftingSkills15Items.worn`; object-form admission `Native950RunecraftingSkills15Abyss.matches` (outer-ring multiloc forms) |
| `Native950InventionScreens.java` | 6 | hood 1153 + rewards 779: close / handle / tick |
| `Native950Runespan.java` | 1 | `Native950RunecraftingSkills15Attuner.tick(p)` (buff entry + varbits follow the worn off-hand) |
| `Native950RunecraftingPouches.java` (own) | 1 | ESSENCE + exalted |
| `Native950RunecraftingGuild.java` (own) | 2 | Elriss routing |
| `Native950RunecraftingHood.java` (own) | 2 | transcript item boxes |
| `Native950RunecraftingSoul.java`, `Native950RunecraftingAbyssMage.java`, `Native950Runecrafting.java` (own) | - | see section 1 |

No edit to `Native950PacketDispatcher`, `Native950Packets`, `Native950Protocol`, `Native950FeatureState`, `Native950ProductionAction`,
`Skills`, `Player`, spawns json or shared tsv. No FRAMEWORK CHANGE.

Merge notes: union with other branches' rows in `Native950BuffBar.DRIVEN`, the `Native950Interactions` option routers and
`Native950InventionScreens` close/handle/tick lists (keep both sides; order irrelevant). No test-count constant changed.

## 5. Tests

- Added `Native950RunecraftingSkills15Acceptance` (real encrypted clicks through `Native950QuestTestFixture`, RNG pinned at 0.0):
  **247 checks PASS**, 10 stages (sounds, soul, bonuses, exalted, attuner, hood, travel, abyss, rewards, ethereal).
  `--each-stage` reports every stage independently (negative-control mode).
- Negative control (`status/runecrafting-negative-control.txt`): only the new Skills15 classes compiled over master's `out/base`
  (`Q_OUT=runecrafting-neg`): **all 10 stages FAIL** with the expected assertion (e.g. ethereal: "That equipment action is not
  available here."; rewards: "Exchange opens Runecrafting Guild Rewards 779").
- Changed: `Native950RunecraftingDivinationAcceptance.checkAbyssMage` now expects the outer-ring landing (the inner-ring
  landing it pinned was the approximation the wiki contradicts); `tests/modern947/Native950RunecraftingDivinationTest`
  `pouchCapacitiesMatchTheWikiAndTheCacheGuideStructs` pins ESSENCE as pure/rune/impure/exalted (wiki `Runecrafting pouches`).
- Gates on the frozen full build `out/runecrafting-full` (q_compile_full OK):
  - `gate.sh accept --label runecrafting` 17 programs: **17 passed, 0 failed** (`out/gate-runecrafting/*.log`): Skills15,
    Divination, Pouch, Atomic, Masterwork, Runespan, Armour, Bow, GripUi, PouchTooltip, Abyssal, AchievementRunecrafting,
    AchievementOurania, DgRunecrafting, Production, Skilling, SkillGuide acceptances. `cmp_known.py`: no NEW-FAIL / KNOWN-DIFF.
  - `junit-gate.sh` (`out/gate-runecrafting-junit/junit.log`, 435 suites): first run 3,777 run / 7 failures (the 6 baseline +
    the pouch pin above); rerun after the pin update **3,777 run / 6 failures = the baseline exactly** (Native950CityPopulationsTest
    x2, modern947.Native950BindingsTest x4), no non-baseline failure.
- `q_check_eol runecrafting`: 0 rewritten files.

## 6. What still differs from the wiki and why

Section 3 (LIMITs) plus: the per-altar overhead effects (no cache binding), the attuner reroll weights (unpublished), Ourania
cloak rule (unpublished), Elriss XP split (unpublished), and the Abyss landing rule (unpublished). The Runespan's open items
from earlier passes (HUD details, yellow wizard, runesphere) were not reworked in this pass.

## 7. Live-check list (dev commands)

1. Crafting sound + bonuses: `;;nxt level 99`, `;;item 7936 20`, `;;item 13561` (explorer's ring 2, wear), `;;tele 2841 4829 0`
   (air altar inside) -> Craft runes: ~220 air runes, sound 45001. `;;item 24135` (Morytania legs 2), `;;tele 2467 4888 1`
   (blood altar) -> extra blood runes. `;;item 15347` (Ardougne cloak 2, anywhere) -> Ourania altar gives ~15% more runes, same XP.
2. Exalted essence: `;;item 63938 3` at the air altar -> one every 3 ticks, 40 runes each at 99, x3 XP; below 65 the refusal line.
3. Runic attuner: `;;item 57519`, wear (off-hand) -> buff 50212 appears; hover shows attunement/energy (varbits 55991/55992); craft
   at the attuned altar repeatedly: +50% XP, every 5th +50% runes, 7th "attunes itself to all altars", 10th teleport recharged ->
   worn Teleport lands inside the altar; 25th magical thread; 50th "Your Runic Attuner overloads!" and energy resets.
4. Wicked hood: `;;item 22332`, `;;item 34199 2`, Consume all (6 charges); Activate -> interface 1153 (unlocked runes lit,
   "Tokens"/charges on 1153:125); click Teleport then a rune -> altar ruins; debuff 52318 "Wicked" for 1 minute (Savvy off);
   Runecrafting guild teleport -> Wizards' Tower roof 3102,3152,3; use a fire talisman on the hood -> the "...DELICIOUS..." boxes.
5. Tablets / Locate: `;;item 13599` Break -> outside the air ruins 3128,3403; `;;item 1438` Locate -> direction line.
6. Abyss: `;;tele 3106 3556 0`, Mage of Zamorak -> Teleport: outer ring, prayer 0, obstacles drawn (Rock/Tendrils/Boil/Eyes/Gap,
   one Passage, one Blockage), 30 skill level + 25 XP to cross; with the attuner worn you land by the Passage nearest its rift.
7. Elriss: `;;tele 1694 5462 2`, `;;item 13650 1000` -> Exchange opens 779 (tabs talismans/outfits/tablets/misc, Buy 1 / Buy X,
   tablets capped at 50, essence noted); Talk to with all 13 talismans -> omni-talisman + 13,605 XP.
8. Rune ethereal body: `;;item 32357` .. `;;item 32361`, wear all five, `;;item 7936 14` -> worn body Fill "(12/12)", Check,
   craft at the air altar: 140 runes in one go, body emptied; remove the boots -> Fill refused and the stored essence is ignored.

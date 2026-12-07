# Firemaking - RS3 wiki authenticity pass (26 Sep 2026)

Compared native Firemaking (fourth pass, `reports/firemaking.md`) with the current RS3 wiki: every log page's
`{{Firemaking info}}`, Firemaking, Bonfire (raw and parsed HTML), Fire, Fire spirit (+ the removed item page),
Portable brazier, Protean logs, the boost items' and familiars' pages, Template:Skill cape perks, Game tick/Ticks
per action and the recipe Bucket (182 Firemaking rows). Full audit table: `temp/fmcook/firemaking-audit.md`
(copy in `reports/firemaking-wiki-audit-2026-09-26.md`). Branch `q/firemaking`, baseline `d8e5964`.

## Already matching (verified, unchanged)

- 22 of 25 log rows (level, light XP, bonfire XP, bonfire interval 11/7/6, fire object, burn time, boost minutes)
  against each item page's Firemaking info and the Bonfire tables.
- Bonfire group bonus (+1..4 %), life-point boost formula and caps, fire-spirit 1/100 / x5 / 1 minute / 1-5 logs
  +50 %, coloured logs 50 XP, Fired up set (2+2+1 %), brawling gloves applied first, Pyrelord/Forge regent +10 on
  ground fires only, damaged driftwood.
- All 32 incense records: the recipe Bucket agrees with the cache params the code reads (0 differences).
- Tick cadence (measured, not assumed): line lighting 4 ticks per log (XP drops at [4,8,12,16]) and bonfire magic
  logs 6 (at [0,6,12,18]) - matches "Lighting a fire: 4 per item" / "Adding logs to a bonfire: 6 per item". The
  fourth-pass "one tick slow" note was fixed at merge for bonfires; lighting was already right.
- The bonfire per-level XP constant is still unpublished (parsed Bonfire HTML, both skill-calc modules,
  Calculator:Firemaking and the Bucket were checked); maple/yew keep the stated endpoint interpolation.
- RS3 has no "Pyromancer outfit" (OSRS item) and no Firemaking outfit.

## Fixed

| Item | Before | Now | Source |
|---|---|---|---|
| Cursed magic logs level | 82 | 75 | Cursed magic logs page (Firemaking table's 82 conflicts) |
| Blisterwood logs light XP | 303.8 | 303.5 | Blisterwood logs page (tables' 303.8 conflict) |
| Acadia logs bonfire XP | 167.6 -> 180 interpolated | 180 flat | Acadia logs page / Bucket (Bonfire table's 167.6 conflicts) |
| Incense cadence | 5 for every stage, handed to the engine verbatim: measured 6-tick gaps | cut/coat 5, herb 6 via `Native950Skilling.cadence`: measured 5 and 6 | each incense Infobox Recipe `ticks` |
| Dwarven army axe | wielded only, ground fires only | wielded or carried; +3 base on bonfires too | Dwarven army axe; Bonfire#Firemaking boost; Calculator:Firemaking/Burning logs (53) |
| Fire-spirit rewards | coins/fire runes/ashes into the backpack | the whole published table, bank -> backpack -> floor | Fire spirit (+ 22 Jan 2024 update) |

## Added

| Feature | Detail |
|---|---|
| `Native950FiremakingBoosts` | brawling gloves 1,277 charges (one per XP drop, disintegrate; per-item `Item.charges`, no save change); crystal tinderbox 200/5600 per spirit -> 28 spirits -> crystal tool seed (cache param 3385/3382); Brooch of the Gods; firelighter "Strike" buff (5 min, 60-min cap, auto-collect, rewards x1.3 / x1.5 with brooch); Reborn phoenix 7 % double log; "Check charges" |
| `Native950FireSpirit` | full table (32 main rows, 4 separately rolled charms, per-log sealed clue fractions exactly as published, Firemaking cape -75), bank-first delivery, crystal degrade message, firelighter auto-collect |
| Firemaking cape family | 8 capes added to the shared passive-cape catalogue (`skillcape-perks-950.tsv/.properties`), `Native950SkillcapePerks.firemaking` |
| Buff bar | Bonfire Boost Active (struct 31989) and the firelighter buff (6957) driven through 10624/4252 (11073 reads varc 4982/6561, 4252 writes them); cleared on expiry; a restored boost reappears one tick after login |
| `Native950PortableBrazier` | Deploy / Extend existing (item 35228 -> scenery 106601), 5 min per portable up to 60, x1.1 base and permanent 5-player bonus (x1.144), 10 % save (20 % brooch) with full XP, 66-min boost refreshed by every log, fire spirits |
| `Native950ProteanLogs` | 34528 lightable: members "Line Firemaking" bands, fire 96599; bonfire bands, 8 ticks, 66-min boost |
| `Native950LightSources` | tinderbox "Light" on 12 unlit/lit pairs (candles, torch, candle/oil/bullseye/sapphire/emerald lanterns, oil lamp, bug lantern, mining helmet) at their levels, no XP |
| Acceptance `wikiPass` stage | real handlers and encrypted item options for everything above (see Verification) |
| JUnit `Native950FiremakingWikiPassTest` | 5 tests (table corrections, protean bands, clue fractions, full table shape, brazier/phoenix windows) |

Stated approximations (also in the class docs): fire-spirit rarity words -> weights Common 20 / Uncommon 8 / Rare 2 /
Very rare 1 and charms 50 % / 20 %; logs without a published clue rate roll none; protean bonfire 15-29 = brazier
170 / 1.144 and 35-44, 50-59 use the previous published band, 100-110 use the 82-99 row, one log per Light (the
60-log automation is not modelled); brazier "Extend existing" picks the nearest live brazier within 16 tiles;
brawling gloves always start at 1,277 (the level-dependent count is unpublished); the Fired up set's crystal
"chance not to degrade" and its own spirit chance are unpublished and not modelled; the firelighter buff is session
state (it "does not count down while logged off", which would need a saved field).

## Verification

```
q_compile firemaking                                             OK (16 changed files)
q_compile_full firemaking                                        OK
q_run firemaking Native950FiremakingAcceptance                   PASS (20 PASS lines incl. 11 wikiPass sub-stages; 5 consecutive runs, all PASS)
q_run firemaking com.rs.tools.modern.Native950CachePreflight     PASS
q_test firemaking Native950BonfireTest Native950FiremakingTest Native950FiremakingWikiPassTest   OK (38 tests)
gate.sh junit (whole suite, final out/firemaking-full)           OK (2778 tests; baseline 2773 + 5 new)
gate.sh accept --all (218 programs, first full build)             193 exit-0 / 25 non-zero. Versus baseline-gate.txt:
    Native950QDemonSlayerAcceptance now PASS (baseline FAIL; not this branch's doing - likely flaky);
    Native950PotionsAcceptance FAILED at "Catching the spirit paid no reward": it counted only the backpack, and
    fire-spirit rewards now go to the bank first (wiki). Assertion extended to count the bank (not weakened) -> PASS.
    GrandExchange*/Grouping are listed "FAILED" by the gate's tally only (their PASS line is not at column 0);
    they exit 0 exactly as at the baseline. Every other failure is a baseline failure at its baseline assertion.
gate.sh accept (final build) Firemaking, Potions, SkillcapePerks, Skilling, ProductionUi, CraftingRouting,
    FletchingFourthPass, DivinationFourthPass, Abilities, CookingFourthPass, Tutorial   11/11 PASS
Native950AbilityBarAcceptance (drives Native950BuffBar)          FAIL at its baseline assertion (Powers row contract),
    before its buff-bar checks; those checks enumerate only the combat structs and are unaffected by the two additions
q_check_eol firemaking                                           0 rewritten file(s)
```

## Not done (with reason)

- Permanent bonfires and their Prifddinas log saving: not placed in this map build.
- Pitch can: only source/refill is Char's training cave (not native).
- Lighting-success roll and bonfire "burn your hand": unpublished; invisible familiar levels stay inert.
- Bonfire per-level XP constant: unpublished (maple/yew interpolation kept, stated).
- Fire-spirit per-player visibility, the spirit bonus-XP buff entry (struct unnamed on the wiki), the spirit timer
  bar, and "collecting no longer interrupts the bonfire action" (collection still goes through the NPC route).
- Divine fire spirits / forge phoenixes, augmented-tinderbox Invention perks, Superheat Form / Always Adze,
  cremation, Dungeoneering bonfires, incense burning effects, Barbarian bow lighting / pyre ships, pyre logs,
  All Fired Up, Anachronia 'Accidental' Firemaking, Haunted Woods torches, light-source "Extinguish" and oil
  burn-out, balloon transport, light orbs: area/quest/system not native (see the audit).
- Quest gates: none enforced. Wiki gates noted: Cursed magic/willow logs (Spirit Realm, Summer's End), Blisterwood
  (Branches of Darkmeyer), Phoenix/Reborn phoenix (In Pyre Need) - their items are simply burnable when held.

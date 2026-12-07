# Thieving - RS3 wiki authenticity pass (26 Sep 2026)

Method: the `Thieving` page was rendered (`action=parse`) and its target, stall, chest and multiple-loot tables compared
row by row with the shipped TSVs. Every stall, chest and pickpocket-target page was then rendered to read its drop
table (much of it lives in `{{DataTable|view = drops}}` and is not in the raw wikitext). Drop names were resolved to
950 ids through the wiki's `item_id` bucket and checked against `dumps/items.txt`. Sources, scrapers and the table
generator are in `temp/thieving/wiki/` (`gen.py` produces the loot rows; `gen-skipped.tsv` lists every row left out,
with the reason). Backup of every changed file: `backups/thieving-20260926/`.

## Findings

- **Levels, XP, stuns and respawns already matched.** All 100 target rows, 38 stall rows and 26 chest rows on the
  current `Thieving` page agree with the tables, including the Feb 2026 changes: the 75% + 1%/level curve, the
  15/20/25% fresh-target boosts, the 0.25% decay, the ~30% XP cut on 120-content targets, and the featherfingered
  necklace and shock absorber reduced to 10%.
- **Loot was the big gap.** 33 pickpocket targets, all 26 chests and 7 stalls were coins-only or empty, or had wrong
  weights.
- **Exoskeleton bug.** The Trahaearn exoskeleton ids in use (31766-31769) have no Wear option in the 950 cache, so the
  bracers' +5% and the set's stun dodge could never apply. The wearable ids are 31814-31821 (inventory and worn form
  of each piece, per the wiki infobox).
- **Global boosts missed two actions.** Wall safes and blackjack knock-outs did not apply the Ring of Vitur, which the
  wiki gives to "every Thieving action".

## Changes

### Loot (thieving-loot-950.tsv)

Tables transcribed from the rendered pages:

| Group | Tables |
|---|---|
| Stalls | Magic (air 32 / earth 41 / fire 27, no water rune), Scimitar (55/21, current steel scimitar id 45447), Vegetable Stalls (own 2,851-steal log), and the five 120-level stalls: Zanaris spirit and seed, Darkmeyer meat, magic (+ Ring of Vitur 1/10,000) and potion |
| Chests | All 26 chests use their own drop tables. Coins are now one of the draws, not an extra, e.g. Simple Chest ~54/376. |
| Pickpocketing | Farmer (/418 seeds), Dig Site workman, Druid (Garden of Kharid), Ghotistix, Menaphite marketeer, Bandit camp, Watchman (+bread), Wizards' Tower mage, Monkey knife fighter, Crux Eqal Knight, elves, Waiko islanders, Cyclopes, all 8 Prifddinas clan workers (own tables and symbol pieces), Rogue Enforcer, Rogue Captain, Vyrewatch tither, Goebie scavenger, Menaphos market guard, Wizards' Tower master mage, TzHaar-Hur trader, Fairy trader, Vyrelord/lady consumers, and the three archaeologist targets (common and consumable rows) |

- **New loot modes** (optional 6th column, read by `Native950ThievingTables`):
  - `t:num/den` is an independent roll for the wiki's pre-roll and tertiary rows, e.g. Crux Eqal hood 1/3,333,
    Jal-tok-yt 1/20,000, Ring of Vitur 1/20,000 and clan symbol pieces 1/5,000.
  - `+` bundles a row with the one above it: a sealed easy clue and its 100 coins.
- **Weighting rules:**
  - Drop-log tables ("~n/N") use the logged counts as weights.
  - Exact fractions keep their value, with an item-0 row for the published remainder.
  - Word rarities use the existing local mapping (Common 60 / Uncommon 25 / Rare 10 / Very rare 1).
- Pins regenerated with `tools/ThievingPinGenerator950.java`: 498 items (was 189), 0 missing.

### Boosts (new `Native950ThievingBoosts`, ids checked against their cache names)

- **Success chance:**
  - Magpie familiar +3% on every Thieving action.
  - Ring of Vitur and Magpie now also apply to wall safes and blackjack knock-outs, as one multiplier on the
    skilling-success value.
- **Stun dodges,** in the wiki's order:
  1. Exoskeleton, 4 pieces (0-99 <10).
  2. Master camouflage (0-92 <7).
  3. Desert, Keldagrim or Prifddinas camouflage (0-94 <5).
  4. Featherfingered necklace (0-99 ≤9). It has 10 charges: "(new)" 39358 becomes 39360 with charges, then crumbles
     after the tenth. It doesn't work on Zanaris fairies.
  5. Shock absorber, carried and used up (0-99 ≤9).
- **After a dodge,** auto-pickpocketing continues (featherfingered necklace page) and the target's success rate resets.
- **Camouflage outfits:** 5% (master 7%) double pickpocket, extra loot but no extra XP.
- **Black ibis outfit:** 1% XP per piece, 5% for all four, on every Thieving XP grant (pickpocket, knock-out, stall,
  chest, door, safe).
- **Thieving cape perk:** pickpocket loot is noted automatically. The 8 cape variants were added to the skillcape
  catalogue, which now has 40 capes, 43 pins and 5 families.

## Verification

- `Native950ThievingFourthPassAcceptance`: PASS. Every earlier stage passes, plus the new `wikiPass` stage:
  - 109 reachable tables / 907 rows admitted.
  - Magic stall and Simple Chest weights.
  - Pre-roll firing, and the bundled clue plus coins.
  - Real watchman pickpockets: 101.01 XP with black ibis, noted bread with the cape, doubled loot and base XP in
    master camouflage.
  - Camouflage and necklace dodge widths.
  - The necklace's 10 charges, and shock absorber use.
  - A real failed pickpocket that is dodged and then continues to a success.
- `Native950SkillcapePerksAcceptance`: PASS (40 variants / 43 pins).
- JUnit: green.
- 35 related acceptance programs: 32 pass. DeathLedger, FamiliarCombat and LifeSigns fail, all on the baseline list.

## Not done (with reason)

- **Clue scrolls:** sealed medium, hard, elite and master scrolls have no trail system on the native path. Their rows
  stay as empty draws, and paired coins are dropped with them. Easy clues are given.
- **Rows with no fraction on an extra roll:** Dorgesh-Kaan chest charms, Rasial's ghost impling jar, elf, Cyclops and
  Waiko triskelion fragments, rogue very-rares, ambers and court summons (`gen-skipped.tsv`).
- **Archaeologist soil, material and artefact tables:** these depend on the NPC's dig site. That mapping isn't
  established, so they are the table's empty remainder. Tetracompass pieces drop in a fixed order that needs saved
  state, so they are left out too.
- **Quest-dependent effects:** Plague's End camouflage steps and gloves-of-silence inheritance, Lost Her Marbles and
  post-quest loot variants, Ardougne achievement bonuses, Crystal Mask / Light Form (spell absent) and soul-in-a-box.
- **Ownership-based inheritance:** "if owned" effects, such as camouflage inheriting black ibis XP, need an ownership
  record this port lacks.
- **Gloves of silence wear:** they should fall apart after 62 failures, tracked per player. That needs a new saved
  counter, so it wasn't added in this pass.
- **Everything else in `reports/thieving.md` §5.1 is unchanged:** Safecracking, heists, Pyramid Plunder, the Thieves'
  Guild, lock-outs, multiple-loot trigger rate, stall failures and spawn gaps.

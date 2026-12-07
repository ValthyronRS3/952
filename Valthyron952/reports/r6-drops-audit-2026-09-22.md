# r6 drops - audit (22 September 2026)

Stream `drops` (round 6, priority 5), branch `r6/drops`, baseline `029136b`. Scope from the survey synthesis
section 6 (stream 5) and the census band (`temp/top50/r6/survey/census.md` 3.3, defects D4-D6): the RS3 drop
model and tables for placed attackable creatures, one charm per kill, the 120-second public ground timer, easy
clue sources, per-row provenance. Goals #11 and #16 (clue sources).

Every number below was re-derived for this audit; the survey's figures were treated as second-hand.

## 1. Sources

- RS3 wiki pages (raw wikitext cached under `temp/top50/wiki/r6-drops/`): `Drops`, `Drop table`,
  `Rare drop table`, `Charms`, `Sealed clue scroll (easy)`, `Cow`, `Goblin`, `Goblin (Lumbridge)`, `Man`,
  `Chicken`, `Giant rat`, `Imp`, `Staff of air`, `Chargebow`, and the sub-table templates
  (`Template:HerbDropTable`, `...SeedDropTable`, `Template:GemDropTable`, `Template:Rare drop table`,
  `Template:BeginnerWeaponsDropLines`, `Template:DropsLineSpiritGems`, `Template:DropsLineMimic`,
  `Module:GeneralSeedDropTable`, `Module:TreeSeedDropTable`, ...).
- RS3 wiki Bucket API: `infobox_monster` (npc id -> page#version), `infobox_item` (item name -> id),
  `dropsline` (schema `item_name`, `drop_json`, `rare_drop_table`; used as a cross-check).
- Placed attackable identities and their placement counts: `reports/r5-npcanim2-placed-census-after.tsv`
  (1,513 identities, 12,794 placement rows; the round-5 census of every placement table).
- 950 names: `dumps/items.txt`, `dumps/npcs.txt`. 910 identity gate: `resources/native950/id-validity-950.json`.
- Statistics scripts: `temp/top50/out/r6-drops-work/audit_stats.py`, `audit2.py`; harvest tooling committed
  under `tools/drops/`.

## 2. How a kill is looted today (code)

`Native950MeleeCombat.java:54` (death listener) -> `Native950Loot.createDeathDrops` -> `Native950NpcDrops.roll`
(`:32-44`) -> `NPCDropTableRolls.roll` (`game/com/rs/utils/data/parsers/npcs/NPCDropTableRolls.java:31-48`) over
`data/npcs/drops.json`; charms are appended by `Native950SummoningCharms.roll` (`:96-99`, `:103-108`); the easy
clue is a separate death hook, `Native950Clues.onDeath` (`:157-163`). Floor items are created with
`World.addGroundItem(item, tile, owner, true, PRIVATE_SECONDS=60, 2, PUBLIC_SECONDS=60, false)`
(`Native950Loot.java:17-18, 30`).

## 3. The RS3 model (what the wiki says)

- `Drops` - "100% drop ... guaranteed"; "Main drops: ... a drop table when they die, which in turn rolls a drop
  in the main drop table ... A few select monsters ... will roll once on each table"; "Tertiary drops are a
  separate table that is rolled for alongside the main drop ... multiple tertiary drops can be obtained in a
  single kill; however, similarly classed items cannot be obtained at the same time"; "The rare drop table is an
  extra table of drops that can be rolled alongside the main drop"; "Charms are dropped alongside the other drops".
- `Drop table` - "Pre-roll ... rolled before rolling the main drop table ... if no pre-rolled items are hit, the
  main table is then rolled."
- `Rare drop table` - gem table (x/128), rare table (x/64), super rare table (x/640); since 27 March 2017 the RDT
  "is now a bonus drop instead of replacing one of your regular drops"; gem-table access is "an entry that,
  instead of picking from its usual drops, will instead lead into the gem table".
- `Charms` - "With a few exceptions, monsters will only drop one charm at a time."
- `Drops` (Drop ownership) - "Drops are invisible to other players for the first 100 ticks ... Drops will then
  remain on the ground for another 200 ticks, after which they will disappear."

Harvest check that the one-roll model is what the tables mean: the main-table sections of the proof creatures
sum to exactly 128/128 (Man 32+23+3+52+18; Goblin (Lumbridge) 12+5+24+45+42; Imp 20+30+60+18; Chicken 64+32+32
including its "Nothing" row).

## 4. (a) Defects

| # | Defect | Evidence | Severity |
|---|---|---|---|
| A1 | **Wrong algorithm.** Every non-guaranteed row is rolled independently, rows under 30% are multiplied by the account-mode drop rate, and up to **3** survivors are kept (`NPCDropTableRolls.java:31-48`, `MAX_RANDOM_DROPS=3`). RS3 rolls the main table once. | code; wiki `Drops` | High (every kill) |
| A2 | **Wrong data.** Of the 1,513 placed attackable identities: 779 (7,802 placements) use 910-era tables, 133 (1,378) the undocumented 18 Sep wiki import, 524 (2,941) have no table and drop nothing, 77 (673) are refused by the 910 identity gate and roll nothing at all. 723 of the 912 usable tables have non-guaranteed rates summing over 100% (645 over 300%). Cow 81: Bones, Cowhide, Raw beef + **Staff of air 71%** (wiki: 1/200 tertiary). Man 1: bones + three of 29 rows at 40-83% each (runes, herbs, arrows) - wiki: one roll on a 128-slot table. Imp 708: 35 rows at 3-97%. | `audit_stats.py` output | High |
| A3 | **950-only identities get nothing.** `Native950NpcDrops.roll` refuses any NPC id the 910 gate cannot verify (`:34`), so Cow 14999, Giant rat 20500/20501 and every other 950-only placement would drop nothing once `npccombat` admits them to combat. | code | High (after npccombat merges) |
| A4 | **950-only items are silently dropped.** `metadata()` accepts only 910-verifiable items (`:72`); 309 of the 1,498 distinct item ids the wiki tables need are 950-only (e.g. Wood spirit 54915, Bronze gauntlets 45431 - the ids the wiki infobox names today). | harvest + gate | Medium |
| A5 | **Several charms per kill.** Each colour is an independent roll (`Native950SummoningCharms.java:96-99`); a goblin row (gold 8.6%, green 0.27%, crimson 0.54%, blue 0.05%) can yield two or more charms. 515 of the 535 rows sum to at most 100%; 20 rows (Mithril dragon, Tormented demon) sum to 157-169%, which a single roll cannot express. | table; wiki `Charms` | Low |
| A6 | **Public ground timer 60 s** instead of 200 ticks (120 s) (`Native950Loot.java:18`). | code; wiki `Drops` | Low-medium (loot vanishes early) |
| A7 | **Easy clues from 8 ids only.** `Native950Clues.goblinDropSource` hard-codes Varrock goblins 3264-3267 and Lumbridge goblins 12353/4/5/7 at 1/128. The harvested wiki tables give an easy-clue row to 156 placed identities (644 placements) at 1/128 (124), 5/512 (27), 1/55 (3), 1/100, 1/350. | code; harvest | Medium (#16) |
| A8 | **No provenance.** `drops.json` rows carry no source; 138 rows were imported on 18 Sep with no generator or report (census 3.3). | data | Medium |
| A9 | The account-mode drop-rate multiplier (`Settings.getDropQuantityRate`, ironman/"legendary" modes) scales rare rows - a private-server rule with no RS3 equivalent. | `Settings.java:219-260` | Low |

### Survey claim corrected: the Cow and the staff of air

The synthesis proof says "Cow: ... never a Staff of air". The current wiki `Cow` page lists
`{{BeginnerWeaponsDropLines}}` in its **Tertiary** section: Chargebow and Staff of air at **1/200** each, with
"Beginner weapons ... are not dropped by cows of Astram Farm". The template was created on 28 April 2025 and
added to the Cow page on 11 November 2025 (page history), superseding the 2 September 2019 note "Cows in Lumbridge
no longer drop chargebows and staves of air". Both items exist in the 950 cache (1381, 19830). So the authentic
target is "not at 71%, but at 1/200 (tertiary, one beginner weapon per kill)". The note's first-drop rule ("1/1
(guaranteed) until total level 76 ... if not previously dropped from this roll") needs per-player persistent
state; no save tag is available to this stream (R6-BRIEF), so it is **deferred** and the steady-state 1/200 is
used.

## 5. (b) Missing content the framework supports

- The wiki's structured drop data is harvestable at scale: the harvest (below) binds **1,275 of 1,513 placed
  attackable identities (11,383 of 12,794 placements, 89%)** to a wiki table that parses into Always / pre-roll /
  one main roll / tertiary groups, with 1,486 of 1,489 item names resolved to 950 ids by exact name plus the item
  infobox id. The rest: 89 identities whose page has several drop tables that cannot be mapped to the id's version,
  73 whose main table does not sum to at most 1.03 (structure not understood), 74 with no wiki infobox, 2 whose id
  sits on two versions with different tables. Those keep the 910 table as a flagged fallback (or nothing when the
  910 file has none).
- Sub-tables the wiki expresses as templates are flattened exactly (Fraction arithmetic): herb, uncommon/rare/
  allotment/general/tree seed, talisman, rare herb, vine flower seed; the gem/rare/super-rare drop tables (members,
  no luck: Hazelmere's ring and Blurberry Special are replaced by Cheese+tom batta, Vecna skull by coins - the RDT
  page's own no-luck rows).
- One charm per kill for the 515 single-roll rows; easy clue sources from the harvested tables through the
  existing clue owner (soft cap 25 unchanged, wiki `Sealed clue scroll (easy)`).

## 6. (c) Out of reach this round, and why

- **Per-player drop state** (no save tag may be taken): the beginner-weapon first-drop guarantee, the Mimic kill
  token's universal time gate, effigies (rate depends on effigies owned), champion scrolls (Champions' Guild access
  and challenge state), quest/miniquest-conditional drops (Rag and Bone Man, Fur 'n Seek, Witch's Potion),
  Slayer-task-only drops, luck enhancers. Rows are refused with the reason recorded per row.
- **Location-restricted sections** (Wilderness drop table, Stronghold of Security, dungeon-only rows): refused.
- **Medium/hard/elite/master clue drops**: only the easy trail exists natively; those rows are refused.
- **Loot beams, the loot interface, area loot**: client UI not in scope.
- **Unpublished rates** ("Common", "Rare", "Unknown"): never guessed; refused.
- Placement-specific variants the wiki describes in prose only (e.g. "Black Knights wearing platelegs").

## 7. Plan (priority order)

1. New owner `Native950DropTables` + pinned resource `resources/native950/drops-950.tsv` (rows with page,
   revision id, section, printed rarity) and `drops-950.properties` (SHA-256 of every item and NPC definition the
   table binds). Roll: Always -> pre-rolls in order (a hit replaces the main roll) -> one main roll (or the declared
   roll count) with "nothing" for unassigned probability -> each tertiary group once. The 910 table is used only for
   identities with no usable wiki table, and every such drop is logged/flagged as fallback.
2. `Native950NpcDrops.roll`: wiki table first; admit NPC and item identities on the new pins, not only the 910 gate.
3. `Native950SummoningCharms`: one exclusive roll when the row sums to at most 100%; independent rolls kept only for
   the 20 rows whose logged rates exceed 100% (flagged).
4. `Native950Loot.PUBLIC_SECONDS` 60 -> 120 (200 ticks).
5. `Native950Clues.onDeath`: easy-clue chance from the harvested tables for every bound identity.
6. Proof: JUnit roll-model tests with fixed random streams (fail on 029136b where the API exists), a 20,000-kill
   rate probe per creature (Cow, Goblin, Man, Chicken, Giant rat, Imp) against the wiki within 4 standard errors,
   and an encrypted-input acceptance: Attack a cow, kill it, Take its loot, check the 100/300-tick timers.
